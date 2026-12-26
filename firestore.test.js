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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/conversations`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/memories`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/conversations/conv_1`).set({
      userId: ALICE_UID,
      title: "Hi",
      modelId: "auto",
      mode: "general",
      lastMessagePreview: "Hi",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/conversations/conv_1`).set({
      userId: ALICE_UID,
      title: "Physics Review",
      modelId: "auto",
      mode: "study",
      lastMessagePreview: "Newton's second law",
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_1`).set({
      userId: ALICE_UID,
      role: "user",
      text: "Help with SV physics",
      attachmentCount: 0,
      hasPhotoFix: false,
      createdAt: past,
    });
    await db.doc(`users/${ALICE_UID}/memories/mem_1`).set({
      userId: ALICE_UID,
      category: "study",
      factText: "Studying Terminal SV in Lebanon",
      source: "auto",
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/conversations/conv_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/conversations`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/conversations/conv_1`).update({ title: "Hacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection(`users/${ALICE_UID}/conversations/conv_1/messages`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/memories/mem_1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/memories/mem_1`).delete());
});

test("Owner can create, update, list, and delete conversations & messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1`).set({
      userId: ALICE_UID,
      title: "Evening Chat",
      modelId: "auto",
      mode: "general",
      lastMessagePreview: "Salam!",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches repository query
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/conversations`).orderBy("updatedAt", "desc").get()
  );

  // Partial update preserves immutable createdAt & userId
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1`).update({
      title: "Study & Fiqh Chat",
      mode: "fiqh",
      updatedAt: updated,
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_bad`).set({
      id: "conv_bad",
      userId: ALICE_UID,
      title: "Ghost ID",
      modelId: "auto",
      mode: "general",
      lastMessagePreview: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_future`).set({
      userId: ALICE_UID,
      title: "Future",
      modelId: "auto",
      mode: "general",
      lastMessagePreview: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Create user message (no optional keys)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_1`).set({
      userId: ALICE_UID,
      role: "user",
      text: "How do I pray Ayat?",
      attachmentCount: 0,
      hasPhotoFix: false,
      createdAt: created,
    })
  );

  // Create assistant message with optional fields
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_2`).set({
      userId: ALICE_UID,
      role: "assistant",
      text: "Here is the ruling according to Sayyed Ali Khamenei...",
      attachmentCount: 0,
      hasPhotoFix: false,
      memoryHint: "Asked about Ayat prayer",
      modelLabel: "SuperAI Auto",
      createdAt: updated,
    })
  );

  // Update assistant feedback only
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_2`).update({
      feedback: "like",
    })
  );

  // Reject role tampering
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_2`).update({
      role: "user",
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/conversations/conv_1/messages`).orderBy("createdAt", "asc").get()
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1/messages/msg_1`).delete());
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/conversations/conv_1`).delete());
});

test("Owner can manage memories with strict schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).set({
      userId: ALICE_UID,
      category: "about",
      factText: "Lives in Beirut, Lebanon",
      source: "auto",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).update({
      category: "about",
      factText: "Lives in Sour, Lebanon",
      updatedAt: updated,
    })
  );

  // Allow chat_recap category up to 400 chars
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/memories/recap_conv1`).set({
      userId: ALICE_UID,
      category: "chat_recap",
      factText: "c".repeat(400),
      source: "auto",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_2`).set({
      userId: ALICE_UID,
      category: "secret",
      factText: "Bad category",
      source: "manual",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject source mutation
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).update({
      source: "manual",
      updatedAt: updated,
    })
  );

  // Reject oversized factText
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/memories/mem_3`).set({
      userId: ALICE_UID,
      category: "interests",
      factText: "a".repeat(401),
      source: "manual",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/memories`).orderBy("updatedAt", "desc").get()
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/memories/mem_1`).delete());
});
