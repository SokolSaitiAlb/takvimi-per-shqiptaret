import { expect } from "chai";
import * as admin from "firebase-admin";
import { EntitlementAuthorityService } from "../entitlementAuthority";
import { GooglePlaySubscriptionStatus } from "../googlePlayService";

try { admin.initializeApp(); } catch (e) { /* already initialized */ }

function makeFakeDb(initialRegistry: Record<string, any> = {}) {
  const store: Record<string, any> = {};
  for (const [k, v] of Object.entries(initialRegistry)) {
    store[`purchaseTokenRegistry/${k}`] = v;
  }
  const writes: { path: string; data: any; opts?: any }[] = [];
  let autoId = 0;
  function makeDocRef(path: string): any {
    return {
      path,
      get: async () => {
        const d = store[path];
        return { exists: !!d, data: () => d };
      },
      collection: (name: string) => makeCollection(`${path}/${name}`)
    };
  }
  function makeCollection(path: string): any {
    return {
      doc: (id?: string) => {
        const docId = id != null ? id : `auto_${++autoId}`;
        return makeDocRef(`${path}/${docId}`);
      }
    };
  }
  const db: any = {
    collection: (name: string) => makeCollection(name),
    runTransaction: async (fn: (tx: any) => Promise<any>) => {
      const tx: any = {
        set: (ref: any, data: any, opts?: any) => { writes.push({ path: ref.path, data, opts }); },
        get: async (ref: any) => {
          const d = store[ref.path];
          return { exists: !!d, data: () => d };
        }
      };
      const res = await fn(tx);
      // persist sets into store for dedup (best effort)
      for (const w of writes) {
        if (w.path.startsWith("rtdnProcessedMessages/")) {
          const prev = store[w.path] || {};
          store[w.path] = { ...prev, ...w.data };
        }
      }
      return res;
    }
  };
  return { db, writes, store };
}

function makeStatus(overrides: Partial<GooglePlaySubscriptionStatus> = {}): GooglePlaySubscriptionStatus {
  const future = Date.now() + 30 * 24 * 60 * 60 * 1000;
  return {
    isValid: true,
    productId: "supporter_monthly",
    orderId: "GPA.123",
    expiryTimeMillis: future,
    autoRenewing: true,
    subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
    acknowledgementState: "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED",
    ...overrides
  };
}

function makeGpService(impl: (token: string, expected?: string) => Promise<GooglePlaySubscriptionStatus>) {
  return { getSubscriptionState: impl } as any;
}

const uid = "user_abc123xyz";
const token = "tok_valid_1234567890";

function makeRtdn(overrides: any = {}) {
  return {
    version: "1.0",
    packageName: "com.albkestrel.takvimi_per_shqiptaret",
    eventTimeMillis: "123",
    subscriptionNotification: {
      version: "1.0",
      notificationType: 1,
      purchaseToken: token,
      subscriptionId: "supporter_monthly",
      ...overrides.sub
    },
    ...overrides.top
  };
}

