"""./qa/run: build once with Gradle, then run the gameplay clients in parallel and judge the results."""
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

from . import client, display, gradle, procs, report
from .manifest import TARGETS, ManifestError, load_manifest, normalize_target, select_tests, \
    suite_of, target_slug

EXIT_OK, EXIT_FAILED, EXIT_USAGE, EXIT_INTERRUPTED = 0, 1, 2, 130
MIN_FREE_BYTES = 2 * 1024 ** 3
# What one client uses at its peak, and what is left for everything else.
CLIENT_BYTES, RESERVED_BYTES = 5 * 1024 ** 3 // 2, 1024 ** 3 // 2


# Every Minecraft version and every loader once.
QUICK_TARGETS = ("forge:1.20.1", "neoforge:1.21.1", "fabric:26.1.2")


def default_jobs(meminfo="/proc/meminfo"):
    """As many clients as fit: two CPUs and CLIENT_BYTES of available memory each, leaving some for Gradle."""
    try:
        with open(meminfo, encoding="ascii") as f:
            available = next(int(line.split()[1]) * 1024 for line in f if line.startswith("MemAvailable:"))
    except (OSError, ValueError, IndexError, StopIteration):
        return 2
    fitting = min((available - RESERVED_BYTES) // CLIENT_BYTES, (os.cpu_count() or 2) // 2)
    return max(1, min(len(TARGETS), fitting))


def parse_args(argv):
    p = argparse.ArgumentParser(
        prog="qa/run",
        description="Wildycraft gameplay QA. With no options: static build checks, the packaged "
                    "Fabric probe and every test on every dev client.",
        epilog="Results go to build/qa/runs/<id>/summary.md. Exit status: 0 pass, 1 fail, "
               "2 usage or setup error, 130 interrupted.")
    p.add_argument("--target", action="append", default=[], metavar="LOADER:VERSION",
                   help="run only this client (repeatable): %s" % ", ".join(TARGETS))
    p.add_argument("--quick", action="store_true",
                   help="while developing: one client per Minecraft version and loader (%s), without the "
                        "static checks and the packaged probe" % ", ".join(QUICK_TARGETS))
    p.add_argument("--suite", action="append", default=[], metavar="NAME",
                   help="run only this suite, e.g. smoke (repeatable)")
    p.add_argument("--test", action="append", default=[], metavar="ID",
                   help="run only this test, e.g. smoke.world (repeatable)")
    p.add_argument("--jobs", type=int, default=default_jobs(), metavar="N",
                   help="clients running at once (default %(default)s here, from the free memory and the CPUs)")
    p.add_argument("--list-tests", action="store_true", help="print the selected tests and exit")
    pk = p.add_mutually_exclusive_group()
    pk.add_argument("--packaged", action="store_true", help="include the packaged probe in a focused run")
    pk.add_argument("--skip-packaged", action="store_true", help="leave out the packaged probe")
    p.add_argument("--inject-failure", action="store_true",
                   help="ask each client to fail one real test on purpose (checks failure reporting)")
    p.add_argument("--realtime", action="store_true",
                   help="play at 20 ticks per second of wall time instead of as fast as the machine allows")
    p.add_argument("--test-timeout", type=float, default=120, metavar="SECONDS",
                   help="stop a client when a test makes no progress for this long (default 120)")
    p.add_argument("--target-timeout", type=float, default=600, metavar="SECONDS",
                   help="stop a client after this long in total (default 600)")
    args = p.parse_args(argv)
    if args.quick and args.target:
        p.error("--quick chooses the targets itself, so it cannot be combined with --target")
    if args.jobs < 1:
        p.error("--jobs must be at least 1")
    if not all(math.isfinite(t) and t > 0 for t in (args.test_timeout, args.target_timeout)):
        p.error("timeouts must be finite and positive")
    for key in ("target", "suite", "test"):
        values = [v.strip() for item in getattr(args, key) for v in item.split(",")]
        if "" in values:
            p.error("--%s requires a non-empty selection" % key)
        setattr(args, key, values)
    return args


class Console:
    def __init__(self):
        self.lock = threading.Lock()

    def __call__(self, message):
        with self.lock:
            print(message, flush=True)


def main(argv=None, root=None):
    root = Path(root or Path(__file__).resolve().parents[2]).resolve()
    args = parse_args(sys.argv[1:] if argv is None else argv)
    say = Console()
    try:
        wanted = QUICK_TARGETS if args.quick else args.target
        targets = [normalize_target(t) for t in wanted] or list(TARGETS)
        targets = [t for t in TARGETS if t in targets]
        manifest = load_manifest(root / "qa" / "tests.json")
        tests = select_tests(manifest, args.suite, args.test)
    except ManifestError as e:
        say("qa/run: %s" % e)
        return EXIT_USAGE
    if args.list_tests:
        for t in tests:
            say("%-28s %d screenshot(s)" % (t["id"], len(t["screenshots"])))
        say("%d test(s) in suite(s) %s" % (len(tests), ", ".join(sorted({suite_of(t["id"]) for t in tests}))))
        return EXIT_OK

    full = not (args.quick or args.target or args.suite or args.test)
    packaged = (full and not args.skip_packaged) or args.packaged
    problem = _preflight(root)
    if problem:
        say("qa/run: %s" % problem)
        return EXIT_USAGE
    xvfb = None
    if display.needs_xvfb():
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
        "selection": {"full": full, "targets": targets, "tests": [t["id"] for t in tests],
                      "packaged": packaged, "static_checks": full, "jobs": args.jobs,
                      "inject_failure": args.inject_failure, "realtime": args.realtime, "test_timeout_s": args.test_timeout,
                      "target_timeout_s": args.target_timeout},
        "gradle": None, "packaged": None, "targets": [], "issues": []}
    say("Wildycraft QA %s: %d target(s) x %d test(s), %d job(s)%s%s" % (
        run_id, len(targets), len(tests), args.jobs, ", packaged probe" if packaged else "",
        ", static checks" if full else ""))
    say("  run folder: %s" % _rel(run_dir, root))

    stop_event = threading.Event()
    previous = procs.install_signal_handlers()
    try:
        _run(root, run_dir, args, targets, tests, full, packaged, xvfb, stop_event, summary, say)
    except KeyboardInterrupt:
        stop_event.set()
        summary["status"] = "interrupted"
        procs.stop_all()
    finally:
        procs.restore_signal_handlers(previous)
    return _conclude(root, run_dir, summary, started, say)


