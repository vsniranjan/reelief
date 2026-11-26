#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Prepare and inspect inputs. Deliberately does not patch, install, or approve APKs."""

import argparse
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parent
LOCK = ROOT / "upstream.lock.json"


class PreparationError(Exception):
    pass


def sha256(path):
    with Path(path).open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def run(*args, accepted_codes=(0,), timeout=180, combine_output=False):
    stderr = subprocess.STDOUT if combine_output else subprocess.PIPE
    try:
        result = subprocess.run([str(a) for a in args], stdout=subprocess.PIPE, stderr=stderr,
                                text=True, timeout=timeout)
    except (OSError, subprocess.TimeoutExpired) as exc:
        raise PreparationError(f"Cannot run {Path(args[0]).name}: {exc}") from exc
    if result.returncode not in accepted_codes:
        # These commands only inspect package metadata, never account/session data.
        raise PreparationError(f"{Path(args[0]).name} failed: {(result.stderr or result.stdout).strip()[-4000:]}")
    return result.stdout


def write_json(path, data):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def bootstrap(lock, archive, destination):
    """Verify before extracting; never execute the upstream default build script."""
    upstream = lock["upstream"]
    destination = Path(destination)
    if destination.exists():
        raise PreparationError(f"Destination already exists: {destination}; use a fresh directory.")
    if sha256(archive) != upstream["archive_sha256"]:
        raise PreparationError("Upstream archive SHA-256 does not match the pinned revision.")
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destination.parent) as scratch:
        with tarfile.open(archive) as source:
            members = source.getmembers()
            seen = set()
            for member in members:
                path = PurePosixPath(member.name)
                if (path.is_absolute() or ".." in path.parts or not path.parts
                        or path.parts[0] != upstream["archive_root"]
                        or not (member.isdir() or member.isfile()) or path in seen):
                    raise PreparationError("Unexpected path or file type in upstream archive.")
                seen.add(path)
            source.extractall(scratch, members=members, filter="data")
        extracted = Path(scratch) / upstream["archive_root"]
        if not (extracted / "LICENSE").is_file():
            raise PreparationError("Upstream archive is missing its license.")
        extracted.rename(destination)
    return {"revision": upstream["revision"], "source": str(destination),
            "status": "source_prepared_not_built"}


def select_device(devices_output, serial=None):
    devices = {}
    for line in devices_output.splitlines():
        fields = line.split()
        if len(fields) >= 2 and not line.startswith(("List of devices", "*")):
            devices[fields[0]] = fields[1]
    if serial is None:
        if len(devices) != 1:
            raise PreparationError("Connect one phone, or select it explicitly with --serial.")
        serial = next(iter(devices))
    if devices.get(serial) != "device":
        raise PreparationError("Selected phone is unavailable or unauthorized; unlock it and accept USB debugging.")
    return serial


def installed_version(text):
    name = re.search(r"^\s*versionName=(\S+)", text, re.M)
    code = re.search(r"^\s*versionCode=(\d+)\b", text, re.M)
    installer = re.search(r"^\s*installerPackageName=(\S+)", text, re.M)
    if not name or not code:
        raise PreparationError("Instagram is not installed, or package metadata was not recognized.")
    return {"version_name": name[1], "version_code": code[1],
            "installer": installer[1] if installer else None}


def package_paths(text):
    paths = []
    names = set()
    for line in text.splitlines():
        if not line.startswith("package:/data/app/"):
            raise PreparationError("Unexpected installed APK location.")
        path = line[len("package:"):]
        name = PurePosixPath(path).name
        if (not re.fullmatch(r"[A-Za-z0-9_.-]+\.apk", name)
                or ".." in PurePosixPath(path).parts or name in names):
            raise PreparationError("Invalid or duplicate installed APK filename.")
        names.add(name)
        paths.append(path)
    if "base.apk" not in names:
        raise PreparationError("Instagram base.apk was not found.")
    return sorted(paths)


