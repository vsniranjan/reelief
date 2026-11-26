# SPDX-License-Identifier: GPL-3.0-only
from pathlib import Path
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[1]


class SeenPostHistoryTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.output = tempfile.TemporaryDirectory()
        cls.addClassCleanup(cls.output.cleanup)
        subprocess.run(["javac", "--release", "8", "-d", cls.output.name,
                        str(ROOT / "prototype/SeenPostHistory.java"),
                        str(ROOT / "tests/SeenPostHistoryTest.java")],
                       check=True, capture_output=True, text=True, timeout=30)

    def check_scenario(self, scenario):
        result = subprocess.run(["java", "-cp", self.output.name,
                                 "dev.niranjan.reelblocker.prototype.SeenPostHistoryTest", scenario],
                                capture_output=True, text=True, timeout=30)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_only_qualified_following_views_hide_delivered_posts(self):
        self.check_scenario("visibility")

    def test_account_isolation_and_missing_identity(self):
        self.check_scenario("accounts")

    def test_restart_persistence_and_hashed_identifiers(self):
        self.check_scenario("persistence")

    def test_retention_and_clock_rollback(self):
        self.check_scenario("expiry")

    def test_corrupt_storage_fails_open(self):
        self.check_scenario("corruption")

    def test_history_is_bounded(self):
        self.check_scenario("bounds")

    def test_bulk_cutoff_is_inclusive_and_preserves_new_posts(self):
        self.check_scenario("cutoff")
