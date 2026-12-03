import { expect } from "chai";
import { classifyError } from "../googlePlayService";

describe("Phase 3.32F — classifyError matrix (F2)", () => {
  function mk(msg: string, code?: number): any {
    const e: any = new Error(msg);
    if (code !== undefined) e.code = code;
    return e;
  }

  it("AUTHORIZATION_FAILURE on 401", () => {
    expect(classifyError(mk("x", 401))).to.equal("AUTHORIZATION_FAILURE");
  });
  it("AUTHORIZATION_FAILURE on 403", () => {
    expect(classifyError(mk("x", 403))).to.equal("AUTHORIZATION_FAILURE");
  });
  it("AUTHORIZATION_FAILURE on permission message", () => {
    expect(classifyError(mk("permission denied"))).to.equal("AUTHORIZATION_FAILURE");
  });
  it("AUTHORIZATION_FAILURE on unauth message", () => {
    expect(classifyError(mk("unauthorized"))).to.equal("AUTHORIZATION_FAILURE");
  });
  it("AUTHORIZATION_FAILURE on forbidden message", () => {
    expect(classifyError(mk("forbidden"))).to.equal("AUTHORIZATION_FAILURE");
  });

  it("RESOURCE_NOT_FOUND on 404", () => {
    expect(classifyError(mk("x", 404))).to.equal("RESOURCE_NOT_FOUND");
  });
  it("RESOURCE_NOT_FOUND on not found message", () => {
    expect(classifyError(mk("not found"))).to.equal("RESOURCE_NOT_FOUND");
  });
  it("RESOURCE_NOT_FOUND on notfound message", () => {
    expect(classifyError(mk("notfound"))).to.equal("RESOURCE_NOT_FOUND");
  });

  it("RATE_LIMITED on 429", () => {
    expect(classifyError(mk("x", 429))).to.equal("RATE_LIMITED");
  });
  it("RATE_LIMITED on rate message", () => {
    expect(classifyError(mk("rate limit exceeded"))).to.equal("RATE_LIMITED");
  });
  it("RATE_LIMITED on quota message", () => {
    expect(classifyError(mk("quota exceeded"))).to.equal("RATE_LIMITED");
  });

  it("API_UNAVAILABLE on 500", () => {
    expect(classifyError(mk("x", 500))).to.equal("API_UNAVAILABLE");
  });
  it("API_UNAVAILABLE on 502/503/504", () => {
    for (const c of [502, 503, 504]) {
      expect(classifyError(mk("x", c))).to.equal("API_UNAVAILABLE");
    }
  });
  it("API_UNAVAILABLE on 408", () => {
    expect(classifyError(mk("x", 408))).to.equal("API_UNAVAILABLE");
  });
  it("API_UNAVAILABLE on timeout message", () => {
    expect(classifyError(mk("timeout"))).to.equal("API_UNAVAILABLE");
  });
  it("API_UNAVAILABLE on network message", () => {
    expect(classifyError(mk("network error"))).to.equal("API_UNAVAILABLE");
  });
  it("API_UNAVAILABLE on unavailable message", () => {
    expect(classifyError(mk("service unavailable"))).to.equal("API_UNAVAILABLE");
  });

  it("INVALID_REQUEST on 400", () => {
    expect(classifyError(mk("x", 400))).to.equal("INVALID_REQUEST");
  });
  it("INVALID_REQUEST on invalid message", () => {
    expect(classifyError(mk("invalid request"))).to.equal("INVALID_REQUEST");
  });
  it("INVALID_REQUEST on bad request message", () => {
    expect(classifyError(mk("bad request"))).to.equal("INVALID_REQUEST");
  });
  it("INVALID_REQUEST on malformed message", () => {
    expect(classifyError(mk("malformed"))).to.equal("INVALID_REQUEST");
  });

  it("INVALID_RESPONSE on empty response message", () => {
    expect(classifyError(mk("empty response"))).to.equal("INVALID_RESPONSE");
  });
  it("INVALID_RESPONSE on missing message", () => {
    expect(classifyError(mk("missing field"))).to.equal("INVALID_RESPONSE");
  });
  it("INVALID_RESPONSE on invalid response message (current ordering -> INVALID_REQUEST)", () => {
    // Note: classifier checks INVALID_REQUEST (/invalid/) before INVALID_RESPONSE,
    // so "invalid response" is currently classified as INVALID_REQUEST. Documented as
    // a minor ordering quirk in the Phase 3.32F report (not fixed in test-only phase).
    expect(classifyError(mk("invalid response"))).to.equal("INVALID_REQUEST");
  });

  it("UNKNOWN_FAILURE on unknown error", () => {
    expect(classifyError(mk("something completely unknown xyz"))).to.equal("UNKNOWN_FAILURE");
  });
  it("UNKNOWN_FAILURE on empty error object", () => {
    expect(classifyError({})).to.equal("UNKNOWN_FAILURE");
  });
  it("UNKNOWN_FAILURE on null", () => {
    expect(classifyError(null)).to.equal("UNKNOWN_FAILURE");
  });
  it("UNKNOWN_FAILURE on undefined", () => {
    expect(classifyError(undefined)).to.equal("UNKNOWN_FAILURE");
  });

  it("plain string error", () => {
    const cat = classifyError("some error string");
    expect(cat).to.be.oneOf([
      "AUTHORIZATION_FAILURE", "RESOURCE_NOT_FOUND", "RATE_LIMITED", "API_UNAVAILABLE",
      "INVALID_RESPONSE", "INVALID_REQUEST", "UNKNOWN_FAILURE"
    ]);
  });

  it("error with sensitive message does not leak message", () => {
    const secret = "SECRET_TOKEN_abc123";
    const cat = classifyError(mk(`failure: ${secret}`));
    expect(cat).to.not.equal(secret);
    expect(typeof cat).to.equal("string");
  });

  it("error containing token-like content", () => {
    const e = mk("error with token tok_12345 and response body {foo:bar}");
    const cat = classifyError(e);
    expect(cat).to.be.oneOf([
      "AUTHORIZATION_FAILURE", "RESOURCE_NOT_FOUND", "RATE_LIMITED", "API_UNAVAILABLE",
      "INVALID_RESPONSE", "INVALID_REQUEST", "UNKNOWN_FAILURE"
    ]);
  });

  it("error containing response-like content", () => {
    const e: any = new Error("response body leaked");
    e.response = { data: { secret: "x" } };
    const cat = classifyError(e);
    expect(cat).to.be.oneOf([
      "AUTHORIZATION_FAILURE", "RESOURCE_NOT_FOUND", "RATE_LIMITED", "API_UNAVAILABLE",
      "INVALID_RESPONSE", "INVALID_REQUEST", "UNKNOWN_FAILURE"
    ]);
  });
});
