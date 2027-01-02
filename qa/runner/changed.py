"""Diff-based change detection and mapping from repo paths to QA selections."""
from __future__ import annotations

import re
import subprocess
from dataclasses import dataclass
from pathlib import Path
from typing import Callable, Iterable

from .manifest import suite_of

DEFAULT_BASE_BRANCHES = ("origin/main", "main")
PRIMARY_BRANCHES = ("main", "legacy")

_QA_DIR_PREFIX = "common/src/qa/java/io/github/ike2117/wildycraft/qa/"
_QA_REGISTRY_FILES = ("QaTests.java", "QaServerTests.java")
_QA_PUT_RE = re.compile(r'\.put\(\s*"([^"]+)"\s*,\s*([A-Za-z_][A-Za-z0-9_]*)\s*::')

_DOC_EXACT = frozenset({
    "LICENSE",
    "LICENSE.md",
    "COPYING",
    "NOTICE",
    ".gitignore",
    ".gitattributes",
    ".editorconfig",
})

_CAMEL_BOUNDARY_1_RE = re.compile(r"([a-z0-9])([A-Z])")
_CAMEL_BOUNDARY_2_RE = re.compile(r"([A-Z]+)([A-Z][a-z])")

_PRAYER_RE = re.compile(
    r"(?:^|[_/])("
    r"prayer|altar|bones|boss_remains|devotion|super_restore|potion_decanting|empty_tome_slot|tome|monk|acquirable_job_site|villager_job_sites"
    r")(?:[_./]|$)"
)
_EQUIPMENT_RE = re.compile(
    r"(?:^|[_/])("
    r"equipment|armou?rs?|weapons?|scythe|whip|tentacle|scimitar|pickaxes?|hatchets?|shovels?|"
    r"hoes?|axes?|swords?|tools?|platebody|platelegs|med_helm|full_helm|chestplates?|tassets|"
    r"torso|boots|helmets?|leggings|faceguard|neitiznot|bandos|torva|obsidian|avernic|"
    r"primordial|fighter|mithril|adamant|adamantite|rune|runite|dragon|ores?|ingots?|bars?|"
    r"raw_materials|repairs_netherite|wings|tool_tier"
    r")(?:[_./]|$)"
)
_TELEPORT_RE = re.compile(r"(?:^|[_/])(chronicle|home_teleport)(?:[_./]|$)")
_WOOD_RE = re.compile(
    r"(?:^|[_/])("
    r"woods?|wooden|planks?|logs?|leaves|saplings?|signs?|shel(?:f|ves)|doors?|trapdoors?|"
    r"fences?|slabs?|stairs|boats?|chest_boat|bleached|charred|magic|maple|palm|willow|yew"
    r")(?:[_./]|$)"
)
_SAPLING_RE = re.compile(r"(?:^|[_/])saplings?(?:[_./]|$)")
# The Wilderness's obelisks with their blocks, and the Cinder Keeps.
_LANDMARK_RE = re.compile(r"wilderness_obelisk|cinder_keep|wilderness_sites|/obelisk_|/world/block/obeliskblocks?\.java$|/world/wilderness(?:placement|sites)\.java$")
# What the villages are built with. Their recipes and pictures are in the suite of the woods.
_VILLAGE_BLOCK_RE = re.compile(r"timbered_plaster|star_window|star_glass|dressed_(?:sand)?stone|/world/block/(?:villageblocks|starwindowblock|otherplanksstarwindowrecipe)\.java$")
# The villages themselves: their place, their pieces, their chests and the pools that they are drawn from.
_VILLAGE_RE = re.compile(r"/mixin/singlepoolelementaccessor\.java$|/world/(?:gielinorvillagestructure|village(?:ends|ground|lanes|piece|plan|slopes|stair|steps|style))\.java$|misthalin_village|kharidian_village|fremennik_village|morytania_village|street_(?:kharidian|fremennik|morytania)|zombie_(?:kharidian|fremennik)|/forgevillagers\.java$|/biome/villager_types\.json$|street_misthalin|/template_pool/village/")
_STONE_RE = re.compile(r"(?:^|[_/])(forinthry|stone|cinder)(?:[_./]|$)")
_FOSSIL_RE = re.compile(r"(?:^|[_/])(fossil|toadstools?|mushroom_cap)(?:[_./]|$)")
_AIR_ASSET_RE = re.compile(r"(?:^|[_/])(arctic_wind|mire_mist|swamp_bubble|arctic)(?:[_./]|$)")
_FOG_CLIENT_CLASS_RE = re.compile(r"/client/world/(?:DistantFog|FogMap|GielinorFog|GielinorHaze|ShaderPacks)[^/]*\.java$")
_WORLDGEN_CHUNK_CLASS_RE = re.compile(
    r"/world/(?:Lava|Crater|FirmLake|Wilderness|Biome|GroundBlocks|Land|Fossil|AwayFrom|Terrain|Seams|PointMemo|NearbyStructures|StructureGuards|StructureSites)[^/]*\.java$"
)


