/**
 * The Snap Studio-Z — Live Grok-Style Dark Galaxy Web Application Controller
 * Full-featured cross-platform creative studio powered by Firebase Auth (Google/GitHub/MS),
 * Cloud Firestore real-time sync, Firebase AI Logic (Spark tier), interactive HTML5 masking,
 * binary PNG metadata chunk restore, and live streaming Gen Sir / Editor Sir agents.
 */
import { inject } from "https://cdn.jsdelivr.net/npm/@vercel/analytics@1.4.1/dist/index.mjs";
import {
  GEN_TITANS,
  EDIT_TITANS,
  DROPDOWN_OPTIONS,
  computeGuardianTelemetry,
  renderStudioBlueprintDataUrl
} from "./studio-data.js";
import { embedMetadataInPng, extractMetadataFromPngFile } from "./png-meta.js";
import {
  subscribeAuth,
  signInWithProvider,
  signOutUser,
  ensureUserProfile,
  subscribeUserAssets,
  saveCloudAsset,
  deleteCloudAsset,
  enhancePromptWithAI,
  synthesizeGenBlueprintWithAI,
  synthesizeEditPlanWithAI,
  analyzeImageWithAI,
  runGuardianAuditWithAI,
  streamAgentChatWithAI,
  isAppCheckActive,
  isFirebaseConfigured
} from "./firebase-client.js";

// Initialize Vercel Web Analytics
inject();

// -----------------------------------------------------------------------------
// APPLICATION STATE
// -----------------------------------------------------------------------------
const state = {
  user: null,
  unsubscribeAssets: null,
  activeView: "gen",
  hubCategory: "ALL",
  hubSearch: "",
  assets: [],
  localAssets: [],
  inspectingAsset: null,

  // Img-Gen State
  activeGenTitan: GEN_TITANS[0],
  genParams: {
    model: GEN_TITANS[0].model,
    sampler: GEN_TITANS[0].sampler,
    steps: GEN_TITANS[0].steps,
    cfgScale: GEN_TITANS[0].cfgScale,
    aspectRatio: "1:1",
    resolution: "2K",
    lora: GEN_TITANS[0].lora,
    vae: GEN_TITANS[0].vae,
    clipSkip: GEN_TITANS[0].clipSkip,
    seedMode: "Pin Current",
    seed: 84729104
  },
  isNodeGraphVisible: true,
  isGenerating: false,
  latestGenPreviewUrl: "",
  latestGenMeta: {},

  // Img-Edit State
  activeEditorTitan: EDIT_TITANS[0],
  editParams: {
    mode: EDIT_TITANS[0].mode,
    denoising: EDIT_TITANS[0].denoising,
    faceRestore: EDIT_TITANS[0].faceRestore,
    edgeDetect: EDIT_TITANS[0].edgeDetect,
    featherPx: EDIT_TITANS[0].featherPx
  },
  editSourceTitle: "Cinema Prime Lens — Adobe Pipeline",
  editImageObj: null,
  brushSize: 26,
  maskStrokes: [],
  isRefining: false,

  // Guardian Hardware State
  xformers: true,
  medvram: false,
  hardwareProbe: "",

  // Agent Drawer State
  activeAgent: "GEN_SIR",
  isAgentTyping: false,
  genMessages: [
    {
      isUser: false,
      text: "Gen Sir online via Firebase AI Logic (Spark tier). Click any Style Titan or ask me to engineer lighting, camera optics, or audit CFG settings.",
      actionLabel: "Inject Studio Lighting",
      actionPayload: "APPEND_LIGHTING"
    }
  ],
  editorMessages: [
    {
      isUser: false,
      text: "Editor Sir standing by. Paint a soft-edge violet mask or tap Smart-Select, then tell me what to refine for automatic denoising & edge guidance.",
      actionLabel: "Apply 0.45 Denoise",
      actionPayload: "SET_DENOISE_0_45"
    }
  ]
};

// -----------------------------------------------------------------------------
// DOM HELPERS & TOAST
// -----------------------------------------------------------------------------
const $ = (id) => document.getElementById(id);

