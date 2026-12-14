/**
 * The Snap Studio-Z — Shared Studio Catalog & Hardware Telemetry Engine
 * Exact 1:1 parity with the Snap Studio Android app (StudioCatalog.kt).
 */

export const GEN_TITANS = [
  {
    id: "adobe",
    name: "Adobe",
    tagline: "Commercial 8K Studio",
    model: "SDXL Commercial",
    sampler: "DPM++ 2M SDE Karras",
    steps: 35,
    cfgScale: 7.5,
    lora: "Studio Rim +0.8",
    vae: "ClearVAE",
    clipSkip: 1,
    accent: "#00D1FF",
    greeting: "Adobe Logic Active. 6-Node Commercial Pipeline mounted — specular highlights and shadow roll-off calibrated.",
    nodes: [
      { id: "01", name: "Studio_Prompt_Enhancer", role: "Gen Sir Semantic Rewrite", vram: "0.4 GB" },
      { id: "02", name: "Adobe_Checkpoint_Loader", role: "SDXL Commercial Weights", vram: "3.2 GB" },
      { id: "03", name: "Precision_Sampler", role: "DPM++ 2M SDE Karras", vram: "2.1 GB" },
      { id: "04", name: "Contrast_Control", role: "Commercial S-Curve Tone", vram: "0.5 GB" },
      { id: "05", name: "Detail_Elegance", role: "ClearVAE Micro-Sharpen", vram: "0.9 GB" },
      { id: "06", name: "Safe_Guard_Export", role: "PNG Chunk + Firestore", vram: "0.1 GB" }
    ]
  },
  {
    id: "nano_banana",
    name: "Nano Banana",
    tagline: "Pop-Futurism Neon",
    model: "Gemini Nano Pipeline",
    sampler: "Adaptive Turbo",
    steps: 25,
    cfgScale: 9.0,
    lora: "Vibrant Pop +1.0",
    vae: "NeonVAE",
    clipSkip: 1,
    accent: "#00D1FF",
    greeting: "Nano Banana Pipeline mounted — high-chroma iridescence and rapid turbo composition active."
  },
  {
    id: "gpt_image",
    name: "GPT Image",
    tagline: "Editorial & Copy Lock",
    model: "Diffusion Hybrid XL",
    sampler: "Euler a",
    steps: 30,
    cfgScale: 7.0,
    lora: "Typography Lock",
    vae: "ClearVAE",
    clipSkip: 2,
    accent: "#38BDF8",
    greeting: "GPT Image Logic active — layout hierarchy and clean in-frame typography adherence enabled."
  },
  {
    id: "qwen",
    name: "Qwen",
    tagline: "Cinematic Anamorphic",
    model: "Qwen-VL Render",
    sampler: "UniPC",
    steps: 32,
    cfgScale: 6.5,
    lora: "Anamorphic +0.7",
    vae: "FilmVAE",
    clipSkip: 1,
    accent: "#60A5FA",
    greeting: "Qwen Cinematic Logic active — wide anamorphic depth and filmic dynamic range engaged."
  },
  {
    id: "grok",
    name: "Grok",
    tagline: "High-Contrast Sci-Fi",
    model: "Aurora Hyper-SD",
    sampler: "DPM++ SDE",
    steps: 28,
    cfgScale: 8.0,
    lora: "Cyber Chrome +0.9",
    vae: "ClearVAE",
    clipSkip: 1,
    accent: "#00D1FF",
    greeting: "Grok Hyper-Contrast Pipeline mounted — crisp chrome reflections and stark atmospheric contrast ready."
  },
  {
    id: "flux_pro",
    name: "Flux Pro",
    tagline: "Photoreal Flow-Match",
    model: "Flux.1 Dev Quant",
    sampler: "Euler Flow",
    steps: 24,
    cfgScale: 3.5,
    lora: "Natural Skin +0.6",
    vae: "FluxVAE",
    clipSkip: 1,
    accent: "#22D3EE",
    greeting: "Flux Pro active — low CFG (3.5) flow-matching preserves natural optics without oversaturation."
  },
  {
    id: "midjourney",
    name: "Midjourney",
    tagline: "Editorial Art Direction",
    model: "Artistic XL v6",
    sampler: "DPM++ 2M Karras",
    steps: 40,
    cfgScale: 7.0,
    lora: "Painterly Rim +0.8",
    vae: "ColorRichVAE",
    clipSkip: 2,
    accent: "#818CF8",
    greeting: "Editorial Art Direction active — volumetric rim lighting and painterly color harmony configured."
  },
  {
    id: "sdxl_core",
    name: "SDXL Core",
    tagline: "Pure Manual Control",
    model: "SDXL Base 1.0",
    sampler: "DDIM",
    steps: 38,
    cfgScale: 7.5,
    lora: "None (Pure)",
    vae: "SDXL VAE FP16",
    clipSkip: 1,
    accent: "#94A3B8",
    greeting: "SDXL Base 1.0 Core mounted — full manual override unlocked across all 10 studio dropdowns."
  },
  {
    id: "anime_studio",
    name: "Anime Studio",
    tagline: "Cel-Shaded Precision",
    model: "Illustrious XL",
    sampler: "Euler a",
    steps: 28,
    cfgScale: 6.0,
    lora: "Lineart Crisp +0.9",
    vae: "AnimeVAE",
    clipSkip: 2,
    accent: "#A78BFA",
    greeting: "Anime Studio Logic active — Clip Skip 2 and crisp cel-linework guidance engaged."
  },
  {
    id: "architectural",
    name: "Architectural",
    tagline: "Ortho & Glass Raytrace",
    model: "ArchViz Pro XL",
    sampler: "DPM++ 3M SDE",
    steps: 42,
    cfgScale: 7.2,
    lora: "Glass Raytrace +0.8",
    vae: "ClearVAE",
    clipSkip: 1,
    accent: "#34D399",
    greeting: "Architectural Viz Pipeline active — strict orthographic lines and glass reflection fidelity locked."
  }
];

