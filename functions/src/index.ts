import * as admin from "firebase-admin";
import * as functions from "firebase-functions";
import { GooglePlayDeveloperService } from "./googlePlayService";
import { EntitlementAuthorityService } from "./entitlementAuthority";
import { VerificationRequest, VerificationResponse } from "./types";
import { safeLog, classifySafeError } from "./safeLogging";

admin.initializeApp();
const db = admin.firestore();
const googlePlayService = new GooglePlayDeveloperService();
const entitlementAuthority = new EntitlementAuthorityService(db, googlePlayService);

/**
 * Callable Cloud Function: verifySupporterPurchase
 * Validates a Google Play purchase token server-authoritatively against Google Play Developer API
 * and updates Firestore user entitlement documents.
 */
export const verifySupporterPurchase = functions.https.onCall(
  async (data: VerificationRequest, context): Promise<VerificationResponse> => {
    // 1. Enforce Authentication Context
    if (!context.auth || !context.auth.uid) {
      throw new functions.https.HttpsError(
        "unauthenticated",
        "Kërkesa duhet të jetë e autentikuar me një llogari përdoruesi."
      );
    }

    const uid = context.auth.uid;
    return await entitlementAuthority.verifySupporterPurchase(uid, data);
  }
);

/**
 * Cloud Pub/Sub Trigger: playBillingRtdn
 * Ingests Real-Time Developer Notifications (RTDN) published by Google Play to the configured Pub/Sub topic.
 */
export const playBillingRtdn = functions.runWith({ failurePolicy: true }).pubsub
  .topic("play-billing-rtdn")
  .onPublish(async (message, context) => {
    const messageBody = message.data
      ? Buffer.from(message.data, "base64").toString()
      : null;

    if (!messageBody) {
      safeLog("warn", "rtdn_empty_message_data", "RTDN_PARSE");
      return;
    }

    let rtdnPayload: unknown;
    try {
      rtdnPayload = JSON.parse(messageBody);
    } catch (error: any) {
      // Malformed payloads are permanent input errors; acknowledge instead of retrying.
      safeLog("warn", "rtdn_invalid_json", classifySafeError(error));
      return;
    }

    const messageId = context && context.eventId ? String(context.eventId) : undefined;
    // Operational failures must escape the handler so Pub/Sub retries the delivery.
    await entitlementAuthority.handleRtdnNotification(rtdnPayload as Parameters<typeof entitlementAuthority.handleRtdnNotification>[0], messageId);
  });
