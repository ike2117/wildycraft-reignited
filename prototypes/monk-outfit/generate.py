#!/usr/bin/env python3
"""Paints the outfit options of the Monk as resource packs: generate.py [folder], options/ by default. Standard library only. See README.md.

The folds of the cloth are those of vanilla's plains villager, read from the client jar and given other colours. Hoods, hair, cords,
stoles and emblems are drawn here.
"""
import json
import random
import struct
import sys
import zipfile
import zlib
from pathlib import Path

HERE = Path(__file__).resolve().parent
JAR = Path.home() / ".gradle/caches/fabric-loom/26.1.2/minecraft-client.jar"
SIZE = 64
CLEAR = (0, 0, 0, 0)

# From dark to light.
BROWN = ["3b2512", "4b3018", "5d3d1e", "704b25", "82592d", "936737"]
UMBER = ["24170f", "2f1f14", "3b281a", "483221", "563d29", "644932"]
CREAM = ["8d8061", "a39674", "b9ad8a", "ccc19f", "dcd3b5", "e9e2c9"]
BLUE = ["18254f", "1f3166", "284080", "345199", "4366b0", "5a7fc4"]
GOLD = ["6e5118", "94701f", "b8922e", "d6b445", "efd672"]
RED = ["38090b", "4f1011", "681818", "7f2320"]
HAIR = ["2e2114", "3d2c1a", "4d3922", "5c462b"]
# The cover of the Prayer Book.
PURPLE = ["4a1c50", "74357a"]
LEATHER = ["2b1a10", "3f2817", "553820", "6b492b"]


