// SPDX-License-Identifier: GPL-3.0-only
package dev.niranjan.reelblocker.prototype;

import android.app.Activity;
import android.os.Handler;
import android.view.View;

public final class ReelPauseTest {
    public static void main(String[] args) {
        String test = args[0];
        boolean hideDisabled = test.equals("hide-disabled");
        ReeliefPreferences.hideEnabled = !hideDisabled;
        ReelPause.pause();
        Activity host = new Activity();
        ReelPause.trackNavigation(host);
        View pager = new View();
        pager.root = host.window.decor;
        int[] locks = {0};
        if (!test.equals("home")) ReelPause.trackPager(pager, () -> locks[0]++);
        switch (test) {
            case "offscreen": pager.x = 100; break;
            case "detached": pager.attached = false; break;
            case "hidden": pager.shown = false; break;
            case "background": host.focus(false); break;
        }
        Handler.advance(299999);
        assert ReelPause.remainingMillis() == 1;
        assert locks[0] == 0 && host.restarts == 0;
        if (test.equals("early-resume")) ReelPause.resume();
        else Handler.advance(1);
        assert ReelPause.remainingMillis() == 0;
        assert locks[0] == (test.equals("home") ? 0 : 1);
        assert ReeliefPreferences.hideTab() == !hideDisabled;
        switch (test) {
            case "home": case "offscreen": case "detached": case "hidden":
                assert host.restarts == 1;
                break;
            case "hide-disabled":
                assert host.restarts == 0 && Handler.pending() == 0;
                break;
            case "background":
                assert host.restarts == 0 && Handler.pending() == 0;
                host.focus(true);
                assert host.restarts == 0;
                pager.shown = false;
                Handler.advance(500);
                assert host.restarts == 1;
                break;
            case "repause":
                assert host.restarts == 0;
                ReelPause.pause();
                pager.shown = false;
                Handler.advance(500);
                assert host.restarts == 0 && ReelPause.remainingMillis() > 0;
                break;
            case "new-viewer":
                assert host.restarts == 0;
                pager.shown = false;
                View newPager = new View();
                newPager.root = host.window.decor;
                ReelPause.trackPager(newPager, () -> locks[0]++);
                Handler.advance(500);
                assert host.restarts == 0 && locks[0] == 2;
                newPager.attached = false;
                Handler.advance(500);
                assert host.restarts == 1;
                break;
            default:
                assert host.restarts == 0;
                Handler.advance(5000);
                assert host.restarts == 0 && locks[0] == 1;
                pager.shown = false;
                Handler.advance(500);
                assert host.restarts == 1;
        }
        if (!test.equals("repause")) {
            int restarts = host.restarts;
            Handler.advance(5000);
            assert host.restarts == restarts && Handler.pending() == 0;
        }
    }
}
