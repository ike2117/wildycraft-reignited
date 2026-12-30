"""Third round: the obelisk as four pillars at the corners of a square, which one stands in to be teleported.

The deck is made around the middle of block 0 (pixel 8), and a pillar around its own axis, which lies between blocks 3 and 4.
Pillars are made for the corner at +x +z, and turned around the deck for the other three.
"""
import math

from generate import FI, Build
from masonry import TAU, Masonry, ink, noise, state, tone
from sculpt import GLOW, STONE, lerp

AXIS = 56
DECK = 72


# ---- The deck ----

class Deck:
    """A low, square deck with steps on all four sides. lines(x, z) gives 0, or 1 to 3 for what shines, from the middle in pixels."""

    def __init__(self, lines, joints):
        self.lines, self.joints = lines, joints

    @staticmethod
    def shape(px, py, pz):
        x, z = abs(px - 8), abs(pz - 8)
        far, near = max(x, z), min(x, z)
        if far < DECK:
            return STONE if far < DECK - 2 or not 4 <= py < 12 else 0
        if near < 40:
            return STONE if py < (10 if far < DECK + 8 else 5) and far < DECK + 16 else 0
        return STONE if near < 47 and far < DECK + 12 and py < 13 else 0

    def grain(self, name, x, y, z):
        dx, dz = x - 8, z - 8
        if name != "up":
            return None
        far = max(abs(dx), abs(dz))
        n = 0.6 * noise(x / 6, 1, z / 6, 3) + 0.4 * noise(x / 2, 1, z / 2, 4)
        if far > DECK:
            return 4.4 + (n - 0.5) * 4
        value = (4.5 if far < 25 else 3.3) + (n - 0.5) * 4.2
        line = self.lines(dx, dz)
        if line:
            return 0.6
        joint = self.joints(dx, dz)
        return value - 1.9 if joint is True else value + joint

    def light(self, colors):
        def paint(x, z, t):
            dx, dz = x - 8, z - 8
            line = self.lines(dx, dz)
            if not line or line == 1 and noise(x / 7, 9, z / 7, 12) > 0.72:
                return None
            # The light runs from the pillars to the middle.
            wave = 0.5 + 0.5 * math.cos((math.hypot(dx, dz) / 34 + t) * TAU)
            return colors[(1 if line == 1 else 2) + (wave > 0.35) + (wave > 0.8)]
        return paint


def flags(dx, dz):
    """Joints between square flagstones of one block and a half, and a tone of its own for each."""
    far = max(abs(dx), abs(dz))
    size = 24 if far < 24 else 16
    a, b = (dx + 24) % size, (dz + 24) % size
    if far >= 24 and (a < 1 or b < 1) or 24 <= far < 25:
        return True
    return 0 if far < 24 else 1.5 * (noise(math.floor((dx + 24) / size) * 3.3, 4, math.floor((dz + 24) / size) * 5.1, 8) - 0.5)


def square_lines(dx, dz):
    x, z = abs(dx), abs(dz)
    far, near = max(x, z), min(x, z)
    if 26 <= far < 28 or far < 22 and (abs(x + z - 20) < 1.1) or far < 5 and far >= 3:
        return 2 if far >= 26 else 3
    # From every pillar's foot to the square.
    if abs(x - z) < 1.5 and 28 <= far < 41:
        return 2
    if 44 <= far < 45 and near < 38:
        return 1
    if 29 <= far < 44 and near < 30:
        # Three signs on each side, to be read from the middle outwards.
        h = -dx if dz > z - 1 and z >= x else dx if z >= x else dz if dx > 0 else -dz
        slot = math.floor((h + 27) / 18)
        if 0 <= slot < 3 and ink((4, 7, 1)[slot], h + 27 - slot * 18 - 9, (36.5 - far) * -1):
            return 3
    return 0


def round_lines(dx, dz):
    away, angle = math.hypot(dx, dz), math.atan2(dz, dx) % TAU
    far = max(abs(dx), abs(dz))
    if abs(away - 27) < 1 or abs(away - 45) < 0.9:
        return 2
    if 28.5 < away < 43.5:
        part = angle / TAU * 16
        if ink((1, 7, 5, 9)[int(part) % 4], -(part % 1 - 0.5) / 16 * TAU * 36, away - 36, 1.9):
            return 3
        return 0
    if away < 26:
        # Four hooks that turn around the middle.
        turn = (angle - away * 0.055) % (TAU / 4)
        if 7 < away < 23 and min(turn, TAU / 4 - turn) * away < 1.3 or 5 < away < 7:
            return 3
    if 46 <= away and far < 43 and abs(abs(dx) - abs(dz)) < 1.5:
        return 2
    return 0


