#!/usr/bin/env python3
"""Paints the textures of the obelisk's blocks. Only this script writes them, and generate.py does not run it.

    python3 -B tools/gielinor/obelisk_textures.py

Every picture fills one face of 16x16 pixels and closes inside it, so a block looks the same alone, in a wall or in the obelisk. What
shines is a picture of its own with four frames, in which a slow wave of light climbs. The chance is that of a pixel's place, so the pictures
always come out alike. The owner picked this look from prototypes/wilderness-landmarks (od7).
"""
import json
import math
import random
import struct
import zlib
from pathlib import Path

FOLDER = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/wildycraft/textures/block"
# The colors of Forinthry Stone, and one lighter step for edges.
STONE = [(0x17, 0x13, 0x13), (0x1f, 0x1b, 0x1b), (0x2c, 0x27, 0x26), (0x39, 0x32, 0x31), (0x46, 0x3e, 0x3b), (0x54, 0x4a, 0x45),
         (0x67, 0x5b, 0x54), (0x7a, 0x71, 0x69)]
VIOLET = [(0x3a, 0x0e, 0x42), (0x66, 0x1c, 0x78), (0x97, 0x31, 0xac), (0xc2, 0x58, 0xd2), (0xe2, 0x98, 0xec), (0xff, 0xe4, 0xff)]
HALO = (0x3b, 0x22, 0x40)
SIZE, FRAMES, FRAME_TIME = 16, 4, 16
# The left halves of signs of 10x10 pixels.
EYE = "....# ...## ..##. .##.. ##..# ##..# .##.. ..##. ...## ....#".split()
TRIDENT = "#...# #...# #...# ##..# .##.# ..### ....# ....# ....# ..###".split()
# For floors: the three points of the trident on each of its four sides.
STAR = "#...# .#..# ..#.# ...## ####.".split()
STAR += STAR[::-1]
# The capstone's steps: from and to which height, and how far they are from the sides.
STEPS = ((0, 6, 0), (6, 11, 3), (11, 16, 5))

# A painter takes (u, v, frame), with v downwards, and gives a color, with how opaque it is if it is glass, or None where nothing is.


def chance(*key):
    return random.Random(repr(key)).random()


