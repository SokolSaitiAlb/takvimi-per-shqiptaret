#!/usr/bin/env node
"use strict";

/**
 * Reconciliation utility for the GIT.10 community counter state model.
 *
 * Default mode is read-only. Applying writes requires:
 *   --apply
 *   --confirm-maintenance-window=<exact-active-project-id>
 *
 * An optional --project=<active-project-id> is validated for an exact match
 * when supplied. The script never guesses the project ID.
 *
 * Example (only during an approved maintenance window):
 *   node scripts/backfillCommunityCounters.js \
 *     --apply \
 *     --project=takvimi-prod \
 *     --confirm-maintenance-window=takvimi-prod
 *
 * Consistency contract with live Firestore triggers:
 *   1. The source engagement collections (likes and published comments) are
 *      authoritative. Post aggregates and communityCounterState are derived.
 *   2. Apply mode MUST run while client engagement writes and the like/comment
 *      create/delete triggers are paused. Otherwise a live trigger and this
 *      script can both write the same aggregate.
 *   3. The script never lowers a communityCounterState.eventTimestamp. It writes
 *      max(existing trigger timestamp, authoritative source timestamp) so a
 *      newer trigger-produced state survives a stale backfill.
 *   4. A state document whose source engagement no longer exists is retained as
 *      a tombstone (isPresent=false), not deleted. A delayed duplicate create
 *      trigger therefore sees absent state and cannot increment the counter.
 *   5. Post counters are only written when they differ from the recomputed
 *      value, so repeated runs do not overwrite newer counterUpdatedAt values.
 *   6. Pending or rejected comments are absent from the public aggregate and
 *      their state, if any, is reconciled to isPresent=false.
 *
 * The script does not pause services, export backups, deploy code, or infer a
 * project ID. Those controls remain operator responsibilities.
 */
const admin = require("firebase-admin");
const { createHash } = require("node:crypto");

const DEFAULT_PAGE_SIZE = 100;
const DEFAULT_MAX_BATCH_WRITES = 400;
const FIRESTORE_MAX_BATCH_WRITES = 500;
const COUNTERS = Object.freeze(["likeCount", "commentCount"]);

function readArgValue(argv, flag) {
  const prefix = `${flag}=`;
  const match = argv.find((arg) => arg.startsWith(prefix));
  return match ? match.slice(prefix.length) : null;
}

function parseArgs(argv) {
  return {
    apply: argv.includes("--apply"),
    projectId: readArgValue(argv, "--project"),
    confirmedProjectId: readArgValue(argv, "--confirm-maintenance-window")
  };
}

/**
 * Apply mode requires an explicit project pin that matches the active project
 * and an identical maintenance-window confirmation. Dry-run accepts an optional
 * project pin for verification but rejects a maintenance-window confirmation.
 */
function validateProjectConfirmation(args, projectId) {
  if (!projectId) {
    throw new Error("Cannot determine the active Firebase project; refusing to continue.");
  }
  if (args.projectId && args.projectId !== projectId) {
    throw new Error("--project does not match the active Firebase project; refusing to continue.");
  }
  if (args.apply) {
    if (args.confirmedProjectId !== projectId) {
      throw new Error(
        "Apply mode requires --confirm-maintenance-window=<exact-active-project-id>."
      );
    }
    return;
  }
  if (args.confirmedProjectId) {
    throw new Error("The maintenance-window confirmation is valid only together with --apply.");
  }
}

/**
 * Resolves the active project from authoritative Admin SDK / Firebase runtime
 * configuration only. Never guesses from ambient defaults.
 */
