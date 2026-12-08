import { expect } from "chai";
import { parseRfc3339ToMillis } from "../googlePlayService";

describe("Phase 3.32F — RFC3339 expiry parser (F1)", () => {
  describe("valid timestamps", () => {
    it("valid UTC", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00Z")).to.equal(1767225600000);
    });
    it("valid positive offset", () => {
      expect(parseRfc3339ToMillis("2026-01-01T02:00:00+02:00")).to.equal(1767225600000);
    });
    it("valid negative offset", () => {
      expect(parseRfc3339ToMillis("2025-12-31T22:00:00-02:00")).to.equal(1767225600000);
    });
    it("valid fractional seconds (.5)", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.5Z")).to.equal(1767225600500);
    });
    it("valid fractional seconds (.123)", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.123Z")).to.equal(1767225600123);
    });
    it("valid zero fractional seconds", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.000Z")).to.equal(1767225600000);
    });
    it("valid three fractional digits", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.999Z")).to.equal(1767225600999);
    });
    it("valid more than three fractional digits (truncates)", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.123456Z")).to.equal(1767225600123);
    });
    it("valid long fractional portion", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.9994Z")).to.equal(1767225600999);
    });
    it("valid fractional second above .9994 does not roll into the next second", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.9999Z")).to.equal(1767225600999);
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.999999Z")).to.equal(1767225600999);
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.9995Z")).to.equal(1767225600999);
    });
    it("valid sub-millisecond fraction truncates to zero", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.0009Z")).to.equal(1767225600000);
    });
    it("valid epoch boundary (1s after epoch)", () => {
      expect(parseRfc3339ToMillis("1970-01-01T00:00:01Z")).to.equal(1000);
    });
    it("valid leap day", () => {
      expect(parseRfc3339ToMillis("2024-02-29T00:00:00Z")).to.be.a("number");
    });
    it("valid max offset 14:00", () => {
      expect(parseRfc3339ToMillis("2026-01-01T14:00:00+14:00")).to.be.a("number");
    });
  });

  describe("invalid timestamps", () => {
    const invalid = [
      "not-a-date",
      "",
      "   ",
      "2026-01-01", // date only, no time/tz
      "2026-01-01T00:00:00", // no tz
      "2026-13-01T00:00:00Z", // bad month
      "2026-01-32T00:00:00Z", // bad day
      "2026-01-01T24:00:00Z", // bad hour
      "2026-01-01T00:60:00Z", // bad minute
      "2026-01-01T00:00:60Z", // bad second
      "2026-02-30T00:00:00Z", // Feb 30
      "2026-01-01T00:00:00+15:00", // offset too large
      "2026-01-01T00:00:00+14:30", // offset minute out of typical? actually allowed combined <=14h; 14:30 > 14:00
      "2026-01-01T00:00:00.abcZ", // bad frac
    ];
    for (const c of invalid) {
      it(`invalid: ${JSON.stringify(c)}`, () => {
        expect(() => parseRfc3339ToMillis(c as any)).to.throw("Invalid subscription expiry");
      });
    }
    it("epoch zero throws", () => {
      expect(() => parseRfc3339ToMillis("1970-01-01T00:00:00Z")).to.throw("Invalid subscription expiry");
    });
    it("null throws", () => {
      expect(() => parseRfc3339ToMillis(null as any)).to.throw("Invalid subscription expiry");
    });
    it("undefined throws", () => {
      expect(() => parseRfc3339ToMillis(undefined as any)).to.throw("Invalid subscription expiry");
    });
    it("number throws", () => {
      expect(() => parseRfc3339ToMillis(123 as any)).to.throw("Invalid subscription expiry");
    });
    it("empty/whitespace throws", () => {
      expect(() => parseRfc3339ToMillis("   ")).to.throw("Invalid subscription expiry");
    });
  });

  describe("fractional-second precision (D1 regression)", () => {
    it("accepts .9999 and truncates to millisecond precision", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.9999Z")).to.equal(1767225600999);
    });
    it("accepts .9999999 without carrying into the next second", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.9999999Z")).to.equal(1767225600999);
    });
    it("truncates sub-millisecond digits instead of rounding", () => {
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.0009Z")).to.equal(1767225600000);
      expect(parseRfc3339ToMillis("2026-01-01T00:00:00.1239Z")).to.equal(1767225600123);
    });
  });
});
