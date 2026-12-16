// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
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
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Map<View, Runnable> pausedPagers = new WeakHashMap<>();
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

    private static void refreshNavigation() {
        boolean hidden = ReeliefPreferences.hideTab();
        for (Map.Entry<Activity, Boolean> entry : navigation.entrySet()) {
            Activity activity = entry.getKey();
            if (activity == null || activity.isFinishing() || activity.isDestroyed()
                    || !activity.hasWindowFocus() || entry.getValue() == hidden) continue;
            // Restoring Android instance state would restore Instagram's old pager position.
            activity.startActivity(freshNavigation(activity));
            entry.setValue(hidden);
            break;
        }
    }

    // Called by the viewer on the UI thread. The callback holds the pager weakly.
    public static void trackPager(View pager, Runnable lockInput) {
        if (remainingMillis() == 0) {
            main.post(lockInput);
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
        refreshNavigation();
    }
}
