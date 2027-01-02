#!/usr/bin/env python3
"""Photographs the sample of Morytania's village in the real game (NeoForge 26.1.2): shoot.py [a] [b:1,4] [scout]. See README.md.

Wires MorytaniaVillagePreview into the QA harness and lends the mod the boards of blocks.py, runs it, copies the pictures to build/look-test/morytania-village/ and takes the wiring out
again, also after a failure. It refuses to start if one of the files it wires has changes.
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
TESTS, LIST, DISPLAY = WIRED = [QA / "QaTests.java", ROOT / "qa/tests.json", ROOT / "qa/runner/display.py"]
MAIN = ROOT / "neoforge/src/main/java/io/github/ike2117/wildycraft/neoforge"
MOD, PROTOTYPE = MAIN / "WildycraftNeoForge.java", MAIN / "prototype"
WIRED.append(MOD)
ASSETS = ROOT / "common/src/main/resources/assets/wildycraft"
CODE = QA / "MorytaniaVillagePreview.java"
OUT = ROOT / "build/look-test/morytania-village"
# Real pictures of Canifis from the OSRS Wiki. They are Jagex's, so they stay outside the repository.
REFERENCES = Path("/tmp/canifis-refs")
JAVA = str(Path(os.environ["JAVA_HOME"]) / "bin/java") if "JAVA_HOME" in os.environ else "java"
SCOUTED = 6
STYLES = ("a", "b")


def sheets():
    """Puts pictures beside each other and beside the real town, wherever all of them are there."""
    from common import COMPARE
    for name, row in COMPARE.items():
        found = []
        for label, file in row:
            file, at, part = file.partition("@")
            found += [label, str((REFERENCES if file.startswith("canifis") else OUT) / (file + ".png")) + at + part]
        if all(Path(f.partition("@")[0]).exists() for f in found[1::2]):
            subprocess.run([JAVA, str(HERE / "code/SideBySide.java"), str(OUT / ("compare_%s.png" % name))] + found, check=True)


def wire(shots, kept):
    """Adds a test for each design, which `shots` gives the pictures of."""
    shutil.copy(HERE / "code" / CODE.name, CODE)
    tests, lines = json.loads(kept[LIST]), ""
    for name, pictures in shots.items():
        tests["tests"].append({"id": "morytania." + name, "screenshots": pictures})
        call = "MorytaniaVillagePreview::scout" if name == "scout" else 'q -> MorytaniaVillagePreview.shoot(q, "%s")' % name
        lines += '        tests.put("morytania.%s", %s);\n' % (name, call)
    LIST.write_text(json.dumps(tests, indent=2) + "\n")
    source = kept[TESTS]
    end = source.rindex("\n", 0, source.index("return", source.rindex("tests.put("))) + 1
    TESTS.write_text(source[:end] + lines + source[end:])
    DISPLAY.write_text(kept[DISPLAY].replace("1280x720x24", "1920x1080x24"))


def chosen(path, numbers):
    """Leaves only the numbered pictures in a list, or all without numbers, and gives their names."""
    lines = [l for l in path.read_text().splitlines(True)
             if not (l.startswith("shot ") and numbers) or l.split()[1].split("_")[1] in numbers.split(",")]
    path.write_text("".join(lines))
    return [l.split()[1] + ".png" for l in lines if l.startswith("shot ")]


def lend(builds, kept):
    """Gives the mod the boards made for the sample."""
    PROTOTYPE.mkdir()
    shutil.copy(HERE / "code/MorytaniaVillageBlocks.java", PROTOTYPE)
    shutil.copytree(builds / "assets", ASSETS, dirs_exist_ok=True)
    first = "        WildycraftMod.init();\n"
    MOD.write_text(kept[MOD].replace(first, first + "        io.github.ike2117.wildycraft.neoforge.prototype.MorytaniaVillageBlocks.register();\n", 1))


def take_back(kept):
    CODE.unlink(missing_ok=True)
    shutil.rmtree(PROTOTYPE, ignore_errors=True)
    for f in [f for d in ("blockstates", "models/block", "textures/block") for f in (ASSETS / d).glob("morytania_proto_*")]:
        f.unlink()
    for f, text in kept.items():
        f.write_text(text)


def main():
    wanted = dict(each.partition(":")[::2] for each in sys.argv[1:] or ["b"])
    sys.path.insert(0, str(HERE))
    builds = OUT / "builds"
    kinds = [name for name in wanted if name in STYLES]
    # Whatever else has a list of blocks in the folder, such as an older state of the sample, is photographed as it is.
    if any(name not in STYLES + ("scout",) and not (builds / (name + ".txt")).exists() for name in wanted):
        sys.exit("choose from a and b, some of their pictures such as a:1,4, and scout")
    subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(builds)] + (kinds or ["b"]), check=True)
    shots = {name: ["scout_%d.png" % i for i in range(1, SCOUTED + 1)] if name == "scout" else chosen(builds / (name + ".txt"), numbers)
             for name, numbers in wanted.items()}
    dirty = subprocess.run(["git", "status", "--porcelain", "--"] + [str(f) for f in WIRED + [CODE, PROTOTYPE]], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout
    if dirty:
        sys.exit("commit or undo these first:\n" + dirty)
    kept = {f: f.read_text() for f in WIRED}
    try:
        wire(shots, kept)
        lend(builds, kept)
        command = [str(ROOT / "qa/run"), "--quick", "--target", "neoforge:26.1.2", "--suite", "morytania"]
        code = subprocess.run(command, cwd=ROOT, env={**os.environ, "MORYTANIA_VILLAGE_DIR": str(builds)}).returncode
    finally:
        take_back(kept)
    if code == 2:
        return code
    last = max((ROOT / "build/qa/runs").iterdir(), key=lambda p: p.name) / "neoforge-26.1.2"
    results = last / "results.jsonl"
    if not results.exists():
        return code or 1
    text = results.read_text()
    for line in text.splitlines():
        if any(w in line for w in ("floor at", "cannot", "scout")):
            print(line[:12000])
    for f in (last / "screenshots").glob("*.png"):
        shutil.copy(f, OUT / f.name)
    sheets()
    return code or int("cannot stay:" in text)


if __name__ == "__main__":
    sys.exit(main())
