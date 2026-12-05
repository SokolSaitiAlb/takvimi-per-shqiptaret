import { expect } from "chai";
import { CommunityCounterService } from "../communityCounters";

function makeFakeDb(initialPost: Record<string, any> = {}) {
  const store = new Map<string, Record<string, any>>();
  store.set("communityPosts/post-1", { ...initialPost });
  const db: any = {
    collection: (name: string) => ({
      doc: (id: string) => ({ path: `${name}/${id}` })
    }),
    runTransaction: async (callback: (transaction: any) => Promise<unknown>) => {
      const pending: Array<() => void> = [];
      const transaction = {
        get: async (ref: { path: string }) => {
          const value = store.get(ref.path);
          return {
            exists: value !== undefined,
            get: (field: string) => value?.[field]
          };
        },
        update: (ref: { path: string }, data: Record<string, any>) => {
          pending.push(() => store.set(ref.path, { ...(store.get(ref.path) || {}), ...data }));
        },
        set: (ref: { path: string }, data: Record<string, any>) => {
          pending.push(() => store.set(ref.path, { ...data }));
        }
      };
      const result = await callback(transaction);
      pending.forEach(commit => commit());
      return result;
    }
  };
  return { db, store };
}

describe("CommunityCounterService", () => {
  it("increments a like counter exactly once for a duplicate event", async () => {
    const { db, store } = makeFakeDb({ likeCount: 4, commentCount: 2 });
    const service = new CommunityCounterService(db);
    await service.applyEvent("like-created-event-1", "post-1", "likeCount", 1);
    await service.applyEvent("like-created-event-1", "post-1", "likeCount", 1);
    expect(store.get("communityPosts/post-1")?.likeCount).to.equal(5);
  });

  it("decrements comment counters without allowing negative values", async () => {
    const { db, store } = makeFakeDb({ likeCount: 0, commentCount: 0 });
    const service = new CommunityCounterService(db);
    await service.applyEvent("comment-deleted-event-1", "post-1", "commentCount", -1);
    expect(store.get("communityPosts/post-1")?.commentCount).to.equal(0);
  });

  it("keeps like and comment counters independent", async () => {
    const { db, store } = makeFakeDb({ likeCount: 3, commentCount: 8 });
    const service = new CommunityCounterService(db);
    await service.applyEvent("like-created-event-2", "post-1", "likeCount", 1);
    await service.applyEvent("comment-created-event-2", "post-1", "commentCount", 1);
    const post = store.get("communityPosts/post-1");
    expect(post?.likeCount).to.equal(4);
    expect(post?.commentCount).to.equal(9);
  });

  it("records a missing post event without fabricating a post", async () => {
    const { db, store } = makeFakeDb();
    store.delete("communityPosts/post-1");
    const service = new CommunityCounterService(db);
    await service.applyEvent("like-created-missing", "deleted-post", "likeCount", 1);
    expect(store.has("communityPosts/deleted-post")).to.equal(false);
    expect(store.get("communityCounterEvents/like-created-missing")?.state).to.equal("POST_NOT_FOUND");
  });

  it("rejects invalid event keys and post IDs", async () => {
    const { db } = makeFakeDb({ likeCount: 0 });
    const service = new CommunityCounterService(db);
    let badEventRejected = false;
    let badPostRejected = false;
    try { await service.applyEvent("bad/event", "post-1", "likeCount", 1); } catch { badEventRejected = true; }
    try { await service.applyEvent("valid-event", "bad/post", "likeCount", 1); } catch { badPostRejected = true; }
    expect(badEventRejected).to.equal(true);
    expect(badPostRejected).to.equal(true);
  });

  it("rejects corrupted stored counter values and invalid deltas", async () => {
    const { db } = makeFakeDb({ likeCount: -4 });
    const service = new CommunityCounterService(db);
    let corruptValueRejected = false;
    let invalidDeltaRejected = false;
    try { await service.applyEvent("like-created-corrupt", "post-1", "likeCount", 1); } catch { corruptValueRejected = true; }
    try { await service.applyEvent("like-created-delta", "post-1", "likeCount", 2 as any); } catch { invalidDeltaRejected = true; }
    expect(corruptValueRejected).to.equal(true);
    expect(invalidDeltaRejected).to.equal(true);
  });

  it("reconciles create then delete to a zero count", async () => {
    const { db, store } = makeFakeDb({ likeCount: 0 });
    const service = new CommunityCounterService(db);
    const key = "communityPosts/post-1/likes/user-1";
    await service.applyStateEvent("create-1", key, "post-1", "likeCount", true, "2026-12-04T10:00:00.000Z");
    await service.applyStateEvent("delete-1", key, "post-1", "likeCount", false, "2026-12-04T10:00:01.000Z");
    expect(store.get("communityPosts/post-1")?.likeCount).to.equal(0);
  });

  it("ignores an older create event delivered after a newer delete", async () => {
    const { db, store } = makeFakeDb({ likeCount: 0 });
    const service = new CommunityCounterService(db);
    const key = "communityPosts/post-1/likes/user-2";
    await service.applyStateEvent("delete-newer", key, "post-1", "likeCount", false, "2026-12-04T10:00:02.000Z");
    await service.applyStateEvent("create-older", key, "post-1", "likeCount", true, "2026-12-04T10:00:01.000Z");
    expect(store.get("communityPosts/post-1")?.likeCount).to.equal(0);
    const state = Array.from(store.entries()).find(([path]) => path.startsWith("communityCounterState/"))?.[1];
    expect(state?.isPresent).to.equal(false);
  });


  it("reconciles comment moderation publish and unpublish transitions exactly once", async () => {
    const { db, store } = makeFakeDb({ commentCount: 2 });
    const service = new CommunityCounterService(db);
    const key = "communityPosts/post-1/comments/comment-moderation-1";

    await service.applyStateEvent(
      "comment-published-event",
      key,
      "post-1",
      "commentCount",
      true,
      "2026-12-04T10:00:00.000Z"
    );
    await service.applyStateEvent(
      "comment-published-event",
      key,
      "post-1",
      "commentCount",
      true,
      "2026-12-04T10:00:00.000Z"
    );
    expect(store.get("communityPosts/post-1")?.commentCount).to.equal(3);

    await service.applyStateEvent(
      "comment-unpublished-event",
      key,
      "post-1",
      "commentCount",
      false,
      "2026-12-04T10:00:01.000Z"
    );
    expect(store.get("communityPosts/post-1")?.commentCount).to.equal(2);

    await service.applyStateEvent(
      "comment-republished-event",
      key,
      "post-1",
      "commentCount",
      true,
      "2026-12-04T10:00:02.000Z"
    );
    expect(store.get("communityPosts/post-1")?.commentCount).to.equal(3);
  });

  it("does not apply a duplicate event twice", async () => {
    const { db, store } = makeFakeDb({ commentCount: 0 });
    const service = new CommunityCounterService(db);
    const key = "communityPosts/post-1/comments/comment-1";
    await service.applyStateEvent("comment-created-event", key, "post-1", "commentCount", true, "2026-12-04T10:00:00.000Z");
    await service.applyStateEvent("comment-created-event", key, "post-1", "commentCount", true, "2026-12-04T10:00:00.000Z");
    expect(store.get("communityPosts/post-1")?.commentCount).to.equal(1);
  });

  it("counts duplicate create deliveries for the same engagement only once", async () => {
    const { db, store } = makeFakeDb({ likeCount: 0 });
    const service = new CommunityCounterService(db);
    const key = "communityPosts/post-1/likes/user-1";
    await service.applyStateEvent("create-delivery-a", key, "post-1", "likeCount", true, "2026-12-04T10:00:00.000Z");
    await service.applyStateEvent("create-delivery-b", key, "post-1", "likeCount", true, "2026-12-04T10:00:00.000Z");
    expect(store.get("communityPosts/post-1")?.likeCount).to.equal(1);
    const state = Array.from(store.entries()).find(([path]) => path.startsWith("communityCounterState/"))?.[1];
    expect(state?.engagementPath).to.equal(key);
  });
});