let toastTimer = null;
function showToast(msg) {
  const el = $("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.remove("show"), 3200);
}

function showBanner(id, message) {
  const el = $(id);
  if (!el) return;
  if (message) {
    el.textContent = message;
    el.classList.add("show");
  } else {
    el.textContent = "";
    el.classList.remove("show");
  }
}

function escapeHtml(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

// -----------------------------------------------------------------------------
// VIEW NAVIGATION & RESPONSIVE DRAWERS
// -----------------------------------------------------------------------------
const VIEW_TITLES = {
  gen: "Img-Gen Studio",
  edit: "Img-Edit Canvas",
  hub: "Asset Hub (Cloud Firestore)",
  guardian: "Guardian AI & Multimodal Lab",
  ecosystem: "Snap Studio-Z Ecosystem"
};

function switchView(viewName) {
  state.activeView = viewName;
  document.querySelectorAll(".view-panel").forEach((p) => {
    p.classList.toggle("active", p.id === `view-${viewName}`);
  });
  document.querySelectorAll(".nav-btn[data-view]").forEach((b) => {
    b.classList.toggle("active", b.getAttribute("data-view") === viewName);
  });
  if ($("topbarTitle")) $("topbarTitle").textContent = VIEW_TITLES[viewName] || "Snap Studio-Z";
  $("sidebar")?.classList.remove("open");

  if (viewName === "edit") {
    requestAnimationFrame(() => {
      resizeEditCanvases();
      redrawEditCanvas();
    });
    setActiveAgent("EDITOR_SIR");
  } else if (viewName === "gen") {
    setActiveAgent("GEN_SIR");
  }
  updateTopbarChips();
  updateTelemetryUI();
}

function updateTopbarChips() {
  const chip = $("topbarTitanChip");
  if (!chip) return;
  if (state.activeView === "edit") {
    chip.className = "status-chip violet";
    chip.textContent = `${state.activeEditorTitan.name.toUpperCase()} • ${state.editParams.mode.toUpperCase()}`;
  } else {
    chip.className = "status-chip";
    chip.textContent = `${state.activeGenTitan.name.toUpperCase()} • ${state.genParams.resolution}`;
  }
}

// -----------------------------------------------------------------------------
// FIREBASE AUTH & REAL-TIME CLOUD FIRESTORE SYNC
// -----------------------------------------------------------------------------
function initFirebaseListeners() {
  subscribeAuth(async (user) => {
    state.user = user;
    if (state.unsubscribeAssets) {
      state.unsubscribeAssets();
      state.unsubscribeAssets = null;
    }

    updateAccountUI();

    if (user) {
      $("authModal")?.classList.remove("open");
      if ($("topbarCloudText")) $("topbarCloudText").textContent = "Firestore Sync Live";
      try {
        await ensureUserProfile(user, state.activeGenTitan.name);
      } catch (e) {
        console.warn("Profile ensure warning:", e);
      }
      state.unsubscribeAssets = subscribeUserAssets(
        user.uid,
        (items) => {
          state.assets = items;
          showBanner("hubErrorBanner", null);
          renderAssetHub();
        },
        (err) => {
          showBanner("hubErrorBanner", `Cloud Firestore sync error: ${err.message}`);
        }
      );
      showToast(`Signed in as ${user.displayName || user.email || "Creator"} • Cloud Sync active`);
    } else {
      state.assets = [];
      if ($("topbarCloudText")) {
        $("topbarCloudText").textContent = !isFirebaseConfigured()
          ? "Set FIREBASE_API_KEY in Vercel"
          : isAppCheckActive()
            ? "Firebase AI + App Check"
            : "Firebase AI Ready";
      }
      renderAssetHub();
    }
  });
}

function updateAccountUI() {
  const avatar = $("accountAvatar");
  const name = $("accountName");
  const sub = $("accountSub");
  const btn = $("authActionBtn");

  if (state.user) {
    const label = state.user.displayName || state.user.email || "Snap Creator";
    if (avatar) {
      avatar.innerHTML = state.user.photoURL
        ? `<img src="${escapeHtml(state.user.photoURL)}" alt="User avatar" />`
        : escapeHtml(label.charAt(0).toUpperCase());
    }
    if (name) name.textContent = label;
    if (sub) sub.textContent = "Cloud Sync • snap-studio-8a56a";
    if (btn) {
      btn.textContent = "Sign Out";
      btn.className = "btn btn-ghost btn-sm";
    }
  } else {
    if (avatar) avatar.textContent = "Z";
    if (name) name.textContent = "Guest Workspace";
    if (sub) sub.textContent = "Sign in to sync with Android";
    if (btn) {
      btn.textContent = "Sign in (Google / GitHub / MS)";
      btn.className = "btn btn-primary btn-sm";
    }
  }
}

// -----------------------------------------------------------------------------
// GUARDIAN TELEMETRY & BROWSER HARDWARE PROBE
// -----------------------------------------------------------------------------
function probeBrowserHardware() {
  let gpu = "WebGL Hardware Accelerated";
  try {
    const c = document.createElement("canvas");
    const gl = c.getContext("webgl") || c.getContext("experimental-webgl");
    if (gl) {
      const ext = gl.getExtension("WEBGL_debug_renderer_info");
      if (ext) {
        gpu = gl.getParameter(ext.UNMASKED_RENDERER_WEBGL) || gpu;
      }
    }
  } catch {
    // ignore
  }
  const mem = navigator.deviceMemory ? `${navigator.deviceMemory} GB System RAM` : "System RAM Protected";
  const cores = navigator.hardwareConcurrency ? `${navigator.hardwareConcurrency} Logical Cores` : "Multi-core CPU";
  state.hardwareProbe = `GPU: ${gpu}\nCompute: ${cores} • ${mem}\nApp Check: ${isAppCheckActive() ? "Active (reCAPTCHA v3)" : "Standard"}`;
  if ($("hardwareProbeText")) $("hardwareProbeText").textContent = state.hardwareProbe;
}

function updateTelemetryUI() {
  const t = computeGuardianTelemetry({
    genParams: state.genParams,
    editParams: state.editParams,
    activeTab: state.activeView,
    xformers: state.xformers,
    medvram: state.medvram
  });
  const pct = `${Math.min(100, (t.vramUsedGb / t.vramTotalGb) * 100).toFixed(1)}%`;

  // Sidebar widget
  if ($("sideVramStatus")) {
    $("sideVramStatus").textContent = `GUARDIAN • ${t.tier === "SAFE_LOCAL" ? "SAFE" : t.tier === "HIGH_LOAD" ? "HIGH" : "API"}`;
    $("sideVramStatus").style.color = t.color;
  }
  if ($("sideVramVal")) $("sideVramVal").textContent = `${t.vramUsedGb.toFixed(1)}/${t.vramTotalGb}GB`;
  if ($("sideVramFill")) {
    $("sideVramFill").style.width = pct;
    $("sideVramFill").style.background = t.color;
  }
  if ($("sidebarGuardian")) $("sidebarGuardian").style.borderColor = `${t.color}77`;

  // Lab view
  if ($("labTierChip")) {
    $("labTierChip").textContent = t.tier.replace("_", " ");
    $("labTierChip").style.color = t.color;
    $("labTierChip").style.borderColor = `${t.color}88`;
  }
  if ($("labVramHeadline")) {
    $("labVramHeadline").textContent = t.headline;
    $("labVramHeadline").style.color = t.color;
  }
  if ($("labVramNumbers")) $("labVramNumbers").textContent = `${t.vramUsedGb.toFixed(1)} / ${t.vramTotalGb.toFixed(1)} GB`;
  if ($("labVramFill")) {
    $("labVramFill").style.width = pct;
    $("labVramFill").style.background = t.color;
  }
  if ($("labVramRec")) $("labVramRec").textContent = t.recommendation;

  // Gen Sir conflict check
  let conflict = null;
  if (state.activeGenTitan.id === "adobe" && state.genParams.cfgScale >= 18) {
    conflict = `Gen Sir Conflict Alert: CFG ${state.genParams.cfgScale} causes oversaturation in Adobe mode. Recommended: 6.5–8.5.`;
  } else if (state.genParams.steps > 50) {
    conflict = `Guardian Alert: ${state.genParams.steps} steps elevates VRAM pressure. Consider <= 50 steps or API Handoff.`;
  }
  showBanner("genConflictBanner", conflict);
  if ($("activeModelSummary")) {
    $("activeModelSummary").textContent = `${state.genParams.model} • ${state.genParams.steps} Steps • CFG ${state.genParams.cfgScale} • ${state.genParams.resolution} • Seed ${state.genParams.seed}`;
  }
  return t;
}

// -----------------------------------------------------------------------------
// IMG-GEN: 10 TITANS, 10 DROPDOWNS, 6-NODE PIPELINE & LIVE SYNTHESIS
// -----------------------------------------------------------------------------
function getNodesForTitan(titan) {
  if (titan.nodes) return titan.nodes;
  return [
    { id: "01", name: "Prompt_Synthesizer", role: "Gen Sir Semantics", vram: "0.4 GB" },
    { id: "02", name: `${titan.name.replace(/\s+/g, "_")}_Loader`, role: titan.model, vram: "3.0 GB" },
    { id: "03", name: "Latent_Sampler", role: titan.sampler, vram: "2.0 GB" },
    { id: "04", name: "LoRA_Conditioner", role: titan.lora, vram: "0.6 GB" },
    { id: "05", name: "VAE_Decoder", role: titan.vae, vram: "0.9 GB" },
    { id: "06", name: "PNG_Cloud_Export", role: "Firestore + Meta", vram: "0.1 GB" }
  ];
}

function renderGenNodes(activeIdx = -1, completedUpTo = -1) {
  const nodes = getNodesForTitan(state.activeGenTitan);
  if ($("nodeGraphTitle")) {
    $("nodeGraphTitle").textContent = `${state.activeGenTitan.name} Visual Workflow Pipeline (6 Nodes)`;
  }
  const grid = $("genNodesGrid");
  if (!grid) return;
  grid.innerHTML = nodes
    .map((n, idx) => {
      const cls = idx === activeIdx ? "running" : idx <= completedUpTo ? "done" : "";
      return `
        <div class="node-box ${cls}">
          <div class="node-id">NODE ${n.id} • ${n.vram}</div>
          <div class="node-title">${escapeHtml(n.name)}</div>
          <div class="node-sub">${escapeHtml(n.role)}</div>
        </div>
      `;
    })
    .join("");
}

function renderGenTitans() {
  const grid = $("genTitansGrid");
  if (!grid) return;
  grid.innerHTML = GEN_TITANS.map(
    (t) => `
    <button type="button" class="titan-card ${t.id === state.activeGenTitan.id ? "active" : ""}" data-gen-titan="${t.id}">
      <div class="titan-card-name">${escapeHtml(t.name)}</div>
      <div class="titan-card-sub">${escapeHtml(t.tagline)}</div>
    </button>
  `
  ).join("");

  grid.querySelectorAll("[data-gen-titan]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const titan = GEN_TITANS.find((x) => x.id === btn.getAttribute("data-gen-titan"));
      if (!titan) return;
      state.activeGenTitan = titan;
      state.genParams = {
        ...state.genParams,
        model: titan.model,
        sampler: titan.sampler,
        steps: titan.steps,
        cfgScale: titan.cfgScale,
        lora: titan.lora,
        vae: titan.vae,
        clipSkip: titan.clipSkip
      };
      renderGenTitans();
      renderGenDropdowns();
      renderGenNodes();
      updateTopbarChips();
      updateTelemetryUI();
      pushAgentMessage("GEN_SIR", { isUser: false, text: titan.greeting });
      showToast(`${titan.name} workflow preset mounted`);
    });
  });
}