export const EDIT_TITANS = [
  { id: "photoshop", name: "Photoshop", tagline: "Soft-Edge Inpaint", mode: "Inpaint", denoising: 0.45, faceRestore: "CodeFormer", edgeDetect: "Off", featherPx: 12, greeting: "Editor Sir: Photoshop soft-edge masking logic active (12px feather, 0.45 denoise)." },
  { id: "corel_draw", name: "Corel Draw", tagline: "Vector Cleanup", mode: "Inpaint", denoising: 0.35, faceRestore: "Off", edgeDetect: "Canny Vector", featherPx: 2, greeting: "Editor Sir: Corel Draw Canny Vector guidance active — hard contours locked." },
  { id: "lightroom", name: "Lightroom", tagline: "HDR Relight", mode: "Relight", denoising: 0.25, faceRestore: "Off", edgeDetect: "Depth Map", featherPx: 24, greeting: "Editor Sir: Lightroom tone & relight pass configured — 0.25 denoise preserves original geometry." },
  { id: "affinity", name: "Affinity", tagline: "Layer Composite", mode: "Inpaint", denoising: 0.50, faceRestore: "GFPGAN", edgeDetect: "SoftEdge", featherPx: 10, greeting: "Editor Sir: Affinity layer composite blending calibrated for realistic contact shadows." },
  { id: "capture_one", name: "Capture One", tagline: "Studio Portrait", mode: "Inpaint", denoising: 0.32, faceRestore: "CodeFormer", edgeDetect: "Off", featherPx: 16, greeting: "Editor Sir: Capture One skin-safe portrait preservation active." },
  { id: "topaz_ai", name: "Topaz AI", tagline: "4x Upscale", mode: "Upscale 4x", denoising: 0.28, faceRestore: "CodeFormer", edgeDetect: "Tile Detail", featherPx: 8, greeting: "Editor Sir: Topaz AI tiled 4K upscaler mounted with --xformers memory slicing." },
  { id: "illustrator", name: "Illustrator", tagline: "Flat Brand Vector", mode: "Inpaint", denoising: 0.40, faceRestore: "Off", edgeDetect: "Lineart", featherPx: 4, greeting: "Editor Sir: Illustrator flat-vector geometry lock enabled." },
  { id: "gimp_pro", name: "GIMP Pro", tagline: "Backdrop Replace", mode: "Outpaint", denoising: 0.78, faceRestore: "GFPGAN", edgeDetect: "Depth Map", featherPx: 8, greeting: "Editor Sir: Backdrop replacement preset active — 0.78 denoise seamlessly swaps environments." },
  { id: "clip_studio", name: "Clip Studio", tagline: "Ink & Screen", mode: "Inpaint", denoising: 0.42, faceRestore: "Off", edgeDetect: "Lineart", featherPx: 3, greeting: "Editor Sir: Clip Studio ink-preserving refinement ready." },
  { id: "davinci_still", name: "DaVinci Still", tagline: "Filmic Rec.709", mode: "Relight", denoising: 0.30, faceRestore: "Off", edgeDetect: "Depth Map", featherPx: 20, greeting: "Editor Sir: DaVinci cinema color pass engaged with subtle highlight halation." }
];

