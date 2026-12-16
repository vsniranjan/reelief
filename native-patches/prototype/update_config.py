# SPDX-License-Identifier: GPL-3.0-only
from pathlib import Path
import re
import subprocess
import sys


def repository(remote):
    match = re.fullmatch(r"(?:git@github\.com:|https://github\.com/|ssh://git@github\.com/)"
                         r"([A-Za-z0-9-]+/[A-Za-z0-9_.-]+?)(?:\.git)?/?", remote)
    if not match or match[1].split("/")[1] in (".", ".."):
        raise ValueError("Expected a GitHub origin")
    return match[1]


if __name__ == "__main__":
    root = Path(__file__).resolve().parents[1]
    remote = subprocess.check_output(["git", "remote", "get-url", "origin"], cwd=root, text=True)
    repo = repository(remote.strip())
    version = (root / "VERSION").read_text().strip()
    if not re.fullmatch(r"(?:0|[1-9][0-9]*)(?:\.(?:0|[1-9][0-9]*)){2}", version):
        raise ValueError("Expected a stable Reelief version")
    Path(sys.argv[1]).write_text(f"""package dev.niranjan.reelblocker.prototype;
final class UpdateConfig {{
    static final String REPO = "{repo}";
    static final String VERSION = "{version}";
}}
""")
