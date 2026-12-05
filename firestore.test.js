const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write any documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).set({
    userId: ALICE_UID,
    name: "Alice",
    region: "Oromia",
    createdAt: new Date(),
  }));
});

test("Alice can create and read her own user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}`).set({
    userId: ALICE_UID,
    name: "Abebe Bikila",
    phone: "+251911223344",
    region: "Oromia",
    zoneWoreda: "Jimma",
    farmSizeHectares: 2.5,
    preferredLanguage: "OM",
    createdAt: new Date(),
  }));

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}`).get());
});

test("Bob cannot read or overwrite Alice's user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await aliceDb.doc(`users/${ALICE_UID}`).set({
    userId: ALICE_UID,
    name: "Abebe Bikila",
    region: "Oromia",
    createdAt: new Date(),
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}`).set({
    userId: BOB_UID,
    name: "Hacker Bob",
    region: "Oromia",
    createdAt: new Date(),
  }));
});

test("Alice can create preliminary diagnosis and agronomist can validate it", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const diagRef = aliceDb.collection(`users/${ALICE_UID}/diagnoses`).doc("diag_001");
  await assertSucceeds(diagRef.set({
    userId: ALICE_UID,
    cropName: "Coffee",
    diagnosisName: "Coffee Leaf Rust",
    confidenceScore: 88,
    symptomDescription: "Orange yellow spots under foliage",
    ipmTreatmentPlan: "Prune shade and apply neem",
    validationStatus: "PENDING_VALIDATION",
    agronomistNotes: "",
    agronomistName: "",
    isResolved: false,
    createdAt: new Date(),
  }));

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/diagnoses`).get());

  // Agronomist validation update
  await assertSucceeds(diagRef.update({
    validationStatus: "VALIDATED",
    agronomistName: "Dr. Abera (DPHC Specialist)",
    agronomistNotes: "Foliar infection confirmed. 5% Neem biological treatment approved.",
    updatedAt: new Date()
  }));
});

test("Bob cannot access Alice's diagnoses subcollection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const diagRef = aliceDb.collection(`users/${ALICE_UID}/diagnoses`).doc("diag_001");
  await diagRef.set({
    userId: ALICE_UID,
    cropName: "Coffee",
    diagnosisName: "Coffee Leaf Rust",
    confidenceScore: 88,
    createdAt: new Date(),
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/diagnoses/diag_001`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/diagnoses`).get());
});

test("Alice can create and query post-harvest and treatment records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const postRef = aliceDb.collection(`users/${ALICE_UID}/post_harvest_records`).doc("ph_001");
  await assertSucceeds(postRef.set({
    userId: ALICE_UID,
    cropName: "Maize",
    harvestQuantityKg: 500,
    storageMethod: "PICS Hermetic Bag",
    moistureContentPercent: 12.5,
    createdAt: new Date(),
  }));

  const treatRef = aliceDb.collection(`users/${ALICE_UID}/treatments`).doc("treat_001");
  await assertSucceeds(treatRef.set({
    userId: ALICE_UID,
    cropName: "Maize",
    treatmentName: "5% Neem Aqueous Extract",
    treatmentType: "Botanical",
    appliedDosage: "50g per liter knapsack",
    createdAt: new Date(),
  }));
});

test("Farmer cannot self-approve AI advisory or publish official advisory", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "farmer_alice@example.com",
    email_verified: true,
  }).firestore();

  // Cannot create pre-approved advisory
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/ai_advisories/adv_bad`).set({
    userId: ALICE_UID,
    cropName: "Maize",
    agroZone: "Jimma",
    targetAudience: "FARMER",
    languageCode: "OM",
    question: "How to control fall armyworm?",
    aiDraftRecommendation: "Preliminary neem extract guidance.",
    modelUsed: "gemini-4-hydrogen",
    reviewStatus: "OFFICIAL_APPROVED",
    createdAt: new Date(),
  }));

  // Can create preliminary pending advisory
  const advRef = aliceDb.doc(`users/${ALICE_UID}/ai_advisories/adv_001`);
  await assertSucceeds(advRef.set({
    userId: ALICE_UID,
    cropName: "Maize",
    agroZone: "Jimma",
    targetAudience: "FARMER",
    languageCode: "OM",
    question: "How to control fall armyworm?",
    aiDraftRecommendation: "Preliminary neem extract guidance.",
    modelUsed: "gemini-4-hydrogen",
    reviewStatus: "PENDING_EXPERT_REVIEW",
    createdAt: new Date(),
  }));

  // Farmer cannot approve own advisory
  await assertFails(advRef.update({
    reviewStatus: "OFFICIAL_APPROVED",
    expertName: "Self",
    expertNotes: "Bypass",
    updatedAt: new Date(),
  }));

  // Farmer cannot publish to official_advisories
  await assertFails(aliceDb.doc("official_advisories/off_001").set({
    cropName: "Maize",
    agroZone: "Jimma",
    languageCode: "OM",
    title: "Unauthorized Official Advisory",
    advisoryText: "Fake approval",
    approvedByName: "Alice",
    approvedByUid: ALICE_UID,
    status: "OFFICIAL",
    createdAt: new Date(),
  }));
});

