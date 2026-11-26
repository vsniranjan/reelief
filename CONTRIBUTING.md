# Contributing to Reelief

Reelief is a native Instagram patch prototype. Work on the sources in `native-patches/`; the former standalone accessibility app is available only in Git history.

## Local checks

Use Python 3.12+ and JDK 21:

```sh
python3 native-patches/fetch_tools.py --tool jadx
python3 -m unittest discover -s native-patches/tests -v
bash -n native-patches/prototype/build.sh
git diff --check
```

The JADX download is checksum-pinned. Without it, the synthetic DEX test skips; report that skip when describing validation. CI fetches it so that check runs.

The optional [Android bridge smoke test](native-patches/README.md#optional-android-runtime-bridge-test) checks seen-post filtering against synthetic native types on ART without accessing installed Instagram data.

For patch or extension changes, also build from the pinned audited input and run the generated DEX verifier through the build script. Document runtime changes with device evidence; preparation tests alone do not establish playback enforcement. See [build instructions](native-patches/README.md).

## Compatibility changes

Treat every Instagram version as a new target. Inspect signatures, hashes, resource IDs, method signatures, and unique match counts before changing hooks. Keep Stories separate from clips. Do not widen compatibility to arbitrary versions or turn input rejection into automatic approval.

Keep [the README](README.md), [technical notes](docs/technical.md), and [validation record](native-patches/VALIDATION.md) consistent with actual behavior. Record untested cases explicitly. Keep launcher branding separate from package identity; changing the package or signing key breaks in-place updates.

## Local artifacts and licensing

Do not commit APKs, split captures, decompiled Instagram code, account/session data, signing material, or downloaded tool archives. Use the ignored `native-patches/.local/` and `.cache/` directories for local work. Keep personal signing keys outside the checkout.

Native patch code is GPL-3.0-only. Preserve SPDX headers and upstream notices when editing or incorporating source. The root license covers the active project; the removed accessibility app retains its historical MIT license in earlier revisions.
