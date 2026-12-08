import * as admin from "firebase-admin";
import * as functions from "firebase-functions";
import { GooglePlayDeveloperService } from "./googlePlayService";
import { EntitlementAuthorityService } from "./entitlementAuthority";
import { VerificationRequest, VerificationResponse } from "./types";
import { safeLog, classifySafeError } from "./safeLogging";
import { CommunityCounterService } from "./communityCounters";
import { removeUserLeaderboardEntries } from "./leaderboardAuthority";

admin.initializeApp();
const db = admin.firestore();
const googlePlayService = new GooglePlayDeveloperService();
const entitlementAuthority = new EntitlementAuthorityService(db, googlePlayService);
const communityCounterService = new CommunityCounterService(db);

/** Server-owned engagement counters; Firestore retries are deduplicated by event ID. */
export const onCommunityLikeCreated = functions.firestore
  .document("communityPosts/{postId}/likes/{userId}")
  .onCreate(async (_snapshot, context) => {
    await communityCounterService.applyStateEvent(
      `like-created-${context.eventId}`,
      `communityPosts/${context.params.postId}/likes/${context.params.userId}`,
      context.params.postId,
      "likeCount",
      true,
      context.timestamp
    );
  });

export const onCommunityLikeDeleted = functions.firestore
  .document("communityPosts/{postId}/likes/{userId}")
  .onDelete(async (_snapshot, context) => {
    await communityCounterService.applyStateEvent(
      `like-deleted-${context.eventId}`,
      `communityPosts/${context.params.postId}/likes/${context.params.userId}`,
      context.params.postId,
      "likeCount",
      false,
      context.timestamp
    );
  });

export const onCommunityCommentCreated = functions.firestore
  .document("communityPosts/{postId}/comments/{commentId}")
  .onCreate(async (snapshot, context) => {
    // Pending comments are not visible in the community feed and must not inflate public counts.
    if (snapshot.get("moderationStatus") !== "PUBLISHED") return;
    await communityCounterService.applyStateEvent(
      `comment-created-${context.eventId}`,
      `communityPosts/${context.params.postId}/comments/${context.params.commentId}`,
      context.params.postId,
      "commentCount",
      true,
      context.timestamp
    );
  });

export const onCommunityCommentDeleted = functions.firestore
  .document("communityPosts/{postId}/comments/{commentId}")
  .onDelete(async (snapshot, context) => {
    // Only previously published comments contributed to the public aggregate.
    if (snapshot.get("moderationStatus") !== "PUBLISHED") return;
    await communityCounterService.applyStateEvent(
      `comment-deleted-${context.eventId}`,
      `communityPosts/${context.params.postId}/comments/${context.params.commentId}`,
      context.params.postId,
      "commentCount",
      false,
      context.timestamp
    );
  });


/** Keep public comment counts in sync when moderation publishes or unpublishes a comment. */
export const onCommunityCommentModerationChanged = functions.firestore
  .document("communityPosts/{postId}/comments/{commentId}")
  .onUpdate(async (change, context) => {
    const wasPublished = change.before.get("moderationStatus") === "PUBLISHED";
    const isPublished = change.after.get("moderationStatus") === "PUBLISHED";
    if (wasPublished === isPublished) return;

    await communityCounterService.applyStateEvent(
      `comment-moderation-${context.eventId}`,
      `communityPosts/${context.params.postId}/comments/${context.params.commentId}`,
      context.params.postId,
      "commentCount",
      isPublished,
      context.timestamp
    );
  });


/**
 * Removes the authenticated user's public leaderboard entries after they opt out.
 * Client Firestore writes are denied; Admin SDK is the only deletion authority.
 */
export const removeMyLeaderboardEntries = functions.https.onCall(
  async (_data, context): Promise<{ removed: number }> => {
    if (!context.auth || !context.auth.uid) {
      throw new functions.https.HttpsError(
        "unauthenticated",
        "Kërkohet autentikimi për të hequr të dhënat e renditjes."
      );
    }

    const removed = await removeUserLeaderboardEntries(db, context.auth.uid);
    return { removed };
  }
);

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
export const playBillingRtdn = functions.pubsub
  .topic("play-billing-rtdn")
  .onPublish(async (message, context) => {
    try {
      const messageBody = message.data
        ? Buffer.from(message.data, "base64").toString()
        : null;

      if (!messageBody) {
        safeLog("warn", "rtdn_empty_message_data", "RTDN_PARSE");
        return;
      }

      const rtdnPayload = JSON.parse(messageBody);
      const messageId = context && context.eventId ? String(context.eventId) : undefined;
      await entitlementAuthority.handleRtdnNotification(rtdnPayload, messageId);
    } catch (error: any) {
      safeLog("error", "rtdn_message_processing_failed", classifySafeError(error));
      // Do not re-throw if it's a permanent parsing failure, allowing Pub/Sub ack
    }
  });
