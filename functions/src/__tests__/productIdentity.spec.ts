import { expect } from "chai";
import * as admin from "firebase-admin";
import { EntitlementAuthorityService } from "../entitlementAuthority";
import { ALLOWED_PRODUCT_IDS, EntitlementStatus } from "../types";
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
    runTransaction: async (fn: (tx: any) => Promise<void>) => {
      const tx = {
        set: (ref: any, data: any, opts?: any) => {
          writes.push({ path: ref.path, data, opts });
        }
      };
      await fn(tx);
    }
  };
  return { db, writes };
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

const PAST = Date.now() - 24 * 60 * 60 * 1000;

describe("Phase 3.32C — Product Identity Binding", () => {
  const uid = "user_abc123xyz";
  const token = "tok_valid_1234567890";

  function hashFor(t: string) {
    const crypto = require("crypto");
    return crypto.createHash("sha256").update(t.trim(), "utf8").digest("hex");
  }

  describe("request product ID validation", () => {
    it("rejects missing product ID", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(res.reason).to.equal("Invalid product identifier");
      expect(writes).to.have.length(0);
    });

    it("rejects null/undefined product ID", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: null as any, purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(res.reason).to.equal("Invalid product identifier");
      expect(writes).to.have.length(0);
    });

    it("rejects unallowlisted product ID", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "fake_product", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(res.reason).to.equal("Invalid product identifier");
      expect(writes).to.have.length(0);
    });
  });

  describe("Google Play service-level mismatch (throws)", () => {
    it("rejects when service throws Subscription product mismatch", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => { throw new Error("Subscription product mismatch"); });
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });
  });

  describe("authority-level product identity binding (defense in depth)", () => {
    it("rejects when verified productId differs from requested (monthly vs yearly)", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_yearly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });

    it("rejects when verified productId is missing", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: undefined }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });

    it("rejects when verified productId is unallowlisted", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "evil_product" }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });
  });

  describe("matching product → success and consistent writes", () => {
    it("monthly matching product grants entitlement with consistent product IDs", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_monthly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.true;
      expect(res.productId).to.equal("supporter_monthly");
      // writes: registry + entitlement + audit (cosmetics granted)
      const registryWrite = writes.find(w => w.path.startsWith("purchaseTokenRegistry/"));
      const entitlementWrite = writes.find(w => w.path.includes("/entitlements/supporter"));
      const auditWrite = writes.find(w => w.path.startsWith("billingEvents/"));
      expect(registryWrite).to.exist;
      expect(entitlementWrite).to.exist;
      expect(auditWrite).to.exist;
      expect(registryWrite!.data.productId).to.equal("supporter_monthly");
      expect(entitlementWrite!.data.productId).to.equal("supporter_monthly");
      expect(auditWrite!.data.productId).to.equal("supporter_monthly");
      // cosmetics granted
      const cosmeticWrites = writes.filter(w => w.path.includes("/cosmetics/"));
      expect(cosmeticWrites.length).to.be.greaterThan(0);
    });

    it("yearly matching product grants entitlement with consistent product IDs", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_yearly", autoRenewing: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_yearly", purchaseToken: token });
      expect(res.verified).to.be.true;
      expect(res.productId).to.equal("supporter_yearly");
      const registryWrite = writes.find(w => w.path.startsWith("purchaseTokenRegistry/"));
      const entitlementWrite = writes.find(w => w.path.includes("/entitlements/supporter"));
      const auditWrite = writes.find(w => w.path.startsWith("billingEvents/"));
      expect(registryWrite!.data.productId).to.equal("supporter_yearly");
      expect(entitlementWrite!.data.productId).to.equal("supporter_yearly");
      expect(auditWrite!.data.productId).to.equal("supporter_yearly");
    });
  });

  describe("monthly/yearly mismatch matrix", () => {
    it("monthly request with yearly token (productId) → rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_yearly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });

    it("yearly request with monthly token (productId) → rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "supporter_monthly" }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_yearly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });

    it("one allowlisted product submitted as a different allowlisted product → rejected", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ productId: "takvimi_supporter_monthly_1" }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(writes).to.have.length(0);
    });
  });

  describe("takvimi_supporter_monthly variants", () => {
    for (const pid of ["takvimi_supporter_monthly_1", "takvimi_supporter_monthly_2", "takvimi_supporter_monthly_3"]) {
      it(`matching ${pid} grants entitlement`, async () => {
        const { db, writes } = makeFakeDb();
        const gp = makeGpService(async () => makeStatus({ productId: pid }));
        const svc = new EntitlementAuthorityService(db, gp);
        const res = await svc.verifySupporterPurchase(uid, { productId: pid, purchaseToken: token });
        expect(res.verified).to.be.true;
        expect(res.productId).to.equal(pid);
        const registryWrite = writes.find(w => w.path.startsWith("purchaseTokenRegistry/"));
        expect(registryWrite!.data.productId).to.equal(pid);
      });
    }
  });

  describe("cross-UID protection preserved", () => {
    it("rejects token already bound to another UID", async () => {
      const otherUid = "other_user_xyz";
      const hash = hashFor(token);
      const { db, writes } = makeFakeDb({ [hash]: { uid: otherUid } });
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(res.reason).to.include("already registered to a different account");
      expect(writes).to.have.length(0);
    });
  });

  describe("idempotent verification preserved", () => {
    it("second verification with same token succeeds and writes", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const r1 = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      const r2 = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(r1.verified).to.be.true;
      expect(r2.verified).to.be.true;
      expect(writes.length).to.be.greaterThan(0);
    });
  });

  describe("Google API failure fail-closed", () => {
    it("returns VERIFICATION_FAILED on API error", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => { throw new Error("forbidden"); });
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(res.reason).to.equal("Google Play API verification failed. Please try again.");
      expect(writes).to.have.length(0);
    });
  });

  describe("expired subscription non-entitled", () => {
    it("expired → EXPIRED_SUPPORTER, not verified", async () => {
      const { db } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ expiryTimeMillis: PAST, isValid: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.false;
      expect(res.status).to.equal(EntitlementStatus.EXPIRED_SUPPORTER);
    });
  });

  describe("non-entitled states", () => {
    for (const state of ["SUBSCRIPTION_STATE_ON_HOLD", "SUBSCRIPTION_STATE_PAUSED", "SUBSCRIPTION_STATE_PENDING", "SUBSCRIPTION_STATE_EXPIRED", "SUBSCRIPTION_STATE_UNKNOWN"]) {
      it(`${state} → not verified`, async () => {
        const { db } = makeFakeDb();
        const gp = makeGpService(async () => makeStatus({ subscriptionState: state as any, isValid: false }));
        const svc = new EntitlementAuthorityService(db, gp);
        const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
        expect(res.verified).to.be.false;
      });
    }
  });

  describe("CANCELED valid until future expiry", () => {
    it("CANCELED + future expiry → CANCELLED_BUT_ACTIVE, verified", async () => {
      const { db } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_CANCELED", autoRenewing: false, isValid: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.true;
      expect(res.status).to.equal(EntitlementStatus.CANCELLED_BUT_ACTIVE);
    });
  });

  describe("IN_GRACE_PERIOD policy", () => {
    it("IN_GRACE_PERIOD + future expiry → verified (existing policy)", async () => {
      const { db } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus({ subscriptionState: "SUBSCRIPTION_STATE_IN_GRACE_PERIOD", isValid: true }));
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: token });
      expect(res.verified).to.be.true;
    });
  });

  describe("malformed token", () => {
    it("rejects malformed token", async () => {
      const { db, writes } = makeFakeDb();
      const gp = makeGpService(async () => makeStatus());
      const svc = new EntitlementAuthorityService(db, gp);
      const res = await svc.verifySupporterPurchase(uid, { productId: "supporter_monthly", purchaseToken: "short" });
      expect(res.verified).to.be.false;
      expect(res.reason).to.equal("Invalid purchase token");
      expect(writes).to.have.length(0);
    });
  });

  describe("token not allowlisted product in types (sanity)", () => {
    it("ALLOWED_PRODUCT_IDS contains expected set", () => {
      expect(ALLOWED_PRODUCT_IDS.has("supporter_monthly")).to.be.true;
      expect(ALLOWED_PRODUCT_IDS.has("supporter_yearly")).to.be.true;
    });
  });
});