class ChangedError(Exception):
    """Raised when git change detection fails."""


@dataclass(frozen=True)
class _Rule:
    name: str
    match: Callable[[str], bool]
    suites: tuple[str, ...] = ()
    tags: tuple[str, ...] = ()
    pictures_for: Callable[[str], tuple[str, ...]] = lambda _p: ()


def _normalize_path(raw: str) -> str:
    path = raw.replace("\\", "/")
    while path.startswith("./"):
        path = path[2:]
    return path.lstrip("/")


def _token_path(path: str) -> str:
    """Split CamelCase segments and lowercase so Java class names match token regexes."""
    spaced = _CAMEL_BOUNDARY_2_RE.sub(r"\1_\2", path)
    spaced = _CAMEL_BOUNDARY_1_RE.sub(r"\1_\2", spaced)
    return spaced.lower()


def _is_doc_path(path: str) -> bool:
    name = path.rsplit("/", 1)[-1]
    return (
        path.startswith(".github/")
        or name in _DOC_EXACT
        or name.lower().endswith(".md")
    )


def _is_under_assets(path: str) -> bool:
    return "/assets/" in f"/{path}"


def _is_equipment_picture(path: str) -> bool:
    low = path.lower()
    return (
        "/client/equipment/" in f"/{low}"
        or "/packs/" in f"/{low}"
        or (
            _is_under_assets(low)
            and any(seg in low for seg in ("/textures/", "/models/", "/items/", "/equipment/"))
        )
    )


def _is_prayer_picture(path: str) -> bool:
    low = path.lower()
    return "/client/prayer/" in f"/{low}" or _is_under_assets(low)


def _is_teleport_picture(path: str) -> bool:
    low = path.lower()
    return "/client/teleport/" in f"/{low}" or _is_under_assets(low)


def _is_asset_or_data(path: str) -> bool:
    padded = f"/{path}"
    return "/assets/" in padded or "/data/" in padded


def _is_wood_scope(path: str) -> bool:
    padded = f"/{path}"
    return (
        "/world/block/" in padded
        or "/compat/" in padded
        or _is_asset_or_data(path)
    )


def _is_stone_scope(path: str) -> bool:
    padded = f"/{path}"
    return "/world/block/" in padded or _is_asset_or_data(path)


def _is_distant_fog(path: str) -> bool:
    low = path.lower()
    name = path.rsplit("/", 1)[-1].lower()
    return (
        bool(_FOG_CLIENT_CLASS_RE.search(path))
        or ("/mixin/client/" in f"/{low}" and "fog" in name)
        or "assets/wildycraft/shaders/" in low
    )


def _is_boat_renderer(path: str) -> bool:
    name = path.rsplit("/", 1)[-1]
    return name in ("GielinorBoatRenderer.java", "GielinorBoatRenderers.java")


def _is_wood_match(path: str) -> bool:
    low = path.lower()
    tok = _token_path(path)
    padded = f"/{low}"
    if "/world/boat/" in padded or _is_boat_renderer(path):
        return True
    if low.endswith(("/forgewoods.java", "/neoforgewoods.java")):
        return True
    if "/compat/" in padded and "altar" in low:
        return True
    if _is_wood_scope(low) and _WOOD_RE.search(tok):
        # Avoid false positives on prayer bones (e.g. charred_bones.png) handled by prayer rule.
        return "bones" not in tok
    return False


