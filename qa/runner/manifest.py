"""Targets and the qa/tests.json test manifest."""
from __future__ import annotations

import json
import re
from pathlib import Path

# Every dev client this branch ships (see settings.gradle and gradle/qa.gradle).
TARGETS = (
    "forge:1.20.1",
    "neoforge:1.21.1",
    "neoforge:26.1.2",
)

_ID = re.compile(r"^[a-z][a-z0-9]*\.[a-z0-9][a-z0-9_.-]*$")
_PNG = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.-]*\.png$")


class ManifestError(Exception):
    pass


def target_slug(target: str) -> str:
    """neoforge:26.1.2 -> neoforge-26.1.2 (used for spec files and run folders)."""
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
    """Return the tests in manifest order, validated.

    Each is {"id": str, "screenshots": [str], "pictures": [str], "only_with_pictures": bool}: what it takes in every run, what
    it takes on top with --pictures, and whether it only runs with that or when it is named."""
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
        shots, more, only = entry.get("screenshots", []), entry.get("pictures", []), entry.get("only_with_pictures", False)
        if not isinstance(shots, list) or not isinstance(more, list):
            raise ManifestError("%s screenshots and pictures must be lists" % where)
        if not isinstance(only, bool) or only and more:
            raise ManifestError("%s: only_with_pictures must be true or false, and leaves no use for pictures" % where)
        for name in shots + more:
            if not isinstance(name, str) or not _PNG.match(name):
                raise ManifestError("%s has invalid screenshot name %r (plain *.png basename)"
                                    % (where, name))
            if name in seen_shots:
                raise ManifestError("%s reuses screenshot name %s" % (where, name))
            seen_shots.add(name)
        out.append({"id": tid, "screenshots": list(shots), "pictures": list(more), "only_with_pictures": only})
    return out


def select_tests(manifest: list, suites: list, test_ids: list, pictures: bool = False) -> list:
    """Union of --suite and --test selections in manifest order, each {"id", "screenshots"} with all that it has to take.

    With neither, everything but the tests that need --pictures, unless that is given."""
    chosen = _chosen(manifest, suites, test_ids, pictures)
    return [{"id": t["id"], "screenshots": t["screenshots"] + (t["pictures"] if pictures else [])} for t in chosen]


def _chosen(manifest, suites, test_ids, pictures):
    if not suites and not test_ids:
        return [t for t in manifest if pictures or not t["only_with_pictures"]]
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