export const DROPDOWN_OPTIONS = {
  models: [
    "SDXL Commercial", "Gemini Nano Pipeline", "Diffusion Hybrid XL",
    "Qwen-VL Render", "Aurora Hyper-SD", "Flux.1 Dev Quant",
    "Artistic XL v6", "SDXL Base 1.0", "Illustrious XL", "ArchViz Pro XL"
  ],
  samplers: [
    "DPM++ 2M SDE Karras", "Adaptive Turbo", "Euler a", "UniPC",
    "DPM++ SDE", "Euler Flow", "DPM++ 2M Karras", "DDIM", "DPM++ 3M SDE"
  ],
  steps: [20, 24, 25, 28, 30, 32, 35, 38, 40, 42, 50, 60, 75],
  cfgScales: [3.5, 5.0, 6.0, 6.5, 7.0, 7.2, 7.5, 8.0, 9.0, 11.0, 14.0, 18.0, 22.0],
  aspectRatios: ["1:1", "16:9", "9:16", "4:5", "3:4", "21:9"],
  resolutions: ["1K", "2K", "4K"],
  loras: [
    "Studio Rim +0.8", "Vibrant Pop +1.0", "Typography Lock",
    "Anamorphic +0.7", "Cyber Chrome +0.9", "Natural Skin +0.6",
    "Painterly Rim +0.8", "None (Pure)", "Lineart Crisp +0.9", "Glass Raytrace +0.8"
  ],
  vaes: ["ClearVAE", "NeonVAE", "FilmVAE", "FluxVAE", "ColorRichVAE", "SDXL VAE FP16", "AnimeVAE"],
  clipSkips: [1, 2, 3],
  seedModes: ["Random (-1)", "Pin Current", "Increment (+1)"],
  editModes: ["Inpaint", "Outpaint", "Smart-Select", "Relight", "Upscale 4x"],
  denoisingSteps: [0.20, 0.25, 0.28, 0.30, 0.32, 0.35, 0.40, 0.45, 0.50, 0.65, 0.75, 0.85],
  faceRestores: ["CodeFormer", "GFPGAN", "Off"],
  edgeDetections: ["Off", "Canny Vector", "Depth Map", "SoftEdge", "Lineart", "Tile Detail"],
  featherOptions: [0, 2, 4, 8, 10, 12, 16, 20, 24, 32]
};

export function computeGuardianTelemetry({ genParams, editParams, activeTab, xformers, medvram }) {
  const resCost = genParams.resolution === "4K" ? 6.8 : genParams.resolution === "2K" ? 3.4 : 1.2;
  const stepsCost = (genParams.steps / 60) * 1.9;
  const editCost = activeTab === "edit" ? 1.1 + (editParams.mode === "Upscale 4x" ? 2.4 : 0) : 0;

  let used = 3.1 + resCost + stepsCost + editCost;
  if (xformers) used -= 1.15;
  if (medvram) used -= 1.45;
  used = Math.max(1.8, Math.min(11.9, used));

  const total = 12.0;
  if (used >= 9.0) {
    return {
      vramUsedGb: used,
      vramTotalGb: total,
      tier: "API_HANDOFF",
      color: "#EF4444",
      headline: "API HANDOFF • ZERO-OOM",
      recommendation: "Local VRAM ceiling approached. Guardian AI automatically routes heavy tensor operations through App Check-protected Firebase AI Logic to prevent CUDA OOM / NaN crashes."
    };
  }
  if (used >= 6.6) {
    return {
      vramUsedGb: used,
      vramTotalGb: total,
      tier: "HIGH_LOAD",
      color: "#F59E0B",
      headline: "HIGH LOAD • GUARD ACTIVE",
      recommendation: "Elevated tensor load detected. Keep --xformers and --medvram enabled or drop steps <= 50 for optimal responsiveness."
    };
  }
  return {
    vramUsedGb: used,
    vramTotalGb: total,
    tier: "SAFE_LOCAL",
    color: "#10B981",
    headline: "SAFE LOCAL • OPTIMAL",
    recommendation: "Hardware envelope healthy. Local precision controls & cloud Firebase AI Logic synced with zero memory pressure."
  };
}

/**
 * Generates a high-res Dark Galaxy procedural studio blueprint artwork on an HTML Canvas
 * so every synthesized creation has a crisp, unique visual + exportable PNG with embedded metadata.
 */
