// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

/** Local history adapter; filtering never mutates an already displayed feed. */
public final class SeenPosts {
    private static final SeenPostHistory history = new SeenPostHistory();
    private static SharedPreferences storage;
    private static Handler handler;
    private static boolean pending;
    private static String activeAccount;

    private SeenPosts() {}

    static synchronized void initialize(Context context) {
        try {
            storage = context.getSharedPreferences("reelief_seen_posts", Context.MODE_PRIVATE);
            history.restore(storage.getString("history_v1", ""), System.currentTimeMillis());
            activeAccount = storage.getString("active_account_v1", null);
            handler = new Handler(Looper.getMainLooper());
        } catch (RuntimeException failure) {
            storage = null; // Fail open: a storage issue must not hide the feed.
        }
    }

    public static boolean isFollowing(String module) {
        return ReeliefPreferences.hideSeen() && SeenPostHistory.isFollowing(module);
    }

    public static boolean isViewed(String module, String event) {
        return ReeliefPreferences.hideSeen() && SeenPostHistory.isViewed(module, event);
    }

    public static synchronized void beginFollowing(String account) {
        if (storage == null) return;
        String next = SeenPostHistory.accountKey(account);
        if (next != null && !next.equals(activeAccount)) {
            activeAccount = next;
            storage.edit().putString("active_account_v1", next).apply();
        }
    }

    public static synchronized boolean keep(String account, String media, Long publishedSeconds) {
        if (storage == null) return true;
        String accountKey = SeenPostHistory.accountKey(account);
        long cutoff = accountKey == null ? 0 : storage.getLong("before_" + accountKey, 0);
        if (SeenPostHistory.publishedBefore(publishedSeconds, cutoff)) return false;
        return history.keep(account, media, System.currentTimeMillis());
    }

    /** Explicit maintenance action; never runs automatically on install or account switching. */
    public static synchronized boolean markAllSeen(long cutoffSeconds) {
        if (storage == null || activeAccount == null || cutoffSeconds <= 0
                || cutoffSeconds > System.currentTimeMillis() / 1000) return false;
        String key = "before_" + activeAccount;
        long previous = storage.getLong(key, 0);
        return storage.edit().putLong(key, Math.max(previous, cutoffSeconds)).commit();
    }

    public static synchronized void markViewed(String account, String media, String module, String event) {
        if (storage == null || !history.viewed(account, media, module, event, System.currentTimeMillis())
                || pending) return;
        pending = true;
        // Coalesce carousel/repeated viewport callbacks. SharedPreferences.apply
        // persists asynchronously; no per-impression synchronous disk writes.
        handler.postDelayed(SeenPosts::persist, 1000);
    }

    private static synchronized void persist() {
        pending = false;
        try {
            storage.edit().putString("history_v1", history.snapshot(System.currentTimeMillis())).apply();
        } catch (RuntimeException failure) {
            storage = null;
        }
    }
}
