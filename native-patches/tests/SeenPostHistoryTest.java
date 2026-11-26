// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

class SeenPostHistoryTest {
    private static final long NOW = 1_800_000_000_000L;
    private static final String FOLLOWING = "feed_timeline_following";

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        SeenPostHistory h = new SeenPostHistory();
        switch (args[0]) {
            case "visibility":
                check(h.keep("a", "123_456", NOW), "new post must remain visible");
                check(h.keep("a", "123_456", NOW), "prefetch/delivery must not mark seen");
                check(!h.viewed("a", "123", FOLLOWING, "impression", NOW), "partial impression is not seen");
                check(!h.viewed("a", "123", FOLLOWING, "sub_viewed_impression", NOW), "sub-impression is not seen");
                check(!h.viewed("a", "123", "explore", "viewed_impression", NOW), "Explore cannot mark Home posts");
                check(!h.viewed("a", "123", "direct", "viewed_impression", NOW), "DM cannot mark Home posts");
                check(h.viewed("a", "123", FOLLOWING, "viewed_impression", NOW), "qualified view should mark parent");
                check(!h.keep("a", "123_456", NOW), "next delivery must hide viewed post");
                check(!h.viewed("a", "123", FOLLOWING, "viewed_impression", NOW + 1), "duplicate callback is idempotent");
                check(!h.viewed("a", "999", FOLLOWING, "viewed_impression", NOW), "undelivered post must not be marked");
                break;
            case "accounts":
                h.keep("a", "123", NOW);
                check(!h.viewed("b", "123", FOLLOWING, "viewed_impression", NOW), "delivery must be account-scoped");
                h.viewed("a", "123", FOLLOWING, "viewed_impression", NOW);
                check(h.keep("b", "123", NOW), "account switch must not hide another account's post");
                check(!h.keep("a", "123", NOW), "original account retains its history");
                check(h.keep(null, "123", NOW) && h.keep("a", null, NOW), "missing identity fails open");
                check(h.keep("", "123", NOW) && h.keep("a", "", NOW), "empty identity fails open");
                break;
            case "persistence":
                h.keep("account-private", "123_456", NOW);
                h.viewed("account-private", "123", FOLLOWING, "viewed_impression", NOW);
                String data = h.snapshot(NOW);
                check(!data.contains("account-private") && !data.contains("123_456"), "serialized state must not retain raw IDs");
                SeenPostHistory restored = new SeenPostHistory();
                restored.restore(data, NOW + 10);
                check(!restored.keep("account-private", "123", NOW + 10), "history must survive process recreation");
                check(restored.keep("account-private", "456", NOW + 10), "unseen post remains visible");
                break;
            case "expiry":
                h.keep("a", "123", NOW);
                h.viewed("a", "123", FOLLOWING, "viewed_impression", NOW);
                check(!h.keep("a", "123", NOW + SeenPostHistory.RETENTION_MS - 1), "retain within window");
                check(h.keep("a", "123", NOW + SeenPostHistory.RETENTION_MS), "expire at retention boundary");
                check(h.keep("a", "123", NOW - 1), "clock rollback fails open");
                h.restore(h.snapshot(NOW), NOW - 1);
                check(h.keep("a", "123", NOW - 1), "future timestamps must not hide posts after restart");
                break;
            case "corruption":
                String key = SeenPostHistory.key("a", "123");
                h.restore("garbage\n" + key + ":oops\n" + key + ":-1\n" + key + ":" + (NOW + 1), NOW);
                check(h.keep("a", "123", NOW), "malformed, negative and future entries fail open");
                h.restore("bad\n" + key + ":" + NOW + "\n", NOW);
                check(!h.keep("a", "123", NOW), "valid entries survive neighboring corruption");
                h.restore(new String(new char[500_001]), NOW);
                check(h.keep("a", "123", NOW), "oversized state fails open");
                break;
            case "cutoff":
                long cutoff = NOW / 1000;
                check(SeenPostHistory.publishedBefore(cutoff - 1, cutoff), "older unloaded post must be hidden");
                check(SeenPostHistory.publishedBefore(cutoff, cutoff), "cutoff is inclusive");
                check(!SeenPostHistory.publishedBefore(cutoff + 1, cutoff), "new post must remain visible");
                check(!SeenPostHistory.publishedBefore(null, cutoff), "unknown timestamp must fail open");
                check(!SeenPostHistory.publishedBefore(0L, cutoff), "zero timestamp must fail open");
                check(!SeenPostHistory.publishedBefore(-1L, cutoff), "invalid timestamp must fail open");
                check(!SeenPostHistory.publishedBefore(cutoff, 0), "fresh installation must not hide all older posts");
                check(!SeenPostHistory.accountKey("a").equals(SeenPostHistory.accountKey("b")), "cutoff keys must be account scoped");
                break;
            case "bounds":
                for (int i = 0; i <= SeenPostHistory.MAX_ENTRIES; i++) {
                    h.keep("a", Integer.toString(i), NOW + i);
                    h.viewed("a", Integer.toString(i), FOLLOWING, "viewed_impression", NOW + i);
                }
                check(h.snapshot(NOW + SeenPostHistory.MAX_ENTRIES).split("\n").length == SeenPostHistory.MAX_ENTRIES,
                        "persistent history must be bounded");
                check(h.keep("a", "0", NOW + SeenPostHistory.MAX_ENTRIES), "oldest entry should be evicted");
                check(!h.keep("a", Integer.toString(SeenPostHistory.MAX_ENTRIES), NOW + SeenPostHistory.MAX_ENTRIES),
                        "newest entry should remain hidden");
                break;
            default: throw new AssertionError("Unknown scenario");
        }
        System.out.println("Seen-post " + args[0] + " checks passed");
    }
}
