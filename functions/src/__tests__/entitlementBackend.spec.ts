import { expect } from "chai";
import { hashToken, redactToken, redactUid } from "../sanitizer";
import { ALLOWED_PRODUCT_IDS, EntitlementStatus, EntitlementSource } from "../types";

describe("Supporter Entitlement Backend Unit Tests", () => {
  describe("Token Sanitization & Redaction", () => {
    it("should hash purchase tokens deterministically with SHA-256", () => {
      const token = "inapp:com.aistudio.takvimi.kwtp:token_123456789";
      const hash1 = hashToken(token);
      const hash2 = hashToken(token);
      expect(hash1).to.equal(hash2);
      expect(hash1).to.have.lengthOf(64); // 256 bits = 64 hex characters
    });

    it("should safely redact tokens for logging", () => {
      const token = "abcdef123456789xyz";
      const redacted = redactToken(token);
      expect(redacted).to.equal("abcd...9xyz");
    });

    it("should handle empty or short tokens gracefully", () => {
      expect(hashToken("")).to.equal("");
      expect(redactToken("")).to.equal("[EMPTY]");
      expect(redactToken("123")).to.equal("***");
    });

    it("should safely redact user IDs", () => {
      expect(redactUid("user_abc123xyz")).to.equal("use...xyz");
      expect(redactUid("")).to.equal("[ANON]");
    });
  });

  describe("Product Whitelist Security", () => {
    it("should accept whitelisted supporter product IDs", () => {
      expect(ALLOWED_PRODUCT_IDS.has("supporter_monthly")).to.be.true;
      expect(ALLOWED_PRODUCT_IDS.has("supporter_yearly")).to.be.true;
    });

    it("should reject unwhitelisted product IDs", () => {
      expect(ALLOWED_PRODUCT_IDS.has("fake_product_id")).to.be.false;
      expect(ALLOWED_PRODUCT_IDS.has("supporter_lifetime_free")).to.be.false;
      expect(ALLOWED_PRODUCT_IDS.has("admin_access_unlocked")).to.be.false;
    });
  });

  describe("Entitlement Lifecycle & Status", () => {
    it("should maintain valid entitlement status definitions", () => {
      expect(EntitlementStatus.ACTIVE_SUPPORTER).to.equal("ACTIVE_SUPPORTER");
      expect(EntitlementStatus.CANCELLED_BUT_ACTIVE).to.equal("CANCELLED_BUT_ACTIVE");
      expect(EntitlementStatus.EXPIRED_SUPPORTER).to.equal("EXPIRED_SUPPORTER");
      expect(EntitlementStatus.VERIFICATION_FAILED).to.equal("VERIFICATION_FAILED");
    });

    it("should have correct entitlement sources", () => {
      expect(EntitlementSource.GOOGLE_PLAY_VERIFIED).to.equal("GOOGLE_PLAY_VERIFIED");
      expect(EntitlementSource.CACHED_VERIFIED).to.equal("CACHED_VERIFIED");
    });
  });
});
