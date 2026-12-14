/**
 * The Snap Studio-Z — Live Zero-Dependency 3D Projection & Particle Engine
 * Renders a 60fps interactive Dark Galaxy crystalline core, dual neon orbital rings,
 * perspective architectural floor grid, and depth-sorted 3D constellation particles.
 */
(function () {
  const canvas = document.getElementById("scene3d");
  if (!canvas) return;
  const ctx = canvas.getContext("2d", { alpha: true });
  if (!ctx) return;

  const prefersReduced = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  let width = 0;
  let height = 0;
  let dpr = Math.min(window.devicePixelRatio || 1, 2);

  // Camera & pointer state
  const pointer = { x: 0, y: 0, targetX: 0, targetY: 0 };
  let scrollProgress = 0;
  let animId = 0;
  let time = 0;

  // Build 3D Icosahedron vertices & edges
  const phi = (1 + Math.sqrt(5)) / 2;
  const rawVerts = [
    [-1, phi, 0], [1, phi, 0], [-1, -phi, 0], [1, -phi, 0],
    [0, -1, phi], [0, 1, phi], [0, -1, -phi], [0, 1, -phi],
    [phi, 0, -1], [phi, 0, 1], [-phi, 0, -1], [-phi, 0, 1]
  ].map(([x, y, z]) => {
    const len = Math.hypot(x, y, z);
    return { x: (x / len) * 1.45, y: (y / len) * 1.45, z: (z / len) * 1.45 };
  });

  const icoEdges = [];
  for (let i = 0; i < rawVerts.length; i++) {
    for (let j = i + 1; j < rawVerts.length; j++) {
      const d = Math.hypot(
        rawVerts[i].x - rawVerts[j].x,
        rawVerts[i].y - rawVerts[j].y,
        rawVerts[i].z - rawVerts[j].z
      );
      if (d < 1.6) icoEdges.push([i, j]);
    }
  }

  // Dual neon 3D orbital rings
  function buildRing(radius, count, tiltX, tiltZ) {
    const pts = [];
    for (let i = 0; i < count; i++) {
      const a = (i / count) * Math.PI * 2;
      let x = Math.cos(a) * radius;
      let y = 0;
      let z = Math.sin(a) * radius;
      // Rotate around X
      const y1 = y * Math.cos(tiltX) - z * Math.sin(tiltX);
      const z1 = y * Math.sin(tiltX) + z * Math.cos(tiltX);
      // Rotate around Z
      const x2 = x * Math.cos(tiltZ) - y1 * Math.sin(tiltZ);
      const y2 = x * Math.sin(tiltZ) + y1 * Math.cos(tiltZ);
      pts.push({ x: x2, y: y2, z: z1 });
    }
    return pts;
  }

  const blueRing = buildRing(2.25, 64, 0.55, 0.32);
  const violetRing = buildRing(2.68, 72, -0.68, -0.45);

  // 3D Starfield / Neural Nebula Particles
  const particleCount = 135;
  const particles = Array.from({ length: particleCount }, (_, i) => ({
    x: (Math.random() - 0.5) * 16,
    y: (Math.random() - 0.5) * 11,
    z: (Math.random() - 0.5) * 12,
    size: 0.9 + Math.random() * 1.9,
    hue: i % 3 === 0 ? "#8B5CF6" : "#00D1FF",
    phase: Math.random() * Math.PI * 2
  }));

  function resize() {
    width = window.innerWidth;
    height = window.innerHeight;
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = Math.floor(width * dpr);
    canvas.height = Math.floor(height * dpr);
    canvas.style.width = `${width}px`;
    canvas.style.height = `${height}px`;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  function rotate3D(p, rx, ry, rz) {
    // Rotate Y
    let x = p.x * Math.cos(ry) + p.z * Math.sin(ry);
    let z = -p.x * Math.sin(ry) + p.z * Math.cos(ry);
    let y = p.y;
    // Rotate X
    const y1 = y * Math.cos(rx) - z * Math.sin(rx);
    const z1 = y * Math.sin(rx) + z * Math.cos(rx);
    // Rotate Z
    const x2 = x * Math.cos(rz) - y1 * Math.sin(rz);
    const y2 = x * Math.sin(rz) + y1 * Math.cos(rz);
    return { x: x2, y: y2, z: z1 };
  }

  function project(p, cx, cy, fov, camZ) {
    const z = p.z + camZ;
    if (z <= 0.4) return null;
    const scale = fov / z;
    return {
      x: cx + p.x * scale,
      y: cy + p.y * scale,
      scale,
      z
    };
  }

  function drawPerspectiveGrid(t, cx, cy, fov) {
    const gridY = 3.1;
    const zOffset = (t * 0.65) % 1.0;
    ctx.save();
    ctx.lineWidth = 1;

    // Horizontal receding lines
    for (let i = 1; i <= 14; i++) {
      const z = i * 0.95 - zOffset + 1.5;
      const alpha = Math.max(0, 0.22 - i * 0.014);
      const left = project({ x: -12, y: gridY, z }, cx, cy, fov, 0);
      const right = project({ x: 12, y: gridY, z }, cx, cy, fov, 0);
      if (left && right) {
        ctx.strokeStyle = `rgba(0, 209, 255, ${alpha.toFixed(3)})`;
        ctx.beginPath();
        ctx.moveTo(left.x, left.y);
        ctx.lineTo(right.x, right.y);
        ctx.stroke();
      }
    }

    // Longitudinal vanishing lines
    for (let x = -10; x <= 10; x += 2) {
      const near = project({ x, y: gridY, z: 1.6 }, cx, cy, fov, 0);
      const far = project({ x, y: gridY, z: 14.5 }, cx, cy, fov, 0);
      if (near && far) {
        const grad = ctx.createLinearGradient(near.x, near.y, far.x, far.y);
        grad.addColorStop(0, "rgba(139, 92, 246, 0.2)");
        grad.addColorStop(1, "rgba(139, 92, 246, 0)");
        ctx.strokeStyle = grad;
        ctx.beginPath();
        ctx.moveTo(near.x, near.y);
        ctx.lineTo(far.x, far.y);
        ctx.stroke();
      }
    }
    ctx.restore();
  }

  function drawRing(points, color, rx, ry, rz, cx, cy, fov, camZ, pulseIdx) {
    ctx.save();
    ctx.beginPath();
    let started = false;
    const projected = [];
    for (let i = 0; i < points.length; i++) {
      const rot = rotate3D(points[i], rx, ry, rz);
      const pr = project(rot, cx, cy, fov, camZ);
      projected.push(pr);
      if (!pr) continue;
      if (!started) {
        ctx.moveTo(pr.x, pr.y);
        started = true;
      } else {
        ctx.lineTo(pr.x, pr.y);
      }
    }
    ctx.closePath();
    ctx.strokeStyle = color;
    ctx.lineWidth = 1.35;
    ctx.shadowColor = color;
    ctx.shadowBlur = 10;
    ctx.stroke();

    // Glowing data packet orbiting along the ring
    const packet = projected[pulseIdx % projected.length];
    if (packet) {
      ctx.fillStyle = "#FFFFFF";
      ctx.shadowColor = color;
      ctx.shadowBlur = 18;
      ctx.beginPath();
      ctx.arc(packet.x, packet.y, Math.max(2.5, packet.scale * 0.032), 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();
  }

  function render() {
    ctx.clearRect(0, 0, width, height);

    pointer.x += (pointer.targetX - pointer.x) * 0.05;
    pointer.y += (pointer.targetY - pointer.y) * 0.05;

    const fov = Math.min(width, height) * 0.85;
    const camZ = 6.2 + scrollProgress * 1.4;
    // Anchor the 3D crystal slightly to the right on wide viewports for hero balance
    const anchorX = width > 980 ? width * 0.68 : width * 0.5;
    const anchorY = height * 0.44 - scrollProgress * height * 0.12;

    // 1. Perspective Grid
    drawPerspectiveGrid(time, width * 0.5 + pointer.x * 40, height * 0.54, fov);

    // 2. 3D Starfield & Constellation Lines
    const projectedParticles = [];
    for (let i = 0; i < particles.length; i++) {
      const pt = particles[i];
      const rot = rotate3D(pt, pointer.y * 0.22 + time * 0.03, pointer.x * 0.25 + time * 0.04, 0);
      const pr = project(rot, width * 0.5, height * 0.5, fov, 8.5);
      if (!pr) continue;
      projectedParticles.push({ ...pr, hue: pt.hue, size: pt.size, phase: pt.phase });
    }

    ctx.save();
    for (let i = 0; i < projectedParticles.length; i++) {
      const a = projectedParticles[i];
      const twinkle = 0.45 + 0.55 * Math.sin(time * 2.1 + a.phase);
      ctx.fillStyle = a.hue;
      ctx.globalAlpha = Math.min(0.85, (a.scale / 110) * twinkle);
      ctx.beginPath();
      ctx.arc(a.x, a.y, Math.max(0.8, a.size * (a.scale / 105)), 0, Math.PI * 2);
      ctx.fill();

      // Subtle constellation link to nearby particles
      for (let j = i + 1; j < Math.min(i + 8, projectedParticles.length); j++) {
        const b = projectedParticles[j];
        const dist = Math.hypot(a.x - b.x, a.y - b.y);
        if (dist < 115) {
          ctx.strokeStyle = a.hue;
          ctx.globalAlpha = (1 - dist / 115) * 0.13;
          ctx.lineWidth = 0.8;
          ctx.beginPath();
          ctx.moveTo(a.x, a.y);
          ctx.lineTo(b.x, b.y);
          ctx.stroke();
        }
      }
    }
    ctx.restore();

    // 3. Ambient volumetric glow behind the 3D crystal
    const halo = ctx.createRadialGradient(anchorX, anchorY, 10, anchorX, anchorY, Math.min(width, height) * 0.34);
    halo.addColorStop(0, "rgba(0, 209, 255, 0.16)");
    halo.addColorStop(0.5, "rgba(139, 92, 246, 0.09)");
    halo.addColorStop(1, "rgba(5, 7, 12, 0)");
    ctx.fillStyle = halo;
    ctx.beginPath();
    ctx.arc(anchorX, anchorY, Math.min(width, height) * 0.34, 0, Math.PI * 2);
    ctx.fill();

    // 4. Dual Neon Orbital Rings
    const rx = time * 0.32 + pointer.y * 0.55 + scrollProgress * 0.9;
    const ry = time * 0.48 + pointer.x * 0.65;
    drawRing(blueRing, "rgba(0, 209, 255, 0.48)", rx, ry, time * 0.14, anchorX, anchorY, fov, camZ, Math.floor(time * 24));
    drawRing(violetRing, "rgba(139, 92, 246, 0.44)", -rx * 0.75, -ry * 0.85, -time * 0.12, anchorX, anchorY, fov, camZ, Math.floor(time * 18));

    // 5. Rotating 3D Crystalline Core (Icosahedron)
    const coreVerts = rawVerts.map((v) => {
      const rot = rotate3D(v, rx * 0.9, ry * 1.1, time * 0.22);
      return project(rot, anchorX, anchorY, fov, camZ);
    });

    ctx.save();
    for (let i = 0; i < icoEdges.length; i++) {
      const [aIdx, bIdx] = icoEdges[i];
      const a = coreVerts[aIdx];
      const b = coreVerts[bIdx];
      if (!a || !b) continue;
      const depthAlpha = Math.max(0.15, Math.min(0.85, 1.35 - ((a.z + b.z) * 0.5) / 10));
      ctx.strokeStyle = i % 2 === 0
        ? `rgba(0, 209, 255, ${depthAlpha.toFixed(2)})`
        : `rgba(139, 92, 246, ${depthAlpha.toFixed(2)})`;
      ctx.lineWidth = 1.25;
      ctx.beginPath();
      ctx.moveTo(a.x, a.y);
      ctx.lineTo(b.x, b.y);
      ctx.stroke();
    }

    // Glowing vertices on core
    for (let i = 0; i < coreVerts.length; i++) {
      const v = coreVerts[i];
      if (!v) continue;
      ctx.fillStyle = i % 2 === 0 ? "#00D1FF" : "#C4B5FD";
      ctx.shadowColor = i % 2 === 0 ? "#00D1FF" : "#8B5CF6";
      ctx.shadowBlur = 10;
      ctx.beginPath();
      ctx.arc(v.x, v.y, Math.max(2, v.scale * 0.028), 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.restore();

    if (!prefersReduced) {
      time += 0.012;
      animId = requestAnimationFrame(render);
    }
  }

  window.addEventListener("resize", resize);
  window.addEventListener("pointermove", (e) => {
    pointer.targetX = (e.clientX / window.innerWidth - 0.5) * 2;
    pointer.targetY = (e.clientY / window.innerHeight - 0.5) * 2;
  }, { passive: true });

  window.addEventListener("scroll", () => {
    const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    scrollProgress = Math.min(1, Math.max(0, window.scrollY / maxScroll));
  }, { passive: true });

  document.addEventListener("visibilitychange", () => {
    if (document.hidden) {
      cancelAnimationFrame(animId);
    } else if (!prefersReduced) {
      animId = requestAnimationFrame(render);
    }
  });

  resize();
  render();
})();
