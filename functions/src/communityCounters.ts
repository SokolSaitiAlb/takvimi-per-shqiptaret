import * as admin from "firebase-admin";
import { createHash } from "crypto";

export type CommunityCounterField = "likeCount" | "commentCount";

/**
 * Applies Firestore-triggered engagement deltas exactly once per event.
 * Clients may create/delete their own like/comment documents, but cannot write counters.
 */
export class CommunityCounterService {
  constructor(private readonly db: admin.firestore.Firestore) {}

  async applyEvent(
    eventKey: string,
    postId: string,
    counter: CommunityCounterField,
    delta: 1 | -1
  ): Promise<void> {
    if (!eventKey || eventKey.includes("/") || eventKey === "." || eventKey === "..") {
      throw new Error("Invalid community counter event key");
    }
    if (!postId || postId.includes("/")) {
      throw new Error("Invalid community post identifier");
    }
    if (counter !== "likeCount" && counter !== "commentCount") {
      throw new Error("Invalid community counter field");
    }
    if (delta !== 1 && delta !== -1) {
      throw new Error("Invalid community counter delta");
    }

    const eventRef = this.db.collection("communityCounterEvents").doc(eventKey);
    const postRef = this.db.collection("communityPosts").doc(postId);

    await this.db.runTransaction(async (transaction) => {
      const eventSnapshot = await transaction.get(eventRef);
      if (eventSnapshot.exists) return;

      const postSnapshot = await transaction.get(postRef);
      if (!postSnapshot.exists) {
        transaction.set(eventRef, {
          state: "POST_NOT_FOUND",
          postId,
          counter,
          delta,
          processedAt: admin.firestore.FieldValue.serverTimestamp()
        });
        return;
      }

      const rawCurrentValue = postSnapshot.get(counter);
      const currentValue = rawCurrentValue === undefined || rawCurrentValue === null
        ? 0
        : rawCurrentValue;

      if (typeof currentValue !== "number" || !Number.isSafeInteger(currentValue) || currentValue < 0) {
        throw new Error("Community counter has an invalid stored value");
      }

      transaction.update(postRef, {
        [counter]: Math.max(0, currentValue + delta),
        counterUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
      });
      transaction.set(eventRef, {
        state: "PROCESSED",
        postId,
        counter,
        delta,
        processedAt: admin.firestore.FieldValue.serverTimestamp()
      });
    });
  }

  /**
   * Reconciles one engagement document's presence. Firestore triggers can arrive
   * out of order, so the source event timestamp prevents stale events reversing
   * a newer create/delete operation.
   */
  async applyStateEvent(
    eventKey: string,
    engagementKey: string,
    postId: string,
    counter: CommunityCounterField,
    isPresent: boolean,
    eventTimestamp: string
  ): Promise<void> {
    if (!eventKey || eventKey.includes("/") || eventKey === "." || eventKey === "..") {
      throw new Error("Invalid community counter event key");
    }
    if (!engagementKey || !postId || postId.includes("/")) {
      throw new Error("Invalid community engagement or post identifier");
    }
    if (counter !== "likeCount" && counter !== "commentCount") {
      throw new Error("Invalid community counter field");
    }
    if (typeof isPresent !== "boolean") {
      throw new Error("Invalid community engagement state");
    }
    const eventTime = Date.parse(eventTimestamp);
    if (!Number.isFinite(eventTime)) {
      throw new Error("Invalid community event timestamp");
    }

    const stateId = createHash("sha256").update(engagementKey).digest("hex");
    const eventRef = this.db.collection("communityCounterEvents").doc(eventKey);
    const stateRef = this.db.collection("communityCounterState").doc(stateId);
    const postRef = this.db.collection("communityPosts").doc(postId);

    await this.db.runTransaction(async (transaction) => {
      const eventSnapshot = await transaction.get(eventRef);
      if (eventSnapshot.exists) return;

      const stateSnapshot = await transaction.get(stateRef);
      const previousEventTimestamp = stateSnapshot.exists ? stateSnapshot.get("eventTimestamp") : undefined;
      if (typeof previousEventTimestamp === "string" && eventTimestamp <= previousEventTimestamp) {
        transaction.set(eventRef, {
          state: "STALE",
          postId,
          counter,
          processedAt: admin.firestore.FieldValue.serverTimestamp()
        });
        return;
      }

      const wasPresent = stateSnapshot.exists && stateSnapshot.get("isPresent") === true;
      const delta = isPresent === wasPresent ? 0 : (isPresent ? 1 : -1);
      const postSnapshot = await transaction.get(postRef);

      transaction.set(stateRef, {
        postId,
        counter,
        isPresent,
        eventTimestamp,
        // Retain the source path so reconciliation tooling can identify the
        // engagement behind the SHA-256 state document without guessing.
        engagementPath: engagementKey,
        updatedAt: admin.firestore.FieldValue.serverTimestamp()
      });

      if (!postSnapshot.exists) {
        transaction.set(eventRef, {
          state: "POST_NOT_FOUND",
          postId,
          counter,
          delta,
          processedAt: admin.firestore.FieldValue.serverTimestamp()
        });
        return;
      }

      if (delta !== 0) {
        const rawCurrentValue = postSnapshot.get(counter);
        const currentValue = rawCurrentValue === undefined || rawCurrentValue === null ? 0 : rawCurrentValue;
        if (typeof currentValue !== "number" || !Number.isSafeInteger(currentValue) || currentValue < 0) {
          throw new Error("Community counter has an invalid stored value");
        }
        transaction.update(postRef, {
          [counter]: Math.max(0, currentValue + delta),
          counterUpdatedAt: admin.firestore.FieldValue.serverTimestamp()
        });
      }

      transaction.set(eventRef, {
        state: "PROCESSED",
        postId,
        counter,
        delta,
        processedAt: admin.firestore.FieldValue.serverTimestamp()
      });
    });
  }

}
