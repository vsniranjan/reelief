# SPDX-License-Identifier: GPL-3.0-only
import importlib.util
import json
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("prepare_audit_tests", ROOT / "prepare.py")
prepare = importlib.util.module_from_spec(spec)
spec.loader.exec_module(prepare)


class ResourceDiscoveryTests(unittest.TestCase):
    def test_resource_type_and_exact_name_are_required(self):
        names = ("tab_bar", "clips_tab", "feed_tab", "swipeable_tab_view_pager")
        text = "\n".join(f"    resource 0x7f0b{i:04x} id/{name}" for i, name in enumerate(names))
        text += "\n    resource 0x7f0e166c layout/tab_bar\n    resource 0x7f0b9999 id/tab_bar_extra\n"
        ids = prepare.resource_ids(text)
        self.assertEqual(ids["tab_bar"], "0x7f0b0000")
        self.assertEqual(set(ids), set(names))
        with self.assertRaisesRegex(prepare.PreparationError, "found 2"):
            prepare.resource_ids(text + "\nresource 0x7f0b1234 id/tab_bar\n")
        with self.assertRaisesRegex(prepare.PreparationError, "found 0"):
            prepare.resource_ids(text.replace("id/clips_tab", "id/clips_tab_button"))

    def test_rejects_unpinned_auditor_dependency_before_running_anything(self):
        lock = json.loads((ROOT / "upstream.lock.json").read_text())
        with tempfile.TemporaryDirectory() as directory:
            jar = Path(directory) / "unverified.jar"
            jar.write_bytes(b"not the pinned dependency")
            with self.assertRaisesRegex(prepare.PreparationError, "pinned checksum"):
                prepare.audit_hooks(lock, "/no/input.apk", "aapt2", "apksigner", jar, "javac", "java")


class BytecodeDiscoveryTests(unittest.TestCase):
    def test_synthetic_dex_candidates(self):
        jar = Path(os.environ.get("REEL_BLOCKER_JADX_JAR",
                                  str(ROOT / ".cache/tools/jadx/lib/jadx-1.5.7-all.jar")))
        if not jar.is_file():
            self.skipTest("Pinned JADX jar not cached; run fetch_tools.py --tool jadx first")
        lock = json.loads((ROOT / "upstream.lock.json").read_text())
        self.assertEqual(prepare.sha256(jar), lock["inspection_tools"]["jadx"]["jar_sha256"])
        with tempfile.TemporaryDirectory() as directory:
            subprocess.run(["javac", "-cp", str(jar), "-d", directory,
                            str(ROOT / "audit/HookAudit.java"), str(ROOT / "tests/HookAuditTest.java")],
                           check=True, capture_output=True, text=True, timeout=60)
            result = subprocess.run(["java", "-cp", str(jar) + os.pathsep + directory, "HookAuditTest"],
                                    capture_output=True, text=True, timeout=60)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
            self.assertIn("checks passed", result.stdout)


if __name__ == "__main__":
    unittest.main()
