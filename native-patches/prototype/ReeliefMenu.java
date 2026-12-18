// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** Local controls reached through the native profile menu button. */
public final class ReeliefMenu extends Activity {
    private static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::renderPause;
    private MenuUi ui;
    private TextView pauseTitle;
    private ScrollView settingsScroll;
    private static final String SCROLL_Y = "reelief_settings_scroll_y";
    private Button pauseButton;
    private Boolean wasPaused;

    public static void bindProfileMenu(View menu) {
        if (menu == null) return;
        menu.setOnLongClickListener(view -> {
            Context context = view.getContext();
            while (context instanceof ContextWrapper && !(context instanceof Activity)) {
                Context base = ((ContextWrapper) context).getBaseContext();
                if (base == null || base == context) return false;
                context = base;
            }
            if (!(context instanceof Activity)) return false;
            context.startActivity(new Intent(context, ReeliefMenu.class));
            return true;
        });
        if (Build.VERSION.SDK_INT >= 29 && menu.getAccessibilityDelegate() == null) {
            menu.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.removeAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_LONG_CLICK);
                    info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
                            AccessibilityNodeInfo.ACTION_LONG_CLICK, "Open Reelief settings"));
                }
            });
        }
    }

    @Override protected void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar
                : android.R.style.Theme_Material_Light_NoActionBar);
        ui = new MenuUi(this);
        getWindow().setStatusBarColor(ui.surface);
        getWindow().setNavigationBarColor(ui.surface);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 :
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setTitle("Reelief settings");

        LinearLayout root = ui.column();
        root.setBackgroundColor(ui.surface);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets system = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(system.left, system.top, system.right, system.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPaddingRelative(ui.dp(12), 0, ui.dp(16), 0);
        View back = backButton();
        bar.addView(back, new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
        TextView title = ui.text("Reelief settings", 20, ui.ink, true);
        title.setAccessibilityHeading(true);
        bar.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1));
        bar.setMinimumHeight(ui.dp(56));
        root.addView(bar, new LinearLayout.LayoutParams(MATCH, WRAP));

        ScrollView scroll = new ScrollView(this);
        settingsScroll = scroll;
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        FrameLayout frame = new FrameLayout(this);
        LinearLayout content = ui.column();
        content.setPaddingRelative(ui.dp(24), ui.dp(16), ui.dp(24), ui.dp(28));
        FrameLayout.LayoutParams contentParams =
                new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        frame.addView(content, contentParams);
        frame.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int limit = width > ui.dp(560) ? ui.dp(560) : MATCH;
            if (contentParams.width != limit) {
                contentParams.width = limit;
                content.setLayoutParams(contentParams);
            }
        });
        scroll.addView(frame, new ScrollView.LayoutParams(MATCH, WRAP));
        root.addView(scroll, new LinearLayout.LayoutParams(MATCH, 0, 1));
        setContentView(root);

        addPauseControl(content);
        section(content, "Home & navigation");
        addOption(content, ReeliefPreferences.HIDE_TAB, "Hide Reels tab",
                "Hide the Reels tab. Changes apply immediately.");
        addOption(content, ReeliefPreferences.FLOATING_NAV, "Force floating bar",
                "Prefer the native floating navigation bar regardless of Instagram’s experiment. Turn off to use Instagram’s default. Changes apply immediately.");
        addOption(content, ReeliefPreferences.FOLLOWING_ONLY, "Following Home",
                "Show only followed accounts on Home. Changes apply immediately.");
        addOption(content, ReeliefPreferences.HIDE_SEEN, "Hide seen posts",
                "Hide posts you’ve already viewed in Following.");
        section(content, "Ads");
        addOption(content, ReeliefPreferences.HIDE_ADS, "Hide Home ads",
                "Hide sponsored posts on Home.");
        addOption(content, ReeliefPreferences.HIDE_REELS_ADS, "Hide Reels ads",
                "Skip sponsored reels, including while reel blocking is paused.");
        addOption(content, ReeliefPreferences.HIDE_STORY_ADS, "Hide Stories ads",
                "Skip ads between Stories.");
        section(content, "App updates");
        ui.add(content, ui.text("Installed version · " + UpdateConfig.VERSION, 16, ui.ink, false), 12);
        addOption(content, Updates.AUTO, "Check automatically",
                "Check GitHub for Reelief updates when the app opens, at most once a day.");
        Button check = ui.button("Check for updates", ui.ink, ui.surface);
        TextView status = ui.text("", 16, ui.muted, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        check.setOnClickListener(view -> Updates.check(this, check, status));
        ui.add(content, check, 12);
        ui.add(content, status, 8);
        int scrollY = getIntent().getIntExtra(SCROLL_Y, 0);
        if (scrollY > 0) scroll.post(() -> scroll.scrollTo(0, scrollY));
    }

    @Override protected void onStart() {
        super.onStart();
        renderPause();
    }

    @Override protected void onStop() {
        handler.removeCallbacks(tick);
        super.onStop();
    }

    private void addPauseControl(LinearLayout content) {
        LinearLayout card = ui.column();
        card.setPaddingRelative(ui.dp(18), ui.dp(16), ui.dp(18), ui.dp(16));
        card.setBackground(ui.shape(ui.panel, 16));
        ui.add(content, card, 0);
        pauseTitle = ui.text("", 20, ui.ink, true);
        pauseTitle.setAccessibilityHeading(true);
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(pauseTitle, new LinearLayout.LayoutParams(0, WRAP, 1));
        heading.addView(infoButton("Reel blocking",
                "Browse reels for five minutes. When time is up, you can finish the current reel, but cannot swipe to another. The Reels tab is hidden after you leave, if enabled."),
                new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
        ui.add(card, heading, 0);
        pauseButton = ui.button("", ui.ink, ui.surface);
        pauseButton.setFontFeatureSettings("tnum");
        pauseButton.setMinHeight(ui.dp(56));
        pauseButton.setOnClickListener(view -> {
            boolean wasHidden = ReeliefPreferences.hideTab();
            if (ReeliefPreferences.limitReels()) ReelPause.pause();
            else ReelPause.resume();
            if (wasHidden != ReeliefPreferences.hideTab()) rebuildNavigation();
            renderPause();
        });
        ui.add(card, pauseButton, 12);
    }

    private void renderPause() {
        handler.removeCallbacks(tick);
        long remaining = ReelPause.remainingMillis();
        boolean paused = remaining > 0;
        long seconds = (remaining + 999) / 1000;
        if (wasPaused == null || wasPaused != paused) {
            pauseTitle.setText("Reel blocking");
            if (!paused) pauseButton.setText("Pause for 5 minutes");
            if (wasPaused != null) {
                pauseTitle.announceForAccessibility(paused
                        ? "Reel blocking paused for five minutes" : "Reel blocking on");
            }
            wasPaused = paused;
        }
        if (paused) {
            pauseButton.setText(String.format(Locale.getDefault(), "Resume blocking · %d:%02d", seconds / 60, seconds % 60));
            handler.postDelayed(tick, ((remaining - 1) % 1000) + 1);
        }
    }

    private void addOption(LinearLayout parent, String key, String title, String description) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPaddingRelative(ui.dp(16), ui.dp(8), ui.dp(12), ui.dp(8));
        card.setBackground(ui.shape(ui.panel, 14));

        TextView label = ui.text(title, 16, ui.ink, true);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        label.setMinimumHeight(ui.dp(48));
        label.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(label, new LinearLayout.LayoutParams(0, WRAP, 1));
        card.addView(infoButton(title, description), new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));

        Switch toggle = new Switch(this);
        toggle.setContentDescription(title);
        toggle.setMinHeight(ui.dp(48));
        toggle.setMinWidth(ui.dp(48));
        toggle.setGravity(Gravity.CENTER);
        toggle.setPaddingRelative(ui.dp(8), 0, 0, 0);
        toggle.setThumbTintList(stateColors(ui.ink, ui.muted));
        toggle.setTrackTintList(stateColors(ui.ink, ui.muted));
        toggle.setChecked(ReeliefPreferences.enabled(key));
        toggle.setOnCheckedChangeListener((view, checked) -> {
            ReeliefPreferences.setEnabled(key, checked);
            if (ReeliefPreferences.HIDE_TAB.equals(key)
                    || ReeliefPreferences.FOLLOWING_ONLY.equals(key)
                    || ReeliefPreferences.FLOATING_NAV.equals(key)) {
                ReeliefPreferences.activateLayout();
                rebuildNavigation();
            }
        });
        label.setOnClickListener(view -> toggle.performClick());
        label.setFocusable(false);
        card.addView(toggle, new LinearLayout.LayoutParams(WRAP, WRAP));
        ui.add(parent, card, 8);
    }

    private void rebuildNavigation() {
        Intent settings = new Intent(this, ReeliefMenu.class)
                .putExtra(SCROLL_Y, settingsScroll.getScrollY());
        // Build a fresh navigation task with settings still on top.
        startActivities(new Intent[] { ReelPause.freshNavigation(this), settings });
        overridePendingTransition(0, 0);
    }

    private View infoButton(String title, String description) {
        View info = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override public CharSequence getAccessibilityClassName() { return Button.class.getName(); }

            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                float x = getWidth() / 2f;
                float y = getHeight() / 2f;
                paint.setColor(ui.muted);
                paint.setStrokeWidth(ui.dp(1));
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(x, y, ui.dp(8), paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(x, y - ui.dp(4), ui.dp(1), paint);
                paint.setStrokeWidth(ui.dp(2));
                canvas.drawLine(x, y - ui.dp(1), x, y + ui.dp(4), paint);
            }
        };
        info.setContentDescription("About " + title);
        info.setFocusable(true);
        info.setBackground(new RippleDrawable(ColorStateList.valueOf(ui.ripple), null, ui.shape(Color.WHITE, 24)));
        info.setOnClickListener(view -> showInfo(title, description));
        return info;
    }

    private void showInfo(String title, String description) {
        LinearLayout content = ui.column();
        content.setPaddingRelative(ui.dp(24), ui.dp(24), ui.dp(24), ui.dp(20));
        content.setBackground(ui.shape(ui.panel, 20));
        TextView heading = ui.text(title, 20, ui.ink, true);
        heading.setAccessibilityHeading(true);
        ui.add(content, heading, 0);

        ScrollView scroll = new ScrollView(this);
        TextView explanation = ui.text(description, 16, ui.muted, false);
        explanation.setLineSpacing(ui.dp(4), 1);
        explanation.setTextIsSelectable(true);
        scroll.addView(explanation, new ScrollView.LayoutParams(MATCH, WRAP));
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(MATCH, WRAP);
        messageParams.topMargin = ui.dp(16);
        content.addView(scroll, messageParams);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(content).create();
        Button done = ui.button("Got it", ui.ink, ui.surface);
        done.setMinWidth(ui.dp(100));
        done.setOnClickListener(view -> dialog.dismiss());
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(WRAP, WRAP);
        actionParams.gravity = Gravity.END;
        actionParams.topMargin = ui.dp(24);
        content.addView(done, actionParams);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(ui.shape(ui.panel, 20));
            window.setDimAmount(0.55f);
            int width = Math.min(ui.dp(360), getResources().getDisplayMetrics().widthPixels - ui.dp(48));
            window.setLayout(width, WRAP);
        }
    }

    private void section(LinearLayout parent, String label) {
        TextView heading = ui.text(label, 14, ui.muted, true);
        heading.setAccessibilityHeading(true);
        ui.add(parent, heading, 24);
    }

    private View backButton() {
        View back = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override public CharSequence getAccessibilityClassName() { return Button.class.getName(); }

            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                canvas.save();
                canvas.translate(getWidth() / 2f, getHeight() / 2f);
                if (getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f);
                paint.setColor(ui.ink);
                paint.setStrokeWidth(ui.dp(2));
                paint.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(-ui.dp(7), 0, ui.dp(7), 0, paint);
                canvas.drawLine(-ui.dp(7), 0, 0, -ui.dp(7), paint);
                canvas.drawLine(-ui.dp(7), 0, 0, ui.dp(7), paint);
                canvas.restore();
            }
        };
        back.setContentDescription("Back");
        back.setFocusable(true);
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(ui.ripple), null, ui.shape(Color.WHITE, 24)));
        back.setOnClickListener(view -> finish());
        return back;
    }

    private static ColorStateList stateColors(int checked, int unchecked) {
        return new ColorStateList(new int[][]{ {android.R.attr.state_checked}, {} }, new int[]{checked, unchecked});
    }


}
