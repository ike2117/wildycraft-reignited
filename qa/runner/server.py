"""Launch one headless dev server from its exported spec, watch it, and validate its results."""
from __future__ import annotations

import json
import os
import secrets
import subprocess
import time

from . import client, logscan, procs, results
from .manifest import target_slug

DISPOSABLE = ("world", ".architectury-transformer")

SERVER_PROPERTIES = {
    "level-seed": "2548",
    "level-type": r"minecraft\:flat",
    # The flat overworld gets no structures; Gielinor has its own.
    "generator-settings": '{"biome":"minecraft:plains","structure_overrides":[],"layers":[{"block":"minecraft:bedrock","height":1},'
                          '{"block":"minecraft:dirt","height":2},{"block":"minecraft:grass_block","height":1}]}',
    "server-ip": "127.0.0.1",
    "server-port": "0",
    "online-mode": "false",
    "enable-status": "false",
    "generate-structures": "true",
    "view-distance": "4",
    "simulation-distance": "4",
    "spawn-monsters": "false",
    "spawn-animals": "false",
    "spawn-npcs": "true",  # 1.20.1 and 1.21.1 remove every villager that ticks without it
    "difficulty": "peaceful",
    "max-tick-time": "-1",
    "pause-when-empty-seconds": "-1",
    "sync-chunk-writes": "false",
    "motd": "Wildycraft QA Server",
}


def write_server_files(game_dir):
    """Write EULA, headless flat-world server.properties, and scythe config into game_dir."""
    (game_dir / "eula.txt").write_text("eula=true\n", encoding="utf-8")
    text = "".join("%s=%s\n" % kv for kv in SERVER_PROPERTIES.items())
    (game_dir / "server.properties").write_text(text, encoding="utf-8")
    client.write_scythe_settings(game_dir)


def server_env(base: dict) -> dict:
    """Headless server environment: strip any display variables inherited from the host."""
    env = dict(base)
    for var in ("DISPLAY", "WAYLAND_DISPLAY", "XAUTHORITY"):
        env.pop(var, None)
    env.setdefault("ALSOFT_DRIVERS", "null")
    return env


