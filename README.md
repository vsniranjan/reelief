<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/branding/reelief-wordmark-light.svg">
  <img src="assets/branding/reelief-wordmark.svg" alt="Reelief" width="320">
</picture>

# Instagram with room to stop scrolling.

Keep up with your people. Watch the reel a friend sent. Leave the endless feed behind.

[![Download for Android](https://img.shields.io/badge/Download_for_Android-APK-171717?style=for-the-badge&logo=android&logoColor=white)](https://github.com/vsniranjan/reelief/releases/download/v3.3.1/Reelief-v3.3.1-arm64-v8a.apk)

[What’s new](https://github.com/vsniranjan/reelief/releases/tag/v3.3.1) &nbsp; · &nbsp; [Report an issue](https://github.com/vsniranjan/reelief/issues)

[![Reelief release](https://img.shields.io/github/v/release/vsniranjan/reelief?style=flat-square&color=171717&label=Reelief&logo=github&logoColor=white)](https://github.com/vsniranjan/reelief/releases/latest)
[![Android 9+](https://img.shields.io/badge/Android-9%2B-171717?style=flat-square&logo=android&logoColor=white)](#compatibility)
[![Patch source license](https://img.shields.io/badge/Patch_source-GPL--3.0-171717?style=flat-square&logo=gnu&logoColor=white)](LICENSE)

</div>

---

Reelief is a modified Instagram client for Android built around a simple idea: checking Instagram should have an end. It uses Instagram’s own interface, adds controls for your feed, and installs as a separate app alongside stock Instagram.

<p align="center">
  <img src="assets/screenshots/following-home-annotated.png" alt="Reelief Following Home showing the caught-up state, with callouts for followed accounts and the hidden Reels tab" width="360">
</p>

## Less scrolling. More control.

| Feature | What you get |
| :--- | :--- |
| **One reel at a time** | Open a reel shared in a DM without swiping into an endless feed. |
| **A quieter bottom bar** | Hide the Reels tab and prefer the native floating navigation bar, with an option to restore Instagram’s default. |
| **Following Home** | Make Home about the accounts you follow. |
| **A feed that catches up** | Skip previously viewed posts in Following. Reach “You’re all caught up” when there’s nothing left to show. |
| **Fewer ads** | Filter sponsored Home posts, sponsored reels, and paid cards between Stories. |
| **A five-minute pause** | Browse reels for five minutes, then blocking turns back on automatically. Finish the reel you're watching without swiping to another; the Reels tab is hidden after you leave if the hide-tab setting is enabled. Resume blocking early whenever you want. |

Stories, DMs, search, and profiles use Instagram’s native interface. The feed, navigation, and ad filters have their own switches in Reelief settings.

## A few settings. Easy to find when you need them.

Open **Profile**, then **press and hold the ☰ menu**.

Change your filters, tap an info button for a quick explanation, or take a five-minute break from reel blocking. A regular tap on ☰ opens Instagram’s usual menu.

<p align="center">
  <img src="assets/screenshots/settings.png" alt="Reelief settings with individual cards, monochrome switches, and a five-minute pause button" width="280">
  &nbsp;&nbsp;
  <img src="assets/screenshots/setting-info.png" alt="A styled info popup with a short explanation of reel blocking" width="280">
</p>

<p align="center"><sub>Real captures from the Android test phone.</sub></p>

## Get Reelief

**[Download Reelief v3.3.1 · Android APK](https://github.com/vsniranjan/reelief/releases/download/v3.3.1/Reelief-v3.3.1-arm64-v8a.apk)**

1. Download the APK to your Android phone.
2. Open it and allow installation from your browser or file manager if Android asks.
3. Launch **Reelief** and sign in with your Instagram account.

Reelief installs alongside stock Instagram and requires no accessibility service. If you already use Reelief, install the new APK as an update to keep your session and local history. Uninstalling or clearing app data can remove them.

[Release notes](https://github.com/vsniranjan/reelief/releases/tag/v3.3.1) · [APK checksum](https://github.com/vsniranjan/reelief/releases/download/v3.3.1/SHA256SUMS) · [Changelog](CHANGELOG.md)

## Compatibility

| | Supported build |
| :--- | :--- |
| **Android** | Android 9+ declared; tested on Android 17 on a Nothing phone |
| **Architecture** | arm64-v8a |
| **Instagram base** | 457.0.0.55.73 |
| **Reelief release** | v3.3.1 |

Reelief is a personal project targeting this exact Instagram build. The APK includes that base, so you can install the release directly.

DM playback, swipe resistance, Stories ad filtering, and settings interactions have been checked on the test phone. Following-feed pagination, live Home ad delivery, and a Reel already open when a pause expires still need more runtime testing. The validation record documents the coverage and remaining checks. [Read the validation record →](native-patches/VALIDATION.md)

## A note on your data

Reelief still connects to Instagram and uses its services and permissions. Viewed-post history is stored locally, separately for each account, using hashed identifiers with a limit of 5,000 posts and 30 days. The release includes no developer account or preloaded history.

Reelief checks GitHub for updates when you open the app, at most once every 24 hours. GitHub receives a public release request and your IP address. The checker sends no account information, post history, device identifiers, or analytics. Your settings and the times of your last check and reminder stay on your device. Turn off **Check automatically** under **Reelief settings → App updates** to check only on demand. Downloads open in your browser and Android asks before installing.

## Build & contribute

The native patch source lives in `native-patches/`. Contributions should target the pinned Instagram version and include validation for the behavior they change.

[Build instructions](native-patches/README.md) · [Technical notes](docs/technical.md) · [Contributing](CONTRIBUTING.md)

<details>
<summary><strong>Development requirements & checks</strong></summary>

Linux, Python 3.12+, JDK 21, Android SDK platform/build tools, and the pinned Morphe/Kotlin toolchain are required.

```sh
python3 -m unittest discover -s native-patches/tests -v
bash -n native-patches/prototype/build.sh
git diff --check
```

The bytecode discovery test uses the pinned JADX jar and reports a skip when it is absent. The build guide covers tool setup, APK capture, auditing, patching, and signing.

</details>

<details>
<summary><strong>Earlier versions</strong></summary>

Releases through v2.1 belong to the discontinued standalone accessibility app. Their source remains in Git history. Download v3.3.1 above for the current native client.

</details>

---

Reelief is an independent project, unaffiliated with Meta or Instagram. The native patch source is licensed under [GPL-3.0-only](LICENSE), with [upstream attribution](native-patches/NOTICE.md). Release APKs include third-party Instagram components, which retain their own licensing.
