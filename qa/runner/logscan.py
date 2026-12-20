"""Scan a client log for real problems while ignoring known headless noise.

Handles both console formats seen in dev clients:
  [17:12:45] [Render thread/ERROR] (Minecraft) message
  [18Dec2026 17:25:33.743] [Render thread/WARN] [net.minecraft.Foo/]: message
Unprefixed lines (stack traces) belong to the entry above them.
"""
from __future__ import annotations

import re

_ANSI = re.compile(r"\x1b\[[0-9;:]*m")
_ENTRY = re.compile(r"^\s*(?:\[[^\]]*\]\s+)?\[[^\]]*/(TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\]\s+"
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


def scan(lines):
    """Return a list of human-readable issues (empty when the log looks healthy)."""
    issues, atlases = [], []
    entry = None  # [level, message, extra lines, Wildycraft logger]

    def finish(e):
        if e is None:
            return
        level, message, extra, mod_logger = e
        text = "\n".join([message] + extra)
        for pattern, label in ALWAYS_BAD:
            if pattern.search(text):
                issues.append("%s: %s" % (label, _short(message)))
                return
        if level == "ERROR" and not extra and any(p.search(message) for p in MOD_BENIGN_ERRORS):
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
            level, logger, message = m.groups()
            entry = [level, message, [], bool(_MOD.search(logger or ""))]
            atlas = _ATLAS.search(message)
            if atlas:
                atlases.append(atlas.group(1))
        elif entry is not None:
            entry[2].append(line)
        elif line.strip():
            entry = ["RAW", line, [], False]  # output before the logger starts (JVM errors etc.)
    finish(entry)

    if not atlases:
        issues.append("no blocks atlas line found (game did not finish loading resources)")
    elif any(level != REQUIRED_MIPMAPS for level in atlases):
        issues.append("blocks atlas mipmap levels %s, expected x%s" % (
            ", ".join("x" + a for a in atlases), REQUIRED_MIPMAPS))
    return _dedupe(issues)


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


def scan_file(path):
    try:
        with open(path, encoding="utf-8", errors="replace") as f:
            return scan(f)
    except OSError as e:
        return ["cannot read client log: %s" % e]
