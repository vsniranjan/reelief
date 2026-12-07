// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.os.Looper;
import android.os.SystemClock;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Runs on ART with synthetic Instagram types; uses no account or installed-app data. */
public final class SeenPostsDeviceTest {
    private static Object make(String name, Object... fields) throws Exception {
        Object value = Class.forName(name).getDeclaredConstructor().newInstance();
        for (int i = 0; i < fields.length; i += 2) {
            value.getClass().getField((String) fields[i]).set(value, fields[i + 1]);
        }
        return value;
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void caughtUp(Object result) throws Exception {
        List<?> page = (List<?>) result;
        check(page.size() == 1, "all-seen delivery needs one terminal row, not an empty shimmer delivery");
        Object item = page.get(0);
        check("reelief_caught_up".equals(item.getClass().getField("A1C").get(item)), "stable caught-up identity");
        Object content = item.getClass().getField("A0v").get(item);
        Object model = content.getClass().getField("A01").get(content);
        check("You're all caught up".equals(model.getClass().getField("A0G").get(model)), "clear empty-state heading");
        check("New posts from people you follow will appear here.".equals(model.getClass().getField("A0F").get(model)), "concise empty-state copy");
    }

    public static void main(String[] args) throws Exception {
        Looper.prepareMainLooper();
        MemoryPreferences prefs = new MemoryPreferences();
        SeenPosts.initialize(new ContextWrapper(null) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) { return prefs; }
        });
        Object session = make("com.instagram.common.session.UserSession", "userId", "synthetic-a");
        Object module = make("X.TestModule", "name", "feed_timeline_following");
        Object loader = make("X.00u4", "A03", session, "A05", module);
        Object logger = make("X.06pO", "A00", session);
        Object media = make("com.instagram.feed.media.Media", "A0C", "123_456");
        Object post = make("X.02AP", "A0y", media);
        Object unknownUnit = new Object();
        List<Object> original = new ArrayList<>(Arrays.asList(post, unknownUnit));
        Class<?> bridge = Class.forName("dev.niranjan.reelblocker.prototype.SeenPosts457");
        Method filter = bridge.getMethod("filter", loader.getClass(), List.class);
        Method viewed = bridge.getMethod("viewed", logger.getClass(), media.getClass(),
                Class.forName("X.0Kel"), String.class);
        check(filter.invoke(null, loader, original) == original, "unseen list identity should be preserved");
        check(filter.invoke(null, loader, original) == original, "prefetch cannot hide posts");
        viewed.invoke(null, logger, media, module, "impression");
        check(filter.invoke(null, loader, original) == original, "partial visibility cannot hide posts");
        viewed.invoke(null, logger, media, module, "viewed_impression");
        List<?> hidden = (List<?>) filter.invoke(null, loader, original);
        check(hidden.size() == 1 && hidden.get(0) == unknownUnit, "seen post removed; non-post unit preserved");
        check(original.size() == 2 && original.get(0) == post, "visible/source list must never mutate");
        caughtUp(filter.invoke(null, loader, Arrays.asList(post)));
        Method suppressFooter = bridge.getMethod("suppressFooter", Object.class);
        List<?> terminal = (List<?>) filter.invoke(null, loader, Arrays.asList(post));
        Object adapter = make("X.06fC", "items", terminal);
        Object controller = make("X.06bG", "A0d", module);
        Object footer = make("X.06eT", "A00", make("X.TestLazy", "value", adapter),
                "A02", make("X.TestLazy", "value", controller));
        check((Boolean) suppressFooter.invoke(null, footer), "caught-up Following footer is hidden");
        java.lang.reflect.Field settings = ReeliefPreferences.class.getDeclaredField("preferences");
        settings.setAccessible(true);
        settings.set(null, new MemoryPreferences());
        ReeliefPreferences.setEnabled(ReeliefPreferences.HIDE_SEEN, false);
        check(!ReeliefPreferences.hideSeen(), "the synthetic settings store disables history");
        check(filter.invoke(null, loader, original) == original, "disabled history preserves the native feed");
        check(!(Boolean) suppressFooter.invoke(null, footer), "disabled history preserves the native footer");
        ReeliefPreferences.setEnabled(ReeliefPreferences.HIDE_SEEN, true);
        check(((List<?>) filter.invoke(null, loader, original)).size() == 1, "re-enabling retains view history");
        module.getClass().getField("name").set(module, "explore");
        check(!(Boolean) suppressFooter.invoke(null, footer), "other feed footers remain native");
        module.getClass().getField("name").set(module, "feed_timeline_following");
        for (List<?> visible : Arrays.asList(new ArrayList<>(), Arrays.asList(post),
                Arrays.asList(terminal.get(0), post), Arrays.asList(unknownUnit))) {
            adapter.getClass().getField("items").set(adapter, visible);
            check(!(Boolean) suppressFooter.invoke(null, footer), "nonterminal/loading feed remains native");
        }
        check(!(Boolean) suppressFooter.invoke(null, new Object()), "other loader implementations unaffected");
        check(!(Boolean) suppressFooter.invoke(null, make("X.06eT")), "uninitialized footer fails open");
        List<Object> emptyInput = new ArrayList<>();
        check(filter.invoke(null, loader, emptyInput) == emptyInput, "genuinely empty native responses remain untouched");
        Object other = make("com.instagram.common.session.UserSession", "userId", "synthetic-b");
        loader.getClass().getField("A03").set(loader, other);
        check(filter.invoke(null, loader, original) == original, "account switch must not share history");
        loader.getClass().getField("A03").set(loader, session);
        module.getClass().getField("name").set(module, "explore");
        check(filter.invoke(null, loader, original) == original, "non-Following surfaces must be preserved");
        module.getClass().getField("name").set(module, "feed_timeline_following");
        Object carouselMedia = make("com.instagram.feed.media.Media", "A0C", "555_456");
        Object carouselPost = make("X.02AP", "A0y", carouselMedia);
        List<Object> carouselPage = Arrays.asList(carouselPost);
        check(filter.invoke(null, loader, carouselPage) == carouselPage, "new carousel remains visible");
        Object carouselLogger = make("X.014f", "A00", session, "A01", module);
        Method carouselViewed = bridge.getMethod("viewedCarousel", Class.forName("X.08Lb"), Object.class);
        carouselViewed.invoke(null, carouselLogger, carouselMedia);
        caughtUp(filter.invoke(null, loader, carouselPage));
        Object child = make("com.instagram.feed.media.Media", "A0C", "789_456", "parent", "123");
        viewed.invoke(null, logger, child, module, "viewed_impression");
        Method persist = SeenPosts.class.getDeclaredMethod("persist");
        persist.setAccessible(true);
        persist.invoke(null);
        SeenPosts.initialize(new ContextWrapper(null) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) { return prefs; }
        });
        check(((List<?>) filter.invoke(null, loader, original)).size() == 1, "history must survive reinitialization");
        long cutoff = System.currentTimeMillis() / 1000;
        check(SeenPosts.markAllSeen(cutoff), "explicit mark-all action should persist active account cutoff");
        Object oldMedia = make("com.instagram.feed.media.Media", "A0C", "600", "published", Long.valueOf(cutoff));
        Object newMedia = make("com.instagram.feed.media.Media", "A0C", "601", "published", Long.valueOf(cutoff + 1));
        Object oldPost = make("X.02AP", "A0y", oldMedia);
        Object newPost = make("X.02AP", "A0y", newMedia);
        List<Object> datedPage = Arrays.asList(oldPost, newPost);
        List<?> afterCutoff = (List<?>) filter.invoke(null, loader, datedPage);
        check(afterCutoff.size() == 1 && afterCutoff.get(0) == newPost, "bulk cutoff hides unloaded old posts and keeps new ones");
        loader.getClass().getField("A03").set(loader, other);
        check(filter.invoke(null, loader, datedPage) == datedPage, "bulk cutoff must not affect another account");
        loader.getClass().getField("A03").set(loader, null);
        check(filter.invoke(null, loader, original) == original, "missing native session must fail open");
        check(filter.invoke(null, loader, (Object) null) == null, "null list must remain null");
        System.out.println("Seen-post ART bridge checks passed: visibility, account isolation, non-post units, "
                + "empty pages, immutable input, scope, carousel parent, persistence and fail-open behavior");
        checkReelPause();
    }

    private static void checkReelPause() throws Exception {
        check(ReeliefPreferences.limitReels(), "a fresh process starts with blocking on");
        ReeliefPreferences.setEnabled(ReeliefPreferences.HIDE_TAB, true);
        ReeliefPreferences.activateLayout();
        NavigationActivity navigation = new NavigationActivity();
        ReelPause.trackNavigation(navigation);
        check(ReeliefPreferences.hideTab(), "the saved hidden-tab setting is active before pausing");
        ReelPause.pause();
        check(!ReeliefPreferences.hideTab() && navigation.rebuilds == 1,
                "pausing reveals the tab and rebuilds existing navigation");
        check(ReeliefPreferences.enabled(ReeliefPreferences.HIDE_TAB), "pausing preserves the saved preference");
        long remaining = ReelPause.remainingMillis();
        check(remaining > 299_000 && remaining <= 300_000 && !ReeliefPreferences.limitReels(),
                "the pause opens a five-minute window");
        java.lang.reflect.Field deadline = ReelPause.class.getDeclaredField("deadline");
        deadline.setAccessible(true);
        long firstDeadline = deadline.getLong(null);
        ReelPause.pause();
        check(deadline.getLong(null) == firstDeadline, "an active pause cannot be extended");
        deadline.setLong(null, SystemClock.elapsedRealtime() - 1);
        check(ReeliefPreferences.limitReels(), "an expired pause closes even before its UI callback");
        check(ReeliefPreferences.hideTab(), "the tab hiding policy returns at the deadline");
        navigation.focused = false;
        ReelPause.checkExpiry();
        check(navigation.rebuilds == 1, "expiry does not launch over another foreground window");
        navigation.focused = true;
        ReelPause.checkExpiry();
        check(navigation.rebuilds == 2, "returning to navigation after expiry removes the tab");
        ReelPause.pause();
        ReelPause.resume();
        check(ReeliefPreferences.limitReels(), "resume closes the pause immediately");
        check(ReeliefPreferences.hideTab() && navigation.rebuilds == 4,
                "early resume restores the hidden tab immediately");
        ReeliefPreferences.setEnabled(ReeliefPreferences.HIDE_TAB, false);
        ReeliefPreferences.activateLayout();
        ReelPause.trackNavigation(navigation);
        ReelPause.pause();
        ReelPause.resume();
        check(!ReeliefPreferences.hideTab() && navigation.rebuilds == 4,
                "an already-visible tab remains visible without rebuilding");
        System.out.println("Reel pause ART checks passed: five-minute deadline, early resume, expiry and tab restoration");
    }

    private static final class NavigationActivity extends Activity {
        int rebuilds;
        boolean focused = true;
        @Override public boolean hasWindowFocus() { return focused; }
        @Override public String getPackageName() { return "com.instagram.android.reelsblocker"; }
        @Override public void startActivity(android.content.Intent intent) {
            int flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK;
            check((intent.getFlags() & flags) == flags, "navigation must rebuild without restoring the old task");
            rebuilds++;
        }
    }

    private static final class MemoryPreferences implements SharedPreferences, SharedPreferences.Editor {
        final Map<String, Object> values = new HashMap<>();
        public Map<String, ?> getAll() { return new HashMap<>(values); }
        public String getString(String key, String fallback) { return (String) values.getOrDefault(key, fallback); }
        public Set<String> getStringSet(String key, Set<String> fallback) { return fallback; }
        public int getInt(String key, int fallback) { return fallback; }
        public long getLong(String key, long fallback) { return (Long) values.getOrDefault(key, fallback); }
        public float getFloat(String key, float fallback) { return fallback; }
        public boolean getBoolean(String key, boolean fallback) { return (Boolean) values.getOrDefault(key, fallback); }
        public boolean contains(String key) { return values.containsKey(key); }
        public Editor edit() { return this; }
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}
        public Editor putString(String key, String value) { values.put(key, value); return this; }
        public Editor putStringSet(String key, Set<String> value) { return this; }
        public Editor putInt(String key, int value) { return this; }
        public Editor putLong(String key, long value) { values.put(key, value); return this; }
        public Editor putFloat(String key, float value) { return this; }
        public Editor putBoolean(String key, boolean value) { values.put(key, value); return this; }
        public Editor remove(String key) { values.remove(key); return this; }
        public Editor clear() { values.clear(); return this; }
        public boolean commit() { return true; }
        public void apply() {}
    }
}
