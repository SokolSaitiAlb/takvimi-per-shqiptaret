const { expect } = require("chai");
const {
  stateDocumentId,
  parseArgs,
  validateProjectConfirmation,
  reconcileCommunityCounters,
  runBackfill,
  createBatchWriter,
  FIRESTORE_MAX_BATCH_WRITES
} = require("../scripts/backfillCommunityCounters");

const BASE_MS = Date.parse("2026-12-04T10:00:00.000Z");

function iso(offsetMs) {
  return new Date(BASE_MS + offsetMs).toISOString();
}

function fakeTimestamp(millis) {
  return {
    toDate: () => new Date(millis),
    toMillis: () => millis,
    isEqual: (other) => other && other.toMillis() === millis
  };
}

function isServerTimestamp(value) {
  return Boolean(value) && value.constructor && value.constructor.name === "ServerTimestampTransform";
}

class FakeSnapshot {
  constructor(db, path) {
    this.db = db;
    this.id = path.split("/").pop();
    this.ref = new FakeDocumentRef(db, path);
    const entry = db.docs.get(path);
    this.exists = Boolean(entry);
    this._data = entry ? entry.data : undefined;
    this.updateTime = entry ? fakeTimestamp(entry.updateTimeMs) : undefined;
    this.createTime = this.updateTime;
  }

  data() {
    return this._data ? { ...this._data } : undefined;
  }

  get(field) {
    return this._data ? this._data[field] : undefined;
  }
}

class FakeDocumentRef {
  constructor(db, path) {
    this.db = db;
    this.path = path;
    this.id = path.split("/").pop();
  }

  collection(name) {
    return new FakeCollectionRef(this.db, `${this.path}/${name}`);
  }

  async get() {
    return new FakeSnapshot(this.db, this.path);
  }
}

class FakeQuery {
  constructor(db, collectionPath) {
    this.db = db;
    this.collectionPath = collectionPath;
    this._limit = 100;
    this._after = null;
  }

  orderBy() {
    return this;
  }

  limit(value) {
    this._limit = value;
    return this;
  }

  startAfter(snapshot) {
    this._after = snapshot.ref ? snapshot.ref.path : snapshot;
    return this;
  }

  async get() {
    const prefix = `${this.collectionPath}/`;
    let paths = Array.from(this.db.docs.keys())
      .filter((path) => path.startsWith(prefix) && !path.slice(prefix.length).includes("/"))
      .sort();
    if (this._after) paths = paths.filter((path) => path > this._after);
    const page = paths.slice(0, this._limit);
    this.db.queryPages.push({
      collection: this.collectionPath,
      limit: this._limit,
      size: page.length,
      after: this._after
    });
    const docs = page.map((path) => new FakeSnapshot(this.db, path));
    return {
      docs,
      size: docs.length,
      empty: docs.length === 0
    };
  }
}

class FakeCollectionRef {
  constructor(db, path) {
    this.db = db;
    this.path = path;
  }

  doc(id) {
    return new FakeDocumentRef(this.db, `${this.path}/${id}`);
  }

  orderBy() {
    return new FakeQuery(this.db, this.path);
  }
}

class FakeBatch {
  constructor(db) {
    this.db = db;
    this.operations = [];
    this.committed = false;
  }

  set(ref, data, options) {
    this.operations.push({ type: "set", ref, data, options: options || {} });
  }

  update(ref, data) {
    this.operations.push({ type: "update", ref, data });
  }

  async commit() {
    if (this.committed) throw new Error("Fake batch committed twice");
    if (this.operations.length > FIRESTORE_MAX_BATCH_WRITES) {
      throw new Error("Fake Firestore rejected oversized batch");
    }
    this.committed = true;
    for (const operation of this.operations) {
      const existing = this.db.docs.get(operation.ref.path);
      if (operation.type === "update") {
        if (!existing) throw new Error(`Fake update of missing document ${operation.ref.path}`);
        this.db.docs.set(operation.ref.path, {
          data: { ...existing.data, ...sanitize(operation.data) },
          updateTimeMs: BASE_MS
        });
      } else {
        const base = operation.options.merge && existing ? existing.data : {};
        this.db.docs.set(operation.ref.path, {
          data: { ...base, ...sanitize(operation.data) },
          updateTimeMs: BASE_MS
        });
      }
    }
    this.db.committedBatches.push(this.operations.map((operation) => operation.ref.path));
  }
}

function sanitize(data) {
  const result = {};
  for (const [key, value] of Object.entries(data)) {
    result[key] = isServerTimestamp(value) ? "SERVER_TIMESTAMP" : value;
  }
  return result;
}

