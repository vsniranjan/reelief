# SPDX-License-Identifier: GPL-3.0-only
import copy
import importlib.util
import io
import json
from pathlib import Path
import subprocess
import sys
import tarfile
import tempfile
import unittest
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("prepare", ROOT / "prepare.py")
prepare = importlib.util.module_from_spec(spec)
spec.loader.exec_module(prepare)
LOCK = json.loads((ROOT / "upstream.lock.json").read_text())
SIGNER = "a" * 64
BADGING = f"""package: name='com.instagram.android' versionCode='12345' versionName='{LOCK["input"]["version_name"]}'
sdkVersion:'28'
native-code: 'arm64-v8a' 'armeabi-v7a'
"""


class InputVerificationTests(unittest.TestCase):
    def setUp(self):
        self.metadata = {"sha256": "b" * 64, "signer_sha256": [SIGNER], "requires_splits": False,
                         **prepare.parse_badging(BADGING)}
        self.lock = copy.deepcopy(LOCK)
        self.lock["input"]["approved_apks"] = [{
            "sha256": self.metadata["sha256"], "signer_sha256": [SIGNER],
            "version_code": "12345"}]

    def test_matching_version_is_not_approval(self):
        reasons = prepare.rejection_reasons(self.metadata, LOCK)
        self.assertTrue(any("allowlist" in r for r in reasons))
        self.assertEqual(LOCK["input"]["approved_apks"], [])

    def test_updating_target_does_not_approve_a_future_binary(self):
        future = {**self.metadata, "version_name": "999.0.0.0.0", "sha256": "c" * 64}
        self.lock["input"]["version_name"] = future["version_name"]
        reasons = prepare.rejection_reasons(future, self.lock)
        self.assertFalse(any(reason.startswith("version_name:") for reason in reasons))
        self.assertTrue(any("allowlist" in reason for reason in reasons))

    def test_reviewed_input_requires_all_constraints(self):
        self.assertEqual(prepare.rejection_reasons(self.metadata, self.lock), [])
        for key, value in (("version_name", "456.1.0.56.78"),
                           ("package", "com.instagram.android.modified"),
                           ("version_code", "12346"), ("sha256", "c" * 64),
                           ("signer_sha256", ["d" * 64]), ("abis", ["x86_64"]),
                           ("split", "config.arm64_v8a"), ("requires_splits", True), ("debuggable", True)):
            with self.subTest(key=key):
                changed = {**self.metadata, key: value}
                self.assertTrue(prepare.rejection_reasons(changed, self.lock))

    def test_badging_requires_package_and_version(self):
        for text in ("", "package: name='com.instagram.android'", "ERROR"):
            with self.subTest(text=text), self.assertRaises(prepare.PreparationError):
                prepare.parse_badging(text)

    def test_debug_and_split_metadata(self):
        text = BADGING.replace("versionCode=", "split='config.xxhdpi' versionCode=")
        metadata = prepare.parse_badging(text + "application-debuggable\n")
        self.assertEqual(metadata["split"], "config.xxhdpi")
        self.assertTrue(metadata["debuggable"])

    def test_config_split_can_omit_version_name_but_is_never_standalone(self):
        text = "package: name='com.instagram.android' versionCode='12345' versionName='' split='config.xxhdpi'"
        metadata = {**self.metadata, **prepare.parse_badging(text)}
        self.assertIsNone(metadata["version_name"])
        self.assertEqual(metadata["split"], "config.xxhdpi")
        self.assertTrue(prepare.rejection_reasons(metadata, self.lock))

    def test_signer_parser_does_not_accept_other_digests(self):
        text = f"Signer #1 certificate SHA-256 digest: {SIGNER.upper()}\n"
        self.assertEqual(prepare.parse_signers(text), [SIGNER])
        for text in ("", f"Source Stamp Signer certificate SHA-256 digest: {SIGNER}",
                     f"Signer #1 certificate SHA-1 digest: {SIGNER[:40]}"):
            with self.subTest(text=text), self.assertRaises(prepare.PreparationError):
                prepare.parse_signers(text)

    def test_sdk_targeted_rotated_signers_exclude_source_stamp(self):
        text = (f"V3.1 Signer: (minSdkVersion=33, maxSdkVersion=2147483647) certificate SHA-256 digest: {SIGNER}\n"
                f"V3.0 Signer: (minSdkVersion=24, maxSdkVersion=32) certificate SHA-256 digest: {'b' * 64}\n"
                f"Source Stamp Signer: certificate SHA-256 digest: {'c' * 64}\n")
        self.assertEqual(prepare.parse_signers(text), [SIGNER, 'b' * 64])

    def test_signature_verification_failure_never_produces_inspection(self):
        with tempfile.TemporaryDirectory() as directory:
            apk = Path(directory) / "input.apk"
            apk.write_bytes(b"fixture")
            with patch.object(prepare, "run", side_effect=[BADGING, prepare.PreparationError("invalid signature")]):
                with self.assertRaisesRegex(prepare.PreparationError, "invalid signature"):
                    prepare.inspect_apk(apk, "aapt2", "apksigner")

    def test_base_apk_can_still_require_splits(self):
        prefix = "E: manifest (line=1)\n"
        for attr in (':requiredSplitTypes(0x0101064e)="base__density"',
                     ':isSplitRequired(0x01010591)=true',
                     ':isSplitRequired(0x01010591)=(type 0x12)0xffffffff'):
            with self.subTest(attr=attr):
                self.assertTrue(prepare.requires_splits(prefix + "  A: android" + attr))
        self.assertTrue(prepare.requires_splits(prefix + "  E: uses-split (line=2)"))
        self.assertFalse(prepare.requires_splits(prefix + '  A: android:requiredSplitTypes(0x0101064e)=""'))
        self.assertFalse(prepare.requires_splits(prefix + '  A: android:isSplitRequired(0x01010591)=false'))
        with self.assertRaises(prepare.PreparationError):
            prepare.requires_splits("unrecognized output")

    def test_play_split_metadata_is_scoped_to_its_element(self):
        xml = '''E: manifest (line=1)
  E: application (line=2)
    E: meta-data (line=3)
      A: android:name(0x01010003)="com.android.vending.splits.required"
      A: android:value(0x01010024)=false
    E: meta-data (line=4)
      A: android:name(0x01010003)="unrelated"
      A: android:value(0x01010024)=true
'''
        self.assertFalse(prepare.requires_splits(xml))
        self.assertTrue(prepare.requires_splits(xml.replace("=false", "=(type 0x12)0xffffffff")))


class SourcePreparationTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.archive = self.root / "source.tar.gz"
        self.destination = self.root / "source"
        self.lock = copy.deepcopy(LOCK)
        self.lock["upstream"]["archive_root"] = "upstream"

    def make_archive(self, extra=None):
        with tarfile.open(self.archive, "w:gz") as archive:
            info = tarfile.TarInfo("upstream/LICENSE")
            data = b"GPL-3.0-only fixture"
            info.size = len(data)
            archive.addfile(info, io.BytesIO(data))
            if extra:
                archive.addfile(extra)
        self.lock["upstream"]["archive_sha256"] = prepare.sha256(self.archive)

    def test_extracts_pinned_source_without_executing_it(self):
        self.make_archive()
        result = prepare.bootstrap(self.lock, self.archive, self.destination)
        self.assertEqual(result["status"], "source_prepared_not_built")
        self.assertTrue((self.destination / "LICENSE").is_file())

    def test_checksum_mismatch_creates_no_source(self):
        self.make_archive()
        self.lock["upstream"]["archive_sha256"] = "0" * 64
        with self.assertRaisesRegex(prepare.PreparationError, "SHA-256"):
            prepare.bootstrap(self.lock, self.archive, self.destination)
        self.assertFalse(self.destination.exists())

    def test_rejects_unsafe_archive_members_before_extraction(self):
        members = [tarfile.TarInfo("upstream/../../escape"),
                   tarfile.TarInfo("/absolute/path"), tarfile.TarInfo("other/file"),
                   tarfile.TarInfo("upstream/LICENSE")]
        link = tarfile.TarInfo("upstream/link")
        link.type = tarfile.SYMTYPE
        link.linkname = "/tmp"
        members.append(link)
        for member in members:
            with self.subTest(name=member.name):
                self.make_archive(member)
                with self.assertRaises(prepare.PreparationError):
                    prepare.bootstrap(self.lock, self.archive, self.destination)
                self.assertFalse(self.destination.exists())

    def test_existing_work_is_never_overwritten(self):
        self.make_archive()
        self.destination.mkdir()
        marker = self.destination / "local-work"
        marker.write_text("keep")
        with self.assertRaisesRegex(prepare.PreparationError, "already exists"):
            prepare.bootstrap(self.lock, self.archive, self.destination)
        self.assertEqual(marker.read_text(), "keep")