function renderGenDropdowns() {
  const grid = $("genDropdownsGrid");
  if (!grid) return;
  const p = state.genParams;
  const fields = [
    { key: "model", label: "01 Model", options: DROPDOWN_OPTIONS.models, value: p.model },
    { key: "sampler", label: "02 Sampler", options: DROPDOWN_OPTIONS.samplers, value: p.sampler },
    { key: "steps", label: "03 Steps", options: DROPDOWN_OPTIONS.steps, value: p.steps, isNum: true },
    { key: "cfgScale", label: "04 CFG Scale", options: DROPDOWN_OPTIONS.cfgScales, value: p.cfgScale, isFloat: true },
    { key: "aspectRatio", label: "05 Ratio", options: DROPDOWN_OPTIONS.aspectRatios, value: p.aspectRatio },
    { key: "resolution", label: "06 Resolution", options: DROPDOWN_OPTIONS.resolutions, value: p.resolution },
    { key: "lora", label: "07 LoRA", options: DROPDOWN_OPTIONS.loras, value: p.lora },
    { key: "vae", label: "08 VAE", options: DROPDOWN_OPTIONS.vaes, value: p.vae },
    { key: "clipSkip", label: "09 Clip Skip", options: DROPDOWN_OPTIONS.clipSkips, value: p.clipSkip, isNum: true },
    { key: "seedMode", label: "10 Seed", options: DROPDOWN_OPTIONS.seedModes, value: p.seedMode }
  ];

  grid.innerHTML = fields
    .map(
      (f) => `
      <div class="ctrl-field">
        <label for="ctrl_${f.key}">${f.label}</label>
        <select id="ctrl_${f.key}" class="ctrl-select" data-param-key="${f.key}">
          ${f.options
            .map(
              (opt) =>
                `<option value="${escapeHtml(opt)}" ${String(opt) === String(f.value) ? "selected" : ""}>${escapeHtml(opt)}</option>`
            )
            .join("")}
        </select>
      </div>`
    )
    .join("");

  fields.forEach((f) => {
    const sel = $(`ctrl_${f.key}`);
    if (!sel) return;
    sel.addEventListener("change", () => {
      const raw = sel.value;
      if (f.key === "seedMode") {
        state.genParams.seedMode = raw;
        if (raw.startsWith("Random")) state.genParams.seed = -1;
        else if (raw.startsWith("Increment")) state.genParams.seed = (state.genParams.seed > 0 ? state.genParams.seed : 42019283) + 1;
        else if (state.genParams.seed <= 0) state.genParams.seed = Math.floor(10000000 + Math.random() * 89999999);
      } else if (f.isNum) {
        state.genParams[f.key] = parseInt(raw, 10);
      } else if (f.isFloat) {
        state.genParams[f.key] = parseFloat(raw);
      } else {
        state.genParams[f.key] = raw;
      }
      updateTopbarChips();
      updateTelemetryUI();
    });
  });
}

function updateGenPreviewCard({ title, prompt, lightingNotes, previewKey, seed, metadataObj }) {
  const url = renderStudioBlueprintDataUrl({
    title,
    styleTitan: state.activeGenTitan.name,
    prompt,
    seed,
    resolution: state.genParams.resolution,
    sampler: state.genParams.sampler,
    cfgScale: state.genParams.cfgScale,
    steps: state.genParams.steps,
    previewKey
  });
  state.latestGenPreviewUrl = url;
  state.latestGenMeta = metadataObj;

  if ($("genPreviewImg")) $("genPreviewImg").src = url;
  if ($("genResultTitle")) $("genResultTitle").textContent = title;
  if ($("genResultMeta")) {
    $("genResultMeta").textContent = `SEED ${seed} • ${state.activeGenTitan.name.toUpperCase()} • ${state.genParams.resolution} • PNG CHUNK READY`;
  }
  if ($("genLightingNotes")) $("genLightingNotes").textContent = lightingNotes;
  if ($("genMetaJsonBox")) $("genMetaJsonBox").textContent = JSON.stringify(metadataObj, null, 2);
}

async function handleEnhancePrompt() {
  const input = $("genPromptInput");
  if (!input || !input.value.trim()) return;
  const btn = $("enhancePromptBtn");
  btn.disabled = true;
  btn.textContent = "Enhancing...";
  showBanner("genErrorBanner", null);
  try {
    const enhanced = await enhancePromptWithAI(input.value.trim(), state.activeGenTitan);
    input.value = enhanced;
    showToast("Gen Sir enhanced prompt via Firebase AI Logic");
  } catch (err) {
    showBanner("genErrorBanner", `Prompt enhancement failed: ${err.message}`);
  } finally {
    btn.disabled = false;
    btn.textContent = "✦ Enhance with Gen Sir";
  }
}

async function handleSynthesizeGeneration() {
  if (state.isGenerating) return;
  const promptText = $("genPromptInput")?.value.trim();
  if (!promptText) {
    showBanner("genErrorBanner", "Enter a prompt first.");
    return;
  }

  state.isGenerating = true;
  showBanner("genErrorBanner", null);
  const btn = $("generateBtn");
  if (btn) {
    btn.disabled = true;
    btn.textContent = "Synthesizing...";
  }
  if ($("nodeExecStatus")) $("nodeExecStatus").textContent = "EXECUTING PIPELINE...";

  // Animate visual workflow nodes while calling live Firebase AI Logic
  let animStep = 0;
  renderGenNodes(0, -1);
  const pulseTimer = setInterval(() => {
    animStep = Math.min(4, animStep + 1);
    renderGenNodes(animStep, animStep - 1);
  }, 420);

  try {
    const result = await synthesizeGenBlueprintWithAI(promptText, state.genParams, state.activeGenTitan);
    clearInterval(pulseTimer);
    renderGenNodes(-1, 5);
    if ($("nodeExecStatus")) $("nodeExecStatus").textContent = "COMPLETE • 6/6 NODES";

    const resolvedSeed =
      state.genParams.seed > 0 ? state.genParams.seed : Math.floor(10000000 + Math.random() * 89999999);
    state.genParams.seed = resolvedSeed;
    if ($("genPromptInput")) $("genPromptInput").value = result.enhancedPrompt;

    const modelHash = `web_${state.activeGenTitan.id.slice(0, 4)}_${String(resolvedSeed).slice(-4)}`;
    const metadataObj = {
      titan: state.activeGenTitan.name,
      prompt: result.enhancedPrompt,
      model: state.genParams.model,
      sampler: state.genParams.sampler,
      steps: state.genParams.steps,
      cfgScale: state.genParams.cfgScale,
      aspectRatio: state.genParams.aspectRatio,
      resolution: state.genParams.resolution,
      lora: state.genParams.lora,
      vae: state.genParams.vae,
      clipSkip: state.genParams.clipSkip,
      seed: resolvedSeed,
      lightingNotes: result.lightingNotes,
      source: "snap_studio_z_web"
    };

    updateGenPreviewCard({
      title: result.title,
      prompt: result.enhancedPrompt,
      lightingNotes: result.lightingNotes,
      previewKey: result.previewKey,
      seed: resolvedSeed,
      metadataObj
    });

    const assetRecord = {
      title: result.title,
      prompt: result.enhancedPrompt,
      category: "GENERATED",
      drawableKey: result.previewKey,
      styleTitan: state.activeGenTitan.name,
      model: state.genParams.model,
      sampler: state.genParams.sampler,
      steps: state.genParams.steps,
      cfgScale: state.genParams.cfgScale,
      aspectRatio: state.genParams.aspectRatio,
      resolution: state.genParams.resolution,
      seed: resolvedSeed,
      denoisingStrength: 0,
      modelHash,
      metadataJson: JSON.stringify(metadataObj)
    };

    if (state.user) {
      await saveCloudAsset(state.user.uid, assetRecord);
      showToast("Synthesized & synced to Cloud Firestore (visible on Android!)");
    } else {
      state.localAssets.unshift({
        id: `local_${Date.now()}`,
        ...assetRecord,
        previewDataUrl: state.latestGenPreviewUrl,
        isLocalOnly: true
      });
      renderAssetHub();
      showToast("Synthesized locally — Sign in to sync with Cloud Firestore & Android");
    }
    updateTelemetryUI();
  } catch (err) {
    clearInterval(pulseTimer);
    renderGenNodes(-1, -1);
    if ($("nodeExecStatus")) $("nodeExecStatus").textContent = "ERROR";
    showBanner("genErrorBanner", `Firebase AI synthesis error: ${err.message}`);
  } finally {
    state.isGenerating = false;
    if (btn) {
      btn.disabled = false;
      btn.textContent = "✦ Synthesize & Sync";
    }
  }
}