def _wood_tags(path: str) -> tuple[str, ...]:
    if _SAPLING_RE.search(_token_path(path)):
        return ("saplings",)
    return ()


def _wood_pictures(path: str) -> tuple[str, ...]:
    if _is_under_assets(path.lower()) or _is_boat_renderer(path):
        return ("woods",)
    return ()


def _rules() -> tuple[_Rule, ...]:
    """Ordered path-mapping rules (first matching rule wins)."""
    return (
        _Rule(
            name="creative tab",
            match=lambda p: p.endswith("/WildycraftTab.java") or p == "WildycraftTab.java",
            suites=("creative",),
        ),
        _Rule(
            name="distant fog / shaders",
            match=_is_distant_fog,
            tags=("fog",),
            pictures_for=lambda _p: ("fog",),
        ),
        _Rule(
            name="boats",
            match=lambda p: "/world/boat/" in f"/{p}" or _is_boat_renderer(p),
            suites=("woods",),
            pictures_for=_wood_pictures,
        ),
        _Rule(
            name="atmosphere / air",
            match=lambda p: (
                "/client/world/" in f"/{p}"
                or (_is_under_assets(p.lower()) and bool(_AIR_ASSET_RE.search(p.lower())))
            ),
            tags=("air", "fog"),
            pictures_for=lambda _p: ("air",),
        ),
        _Rule(
            name="other-planks altar recipe",
            match=lambda p: p.endswith(("/OtherPlanksAltarRecipe.java", "/crafting/OtherPlanksRecipe.java")),
            suites=("prayer", "woods"),
        ),
        _Rule(
            name="village blocks",
            match=lambda p: bool(_VILLAGE_BLOCK_RE.search(f"/{_token_path(p)}") or _VILLAGE_BLOCK_RE.search(f"/{p.lower()}")),
            suites=("creative", "woods"),
            pictures_for=lambda p: ("woods",) if _is_under_assets(p.lower()) else (),
        ),
        _Rule(
            name="prayer",
            match=lambda p: (
                "/prayer/" in f"/{p}"
                or p.lower().endswith(("/forgeprayer.java", "/neoforgeprayer.java"))
                or (_is_asset_or_data(p.lower()) and bool(_PRAYER_RE.search(_token_path(p))))
            ),
            suites=("prayer",),
            tags=("prayer",),  # The Monk of a village's church is in another suite.
            pictures_for=lambda p: ("prayer",) if _is_prayer_picture(p) else (),
        ),
        _Rule(
            name="teleport / chronicle",
            match=lambda p: (
                "/teleport/" in f"/{p}"
                or p.lower().endswith(("/forgehometeleport.java", "/neoforgehometeleport.java"))
                or (_is_asset_or_data(p.lower()) and bool(_TELEPORT_RE.search(_token_path(p))))
            ),
            suites=("teleport",),
            pictures_for=lambda p: ("teleport",) if _is_teleport_picture(p) else (),
        ),
        _Rule(
            name="waystones",
            # A normal run only checks that nothing depends on that mod. See qa/README.md for one with it.
            match=lambda p: bool(re.search(r"/compat/(?:Waystones(?:Rule|Hook)|VillageWaystones)\.java$|/mixin/StructureTemplatePoolAccessor\.java$|/data/waystones/", f"/{p}")),
            suites=("teleport", "waystones"),
        ),
        _Rule(
            name="footpaths",
            # Those from Lumbridge as well, which are not a part of the castle.
            match=lambda p: bool(re.search(r"/world/(?:Lumbridge)?Footpath", f"/{p}")),
            tags=("footpaths",),
            pictures_for=lambda p: ("footpaths",) if re.search(r"/Footpath(?:Blocks|Bridge|Feature|Marks|Spurs)", p) else (),
        ),
        _Rule(
            name="lumbridge castle",
            # With its bridge or dock. The ground, LumbridgeSite, is a matter of the map: see below.
            match=lambda p: ("/world/Lumbridge" in f"/{p}" and "/world/LumbridgeSite" not in f"/{p}")
            or p.endswith("/ChunkGeneratorMixin.java") or ("lumbridge_" in p.lower() and _is_asset_or_data(p.lower())),
            suites=("teleport",),
            tags=("lumbridge",),
            pictures_for=lambda _p: ("lumbridge",),
        ),
        _Rule(
            name="gielinor carvers",
            match=lambda p: "/world/carver/" in f"/{p}",
            tags=("worldgen-chunks",),
        ),
        _Rule(
            name="planted tree feature",
            match=lambda p: p.endswith("/PlantedTreeFeature.java"),
            tags=("trees", "saplings", "worldgen-chunks"),
        ),
        _Rule(
            name="gielinor features",
            match=lambda p: "/world/feature/" in f"/{p}",
            tags=("trees", "worldgen-chunks"),
        ),
        _Rule(
            name="wilderness landmarks",
            # Before the rules for worldgen and for stone, which would take "cinder" for its own.
            match=lambda p: bool(_LANDMARK_RE.search(f"/{p.lower()}")),
            tags=("wilderness", "worldgen-chunks"),
            pictures_for=lambda p: ("wilderness",) if _is_under_assets(p.lower()) or p.lower().endswith(".nbt") else (),
        ),
        _Rule(
            name="misthalin villages",
            # Before the rule for worldgen, which would run the tests of all lands.
            match=lambda p: bool(_VILLAGE_RE.search(f"/{p.lower()}")),
            tags=("village",),
            pictures_for=lambda _p: ("village",),
        ),
        _Rule(
            name="gielinor worldgen",
            match=lambda p: (
                "/world/Gielinor" in f"/{p}"
                or "/world/LumbridgeSite" in f"/{p}"
                or "/data/wildycraft/worldgen/" in f"/{p}"
                or "/data/wildycraft/tags/worldgen/" in f"/{p}"
                or "/data/wildycraft/dimension/" in f"/{p}"
                or "/data/wildycraft/dimension_type/gielinor" in f"/{p.lower()}"
            ),
            tags=("worldgen-map", "worldgen-chunks", "trees", "tour"),
        ),
        _Rule(
            name="gielinor structures",
            match=lambda p: bool(re.search("chaos_temple|monster_room", p.lower())) and _is_asset_or_data(p.lower()),
            tags=("wilderness", "worldgen-chunks"),
        ),
        _Rule(
            name="gielinor terrain",
            match=lambda p: bool(_WORLDGEN_CHUNK_CLASS_RE.search(f"/{p}")),
            tags=("worldgen-chunks",),
        ),
        _Rule(
            name="equipment / 3D pack",
            match=lambda p: (
                "/equipment/" in f"/{p}"
                or p.lower().startswith("common/packs/")
                or bool(re.match(r"^common/versions/[^/]+/packs/", p.lower()))
                or p.lower().endswith("/forgetooltiers.java")
                or (
                    _is_asset_or_data(p.lower())
                    and "/mineable/" not in p.lower()
                    and bool(_EQUIPMENT_RE.search(_token_path(p)))
                )
            ),
            suites=("equipment",),
            pictures_for=lambda p: ("equipment",) if _is_equipment_picture(p) else (),
        ),
        _Rule(
            name="forinthry cinder",
            match=lambda p: "forinthry_cinder" in p.lower(),
            suites=("stone",),
            tags=("wilderness",),
            pictures_for=lambda p: ("stone",) if _is_under_assets(p.lower()) else (),
        ),
        _Rule(
            name="forinthry stone",
            match=lambda p: _is_stone_scope(p.lower()) and bool(_STONE_RE.search(_token_path(p))),
            suites=("stone",),
            pictures_for=lambda p: ("stone",) if _is_under_assets(p.lower()) else (),
        ),
        _Rule(
            name="fossil island blocks",
            match=lambda p: (
                p.endswith("/FossilToadstoolsBlock.java")
                or (_is_asset_or_data(p.lower()) and bool(_FOSSIL_RE.search(_token_path(p))))
            ),
            tags=("fossil", "worldgen-chunks"),
        ),
        _Rule(
            name="woods / altars",
            match=_is_wood_match,
            suites=("woods",),
            pictures_for=_wood_pictures,
        ),
    )


