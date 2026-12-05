// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.os.Looper;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Window;
import android.widget.ScrollView;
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
        if (root == null) return;
        Context context = root.getContext();
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            Context base = ((ContextWrapper) context).getBaseContext();
            if (base == null || base == context) break;
            context = base;
        }
        if (context instanceof Activity) ReelPause.trackNavigation((Activity) context);
        root.getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (focused) ReelPause.checkExpiry();
        });
        Runnable update = () -> {
            View tab = root.findViewById(REELS_TAB_ID);
            int visibility = ReeliefPreferences.hideTab() ? View.GONE : View.VISIBLE;
            if (tab != null && tab.getVisibility() != visibility) tab.setVisibility(visibility);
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
        boolean dark = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int panel = dark ? 0xff202020 : 0xffeeeeee;
        int ink = dark ? 0xfff5f5f5 : 0xff171717;
        int surface = dark ? 0xff111111 : 0xfffafafa;
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPaddingRelative(dp(activity, 24), dp(activity, 24), dp(activity, 24), dp(activity, 20));
        content.setBackground(shape(activity, panel, 20));
        TextView heading = new TextView(activity);
        heading.setText("Reels are blocked");
        heading.setTextSize(22);
        heading.setTextColor(ink);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        heading.setAccessibilityHeading(true);
        content.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        // Allow the title and action to remain reachable at large text sizes.
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(activity).setView(scroll).create();
        Button back = new Button(activity);
        back.setText("Back");
        back.setAllCaps(false);
        back.setTextSize(14);
        back.setTextColor(surface);
        back.setMinHeight(dp(activity, 48));
        back.setMinWidth(dp(activity, 100));
        back.setPaddingRelative(dp(activity, 18), dp(activity, 8), dp(activity, 18), dp(activity, 8));
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f7f7f),
                shape(activity, ink, 12), null));
        back.setOnClickListener(view -> dialog.dismiss());
        LinearLayout.LayoutParams action = new LinearLayout.LayoutParams(-2, -2);
        action.gravity = Gravity.END;
        action.topMargin = dp(activity, 24);
        content.addView(back, action);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(shape(activity, panel, 20));
            window.setDimAmount(0.55f);
            window.setLayout(Math.min(dp(activity, 360),
                    activity.getResources().getDisplayMetrics().widthPixels - dp(activity, 48)), -2);
        }
        currentDialog = new WeakReference<>(dialog);
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private static GradientDrawable shape(Activity activity, int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(activity, radius));
        return background;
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
