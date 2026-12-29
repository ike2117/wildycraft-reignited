#!/usr/bin/env python3
"""Stands in for a dev client or headless server launched from a spec. FAKE_MODE picks the behaviour under test."""
import json
import os
import signal
import sys
import time

sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pngmaker import png_bytes  # noqa: E402

CLIENT_NOISE = """\
[17:12:41] [main/INFO] (mixin) SpongePowered MIXIN Subsystem Version=0.8.7
[17:12:45] [Render thread/ERROR] (Minecraft) Error while loading the narrator
com.mojang.text2speech.Narrator$InitializeException: Failed to load library flite
\tat net.minecraft.client.GameNarrator.<init>(GameNarrator.java:19) ~[minecraft.jar:?]
[17:12:45] [Render thread/ERROR] (Minecraft) Failed to verify authentication
[17:12:47] [Render thread/WARN] (Minecraft) Missing sound for event: minecraft:item.goat_horn.play
[17:12:47] [Render thread/INFO] (Minecraft) Created: 1024x1024x%(mip)s minecraft:textures/atlas/blocks.png-atlas
[17:35:09] [Render thread/ERROR] (Minecraft) ########## GL ERROR ##########
[17:35:09] [Render thread/ERROR] (Minecraft) @ Render
[17:35:09] [Render thread/ERROR] (Minecraft) 65547: X11: Standard cursor shape unavailable
"""

SERVER_NOISE = """\
[17:12:41] [main/INFO] (mixin) SpongePowered MIXIN Subsystem Version=0.8.7
[17:12:45] [Server thread/INFO] (Minecraft) Preparing level "world"
[17:12:47] [Server thread/INFO] (Minecraft) Done (0.500s)! For help, type "help"
"""

mode = os.environ.get("FAKE_MODE", "ok")
if mode == "ignore_term":
    signal.signal(signal.SIGTERM, signal.SIG_IGN)
arg = sys.argv[1] if len(sys.argv) > 1 else ""
if not arg.startswith("-Dwildycraft.qa.spec="):
    sys.exit("fake_java: spec property must come right after java, got %r" % arg)
is_server = "-Dwildycraft.qa.side=server" in sys.argv[1:]
work_threads = next((a.split("=", 1)[1] for a in sys.argv[1:] if a.startswith("-Dwildycraft.qa.work_threads=")), None)
spec = json.load(open(arg.split("=", 1)[1]))
game, out, token = spec["game_dir"], spec["output_dir"], spec["run_token"]
shots_dir = spec.get("screenshot_dir", os.path.join(out, "screenshots"))

problems = []
if os.getcwd() != game:
    problems.append("cwd %s != game_dir" % os.getcwd())
if os.environ.get("QA_GAME") != game:
    problems.append("@QA_GAME_DIR@ not replaced in env")
if is_server:
    eula = os.path.join(game, "eula.txt")
    if not os.path.isfile(eula) or "eula=true" not in open(eula, encoding="utf-8").read():
        problems.append("eula.txt missing or not accepted")
    if not os.path.isfile(os.path.join(game, "server.properties")):
        problems.append("server.properties missing")
    if "-Dwildycraft.qa.runtime=QaServerRuntime" not in sys.argv[1:]:
        problems.append("missing QaServerRuntime property")
else:
    if "--gameDir" not in sys.argv or sys.argv[sys.argv.index("--gameDir") + 1] != game:
        problems.append("@QA_GAME_DIR@ not replaced")
    if not os.path.isfile(os.path.join(game, "options.txt")):
        problems.append("options.txt missing")
if problems:
    sys.exit("fake_java: " + "; ".join(problems))

with open(os.path.join(out, "fake.pid"), "w") as f:
    f.write(str(os.getpid()))
with open(os.path.join(out, "fake-env.json"), "w") as f:
    env_dump = {k: os.environ.get(k) for k in ("DISPLAY", "XAUTHORITY", "WAYLAND_DISPLAY", "LP_NUM_THREADS")}
    env_dump["work_threads"] = work_threads
    env_dump["side"] = "server" if is_server else "client"
    json.dump(env_dump, f)

