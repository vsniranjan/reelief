// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;

import java.util.Map;
import java.util.WeakHashMap;

/** The pause is process-local. A cold start always restores blocking. */
public final class ReelPause {
    private static final long DURATION_MILLIS = 5 * 60 * 1000L;
    private static final long NAVIGATION_RECHECK_MILLIS = 500L;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Map<View, Runnable> pausedPagers = new WeakHashMap<>();
    private static final Map<View, Boolean> knownPagers = new WeakHashMap<>();
    private static final Map<Activity, Boolean> navigation = new WeakHashMap<>();
    private static volatile long deadline;
    private static final Runnable expiry = ReelPause::checkExpiry;
    private static final ViewTreeObserver.OnWindowFocusChangeListener focus = focused -> {
        if (focused) checkExpiry();
    };

    private ReelPause() {}

    public static long remainingMillis() {
        return Math.max(0, deadline - SystemClock.elapsedRealtime());
    }

    static void pause() {
        if (remainingMillis() > 0) return;
        deadline = SystemClock.elapsedRealtime() + DURATION_MILLIS;
        checkExpiry();
    }

    static void resume() {
        deadline = 0;
        checkExpiry();
    }

    static Intent freshNavigation(Activity activity) {
        return Intent.makeRestartActivityTask(new ComponentName(activity.getPackageName(),
                "com.instagram.android.activity.MainTabActivity"));
    }

    // The native controller supplies its actual host when it builds the tab list.
    public static void trackNavigation(Activity activity) {
        if (navigation.put(activity, ReeliefPreferences.hideTab()) != null || activity.getWindow() == null) return;
        Updates.watch(activity);
        activity.getWindow().getDecorView().getViewTreeObserver()
                .addOnWindowFocusChangeListener(focus);
    }

    // A cached pager can remain attached after switching tabs. Require actual
    // visibility within this host's window, not merely an attached view.
    private static boolean hasVisibleReel(Activity activity) {
        View decor = activity.getWindow().getDecorView();
        Rect window = new Rect();
        if (!decor.getGlobalVisibleRect(window)) return false;
        Rect bounds = new Rect();
        for (View pager : knownPagers.keySet()) {
            if (pager != null && pager.isAttachedToWindow() && pager.isShown()
                    && pager.getWindowVisibility() == View.VISIBLE && pager.getRootView() == decor
                    && pager.getGlobalVisibleRect(bounds) && Rect.intersects(window, bounds)) return true;
        }
        return false;
    }

    // Returns true only when a focused host still needs a deferred rebuild.
    private static boolean refreshNavigation() {
        boolean hidden = ReeliefPreferences.hideTab();
        for (Map.Entry<Activity, Boolean> entry : navigation.entrySet()) {
            Activity activity = entry.getKey();
            if (activity == null || activity.isFinishing() || activity.isDestroyed()
                    || activity.getWindow() == null || !activity.hasWindowFocus()
                    || entry.getValue() == hidden) continue;
            // Blocking and paging are already restored. Rebuilding the task
            // now would destroy the reel that the user is watching.
            if (hidden && hasVisibleReel(activity)) return true;
            // Restoring Android instance state would restore Instagram's old pager position.
            activity.startActivity(freshNavigation(activity));
            entry.setValue(hidden);
            break;
        }
        return false;
    }

    // Called by the viewer on the UI thread. The callback holds the pager weakly.
    public static void trackPager(View pager, Runnable lockInput) {
        knownPagers.put(pager, Boolean.TRUE);
        if (remainingMillis() == 0) {
            // The native guard locks immediately; avoid a stale deferred lock
            // if a fresh pause starts before this callback executes.
            main.post(() -> { if (remainingMillis() == 0) lockInput.run(); });
            return;
        }
        if (pausedPagers.put(pager, lockInput) == null) {
            pager.getViewTreeObserver().addOnWindowFocusChangeListener(focus);
        }
    }

    static void checkExpiry() {
        main.removeCallbacks(expiry);
        long remaining = remainingMillis();
        if (remaining > 0) {
            refreshNavigation();
            main.postDelayed(expiry, remaining);
            return;
        }
        for (Map.Entry<View, Runnable> pager : pausedPagers.entrySet()) {
            View view = pager.getKey();
            if (view == null) continue;
            view.getViewTreeObserver().removeOnWindowFocusChangeListener(focus);
            pager.getValue().run();
        }
        pausedPagers.clear();
        // Recheck even if the native tab switch keeps the same window focus.
        // No polling is needed when unfocused: the focus listener retries.
        if (refreshNavigation()) main.postDelayed(expiry, NAVIGATION_RECHECK_MILLIS);
    }
}
