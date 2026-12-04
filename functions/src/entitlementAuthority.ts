import * as admin from "firebase-admin";
import {
  ALLOWED_PRODUCT_IDS,
  SUPPORTER_COSMETICS,
  EntitlementStatus,
  EntitlementSource,
  VerificationRequest,
  VerificationResponse
} from "./types";
import { hashToken, redactUid } from "./sanitizer";
import { GooglePlayDeveloperService, GooglePlaySubscriptionStatus } from "./googlePlayService";
import { safeLog, classifySafeError } from "./safeLogging";

export type RtdnClaimDecision = "skip" | "busy" | "claim";

/** Pure lease policy: only completed messages may be acknowledged as duplicates. */
export function resolveRtdnClaimDecision(
  state: unknown,
  claimedAt: unknown,
  nowMillis: number,
  leaseMillis: number
): RtdnClaimDecision {
  if (state === "PROCESSED") return "skip";
  if (
    state === "PROCESSING" &&
    typeof claimedAt === "number" &&
    Number.isFinite(claimedAt) &&
    nowMillis - claimedAt < leaseMillis
  ) return "busy";
  return "claim";
}

export class EntitlementAuthorityService {
  private db: admin.firestore.Firestore;
  private googlePlayService: GooglePlayDeveloperService;

  constructor(db: admin.firestore.Firestore, googlePlayService: GooglePlayDeveloperService) {
    this.db = db;
    this.googlePlayService = googlePlayService;
  }

