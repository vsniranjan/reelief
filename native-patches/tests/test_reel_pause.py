# SPDX-License-Identifier: GPL-3.0-only
"""Exercise the actual pause controller with a deterministic clock and synthetic views."""
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = 'dev/niranjan/reelblocker/prototype'
STUBS = {
    'android/os/SystemClock.java': '''package android.os;
        public class SystemClock {
            public static long now = 1000;
            public static long elapsedRealtime() { return now; }
        }''',
    'android/os/Looper.java': '''package android.os;
        public class Looper { public static Looper getMainLooper() { return new Looper(); } }''',
    'android/os/Handler.java': '''package android.os;
        import java.util.*;
        public class Handler {
            private static final Map<Runnable, Long> queue = new LinkedHashMap<>();
            public Handler(Looper looper) {}
            public void removeCallbacks(Runnable r) { queue.remove(r); }
            public boolean post(Runnable r) { return postDelayed(r, 0); }
            public boolean postDelayed(Runnable r, long delay) {
                queue.put(r, SystemClock.now + delay); return true;
            }
            public static int pending() { return queue.size(); }
            public static void advance(long millis) {
                long end = SystemClock.now + millis;
                while (true) {
                    Runnable next = null; long due = Long.MAX_VALUE;
                    for (Map.Entry<Runnable, Long> entry : queue.entrySet()) {
                        if (entry.getValue() < due) { next = entry.getKey(); due = entry.getValue(); }
                    }
                    if (next == null || due > end) break;
                    SystemClock.now = due; queue.remove(next); next.run();
                }
                SystemClock.now = end;
            }
        }''',
    'android/content/ComponentName.java': '''package android.content;
        public class ComponentName { public ComponentName(String p, String c) {} }''',
    'android/content/Intent.java': '''package android.content;
        public class Intent {
            public static Intent makeRestartActivityTask(ComponentName name) { return new Intent(); }
        }''',
    'android/graphics/Rect.java': '''package android.graphics;
        public class Rect {
            public int left, top, right, bottom;
            public static boolean intersects(Rect a, Rect b) {
                return a.left < b.right && b.left < a.right && a.top < b.bottom && b.top < a.bottom;
            }
        }''',
    'android/view/ViewTreeObserver.java': '''package android.view;
        import java.util.*;
        public class ViewTreeObserver {
            public interface OnWindowFocusChangeListener { void onWindowFocusChanged(boolean focus); }
            private final List<OnWindowFocusChangeListener> listeners = new ArrayList<>();
            public void addOnWindowFocusChangeListener(OnWindowFocusChangeListener l) { listeners.add(l); }
            public void removeOnWindowFocusChangeListener(OnWindowFocusChangeListener l) { listeners.remove(l); }
            public void focus(boolean focus) {
                for (OnWindowFocusChangeListener l : listeners) l.onWindowFocusChanged(focus);
            }
        }''',
    'android/view/View.java': '''package android.view;
        import android.graphics.Rect;
        public class View {
            public static final int VISIBLE = 0;
            public boolean shown = true, attached = true, clipped = false;
            public int x = 0, windowVisibility = VISIBLE;
            public View root = this;
            private final ViewTreeObserver observer = new ViewTreeObserver();
            public boolean isAttachedToWindow() { return attached; }
            public boolean isShown() { return shown; }
            public int getWindowVisibility() { return windowVisibility; }
            public View getRootView() { return root; }
            public boolean getGlobalVisibleRect(Rect r) {
                r.left = x; r.top = 0; r.right = x + 100; r.bottom = 100; return !clipped;
            }
            public ViewTreeObserver getViewTreeObserver() { return observer; }
        }''',
    'android/view/Window.java': '''package android.view;
        public class Window {
            public final View decor = new View();
            public View getDecorView() { return decor; }
        }''',
    'android/app/Activity.java': '''package android.app;
        import android.content.Intent;
        import android.view.Window;
        public class Activity {
            public final Window window = new Window();
            public boolean focused = true, destroyed = false;
            public int restarts = 0;
            public Window getWindow() { return window; }
            public boolean isFinishing() { return false; }
            public boolean isDestroyed() { return destroyed; }
            public boolean hasWindowFocus() { return focused; }
            public String getPackageName() { return "test"; }
            public void startActivity(Intent intent) { restarts++; }
            public void focus(boolean value) {
                focused = value; window.decor.getViewTreeObserver().focus(value);
            }
        }''',
    PACKAGE + '/ReeliefPreferences.java': '''package dev.niranjan.reelblocker.prototype;
        public class ReeliefPreferences {
            public static boolean hideEnabled = true;
            public static boolean hideTab() { return hideEnabled && ReelPause.remainingMillis() == 0; }
        }''',
    PACKAGE + '/Updates.java': '''package dev.niranjan.reelblocker.prototype;
        public class Updates { public static void watch(android.app.Activity activity) {} }''',
}


class ReelPauseTests(unittest.TestCase):
    def test_pause_navigation(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp = Path(tmp)
            files = []
            for name, source in STUBS.items():
                file = tmp / name
                file.parent.mkdir(parents=True, exist_ok=True)
                file.write_text(source)
                files.append(file)
            subprocess.run(['javac', '--release', '8', '-d', tmp, *files,
                            ROOT / 'prototype/ReelPause.java', ROOT / 'tests/ReelPauseTest.java'], check=True)
            for case in ('visible', 'home', 'offscreen', 'detached', 'hidden', 'background',
                         'hide-disabled', 'early-resume', 'repause', 'new-viewer'):
                with self.subTest(case=case):
                    subprocess.run(['java', '-ea', '-cp', tmp,
                                    'dev.niranjan.reelblocker.prototype.ReelPauseTest', case], check=True)
