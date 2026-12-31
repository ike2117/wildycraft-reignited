"""The single Gradle invocation (static checks, packaged-jar probes, launch specs) and its results."""
from __future__ import annotations

import hashlib
import json
import os
import re
import shutil
import subprocess
import threading
import time
from pathlib import Path

from . import procs
from .manifest import target_slug

_FAILED_TASK = re.compile(r"(?:^> Task (\S+) FAILED|Execution failed for task '([^']+)')")

SOURCE_PATHS = (
    "build.gradle",
    "settings.gradle",
    "stonecutter.gradle",
    "gradle.properties",
    "gradle",
    "versions",
    "common/build.gradle",
    "common/gradle.properties",
    "common/src",
    "common/versions",
    "common/packs",
    "forge/build.gradle",
    "forge/gradle.properties",
    "forge/versions",
    "forge/src",
    "neoforge/build.gradle",
    "neoforge/gradle.properties",
    "neoforge/versions",
    "neoforge/src",
    "qa/agent",
    "qa/tests.json",
)
_IGNORED_DIRS = {"build", ".gradle", "__pycache__"}
_OTHER_WOODS_ENV = "ORG_GRADLE_PROJECT_qaOtherWoods"
_OTHER_WOODS_PROP = "-Dwildycraft.qa.other_woods="
_WAYSTONES_FILES_ENV = "ORG_GRADLE_PROJECT_qaWaystonesFiles"
_WAYSTONES_FILES_PROP = "-Dwildycraft.qa.waystones_files="


def gradlew(root):
    return root / ("gradlew.bat" if os.name == "nt" else "gradlew")


def spec_filename(target, side="client"):
    slug = target_slug(target)
    return "%s-server.json" % slug if side == "server" else "%s.json" % slug


def stamp_filename(target, side="client"):
    return "built-%s-%s.json" % (target_slug(target), side)


def spec_cache_dir(root):
    return Path(root) / "build" / "qa" / "runner-cache"


def current_other_woods():
    """Effective optional-mods mode requested via ORG_GRADLE_PROJECT_qaOtherWoods (default 'none')."""
    value = os.environ.get(_OTHER_WOODS_ENV, "").strip()
    return value or "none"


def source_inventory(root):
    """Return sorted [[rel_posix_path, size, mtime_ns], ...] for all tracked build/source inputs.

    Fails closed by raising OSError if any input cannot be read or walked."""
    root = Path(root)
    entries = []
    for rel in SOURCE_PATHS:
        path = root / rel
        if not path.exists():
            continue
        if path.is_file():
            st = path.stat()
            entries.append([rel, st.st_size, st.st_mtime_ns])
        elif path.is_dir():
            def onerror(err):
                raise err
            for dirpath, dirnames, filenames in os.walk(path, onerror=onerror):
                dirnames[:] = sorted(d for d in dirnames if d not in _IGNORED_DIRS)
                for name in sorted(filenames):
                    fpath = Path(dirpath) / name
                    st = fpath.stat()
                    entries.append([fpath.relative_to(root).as_posix(), st.st_size, st.st_mtime_ns])
    entries.sort(key=lambda e: e[0])
    return entries


def _spec_property(spec_bytes, prefix, default):
    try:
        data = json.loads(spec_bytes.decode("utf-8"))
        cmd = data.get("command") or []
    except (UnicodeDecodeError, ValueError, AttributeError):
        return None
    for arg in reversed(cmd):
        if isinstance(arg, str) and arg.startswith(prefix):
            return arg[len(prefix):]
    return default


def _diff_inventory(old_inv, new_inv):
    old_map = {e[0]: (e[1], e[2]) for e in old_inv}
    new_map = {e[0]: (e[1], e[2]) for e in new_inv}
    for path in sorted(set(old_map) | set(new_map)):
        if path not in old_map:
            return "%s was added" % path
        if path not in new_map:
            return "%s was deleted" % path
        if old_map[path] != new_map[path]:
            return "%s changed" % path
    return None


def command(root, run_dir, targets, *, static, packaged, daemon=True, sides=("client",), spec_dir=None):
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
    out_specs = spec_dir if spec_dir is not None else (run_dir / "specs")
    argv += ["-PqaSpecDir=%s" % out_specs, "-PqaTargets=%s" % ",".join(targets)]
    sides = tuple(sides)
    if sides and sides != ("client",):
        argv.append("-PqaSides=%s" % ",".join(sides))
    return argv