async function downloadPngWithMetadata(dataUrl, metaObj, filenameBase) {
  try {
    const blob = await embedMetadataInPng(dataUrl, metaObj);
    const a = document.createElement("a");
    a.href = URL.createObjectURL(blob);
    a.download = `${String(filenameBase || "snap-studio-z").toLowerCase().replace(/[^a-z0-9]+/g, "-")}.png`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(a.href), 2000);
    showToast("Downloaded PNG with embedded workflow metadata chunk!");
  } catch (err) {
    showToast(`PNG export failed: ${err.message}`);
  }
}

// -----------------------------------------------------------------------------
// IMG-EDIT: INTERACTIVE HTML5 SOFT-EDGE MASKING CANVAS + 10 EDITOR TITANS
// -----------------------------------------------------------------------------
let isPaintingMask = false;
let currentStrokePoints = [];

function resizeEditCanvases() {
  const stage = $("maskCanvasStage");
  const baseC = $("editBaseCanvas");
  const maskC = $("editMaskCanvas");
  if (!stage || !baseC || !maskC) return;
  const rect = stage.getBoundingClientRect();
  if (rect.width < 10 || rect.height < 10) return;
  baseC.width = Math.round(rect.width);
  baseC.height = Math.round(rect.height);
  maskC.width = Math.round(rect.width);
  maskC.height = Math.round(rect.height);
}

function loadImageIntoEditCanvas(dataUrl, title) {
  state.editSourceTitle = title || "Loaded Image";
  if ($("editCanvasTitle")) $("editCanvasTitle").textContent = `Masking Canvas • ${state.editSourceTitle}`;
  const img = new Image();
  img.onload = () => {
    state.editImageObj = img;
    state.maskStrokes = [];
    resizeEditCanvases();
    redrawEditCanvas();
    updateStrokeBadge();
  };
  img.src = dataUrl;
}

function redrawEditCanvas() {
  const baseC = $("editBaseCanvas");
  const maskC = $("editMaskCanvas");
  if (!baseC || !maskC) return;
  const bCtx = baseC.getContext("2d");
  const mCtx = maskC.getContext("2d");

  bCtx.clearRect(0, 0, baseC.width, baseC.height);
  if (state.editImageObj) {
    const scale = Math.max(baseC.width / state.editImageObj.width, baseC.height / state.editImageObj.height);
    const w = state.editImageObj.width * scale;
    const h = state.editImageObj.height * scale;
    bCtx.drawImage(state.editImageObj, (baseC.width - w) / 2, (baseC.height - h) / 2, w, h);
  } else {
    const grad = bCtx.createLinearGradient(0, 0, baseC.width, baseC.height);
    grad.addColorStop(0, "#0b1222");
    grad.addColorStop(1, "#1e1638");
    bCtx.fillStyle = grad;
    bCtx.fillRect(0, 0, baseC.width, baseC.height);
  }

  mCtx.clearRect(0, 0, maskC.width, maskC.height);
  const allStrokes = isPaintingMask && currentStrokePoints.length > 1
    ? [...state.maskStrokes, { points: currentStrokePoints, width: state.brushSize, feather: state.editParams.featherPx }]
    : state.maskStrokes;

  allStrokes.forEach((stroke) => {
    if (stroke.points.length < 2) return;
    mCtx.save();
    mCtx.lineCap = "round";
    mCtx.lineJoin = "round";
    mCtx.lineWidth = stroke.width;
    mCtx.strokeStyle = "rgba(139, 92, 246, 0.52)";
    mCtx.shadowColor = "rgba(139, 92, 246, 0.95)";
    mCtx.shadowBlur = Math.max(2, stroke.feather);
    mCtx.beginPath();
    mCtx.moveTo(stroke.points[0].x * maskC.width, stroke.points[0].y * maskC.height);
    for (let i = 1; i < stroke.points.length; i++) {
      mCtx.lineTo(stroke.points[i].x * maskC.width, stroke.points[i].y * maskC.height);
    }
    mCtx.stroke();
    mCtx.restore();
  });
}

function updateStrokeBadge() {
  if ($("strokeCountBadge")) $("strokeCountBadge").textContent = `${state.maskStrokes.length} Strokes`;
}

function initMaskCanvasDrawing() {
  const maskC = $("editMaskCanvas");
  if (!maskC) return;

  const getNormPt = (e) => {
    const r = maskC.getBoundingClientRect();
    return {
      x: Math.max(0, Math.min(1, (e.clientX - r.left) / r.width)),
      y: Math.max(0, Math.min(1, (e.clientY - r.top) / r.height))
    };
  };

  maskC.addEventListener("pointerdown", (e) => {
    maskC.setPointerCapture(e.pointerId);
    isPaintingMask = true;
    currentStrokePoints = [getNormPt(e)];
  });

  maskC.addEventListener("pointermove", (e) => {
    if (!isPaintingMask) return;
    currentStrokePoints.push(getNormPt(e));
    redrawEditCanvas();
  });

  const finishStroke = () => {
    if (!isPaintingMask) return;
    isPaintingMask = false;
    if (currentStrokePoints.length >= 2) {
      state.maskStrokes.push({
        points: currentStrokePoints,
        width: state.brushSize,
        feather: state.editParams.featherPx
      });
      updateStrokeBadge();
    }
    currentStrokePoints = [];
    redrawEditCanvas();
  };
  maskC.addEventListener("pointerup", finishStroke);
  maskC.addEventListener("pointercancel", finishStroke);
}

function renderEditTitans() {
  const grid = $("editTitansGrid");
  if (!grid) return;
  grid.innerHTML = EDIT_TITANS.map(
    (t) => `
    <button type="button" class="titan-card ${t.id === state.activeEditorTitan.id ? "active violet" : ""}" data-edit-titan="${t.id}">
      <div class="titan-card-name">${escapeHtml(t.name)}</div>
      <div class="titan-card-sub">${escapeHtml(t.tagline)}</div>
    </button>
  `
  ).join("");

  grid.querySelectorAll("[data-edit-titan]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const titan = EDIT_TITANS.find((x) => x.id === btn.getAttribute("data-edit-titan"));
      if (!titan) return;
      state.activeEditorTitan = titan;
      state.editParams = {
        mode: titan.mode,
        denoising: titan.denoising,
        faceRestore: titan.faceRestore,
        edgeDetect: titan.edgeDetect,
        featherPx: titan.featherPx
      };
      if ($("activeEditorTitanChip")) $("activeEditorTitanChip").textContent = titan.name.toUpperCase();
      renderEditTitans();
      renderEditControls();
      updateTopbarChips();
      updateTelemetryUI();
      pushAgentMessage("EDITOR_SIR", { isUser: false, text: titan.greeting });
      showToast(`${titan.name} editing logic active`);
    });
  });
}

function renderEditControls() {
  const grid = $("editControlsGrid");
  if (!grid) return;
  const p = state.editParams;
  const fields = [
    { key: "mode", label: "Edit Mode", options: DROPDOWN_OPTIONS.editModes, value: p.mode },
    { key: "denoising", label: "Denoising", options: DROPDOWN_OPTIONS.denoisingSteps, value: p.denoising, isFloat: true },
    { key: "faceRestore", label: "Face Restore", options: DROPDOWN_OPTIONS.faceRestores, value: p.faceRestore },
    { key: "edgeDetect", label: "Edge Detection", options: DROPDOWN_OPTIONS.edgeDetections, value: p.edgeDetect },
    { key: "featherPx", label: "Mask Feather (px)", options: DROPDOWN_OPTIONS.featherOptions, value: p.featherPx, isNum: true }
  ];

  grid.innerHTML = fields
    .map(
      (f) => `
      <div class="ctrl-field">
        <label for="ectrl_${f.key}">${f.label}</label>
        <select id="ectrl_${f.key}" class="ctrl-select">
          ${f.options
            .map((opt) => `<option value="${escapeHtml(opt)}" ${String(opt) === String(f.value) ? "selected" : ""}>${escapeHtml(opt)}</option>`)
            .join("")}
        </select>
      </div>`
    )
    .join("");

  fields.forEach((f) => {
    const sel = $(`ectrl_${f.key}`);
    if (!sel) return;
    sel.addEventListener("change", () => {
      state.editParams[f.key] = f.isFloat
        ? parseFloat(sel.value)
        : f.isNum
          ? parseInt(sel.value, 10)
          : sel.value;
      updateTopbarChips();
      updateTelemetryUI();
      redrawEditCanvas();
    });
  });
}