  /**
   * Authoritatively verifies a purchase submitted by an authenticated Firebase user.
   */
  async verifySupporterPurchase(
    uid: string,
    request: VerificationRequest
  ): Promise<VerificationResponse> {
    const { productId: rawProductId, purchaseToken } = request;

    // 1. Strict Product ID Whitelist (exact membership; trim is the existing safe normalization)
    const requestedProductId = typeof rawProductId === "string" ? rawProductId.trim() : "";
    if (!requestedProductId || !ALLOWED_PRODUCT_IDS.has(requestedProductId)) {
      safeLog("warn", "verification_rejected_unauthorized_product", "VALIDATION", { uid: redactUid(uid) });
      return {
        verified: false,
        status: EntitlementStatus.VERIFICATION_FAILED,
        productId: requestedProductId,
        autoRenewing: false,
        reason: "Invalid product identifier"
      };
    }

    // 2. Token Format Validation
    if (!purchaseToken || purchaseToken.trim().length < 8) {
      safeLog("warn", "verification_rejected_malformed_token", "VALIDATION", { uid: redactUid(uid) });
      return {
        verified: false,
        status: EntitlementStatus.VERIFICATION_FAILED,
        productId: requestedProductId,
        autoRenewing: false,
        reason: "Invalid purchase token"
      };
    }

    const tokenHash = hashToken(purchaseToken);

    // 3. Anti-Theft & Token Ownership Check
    const tokenRegistryRef = this.db.collection("purchaseTokenRegistry").doc(tokenHash);
    const tokenRegistryDoc = await tokenRegistryRef.get();

    if (tokenRegistryDoc.exists) {
      const boundUid = tokenRegistryDoc.data()?.uid;
      if (boundUid && boundUid !== uid) {
        safeLog("error", "security_alert_token_reuse_across_uids", "AUTHENTICATION", { uid: redactUid(uid) });
        return {
          verified: false,
          status: EntitlementStatus.VERIFICATION_FAILED,
          productId: requestedProductId,
          autoRenewing: false,
          reason: "Purchase token is already registered to a different account."
        };
      }
    }

    // 4. Authoritative Google Play Developer API Query
    let gpStatus: GooglePlaySubscriptionStatus;
    try {
      gpStatus = await this.googlePlayService.getSubscriptionState(purchaseToken, requestedProductId);
    } catch (error: any) {
      safeLog("error", "google_play_verification_failed", classifySafeError(error), { uid: redactUid(uid) });

      // Safe fail-closed: Do NOT elevate privileges on API failure
      return {
        verified: false,
        status: EntitlementStatus.VERIFICATION_FAILED,
        productId: requestedProductId,
        autoRenewing: false,
        reason: "Google Play API verification failed. Please try again."
      };
    }

    // 4b. End-to-end product identity binding (defense in depth).
    // The requested product ID must exactly equal the verified Google Play line-item product ID.
    // A mismatch fails closed before any authoritative write.
    const verifiedProductId = gpStatus.productId;
    if (
      !verifiedProductId ||
      !ALLOWED_PRODUCT_IDS.has(verifiedProductId) ||
      verifiedProductId !== requestedProductId
    ) {
      safeLog("warn", "verification_rejected_product_identity_mismatch", "PRODUCT_MISMATCH", { uid: redactUid(uid) });
      return {
        verified: false,
        status: EntitlementStatus.VERIFICATION_FAILED,
        productId: requestedProductId,
        autoRenewing: false,
        reason: "Google Play API verification failed. Please try again."
      };
    }

    const authoritativeProductId = verifiedProductId;

    // 5. Evaluate Lifecycle and Resolved State
    const now = Date.now();
    const expiryTimeMillis = gpStatus.expiryTimeMillis;
    const isExpired = expiryTimeMillis <= now;
    const isValid = gpStatus.isValid && !isExpired;

    let resolvedStatus: EntitlementStatus;
    if (isValid) {
      if (gpStatus.subscriptionState === "SUBSCRIPTION_STATE_CANCELED" || !gpStatus.autoRenewing) {
        resolvedStatus = EntitlementStatus.CANCELLED_BUT_ACTIVE;
      } else {
        resolvedStatus = EntitlementStatus.ACTIVE_SUPPORTER;
      }
    } else if (isExpired) {
      resolvedStatus = EntitlementStatus.EXPIRED_SUPPORTER;
    } else {
      resolvedStatus = EntitlementStatus.VERIFICATION_FAILED;
    }

    const isVerified = isValid;

    // 6. Idempotent Transaction: Bind Token Registry & Write Authoritative Firestore Entitlement
    await this.db.runTransaction(async (transaction) => {
      // Register token ownership
      transaction.set(tokenRegistryRef, {
        uid,
        productId: authoritativeProductId,
        tokenHash,
        lastVerifiedAt: admin.firestore.FieldValue.serverTimestamp(),
        orderId: gpStatus.orderId || null,
        status: resolvedStatus
      }, { merge: true });

      // Write authoritative user entitlement document
      const entitlementDocRef = this.db.collection("users")
        .doc(uid)
        .collection("entitlements")
        .doc("supporter");

      transaction.set(entitlementDocRef, {
        isActive: isValid,
        isVerified: isVerified,
        productId: authoritativeProductId,
        purchaseTokenHash: tokenHash,
        orderId: gpStatus.orderId || null,
        expiryTimeMillis,
        autoRenewing: gpStatus.autoRenewing,
        status: resolvedStatus,
        source: isVerified ? EntitlementSource.GOOGLE_PLAY_VERIFIED : EntitlementSource.NONE,
        subscriptionState: gpStatus.subscriptionState,
        lastVerifiedAt: admin.firestore.FieldValue.serverTimestamp(),
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      }, { merge: true });

      // Grant supporter cosmetics in server-authoritative context if verified active
      if (isVerified) {
        for (const cosmeticId of SUPPORTER_COSMETICS) {
          const cosmeticDocRef = this.db.collection("users")
            .doc(uid)
            .collection("cosmetics")
            .doc(cosmeticId);

          transaction.set(cosmeticDocRef, {
            cosmeticId,
            unlockedAt: admin.firestore.FieldValue.serverTimestamp(),
            source: "SUPPORTER",
            equipped: false,
            schemaVersion: 1
          }, { merge: true });
        }
      }

      // Record Audit Event
      const auditRef = this.db.collection("billingEvents").doc();
      transaction.set(auditRef, {
        uid,
        productId: authoritativeProductId,
        tokenHash,
        orderId: gpStatus.orderId || null,
        status: resolvedStatus,
        isVerified,
        eventType: "VERIFY_PURCHASE",
        timestamp: admin.firestore.FieldValue.serverTimestamp()
      });
    });

    safeLog("info", "entitlement_verification_completed", "INTERNAL", {
      uid: redactUid(uid),
      status: resolvedStatus,
      isVerified
    });

    return {
      verified: isVerified,
      status: resolvedStatus,
      productId: authoritativeProductId,
      expiryTimeMillis,
      autoRenewing: gpStatus.autoRenewing,
      orderId: gpStatus.orderId
    };
  }

