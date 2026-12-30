#!/usr/bin/env python3
"""Photographs the prototypes in the real game (NeoForge 26.1.2). See README.md.

Wires WildernessLandmarksPreview into the QA harness, runs it, copies the pictures to build/look-test/wilderness-landmarks/ and takes
the wiring out again, also after a failure. It refuses to start if one of the files it wires has changes.
"""
import hashlib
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
CLIENT = MAIN / "client/WildycraftNeoForgeClient.java"
WIRED = [QA / "QaTests.java", ROOT / "qa/tests.json", ROOT / "qa/runner/display.py", MOD, CLIENT]
CODE = QA / "WildernessLandmarksPreview.java"
# The second round's blocks. Everything in LENT is new to the mod, and goes away again after the run.
PROTOTYPE = MAIN / "prototype"
ASSETS = ROOT / "common/src/main/resources/assets/wildycraft"
LENT = [CODE, PROTOTYPE, ASSETS / "models/block/landmark", ASSETS / "textures/block/landmark"]
OUT = ROOT / "build/look-test/wilderness-landmarks"
FIRST = ("oa", "ob", "oc", "wa", "wb", "wc", "v1", "v2")
SECOND = ("oa1", "oa2", "oa3", "wa2")
THIRD = ("od1", "od1v", "od2", "od3", "wa3")
FOURTH = ("od4", "od5", "od6")
FIFTH = ("od7", "od7b", "od8a", "od8b", "od8c")
BUILDS = FIRST + SECOND + THIRD + FOURTH + FIFTH
CHOICES = BUILDS + ("scout",)


def lend(builds):
    """Gives the mod the blocks of the second round."""
    PROTOTYPE.mkdir()
    for f in ("LandmarkBlocks.java", "LandmarkHeartRenderer.java"):
        shutil.copy(HERE / "code" / f, PROTOTYPE / f)
    shutil.copytree(builds / "assets", ASSETS, dirs_exist_ok=True, ignore=shutil.ignore_patterns("landmark_blocks.txt"))
    states = ASSETS / "blockstates/landmark_heart.json"
    states.write_text(json.dumps({"variants": {"": {"model": "wildycraft:block/landmark/gloom"}}}))
    text = MOD.read_text()
    MOD.write_text(text.replace("        WildycraftMod.init();", "        WildycraftMod.init();\n"
                                "        io.github.ike2117.wildycraft.neoforge.prototype.LandmarkBlocks.register();", 1))
    text, first = CLIENT.read_text(), "        ConfigScreenCompat.register(container);\n"
    CLIENT.write_text(text.replace(first, first + "        modEventBus.addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) ->\n"
                                   "                event.registerBlockEntityRenderer(io.github.ike2117.wildycraft.neoforge.prototype.LandmarkBlocks.HEART_ENTITY.get(),\n"
                                   "                        io.github.ike2117.wildycraft.neoforge.prototype.LandmarkHeartRenderer::new));\n", 1))


def take_back(kept):
    for f in LENT + list((ASSETS / "blockstates").glob("landmark_*.json")):
        shutil.rmtree(f) if f.is_dir() else f.unlink(missing_ok=True)
    for f, text in kept.items():
        f.write_text(text)


