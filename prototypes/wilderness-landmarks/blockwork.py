"""The fourth round's obelisks: od1v's four pillars, square and signs again, but in Minecraft's own shapes.

Every shape is a plain box on whole pixels. Nothing leans, and every texture has 16x16 pixels for a block, laid by place as vanilla does.
A pillar is two blocks wide. All four of its sides look the same, so a layer of it is one block that is turned four times: its south face has
the right half of the picture and its east face the left half.
"""
import math
import random

from generate import FI, Build, stairs
from sculpt import ID, Canvas, save

# The colors of the Forinthry stones that the mod has, and one lighter step for edges.
STONE = [(0x17, 0x13, 0x13), (0x1f, 0x1b, 0x1b), (0x2c, 0x27, 0x26), (0x39, 0x32, 0x31), (0x46, 0x3e, 0x3b), (0x54, 0x4a, 0x45), (0x67, 0x5b, 0x54), (0x7a, 0x71, 0x69)]
VIOLET = [(0x3a, 0x0e, 0x42), (0x66, 0x1c, 0x78), (0x97, 0x31, 0xac), (0xc2, 0x58, 0xd2), (0xe2, 0x98, 0xec), (0xff, 0xe4, 0xff)]
HALO = (0x3b, 0x22, 0x40)
FRAMES, FRAME_TIME = 4, 16
# The left halves of signs with two equal halves.
SIGNS = [s.split() for s in (
    ".....# ....## ...##. ..##.. .##..# ##..## ##..## .##..# ..##.. ...##. ....## .....#",
    "##...# ##...# ##...# ##...# .##..# ..#### ....## .....# ...### ..####",
    "##.... ##.... ###... .###.. ..#### ....## ...... .....# ....## ....## .....#",
    ".....# ....## ...##. ..##.. .##..# ##..## #..##. ..##.. .##... ##....",
    "###### .##... ..##.. ...##. ....## ....## ...##. ..##.. .##... ######")]
# A skull, as the Wilderness has for its sign. d is a hollow, * shines.
SKULL = "...ddddd ..d66666 .d666666 .d666666 .d6ddd66 .d6d**d6 .d6ddd6d .dd6666d ...d6666 ...d6d6d ...d6d6d ....dddd".split()


def chance(*key):
    return random.Random(repr(key)).random()


