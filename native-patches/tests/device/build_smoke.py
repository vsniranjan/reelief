#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Build an opt-in ART smoke test with synthetic types. Never reads or installs Instagram."""
import argparse
from pathlib import Path
import subprocess
import sys

ROOT = Path(__file__).resolve().parents[2]


def build(android_jar, destination):
    destination.mkdir(parents=True, exist_ok=False)
    classes, dex = destination / "classes", destination / "dex"
    classes.mkdir()
    dex.mkdir()
    definitions = {
        "com/instagram/common/session/UserSession": {"userId": "Ljava/lang/String;"},
        "com/instagram/feed/media/Media": {"A0C": "Ljava/lang/String;", "parent": "Ljava/lang/String;", "published": "Ljava/lang/Long;"},
        "X/00u4": {"A03": "Lcom/instagram/common/session/UserSession;", "A05": "LX/0Kel;"},
        "X/08Lb": {},
        "X/06eT": {"A00": "LX/0jtN;", "A02": "LX/0jtN;"},
        "X/06bG": {"A0d": "LX/0Kel;"},
        "X/06fC": {"items": "Ljava/util/List;"},
        "X/TestLazy": {"value": "Ljava/lang/Object;"},
        "X/014f": {"A00": "Lcom/instagram/common/session/UserSession;", "A01": "LX/0Kel;"},
        "X/06pO": {"A00": "Lcom/instagram/common/session/UserSession;"},
        "X/02AP": {"A0y": "Lcom/instagram/feed/media/Media;", "A1C": "Ljava/lang/String;", "A0v": "LX/09sq;", "A0w": "LX/05A8;"},
        "X/TestModule": {"name": "Ljava/lang/String;"},
    }
    stubs = []
    for name, fields in definitions.items():
        text = f".class public L{name};\n.super Ljava/lang/Object;\n"
        if name == "X/014f":
            text = text.replace(".super Ljava/lang/Object;", ".super LX/08Lb;")
        if name == "X/TestModule":
            text += ".implements LX/0Kel;\n"
        if name == "X/TestLazy":
            text += ".implements LX/0jtN;\n"
        for field, field_type in fields.items():
            text += f".field public {field}:{field_type}\n"
        text += """.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method
"""
        if name == "com/instagram/feed/media/Media":
            text += """.method public A6x()Ljava/lang/String;
    .locals 1
    iget-object v0, p0, Lcom/instagram/feed/media/Media;->parent:Ljava/lang/String;
    return-object v0
.end method
"""
        if name == "com/instagram/feed/media/Media":
            text += """.method public A6e()Ljava/lang/Long;
    .locals 1
    iget-object v0, p0, Lcom/instagram/feed/media/Media;->published:Ljava/lang/Long;
    return-object v0
.end method
"""
        if name == "X/TestModule":
            text += """.method public getModuleName()Ljava/lang/String;
    .locals 1
    iget-object v0, p0, LX/TestModule;->name:Ljava/lang/String;
    return-object v0
.end method
"""
        if name == "X/02AP":
            text += """.method public constructor <init>(LX/09sq;LX/05A8;Ljava/lang/String;)V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    iput-object p1, p0, LX/02AP;->A0v:LX/09sq;
    iput-object p2, p0, LX/02AP;->A0w:LX/05A8;
    iput-object p3, p0, LX/02AP;->A1C:Ljava/lang/String;
    return-void
.end method
"""
        extra = {
            "X/TestLazy": ("getValue", "Ljava/lang/Object;", "value"),
            "X/06fC": ("A1G", "Ljava/util/List;", "items"),
            "X/02AP": ("A0D", "Ljava/lang/String;", "A1C"),
        }
        if name in extra:
            method, result, field = extra[name]
            text += f""".method public {method}(){result}
    .locals 1
    iget-object v0, p0, L{name};->{field}:{result}
    return-object v0
.end method
"""
        if name == "X/014f":
            text = text.replace("invoke-direct {p0}, Ljava/lang/Object;-><init>()V", "invoke-direct {p0}, LX/08Lb;-><init>()V")
        path = destination / (name.replace("/", "_") + ".smali")
        path.write_text(text)
        stubs.append(path)
    end_types = {
        "Lazy": ".class public interface abstract LX/0jtN;\n.super Ljava/lang/Object;\n.method public abstract getValue()Ljava/lang/Object;\n.end method\n",
        "Content": ".class public interface abstract LX/09sq;\n.super Ljava/lang/Object;\n",
        "ModelBase": """.class public LX/08Cl;
.super Ljava/lang/Object;
.method public constructor <init>(Ljava/lang/String;)V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method
""",
        "ModelParent": ".class public LX/08Cj;\n.super LX/08Cl;\n",
        "Demarcator": """.class public LX/04GQ;
.super LX/08Cj;
.field public A0C:Ljava/lang/String;
.field public A0F:Ljava/lang/String;
.field public A0G:Ljava/lang/String;
""",
        "FeedType": """.class public LX/05A8;
.super Ljava/lang/Object;
.field public static A0I:LX/05A8;
.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    return-void
.end method
.method static constructor <clinit>()V
    .locals 1
    new-instance v0, LX/05A8;
    invoke-direct {v0}, LX/05A8;-><init>()V
    sput-object v0, LX/05A8;->A0I:LX/05A8;
    return-void
.end method
""",
        "DemarcatorContent": """.class public LX/0041;
.super Ljava/lang/Object;
.implements LX/09sq;
.field public A01:LX/04GQ;
.field public A02:LX/05A8;
.method public constructor <init>(LX/04GQ;LX/05A8;)V
    .locals 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V
    iput-object p1, p0, LX/0041;->A01:LX/04GQ;
    iput-object p2, p0, LX/0041;->A02:LX/05A8;
    return-void
.end method
""",
    }
    for name, source in end_types.items():
        path = destination / (name + ".smali")
        path.write_text(source)
        stubs.append(path)
    interface = destination / "Module.smali"
    interface.write_text(""".class public interface abstract LX/0Kel;
.super Ljava/lang/Object;
.method public abstract getModuleName()Ljava/lang/String;
.end method
""")
    stubs.append(interface)
    config = destination / "UpdateConfig.java"
    subprocess.run([sys.executable, str(ROOT / "prototype/update_config.py"), str(config)], check=True)
    morphe = ROOT / ".cache/tools/morphe-desktop-2.2.0-all.jar"
    subprocess.run(["javac", "--release", "8", "-cp", str(android_jar), "-d", str(classes),
                    str(ROOT / "prototype/SeenPostHistory.java"), str(ROOT / "prototype/SeenPosts.java"),
                    str(ROOT / "prototype/ReeliefPreferences.java"), str(ROOT / "prototype/ReelPause.java"),
                    str(config), str(ROOT / "prototype/MenuUi.java"), str(ROOT / "prototype/Updates.java"),
                    str(ROOT / "prototype/UpdatePolicy.java"),
                    str(ROOT / "tests/device/SeenPostsDeviceTest.java")], check=True)
    subprocess.run(["jar", "--create", "--file", str(destination / "test-classes.jar"), "-C", str(classes), "."], check=True)
    subprocess.run(["java", "-cp", str(morphe), str(ROOT / "prototype/AssembleExtension.java"),
                    str(destination / "stubs.dex"), str(ROOT / "prototype/SeenPosts457.smali"),
                    *map(str, stubs)], check=True)
    subprocess.run([str(ROOT / ".cache/tools/android/android-37.0/d8"), "--min-api", "28", "--lib", str(android_jar),
                    "--output", str(dex), str(destination / "test-classes.jar"), str(destination / "stubs.dex")], check=True)
    subprocess.run(["jar", "--create", "--file", str(destination / "seen-smoke.jar"), "-C", str(dex), "."], check=True)
    print(destination / "seen-smoke.jar")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--android-jar", type=Path, required=True)
    parser.add_argument("--destination", type=Path, required=True)
    args = parser.parse_args()
    try:
        build(args.android_jar.resolve(), args.destination.resolve())
    except (OSError, subprocess.CalledProcessError) as error:
        print(f"Device test build failed: {error}", file=sys.stderr)
        sys.exit(1)
