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

  it("denies unauthenticated engagement and post writes", async function () {
    const db = testEnv.unauthenticatedContext().firestore();
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/likes/anonymous"),
      { createdAt: Date.now() },
    ));
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/comments/anonymous"),
      { authorId: "anonymous", moderationStatus: "PENDING", text: "x" },
    ));
    await assertFails(setDoc(doc(db, "communityPosts/anonymous-post"), {
      ...publishedPost,
      authorId: "anonymous",
    }));
  });

  it("rejects post creation that forges counters or a different author", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertFails(setDoc(doc(db, "communityPosts/forged-counters"), {
      ...publishedPost,
      authorId: "user-1",
      likeCount: 1,
    }));
    await assertFails(setDoc(doc(db, "communityPosts/forged-author"), {
      ...publishedPost,
      authorId: "author-1",
    }));
    await assertFails(setDoc(doc(db, "communityPosts/forged-report"), {
      ...publishedPost,
      authorId: "user-1",
      reportCount: 3,
    }));
  });

  it("rejects invalid post documents and accepts a valid authored post", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertSucceeds(setDoc(doc(db, "communityPosts/valid-post"), {
      ...publishedPost,
      authorId: "user-1",
    }));
    await assertFails(setDoc(doc(db, "communityPosts/invalid-type"), {
      ...publishedPost,
      authorId: "user-1",
      postType: "UNKNOWN",
    }));
    await assertFails(setDoc(doc(db, "communityPosts/invalid-status"), {
      ...publishedPost,
      authorId: "user-1",
      moderationStatus: "APPROVED",
    }));
    await assertFails(setDoc(doc(db, "communityPosts/too-long"), {
      ...publishedPost,
      authorId: "user-1",
      userReflection: "x".repeat(2001),
    }));
    const { canonicalReferenceId, ...withoutReference } = publishedPost;
    void canonicalReferenceId;
    await assertFails(setDoc(doc(db, "communityPosts/missing-reference"), {
      ...withoutReference,
      authorId: "user-1",
    }));
  });

  it("rejects author attempts to change moderation, authorship or report counts", async function () {
    const db = testEnv.authenticatedContext("author-1").firestore();
    await assertFails(updateDoc(doc(db, "communityPosts/post-published"), {
      moderationStatus: "PENDING",
    }));
    await assertFails(updateDoc(doc(db, "communityPosts/post-published"), {
      reportCount: 1,
    }));
    await assertFails(updateDoc(doc(db, "communityPosts/post-published"), {
      authorId: "user-2",
    }));
  });

  it("allows only the post author to delete the post", async function () {
    const authorDb = testEnv.authenticatedContext("author-1").firestore();
    const otherDb = testEnv.authenticatedContext("user-2").firestore();
    await assertFails(deleteDoc(doc(otherDb, "communityPosts/post-published")));
    await assertSucceeds(deleteDoc(doc(authorDb, "communityPosts/post-published")));
  });

  it("protects unpublished posts from non-author reads", async function () {
    const otherDb = testEnv.authenticatedContext("user-2").firestore();
    const authorDb = testEnv.authenticatedContext("author-1").firestore();
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(getDoc(doc(otherDb, "communityPosts/post-pending")));
    await assertFails(getDoc(doc(unauthDb, "communityPosts/post-pending")));
    await assertSucceeds(getDoc(doc(authorDb, "communityPosts/post-pending")));
  });

  it("rejects invalid likes and like mutations", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/likes/user-1"),
      { createdAt: "not-a-number" },
    ));
    await assertSucceeds(setDoc(
      doc(db, "communityPosts/post-published/likes/user-1"),
      { createdAt: Date.now() },
    ));
    await assertFails(updateDoc(
      doc(db, "communityPosts/post-published/likes/user-1"),
      { createdAt: Date.now() + 1 },
    ));
    const otherDb = testEnv.authenticatedContext("user-2").firestore();
    await assertFails(deleteDoc(doc(otherDb, "communityPosts/post-published/likes/user-1")));
  });

  it("rejects forged or oversized comments and comment updates", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/comments/invalid-status"),
      { authorId: "user-1", moderationStatus: "APPROVED", text: "x" },
    ));
    await assertFails(setDoc(
      doc(db, "communityPosts/post-published/comments/too-long"),
      { authorId: "user-1", moderationStatus: "PENDING", text: "x".repeat(1001) },
    ));
    await assertSucceeds(setDoc(
      doc(db, "communityPosts/post-published/comments/valid"),
      { authorId: "user-1", moderationStatus: "PENDING", text: "valid" },
    ));
    await assertFails(updateDoc(
      doc(db, "communityPosts/post-published/comments/valid"),
      { moderationStatus: "PUBLISHED" },
    ));
    const otherDb = testEnv.authenticatedContext("user-2").firestore();
    await assertFails(deleteDoc(doc(otherDb, "communityPosts/post-published/comments/valid")));
    await assertSucceeds(deleteDoc(doc(db, "communityPosts/post-published/comments/valid")));
  });

  it("denies client writes to system-managed community collections", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertSucceeds(getDoc(doc(db, "communityEvents/event-1")));
    await assertFails(setDoc(doc(db, "communityEvents/event-1"), { title: "forged" }));
    await assertSucceeds(getDoc(doc(db, "communityMilestones/milestone-1")));
    await assertFails(setDoc(doc(db, "communityMilestones/milestone-1"), { count: 999999 }));
    await assertFails(getDoc(doc(db, "billingEvents/event-1")));
    await assertFails(setDoc(doc(db, "billingEvents/event-1"), { forged: true }));
    await assertFails(getDoc(doc(db, "purchaseTokenRegistry/hash-1")));
    await assertFails(setDoc(doc(db, "purchaseTokenRegistry/hash-1"), { uid: "user-1" }));
  });

  it("allows only the reporter to create a pending moderation report", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertSucceeds(setDoc(doc(db, "moderationReports/report-1"), {
      reporterUid: "user-1",
      status: "PENDING",
    }));
    await assertFails(setDoc(doc(db, "moderationReports/report-2"), {
      reporterUid: "user-2",
      status: "PENDING",
    }));
    await assertFails(setDoc(doc(db, "moderationReports/report-3"), {
      reporterUid: "user-1",
      status: "RESOLVED",
    }));
    await assertFails(getDoc(doc(db, "moderationReports/report-1")));
  });

  it("prevents clients from forging verified supporter entitlements", async function () {
    const db = testEnv.authenticatedContext("user-1").firestore();
    await assertSucceeds(setDoc(doc(db, "users/user-1/entitlements/current"), {
      isVerified: false,
      source: "PENDING",
      status: "PURCHASE_PENDING",
    }));
    await assertFails(setDoc(doc(db, "users/user-1/entitlements/forged"), {
      isVerified: true,
      source: "GOOGLE_PLAY_VERIFIED",
      status: "ACTIVE_SUPPORTER",
    }));
    await assertFails(setDoc(doc(db, "users/user-1/entitlements/current"), {
      isVerified: true,
      source: "GOOGLE_PLAY_VERIFIED",
      status: "ACTIVE_SUPPORTER",
    }));
    const otherDb = testEnv.authenticatedContext("user-2").firestore();
    await assertFails(getDoc(doc(otherDb, "users/user-1/entitlements/current")));
    await assertFails(deleteDoc(doc(db, "users/user-1/entitlements/current")));
  });

  it("allows public leaderboard reads but never client writes", async function () {
    await testEnv.withSecurityRulesDisabled(async (context) => {
      await setDoc(
        doc(context.firestore(), "communityLeaderboards/ALL_TIME_DHIKR/rankings/server-user"),
        {
          displayName: "Server",
          contributionScore: 10,
          period: "ALL_TIME",
          category: "DHIKR",
          updatedAt: Date.now(),
        },
      );
    });
    const db = testEnv.authenticatedContext("user-1").firestore();
    const unauthDb = testEnv.unauthenticatedContext().firestore();
    await assertSucceeds(getDoc(doc(db, "communityLeaderboards/ALL_TIME_DHIKR/rankings/server-user")));
    await assertSucceeds(getDoc(doc(unauthDb, "communityLeaderboards/ALL_TIME_DHIKR/rankings/server-user")));
    await assertFails(setDoc(
      doc(db, "communityLeaderboards/ALL_TIME_DHIKR/rankings/server-user"),
      { contributionScore: 999999 },
    ));
    await assertFails(deleteDoc(doc(db, "communityLeaderboards/ALL_TIME_DHIKR/rankings/server-user")));
  });
});
