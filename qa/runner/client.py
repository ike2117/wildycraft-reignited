"""Launch one dev client from its exported spec, watch it, and validate everything it produced."""
from __future__ import annotations

import json
import os
import secrets
import shutil
import subprocess
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from . import display, logscan, png, procs, results
from .manifest import target_slug

PLACEHOLDER = "@QA_GAME_DIR@"
STARTUP_TIMEOUT = 240.0   # launch -> first record (cold JIT + resource load on llvmpipe)
EXIT_GRACE = 60.0         # SUITE_COMPLETE -> process exit
STOP_GRACE = 15.0         # SIGTERM -> SIGKILL
DISPOSABLE = ("saves", ".architectury-transformer")

OPTIONS = {
    "onboardAccessibility": "false", "pauseOnLostFocus": "false", "renderDistance": "2",
    "simulationDistance": "5", "maxFps": "30", "enableVsync": "false", "guiScale": "2",
    "mipmapLevels": "4", "soundCategory_master": "0.0", "tutorialStep": "none",
    "narrator": "0", "showAutosaveIndicator": "false", "fullscreen": "false",
}


# In lockstep the runtime paces the frames itself (QaClock), and nothing may slow them down by the wall clock.
LOCKSTEP_OPTIONS = {"maxFps": "260", "inactivityFpsLimit": "\"minimized\""}

OTHER_WOODS = "-Dwildycraft.qa.other_woods="


class Settings:
    def __init__(self, test_timeout, target_timeout, inject_failure, realtime, pictures, xvfb, stop_event, say,
                 *, exhaustive=False, work_threads=None, lp_threads=None):
        self.test_timeout, self.target_timeout = test_timeout, target_timeout
        self.inject_failure, self.realtime, self.xvfb = inject_failure, realtime, xvfb
        self.pictures, self.stop_event, self.say = pictures, stop_event, say
        self.exhaustive, self.work_threads, self.lp_threads = exhaustive, work_threads, lp_threads


class Pictures:
    """Judges a client's screenshots as soon as the test that took them is over, and once more at the end if one has changed since."""

    def __init__(self, tests, folder):
        self.names = {t["id"]: t["screenshots"] for t in tests}
        self.folder, self.early = folder, {}
        # One thread, as this must not take the time of the clients.
        self.pool = ThreadPoolExecutor(max_workers=1)

    def finished(self, test_id):
        for name in self.names.get(test_id, []):
            self.early[name] = self.pool.submit(self._judge, name)

    def judge(self, name):
        """(width, height, problem) of the file as it is now, after the client has ended."""
        early = self.early.get(name)
        if early is not None and early.exception() is None:
            file, verdict = early.result()
            if file is not None and file == self._file(name):
                return verdict
        return self._judge(name)[1]

    def close(self):
        self.pool.shutdown(wait=True)

    def _judge(self, name):
        file = self._file(name)
        return file, (0, 0, "missing") if file is None else png.check_png(self.folder / name)

    def _file(self, name):
        """What tells one state of a file from another, or None without one."""
        path = self.folder / name
        if not path.is_file():
            return None
        stat = path.stat()
        return stat.st_ino, stat.st_size, stat.st_mtime_ns


def other_mods(argv):
    """Which mods -PqaOtherWoods has added to a client: none, planks, compat or waystones. The last property wins, as in Java."""
    return next((a[len(OTHER_WOODS):] for a in reversed(argv) if a.startswith(OTHER_WOODS)), "none")


