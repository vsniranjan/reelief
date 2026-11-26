// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.text.SpannableStringBuilder;
import android.text.Spanned;

public final class BrandingText {
    private BrandingText() {}

    public static String format(android.content.res.Resources resources, int id, Object[] arguments) {
        String template = resources.getString(id);
        java.util.Locale locale = resources.getConfiguration().getLocales().get(0);
        return String.format(locale, template, arguments);
    }

    public static CharSequence text(CharSequence value) {
        if (value == null) return null;
        String original = value.toString();
        String branded = BrandingLabels.label(original);
        if (original.equals(branded)) return value;
        if (!(value instanceof Spanned)) return branded;
        // Replace from the end so links, emphasis, and annotation offsets retain
        // Android's normal span-adjustment semantics.
        SpannableStringBuilder result = new SpannableStringBuilder(value);
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\bInstagram\\b", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(original);
        java.util.ArrayList<Integer> starts = new java.util.ArrayList<>();
        while (matcher.find()) {
            // The pure formatter decides whether a URL/policy token is protected.
            String before = original.substring(0, matcher.start());
            String after = original.substring(matcher.end());
            String candidate = before + "Reelief" + after;
            if (BrandingLabels.label(candidate).equals(branded)) starts.add(matcher.start());
        }
        for (int i = starts.size() - 1; i >= 0; i--) {
            int start = starts.get(i);
            result.replace(start, start + 9, "Reelief");
        }
        return result;
    }
}