class FakeFirestore {
  constructor() {
    this.docs = new Map();
    this.committedBatches = [];
    this.queryPages = [];
  }

  collection(path) {
    return new FakeCollectionRef(this, path);
  }

  batch() {
    return new FakeBatch(this);
  }

  seed(path, data, updateTimeMs = BASE_MS) {
    this.docs.set(path, { data: { ...data }, updateTimeMs });
  }

  read(path) {
    const entry = this.docs.get(path);
    return entry ? { ...entry.data } : undefined;
  }

  async runTransaction(callback) {
    const operations = [];
    const transaction = {
      get: async (ref) => new FakeSnapshot(this, ref.path),
      set: (ref, data) => operations.push({ type: "set", ref, data }),
      update: (ref, data) => operations.push({ type: "update", ref, data })
    };
    await callback(transaction);
    for (const operation of operations) {
      const existing = this.docs.get(operation.ref.path);
      if (operation.type === "update") {
        if (!existing) throw new Error(`Fake transaction update of missing ${operation.ref.path}`);
        this.docs.set(operation.ref.path, {
          data: { ...existing.data, ...sanitize(operation.data) },
          updateTimeMs: BASE_MS
        });
      } else {
        this.docs.set(operation.ref.path, {
          data: { ...sanitize(operation.data) },
          updateTimeMs: BASE_MS
        });
      }
    }
  }
}

function seedPost(db, postId, options = {}) {
  db.seed(`communityPosts/${postId}`, {
    likeCount: options.likeCount === undefined ? 0 : options.likeCount,
    commentCount: options.commentCount === undefined ? 0 : options.commentCount,
    moderationStatus: "PUBLISHED",
    authorId: "author-1"
  }, BASE_MS);
}

function seedLike(db, postId, engagementId, updateTimeMs) {
  const path = `communityPosts/${postId}/likes/${engagementId}`;
  db.seed(path, { createdAt: updateTimeMs }, updateTimeMs);
  return path;
}

function seedComment(db, postId, engagementId, status, updateTimeMs) {
  const path = `communityPosts/${postId}/comments/${engagementId}`;
  db.seed(path, { moderationStatus: status, authorId: "author-1", text: "x" }, updateTimeMs);
  return path;
}

function seedState(db, engagementPath, data, updateTimeMs = BASE_MS) {
  const id = stateDocumentId(engagementPath);
  db.seed(`communityCounterState/${id}`, data, updateTimeMs);
  return id;
}

function statePathFor(engagementPath) {
  return `communityCounterState/${stateDocumentId(engagementPath)}`;
}

const RUN_TIMESTAMP = iso(60_000);
const APPLY_ARGS = {
  apply: true,
  confirmedProjectId: "demo-project"
};

