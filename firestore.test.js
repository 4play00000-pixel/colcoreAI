const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_colcore";
const BOB_UID = "bob_colcore";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

test("Unauthenticated users cannot read or write any Colcore collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/games`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/codex_snippets`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/messages`).get());
  await assertFails(
    db.collection(`users/${ALICE_UID}/tasks`).doc("t1").set({
      title: "Hack",
      description: "Nope",
      status: "TODO",
      priority: "HIGH",
      category: "Ops",
      createdAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );
});

test("BusinessTask: owner create, partial update, list, delete; reject cross-user, ghost field, future timestamp, id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = nowMinus(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").set({
      title: "Pianifica lancio Q2",
      description: "Definire KPI e milestone con il team prodotto.",
      status: "TODO",
      priority: "HIGH",
      category: "Strategia",
      assignee: "Team Prodotto",
      dueDate: "15 Mag",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      status: "DONE",
      updatedAt: nowMinus(1000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      status: "TODO",
      updatedAt: nowMinus(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").update({
      createdAt: nowMinus(500),
      updatedAt: nowMinus(500),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_bad_id").set({
      id: "task_bad_id",
      title: "Bad",
      description: "Has id",
      status: "TODO",
      priority: "LOW",
      category: "Ops",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_future").set({
      title: "Future",
      description: "Clock skew",
      status: "TODO",
      priority: "LOW",
      category: "Ops",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: nowMinus(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tasks`).doc("task_1").delete()
  );
});

test("GeneratedGame: create, monotonic highScore update, metadata update, reject lower score or invalid hex", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = nowMinus(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/games`).doc("game_1").set({
      title: "Neon Pulse",
      genre: "Arcade",
      template: "TAP_BLITZ",
      pitch: "Colpisci i nodi energetici prima che svaniscano.",
      rules: "Tocca i bersagli luminosi per accumulare combo e punti.",
      difficulty: "MEDIUM",
      speedLevel: 3,
      targetScore: 150,
      highScore: 0,
      primaryHex: "#22D3EE",
      accentHex: "#818CF8",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/games`).doc("game_1").update({
      highScore: 220,
      updatedAt: nowMinus(2000),
    })
  );

  // Reject lower highScore
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/games`).doc("game_1").update({
      highScore: 50,
      updatedAt: nowMinus(1000),
    })
  );

  // Reject invalid hex color
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/games`).doc("game_bad").set({
      title: "Bad Hex",
      genre: "Arcade",
      template: "DODGE_RUNNER",
      pitch: "Pitch",
      rules: "Rules",
      difficulty: "EASY",
      speedLevel: 2,
      targetScore: 100,
      highScore: 0,
      primaryHex: "cyan",
      accentHex: "#818CF8",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("CodexSnippet: create with optional notes, update, list, reject cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = nowMinus(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/codex_snippets`).doc("snip_1").set({
      title: "Debounce Flow Kotlin",
      language: "Kotlin",
      mode: "GENERATE",
      prompt: "Scrivi un helper debounce per StateFlow",
      code: "fun <T> Flow<T>.safeDebounce() = this",
      notes: "Usa coroutine standard.",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/codex_snippets`).doc("snip_1").update({
      notes: "Aggiornato con note sulla concorrenza.",
      updatedAt: nowMinus(1000),
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/codex_snippets`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/codex_snippets`).get());
});

test("AgentMessage: create, list, reject update (immutable), allow delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = nowMinus(5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/messages`).doc("msg_1").set({
      role: "user",
      text: "Ciao Colcore, crea un piano di sprint.",
      actionType: "CHAT",
      createdAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/messages`).get());

  // Messages are immutable
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/messages`).doc("msg_1").update({
      text: "Modificato",
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/messages`).doc("msg_1").delete()
  );
});
