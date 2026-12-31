"""Scan a client log for real problems while ignoring known headless noise.

Handles both console formats seen in dev clients:
  [17:12:45] [Render thread/ERROR] (Minecraft) message
  [18Dec2026 17:25:33.743] [Render thread/WARN] [net.minecraft.Foo/]: message
Unprefixed lines (stack traces) belong to the entry above them.

A test that makes the mod log a problem on purpose puts QaContext.expectLog around it, which logs
  QA expect begin <name> <token>  ...  QA expect end <name> <token>
In between, the server thread, or for those in ON_RENDER_THREAD the render thread, may log the messages listed under that name in EXPECTED.

A client with other mods in it (-PqaOtherWoods, see gradle/qa.gradle) may also log what is in OTHER_MODS_ERRORS.
"""
from __future__ import annotations

import re

_ANSI = re.compile(r"\x1b\[[0-9;:]*m")
_ENTRY = re.compile(r"^\s*(?:\[[^\]]*\]\s+)?\[([^\]]*)/(TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\]\s+"
                    r"(\([^)]*\)|\[[^\]]*\]:)?\s*(.*)$")
_ATLAS = re.compile(r"Created: \d+x\d+x(\d+) minecraft:textures/atlas/blocks\.png-atlas")
_MOD = re.compile(r"wildycraft:|io\.github\.ike2117\.wildycraft|\[wildycraft/|\(wildycraft\)", re.I)
REQUIRED_MIPMAPS = "4"

# ERROR entries that every headless dev client prints (no narrator library,
# offline auth, missing X cursor theme). Matched against the message text.
BENIGN_ERRORS = (
    re.compile(r"Error while loading the narrator"),
    re.compile(r"Failed to verify authentication"),
    re.compile(r"Failed to fetch (user properties|Realms feature flags)"),
    re.compile(r"Couldn't connect to realms|Realms is not available"),
    re.compile(r"^#+ GL ERROR #+$"),
    re.compile(r"^@ \w+$"),
    re.compile(r"^65547: X11: Standard cursor shape unavailable$"),
)

# Wildycraft ERROR entries that vanilla prints for every saveable modded entity type
# (Util.fetchChoiceType: the vanilla data fixer schema only knows vanilla ids).
MOD_BENIGN_ERRORS = (
    re.compile(r"^No data fixer registered for wildycraft:[a-z0-9_]+$"),
)

# Leaving a single-player world closes the connection while the server may still be sending, which vanilla logs with
# this stack trace. Only that: any other exception, or one that passed through code outside Netty and Java, still counts.
_CLOSED_MESSAGE = "Exception caught in connection"
_CLOSED_CAUSE = re.compile(r"^java\.nio\.channels\.ClosedChannelException(: null)?$")
_CLOSED_FRAME = re.compile(r"^at (\S+/)?(io\.netty|java)\.")

