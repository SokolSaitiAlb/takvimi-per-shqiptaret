const fs = require("node:fs");
const path = require("node:path");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const {
  collection,
  deleteDoc,
  doc,
  getDoc,
  setDoc,
  updateDoc,
} = require("firebase/firestore");

const PROJECT_ID = "demo-takvimi-firestore-rules";
const RULES_PATH = path.resolve(__dirname, "..", "firestore.rules");
const publishedPost = {
  authorId: "author-1",
  moderationStatus: "PUBLISHED",
  likeCount: 0,
  commentCount: 0,
  reportCount: 0,
  postType: "QURAN_VERSE",
  canonicalReferenceId: "quran:2:255",
  userReflection: "Initial reflection",
};

describe("Firestore community security rules", function () {
  let testEnv;

  before(async function () {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: { rules: fs.readFileSync(RULES_PATH, "utf8") },
    });
  });

  beforeEach(async function () {
    await testEnv.clearFirestore();
    await testEnv.withSecurityRulesDisabled(async (context) => {
      await setDoc(doc(context.firestore(), "communityPosts/post-published"), publishedPost);
      await setDoc(doc(context.firestore(), "communityPosts/post-pending"), {
        ...publishedPost,
        moderationStatus: "PENDING",
      });
    });
  });

  after(async function () {
    await testEnv.cleanup();
  });

  it("allows the post author to edit only userReflection", async function () {
    const db = testEnv.authenticatedContext("author-1").firestore();
    await assertSucceeds(updateDoc(doc(db, "communityPosts/post-published"), {
      userReflection: "Updated reflection",
    }));
  });

  it("rejects client attempts to forge aggregate counters", async function () {
    const db = testEnv.authenticatedContext("author-1").firestore();
    await assertFails(updateDoc(doc(db, "communityPosts/post-published"), {
      likeCount: 999,
    }));
    await assertFails(updateDoc(doc(db, "communityPosts/post-published"), {
      commentCount: 999,
    }));
  });

  it("rejects reflection edits by non-authors", async function () {
    const db = testEnv.authenticatedContext("user-2").firestore();
    await assertFails(updateDoc(doc(db, "communityPosts/post-published"), {
      userReflection: "Unauthorized edit",
    }));
  });

  it("allows a user to create and delete only their own like on a published post", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    const ownLike = doc(db, "communityPosts/post-published/likes/user-1");
    await assertSucceeds(setDoc(ownLike, { createdAt: Date.now() }));
    await assertSucceeds(deleteDoc(ownLike));
  });

  it("rejects a user writing a like under another user's UID", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/likes/user-2"),
      { createdAt: Date.now() },
    ));
  });

  it("rejects likes on unpublished posts", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertFails(setDoc(
      doc(db, "communityPosts/post-pending/likes/user-1"),
      { createdAt: Date.now() },
    ));
  });

  it("allows a comment on a published parent only for the authenticated author", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertSucceeds(setDoc(
      doc(db, "communityPosts/post-published/comments/comment-1"),
      {
        authorId: "user-1",
        moderationStatus: "PENDING",
        text: "A relevant comment",
      },
    ));
    await assertFails(setDoc(
      doc(db, "communityPosts/post-pending/comments/comment-2"),
      {
        authorId: "user-1",
        moderationStatus: "PUBLISHED",
        text: "Must not be accepted",
      },
    ));
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/comments/comment-3"),
      {
        authorId: "user-2",
        moderationStatus: "PUBLISHED",
        text: "Forged author",
      },
    ));
  });


  it("denies clients creating leaderboard scores, even for their own UID", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertFails(setDoc(
      doc(db, "communityLeaderboards/ALL_TIME_DHIKR/rankings/user-1"),
      {
        displayName: "User",
        contributionScore: 100000,
        period: "ALL_TIME",
        category: "DHIKR",
        updatedAt: Date.now(),
      },
    ));
  });

  it("denies clients changing or deleting existing leaderboard scores", async function () {
    await testEnv.withSecurityRulesDisabled(async (context) => {
      await setDoc(
        doc(context.firestore(), "communityLeaderboards/ALL_TIME_DHIKR/rankings/user-1"),
        {
          displayName: "User",
          contributionScore: 10,
          period: "ALL_TIME",
          category: "DHIKR",
          updatedAt: Date.now(),
        },
      );
    });
    const db = testEnv.authenticatedContext("user-1").firestore();
    const ranking = doc(db, "communityLeaderboards/ALL_TIME_DHIKR/rankings/user-1");
    await assertFails(updateDoc(ranking, { contributionScore: 100000 }));
    await assertFails(deleteDoc(ranking));
  });

  it("denies client reads and writes to the counter event ledger", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    const eventRef = doc(db, "communityCounterEvents/event-1");
    await assertFails(getDoc(eventRef));
    await assertFails(setDoc(eventRef, { processed: true }));
  });

  it("denies client reads and writes to per-engagement counter state", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    const stateRef = doc(db, "communityCounterState/state-1");
    await assertFails(getDoc(stateRef));
    await assertFails(setDoc(stateRef, { active: true }));
  });
});
