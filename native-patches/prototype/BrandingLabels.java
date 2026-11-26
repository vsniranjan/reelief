// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Only called on resource templates, before user-provided format arguments are inserted. */
public final class BrandingLabels {
    private static final Pattern BRAND = Pattern.compile("\\bInstagram\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern PROTECTED = Pattern.compile(
            "https?://\\S+|[\\w.+-]+@[\\w.-]+|\\b[\\w-]+(?:\\.[\\w-]+)+\\b"
            + "|Instagram(?:['’]s)? (?:Terms(?: of Use)?|Privacy Policy|Community Guidelines)",
            Pattern.CASE_INSENSITIVE);

    private BrandingLabels() {}

    public static String label(String value) {
        if (value == null || !BRAND.matcher(value).find()) return value;
        StringBuilder result = new StringBuilder();
        Matcher protectedText = PROTECTED.matcher(value);
        int start = 0;
        while (protectedText.find()) {
            result.append(BRAND.matcher(value.substring(start, protectedText.start())).replaceAll("Reelief"));
            result.append(protectedText.group());
            start = protectedText.end();
        }
        result.append(BRAND.matcher(value.substring(start)).replaceAll("Reelief"));
        return result.toString();
    }
}