function resolveProjectId(app, env = process.env) {
  if (app && app.options && app.options.projectId) return app.options.projectId;
  if (env.GCLOUD_PROJECT) return env.GCLOUD_PROJECT;
  if (env.GOOGLE_CLOUD_PROJECT) return env.GOOGLE_CLOUD_PROJECT;
  if (env.FIREBASE_CONFIG) {
    try {
      const config = JSON.parse(env.FIREBASE_CONFIG);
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

function timestampToIso(timestamp, path) {
  if (!timestamp || typeof timestamp.toDate !== "function") {
    throw new Error(`Missing Firestore source timestamp for ${path}`);
  }
  const date = timestamp.toDate();
  if (!(date instanceof Date) || !Number.isFinite(date.getTime())) {
    throw new Error(`Invalid Firestore source timestamp for ${path}`);
  }
  return date.toISOString();
}

function sourceTimestamp(snapshot) {
  return timestampToIso(snapshot.updateTime || snapshot.createTime, snapshot.ref.path);
}

/** ISO-8601 UTC strings produced by toISOString() compare lexicographically. */
function laterTimestamp(left, right) {
  if (typeof left !== "string" || left.length === 0) return right;
  if (typeof right !== "string" || right.length === 0) return left;
  return left >= right ? left : right;
}

function normalizePageSize(pageSize) {
  if (pageSize === undefined) return DEFAULT_PAGE_SIZE;
  if (!Number.isSafeInteger(pageSize) || pageSize < 1) {
    throw new Error("pageSize must be a positive integer");
  }
  return Math.min(pageSize, FIRESTORE_MAX_BATCH_WRITES);
}

function normalizeMaxBatchWrites(maxBatchWrites) {
  const value = maxBatchWrites === undefined ? DEFAULT_MAX_BATCH_WRITES : maxBatchWrites;
  if (!Number.isSafeInteger(value) || value < 1) {
    throw new Error("maxBatchWrites must be a positive integer");
  }
  return Math.min(value, FIRESTORE_MAX_BATCH_WRITES);
}

async function forEachDocument(collectionRef, visitor, pageSize = DEFAULT_PAGE_SIZE) {
  const limit = normalizePageSize(pageSize);
  let lastDocument = null;
  let visited = 0;
  while (true) {
    let query = collectionRef.orderBy(admin.firestore.FieldPath.documentId()).limit(limit);
    if (lastDocument) query = query.startAfter(lastDocument);
    const page = await query.get();
    if (page.empty) break;

    for (const document of page.docs) {
      await visitor(document);
      visited += 1;
    }
    lastDocument = page.docs[page.docs.length - 1];
    if (page.size < limit) break;
  }
  return visited;
}

/**
 * Counts Firestore write operations and commits in batches below the hard limit.
 * Dry-run records the planned operations without creating or committing a batch.
 */
function createBatchWriter(db, options) {
  const apply = options && options.apply === true;
  const maxBatchWrites = normalizeMaxBatchWrites(options && options.maxBatchWrites);
  let batch = apply ? db.batch() : null;
  let pending = 0;
  let total = 0;
  let commits = 0;
  let largestBatch = 0;

  async function flush() {
    if (!apply || pending === 0) {
      pending = 0;
      return;
    }
    largestBatch = Math.max(largestBatch, pending);
    await batch.commit();
    commits += 1;
    batch = db.batch();
    pending = 0;
  }

  async function enqueue(operation) {
    if (apply) operation(batch);
    pending += 1;
    total += 1;
    if (pending >= maxBatchWrites) await flush();
  }

  return {
    set(ref, data, setOptions) {
      return enqueue((target) => target.set(ref, data, setOptions));
    },
    update(ref, data) {
      return enqueue((target) => target.update(ref, data));
    },
    flush,
    stats() {
      return { writesPlanned: total, batchCommits: commits, largestBatch };
    },
    limit: maxBatchWrites
  };
}

function isCounter(value) {
  return COUNTERS.includes(value);
}

function stateEntry(snapshot) {
  const counter = snapshot.get("counter");
  if (!isCounter(counter)) return null;
  const isPresent = snapshot.get("isPresent");
  const eventTimestamp = snapshot.get("eventTimestamp");
  return {
    postId: snapshot.get("postId"),
    counter,
    isPresent: isPresent === true,
    eventTimestamp: typeof eventTimestamp === "string" ? eventTimestamp : ""
  };
}

function collectCurrentCounters(postSnapshot) {
  const value = {};
  for (const counter of COUNTERS) {
    const stored = postSnapshot.get(counter);
    value[counter] = Number.isSafeInteger(stored) && stored >= 0 ? stored : null;
  }
  return value;
}

/**
 * Scans authoritative sources, reconciles post aggregates, and repairs
 * communityCounterState. Returns a summary; performs writes only when apply=true.
 */
async function reconcileCommunityCounters(options) {
  const db = options.db;
  const apply = options.apply === true;
  const pageSize = normalizePageSize(options.pageSize);
  const maxBatchWrites = normalizeMaxBatchWrites(options.maxBatchWrites);
  const runTimestamp = options.runTimestamp || new Date().toISOString();
  const logger = options.logger || console;

  if (!db) throw new Error("A Firestore database handle is required.");

  const writer = createBatchWriter(db, { apply, maxBatchWrites });
  const expectedState = new Map();
  const postPlans = [];
  let postsScanned = 0;
  let likesScanned = 0;
  let publishedCommentsScanned = 0;
  let pendingCommentsExcluded = 0;

  await forEachDocument(db.collection("communityPosts"), async (post) => {
    postsScanned += 1;
    let likeCount = 0;
    let commentCount = 0;

    await forEachDocument(post.ref.collection("likes"), async (like) => {
      const eventTimestamp = sourceTimestamp(like);
      const path = like.ref.path;
      expectedState.set(stateDocumentId(path), {
        postId: post.id,
        counter: "likeCount",
        eventTimestamp,
        engagementPath: path
      });
      likeCount += 1;
      likesScanned += 1;
    }, pageSize);

    await forEachDocument(post.ref.collection("comments"), async (comment) => {
      const status = comment.get("moderationStatus");
      if (status !== "PUBLISHED") {
        if (status === "PENDING") pendingCommentsExcluded += 1;
        return;
      }
      const eventTimestamp = sourceTimestamp(comment);
      const path = comment.ref.path;
      expectedState.set(stateDocumentId(path), {
        postId: post.id,
        counter: "commentCount",
        eventTimestamp,
        engagementPath: path
      });
      commentCount += 1;
      publishedCommentsScanned += 1;
    }, pageSize);

    const current = collectCurrentCounters(post);
    postPlans.push({
      ref: post.ref,
      likeCount,
      commentCount,
      currentLikeCount: current.likeCount,
      currentCommentCount: current.commentCount
    });
  }, pageSize);

  const existingState = new Map();
  await forEachDocument(db.collection("communityCounterState"), async (state) => {
    const entry = stateEntry(state);
    if (entry) existingState.set(state.id, entry);
  }, pageSize);

  let stateDocumentsPlanned = 0;
  let staleStateDocuments = 0;
  let stateDocumentsMarkedAbsentPlanned = 0;

  for (const [stateId, desired] of expectedState.entries()) {
    const existing = existingState.get(stateId);
    const eventTimestamp = laterTimestamp(existing && existing.eventTimestamp, desired.eventTimestamp);
    const unchanged = existing &&
      existing.isPresent === true &&
      existing.postId === desired.postId &&
      existing.counter === desired.counter &&
      existing.eventTimestamp === eventTimestamp;
    if (unchanged) continue;

    await writer.set(
      db.collection("communityCounterState").doc(stateId),
      {
        postId: desired.postId,
        counter: desired.counter,
        isPresent: true,
        eventTimestamp,
        engagementPath: desired.engagementPath,
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      },
      { merge: true }
    );
    stateDocumentsPlanned += 1;
  }

  for (const [stateId, existing] of existingState.entries()) {
    if (expectedState.has(stateId)) continue;
    staleStateDocuments += 1;
    if (existing.isPresent === false) continue;

    await writer.set(
      db.collection("communityCounterState").doc(stateId),
      {
        postId: existing.postId,
        counter: existing.counter,
        isPresent: false,
        eventTimestamp: laterTimestamp(existing.eventTimestamp, runTimestamp),
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      },
      { merge: true }
    );
    stateDocumentsPlanned += 1;
    stateDocumentsMarkedAbsentPlanned += 1;
  }

  let postsPlanned = 0;
  for (const plan of postPlans) {
    const hasLikeCount = Number.isSafeInteger(plan.currentLikeCount) && plan.currentLikeCount >= 0;
    const hasCommentCount = Number.isSafeInteger(plan.currentCommentCount) && plan.currentCommentCount >= 0;
    if (hasLikeCount && hasCommentCount &&
        plan.currentLikeCount === plan.likeCount &&
        plan.currentCommentCount === plan.commentCount) {
      continue;
    }
    await writer.update(plan.ref, {
      likeCount: plan.likeCount,
      commentCount: plan.commentCount,
      counterUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
    });
    postsPlanned += 1;
  }

  await writer.flush();
  const writerStats = writer.stats();

  const summary = {
    mode: apply ? "APPLIED" : "DRY_RUN_COMPLETE",
    projectId: options.projectId || null,
    runTimestamp,
    pageSize,
    maxBatchWrites,
    postsScanned,
    likesScanned,
    publishedCommentsScanned,
    pendingCommentsExcluded,
    expectedStateDocuments: expectedState.size,
    existingStateDocuments: existingState.size,
    staleStateDocuments,
    stateDocumentsPlanned,
    stateDocumentsWritten: apply ? stateDocumentsPlanned : 0,
    stateDocumentsMarkedAbsent: apply ? stateDocumentsMarkedAbsentPlanned : 0,
    postsPlanned,
    postsUpdated: apply ? postsPlanned : 0,
    countersReconciled: apply ? postsPlanned : 0,
    writesPlanned: writerStats.writesPlanned,
    batchCommits: writerStats.batchCommits,
    largestBatch: writerStats.largestBatch,
    writesPerformed: apply && writerStats.writesPlanned > 0
  };

  if (logger && typeof logger.log === "function") {
    logger.log(JSON.stringify(summary));
    if (!apply) {
      logger.log(
        "No Firestore writes were performed. Re-run with --apply, --project, and the exact maintenance-window confirmation only during an approved maintenance window with engagement triggers paused."
      );
    }
  }
  return summary;
}

async function runBackfill(options) {
  const db = options.db;
  const args = options.args || { apply: false, confirmedProjectId: null, projectId: null };
  const projectId = options.projectId || null;
  validateProjectConfirmation(args, projectId);

  if (options.logger && typeof options.logger.log === "function") {
    options.logger.log(JSON.stringify({
      mode: args.apply ? "APPLY" : "DRY_RUN",
      projectId,
      pageSize: normalizePageSize(options.pageSize),
      maxBatchWrites: normalizeMaxBatchWrites(options.maxBatchWrites)
    }));
  }

  return reconcileCommunityCounters({
    db,
    apply: args.apply,
    pageSize: options.pageSize,
    maxBatchWrites: options.maxBatchWrites,
    runTimestamp: options.runTimestamp,
    logger: options.logger,
    projectId
  });
}

async function main(argv = process.argv.slice(2), dependencies = {}) {
  const adminModule = dependencies.admin || admin;
  if (!dependencies.admin && adminModule.apps.length === 0) {
    adminModule.initializeApp();
  }
  const app = dependencies.app || adminModule.app();
  const args = parseArgs(argv);
  const activeProjectId =
    dependencies.activeProjectId || resolveProjectId(app, dependencies.env || process.env);
  validateProjectConfirmation(args, activeProjectId);
  const projectId = activeProjectId;
  const db = dependencies.db || adminModule.firestore();
  const runTimestamp = dependencies.runTimestamp || new Date().toISOString();
  const pageSize = dependencies.pageSize || DEFAULT_PAGE_SIZE;
  const maxBatchWrites = dependencies.maxBatchWrites || DEFAULT_MAX_BATCH_WRITES;

  console.log(JSON.stringify({
    mode: args.apply ? "APPLY" : "DRY_RUN",
    projectId,
    pageSize,
    maxBatchWrites
  }));

  const result = await reconcileCommunityCounters({
    db,
    apply: args.apply,
    projectId,
    runTimestamp,
    pageSize,
    maxBatchWrites
  });

  if (!args.apply) {
    console.log(
      "No Firestore writes were performed. Re-run with --apply, --project, and the exact maintenance-window confirmation only during an approved maintenance window with engagement triggers paused."
    );
  }
  return result;
}

if (require.main === module) {
  main().catch((error) => {
    // Do not print credentials, environment variables, or full Firestore payloads.
    console.error(
      `Community counter backfill failed: ${
        error && error.message ? error.message : "unknown error"
      }`
    );
    process.exitCode = 1;
  });
}

module.exports = {
  COUNTERS,
  DEFAULT_PAGE_SIZE,
  DEFAULT_MAX_BATCH_WRITES,
  FIRESTORE_MAX_BATCH_WRITES,
  parseArgs,
  validateProjectConfirmation,
  resolveProjectId,
  stateDocumentId,
  sourceTimestamp,
  laterTimestamp,
  forEachDocument,
  createBatchWriter,
  reconcileCommunityCounters,
  collectCurrentCounters,
  runBackfill,
  main
};
