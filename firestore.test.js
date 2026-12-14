const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAssetPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Cinema Prime Lens — Adobe Pipeline",
    prompt: "Matte black cinema lens on obsidian slate, neon cyan rim light",
    category: "GENERATED",
    drawableKey: "adobe",
    styleTitan: "Adobe",
    model: "SDXL Commercial",
    sampler: "DPM++ 2M SDE Karras",
    steps: 35,
    cfgScale: 7.5,
    aspectRatio: "1:1",
    resolution: "2K",
    seed: 84729104,
    denoisingStrength: 0.0,
    modelHash: "a9f4c21e88",
    metadataJson: '{"titan":"Adobe","steps":35,"cfg":7.5}',
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Studio",
    preferredTitan: "Adobe",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write profiles or assets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("assets").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assets")
      .doc("asset_1")
      .set(validAssetPayload(ALICE_UID))
  );
});

test("Owner can create, update, list, and delete their own assets (Kotlin payload parity)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const assetsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("assets");

  // Empty subcollection list must succeed
  await assertSucceeds(assetsCol.get());

  // Create without redundant 'id' field and omitting null optional 'contentUri'
  await assertSucceeds(assetsCol.doc("asset_adobe_1").set(validAssetPayload(ALICE_UID)));

  // List query matching Kotlin observeAssets
  await assertSucceeds(assetsCol.orderBy("createdAt", "desc").get());

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    assetsCol.doc("asset_adobe_1").update({
      title: "Cinema Lens — Refined",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete owned asset
  await assertSucceeds(assetsCol.doc("asset_adobe_1").delete());
});

test("Owner profile create & partial update succeed; listing /users is blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredTitan: "Nano Banana",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Global users listing must always fail
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's assets", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("assets")
      .doc("alice_asset")
      .set(validAssetPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceAssetsAsBob = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("assets");

  await assertFails(aliceAssetsAsBob.get());
  await assertFails(aliceAssetsAsBob.doc("alice_asset").get());
  await assertFails(
    aliceAssetsAsBob.doc("alice_asset").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceAssetsAsBob.doc("alice_asset").delete());
  await assertFails(
    aliceAssetsAsBob.doc("injected_doc").set(validAssetPayload(BOB_UID))
  );
});

test("Schema hardening: rejects ghost fields, @DocumentId 'id' key, tampered future timestamps, bad category, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const assetsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("assets");

  // Reject 'id' field in document body
  await assertFails(
    assetsCol.doc("bad_id_field").set(validAssetPayload(ALICE_UID, { id: "bad_id_field" }))
  );

  // Reject ghost / privilege field
  await assertFails(
    assetsCol.doc("ghost_field").set(validAssetPayload(ALICE_UID, { isAdmin: true }))
  );

  // Reject invalid category enum
  await assertFails(
    assetsCol.doc("bad_cat").set(validAssetPayload(ALICE_UID, { category: "ADMIN_DUMP" }))
  );

  // Reject future timestamp
  await assertFails(
    assetsCol
      .doc("future_ts")
      .set(validAssetPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject identity spoofing (userId != path userId)
  await assertFails(
    assetsCol.doc("spoofed_uid").set(validAssetPayload(BOB_UID))
  );

  // Seed valid doc then reject createdAt mutation on update
  await assertSucceeds(assetsCol.doc("immutable_test").set(validAssetPayload(ALICE_UID)));
  await assertFails(
    assetsCol.doc("immutable_test").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