function captureEditCanvasBase64() {
  const baseC = $("editBaseCanvas");
  const maskC = $("editMaskCanvas");
  if (!baseC || baseC.width === 0) return null;
  const tmp = document.createElement("canvas");
  tmp.width = Math.min(768, baseC.width);
  tmp.height = Math.round((baseC.height / baseC.width) * tmp.width);
  const ctx = tmp.getContext("2d");
  ctx.drawImage(baseC, 0, 0, tmp.width, tmp.height);
  if (maskC) ctx.drawImage(maskC, 0, 0, tmp.width, tmp.height);
  return tmp.toDataURL("image/jpeg", 0.8).split(",")[1];
}

async function handleApplyRefine() {
  if (state.isRefining) return;
  const instruction = $("editInstructionInput")?.value.trim();
  if (!instruction) {
    showBanner("editErrorBanner", "Enter a refinement instruction for Editor Sir.");
    return;
  }

  state.isRefining = true;
  showBanner("editErrorBanner", null);
  const btn = $("applyRefineBtn");
  if (btn) {
    btn.disabled = true;
    btn.textContent = "Editor Sir Refining...";
  }

  try {
    const imageBase64 = captureEditCanvasBase64();
    const res = await synthesizeEditPlanWithAI({
      sourceTitle: state.editSourceTitle,
      instruction,
      editParams: state.editParams,
      editorTitan: state.activeEditorTitan,
      maskStrokeCount: state.maskStrokes.length,
      imageBase64
    });

    state.editParams.denoising = res.recommendedDenoising;
    renderEditControls();

    const noteEl = $("editResultNote");
    if (noteEl) {
      noteEl.textContent = `${res.title}\nRecommended Denoise: ${res.recommendedDenoising}\n${res.summaryNote}`;
      noteEl.classList.add("show");
    }

    const resolvedSeed = Math.floor(10000000 + Math.random() * 89999999);
    const metaObj = {
      titan: state.activeEditorTitan.name,
      mode: state.editParams.mode,
      denoising: res.recommendedDenoising,
      featherPx: state.editParams.featherPx,
      faceRestore: state.editParams.faceRestore,
      edgeDetect: state.editParams.edgeDetect,
      maskStrokes: state.maskStrokes.length,
      appliedInstruction: res.appliedInstruction
    };

    const assetRecord = {
      title: res.title,
      prompt: res.appliedInstruction,
      category: "EDITED",
      drawableKey: "edit",
      styleTitan: state.activeEditorTitan.name,
      model: state.genParams.model,
      sampler: state.genParams.sampler,
      steps: state.genParams.steps,
      cfgScale: state.genParams.cfgScale,
      aspectRatio: state.genParams.aspectRatio,
      resolution: state.genParams.resolution,
      seed: resolvedSeed,
      denoisingStrength: res.recommendedDenoising,
      modelHash: `ed_${state.activeEditorTitan.id.slice(0, 4)}`,
      metadataJson: JSON.stringify(metaObj)
    };

    if (state.user) {
      await saveCloudAsset(state.user.uid, assetRecord);
      showToast("Refined asset synced to Cloud Firestore!");
    } else {
      state.localAssets.unshift({
        id: `local_edit_${Date.now()}`,
        ...assetRecord,
        isLocalOnly: true
      });
      renderAssetHub();
      showToast("Refined locally — Sign in to sync with Cloud Firestore");
    }
  } catch (err) {
    showBanner("editErrorBanner", `Editor Sir refinement failed: ${err.message}`);
  } finally {
    state.isRefining = false;
    if (btn) {
      btn.disabled = false;
      btn.textContent = "◈ Apply Refine with Editor Sir & Sync";
    }
  }
}

// -----------------------------------------------------------------------------
// ASSET HUB (CLOUD FIRESTORE + LOCAL + PNG CHUNK RESTORE + INSPECTOR)
// -----------------------------------------------------------------------------
function getCombinedAssets() {
  return [...state.assets, ...state.localAssets];
}

function getAssetPreviewUrl(asset) {
  if (asset.previewDataUrl) return asset.previewDataUrl;
  return renderStudioBlueprintDataUrl({
    title: asset.title,
    styleTitan: asset.styleTitan,
    prompt: asset.prompt,
    seed: asset.seed,
    resolution: asset.resolution,
    sampler: asset.sampler,
    cfgScale: asset.cfgScale,
    steps: asset.steps,
    previewKey: asset.drawableKey || (asset.category === "EDITED" ? "edit" : "adobe")
  });
}

function renderAssetHub() {
  const all = getCombinedAssets();
  if ($("hubCountBadge")) $("hubCountBadge").textContent = String(all.length);

  const q = state.hubSearch.trim().toLowerCase();
  const filtered = all.filter((a) => {
    const catOk = state.hubCategory === "ALL" || a.category === state.hubCategory;
    if (!catOk) return false;
    if (!q) return true;
    return (
      String(a.title || "").toLowerCase().includes(q) ||
      String(a.prompt || "").toLowerCase().includes(q) ||
      String(a.styleTitan || "").toLowerCase().includes(q) ||
      String(a.modelHash || "").toLowerCase().includes(q)
    );
  });

  const grid = $("assetsGrid");
  if (!grid) return;
  if (filtered.length === 0) {
    grid.innerHTML = `
      <div class="panel-card" style="grid-column:1/-1;text-align:center;padding:34px 20px;">
        <div class="mono-label" style="color:var(--neon-blue);margin-bottom:6px;">ASSET HUB READY</div>
        <h3 class="card-title" style="margin-bottom:6px;">${state.user ? "No assets match this filter yet" : "Sign in to load your Cloud Firestore hub"}</h3>
        <p style="margin:0 0 14px;color:var(--text-secondary);font-size:0.88rem;">
          Synthesize a creation in Img-Gen, refine an image in Img-Edit, or drop a Snap Studio PNG above.
        </p>
        <button type="button" class="btn btn-primary btn-sm" id="emptyJumpGenBtn">✦ Open Img-Gen Studio</button>
      </div>
    `;
    $("emptyJumpGenBtn")?.addEventListener("click", () => switchView("gen"));
    return;
  }

  grid.innerHTML = filtered
    .map((a, idx) => {
      const thumb = getAssetPreviewUrl(a);
      return `
        <article class="asset-card" data-asset-idx="${idx}">
          <div class="asset-thumb">
            <img src="${thumb}" alt="${escapeHtml(a.title)}" loading="lazy" />
            <span class="asset-pill">${escapeHtml(a.category)} • ${escapeHtml(a.styleTitan)}</span>
          </div>
          <div class="asset-body">
            <div class="asset-title">${escapeHtml(a.title)}</div>
            <div class="asset-meta">${escapeHtml(a.model)} • Seed ${escapeHtml(a.seed)} ${a.isLocalOnly ? "• Local" : "• Cloud"}</div>
          </div>
        </article>
      `;
    })
    .join("");

  grid.querySelectorAll("[data-asset-idx]").forEach((card) => {
    card.addEventListener("click", () => {
      const asset = filtered[Number(card.getAttribute("data-asset-idx"))];
      if (asset) openAssetInspector(asset);
    });
  });
}