def _run(root, run_dir, args, targets, tests, full, packaged, xvfb, stop_event, summary, say):
    argv = gradle.command(root, run_dir, targets, static=full, packaged=packaged)
    say("[gradle] %s" % " ".join(a.replace(str(root) + os.sep, "") for a in argv))
    say("[gradle] log: %s" % _rel(run_dir / "gradle.log", root))
    t0 = time.monotonic()
    code, failed, tail = gradle.run(argv, root, run_dir / "gradle.log", say)
    g = {"command": argv, "tasks": [a for a in argv[1:] if not a.startswith("-") and not a.endswith(".gradle")],
         "exit_code": code, "passed": code == 0, "failed_tasks": failed,
         "duration_s": round(time.monotonic() - t0, 1), "log": "gradle.log"}
    summary["gradle"] = g
    if code == 0:
        say("[gradle] ok in %s" % report.fmt_secs(g["duration_s"]))
    else:
        say("[gradle] FAILED (exit %d) after %s; last output:" % (code, report.fmt_secs(g["duration_s"])))
        for line in tail[-15:]:
            say("    " + line)
        summary["issues"].append("Gradle failed (exit %d)%s; see gradle.log" % (
            code, ": " + ", ".join(failed) if failed else ""))

    if packaged:
        ok, count, failed_checks, issues = gradle.read_packaged(run_dir / "packaged" / "result.json")
        summary["packaged"] = {"passed": ok, "checks": count, "failed_checks": failed_checks,
                               "issues": issues, "result": "packaged/result.json"}
        summary["issues"] += ["packaged: %s" % i for i in issues]
        say("[packaged] %s" % ("ok: %d checks passed" % count if ok else "FAILED: " + "; ".join(issues)))

    cfg = client.Settings(args.test_timeout, args.target_timeout, args.inject_failure, args.realtime, xvfb,
                          stop_event, say)

    def one(target):
        if stop_event.is_set():
            return None
        spec = run_dir / "specs" / ("%s.json" % target_slug(target))
        try:
            rec = client.run_target(target, tests, run_dir, spec, cfg)
        except Exception as e:  # infrastructure bug: report it, keep the other targets going
            rec = {"target": target, "dir": target_slug(target), "status": "error", "passed": False,
                   "exit_code": None, "duration_s": None, "startup_s": None,
                   "log": "%s/client.log" % target_slug(target),
                   "issues": ["runner error: %s: %s" % (type(e).__name__, e)], "tests": []}
        n = sum(1 for t in rec["tests"] if t["passed"])
        say("[%s] %s %d/%d tests in %s%s" % (
            target_slug(target), rec["status"].upper(), n, len(tests), report.fmt_secs(rec["duration_s"]),
            "" if rec["passed"] else " - " + "; ".join(rec["issues"][:3] or
                                                       [_first_failure(rec)])))
        return rec

    pool = ThreadPoolExecutor(max_workers=min(args.jobs, len(targets)))
    futures = [pool.submit(one, t) for t in targets]
    interrupted = False
    try:
        while not all(f.done() for f in futures):  # short waits keep Ctrl-C responsive
            time.sleep(0.2)
    except KeyboardInterrupt:
        interrupted = True
        stop_event.set()
        say("qa/run: interrupted, stopping clients (Ctrl-C again to force)...")
    # Workers notice stop_event, stop their own client and Xvfb, and report what they saw.
    pool.shutdown(wait=True)
    summary["targets"] = [f.result() for f in futures
                          if not f.cancelled() and f.exception() is None and f.result() is not None]
    if interrupted:
        raise KeyboardInterrupt()


def _first_failure(rec):
    for t in rec["tests"]:
        if not t["passed"]:
            return "%s %s%s" % (t["id"], t["status"], ": " + t["detail"] if t["detail"] else "")
    return "see client.log"


def _conclude(root, run_dir, summary, started, say):
    for t in summary["targets"]:
        summary["issues"] += ["%s: %s" % (t["target"], i) for i in t["issues"]]
        summary["issues"] += ["%s: %s %s%s" % (t["target"], x["id"], x["status"],
                                               " - " + x["detail"] if x["detail"] not in [""] + t["issues"] else "")
                              for x in t["tests"] if not x["passed"] and x["status"] != "not run"]
    ran = {t["target"] for t in summary["targets"]}
    missing = [t for t in summary["selection"]["targets"] if t not in ran]
    if missing:
        summary["issues"].append("not run: %s" % ", ".join(missing))
    if summary["status"] != "interrupted":
        # Diagnostics explain the outcome. Require explicit passes even if a failed step had no diagnostic.
        ok = (not summary["issues"] and summary["gradle"] is not None and summary["gradle"]["passed"]
              and (not summary["selection"]["packaged"] or
                   (summary["packaged"] is not None and summary["packaged"]["passed"]))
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
