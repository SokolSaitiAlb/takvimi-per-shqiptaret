#!/usr/bin/env node
"use strict";

/**
 * One-time purge of legacy leaderboard entries written by untrusted clients.
 * Default mode is read-only. Apply requires:
 *   node scripts/purgeUntrustedLeaderboardEntries.js --apply \
 *     --confirm-project=<project-id> --confirm-delete-untrusted-leaderboards
 *
 * Run only after exporting a backup and during an approved maintenance window.
 */
const admin = require("firebase-admin");

const PAGE_SIZE = 100;
const MAX_BATCH_WRITES = 400;
const PERIODS = ["WEEKLY", "MONTHLY", "ALL_TIME"];
const CATEGORIES = ["OVERALL_KHAIR", "DHIKR", "QURAN", "FASTING", "PRAYER"];

function parseArgs(argv) {
  const projectArg = argv.find(value => value.startsWith("--confirm-project="));
  return {
    apply: argv.includes("--apply"),
    confirmedProject: projectArg ? projectArg.slice("--confirm-project=".length) : null,
    explicitDeleteConfirmation: argv.includes("--confirm-delete-untrusted-leaderboards")
  };
}

function getProjectId(app) {
  if (app.options.projectId) return app.options.projectId;
  if (process.env.GCLOUD_PROJECT) return process.env.GCLOUD_PROJECT;
  if (process.env.GOOGLE_CLOUD_PROJECT) return process.env.GOOGLE_CLOUD_PROJECT;
  if (process.env.FIREBASE_CONFIG) {
    try {
      const config = JSON.parse(process.env.FIREBASE_CONFIG);
      if (config.projectId) return config.projectId;
    } catch (_) {
      // Fail closed below.
    }
  }
  return null;
}

async function main() {
  const args = parseArgs(process.argv.slice(2));
  if (admin.apps.length === 0) admin.initializeApp();
  const app = admin.app();
  const projectId = getProjectId(app);

  if (!projectId) throw new Error("Cannot determine Firebase project ID; refusing to continue.");
  if (args.apply && args.confirmedProject !== projectId) {
    throw new Error("Apply mode requires --confirm-project=<exact-active-project-id>.");
  }
  if (args.apply && !args.explicitDeleteConfirmation) {
    throw new Error("Apply mode requires --confirm-delete-untrusted-leaderboards.");
  }
  if (!args.apply && (args.confirmedProject || args.explicitDeleteConfirmation)) {
    throw new Error("Deletion confirmations are accepted only together with --apply.");
  }

  const db = admin.firestore();
  let boardsScanned = 0;
  let scanned = 0;
  let deleted = 0;
  let batch = db.batch();
  let batchWrites = 0;

  async function flush() {
    if (!args.apply || batchWrites === 0) return;
    await batch.commit();
    batch = db.batch();
    batchWrites = 0;
  }

  // Enumerate known board IDs explicitly: Firestore does not list a parent
  // document merely because it has a rankings subcollection.
  for (const period of PERIODS) {
    for (const category of CATEGORIES) {
      boardsScanned += 1;
      const rankings = db.collection("communityLeaderboards")
        .doc(`${period}_${category}`)
        .collection("rankings");
      let lastDocument = null;

      while (true) {
        let query = rankings
          .orderBy(admin.firestore.FieldPath.documentId())
          .limit(PAGE_SIZE);
        if (lastDocument) query = query.startAfter(lastDocument);
        const page = await query.get();
        if (page.empty) break;

        for (const ranking of page.docs) {
          scanned += 1;
          if (args.apply) {
            batch.delete(ranking.ref);
            batchWrites += 1;
            deleted += 1;
            if (batchWrites >= MAX_BATCH_WRITES) await flush();
          }
        }

        lastDocument = page.docs[page.docs.length - 1];
        if (page.size < PAGE_SIZE) break;
      }
    }
  }

  await flush();
  console.log(JSON.stringify({
    mode: args.apply ? "APPLIED" : "DRY_RUN_COMPLETE",
    projectId,
    boardKeysScanned: boardsScanned,
    rankingDocumentsFound: scanned,
    rankingDocumentsDeleted: args.apply ? deleted : 0,
    writesPerformed: args.apply
  }));

  if (!args.apply) {
    console.log("No writes performed. Export a backup and use both explicit apply confirmations only after approval.");
  }
}

main().catch(error => {
  console.error(`Leaderboard cleanup failed: ${error && error.message ? error.message : "unknown error"}`);
  process.exitCode = 1;
});