def load_spec(path, target):
    """Validate an exported launch spec; returns (argv, env) or raises ValueError."""
    if not path.is_file():
        raise ValueError("no launch spec at %s (qaPrepare did not export it; see gradle.log)" % path)
    try:
        spec = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as e:
        raise ValueError("launch spec %s is unreadable: %s" % (path.name, e))
    if not isinstance(spec, dict) or spec.get("target") != target:
        raise ValueError("launch spec %s is for %r, expected %s" % (
            path.name, spec.get("target") if isinstance(spec, dict) else None, target))
    argv, env = spec.get("command"), spec.get("env", {})
    if not isinstance(argv, list) or not argv or not all(isinstance(a, str) and a for a in argv):
        raise ValueError("launch spec %s: command must be a non-empty list of strings" % path.name)
    if not isinstance(env, dict) or not all(isinstance(k, str) and isinstance(v, str)
                                            for k, v in env.items()):
        raise ValueError("launch spec %s: env must map strings to strings" % path.name)
    java = Path(argv[0])
    if not java.is_absolute() or not java.is_file() or not os.access(java, os.X_OK):
        raise ValueError("launch spec %s: java %s is not an executable absolute path"
                         % (path.name, argv[0]))
    return argv, env


def write_options(game_dir, realtime):
    options = OPTIONS if realtime else {**OPTIONS, **LOCKSTEP_OPTIONS}
    text = "".join("%s:%s\n" % kv for kv in options.items())
    (game_dir / "options.txt").write_text(text, encoding="utf-8")
    write_scythe_settings(game_dir)


def write_scythe_settings(game_dir):
    """The gameplay tests expect exact damage for a scythe of 40, not the mod's default."""
    folder = game_dir / "config" / "wildycraft"
    folder.mkdir(parents=True, exist_ok=True)
    (folder / "scythe.json").write_text('{"attackDamage": 40}\n', encoding="utf-8")


def run_target(target, tests, run_dir, spec_path, cfg, *, inject_failure=None, exhaustive=None,
               work_threads=None, lp_threads=None, known_shots=None):
    """Run one target's client tests and return its summary record. Never raises for expected failures."""
    slug = target_slug(target)
    out = run_dir / slug
    game, shots = out / "game", out / "screenshots"
    out.mkdir(exist_ok=True)
    shots.mkdir(exist_ok=True)
    game.mkdir()  # fresh folder only: a pre-existing one would mean stale data
    expected = [t["id"] for t in tests]
    inject = cfg.inject_failure if inject_failure is None else inject_failure
    exh = cfg.exhaustive if exhaustive is None else exhaustive
    w_threads = cfg.work_threads if work_threads is None else work_threads
    l_threads = cfg.lp_threads if lp_threads is None else lp_threads
    picture_tests = [t["id"] for t in tests if t.get("pictures_enabled", cfg.pictures)]
    rec = {"target": target, "dir": slug, "status": "error", "passed": False, "exit_code": None,
           "duration_s": None, "startup_s": None, "log": "%s/client.log" % slug,
           "issues": [], "tests": []}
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
        "output_dir": str(out),
        "screenshot_dir": str(shots),
        "inject_failure": inject,
    }
    run_spec = out / "run-spec.json"
    run_spec.write_text(json.dumps(spec, indent=2) + "\n", encoding="utf-8")
    write_options(game, cfg.realtime)

    try:
        argv, spec_env = load_spec(spec_path, target)
    except ValueError as e:
        rec["issues"].append(str(e))
        return finish_record(rec, tests, shots, game,
                             {t: {"status": "not run", "detail": "", "duration_ms": None} for t in expected},
                             {}, Pictures(tests, shots), known_shots=known_shots, disposable=DISPOSABLE)
    argv = [a.replace(PLACEHOLDER, str(game)) for a in argv]
    jvm_props = ["-Dwildycraft.qa.spec=%s" % run_spec]
    if w_threads is not None and w_threads >= 1:
        jvm_props.append("-Dwildycraft.qa.work_threads=%d" % w_threads)
    argv[1:1] = jvm_props
    extra_env = {k: v.replace(PLACEHOLDER, str(game)) for k, v in spec_env.items()}

    started = time.monotonic()
    observed = {}
    pictures = Pictures(tests, shots)
    try:
        if cfg.xvfb:
            with display.Xvfb(cfg.xvfb, out / "xvfb.log") as xvfb:
                exit_code, timed_out = _launch(target, argv, extra_env, xvfb.display, game, out,
                                               token, cfg, rec, observed, pictures, started, l_threads)
        else:
            exit_code, timed_out = _launch(target, argv, extra_env, None, game, out,
                                           token, cfg, rec, observed, pictures, started, l_threads)
    except display.DisplayError as e:
        rec["issues"].append(str(e))
        exit_code, timed_out = None, None
    finally:
        pictures.close()
    rec["exit_code"] = exit_code
    rec["duration_s"] = round(time.monotonic() - started, 1)

    status, complete, issues = results.validate(out / "results.jsonl", token, expected)
    if timed_out:
        # We stopped the client ourselves: the missing SUITE_COMPLETE and exit code follow from that.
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
                "client was killed by signal %d" % -exit_code if exit_code < 0
                else "client exited with code %d" % exit_code)
        elif exit_code == 0 and failures:
            rec["issues"].append("client exited with code 0 although tests failed")
    if exit_code is not None:  # the client actually ran
        rec["issues"].extend(logscan.scan_file(out / "client.log", other_mods(argv)))
    rec["issues"].extend(crash_files(game, run_dir))
    for st in status.values():
        if st["status"] == "missing":
            st["status"] = "not run"
        elif st["status"] == "started":
            st["status"] = "incomplete"
    if inject and not any(s["status"] == "failed" for s in status.values()):
        rec["issues"].append("--inject-failure was requested but no test reported a failure")
    return finish_record(rec, tests, shots, game, status, observed, pictures,
                         known_shots=known_shots, disposable=DISPOSABLE)