test("Verified admin can review pending advisory, publish official advisory, and read monitoring logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "farmer_alice@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/ai_advisories/adv_002`).set({
    userId: ALICE_UID,
    cropName: "Teff",
    agroZone: "Ada'a",
    targetAudience: "DEVELOPMENT_AGENT",
    languageCode: "AM",
    question: "Teff shoot fly management",
    aiDraftRecommendation: "Early planting and seed dressing guidance.",
    modelUsed: "gemini-4-hydrogen",
    reviewStatus: "PENDING_EXPERT_REVIEW",
    createdAt: new Date(),
  }));

  // Telemetry append works for signed-in user, but reading/listing is blocked for non-admin
  await assertSucceeds(aliceDb.doc("admin_ai_monitoring/log_001").set({
    userId: ALICE_UID,
    domain: "AGRICULTURAL",
    status: "SUCCESS",
    modelUsed: "gemini-4-hydrogen",
    latencyMs: 650,
    languageCode: "AM",
    redactedPromptPreview: "Teff shoot fly management",
    errorSummary: "",
    createdAt: new Date(),
  }));
  await assertFails(aliceDb.doc("admin_ai_monitoring/log_001").get());
  await assertFails(aliceDb.collection("admin_ai_monitoring").get());

  // Unverified spoofed admin email is rejected
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "anaurge22@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("admin_ai_monitoring").get());
  await assertFails(spoofedAdminDb.doc("official_advisories/off_spoof").set({
    cropName: "Teff",
    agroZone: "Ada'a",
    languageCode: "AM",
    title: "Spoofed Official",
    advisoryText: "Should fail",
    approvedByName: "Spoof",
    approvedByUid: "spoof_uid",
    status: "OFFICIAL",
    createdAt: new Date(),
  }));

  // Non-admin cannot self-escalate into /admins or /experts
  await assertFails(aliceDb.doc(`admins/${ALICE_UID}`).set({ role: "admin" }));
  await assertFails(aliceDb.doc(`experts/${ALICE_UID}`).set({ role: "expert" }));

  // Verified admin succeeds
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "anaurge22@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("admin_ai_monitoring").get());
  await assertSucceeds(adminDb.doc(`users/${ALICE_UID}/ai_advisories/adv_002`).update({
    reviewStatus: "OFFICIAL_APPROVED",
    expertName: "Admin Lead Agronomist",
    expertNotes: "Verified for Ada'a zone.",
    updatedAt: new Date(),
  }));
  await assertSucceeds(adminDb.doc("official_advisories/off_002").set({
    cropName: "Teff",
    agroZone: "Ada'a",
    languageCode: "AM",
    title: "Teff Shoot Fly Official Advisory",
    advisoryText: "Early planting and seed dressing verified for Ada'a.",
    approvedByName: "Admin Lead Agronomist",
    approvedByUid: "admin_uid",
    status: "OFFICIAL",
    createdAt: new Date(),
  }));

  // Farmer can read official advisories once approved
  await assertSucceeds(aliceDb.doc("official_advisories/off_002").get());
});
