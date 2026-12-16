# SPDX-License-Identifier: GPL-3.0-only
from pathlib import Path
import runpy
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]


class UpdateTests(unittest.TestCase):
    def test_github_origin(self):
        repository = runpy.run_path(str(ROOT / "prototype/update_config.py"))["repository"]
        for prefix in ("git@github.com:", "https://github.com/", "ssh://git@github.com/"):
            for suffix in ("", ".git", "/"):
                self.assertEqual(repository(prefix + "owner/project" + suffix), "owner/project")
        for invalid in ("https://github.com.evil/org/project", "git@github.com:org/..",
                        "https://github.com/org/project/extra"):
            with self.assertRaises(ValueError):
                repository(invalid)

    def test_update_policy(self):
        with tempfile.TemporaryDirectory() as output:
            subprocess.run(["javac", "--release", "8", "-d", output,
                            ROOT / "prototype/UpdatePolicy.java", ROOT / "tests/UpdatePolicyTest.java"],
                           check=True)
            subprocess.run(["java", "-ea", "-cp", output,
                            "dev.niranjan.reelblocker.prototype.UpdatePolicyTest"], check=True)