_RULES = _rules()


def _run_git(root: Path, args: list[str]) -> subprocess.CompletedProcess[bytes]:
    cmd = ["git", "-C", str(root), *args]
    try:
        return subprocess.run(cmd, capture_output=True, check=False)
    except OSError as exc:
        raise ChangedError("cannot run git: %s" % exc) from exc


def _decode_err(proc: subprocess.CompletedProcess[bytes]) -> str:
    text = proc.stderr.decode("utf-8", errors="replace").strip()
    if text:
        return text
    return "exit status %d" % proc.returncode


def _parse_nul_paths(data: bytes) -> list[str]:
    out: list[str] = []
    for chunk in data.split(b"\0"):
        if not chunk:
            continue
        out.append(_normalize_path(chunk.decode("utf-8", errors="surrogateescape")))
    return out


def _verify_ref(root: Path, ref: str) -> str:
    if ref.startswith("-"):
        raise ChangedError("invalid git ref %r" % (ref,))
    proc = _run_git(root, ["rev-parse", "--verify", "%s^{commit}" % ref])
    if proc.returncode != 0:
        raise ChangedError("invalid git ref %r: %s" % (ref, _decode_err(proc)))
    return proc.stdout.decode("ascii", errors="replace").strip()


def _default_base(root: Path) -> tuple[str, str]:
    branch_proc = _run_git(root, ["rev-parse", "--abbrev-ref", "HEAD"])
    if branch_proc.returncode != 0:
        raise ChangedError("cannot determine git HEAD: %s" % _decode_err(branch_proc))
    branch = branch_proc.stdout.decode("utf-8", errors="replace").strip()
    if branch not in (*PRIMARY_BRANCHES, "HEAD"):
        for candidate in DEFAULT_BASE_BRANCHES:
            mb = _run_git(root, ["merge-base", "HEAD", candidate])
            if mb.returncode == 0:
                sha = mb.stdout.decode("ascii", errors="replace").strip()
                if sha:
                    return sha, "merge-base with %s (%s)" % (candidate, sha[:10])
    return "HEAD", "HEAD"


