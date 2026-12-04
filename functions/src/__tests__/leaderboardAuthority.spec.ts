import { expect } from "chai";
import { removeUserLeaderboardEntries } from "../leaderboardAuthority";

describe("LeaderboardAuthorityService", () => {
  it("deletes all 15 period/category ranking documents for one user", async () => {
    const deletedPaths: string[] = [];
    let committed = false;
    const db: any = {
      collection: (name: string) => ({
        doc: (board: string) => ({
          collection: (subcollection: string) => ({
            doc: (uid: string) => ({ path: `${name}/${board}/${subcollection}/${uid}` })
          })
        })
      }),
      batch: () => ({
        delete: (ref: { path: string }) => deletedPaths.push(ref.path),
        commit: async () => { committed = true; }
      })
    };

    const removed = await removeUserLeaderboardEntries(db, "user-123");
    expect(removed).to.equal(15);
    expect(deletedPaths).to.have.length(15);
    expect(new Set(deletedPaths).size).to.equal(15);
    expect(deletedPaths.every(path => path.endsWith("/rankings/user-123"))).to.equal(true);
    expect(committed).to.equal(true);
  });

  it("rejects invalid UIDs before creating a batch", async () => {
    let batchCreated = false;
    const db: any = { batch: () => { batchCreated = true; return {}; } };
    let rejected = false;
    try {
      await removeUserLeaderboardEntries(db, "user/other");
    } catch {
      rejected = true;
    }
    expect(rejected).to.equal(true);
    expect(batchCreated).to.equal(false);
  });
});