describe("GIT.17B community counter backfill", function () {
  describe("argument and project validation", function () {
    it("defaults to dry-run and requires an exact project confirmation for apply", function () {
      expect(parseArgs([]).apply).to.equal(false);
      expect(() => validateProjectConfirmation({ apply: false, confirmedProjectId: null }, null))
        .to.throw("Cannot determine");
      expect(() => validateProjectConfirmation(APPLY_ARGS, "other-project"))
        .to.throw("--confirm-maintenance-window");
      expect(() => validateProjectConfirmation({ apply: true, confirmedProjectId: null }, "demo-project"))
        .to.throw("--confirm-maintenance-window");
      expect(() => validateProjectConfirmation(APPLY_ARGS, "demo-project")).to.not.throw();
    });

    it("rejects a maintenance-window confirmation in dry-run", function () {
      expect(() => validateProjectConfirmation(
        { apply: false, confirmedProjectId: "demo-project" },
        "demo-project"
      )).to.throw("valid only together with --apply");
    });

    it("refuses apply before touching Firestore when project confirmation is wrong", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1");
      let failed = false;
      try {
        await runBackfill({
          db,
          args: { apply: true, confirmedProjectId: "wrong-project" },
          projectId: "demo-project",
          runTimestamp: RUN_TIMESTAMP,
          logger: null
        });
      } catch (error) {
        failed = /--confirm-maintenance-window/.test(error.message);
      }
      expect(failed).to.equal(true);
      expect(db.committedBatches).to.have.length(0);
      expect(db.read("communityPosts/post-1").likeCount).to.equal(0);
    });
  });

  describe("stale state reconciliation", function () {
    it("marks state for a deleted engagement absent and recomputes the aggregate", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 4, commentCount: 2 });
      const deletedLike = "communityPosts/post-1/likes/user-deleted";
      db.seed(deletedLike, { createdAt: BASE_MS }, BASE_MS);
      seedState(db, deletedLike, {
        postId: "post-1",
        counter: "likeCount",
        isPresent: true,
        eventTimestamp: iso(-10_000)
      });
      db.docs.delete(deletedLike);

      const summary = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      const state = db.read(statePathFor(deletedLike));
      expect(state.isPresent).to.equal(false);
      expect(state.eventTimestamp).to.equal(RUN_TIMESTAMP);
      expect(db.read("communityPosts/post-1").likeCount).to.equal(0);
      expect(db.read("communityPosts/post-1").commentCount).to.equal(0);
      expect(summary.staleStateDocuments).to.equal(1);
      expect(summary.stateDocumentsMarkedAbsent).to.equal(1);
    });

    it("does not move a newer trigger timestamp backwards when creating a tombstone", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1");
      const deletedComment = "communityPosts/post-1/comments/comment-deleted";
      seedState(db, deletedComment, {
        postId: "post-1",
        counter: "commentCount",
        isPresent: true,
        eventTimestamp: iso(120_000)
      });

      await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      expect(db.read(statePathFor(deletedComment)).eventTimestamp).to.equal(iso(120_000));
    });
  });

  describe("delete and recreate with the same engagement ID", function () {
    it("represents the recreated engagement as present and counts it once", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 0 });
      const likePath = seedLike(db, "post-1", "user-1", BASE_MS + 5_000);
      seedState(db, likePath, {
        postId: "post-1",
        counter: "likeCount",
        isPresent: false,
        eventTimestamp: iso(2_000)
      });

      const summary = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      const state = db.read(statePathFor(likePath));
      expect(state.isPresent).to.equal(true);
      expect(state.eventTimestamp).to.equal(iso(5_000));
      expect(db.read("communityPosts/post-1").likeCount).to.equal(1);
      expect(summary.stateDocumentsMarkedAbsent).to.equal(0);
    });
  });

  describe("coordination with live triggers", function () {
    it("keeps the backfilled state authoritative for stale and duplicate trigger events", async function () {
      const { CommunityCounterService } = require("../lib/communityCounters");
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 1 });
      const likePath = seedLike(db, "post-1", "user-1", BASE_MS + 5_000);

      await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      const service = new CommunityCounterService(db);
      await service.applyStateEvent(
        "duplicate-create-event",
        likePath,
        "post-1",
        "likeCount",
        true,
        iso(5_000)
      );
      await service.applyStateEvent(
        "duplicate-create-event",
        likePath,
        "post-1",
        "likeCount",
        true,
        iso(5_000)
      );
      expect(db.read("communityPosts/post-1").likeCount).to.equal(1);

      await service.applyStateEvent(
        "newer-delete-event",
        likePath,
        "post-1",
        "likeCount",
        false,
        iso(6_000)
      );
      expect(db.read("communityPosts/post-1").likeCount).to.equal(0);
    });
  });

  describe("idempotency and timestamp preservation", function () {
    it("produces no writes on a repeated reconciliation", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 1 });
      seedLike(db, "post-1", "user-1", BASE_MS + 1_000);

      const first = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });
      const firstBatches = db.committedBatches.length;
      const second = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: iso(120_000)
      });

      expect(first.writesPlanned).to.be.greaterThan(0);
      expect(second.writesPlanned).to.equal(0);
      expect(second.stateDocumentsWritten).to.equal(0);
      expect(second.postsUpdated).to.equal(0);
      expect(second.writesPerformed).to.equal(false);
      expect(db.committedBatches.length).to.equal(firstBatches);
    });

    it("does not lower a newer state event timestamp from a trigger", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 1 });
      const likePath = seedLike(db, "post-1", "user-1", BASE_MS + 1_000);
      seedState(db, likePath, {
        postId: "post-1",
        counter: "likeCount",
        isPresent: true,
        eventTimestamp: iso(20_000)
      });

      const summary = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      expect(db.read(statePathFor(likePath)).eventTimestamp).to.equal(iso(20_000));
      expect(db.read("communityPosts/post-1").likeCount).to.equal(1);
      expect(summary.stateDocumentsWritten).to.equal(0);
    });

    it("does not rewrite equal post counters or counterUpdatedAt", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 1, commentCount: 0 });
      db.seed("communityPosts/post-1", {
        ...db.read("communityPosts/post-1"),
        counterUpdatedAt: "ORIGINAL_TRIGGER_VALUE"
      }, BASE_MS);
      seedLike(db, "post-1", "user-1", BASE_MS + 1_000);

      const summary = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      expect(summary.postsUpdated).to.equal(0);
      expect(db.read("communityPosts/post-1").counterUpdatedAt).to.equal("ORIGINAL_TRIGGER_VALUE");
    });
  });

  describe("published versus pending comments", function () {
    it("counts only published comments and tombstones a pending comment state", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { commentCount: 9 });
      const published = seedComment(db, "post-1", "published-comment", "PUBLISHED", BASE_MS + 1_000);
      const pending = seedComment(db, "post-1", "pending-comment", "PENDING", BASE_MS + 2_000);
      seedComment(db, "post-1", "rejected-comment", "REJECTED", BASE_MS + 3_000);
      seedState(db, pending, {
        postId: "post-1",
        counter: "commentCount",
        isPresent: true,
        eventTimestamp: iso(0)
      });

      const summary = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP
      });

      expect(summary.publishedCommentsScanned).to.equal(1);
      expect(summary.pendingCommentsExcluded).to.equal(1);
      expect(db.read("communityPosts/post-1").commentCount).to.equal(1);
      expect(db.read(statePathFor(published)).isPresent).to.equal(true);
      expect(db.read(statePathFor(published)).engagementPath).to.equal(published);
      expect(db.read(statePathFor(pending)).isPresent).to.equal(false);
      expect(db.read(statePathFor("communityPosts/post-1/comments/rejected-comment"))).to.equal(undefined);
    });
  });

  describe("pagination and batch limits", function () {
    it("paginates every engagement without skipping or duplicating documents", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 250 });
      for (let index = 0; index < 250; index += 1) {
        seedLike(db, "post-1", `user-${String(index).padStart(3, "0")}`, BASE_MS + index);
      }

      const summary = await reconcileCommunityCounters({
        db,
        apply: false,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP,
        pageSize: 7
      });

      expect(summary.likesScanned).to.equal(250);
      expect(summary.expectedStateDocuments).to.equal(250);
      const likePages = db.queryPages.filter((page) => page.collection.endsWith("/likes"));
      expect(likePages.length).to.equal(Math.ceil(250 / 7));
      for (const page of likePages) expect(page.size).to.be.at.most(7);
    });

    it("never commits more operations than the configured batch limit", async function () {
      const db = new FakeFirestore();
      // Stored counter intentionally differs from the recomputed value so the
      // post update is part of the same batched write stream.
      seedPost(db, "post-1", { likeCount: 0 });
      for (let index = 0; index < 12; index += 1) {
        seedLike(db, "post-1", `user-${index}`, BASE_MS + index);
      }

      const summary = await reconcileCommunityCounters({
        db,
        apply: true,
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP,
        maxBatchWrites: 3
      });

      expect(summary.largestBatch).to.be.at.most(3);
      expect(db.committedBatches.length).to.be.greaterThan(1);
      for (const batch of db.committedBatches) expect(batch.length).to.be.at.most(3);
      expect(summary.stateDocumentsWritten).to.equal(12);
      expect(summary.postsUpdated).to.equal(1);
    });

    it("clamps a requested batch limit to the Firestore hard limit", function () {
      const db = new FakeFirestore();
      const writer = createBatchWriter(db, { apply: true, maxBatchWrites: 100000 });
      expect(writer.limit).to.equal(FIRESTORE_MAX_BATCH_WRITES);
    });
  });

  describe("dry-run behavior", function () {
    it("reports planned work without committing or mutating any document", async function () {
      const db = new FakeFirestore();
      seedPost(db, "post-1", { likeCount: 7 });
      const likePath = seedLike(db, "post-1", "user-1", BASE_MS + 1_000);
      const deletedLike = "communityPosts/post-1/likes/user-deleted";
      seedState(db, deletedLike, {
        postId: "post-1",
        counter: "likeCount",
        isPresent: true,
        eventTimestamp: iso(-1_000)
      });
      const beforePost = db.read("communityPosts/post-1");
      const beforeState = db.read(statePathFor(deletedLike));

      const summary = await runBackfill({
        db,
        args: { apply: false, confirmedProjectId: null },
        projectId: "demo-project",
        runTimestamp: RUN_TIMESTAMP,
        logger: null
      });

      expect(summary.mode).to.equal("DRY_RUN_COMPLETE");
      expect(summary.writesPerformed).to.equal(false);
      expect(summary.writesPlanned).to.be.greaterThan(0);
      expect(summary.stateDocumentsWritten).to.equal(0);
      expect(summary.postsUpdated).to.equal(0);
      expect(db.committedBatches).to.have.length(0);
      expect(db.read("communityPosts/post-1")).to.deep.equal(beforePost);
      expect(db.read(statePathFor(deletedLike))).to.deep.equal(beforeState);
      expect(db.read(statePathFor(likePath))).to.equal(undefined);
    });
  });
});
