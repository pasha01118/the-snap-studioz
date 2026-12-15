/**
 * Zero-dependency Vercel build script.
 * Reads public Firebase Web config from Vercel Environment Variables at deploy time
 * and writes website/runtime-config.js (gitignored — never committed to GitHub).
 */
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outFile = path.join(__dirname, "runtime-config.js");

const runtimeConfig = {
  apiKey: process.env.FIREBASE_API_KEY || "",
  authDomain: process.env.FIREBASE_AUTH_DOMAIN || "snap-studio-8a56a.firebaseapp.com",
  projectId: process.env.FIREBASE_PROJECT_ID || "snap-studio-8a56a",
  storageBucket: process.env.FIREBASE_STORAGE_BUCKET || "snap-studio-8a56a.firebasestorage.app",
  messagingSenderId: process.env.FIREBASE_MESSAGING_SENDER_ID || "829646896967",
  appId: process.env.FIREBASE_APP_ID || "1:829646896967:android:5d1185e6b01a34ff039662",
  databaseId:
    process.env.FIREBASE_DATABASE_ID ||
    "ai-studio-android-snapstud-010a62cd-25a7-4f39-a5af-2e7906366673",
  webRecaptchaKey: process.env.FIREBASE_WEB_RECAPTCHA_KEY || ""
};

if (!runtimeConfig.apiKey && fs.existsSync(outFile)) {
  const existing = fs.readFileSync(outFile, "utf8");
  if (existing.includes('"apiKey": "') && !existing.includes('"apiKey": ""')) {
    console.log("[SnapStudio-Z] Preserving existing configured website/runtime-config.js.");
    process.exit(0);
  }
}

const content = `// Auto-generated at deploy time from Secrets/Environment Variables. Do not commit.\nwindow.__SNAP_STUDIO_RUNTIME_CONFIG__ = ${JSON.stringify(runtimeConfig, null, 2)};\n`;

fs.writeFileSync(outFile, content, "utf8");
console.log(
  `[SnapStudio-Z] Wrote website/runtime-config.js (FIREBASE_API_KEY ${runtimeConfig.apiKey ? "configured" : "not set yet"}).`
);
