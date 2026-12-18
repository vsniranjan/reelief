# SPDX-License-Identifier: GPL-3.0-only
"""Test the real layout preferences against an in-memory Android store."""
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = 'dev/niranjan/reelblocker/prototype'
STUBS = {
    'android/content/Context.java': '''package android.content;
        public class Context {
            private final SharedPreferences store = new SharedPreferences();
            public SharedPreferences getSharedPreferences(String name, int mode) { return store; }
        }''',
    'android/content/SharedPreferences.java': '''package android.content;
        import java.util.HashMap;
        public class SharedPreferences {
            private final HashMap<String, Boolean> values = new HashMap<>();
            public boolean getBoolean(String key, boolean fallback) {
                return values.getOrDefault(key, fallback);
            }
            public SharedPreferences edit() { return this; }
            public SharedPreferences putBoolean(String key, boolean value) {
                values.put(key, value); return this;
            }
            public void apply() {}
        }''',
    'android/content/ContentProvider.java': '''package android.content;
        import android.database.Cursor;
        import android.net.Uri;
        public abstract class ContentProvider {
            private final Context context = new Context();
            public Context getContext() { return context; }
            public abstract boolean onCreate();
            public abstract String getType(Uri uri);
            public abstract Cursor query(Uri uri, String[] f, String s, String[] a, String o);
            public abstract Uri insert(Uri uri, ContentValues values);
            public abstract int delete(Uri uri, String s, String[] a);
            public abstract int update(Uri uri, ContentValues values, String s, String[] a);
        }''',
    'android/content/ContentValues.java': 'package android.content; public class ContentValues {}',
    'android/database/Cursor.java': 'package android.database; public interface Cursor {}',
    'android/net/Uri.java': 'package android.net; public class Uri {}',
    PACKAGE + '/ReelPause.java': '''package dev.niranjan.reelblocker.prototype;
        public class ReelPause { public static long remainingMillis() { return 0; } }''',
    PACKAGE + '/SeenPosts.java': '''package dev.niranjan.reelblocker.prototype;
        public class SeenPosts { public static void initialize(android.content.Context context) {} }''',
    PACKAGE + '/FloatingNavigationTest.java': '''package dev.niranjan.reelblocker.prototype;
        public class FloatingNavigationTest {
            public static void main(String[] args) {
                assert ReeliefPreferences.floatingNavigation(false);
                ReeliefPreferences preferences = new ReeliefPreferences();
                assert preferences.onCreate();
                assert ReeliefPreferences.floatingNavigation(false);
                assert ReeliefPreferences.floatingNavigation(true);
                ReeliefPreferences.setEnabled(ReeliefPreferences.FLOATING_NAV, false);
                assert ReeliefPreferences.floatingNavigation(false); // until layout rebuild
                ReeliefPreferences.activateLayout();
                assert !ReeliefPreferences.floatingNavigation(false);
                assert ReeliefPreferences.floatingNavigation(true); // native default preserved
                assert preferences.onCreate(); // reload the saved preference
                assert !ReeliefPreferences.floatingNavigation(false);
                ReeliefPreferences.setEnabled(ReeliefPreferences.FLOATING_NAV, true);
                ReeliefPreferences.activateLayout();
                assert ReeliefPreferences.floatingNavigation(false);
                assert ReeliefPreferences.floatingNavigation(true);
                assert ReeliefPreferences.hideTab();
                assert ReeliefPreferences.followingOnly();
            }
        }''',
}


class FloatingNavigationTests(unittest.TestCase):
    def test_default_override_and_native_fallback(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp = Path(tmp)
            sources = []
            for name, source in STUBS.items():
                path = tmp / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text(source)
                sources.append(path)
            subprocess.run(['javac', '--release', '8', '-d', tmp, *sources,
                            ROOT / 'prototype/ReeliefPreferences.java'], check=True)
            subprocess.run(['java', '-ea', '-cp', tmp,
                            'dev.niranjan.reelblocker.prototype.FloatingNavigationTest'], check=True)