function openAssetInspector(asset) {
  state.inspectingAsset = asset;
  const thumb = getAssetPreviewUrl(asset);
  if ($("inspectorCat")) $("inspectorCat").textContent = `${asset.category} • ${asset.styleTitan} • ${asset.isLocalOnly ? "LOCAL SESSION" : "CLOUD FIRESTORE"}`;
  if ($("inspectorTitle")) $("inspectorTitle").textContent = asset.title;
  if ($("inspectorImg")) $("inspectorImg").src = thumb;
  if ($("inspectorPrompt")) $("inspectorPrompt").textContent = asset.prompt;
  if ($("inspectorMeta")) {
    $("inspectorMeta").textContent = `Model: ${asset.model} | Sampler: ${asset.sampler} | Steps: ${asset.steps} | CFG: ${asset.cfgScale} | Res: ${asset.resolution} | Seed: ${asset.seed} | Hash: ${asset.modelHash}`;
  }
  const vOut = $("inspVisionOutput");
  if (vOut) {
    vOut.textContent = "";
    vOut.classList.remove("show");
  }
  $("inspectorModal")?.classList.add("open");
}

async function handlePngOrImageFileImport(file, restoreToGenIfMeta = true) {
  if (!file) return;
  const meta = await extractMetadataFromPngFile(file);
  const dataUrl = await new Promise((resolve) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result));
    reader.readAsDataURL(file);
  });

  if (meta && restoreToGenIfMeta) {
    const matchedTitan = GEN_TITANS.find((t) => t.name.toLowerCase() === String(meta.titan || "").toLowerCase()) || GEN_TITANS[0];
    state.activeGenTitan = matchedTitan;
    if (meta.prompt && $("genPromptInput")) $("genPromptInput").value = meta.prompt;
    state.genParams = {
      ...state.genParams,
      model: meta.model || state.genParams.model,
      sampler: meta.sampler || state.genParams.sampler,
      steps: Number(meta.steps) || state.genParams.steps,
      cfgScale: Number(meta.cfgScale) || state.genParams.cfgScale,
      aspectRatio: meta.aspectRatio || state.genParams.aspectRatio,
      resolution: meta.resolution || state.genParams.resolution,
      lora: meta.lora || state.genParams.lora,
      vae: meta.vae || state.genParams.vae,
      clipSkip: Number(meta.clipSkip) || state.genParams.clipSkip,
      seed: Number(meta.seed) || state.genParams.seed,
      seedMode: "Pin Current"
    };
    renderGenTitans();
    renderGenDropdowns();
    renderGenNodes();
    updateTelemetryUI();
    switchView("gen");
    showToast(`Restored Snap Studio PNG chunk (${matchedTitan.name} • Seed ${state.genParams.seed})!`);
    return;
  }

  // Otherwise import as Device Asset and offer in Img-Edit
  const rec = {
    title: file.name.replace(/\.[^.]+$/, "").slice(0, 60) || "Device Import",
    prompt: "Imported directly from local device into The Snap Studio-Z",
    category: "DEVICE",
    styleTitan: "Device Raw",
    model: "Original Capture",
    sampler: "N/A",
    steps: 0,
    cfgScale: 0,
    aspectRatio: "Native",
    resolution: "Native",
    seed: 0,
    denoisingStrength: 0,
    modelHash: "device_web",
    metadataJson: JSON.stringify({ fileName: file.name, sizeBytes: file.size, source: "web_import" })
  };

  if (state.user) {
    try {
      await saveCloudAsset(state.user.uid, rec);
      showToast(`Synced "${rec.title}" metadata to Cloud Firestore`);
    } catch (err) {
      showBanner("hubErrorBanner", err.message);
    }
  } else {
    state.localAssets.unshift({ id: `dev_${Date.now()}`, ...rec, previewDataUrl: dataUrl, isLocalOnly: true });
    renderAssetHub();
    showToast(`Imported "${rec.title}" locally`);
  }
  loadImageIntoEditCanvas(dataUrl, rec.title);
}

// -----------------------------------------------------------------------------
// GEN SIR & EDITOR SIR LIVE STREAMING AGENT DRAWER
// -----------------------------------------------------------------------------
function setActiveAgent(persona) {
  state.activeAgent = persona;
  const isGen = persona === "GEN_SIR";
  if ($("agentTabGen")) $("agentTabGen").className = `agent-tab ${isGen ? "active-gen" : ""}`;
  if ($("agentTabEdit")) $("agentTabEdit").className = `agent-tab ${!isGen ? "active-edit" : ""}`;
  if ($("agentInput")) $("agentInput").placeholder = isGen ? "Ask Gen Sir about prompts, CFG, lighting..." : "Ask Editor Sir about masks, denoising, edges...";
  renderAgentMessages();
  renderAgentQuickPrompts();
}

function pushAgentMessage(persona, msg) {
  if (persona === "GEN_SIR") state.genMessages.push(msg);
  else state.editorMessages.push(msg);
  if (state.activeAgent === persona) renderAgentMessages();
}

function renderAgentMessages() {
  const box = $("agentMessages");
  if (!box) return;
  const list = state.activeAgent === "GEN_SIR" ? state.genMessages : state.editorMessages;
  box.innerHTML = list
    .map(
      (m, idx) => `
      <div class="msg-bubble ${m.isUser ? "user" : "bot"}">
        <div>${escapeHtml(m.text)}</div>
        ${
          m.actionLabel && m.actionPayload
            ? `<button type="button" class="msg-action-btn" data-agent-action="${escapeHtml(m.actionPayload)}" data-msg-idx="${idx}">${escapeHtml(m.actionLabel)}</button>`
            : ""
        }
      </div>
    `
    )
    .join("");
  box.scrollTop = box.scrollHeight;

  box.querySelectorAll("[data-agent-action]").forEach((btn) => {
    btn.addEventListener("click", () => executeAgentAction(btn.getAttribute("data-agent-action")));
  });
}

function renderAgentQuickPrompts() {
  const row = $("agentQuickPrompts");
  if (!row) return;
  const prompts =
    state.activeAgent === "GEN_SIR"
      ? ["Suggest Adobe rim lighting", "Audit my CFG & Steps", "Pin optimal seed", "Compare Flux vs Adobe"]
      : ["Compute mask denoising", "Corel vector edge tips", "Fix portrait skin detail", "Relight glass reflections"];

  row.innerHTML = prompts
    .map((p) => `<button type="button" class="quick-chip" data-quick="${escapeHtml(p)}">${escapeHtml(p)}</button>`)
    .join("");

  row.querySelectorAll("[data-quick]").forEach((btn) => {
    btn.addEventListener("click", () => sendAgentMessage(btn.getAttribute("data-quick")));
  });
}

function executeAgentAction(payload) {
  if (payload === "APPEND_LIGHTING") {
    const input = $("genPromptInput");
    if (input) input.value = `${input.value.trim()}, 45-degree softbox key light, neon cyan rim kicker, crisp obsidian specular highlights`;
    showToast("Applied Gen Sir studio lighting!");
  } else if (payload === "SET_CFG_7_5") {
    state.genParams.cfgScale = 7.5;
    renderGenDropdowns();
    updateTelemetryUI();
    showToast("Gen Sir set CFG Scale to 7.5");
  } else if (payload === "SET_DENOISE_0_45") {
    state.editParams.denoising = 0.45;
    renderEditControls();
    showToast("Editor Sir set Denoising to 0.45");
  } else if (payload === "ENABLE_CANNY") {
    state.editParams.edgeDetect = "Canny Vector";
    renderEditControls();
    showToast("Editor Sir enabled Canny Vector edge lock");
  }
}

