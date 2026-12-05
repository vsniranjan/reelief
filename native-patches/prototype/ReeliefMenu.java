// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    private static final String LAUNCHER = "com.instagram.android.activity.MainTabActivity";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::renderPause;
    private int surface, panel, ink, muted, line, ripple, switchAccent, switchTrack;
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
        surface = dark ? 0xff111111 : 0xfffafafa;
        panel = dark ? 0xff202020 : 0xffeeeeee;
        ink = dark ? 0xfff5f5f5 : 0xff171717;
        muted = dark ? 0xffb8b8b8 : 0xff545454;
        line = dark ? 0xff393939 : 0xffd9d9d9;
        ripple = dark ? 0x26ffffff : 0x20000000;
        switchAccent = ink;
        switchTrack = ink;
        getWindow().setStatusBarColor(surface);
        getWindow().setNavigationBarColor(surface);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0 :
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        setTitle("Reelief settings");

        LinearLayout root = column();
        root.setBackgroundColor(surface);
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
        bar.setPaddingRelative(dp(12), 0, dp(16), 0);
        View back = backButton();
        bar.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        TextView title = text("Reelief settings", 20, ink, true);
        title.setAccessibilityHeading(true);
        bar.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1));
        bar.setMinimumHeight(dp(56));
        root.addView(bar, new LinearLayout.LayoutParams(MATCH, WRAP));

        ScrollView scroll = new ScrollView(this);
        settingsScroll = scroll;
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        FrameLayout frame = new FrameLayout(this);
        LinearLayout content = column();
        content.setPaddingRelative(dp(24), dp(16), dp(24), dp(28));
        FrameLayout.LayoutParams contentParams =
                new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        frame.addView(content, contentParams);
        frame.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int width = right - left;
            int limit = width > dp(560) ? dp(560) : MATCH;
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
        LinearLayout card = column();
        card.setPaddingRelative(dp(18), dp(16), dp(18), dp(16));
        card.setBackground(shape(panel, 16));
        add(content, card, 0);
        pauseTitle = text("", 20, ink, true);
        pauseTitle.setAccessibilityHeading(true);
        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(pauseTitle, new LinearLayout.LayoutParams(0, WRAP, 1));
        heading.addView(infoButton("Reel blocking",
                "Browse reels for five minutes. Blocking resumes automatically."),
                new LinearLayout.LayoutParams(dp(48), dp(48)));
        add(card, heading, 0);
        pauseButton = button("", ink, surface);
        pauseButton.setFontFeatureSettings("tnum");
        pauseButton.setMinHeight(dp(56));
        pauseButton.setOnClickListener(view -> {
            if (ReeliefPreferences.limitReels()) ReelPause.pause();
            else ReelPause.resume();
            renderPause();
        });
        add(card, pauseButton, 12);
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
        card.setPaddingRelative(dp(16), dp(8), dp(12), dp(8));
        card.setBackground(shape(panel, 14));

        TextView label = text(title, 16, ink, true);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        label.setMinimumHeight(dp(48));
        label.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(label, new LinearLayout.LayoutParams(0, WRAP, 1));
        card.addView(infoButton(title, description), new LinearLayout.LayoutParams(dp(48), dp(48)));

        Switch toggle = new Switch(this);
        toggle.setContentDescription(title);
        toggle.setMinHeight(dp(48));
        toggle.setMinWidth(dp(48));
        toggle.setGravity(Gravity.CENTER);
        toggle.setPaddingRelative(dp(8), 0, 0, 0);
        toggle.setThumbTintList(stateColors(switchAccent, muted));
        toggle.setTrackTintList(stateColors(switchTrack, muted));
        toggle.setChecked(ReeliefPreferences.enabled(key));
        toggle.setOnCheckedChangeListener((view, checked) -> {
            ReeliefPreferences.setEnabled(key, checked);
            if (ReeliefPreferences.HIDE_TAB.equals(key)
                    || ReeliefPreferences.FOLLOWING_ONLY.equals(key)) {
                ReeliefPreferences.activateLayout();
                Intent home = Intent.makeRestartActivityTask(new ComponentName(getPackageName(), LAUNCHER));
                Intent settings = new Intent(this, ReeliefMenu.class)
                        .putExtra(SCROLL_Y, settingsScroll.getScrollY());
                // Rebuild native navigation with settings as the visible top Activity.
                startActivities(new Intent[] { home, settings });
                overridePendingTransition(0, 0);
            }
        });
        label.setOnClickListener(view -> toggle.performClick());
        label.setFocusable(false);
        card.addView(toggle, new LinearLayout.LayoutParams(WRAP, WRAP));
        add(parent, card, 8);
    }

    private View infoButton(String title, String description) {
        View info = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override public CharSequence getAccessibilityClassName() { return Button.class.getName(); }

            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                float x = getWidth() / 2f;
                float y = getHeight() / 2f;
                paint.setColor(muted);
                paint.setStrokeWidth(dp(1));
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(x, y, dp(8), paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(x, y - dp(4), dp(1), paint);
                paint.setStrokeWidth(dp(2));
                canvas.drawLine(x, y - dp(1), x, y + dp(4), paint);
            }
        };
        info.setContentDescription("About " + title);
        info.setFocusable(true);
        info.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), null, shape(Color.WHITE, 24)));
        info.setOnClickListener(view -> showInfo(title, description));
        return info;
    }

    private void showInfo(String title, String description) {
        LinearLayout content = column();
        content.setPaddingRelative(dp(24), dp(24), dp(24), dp(20));
        content.setBackground(shape(panel, 20));
        TextView heading = text(title, 20, ink, true);
        heading.setAccessibilityHeading(true);
        add(content, heading, 0);

        ScrollView scroll = new ScrollView(this);
        TextView explanation = text(description, 16, muted, false);
        explanation.setLineSpacing(dp(4), 1);
        explanation.setTextIsSelectable(true);
        scroll.addView(explanation, new ScrollView.LayoutParams(MATCH, WRAP));
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(MATCH, WRAP);
        messageParams.topMargin = dp(16);
        content.addView(scroll, messageParams);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(content).create();
        Button done = button("Got it", ink, surface);
        done.setMinWidth(dp(100));
        done.setOnClickListener(view -> dialog.dismiss());
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(WRAP, WRAP);
        actionParams.gravity = Gravity.END;
        actionParams.topMargin = dp(24);
        content.addView(done, actionParams);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(shape(panel, 20));
            window.setDimAmount(0.55f);
            int width = Math.min(dp(360), getResources().getDisplayMetrics().widthPixels - dp(48));
            window.setLayout(width, WRAP);
        }
    }

    private void section(LinearLayout parent, String label) {
        TextView heading = text(label, 14, muted, true);
        heading.setAccessibilityHeading(true);
        add(parent, heading, 24);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private TextView text(String value, int size, int color, boolean emphasis) {
        TextView label = new TextView(this);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(color);
        if (emphasis) label.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return label;
    }

    private Button button(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextColor(foreground);
        button.setTextSize(14);
        button.setMinHeight(dp(48));
        button.setPaddingRelative(dp(14), dp(6), dp(14), dp(6));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f7f7f), shape(background, 12), null));
        return button;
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
                paint.setColor(ink);
                paint.setStrokeWidth(dp(2));
                paint.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(-dp(7), 0, dp(7), 0, paint);
                canvas.drawLine(-dp(7), 0, 0, -dp(7), paint);
                canvas.drawLine(-dp(7), 0, 0, dp(7), paint);
                canvas.restore();
            }
        };
        back.setContentDescription("Back");
        back.setFocusable(true);
        back.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), null, shape(Color.WHITE, 24)));
        back.setOnClickListener(view -> finish());
        return back;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(color);
        result.setCornerRadius(dp(radius));
        return result;
    }

    private static ColorStateList stateColors(int checked, int unchecked) {
        return new ColorStateList(new int[][]{ {android.R.attr.state_checked}, {} }, new int[]{checked, unchecked});
    }

    private void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH, WRAP);
        // Physical top margin works in both layout directions.
        params.topMargin = dp(top);
        parent.addView(child, params);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
