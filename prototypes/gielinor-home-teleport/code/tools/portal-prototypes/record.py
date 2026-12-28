#!/usr/bin/env python3
"""Records the throwaway portal prototypes: builds the QA launch spec, runs one client per clip and makes a GIF and an MP4 of each.

  JAVA_HOME=... FFMPEG=... python3 tools/portal-prototypes/record.py [--out DIR] [--jobs N] [--no-build] 1A 2B ...
"""
import argparse, os, shutil, subprocess, sys, threading, time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "qa"))
from runner import client, display  # noqa: E402

TARGET = "neoforge:26.1.2"
display.SCREEN = "1280x720x24"


def record(clip, base, spec):
    run = base / clip
    if run.exists():  # a client that is still closing may write to its old folder
        old = base / ("old-%s-%d" % (clip, time.time()))
        run.rename(old)
        shutil.rmtree(old, ignore_errors=True)
    run.mkdir(parents=True)
    cfg = client.Settings(2400, 2700, False, False, True, display.find_xvfb(), threading.Event(), lambda s: print(s, flush=True))
    rec = client.run_target(TARGET, [{"id": "portal." + clip, "screenshots": []}], run, spec, cfg)
    test = rec["tests"][0]
    print(clip, test["status"], test["detail"][:400], [i for i in rec["issues"]][:3], rec["duration_s"], flush=True)
    return clip, run / rec["dir"]


def main():
    p = argparse.ArgumentParser()
    p.add_argument("clips", nargs="+")
    p.add_argument("--out", type=Path, default=ROOT / "build/portal-prototypes")
    p.add_argument("--jobs", type=int, default=3)
    p.add_argument("--no-build", action="store_true")
    a = p.parse_args()
    spec = ROOT / "build/qa/specs/neoforge-26.1.2.json"
    if not a.no_build:
        subprocess.run([str(ROOT / "gradlew"), "-q", "qaPrepare", "-PqaTargets=" + TARGET], cwd=ROOT, check=True)
    import json
    s = json.loads(spec.read_text())
    s["command"] += ["--width", "1280", "--height", "720"]
    mine = spec.with_name("portal.json")
    mine.write_text(json.dumps(s))
    os.environ["PORTAL_PROTO"] = "1"
    a.out.mkdir(parents=True, exist_ok=True)
    with ThreadPoolExecutor(a.jobs) as pool:
        def one(clip):
            clip, folder = record(clip, ROOT / "build/portal-runs", mine)
            if (folder / "frames").is_dir():
                import encode
                encode.make(clip, folder, a.out)
        list(pool.map(one, a.clips))


if __name__ == "__main__":
    sys.path.insert(0, str(Path(__file__).parent))
    main()