def changed_files(root: Path, ref: str | None = None) -> tuple[list[str], str]:
    """Return (sorted unique repo-relative POSIX paths changed, human-readable base description).

    - When ref is provided (non-empty string): diff `ref` against working tree
      plus untracked non-ignored files. Raise ChangedError if git fails or ref is invalid.
    - When ref is None or "":
      On a feature branch (not main/legacy), diff against merge-base with origin/main
      (falling back to main) if available; otherwise diff against HEAD.
    """
    root = Path(root)
    cleaned_ref = ref.strip() if ref is not None else ""
    if cleaned_ref:
        sha = _verify_ref(root, cleaned_ref)
        diff_target = cleaned_ref
        desc = "%s (%s)" % (cleaned_ref, sha[:10])
    else:
        diff_target, desc = _default_base(root)

    diff_proc = _run_git(root, ["diff", "--no-renames", "--name-only", "-z", diff_target, "--"])
    if diff_proc.returncode != 0:
        raise ChangedError("git diff against %s failed: %s" % (diff_target, _decode_err(diff_proc)))

    untracked_proc = _run_git(root, ["ls-files", "--others", "--exclude-standard", "-z"])
    if untracked_proc.returncode != 0:
        raise ChangedError("git ls-files failed: %s" % _decode_err(untracked_proc))

    paths = set(_parse_nul_paths(diff_proc.stdout))
    paths.update(_parse_nul_paths(untracked_proc.stdout))
    return sorted(paths), desc


