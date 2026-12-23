"""Start and stop processes the runner owns, and only those.

Every child gets its own process group (session on POSIX) so a stop reaches the
whole tree it spawned (e.g. gradlew -> java) and never the user's terminal or
unrelated processes. All live children are tracked so an interrupt can tear
down anything a worker thread has not stopped yet.
"""
from __future__ import annotations

import os
import signal
import subprocess
import threading
import time

_live = set()
_lock = threading.Lock()


def start(argv, *, cwd=None, env=None, stdout=None, stderr=None, pass_fds=()):
    kwargs = {}
    if os.name == "nt":
        kwargs["creationflags"] = subprocess.CREATE_NEW_PROCESS_GROUP
    else:
        kwargs["start_new_session"] = True
        kwargs["pass_fds"] = tuple(pass_fds)
    proc = subprocess.Popen(
        [str(a) for a in argv], cwd=None if cwd is None else str(cwd), env=env,
        stdin=subprocess.DEVNULL, stdout=stdout, stderr=stderr, **kwargs)
    with _lock:
        _live.add(proc)
    return proc


def _signal_group(proc, sig):
    try:
        if os.name == "nt":
            proc.kill() if sig == "kill" else proc.terminate()
        else:
            os.killpg(proc.pid, signal.SIGKILL if sig == "kill" else signal.SIGTERM)
    except (ProcessLookupError, PermissionError, OSError):
        pass


def _orphaned_group(proc):
    """A wrapper exited, but descendants still hold its private process group."""
    if os.name != "posix" or proc.returncode is None:
        return False
    with _lock:
        if proc not in _live:
            return False
    try:
        os.killpg(proc.pid, 0)
    except OSError:
        return False
    # A group keeps its ID reserved while it has members. If a process
    # now has the reaped leader's PID, that group belongs to someone else.
    try:
        os.kill(proc.pid, 0)
    except ProcessLookupError:
        return True
    except OSError:
        pass
    return False


def stop(proc, grace: float = 10.0):
    """SIGTERM the process group, wait up to `grace`, then SIGKILL. Returns exit code."""
    if proc.poll() is None:
        _signal_group(proc, "term")
        try:
            proc.wait(timeout=grace)
        except subprocess.TimeoutExpired:
            _signal_group(proc, "kill")
            try:
                proc.wait(timeout=10)
            except subprocess.TimeoutExpired:
                pass
    if _orphaned_group(proc):
        _signal_group(proc, "term")
        time.sleep(min(grace, 0.25))
        if _orphaned_group(proc):
            _signal_group(proc, "kill")
    forget(proc)
    return proc.returncode


def forget(proc):
    with _lock:
        _live.discard(proc)


def stop_all(grace: float = 5.0):
    with _lock:
        procs = list(_live)
    for p in procs:
        if p.poll() is None:
            _signal_group(p, "term")
    deadline = time.monotonic() + grace
    for p in procs:
        try:
            p.wait(timeout=max(0.1, deadline - time.monotonic()))
        except subprocess.TimeoutExpired:
            pass
        stop(p, grace=0)


def install_signal_handlers():
    """SIGTERM/SIGHUP behave like Ctrl-C so teardown always runs."""
    def handler(signum, frame):
        raise KeyboardInterrupt()
    previous = {}
    if threading.current_thread() is threading.main_thread():
        for name in ("SIGTERM", "SIGHUP"):
            sig = getattr(signal, name, None)
            if sig is not None:
                previous[sig] = signal.signal(sig, handler)
    return previous


def restore_signal_handlers(previous):
    for sig, old in previous.items():
        signal.signal(sig, old)
