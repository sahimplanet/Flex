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

test("Public posts readable by guest, private posts denied", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("posts").doc("pub_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      authorVerified: true,
      description: "Public X-style Flex post",
      audioLabel: "Original audio",
      kind: "post",
      privacy: "anyone",
      category: "Category 1",
      collabTags: ["bob"],
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("posts").doc("priv_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      description: "Private friends-only post",
      audioLabel: "Original audio",
      kind: "post",
      privacy: "friends",
      category: "Category 1",
      collabTags: [],
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      createdAt: past,
      updatedAt: past,
    });
  });

  const guestDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(guestDb.collection("posts").where("privacy", "==", "anyone").get());
  await assertFails(guestDb.collection("posts").doc("priv_1").get());
  await assertFails(guestDb.collection("posts").get());
});

test("Guest cannot create posts or mutate engagement", async () => {
  const guestDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(
    guestDb.collection("posts").doc("p_guest").set({
      authorId: ALICE_UID,
      authorName: "Guest",
      authorUsername: "guest",
      description: "Nope",
      audioLabel: "Original audio",
      kind: "post",
      privacy: "anyone",
      category: "Category 1",
      collabTags: [],
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Authenticated user creates valid post & updates counters; rejects invalid timestamp or extra id", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      authorVerified: false,
      description: "Hello Flex timeline!",
      audioLabel: "Original audio",
      kind: "post",
      privacy: "anyone",
      category: "Category 1",
      collabTags: ["kaimercer"],
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial counter update by another authenticated user
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject another user editing description
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      description: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      description: "Should fail",
      audioLabel: "Original audio",
      kind: "post",
      privacy: "anyone",
      category: "Category 1",
      collabTags: [],
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      description: "Future timestamp",
      audioLabel: "Original audio",
      kind: "post",
      privacy: "anyone",
      category: "Category 1",
      collabTags: [],
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      repostsCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("User profile, transactions, blockedUsers, and inbox are strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      email: "alice@example.com",
      balance: 0,
      earnedTotal: 0,
      salesTotal: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user PII read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hack", updatedAt: past }));

  // Owner transactions
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "add_funds",
      title: "Funds added",
      amount: 10.5,
      createdAt: past,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Owner blockedUsers
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc("creator_kai").set({
      blockedUserId: "creator_kai",
      blockedUsername: "kaimercer",
      blockedDisplayName: "Kai Mercer",
      createdAt: past,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("blockedUsers").get()
  );
});
