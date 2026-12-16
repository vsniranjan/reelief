# Build the Reelief native patch

Reelief targets **Instagram 457.0.0.55.73 / arm64-v8a**. This is a development prototype with partial device coverage, not a release pipeline. Read [VALIDATION.md](VALIDATION.md) before interpreting a successful build as runtime acceptance.

Run commands from the repository root. Local captures and output live under ignored `native-patches/.local/`; downloaded tools live under `.cache/`.

## Requirements and tools

- Linux, Python 3.12+, JDK 21, and Android platform tools.
- Android SDK platform `android.jar` and build tools 37.0.0.
- Gradle 9.5.0's `lib` directory for the bundled Kotlin compiler. This project does not run Gradle or require the removed Android app's Gradle wrapper.
- Morphe Desktop 2.2.0 CLI jar and APKEditor 1.4.9, with the digests below.

```sh
python3 native-patches/fetch_tools.py
```

This fetches JADX, Android platform tools, and Android build tools from pinned archives and verifies their checksums before extraction. It also checks existing cached executables against those archives. Use `--tool jadx`, `--tool platform_tools`, or `--tool build_tools` to restore one tool.

Obtain the Morphe Desktop CLI jar from its official release and place it at `native-patches/.cache/tools/morphe-desktop-2.2.0-all.jar`. Its SHA-256 must be:

```text
5ca0320ee05481df1ae3afd2f003bba3ff994d11d1f66ae48811ced71355e4fe
```

Obtain APKEditor using the release URL and SHA-256 in `upstream.lock.json`, placing it at `native-patches/.cache/tools/APKEditor-1.4.9.jar`. These two jars are not downloaded by `fetch_tools.py`. The Android platform jar and Gradle distribution must also be supplied separately; the Gradle checksum is recorded in the lock.

## Capture and inspect Instagram

Use Instagram installed through Google Play on an authorized test phone. The commands copy APKs only, not app data or sessions. With multiple devices, pass `--serial` to `capture-device`.

```sh
python3 native-patches/prepare.py capture-device \
  --adb native-patches/.cache/tools/android/platform-tools/adb \
  --destination native-patches/.local/phone-input-457

python3 native-patches/prepare.py inspect-apk native-patches/.local/phone-input-457/base.apk \
  --aapt2 native-patches/.cache/tools/android/android-37.0/aapt2 \
  --apksigner native-patches/.cache/tools/android/android-37.0/apksigner \
  --output native-patches/.local/base-inspection.json

python3 native-patches/prepare.py audit-hooks native-patches/.local/phone-input-457/base.apk \
  --aapt2 native-patches/.cache/tools/android/android-37.0/aapt2 \
  --apksigner native-patches/.cache/tools/android/android-37.0/apksigner \
  --jadx-jar native-patches/.cache/tools/jadx/lib/jadx-1.5.7-all.jar \
  --output native-patches/.local/hook-audit-457.json
```

Capture rejects updates that happen mid-copy and preserves previous destinations. Always use fresh destination paths. A different installed version is retained as an unverified candidate, not silently approved. Do not uninstall or downgrade stock Instagram to match the pin.

`audit-hooks` checks the pinned dependency, APK signature, actual resource IDs, and unique DEX candidates. Missing or ambiguous candidates exit 2. A successful static audit establishes candidate uniqueness only; it does not prove all playback routes are covered.

`verify-input` accepts the same inspection arguments as `inspect-apk`, but rejects APKs unless all reviewed input constraints match. The production APK allowlist is deliberately empty, so it currently exits 2. There is no auto-approval flag. Editing an inspection receipt cannot bypass the actual APK inspection.

## Assemble the split capture

The captured base is not a standalone patch input. Preserve the original splits and their signatures:

```sh
python3 native-patches/prepare.py assemble-capture native-patches/.local/phone-input-457 \
  --destination native-patches/.local/audited-assembly-457 \
  --aapt2 native-patches/.cache/tools/android/android-37.0/aapt2 \
  --apksigner native-patches/.cache/tools/android/android-37.0/apksigner \
  --apkeditor-jar native-patches/.cache/tools/APKEditor-1.4.9.jar
```

Assembly verifies signed originals, capture hashes, output metadata, preserved DEX, and resource IDs, and writes `assembly.json`. The result is an unsigned development input. The build script additionally pins the exact audited development assembly digest:

```text
962f7a3d7a3011b6dfdd6190a981f1864a6d50cf4d204cd104d06365f243d319
```

A different capture or assembly can produce a different digest. Investigate and review that input rather than removing the check. This development pin is separate from the production input allowlist.

## Patch and verify

Set paths for the locally installed SDK and Gradle distribution:

```sh
export REEL_ANDROID_JAR=/path/to/android-sdk/platforms/android-36/android.jar
export REEL_KOTLIN_LIBS=/path/to/gradle-9.5.0/lib
bash native-patches/prototype/build.sh \
  /path/to/audited-assembly.apk native-patches/.local/reelief-build
```

