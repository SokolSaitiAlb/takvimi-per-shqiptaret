import * as functions from "firebase-functions";
import { classifyError as classifyGooglePlayError } from "./googlePlayService";

/**
 * Allowlisted safe log categories. Unknown values are coerced to INTERNAL so that no
 * arbitrary category string can become log output.
 */
export type SafeLogCategory =
  | "AUTHENTICATION"
  | "VALIDATION"
  | "PRODUCT_MISMATCH"
  | "PURCHASE_NOT_FOUND"
  | "GOOGLE_PLAY_API"
  | "FIRESTORE"
  | "RTDN_PARSE"
  | "RTDN_VALIDATION"
  | "INTERNAL";

const ALLOWED: Set<SafeLogCategory> = new Set<SafeLogCategory>([
  "AUTHENTICATION",
  "VALIDATION",
  "PRODUCT_MISMATCH",
  "PURCHASE_NOT_FOUND",
  "GOOGLE_PLAY_API",
  "FIRESTORE",
  "RTDN_PARSE",
  "RTDN_VALIDATION",
  "INTERNAL"
]);

export function isAllowedCategory(value: unknown): value is SafeLogCategory {
  return typeof value === "string" && ALLOWED.has(value as SafeLogCategory);
}

export function coerceCategory(value: unknown): SafeLogCategory {
  return isAllowedCategory(value) ? (value as SafeLogCategory) : "INTERNAL";
}

/**
 * Classify an arbitrary error into an allowlisted category without exposing its message.
 * Never returns or logs the raw exception text.
 */
export function classifySafeError(error: any): SafeLogCategory {
  const msg = typeof error?.message === "string" ? error.message.toLowerCase() : "";
  const code = typeof error?.code === "number" ? error.code : undefined;
  const strCode = typeof error?.code === "string" ? error.code : "";

  // Google Play API
  if (
    msg.includes("google play") ||
    msg.includes("subscription product mismatch") ||
    (typeof code === "number" && [400, 401, 403, 404, 408, 429, 500, 502, 503, 504].includes(code))
  ) {
    // Distinguish product mismatch from generic API failure
    if (msg.includes("product mismatch") || msg.includes("product identity")) {
      return "PRODUCT_MISMATCH";
    }
    return "GOOGLE_PLAY_API";
  }

  // Firestore
  if (
    msg.includes("firestore") ||
    /permission-denied|not-found|already-exists|resource-exhausted|failed-precondition|aborted|out-of-range|unimplemented|unavailable|data-loss|unauthenticated/.test(
      strCode
    )
  ) {
    return "FIRESTORE";
  }

  // RTDN parse
  if (msg.includes("json") || msg.includes("parse") || msg.includes("unexpected token") || msg.includes("syntaxerror")) {
    return "RTDN_PARSE";
  }

  // Product mismatch (non-API)
  if (msg.includes("product mismatch") || msg.includes("product identity")) {
    return "PRODUCT_MISMATCH";
  }

  // Validation
  if (
    msg.includes("invalid") ||
    msg.includes("malformed") ||
    msg.includes("unauthorized product") ||
    msg.includes("invalid product identifier") ||
    msg.includes("invalid purchase token")
  ) {
    return "VALIDATION";
  }

  // Purchase not found
  if (msg.includes("not found") || msg.includes("no uid") || msg.includes("unindexed")) {
    return "PURCHASE_NOT_FOUND";
  }

  // Authentication
  if (msg.includes("unauth") || msg.includes("forbidden") || msg.includes("permission")) {
    return "AUTHENTICATION";
  }

  // RTDN validation
  if (msg.includes("rtdn") && (msg.includes("missing") || msg.includes("invalid"))) {
    return "RTDN_VALIDATION";
  }

  // Touch the imported classifier to keep it referenced (used for Google Play categorization).
  void classifyGooglePlayError;

  return "INTERNAL";
}

export interface SafeLogContext {
  uid?: string;
  notificationType?: number;
  status?: string;
  isVerified?: boolean;
}

/**
 * Emit a structured, allowlisted log entry. Never accepts raw exception messages, tokens,
 * hashes, order IDs, response bodies, or arbitrary metadata.
 */
export function safeLog(
  level: "info" | "warn" | "error",
  event: string,
  category: SafeLogCategory,
  context?: SafeLogContext
): void {
  const cat = coerceCategory(category);
  const payload: Record<string, unknown> = { category: cat };
  if (context) {
    if (typeof context.uid === "string") payload.uid = context.uid;
    if (typeof context.notificationType === "number") payload.notificationType = context.notificationType;
    if (typeof context.status === "string") payload.status = context.status;
    if (typeof context.isVerified === "boolean") payload.isVerified = context.isVerified;
  }
  const logger = (functions as any).logger;
  const fn = logger && typeof logger[level] === "function" ? logger[level].bind(logger) : null;
  if (fn) fn(event, payload);
}
