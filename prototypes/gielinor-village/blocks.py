"""Paints the new blocks: textures, models and block states. shoot.py lends them to the mod for one run. Standard library only.

Every block is complete alone: whole pictures of 16x16 pixels on each face, in our own drawing.
"""
import json
import random
import struct
import zlib

ID = "wildycraft:block/village/"
SIDES = ("east", "west", "south", "north", "up", "down")

IRON = [(0x1c, 0x1d, 0x22), (0x26, 0x28, 0x2f), (0x31, 0x34, 0x3c), (0x3e, 0x42, 0x4c), (0x50, 0x55, 0x61), (0x6d, 0x73, 0x80)]
# The candidates for the wood of the village, in the order of the sheets, with our own tones to go with each stripped log.
FRAMES = {
    "oak": [(0x86, 0x69, 0x39), (0x9c, 0x7c, 0x46), (0xa9, 0x88, 0x50), (0xb5, 0x94, 0x59), (0xc1, 0xa1, 0x66)],
    "spruce": [(0x4a, 0x38, 0x1f), (0x5e, 0x48, 0x2a), (0x6b, 0x53, 0x30), (0x77, 0x5d, 0x37), (0x86, 0x6a, 0x42)],
    "yew": [(0x74, 0x3c, 0x28), (0x8d, 0x4c, 0x33), (0x9c, 0x57, 0x3b), (0xa9, 0x62, 0x42), (0xb9, 0x71, 0x4f)],
}
PLASTER = [(0xc6, 0xbe, 0xae), (0xd6, 0xcf, 0xc0), (0xe1, 0xdb, 0xcd), (0xe9, 0xe4, 0xd8), (0xf1, 0xed, 0xe4)]
STONE = [(0x55, 0x55, 0x58), (0x6b, 0x6b, 0x6e), (0x80, 0x80, 0x82), (0x95, 0x95, 0x96), (0xab, 0xab, 0xaa)]
BLUE = [(0x16, 0x2a, 0x72), (0x1f, 0x3f, 0x9e), (0x2d, 0x5a, 0xc8), (0x55, 0x86, 0xe4)]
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
        return random.Random(((i % 8) * 7349 + (j % 8) * 9151) ^ seed).random()
    n = 0.55 * at(u // 2, v // 2) + 0.45 * at(u + 31, v + 17)
    return low + min(high - low, int(n * (high - low + 1)))


class Maker:
    def __init__(self, assets):
        self.assets = assets

    def texture(self, name, paint):
        """paint(u, v) gives the colour of a pixel."""
        png(self.assets / "textures/block/village" / (name + ".png"), 16, [[paint(u, v) for u in range(16)] for v in range(16)])
        return ID + name

    def model(self, name, textures, elements, parent="block"):
        path = self.assets / "models/block/village" / (name + ".json")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"parent": "minecraft:block/" + parent, "textures": textures, **({"elements": elements} if elements else {})}))

    def states(self, name, variants):
        path = self.assets / "blockstates" / ("village_" + name + ".json")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps({"variants": {k: {"model": ID + m, **({"y": y} if y else {})} for k, (m, y) in variants.items()}}))


def box(low, high, key, sides=SIDES):
    return {"from": list(low), "to": list(high), "faces": {s: {"texture": "#" + key} for s in sides}}


# ---- Timbered plaster ----

def timber(tones, u, v, along):
    """Grain along the beam."""
    tone = grain(u if along == "v" else u // 4, v // 4 if along == "v" else v, 23, 1, 3)
    return tones[tone]


def timbered(tones, pattern):
    def paint(u, v):
        a, b = min(u, 15 - u), min(v, 15 - v)
        if a < 2 or b < 2:
            if a == 0 or b == 0:
                return tones[1 if (u + v) % 5 else 0]
            return tones[4] if a >= 1 and b >= 1 and (u == 1 or v == 1) else timber(tones, u, v, "v" if a < 2 else "u")
        rise, fall = u - (15 - v), u - v
        hits = [d for d, on in ((rise, pattern != "left"), (fall, pattern != "right")) if on]
        near = min(hits, key=abs)
        if abs(near) <= 1:
            return tones[4 if near == -1 else 2 if near == 0 else 1] if grain(u, v, 5, 0, 5) else tones[2]
        if min(a, b) == 2 and (u == 2 or v == 2) or near == 2:
            return PLASTER[0]
        return PLASTER[grain(u, v, 41, 2, 4)]
    return paint


def plaster(m):
    """The state `frame` is only here to compare the candidates: the block of the mod has one fixed frame."""
    states = {}
    for frame, tones in FRAMES.items():
        for pattern in ("cross", "left", "right"):
            name = "timbered_plaster_%s_%s" % (frame, pattern)
            m.model(name, {"all": m.texture(name, timbered(tones, pattern))}, None, "cube_all")
            states["frame=%s,pattern=%s" % (frame, pattern)] = (name, 0)
    m.states("timbered_plaster", states)


# ---- Star window ----

def is_star(u, v, size, deep=0.55):
    """A star with four points, as on the cloth of the prayer altars."""
    x, y = abs(u - 7.5) / size, abs(v - 7.5) / size
    return x ** deep + y ** deep <= 1


def star_glass(u, v):
    """Leaded glass: a golden star on blue, with a pale rim. It lets light through."""
    if is_star(u, v, 7.2, 0.5):
        if is_star(u, v, 3.2, 0.8):
            return (*AMBER[3], 235)
        return (*AMBER[2 if v < 8 else 1], 225)
    if is_star(u, v, 8.8, 0.5):
        return (*IRON[1], 255)
    if abs(u - 7.5) + abs(v - 7.5) > 8.5:
        return (*PLASTER[3 if (u + v) % 2 else 4], 200)
    return (*BLUE[2 if (u + 2 * v) % 5 else 3], 205)


def dressed(u, v):
    edge = u in (0, 15) or v in (0, 15)
    return STONE[4 if u == 0 or v == 0 else 1 if edge else grain(u, v, 3, 2, 3)]


def window(m):
    textures = {"stone": m.texture("dressed_stone", dressed), "glass": m.texture("star_glass", star_glass)}
    textures["particle"] = textures["stone"]
    textures["glass"] = {"sprite": textures["glass"], "force_translucent": True}
    frame = [box((0, 0, 4), (16, 2, 12), "stone"), box((0, 14, 4), (16, 16, 12), "stone"),
             box((0, 2, 4), (2, 14, 12), "stone"), box((14, 2, 4), (16, 14, 12), "stone")]
    # Small stones in the corners make the opening eight-sided.
    frame += [box((x, y, 5), (x + 2, y + 2, 11), "stone") for x in (2, 12) for y in (2, 12)]
    m.model("star_window", textures, frame + [box((2, 2, 7.5), (14, 14, 8.5), "glass", ("south", "north"))])
    m.states("star_window", {"axis=x": ("star_window", 0), "axis=z": ("star_window", 90)})


def make(assets):
    m = Maker(assets)
    for each in (plaster, window):
        each(m)


NAMES = ("village_timbered_plaster", "village_star_window")