  /**
   * Handles incoming Real-Time Developer Notifications (RTDN) from Cloud Pub/Sub.
   */
  async handleRtdnNotification(
    data: {
      version?: string;
      packageName?: string;
      eventTimeMillis?: string;
      subscriptionNotification?: {
        version?: string;
        notificationType?: number;
        purchaseToken?: string;
        subscriptionId?: string;
      };
      testNotification?: {
        version?: string;
      };
    },
    messageId?: string
  ): Promise<void> {
    // E4: test notifications never grant entitlements.
    if (data && data.testNotification) {
      safeLog("info", "rtdn_test_notification_received", "RTDN_VALIDATION");
      return;
    }

    const subNotification = data ? data.subscriptionNotification : undefined;
    if (!subNotification) {
      safeLog("warn", "rtdn_missing_subscription_payload", "RTDN_VALIDATION");
      return;
    }

    // E1: package-name validation (exact equality, before any lookup/mutation).
    const packageName = typeof data.packageName === "string" ? data.packageName.trim() : "";
    if (packageName !== "com.albkestrel.takvimi_per_shqiptaret") {
      safeLog("warn", "rtdn_invalid_package_name", "RTDN_VALIDATION");
      return;
    }

    // E4: validate subscription notification fields.
    const purchaseToken = typeof subNotification.purchaseToken === "string" ? subNotification.purchaseToken.trim() : "";
    const subscriptionId = typeof subNotification.subscriptionId === "string" ? subNotification.subscriptionId.trim() : "";
    const notificationType = subNotification.notificationType;
    if (!purchaseToken || purchaseToken.length < 8) {
      safeLog("warn", "rtdn_invalid_purchase_token", "RTDN_VALIDATION");
      return;
    }
    if (!subscriptionId || !ALLOWED_PRODUCT_IDS.has(subscriptionId)) {
      safeLog("warn", "rtdn_invalid_subscription_id", "RTDN_VALIDATION");
      return;
    }
    if (typeof notificationType !== "number" || !Number.isFinite(notificationType)) {
      safeLog("warn", "rtdn_invalid_notification_type", "RTDN_VALIDATION");
      return;
    }

    const tokenHash = hashToken(purchaseToken);

    safeLog("info", "rtdn_processing", "RTDN_VALIDATION", { notificationType });

    // E3: deduplication (conditional on messageId; production always provides it).
    const hasMessageId = typeof messageId === "string" && messageId.trim().length > 0;
    let normalizedMessageId: string | null = null;
    if (hasMessageId) {
      const mid = messageId!.trim();
      if (mid.length > 1024 || mid.includes("/") || mid === "." || mid === "..") {
        safeLog("warn", "rtdn_invalid_message_id", "RTDN_VALIDATION");
        return;
      }
      normalizedMessageId = mid;

      const claimResult = await this._claimRtdnMessage(normalizedMessageId);
      if (claimResult === "skip") {
        safeLog("info", "rtdn_duplicate_message_skipped", "RTDN_VALIDATION", { notificationType });
        return;
      }
      if (claimResult === "busy") {
        safeLog("info", "rtdn_message_lease_busy", "RTDN_VALIDATION", { notificationType });
        throw new Error("RTDN message is currently being processed; retry after lease");
      }
      if (claimResult === "error") {
        safeLog("error", "rtdn_claim_failed", "RTDN_VALIDATION", { notificationType });
        throw new Error("RTDN message claim failed");
      }
    }

    // Lookup token binding to find which UID owns this purchase
    const tokenRegistryRef = this.db.collection("purchaseTokenRegistry").doc(tokenHash);
    const tokenRegistryDoc = await tokenRegistryRef.get();

    if (!tokenRegistryDoc.exists) {
      await this._finalizeRtdnMessage(normalizedMessageId, "FAILED");
      safeLog("warn", "rtdn_unindexed_purchase_token", "PURCHASE_NOT_FOUND");
      // A notification may arrive before the client-side purchase verification has
      // registered the token. Retry instead of permanently acknowledging the event.
      throw new Error("RTDN purchase token is not registered yet");
    }

    const uid = tokenRegistryDoc.data()?.uid;
    if (!uid) {
      await this._finalizeRtdnMessage(normalizedMessageId, "FAILED");
      safeLog("warn", "rtdn_no_uid_for_token", "PURCHASE_NOT_FOUND");
      return;
    }

    // Cross-UID / registered product identity check (E2).
    const registeredProductId = tokenRegistryDoc.data()?.productId;
    if (registeredProductId && registeredProductId !== subscriptionId) {
      await this._finalizeRtdnMessage(normalizedMessageId, "FAILED");
      safeLog("warn", "rtdn_registered_product_mismatch", "PRODUCT_MISMATCH", { uid: redactUid(uid) });
      return;
    }

    // Re-verify authoritatively with Google Play Developer API (Zero-Trust)
    let gpStatus: GooglePlaySubscriptionStatus;
    try {
      gpStatus = await this.googlePlayService.getSubscriptionState(purchaseToken, subscriptionId);
    } catch (error: any) {
      await this._finalizeRtdnMessage(normalizedMessageId, "FAILED");
      safeLog("error", "rtdn_reverification_failed", classifySafeError(error), { uid: redactUid(uid) });
      throw new Error("RTDN Google Play re-verification failed");
    }

    // E2: verified product identity must equal subscriptionId.
    const verifiedProductId = gpStatus.productId;
    if (!verifiedProductId || !ALLOWED_PRODUCT_IDS.has(verifiedProductId) || verifiedProductId !== subscriptionId) {
      await this._finalizeRtdnMessage(normalizedMessageId, "FAILED");
      safeLog("warn", "rtdn_verified_product_mismatch", "PRODUCT_MISMATCH", { uid: redactUid(uid) });
      return;
    }

    const authoritativeProductId = verifiedProductId;

    const now = Date.now();
    const expiryTimeMillis = gpStatus.expiryTimeMillis;
    const isExpired = expiryTimeMillis <= now;
    const isValid = gpStatus.isValid && !isExpired;

    let resolvedStatus: EntitlementStatus;
    if (isValid) {
      if (gpStatus.subscriptionState === "SUBSCRIPTION_STATE_CANCELED" || !gpStatus.autoRenewing) {
        resolvedStatus = EntitlementStatus.CANCELLED_BUT_ACTIVE;
      } else {
        resolvedStatus = EntitlementStatus.ACTIVE_SUPPORTER;
      }
    } else if (isExpired) {
      resolvedStatus = EntitlementStatus.EXPIRED_SUPPORTER;
    } else {
      resolvedStatus = EntitlementStatus.VERIFICATION_FAILED;
    }

    // Update Firestore entitlement document authoritatively
    try {
      await this.db.runTransaction(async (transaction) => {
        const entitlementDocRef = this.db.collection("users")
          .doc(uid)
          .collection("entitlements")
          .doc("supporter");

        transaction.set(entitlementDocRef, {
          isActive: isValid,
          isVerified: isValid,
          productId: authoritativeProductId,
          purchaseTokenHash: tokenHash,
          orderId: gpStatus.orderId || null,
          expiryTimeMillis,
          autoRenewing: gpStatus.autoRenewing,
          status: resolvedStatus,
          source: isValid ? EntitlementSource.GOOGLE_PLAY_VERIFIED : EntitlementSource.NONE,
          subscriptionState: gpStatus.subscriptionState,
          rtdnNotificationType: notificationType,
          lastVerifiedAt: admin.firestore.FieldValue.serverTimestamp(),
          updatedAt: admin.firestore.FieldValue.serverTimestamp()
        }, { merge: true });

        // Update registry product identity (merge) for consistency.
        transaction.set(tokenRegistryRef, {
          productId: authoritativeProductId,
          lastVerifiedAt: admin.firestore.FieldValue.serverTimestamp(),
          orderId: gpStatus.orderId || null,
          status: resolvedStatus
        }, { merge: true });

        // Audit RTDN event
        const auditRef = this.db.collection("billingEvents").doc();
        transaction.set(auditRef, {
          uid,
          productId: authoritativeProductId,
          tokenHash,
          notificationType,
          orderId: gpStatus.orderId || null,
          status: resolvedStatus,
          eventType: "RTDN_UPDATE",
          timestamp: admin.firestore.FieldValue.serverTimestamp()
        });
      });
    } catch (error: any) {
      await this._finalizeRtdnMessage(normalizedMessageId, "FAILED");
      safeLog("error", "rtdn_transaction_failed", classifySafeError(error), { uid: redactUid(uid) });
      throw new Error("RTDN entitlement transaction failed");
    }

    await this._finalizeRtdnMessage(normalizedMessageId, "PROCESSED");

    safeLog("info", "rtdn_processed", "RTDN_VALIDATION", {
      uid: redactUid(uid),
      status: resolvedStatus,
      notificationType
    });
  }

