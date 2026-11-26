# Changelog

## v3.0.0-beta.2 — 2026-11-26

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