def _load_qa_class_map(root: Path | None) -> dict[str, list[str]]:
    """Parse QaTests.java (and QaServerTests.java if present) into {ClassName: [test_ids]}."""
    if root is None:
        return {}
    qa_dir = Path(root) / _QA_DIR_PREFIX
    mapping: dict[str, list[str]] = {}
    for filename in _QA_REGISTRY_FILES:
        registry = qa_dir / filename
        if not registry.is_file():
            continue
        try:
            text = registry.read_text(encoding="utf-8")
        except OSError:
            continue
        for test_id, class_name in _QA_PUT_RE.findall(text):
            ids = mapping.setdefault(class_name, [])
            if test_id not in ids:
                ids.append(test_id)
    return mapping


def _add_unique(target: list[str], value: str) -> None:
    if value not in target:
        target.append(value)


def _add_smoke_fallback(
    suites: set[str],
    tags: set[str],
    known_suites: set[str],
    known_tags: set[str],
) -> str | None:
    if "smoke" in known_tags:
        tags.add("smoke")
        return "tag smoke"
    if "smoke" in known_suites:
        suites.add("smoke")
        return "suite smoke"
    return None


def _match_qa_file(
    path: str,
    qa_map: dict[str, list[str]],
    known_tests: set[str],
    known_suites: set[str],
    known_tags: set[str],
    tests: set[str],
    pictures_for: set[str],
    reasons: list[str],
) -> bool:
    if not path.startswith(_QA_DIR_PREFIX) or not path.endswith(".java"):
        return False
    filename = path[len(_QA_DIR_PREFIX):]
    if "/" in filename or filename in _QA_REGISTRY_FILES:
        return False
    class_name = filename[:-5]
    matched = [tid for tid in qa_map.get(class_name, ()) if tid in known_tests]
    if not matched:
        return False
    tests.update(matched)
    extra = ""
    if class_name == "GielinorTourTests" and "tour" in known_tags:
        pictures_for.add("tour")
        extra = " + pictures_for tour"
    _add_unique(reasons, "%s -> test(s) %s%s" % (class_name, ", ".join(matched), extra))
    return True


def _apply_rules(
    path: str,
    suites: set[str],
    tags: set[str],
    pictures_for: set[str],
    reasons: list[str],
    known_suites: set[str],
    known_tags: set[str],
) -> bool:
    for rule in _RULES:
        if not rule.match(path):
            continue
        picked_suites = [s for s in rule.suites if s in known_suites]
        picked_tags = [t for t in rule.tags if t in known_tags]
        if rule.name == "woods / altars":
            picked_tags.extend(t for t in _wood_tags(path) if t in known_tags)
        picked_pics = [p for p in rule.pictures_for(path) if p in known_suites or p in known_tags]
        suites.update(picked_suites)
        tags.update(picked_tags)
        pictures_for.update(picked_pics)
        parts: list[str] = []
        if picked_suites:
            parts.append("suite " + ", ".join(picked_suites))
        if picked_tags:
            parts.append("tag " + ", ".join(picked_tags))
        if picked_pics:
            parts.append("pictures for " + ", ".join(picked_pics))
        label = ", ".join(parts) if parts else "no matching known suite/tag"
        _add_unique(reasons, "%s (%s) -> %s" % (rule.name, path, label))
        return True
    return False


def _format_unmatched_warning(unmatched: list[str], fallback: str | None) -> str:
    shown = ", ".join(unmatched[:8])
    extra = " (+%d more)" % (len(unmatched) - 8) if len(unmatched) > 8 else ""
    note = "shared or unmapped file(s): %s%s; a broader or full QA run may be needed" % (shown, extra)
    if fallback:
        note += " (included %s)" % fallback
    return note


