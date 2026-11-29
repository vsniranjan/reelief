# SPDX-License-Identifier: GPL-3.0-only
from pathlib import Path
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
ANDROID = "{http://schemas.android.com/apk/res/android}"


class BrandingTests(unittest.TestCase):
    def test_notification_icon_is_a_white_transparent_r_at_status_bar_size(self):
        vector = ET.parse(ROOT / "branding/bundle/notification.xml").getroot()
        self.assertEqual(vector.get(ANDROID + "width"), "24dp")
        self.assertEqual(vector.get(ANDROID + "height"), "24dp")
        self.assertEqual(vector.get(ANDROID + "viewportWidth"), "84")
        self.assertEqual(vector.get(ANDROID + "viewportHeight"), "84")
        self.assertEqual([node.tag for node in vector], ["group"])
        group = vector.find("group")
        self.assertEqual(group.get(ANDROID + "translateX"), "-16")
        self.assertEqual(group.get(ANDROID + "translateY"), "-14")
        self.assertEqual([node.tag for node in group], ["path"])
        path = group.find("path")
        symbol = ET.parse(ROOT.parent / "assets/branding/reelief-symbol.svg").getroot()
        self.assertEqual(path.get(ANDROID + "pathData"),
                         symbol.find("{http://www.w3.org/2000/svg}path").get("d"))
        self.assertEqual(path.get(ANDROID + "fillColor"), "#FFFFFF")

    def test_resource_templates_preserve_identifiers_urls_and_format_arguments(self):
        with tempfile.TemporaryDirectory() as output:
            subprocess.run(["javac", "--release", "8", "-d", output,
                            str(ROOT / "prototype/BrandingLabels.java"),
                            str(ROOT / "tests/BrandingLabelsTest.java")], check=True,
                           capture_output=True, text=True, timeout=30)
            result = subprocess.run(["java", "-cp", output,
                                     "dev.niranjan.reelblocker.prototype.BrandingLabelsTest"],
                                    capture_output=True, text=True, timeout=30)
            self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def test_android_wordmark_preserves_supplied_outline_geometry(self):
        source = ET.parse(ROOT.parent / "assets/branding/reelief-wordmark.svg").getroot()
        original = source.find("{http://www.w3.org/2000/svg}path").get("d")
        for name, color in (("wordmark", "#000000"), ("wordmark-night", "#FFFFFF")):
            vector = ET.parse(ROOT / f"branding/bundle/{name}.xml").getroot()
            path = vector.find("path")
            self.assertEqual(path.get(ANDROID + "pathData"), original)
            self.assertEqual(path.get(ANDROID + "fillColor"), color)
            self.assertEqual(path.get(ANDROID + "fillType"), "evenOdd")

    def test_themed_icon_has_a_dedicated_transparent_monochrome_layer(self):
        icon = ET.parse(ROOT / "branding/bundle/launcher.xml").getroot()
        self.assertEqual(icon.find("monochrome").get(ANDROID + "drawable"), "@drawable/ig_launcher_monochrome")
        vector = ET.parse(ROOT / "branding/bundle/launcher-monochrome.xml").getroot()
        self.assertEqual(vector.get(ANDROID + "viewportWidth"), "108")
        self.assertEqual(len(vector.findall(".//path")), 1)
        self.assertEqual(vector.find("group").get(ANDROID + "scaleX"), "0.76")
        self.assertEqual(vector.find(".//path").get(ANDROID + "fillColor"), "#000000")
