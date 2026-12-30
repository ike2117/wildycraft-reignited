#!/usr/bin/env python3
"""Photographs the bridge prototypes in the real game (NeoForge 26.1.2), beside the castle that the world generates. See README.md.

Wires LumbridgeBridgePreview into the QA harness, builds once, plays each design in a client
of its own, copies the pictures to build/look-test/lumbridge-bridge/ and
takes the wiring out again, also after a failure. It refuses to start if one of the files it wires has changes.
"""
import argparse
import json
import os
import shutil
import subprocess
import sys
import threading
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
QA = ROOT / "common/src/qa/java/io/github/ike2117/wildycraft/qa"
TESTS, MANIFEST, SUITE = WIRED = [QA / "QaTests.java", ROOT / "qa/tests.json", QA / "QaSuite.java"]
CODE = QA / "LumbridgeBridgePreview.java"
OUT = ROOT / "build/look-test/lumbridge-bridge"
TARGET = "neoforge:26.1.2"
sys.path.insert(0, str(ROOT / "qa"))
from runner import cli, client, display, gradle, procs  # noqa: E402


def swap(text, old, new):
    if text.count(old) != 1:
        sys.exit("no longer once in the harness: " + old)
    return text.replace(old, new)


def prepare(seed, designs, only, long):
    """Writes the lists of one world and says what tests there are: (id, method, seed, folder, screenshots)."""
    folder = OUT / "builds" / str(seed)
    folder.mkdir(parents=True, exist_ok=True)
    if designs[0] in ("scout", "widths"):
        return [("bridge.%s%d" % (designs[0], seed), designs[0], seed, folder, [])]
    subprocess.run([sys.executable, "-B", str(HERE / "generate.py"), str(folder), str(seed)] + (["long"] if long else []) + designs, check=True)
    tests = []
    for name in designs:
        path = folder / (name + ".txt")
        lines = [l for l in path.read_text().splitlines(True) if not l.startswith("shot ") or any(o in l.split()[1] for o in only.split(","))]
        path.write_text("".join(lines))
        tests.append(("bridge.%s%d" % (name, seed), name, seed, folder, [l.split()[1] + ".png" for l in lines if l.startswith("shot ")]))
    return tests


def wire(tests, kept):
    manifest = json.loads(kept[MANIFEST])
    manifest["tests"] += [{"id": t[0], "screenshots": t[4]} for t in tests]
    MANIFEST.write_text(json.dumps(manifest, indent=2) + "\n")
    source = kept[TESTS]
    end = source.rindex("\n", 0, source.index("return", source.rindex("tests.put("))) + 1
    TESTS.write_text(source[:end] + "".join('        tests.put("%s", LumbridgeBridgePreview::%s);\n' % t[:2] for t in tests) + source[end:])
    text = swap(kept[SUITE], "WORLD, 42L)", "WORLD, Long.parseLong(System.getenv(\"LUMBRIDGE_BRIDGE_SEED\")))")
    SUITE.write_text(swap(text, "TEST_LIMIT_NANOS = 110_", "TEST_LIMIT_NANOS = 580_"))


def play(tests):
    """One build, and then a client for each design, as many at a time as the harness itself would allow on this machine."""
    display.SCREEN = "1920x1080x24"
    run_dir = ROOT / "build/qa/runs" / (time.strftime("%Y%m%d-%H%M%S-") + "bridge")
    (run_dir / "specs").mkdir(parents=True)
    code, failed, tail = gradle.run(gradle.command(ROOT, run_dir, [TARGET], static=False, packaged=False, daemon=True, sides=("client",)),
                                    ROOT, run_dir / "gradle.log", print)
    if code:
        print("\n".join(tail[-30:]))
        return code
    spec = json.loads((run_dir / "specs" / gradle.spec_filename(TARGET, "client")).read_text())
    jobs = min(len(tests), max(1, (os.cpu_count() or 2) // 3), cli.fitting_jobs())
    threads = max(1, min(4, (os.cpu_count() or 2) // jobs))
    xvfb = display.find_xvfb() if display.needs_xvfb() else None
    stop = threading.Event()
    cfg = client.Settings(600, 1200, False, False, False, xvfb, stop, print, work_threads=threads, lp_threads=threads)

    def one(test):
        folder = run_dir / test[0]
        folder.mkdir()
        mine = dict(spec, env=dict(spec.get("env", {}), LUMBRIDGE_BRIDGE_DIR=str(test[3]), LUMBRIDGE_BRIDGE_SEED=str(test[2])))
        (folder / "spec.json").write_text(json.dumps(mine))
        entry = {"id": test[0], "screenshots": test[4]}
        rec = client.run_target(TARGET, [entry], folder, folder / "spec.json", cfg, known_shots=set(test[4]))
        for f in (folder / cli.target_slug(TARGET) / "screenshots").glob("bridge-*.png"):
            shutil.copy(f, OUT / f.name)
        return "%s: %s in %s s %s %s" % (test[0], rec["status"], rec["duration_s"], [t.get("detail") for t in rec["tests"]], rec["issues"][:3]), rec["passed"]

    previous = procs.install_signal_handlers()
    try:
        with ThreadPoolExecutor(jobs) as pool:
            results = list(pool.map(one, tests))
    except KeyboardInterrupt:
        stop.set()
        procs.stop_all()
        raise
    finally:
        procs.restore_signal_handlers(previous)
    for text, _ in results:
        print(text)
    return 0 if all(passed for _, passed in results) else 1


def main():
    p = argparse.ArgumentParser()
    p.add_argument("designs", nargs="*", default=["d"], help="a, b, c, d, dock, rack, pole, angler, scout (the land of a world) or widths (the river of 400 worlds), each with @ and seeds if not --seed")
    p.add_argument("--seed", default="2", help="one or more, with commas")
    p.add_argument("--only", default="", help="only pictures with one of these in their name, with commas")
    p.add_argument("--long", action="store_true", help="only the long view, as for a second world")
    args = p.parse_args()
    dirty = subprocess.run(["git", "status", "--porcelain", "--"] + [str(f) for f in WIRED + [CODE]], cwd=ROOT,
                           capture_output=True, text=True, check=True).stdout
    if dirty:
        sys.exit("commit or undo these first:\n" + dirty)
    worlds = {}
    for design in args.designs:
        name, _, seeds = design.partition("@")
        for seed in (seeds or args.seed).split(","):
            worlds.setdefault(int(seed), []).append(name)
    tests = [t for seed, names in worlds.items() for t in prepare(seed, names, args.only, args.long)]
    kept = {f: f.read_text() for f in WIRED}
    try:
        shutil.copy(HERE / "code" / CODE.name, CODE)
        wire(tests, kept)
        return play(tests)
    finally:
        CODE.unlink(missing_ok=True)
        for f, text in kept.items():
            f.write_text(text)


if __name__ == "__main__":
    sys.exit(main())