def _finalize_selection(
    suites: set[str],
    tags: set[str],
    tests: set[str],
    pictures_for: set[str],
    reasons: list[str],
    warnings: list[str],
    matched_paths: list[str],
    unmatched_paths: list[str],
    doc_paths: list[str],
    known_suites: set[str],
    known_tags: set[str],
    known_tests: set[str],
) -> dict:
    if unmatched_paths:
        fallback = _add_smoke_fallback(suites, tags, known_suites, known_tags)
        warnings.append(_format_unmatched_warning(unmatched_paths, fallback))

    if not matched_paths and not unmatched_paths and doc_paths:
        fallback = _add_smoke_fallback(suites, tags, known_suites, known_tags)
        desc = fallback or "none available"
        warnings.append(
            "only docs/non-code file(s) changed (%d); no gameplay files changed, falling back to %s"
            % (len(doc_paths), desc)
        )
        if fallback:
            _add_unique(reasons, "docs-only change -> %s" % fallback)

    filtered_suites = sorted(s for s in suites if s in known_suites)
    filtered_tags = sorted(t for t in tags if t in known_tags)
    filtered_tests = sorted(t for t in tests if t in known_tests)
    known_pic_targets = known_suites | known_tags
    filtered_pics = sorted(p for p in pictures_for if p in known_pic_targets)

    if not (filtered_suites or filtered_tags or filtered_tests):
        fallback = _add_smoke_fallback(suites, tags, known_suites, known_tags)
        filtered_suites = sorted(s for s in suites if s in known_suites)
        filtered_tags = sorted(t for t in tags if t in known_tags)
        if not warnings:
            desc = fallback or "none available"
            warnings.append("no matching gameplay tests selected; falling back to %s" % desc)
        if fallback:
            _add_unique(reasons, "empty selection fallback -> %s" % fallback)

    return {
        "suites": filtered_suites,
        "tags": filtered_tags,
        "tests": filtered_tests,
        "pictures_for": filtered_pics,
        "reasons": reasons,
        "warnings": warnings,
        "matched_paths": matched_paths,
        "unmatched_paths": unmatched_paths,
    }


def select_from_paths(
    paths: list[str],
    known_suites: set[str],
    known_tags: set[str],
    known_tests: set[str],
    root: Path | None = None,
) -> dict:
    """Map repo-relative POSIX paths to QA selection."""
    qa_map = _load_qa_class_map(root)
    suites: set[str] = set()
    tags: set[str] = set()
    tests: set[str] = set()
    pictures_for: set[str] = set()
    reasons: list[str] = []
    warnings: list[str] = []
    matched_paths: list[str] = []
    unmatched_paths: list[str] = []
    doc_paths: list[str] = []

    seen: set[str] = set()
    for raw in paths:
        path = _normalize_path(raw)
        if not path or path in seen:
            continue
        seen.add(path)
        if _is_doc_path(path):
            doc_paths.append(path)
            continue
        if _match_qa_file(path, qa_map, known_tests, known_suites, known_tags, tests, pictures_for, reasons):
            matched_paths.append(path)
            continue
        if _apply_rules(path, suites, tags, pictures_for, reasons, known_suites, known_tags):
            matched_paths.append(path)
            continue
        unmatched_paths.append(path)

    return _finalize_selection(
        suites=suites,
        tags=tags,
        tests=tests,
        pictures_for=pictures_for,
        reasons=reasons,
        warnings=warnings,
        matched_paths=matched_paths,
        unmatched_paths=unmatched_paths,
        doc_paths=doc_paths,
        known_suites=known_suites,
        known_tags=known_tags,
        known_tests=known_tests,
    )


def _known_from_manifest(manifest: Iterable[dict]) -> tuple[set[str], set[str], set[str]]:
    known_tests: set[str] = set()
    known_suites: set[str] = set()
    known_tags: set[str] = set()
    for entry in manifest:
        if not isinstance(entry, dict):
            continue
        tid = entry.get("id")
        if isinstance(tid, str) and tid:
            known_tests.add(tid)
            known_suites.add(suite_of(tid))
        entry_tags = entry.get("tags", ())
        if isinstance(entry_tags, (list, tuple, set)):
            for tag in entry_tags:
                if isinstance(tag, str) and tag:
                    known_tags.add(tag)
    return known_suites, known_tags, known_tests


def select_changed(root: Path, manifest: list, ref: str | None = None) -> dict:
    """Call changed_files(root, ref) and select_from_paths(...), returning the same dict plus 'base'."""
    root = Path(root)
    paths, base = changed_files(root, ref)
    known_suites, known_tags, known_tests = _known_from_manifest(manifest)
    selection = select_from_paths(paths, known_suites, known_tags, known_tests, root=root)
    selection["base"] = base
    return selection
