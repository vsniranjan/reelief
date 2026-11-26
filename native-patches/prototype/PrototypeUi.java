// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/** Native blocked screen and navigation helpers for the supported Instagram build. */
public final class PrototypeUi {
    private static final int REELS_TAB_ID = 0x7f0b0c4e;
    private static WeakReference<AlertDialog> currentDialog = new WeakReference<>(null);

    private PrototypeUi() {}

    public static boolean allowsSingle(Enum<?> source) {
        if (source == null) return false;
        switch (source.name()) {
            case "DIRECT":
            // Reels shared in some DM threads report BLEND instead of DIRECT
            // (verified on-device 2026-11-26).
            case "BLEND":
            case "FEED_TIMELINE":
            case "FEED_TIMELINE_ALL":
            case "FEED_TIMELINE_FOLLOWING":
            case "FEED_TIMELINE_MIXED_UNCONNECTED":
            case "FEED_TIMELINE_POST_TAP":
                return true;
            default:
                return false;
        }
    }

    public static List<?> withoutReelsTab(List<?> tabs) {
        if (!ReeliefPreferences.hideTab()) return tabs;
        List<Object> visible = new ArrayList<>(tabs.size());
        for (Object tab : tabs) {
            if (!(tab instanceof Enum<?>) || !"CLIPS".equals(((Enum<?>) tab).name())) {
                visible.add(tab);
            }
        }
        return visible.size() == tabs.size() ? tabs : visible;
    }

    public static void hideTab(View root) {
        if (root == null || !ReeliefPreferences.hideTab()) return;
        Runnable update = () -> {
            View tab = root.findViewById(REELS_TAB_ID);
            if (tab != null && tab.getVisibility() != View.GONE) tab.setVisibility(View.GONE);
        };
        update.run();
        root.getViewTreeObserver().addOnGlobalLayoutListener(update::run);
    }

    public static void showBlocked(Activity activity) {
        if (activity == null) return;
        if (Looper.myLooper() != Looper.getMainLooper()) {
            activity.runOnUiThread(() -> showBlocked(activity));
            return;
        }
        if (activity.isFinishing() || activity.isDestroyed()) return;
        AlertDialog current = currentDialog.get();
        if (current != null && current.isShowing()) return;
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Reels are blocked")
                .setPositiveButton("Back", null)
                .create();
        dialog.show();
        currentDialog = new WeakReference<>(dialog);
    }

    @SuppressWarnings("deprecation")
    public static View createBlockedView(Activity activity) {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        TextView title = new TextView(activity);
        title.setText("Reels are blocked");
        title.setTextSize(22);
        title.setAccessibilityHeading(true);
        layout.addView(title);
        Button back = new Button(activity);
        back.setText("Back");
        back.setOnClickListener(view -> activity.onBackPressed());
        layout.addView(back);
        return layout;
    }
}
