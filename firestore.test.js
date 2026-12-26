const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_echo_123";
const BOB_UID = "bob_echo_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Dr. Alice",
    email: "alice@example.edu",
    themeMode: "DARK",
    defaultLanguage: "English",
    defaultDifficulty: "Intermediate",
    defaultDurationMinutes: 5,
    episodesGenerated: 1,
    totalStudyMinutes: 5,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validEpisode(uid, ts) {
  return {
    userId: uid,
    title: "Wave-Particle Duality",
    sourceFileName: "quantum_ch1.pdf",
    sourceType: "PDF",
    language: "English",
    difficulty: "Intermediate",
    tone: "Conversational",
    durationMinutes: 5,
    outputMode: "BOTH",
    status: "READY",
    progressPercent: 100,
    summary: "An exploration of light behaving as both wave and particle.",
    keyTakeaways: ["Photons carry quantized energy E = hf."],
    uncertainFlags: [],
    definitions: [{ term: "Photon", definition: "A quantum of electromagnetic energy." }],
    formulas: [{ label: "Planck Energy", expression: "E = h * f", explanation: "Energy equals Planck constant times frequency." }],
    scriptTurns: [
      { speaker: "HOST_A", text: "Welcome to Project Echo!", timestampSec: 0, emotion: "warm" },
      { speaker: "HOST_B", text: "Wait, how can light be both a wave and a particle?", timestampSec: 4, emotion: "curious" },
    ],
    scenes: [
      {
        sceneIndex: 0,
        title: "Quantum Intro",
        visualType: "FORMULA_SPOTLIGHT",
        narrationText: "Photons carry energy proportional to frequency.",
        subtitleText: "E = h * f",
        durationSec: 12,
        accentHex: "#7C5CFF",
        nodes: ["Photon", "Frequency", "Energy"],
        formula: "E = h * f",
      },
    ],
    flashcards: [{ front: "What is E = hf?", back: "Planck-Einstein relation.", sourceNote: "Page 1" }],
    quizQuestions: [
      {
        question: "What does f stand for in E = hf?",
        options: ["Force", "Frequency", "Flux", "Field"],
        correctIndex: 1,
        explanation: "f denotes wave frequency.",
        sourceGrounded: true,
      },
    ],
    rawSourceExcerpt: "Light exhibits wave-particle duality. E = h * f.",
    hostAName: "Dr. Nova",
    hostBName: "Kai",
    videoResolution: "1080p",
    lastPositionMs: 0,
    favorite: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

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

test("Unauthenticated users cannot read or write any Project Echo paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("episodes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("episodes").doc("ep_1").set(validEpisode(ALICE_UID, ts))
  );
});

test("Owner can create, read, and partially update UserProfile; rejects spoofing, shadow fields, and future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "LIGHT",
      defaultLanguage: "Hindi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack", updatedAt: new Date(Date.now() - 500) }));

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "DARK",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can manage folders, episodes, and qaMessages with full schema parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Folders
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("folders").doc("folder_1").set({
      userId: ALICE_UID,
      name: "Quantum Physics",
      accentHex: "#7C5CFF",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("folders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("folders").get());

  // Episodes (Kotlin-mirrored payload without @DocumentId `id`)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("episodes").doc("ep_1").set(validEpisode(ALICE_UID, ts))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("episodes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("episodes").doc("ep_1").get());

  // Partial update on episode
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("episodes").doc("ep_1").update({
      title: "Wave-Particle Duality (Revised)",
      favorite: true,
      folderId: "folder_1",
      lastPositionMs: 12000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject adding @DocumentId `id` field
  const withId = validEpisode(ALICE_UID, ts);
  withId.id = "ep_2";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("episodes").doc("ep_2").set(withId)
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("episodes").doc("ep_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // QA Messages
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("episodes")
      .doc("ep_1")
      .collection("qaMessages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "USER",
        text: "Why is E proportional to frequency?",
        sourceCitation: "Page 1",
        groundedInSource: true,
        createdAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("episodes")
      .doc("ep_1")
      .collection("qaMessages")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("episodes")
      .doc("ep_1")
      .collection("qaMessages")
      .get()
  );
  // QA messages are append-only (no update)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("episodes")
      .doc("ep_1")
      .collection("qaMessages")
      .doc("msg_1")
      .update({ text: "Tampered" })
  );
});
