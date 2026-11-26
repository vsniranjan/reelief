#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Build an unsigned, same-signature branding instrumentation test (API 33+)."""
import argparse
from pathlib import Path
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[2]


def build(android_jar, output):
    output.mkdir(parents=True, exist_ok=False)
    (output / "classes").mkdir()
    (output / "dex").mkdir()
    (output / "AndroidManifest.xml").write_text('''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="dev.niranjan.reelief.brandingtests">
<uses-sdk android:minSdkVersion="33" android:targetSdkVersion="35"/>
<application android:label="Reelief branding tests" android:hasCode="true"/>
<instrumentation android:name="dev.niranjan.reelblocker.prototype.BrandingDeviceTest" android:targetPackage="com.instagram.android.reelsblocker" android:functionalTest="true"/>
</manifest>''')
    tools = ROOT / ".cache/tools/android/android-37.0"
    subprocess.run(["javac", "--release", "8", "-cp", str(android_jar), "-d", str(output / "classes"),
                    str(ROOT / "tests/device/BrandingDeviceTest.java")], check=True)
    subprocess.run(["jar", "--create", "--file", str(output / "classes.jar"), "-C", str(output / "classes"), "."], check=True)
    subprocess.run([str(tools / "d8"), "--min-api", "33", "--lib", str(android_jar), "--output", str(output / "dex"),
                    str(output / "classes.jar")], check=True)
    subprocess.run([str(tools / "aapt2"), "link", "-o", str(output / "unsigned.apk"), "--manifest", str(output / "AndroidManifest.xml"),
                    "-I", str(android_jar)], check=True)
    with zipfile.ZipFile(output / "unsigned.apk", "a", compression=zipfile.ZIP_DEFLATED) as apk:
        apk.write(output / "dex/classes.dex", "classes.dex")
    subprocess.run([str(tools / "zipalign"), "-P", "16", "-f", "4", str(output / "unsigned.apk"), str(output / "aligned.apk")], check=True)
    print(output / "aligned.apk")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--android-jar", type=Path, required=True)
    parser.add_argument("--destination", type=Path, required=True)
    args = parser.parse_args()
    build(args.android_jar.resolve(), args.destination.resolve())