def crack_lines(dx, dz):
    """A frame, and cracks that run from the pillars' clefts into the middle."""
    x, z = abs(dx), abs(dz)
    far, near = max(x, z), min(x, z)
    if 26 <= far < 28 and near < 21:
        return 2
    along, off = (x + z) / 2, (x - z)
    way = 7 * (noise(along / 6, 2, 0, 5) - 0.5) + 3 * (noise(along / 2.4, 4, 0, 6) - 0.5)
    wide = lerp(((0, 2.6), (26, 1.5), (44, 2.4)), along)
    if along < 46 and far < 43 and abs(off * (1 if dx * dz > 0 else -1) - way) < wide:
        return 3
    if 29 <= far < 44 and near < 12:
        h = -dx if dz > 0 and z >= x else dx if z >= x else dz if dx > 0 else -dz
        if ink(3 if z >= x else 8, h, far - 36.5):
            return 3
    return 0


# ---- The pillars ----

def warmth(at, reach, colors, value, strength=1.0):
    """The stone's color with the light of something that glows `at` pixels away on it."""
    share = max(0.0, 1 - at / reach) ** 1.4 * strength
    c, g = tone(value), colors[2]
    return tuple(min(255, int(a + (b - a * 0.35) * share)) for a, b in zip(c, g))


def heart(colors):
    def glow(h, up, t):
        n = noise(abs(h) / 1.6 + 3, up * 5 + math.cos(t * TAU), math.sin(t * TAU), 6)
        core = abs(h) < 2.2
        return colors[max(1, min(4, (3 if core else 2) + (n > 0.62) - (n < 0.33) + (0.5 + 0.5 * math.cos(t * TAU) > 0.7)))]
    return glow


def pulse(colors, y, t):
    """The light of a sign. A brighter wave climbs the pillar."""
    wave = 0.5 + 0.5 * math.cos((y / 70 - t) * TAU)
    return colors[2 + (wave > 0.2) + (wave > 0.82)]


def beacon(name, light):
    """OD1. A stout pillar with signs in each side, an open chamber where its light hangs, and a blunt cap."""
    def shape(px, py, pz):
        x, z = abs(px), abs(pz)
        far, near = max(x, z), min(x, z)
        if py < 5:
            return STONE if far < 15 else 0
        if py < 60:
            return STONE if far < (12 if near < 8 and 13 <= py < 55 else 13) else 0
        if py < 65 or 104 <= py < 109:
            return STONE if far < 15 else 0
        if py < 69:
            return STONE if far < 12 else 0
        if py < 104:
            open_ = lerp(((90, 8), (92, 7), (94, 5), (96, 3), (98, 1), (100, 0)), math.floor(py / 2) * 2) if py < 100 else 0
            return STONE if far < 12 and near >= open_ else 0
        return 0

    s = Masonry(name, 21, 11, light)
    colors = s.colors

    def grain(side, x, y, z):
        far = max(abs(x), abs(z))
        h = x if side in ("up", "down") else s.across(side, x, z)
        own = s.plain("south", x, z) if side in ("up", "down") else s.plain(side, h, y)
        if 13 <= y < 55 and far < 12.01 and abs(h) < 8:
            return own - 1.5
        if 68 < y < 101:
            # The chamber is warm inside, and hardly so outside.
            return warmth(math.hypot(x, y - 84, z), 26, colors, own, 0.95) if far < 11.4 or side == "up" else own
        return own - 1.6 if side not in ("up", "down") and int(y) in (22, 45) and abs(h) > 8 else own

    s.grain = grain
    s.add(1, ((-16, 15), (0, 109), (-16, 15)), shape)
    s.skirt(5, 15, 13)
    s.skirt(55.5, 13, 14.86)
    s.skirt(99.5, 12, 13.86)
    s.skirt(109, 13.4, 7.6)
    s.skirt(109 + 5.8 / math.tan(math.radians(22.5)), 7.6, 0, 45)
    s.skirt(84, 7, 0, glow=heart(colors))
    s.skirt(84 - 7 / math.tan(math.radians(22.5)) + 1.8, 0.75, 7, glow=heart(colors))

    def rune(side):
        def paint(a, y, t):
            h = a if side == "south" else -a
            if ink(3, h, y - 43) or ink(4, h, y - 24):
                return pulse(colors, y, t)
            return None
        return paint
    for side in ("south", "east"):
        s.sign(side, 12, (0, 8), (14, 54), rune(side))
    return s, True


