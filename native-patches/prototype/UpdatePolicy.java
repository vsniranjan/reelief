// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class UpdatePolicy {
    static final long DAY = 86_400_000L;
    private static final String NUMBER = "(0|[1-9][0-9]*)";
    private static final Pattern STABLE = Pattern.compile("v?" + NUMBER + "\\." + NUMBER
            + "\\." + NUMBER + "(?:\\+[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*)?");

    static boolean newer(String candidate, String current) {
        Matcher a = STABLE.matcher(candidate), b = STABLE.matcher(current);
        if (!a.matches() || !b.matches()) return false;
        for (int i = 1; i <= 3; i++) {
            String x = a.group(i), y = b.group(i);
            int order = Integer.compare(x.length(), y.length());
            if (order == 0) order = x.compareTo(y);
            if (order != 0) return order > 0;
        }
        return false;
    }

    static boolean due(boolean manual, boolean enabled, long now, long checked, long dismissed) {
        return manual || (enabled && now - checked >= DAY && now - dismissed >= DAY);
    }

    // The audited client is arm64-only. Prefer the exact release artifact over a universal build.
    static int rank(String name, String url, String root, String tag) {
        if (!url.equals(root + "/download/" + tag + "/" + name)) return 0;
        String base = "Reelief-v" + tag.replaceFirst("^v", "");
        if (name.equals(base + "-arm64-v8a.apk")) return 2;
        if (name.equals(base + "-universal.apk") || name.equals(base + ".apk")) return 1;
        return 0;
    }
}
