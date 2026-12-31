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
SIDES = ("client", "server", "server_without_pictures")

_ID = re.compile(r"^[a-z][a-z0-9]*\.[a-z0-9][a-z0-9_.-]*$")
_PNG = re.compile(r"^[A-Za-z0-9][A-Za-z0-9_.-]*\.png$")
_TAG = re.compile(r"^[a-z0-9-]+$")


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


def all_tags(manifest: list) -> list[str]:
    """Sorted unique list of all tags defined across the manifest."""
    return sorted({tag for t in manifest for tag in t.get("tags", ())})


def can_run_on_server(selected_test: dict) -> bool:
    """Whether a selected test entry can execute on a headless dedicated server."""
    side = selected_test.get("side", "client")
    if side == "server":
        return True
    if side == "server_without_pictures":
        return not selected_test.get("pictures_enabled", False)
    return False


def load_manifest(path: Path) -> list:
    """Return the tests in manifest order, validated.

    Each is {"id": str, "screenshots": [str], "pictures": [str], "only_with_pictures": bool,
    "tags": [str], "side": str}: what it takes in every run, what it takes on top with --pictures,
    whether it only runs with that or when it is named, its tags, and which side can run it."""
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
        more = entry.get("pictures", [])
        other_woods_shots = entry.get("other_woods_screenshots", [])
        waystones_shots = entry.get("waystones_screenshots", [])
        only = entry.get("only_with_pictures", False)
        if not isinstance(shots, list) or not isinstance(more, list) or not isinstance(other_woods_shots, list) \
                or not isinstance(waystones_shots, list):
            raise ManifestError("%s screenshots, pictures, other_woods_screenshots and waystones_screenshots must be lists" % where)
        if not isinstance(only, bool) or only and more:
            raise ManifestError("%s: only_with_pictures must be true or false, and leaves no use for pictures" % where)
        for name in shots + more + other_woods_shots + waystones_shots:
            if not isinstance(name, str) or not _PNG.match(name):
                raise ManifestError("%s has invalid screenshot name %r (plain *.png basename)"
                                    % (where, name))
            if name in seen_shots:
                raise ManifestError("%s reuses screenshot name %s" % (where, name))
            seen_shots.add(name)
        tags = entry.get("tags", [])
        if not isinstance(tags, list):
            raise ManifestError("%s tags must be a list" % where)
        seen_tags = set()
        for tag in tags:
            if not isinstance(tag, str) or not _TAG.match(tag):
                raise ManifestError("%s has invalid tag %r (expected lowercase [a-z0-9-]+)" % (where, tag))
            if tag in seen_tags:
                raise ManifestError("%s duplicates tag %r" % (where, tag))
            seen_tags.add(tag)
        side = entry.get("side", "client")
        if not isinstance(side, str) or side not in SIDES:
            raise ManifestError("%s has invalid side %r (expected one of: %s)"
                                % (where, side, ", ".join(SIDES)))
        out.append({
            "id": tid,
            "screenshots": list(shots),
            "pictures": list(more),
            "other_woods_screenshots": list(other_woods_shots),
            "waystones_screenshots": list(waystones_shots),
            "only_with_pictures": only,
            "tags": list(tags),
            "side": side,
        })
    return out


def _matches_pictures_for(entry: dict, pictures_for: set[str]) -> bool:
    if not pictures_for:
        return False
    return suite_of(entry["id"]) in pictures_for or any(tag in pictures_for for tag in entry.get("tags", ()))


def select_tests(manifest: list, suites: list, test_ids: list, pictures: bool = False, *,
                 tags=(), exclude_tags=(), pictures_for=(), other_woods="none") -> list:
    """Union of --suite, --tag and --test selections in manifest order, minus --exclude-tag.

    Each returned item is {"id", "screenshots", "pictures_enabled", "side"}.
    With none of suites/tags/test_ids, everything except only_with_pictures tests unless --pictures
    is set or a test matches --pictures-for."""
    chosen, pic_for_set = _chosen(manifest, suites, test_ids, pictures, tags, exclude_tags, pictures_for)
    extra_other = other_woods in ("planks", "compat")
    out = []
    for t in chosen:
        pic_on = bool(pictures or _matches_pictures_for(t, pic_for_set))
        shots = list(t["screenshots"]) + (list(t["pictures"]) if pic_on else [])
        if extra_other:
            shots += list(t.get("other_woods_screenshots", ()))
        if other_woods == "waystones":
            shots += list(t.get("waystones_screenshots", ()))
        out.append({
            "id": t["id"],
            "screenshots": shots,
            "pictures_enabled": pic_on,
            "side": t.get("side", "client"),
        })
    return out


def _chosen(manifest, suites, test_ids, pictures, tags, exclude_tags, pictures_for):
    known_ids = [t["id"] for t in manifest]
    known_suites = sorted({suite_of(t) for t in known_ids})
    known_tags = all_tags(manifest)
    for s in suites:
        if s not in known_suites:
            raise ManifestError("unknown suite '%s'; known suites: %s" % (s, ", ".join(known_suites)))
    for t in test_ids:
        if t not in known_ids:
            close = [k for k in known_ids if suite_of(k) == suite_of(t)] or known_ids
            raise ManifestError("unknown test '%s'; known tests include: %s"
                                % (t, ", ".join(close[:12])))
    for tag in tags:
        if tag not in known_tags:
            raise ManifestError("unknown tag '%s'; known tags: %s"
                                % (tag, ", ".join(known_tags) if known_tags else "(none)"))
    for tag in exclude_tags:
        if tag not in known_tags:
            raise ManifestError("unknown tag '%s' in --exclude-tag; known tags: %s"
                                % (tag, ", ".join(known_tags) if known_tags else "(none)"))
    pic_for_set = set(pictures_for)
    known_pic_names = set(known_suites) | set(known_tags)
    for name in pictures_for:
        if name not in known_pic_names:
            raise ManifestError("unknown --pictures-for '%s'; choose a known suite (%s) or tag (%s)"
                                % (name, ", ".join(known_suites), ", ".join(known_tags) if known_tags else "(none)"))

    if not suites and not test_ids and not tags:
        chosen = [t for t in manifest
                  if pictures or not t["only_with_pictures"] or _matches_pictures_for(t, pic_for_set)]
    else:
        tag_set = set(tags)
        chosen = [t for t in manifest
                  if t["id"] in test_ids
                  or suite_of(t["id"]) in suites
                  or any(tag in tag_set for tag in t.get("tags", ()))]

    if exclude_tags:
        excl = set(exclude_tags)
        chosen = [t for t in chosen if not any(tag in excl for tag in t.get("tags", ()))]
        if not chosen:
            raise ManifestError("no tests left after excluding tags: %s" % ", ".join(exclude_tags))
    elif not chosen:
        raise ManifestError("no tests selected")
    return chosen, pic_for_set