def capture_device(lock, adb, serial, destination):
    destination = Path(destination)
    if destination.exists():
        raise PreparationError(f"Destination already exists: {destination}; use a fresh directory.")
    serial = select_device(run(adb, "devices", "-l"), serial)
    command = (adb, "-s", serial)
    package = lock["input"]["package"]
    before = installed_version(run(*command, "shell", "dumpsys", "package", package))
    paths = package_paths(run(*command, "shell", "pm", "path", package))
    device = {}
    for key, prop in (("model", "ro.product.model"),
                      ("manufacturer", "ro.product.manufacturer"),
                      ("android_version", "ro.build.version.release"),
                      ("sdk", "ro.build.version.sdk"),
                      ("abis", "ro.product.cpu.abilist")):
        device[key] = run(*command, "shell", "getprop", prop).strip()
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destination.parent) as scratch:
        payload = Path(scratch) / "capture"
        payload.mkdir()
        files = []
        for path in paths:
            name = PurePosixPath(path).name
            target = payload / name
            run(*command, "pull", path, target)
            files.append({"file": name, "sha256": sha256(target), "size": target.stat().st_size})
        after = installed_version(run(*command, "shell", "dumpsys", "package", package))
        after_paths = package_paths(run(*command, "shell", "pm", "path", package))
        if before != after or paths != after_paths:
            raise PreparationError("Instagram changed during extraction; discard this capture and retry.")
        receipt = {"schema": 1, "status": "unverified_candidate", "package": package,
                   **before, "device": device, "files": files,
                   "target_version_matches": before["version_name"] == lock["input"]["version_name"]}
        write_json(payload / "capture.json", receipt)
        payload.rename(destination)
    return receipt


def parse_badging(text):
    line = next((line for line in text.splitlines() if line.startswith("package: ")), None)
    attrs = dict(re.findall(r"(\w+)='([^']*)'", line or ""))
    # Configuration splits legitimately omit versionName; versionCode identifies
    # their base. A standalone/base APK must still declare its exact version name.
    if not all(attrs.get(k) for k in ("name", "versionCode")) or not (attrs.get("versionName") or attrs.get("split")):
        raise PreparationError("aapt2 did not return complete package metadata.")
    native = next((line for line in text.splitlines() if line.startswith("native-code:")), "")
    return {"package": attrs["name"], "version_code": attrs["versionCode"],
            "version_name": attrs.get("versionName") or None, "split": attrs.get("split"),
            "abis": re.findall(r"'([^']+)'", native),
            "debuggable": "application-debuggable" in text.splitlines()}


def parse_signers(text):
    # Newer apksigner versions print SDK-targeted signing-key rotation this way.
    # A Google source-stamp certificate is not an APK signer and must stay out.
    prefix = r"(?:Signer #\d+|V\d+(?:\.\d+)? Signer: \(minSdkVersion=\d+, maxSdkVersion=\d+\))"
    digests = re.findall(r"^" + prefix + r" certificate SHA-256 digest: ([0-9a-fA-F]{64})\s*$", text, re.M)
    if not digests:
        raise PreparationError("apksigner did not return a verified signer certificate SHA-256.")
    return sorted(set(d.lower() for d in digests))


def requires_splits(manifest):
    if not re.search(r"^\s*E: manifest\b", manifest, re.M):
        raise PreparationError("aapt2 did not return the APK manifest tree.")

    def boolean(value):
        if value.strip() in ("true", "0xffffffff", "(type 0x12)0xffffffff", "(type 0x12)0x1"):
            return True
        if value.strip() in ("false", "0x0", "(type 0x12)0x0"):
            return False
        raise PreparationError("Unrecognized manifest boolean; cannot establish standalone APK eligibility.")

    for line in manifest.splitlines():
        match = re.search(r":isSplitRequired\([^)]*\)=(.+)", line)
        if match and boolean(match[1]):
            return True
        match = re.search(r":requiredSplitTypes\([^)]*\)=(.+)", line)
        if match and match[1].strip() != '\"\"':
            return True
        if re.search(r"\bE: uses-split\b", line):
            return True
    # Inspect each metadata element separately: a nearby unrelated value=true is
    # not evidence that the Play Store's split requirement is enabled.
    lines = manifest.splitlines()
    for index, line in enumerate(lines):
        if not re.search(r"\bE: meta-data\b", line):
            continue
        depth = len(line) - len(line.lstrip())
        attrs = []
        for child in lines[index + 1:]:
            if child.strip() and len(child) - len(child.lstrip()) <= depth:
                break
            attrs.append(child)
        block = "\n".join(attrs)
        if re.search(r':name\([^)]*\)="com\.android\.vending\.splits\.required"', block):
            value = re.search(r":value\([^)]*\)=(.+)", block)
            if value is None:
                raise PreparationError("Split requirement metadata has no boolean value.")
            if boolean(value[1]):
                return True
    return False


