/**
 * Supported product identifiers for Takvimi Supporter subscriptions.
 */
export const ALLOWED_PRODUCT_IDS = new Set<string>([
  "supporter_monthly",
  "supporter_yearly",
  "takvimi_supporter_monthly_1",
  "takvimi_supporter_monthly_2",
  "takvimi_supporter_monthly_3"
]);

export const SUPPORTER_COSMETICS = [
  "theme_emerald_gold",
  "badge_supporter_gold"
];

export enum EntitlementStatus {
  NOT_SUPPORTER = "NOT_SUPPORTER",
  PURCHASE_PENDING = "PURCHASE_PENDING",
  VERIFICATION_PENDING = "VERIFICATION_PENDING",
  ACTIVE_SUPPORTER = "ACTIVE_SUPPORTER",
  EXPIRED_SUPPORTER = "EXPIRED_SUPPORTER",
  CANCELLED_BUT_ACTIVE = "CANCELLED_BUT_ACTIVE",
  BILLING_UNAVAILABLE = "BILLING_UNAVAILABLE",
  VERIFICATION_FAILED = "VERIFICATION_FAILED"
}

export enum EntitlementSource {
  NONE = "NONE",
  PENDING = "PENDING",
  GOOGLE_PLAY_VERIFIED = "GOOGLE_PLAY_VERIFIED",
  CACHED_VERIFIED = "CACHED_VERIFIED"
}

export interface VerificationRequest {
  productId: string;
  purchaseToken: string;
}

export interface VerificationResponse {
  verified: boolean;
  status: EntitlementStatus;
  productId: string;
  expiryTimeMillis?: number;
  autoRenewing: boolean;
  orderId?: string;
  reason?: string;
}