def rgb(text):
    return tuple(int(text[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# ---- PNG ----

def write_png(path, rows):
    data = b"".join(b"\0" + b"".join(bytes(p) for p in row) for row in rows)
    chunk = lambda kind, body: struct.pack(">I", len(body)) + kind + body + struct.pack(">I", zlib.crc32(kind + body))
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", len(rows[0]), len(rows), 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(data, 9)) + chunk(b"IEND", b""))


def read_png(data):
    """8 bits a channel, with a palette or as RGBA, which is what these files of vanilla use."""
    at, body, palette, alpha = 8, b"", b"", b""
    while at < len(data):
        size, kind = struct.unpack(">I4s", data[at:at + 8])
        part = data[at + 8:at + 8 + size]
        at += size + 12
        if kind == b"IHDR":
            width, height, depth, colour = struct.unpack(">IIBB", part[:10])
        elif kind == b"PLTE":
            palette = part
        elif kind == b"tRNS":
            alpha = part
        elif kind == b"IDAT":
            body += part
    if depth != 8 or colour not in (3, 6):
        raise ValueError("depth %d, colour type %d" % (depth, colour))
    raw, step = zlib.decompress(body), 1 if colour == 3 else 4
    line, before, rows = width * step, bytearray(width * step), []
    for y in range(height):
        start = y * (line + 1)
        kind, now = raw[start], bytearray(raw[start + 1:start + 1 + line])
        for i in range(line):
            a, b, c = now[i - step] if i >= step else 0, before[i], before[i - step] if i >= step else 0
            p = a + b - c
            paeth = min((abs(p - a), 0, a), (abs(p - b), 1, b), (abs(p - c), 2, c))[2]
            now[i] = (now[i] + (0, a, b, (a + b) // 2, paeth)[kind]) & 255
        before = now
        if colour == 6:
            rows.append([tuple(now[i:i + 4]) for i in range(0, line, 4)])
        else:
            rows.append([(*palette[3 * i:3 * i + 3], alpha[i] if i < len(alpha) else 255) for i in now])
    return rows


# ---- The model ----

def box(u, v, w, h, d):
    """Where the faces of a box are in the texture. "right" is the villager's own right."""
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


HEAD = box(0, 0, 8, 10, 8)
HAT = box(32, 0, 8, 10, 8)
ROBE = box(0, 38, 8, 20, 6)
ARM = box(44, 22, 4, 8, 4)
ZOMBIE_ARM = box(44, 22, 4, 12, 4)
FOREARM = box(40, 38, 8, 4, 4)
LEG = box(0, 22, 4, 12, 4)
SIDES = ("right", "front", "left", "back")
WAIST = 54


class Outfit:
    def __init__(self, vanilla, zombie):
        self.px = [[CLEAR] * SIZE for _ in range(SIZE)]
        self.vanilla, self.zombie = vanilla, zombie
        self.arm = ZOMBIE_ARM if zombie else ARM

    def set(self, u, v, colour):
        self.px[v][u] = rgb(colour) if isinstance(colour, str) else colour

    def rows(self, part, faces, first, count, paint):
        """paint(face, i, j) over some rows of the sides of a part, i from the left of the face as one looks at it."""
        for face in faces:
            u, v, w, h = part[face]
            for j in range(first, min(first + count, h)):
                for i in range(w):
                    colour = paint(face, i, j)
                    if colour:
                        self.set(u + i, v + j, colour)

    def fold(self, u, v):
        """How light vanilla's cloth is here, from 0 to 1. The open front takes the folds of the back."""
        p = self.vanilla[v][u]
        if not p[3]:
            p = self.vanilla[v][20 + u % 8] if v >= 44 else self.vanilla[40][46]
        return max(0.0, min(1.0, (0.3 * p[0] + 0.59 * p[1] + 0.11 * p[2] - 44) / 62))

    def cloth(self, face, ramp, lift=0.0):
        u0, v0, w, h = face
        for v in range(v0, v0 + h):
            for u in range(u0, u0 + w):
                self.set(u, v, tone(ramp, self.fold(u, v) + lift))

    def habit(self, ramp, cuff):
        """A closed robe to the shins, with wide sleeves that hide the hands."""
        for face in SIDES:
            self.cloth(ROBE[face], ramp)
            u, v, w, h = ROBE[face]
            for i in range(w):
                # The hem lies in shade.
                self.set(u + i, v + h - 1, ramp[0])
        self.cloth(ROBE["top"], ramp)
        # An underskirt, for when the legs swing out. The biome's shoes stay in sight.
        self.rows(LEG, SIDES, 0, 8, lambda face, i, j: ramp[0] if (i + j) % 3 else ramp[1])
        self.sleeves(ramp, cuff)

    def sleeves(self, ramp, cuff):
        for face in SIDES:
            u, v, w, h = self.arm[face]
            for j in range(h):
                for i in range(w):
                    if not self.zombie or j < 10:
                        self.set(u + i, v + j, tone(ramp, self.fold(u + i, v + min(j, 7))))
            if self.zombie:
                for i in range(w):
                    self.set(u + i, v + 9, cuff)
        self.cloth(self.arm["top"], ramp)
        if self.zombie:
            return
        self.cloth(self.arm["bottom"], ramp, -0.2)
        for face in SIDES + ("top", "bottom"):
            self.cloth(FOREARM[face], ramp)
        # Both sleeves meet in the middle, with the hands inside.
        for face in ("top", "front", "bottom", "back"):
            u, v, w, h = FOREARM[face]
            for j in range(h):
                self.set(u + 3, v + j, cuff)
                self.set(u + 4, v + j, ramp[0])

    def hood(self, ramp):
        """Over the head and down to the shoulders, open only at the face. Broad planes with few folds, as streaks would look like hair."""
        def side(face, i, j):
            back = 7 - i if face == "right" else i
            if back == 0:
                return ramp[5] if j < 9 else ramp[4]
            if back == 1:
                return ramp[2]
            # Two folds fall from the crown towards the nape.
            fold = back - j // 2
            if j == 9:
                return ramp[2]
            return ramp[2] if fold in (2, -1) and j > 1 else ramp[4] if fold in (3, 0) or j == 0 else ramp[3]
        self.rows(HAT, ("right", "left"), 0, 10, side)
        def back(face, i, j):
            out = min(i, 7 - i)
            if j == 9:
                return ramp[2]
            # The point of the hood hangs down the middle.
            if j == 5 + out:
                return ramp[1]
            if j == 4 + out:
                return ramp[5]
            return ramp[2] if out == 3 and j < 5 else ramp[4] if j < 5 + out else ramp[3]
        self.rows(HAT, ("back",), 0, 10, back)
        u, v, w, d = HAT["top"]
        for j in range(d):
            for i in range(w):
                out = min(i, 7 - i)
                self.set(u + i, v + j, ramp[5] if j == d - 1 else ramp[2] if out == 3 else ramp[3] if out == 0 or j == d - 2 else ramp[4])
        # The opening: a rolled edge all around, and shade below it at the forehead.
        def opening(face, i, j):
            out = min(i, 7 - i)
            if j == 0:
                return ramp[4]
            if out == 0 or j == 1 or out == 1 and j == 2:
                return ramp[5] if j < 6 else ramp[4]
            if j == 2 or out == 1 and j == 3:
                return ramp[1]
            return ramp[0] if j == 3 else None
        self.rows(HAT, ("front",), 0, 10, opening)

    def cowl(self, ramp, edge=None):
        """A hood that lies back on the shoulders, in the layer of the hat as with the Cleric's collar."""
        def ring(face, i, j):
            near = (7 - i if face == "right" else i) if face in ("right", "left") else 9
            top = 9 if near < 2 else 8 if near < 5 else 7
            if face == "front":
                top = 9 if min(i, 7 - i) < 2 else 10
            if j < top:
                return None
            return edge if edge and j == top else tone(ramp, 0.75 - 0.2 * (j - top))
        self.rows(HAT, SIDES, 7, 3, ring)

    def cape(self, ramp, length, edge=None):
        """A short cape over the shoulders. Its edge hangs lower in the middle of the front and the back."""
        def fall(face, i, j):
            low = length + (1 if face in ("front", "back") and 2 <= i <= 5 else 0)
            if j == low:
                return "shade"
            if j > low:
                return None
            if edge and j == low - 1:
                return edge
            return tone(ramp, self.fold(ROBE[face][0] + i, ROBE[face][1] + j) + 0.1)
        def paint(face, i, j):
            colour = fall(face, i, j)
            u, v = ROBE[face][0] + i, ROBE[face][1] + j
            return shade(self.px[v][u], 0.72) if colour == "shade" else colour
        self.rows(ROBE, SIDES, 0, length + 2, paint)
        self.cloth(ROBE["top"], ramp, 0.1)
        self.cloth(self.arm["top"], ramp, 0.1)
        def arm(face, i, j):
            if j == length - 1 and edge:
                return edge
            return tone(ramp, self.fold(self.arm[face][0] + i, self.arm[face][1] + j) + 0.1)
        self.rows(self.arm, SIDES, 0, length, arm)

    def collar(self, ramp):
        """The gathered cloth below the chin, with the shade of the hood on it."""
        self.draw(6, 44, ["01111110", "31000013", "43133134"], dict(zip("012345", ramp)))

    def belt(self, paint, height=1):
        for face in SIDES:
            u, _, w, _ = ROBE[face]
            for j in range(height):
                for i in range(w):
                    self.set(u + i, WAIST + j, paint(u + i, j))

    def draw(self, u, v, picture, colours):
        for j, row in enumerate(picture):
            for i, key in enumerate(row):
                if key != " ":
                    self.set(u + i, v + j, colours[key])

    def rot(self, seed):
        """What time does to a zombie's clothes: faded and stained colours, ragged hems and holes."""
        dice = random.Random(seed)
        for v in range(SIZE):
            for u in range(SIZE):
                p = self.px[v][u]
                if p[3]:
                    grey = (p[0] + p[1] + p[2]) / 3
                    stain = 0.72 + 0.12 * dice.random()
                    self.px[v][u] = tuple(int((0.72 * c + 0.28 * grey) * stain * k) for c, k in zip(p[:3], (0.95, 1.0, 0.86))) + (255,)
        # Rags hang in strips of one or two pixels, longer and shorter.
        def rags(face, most):
            u, v, w, h = face
            i, length = 0, 1
            while i < w:
                length = dice.choice([n for n in range(most + 1) if n != length])
                for _ in range(dice.choice((1, 1, 2))):
                    for j in range(length if i < w else 0):
                        self.px[v + h - 1 - j][u + i] = CLEAR
                    i += 1
        for face in SIDES:
            rags(ROBE[face], 5)
            u, v, w, _ = self.arm[face]
            if self.px[v + 9][u][3]:
                rags((u, v, w, 10), 3)


def tone(ramp, x):
    return ramp[max(0, min(len(ramp) - 1, int(x * len(ramp))))]


def shade(p, k):
    return tuple(int(c * k) for c in p[:3]) + (p[3],)


# ---- The options ----

STAR = ["  g  ", " gLg ", "gLWLg", " gLg ", "  g  "]
GILT = {"d": GOLD[0], "g": GOLD[2], "L": GOLD[3], "W": GOLD[4]}


def option_a(o):
    """Hooded brown habit with a gold cord."""
    o.habit(BROWN, BROWN[1])
    o.cape(BROWN, 4, BROWN[1])
    o.collar(BROWN)
    o.hood(BROWN)
    o.belt(lambda u, j: GOLD[3] if u % 3 else GOLD[1])
    o.draw(7, WAIST, ["LW", "gL", "g ", "gd", "L ", "Ld", " g"], GILT)


def option_b(o):
    """Monastery brother: tonsure, hood down, dark red sash and the Abbot's gold star."""
    o.habit(BROWN, BROWN[1])
    o.cowl(BROWN[1:])
    # The hood on the back.
    o.draw(20, 44, ["mlllllld", "dmllllmd", "dmllllmd", " dmllmd ", " odmmdo ", "  oddo  "], {"d": BROWN[0], "o": BROWN[2], "m": BROWN[4], "l": BROWN[5]})
    def hair(face, i, j):
        if face == "front":
            # Cropped unevenly over the brow, so that it does not look like a band.
            low = (4, 4, 3, 3, 3, 3, 4, 4)[i]
            return None if j >= low else HAIR[1 if j == low - 1 else 2 + (i in (1, 2, 5))]
        front = (7 - i if face == "right" else i) if face != "back" else 9
        low = 7 if face == "back" else 6 if front > 4 else 5 + (front == 0)
        lock = (0, 1, 0, 0, 1, 0, 0, 1)[i]
        return None if j >= low else HAIR[1] if j == low - 1 else HAIR[2 + lock] if j < 4 else HAIR[2 if lock else 1]
    o.rows(HEAD, SIDES, 2, 6, hair)
    o.belt(lambda u, j: RED[3 if u % 5 else 2] if j == 0 else RED[1], 2)
    o.draw(7, WAIST + 2, ["ab", "ac", "bc", "b ", "c "], {"a": RED[3], "b": RED[2], "c": RED[0]})
    o.collar(BROWN)
    # Three rows is all that shows between the chin and the arms.
    o.draw(8, 44, [" gg ", "gWWg", " gg "], GILT)


def option_c(o):
    """Saradomin's colours worn over the clothes of the biome: a blue cape, a cream stole and a leather belt."""
    for u0 in (7, 11):
        for j in range(18):
            for i in range(2):
                o.set(u0 + i, 44 + j, CREAM[5 - i - (j % 5 == 4)] if j < 17 else GOLD[1])
        for i in range(2):
            o.set(u0 + i, 58, GOLD[3])
            o.set(u0 + i, 60, GOLD[2])
    o.belt(lambda u, j: LEATHER[2 if u % 4 else 1])
    o.cape(BLUE, 5, GOLD[2])
    o.collar(BLUE)
    o.cowl(BLUE, GOLD[2])
    o.draw(8, 44, [" gg ", "gWWg", " gg "], GILT)
    o.draw(22, 45, [" gg ", "gWWg", " gg "], GILT)


def option_d(o):
    """Cloistered brother: undyed wool with a hood, a dark scapular, and a prayer book on the belt."""
    o.habit(CREAM, CREAM[1])
    for u0, w in ((7, 6), (21, 6)):
        for j in range(18):
            for i in range(w):
                edge = i in (0, w - 1) or j == 17
                o.set(u0 + i, 44 + j, UMBER[1] if edge else tone(UMBER, o.fold(u0 + i, 44 + j) + 0.1))
    o.cape(CREAM, 4, CREAM[1])
    o.collar(CREAM)
    o.hood(CREAM)
    o.belt(lambda u, j: LEATHER[3 if u % 4 else 2])
    # On the left hip, where the badge of the level does not reach.
    o.draw(15, WAIST, ["s  s", "gbbg", "bWWb", "dbbd", "pppp"], {"s": LEATHER[0], "b": PURPLE[1], "d": PURPLE[0], "g": GOLD[2], "W": CREAM[5], "p": CREAM[0]})


OPTIONS = {"a": (option_a, "full"), "b": (option_b, "full"), "c": (option_c, "none"), "d": (option_d, "full")}


def main():
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else HERE / "options"
    with zipfile.ZipFile(JAR) as jar:
        vanilla = read_png(jar.read("assets/minecraft/textures/entity/villager/type/plains.png"))
    for name, (paint, hat) in OPTIONS.items():
        pack = out / name
        pack.mkdir(parents=True, exist_ok=True)
        # Every version from 1.20.1 on accepts this one.
        (pack / "pack.mcmeta").write_text(json.dumps({"pack": {"description": "Monk outfit " + name.upper(), "pack_format": 15,
                                                               "supported_formats": [15, 999], "min_format": 15, "max_format": 999}}, indent=2) + "\n")
        for kind in ("villager", "zombie_villager"):
            outfit = Outfit(vanilla, kind != "villager")
            paint(outfit)
            if outfit.zombie:
                outfit.rot(7)
            path = pack / "assets/wildycraft/textures/entity" / kind / "profession/monk.png"
            write_png(path, outfit.px)
            Path(str(path) + ".mcmeta").write_text(json.dumps({"villager": {"hat": hat}}, indent=2) + "\n")


if __name__ == "__main__":
    main()