def inspect_apk(apk, aapt2, apksigner):
    apk = Path(apk).resolve()
    before = sha256(apk)
    metadata = parse_badging(run(aapt2, "dump", "badging", apk))
    signers = parse_signers(run(apksigner, "verify", "--print-certs", apk))
    metadata["requires_splits"] = requires_splits(run(aapt2, "dump", "xmltree", apk, "--file", "AndroidManifest.xml"))
    if sha256(apk) != before:
        raise PreparationError("APK changed during inspection.")
    return {"schema": 1, "status": "unverified_candidate", "sha256": before,
            "size": apk.stat().st_size, **metadata, "signer_sha256": signers}


def rejection_reasons(metadata, lock):
    target = lock["input"]
    reasons = []
    for key in ("package", "version_name"):
        if metadata[key] != target[key]:
            reasons.append(f"{key}: expected {target[key]}, found {metadata[key]}")
    if target["abi"] not in metadata["abis"]:
        reasons.append(f"APK does not contain required native ABI {target['abi']}")
    if metadata["split"]:
        reasons.append("A split APK cannot be used as a standalone patch input")
    if metadata["requires_splits"]:
        reasons.append("Base APK requires splits; a reviewed assembly step is needed before patching")
    if metadata["debuggable"]:
        reasons.append("Debuggable APK inputs are not supported")
    approved = any(
        entry.get("sha256") == metadata["sha256"]
        and entry.get("version_code") == metadata["version_code"]
        and sorted(entry.get("signer_sha256", [])) == metadata["signer_sha256"]
        for entry in target["approved_apks"]
    )
    if not approved:
        reasons.append("APK digest, version code, and signer are not in the reviewed input allowlist")
    return reasons


def resource_ids(text):
    required = ("tab_bar", "clips_tab", "feed_tab", "swipeable_tab_view_pager")
    result = {}
    for name in required:
        matches = re.findall(r"^\s*resource (0x[0-9a-fA-F]+) id/" + re.escape(name) + r"(?:\s|$)", text, re.M)
        if len(matches) != 1:
            raise PreparationError(f"Expected one id/{name} resource, found {len(matches)}.")
        result[name] = matches[0]
    return result


def dex_digests(apk):
    with zipfile.ZipFile(apk) as archive:
        names = [name for name in archive.namelist() if re.fullmatch(r"classes(?:[0-9]+)?\.dex", name)]
        if "classes.dex" not in names or len(set(names)) != len(names):
            raise PreparationError("APK has missing or duplicate DEX files.")
        digests = {}
        for name in sorted(names):
            with archive.open(name) as stream:
                digests[name] = hashlib.file_digest(stream, "sha256").hexdigest()
        return digests


