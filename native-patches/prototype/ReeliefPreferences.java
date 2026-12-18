// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

public final class ReeliefPreferences extends ContentProvider {
    static final String HIDE_TAB = "hide_reels_tab";
    static final String FOLLOWING_ONLY = "following_only";
    static final String FLOATING_NAV = "force_floating_nav";
    static final String HIDE_ADS = "hide_home_ads";
    static final String HIDE_REELS_ADS = "hide_reels_ads";
    static final String HIDE_STORY_ADS = "hide_story_ads";
    static final String HIDE_SEEN = "hide_seen_posts";

    private static volatile SharedPreferences preferences;
    private static volatile boolean activeHideTab = true;
    private static volatile boolean activeFollowingOnly = true;
    private static volatile boolean activeFloatingNav = true;

    @Override
    public boolean onCreate() {
        preferences = getContext().getSharedPreferences("reelief", 0);
        activateLayout();
        SeenPosts.initialize(getContext());
        return true;
    }

    static boolean enabled(String key) {
        SharedPreferences store = preferences;
        return store == null || store.getBoolean(key, true);
    }

    static void setEnabled(String key, boolean enabled) {
        SharedPreferences store = preferences;
        if (store != null) store.edit().putBoolean(key, enabled).apply();
    }

    static void activateLayout() {
        activeHideTab = enabled(HIDE_TAB);
        activeFollowingOnly = enabled(FOLLOWING_ONLY);
        activeFloatingNav = enabled(FLOATING_NAV);
    }

    public static boolean hideTab() { return activeHideTab && limitReels(); }
    public static boolean followingOnly() { return activeFollowingOnly; }
    // Only override the native experiment result, not its device/layout guards.
    public static boolean floatingNavigation(boolean nativeEnabled) {
        return activeFloatingNav || nativeEnabled;
    }
    public static boolean limitReels() { return ReelPause.remainingMillis() == 0; }
    public static boolean hideAds() { return enabled(HIDE_ADS); }
    public static boolean hideReelsAds() { return enabled(HIDE_REELS_ADS); }
    public static boolean hideStoryAds() { return enabled(HIDE_STORY_ADS); }
    public static boolean hideSeen() { return enabled(HIDE_SEEN); }

    @Override public String getType(Uri uri) { return null; }
    @Override public Cursor query(Uri uri, String[] fields, String selection, String[] args, String sort) {
        throw new UnsupportedOperationException();
    }
    @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri, String selection, String[] args) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) {
        throw new UnsupportedOperationException();
    }
}