def cache_specs(root, run_dir, targets, sides, inventory=None, other_woods=None):
    """Copy exported specs into build/qa/runner-cache and write JSON freshness stamps for --skip-build.

    `inventory` should be captured BEFORE Gradle runs so edits during a build cannot be marked fresh."""
    cache = spec_cache_dir(root)
    cache.mkdir(parents=True, exist_ok=True)
    src_dir = Path(run_dir) / "specs"
    if inventory is None:
        inventory = source_inventory(root)
    if other_woods is None:
        other_woods = current_other_woods()
    for target in targets:
        for side in sides:
            spec_file = src_dir / spec_filename(target, side)
            if spec_file.is_file():
                raw = spec_file.read_bytes()
                shutil.copy2(spec_file, cache / spec_file.name)
                stamp = {
                    "schema": 1,
                    "target": target,
                    "side": side,
                    "other_woods": other_woods,
                    "spec_sha256": hashlib.sha256(raw).hexdigest(),
                    "inventory": inventory,
                }
                (cache / stamp_filename(target, side)).write_text(
                    json.dumps(stamp, separators=(",", ":")) + "\n", encoding="utf-8")


def reuse_cached_specs(root, run_dir, targets, sides):
    """Copy cached specs from build/qa/runner-cache into run_dir/specs for a --skip-build run."""
    cache = spec_cache_dir(root)
    dst_dir = Path(run_dir) / "specs"
    dst_dir.mkdir(parents=True, exist_ok=True)
    for target in targets:
        for side in sides:
            name = spec_filename(target, side)
            shutil.copy2(cache / name, dst_dir / name)


def check_skip_build(root, targets, sides):
    """Verify build/qa/runner-cache has fresh specs & build stamps for every (target, side).

    Returns (ok, error_message)."""
    root = Path(root)
    cache = spec_cache_dir(root)
    try:
        current_inv = source_inventory(root)
    except OSError as e:
        return False, "cannot use --skip-build: failed to scan sources: %s" % e
    wanted_woods = current_other_woods()
    checked = 0
    for target in targets:
        for side in sides:
            spec_path = cache / spec_filename(target, side)
            stamp_path = cache / stamp_filename(target, side)
            if not spec_path.is_file() or not stamp_path.is_file():
                return False, (
                    "cannot use --skip-build: missing cached %s spec for %s in %s "
                    "(run once without --skip-build first)" % (side, target, cache))
            try:
                spec_bytes = spec_path.read_bytes()
                stamp = json.loads(stamp_path.read_text(encoding="utf-8"))
            except (OSError, ValueError) as e:
                return False, "cannot use --skip-build: unreadable cached spec/stamp for %s (%s): %s" % (
                    target, side, e)
            if not isinstance(stamp, dict) or stamp.get("schema") != 1:
                return False, "cannot use --skip-build: stale stamp format for %s (%s)" % (target, side)
            if stamp.get("other_woods", "none") != wanted_woods:
                return False, (
                    "cannot use --skip-build: cached %s spec for %s was built with qaOtherWoods=%s, "
                    "not %s (rerun without --skip-build)"
                    % (side, target, stamp.get("other_woods", "none"), wanted_woods))
            actual_woods = _spec_property(spec_bytes, _OTHER_WOODS_PROP, "none")
            if actual_woods != wanted_woods:
                return False, (
                    "cannot use --skip-build: cached %s spec for %s carries qaOtherWoods=%s, "
                    "not %s (rerun without --skip-build)" % (side, target, actual_woods, wanted_woods))
            files = _spec_property(spec_bytes, _WAYSTONES_FILES_PROP, "")
            wanted_files = os.environ.get(_WAYSTONES_FILES_ENV, "")
            if files != wanted_files:
                return False, (
                    "cannot use --skip-build: cached %s spec for %s was built with qaWaystonesFiles=%s, "
                    "not %s (rerun without --skip-build)" % (side, target, files or "none", wanted_files or "none"))
            if hashlib.sha256(spec_bytes).hexdigest() != stamp.get("spec_sha256"):
                return False, (
                    "cannot use --skip-build: cached %s spec for %s was modified outside the runner "
                    "(rerun without --skip-build)" % (side, target))
            diff = _diff_inventory(stamp.get("inventory", []), current_inv)
            if diff is not None:
                return False, (
                    "cannot use --skip-build: %s since the cached QA specs were built "
                    "(rerun without --skip-build)" % diff)
            checked += 1
    if checked == 0:
        return False, "cannot use --skip-build: no target specs selected"
    return True, None


def stop_daemon(root, say, timeout=30.0):
    """Run `./gradlew --stop` to free RAM when concurrent QA processes need it."""
    say("[gradle] stopping daemon to free memory for QA processes")
    argv = [str(gradlew(root)), "--stop"]
    try:
        proc = procs.start(argv, cwd=root, env=dict(os.environ),
                           stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    except OSError:
        return None
    try:
        proc.wait(timeout=timeout)
    except subprocess.TimeoutExpired:
        procs.stop(proc, grace=5.0)
    else:
        procs.forget(proc)
    return proc.returncode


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
