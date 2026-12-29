"""./qa/run: build once with Gradle, then run the gameplay clients/servers in parallel and judge the results."""
from __future__ import annotations

import argparse
import datetime
import math
import os
import secrets
import shutil
import sys
import threading
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from . import client, display, gradle, procs, report, server
from .manifest import TARGETS, ManifestError, all_tags, can_run_on_server, load_manifest, \
    normalize_target, select_tests, suite_of, target_slug

EXIT_OK, EXIT_FAILED, EXIT_USAGE, EXIT_INTERRUPTED = 0, 1, 2, 130
MIN_FREE_BYTES = 2 * 1024 ** 3
MEMINFO = "/proc/meminfo"
# Peak RAM estimates per process and what is left for the OS and everything else.
CLIENT_BYTES = 7 * 1024 ** 3 // 2   # 3.5 GiB
SERVER_BYTES = 5 * 1024 ** 3 // 2   # 2.5 GiB (-Xmx2g + metaspace/G1 native overhead)
RESERVED_BYTES = 1024 ** 3          # 1.0 GiB
MIN_SPLIT_SERVER_TESTS = 4
EXHAUSTIVE_DEFAULT_TARGET = "neoforge:26.1.2"


def available_memory_bytes():
    """Return available RAM in bytes from /proc/meminfo, or None if unknown."""
    try:
        with open(MEMINFO, encoding="ascii") as f:
            return next(int(line.split()[1]) * 1024 for line in f if line.startswith("MemAvailable:"))
    except (OSError, ValueError, IndexError, StopIteration):
        return None