def run_target(target, tests, run_dir, spec_path, cfg, *, inject_failure=None, exhaustive=None,
               work_threads=None, known_shots=None):
    """Run one target's server-side tests on a headless dedicated server. Never raises for expected failures."""
    slug = target_slug(target)
    out = run_dir / slug
    shared_shots = out / "screenshots"
    server_out = out / "server"
    game = server_out / "game"
    out.mkdir(exist_ok=True)
    shared_shots.mkdir(exist_ok=True)
    server_out.mkdir()
    game.mkdir()

    expected = [t["id"] for t in tests]
    inject = cfg.inject_failure if inject_failure is None else inject_failure
    exh = cfg.exhaustive if exhaustive is None else exhaustive
    w_threads = cfg.work_threads if work_threads is None else work_threads
    picture_tests = [t["id"] for t in tests if t.get("pictures_enabled", cfg.pictures)]
    rec = {
        "target": target,
        "dir": slug,
        "status": "error",
        "passed": False,
        "exit_code": None,
        "duration_s": None,
        "startup_s": None,
        "log": "%s/server/server.log" % slug,
        "server_log": "%s/server/server.log" % slug,
        "results": "%s/server/results.jsonl" % slug,
        "issues": [],
        "tests": [],
    }
    token = secrets.token_hex(16)
    spec = {
        "target": target,
        "run_token": token,
        "tests": expected,
        "realtime": cfg.realtime,
        "pictures": cfg.pictures,
        "picture_tests": picture_tests,
        "exhaustive": exh,
        "game_dir": str(game),
        "output_dir": str(server_out),
        "screenshot_dir": str(shared_shots),
        "inject_failure": inject,
    }
    run_spec = server_out / "server-run-spec.json"
    run_spec.write_text(json.dumps(spec, indent=2) + "\n", encoding="utf-8")
    write_server_files(game)

    try:
        argv, spec_env = client.load_spec(spec_path, target)
    except ValueError as e:
        rec["issues"].append(str(e))
        return client.finish_record(rec, tests, shared_shots, game,
                                    {t: {"status": "not run", "detail": "", "duration_ms": None} for t in expected},
                                    {}, client.Pictures(tests, shared_shots),
                                    known_shots=known_shots, disposable=DISPOSABLE)

    argv = [a.replace(client.PLACEHOLDER, str(game)) for a in argv]
    jvm_props = [
        "-Dwildycraft.qa.spec=%s" % run_spec,
        "-Dwildycraft.qa.side=server",
        "-Dwildycraft.qa.runtime=QaServerRuntime",
    ]
    if w_threads is not None and w_threads >= 1:
        jvm_props.append("-Dwildycraft.qa.work_threads=%d" % w_threads)
    argv[1:1] = jvm_props
    if "nogui" not in argv:
        argv.append("nogui")
    extra_env = {k: v.replace(client.PLACEHOLDER, str(game)) for k, v in spec_env.items()}

    started = time.monotonic()
    observed = {}
    pictures = client.Pictures(tests, shared_shots)
    try:
        exit_code, timed_out = _launch(target, argv, extra_env, game, server_out,
                                       token, cfg, rec, observed, pictures, started)
    finally:
        pictures.close()
    rec["exit_code"] = exit_code
    rec["duration_s"] = round(time.monotonic() - started, 1)

    status, complete, issues = results.validate(server_out / "results.jsonl", token, expected, label="server")
    if timed_out:
        rec["issues"].append(timed_out)
        issues = [i for i in issues if not i.startswith("no SUITE_COMPLETE")]
        for st in status.values():
            if st["status"] == "started":
                st.update(status="timeout", detail=st["detail"] or timed_out)
    rec["issues"].extend(issues)
    failures = any(st["status"] == "failed" for st in status.values()) or complete is False
    if exit_code is not None and not timed_out:
        if exit_code != 0 and not failures:
            rec["issues"].append(
                "server was killed by signal %d" % -exit_code if exit_code < 0
                else "server exited with code %d" % exit_code)
        elif exit_code == 0 and failures:
            rec["issues"].append("server exited with code 0 although tests failed")
    if exit_code is not None:
        rec["issues"].extend(logscan.scan_file(server_out / "server.log", client.other_mods(argv),
                                               require_atlas=False))
    rec["issues"].extend(client.crash_files(game, run_dir))
    for st in status.values():
        if st["status"] == "missing":
            st["status"] = "not run"
        elif st["status"] == "started":
            st["status"] = "incomplete"
    if inject and not any(s["status"] == "failed" for s in status.values()):
        rec["issues"].append("--inject-failure was requested but no test reported a failure")
    return client.finish_record(rec, tests, shared_shots, game, status, observed, pictures,
                                known_shots=known_shots, disposable=DISPOSABLE)


def _launch(target, argv, extra_env, game, server_out, token, cfg, rec, observed, pictures, started):
    """Run the headless server until it exits or a watchdog fires. Returns (exit_code, timeout_message)."""
    label = "%s/server" % target_slug(target)
    env = server_env({**os.environ, **extra_env})
    (server_out / "launch.json").write_text(json.dumps(
        {"argv": argv, "env_overrides": extra_env, "cwd": str(game), "side": "server"},
        indent=2) + "\n", encoding="utf-8")
    tail = results.Tail(server_out / "results.jsonl")
    with open(server_out / "server.log", "wb") as log:
        try:
            proc = procs.start(argv, cwd=game, env=env, stdout=log, stderr=subprocess.STDOUT)
        except OSError as e:
            rec["issues"].append("cannot launch %s: %s" % (argv[0], e))
            return None, None
        cfg.say("[%s] launched (headless server)" % label)
        return client.watch_process(proc, label, "server", tail, token, cfg, rec, observed, pictures, started)