def main():
    still = "--still" in sys.argv
    wanted = [b for a in [a for a in sys.argv[1:] if a != "--still"] or BUILDS for b in (("v1", "v2") if a == "v" else (a,))]
    # "ob4" is only the fourth picture of ob.
    only = {}
    for each in wanted:
        name, _, number = each.partition(":") if each not in CHOICES else (each, "", "")
        if name not in CHOICES and not number:
            name, number = each[:-1], each[-1:]
        if name not in CHOICES or not (number == "" or number.isdigit()):
            sys.exit("choose from " + " ".join(CHOICES) + ", or one picture such as ob4 or oa1:4")
        only.setdefault(name, []).append(number)
    wanted = list(only)
    builds = OUT / "builds"
    # The shapes take a while, so they are only made again after a change.
    names = [w for w in wanted if w != "scout"]
    state = hashlib.sha256(repr(names).encode() + b"".join(f.read_bytes() for f in sorted(HERE.glob("*.py")) if f != Path(__file__).resolve())).hexdigest()
    stamp = builds / "stamp"
    if only != {n: [""] for n in wanted} or not stamp.exists() or stamp.read_text() != state:
        stamp.unlink(missing_ok=True)
        subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(builds)] + names, check=True)
        if only == {n: [""] for n in wanted}:
            stamp.write_text(state)
    for name, numbers in only.items():
        if name != "scout" and "" not in numbers:
            path = builds / (name + ".txt")
            path.write_text("".join(l for l in path.read_text().splitlines(True)
                                    if not l.startswith(("shot ", "clip ")) or l.startswith("shot ") and l.split()[1].split("_")[1] in numbers))
        if still and name in SECOND + THIRD + FOURTH + FIFTH:
            path = builds / (name + ".txt")
            path.write_text("".join(l for l in path.read_text().splitlines(True) if not l.startswith("clip ")))
            stamp.unlink(missing_ok=True)
    dirty = subprocess.run(["git", "status", "--porcelain", "--"] + [str(f) for f in WIRED + LENT], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout
    if dirty:
        sys.exit("commit or undo these first:\n" + dirty)
    kept = {f: f.read_text() for f in WIRED}
    try:
        shutil.copy(HERE / "code" / CODE.name, CODE)
        if set(wanted) & set(SECOND + THIRD + FOURTH + FIFTH):
            lend(builds)
        tests, line = json.loads(kept[WIRED[1]]), ""
        for name in wanted:
            lines = [] if name == "scout" else [l.split() for l in (builds / (name + ".txt")).read_text().splitlines()]
            shots = [l[1] + ".png" for l in lines if l[0] == "shot"]
            shots += ["%s_%03d.png" % (l[1], i) for l in lines if l[0] == "clip" for i in range(int(l[9]))]
            tests["tests"].append({"id": "landmarks." + name, "screenshots": shots})
            line += '        tests.put("landmarks.%s", %s);\n' % (name, "WildernessLandmarksPreview::" + name if name in FIRST + ("scout",)
                                                                       else 'q -> WildernessLandmarksPreview.shoot(q, "%s")' % name)
        WIRED[1].write_text(json.dumps(tests, indent=2) + "\n")
        source = kept[WIRED[0]]
        end = source.rindex("\n", 0, source.index("return", source.rindex("tests.put("))) + 1
        WIRED[0].write_text(source[:end] + line + source[end:])
        WIRED[2].write_text(kept[WIRED[2]].replace("1280x720x24", "1920x1080x24"))
        command = [str(ROOT / "qa/run"), "--quick", "--target", "neoforge:26.1.2", "--suite", "landmarks"]
        code = subprocess.run(command, cwd=ROOT, env={**os.environ, "WILDERNESS_LANDMARKS_DIR": str(builds)}).returncode
    finally:
        take_back(kept)
    if code == 2:
        return code
    OUT.mkdir(parents=True, exist_ok=True)
    last = max((ROOT / "build/qa/runs").iterdir(), key=lambda p: p.name) / "neoforge-26.1.2"
    if not (last / "results.jsonl").exists():
        return code or 1
    for l in (last / "results.jsonl").read_text().splitlines():
        if "cannot stay:" in l:
            code = 1
        if "floor at" in l or "of them" in l or "cannot" in l or "scout " in l:
            print(l[:4000])
    for f in (last / "screenshots").glob("*.png"):
        folder = OUT / "frames" if "_clip_" in f.name else OUT
        folder.mkdir(exist_ok=True)
        shutil.copy(f, folder / f.name)
    clips = {f.name.rsplit("_", 1)[0] for f in (last / "screenshots").glob("*_clip_*.png")}
    java = Path(os.environ["JAVA_HOME"]) / "bin/java" if "JAVA_HOME" in os.environ else "java"
    running = [subprocess.Popen([str(java), str(HERE / "code/MakeGif.java"), str(OUT / (c + ".gif"))]
                                + [str(OUT / "frames" / f.name) for f in sorted((last / "screenshots").glob(c + "_*.png"))]) for c in sorted(clips)]
    return max([code] + [abs(r.wait()) for r in running])


if __name__ == "__main__":
    sys.exit(main())