def assemble_capture(lock, capture, destination, aapt2, apksigner, editor, java):
    """Verify the original signed files before producing an unsigned patch input."""
    capture, destination, editor = (Path(p).resolve() for p in (capture, destination, editor))
    target = lock["input"]
    if destination.exists() or destination.is_relative_to(capture):
        raise PreparationError("Assembly needs a fresh output directory outside the capture.")
    if sha256(editor) != lock["assembly_tool"]["sha256"]:
        raise PreparationError("APKEditor does not match the pinned checksum.")
    receipt = json.loads((capture / "capture.json").read_text())
    if receipt.get("schema") != 1 or not isinstance(receipt.get("files"), list):
        raise PreparationError("Invalid capture receipt.")
    entries = {}
    for entry in receipt["files"]:
        name = entry["file"]
        if not re.fullmatch(r"[A-Za-z0-9_.-]+\.apk", name) or name in entries:
            raise PreparationError("Invalid or duplicate captured APK filename.")
        entries[name] = entry["sha256"]
    if "base.apk" not in entries or len(entries) < 2:
        raise PreparationError("Expected a base APK and its captured splits.")

    def verify(item):
        name, expected_hash = item
        apk = modules / name
        shutil.copyfile(capture / name, apk)
        meta = inspect_apk(apk, aapt2, apksigner)
        if (meta["sha256"] != expected_hash or meta["package"] != target["package"]
                or meta["version_code"] != receipt.get("version_code") or meta["debuggable"]
                or meta["signer_sha256"] not in target["known_signer_sets"]
                or meta["version_name"] not in (target["version_name"], None)
                or bool(meta["split"]) != (name != "base.apk")):
            raise PreparationError(f"Captured APK failed provenance checks: {name}")
        if name == "base.apk" and (meta["version_name"] != target["version_name"]
                                   or target["abi"] not in meta["abis"]):
            raise PreparationError("Captured base APK does not match the target version and ABI.")
        return {"file": name, **meta}

    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destination.parent) as scratch:
        modules = Path(scratch) / "modules"
        modules.mkdir()
        with ThreadPoolExecutor(max_workers=2) as pool:
            inputs = list(pool.map(verify, sorted(entries.items())))
        if (len({tuple(apk["signer_sha256"]) for apk in inputs}) != 1
                or len({apk["split"] for apk in inputs}) != len(inputs)):
            raise PreparationError("Captured APKs have inconsistent signers or duplicate split IDs.")
        payload = Path(scratch) / "result"
        payload.mkdir()
        merged = payload / "instagram-unsigned.apk"
        log = run(java, "-Xmx4g", "-jar", editor, "m", "-i", modules, "-o", merged,
                  "-clean-meta", "-validate-modules", timeout=600, combine_output=True)
        (payload / "merge.log").write_text(log)
        meta = parse_badging(run(aapt2, "dump", "badging", merged))
        manifest = run(aapt2, "dump", "xmltree", merged, "--file", "AndroidManifest.xml")
        if (meta["package"] != target["package"] or meta["version_name"] != target["version_name"]
                or meta["version_code"] != receipt["version_code"] or target["abi"] not in meta["abis"]
                or meta["split"] or meta["debuggable"] or requires_splits(manifest)):
            raise PreparationError("Assembled APK has unexpected package metadata or still requires splits.")
        base = modules / "base.apk"
        base_dex = dex_digests(base)
        merged_dex = dex_digests(merged)
        if any(merged_dex.get(name) != digest for name, digest in base_dex.items()):
            raise PreparationError("Assembly changed or relocated base DEX files; re-audit before patching.")
        resources = resource_ids(run(aapt2, "dump", "resources", merged))
        if resources != resource_ids(run(aapt2, "dump", "resources", base)):
            raise PreparationError("Assembly changed required resource IDs; re-audit before patching.")
        result = {"schema": 1, "status": "assembled_unsigned", "inputs": inputs,
                  "assembly_tool_sha256": lock["assembly_tool"]["sha256"],
                  "preserved_base_dex_count": len(base_dex), "resource_ids": resources,
                  "output": {"file": merged.name, "sha256": sha256(merged), **meta}}
        write_json(payload / "assembly.json", result)
        payload.rename(destination)
    return result


