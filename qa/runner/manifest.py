"""Targets and the qa/tests.json test manifest."""
from __future__ import annotations

import json
import re
from pathlib import Path

# Every dev client this branch ships (see settings.gradle and gradle/qa.gradle).
TARGETS = (
    "fabric:1.20.1",
    "fabric:1.21.1",
    "fabric:26.1.2",
    "forge:1.20.1",
    "neoforge:1.21.1",
    "neoforge:26.1.2",
)

_ID = re.compile(r"^[a-z][a-z0-9]*\.[a-z0-9][a-z0-9_.-]*$")
_PNG = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.-]*\.png$")


class ManifestError(Exception):
    pass


def target_slug(target: str) -> str:
    """fabric:26.1.2 -> fabric-26.1.2 (used for spec files and run folders)."""
    return target.replace(":", "-")


def normalize_target(value: str) -> str:
    value = value.strip()
    for target in TARGETS:
        if value in (target, target_slug(target)):
            return target
    raise ManifestError(
        "unknown target '%s'; choose from: %s" % (value, ", ".join(TARGETS)))


def suite_of(test_id: str) -> str:
    return test_id.split(".", 1)[0]


def load_manifest(path: Path) -> list:
    """Return [{"id": str, "screenshots": [str]}] in manifest order, validated."""
    if not path.is_file():
        raise ManifestError(
            "%s not found. The gameplay test manifest is created with the QA client "
            "code; check that your checkout is complete." % path)
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except (OSError, ValueError) as e:
        raise ManifestError("cannot read %s: %s" % (path, e))
    tests = data.get("tests") if isinstance(data, dict) else None
    if not isinstance(tests, list) or not tests:
        raise ManifestError('%s must be {"tests": [...]} with at least one test' % path)
    seen_ids, seen_shots, out = set(), set(), []
    for i, entry in enumerate(tests):
        where = "%s tests[%d]" % (path.name, i)
        if not isinstance(entry, dict):
            raise ManifestError("%s is not an object" % where)
        tid = entry.get("id")
        if not isinstance(tid, str) or not _ID.match(tid):
            raise ManifestError("%s has invalid id %r (expected e.g. smoke.world)" % (where, tid))
        if tid in seen_ids:
            raise ManifestError("%s duplicates id %s" % (where, tid))
        seen_ids.add(tid)
        shots = entry.get("screenshots", [])
        if not isinstance(shots, list):
            raise ManifestError("%s screenshots must be a list" % where)
        for name in shots:
            if not isinstance(name, str) or not _PNG.match(name):
                raise ManifestError("%s has invalid screenshot name %r (plain *.png basename)"
                                    % (where, name))
            if name in seen_shots:
                raise ManifestError("%s reuses screenshot name %s" % (where, name))
            seen_shots.add(name)
        out.append({"id": tid, "screenshots": list(shots)})
    return out


def select_tests(manifest: list, suites: list, test_ids: list) -> list:
    """Union of --suite and --test selections in manifest order; everything if neither."""
    if not suites and not test_ids:
        return list(manifest)
    known_ids = [t["id"] for t in manifest]
    known_suites = sorted({suite_of(t) for t in known_ids})
    for s in suites:
        if s not in known_suites:
            raise ManifestError("unknown suite '%s'; known suites: %s" % (s, ", ".join(known_suites)))
    for t in test_ids:
        if t not in known_ids:
            close = [k for k in known_ids if suite_of(k) == suite_of(t)] or known_ids
            raise ManifestError("unknown test '%s'; known tests include: %s"
                                % (t, ", ".join(close[:12])))
    return [t for t in manifest if t["id"] in test_ids or suite_of(t["id"]) in suites]