Build from a Git checkout with a GitHub `origin` (SSH or HTTPS). The build embeds only the owner and repository name from that remote. A fork checks its own releases. The installed Reelief version comes from [VERSION](VERSION) because Android package metadata identifies the Instagram base.

For each future release, set `VERSION` to the new stable `MAJOR.MINOR.PATCH` before building. Publish the matching `vMAJOR.MINOR.PATCH` tag as the public latest GitHub release with a short summary first in the notes. Attach the signed `Reelief-vMAJOR.MINOR.PATCH-arm64-v8a.apk`. The checker also accepts `-universal.apk` or an unsuffixed APK using that same base name. Other filenames, incompatible architectures and unexpected URLs fall back to the release page. Drafts, prereleases and versions at or below the installed version do not prompt.

The output directory must be fresh. The script compiles the extension, applies exactly the clone, reel-entry, Following Home, Home ad, Reels ad, Stories ad, hide-seen Following, and Reelief branding patches, checks package and label metadata, and runs `Verify457.java` against the output DEX. The result is `result-unsigned.apk`; it is not installable until aligned and signed.

Keep the existing package and use the same persistent signing key for updates. Align with `zipalign`, sign with `apksigner`, and verify the signature using Android build tools. Keep personal keys outside the repository. Installing is a separate device action:

```sh
adb install --no-incremental -r /path/to/reelief-signed.apk
```

On the Android 17 test phone, an incremental installation reported success but the package subsequently disappeared. Streamed installation avoided that failure. Check `firstInstallTime` using `adb shell dumpsys package com.instagram.android.reelsblocker` before and after an update; reinstalling may require signing in again.

## Tests

```sh
python3 -m unittest discover -s native-patches/tests -v
bash -n native-patches/prototype/build.sh
```

Tests cover preparation, signature/input gates, archive handling, synthetic bytecode candidate discrimination, and seen-post visibility policy, account isolation, persistence, expiry, corruption, and bounds. The synthetic DEX test skips explicitly when the pinned JADX jar is absent. Runtime route coverage still requires device testing.

## Optional Android runtime bridge test

This test uses synthetic media and account IDs and an in-memory preferences adapter. It does not read Instagram data or install a test app. Build with the same platform jar used above, then run on an authorized Android test phone:

```sh
python3 native-patches/tests/device/build_smoke.py \
  --android-jar "$REEL_ANDROID_JAR" \
  --destination native-patches/.local/seen-art-smoke
adb push native-patches/.local/seen-art-smoke/seen-smoke.jar /data/local/tmp/reelief-seen-smoke.jar
adb shell 'CLASSPATH=/data/local/tmp/reelief-seen-smoke.jar app_process /system/bin dev.niranjan.reelblocker.prototype.SeenPostsDeviceTest'
adb shell rm /data/local/tmp/reelief-seen-smoke.jar
```

It checks actual bridge execution on ART, including unchanged input lists, all-seen pages, non-post units, module/account isolation, persistence round trips, and fail-open behavior. It does not establish native Instagram pagination or real visibility-callback coverage; those still need app testing.

## Optional Nothing OS branding test

On an authorized Android 13+ test phone, build the same-signature resource test:

```sh
python3 native-patches/tests/device/build_branding_test.py \
  --android-jar "$REEL_ANDROID_JAR" \
  --destination native-patches/.local/branding-device-test
```

Sign its `aligned.apk` using the same personal key as Reelief, install it, and run:

```sh
adb shell am instrument -w dev.niranjan.reelief.brandingtests/dev.niranjan.reelblocker.prototype.BrandingDeviceTest
adb uninstall dev.niranjan.reelief.brandingtests
```

This opt-in test verifies the installed app label, adaptive launcher drawable, dedicated monochrome layer, transparent symbol bounds inside the safe circle, protected URLs, and styled resource text. It reads branding resources only. Actual launcher/Home/splash appearance still needs device screenshots; the test does not change launcher theme preferences.

## Upstream reference

`prepare.py bootstrap` optionally downloads, verifies, and extracts the pinned FeurStagram source into `.cache/upstream/`. For offline use, pass `--archive`; use `--destination` for a separate copy. The active build uses this repository's reviewed patch sources, not upstream's default build script.

Do not run upstream `build.sh` as the Reelief build: it selects unrelated features and has different compatibility, signing, and installation behavior. Preserve [attribution](NOTICE.md) and the root [GPL-3.0-only license](../LICENSE).


### Optional Android update tests

After building, compile [UpdatesTest.java](tests/android/UpdatesTest.java) against the build's `classes` directory, Android SDK stubs, JUnit 4.13.2 and Robolectric 4.16.1. Run `org.junit.runner.JUnitCore dev.niranjan.reelblocker.prototype.UpdatesTest` with those classes and Robolectric runtime dependencies on the classpath. These API 33 tests use synthetic releases and offline responses. No test libraries ship in the APK.