TIERS = (7, 24, 42, 60, 73, 84, 93, 101, 108, 114, 120, 125, 130, 134, 138, 142, 145)


def fang(name, light):
    """OD2. A stone like a claw, bent over the square, with a seam of light on its inner edge."""
    def tier(y):
        return next((i for i, top in enumerate(TIERS) if y < top), None)

    def layer(i):
        """How far this layer has moved towards the middle, and half its width."""
        if i == 0:
            return 0, 15
        t = (TIERS[i - 1] - 7) / (TIERS[-1] - 7)
        return round(27 * t ** 1.9), max(2, round(13.5 * (1 - t) ** 0.62))

    def shape(px, py, pz):
        i = tier(py)
        if i is None:
            return 0
        shift, half = layer(i)
        x, z = px + shift, pz + shift
        if max(abs(x), abs(z)) > half:
            return 0
        if i == 0:
            return STONE
        cut = 4 if half > 8 else 3 if half > 5 else 2
        # The inner edge is notched, and shines at the bottom of the notch.
        if half > 3 and x < -half + cut and z < -half + cut:
            return GLOW if x > -half + cut - 1 or z > -half + cut - 1 else 0
        return STONE

    s = Masonry(name, 22, 10, light)
    colors = s.colors
    s.add(1, ((-46, 15), (0, 145), (-46, 15)), shape)

    def grain(side, x, y, z):
        i = tier(y)
        shift, half = layer(i)
        if side in ("up", "down"):
            return s.plain("south", x + shift, z + shift) + (0.4 if side == "up" else 0)
        h = s.across(side, x + shift if side in ("south", "north") else 0, z + shift if side in ("east", "west") else 0)
        own = s.plain(side, h, y)
        near = math.hypot(x + shift + half, z + shift + half)
        if i and side in ("north", "west") and near < 9 and half > 3:
            return warmth(near, 10, colors, own, 0.55)
        return own
    s.grain = grain
    s.skirt = None
    for i, signs in ((1, (2, 8)), (2, (7, 3)), (3, (9, 5))):
        shift, half = layer(i)
        middle = (TIERS[i - 1] + TIERS[i]) / 2
        for side in ("south", "east"):
            def paint(a, y, t, side=side, sign=signs[side == "east"], middle=middle, shift=shift):
                h = a + shift if side == "south" else -(a + shift)
                return pulse(colors, y, t) if ink(sign, h, y - middle) else None
            s.sign(side, half - shift, (-shift - 8, -shift + 8), (TIERS[i - 1], TIERS[i]), paint)
    return s, False


def cleft(name, light):
    """OD3. A tall, true obelisk that is split from its point down, one half a little higher than the other."""
    top = {1: 121, -1: 107}
    widths = ((6, 15), (9, 14), (52, 13), (92, 12), (200, 11))
    way = ((26, 0), (36, 1), (44, -1), (55, 1), (66, 0), (76, 2), (88, 0), (98, 1), (107, 0))
    gap = ((60, 1), (74, 1), (75, 2), (98, 2), (99, 3))

    def middle(y):
        return next((v for u, v in reversed(way) if y >= u), 0)

    def half(y):
        return next(w for u, w in widths if y < u)

    def shape(px, py, pz):
        w = half(py)
        if max(abs(px), abs(pz)) > w:
            return 0
        x = px - middle(py)
        if py < 26:
            return STONE
        if py < 60:
            # At first only a crack.
            deep = w - abs(pz)
            return STONE if abs(x) > 1 or deep > 2 else GLOW if deep > 1 else 0
        side = 1 if x > 0 else -1
        if py >= top[side]:
            return 0
        g = lerp(gap, math.floor(py))
        if abs(x) < g:
            return 0
        # The halves keep a rim of stone, and shine deeper in.
        return GLOW if abs(x) < g + 1 and abs(pz) < w - 3 else STONE

    s = Masonry(name, 23, 10, light)
    colors = s.colors
    s.add(1, ((-16, 15), (0, 121), (-16, 15)), shape)

    def grain(side, x, y, z):
        own = s.plain("south", x, z) if side in ("up", "down") else s.plain(side, s.across(side, x, z), y)
        off = abs(x - middle(y))
        return warmth(off, 7, colors, own, 0.45) if y > 28 and side in ("south", "north") and off < 7 else own
    s.grain = grain
    g = 3
    for sign, y in top.items():
        across = lambda r: (g, r) if sign > 0 else (-r, -g)
        for side in ("south", "north"):
            s.facet(side, y, 11, g, across(11), across(g))
        s.facet("east" if sign > 0 else "west", y, 11, g, (-11, 11), (-g, g))
        long = (11 - g) / math.tan(math.radians(22.5))
        n = lambda h, up, t: tone(4.4) if abs(h) > 11 - 8 * up - 2.2 else colors[max(1, min(4, 3 + round(1.1 * math.sin(h / 2 + up * 6 + t * TAU))))]
        s.facet("west" if sign > 0 else "east", y, -g, -g, (-11, 11), (-g, g, long), 0, glow=n)

    def runes(a, y, t, east):
        h = -a if east else a
        for i, at in enumerate((82, 63, 40, 21)):
            if ink(((1, 9, 5, 7) if east else (4, 2, 8, 3))[i], h, y - at):
                return pulse(colors, y, t)
        return None
    for side, east in (("east", True), ("west", False)):
        out = 1 if east else -1
        s.sign(side, 13 * out, (-8, 8), (10, 52), lambda a, y, t, east=east: runes(a, y, t, east))
        s.sign(side, 12 * out, (-8, 8), (52, 92), lambda a, y, t, east=east: runes(a, y, t, east))
    return s, False


