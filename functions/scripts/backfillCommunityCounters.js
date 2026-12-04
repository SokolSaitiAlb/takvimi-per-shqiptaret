#!/usr/bin/env node
"use strict";

/**
 * One-time reconciliation for the GIT.10 community counter state model.
 *
 * Default mode is read-only. Applying writes requires:
 *   node scripts/backfillCommunityCounters.js --apply --confirm-maintenance-window=<project-id>
 *
 * Run only while community engagement writes and the related Firestore triggers
 * are paused. The script intentionally does not pause services or deploy code.
 */
const admin = require("firebase-admin");
const { createHash } = require("node:crypto");

const PAGE_SIZE = 100;
const MAX_BATCH_WRITES = 400;

function parseArgs(argv) {
  const apply = argv.includes("--apply");
  const confirmation = argv.find((arg) => arg.startsWith("--confirm-maintenance-window="));
  return {
    apply,
    confirmedProjectId: confirmation ? confirmation.split("=").slice(1).join("=") : null
  };
}

function resolveProjectId(app) {
  if (app.options.projectId) return app.options.projectId;
  if (process.env.GCLOUD_PROJECT) return process.env.GCLOUD_PROJECT;
  if (process.env.GOOGLE_CLOUD_PROJECT) return process.env.GOOGLE_CLOUD_PROJECT;
  if (process.env.FIREBASE_CONFIG) {
    try {
      const config = JSON.parse(process.env.FIREBASE_CONFIG);
      if (config.projectId) return config.projectId;
    } catch (_) {
      // A malformed Firebase config is not a reason to guess the project.
    }
  }
  return null;
}

function stateDocumentId(engagementPath) {
  return createHash("sha256").update(engagementPath).digest("hex");
}

function sourceTimestamp(snapshot) {
  const timestamp = snapshot.updateTime || snapshot.createTime;
  if (!timestamp || typeof timestamp.toDate !== "function") {
    throw new Error(`Missing Firestore source timestamp for ${snapshot.ref.path}`);
  }
  return timestamp.toDate().toISOString();
}

async function forEachDocument(collectionRef, visitor) {
  let lastDocument = null;
  let visited = 0;
  while (true) {
    let query = collectionRef.orderBy(admin.firestore.FieldPath.documentId()).limit(PAGE_SIZE);
    if (lastDocument) query = query.startAfter(lastDocument);
    const page = await query.get();
    if (page.empty) break;

    for (const document of page.docs) {
      await visitor(document);
      visited += 1;
    }
    lastDocument = page.docs[page.docs.length - 1];
    if (page.size < PAGE_SIZE) break;
  }
  return visited;
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  if (admin.apps.length === 0) admin.initializeApp();
  const app = admin.app();
  const projectId = resolveProjectId(app);

  if (!projectId) {
    throw new Error("Cannot determine the active Firebase project; refusing to continue.");
  }
  if (args.apply && args.confirmedProjectId !== projectId) {
    throw new Error(
      "Apply mode requires --confirm-maintenance-window=<exact-active-project-id>."
    );
  }
  if (!args.apply && args.confirmedProjectId) {
    throw new Error("The maintenance-window confirmation is valid only together with --apply.");
  }

  const db = admin.firestore();
  let postCount = 0;
  let likeCount = 0;
  let publishedCommentCount = 0;
  let pendingCommentCount = 0;
  let stateWrites = 0;
  let batch = db.batch();
  let batchWrites = 0;

  async function flushBatch() {
    if (!args.apply || batchWrites === 0) return;
    await batch.commit();
    batch = db.batch();
    batchWrites = 0;
  }

  function queueState(snapshot, postId, counter) {
    const path = snapshot.ref.path;
    const stateId = stateDocumentId(path);
    const stateRef = db.collection("communityCounterState").doc(stateId);
    batch.set(stateRef, {
      postId,
      counter,
      isPresent: true,
      eventTimestamp: sourceTimestamp(snapshot),
      updatedAt: admin.firestore.FieldValue.serverTimestamp()
    }, { merge: true });
    stateWrites += 1;
    batchWrites += 1;
  }

  console.log(JSON.stringify({
    mode: args.apply ? "APPLY" : "DRY_RUN",
    projectId,
    pageSize: PAGE_SIZE,
    maxBatchWrites: MAX_BATCH_WRITES
  }));

  await forEachDocument(db.collection("communityPosts"), async (post) => {
    postCount += 1;
    let postLikes = 0;
    let postPublishedComments = 0;

    await forEachDocument(post.ref.collection("likes"), async (like) => {
      sourceTimestamp(like);
      postLikes += 1;
      likeCount += 1;
      if (args.apply) {
        queueState(like, post.id, "likeCount");
        if (batchWrites >= MAX_BATCH_WRITES) await flushBatch();
      }
    });

    await forEachDocument(post.ref.collection("comments"), async (comment) => {
      const status = comment.get("moderationStatus");
      if (status !== "PUBLISHED") {
        if (status === "PENDING") pendingCommentCount += 1;
        return;
      }
      sourceTimestamp(comment);
      postPublishedComments += 1;
      publishedCommentCount += 1;
      if (args.apply) {
        queueState(comment, post.id, "commentCount");
        if (batchWrites >= MAX_BATCH_WRITES) await flushBatch();
      }
    });

    // Counter writes are deliberately queued after this post's state records.
    if (args.apply) {
      batch.update(post.ref, {
        likeCount: postLikes,
        commentCount: postPublishedComments,
        counterUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
      });
      batchWrites += 1;
      if (batchWrites >= MAX_BATCH_WRITES) await flushBatch();
    }
  });

  await flushBatch();

  console.log(JSON.stringify({
    mode: args.apply ? "APPLIED" : "DRY_RUN_COMPLETE",
    projectId,
    postsScanned: postCount,
    likesScanned: likeCount,
    publishedCommentsScanned: publishedCommentCount,
    pendingCommentsExcluded: pendingCommentCount,
    stateDocumentsWritten: args.apply ? stateWrites : 0,
    countersReconciled: args.apply ? postCount : 0,
    writesPerformed: args.apply
  }));

  if (!args.apply) {
    console.log("No Firestore writes were performed. Re-run with --apply and the exact project confirmation only during an approved maintenance window.");
  }
}

main().catch((error) => {
  // Do not print credentials, environment variables, or full Firestore payloads.
  console.error(`Community counter backfill failed: ${error && error.message ? error.message : "unknown error"}`);
  process.exitCode = 1;
});