async function sendAgentMessage(text) {
  const clean = String(text || "").trim();
  if (!clean || state.isAgentTyping) return;

  const persona = state.activeAgent;
  const historySnapshot = [...(persona === "GEN_SIR" ? state.genMessages : state.editorMessages)];
  pushAgentMessage(persona, { isUser: true, text: clean });

  const botMsg = { isUser: false, text: "Thinking via Firebase AI Logic..." };
  pushAgentMessage(persona, botMsg);

  state.isAgentTyping = true;
  showBanner("agentErrorBanner", null);
  if ($("agentSendBtn")) $("agentSendBtn").disabled = true;

  const contextSummary =
    persona === "GEN_SIR"
      ? `Active Titan=${state.activeGenTitan.name}, Model=${state.genParams.model}, Sampler=${state.genParams.sampler}, Steps=${state.genParams.steps}, CFG=${state.genParams.cfgScale}, Res=${state.genParams.resolution}`
      : `Editor Titan=${state.activeEditorTitan.name}, Mode=${state.editParams.mode}, Denoise=${state.editParams.denoising}, Feather=${state.editParams.featherPx}px, Edge=${state.editParams.edgeDetect}, Strokes=${state.maskStrokes.length}`;

  try {
    const finalReply = await streamAgentChatWithAI({
      persona,
      userMessage: clean,
      contextSummary,
      history: historySnapshot,
      onChunk: (partial) => {
        botMsg.text = partial;
        renderAgentMessages();
      }
    });
    botMsg.text = finalReply || "Ready.";

    // Attach helpful 1-click workspace action based on topic
    const lower = clean.toLowerCase();
    if (persona === "GEN_SIR" && lower.includes("cfg")) {
      botMsg.actionLabel = "Apply CFG 7.5";
      botMsg.actionPayload = "SET_CFG_7_5";
    } else if (persona === "GEN_SIR" && lower.includes("light")) {
      botMsg.actionLabel = "Inject Studio Lighting";
      botMsg.actionPayload = "APPEND_LIGHTING";
    } else if (persona === "EDITOR_SIR" && lower.includes("vector")) {
      botMsg.actionLabel = "Enable Canny Vector";
      botMsg.actionPayload = "ENABLE_CANNY";
    } else if (persona === "EDITOR_SIR") {
      botMsg.actionLabel = "Apply 0.45 Denoise";
      botMsg.actionPayload = "SET_DENOISE_0_45";
    }
    renderAgentMessages();
  } catch (err) {
    botMsg.text = "Unable to reach Firebase AI Logic right now.";
    renderAgentMessages();
    showBanner("agentErrorBanner", err.message);
  } finally {
    state.isAgentTyping = false;
    if ($("agentSendBtn")) $("agentSendBtn").disabled = false;
  }
}

// -----------------------------------------------------------------------------
// VOICE DICTATION & TTS (REAL BROWSER SPEECH APIS)
// -----------------------------------------------------------------------------
function startVoiceDictation() {
  const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SpeechRec) {
    showToast("Browser Speech Recognition unavailable in this browser.");
    return;
  }
  const rec = new SpeechRec();
  rec.lang = "en-US";
  rec.interimResults = false;
  showToast("Listening... speak your studio prompt");
  rec.onresult = (e) => {
    const transcript = e.results?.[0]?.[0]?.transcript;
    if (transcript && $("genPromptInput")) {
      $("genPromptInput").value = transcript;
      switchView("gen");
      showToast("Voice prompt captured into Img-Gen!");
    }
  };
  rec.onerror = (e) => showToast(`Mic error: ${e.error}`);
  rec.start();
}

function narrateCurrentPrompt() {
  if (!("speechSynthesis" in window)) {
    showToast("Speech Synthesis unavailable in this browser.");
    return;
  }
  const text = $("genPromptInput")?.value.trim() || "The Snap Studio Z is ready.";
  window.speechSynthesis.cancel();
  const utter = new SpeechSynthesisUtterance(text);
  utter.rate = 1.02;
  window.speechSynthesis.speak(utter);
  showToast("Narrating active studio prompt (TTS)");
}