  // --- RTDN deduplication helpers ---

  private async _claimRtdnMessage(messageId: string): Promise<"claimed" | "skip" | "busy" | "error"> {
    const ref = this.db.collection("rtdnProcessedMessages").doc(messageId);
    const LEASE_MS = 60 * 1000;
    try {
      const result = await this.db.runTransaction(async (transaction: any) => {
        const doc = await transaction.get(ref);
        const now = Date.now();
        if (doc.exists) {
          const data = doc.data() || {};
          const decision = resolveRtdnClaimDecision(data.state, data.claimedAt, now, LEASE_MS);
          if (decision === "skip" || decision === "busy") return decision;
          // expired lease or FAILED -> re-claim
          transaction.set(ref, {
            state: "PROCESSING",
            claimedAt: now,
            updatedAt: now
          }, { merge: true });
          return "claimed";
        }
        transaction.set(ref, {
          state: "PROCESSING",
          claimedAt: now,
          createdAt: now,
          updatedAt: now
        });
        return "claimed";
      });
      return result;
    } catch (e) {
      return "error";
    }
  }

  private async _finalizeRtdnMessage(messageId: string | null, state: "PROCESSED" | "FAILED"): Promise<void> {
    if (!messageId) return;
    const ref = this.db.collection("rtdnProcessedMessages").doc(messageId);
    try {
      await this.db.runTransaction(async (transaction: any) => {
        const doc = await transaction.get(ref);
        if (!doc.exists) return;
        transaction.set(ref, {
          state,
          updatedAt: Date.now()
        }, { merge: true });
      });
    } catch (e) {
      // best effort
    }
  }
}