def audit_hooks(lock, apk, aapt2, apksigner, jadx_jar, javac, java):
    jadx_jar = Path(jadx_jar).resolve()
    if sha256(jadx_jar) != lock["inspection_tools"]["jadx"]["jar_sha256"]:
        raise PreparationError("JADX/dexlib jar does not match the pinned checksum.")
    metadata = inspect_apk(apk, aapt2, apksigner)
    if metadata["package"] != lock["input"]["package"] or metadata["split"]:
        raise PreparationError("Hook discovery requires the original Instagram base APK.")
    ids = resource_ids(run(aapt2, "dump", "resources", Path(apk).resolve()))
    classes = ROOT / ".cache/audit-classes"
    classes.mkdir(parents=True, exist_ok=True)
    # Compile just the reviewed auditor; do not load downloaded plugin code or
    # execute Gradle/the upstream build script during static discovery.
    run(javac, "-cp", jadx_jar, "-d", classes, ROOT / "audit/HookAudit.java")
    result = json.loads(run(java, "-Xmx2g", "-cp", str(jadx_jar) + os.pathsep + str(classes),
                            "HookAudit", Path(apk).resolve(), ids["tab_bar"], accepted_codes=(0, 2)))
    if sha256(apk) != metadata["sha256"]:
        raise PreparationError("APK changed during hook discovery.")
    result["input"] = metadata
    result["input_rejections"] = rejection_reasons(metadata, lock)
    result["resource_ids"] = ids
    result["auditor_sha256"] = sha256(ROOT / "audit/HookAudit.java")
    result["dexlib_jar_sha256"] = sha256(jadx_jar)
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    source = sub.add_parser("bootstrap", help="Verify and extract pinned source; does not build")
    source.add_argument("--archive", type=Path, help="Use an existing archive instead of downloading")
    source.add_argument("--destination", type=Path, default=ROOT / ".cache/upstream")
    capture = sub.add_parser("capture-device", help="Copy installed Instagram APKs, never app data")
    capture.add_argument("--adb", default="adb")
    capture.add_argument("--serial")
    capture.add_argument("--destination", type=Path, default=ROOT / ".local/phone-input")
    assembly = sub.add_parser("assemble-capture", help="Reverify captured splits and assemble an unsigned APK")
    assembly.add_argument("capture", type=Path)
    assembly.add_argument("--destination", type=Path, required=True)
    assembly.add_argument("--aapt2", required=True)
    assembly.add_argument("--apksigner", required=True)
    assembly.add_argument("--apkeditor-jar", type=Path, required=True)
    assembly.add_argument("--java", default="java")
    for name in ("inspect-apk", "verify-input", "audit-hooks"):
        help_text = {"inspect-apk": "Read APK metadata", "verify-input": "Reject unreviewed inputs",
                     "audit-hooks": "Find unique static hook candidates; never approve or patch"}[name]
        inspect = sub.add_parser(name, help=help_text)
        inspect.add_argument("apk", type=Path)
        inspect.add_argument("--aapt2", required=True)
        inspect.add_argument("--apksigner", required=True)
        inspect.add_argument("--output", type=Path)
        if name == "audit-hooks":
            inspect.add_argument("--jadx-jar", type=Path, required=True)
            inspect.add_argument("--javac", default="javac")
            inspect.add_argument("--java", default="java")
    args = parser.parse_args()
    lock = json.loads(LOCK.read_text())
    try:
        if args.command == "bootstrap":
            if args.archive:
                result = bootstrap(lock, args.archive, args.destination)
            else:
                with tempfile.TemporaryDirectory() as scratch:
                    archive = Path(scratch) / "source.tar.gz"
                    with urllib.request.urlopen(lock["upstream"]["archive_url"], timeout=60) as response:
                        with archive.open("wb") as output:
                            shutil.copyfileobj(response, output)
                    result = bootstrap(lock, archive, args.destination)
        elif args.command == "capture-device":
            result = capture_device(lock, args.adb, args.serial, args.destination)
        elif args.command == "assemble-capture":
            result = assemble_capture(lock, args.capture, args.destination, args.aapt2,
                                      args.apksigner, args.apkeditor_jar, args.java)
        else:
            if args.command == "audit-hooks":
                result = audit_hooks(lock, args.apk, args.aapt2, args.apksigner,
                                     args.jadx_jar, args.javac, args.java)
            else:
                result = inspect_apk(args.apk, args.aapt2, args.apksigner)
            if args.command == "verify-input":
                result["rejections"] = rejection_reasons(result, lock)
                result["status"] = "rejected" if result["rejections"] else "approved_input_not_device_validated"
            if args.output:
                if args.output.resolve() in (args.apk.resolve(), LOCK.resolve()):
                    raise PreparationError("Output must not overwrite the APK or input lock.")
                write_json(args.output, result)
        print(json.dumps(result, indent=2, ensure_ascii=False))
        return 2 if result.get("rejections") or result.get("errors") else 0
    except (PreparationError, OSError, ValueError, tarfile.TarError, zipfile.BadZipFile) as exc:
        print(f"Preparation stopped: {exc}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
