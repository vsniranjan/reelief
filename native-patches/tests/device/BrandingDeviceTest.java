// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StyleSpan;

/** Same-signature opt-in test. Reads branding resources only; never account content. */
public final class BrandingDeviceTest extends Instrumentation {
    @Override public void onCreate(Bundle args) { super.onCreate(args); start(); }
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            Context context = getTargetContext();
            check("Reelief".contentEquals(context.getApplicationInfo().loadLabel(context.getPackageManager())),
                    "Application label must be Reelief");
            Intent launch = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
            Drawable icon = context.getPackageManager().getActivityIcon(launch);
            check(icon instanceof AdaptiveIconDrawable, "Launcher icon must be adaptive");
            AdaptiveIconDrawable adaptive = (AdaptiveIconDrawable) icon;
            Drawable mono = adaptive.getMonochrome();
            check(mono != null, "Nothing OS themed icons need a dedicated monochrome layer");
            Bitmap bitmap = Bitmap.createBitmap(108, 108, Bitmap.Config.ARGB_8888);
            mono.setBounds(0, 0, 108, 108);
            mono.draw(new Canvas(bitmap));
            int ink = 0;
            double radius = 0;
            for (int y = 0; y < 108; y++) for (int x = 0; x < 108; x++) {
                if ((bitmap.getPixel(x, y) >>> 24) < 32) continue;
                ink++;
                radius = Math.max(radius, Math.hypot(x + 0.5 - 54, y + 0.5 - 54));
            }
            check(ink > 250 && ink < 4000, "Monochrome layer must contain an R, not a solid background");
            check(radius <= 34.5, "R must fit the adaptive-icon safe circle");
            bitmap.recycle();
            for (int mode : new int[] {android.content.res.Configuration.UI_MODE_NIGHT_NO,
                    android.content.res.Configuration.UI_MODE_NIGHT_YES}) {
                android.content.res.Configuration configuration = new android.content.res.Configuration(context.getResources().getConfiguration());
                configuration.uiMode = (configuration.uiMode & ~android.content.res.Configuration.UI_MODE_NIGHT_MASK) | mode;
                Context themed = context.createConfigurationContext(configuration);
                // Existing resource identity is verified by the pinned 457 audit.
                Drawable wordmark = themed.getResources().getDrawable(0x7f0814c1, themed.getTheme());
                Bitmap sample = Bitmap.createBitmap(274, 87, Bitmap.Config.ARGB_8888);
                wordmark.setBounds(0, 0, 274, 87);
                wordmark.draw(new Canvas(sample));
                int expected = mode == android.content.res.Configuration.UI_MODE_NIGHT_YES ? 255 : 0;
                int visible = 0;
                for (int y = 0; y < 87; y++) for (int x = 0; x < 274; x++) {
                    int pixel = sample.getPixel(x, y);
                    if ((pixel >>> 24) < 128) continue;
                    visible++;
                    check((pixel & 255) == expected && ((pixel >>> 8) & 255) == expected
                            && ((pixel >>> 16) & 255) == expected, "Wordmark must select black/white ink for its theme");
                }
                check(visible > 1000, "Wordmark must not render blank");
                sample.recycle();
            }
            result.putBoolean("light_dark_wordmarks_passed", true);
            Class<?> labels = Class.forName("dev.niranjan.reelblocker.prototype.BrandingLabels", true, context.getClassLoader());
            String label = (String) labels.getMethod("label", String.class).invoke(null, "Instagram: https://Instagram.com");
            check("Reelief: https://Instagram.com".equals(label), "URL must remain unchanged");
            Class<?> text = Class.forName("dev.niranjan.reelblocker.prototype.BrandingText", true, context.getClassLoader());
            SpannableString styled = new SpannableString("Instagram at Instagram.com");
            StyleSpan bold = new StyleSpan(android.graphics.Typeface.BOLD);
            styled.setSpan(bold, 0, 9, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            CharSequence branded = (CharSequence) text.getMethod("text", CharSequence.class).invoke(null, styled);
            check("Reelief at Instagram.com".contentEquals(branded), "Brand text must preserve protected domain");
            check(branded instanceof Spanned && ((Spanned) branded).getSpanStart(bold) == 0
                    && ((Spanned) branded).getSpanEnd(bold) == 7, "Resource styling must survive replacement");
            result.putBoolean("branding_passed", true);
            result.putInt("monochrome_ink_pixels", ink);
            result.putDouble("monochrome_safe_radius", radius);
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("failure", failure.getClass().getSimpleName() + ": " + failure.getMessage());
            finish(Activity.RESULT_CANCELED, result);
        }
    }
}
