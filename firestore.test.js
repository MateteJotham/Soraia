const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_parent_1";
const BOB_UID = "bob_parent_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot access Kindred collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/limits`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/children`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/checklists`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/alerts`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/preferences/app`).get());
});

test("Owner can manage child profiles with avatar presets and photo thumbnails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/children/child_1`).set({
      userId: ALICE_UID,
      name: "Maya",
      ageGroup: "AGES_13_15",
      deviceType: "PHONE",
      totalDailyLimitMinutes: 120,
      avatarPreset: "SPROUT",
      avatarPhotoBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/children/child_1`).update({
      avatarPreset: "STAR",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/children/child_1`).get());
});

test("Per-child checklists, override alerts, and displayMode preferences follow rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/checklists/child_1__tiktok_private`).set({
      userId: ALICE_UID,
      guideId: "guide_tiktok",
      stepKey: "child_1__tiktok_private",
      childId: "child_1",
      completed: true,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/alerts/alert_override`).set({
      userId: ALICE_UID,
      limitId: "limit_1",
      childName: "Maya",
      ruleTitle: "Web Browsing",
      severity: "OVERRIDE",
      usedMinutes: 30,
      limitMinutes: 60,
      message: "Added +10m bonus time for homework wrap-up.",
      acknowledged: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/preferences/app`).set({
      userId: ALICE_UID,
      displayMode: "DARK",
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/preferences/app`).update({
      displayMode: "NEON",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
