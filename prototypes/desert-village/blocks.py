"""Paints the two proposed blocks: textures, models and block states. shoot.py lends them to the mod for one run. Standard library only.

Every block is complete alone: whole pictures of 16x16 pixels on each face, in our own drawing.
"""
import json
import random
import struct
import zlib

ID = "wildycraft:block/desert_village/"
SIDES = ("east", "west", "south", "north", "up", "down")

SAND = [(0xa8, 0x93, 0x5f), (0xc4, 0xb0, 0x78), (0xd6, 0xc8, 0x94), (0xe0, 0xd4, 0xa4), (0xea, 0xe1, 0xba)]
LEAD = (0x35, 0x31, 0x2c)
BLUE = [(0x15, 0x4e, 0x86), (0x1f, 0x6f, 0xae), (0x2f, 0x93, 0xca), (0x5c, 0xbb, 0xdc)]
AMBER = [(0xd0, 0x86, 0x18), (0xf0, 0xb4, 0x2c), (0xff, 0xda, 0x62), (0xff, 0xf2, 0xb8)]


def png(path, width, rows):
    data = b"".join(b"\0" + b"".join(bytes(p if len(p) == 4 else (*p, 255)) for p in row) for row in rows)
    chunk = lambda kind, body: struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, len(rows), 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(data, 9)) + chunk(b"IEND", b""))


def grain(u, v, seed, low, high):
    """A tone between low and high that comes in small patches."""
    def at(i, j):
        return random.Random(((i % 16) * 7349 + (j % 16) * 9151) ^ seed).random()
    n = 0.5 * at(u // 3, v // 2 + 20) + 0.5 * at(u + 31, v + 17)
    return low + min(high - low, int(n * (high - low + 1)))


class Maker:
    def __init__(self, assets):
        self.assets = assets

    def texture(self, name, paint):
        """paint(u, v) gives the colour of a pixel."""
        png(self.assets / "textures/block/desert_village" / (name + ".png"), 16, [[paint(u, v) for u in range(16)] for v in range(16)])
        return ID + name

    def block(self, name, textures, elements):
        path = self.assets / "models/block/desert_village" / (name + ".json")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"parent": "minecraft:block/block", "textures": textures, "elements": elements}))
        path = self.assets / "blockstates" / ("desert_proto_" + name + ".json")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"variants": {"axis=x": {"model": ID + name}, "axis=z": {"model": ID + name, "y": 90}}}))


def box(low, high, key, sides=SIDES):
    return {"from": list(low), "to": list(high), "faces": {s: {"texture": "#" + key} for s in sides}}


def carved(u, v):
    """Dressed sandstone with a light upper edge."""
    if u in (0, 15) or v in (0, 15):
        return SAND[4 if v == 0 or u == 0 else 1]
    return SAND[grain(u, v, 3, 2, 3)]


# A screen of eight-pointed stars, as wide open as stone can be: # is stone. It is the same from every side and goes on in the next block.
SCREEN = ("################",
          "##....####....##",
          "#..##..##..##..#",
          "#.####....####.#",
          "#.####.##.####.#",
          "#..##.####.##..#",
          "##...##..##...##",
          "####.#....#.####")
SCREEN = SCREEN + SCREEN[::-1]


def screen(u, v):
    if SCREEN[v][u] != "#":
        return (0, 0, 0, 0)
    lit = v == 0 or SCREEN[v - 1][u] != "#"
    dark = v == 15 or SCREEN[v + 1][u] != "#"
    return SAND[4 if lit else 1 if dark else 3]


def lattice(m):
    """Real holes: each run of stone in the drawing is a small bar of its own, so light and shadow fall through it."""
    textures = {"stone": m.texture("dressed_sandstone", carved), "screen": m.texture("lattice", screen)}
    textures["particle"] = textures["stone"]
    parts = [box((0, 0, 4), (16, 1, 12), "stone"), box((0, 15, 4), (16, 16, 12), "stone"),
             box((0, 1, 4), (1, 15, 12), "stone"), box((15, 1, 4), (16, 15, 12), "stone")]
    for v in range(1, 15):
        u = 1
        while u < 15:
            end = u
            while end < 15 and SCREEN[v][end] == "#":
                end += 1
            if end > u:
                parts.append(box((u, 15 - v, 6), (end, 16 - v, 10), "screen", ("south", "north")))
                edges = [s for s, on in (("west", u > 1), ("east", end < 15), ("up", True), ("down", True)) if on]
                parts.append(box((u, 15 - v, 6), (end, 16 - v, 10), "stone", edges))
            u = max(end, u) + 1
    m.block("sandstone_lattice", textures, parts)


def is_star(u, v, size, deep=0.55):
    """A star with four points, as on the cloth of the prayer altars."""
    x, y = abs(u - 7.5) / size, abs(v - 7.5) / size
    return x ** deep + y ** deep <= 1


def star_glass(u, v):
    """Leaded glass: a golden star on the blue of the desert's sky. It lets light through."""
    if is_star(u, v, 7.2, 0.5):
        return (*AMBER[3], 235) if is_star(u, v, 3.2, 0.8) else (*AMBER[2 if v < 8 else 1], 225)
    if is_star(u, v, 8.8, 0.5):
        return (*LEAD, 255)
    if abs(u - 7.5) + abs(v - 7.5) > 8.5:
        return (*SAND[4 if (u + v) % 2 else 3], 205)
    return (*BLUE[2 if (u + 2 * v) % 5 else 3], 205)


def window(m):
    textures = {"stone": m.texture("dressed_sandstone", carved), "glass": m.texture("star_glass", star_glass)}
    textures["particle"] = textures["stone"]
    textures["glass"] = {"sprite": textures["glass"], "force_translucent": True}
    frame = [box((0, 0, 4), (16, 2, 12), "stone"), box((0, 14, 4), (16, 16, 12), "stone"),
             box((0, 2, 4), (2, 14, 12), "stone"), box((14, 2, 4), (16, 14, 12), "stone")]
    frame += [box((x, y, 5), (x + 2, y + 2, 11), "stone") for x in (2, 12) for y in (2, 12)]
    m.block("star_window", textures, frame + [box((2, 2, 7.5), (14, 14, 8.5), "glass", ("south", "north"))])


def make(assets):
    m = Maker(assets)
    lattice(m)
    window(m)


NAMES = ("desert_proto_sandstone_lattice", "desert_proto_star_window")
