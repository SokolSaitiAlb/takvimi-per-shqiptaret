import { expect } from "chai";
import { resolveRtdnClaimDecision } from "../entitlementAuthority";

describe("RTDN retry lease policy", () => {
  const now = 1_800_000_000_000;
  const lease = 60_000;

  it("acknowledges only messages already marked PROCESSED", () => {
    expect(resolveRtdnClaimDecision("PROCESSED", now - 10_000, now, lease)).to.equal("skip");
  });

  it("requests retry while a live PROCESSING lease is active", () => {
    expect(resolveRtdnClaimDecision("PROCESSING", now - 10_000, now, lease)).to.equal("busy");
  });

  it("reclaims a PROCESSING message after its lease expires", () => {
    expect(resolveRtdnClaimDecision("PROCESSING", now - lease - 1, now, lease)).to.equal("claim");
  });

  it("reclaims FAILED messages immediately", () => {
    expect(resolveRtdnClaimDecision("FAILED", now, now, lease)).to.equal("claim");
  });

  it("reclaims malformed or missing lease timestamps safely", () => {
    expect(resolveRtdnClaimDecision("PROCESSING", "not-a-number", now, lease)).to.equal("claim");
    expect(resolveRtdnClaimDecision("PROCESSING", undefined, now, lease)).to.equal("claim");
  });

  it("treats an unknown state as claimable rather than silently acknowledging", () => {
    expect(resolveRtdnClaimDecision("UNKNOWN", now, now, lease)).to.equal("claim");
  });
});
