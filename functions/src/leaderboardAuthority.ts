import * as admin from "firebase-admin";

const LEADERBOARD_PERIODS = ["WEEKLY", "MONTHLY", "ALL_TIME"] as const;
const LEADERBOARD_CATEGORIES = [
  "OVERALL_KHAIR",
  "DHIKR",
  "QURAN",
  "FASTING",
  "PRAYER"
] as const;

/**
 * Removes every public ranking document belonging to one authenticated UID.
 * This is intentionally an opt-out operation only; clients cannot publish scores.
 */
export async function removeUserLeaderboardEntries(
  db: admin.firestore.Firestore,
  uid: string
): Promise<number> {
  if (!uid || uid.trim() !== uid || uid.includes("/") || uid.length > 128) {
    throw new Error("Invalid authenticated UID.");
  }

  const batch = db.batch();
  let removed = 0;

  for (const period of LEADERBOARD_PERIODS) {
    for (const category of LEADERBOARD_CATEGORIES) {
      const ref = db
        .collection("communityLeaderboards")
        .doc(`${period}_${category}`)
        .collection("rankings")
        .doc(uid);
      batch.delete(ref);
      removed += 1;
    }
  }

  await batch.commit();
  return removed;
}
