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

function buildReelPayload(authorId, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    authorId,
    authorName: "Alice Creator",
    authorHandle: "@alice_123",
    caption: "Neon night dance #dance #tingtong",
    hashtags: ["#dance", "#tingtong"],
    musicTrack: "Original Sound · Alice Creator",
    category: "dance",
    videoSource: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
    sourceType: "remote",
    thumbnailResKey: "thumb_1",
    durationSec: 15,
    visibility: "public",
    likesCount: 0,
    commentsCount: 0,
    sharesCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("reels").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("reels").doc("reel_unauth").set(buildReelPayload(ALICE_UID))
  );
});

test("User profile isolation and partial updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice_a1",
      bio: "Creating short vibes on Ting Tong",
      followersCount: 0,
      followingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Signed-in Bob can view Alice's public profile (no PII) but cannot list /users or edit metadata
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can follow Alice by incrementing followersCount by +1 only (not +999)
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      followersCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      followersCount: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      handle: "@alice_pro",
      bio: "Updated bio",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can adjust own followingCount by +1, NOT followersCount
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      followingCount: 1,
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      followersCount: 9999,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Following & liked_creators markers are strictly owner-isolated
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).set({
      userId: BOB_UID,
      creatorId: ALICE_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("following").doc("creator_aarav").set({
      userId: ALICE_UID,
      creatorId: "creator_aarav",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("liked_creators").doc(ALICE_UID).set({
      userId: BOB_UID,
      creatorId: ALICE_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("liked_creators").get()
  );
});

test("Reels create, visibility isolation, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Reject payload containing @DocumentId 'id'
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_id").set({
      id: "reel_bad_id",
      ...buildReelPayload(ALICE_UID),
    })
  );

  // Reject forged non-zero initial likesCount
  await assertFails(
    aliceDb.collection("reels").doc("reel_forged").set(
      buildReelPayload(ALICE_UID, { likesCount: 100 })
    )
  );

  // Valid public & private reels created by Alice (including contentFormat)
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_pub_1").set(
      buildReelPayload(ALICE_UID, { contentFormat: "short" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_vid_1").set(
      buildReelPayload(ALICE_UID, { contentFormat: "video", durationSec: 180 })
    )
  );
  await assertFails(
    aliceDb.collection("reels").doc("reel_bad_format").set(
      buildReelPayload(ALICE_UID, { contentFormat: "movie" })
    )
  );
  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_priv_1").set(
      buildReelPayload(ALICE_UID, { visibility: "private" })
    )
  );

  // Unfiltered list query MUST fail
  await assertFails(bobDb.collection("reels").get());

  // Public feed query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("reels").where("visibility", "==", "public").get()
  );

  // Bob cannot get Alice's private reel
  await assertFails(bobDb.collection("reels").doc("reel_priv_1").get());

  // Author can query own reels (both public & private)
  await assertSucceeds(
    aliceDb.collection("reels").where("authorId", "==", ALICE_UID).get()
  );
});

test("Reels likes, shares, comments, and delete permissions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("reels").doc("reel_social_1").set(buildReelPayload(ALICE_UID))
  );

  // Bob cannot edit Alice's caption
  await assertFails(
    bobDb.collection("reels").doc("reel_social_1").update({
      caption: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can increment likesCount by +1 only (not +10)
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_social_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("reels").doc("reel_social_1").update({
      likesCount: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can post a comment on Alice's public reel & increment commentsCount
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_social_1").collection("comments").doc("cmt_1").set({
      reelId: "reel_social_1",
      reelVisibility: "public",
      authorId: BOB_UID,
      authorName: "Bob",
      authorHandle: "@bob_456",
      text: "Awesome moves!",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_social_1").update({
      commentsCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can list public comments with matching filter
  await assertSucceeds(
    bobDb.collection("reels").doc("reel_social_1").collection("comments")
      .where("reelVisibility", "==", "public")
      .get()
  );

  // Bob can save/like markers ONLY under his own user doc
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("liked_reels").doc("sample_blazes_1").set({
      userId: BOB_UID,
      reelId: "sample_blazes_1",
      createdAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("liked_reels").doc("sample_blazes_1").set({
      userId: ALICE_UID,
      reelId: "sample_blazes_1",
      createdAt: ts,
    })
  );

  // Bob cannot delete Alice's reel, Alice can
  await assertFails(bobDb.collection("reels").doc("reel_social_1").delete());
  await assertSucceeds(aliceDb.collection("reels").doc("reel_social_1").delete());
});