describe("Phase 3.32E — RTDN Security", () => {
  // ---------- Package validation ----------
  describe("package validation", () => {
    it("correct production package accepted", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-1");
      const entitlementWrites = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(entitlementWrites.length).to.be.greaterThan(0);
    });

    for (const pkg of ["com.aistudio.takvimi.kwtp", "com.evil.app", "", "   "]) {
      it(`package "${pkg}" rejected with zero writes`, async () => {
        const { db, writes } = makeFakeDb();
        const gp = makeGpService(async () => makeStatus());
        const svc = new EntitlementAuthorityService(db, gp);
        await svc.handleRtdnNotification(makeRtdn({ top: { packageName: pkg } }), "msg-pkg-" + pkg);
        const entitlementWrites = writes.filter(w => w.path.includes("/entitlements/supporter"));
        expect(entitlementWrites.length).to.equal(0);
      });
    }

    it("missing package rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const payload: any = makeRtdn();
      delete payload.packageName;
      await svc.handleRtdnNotification(payload, "msg-nopkg");
      const entitlementWrites = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(entitlementWrites.length).to.equal(0);
    });
  });

  // ---------- Product identity ----------
  describe("product identity", () => {
    it("valid monthly accepted", async () => {
      const { db, writes } = makeFakeDb({ [require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex")]: { uid } });
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_monthly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "supporter_monthly" } }), "msg-m1");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew).to.exist;
      expect(ew!.data.productId).to.equal("supporter_monthly");
    });

    it("valid yearly accepted", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid, productId: "supporter_yearly" } });
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_yearly", autoRenewing: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "supporter_yearly", purchaseToken: token } }), "msg-y1");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew).to.exist;
      expect(ew!.data.productId).to.equal("supporter_yearly");
    });

    it("unknown subscriptionId rejected", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "evil_product" } }), "msg-unk");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("missing subscriptionId rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const payload: any = makeRtdn();
      delete payload.subscriptionNotification.subscriptionId;
      await svc.handleRtdnNotification(payload, "msg-missingsub");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("Google Play product mismatch rejected", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_yearly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "supporter_monthly" } }), "msg-gpmismatch");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("verified productId persisted, not subscriptionId", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_monthly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "supporter_monthly" } }), "msg-persist");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew!.data.productId).to.equal("supporter_monthly");
    });

    it("registered product mismatch rejected", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid, productId: "supporter_yearly" } });
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_monthly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "supporter_monthly" } }), "msg-regmismatch");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("RTDN uses registered uid, not an arbitrary uid", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid: "other_user" } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-crossuid");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew).to.exist;
      expect(ew!.path).to.include("other_user");
    });
  });

  // ---------- Deduplication ----------
  describe("deduplication", () => {
    it("first valid notification processed", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-first");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.be.greaterThan(0);
    });

    it("exact duplicate message ID does not repeat successful processing", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-dup");
      await svc.handleRtdnNotification(makeRtdn(), "msg-dup");
      const entitlementWrites = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(entitlementWrites.length).to.equal(1);
    });

    it("failed Google Play verification does not mark event processed", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, store } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => { throw new Error("Google Play API verification failed"); });
      const svc = new EntitlementAuthorityService(db, gp);
      let retryRequested = false;
      try { await svc.handleRtdnNotification(makeRtdn(), "msg-fail"); } catch { retryRequested = true; }
      expect(retryRequested).to.equal(true);
      const dedupDoc = store["rtdnProcessedMessages/msg-fail"];
      expect(dedupDoc).to.exist;
      expect(dedupDoc.state).to.not.equal("PROCESSED");
    });

    it("transient failure can be retried (state FAILED, not permanent lock)", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes, store } = makeFakeDb({ [hash]: { uid } });
      // first attempt fails
      const gpFail = makeGpService(async () => { throw new Error("Google Play API verification failed"); });
      const svcFail = new EntitlementAuthorityService(db, gpFail);
      let retryRequested = false;
      try { await svcFail.handleRtdnNotification(makeRtdn(), "msg-retry"); } catch { retryRequested = true; }
      expect(retryRequested).to.equal(true);
      expect(store["rtdnProcessedMessages/msg-retry"].state).to.equal("FAILED");
      // mark as old lease by tampering claimedAt
      store["rtdnProcessedMessages/msg-retry"].claimedAt = Date.now() - 120000;
      store["rtdnProcessedMessages/msg-retry"].state = "FAILED";
      // second attempt succeeds
      const gpOk = makeGpService(async () => makeStatus());
      const svcOk = new EntitlementAuthorityService(db, gpOk);
      await svcOk.handleRtdnNotification(makeRtdn(), "msg-retry");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.be.greaterThan(0);
    });

    it("RTDN uses registered uid, preventing cross-UID mutation", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid: "other_user" } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-replay");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew).to.exist;
      expect(ew!.path).to.include("other_user");
    });

    it("distinct message IDs for same token handled idempotently at entitlement level", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-a");
      await svc.handleRtdnNotification(makeRtdn(), "msg-b");
      // both process (distinct message ids) but entitlement writes use merge; count may be 2
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.be.greaterThanOrEqual(1);
    });
  });

  // ---------- Notification structure & lifecycle ----------
  describe("notification structure and lifecycle", () => {
    it("test notification does not grant entitlement", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification({ testNotification: { version: "1.0" }, packageName: "com.albkestrel.takvimi_per_shqiptaret" } as any, "msg-test");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("missing subscription notification handled safely", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification({ packageName: "com.albkestrel.takvimi_per_shqiptaret" } as any, "msg-missing");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("invalid notification type rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { notificationType: "bad" as any } }), "msg-badtype");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("missing purchase token rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const payload: any = makeRtdn();
      delete payload.subscriptionNotification.purchaseToken;
      await svc.handleRtdnNotification(payload, "msg-notoken");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("CANCELED policy preserved (active until expiry)", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_CANCELED", autoRenewing: false, isValid: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-cancel");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew!.data.status).to.equal("CANCELLED_BUT_ACTIVE");
      expect(ew!.data.isActive).to.be.true;
    });

    it("IN_GRACE_PERIOD policy preserved", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_IN_GRACE_PERIOD", isValid: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-grace");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew!.data.isActive).to.be.true;
    });

    it("ON_HOLD remains non-active", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_ON_HOLD", isValid: false }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-hold");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew!.data.isActive).to.be.false;
    });

    it("PAUSED remains non-active", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_PAUSED", isValid: false }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-pause");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew!.data.isActive).to.be.false;
    });

    it("EXPIRED remains non-active", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_EXPIRED", isValid: false, expiryTimeMillis: Date.now() - 1000 }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn(), "msg-expired");
      const ew = writes.find(w => w.path.includes("/entitlements/supporter"));
      expect(ew!.data.isActive).to.be.false;
    });
  });

  // ---------- Regression & logging ----------
  describe("regression and logging", () => {
    it("product mismatch protection intact (zero writes)", async () => {
      const hash = require("crypto").createHash("sha256").update(token.trim(), "utf8").digest("hex");
      const { db, writes } = makeFakeDb({ [hash]: { uid } });
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_yearly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      await svc.handleRtdnNotification(makeRtdn({ sub: { subscriptionId: "supporter_monthly" } }), "msg-reg");
      const ew = writes.filter(w => w.path.includes("/entitlements/supporter"));
      expect(ew.length).to.equal(0);
    });

    it("RTDN failures do not leak payloads/tokens/exceptions into logs", async () => {
      const { db } = makeFakeDb();
      const gp = makeGpService(async () => { throw new Error("SECRET_RAW_EXCEPTION"); });
      const svc = new EntitlementAuthorityService(db, gp);
      const calls: any[] = [];
      const origError = (require("firebase-functions") as any).logger.error;
      (require("firebase-functions") as any).logger.error = (m: any, c: any) => { calls.push({ m, c }); };
      try {
        try { await svc.handleRtdnNotification(makeRtdn(), "msg-leak"); } catch { /* Expected: Pub/Sub must retry operational failures. */ }
      } finally {
        (require("firebase-functions") as any).logger.error = origError;
      }
      for (const c of calls) {
        expect(JSON.stringify(c)).to.not.include("SECRET_RAW_EXCEPTION");
        expect(JSON.stringify(c)).to.not.include(token);
      }
    });
  });
});
