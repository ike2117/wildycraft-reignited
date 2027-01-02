"""Paints the weathered willow boards of Canifis: textures, models and block states. shoot.py lends them to the mod for one run.

No wood of the mod is as brown as Canifis's walls, and none has the braces across the corners of its panels. In our own drawing, after the colours
of the real walls. Standard library only.
"""
import json
import random
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SHIPPED = ROOT / "common/src/main/resources/assets/wildycraft"
NAME = "morytania_proto_boards"
NAMES = tuple(NAME + end for end in ("", "_rising", "_falling", "_stairs", "_fence"))
# A board from its lit upper edge to the shadow below it.
BOARD = ((0x93, 0x86, 0x62), (0x78, 0x6B, 0x4D), (0x71, 0x64, 0x47), (0x4B, 0x41, 0x2D))
BRACE = ((0x5C, 0x50, 0x35), (0x4A, 0x40, 0x2A), (0x39, 0x31, 0x20))


def png(path, rows):
    data = b"".join(b"\0" + b"".join(bytes(p) for p in row) for row in rows)

    def chunk(kind, body):
        return struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", len(rows[0]), len(rows), 8, 2, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(data, 9)) + chunk(b"IEND", b""))


def board(u, v):
    """Long streaks of grain on boards of four pixels, each with one joint."""
    row, line = v // 4, v % 4
    if line in (1, 2) and u == (5, 13, 1, 9)[row]:
        return BOARD[3]
    shade = random.Random(row * 97 + line * 31 + (u + row * 3) // 4).choice((-7, -2, 0, 0, 3, 7))
    return tuple(max(0, c + shade) for c in BOARD[line])


def brace(u, v, rising):
    """The same with a brace from corner to corner."""
    away = (u if rising else 15 - u) - (15 - v)
    return BRACE[0 if away < -1 else 2 if away > 1 else 1] if -2 <= away <= 2 else board(u, v)


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(content))


def make(assets):
    textures, models, states = assets / "textures/block", assets / "models/block", assets / "blockstates"
    for end, paint in (("", board), ("_rising", lambda u, v: brace(u, v, True)), ("_falling", lambda u, v: brace(u, v, False))):
        png(textures / (NAME + end + ".png"), [[paint(u, v) for u in range(16)] for v in range(16)])
        plain, own = "wildycraft:block/" + NAME, "wildycraft:block/" + NAME + end
        write(models / (NAME + end + ".json"), {"parent": "minecraft:block/cube_bottom_top", "textures": {"side": own, "top": plain, "bottom": plain}})
        write(states / (NAME + end + ".json"), {"variants": {"": {"model": own}}})
    # Stairs and the fence are those of willow with other boards.
    for path in [SHIPPED / "models/block" / ("willow_%s.json" % n) for n in ("stairs", "stairs_inner", "stairs_outer", "fence_post", "fence_side")] \
            + [SHIPPED / "blockstates" / ("willow_%s.json" % n) for n in ("stairs", "fence")]:
        text = path.read_text().replace("block/willow_planks", "block/" + NAME).replace("block/willow_", "block/%s_" % NAME)
        to = (states if path.parent.name == "blockstates" else models) / path.name.replace("willow", NAME)
        to.write_text(text)
