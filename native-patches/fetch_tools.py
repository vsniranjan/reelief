#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Download checksum-pinned inspection tools into the ignored project cache."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import shutil
import stat
import sys
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parent


def digest(path):
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def fetch(name, lock):
    cache = ROOT / ".cache/tools"
    cache.mkdir(parents=True, exist_ok=True)
    tool = lock["inspection_tools"][name]
    if name == "jadx":
        url, expected = tool["archive_url"], tool["archive_sha256"]
        archive, prefix, destination = cache / "jadx-1.5.7.zip", None, cache / "jadx"
    else:
        url, expected = tool["linux_archive_url"], tool["sha256"]
        prefix = "platform-tools" if name == "platform_tools" else "android-37.0"
        archive = cache / ("platform-tools.zip" if name == "platform_tools" else "build-tools.zip")
        destination = cache / "android" / prefix
    if not archive.is_file() or digest(archive) != expected:
        with tempfile.TemporaryDirectory(dir=cache) as scratch:
            download = Path(scratch) / "download.zip"
            with urllib.request.urlopen(url, timeout=60) as response, download.open("wb") as target:
                shutil.copyfileobj(response, target)
            if digest(download) != expected:
                raise ValueError(f"{name}: downloaded archive checksum does not match the lock")
            download.replace(archive)
    with tempfile.TemporaryDirectory(dir=cache) as scratch:
        extracted = Path(scratch)
        with zipfile.ZipFile(archive) as source:
            seen = set()
            for entry in source.infolist():
                path = PurePosixPath(entry.filename)
                mode = entry.external_attr >> 16
                if (path.is_absolute() or ".." in path.parts or not path.parts or path in seen
                        or stat.S_ISLNK(mode) or (prefix and path.parts[0] != prefix)):
                    raise ValueError(f"{name}: unsafe or unexpected tool archive entry")
                seen.add(path)
                target = extracted / path
                if entry.is_dir():
                    target.mkdir(parents=True, exist_ok=True)
                else:
                    target.parent.mkdir(parents=True, exist_ok=True)
                    with source.open(entry) as src, target.open("wb") as dest:
                        shutil.copyfileobj(src, dest)
                    target.chmod((mode & 0o777) or 0o644)
        payload = extracted / prefix if prefix else extracted
        if destination.exists():
            # Do not overwrite an altered cached executable and then run it.
            for file in payload.rglob("*"):
                if file.is_file():
                    local = destination / file.relative_to(payload)
                    if local.is_symlink() or not local.is_file() or digest(local) != digest(file):
                        raise ValueError(f"{name}: cached tool differs at {local}; remove this tool directory and retry")
        else:
            destination.parent.mkdir(parents=True, exist_ok=True)
            if prefix:
                payload.rename(destination)
            else:
                # The TemporaryDirectory wrapper needs its directory to survive
                # until context exit, so move its children rather than its root.
                destination.mkdir()
                for child in list(payload.iterdir()):
                    child.rename(destination / child.name)
    if name == "jadx" and digest(destination / tool["jar"]) != tool["jar_sha256"]:
        raise ValueError("JADX jar checksum does not match the lock")
    print(f"{name}: verified {destination}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--tool", choices=("all", "jadx", "platform_tools", "build_tools"), default="all")
    args = parser.parse_args()
    lock = json.loads((ROOT / "upstream.lock.json").read_text())
    try:
        names = ("jadx", "platform_tools", "build_tools") if args.tool == "all" else (args.tool,)
        for name in names:
            fetch(name, lock)
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        print(f"Tool setup stopped: {exc}", file=sys.stderr)
        return 2
    return 0


if __name__ == "__main__":
    sys.exit(main())