def fitting_jobs(unit_bytes=CLIENT_BYTES):
    """As many processes of `unit_bytes` as the available memory holds, at least one. Two if that is unknown."""
    available = available_memory_bytes()
    if available is None:
        return 2
    return max(1, (available - RESERVED_BYTES) // unit_bytes)


def parse_args(argv):
    p = argparse.ArgumentParser(
        prog="qa/run",
        description="Wildycraft gameplay QA. With no options: static build checks, the packaged "
                    "jars on production servers and every test on every dev target.",
        epilog="Results go to build/qa/runs/<id>/summary.md. Exit status: 0 pass, 1 fail, "
               "2 usage or setup error, 130 interrupted.")
    p.add_argument("--target", action="append", default=[], metavar="LOADER:VERSION",
                   help="run only this target (repeatable): %s" % ", ".join(TARGETS))
    p.add_argument("--quick", action="store_true",
                   help="while developing: every target, without the static checks and the packaged jars (as with "
                        "--target, --suite, --tag, --exclude-tag, --test or --changed)")
    p.add_argument("--suite", action="append", default=[], metavar="NAME",
                   help="run only this suite, e.g. smoke (repeatable)")
    p.add_argument("--tag", action="append", default=[], metavar="TAG",
                   help="run tests carrying this tag, e.g. fog, smoke (repeatable)")
    p.add_argument("--exclude-tag", action="append", default=[], metavar="TAG",
                   help="exclude tests carrying this tag (repeatable)")
    p.add_argument("--test", action="append", default=[], metavar="ID",
                   help="run only this test, e.g. smoke.world (repeatable)")
    p.add_argument("--changed", nargs="?", const="", default=None, metavar="REF",
                   help="select tests affected by changes since REF (or auto-detected base)")
    p.add_argument("--pictures", action="store_true",
                   help="also take the pictures that only a person can judge, with the tests that do nothing else: after "
                        "changes to visuals, terrain or assets")
    p.add_argument("--pictures-for", action="append", default=[], metavar="NAME",
                   help="enable extra pictures only for this suite or tag (repeatable)")
    p.add_argument("--skip-build", action="store_true",
                   help="reuse cached QA launch specs in build/qa/runner-cache if sources and options match")
    p.add_argument("--exhaustive", action="store_true",
                   help="run exhaustive seed sweeps on all targets (default: only on %s)" % EXHAUSTIVE_DEFAULT_TARGET)
    p.add_argument("--client-only", action="store_true",
                   help="run all selected tests on clients instead of splitting server-capable tests onto headless servers")
    p.add_argument("--jobs", type=int, metavar="N",
                   help="QA processes running at once, if the free memory holds them (default: as many as fit, two CPUs each)")
    p.add_argument("--list-tests", action="store_true", help="print the selected tests and exit")
    p.add_argument("--list-tags", action="store_true", help="print the available tags and exit")
    pk = p.add_mutually_exclusive_group()
    pk.add_argument("--packaged", action="store_true",
                    help="include the packaged-jar probe of the selected targets in a focused run")
    pk.add_argument("--skip-packaged", action="store_true", help="leave the packaged-jar probe out of a full run")
    p.add_argument("--inject-failure", action="store_true",
                   help="ask each target to fail one real test on purpose (checks failure reporting)")
    p.add_argument("--realtime", action="store_true",
                   help="play at 20 ticks per second of wall time instead of as fast as the machine allows")
    p.add_argument("--test-timeout", type=float, default=120, metavar="SECONDS",
                   help="stop a process when a test makes no progress for this long (default 120)")
    p.add_argument("--target-timeout", type=float, default=1200, metavar="SECONDS",
                   help="stop a process after this long in total (default 1200)")
    args = p.parse_args(argv)
    if args.jobs is not None and args.jobs < 1:
        p.error("--jobs must be at least 1")
    if not all(math.isfinite(t) and t > 0 for t in (args.test_timeout, args.target_timeout)):
        p.error("timeouts must be finite and positive")
    for key in ("target", "suite", "test", "tag", "exclude_tag", "pictures_for"):
        values = [v.strip() for item in getattr(args, key) for v in item.split(",")]
        if "" in values:
            p.error("--%s requires a non-empty selection" % key.replace("_", "-"))
        setattr(args, key, values)
    return args


class Console:
    def __init__(self):
        self.lock = threading.Lock()

    def __call__(self, message):
        with self.lock:
            print(message, flush=True)


def _unique_extend(base, extra):
    out = list(base)
    for item in extra:
        if item not in out:
            out.append(item)
    return out


def _partition_tests(tests, client_only=False):
    """Split selected tests into (server_tests, client_tests).

    Avoids spawning a dedicated server alongside a client for fewer than MIN_SPLIT_SERVER_TESTS
    server-capable tests, unless all selected tests are server-capable."""
    if client_only:
        return [], list(tests)
    server_tests = [t for t in tests if can_run_on_server(t)]
    client_tests = [t for t in tests if not can_run_on_server(t)]
    if client_tests and len(server_tests) < MIN_SPLIT_SERVER_TESTS:
        return [], list(tests)
    return server_tests, client_tests


def _print_tags(manifest, say):
    tags = all_tags(manifest)
    for tag in tags:
        matching = [t for t in manifest if tag in t.get("tags", ())]
        suites = sorted({suite_of(t["id"]) for t in matching})
        say("%-18s %3d test(s)  (%s)" % (tag, len(matching), ", ".join(suites)))
    say("%d tag(s) across %d test(s)" % (len(tags), len(manifest)))


def main(argv=None, root=None):
    root = Path(root or Path(__file__).resolve().parents[2]).resolve()
    args = parse_args(sys.argv[1:] if argv is None else argv)
    say = Console()
    try:
        targets = [normalize_target(t) for t in args.target] or list(TARGETS)
        targets = [t for t in TARGETS if t in targets]
        manifest = load_manifest(root / "qa" / "tests.json")
    except ManifestError as e:
        say("qa/run: %s" % e)
        return EXIT_USAGE

    if args.list_tags:
        _print_tags(manifest, say)
        return EXIT_OK

    suites = list(args.suite)
    tags = list(args.tag)
    test_ids = list(args.test)
    pictures_for = list(args.pictures_for)
    changed_info = None
    if args.changed is not None:
        try:
            from . import changed
        except ImportError as e:
            say("qa/run: --changed is unavailable: %s" % e)
            return EXIT_USAGE
        try:
            changed_info = changed.select_changed(root, manifest, args.changed or None)
        except changed.ChangedError as e:
            say("qa/run: %s" % e)
            return EXIT_USAGE
        for w in changed_info.get("warnings", []):
            say("qa/run: warning: %s" % w)
        if changed_info.get("reasons"):
            say("[changed] base %s: %s" % (changed_info.get("base", "?"), "; ".join(changed_info["reasons"])))
        suites = _unique_extend(suites, changed_info.get("suites", []))
        tags = _unique_extend(tags, changed_info.get("tags", []))
        test_ids = _unique_extend(test_ids, changed_info.get("tests", []))
        pictures_for = _unique_extend(pictures_for, changed_info.get("pictures_for", []))

    try:
        tests = select_tests(manifest, suites, test_ids, args.pictures,
                             tags=tags, exclude_tags=args.exclude_tag, pictures_for=pictures_for,
                             other_woods=gradle.current_other_woods())
    except ManifestError as e:
        say("qa/run: %s" % e)
        return EXIT_USAGE

    server_tests, client_tests = _partition_tests(tests, client_only=args.client_only)
    server_ids = {t["id"] for t in server_tests}

    if args.list_tests:
        for t in tests:
            side_label = "server" if t["id"] in server_ids else "client"
            pic_label = " [pictures]" if t["pictures_enabled"] and not args.pictures else ""
            say("%-34s %2d screenshot(s)  [%s]%s" % (t["id"], len(t["screenshots"]), side_label, pic_label))
        say("%d test(s) (%d server, %d client) in suite(s) %s" % (
            len(tests), len(server_tests), len(client_tests),
            ", ".join(sorted({suite_of(t["id"]) for t in tests}))))
        if not (suites or test_ids or tags or args.exclude_tag or args.pictures or pictures_for):
            say("%d more with --pictures" % (len(manifest) - len(tests)))
        return EXIT_OK

    full = not (args.quick or args.target or args.suite or args.test
                or args.tag or args.exclude_tag or args.changed is not None)
    packaged = (full and not args.skip_packaged) or args.packaged
    if args.skip_build and (full or packaged):
        say("qa/run: --skip-build cannot be combined with static checks or --packaged "
            "(add --quick or a filter such as --target, --suite, --tag or --test)")
        return EXIT_USAGE

    if server_tests and client_tests:
        avail = available_memory_bytes()
        split_tasks = _plan_tasks(targets, server_tests, client_tests)
        cpus = os.cpu_count() or 2
        wanted = min(len(split_tasks), args.jobs or max(1, cpus // 2))
        fit = min(wanted, _fit_count(split_tasks, avail))
        if fit <= len(targets):
            say("[qa] running on clients only (memory/jobs limit fits %d process(es) for %d target(s); "
                "free more RAM or run ./gradlew --stop to run headless servers in parallel)" % (fit, len(targets)))
            server_tests, client_tests = [], list(tests)

    sides = tuple(s for s, needed in (("client", bool(client_tests)), ("server", bool(server_tests))) if needed)
    problem = _preflight(root)
    if problem:
        say("qa/run: %s" % problem)
        return EXIT_USAGE
    if args.skip_build:
        ok, err = gradle.check_skip_build(root, targets, sides)
        if not ok:
            say("qa/run: %s" % err)
            return EXIT_USAGE

    xvfb = None
    if client_tests and display.needs_xvfb():
        try:
            xvfb = display.find_xvfb()
        except display.DisplayError as e:
            say("qa/run: %s" % e)
            return EXIT_USAGE

    run_id = "%s-%s" % (datetime.datetime.now().strftime("%Y%m%d-%H%M%S"), secrets.token_hex(3))
    run_dir = root / "build" / "qa" / "runs" / run_id
    run_dir.mkdir(parents=True)
    (run_dir / "specs").mkdir()
    started, started_at = time.monotonic(), datetime.datetime.now().astimezone().isoformat(timespec="seconds")
    summary = {
        "schema": 1, "run_id": run_id, "run_dir": str(run_dir), "status": "running", "passed": False,
        "started_at": started_at, "finished_at": None, "duration_s": None,
        "command": ["qa/run"] + list(sys.argv[1:] if argv is None else argv),
        "selection": {
            "full": full, "targets": targets, "tests": [t["id"] for t in tests],
            "packaged": packaged, "static_checks": full, "jobs": args.jobs or 0,
            "inject_failure": args.inject_failure, "realtime": args.realtime, "pictures": args.pictures,
            "pictures_for": pictures_for, "tags": tags, "exclude_tags": args.exclude_tag,
            "exhaustive": args.exhaustive, "client_only": args.client_only, "skip_build": args.skip_build,
            "server_tests": [t["id"] for t in server_tests], "client_tests": [t["id"] for t in client_tests],
            "test_timeout_s": args.test_timeout, "target_timeout_s": args.target_timeout,
        },
        "gradle": None, "packaged": [], "targets": [], "issues": [],
    }
    say("Wildycraft QA %s: %d target(s) x %d test(s)%s%s%s" % (
        run_id, len(targets), len(tests),
        " (%d server, %d client)" % (len(server_tests), len(client_tests)) if server_tests else "",
        ", packaged jars" if packaged else "",
        ", static checks" if full else ""))
    say("  run folder: %s" % _rel(run_dir, root))

    stop_event = threading.Event()
    previous = procs.install_signal_handlers()
    try:
        _run(root, run_dir, args, targets, tests, server_tests, client_tests, sides,
             full, packaged, xvfb, stop_event, summary, say)
    except KeyboardInterrupt:
        stop_event.set()
        summary["status"] = "interrupted"
        procs.stop_all()
    finally:
        procs.restore_signal_handlers(previous)
    return _conclude(root, run_dir, summary, started, say)


def _plan_tasks(targets, server_tests, client_tests):
    tasks = []
    for target in targets:
        if client_tests:
            tasks.append({"target": target, "side": "client", "tests": client_tests, "mem_bytes": CLIENT_BYTES})
        if server_tests:
            tasks.append({"target": target, "side": "server", "tests": server_tests, "mem_bytes": SERVER_BYTES})
    return tasks


def _fit_count(tasks, avail_bytes):
    """How many tasks from `tasks` can run simultaneously within `avail_bytes`, at least 1."""
    if avail_bytes is None:
        return min(len(tasks), 2)
    usable = max(0, avail_bytes - RESERVED_BYTES)
    costs = sorted(t["mem_bytes"] for t in tasks)
    total, count = 0, 0
    for c in costs:
        if total + c <= usable:
            total += c
            count += 1
        else:
            break
    return max(1, count)


def _daemon_stop_needed(tasks, wanted_procs, avail_bytes):
    """Stop the Gradle daemon after building only if free RAM is tight for the planned concurrent processes."""
    if avail_bytes is None or not tasks:
        return False
    peak = sum(sorted((t["mem_bytes"] for t in tasks), reverse=True)[:max(1, wanted_procs)])
    return avail_bytes < peak + RESERVED_BYTES


def _run(root, run_dir, args, targets, tests, server_tests, client_tests, sides,
         full, packaged, xvfb, stop_event, summary, say):
    tasks = _plan_tasks(targets, server_tests, client_tests)
    cpus = os.cpu_count() or 2
    wanted_procs = min(len(tasks), args.jobs or max(1, cpus // 2))

    if args.skip_build:
        gradle.reuse_cached_specs(root, run_dir, targets, sides)
        summary["gradle"] = {
            "command": [], "tasks": [], "exit_code": 0, "passed": True,
            "failed_tasks": [], "duration_s": 0.0, "log": None, "skipped": True,
        }
        say("[gradle] skipped (reusing fresh specs from build/qa/runner-cache)")
    else:
        pre_inventory = gradle.source_inventory(root)
        pre_other_woods = gradle.current_other_woods()
        # Use --no-daemon proactively when free RAM is tight so we don't keep a daemon alive
        # (and without killing unrelated same-version Gradle daemons via `gradlew --stop`).
        use_daemon = not _daemon_stop_needed(tasks, wanted_procs, available_memory_bytes())
        argv = gradle.command(root, run_dir, targets, static=full, packaged=packaged, daemon=use_daemon, sides=sides)
        say("[gradle] %s" % " ".join(a.replace(str(root) + os.sep, "") for a in argv))
        say("[gradle] log: %s" % _rel(run_dir / "gradle.log", root))
        t0 = time.monotonic()
        code, failed, tail = gradle.run(argv, root, run_dir / "gradle.log", say)
        g = {"command": argv, "tasks": [a for a in argv[1:] if not a.startswith("-") and not a.endswith(".gradle")],
             "exit_code": code, "passed": code == 0, "failed_tasks": failed,
             "duration_s": round(time.monotonic() - t0, 1), "log": "gradle.log"}
        summary["gradle"] = g
        if code == 0:
            gradle.cache_specs(root, run_dir, targets, sides, inventory=pre_inventory, other_woods=pre_other_woods)
            say("[gradle] ok in %s" % report.fmt_secs(g["duration_s"]))
        else:
            say("[gradle] FAILED (exit %d) after %s; last output:" % (code, report.fmt_secs(g["duration_s"])))
            for line in tail[-15:]:
                say("    " + line)
            summary["issues"].append("Gradle failed (exit %d)%s; see gradle.log" % (
                code, ": " + ", ".join(failed) if failed else ""))

    for target in targets if packaged else []:
        result = gradle.read_packaged(run_dir, target)
        summary["packaged"].append(result)
        summary["issues"] += ["%s: %s" % (target, i) for i in result["issues"]]
        say("[packaged %s] %s" % (target_slug(target), "ok: %d checks passed" % result["checks"] if result["passed"]
                                  else "FAILED: " + "; ".join(result["issues"][:3])))

    avail = available_memory_bytes()
    fit = _fit_count(tasks, avail)
    jobs = min(wanted_procs, fit)
    short = jobs < wanted_procs
    budget_bytes = (2 * CLIENT_BYTES) if avail is None else max(0, avail - RESERVED_BYTES)
    per_proc = max(1, cpus // max(1, jobs))
    work_threads = max(1, min(4, per_proc))
    lp_threads = max(1, min(4, per_proc))

    summary["selection"]["jobs"] = jobs
    if server_tests and client_tests:
        say("[qa] up to %d process(es) at a time (%d server + %d client test(s) per target)%s" % (
            jobs, len(server_tests), len(client_tests),
            ", as the free memory does not hold more" if short else ""))
    elif server_tests:
        say("[servers] %d at a time%s" % (jobs, ", as the free memory does not hold more" if short else ""))
    else:
        say("[clients] %d at a time%s" % (jobs, ", as the free memory does not hold more" if short else ""))

    cfg = client.Settings(args.test_timeout, args.target_timeout, args.inject_failure, args.realtime,
                          args.pictures, xvfb, stop_event, say,
                          exhaustive=args.exhaustive, work_threads=work_threads, lp_threads=lp_threads)
    known_shots = {name for t in tests for name in t["screenshots"]}
    first_on_server = bool(server_tests) and tests[0]["id"] == server_tests[0]["id"]

    def one(task):
        target, side, sub_tests = task["target"], task["side"], task["tests"]
        if stop_event.is_set():
            return _not_run(target, sub_tests, "interrupted", "not started", side=side)
        inject = args.inject_failure and (first_on_server if side == "server" else not first_on_server)
        exh = bool(args.exhaustive or target == EXHAUSTIVE_DEFAULT_TARGET)
        spec_path = run_dir / "specs" / gradle.spec_filename(target, side)
        if side == "server":
            rec = server.run_target(target, sub_tests, run_dir, spec_path, cfg,
                                    inject_failure=inject, exhaustive=exh,
                                    work_threads=work_threads, known_shots=known_shots)
            label = "%s/server" % target_slug(target)
        else:
            rec = client.run_target(target, sub_tests, run_dir, spec_path, cfg,
                                    inject_failure=inject, exhaustive=exh,
                                    work_threads=work_threads, lp_threads=lp_threads,
                                    known_shots=known_shots)
            label = target_slug(target)
        n = sum(1 for t in rec["tests"] if t["passed"])
        say("[%s] %s %d/%d tests in %s%s" % (
            label, rec["status"].upper(), n, len(sub_tests), report.fmt_secs(rec["duration_s"]),
            "" if rec["passed"] else " - " + "; ".join(rec["issues"][:3] or [_first_failure(rec)])))
        return rec

    pending = list(tasks)
    running = {}  # future -> (task, started_monotonic)
    done = {}     # (target, side) -> (rec, started_monotonic, finished_monotonic)
    used_bytes = 0
    interrupted = False

    def mark_pending_interrupted():
        now = time.monotonic()
        while pending:
            task = pending.pop(0)
            rec = _not_run(task["target"], task["tests"], "interrupted", "not started", side=task["side"])
            done[(task["target"], task["side"])] = (rec, now, now)

    pool = ThreadPoolExecutor(max_workers=jobs)
    try:
        while pending or running:
            try:
                if not stop_event.is_set():
                    while len(running) < jobs and pending:
                        pick = None
                        for idx, task in enumerate(pending):
                            if not running or used_bytes + task["mem_bytes"] <= budget_bytes:
                                pick = idx
                                break
                        if pick is None:
                            break
                        task = pending.pop(pick)
                        used_bytes += task["mem_bytes"]
                        running[pool.submit(one, task)] = (task, time.monotonic())
                else:
                    mark_pending_interrupted()
                if not running:
                    break
                time.sleep(0.1)
                for fut, (task, t0) in list(running.items()):
                    if fut.done():
                        del running[fut]
                        used_bytes -= task["mem_bytes"]
                        rec = _record(task["target"], task["tests"], fut, side=task["side"])
                        done[(task["target"], task["side"])] = (rec, t0, time.monotonic())
            except KeyboardInterrupt:
                if not interrupted:
                    interrupted = True
                    stop_event.set()
                    mark_pending_interrupted()
                    say("qa/run: interrupted, stopping processes (Ctrl-C again to force)...")
                else:
                    say("qa/run: forcing immediate termination...")
                    procs.stop_all()
                    break
    finally:
        if interrupted:
            stop_event.set()
            mark_pending_interrupted()
        try:
            pool.shutdown(wait=True)
        except KeyboardInterrupt:
            stop_event.set()
            procs.stop_all()
            pool.shutdown(wait=True)
        now = time.monotonic()
        for fut, (task, t0) in list(running.items()):
            rec = _record(task["target"], task["tests"], fut, side=task["side"])
            done[(task["target"], task["side"])] = (rec, t0, now)
        mark_pending_interrupted()

    summary["targets"] = [_merge_target(t, tests, server_tests, client_tests, done, run_dir) for t in targets]
    if interrupted:
        raise KeyboardInterrupt()


def _check_unexpected_shots(rec, all_tests, run_dir):
    """Fail the target if any undeclared file exists in its screenshots directory after all processes exit."""
    shots_dir = Path(run_dir) / rec["dir"] / "screenshots"
    if not shots_dir.is_dir():
        return
    allowed = {name for t in all_tests for name in t["screenshots"]}
    extra = sorted(p.name for p in shots_dir.iterdir() if p.name not in allowed)
    if extra:
        msg = "unexpected screenshot(s): %s" % ", ".join(extra)
        if msg not in rec["issues"]:
            rec["issues"].append(msg)
        rec["passed"] = False
        if rec["status"] == "passed":
            rec["status"] = "failed"


def _merge_target(target, all_tests, server_tests, client_tests, done, run_dir=None):
    slug = target_slug(target)
    if server_tests and client_tests:
        s_rec, s_start, s_end = done[(target, "server")]
        c_rec, c_start, c_end = done[(target, "client")]
        by_id = {x["id"]: x for x in c_rec["tests"]}
        by_id.update({x["id"]: x for x in s_rec["tests"]})
        merged_tests = [by_id[t["id"]] for t in all_tests]
        server_issues = [
            i if i == "interrupted by user" or i.startswith("server") else "server: " + i
            for i in s_rec["issues"]
        ]
        issues = list(c_rec["issues"])
        for i in server_issues:
            if i not in issues:
                issues.append(i)
        notes = []
        for note in c_rec.get("notes", []) + s_rec.get("notes", []):
            if note not in notes and not note.startswith("unexpected screenshot(s):"):
                notes.append(note)
        passed = not issues and c_rec["passed"] and s_rec["passed"] and all(x["passed"] for x in merged_tests)
        if passed:
            status = "passed"
        elif c_rec["status"] == "interrupted" or s_rec["status"] == "interrupted":
            status = "interrupted"
        else:
            status = "failed"
        wall_s = round(max(c_end, s_end) - min(c_start, s_start), 1)
        merged = {
            "target": target,
            "dir": slug,
            "status": status,
            "passed": passed,
            "exit_code": c_rec["exit_code"],
            "server_exit_code": s_rec["exit_code"],
            "duration_s": wall_s,
            "client_duration_s": c_rec["duration_s"],
            "server_duration_s": s_rec["duration_s"],
            "startup_s": c_rec["startup_s"],
            "server_startup_s": s_rec["startup_s"],
            "log": c_rec["log"],
            "server_log": s_rec["log"],
            "results": "%s/results.jsonl" % slug,
            "server_results": s_rec.get("results", "%s/server/results.jsonl" % slug),
            "issues": issues,
            "tests": merged_tests,
        }
        if notes:
            merged["notes"] = notes
        freed = (c_rec.get("freed_bytes") or 0) + (s_rec.get("freed_bytes") or 0)
        if freed:
            merged["freed_bytes"] = freed
        if run_dir is not None:
            _check_unexpected_shots(merged, all_tests, run_dir)
        return merged
    if server_tests:
        s_rec, _, _ = done[(target, "server")]
        s_rec["server_duration_s"] = s_rec["duration_s"]
        s_rec["client_duration_s"] = None
        if run_dir is not None:
            _check_unexpected_shots(s_rec, all_tests, run_dir)
        return s_rec
    c_rec, _, _ = done[(target, "client")]
    if run_dir is not None:
        _check_unexpected_shots(c_rec, all_tests, run_dir)
    return c_rec


def _jobs(clients, wanted=None, unit_bytes=CLIENT_BYTES):
    """How many processes run at a time, and whether the memory allows fewer than asked for or than the CPUs do."""
    wanted = min(clients, wanted or max(1, (os.cpu_count() or 2) // 2))
    jobs = min(wanted, fitting_jobs(unit_bytes))
    return jobs, jobs < wanted


def _record(target, tests, future, side="client"):
    """What a worker reported or, if it broke, a failed record that lists its tests as not run."""
    error = future.exception()
    if error is None:
        return future.result()
    return _not_run(target, tests, "error", "runner error: %s: %s" % (type(error).__name__, error), side=side)


def _not_run(target, tests, status, issue, side="client"):
    slug = target_slug(target)
    log_path = "%s/server/server.log" % slug if side == "server" else "%s/client.log" % slug
    rec = {"target": target, "dir": slug, "status": status, "passed": False, "exit_code": None,
           "duration_s": None, "startup_s": None, "log": log_path, "issues": [issue],
           "tests": [{"id": t["id"], "status": "not run", "passed": False, "detail": "", "duration_ms": None,
                      "observed_s": None, "screenshots": []} for t in tests]}
    if side == "server":
        rec["server_log"] = log_path
        rec["results"] = "%s/server/results.jsonl" % slug
    return rec


def _first_failure(rec):
    for t in rec["tests"]:
        if not t["passed"]:
            return "%s %s%s" % (t["id"], t["status"], ": " + t["detail"] if t["detail"] else "")
    return "see %s" % Path(rec["log"]).name


def _conclude(root, run_dir, summary, started, say):
    for t in summary["targets"]:
        summary["issues"] += ["%s: %s" % (t["target"], i) for i in t["issues"]]
        summary["issues"] += ["%s: %s %s%s" % (t["target"], x["id"], x["status"],
                                               " - " + x["detail"] if x["detail"] not in [""] + t["issues"] else "")
                              for x in t["tests"] if not x["passed"] and x["status"] != "not run"]
    summary["issues"] += _incomplete(summary)
    if summary["status"] != "interrupted":
        # Diagnostics explain the outcome. Require explicit passes even if a failed step had no diagnostic.
        ok = (not summary["issues"] and summary["gradle"] is not None and summary["gradle"]["passed"]
              and (not summary["selection"]["packaged"]
                   or [p["target"] for p in summary["packaged"] if p["passed"]] == summary["selection"]["targets"])
              and all(t["passed"] for t in summary["targets"]))
        summary["status"], summary["passed"] = ("passed", True) if ok else ("failed", False)
    summary["finished_at"] = datetime.datetime.now().astimezone().isoformat(timespec="seconds")
    summary["duration_s"] = round(time.monotonic() - started, 1)
    report.write(run_dir, summary)
    say("")
    say("QA %s in %s: %s" % (summary["status"].upper(), report.fmt_secs(summary["duration_s"]),
                             _rel(run_dir / "summary.md", root)))
    for issue in summary["issues"][:20]:
        say("  - " + issue)
    if len(summary["issues"]) > 20:
        say("  ... %d more in summary.md" % (len(summary["issues"]) - 20))
    if summary["status"] == "interrupted":
        return EXIT_INTERRUPTED
    return EXIT_OK if summary["passed"] else EXIT_FAILED


def _incomplete(summary):
    """Every selected target has to come with a result for every selected test, once and in order."""
    issues, results = [], {t["target"]: [x["id"] for x in t["tests"]] for t in summary["targets"]}
    selected = summary["selection"]["tests"]
    for target in summary["selection"]["targets"]:
        if target not in results:
            issues.append("not run: %s" % target)
        elif results[target] != selected:
            missing = [i for i in selected if i not in results[target]]
            issues.append("%s: results do not match the selected tests%s" % (
                target, "; missing: " + ", ".join(missing) if missing else ""))
    return issues


def _preflight(root):
    if sys.version_info < (3, 8):
        return "Python 3.8 or newer is required (found %s)" % sys.version.split()[0]
    if not gradle.gradlew(root).is_file():
        return "%s not found; run qa/run from a Wildycraft checkout" % gradle.gradlew(root)
    probe = root / "build"
    probe.mkdir(exist_ok=True)
    free = shutil.disk_usage(str(probe)).free
    if free < MIN_FREE_BYTES:
        return "only %.1f GiB free under %s; QA needs about 2 GiB" % (free / 1024 ** 3, probe)
    if not os.environ.get("JAVA_HOME") and not shutil.which("java"):
        return "no Java found: set JAVA_HOME or put java on PATH (Gradle needs a JDK)"
    return None


def _rel(path, root):
    try:
        return str(Path(path).relative_to(root))
    except ValueError:
        return str(path)