def grain(x, y, tone):
    """Plain stone: even, with short level dashes, as vanilla's polished stones have them."""
    dash = chance("dash", (x + int(9 * chance(y))) // 3, y)
    return tone + (1 if dash > 0.95 else -1 if dash < 0.09 else 0)


def bevel(u, v, tone=4):
    """A dressed stone: light on the upper and left edges, dark on the others. It closes on every side, so walls of it have joints."""
    if u == 15 or v == 15:
        return STONE[tone - 3]
    return STONE[tone + 1 if u == 0 or v == 0 else grain(u, v + 50, tone)]


def off_middle(u, v):
    return max(abs(u - 7.5), abs(v - 7.5))


def near(test, u, v):
    return any(test(u + du, v + dv) for du, dv in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def pulse(level, height, frame):
    """The light of one frame in the slow wave."""
    return VIOLET[max(1, min(5, int(round(level + 0.9 * math.sin(2 * math.pi * (frame / FRAMES - height / 40))))))]


def rune(sign, flat=False):
    """A framed panel, as chiseled Forinthry stone has it, with one whole sign that shines. flat: for floors, where the light has no upper side."""
    def ink(u, v):
        u, v = u - 3, v - 3
        return 0 <= u < 10 and 0 <= v < 10 and sign[v][min(u, 9 - u)] == "#"

    def stone(u, v, _):
        if ink(u, v):
            return VIOLET[2]
        if not (2 <= u <= 13 and 2 <= v <= 13):
            return bevel(u, v)
        if near(ink, u, v):
            return STONE[0] if ink(u, v + 1) and not flat else HALO
        return STONE[0 if u == 2 or v == 2 else 3 if u == 13 or v == 13 else 1]

    def light(u, v, frame):
        if not ink(u, v):
            return None
        if flat:
            away = off_middle(u, v)
            return pulse(4 - away * 0.3, away, frame)
        return pulse(4 if not ink(u, v - 1) else 3.4 if ink(u, v + 1) else 2.4, 15 - v, frame)
    return stone, light


def inlay():
    """A floor tile: a closed square of light with a small diamond in it. It is the same from all four sides."""
    def level(u, v):
        if off_middle(u, v) == 5.5:
            return 3
        return 3.8 if abs(u - 7.5) + abs(v - 7.5) in (2, 3) else None

    def lit(u, v):
        return level(u, v) is not None

    def stone(u, v, _):
        return VIOLET[1] if lit(u, v) else STONE[0] if lit(u, v + 1) else HALO if near(lit, u, v) else bevel(u, v, 3)

    def light(u, v, frame):
        return pulse(level(u, v), off_middle(u, v), frame) if lit(u, v) else None
    return stone, light


def lantern(u, v, _):
    """The stone around the light: a foot, two posts and a roof."""
    if 3 <= v <= 12:
        return STONE[(5, 5, 3)[u] if u < 3 else (5, 3, 2)[u - 13] if u > 12 else 1]
    return STONE[1 if v in (2, 15) or u == 15 else 6 if v in (0, 13) or u == 0 else grain(u, v, 4)]


def core(u, v, frame):
    """Flat rings that grow brighter inwards, with a few slanted glints, as vanilla draws light in a stone."""
    ring = off_middle(u, v)
    if ring > 4:
        return VIOLET[2] if ring <= 5 else None
    away = ring / 5 * 0.8
    level = 1.7 if away > 0.84 else 2.6 if away > 0.6 else 3.5 if away > 0.34 else 4.5
    return pulse(min(4.9, level + (0.9 if (u - v) % 11 in (0, 1) and away < 0.84 else 0)), 15 - v, frame)


def plate(u, v, _):
    """The flat side of the lantern and the capstone: a dressed stone with a smaller one cut into it."""
    if off_middle(u, v) > 5:
        return bevel(u, v)
    return STONE[1 if u == 3 or v == 3 else 6 if u == 12 or v == 12 else grain(u, v, 3)]


def capstone(u, v, _):
    up = 15 - v
    low, high, inset = next(step for step in STEPS if step[0] <= up < step[1])
    return STONE[2 if up == low or u == 15 - inset else 6 if up == high - 1 or u == inset else grain(u, v, 4)]


def capstone_top(u, v, _):
    inset = max(step[2] for step in STEPS if step[2] <= min(u, v, 15 - u, 15 - v))
    return STONE[6 if inset in (u, v) else 2 if 15 - inset in (u, v) else 5 if inset == 5 else grain(u, v, 4)]


def pictures():
    """Every texture by its name after "obelisk_": its painter, and how many frames it has."""
    found = {"lantern": (lantern, 1), "lantern_core": (core, FRAMES), "plate": (plate, 1), "capstone": (capstone, 1),
             "capstone_top": (capstone_top, 1)}
    for name, (stone, light) in {
            "eye_runestone": rune(EYE), "eye_runestone_top": rune(EYE, True), "trident_runestone": rune(TRIDENT),
            "trident_runestone_top": rune(STAR, True), "inlay_tile": inlay()}.items():
        found[name] = stone, 1
        found[name + "_glow"] = light, FRAMES
    return found


def png(painter, frames):
    """A PNG file with one frame below the other."""
    rows = b""
    for frame in range(frames):
        for v in range(SIZE):
            colors = (painter(u, v, frame) for u in range(SIZE))
            rows += b"\0" + b"".join(bytes((*color, 255)[:4]) if color else b"\0\0\0\0" for color in colors)

    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    head = struct.pack(">IIBBBBB", SIZE, SIZE * frames, 8, 6, 0, 0, 0)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b"")


def main():
    found = pictures()
    for name, (painter, frames) in found.items():
        path = FOLDER / ("obelisk_%s.png" % name)
        path.write_bytes(png(painter, frames))
        if frames > 1:
            movement = {"animation": {"frametime": FRAME_TIME, "interpolate": True}}
            path.with_name(path.name + ".mcmeta").write_text(json.dumps(movement, indent=2) + "\n", encoding="utf-8")
    print("%d textures" % len(found))


if __name__ == "__main__":
    main()