# ---- The whole ----

def obelisk(pillar, lines, joints=flags, light="ember"):
    def make(name, assets):
        b = Build(name, 60)
        deck = Deck(lines, joints)
        floor = Masonry(name + "_deck", 20, 5, light, deck.grain)
        floor.add(0, ((-88, 103), (0, 15), (-88, 103)), deck.shape)
        wedge = lambda c: c[0] >= 1 and c[2] >= 0 or c[0] == c[2] == 0
        floor.sign("up", 16, (0, 80), (0, 80), deck.light(floor.colors), wedge)
        models = faces = 0
        for (x, y, z), made in floor.write(assets, wedge).items():
            models += 1
            for turn in range(4 if x or z else 1):
                b.set(x, y + 1, z, state(made, turn))
                faces += made[2]
                x, z = -z, x
        stone, quarter = pillar(name, light)
        for (x, y, z), made in stone.write(assets, (lambda c: c[0] == 0 and c[2] == 0) if quarter else lambda c: True).items():
            models += 1
            for own in range(4 if quarter else 1):
                wx, wz = x + 4, z + 4
                for turn in range(4):
                    b.set(wx, y + 2, wz, state(made, turn + own))
                    faces += made[2]
                    wx, wz = -wz, wx
                x, z = -z - 1, x
        print("%s: %d models, %d blocks, %d faces" % (name, models, sum("landmark_" in v for v in b.blocks.values()), faces))
        ground(b)
        tag = name
        b.shot(tag + "_1_front", (7.6, 5.2, 14.2), (0.1, 4.7, 0), 62)
        b.shot(tag + "_2_pad", (0.9, 6.2, 7.6), (0.1, 2.2, -0.9), 74)
        b.shot(tag + "_3_distance", (26, 12, 49), (0.5, 8, 0), 50)
        b.shot(tag + "_4_back", (-13, 13, -14), (0, 4.2, 0), 62)
        b.clip(tag + "_clip", (6.5, 4.6, 11.5), (0, 4.6, -0.5), 72, 48)
        return b
    return make


def ground(b, first=6):
    """Solid stone below the deck, and what the years left around it. first: how far from the middle the paths begin."""
    for x, z in {(p[0], p[2]) for p in b.blocks if p[1] == 1}:
        b.set(x, 0, z, FI + "stone")
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        for out in range(first, first + 4):
            for side in range(-2, 3):
                x, z = dx * out + dz * side, dz * out + dx * side
                if b.r.random() < 0.75 - 0.17 * (out - first) - 0.08 * abs(side):
                    b.put(x, 0, z, b.pick((FI + "stone", 4), ("cracked_forinthry_bricks", 3), (FI + "bricks", 2)))


PILLARS = {"od1": obelisk(beacon, square_lines), "od1v": obelisk(beacon, square_lines, light="orchid"),
           "od2": obelisk(fang, round_lines), "od3": obelisk(cleft, crack_lines)}
