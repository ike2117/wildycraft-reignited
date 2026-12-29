#!/usr/bin/env python3
"""Stands in for ./gradlew: records its argv and exports launch specs that point at fake_java.py.

Behaviour comes from $FAKE_QA_STATE/config.json:
  {"modes": {"forge:1.20.1": "ok", ...}, "server_modes": {...}, "exit": 0,
   "no_spec": [...], "no_server_spec": [...], "bad_spec": [...], "bad_server_spec": [...],
   "packaged": {"forge:1.20.1": "ok" | "fail" | "none" | "foreign" | "lying", ...}}
"""
import json
import os
import sys

state = os.environ["FAKE_QA_STATE"]
if "--stop" in sys.argv[1:]:
    with open(os.path.join(state, "gradle-stopped"), "w") as f:
        f.write("1\n")
    sys.exit(0)

cfg = json.load(open(os.path.join(state, "config.json")))
with open(os.path.join(state, "gradle-argv.json"), "w") as f:
    json.dump(sys.argv[1:], f)
if cfg.get("sleep"):
    import time
    with open(os.path.join(state, "gradle.pid"), "w") as f:
        f.write(str(os.getpid()))
    time.sleep(cfg["sleep"])
props = dict(a[2:].split("=", 1) for a in sys.argv[1:] if a.startswith("-P"))
sides = [s.strip() for s in props.get("qaSides", "client").split(",") if s.strip()]
java = os.path.join(os.path.dirname(os.path.abspath(__file__)), "fake_java.py")
other_woods = os.environ.get("ORG_GRADLE_PROJECT_qaOtherWoods", "").strip() or "none"
print("> Task :qaPrepare")
for target in props["qaTargets"].split(","):
    if "client" in sides and target not in cfg.get("no_spec", []):
        spec = {
            "target": target if target not in cfg.get("bad_spec", []) else "forge:9.9",
            "command": [java, "-Xmx64m", "-Dwildycraft.qa.other_woods=" + other_woods,
                        "--gameDir", "@QA_GAME_DIR@", "fake.Main"],
            "env": {
                "FAKE_MODE": cfg.get("modes", {}).get(target, "ok"),
                "QA_GAME": "@QA_GAME_DIR@",
                "FAKE_QA_STATE": state,
                "FAKE_MANIFEST": os.path.abspath("qa/tests.json"),
            },
        }
        if cfg.get("host_display"):
            spec["env"].update(DISPLAY=":0", XAUTHORITY="/host/cookie", WAYLAND_DISPLAY="wayland-0")
        with open(os.path.join(props["qaSpecDir"], target.replace(":", "-") + ".json"), "w") as f:
            json.dump(spec, f)
    if "server" in sides and target not in cfg.get("no_spec", []) and target not in cfg.get("no_server_spec", []):
        bad = target in cfg.get("bad_spec", []) or target in cfg.get("bad_server_spec", [])
        mode = cfg.get("server_modes", {}).get(target, cfg.get("modes", {}).get(target, "ok"))
        spec = {
            "target": "forge:9.9" if bad else target,
            "command": [java, "-Xmx64m", "-Dwildycraft.qa.other_woods=" + other_woods, "fake.ServerMain"],
            "env": {
                "FAKE_MODE": mode,
                "QA_GAME": "@QA_GAME_DIR@",
                "FAKE_QA_STATE": state,
                "FAKE_MANIFEST": os.path.abspath("qa/tests.json"),
            },
        }
        if cfg.get("host_display"):
            spec["env"].update(DISPLAY=":0", XAUTHORITY="/host/cookie", WAYLAND_DISPLAY="wayland-0")
        with open(os.path.join(props["qaSpecDir"], target.replace(":", "-") + "-server.json"), "w") as f:
            json.dump(spec, f)
for task in sys.argv[1:] if "qaPackagedOutput" in props else []:
    if not task.endswith(":qaPackaged"):
        continue
    target = task[1:-len(":qaPackaged")]
    mode = cfg.get("packaged", {}).get(target, "ok")
    if mode == "none":
        continue
    out = os.path.join(props["qaPackagedOutput"], target.replace(":", "-"))
    os.makedirs(out)
    good = mode in ("ok", "foreign")
    checks = [{"name": "production server", "passed": True, "detail": "exit=0"},
              {"name": "mixins", "passed": good, "detail": "" if good else "PlayerMixin missing"}]
    with open(os.path.join(out, "result.json"), "w") as f:
        json.dump({"target": "forge:9.9" if mode == "foreign" else target, "passed": good or mode == "lying",
                   "checks": checks}, f)
for task in cfg.get("failed_tasks", []):
    print("> Task %s FAILED" % task)
sys.exit(cfg.get("exit", 0))
