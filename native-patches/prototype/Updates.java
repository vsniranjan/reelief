// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;

final class Updates {
    static final String AUTO = "automatic_updates";
    static final String ROOT = "https://github.com/" + UpdateConfig.REPO + "/releases";
    private static final String LAST = "updates_checked", LATER = "updates_dismissed";
    private static final ExecutorService worker = Executors.newSingleThreadExecutor();
    // Main thread only. A manual request supersedes an outstanding startup prompt.
    private static int request;
    private static Release pending;

    static final class Release {
        final String tag, notes, page, download;

        Release(String tag, String notes, String page, String download) {
            this.tag = tag;
            this.notes = notes;
            this.page = page;
            this.download = download;
        }
    }

    static Release parse(JSONObject json) throws JSONException {
        String tag = json.getString("tag_name");
        if (json.getBoolean("draft") || json.getBoolean("prerelease")
                || !UpdatePolicy.newer(tag, UpdateConfig.VERSION)) return null;
        String page = json.getString("html_url");
        if (!page.equals(ROOT + "/tag/" + tag)) throw new JSONException("Unexpected repository");
        String download = page;
        int best = 0;
        JSONArray assets = json.optJSONArray("assets");
        for (int i = 0; assets != null && i < assets.length(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            String url = asset.optString("browser_download_url");
            int rank = UpdatePolicy.rank(asset.optString("name"), url, ROOT, tag);
            if (rank > best) {
                best = rank;
                download = url;
            }
        }
        String notes = json.isNull("body") ? "" : json.optString("body").trim();
        notes = notes.replaceAll("(?m)^#{1,6} +", "").replace("**", "");
        if (notes.codePointCount(0, notes.length()) > 320)
            notes = notes.substring(0, notes.offsetByCodePoints(0, 320)).trim() + "…";
        return new Release(tag, notes, page, download);
    }

    static Release fetch() throws IOException, JSONException {
        URL url = new URL("https://api.github.com/repos/" + UpdateConfig.REPO + "/releases/latest");
        HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setUseCaches(false);
            connection.setRequestProperty("User-Agent", "Reelief");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            if (connection.getResponseCode() != 200) throw new IOException("Release unavailable");
            try (InputStreamReader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                StringBuilder body = new StringBuilder();
                char[] buffer = new char[4096];
                for (int n; (n = reader.read(buffer)) != -1;) {
                    body.append(buffer, 0, n);
                    if (body.length() > 1048576) throw new IOException("Oversized release");
                }
                return parse(new JSONObject(body.toString()));
            }
        } finally {
            connection.disconnect();
        }
    }

    static void watch(Activity host) {
        host.getWindow().getDecorView().getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (focused) check(host, null, null);
        });
        if (host.hasWindowFocus()) check(host, null, null);
    }

    private static SharedPreferences store(Activity host) {
        return host.getSharedPreferences("reelief", 0);
    }

    static void check(Activity host, Button button, TextView status) {
        check(host, button, status, Updates::fetch);
    }

    interface Source { Release get() throws IOException, JSONException; }

    static void check(Activity host, Button button, TextView status, Source source) {
        boolean manual = button != null;
        SharedPreferences prefs = store(host);
        long now = System.currentTimeMillis();
        boolean enabled = prefs.getBoolean(AUTO, true);
        if (manual || !enabled) pending = null;
        if (pending != null) {
            Release release = pending;
            pending = null;
            show(host, release);
            return;
        }
        if (!UpdatePolicy.due(manual, enabled, now, prefs.getLong(LAST, 0), prefs.getLong(LATER, 0))) return;
        int id = ++request;
        prefs.edit().putLong(LAST, now).apply();
        if (manual) {
            button.setEnabled(false);
            status.setText("Checking for updates…");
        }
        worker.execute(() -> {
            Release result;
            try {
                result = source.get();
            } catch (IOException | JSONException | RuntimeException unavailable) {
                if (manual) host.runOnUiThread(() -> {
                    button.setEnabled(true);
                    status.setText("Couldn’t check for updates. Try again later.");
                });
                return;
            }
            host.runOnUiThread(() -> {
                if (manual) {
                    button.setEnabled(true);
                    status.setText(result == null ? "Reelief is up to date." : "Update available · " + result.tag);
                }
                if (result == null || id != request || (!manual && !prefs.getBoolean(AUTO, true))) return;
                if (!host.isDestroyed() && !host.isFinishing() && host.hasWindowFocus()) show(host, result);
                else if (!manual) pending = result;
            });
        });
    }

    static void show(Activity host, Release release) {
        MenuUi ui = new MenuUi(host);
        Dialog dialog = new Dialog(host);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout content = ui.column();
        content.setPaddingRelative(ui.dp(24), ui.dp(24), ui.dp(24), ui.dp(20));
        content.setBackground(ui.shape(ui.panel, 20));
        TextView heading = ui.text("Update available", 22, ui.ink, true);
        heading.setAccessibilityHeading(true);
        ui.add(content, heading, 0);
        ui.add(content, ui.text("Installed · v" + UpdateConfig.VERSION + "\nLatest · " + release.tag,
                16, ui.muted, false), 12);
        if (!release.notes.isEmpty()) {
            TextView preview = ui.text(release.notes, 16, ui.ink, false);
            preview.setLineSpacing(ui.dp(4), 1);
            ui.add(content, preview, 16);
        }
        Button download = ui.button("Download update", ui.ink, ui.surface);
        download.setOnClickListener(v -> open(host, release.download));
        ui.add(content, download, 24);
        Button notes = ui.button("View release notes", ui.surface, ui.ink);
        notes.setOnClickListener(v -> open(host, release.page));
        ui.add(content, notes, 8);
        Button later = ui.button("Remind me later", ui.panel, ui.muted);
        later.setOnClickListener(v -> dialog.cancel());
        ui.add(content, later, 8);
        ScrollView scroll = new ScrollView(host);
        scroll.addView(content);
        dialog.setContentView(scroll);
        dialog.setCanceledOnTouchOutside(true);
        dialog.setOnCancelListener(d -> store(host).edit().putLong(LATER, System.currentTimeMillis()).apply());
        Window window = dialog.getWindow();
        window.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        window.setBackgroundDrawable(ui.shape(Color.TRANSPARENT, 0));
        window.setDimAmount(0.55f);
        window.setWindowAnimations(android.R.style.Animation_InputMethod);
        window.setLayout(Math.min(ui.dp(560), host.getResources().getDisplayMetrics().widthPixels), -2);
        dialog.show();
    }

    private static void open(Activity host, String url) {
        try {
            host.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(host, "Couldn’t open GitHub.", Toast.LENGTH_SHORT).show();
        }
    }
}
