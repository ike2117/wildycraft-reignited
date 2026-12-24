"""The single Gradle invocation (static checks, launch specs) and its results."""
from __future__ import annotations

import os
import re
import subprocess
import threading
import time

from . import procs

_FAILED_TASK = re.compile(r"(?:^> Task (\S+) FAILED|Execution failed for task '([^']+)')")


def gradlew(root):
    return root / ("gradlew.bat" if os.name == "nt" else "gradlew")


def command(root, run_dir, targets, *, static):
    argv = [str(gradlew(root)), "--console=plain", "--continue", "--max-workers=3"]
    if static:
        argv += ["check", "collectJars"]
    argv.append("qaPrepare")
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