if is_server:
    print(SERVER_NOISE, flush=True)
    if mode == "bad_log":
        print("[17:40:00] [Server thread/WARN] (wildycraft) Server config warning")
        print("[17:40:00] [Worker-Main-2/ERROR] (Minecraft) Couldn't parse data file wildycraft:recipes/x.json")
    os.makedirs(os.path.join(game, "world"), exist_ok=True)
    open(os.path.join(game, "world", "level.dat"), "wb").write(b"x" * 1000)
else:
    print(CLIENT_NOISE % {"mip": "0" if mode == "bad_log" else "4"}, flush=True)
    if mode == "bad_log":
        print("[17:40:00] [Render thread/WARN] (Minecraft) Unable to load model: 'wildycraft:item/rune_hoe'")
        print("[17:40:00] [Worker-Main-2/ERROR] (Minecraft) Couldn't parse data file wildycraft:recipes/x.json")
    os.makedirs(os.path.join(game, "saves", "qa-world"), exist_ok=True)
    open(os.path.join(game, "saves", "qa-world", "level.dat"), "wb").write(b"x" * 1000)

has_picture_tests = "picture_tests" in spec
all_pictures = bool(spec.get("pictures")) and mode != "no_pictures"
picture_tests = set(spec.get("picture_tests", [])) if mode != "no_pictures" else set()
manifest_shots = {}
for t in json.load(open(os.environ["FAKE_MANIFEST"]))["tests"]:
    tid = t["id"]
    use_pics = (tid in picture_tests) if has_picture_tests else all_pictures
    manifest_shots[tid] = list(t.get("screenshots", [])) + (list(t.get("pictures", [])) if use_pics else [])

log = open(os.path.join(out, "results.jsonl"), "a", encoding="utf-8")


def emit(**rec):
    rec.setdefault("run_token", token)
    log.write(json.dumps(rec) + "\n")
    log.flush()


if mode == "hang_startup":
    time.sleep(3600)
if mode == "aborted_suite":
    emit(type="SUITE_COMPLETE", passed=False)
    sys.exit(1)
tests = list(spec["tests"])
if mode == "missing_test":
    tests = tests[:-1]
if mode == "wrong_order":
    tests = tests[::-1]
all_ok = True
for i, tid in enumerate(tests):
    emit(type="TEST_START", run_token="0" * 32 if mode == "stale" else token, id=tid)
    if mode in ("hang", "ignore_term") and i == 1:
        time.sleep(3600)
    if mode == "crash" and i == 1:
        thread = "Server thread" if is_server else "Render thread"
        print("Exception in thread \"%s\" java.lang.IllegalStateException: boom" % thread, flush=True)
        os._exit(1)
    for name in manifest_shots.get(tid, []):
        data = png_bytes(blank=(mode == "blank_png"))
        if mode == "truncated_png":
            data = data[:-20]
        if mode != "missing_png":
            os.makedirs(shots_dir, exist_ok=True)
            open(os.path.join(shots_dir, name), "wb").write(data)
    passed = not (mode in ("fail_test", "exit_zero_fail") and i == 0) and not (spec["inject_failure"] and mode != "ignore_inject" and i == 0)
    all_ok &= passed
    rec = dict(type="TEST_RESULT", run_token="0" * 32 if mode == "stale" else token, id=tid,
               passed=passed, detail="ok" if passed else "expected 2 durability, got 1", duration_ms=5 + i)
    if mode == "malformed" and i == 0:
        rec["passed"], rec["duration_ms"] = "true", 1.5
    emit(**rec)
    if mode == "duplicate" and i == 0:
        emit(**rec)
    time.sleep(0.05)
if mode == "fatal":
    emit(type="FATAL", detail="server thread died" if is_server else "render thread died")
    sys.exit(1)
if mode != "no_complete":
    emit(type="SUITE_COMPLETE", run_token="0" * 32 if mode == "stale" else token, passed=all_ok)
if mode == "linger":
    time.sleep(3600)
sys.exit(3 if mode == "exit_nonzero" else (0 if all_ok or mode == "exit_zero_fail" else 1))
