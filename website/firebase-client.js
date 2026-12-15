/**
 * The Snap Studio-Z — Live Firebase Web Modular SDK Client (v11.10.0 ESM)
 * Connects the Web App directly to the SAME Firebase project (`snap-studio-8a56a`),
 * SAME named Cloud Firestore database (`ai-studio-android-snapstud-...`),
 * SAME zero-trust firestore.rules, multi-provider Auth (Google, GitHub, Microsoft),
 * and App Check-protected Firebase AI Logic (Spark zero-cost Gemini models).
 */
import { initializeApp } from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  GithubAuthProvider,
  OAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  orderBy,
  onSnapshot,
  serverTimestamp
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-firestore.js";
import {
  getAI,
  getGenerativeModel,
  GoogleAIBackend
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-ai.js";
import {
  initializeAppCheck,
  ReCaptchaV3Provider
} from "https://www.gstatic.com/firebasejs/11.10.0/firebase-app-check.js";

// Runtime configuration injected at Vercel build time via website/build-config.mjs
// from Vercel Environment Variables (FIREBASE_API_KEY) — zero hardcoded keys in Git.
const RUNTIME =
  (typeof window !== "undefined" && window.__SNAP_STUDIO_RUNTIME_CONFIG__) || {};

export const FIREBASE_CONFIG = {
  apiKey: RUNTIME.apiKey || "",
  authDomain: RUNTIME.authDomain || "snap-studio-8a56a.firebaseapp.com",
  projectId: RUNTIME.projectId || "snap-studio-8a56a",
  storageBucket: RUNTIME.storageBucket || "snap-studio-8a56a.firebasestorage.app",
  messagingSenderId: RUNTIME.messagingSenderId || "829646896967",
  appId: RUNTIME.appId || "1:829646896967:android:5d1185e6b01a34ff039662"
};

export const FIRESTORE_DATABASE_ID =
  RUNTIME.databaseId ||
  "ai-studio-android-snapstud-010a62cd-25a7-4f39-a5af-2e7906366673";

const WEB_RECAPTCHA_SITE_KEY =
  RUNTIME.webRecaptchaKey ||
  (typeof window !== "undefined" && window.__SNAP_STUDIO_WEB_RECAPTCHA_KEY__) ||
  "";

// Spark no-cost Gemini model preference order with automatic transient failover
const SPARK_MODELS = ["gemini-2.5-flash", "gemini-2.5-flash-lite"];

const CONFIGURED = Boolean(FIREBASE_CONFIG.apiKey);
const MISSING_KEY_MSG =
  "Firebase Web API key not configured yet. Add FIREBASE_API_KEY in Vercel → Project Settings → Environment Variables and redeploy.";

const app = CONFIGURED ? initializeApp(FIREBASE_CONFIG) : null;

// Activate Web App Check automatically when a web reCAPTCHA key is provided
let appCheckActive = false;
if (app && WEB_RECAPTCHA_SITE_KEY) {
  try {
    initializeAppCheck(app, {
      provider: new ReCaptchaV3Provider(WEB_RECAPTCHA_SITE_KEY),
      isTokenAutoRefreshEnabled: true
    });
    appCheckActive = true;
  } catch (err) {
    console.warn("[SnapStudio-Z] App Check web init warning:", err?.message || err);
  }
}

export const auth = app ? getAuth(app) : null;
export const db = app ? getFirestore(app, FIRESTORE_DATABASE_ID) : null;
export const ai = app ? getAI(app, { backend: new GoogleAIBackend() }) : null;
export const isAppCheckActive = () => appCheckActive;
export const isFirebaseConfigured = () => CONFIGURED;

function requireConfigured() {
  if (!CONFIGURED || !auth || !db || !ai) {
    throw new Error(MISSING_KEY_MSG);
  }
}

// -----------------------------------------------------------------------------
// AUTHENTICATION (Google, GitHub, Microsoft — zero anonymous auth)
// -----------------------------------------------------------------------------
export function subscribeAuth(callback) {
  if (!auth) {
    callback(null);
    return () => {};
  }
  return onAuthStateChanged(auth, callback);
}

export async function signInWithProvider(providerName) {
  requireConfigured();
  let provider;
  if (providerName === "google") {
    provider = new GoogleAuthProvider();
    provider.setCustomParameters({ prompt: "select_account" });
  } else if (providerName === "github") {
    provider = new GithubAuthProvider();
    provider.addScope("read:user");
  } else if (providerName === "microsoft") {
    provider = new OAuthProvider("microsoft.com");
    provider.setCustomParameters({ prompt: "select_account" });
  } else {
    throw new Error(`Unsupported auth provider: ${providerName}`);
  }

  try {
    const cred = await signInWithPopup(auth, provider);
    if (cred.user) {
      await ensureUserProfile(cred.user);
    }
    return cred.user;
  } catch (err) {
    if (err?.code === "auth/unauthorized-domain") {
      throw new Error(
        `Add "${window.location.hostname}" to Firebase Console → Authentication → Settings → Authorized domains to enable sign-in on this Vercel URL.`
      );
    }
    if (err?.code === "auth/operation-not-allowed") {
      throw new Error(
        `${providerName.toUpperCase()} Sign-In is not enabled yet in Firebase Console → Authentication → Sign-in method.`
      );
    }
    throw err;
  }
}

export async function signOutUser() {
  if (auth) await signOut(auth);
}

// -----------------------------------------------------------------------------
// CLOUD FIRESTORE (Exact parity with firestore.rules & Android StudioAsset.kt)
// -----------------------------------------------------------------------------
export async function ensureUserProfile(user, preferredTitan = "Adobe") {
  if (!user?.uid || !db) return;
  const ref = doc(db, "users", user.uid);
  const safeName = (user.displayName || user.email?.split("@")[0] || "Snap Creator")
    .trim()
    .slice(0, 80) || "Snap Creator";
  const snap = await getDoc(ref);

  if (!snap.exists()) {
    const payload = {
      userId: user.uid,
      displayName: safeName,
      preferredTitan: String(preferredTitan).slice(0, 40),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    if (user.photoURL) {
      payload.photoUrl = String(user.photoURL).slice(0, 500);
    }
    await setDoc(ref, payload);
  } else {
    const updatePayload = {
      displayName: safeName,
      updatedAt: serverTimestamp()
    };
    if (user.photoURL) {
      updatePayload.photoUrl = String(user.photoURL).slice(0, 500);
    }
    await updateDoc(ref, updatePayload);
  }
}

export function subscribeUserAssets(uid, onData, onError) {
  const q = query(
    collection(db, "users", uid, "assets"),
    orderBy("createdAt", "desc")
  );
  return onSnapshot(
    q,
    (snapshot) => {
      const items = snapshot.docs.map((d) => ({
        id: d.id,
        ...d.data({ serverTimestamps: "estimate" })
      }));
      onData(items);
    },
    (err) => {
      console.error("[SnapStudio-Z] Firestore listener error:", err);
      onError?.(err);
    }
  );
}

/**
 * Writes a strict firestore.rules-compliant StudioAsset under /users/{uid}/assets/{id}.
 */
export async function saveCloudAsset(uid, rawAsset) {
  if (!uid) throw new Error("Sign in first to save assets to Cloud Firestore.");
  const allowedCategories = ["GENERATED", "EDITED", "DEVICE"];
  const safeCategory = allowedCategories.includes(rawAsset.category)
    ? rawAsset.category
    : "GENERATED";

  const payload = {
    userId: uid,
    title: String(rawAsset.title || "Untitled Creation").trim().slice(0, 120) || "Untitled Creation",
    prompt: String(rawAsset.prompt || "").slice(0, 2000),
    category: safeCategory,
    styleTitan: String(rawAsset.styleTitan || "Adobe").slice(0, 60) || "Adobe",
    model: String(rawAsset.model || "SDXL Commercial").slice(0, 80) || "SDXL Commercial",
    sampler: String(rawAsset.sampler || "DPM++ 2M SDE Karras").slice(0, 80) || "DPM++ 2M SDE Karras",
    steps: Math.max(0, Math.min(200, Math.round(Number(rawAsset.steps) || 0))),
    cfgScale: Math.max(0, Math.min(40, Number(rawAsset.cfgScale) || 0)),
    aspectRatio: String(rawAsset.aspectRatio || "1:1").slice(0, 20) || "1:1",
    resolution: String(rawAsset.resolution || "1K").slice(0, 20) || "1K",
    seed: Math.max(-1, Math.round(Number(rawAsset.seed ?? -1))),
    denoisingStrength: Math.max(0, Math.min(1, Number(rawAsset.denoisingStrength) || 0)),
    modelHash: String(rawAsset.modelHash || "snap_web_v1").slice(0, 64) || "snap_web_v1",
    metadataJson: String(rawAsset.metadataJson || "{}").slice(0, 4000),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };

  if (rawAsset.drawableKey) {
    payload.drawableKey = String(rawAsset.drawableKey).slice(0, 64);
  }
  if (rawAsset.contentUri && String(rawAsset.contentUri).length <= 1000) {
    payload.contentUri = String(rawAsset.contentUri).slice(0, 1000);
  }

  const ref = doc(collection(db, "users", uid, "assets"));
  await setDoc(ref, payload);
  return ref.id;
}

export async function deleteCloudAsset(uid, assetId) {
  if (!uid || !assetId) throw new Error("Missing user or asset ID.");
  await deleteDoc(doc(db, "users", uid, "assets", assetId));
}

// -----------------------------------------------------------------------------
// FIREBASE AI LOGIC (Live Gemini Calls with Automatic Spark Model Failover)
// -----------------------------------------------------------------------------
async function runWithModelFailover(executor) {
  requireConfigured();
  let lastError = null;
  for (const modelName of SPARK_MODELS) {
    try {
      return await executor(modelName);
    } catch (err) {
      lastError = err;
      console.warn(`[SnapStudio-Z] Model ${modelName} failed, trying fallback:`, err?.message || err);
    }
  }
  throw lastError || new Error("All Firebase AI Logic models failed.");
}

export async function enhancePromptWithAI(rawPrompt, titan) {
  return runWithModelFailover(async (modelName) => {
    const model = getGenerativeModel(ai, {
      model: modelName,
      systemInstruction:
        "You are Gen Sir inside The Snap Studio-Z. Rewrite the user's prompt into a concise, high-impact commercial image generation prompt matching their Style Titan aesthetic. Return ONLY the enhanced prompt text (max 320 characters), no quotes or commentary."
    });
    const res = await model.generateContent(
      `Style Titan: ${titan.name} (${titan.tagline}). Model: ${titan.model}. User prompt: ${rawPrompt}`
    );
    return res.response.text().trim();
  });
}

export async function synthesizeGenBlueprintWithAI(prompt, genParams, titan) {
  return runWithModelFailover(async (modelName) => {
    const model = getGenerativeModel(ai, {
      model: modelName,
      generationConfig: {
        responseMimeType: "application/json"
      }
    });
    const instruction = `You are Snap Studio-Z's visual workflow synthesizer. Return valid JSON ONLY with keys:
{
  "title": "3-6 word studio title",
  "enhancedPrompt": "refined commercial prompt <= 320 chars",
  "lightingNotes": "1-sentence lighting & shader breakdown",
  "previewKey": "adobe" | "nano" | "edit"
}
Style Titan: ${titan.name} (${titan.tagline}).
Params: Model=${genParams.model}, Sampler=${genParams.sampler}, Steps=${genParams.steps}, CFG=${genParams.cfgScale}, Ratio=${genParams.aspectRatio}, Res=${genParams.resolution}, LoRA=${genParams.lora}, VAE=${genParams.vae}.
User prompt: ${prompt}`;
    const res = await model.generateContent(instruction);
    const parsed = JSON.parse(res.response.text());
    return {
      title: String(parsed.title || `${titan.name} Creation`).slice(0, 80),
      enhancedPrompt: String(parsed.enhancedPrompt || prompt),
      lightingNotes: String(parsed.lightingNotes || "Balanced commercial key & neon rim lighting."),
      previewKey: ["adobe", "nano", "edit"].includes(parsed.previewKey) ? parsed.previewKey : "adobe"
    };
  });
}

export async function synthesizeEditPlanWithAI({ sourceTitle, instruction, editParams, editorTitan, maskStrokeCount, imageBase64 }) {
  return runWithModelFailover(async (modelName) => {
    const model = getGenerativeModel(ai, {
      model: modelName,
      generationConfig: {
        responseMimeType: "application/json"
      }
    });
    const textPrompt = `You are Editor Sir in The Snap Studio-Z. Analyze this refinement request and return valid JSON ONLY:
{
  "title": "3-6 word edited asset title",
  "appliedInstruction": "technical masking & relighting instruction",
  "recommendedDenoising": 0.45,
  "summaryNote": "2-sentence technical explanation of mask feathering, denoising, and edge preservation"
}
Editor Titan: ${editorTitan.name} (${editorTitan.tagline})
Source: ${sourceTitle}
Mode: ${editParams.mode}, Current Denoise: ${editParams.denoising}, Feather: ${editParams.featherPx}px, Face Restore: ${editParams.faceRestore}, Edge Detection: ${editParams.edgeDetect}, Mask Strokes: ${maskStrokeCount}
User Instruction: ${instruction}`;

    const parts = [textPrompt];
    if (imageBase64) {
      parts.push({
        inlineData: {
          mimeType: "image/jpeg",
          data: imageBase64
        }
      });
    }
    const res = await model.generateContent(parts);
    const parsed = JSON.parse(res.response.text());
    return {
      title: String(parsed.title || `${sourceTitle} — ${editorTitan.name}`).slice(0, 80),
      appliedInstruction: String(parsed.appliedInstruction || instruction),
      recommendedDenoising: Math.max(0.15, Math.min(0.95, Number(parsed.recommendedDenoising) || editParams.denoising)),
      summaryNote: String(parsed.summaryNote || "Soft-edge mask blended with preserved specular detail.")
    };
  });
}

export async function analyzeImageWithAI(base64Jpeg, assetTitle, promptHint) {
  return runWithModelFailover(async (modelName) => {
    const model = getGenerativeModel(ai, { model: modelName });
    const parts = [
      `You are Snap Studio-Z Vision Inspector. Analyze "${assetTitle}" (prompt hint: "${promptHint || "N/A"}"). Give a crisp 4-bullet breakdown covering: Composition, Lighting & Palette, Recommended Style Titan, and Suggested Img-Edit Refinement.`
    ];
    if (base64Jpeg) {
      parts.push({
        inlineData: {
          mimeType: "image/jpeg",
          data: base64Jpeg
        }
      });
    }
    const res = await model.generateContent(parts);
    return res.response.text().trim();
  });
}

export async function runGuardianAuditWithAI(telemetry, genParams, hardwareInfo) {
  return runWithModelFailover(async (modelName) => {
    const model = getGenerativeModel(ai, { model: modelName });
    const prompt = `You are Guardian AI inside The Snap Studio-Z. Perform a concise, real technical hardware & pipeline audit (4 bullet points max):
- Estimated VRAM: ${telemetry.vramUsedGb.toFixed(1)} / ${telemetry.vramTotalGb} GB (${telemetry.tier})
- Active Pipeline: ${genParams.model}, ${genParams.sampler}, ${genParams.steps} steps, CFG ${genParams.cfgScale}, ${genParams.resolution}
- Browser Hardware Probe: ${hardwareInfo}
Recommend exact memory flags (--xformers, --medvram, tiled VAE) or API handoff thresholds to avoid OOM/NaN crashes.`;
    const res = await model.generateContent(prompt);
    return res.response.text().trim();
  });
}

export async function streamAgentChatWithAI({ persona, userMessage, contextSummary, history, onChunk }) {
  return runWithModelFailover(async (modelName) => {
    const isGen = persona === "GEN_SIR";
    const systemInstruction = isGen
      ? `You are Gen Sir, the dedicated prompt engineering & visual workflow specialist in The Snap Studio-Z. Keep replies sharp, practical, and under 110 words. Current workspace context: ${contextSummary}.`
      : `You are Editor Sir, the technical masking, denoising, and upscaling specialist in The Snap Studio-Z. Keep replies sharp, practical, and under 110 words. Current workspace context: ${contextSummary}.`;

    const model = getGenerativeModel(ai, { model: modelName, systemInstruction });
    const recent = (history || []).slice(-6).map((m) => ({
      role: m.isUser ? "user" : "model",
      parts: [{ text: m.text }]
    }));

    const chat = model.startChat({ history: recent });
    const streamResult = await chat.sendMessageStream(userMessage);
    let fullText = "";
    for await (const chunk of streamResult.stream) {
      const t = chunk.text();
      if (t) {
        fullText += t;
        onChunk?.(fullText);
      }
    }
    return fullText.trim();
  });
}
