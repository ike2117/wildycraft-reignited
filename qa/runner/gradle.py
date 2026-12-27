"""The single Gradle invocation (static checks, packaged-jar probes, launch specs) and its results."""
from __future__ import annotations

import json
import os
import re
import subprocess
import threading
import time

from . import procs
from .manifest import target_slug

_FAILED_TASK = re.compile(r"(?:^> Task (\S+) FAILED|Execution failed for task '([^']+)')")


def gradlew(root):
    return root / ("gradlew.bat" if os.name == "nt" else "gradlew")


def command(root, run_dir, targets, *, static, packaged, daemon=True):
    argv = [str(gradlew(root)), "--console=plain", "--continue", "--max-workers=3"]
    if not daemon:
        argv.append("--no-daemon")
    if packaged:
        argv += ["-I", str(root / "qa" / "packaged" / "probe.gradle")]
    if static:
        argv += ["check", "collectJars"]
    argv.append("qaPrepare")
    if packaged:
        argv += [":%s:qaPackaged" % t for t in targets] + ["-PqaPackagedOutput=%s" % (run_dir / "packaged")]
    argv += ["-PqaSpecDir=%s" % (run_dir / "specs"), "-PqaTargets=%s" % ",".join(targets)]
    return argv


def run(argv, root, log_path, say, heartbeat=60.0):
    """Run Gradle in the foreground thread, logging to log_path. Returns (exit, failed_tasks, tail)."""
    failed, tail = [], []
    with open(log_path, "w", encoding="utf-8", errors="replace") as log:
        log.write("$ %s\n\n" % " ".join(argv))
        log.flush()
        proc = procs.start(argv, cwd=root, env=dict(os.environ), stdout=subprocess.PIPE,
                           stderr=subprocess.STDOUT)
        started, done = time.monotonic(), threading.Event()

        def tick():
            while not done.wait(heartbeat):
                say("[gradle] still running (%ds)" % (time.monotonic() - started))
        threading.Thread(target=tick, daemon=True).start()
        try:
            for raw in proc.stdout:
                line = raw.decode("utf-8", "replace")
                log.write(line)
                tail = (tail + [line.rstrip()])[-40:]
                m = _FAILED_TASK.search(line)
                if m:
                    task = m.group(1) or m.group(2)
                    if task not in failed:
                        failed.append(task)
                        say("[gradle] task failed: %s" % task)
            proc.wait()
        finally:
            done.set()
            procs.stop(proc)
            proc.stdout.close()
    return proc.returncode, failed, tail


def read_packaged(run_dir, target):
    """Judge the packaged-jar probe of one target by its result.json; anything but a clean pass has issues."""
    path = "packaged/%s/result.json" % target_slug(target)
    count, failed, issues = _judge_packaged(run_dir / path, target)
    return {"target": target, "passed": not issues, "checks": count, "failed_checks": failed, "issues": issues,
            "result": path}


def _judge_packaged(result_path, target):
    try:
        data = json.loads(result_path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        return 0, [], ["packaged probe wrote no result.json"]
    except (OSError, ValueError) as e:
        return 0, [], ["packaged result.json is unreadable: %s" % e]
    checks = data.get("checks") if isinstance(data, dict) else None
    if not isinstance(checks, list) or not checks:
        return 0, [], ["packaged result.json has no checks"]
    failed, issues = [], []
    if data.get("target") != target:
        issues.append("packaged result.json is for %r" % data.get("target"))
    for i, c in enumerate(checks):
        if not isinstance(c, dict) or not isinstance(c.get("name"), str) \
                or not isinstance(c.get("passed"), bool):
            issues.append("packaged check #%d is malformed" % (i + 1))
        elif not c["passed"]:
            failed.append(c["name"])
            detail = c.get("detail")
            issues.append("packaged check failed: %s%s" % (
                c["name"], (" - %s" % detail) if isinstance(detail, str) and detail else ""))
    if data.get("passed") is not True:
        issues.append("packaged probe reported passed=%r" % data.get("passed"))
    elif failed:
        issues.append("packaged probe claims success but %d check(s) failed" % len(failed))
    return len(checks), failed, issues
