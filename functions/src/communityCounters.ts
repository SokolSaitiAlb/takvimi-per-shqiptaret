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
}
