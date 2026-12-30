#!/usr/bin/env python3
"""Photographs the prototypes in the real game (NeoForge 26.1.2). See README.md.

Wires WildernessLandmarksPreview into the QA harness, runs it, copies the pictures to build/look-test/wilderness-landmarks/ and takes
the wiring out again, also after a failure. It refuses to start if one of the files it wires has changes.
"""
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
QA = ROOT / "common/src/qa/java/io/github/ike2117/wildycraft/qa"
WIRED = [QA / "QaTests.java", ROOT / "qa/tests.json", ROOT / "qa/runner/display.py"]
CODE = QA / "WildernessLandmarksPreview.java"
OUT = ROOT / "build/look-test/wilderness-landmarks"
BUILDS = ("oa", "ob", "oc", "wa", "wb", "wc", "v1", "v2")
CHOICES = BUILDS + ("scout",)


def main():
    wanted = [b for a in sys.argv[1:] or BUILDS for b in (("v1", "v2") if a == "v" else (a,))]
    # "ob4" is only the fourth picture of ob.
    only = {}
    for each in wanted:
        name, number = (each, "") if each in CHOICES else (each[:-1], each[-1:])
        if name not in CHOICES or not (number == "" or number.isdigit()):
            sys.exit("choose from " + " ".join(CHOICES) + ", or one picture such as ob4")
        only.setdefault(name, []).append(number)
    wanted = list(only)
    builds = OUT / "builds"
    subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(builds)], check=True)
    for name, numbers in only.items():
        if name != "scout" and "" not in numbers:
            path = builds / (name + ".txt")
            path.write_text("".join(l for l in path.read_text().splitlines(True)
                                    if not l.startswith("shot ") or l.split()[1].split("_")[1] in numbers))
    dirty = subprocess.run(["git", "status", "--porcelain", "--"] + [str(f) for f in WIRED + [CODE]], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout
    if dirty:
        sys.exit("commit or undo these first:\n" + dirty)
    kept = {f: f.read_text() for f in WIRED}
    try:
        shutil.copy(HERE / "code" / CODE.name, CODE)
        tests, line = json.loads(kept[WIRED[1]]), ""
        for name in wanted:
            shots = [] if name == "scout" else [
                l.split()[1] + ".png" for l in (builds / (name + ".txt")).read_text().splitlines() if l.startswith("shot ")]
            tests["tests"].append({"id": "landmarks." + name, "screenshots": shots})
            line += '        tests.put("landmarks.%s", WildernessLandmarksPreview::%s);\n' % (name, name)
        WIRED[1].write_text(json.dumps(tests, indent=2) + "\n")
        source = kept[WIRED[0]]
        end = source.rindex("\n", 0, source.index("return", source.rindex("tests.put("))) + 1
        WIRED[0].write_text(source[:end] + line + source[end:])
        WIRED[2].write_text(kept[WIRED[2]].replace("1280x720x24", "1920x1080x24"))
        command = [str(ROOT / "qa/run"), "--quick", "--target", "neoforge:26.1.2", "--suite", "landmarks"]
        code = subprocess.run(command, cwd=ROOT, env={**os.environ, "WILDERNESS_LANDMARKS_DIR": str(builds)}).returncode
    finally:
        CODE.unlink(missing_ok=True)
        for f, text in kept.items():
            f.write_text(text)
    if code == 2:
        return code
    OUT.mkdir(parents=True, exist_ok=True)
    last = max((ROOT / "build/qa/runs").iterdir(), key=lambda p: p.name) / "neoforge-26.1.2"
    for l in (last / "results.jsonl").read_text().splitlines():
        if "cannot stay:" in l:
            code = 1
        if "floor at" in l or "of them" in l or "cannot" in l or "scout " in l:
            print(l[:4000])
    for f in (last / "screenshots").glob("*.png"):
        shutil.copy(f, OUT / f.name)
    return code


if __name__ == "__main__":
    sys.exit(main())
