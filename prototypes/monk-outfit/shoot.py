#!/usr/bin/env python3
"""Photographs the outfits in the real game. See README.md.

shoot.py [a b c d] [--all]: these options, on 26.1.2 or on all three versions at once. Wires MonkOutfitPreview into the QA harness for one run,
copies the pictures to build/look-test/monk-outfit/<version>/ and takes the wiring out again, also after a failure. It refuses to start
if one of the files it wires has changes.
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
CODE = QA / "MonkOutfitPreview.java"
OUT = ROOT / "build/look-test/monk-outfit"
TARGETS = ("neoforge:26.1.2", "neoforge:1.21.1", "forge:1.20.1")
SHOTS = ("lineup", "close", "back", "zombie", "biomes", "church")


NAMES = {"a": "A  Hooded brown habit, gold cord", "b": "B  Monastery brother: tonsure, red sash, gold star",
         "c": "C  Blue cape and cream stole over biome clothes", "d": "D  Hooded wool habit, brown scapular, Prayer Book"}
VIEWS = {"lineup": "vanilla Cleric, then the Monk: front, three-quarter, side, back", "close": "close", "back": "close, from behind",
         "zombie": "zombie Cleric, then the zombie Monk", "biomes": "desert Cleric, then the Monk: desert, snow, swamp, savanna",
         "church": "at the Gilded altar of a village church"}
JAVA = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"


def sheet(name, columns, top, high, pictures):
    """pictures: label, version, option and view of each."""
    files = [(label, OUT / version / ("monk-%s-%s.png" % (option, view))) for label, version, option, view in pictures]
    if all(f.exists() for _, f in files):
        subprocess.run([JAVA, str(HERE / "code/Sheet.java"), str(OUT / (name + ".png")), str(columns), str(top), str(high)]
                       + [str(a) for pair in files for a in pair], check=True)


def sheets():
    sheet("options", 2, 200, 720, [(NAMES[o], "26.1.2", o, "lineup") for o in NAMES])
    sheet("zombies", 2, 160, 760, [(NAMES[o] + " (zombie)", "26.1.2", o, "zombie") for o in NAMES])
    for o in NAMES:
        sheet("option-" + o, 1, 160, 860, [(o.upper() + "  " + VIEWS[v], "26.1.2", o, v) for v in SHOTS])
        sheet("versions-" + o, 1, 200, 720, [(o.upper() + "  Minecraft " + t.split(":")[1], t.split(":")[1], o, "lineup") for t in TARGETS])


def main():
    options = [a for a in sys.argv[1:] if a in "abcd"] or list("abcd")
    targets = TARGETS if "--all" in sys.argv else TARGETS[:1]
    packs = OUT / "packs"
    subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(packs)], check=True)
    dirty = subprocess.run(["git", "status", "--porcelain", "--"] + [str(f) for f in WIRED + [CODE]], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout
    if dirty:
        sys.exit("commit or undo these first:\n" + dirty)
    kept = {f: f.read_text() for f in WIRED}
    runs = ROOT / "build/qa/runs"
    before = set(runs.iterdir()) if runs.exists() else set()
    try:
        shutil.copy(HERE / "code" / CODE.name, CODE)
        tests, line = json.loads(kept[WIRED[1]]), ""
        for name in options:
            tests["tests"].append({"id": "monkoutfit." + name, "screenshots": ["monk-%s-%s.png" % (name, shot) for shot in SHOTS]})
            line += '        tests.put("monkoutfit.%s", q -> MonkOutfitPreview.shoot(q, "%s"));\n' % (name, name)
        WIRED[1].write_text(json.dumps(tests, indent=2) + "\n")
        source = kept[WIRED[0]]
        end = source.rindex("\n", 0, source.index("return tests;")) + 1
        WIRED[0].write_text(source[:end] + line + source[end:])
        WIRED[2].write_text(kept[WIRED[2]].replace("1280x720x24", "1920x1080x24"))
        command = [str(ROOT / "qa/run"), "--quick", "--suite", "monkoutfit"] + [a for t in targets for a in ("--target", t)]
        code = subprocess.run(command, cwd=ROOT, env={**os.environ, "MONK_OUTFITS": str(packs)}).returncode
    finally:
        CODE.unlink(missing_ok=True)
        for f, text in kept.items():
            f.write_text(text)
    for run in set(runs.iterdir()) - before:
        for target in targets:
            to = OUT / target.split(":")[1]
            to.mkdir(parents=True, exist_ok=True)
            for f in (run / target.replace(":", "-") / "screenshots").glob("*.png"):
                shutil.copy(f, to / f.name)
    sheets()
    return code


if __name__ == "__main__":
    sys.exit(main())
