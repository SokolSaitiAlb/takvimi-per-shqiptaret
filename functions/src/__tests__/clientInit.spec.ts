import { expect } from "chai";
import { GooglePlayDeveloperService } from "../googlePlayService";

function makeClient(response: any) {
  return async () => ({
    purchases: {
      subscriptionsv2: { get: async () => response },
      subscriptions: { acknowledge: async () => ({}) }
    }
  });
}

const FUTURE = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString();

function baseResponse() {
  return { data: { subscriptionState: "SUBSCRIPTION_STATE_ACTIVE", lineItems: [{ productId: "supporter_monthly", expiryTime: FUTURE, autoRenewingPlan: { autoRenewEnabled: true } }] } };
}

describe("Phase 3.32F — client init & retry (F3)", () => {
  it("successful initialization", async () => {
    const svc = new GooglePlayDeveloperService(makeClient(baseResponse()));
    const r = await svc.getSubscriptionState("tok");
    expect(r.isValid).to.be.true;
  });

  it("repeated calls reuse the same client (factory called once)", async () => {
    let calls = 0;
    const factory = async () => { calls++; return (await makeClient(baseResponse()))(); };
    const svc = new GooglePlayDeveloperService(factory);
    await svc.getSubscriptionState("tok");
    await svc.getSubscriptionState("tok");
    expect(calls).to.equal(1);
  });

  it("failed initialization resets cached promise", async () => {
    let calls = 0;
    const factory = async () => {
      calls++;
      if (calls === 1) throw new Error("SECRET_INIT_ERROR");
      return (await makeClient(baseResponse()))();
    };
    const svc = new GooglePlayDeveloperService(factory);
    let thrown = false;
    try { await svc.getSubscriptionState("tok"); } catch (e: any) { thrown = true; expect(e.message).to.equal("Google Play client initialization failed"); }
    expect(thrown).to.be.true;
    // retry succeeds
    const r = await svc.getSubscriptionState("tok");
    expect(r.isValid).to.be.true;
    expect(calls).to.equal(2);
  });

  it("second failure remains safely rejected", async () => {
    const factory = async () => { throw new Error("SECRET_INIT_ERROR_2"); };
    const svc = new GooglePlayDeveloperService(factory);
    let t1 = false, t2 = false;
    try { await svc.getSubscriptionState("tok"); } catch (e: any) { t1 = true; expect(e.message).to.equal("Google Play client initialization failed"); }
    try { await svc.getSubscriptionState("tok"); } catch (e: any) { t2 = true; expect(e.message).to.equal("Google Play client initialization failed"); }
    expect(t1).to.be.true;
    expect(t2).to.be.true;
  });

  it("concurrent initialization does not create duplicate clients", async () => {
    let calls = 0;
    const factory = async () => { calls++; return (await makeClient(baseResponse()))(); };
    const svc = new GooglePlayDeveloperService(factory);
    const [a, b] = await Promise.all([
      svc.getSubscriptionState("tok"),
      svc.getSubscriptionState("tok")
    ]);
    expect(a.isValid).to.be.true;
    expect(b.isValid).to.be.true;
    expect(calls).to.equal(1);
  });

  it("init error does not leak raw message", async () => {
    const factory = async () => { throw new Error("SECRET_INIT_ERROR_LEAK"); };
    const svc = new GooglePlayDeveloperService(factory);
    try { await svc.getSubscriptionState("tok"); } catch (e: any) {
      expect(e.message).to.equal("Google Play client initialization failed");
      expect(e.message).to.not.include("SECRET_INIT_ERROR_LEAK");
    }
  });
});
