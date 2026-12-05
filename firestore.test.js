const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_royal_123";
const BOB_UID = "bob_royal_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// 1. Unauthenticated bounds
test("Unauthenticated users cannot read or write profiles, chats, or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      preferredLanguage: "en",
      voiceAutoSpeak: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
});

// 2. UserProfile create & partial updates mirroring SaddamFirestoreRepository
test("Authenticated owner can create and partially update own profile, but cannot tamper or list /users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create profile (exact Kotlin payload, no @DocumentId `id`)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Saddam Khan",
      preferredLanguage: "en",
      voiceAutoSpeak: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Root /users list must always fail
  await assertFails(aliceDb.collection("users").get());

  // Partial update: preferredLanguage -> hi
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "hi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: displayName
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Saddam Pro",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial update: voiceAutoSpeak
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      voiceAutoSpeak: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject invalid language
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "fr",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Saddam Pro",
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Time Traveler",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject @DocumentId `id` field on create
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      preferredLanguage: "en",
      voiceAutoSpeak: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

// 3. Atomic WriteBatch creating chat + first message, appending assistant reply, querying & deleting
test("Owner can atomically create chat + messages, append replies, query with orderBy, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 4000);
  const chatRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chats")
    .doc("chat_1");
  const msg1Ref = chatRef.collection("messages").doc("msg_1");

  // Mirror SaddamFirestoreRepository.createChatWithFirstMessage atomic WriteBatch
  const createBatch = aliceDb.batch();
  createBatch.set(chatRef, {
    userId: ALICE_UID,
    title: "Namaste Saddam AI",
    lastMessagePreview: "Namaste Saddam AI",
    language: "hi",
    messageCount: 1,
    createdAt: created,
    updatedAt: created,
  });
  createBatch.set(msg1Ref, {
    userId: ALICE_UID,
    chatId: "chat_1",
    role: "user",
    content: "Namaste Saddam AI",
    language: "hi",
    source: "voice",
    createdAt: created,
  });
  await assertSucceeds(createBatch.commit());

  // Mirror SaddamFirestoreRepository.appendMessage atomic WriteBatch
  const msg2Ref = chatRef.collection("messages").doc("msg_2");
  const appendBatch = aliceDb.batch();
  appendBatch.set(msg2Ref, {
    userId: ALICE_UID,
    chatId: "chat_1",
    role: "assistant",
    content: "नमस्ते! मैं आपकी क्या सहायता कर सकता हूँ?",
    language: "hi",
    source: "voice",
    createdAt: new Date(Date.now() - 1000),
  });
  appendBatch.update(chatRef, {
    lastMessagePreview: "नमस्ते! मैं आपकी क्या सहायता कर सकता हूँ?",
    messageCount: 2,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(appendBatch.commit());

  // Mirror Kotlin queries: orderBy updatedAt desc / orderBy createdAt asc
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .orderBy("updatedAt", "desc")
      .get()
  );
  await assertSucceeds(
    chatRef.collection("messages").orderBy("createdAt", "asc").get()
  );

  // Messages must be immutable (update forbidden)
  await assertFails(
    msg1Ref.update({
      content: "Tampered message",
    })
  );

  // Orphaned message pointing to non-existent chat must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("missing_chat")
      .collection("messages")
      .doc("msg_orphan")
      .set({
        userId: ALICE_UID,
        chatId: "missing_chat",
        role: "user",
        content: "Orphan message",
        language: "en",
        source: "text",
        createdAt: new Date(Date.now() - 500),
      })
  );

  // Delete messages + chat
  await assertSucceeds(msg1Ref.delete());
  await assertSucceeds(msg2Ref.delete());
  await assertSucceeds(chatRef.delete());
});

// 4. Cross-user isolation
test("Authenticated user cannot access or modify another user's profile, chats, or messages", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredLanguage: "en",
      voiceAutoSpeak: true,
      createdAt: created,
      updatedAt: created,
    });
    const bobChatRef = db
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat");
    await bobChatRef.set({
      userId: BOB_UID,
      title: "Private Bob Chat",
      lastMessagePreview: "Secret",
      language: "en",
      messageCount: 1,
      createdAt: created,
      updatedAt: created,
    });
    await bobChatRef.collection("messages").doc("bob_msg").set({
      userId: BOB_UID,
      chatId: "bob_chat",
      role: "user",
      content: "Private message",
      language: "en",
      source: "text",
      createdAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("chats").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat")
      .collection("messages")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("chats")
      .doc("bob_chat")
      .delete()
  );
});
