#!/usr/bin/env python3
"""Photographs the prototypes in the real game (NeoForge 26.1.2). See README.md.

Wires GielinorVillagePreview and the new blocks into the mod and the QA harness, runs it, copies the pictures to
build/look-test/gielinor-village/ and takes the wiring out again, also after a failure. It refuses to start if one of the files it
wires has changes.
"""
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

from blocks import FRAMES

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
QA = ROOT / "common/src/qa/java/io/github/ike2117/wildycraft/qa"
MAIN = ROOT / "neoforge/src/main/java/io/github/ike2117/wildycraft/neoforge"
MOD = MAIN / "WildycraftNeoForge.java"
WIRED = [QA / "QaTests.java", ROOT / "qa/tests.json", ROOT / "qa/runner/display.py", MOD]
CODE = QA / "GielinorVillagePreview.java"
PROTOTYPE = MAIN / "prototype"
ASSETS = ROOT / "common/src/main/resources/assets/wildycraft"
# Everything in LENT is new to the mod, and goes away again after the run.
LENT = [CODE, PROTOTYPE, ASSETS / "models/block/village", ASSETS / "textures/block/village"]
OUT = ROOT / "build/look-test/gielinor-village"
CHOICES = tuple(FRAMES) + ("blocks", "scout")
JAVA = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"


def lend(builds):
    """Gives the mod the new blocks."""
    PROTOTYPE.mkdir()
    shutil.copy(HERE / "code/VillageBlocks.java", PROTOTYPE / "VillageBlocks.java")
    shutil.copytree(builds / "assets", ASSETS, dirs_exist_ok=True)
    text, first = MOD.read_text(), "        WildycraftMod.init();\n"
    MOD.write_text(text.replace(first, first + "        io.github.ike2117.wildycraft.neoforge.prototype.VillageBlocks.register();\n", 1))


def take_back(kept):
    for f in LENT + list((ASSETS / "blockstates").glob("village_*.json")):
        shutil.rmtree(f) if f.is_dir() else f.unlink(missing_ok=True)
    for f, text in kept.items():
        f.write_text(text)


def sheets(taken):
    """Puts the candidates side by side, and round 1 beside each of them."""
    for wood in FRAMES:
        for f in sorted(OUT.glob(wood + "_*.png")) if wood in taken else ():
            number = f.name[len(wood) + 1:]
            old = OUT / "round1" / ("c_" + number)
            if old.exists():
                sheet("before_after_%s_%s" % (wood, number), {"Round 1": old, "Round 2, " + wood: f})
            row = {w.capitalize(): OUT / ("%s_%s" % (w, number)) for w in FRAMES}
            if all(each.exists() for each in row.values()):
                sheet("woods_" + number, row)


def sheet(name, pictures):
    subprocess.run([JAVA, str(HERE / "code/Compare.java"), str(OUT / name)] + [str(a) for pair in pictures.items() for a in pair], check=True)


def main():
    # "oak4" is only the fourth picture of oak.
    only = {}
    for each in sys.argv[1:] or list(CHOICES[:-1]):
        name = each.rstrip("0123456789")
        number = each[len(name):]
        if name not in CHOICES:
            sys.exit("choose from " + " ".join(CHOICES) + ", or one picture such as oak4")
        only.setdefault(name, []).append(number)
    builds = OUT / "builds"
    if set(only) != {"scout"}:
        subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(builds)], check=True)
    shots = {}
    for name, numbers in only.items():
        if name == "scout":
            shots[name] = []
            continue
        path = builds / (name + ".txt")
        lines = [l for l in path.read_text().splitlines(True) if not l.startswith("shot ") or "" in numbers or l.split()[1].split("_")[1] in numbers]
        path.write_text("".join(lines))
        shots[name] = [l.split()[1] + ".png" for l in lines if l.startswith("shot ")]
    dirty = subprocess.run(["git", "status", "--porcelain", "--"] + [str(f) for f in WIRED + LENT], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout
    if dirty:
        sys.exit("commit or undo these first:\n" + dirty)
    kept = {f: f.read_text() for f in WIRED}
    try:
        shutil.copy(HERE / "code" / CODE.name, CODE)
        if set(only) != {"scout"}:
            lend(builds)
        tests, line = json.loads(kept[WIRED[1]]), ""
        for name in only:
            tests["tests"].append({"id": "village." + name, "screenshots": shots[name]})
            line += '        tests.put("village.%s", %s);\n' % (
                name, "GielinorVillagePreview::scout" if name == "scout" else 'q -> GielinorVillagePreview.shoot(q, "%s")' % name)
        WIRED[1].write_text(json.dumps(tests, indent=2) + "\n")
        source = kept[WIRED[0]]
        end = source.rindex("\n", 0, source.index("return", source.rindex("tests.put("))) + 1
        WIRED[0].write_text(source[:end] + line + source[end:])
        WIRED[2].write_text(kept[WIRED[2]].replace("1280x720x24", "1920x1080x24"))
        command = [str(ROOT / "qa/run"), "--quick", "--target", "neoforge:26.1.2", "--suite", "village"]
        code = subprocess.run(command, cwd=ROOT, env={**os.environ, "GIELINOR_VILLAGE_DIR": str(builds)}).returncode
    finally:
        take_back(kept)
    if code == 2:
        return code
    OUT.mkdir(parents=True, exist_ok=True)
    last = max((ROOT / "build/qa/runs").iterdir(), key=lambda p: p.name) / "neoforge-26.1.2"
    if not (last / "results.jsonl").exists():
        return code or 1
    text = (last / "results.jsonl").read_text()
    for l in text.splitlines():
        if any(w in l for w in ("floor at", "cannot", "scout", "altar")):
            print(l[:12000])
    if "cannot stay:" in text:
        code = code or 1
    for f in (last / "screenshots").glob("*.png"):
        shutil.copy(f, OUT / f.name)
    sheets(set(only))
    return code


if __name__ == "__main__":
    sys.exit(main())
