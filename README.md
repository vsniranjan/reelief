<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/branding/reelief-wordmark-light.svg">
  <img src="assets/branding/reelief-wordmark.svg" alt="Reelief" width="260">
</picture>

# Reelief

Instagram with room to stop scrolling. Reelief is an Android native patch that keeps the Reels tab out of the way and lets you watch a reel shared in a DM without swiping into an endless feed.

Reelief runs beside stock Instagram as a separate app. It uses Instagram's own interface, with a Following Home feed and a simple “Reels are blocked” screen for restricted routes. There is no companion accessibility app or setup dashboard.

## Current app design

Reelief uses the supplied outline wordmark, a matching R icon, and black-and-white app branding. The launcher icon includes adaptive and monochrome layers for Nothing OS themed icons. [Brand assets](assets/branding/README.md) and [design notes](DESIGN.md) are included.

- **Single-reel viewing:** DM and direct Home-feed sources are allowed; next, previous, auto-advance, and viewer paging are intercepted. Unrecognized sources are blocked.
- **No Reels tab:** the tab is removed from the navigation list and hidden in the navbar.
- **Following Home:** Home uses Instagram's native single-page Following feed.
- **Hide seen posts:** qualified views are remembered locally and excluded from later Following-feed deliveries, including cached pages. Posts stay in place while you scroll. Individual-view history is separate per account and bounded to 5,000 posts / 30 days. An explicit per-account mark-all cutoff can also hide all posts published up to that moment, including unloaded posts. An all-hidden page shows “You're all caught up” without a lingering load-more spinner. Pull down to refresh when needed. Profiles and DMs are unaffected.
- **Home ad filtering:** sponsored metadata and three dedicated ad-unit formats are filtered from Home responses.
- **Simple blocking screen:** restricted routes show “Reels are blocked” with a Back action.

Reel limiting stays enabled. The current build has no settings sheet, pause timer, cooldown, counters, or disable flow. Existing saved Home/tab/ad preferences are retained for installed prototypes; new installations default to all three features enabled.

## Status and compatibility

This is a **device-tested development prototype**, targeting exactly **Instagram 457.0.0.55.73 / arm64-v8a**. It is not a general-purpose patch for arbitrary Instagram versions. The launcher name is **Reelief**; the package remains `com.instagram.android.reelsblocker` to preserve installed-app identity.

DM playback and swipe resistance have been observed on Android 17. Live ad delivery, populated Following-feed pagination, Home-feed reel playback, and complete navigation/lifecycle coverage still need verification. See the [validation record](native-patches/VALIDATION.md) for evidence and limitations. A shareable [v3.0.0-beta.2 prerelease](https://github.com/vsniranjan/reelief/releases/tag/v3.0.0-beta.2) is available; it is not yet a fully accepted stable release.

## Download and install

[Download Reelief v3.0.0-beta.2 for arm64 Android](https://github.com/vsniranjan/reelief/releases/download/v3.0.0-beta.2/Reelief-v3.0.0-beta.2-arm64-v8a.apk) · [Release notes and checksum](https://github.com/vsniranjan/reelief/releases/tag/v3.0.0-beta.2)

This beta declares Android 9+; testing so far covers Android 17 on a Nothing phone. Download the APK, open it on your phone, allow that browser/file manager to install apps if Android asks, and sign in with your own account. Reelief installs beside stock Instagram and requires no accessibility service. Existing Reelief users should install the APK as an update using the same signing key; uninstalling or clearing data can remove the saved session/history.

Releases through v2.1 belong to the discontinued accessibility app. Use the linked native-client beta for the current Reelief design. The APK contains no developer account, seen history, or pre-applied account cutoff.

## Development

Requirements: Linux, Python 3.12+, JDK 21, Android SDK platform/build tools, and the pinned Morphe/Kotlin toolchain.

```sh
python3 -m unittest discover -s native-patches/tests -v
bash -n native-patches/prototype/build.sh
```

The bytecode discovery test needs the pinned JADX jar; it reports a skip when the jar is absent. [Build instructions](native-patches/README.md) cover tool setup, capture, auditing, patching, and signing. [Technical notes](docs/technical.md) describe the source layout and enforcement paths. [Contributing](CONTRIBUTING.md) covers validation and repository hygiene.

## Source and licensing

The old standalone accessibility implementation, its Gradle project, and its screenshots have been removed. Previous versions remain in Git history. Old `app-release.apk` releases belong to that discontinued app.

Reelief's native patch source is [GPL-3.0-only](LICENSE), with [upstream attribution](native-patches/NOTICE.md). Git-tracked source excludes Instagram binaries, account data, and signing keys. Release APKs contain the modified Instagram client; the patch license does not relicense its third-party components. Reelief is not affiliated with Meta or Instagram. A patched client still uses Instagram's services and permissions; it does not inherit the removed accessibility app's offline/privacy claims.