def _launch(target, argv, extra_env, disp, game, out, token, cfg, rec, observed, pictures, started, lp_threads):
    """Run the client until it exits or a watchdog fires. Returns (exit_code, timeout_message)."""
    slug = target_slug(target)
    # The launch spec can supply loader variables, but the worker owns its display.
    env = display.client_env({**os.environ, **extra_env}, disp, lp_threads=lp_threads)
    (out / "launch.json").write_text(json.dumps(
        {"argv": argv, "env_overrides": extra_env, "cwd": str(game), "display": disp},
        indent=2) + "\n", encoding="utf-8")
    tail = results.Tail(out / "results.jsonl")
    with open(out / "client.log", "wb") as log:
        try:
            proc = procs.start(argv, cwd=game, env=env, stdout=log, stderr=subprocess.STDOUT)
        except OSError as e:
            rec["issues"].append("cannot launch %s: %s" % (argv[0], e))
            return None, None
        cfg.say("[%s] launched%s" % (slug, " on display %s" % disp if disp else ""))
        return watch_process(proc, slug, "client", tail, token, cfg, rec, observed, pictures, started)


def watch_process(proc, label, kind_name, tail, token, cfg, rec, observed, pictures, started):
    """Watch a running client or server process until exit, timeout, or stop_event."""
    last_progress, current, finished_at, timeout = started, None, None, None
    began = {}
    hard_deadline = started + cfg.target_timeout
    try:
        while proc.poll() is None:
            if cfg.stop_event.wait(0.5):
                timeout = "interrupted by user"
                break
            now = time.monotonic()
            for r in tail.poll():
                if r.get("run_token") != token:
                    continue
                last_progress = now
                if rec["startup_s"] is None:
                    rec["startup_s"] = round(now - started, 1)
                kind, tid = r.get("type"), r.get("id")
                if kind in ("TEST_START", "TEST_RESULT") and not isinstance(tid, str):
                    continue  # The final validation reports invalid IDs with line numbers.
                if kind == "TEST_START":
                    current, began[tid] = tid, now
                elif kind == "TEST_RESULT":
                    took = now - began.get(tid, now)
                    observed[tid] = round(took, 1)
                    pictures.finished(tid)
                    mark = "PASS" if r.get("passed") is True else "FAIL"
                    cfg.say("[%s] %s %s (%.1fs)%s" % (label, mark, tid, took, "" if mark == "PASS"
                                                      else " - %s" % r.get("detail", "")))
                    current = None
                elif kind == "SUITE_COMPLETE":
                    finished_at = now
                elif kind == "FATAL":
                    cfg.say("[%s] FATAL %s" % (label, r.get("detail", "")))
            if now > hard_deadline:
                timeout = "target timeout after %ds" % cfg.target_timeout
            elif finished_at and now - finished_at > EXIT_GRACE:
                timeout = "%s did not exit within %ds of SUITE_COMPLETE" % (kind_name, EXIT_GRACE)
            elif rec["startup_s"] is None and now - started > STARTUP_TIMEOUT:
                timeout = "no results within %ds of launch (startup hung?)" % STARTUP_TIMEOUT
            elif rec["startup_s"] is not None and not finished_at \
                    and now - last_progress > cfg.test_timeout:
                timeout = "test timeout: %s made no progress for %ds" % (
                    current or "next test", cfg.test_timeout)
            if timeout:
                break
    finally:
        if proc.poll() is None:
            cfg.say("[%s] stopping %s (%s)" % (label, kind_name, timeout or "teardown"))
        code = procs.stop(proc, grace=STOP_GRACE)
    return code, timeout