# Wildycraft messages, by level, that a test may provoke between its markers. A stack trace is only expected if a third part says how
# its first line begins.
_SCYTHE_FILE = r"\S.*[/\\]config[/\\]wildycraft[/\\]scythe_targets\.json"
_SETTINGS_FILE = r"\S.*[/\\]config[/\\]wildycraft[/\\](equipment|scythe|scythe_targets|home_teleport)\.json"
_DAMAGE_FILE = r"\S.*[/\\]scythe\d+\.json"
EXPECTED = {
    "scythe-damage": (
        ("ERROR", re.compile(r'^"attackDamage" in ' + _DAMAGE_FILE + r" is not a whole number from ")),
        ("ERROR", re.compile(r"^Could not read " + _DAMAGE_FILE + r": ")),
    ),
    "scythe-settings": (
        ("WARN", re.compile(r"^\d+ problems in " + _SCYTHE_FILE + r", first ones: ")),
        ("ERROR", re.compile(r"^Could not read " + _SCYTHE_FILE + r": ")),
    ),
    "config-session": (
        ("ERROR", re.compile(r"^The settings screen leaves (equipment|scythe|scythe_targets|home_teleport)\.json alone: ")),
        ("ERROR", re.compile(r'^Refusing to overwrite the invalid "(armorDamageScale|attackDamage)" in ' + _SETTINGS_FILE + "$")),
        ("ERROR", re.compile(r"^Refusing to overwrite " + _SETTINGS_FILE + r", which has errors in it: ")),
        ("ERROR", re.compile(r"^Refusing to save \d+ bytes to " + _SETTINGS_FILE + r", which may hold \d+$")),
        ("WARN", re.compile(r"^\d+ problems in " + _SCYTHE_FILE + r", first ones: ")),
    ),
    "config-reload": (
        ("ERROR", re.compile(r"^Could not read " + _SCYTHE_FILE + r": ")),
    ),
    "altar-scan": (
        ("WARN", re.compile(r"^Stopped looking for Prayer Altars after 2 items with 3 found$")),
    ),
    "fog-shaders": (
        ("ERROR", re.compile(r"^Cannot load the shaders of the distant fog$"),
         re.compile(r"^net\.minecraft\.server\.ChainedJsonException: Invalid shaders/core/distant_fog(_half)?\.json: "
                    r"Couldn't compile fragment program \(file/wildycraft_qa_fog, wildycraft:distant_fog")),
        ("ERROR", re.compile(r"^The shader wildycraft:distant_fog(_half)? is not one for this version of the mod\.")),
    ),
}
ON_RENDER_THREAD = ("fog-shaders", "config-session")
# Errors of the mods that -PqaOtherWoods adds, by what it was given: the whole message, and the lines below it. They are about
# code and data of theirs, and nothing else of those mods is accepted.
_SPAWNS = (
    # The biome mystic_grove of Biomes O' Plenty has allays, for which nobody has said where they can spawn. NeoForge looks for that.
    "The following entities have not registered to the RegisterSpawnPlacementsEvent, but a spawn entry was found. This will "
    "mean that the entity doesn't have restrictions on its spawn location, please register a spawn placement for the entity, "
    "you can register with NO_RESTRICTIONS if you don't want any restrictions.", ("- minecraft:allay",))
_ONLY_IN = "net.mehvahdjukaar.every_compat."
OTHER_MODS_ERRORS = {
    "none": (),
    "waystones": (),
    "planks": (_SPAWNS,),
    "compat": (
        _SPAWNS,
        # Every Compat has annotations in it that NeoForge no longer reads.
        ("The mod everycomp uses the @OnlyIn annotation; the runtime member-stripping behaviour of this annotation is no longer "
         "present, which may lead to issues if that behaviour was relied upon", ()),
        ("@OnlyIn used on method " + _ONLY_IN + "api.SimpleEntrySet$ITileHolder.registerRenderer("
         "Lnet/mehvahdjukaar/moonlight/api/platform/ClientHelper$BlockEntityRendererEvent;"
         "Lnet/minecraft/client/renderer/blockentity/BlockEntityRendererProvider;)V", ()),
        ("@OnlyIn used on class " + _ONLY_IN + "common_classes.CompatChestBlockRenderer", ()),
        ("@OnlyIn used on class " + _ONLY_IN + "misc.BlockTypeCycleItemModel", ()),
    ),
}
_MARKER = re.compile(r"^QA expect (begin|end) (\S+) (\S+)$")
_SERVER_THREAD = "Server thread"
_RENDER_THREAD = "Render thread"

# Problems worth failing on regardless of level or which entry they appear in.
ALWAYS_BAD = (
    (re.compile(r"MixinApplyError|InvalidMixinException|MixinTransformerError|"
                r"Mixin (apply|prepare) (for mod \S+ )?failed|Critical injection failure"),
     "mixin failure"),
    (re.compile(r"---- Minecraft Crash Report ----|#@!@# Game crashed!|Exception in thread \""),
     "crash"),
    (re.compile(r"Parsing error loading recipe|Couldn't parse (data file|element)|"
                r"Failed to load recipe|Unknown recipe serializer|Couldn't load (tag|loot table)"),
     "data/recipe validation"),
    (re.compile(r"Missing textures? in model|Unable to (load|resolve) (model|texture)|"
                r"Exception loading blockstate|missing model for variant|"
                r"Unable to bake model", re.I),
     "missing asset"),
)


