// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/** Bounded, account-scoped history. Stores digests and timestamps, never post content. */
public final class SeenPostHistory {
    static final int MAX_ENTRIES = 5000;
    static final long RETENTION_MS = 30L * 24 * 60 * 60 * 1000;
    private final LinkedHashMap<String, Long> entries = new LinkedHashMap<>();
    private final LinkedHashSet<String> delivered = new LinkedHashSet<>();

    static boolean isFollowing(String module) {
        return "feed_timeline_following".equals(module);
    }

    static boolean isViewed(String module, String event) {
        return isFollowing(module) && "viewed_impression".equals(event);
    }

    synchronized boolean keep(String account, String media, long now) {
        String key = key(account, media);
        if (key == null) return true;
        if (contains(key, now)) return false;
        delivered.add(key);
        while (delivered.size() > MAX_ENTRIES) delivered.remove(delivered.iterator().next());
        return true;
    }

    synchronized boolean viewed(String account, String media, String module, String event, long now) {
        if (!isViewed(module, event)) return false;
        String key = key(account, media);
        return key != null && delivered.contains(key) && mark(key, now);
    }

    static String accountKey(String account) {
        return key(account, "@account");
    }

    static boolean publishedBefore(Long publishedSeconds, long cutoffSeconds) {
        return cutoffSeconds > 0 && publishedSeconds != null
                && publishedSeconds > 0 && publishedSeconds <= cutoffSeconds;
    }

    static String key(String account, String media) {
        if (account == null || account.isEmpty() || media == null || media.isEmpty()) return null;
        // Instagram can supply a parent ID with or without its author suffix.
        int suffix = media.indexOf('_');
        if (suffix > 0) media = media.substring(0, suffix);
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest((account + "\u0000" + media).getBytes(StandardCharsets.UTF_8));
            char[] hex = new char[bytes.length * 2];
            String alphabet = "0123456789abcdef";
            for (int i = 0; i < bytes.length; i++) {
                hex[i * 2] = alphabet.charAt((bytes[i] & 255) >>> 4);
                hex[i * 2 + 1] = alphabet.charAt(bytes[i] & 15);
            }
            return new String(hex);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    synchronized boolean contains(String key, long now) {
        Long seen = entries.get(key);
        return seen != null && seen <= now && now - seen < RETENTION_MS;
    }

    synchronized boolean mark(String key, long now) {
        if (key == null || contains(key, now)) return false;
        entries.remove(key);
        entries.put(key, now);
        prune(now);
        return true;
    }

    private void prune(long now) {
        Iterator<Map.Entry<String, Long>> iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            long seen = iterator.next().getValue();
            if (seen > now || now - seen >= RETENTION_MS) iterator.remove();
        }
        while (entries.size() > MAX_ENTRIES) entries.remove(entries.keySet().iterator().next());
    }

    synchronized String snapshot(long now) {
        prune(now);
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, Long> entry : entries.entrySet()) {
            text.append(entry.getKey()).append(':').append(entry.getValue()).append('\n');
        }
        return text.toString();
    }

    synchronized void restore(String text, long now) {
        entries.clear();
        delivered.clear();
        if (text == null || text.length() > 500_000) return;
        for (String line : text.split("\n")) {
            int colon = line.indexOf(':');
            if (colon != 64 || !line.substring(0, colon).matches("[0-9a-f]{64}")) continue;
            try {
                long seen = Long.parseLong(line.substring(colon + 1));
                if (seen >= 0 && seen <= now && now - seen < RETENTION_MS) {
                    entries.put(line.substring(0, colon), seen);
                }
            } catch (NumberFormatException ignored) {
                // A malformed entry must not prevent Instagram from loading.
            }
        }
        prune(now);
    }
}
