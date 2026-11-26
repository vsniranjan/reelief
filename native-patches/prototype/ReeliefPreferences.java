// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

public final class ReeliefPreferences extends ContentProvider {
    private static final String HIDE_TAB = "hide_reels_tab";
    private static final String FOLLOWING_ONLY = "following_only";
    private static final String HIDE_ADS = "hide_home_ads";

    private static volatile SharedPreferences preferences;
    private static volatile boolean activeHideTab = true;
    private static volatile boolean activeFollowingOnly = true;

    @Override
    public boolean onCreate() {
        preferences = getContext().getSharedPreferences("reelief", 0);
        activateLayout();
        SeenPosts.initialize(getContext());
        return true;
    }

    private static boolean enabled(String key) {
        SharedPreferences store = preferences;
        return store == null || store.getBoolean(key, true);
    }

    private static void activateLayout() {
        activeHideTab = enabled(HIDE_TAB);
        activeFollowingOnly = enabled(FOLLOWING_ONLY);
    }

    public static boolean hideTab() { return activeHideTab; }
    public static boolean followingOnly() { return activeFollowingOnly; }
    // Reel limiting is always enabled in the current app design.
    public static boolean limitReels() { return true; }
    public static boolean hideAds() { return enabled(HIDE_ADS); }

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
