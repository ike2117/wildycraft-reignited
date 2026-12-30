"""Second round: three waystones that nobody could build from vanilla blocks. All grew out of obelisk OA, the Cleft Waystone.

Shapes are in pixels, 16 to a block, around the middle of block 0 (pixel 8). See sculpt.py.
"""
import math
import random
from functools import lru_cache

from generate import FI, Build
from sculpt import GLOW, ID, STONE, VIOLET, Sculpture, block, glyph, lerp, noise, save

MID = 8
TAU = 2 * math.pi


def crystal(b, x, y, z):
    """The great crystal, 5.5 blocks high, with its middle at the lower edge of y."""
    b.set(x, y + 1, z, "landmark_crystal[part=0]")
    b.set(x, y, z, "landmark_crystal[part=1]")
    b.set(x, y - 2, z, "landmark_crystal[part=2]")


# ---- The dais ----

class Dais:
    """A round floor with a ring of signs in it. What is broken off of it is gone for good."""

    def __init__(self, cz, r, seed, pad=None, gone=lambda angle: 0.0):
        self.cz, self.r, self.seed, self.gone = MID + cz * 16, r * 16, seed, gone
        # The middle of the sign that one stands on.
        self.pad = self.cz if pad is None else MID + pad * 16

    def polar(self, x, z):
        dx, dz = x - MID, z - self.cz
        return math.hypot(dx, dz), math.atan2(dz, dx) % TAU

    def height(self, x, z):
        """How high it is there, or 0."""
        away, angle = self.polar(x, z)
        # Whole paving stones of the rim are missing, or have sunk.
        stone = random.Random(int(angle / TAU * 24) * 31 + self.seed)
        fate = stone.random() + self.gone(angle)
        chip = 5 * noise(x / 4, 3, z / 4, self.seed)
        if away > self.r - (22 if fate > 1.15 else 13 if fate > 0.72 else 0) - (chip if away < self.r - 1.5 or fate > 0.5 else 0) * (fate > 0.35):
            return 0
        if away > self.r - 13:
            return 3 if fate > 0.55 else 5
        return 11

    def shape(self, x, y, z):
        return STONE if y - 16 < self.height(x, z) else 0

    def lines(self, x, z):
        """1 in a joint, 2 where a line of light runs, 3 for a sign, else 0."""
        away, angle = self.polar(x, z)
        r = self.r
        dz = z - self.pad
        near = math.hypot(x - MID, dz)
        if abs(away - r + 21) < 1 or abs(away - r + 45) < 1 and near > 30 or abs(near - 29) < 1:
            return 2
        if r - 41 < away < r - 25:
            n = 24
            part = angle / TAU * n
            u, v = part % 1, (r - 26 - away) / 14
            if glyph(int(part) * 7 + 3, (u - 0.2) / 0.6, v):
                return 3
            return 0
        if near < 30:
            dx, dz = abs(x - MID), abs(dz)
            if abs(dx + dz - 26) < 1.2 or abs(max(dx, dz) - 9) < 0.9:
                return 3
            if near < 4:
                return 3
            return 0
        n = 24 if away > r - 45 else 12
        if (angle / TAU * n % 1) * TAU / n * away < 1 or abs(away - (r - 13)) < 0.6:
            return 1
        return 0

    def paint(self, x, y, z, name, sharp, hollow):
        away, angle = self.polar(x + 0.5, z + 0.5)
        n = 0.6 * noise(x / 6, y, z / 6, self.seed) + 0.4 * noise(x / 2, y, z / 2, self.seed + 1)
        ring = int((away + 3) // 24)
        block = noise(int(angle / TAU * 24) * 3.7, ring * 5.3, 1.5, 9)
        tone = 2 + round((n - 0.5) * 3.4 + (block - 0.5) * 2.4)
        if name == "up":
            line = self.lines(x + 0.5, z + 0.5)
            if line:
                tone = 0
            elif self.r - 41 < away < self.r - 25:
                tone -= 1
        if sharp:
            tone += 2
        elif hollow:
            tone -= 1
        return [(0x14, 0x11, 0x1b), (0x24, 0x1f, 0x2e), (0x33, 0x2d, 0x3e), (0x42, 0x3b, 0x4f), (0x54, 0x4c, 0x64), (0x74, 0x6a, 0x88)][max(0, min(5, tone))]

    def ink(self, x, z, t):
        """The light in the lines. A brighter wave runs around the ring."""
        line = self.lines(x + 0.5, z + 0.5)
        if line < 2 or self.height(x + 0.5, z + 0.5) < 11:
            return None
        away, angle = self.polar(x + 0.5, z + 0.5)
        if noise(x / 9, 8, z / 9, self.seed + 4) > 0.7:
            return None
        wave = 0.5 + 0.5 * math.cos(angle * 2 - t * TAU) if math.hypot(x - MID, z - self.pad) > 32 else 0.5 + 0.5 * math.cos(math.hypot(x - MID, z - self.pad) / 5 - t * TAU)
        return VIOLET[(2 if line == 2 else 3) + (wave > 0.55) + (wave > 0.9)]


def standing(s, piece, x, z, high, wide, index, lean=0.0, out=(0, 1)):
    """A small stone at the rim, with a sign cut into the side that looks outwards."""
    def shape(px, py, pz):
        y = py - 16
        dx, dz = px - x - lean * y, pz - z
        hw = wide * lerp(((0, 1), (high, 0.62)), y // 6 * 6)
        if abs(dx) > hw or abs(dz) > hw * 0.72 or y > high - 0.9 * (dx + hw):
            return 0
        if abs(dx) + abs(dz) > hw * 1.5:
            return 0
        if abs(dz) > hw * 0.72 - 1.01 and glyph(index, (dx * (1 if dz > 0 else -1) + 5) / 10, (high * 0.64 - y) / 14):
            return 0
        if abs(dz) > hw * 0.72 - 2.01 and glyph(index, (dx * (1 if dz > 0 else -1) + 5) / 10, (high * 0.64 - y) / 14):
            return GLOW
        return STONE
    s.add(piece, ((int(x - wide - 9), int(x + wide + 9)), (16, 16 + high), (int(z - wide), int(z + wide))), shape)


def finish(b, s, assets, dais, shots):
    """Puts the sculpture on the ground and gives the dais something to stand on."""
    for (x, y, z), state in s.write(assets).items():
        b.put(x, y, z, state)
    for x, z in {(p[0], p[2]) for p in b.blocks if p[1] == 1}:
        whole = all(dais.height(x * 16 + i, z * 16 + j) for i in (1, 15) for j in (1, 15))
        b.put(x, 0, z, FI + "stone" if whole else "forinthry_cinder")
    b.put(0, 0, 0, FI + "stone")
    for name, eye, target, fov in shots:
        b.shot(name, eye, target, fov)


def signs(rows, x, y, size=2):
    """The index of the row whose sign has ink at x, y. rows: (middle x, top y, sign)."""
    for cx, top, index in rows:
        if glyph(index, (x - cx + 2.5 * size) / (5 * size), (top - y) / (7 * size)):
            return True
    return False


# ---- 1: The Hanging Waystone ----

def hanging(name, assets):
    """The stone hangs over its dais and has come apart where it was cut. Every slice floats in its place."""
    b = Build(name, 41)
    wide = ((92, 0), (150, 19), (240, 48), (330, 57), (430, 50), (520, 38))
    deep = ((92, 0), (150, 14), (240, 28), (330, 32), (430, 27), (520, 19))
    crack = ((90, 2), (170, 6), (205, -5), (240, 5), (275, -4), (300, 0), (420, 0), (450, 6), (520, -2))
    gap = ((90, 0), (165, 0), (180, 2), (262, 5), (296, 15), (335, 27), (392, 27), (430, 17), (470, 9), (520, 13))
    cuts = lambda x, y: (y - 176 - 0.42 * x, y - 262 + 0.5 * x, y - 408 - 0.55 * x, y - 372 + 0.62 * x)
    rows = [(cx, top, i * 3 + k) for k, cx in enumerate((-37, 37)) for i, top in enumerate(range(418, 262, -22))]

    def part(x, y):
        tip, left_low, right_high, left_high = cuts(x, y)
        if tip < 0:
            return 1, -tip
        c = lerp(crack, y)
        g = lerp(gap, y)
        if x > c + g:
            return (2, min(x - c - g, tip, -right_high)) if right_high < 0 else (3, min(x - c - g, right_high))
        if x < c - g:
            if left_low < 0:
                return 4, min(c - g - x, tip, -left_low)
            return (5, min(c - g - x, left_low, -left_high)) if left_high < 0 else (6, min(c - g - x, left_high))
        return 0, 0

    def slice_(piece):
        def shape(px, py, pz):
            x, y, z = px - MID - move[piece][0], py - move[piece][1], pz - MID - move[piece][2]
            step = y // 4 * 4
            hw, hd = lerp(wide, step), lerp(deep, step)
            ax, az = abs(x), abs(z)
            if ax > hw or az > hd or ax / hw + az / hd > 1.74:
                return 0
            if y > 486 + 0.9 * (x // 2 * 2) or y > 556 - 1.6 * (x // 2 * 2):
                return 0
            which, inside = part(x, y)
            if which != piece:
                return 0
            # Light bleeds out of every cut.
            if inside < 1.6 and (az > hd - 3 and noise(y / 9, x / 9, 2, 13) > 0.3 or noise(x / 6, y / 9, z / 6, 12) > 0.6):
                return GLOW
            if az > hd - 2 and signs(rows, x * (1 if z > 0 else -1), y):
                return 0 if az > hd - 1 else GLOW
            if az > hd - 1 and abs(ax - hw * 0.68) < 0.8 and not 262 < y < 420 and y > 190:
                return 0
            return STONE
        return shape

    def column(piece):
        def there(px, py):
            x, y = px - MID - move[piece][0], py - move[piece][1]
            return abs(x) <= lerp(wide, y // 4 * 4) and part(x, y)[0] == piece
        return there

    move = {1: (0, -13, 0), 2: (3, 0, 0), 3: (12, 17, -3), 4: (-3, -3, 0), 5: (-7, 10, 2), 6: (-19, 28, 5)}
    dais = Dais(0, 7.2, 7)
    s = Sculpture(name, 3, lambda piece, x, y, z, side, sharp, hollow: dais.paint(x, y, z, side, sharp, hollow) if piece == 0 else None, ink=dais.ink)
    s.add(0, ((-112, 128), (16, 27), (-112, 128)), dais.shape)
    for piece in move:
        s.add(piece, ((-90, 106), (72, 590), (-32, 48)), slice_(piece), column(piece))
    for i, (deg, high, size) in enumerate(((28, 44, 9), (152, 30, 9), (205, 52, 10), (335, 26, 9), (270, 58, 11))):
        a = math.radians(deg)
        standing(s, 7 + i, MID + 92 * math.cos(a), MID + 92 * math.sin(a), high, size, i * 2 + 1, 0.12 * math.cos(a))
    crystal(b, 0, 23, 0)
    # What broke off winds up from the dais to the stone.
    for i in range(17):
        a, r, y = 0.7 + i * 0.83, 5.9 - 0.16 * i, 3.4 + i * 0.72
        b.put(round(r * math.cos(a)), round(y), round(r * math.sin(a) * 0.9), "landmark_shard[part=%d]" % ((5, 4, 2, 5, 0, 4, 5, 3)[i % 8]))
    for x, y, z, part_ in ((-6, 27, 0, 2), (-6, 31, 1, 5), (-4, 33, 0, 4), (6, 34, 0, 4), (7, 30, -1, 5), (5, 14, 1, 0), (-6, 17, 0, 3)):
        b.put(x, y, z, "landmark_shard[part=%d]" % part_)
    finish(b, s, assets, dais, (
        ("oa1_1_exterior", (11, 8, 23), (0.3, 16.2, 0), 74), ("oa1_2_pad", (4.4, 3.4, 9.5), (-0.4, 7.2, 0), 78),
        ("oa1_3_distance", (26, 12, 49), (0.5, 14, 0), 50), ("oa1_4_back", (15, 18, -22), (0.5, 17, 0), 66)))
    b.clip("oa1_clip", (4.5, 7, 17), (0.2, 12.5, 0), 78, 48)
    return b


# ---- 2: The Orrery Waystone ----

def orrery(name, assets):
    """Two blades of one split stone, and between them a crystal that turns, with its broken pieces in orbit."""
    b = Build(name, 42)
    cz = -3
    zc = MID + cz * 16
    bottom, top = 12, 492

    @lru_cache(None)
    def lens(y, low, high, half):
        """Half the width of a pointed arch at y."""
        t = (y - low) / (high - low) * 2 - 1
        if abs(t) >= 1:
            return -1
        r = (((high - low) / 2) ** 2 + half ** 2) / (2 * half)
        return math.sqrt(max(0, r * r - (t * (high - low) / 2) ** 2)) - (r - half)

    rows = [(0, 104, 4), (0, 84, 6), (0, 64, 8)]

    def blade(side):
        def shape(px, py, pz):
            x, y, z = px - MID, py, pz - zc
            step = y // 3 * 3
            outer = lens(step + 60, bottom - 40, top + 60, 87) if step > 150 else lerp(((16, 50), (28, 50), (40, 42), (150, lens(210, bottom - 40, top + 60, 87))), step)
            inner = lens(step, 138, top + 40, 58)
            hd = lerp(((16, 36), (28, 36), (40, 26), (150, 21), (330, 13), (470, 5)), step)
            crack = lerp(((16, 0), (40, 4), (64, -4), (92, 5), (120, -3), (140, 0)), y)
            x = x if side > 0 else -x
            edge = x - (crack * side + 1.6)
            if y > 138:
                edge = x - max(inner, 1.6)
            ax, az = x, abs(z)
            if edge < 0 or ax > outer or az > hd:
                return 0
            # The blades have sharp backs.
            if (outer - ax) < (az - hd * 0.3) * 0.75 and y > 44:
                return 0
            if edge < (az - hd * 0.55) * 0.8 and y > 150:
                return 0
            limit = 470 if side > 0 else 392
            broken = y - limit - (0.9 * (ax - 20) if side > 0 else -0.8 * (ax - 40)) - 7 * (noise(ax / 5, 2, z / 5, 6) - 0.5)
            if broken > 0:
                return 0
            if side < 0 and broken > -2:
                return GLOW
            if edge < 2 and (y < 142 or noise(y / 8, z / 6, side, 4) > 0.42 and az < hd * 0.5):
                return GLOW
            # A line of light follows the back of each blade, with signs between.
            if az > hd - 2 and y > 46:
                middle = (outer + max(inner, 0)) / 2
                along = (y - 150) % 38
                inked = y > 150 and glyph(int((y - 150) // 38) + (5 if side < 0 else 0), ((x - middle) * (1 if z > 0 else -1) * side + 5) / 10, (24 - along) / 14)
                if y > 150 and hd > 7 and inked or y < 130 and signs([(side * 26, 118, 2 + side), (side * 27, 92, 5 + side)], x * side * (1 if z > 0 else -1), y):
                    return 0 if az > hd - 1 else GLOW
            return STONE
        return shape

    def inside(x, y):
        """The blades are nowhere wider or nearer to the middle than this."""
        if y < 150:
            return x < 80
        return lens(y // 3 * 3, 138, top + 40, 58) - 1 <= x <= lens(y // 3 * 3 + 60, bottom - 40, top + 60, 87) + 1

    dais = Dais(0.6, 7.4, 8, 2.7)
    s = Sculpture(name, 6, lambda piece, x, y, z, side, sharp, hollow: dais.paint(x, y, z, side, sharp, hollow) if piece == 0 else None, ink=dais.ink)
    s.add(0, ((-114, 130), (16, 27), (-110, 142)), dais.shape)
    for piece, side in ((1, 1), (2, -1)):
        s.add(piece, ((MID - 92, MID + 92), (16, 560), (zc - 37, zc + 37)), blade(side), lambda px, py, side=side: inside(abs(px - MID), py) and (px - MID) * side > -8)
    for i, (x, z, high) in enumerate(((-86, 62, 40), (100, 66, 30), (-100, 0, 24), (118, 4, 46))):
        standing(s, 3 + i, x, z, high, 9, i * 3 + 2)
    b.set(0, 19, cz, "landmark_heart[design=0]")
    finish(b, s, assets, dais, (
        ("oa2_1_exterior", (-10, 8, 22), (0.5, 14, -1), 70), ("oa2_2_pad", (4.6, 4.2, 13), (-0.2, 8.6, -3), 78),
        ("oa2_3_distance", (26, 12, 49), (0.5, 13, 0), 50), ("oa2_4_back", (15, 17, -25), (0.5, 15, -2), 66)))
    b.clip("oa2_clip", (-7, 13, 15), (0.3, 17.6, -3), 68, 72)
    return b


# ---- 3: The Rift Waystone ----

def rift(name, assets):
    """The stone still stands, but the split in it has torn the world too: another sky shows through, and the stone comes apart into it."""
    b = Build(name, 43)
    cz = -2
    zc = MID + cz * 16
    height = 500
    lean = lambda y: 0.05 * (y - 16)
    tear = ((92, 0), (112, 7), (150, 16), (190, 15), (232, 26), (282, 38), (330, 36), (372, 38), (412, 27), (450, 21), (490, 17), (540, 21))
    way = ((92, -3), (130, 5), (168, -5), (215, 6), (262, -4), (312, 4), (360, -3), (404, 6), (446, -2), (540, 5))

    def off(x, y):
        """How far a place is outside of the tear. Its rim is broken in steps."""
        jag = 9 * (noise(3, y / 9, 1 if x > 0 else 2, 21) - 0.5) + 5 * (noise(5, y // 3, 3 if x > 0 else 4, 22) - 0.5)
        return abs(x - lerp(way, y)) - lerp(tear, y) - jag

    rows = [(-48, top, i) for i, top in enumerate(range(420, 60, -26))] + [(48, top, i + 4) for i, top in enumerate(range(200, 60, -26))]

    def stone(px, py, pz):
        y, z = py, pz - zc
        x = px - MID - lean(y // 5 * 5)
        step = y // 5 * 5
        hw = lerp(((16, 72), (30, 72), (31, 64), (300, 60), (500, 47)), step)
        hd = lerp(((16, 36), (30, 36), (31, 28), (300, 22), (500, 14)), step)
        ax, az = abs(x), abs(z)
        if ax > hw or az > hd or (hw - ax) + (hd - az) < 6:
            return 0
        if y > height - 24 - 1.1 * (x // 2 * 2):
            return 0
        away = off(x, y) if y > 92 else 99
        if away < 0:
            return 0
        # The right half goes to pieces from its top down, in cubes.
        cube = 6
        worn = lerp(((150, -0.3), (230, 0.25), (330, 0.62), (430, 1.02), (470, 1.2)), y) * lerp(((14, 0.5), (56, 1.1)), x)
        if x > 0 and noise(x // cube * 1.7, y // cube * 1.7, z // cube * 1.7, 31) < worn:
            return 0
        if away < 1.6 and (az > hd - 3 or az < 2 or noise(x / 6, y / 8, z / 4, 14) > 0.62):
            return GLOW
        if away < 11 and noise(x / 3.5, y / 9, z / 5, 14) > 0.76:
            return GLOW
        if az > hd - 2 and y < 440 and signs(rows, x * (1 if z > 0 else -1), y) and (x < 0 or y < 210):
            return 0 if az > hd - 1 else GLOW
        return STONE

    def dust(px, py, pz):
        """The cubes that have come off. They thin out as they rise."""
        cube = lerp(((180, 6), (420, 4), (560, 3)), py // 24 * 24)
        cube = int(cube)
        ix, iy, iz = px // (cube * 2), py // (cube * 2), pz // (cube * 2)
        if px % (cube * 2) > cube or py % (cube * 2) > cube or pz % (cube * 2) > cube:
            return 0
        x, z = ix * cube * 2 - MID - lean(iy * cube * 2), iz * cube * 2 - zc
        y = iy * cube * 2
        far = math.hypot((x - lerp(((200, 54), (540, 48)), y)) / lerp(((200, 14), (480, 46)), y), z / 34)
        chance = 0.46 * (1 - far) * lerp(((190, 0), (260, 0.8), (400, 1), (560, 0.35)), y)
        if x < 16 or noise(ix * 1.7 + 0.5, iy * 1.7 + 0.5, iz * 1.7 + 0.5, 51) > chance + 0.12 * (chance > 0):
            return 0
        return GLOW if noise(ix * 2.3, iy * 2.3, iz * 2.3, 52) > 0.72 else STONE

    dais = Dais(0.8, 7.3, 11, 3.2, lambda angle: 0.9 * (math.cos(angle - 5.6) > 0.8))
    s = Sculpture(name, 9, lambda piece, x, y, z, side, sharp, hollow: dais.paint(x, y, z, side, sharp, hollow) if piece == 0 else None, ink=dais.ink)
    s.add(0, ((-112, 128), (16, 27), (-106, 142)), dais.shape)
    s.add(2, ((40, 150), (190, 575), (zc - 34, zc + 34)), dust, lambda px, py: all(v % (2 * c) <= c for c in [int(lerp(((180, 6), (420, 4), (560, 3)), py // 24 * 24))] for v in (px, py)))
    s.add(1, ((-66, 106), (16, 540), (zc - 37, zc + 37)), stone, lambda px, py: abs(px - MID - lean(py // 5 * 5)) <= 72)
    for i, (x, z, high) in enumerate(((-88, 66, 44), (92, 78, 26), (-104, 10, 28))):
        standing(s, 3 + i, x, z, high, 9, i * 3 + 1)
    # The other sky: one sheet of it per block, cut to the tear.
    skies = set()
    for y in range(90, 520):
        for px in range(-50, 90):
            x = px + 0.5 - MID - lean(y // 5 * 5)
            if off(x, y + 0.5) < 1.2 and y < height - 30 - 1.1 * x:
                skies.add((px, y))
    alone = sky_sheets(s, skies, cz)
    for (x, y, z), state in s.write(assets).items():
        b.put(x, y, z, state)
    for at, state in sky_blocks(assets, alone).items():
        b.set(*at, state)
    # Crystals burst from the wound's foot and out of the ground behind the break.
    for x, y, z, part in ((6, 1, -1, 7), (6, 1, 0, 6), (7, 1, 1, 7), (5, 1, 1, 8), (6, 1, -3, 7), (5, 1, -5, 8), (-5, 1, -5, 6), (-6, 1, -4, 6), (7, 1, -1, 7)):
        b.put(x, y, z, "landmark_shard[part=%d]" % part)
    crystal(b, 1, 19, -1)
    finish_only(b, dais)
    for shot in (("oa3_1_exterior", (-9, 8, 24), (1.4, 15.2, -1), 72), ("oa3_2_pad", (-3.8, 3.6, 12.4), (1.0, 8.4, -2), 78),
                 ("oa3_3_distance", (26, 12, 49), (1, 14, 0), 50), ("oa3_4_back", (-14, 16, -24), (1.2, 16, -1), 66)):
        b.shot(*shot)
    b.clip("oa3_clip", (-4, 11, 17), (1.6, 18.5, -1), 68, 48)
    return b


def finish_only(b, dais):
    for x, z in {(p[0], p[2]) for p in b.blocks if p[1] == 1}:
        whole = all(dais.height(x * 16 + i, z * 16 + j) for i in (1, 15) for j in (1, 15))
        b.put(x, 0, z, FI + "stone" if whole else "forinthry_cinder")
    b.put(0, 0, 0, FI + "stone")


def sky_sheets(s, pixels, cz):
    """Gives the stone's own cells their part of the sky, and returns what lies in cells without stone."""
    cells, alone = {}, {}
    for x, y in pixels:
        cells.setdefault((x >> 4, y >> 4), set()).add((x & 15, y & 15))
    for (cx, cy), found in sorted(cells.items()):
        elements = []
        while found:
            x0, y0 = min(found, key=lambda p: (p[1], p[0]))
            x1 = x0
            while (x1, y0) in found:
                x1 += 1
            y1 = y0
            while all((x, y1) in found for x in range(x0, x1)):
                found -= {(x, y1) for x in range(x0, x1)}
                y1 += 1
            u, v = cx % 4 * 16, -(cy + 1) % 4 * 16
            uv = [(u + x0) / 4, (v + 16 - y1) / 4, (u + x1) / 4, (v + 16 - y0) / 4]
            elements.append({"from": [x0, y0, 8], "to": [x1, y1, 8], "shade": False, "light_emission": 15,
                             "faces": {"south": {"uv": uv, "texture": "#sky"}, "north": {"uv": [uv[2], uv[1], uv[0], uv[3]], "texture": "#sky"}}})
        (s.sheets if (cx, cy, cz) in s.cells else alone)[(cx, cy, cz)] = elements
    return alone


def sky_blocks(assets, cells):
    out, models = {}, []
    for at, elements in cells.items():
        out[at] = "landmark_sky[part=%d]" % len(models)
        models.append("landmark/sky_%d" % len(models))
        save(assets / "models/block" / (models[-1] + ".json"), {"ambientocclusion": False, "render_type": "minecraft:cutout", "elements": elements,
                                                                "textures": {"particle": ID + "landmark/sky", "sky": ID + "landmark/sky"}})
    block(assets, "landmark_sky", models, 11, "sky")
    return out


WAYSTONES = {"oa1": hanging, "oa2": orrery, "oa3": rift}