// -----------------------------------------------------------------------------
// WIRE ALL EVENTS & BOOTSTRAP
// -----------------------------------------------------------------------------
function bindEvents() {
  // Navigation
  document.querySelectorAll(".nav-btn[data-view]").forEach((btn) => {
    btn.addEventListener("click", () => switchView(btn.getAttribute("data-view")));
  });
  $("sidebarGuardian")?.addEventListener("click", () => switchView("guardian"));
  $("mobileSidebarBtn")?.addEventListener("click", () => $("sidebar")?.classList.toggle("open"));

  // Agent Drawer
  $("toggleAgentBtn")?.addEventListener("click", () => $("agentDrawer")?.classList.toggle("collapsed"));
  $("closeAgentBtn")?.addEventListener("click", () => $("agentDrawer")?.classList.add("collapsed"));
  $("agentTabGen")?.addEventListener("click", () => setActiveAgent("GEN_SIR"));
  $("agentTabEdit")?.addEventListener("click", () => setActiveAgent("EDITOR_SIR"));
  $("agentForm")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const input = $("agentInput");
    if (input && input.value.trim()) {
      const val = input.value.trim();
      input.value = "";
      sendAgentMessage(val);
    }
  });

  // Auth Modal & Multi-Provider Sign-In
  $("authActionBtn")?.addEventListener("click", async () => {
    if (state.user) {
      await signOutUser();
      showToast("Signed out of Snap Studio-Z");
    } else {
      showBanner("authErrorBanner", null);
      $("authModal")?.classList.add("open");
    }
  });
  $("closeAuthModalBtn")?.addEventListener("click", () => $("authModal")?.classList.remove("open"));
  $("authModal")?.addEventListener("click", (e) => {
    if (e.target === $("authModal")) $("authModal").classList.remove("open");
  });

  document.querySelectorAll("[data-auth-provider]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const provider = btn.getAttribute("data-auth-provider");
      showBanner("authErrorBanner", null);
      btn.disabled = true;
      try {
        await signInWithProvider(provider);
      } catch (err) {
        showBanner("authErrorBanner", err.message);
      } finally {
        btn.disabled = false;
      }
    });
  });

  // Img-Gen Actions
  $("enhancePromptBtn")?.addEventListener("click", handleEnhancePrompt);
  $("generateBtn")?.addEventListener("click", handleSynthesizeGeneration);
  $("voicePromptBtn")?.addEventListener("click", startVoiceDictation);
  $("toggleNodesBtn")?.addEventListener("click", () => {
    state.isNodeGraphVisible = !state.isNodeGraphVisible;
    if ($("nodeGraphCard")) $("nodeGraphCard").style.display = state.isNodeGraphVisible ? "" : "none";
    if ($("toggleNodesBtn")) $("toggleNodesBtn").textContent = state.isNodeGraphVisible ? "Hide 6-Node Graph" : "Show 6-Node Graph";
  });
  $("downloadPngBtn")?.addEventListener("click", () => {
    downloadPngWithMetadata(state.latestGenPreviewUrl, state.latestGenMeta, $("genResultTitle")?.textContent);
  });
  $("sendGenToEditBtn")?.addEventListener("click", () => {
    loadImageIntoEditCanvas(state.latestGenPreviewUrl, $("genResultTitle")?.textContent || "Generated Blueprint");
    switchView("edit");
  });

  // PNG Restore Input & Drag-and-Drop
  $("pngRestoreInput")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (file) handlePngOrImageFileImport(file, true);
    e.target.value = "";
  });
  $("hubImportInput")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (file) handlePngOrImageFileImport(file, true);
    e.target.value = "";
  });

  const dropzone = $("hubDropzone");
  if (dropzone) {
    ["dragenter", "dragover"].forEach((evt) => {
      dropzone.addEventListener(evt, (e) => {
        e.preventDefault();
        dropzone.classList.add("dragover");
      });
    });
    ["dragleave", "drop"].forEach((evt) => {
      dropzone.addEventListener(evt, (e) => {
        e.preventDefault();
        dropzone.classList.remove("dragover");
      });
    });
    dropzone.addEventListener("drop", (e) => {
      const file = e.dataTransfer?.files?.[0];
      if (file) handlePngOrImageFileImport(file, true);
    });
  }

  // Img-Edit Actions
  $("editPhotoUpload")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => loadImageIntoEditCanvas(String(reader.result), file.name);
    reader.readAsDataURL(file);
    e.target.value = "";
  });
  $("brushSizeRange")?.addEventListener("input", (e) => {
    state.brushSize = Number(e.target.value);
    if ($("brushSizeLabel")) $("brushSizeLabel").textContent = `${state.brushSize}px`;
  });
  $("smartSelectBtn")?.addEventListener("click", () => {
    const pts = [];
    for (let i = 0; i <= 36; i++) {
      const a = (i / 36) * Math.PI * 2;
      pts.push({ x: 0.5 + Math.cos(a) * 0.26, y: 0.48 + Math.sin(a) * 0.25 });
    }
    state.maskStrokes.push({ points: pts, width: 22, feather: 14 });
    state.editParams.mode = "Smart-Select";
    renderEditControls();
    updateStrokeBadge();
    redrawEditCanvas();
    showToast("Editor Sir applied Smart-Select subject contour");
  });
  $("undoMaskBtn")?.addEventListener("click", () => {
    state.maskStrokes.pop();
    updateStrokeBadge();
    redrawEditCanvas();
  });
  $("clearMaskBtn")?.addEventListener("click", () => {
    state.maskStrokes = [];
    updateStrokeBadge();
    redrawEditCanvas();
  });
  $("applyRefineBtn")?.addEventListener("click", handleApplyRefine);

  // Asset Hub Filters & Inspector
  document.querySelectorAll("[data-hub-cat]").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.hubCategory = btn.getAttribute("data-hub-cat");
      document.querySelectorAll("[data-hub-cat]").forEach((b) => b.classList.toggle("active", b === btn));
      renderAssetHub();
    });
  });
  $("hubSearchInput")?.addEventListener("input", (e) => {
    state.hubSearch = e.target.value;
    renderAssetHub();
  });
  $("closeInspectorBtn")?.addEventListener("click", () => $("inspectorModal")?.classList.remove("open"));
  $("inspectorModal")?.addEventListener("click", (e) => {
    if (e.target === $("inspectorModal")) $("inspectorModal").classList.remove("open");
  });

  $("inspRemixBtn")?.addEventListener("click", () => {
    const a = state.inspectingAsset;
    if (!a) return;
    const titan = GEN_TITANS.find((t) => t.name.toLowerCase() === String(a.styleTitan || "").toLowerCase()) || GEN_TITANS[0];
    state.activeGenTitan = titan;
    if ($("genPromptInput")) $("genPromptInput").value = a.prompt;
    state.genParams = {
      ...state.genParams,
      model: a.model || titan.model,
      sampler: a.sampler || titan.sampler,
      steps: Number(a.steps) || titan.steps,
      cfgScale: Number(a.cfgScale) || titan.cfgScale,
      aspectRatio: a.aspectRatio || "1:1",
      resolution: a.resolution || "2K",
      seed: Number(a.seed) || -1,
      seedMode: a.seed > 0 ? "Pin Current" : "Random (-1)"
    };
    renderGenTitans();
    renderGenDropdowns();
    renderGenNodes();
    updateTelemetryUI();
    $("inspectorModal")?.classList.remove("open");
    switchView("gen");
    showToast(`Remixing "${a.title}" in Img-Gen`);
  });

  $("inspEditBtn")?.addEventListener("click", () => {
    const a = state.inspectingAsset;
    if (!a) return;
    loadImageIntoEditCanvas(getAssetPreviewUrl(a), a.title);
    $("inspectorModal")?.classList.remove("open");
    switchView("edit");
  });

  $("inspDownloadBtn")?.addEventListener("click", () => {
    const a = state.inspectingAsset;
    if (!a) return;
    let parsedMeta = {};
    try { parsedMeta = JSON.parse(a.metadataJson || "{}"); } catch { parsedMeta = { prompt: a.prompt }; }
    downloadPngWithMetadata(getAssetPreviewUrl(a), { ...parsedMeta, prompt: a.prompt, titan: a.styleTitan, seed: a.seed }, a.title);
  });

  $("inspVisionBtn")?.addEventListener("click", async () => {
    const a = state.inspectingAsset;
    if (!a) return;
    const out = $("inspVisionOutput");
    if (out) {
      out.textContent = "Analyzing with Gemini Vision via Firebase AI Logic...";
      out.classList.add("show");
    }
    try {
      const b64 = getAssetPreviewUrl(a).split(",")[1];
      const text = await analyzeImageWithAI(b64, a.title, a.prompt);
      if (out) out.textContent = text;
    } catch (err) {
      if (out) out.textContent = `Vision analysis error: ${err.message}`;
    }
  });

  $("inspDeleteBtn")?.addEventListener("click", async () => {
    const a = state.inspectingAsset;
    if (!a) return;
    if (a.isLocalOnly) {
      state.localAssets = state.localAssets.filter((x) => x.id !== a.id);
      renderAssetHub();
    } else if (state.user) {
      try {
        await deleteCloudAsset(state.user.uid, a.id);
      } catch (err) {
        showBanner("hubErrorBanner", err.message);
      }
    }
    $("inspectorModal")?.classList.remove("open");
    showToast(`Deleted "${a.title}"`);
  });

  // Guardian Lab Actions
  $("xformersCheck")?.addEventListener("change", (e) => {
    state.xformers = e.target.checked;
    updateTelemetryUI();
  });
  $("medvramCheck")?.addEventListener("change", (e) => {
    state.medvram = e.target.checked;
    updateTelemetryUI();
  });
  $("runAuditBtn")?.addEventListener("click", async () => {
    showBanner("guardianErrorBanner", null);
    const out = $("guardianLabOutput");
    if (out) {
      out.textContent = "Running Guardian AI Deep Audit via Firebase AI Logic...";
      out.classList.add("show");
    }
    try {
      const telemetry = updateTelemetryUI();
      const text = await runGuardianAuditWithAI(telemetry, state.genParams, state.hardwareProbe);
      if (out) out.textContent = text;
    } catch (err) {
      showBanner("guardianErrorBanner", err.message);
    }
  });
  $("ttsNarrationBtn")?.addEventListener("click", narrateCurrentPrompt);
  $("labVoiceBtn")?.addEventListener("click", startVoiceDictation);
  $("visionUploadInput")?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = async () => {
      showBanner("guardianErrorBanner", null);
      const out = $("guardianLabOutput");
      if (out) {
        out.textContent = `Running Gemini Vision inspection on "${file.name}"...`;
        out.classList.add("show");
      }
      try {
        const b64 = String(reader.result).split(",")[1];
        const text = await analyzeImageWithAI(b64, file.name, "");
        if (out) out.textContent = text;
      } catch (err) {
        showBanner("guardianErrorBanner", err.message);
      }
    };
    reader.readAsDataURL(file);
    e.target.value = "";
  });

  window.addEventListener("resize", () => {
    if (state.activeView === "edit") {
      resizeEditCanvases();
      redrawEditCanvas();
    }
  });
}

// -----------------------------------------------------------------------------
// INITIALIZE WEB-APP
// -----------------------------------------------------------------------------
function init() {
  probeBrowserHardware();
  renderGenTitans();
  renderGenDropdowns();
  renderGenNodes();
  renderEditTitans();
  renderEditControls();
  initMaskCanvasDrawing();

  // Seed initial studio preview canvas & edit canvas
  const initialMeta = {
    titan: "Adobe",
    prompt: $("genPromptInput")?.value || "",
    model: state.genParams.model,
    sampler: state.genParams.sampler,
    steps: state.genParams.steps,
    cfgScale: state.genParams.cfgScale,
    aspectRatio: state.genParams.aspectRatio,
    resolution: state.genParams.resolution,
    lora: state.genParams.lora,
    vae: state.genParams.vae,
    clipSkip: state.genParams.clipSkip,
    seed: state.genParams.seed
  };
  updateGenPreviewCard({
    title: "Cinema Prime Lens — Adobe Pipeline",
    prompt: initialMeta.prompt,
    lightingNotes: "45-degree softbox key light with neon cyan rim kicker over obsidian slate. Press 'Synthesize & Sync' to invoke live Firebase AI Logic.",
    previewKey: "adobe",
    seed: state.genParams.seed,
    metadataObj: initialMeta
  });
  loadImageIntoEditCanvas(state.latestGenPreviewUrl, "Cinema Prime Lens — Adobe Pipeline");

  // Default collapse agent drawer on smaller screens
  if (window.innerWidth <= 1180) {
    $("agentDrawer")?.classList.add("collapsed");
  }

  setActiveAgent("GEN_SIR");
  updateTopbarChips();
  updateTelemetryUI();
  renderAssetHub();
  bindEvents();
  initFirebaseListeners();
}

init();
