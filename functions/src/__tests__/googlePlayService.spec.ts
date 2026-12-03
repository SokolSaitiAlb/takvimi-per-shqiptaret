import { expect } from "chai";
import { GooglePlayDeveloperService } from "../googlePlayService";

function makeClient(getImpl: (params: any) => any, ackImpl?: (params: any) => any) {
  return async () => ({
    purchases: {
      subscriptionsv2: {
        get: async (params: any) => getImpl(params)
      },
      subscriptions: {
        acknowledge: async (params: any) => (ackImpl ? ackImpl(params) : {})
      }
    }
  });
}

const FUTURE = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString();
const PAST = new Date(Date.now() - 24 * 60 * 60 * 1000).toISOString();

function baseResponse(overrides: any = {}) {
  return {
    data: {
      subscriptionState: "SUBSCRIPTION_STATE_ACTIVE",
      acknowledgementState: "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED",
      latestOrderId: "GPA.123",
      lineItems: [
        {
          productId: "supporter_monthly",
          expiryTime: FUTURE,
          autoRenewingPlan: { autoRenewEnabled: true },
          latestSuccessfulOrderId: "GPA.123"
        }
      ],
      ...overrides
    }
  };
}

describe("GooglePlayDeveloperService", () => {
  describe("token validation", () => {
    it("rejects undefined/null/empty/whitespace token", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse()));
      for (const t of [undefined as any, null as any, "", "   "]) {
        let thrown = false;
        try { await svc.getSubscriptionState(t); } catch (e: any) { thrown = true; expect(e.message).to.equal("Invalid purchase token"); }
        expect(thrown, `token ${JSON.stringify(t)} should throw`).to.be.true;
      }
    });
  });

  describe("line items", () => {
    it("throws when lineItems missing", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: null } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Missing subscription line items"); }
    });
    it("throws when lineItems empty", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [] } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Missing subscription line items"); }
    });
    it("throws when no allowed product", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [{ productId: "fake_product", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true } }] } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("No allowed product in subscription line items"); }
    });
    it("throws when ambiguous (multiple allowed products)", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [
        { productId: "supporter_monthly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true } },
        { productId: "supporter_yearly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true } }
      ] } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Ambiguous subscription line items"); }
    });
    it("throws on product mismatch when expectedProductId supplied", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse()));
      try { await svc.getSubscriptionState("tok", "supporter_yearly"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Subscription product mismatch"); }
    });
  });

  describe("expiry validation", () => {
    it("throws when expiry missing", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [{ productId: "supporter_monthly", autoRenewingPlan: { autoRenewEnabled: true } }] } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Missing subscription expiry"); }
    });
    it("throws when expiry invalid", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [{ productId: "supporter_monthly", expiryTime: "not-a-date", autoRenewingPlan: { autoRenewEnabled: true } }] } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Invalid subscription expiry"); }
    });
    it("throws when expiry zero", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [{ productId: "supporter_monthly", expiryTime: "1970-01-01T00:00:00.000Z", autoRenewingPlan: { autoRenewEnabled: true } }] } })));
      try { await svc.getSubscriptionState("tok"); throw new Error("no throw"); } catch (e: any) { expect(e.message).to.equal("Invalid subscription expiry"); }
    });
  });

  describe("subscription state policy", () => {
    async function runState(state: string, expiry: string = FUTURE, autoRenew: boolean = true) {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({
        subscriptionState: state,
        lineItems: [{ productId: "supporter_monthly", expiryTime: expiry, autoRenewingPlan: autoRenew ? { autoRenewEnabled: true } : { autoRenewEnabled: false } }]
      })));
      return svc.getSubscriptionState("tok");
    }
    it("ACTIVE + future expiry => valid, autoRenewing from plan", async () => {
      const r = await runState("SUBSCRIPTION_STATE_ACTIVE");
      expect(r.isValid).to.be.true;
      expect(r.subscriptionState).to.equal("SUBSCRIPTION_STATE_ACTIVE");
      expect(r.autoRenewing).to.be.true;
    });
    it("CANCELED + future expiry => valid, autoRenewing false", async () => {
      const r = await runState("SUBSCRIPTION_STATE_CANCELED", FUTURE, false);
      expect(r.isValid).to.be.true;
      expect(r.subscriptionState).to.equal("SUBSCRIPTION_STATE_CANCELED");
      expect(r.autoRenewing).to.be.false;
    });
    it("IN_GRACE_PERIOD + future expiry => valid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_IN_GRACE_PERIOD");
      expect(r.isValid).to.be.true;
    });
    it("ACTIVE + past expiry => invalid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_ACTIVE", PAST);
      expect(r.isValid).to.be.false;
      expect(r.subscriptionState).to.equal("SUBSCRIPTION_STATE_ACTIVE");
    });
    it("ON_HOLD => invalid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_ON_HOLD");
      expect(r.isValid).to.be.false;
    });
    it("PAUSED => invalid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_PAUSED");
      expect(r.isValid).to.be.false;
    });
    it("EXPIRED => invalid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_EXPIRED");
      expect(r.isValid).to.be.false;
    });
    it("PENDING => invalid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_PENDING");
      expect(r.isValid).to.be.false;
    });
    it("PENDING_PURCHASE_CANCELED => invalid", async () => {
      const r = await runState("SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED");
      expect(r.isValid).to.be.false;
    });
    it("unknown state => invalid + SUBSCRIPTION_STATE_UNKNOWN", async () => {
      const r = await runState("SUBSCRIPTION_STATE_FOO");
      expect(r.isValid).to.be.false;
      expect(r.subscriptionState).to.equal("SUBSCRIPTION_STATE_UNKNOWN");
    });
    it("missing state => UNSPECIFIED + invalid", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: { lineItems: [{ productId: "supporter_monthly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true } }] } })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.subscriptionState).to.equal("SUBSCRIPTION_STATE_UNSPECIFIED");
      expect(r.isValid).to.be.false;
    });
  });

  describe("auto-renewal", () => {
    it("autoRenewEnabled true => true", async () => {
      const r = await new GooglePlayDeveloperService(makeClient(async () => baseResponse())).getSubscriptionState("tok");
      expect(r.autoRenewing).to.be.true;
    });
    it("autoRenewEnabled false => false", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ lineItems: [{ productId: "supporter_monthly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: false } }] })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.autoRenewing).to.be.false;
    });
    it("missing autoRenewingPlan => false", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ lineItems: [{ productId: "supporter_monthly", expiryTime: FUTURE }] })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.autoRenewing).to.be.false;
    });
  });

  describe("acknowledgement state", () => {
    it("ACKNOWLEDGED preserved", async () => {
      const r = await new GooglePlayDeveloperService(makeClient(async () => baseResponse())).getSubscriptionState("tok");
      expect(r.acknowledgementState).to.equal("ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED");
    });
    it("PENDING preserved", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ acknowledgementState: "ACKNOWLEDGEMENT_STATE_PENDING" })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.acknowledgementState).to.equal("ACKNOWLEDGEMENT_STATE_PENDING");
    });
    it("missing acknowledgement => undefined (not assumed acknowledged)", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ acknowledgementState: undefined })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.acknowledgementState).to.be.undefined;
    });
    it("unknown acknowledgement => undefined", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ acknowledgementState: "ACKNOWLEDGEMENT_STATE_FOO" })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.acknowledgementState).to.be.undefined;
    });
  });

  describe("order id", () => {
    it("prefers latestSuccessfulOrderId", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ lineItems: [{ productId: "supporter_monthly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true }, latestSuccessfulOrderId: "GPA.line" }] })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.orderId).to.equal("GPA.line");
    });
    it("falls back to latestOrderId", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse({ latestOrderId: "GPA.top", lineItems: [{ productId: "supporter_monthly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true } }] })));
      const r = await svc.getSubscriptionState("tok");
      expect(r.orderId).to.equal("GPA.top");
    });
  });

  describe("package name enforcement", () => {
    it("uses production package by default", async () => {
      let seenPkg: string | undefined;
      const svc = new GooglePlayDeveloperService(makeClient(async (p: any) => { seenPkg = p.packageName; return baseResponse(); }));
      await svc.getSubscriptionState("tok");
      expect(seenPkg).to.equal("com.albkestrel.takvimi_per_shqiptaret");
    });
  });

  describe("google api errors", () => {
    it("propagates authentication/permission errors", async () => {
      const err: any = new Error("forbidden"); err.code = 403;
      const svc = new GooglePlayDeveloperService(makeClient(async () => { throw err; }));
      let thrown = false;
      try { await svc.getSubscriptionState("tok"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Google Play API verification failed"); }
      expect(thrown).to.be.true;
    });
    it("propagates not-found", async () => {
      const err: any = new Error("not found"); err.code = 404;
      const svc = new GooglePlayDeveloperService(makeClient(async () => { throw err; }));
      let thrown = false;
      try { await svc.getSubscriptionState("tok"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Google Play API verification failed"); }
      expect(thrown).to.be.true;
    });
    it("propagates empty response", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => ({ data: null })));
      let thrown = false;
      try { await svc.getSubscriptionState("tok"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Empty response from Google Play Developer API"); }
      expect(thrown).to.be.true;
    });
  });

  describe("acknowledgeSubscription", () => {
    it("throws on package mismatch", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse()));
      let thrown = false;
      try { await svc.acknowledgeSubscription("com.example.other", "sub", "tok"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Package name mismatch"); }
      expect(thrown).to.be.true;
    });
    it("throws on invalid subscription id", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse()));
      let thrown = false;
      try { await svc.acknowledgeSubscription("com.albkestrel.takvimi_per_shqiptaret", "", "tok"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Invalid subscription id"); }
      expect(thrown).to.be.true;
    });
    it("throws on invalid token", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse()));
      let thrown = false;
      try { await svc.acknowledgeSubscription("com.albkestrel.takvimi_per_shqiptaret", "sub", "   "); } catch (e: any) { thrown = true; expect(e.message).to.equal("Invalid purchase token"); }
      expect(thrown).to.be.true;
    });
    it("calls acknowledge and resolves on success", async () => {
      let called = false;
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse(), async () => { called = true; return {}; }));
      await svc.acknowledgeSubscription("com.albkestrel.takvimi_per_shqiptaret", "sub", "tok_valid_12345");
      expect(called).to.be.true;
    });
    it("throws when acknowledge fails", async () => {
      const svc = new GooglePlayDeveloperService(makeClient(async () => baseResponse(), async () => { throw new Error("ack failed"); }));
      let thrown = false;
      try { await svc.acknowledgeSubscription("com.albkestrel.takvimi_per_shqiptaret", "sub", "tok_valid_12345"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Subscription acknowledgement failed"); }
      expect(thrown).to.be.true;
    });
  });
});