class DeviceCaptureTests(unittest.TestCase):
    def test_requires_unambiguous_authorized_device(self):
        self.assertEqual(prepare.select_device("List of devices attached\nphone device usb:1\n"), "phone")
        self.assertEqual(prepare.select_device("one device\ntwo device\n", "two"), "two")
        for text in ("List of devices attached\n", "phone unauthorized\n",
                     "phone offline\n", "one device\ntwo device\n", "phone no permissions\n"):
            with self.subTest(text=text), self.assertRaises(prepare.PreparationError):
                prepare.select_device(text)

    def test_captures_version_and_installer_without_account_data(self):
        metadata = prepare.installed_version("    versionCode=12345 minSdk=28\n"
                                             "    versionName=456.1.0.56.78\n"
                                             "    installerPackageName=com.android.vending\n")
        self.assertEqual(metadata, {"version_code": "12345", "version_name": "456.1.0.56.78",
                                    "installer": "com.android.vending"})
        with self.assertRaises(prepare.PreparationError):
            prepare.installed_version("Unable to find package")

    def test_only_installed_apk_paths_are_accepted(self):
        paths = "package:/data/app/random/instagram/base.apk\npackage:/data/app/random/instagram/split_config.xxhdpi.apk\n"
        self.assertEqual(len(prepare.package_paths(paths)), 2)
        for text in ("", "package:/data/user/0/com.instagram.android/files/secret.apk",
                     "package:/data/app/../base.apk", paths + paths,
                     "package:/data/app/random/instagram/split.apk"):
            with self.subTest(text=text), self.assertRaises(prepare.PreparationError):
                prepare.package_paths(text)

    def test_updates_during_capture_discard_partial_output(self):
        with tempfile.TemporaryDirectory() as directory:
            dest = Path(directory) / "capture"
            calls = []
            version_calls = 0

            def fake_run(*args):
                nonlocal version_calls
                calls.append(args)
                if "devices" in args:
                    return "List of devices attached\nphone device\n"
                if "dumpsys" in args:
                    version_calls += 1
                    return f"versionCode={version_calls}\nversionName=456.0.0.53.78\n"
                if "pm" in args:
                    return "package:/data/app/random/instagram/base.apk\n"
                if "getprop" in args:
                    return "fixture"
                if "pull" in args:
                    Path(args[-1]).write_bytes(b"fixture APK")
                    return ""
                self.fail(f"Unexpected command: {args}")

            with patch.object(prepare, "run", side_effect=fake_run):
                with self.assertRaisesRegex(prepare.PreparationError, "changed during extraction"):
                    prepare.capture_device(LOCK, "adb", None, dest)
            self.assertFalse(dest.exists())
            self.assertEqual(list(Path(directory).iterdir()), [])
            self.assertFalse(any("install" in c or "run-as" in c for c in calls))


class CommandLineTests(unittest.TestCase):
    def test_missing_input_returns_actionable_failure_without_traceback(self):
        result = subprocess.run([sys.executable, str(ROOT / "prepare.py"), "inspect-apk",
                                 "/nonexistent/instagram.apk", "--aapt2", "aapt2", "--apksigner", "apksigner"],
                                capture_output=True, text=True)
        self.assertEqual(result.returncode, 2)
        self.assertIn("Preparation stopped:", result.stderr)
        self.assertNotIn("Traceback", result.stderr)


if __name__ == "__main__":
    unittest.main()
