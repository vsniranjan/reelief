# Changelog

## v3.3.1 — 2026-12-18

- Finish the reel you are watching when the five-minute pause expires; further paging is blocked immediately, and the Reels tab is removed after you leave the viewer.
- Prefer Instagram’s native floating navigation bar by default, with a **Force floating bar** setting to restore Instagram’s own style selection when disabled.
- Add regression coverage for pause expiry and navigation-style preferences.

## v3.3.0 — 2026-12-16

- Check GitHub for stable Reelief releases at most once a day when the app opens.
- Show release notes and a direct APK download in a bottom sheet, with an option to defer the reminder for 24 hours.
- Add App updates to Reelief settings so you can see the installed version, disable automatic checks or check manually.

## v3.2.2 — 2026-12-07

- Rebuild native navigation immediately when the five-minute pause starts or ends.
- Return to a clean tab and swipe state when the timer expires, even if Reels is open.
- Block Reels reached through either direction of Home's swipe navigation while reel blocking is active.

## v3.2.1 — 2026-12-05

- Temporarily show the Reels tab during a five-minute blocking pause, restoring the saved visibility setting on expiry or early resume.
- Apply Reels tab and Following Home layout changes immediately when toggled, keeping settings open at the same scroll position and removing the separate apply action and mismatched switch state.

- Block reel hold previews outside the five-minute pause and match the blocked dialog to the app theme.

## v3.2.0 — 2026-11-29

- Add a separate “Hide Reels ads” switch, enabled by default. Sponsored reels are filtered independently of reel blocking, including during a five-minute pause.

## v3.1.1 — 2026-11-29

- Use Reelief's transparent R for status-bar notification icons, including direct messages.

## v3.1.0 — 2026-11-29

- Filter paid cards between Stories before they enter the viewer.
- Restore Reelief settings behind a long press on the profile menu, with monochrome switches, individual cards, and concise info popups.
- Pause reel blocking for five minutes, with automatic re-enabling and an early resume action. The countdown stays inside the button to prevent layout shifts.
- Add controls for the Reels tab, Following Home, seen-post filtering, Home ads, and Stories ads.
- Verify native profile navigation, preference changes, popup dismissal, dark/light themes, larger text, and timed pause behavior on the test phone.

Based on Instagram 457.0.0.55.73 for arm64. The underlying Android version metadata stays pinned; this tag identifies the Reelief patch revision. See `native-patches/VALIDATION.md` for runtime coverage and remaining checks.

## v3.0.0 — 2026-11-26

- Hide the lingering load-more spinner below the local caught-up marker on Following Home; native pull-to-refresh and request pagination remain available.
- Simplify the caught-up message to “New posts from people you follow will appear here.”
- Reduce the bottom startup wordmark to 50% of its previous size in light/dark themes and legacy/Android 12+ splash layouts.
- Add Android ART regression cases for footer scope, terminal markers, new posts, empty feeds, and fail-open behavior; verify the footer hook in generated APK DEX.

Based on Instagram 457.0.0.55.73 for arm64. The underlying Android version metadata stays pinned; this tag identifies the Reelief patch revision. Existing runtime acceptance gaps remain documented in `native-patches/VALIDATION.md`.

## v3.0.0-beta.1 — 2026-11-26

First native-client Reelief beta, replacing the discontinued accessibility app.

- Native Following Home, hidden Reels tab, Home ad-item filtering, and single-reel viewer limits.
- Local account-scoped seen-post history, explicit publication cutoff support, and a native caught-up state.
- Supplied Reelief lettering, matching monochrome R icon, adaptive/themed icon support, and splash/local-resource branding.
- Home wordmark reduced to 75% of its previous size.
- Preparation, bytecode, branding, and history tests; documented device verification and remaining acceptance checks.

Based on Instagram 457.0.0.55.73 for arm64. This is a prerelease with incomplete runtime coverage. See `native-patches/VALIDATION.md` and the GitHub release notes.

## Earlier releases

Versions v2.1 and earlier shipped the legacy MIT-licensed standalone accessibility app. Their source and release notes remain in Git history and GitHub Releases.
