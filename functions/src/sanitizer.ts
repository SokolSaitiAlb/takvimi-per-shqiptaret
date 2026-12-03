import * as crypto from "crypto";

/**
 * Generates a SHA-256 hash of a purchase token to serve as an idempotent, privacy-preserving lookup key.
 */
export function hashToken(purchaseToken: string): string {
  if (!purchaseToken) return "";
  return crypto.createHash("sha256").update(purchaseToken.trim(), "utf8").digest("hex");
}

/**
 * Returns a redacted version of the purchase token safe for audit logging.
 */
export function redactToken(purchaseToken: string): string {
  if (!purchaseToken) return "[EMPTY]";
  const trimmed = purchaseToken.trim();
  if (trimmed.length <= 8) return "***";
  return `${trimmed.substring(0, 4)}...${trimmed.substring(trimmed.length - 4)}`;
}

/**
 * Redacts a UID for safe observability.
 */
export function redactUid(uid: string): string {
  if (!uid) return "[ANON]";
  if (uid.length <= 6) return "***";
  return `${uid.substring(0, 3)}...${uid.substring(uid.length - 3)}`;
}
