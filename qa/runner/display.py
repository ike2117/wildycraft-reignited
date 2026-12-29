"""One private Xvfb display per client on Linux."""
from __future__ import annotations

import os
import select
import shutil
import subprocess
import sys
import time

from . import procs

SCREEN = "1280x720x24"
START_TIMEOUT = 20.0

INSTALL_HINT = (
    "No Xvfb found. Install it (Debian/Ubuntu: sudo apt install xvfb; "
    "Fedora: sudo dnf install xorg-x11-server-Xvfb; Arch: sudo pacman -S xorg-server-xvfb), "
    "put a local-Xvfb or Xvfb build on PATH, or set XVFB_BIN to its absolute path.")


class DisplayError(Exception):
    pass


def needs_xvfb() -> bool:
    return sys.platform.startswith("linux")


def find_xvfb() -> str:
    """XVFB_BIN, then local-Xvfb, then Xvfb on PATH."""
    explicit = os.environ.get("XVFB_BIN")
    if explicit:
        if os.path.isfile(explicit) and os.access(explicit, os.X_OK):
            return os.path.abspath(explicit)
        found = shutil.which(explicit)
        if found:
            return found
        raise DisplayError("XVFB_BIN=%s is not an executable file" % explicit)
    for name in ("local-Xvfb", "Xvfb"):
        found = shutil.which(name)
        if found:
            return found
    raise DisplayError(INSTALL_HINT)


class Xvfb:
    """Context manager: starts Xvfb on a free display picked by Xvfb itself (-displayfd)."""

    def __init__(self, binary: str, log_path):
        self.binary, self.log_path = binary, log_path
        self.proc, self.display = None, None

    def __enter__(self):
        read_fd, write_fd = os.pipe()
        log = open(self.log_path, "ab")
        try:
            self.proc = procs.start(
                [self.binary, "-displayfd", str(write_fd), "-screen", "0", SCREEN,
                 "-nolisten", "tcp", "-noreset"],
                stdout=log, stderr=subprocess.STDOUT, pass_fds=(write_fd,))
        except OSError as e:
            os.close(read_fd)
            raise DisplayError("cannot start %s: %s" % (self.binary, e))
        finally:
            os.close(write_fd)
            log.close()
        try:
            self.display = self._read_display(read_fd)
        except DisplayError:
            procs.stop(self.proc, grace=2)
            raise
        finally:
            os.close(read_fd)
        return self

    def _read_display(self, fd) -> str:
        data, deadline = b"", time.monotonic() + START_TIMEOUT
        while time.monotonic() < deadline:
            if self.proc.poll() is not None:
                break
            ready, _, _ = select.select([fd], [], [], 0.2)
            if ready:
                chunk = os.read(fd, 64)
                if not chunk:
                    break
                data += chunk
                if data.endswith(b"\n"):
                    number = data.strip().decode("ascii", "replace")
                    if number.isdigit():
                        return ":" + number
                    break
        raise DisplayError("%s did not report a display (exit %s); see %s"
                           % (self.binary, self.proc.poll(), self.log_path))

    def __exit__(self, *exc):
        if self.proc is not None:
            procs.stop(self.proc, grace=5)
        return False


def client_env(base: dict, display, *, lp_threads=None) -> dict:
    """Host environment for a client on `display` (None = leave the host display alone)."""
    env = dict(base)
    if display is not None:
        env["DISPLAY"] = display
        # A fresh Xvfb has no cookie; a stale XAUTHORITY from the host breaks the connection.
        env.pop("XAUTHORITY", None)
        # GLFW must use the private X display, never the host's Wayland session.
        env.pop("WAYLAND_DISPLAY", None)
        if lp_threads is not None and lp_threads >= 1:
            env.setdefault("LP_NUM_THREADS", str(lp_threads))
    env.setdefault("ALSOFT_DRIVERS", "null")
    return env