export function renderStudioBlueprintDataUrl({ title, styleTitan, prompt, seed, resolution, sampler, cfgScale, steps, previewKey = "adobe" }) {
  const canvas = document.createElement("canvas");
  canvas.width = 1024;
  canvas.height = 1024;
  const ctx = canvas.getContext("2d");

  const palettes = {
    adobe: ["#070B14", "#0D1A2D", "#00D1FF", "#38BDF8"],
    nano: ["#0D081C", "#1F113B", "#8B5CF6", "#00D1FF"],
    edit: ["#08131A", "#132238", "#10B981", "#8B5CF6"]
  };
  const [c0, c1, accent1, accent2] = palettes[previewKey] || palettes.adobe;

  // Deterministic pseudo-random from seed
  let s = Math.abs(Number(seed) || 42019283) % 2147483647;
  const rand = () => {
    s = (s * 16807) % 2147483647;
    return (s - 1) / 2147483646;
  };

  // Base Dark Galaxy gradient
  const bg = ctx.createLinearGradient(0, 0, 1024, 1024);
  bg.addColorStop(0, c0);
  bg.addColorStop(1, c1);
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, 1024, 1024);

  // Subtle architectural grid
  ctx.strokeStyle = "rgba(148, 163, 184, 0.08)";
  ctx.lineWidth = 1;
  for (let i = 0; i <= 1024; i += 48) {
    ctx.beginPath();
    ctx.moveTo(i, 0);
    ctx.lineTo(i, 1024);
    ctx.stroke();
    ctx.beginPath();
    ctx.moveTo(0, i);
    ctx.lineTo(1024, i);
    ctx.stroke();
  }

  // Volumetric studio orbs
  for (let i = 0; i < 4; i++) {
    const gx = 180 + rand() * 660;
    const gy = 180 + rand() * 540;
    const gr = 180 + rand() * 240;
    const grad = ctx.createRadialGradient(gx, gy, 10, gx, gy, gr);
    grad.addColorStop(0, i % 2 === 0 ? `${accent1}55` : `${accent2}44`);
    grad.addColorStop(1, "transparent");
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.arc(gx, gy, gr, 0, Math.PI * 2);
    ctx.fill();
  }

  // Central crystalline 3D lens/geometry emblem
  const cx = 512;
  const cy = 435;
  ctx.save();
  ctx.translate(cx, cy);
  for (let r = 240; r >= 70; r -= 42) {
    ctx.beginPath();
    const sides = 6;
    const rot = rand() * 0.5 + r * 0.004;
    for (let k = 0; k <= sides; k++) {
      const a = rot + (k / sides) * Math.PI * 2;
      const px = Math.cos(a) * r;
      const py = Math.sin(a) * r;
      if (k === 0) ctx.moveTo(px, py);
      else ctx.lineTo(px, py);
    }
    ctx.strokeStyle = r % 84 === 0 ? accent1 : accent2;
    ctx.globalAlpha = 0.55;
    ctx.lineWidth = 2.5;
    ctx.shadowColor = accent1;
    ctx.shadowBlur = 18;
    ctx.stroke();
  }
  ctx.restore();

  // Bottom HUD Metadata Plate
  const plateGrad = ctx.createLinearGradient(0, 680, 0, 1024);
  plateGrad.addColorStop(0, "rgba(7, 10, 16, 0)");
  plateGrad.addColorStop(0.35, "rgba(7, 10, 16, 0.88)");
  plateGrad.addColorStop(1, "rgba(5, 7, 12, 0.98)");
  ctx.fillStyle = plateGrad;
  ctx.fillRect(0, 680, 1024, 344);

  ctx.fillStyle = accent1;
  ctx.font = "700 22px monospace";
  ctx.fillText(`THE SNAP STUDIO-Z  •  ${String(styleTitan || "ADOBE").toUpperCase()} PIPELINE`, 54, 785);

  ctx.fillStyle = "#F8FAFC";
  ctx.font = "700 44px sans-serif";
  ctx.fillText((title || "Studio Blueprint").slice(0, 34), 54, 845);

  ctx.fillStyle = "#94A3B8";
  ctx.font = "400 23px sans-serif";
  const cleanPrompt = (prompt || "").replace(/\s+/g, " ");
  ctx.fillText(cleanPrompt.slice(0, 68) + (cleanPrompt.length > 68 ? "…" : ""), 54, 895);

  ctx.fillStyle = "#64748B";
  ctx.font = "600 20px monospace";
  ctx.fillText(`SEED ${seed}  |  ${sampler}  |  ${steps} STEPS  |  CFG ${cfgScale}  |  ${resolution}`, 54, 956);

  return canvas.toDataURL("image/png");
}
