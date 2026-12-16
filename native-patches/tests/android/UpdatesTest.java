// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import java.io.IOException;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 33, qualifiers = "w320dp-h480dp-night")
public class UpdatesTest {
    private static final String TAG = "v99.0.0";
    private static final String PAGE = Updates.ROOT + "/tag/" + TAG;

    private org.robolectric.android.controller.ActivityController<Activity> controller;

    private Activity start() {
        controller = Robolectric.buildActivity(Activity.class).setup();
        return controller.get();
    }

    @org.junit.After public void tearDown() {
        if (controller != null) controller.pause().stop().destroy();
        shadowOf(Looper.getMainLooper()).idle();
    }

    private JSONObject release() throws Exception {
        return new JSONObject().put("tag_name", TAG).put("draft", false).put("prerelease", false)
                .put("html_url", PAGE).put("body", "## Changes\n**Faster** startup");
    }

    @Test public void filtersAndFallback() throws Exception {
        assertNull(Updates.parse(release().put("draft", true)));
        assertNull(Updates.parse(release().put("prerelease", true)));
        assertEquals(PAGE, Updates.parse(release()).download);
        JSONObject bad = new JSONObject().put("name", "Reelief-v99.0.0-arm64-v8a.apk")
                .put("browser_download_url", "https://github.com/other/app/x.apk");
        assertEquals(PAGE, Updates.parse(release().put("assets", new JSONArray().put(bad))).download);
        assertThrows(org.json.JSONException.class, () -> Updates.parse(release().put("html_url", PAGE + "/..")));
    }

    private View find(View view, String label) {
        if (view instanceof TextView && label.contentEquals(((TextView) view).getText())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = find(group.getChildAt(i), label);
                if (child != null) return child;
            }
        }
        return null;
    }

    @Test public void sheetActions() throws Exception {
        Activity host = start();
        String name = "Reelief-v99.0.0-arm64-v8a.apk";
        String url = Updates.ROOT + "/download/" + TAG + "/" + name;
        JSONObject apk = new JSONObject().put("name", name).put("browser_download_url", url);
        Updates.show(host, Updates.parse(release().put("assets", new JSONArray().put(apk))));
        Dialog dialog = ShadowDialog.getLatestDialog();
        View root = dialog.getWindow().getDecorView();
        assertNotNull(find(root, "Update available"));
        assertNotNull(find(root, "Changes\nFaster startup"));
        find(root, "Download update").performClick();
        assertEquals(url, shadowOf(host).getNextStartedActivity().getDataString());
        find(root, "View release notes").performClick();
        assertEquals(PAGE, shadowOf(host).getNextStartedActivity().getDataString());
        find(root, "Remind me later").performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertFalse(dialog.isShowing());
        assertTrue(host.getSharedPreferences("reelief", 0).getLong("updates_dismissed", 0) > 0);
    }

    @Test public void automaticOfflineIsSilentAndThrottled() throws Exception {
        Activity host = start();
        java.util.concurrent.atomic.AtomicInteger attempts = new java.util.concurrent.atomic.AtomicInteger();
        Updates.Source offline = () -> {
            attempts.incrementAndGet();
            throw new IOException();
        };
        Updates.check(host, null, null, offline);
        Updates.check(host, null, null, offline);
        // A manual check on the same serial worker ensures both previous tasks have finished.
        Button button = new Button(host);
        Updates.check(host, button, new TextView(host), () -> null);
        await(button);
        assertEquals(1, attempts.get());
        assertNull(ShadowDialog.getLatestDialog());
    }

    @Test @Config(qualifiers = "w320dp-h480dp-notnight")
    public void lightSheetFallsBackToReleasePage() throws Exception {
        Activity host = start();
        Updates.show(host, Updates.parse(release()));
        Dialog dialog = ShadowDialog.getLatestDialog();
        find(dialog.getWindow().getDecorView(), "Download update").performClick();
        assertEquals(PAGE, shadowOf(host).getNextStartedActivity().getDataString());
        dialog.dismiss();
    }

    @Test public void manualBypassesDisabledAndRecoversFromOffline() throws Exception {
        Activity host = start();
        SharedPreferences prefs = host.getSharedPreferences("reelief", 0);
        prefs.edit().putBoolean(Updates.AUTO, false).apply();
        Updates.check(host, null, null, () -> { throw new AssertionError(); });
        assertFalse(prefs.contains("updates_checked"));
        Button button = new Button(host);
        TextView status = new TextView(host);
        Updates.check(host, button, status, () -> { throw new IOException(); });
        assertFalse(button.isEnabled());
        await(button);
        assertTrue(status.getText().toString().contains("Couldn’t"));
        Updates.check(host, button, status, () -> null);
        await(button);
        assertEquals("Reelief is up to date.", status.getText().toString());
        assertTrue(prefs.contains("updates_checked"));
    }

    private void await(Button button) throws Exception {
        for (int i = 0; !button.isEnabled() && i < 200; i++) {
            Thread.sleep(10);
            shadowOf(Looper.getMainLooper()).idle();
        }
        assertTrue(button.isEnabled());
    }
}