def scan(lines, other_mods="none", *, require_atlas=True):
    """Return a list of human-readable issues (empty when the log looks healthy)."""
    accepted = OTHER_MODS_ERRORS.get(other_mods, ())
    issues, atlases = [], []
    entry = None  # [level, message, extra lines, Wildycraft logger, thread]
    expected = None  # (name, token) between a test's markers

    def finish(e):
        nonlocal expected
        if e is None:
            return
        level, message, extra, mod_logger, thread = e
        text = "\n".join([message] + extra)
        for pattern, label in ALWAYS_BAD:
            if pattern.search(text):
                issues.append("%s: %s" % (label, _short(message)))
                return
        marker = _MARKER.match(message) if mod_logger and level == "INFO" else None
        if marker and thread == _thread_of(marker.group(2)):
            kind, window = marker.group(1), marker.group(2, 3)
            if window[0] not in EXPECTED or (expected if kind == "begin" else expected != window):
                issues.append("misplaced marker: %s" % _short(message))
            expected = window if kind == "begin" else None
        if (expected and mod_logger and thread == _thread_of(expected[0]) and
                any(_is_expected(known, level, message, extra) for known in EXPECTED.get(expected[0], ()))):
            return
        if level == "ERROR" and not extra and any(p.search(message) for p in MOD_BENIGN_ERRORS):
            return
        if level == "ERROR" and _is_closed_connection(message, extra):
            return
        if level == "ERROR" and not mod_logger and (message, tuple(x.strip() for x in extra if x.strip())) in accepted:
            return
        mod_message = mod_logger or _MOD.search(message)
        if level == "FATAL" or (level == "ERROR" and
                                (mod_message or not any(p.search(message) for p in BENIGN_ERRORS))):
            issues.append("%s: %s" % (level, _short(message)))
        elif level == "WARN" and mod_message:
            issues.append("Wildycraft warning: %s" % _short(message))
        elif any(_MOD.search(x) and x.lstrip().startswith(("at ", "Caused by")) for x in extra):
            issues.append("exception from Wildycraft code: %s" % _short(message))

    for raw in lines:
        line = _ANSI.sub("", raw.rstrip("\r\n"))
        m = _ENTRY.match(line)
        if m:
            finish(entry)
            thread, level, logger, message = m.groups()
            entry = [level, message, [], bool(_MOD.search(logger or "")), thread]
            atlas = _ATLAS.search(message)
            if atlas:
                atlases.append(atlas.group(1))
        elif entry is not None:
            entry[2].append(line)
        elif line.strip():
            entry = ["RAW", line, [], False, ""]  # output before the logger starts (JVM errors etc.)
    finish(entry)
    if expected:
        issues.append("unclosed marker: QA expect begin %s %s" % expected)

    if require_atlas and not atlases:
        issues.append("no blocks atlas line found (game did not finish loading resources)")
    elif atlases and any(level != REQUIRED_MIPMAPS for level in atlases):
        issues.append("blocks atlas mipmap levels %s, expected x%s" % (
            ", ".join("x" + a for a in atlases), REQUIRED_MIPMAPS))
    return _dedupe(issues)


def _thread_of(name):
    return _RENDER_THREAD if name in ON_RENDER_THREAD else _SERVER_THREAD


def _is_expected(known, level, message, extra):
    trace = [x.strip() for x in extra if x.strip()]
    if level != known[0] or not known[1].search(message):
        return False
    return known[2].search(trace[0]) is not None if trace and len(known) > 2 else not trace


def _is_closed_connection(message, extra):
    trace = [x.strip() for x in extra if x.strip()]
    return (message == _CLOSED_MESSAGE and len(trace) > 1 and _CLOSED_CAUSE.match(trace[0]) is not None
            and all(_CLOSED_FRAME.match(x) for x in trace[1:]))


def _short(text, limit=220):
    text = " ".join(text.split())
    return text if len(text) <= limit else text[:limit - 3] + "..."


def _dedupe(items):
    seen, out = set(), []
    for item in items:
        if item not in seen:
            seen.add(item)
            out.append(item)
    return out


def scan_file(path, other_mods="none", *, require_atlas=True):
    try:
        with open(path, encoding="utf-8", errors="replace") as f:
            return scan(f, other_mods, require_atlas=require_atlas)
    except OSError as e:
        return ["cannot read %s log: %s" % ("client" if require_atlas else "server", e)]