def grain(x, y, tone):
    """Plain stone: even, with short level dashes, as vanilla's polished stones have them."""
    r = chance("dash", (x + int(9 * chance(y))) // 3, y)
    return tone + (1 if r > 0.95 else -1 if r < 0.09 else 0)


def ink(sign, x, up):
    """x and up are pixels from the middle of the sign."""
    rows = SIGNS[sign]
    row = len(rows) // 2 - 1 - up if len(rows) % 2 == 0 else len(rows) // 2 - up
    col = x + 6 if x < 0 else 5 - x
    return 0 <= row < len(rows) and 0 <= col < 6 and rows[row][col] == "#"


def near(test, x, y):
    return any(test(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def pulse(level, y, t):
    """A slow wave of light that climbs. One turn of it takes FRAMES frames."""
    return VIOLET[max(1, min(5, int(round(level + 0.9 * math.sin(2 * math.pi * (t / FRAMES - y / 40))))))]


class Skin:
    """The picture of a pillar's side, 32 pixels wide with x from -16 to 15. y goes up from the foot of the pillar."""

    def __init__(self, high, half):
        self.high, self.half = high, half
        self.base, self.glow = {}, {}

    def stone(self, y0, y1, tone):
        """A course of stone with light on its upper and left edges and dark on the others."""
        for y in range(y0, y1):
            w = self.half(y)
            for x in range(-16, 16):
                t = grain(x, y, tone)
                t = tone - 2 if y == y0 or x == w - 1 else tone + 1 if y == y1 - 1 or x == -w else t
                self.base[x, y] = STONE[max(0, min(7, t))]

    def panel(self, y0, y1, margin):
        """A field that is carved into the stone."""
        for y in range(y0, y1):
            w = self.half(y) - margin
            for x in range(-w, w):
                edge = y == y1 - 1 or x == -w
                self.base[x, y] = STONE[0 if edge else 4 if y == y0 or x == w - 1 else grain(x, y, 2) if (x + y) % 5 else 2]

    def sign(self, sign, middle):
        test = lambda x, y: ink(sign, x, y - middle)
        for y in range(middle - 8, middle + 8):
            for x in range(-8, 8):
                if test(x, y):
                    self.shine(x, y, 4 if not test(x, y + 1) else 3.4 if test(x, y - 1) else 2.4)
                elif near(test, x, y):
                    self.base[x, y] = STONE[0] if test(x, y - 1) else HALO

    def shine(self, x, y, level):
        self.base[x, y] = VIOLET[2]
        self.glow[x, y] = level

    def dentils(self, y0, y1, tone):
        for y in range(y0, y1):
            for x in range(-self.half(y) + 1, self.half(y) - 1):
                step = min(x + 16, 15 - x) % 4
                self.base[x, y] = STONE[0 if step in (0, 3) else tone + (1 if y == y1 - 1 else 0)]

    def window(self, y0, y1, margin):
        """Violet glass behind a stone frame, brightest in its middle."""
        middle = (y0 + y1 - 1) / 2
        for y in range(y0, y1):
            w = self.half(y) - margin
            for x in range(-w, w):
                corner = (w - 1 - max(x, -1 - x)) + min(y - y0, y1 - 1 - y)
                if corner < 2:
                    continue
                self.shine(x, y, glass(x, y, max(abs(x + 0.5) / w, abs(y - middle) / (y1 - y0) * 2)))

    def skull(self, y0):
        for y, row in enumerate(reversed(SKULL)):
            for col, c in enumerate(row):
                for x in (col - 8, 7 - col):
                    if c == "*":
                        self.shine(x, y0 + y, 4)
                    elif c != ".":
                        t = 0 if c == "d" else 5 + (y > 8) - (y < 3)
                        self.base[x, y0 + y] = STONE[t]


def glass(x, y, away):
    """Flat rings that grow brighter inwards, with a few slanted glints, as vanilla draws light in a stone."""
    level = 1.7 if away > 0.84 else 2.6 if away > 0.6 else 3.5 if away > 0.34 else 4.5
    return min(4.9, level + (0.9 if (x - y) % 11 in (0, 1) and away < 0.84 else 0))


class Maker:
    """Writes the textures and models of one design. It uses each texture again wherever the same picture comes again."""

    def __init__(self, name, assets):
        self.name, self.assets = name, assets
        self.known, self.models, self.faces = {}, {}, 0

    def texture(self, key, paint, frames=1):
        """paint(u, v, t) gives a color or None, v downwards. Returns None for an empty picture."""
        pixels = tuple(paint(u, v, t) for t in range(frames) for v in range(16) for u in range(16))
        if not any(pixels):
            return None
        if pixels not in self.known:
            sheet = Canvas(16, 16 * frames)
            for i, rgb in enumerate(pixels):
                if rgb:
                    sheet.set(i % 16, i // 16, rgb)
            sheet.save(self.assets / "textures/block/landmark" / ("%s_%s.png" % (self.name, key)),
                       {"frametime": FRAME_TIME, "interpolate": True} if frames > 1 else None)
            self.known[pixels] = "%slandmark/%s_%s" % (ID, self.name, key)
        return self.known[pixels]

    def model(self, kind, light, elements):
        """kind is full for whole cubes, that hide what is behind them, or cut. Returns the block and the number of its model."""
        textures = {"particle": ID + "forinthry_stone"}
        for e in elements:
            for face in e["faces"].values():
                key = "t%d" % len(textures)
                key = next((k for k, v in textures.items() if v == face["texture"] and k != "particle"), key)
                textures[key] = face["texture"]
                face["texture"] = "#" + key
        block = "landmark_%s_%s%s" % (self.name, kind, "_lit%d" % light if light else "")
        own = self.models.setdefault((block, kind, light), [])
        model = "landmark/%s_%d" % (block[9:], len(own))
        own.append(model)
        save(self.assets / "models/block" / (model + ".json"), {"render_type": "minecraft:cutout", "textures": textures, "elements": elements})
        return block, len(own) - 1, sum(len(e["faces"]) for e in elements)

    def finish(self):
        for (block, kind, light), models in self.models.items():
            variants = {"part=%d" % (4 * i + turn): {"model": "wildycraft:block/" + m, **({"y": 90 * turn} if turn else {})}
                        for i, m in enumerate(models) for turn in range(4)}
            save(self.assets / "blockstates" / (block + ".json"), {"variants": variants})
            with open(self.assets / "landmark_blocks.txt", "a") as out:
                out.write("%s %d %d %s\n" % (block, 4 * len(models), light, kind))


def state(made, turn):
    return "%s[part=%d]" % (made[0], 4 * made[1] + turn % 4)


def box(low, high, faces, **more):
    """faces: {side: texture}. Without a uv, the place of the box gives it, so pixels always line up with those of other blocks."""
    shown = {}
    for side, texture in faces.items():
        if texture:
            axis = "xyz".index({"east": "x", "west": "x", "up": "y", "down": "y"}.get(side, "z"))
            edge = high[axis] == 16 if side in ("east", "up", "south") else low[axis] == 0
            shown[side] = {"texture": texture, **({"cullface": side} if edge else {})}
    return {"from": list(low), "to": list(high), "faces": shown, **more}


# ---- Pillars. Boxes are (from, to, half the width) in pixels, from the foot up. ----

class Pillar:
    def __init__(self, boxes, skin, posts=None, core=None, light=7, lamp=(0, 0)):
        self.boxes, self.skin, self.posts, self.core, self.light, self.lamp = boxes, skin, posts, core, light, lamp
        self.high = max(b[1] for b in boxes)

    def layers(self, maker):
        """One block for each 16 pixels of height."""
        side = lambda level, right, kind: maker.texture("%s%d%s" % (kind, level, "r" if right else "l"), lambda u, v, t: (
            self.skin.base.get((u if right else u - 16, level * 16 + 15 - v)) if kind == "side" else self.light_at(u if right else u - 16, level * 16 + 15 - v, t)),
            FRAMES if kind == "glow" else 1)
        plain = maker.texture("stone", lambda u, v, t: STONE[grain(u, v + 50, 4)])
        top = maker.texture("top", lambda u, v, t: STONE[6 if u == 15 or v == 15 else grain(u, v + 80, 4)])
        out = []
        for level in range(math.ceil(self.high / 16)):
            low, elements, lit = level * 16, [], False
            cut = [(max(a, low) - low, min(b, low + 16) - low, w) for a, b, w in self.boxes if a < low + 16 and b > low]
            south, east = side(level, True, "side"), side(level, False, "side")
            glows = side(level, True, "glow"), side(level, False, "glow")
            for a, b, w in cut:
                elements.append(box((0, a, 0), (w, b, w), {"south": south, "east": east, "up": top, "down": plain}))
                if any(glows):
                    lit = True
                    elements.append(box((0, a, 0), (w, b, w), {"south": glows[0], "east": glows[1]}, light_emission=15))
            if self.posts and self.posts[0] < low + 16 and self.posts[1] > low:
                a, b = max(self.posts[0], low) - low, min(self.posts[1], low + 16) - low
                i, o = self.posts[2:]
                elements.append(box((i, a, i), (o, b, o), {"south": south, "east": east, "north": plain, "west": plain}))
            if self.core and self.core[0] < low + 16 and self.core[1] > low:
                a, b, w = max(self.core[0], low) - low, min(self.core[1], low + 16) - low, self.core[2]
                lit = True
                shine = lambda right: maker.texture("core%d%s" % (level, "r" if right else "l"), lambda u, v, t: self.core_at(u if right else u - 16, low + 15 - v, t), FRAMES)
                cap = maker.texture("coretop", lambda u, v, t: self.core_at(u, self.core[0] + v, t), FRAMES)
                elements.append(box((0, a, 0), (w, b, w), {"south": shine(True), "east": shine(False), "up": cap, "down": cap}, light_emission=15))
            whole = cut == [(0, 16, 16)]
            light = 0 if not lit else 12 if self.lamp[0] < low + 16 and self.lamp[1] > low else self.light
            out.append(maker.model("full" if whole else "cut", light, elements))
        return out

    def light_at(self, x, y, t):
        level = self.skin.glow.get((x, y))
        return None if level is None else pulse(level, y, t)

    def core_at(self, x, y, t):
        a, b, w = self.core
        if not (-w <= x < w and a <= y < b):
            return None
        away = max(abs(x + 0.5) / w, abs(y - (a + b - 1) / 2) / (b - a) * 2)
        edge = x in (-w, w - 1) or y in (a, b - 1)
        return VIOLET[2] if edge else pulse(glass(x, y, away * 0.8), y, t)


def totem():
    """OD4. Whole cubes, and one corner stair on top. All else is texture."""
    s = Skin(112, lambda y: 8 if y >= 104 else 16)
    s.stone(0, 5, 5)
    s.dentils(5, 11, 4)
    s.stone(11, 16, 5)
    s.stone(16, 48, 4)
    s.panel(18, 47, 4)
    s.sign(1, 25)
    s.sign(0, 39)
    s.stone(48, 52, 5)
    s.stone(52, 80, 4)
    s.window(55, 77, 5)
    s.stone(80, 96, 4)
    s.stone(93, 96, 5)
    s.skull(81)
    s.stone(96, 104, 5)
    s.stone(104, 112, 5)
    return Pillar([(0, 104, 16), (104, 112, 8)], s, lamp=(48, 80))


def lantern():
    """OD5. A few boxes: a foot, a shaft, a collar, four posts around a glowing cube, and a cap in three steps."""
    boxes = [(0, 8, 16), (8, 48, 14), (48, 56, 16), (80, 88, 16), (88, 96, 12), (96, 104, 6)]
    s = Skin(104, lambda y: next((w for a, b, w in boxes if a <= y < b), 14))
    s.stone(0, 8, 5)
    s.stone(8, 48, 4)
    s.panel(12, 45, 4)
    s.sign(1, 21)
    s.sign(0, 36)
    s.stone(48, 56, 5)
    s.stone(56, 80, 4)
    s.stone(80, 88, 5)
    s.stone(88, 96, 4)
    s.stone(96, 104, 5)
    return Pillar(boxes, s, posts=(56, 80, 10, 14), core=(60, 76, 8), lamp=(56, 80))


def spire():
    """OD6. Tall, and narrower by two pixels at a time, with a stone of light below its stepped point."""
    boxes = [(0, 16, 16), (16, 80, 14), (80, 128, 12), (128, 160, 10), (160, 168, 12), (168, 176, 8), (176, 184, 4)]
    s = Skin(184, lambda y: next(w for a, b, w in boxes if a <= y < b))
    s.stone(0, 5, 5)
    s.dentils(5, 11, 4)
    s.stone(11, 16, 5)
    s.stone(16, 80, 4)
    s.panel(19, 77, 3)
    for sign, y in ((1, 29), (2, 48), (0, 67)):
        s.sign(sign, y)
    s.stone(80, 128, 4)
    s.panel(83, 125, 3)
    for sign, y in ((4, 94), (3, 114)):
        s.sign(sign, y)
    s.stone(128, 160, 5)
    s.window(130, 158, 2)
    s.stone(160, 168, 5)
    s.stone(168, 176, 4)
    s.stone(176, 184, 5)
    return Pillar(boxes, s, lamp=(128, 160))


# ---- The deck ----

def lines(x, z):
    """How bright the floor shines, in pixels from its middle. It is the same after a quarter turn."""
    a, b = abs(x + 0.5), abs(z + 0.5)
    m = max(a, b)
    if 21 < m < 23 or 37 < m < 39 or 2 < m < 4:
        return 3
    if 14 <= a + b < 17 and m < 21:
        return 3.6
    if abs(a - b) < 2 and 25 < m < 36:
        return 2.4
    if m < 24:
        return None
    if a > b:
        far, along = a, z if x > 0 else -1 - z
    else:
        far, along = b, -1 - x if z > 0 else x
    if -24 <= along < 24:
        n = (along + 24) // 16
        return 3.2 if ink((3, 4, 1)[n], along - 16 * n + 16, int(far - 30.5)) else None
    return None


def floor(maker):
    """Forinthry stone with grooves in it. Returns {(x, z): block} of a quarter and the middle."""
    out, stone = {}, ID + "forinthry_stone"
    for x, z in [(0, 0)] + [(x, z) for x in (1, 2) for z in (0, 1, 2)]:
        at = lambda u, v: (x * 16 + u - 8, z * 16 + v - 8)

        def groove(u, v, t):
            p = at(u, v)
            if lines(*p) is not None:
                return VIOLET[1]
            return STONE[0] if lines(p[0], p[1] + 1) is not None else HALO if near(lambda i, j: lines(i, j) is not None, *p) else None

        def shine(u, v, t):
            level = lines(*at(u, v))
            return None if level is None else pulse(level, max(abs(at(u, v)[0] + 0.5), abs(at(u, v)[1] + 0.5)), t)
        tag = "floor%d%d" % (x, z)
        cube = ((0, 0, 0), (16, 16, 16))
        elements = [box(*cube, dict.fromkeys(("east", "west", "south", "north", "up", "down"), stone)),
                    box(*cube, {"up": maker.texture(tag, groove)}), box(*cube, {"up": maker.texture(tag + "_glow", shine, FRAMES)}, light_emission=15)]
        out[x, z] = maker.model("full", 5, elements)
    return out


def deck(b, maker):
    """9x9 blocks, one high, with stairs on each side. Its stones are ones that the game and the mod already have."""
    for x in range(-4, 5):
        for z in range(-4, 5):
            b.set(x, 1, z, FI + ("bricks" if max(abs(x), abs(z)) == 4 else "stone"))
    for (x, z), made in floor(maker).items():
        for turn in range(4 if x or z else 1):
            b.set(x, 1, z, state(made, turn))
            x, z = -z, x
    for side, dx, dz in (("north", 0, 1), ("south", 0, -1), ("west", 1, 0), ("east", -1, 0)):
        for along in range(-2, 3):
            b.set(dx * 5 + dz * along, 1, dz * 5 + dx * along, stairs("deepslate_brick", side))
        for along in (-3, 3):
            b.set(dx * 5 + dz * along, 1, dz * 5 + dx * along, "deepslate_brick_slab[type=bottom]")


def ground(b):
    """The worn path of the third round."""
    from pillars import ground
    ground(b)


def obelisk(pillar, tall=False):
    def make(name, assets):
        b, maker = Build(name, 60), Maker(name, assets)
        deck(b, maker)
        made = pillar()
        for y, layer in enumerate(made.layers(maker)):
            x, z = 0, 0
            for turn in range(4):
                for mx in (4, -3):
                    for mz in (4, -3):
                        b.set(mx + x, y + 2, mz + z, state(layer, turn))
                x, z = -z - 1, x
        maker.finish()
        ground(b)
        print("%s: %d blocks with %d models, %d textures" % (name, len(maker.models), sum(map(len, maker.models.values())), len(maker.known)))
        # The cameras of od1v. The tall one needs to look up a little in front, and a wider lens at the back.
        b.shot(name + "_1_front", (7.6, 5.2, 14.2), (0.1, 7.2 if tall else 4.7, 0), 76 if tall else 62)
        b.shot(name + "_2_pad", (0.9, 6.2, 7.6), (0.1, 2.2, -0.9), 74)
        b.shot(name + "_3_distance", (26, 12, 49), (0.5, 8, 0), 50)
        b.shot(name + "_4_back", (-13, 13, -14), (0, 6 if tall else 4.2, 0), 70 if tall else 62)
        b.clip(name + "_clip", (6.5, 4.6, 11.5), (0, 7 if tall else 4.6, -0.5), 84 if tall else 72, 64 * 15 // 20)
        return b
    return make


BLOCKWORK = {"od4": obelisk(totem), "od5": obelisk(lantern), "od6": obelisk(spire, True)}
