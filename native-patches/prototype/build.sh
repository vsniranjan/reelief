#!/usr/bin/env bash
# SPDX-License-Identifier: GPL-3.0-only
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
tools="$root/.cache/tools"
input="${1:?Pass the verified assembly APK}"
out="${2:?Pass a fresh output directory}"
: "${REEL_ANDROID_JAR:?Set REEL_ANDROID_JAR to an Android SDK platform android.jar}"
: "${REEL_KOTLIN_LIBS:?Set REEL_KOTLIN_LIBS to the Gradle 9.5.0 lib directory}"
morphe="$tools/morphe-desktop-2.2.0-all.jar"
build_tools="$tools/android/android-37.0"
verify_hash() {
    local expected="$1" path="$2" actual
    actual="$(sha256sum "$path")"
    [[ "${actual%% *}" == "$expected" ]] || { echo "Unexpected SHA-256 for $path" >&2; exit 1; }
}
verify_hash 962f7a3d7a3011b6dfdd6190a981f1864a6d50cf4d204cd104d06365f243d319 "$input"
verify_hash 5ca0320ee05481df1ae3afd2f003bba3ff994d11d1f66ae48811ced71355e4fe "$morphe"

mkdir "$out"
mkdir -p "$out/classes" "$out/extension" "$out/bundle/extensions" "$out/bundle/branding"
cp "$root/branding/bundle/"*.xml "$out/bundle/branding/"
python3 "$root/prototype/update_config.py" "$out/UpdateConfig.java"
javac --release 8 -classpath "$REEL_ANDROID_JAR" -d "$out/classes" \
    "$out/UpdateConfig.java" "$root/prototype/UpdatePolicy.java" "$root/prototype/Updates.java" "$root/prototype/MenuUi.java" \
    "$root/prototype/PrototypeUi.java" "$root/prototype/ReeliefPreferences.java" \
    "$root/prototype/ReeliefMenu.java" "$root/prototype/ReelPause.java" \
    "$root/prototype/SeenPostHistory.java" "$root/prototype/SeenPosts.java" \
    "$root/prototype/BrandingLabels.java" "$root/prototype/BrandingText.java"
jar --create --file "$out/extension-classes.jar" -C "$out/classes" .
java --class-path "$morphe" "$root/prototype/AssembleExtension.java" \
    "$out/bridges.dex" "$root/prototype/BlockedFragment457.smali" "$root/prototype/HomeAdFilter457.smali" \
    "$root/prototype/ReelsAdFilter457.smali" "$root/prototype/StoryAdFilter457.smali" "$root/prototype/ClipsInput457.smali" \
    "$root/prototype/ReeliefBridge457.smali" "$root/prototype/SeenPosts457.smali"
"$build_tools/d8" --min-api 28 --lib "$REEL_ANDROID_JAR" --output "$out/extension" \
    "$out/extension-classes.jar" "$out/bridges.dex"
cp "$out/extension/classes.dex" "$out/bundle/extensions/prototype.mpe"

java -cp "$morphe:$REEL_KOTLIN_LIBS/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
    -jvm-target 17 -no-stdlib -no-reflect -classpath "$morphe" -d "$out/bundle" "$root/prototype/ReelPrototype.kt" "$root/prototype/ReeliefBranding.kt"
jar --create --file "$out/reel-blocker.mpp" -C "$out/bundle" .
java -Xmx4g -jar "$morphe" patch --exclusive -p "$out/reel-blocker.mpp" \
    -e "Reel Blocker clone" -e "Reels 457 entry prototype" -e "Following-only Home 457" \
    -e "Reels ads 457" -e "Home feed ads 457" -e "Stories ads 457" -e "Hide seen Following posts 457" -e "Reelief branding 457" \
    --unsigned --bytecode-mode FULL \
    -t "$out/tmp" -r "$out/report.json" -o "$out/result-unsigned.apk" "$input"

python3 - "$out/report.json" <<'PY'
import json
import sys

with open(sys.argv[1]) as report:
    result = json.load(report)
expected = {"Reel Blocker clone", "Reels 457 entry prototype", "Following-only Home 457", "Home feed ads 457", "Reels ads 457", "Stories ads 457", "Hide seen Following posts 457", "Reelief branding 457"}
if (not result["success"] or result["failedPatches"]
        or set(result["appliedPatches"]) != expected):
    raise SystemExit("The patch report does not contain exactly the required successful patches")
PY
"$build_tools/aapt2" dump badging "$out/result-unsigned.apk" |
    awk -F"'" '/^package: / { package=$2 } END { exit(package != "com.instagram.android.reelsblocker") }'
"$build_tools/aapt2" dump xmltree "$out/result-unsigned.apk" --file AndroidManifest.xml |
    awk '
        /E: application / { in_app = 1; next }
        in_app && /E: / { in_app = 0 }
        in_app && /android:label\(0x01010001\)=@0x[1-9a-f][0-9a-f]*/ { valid = 1 }
        /E: / { in_alias = 0 }
        /E: activity-alias / { in_alias = 1; name = 0; label = 0 }
        in_alias && /android:name\(0x01010003\)="com\.instagram\.android\.activity\.MainTabActivity"/ { name = 1 }
        in_alias && /android:label\(0x01010001\)="Reelief"/ { label = 1 }
        in_alias && name && label { branded = 1 }
        END {
            if (!valid) print "The application label must reference a resource for first-run startup." > "/dev/stderr"
            if (!branded) print "The main launcher alias must display Reelief." > "/dev/stderr"
            exit(!valid || !branded)
        }'
java --class-path "$morphe" "$root/prototype/Verify457.java" "$out/result-unsigned.apk"
