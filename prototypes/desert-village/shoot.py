#!/usr/bin/env python3
"""Photographs the prototypes of the desert village in the real game (NeoForge 26.1.2). See README.md.

Wires DesertVillagePreview and the new blocks into the mod and the QA harness, runs it, copies the pictures to
build/look-test/desert-village/ and takes the wiring out again, also after a failure. It refuses to start if one of the files it
wires has changes.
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
MAIN = ROOT / "neoforge/src/main/java/io/github/ike2117/wildycraft/neoforge"
MOD = MAIN / "WildycraftNeoForge.java"
WIRED = [QA / "QaTests.java", ROOT / "qa/tests.json", ROOT / "qa/runner/display.py", MOD]
CODE = QA / "DesertVillagePreview.java"
PROTOTYPE = MAIN / "prototype"
ASSETS = ROOT / "common/src/main/resources/assets/wildycraft"
# Everything in LENT is new to the mod, and goes away again after the run.
LENT = [CODE, PROTOTYPE, ASSETS / "models/block/desert_village", ASSETS / "textures/block/desert_village"]
OUT = ROOT / "build/look-test/desert-village"
NAMES = {"a": "A: Al Kharid, palm", "b": "B: mud-brick kasbah, acacia", "c": "C: white colonnade, mangrove"}
CHOICES = ("a", "b", "c", "vanilla", "blocks", "aa", "ab", "ac", "full", "awninga", "awningb", "awningc", "scout")
# The village as it ships, each with one kind of awning. See AWNINGS in tools/gielinor/desert_drawing.py.
AWNINGS = ("awninga", "awningb", "awningc")
COMPARE = ROOT / "prototypes/gielinor-village/code/Compare.java"
JAVA = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"


def lend(builds):
    """Gives the mod the new blocks."""
    PROTOTYPE.mkdir()
    shutil.copy(HERE / "code/DesertVillageBlocks.java", PROTOTYPE / "DesertVillageBlocks.java")
    shutil.copytree(builds / "assets", ASSETS, dirs_exist_ok=True)
    text, first = MOD.read_text(), "        WildycraftMod.init();\n"
    MOD.write_text(text.replace(first, first + "        io.github.ike2117.wildycraft.neoforge.prototype.DesertVillageBlocks.register();\n", 1))


def take_back(kept):
    for f in LENT + list((ASSETS / "blockstates").glob("desert_proto_*.json")):
        shutil.rmtree(f) if f.is_dir() else f.unlink(missing_ok=True)
    for f, text in kept.items():
        f.write_text(text)


def sheets():
    """Puts the designs side by side, and vanilla's village beside each of them."""
    for f in sorted(OUT.glob("a_*.png")):
        row = {label: OUT / (name + f.name[1:]) for name, label in NAMES.items()}
        if all(each.exists() for each in row.values()):
            sheet("compare" + f.name[1:], row)
            old = OUT / ("vanilla" + f.name[1:])
            if old.exists():
                sheet("vs_vanilla" + f.name[1:], {"Vanilla's desert village": old, **row})


def sheet(name, pictures):
    subprocess.run([JAVA, str(COMPARE), str(OUT / name)] + [str(a) for pair in pictures.items() for a in pair], check=True)


def finish():
    """The pictures of the whole village get their names on them and a folder of their own, and those of the back sides and rooms another."""
    sys.path.insert(0, str(HERE))
    from full import LABELS
    for kind in AWNINGS:
        for f in sorted(OUT.glob(kind + "_*.png")):
            to = OUT / "awnings" / kind / (f.stem.removeprefix(kind + "_") + ".png")
            to.parent.mkdir(parents=True, exist_ok=True)
            f.replace(to)
    for f in sorted(OUT.glob("full_*.png")):
        name = f.stem.removeprefix("full_")
        to = OUT / "full" / (name + ".png") if name in LABELS else OUT / "full/more" / (name + ".png")
        to.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run([JAVA, str(HERE / "code/Label.java"), str(f), str(to), LABELS.get(name, name.replace("_", " "))], check=True)
        f.unlink()


def main():
    # "a4" is only the fourth picture of a, and "full:7,x6" are two of full.
    only = {}
    for each in sys.argv[1:] or list(CHOICES[:5]):
        name, _, numbers = each.partition(":")
        if not numbers:
            name = each.rstrip("0123456789")
            numbers = each[len(name):]
        if name not in CHOICES:
            sys.exit("choose from " + " ".join(CHOICES) + ", or one picture such as a4")
        only.setdefault(name, []).extend(numbers.split(","))
    builds = OUT / "builds"
    if set(only) != {"scout"}:
        subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(builds)] + [n for n in only if n != "scout"], check=True)
    shots = {}
    for name, numbers in only.items():
        if name == "scout":
            shots[name] = ["scout_%d.png" % i for i in range(1, 6)]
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
        # The village as it ships has nothing that the mod lacks.
        if set(only) - {"scout", "full", *AWNINGS}:
            lend(builds)
        tests, line = json.loads(kept[WIRED[1]]), ""
        for name in only:
            tests["tests"].append({"id": "desert." + name, "screenshots": shots[name]})
            line += '        tests.put("desert.%s", %s);\n' % (
                name, "DesertVillagePreview::scout" if name == "scout" else 'q -> DesertVillagePreview.shoot(q, "%s")' % name)
        WIRED[1].write_text(json.dumps(tests, indent=2) + "\n")
        source = kept[WIRED[0]]
        end = source.rindex("\n", 0, source.index("return", source.rindex("tests.put("))) + 1
        WIRED[0].write_text(source[:end] + line + source[end:])
        WIRED[2].write_text(kept[WIRED[2]].replace("1280x720x24", "1920x1080x24"))
        command = [str(ROOT / "qa/run"), "--quick", "--target", "neoforge:26.1.2", "--suite", "desert"]
        code = subprocess.run(command, cwd=ROOT, env={**os.environ, "DESERT_VILLAGE_DIR": str(builds)}).returncode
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
    sheets()
    finish()
    return code


if __name__ == "__main__":
    sys.exit(main())