def crash_files(game, run_dir):
    found = []
    crash = game / "crash-reports"
    if crash.is_dir():
        found += ["crash report: %s" % p.relative_to(run_dir)
                  for p in sorted(crash.iterdir())]
    found += ["JVM crash log: %s" % p.relative_to(run_dir)
              for p in sorted(game.glob("hs_err_pid*.log"))]
    return found


def finish_record(rec, tests, shots_dir, game_dir, status, observed, pictures, *,
                  known_shots=None, disposable=DISPOSABLE):
    expected_shots = set()
    for t in tests:
        st = status[t["id"]]
        entry = {"id": t["id"], "status": st["status"], "passed": st["status"] == "passed",
                 "detail": st["detail"], "duration_ms": st["duration_ms"],
                 "observed_s": observed.get(t["id"]), "screenshots": []}
        for name in t["screenshots"]:
            expected_shots.add(name)
            shot = {"name": name, "path": "%s/screenshots/%s" % (rec["dir"], name),
                    "width": 0, "height": 0, "problem": None}
            shot["width"], shot["height"], shot["problem"] = pictures.judge(name)
            if shot["problem"] and entry["status"] == "passed":
                entry.update(status="failed", passed=False,
                             detail="screenshot %s: %s" % (name, shot["problem"]))
            elif shot["problem"] and entry["status"] in ("failed", "timeout"):
                entry["detail"] += "; screenshot %s: %s" % (name, shot["problem"])
            entry["screenshots"].append(shot)
        rec["tests"].append(entry)
    allowed = expected_shots if known_shots is None else set(known_shots)
    extra = sorted(p.name for p in shots_dir.glob("*") if p.name not in allowed)
    if extra:
        rec["notes"] = ["unexpected screenshot(s): %s" % ", ".join(extra)]
    rec["passed"] = not rec["issues"] and all(t["passed"] for t in rec["tests"])
    if rec["passed"]:
        rec["status"] = "passed"
        rec["freed_bytes"] = remove_disposable(game_dir, disposable)
    elif any(i == "interrupted by user" for i in rec["issues"]):
        rec["status"] = "interrupted"
    else:
        rec["status"] = "failed"
    return rec


def _remove_disposable(game):
    return remove_disposable(game, DISPOSABLE)


def remove_disposable(game, names=DISPOSABLE):
    """Delete bulky per-run data (world, remap caches) from a passing target's own game dir."""
    if game.is_symlink() or game.parent.is_symlink():
        return 0
    freed = 0
    for name in names:
        path = game / name
        if path.is_symlink() or not path.is_dir():
            continue
        if game.resolve() not in path.resolve().parents:
            continue
        for f in path.rglob("*"):
            try:
                if f.is_file() and not f.is_symlink():
                    freed += f.stat().st_size
            except OSError:
                pass
        shutil.rmtree(path, ignore_errors=True)
    return freed
