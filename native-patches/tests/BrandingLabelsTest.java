// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

class BrandingLabelsTest {
    private static void equal(String expected, String value) {
        String actual = BrandingLabels.label(value);
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError("Incorrect resource branding");
    }
    public static void main(String[] args) {
        equal("Reelief", "Instagram");
        equal("Allow Reelief to use your camera", "Allow Instagram to use your camera");
        equal("Reelief account: %1$s", "Instagram account: %1$s");
        equal("Reelief / Reelief", "INSTAGRAM / instagram");
        equal("Open Reelief: https://Instagram.com/help", "Open Instagram: https://Instagram.com/help");
        equal("com.Instagram.android", "com.Instagram.android");
        equal("Instagram.com", "Instagram.com");
        equal("support@Instagram.com", "support@Instagram.com");
        equal("Instagram Terms of Use", "Instagram Terms of Use");
        equal("Instagram's Privacy Policy", "Instagram's Privacy Policy");
        equal(null, null);
        equal("", "");
        equal("Reelief", "Reelief");
        String formatted = String.format(BrandingLabels.label("Instagram account: %1$s"), "InstagramFan");
        if (!"Reelief account: InstagramFan".equals(formatted)) throw new AssertionError("User format argument changed");
        System.out.println("Branding template checks passed");
    }
}
