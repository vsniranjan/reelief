// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

public class UpdatePolicyTest {
    public static void main(String[] args) {
        assert UpdatePolicy.newer("v1.10.0", "v1.9.0");
        assert !UpdatePolicy.newer("v1.9.0", "v1.10.0");
        assert UpdatePolicy.newer("2.0.0+build.2", "1.99.99");
        assert UpdatePolicy.newer("v1.0.10", "1.0.9");
        for (String tag : new String[]{"v1.0.0", "1.0.0+other", "v2.0.0-beta.1", "3.0", "2.01.0", "../2.0.0"})
            assert !UpdatePolicy.newer(tag, "1.0.0");
        long day = UpdatePolicy.DAY, now = day * 5;
        assert UpdatePolicy.due(false, true, now, now - day, 0);
        assert !UpdatePolicy.due(false, true, now, now - day + 1, 0);
        assert !UpdatePolicy.due(false, true, now, 0, now - day + 1);
        assert UpdatePolicy.due(false, true, now, 0, now - day);
        assert !UpdatePolicy.due(false, false, now, 0, 0);
        assert UpdatePolicy.due(true, false, now, now, now);
        String root = "https://github.com/example/app/releases";
        String name = "Reelief-v4.0.0-arm64-v8a.apk";
        String url = root + "/download/v4.0.0/" + name;
        assert UpdatePolicy.rank(name, url, root, "v4.0.0") == 2;
        for (String bad : new String[]{url + "?next=x", url.replace("example", "other"),
                url.replace("github.com", "github.com.evil"), url.replace("https:", "http:"), ""})
            assert UpdatePolicy.rank(name, bad, root, "v4.0.0") == 0;
    }
}
