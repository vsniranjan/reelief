#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Generate Android vector branding from the supplied outline wordmark and authored R symbol."""
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets/branding"
BUNDLE = Path(__file__).resolve().parent / "bundle"
SYMBOL = "M24,84 L24,24 Q24,22 26,22 L47,22 C63,22 73,30 73,42 C73,54 65,61 53,62 L63,75 C67,80 71,80 76,74 L84,64 L92,72 L84,82 C75,93 64,94 54,82 L36,61 C33,58 33,54 36,52 C39,49 45,50 49,50 C58,50 62,46 62,41 C62,34 56,32 47,32 L35,32 L35,84 Z"


def vector(path, width, height, viewport_width, viewport_height, color, group=""):
    content = f'<path android:fillColor="{color}" android:fillType="evenOdd" android:pathData="{path}"/>'
    if group:
        content = f'<group {group}>{content}</group>'
    return (f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{width}dp" '
            f'android:height="{height}dp" android:viewportWidth="{viewport_width}" android:viewportHeight="{viewport_height}">'
            f'{content}</vector>\n')


def generate():
    BUNDLE.mkdir(parents=True, exist_ok=True)
    root = ET.parse(ASSETS / "reelief-wordmark.svg").getroot()
    paths = list(root.iter("{http://www.w3.org/2000/svg}path"))
    if len(paths) != 1 or root.get("viewBox") != "0 0 1374 437":
        raise ValueError("Expected the reviewed single-path Reelief wordmark")
    wordmark = paths[0].get("d")
    for name, color in (("wordmark", "#000000"), ("wordmark-night", "#FFFFFF")):
        (BUNDLE / f"{name}.xml").write_text(vector(wordmark, 94.5, 30, 1374, 437, color))
    # Android 12+ fixes branding-image bounds; scale the ink inside that canvas.
    splash_group = 'android:scaleX="0.5" android:scaleY="0.5" android:pivotX="687" android:pivotY="218.5"'
    for name, color in (("splash-wordmark", "#000000"), ("splash-wordmark-night", "#FFFFFF")):
        (BUNDLE / f"{name}.xml").write_text(vector(wordmark, 94.5, 30, 1374, 437, color, splash_group))
    group = 'android:scaleX="0.76" android:scaleY="0.76" android:pivotX="54" android:pivotY="54"'
    (BUNDLE / "launcher-foreground.xml").write_text(vector(SYMBOL, 108, 108, 108, 108, "#FFFFFF", group))
    (BUNDLE / "launcher-monochrome.xml").write_text(vector(SYMBOL, 108, 108, 108, 108, "#000000", group))
    (BUNDLE / "symbol.xml").write_text(vector(SYMBOL, 108, 108, 108, 108, "#000000", group))
    (BUNDLE / "symbol-night.xml").write_text(vector(SYMBOL, 108, 108, 108, 108, "#FFFFFF", group))
    # Status-bar icons use alpha only, without an adaptive-icon background or
    # safe-circle padding. Center the R with an 8-unit inset in a 24 dp icon.
    notification_group = 'android:translateX="-16" android:translateY="-14"'
    (BUNDLE / "notification.xml").write_text(vector(SYMBOL, 24, 24, 84, 84, "#FFFFFF", notification_group))
    (BUNDLE / "launcher.xml").write_text('''<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ig_launcher_background"/>
    <foreground android:drawable="@mipmap/ig_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ig_launcher_monochrome"/>
</adaptive-icon>
''')
    for name, color in (("reelief-symbol", "#000000"), ("reelief-symbol-light", "#FFFFFF")):
        (ASSETS / f"{name}.svg").write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" role="img" aria-label="Reelief symbol"><path fill="{color}" d="{SYMBOL}"/></svg>\n')
    (ASSETS / "reelief-icon.svg").write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" role="img" aria-label="Reelief app icon"><rect width="108" height="108" fill="#000000"/><path transform="translate(12.96 12.96) scale(.76)" fill="#FFFFFF" d="{SYMBOL}"/></svg>\n')
    (ASSETS / "reelief-wordmark-light.svg").write_text((ASSETS / "reelief-wordmark.svg").read_text().replace('#000000', '#FFFFFF'))


if __name__ == "__main__":
    generate()
