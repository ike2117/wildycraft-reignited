"""The Cinder Keep of the Wilderness, block by block: a square watchtower of Forinthry bricks, torn open at its south-east corner.

x is east, y up and z south, with the middle of the tower at 0, 0. y 0 is the ground's top block, so one stands at y 1. South is the
gate. Two flights of stairs lead to a watch room and to a chest on top, and nobody has to build or break anything on the way.
The numbers behind the wear are drawn in a fixed order: one draw more or less changes every stone after it. So the walls are first put up
of all their stones, and tidied() then gives them their places. The owner picked this look from prototypes/wilderness-landmarks (wa3), so
compare its pictures after any change.
"""
import math
import random

AIR = "minecraft:air"
FI = "forinthry_"
DECK = 14
WAYS = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "south": "north", "north": "south"}
LANTERN = "lantern[hanging=true]"
CHEST = "chest[facing=south]"
# The cloths over the gate and on the western wall. Their skulls are in structures.py.
CLOTHS = {side: "red_wall_banner[facing=%s]" % side for side in ("south", "west")}


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def log(axis):
    return "charred_log[axis=%s]" % axis


def towards(dx, dz):
    """The side that a step of (dx, dz) mostly goes to."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


class Build:
    def __init__(self, seed):
        self.blocks, self.r, self.seed = {}, random.Random(seed), seed

    def set(self, x, y, z, block):
        self.blocks[(x, y, z)] = block() if callable(block) else block

    def put(self, x, y, z, block):
        if not self.has(x, y, z):
            self.set(x, y, z, block)

    def dig(self, x, y, z):
        self.blocks[(x, y, z)] = AIR

    def has(self, x, y, z):
        return self.blocks.get((x, y, z), AIR) != AIR

    def fill(self, xs, ys, zs, block):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    self.set(x, y, z, block)

    def pick(self, *weighted):
        return self.r.choices([b for b, _ in weighted], [w for _, w in weighted])[0]

    def noise(self, x, y, z, size):
        """Smooth noise from 0 to 1, so that worn stones lie together."""
        def at(i, j, k):
            return random.Random((i * 73856093) ^ (j * 19349663) ^ (k * 83492791) ^ self.seed).random()
        p = (x / size, y / size, z / size)
        lo = [math.floor(v) for v in p]
        f = [v - w for v, w in zip(p, lo)]
        f = [v * v * (3 - 2 * v) for v in f]
        total = 0
        for i in (0, 1):
            for j in (0, 1):
                for k in (0, 1):
                    share = (f[0] if i else 1 - f[0]) * (f[1] if j else 1 - f[1]) * (f[2] if k else 1 - f[2])
                    total += share * at(lo[0] + i, lo[1] + j, lo[2] + k)
        return total

    # ---- Materials ----

    def brick(self):
        return self.pick((FI + "bricks", 66), ("cracked_forinthry_bricks", 22), ("polished_blackstone_bricks", 12))

    def slate(self):
        return self.pick(("deepslate_bricks", 62), ("cracked_deepslate_bricks", 26), ("deepslate_tiles", 12))

    def paving(self):
        return self.pick((FI + "stone", 36), ("deepslate_tiles", 26), ("cracked_deepslate_tiles", 18), (FI + "bricks", 14), ("forinthry_cinder", 6))

    def scrap(self):
        return self.pick((FI + "bricks", 30), ("cracked_forinthry_bricks", 34), ("cobbled_deepslate", 12),
                         ("smouldering_forinthry_bricks", 10), ("blackstone", 14))

    def scrap_top(self):
        return self.pick((FI + "brick_slab", 4), (stairs(FI + "brick", self.r.choice(tuple(WAYS))), 4), ("cobbled_deepslate_slab", 1))

    # ---- Parts ----

    def rubble(self, cx, cz, rx, rz, high):
        """A heap that is highest in the middle and has loose half blocks on it. It only fills what is empty."""
        for x in range(math.floor(cx - rx), math.ceil(cx + rx) + 1):
            for z in range(math.floor(cz - rz), math.ceil(cz + rz) + 1):
                away = math.hypot((x - cx) / rx, (z - cz) / rz)
                h = high * (1 - away) + self.r.uniform(-0.5, 0.6)
                y = 1
                if h > 0.35:
                    self.put(x, 0, z, self.scrap)
                while h >= 1 and not self.has(x, y, z):
                    self.set(x, y, z, self.scrap)
                    y, h = y + 1, h - 1
                if h > 0.35 and not self.has(x, y, z) and self.has(x, y - 1, z):
                    self.set(x, y, z, self.scrap_top)

    def trodden(self, xs, zs, chance, *kinds):
        """What is left of a path, level with the ground."""
        for x in span(xs):
            for z in span(zs):
                if not self.has(x, 0, z) and self.r.random() < chance:
                    self.set(x, 0, z, self.r.choice(kinds))

    def candles(self, x, y, z, count):
        self.set(x, y, z, "red_candle[candles=%d,lit=true]" % count)

    def loose(self):
        """Blocks that hang on nothing: those with no way through touching blocks to the ground. Stairs may meet at their edges."""
        solid = {p for p, b in self.blocks.items() if b != AIR}
        todo = [p for p in solid if p[1] <= 0]
        seen = set(todo)
        faces = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
        edges = [(dx, dy, dz) for dx, dz in WAYS.values() for dy in (1, -1)]
        while todo:
            x, y, z = todo.pop()
            for d in faces + edges:
                p = (x + d[0], y + d[1], z + d[2])
                if d in edges and "_stairs" not in self.blocks.get(p, ""):
                    continue
                if p in solid and p not in seen:
                    seen.add(p)
                    todo.append(p)
        return sorted(solid - seen)


def lantern(b, x, y, z):
    """A lantern on a chain below the block at y + 2."""
    b.set(x, y + 1, z, "chain[axis=y]")
    b.set(x, y, z, LANTERN)


def build():
    """The tower as {(x, y, z): block}."""
    b = tower()
    tidied(b)
    return b.blocks


# ---- All of its stones ----


def tower():
    """A square tower of the Wilderness's own brick. Something tore its south-east corner open from the top down."""
    b = Build(31)

    def blown(x, y, z):
        away = math.hypot(x - 5, z - 5)
        return y > 6 and away < (y - 5) * 0.72 + 2.6 * (b.noise(x, y, z, 2.3) - 0.5) + 1.2

    def torn(x, y, z):
        return not blown(x, y, z) and any(blown(x + dx, y, z + dz) for dx, dz in WAYS.values()) or not blown(x, y, z) and blown(x, y + 1, z)

    def wall(x, y, z):
        if torn(x, y, z) and b.r.random() < 0.4:
            return "smouldering_forinthry_bricks"
        if y < 4 and b.r.random() < 0.3:
            return b.pick(("blackstone", 1), ("polished_blackstone_bricks", 2))
        return b.brick()

    # The walls, with darker corners and a band at each floor.
    for x in range(-4, 5):
        for z in range(-4, 5):
            edge = max(abs(x), abs(z)) == 4
            corner = abs(x) == abs(z) == 4
            b.set(x, 0, z, FI + "stone")
            b.set(x, 1, z, wall(x, 1, z) if edge else AIR)
            if not edge:
                b.set(x, 0, z, b.paving)
                continue
            for y in range(2, DECK + 1):
                if not blown(x, y, z):
                    b.set(x, y, z, b.slate() if corner else "chiseled_forinthry_stone" if y == 7 and (x + z) % 2 == 0 else FI + "stone" if y == 7
                          else wall(x, y, z))
    foot(b)
    floors(b, blown)
    battlements(b, blown)
    front(b)
    for x in (-4, -2, 0):
        b.fill(x, (DECK + 2, DECK + 3), -5, "iron_bars")
    # Slits, wider inside than outside.
    for x, y, z in ((-4, 4, -1), (-4, 4, 1), (4, 4, 1), (-4, 10, 0), (-2, 10, -4), (2, 10, -4), (2, 4, -4), (-2, 4, 4), (-3, 10, 4)):
        b.set(x, y, z, "iron_bars")
        b.dig(x, y + 1, z)
        dx, dz = (int(math.copysign(1, x)), 0) if abs(x) == 4 else (0, int(math.copysign(1, z)))
        b.set(x + dx, y - 1, z + dz, stairs("deepslate_brick", towards(-dx, -dz), "top"))
        b.set(x + dx, y + 2, z + dz, "deepslate_brick_slab")
    rooms(b)
    # What no longer hangs on anything has come down.
    for p in b.loose():
        b.blocks.pop(p)
    b.rubble(6.6, 6.4, 3.4, 3.4, 3.4)
    b.rubble(8, 0.5, 1.8, 2.5, 1.4)
    b.rubble(-7.5, -5, 1.8, 2, 1.3)
    b.set(6, 3, 5, log("z"))
    b.set(6, 3, 6, log("z"))
    b.trodden((-1, 1), (6, 16), 0.6, FI + "stone", "cracked_deepslate_tiles", FI + "bricks")
    return b


def foot(b):
    """The walls get thicker towards the ground, with a buttress in the middle of three sides."""
    for facing, (dx, dz) in WAYS.items():
        for across in range(-5, 6):
            x, z = dx * 5 + abs(dz) * across, dz * 5 + abs(dx) * across
            b.set(x, 0, z, FI + "stone")
            b.set(x, 1, z, b.slate())
            b.set(x, 2, z, stairs("deepslate_brick", BACK[facing]))
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in (2, 3, 4):
                b.set(sx * 5, y, sz * 5, b.slate())
            b.set(sx * 5, 5, sz * 5, "deepslate_brick_wall")
            b.set(sx * 5, 3, sz * 4, stairs("deepslate_brick", towards(0, sz)))
            b.set(sx * 4, 3, sz * 5, stairs("deepslate_brick", towards(sx, 0)))
    for x, z, out in ((-5, 0, "east"), (0, -5, "south"), (5, -1, "west")):
        for y in range(1, 9):
            b.set(x, y, z, FI + "pillar[axis=y]" if y > 1 else "polished_blackstone")
        b.set(x, 9, z, stairs("deepslate_brick", out))


def floors(b, blown):
    # The lower flight: along the east wall, then the north one. Below it all is stone.
    for i in range(5):
        b.set(3, 1 + i, 2 - i, stairs("deepslate_brick", "north"))
        b.fill(3, (1, i), 2 - i, b.brick)
    b.fill(3, (1, 5), -3, b.brick)
    for i, x in enumerate((2, 1)):
        b.set(x, 6 + i, -3, stairs("deepslate_brick", "west"))
        b.set(x, 5 + i, -3, stairs("deepslate_brick", "east", "top"))
    boards = lambda: b.pick(("charred_planks", 9), ("charred_slab[type=top]", 1))
    hole = {(3, -1), (3, -2), (3, -3), (2, -3), (1, -3)}
    for x in range(-3, 4):
        for z in range(-3, 4):
            if (x, z) not in hole and not blown(x, 7, z):
                b.set(x, 7, z, "charred_planks")
    for z in (-1, 1):
        for x in range(-3, 3):
            b.set(x, 6, z, log("x"))
    # The upper flight: along the west wall, then the north one.
    for i in range(5):
        b.set(-3, 8 + i, 2 - i, stairs("charred", "north"))
        if i:
            b.set(-3, 7 + i, 2 - i, stairs("charred", "south", "top"))
    b.set(-3, 12, -3, "charred_planks")
    b.fill(-3, (8, 11), -3, log("y"))
    for i, x in enumerate((-2, -1)):
        b.set(x, 13 + i, -3, stairs("charred", "east"))
        b.set(x, 12 + i, -3, stairs("charred", "west", "top"))
    hole = {(-3, -1), (-3, -2), (-3, -3), (-2, -3), (-1, -3)}
    for x in range(-4, 5):
        for z in range(-4, 5):
            if (x, z) in hole or blown(x, DECK, z):
                continue
            edge = max(abs(x), abs(z)) == 4
            b.set(x, DECK, z, b.paving() if edge else boards())
    # Beams. Where the corner is gone, their burnt ends stick out.
    for z, far in ((-2, 3), (0, 3), (2, 1)):
        for x in range(-2, far + 1):
            b.set(x, DECK - 1, z, log("x"))
    b.set(2, 7, 3, "charred_slab[type=top]")
    b.put(1, 6, 2, "cobweb")


def battlements(b, blown):
    """Battlements that jut out on brackets, and a burnt roof over the head of the stairs."""
    for facing, (dx, dz) in WAYS.items():
        for across in range(-5, 6):
            x, z = dx * 5 + abs(dz) * across, dz * 5 + abs(dx) * across
            if blown(x, DECK, z):
                continue
            corner = abs(across) == 5
            if not blown(x, DECK - 1, z) and not corner:
                b.set(x, DECK - 1, z, stairs(FI + "brick", BACK[facing], "top") if across % 2 == 0 else "deepslate_brick_wall")
            b.set(x, DECK, z, "chiseled_forinthry_stone" if corner else FI + "stone")
            b.set(x, DECK + 1, z, b.slate() if corner else b.brick())
            if across % 2 == 1:
                b.set(x, DECK + 2, z, b.slate() if corner else b.brick())
                if b.r.random() < 0.7:
                    b.set(x, DECK + 3, z, FI + "brick_slab" if not corner else "deepslate_brick_wall")
            elif b.r.random() < 0.8:
                b.set(x, DECK + 2, z, FI + "brick_slab")
    for x, z in ((-4, -4), (0, -4), (-4, 0), (0, -1)):
        b.fill(x, (DECK + 1, DECK + 3), z, "stripped_charred_log[axis=y]" if (x, z) == (0, -1) else log("y"))
    y = DECK + 4
    for ring, r in enumerate((3, 2, 1)):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                x, z = dx - 2, dz - 3
                if max(abs(dx), abs(dz)) != r or dx + dz > 5 - r * 1.2 + 0.2 * ring:
                    continue
                face = towards(-dx, 0) if abs(dx) == r else towards(0, -dz)
                b.set(x, y + ring, z, stairs("deepslate_tile" if b.noise(x, y, z, 2) < 0.62 else "charred", face))
    b.fill(-2, (y + 1, y + 3), -3, log("y"))
    b.set(-2, y + 4, -3, "charred_fence")
    b.set(-2, y + 5, -3, "iron_bars")
    for x in range(-4, 1):
        if x not in (-4, 0):
            b.set(x, y - 1, -4, log("x"))
        b.put(x, y - 1, -1, log("x"))
    for z in (-3, -2):
        b.put(-4, y - 1, z, log("z"))
        b.put(0, y - 1, z, log("z"))


def front(b):
    """The gate: a deep arch with a red cloth above it."""
    for y in (1, 2, 3):
        for x in (-1, 0, 1):
            b.dig(x, y, 4)
            b.dig(x, y, 5)
    b.dig(0, 4, 4)
    for x in (-1, 0, 1):
        b.set(x, 0, 5, b.paving)
        b.set(x, 0, 4, b.paving)
    for x, face in ((-1, "west"), (1, "east")):
        b.set(x, 4, 4, stairs("deepslate_brick", face, "top"))
        b.set(3 * x, 4, 6, LANTERN)
        b.set(3 * x, 5, 6, "charred_fence")
        b.fill(3 * x, (3, 5), 5, b.slate)
        b.fill(2 * x, (1, 4), 5, FI + "pillar[axis=y]")
        b.set(2 * x, 5, 5, "smouldering_chiseled_forinthry_stone")
        b.set(2 * x, 6, 5, "deepslate_brick_slab")
        b.set(x, 4, 5, stairs("deepslate_brick", face, "top"))
        b.set(x, 5, 5, b.slate)
    b.set(0, 5, 5, "chiseled_forinthry_stone")
    for x in (-1, 0, 1):
        b.set(x, 6, 5, stairs("deepslate_brick", "north"))
    b.set(0, 5, 4, b.brick)
    for x in (-3, -1):
        y = max((y for y in range(8, 13) if b.has(x, y, 4) and b.has(x, y - 1, 4)), default=0)
        if y:
            b.set(x, y, 5, CLOTHS["south"])
    b.set(-5, 10, 2, CLOTHS["west"])


def rooms(b):
    # Ground floor: stores, bones and a cold hearth.
    b.set(-3, 1, 3, "barrel[facing=up]")
    b.set(-3, 2, 3, "barrel[facing=south]")
    b.set(-3, 1, 2, "barrel[facing=east]")
    b.candles(-3, 2, 2, 3)
    b.set(-3, 1, -3, "bone_block[axis=x]")
    b.set(-2, 1, -3, "bone_block[axis=z]")
    b.set(-3, 2, -3, "skeleton_skull[rotation=6]")
    b.set(-3, 1, -2, "skeleton_skull[rotation=3]")
    b.set(1, 1, -2, "cauldron")
    lantern(b, 0, 4, -1)
    for p in ((-3, 6, -3), (-3, 5, 3), (2, 6, 3)):
        b.set(*p, "cobweb")
    # The watch room: brewing, and a view through the hole.
    b.set(-1, 8, -3, "charred_planks")
    b.set(-1, 9, -3, "brewing_stand")
    b.set(0, 8, -3, "water_cauldron[level=2]")
    b.set(-2, 8, 3, "barrel[facing=north]")
    b.candles(-2, 9, 3, 4)
    b.set(3, 8, 0, "bone_block[axis=z]")
    b.set(3, 9, 0, "wither_skeleton_skull[rotation=5]")
    b.set(0, 8, 0, "campfire[facing=south,lit=true]")
    lantern(b, -1, 11, 0)
    b.set(-1, 13, 0, log("x"))
    b.set(2, 8, -1, "skeleton_skull[rotation=2]")
    # The top: a chest by the parapet, and the watch's fire basket.
    b.set(2, DECK + 1, -4, CHEST)
    b.set(1, DECK + 1, -4, "bone_block[axis=x]")
    b.candles(1, DECK + 2, -4, 3)
    b.set(3, DECK + 1, -4, "barrel[facing=up]")
    b.set(3, DECK + 2, -4, "wither_skeleton_skull[rotation=7]")
    b.set(-4, DECK + 1, 3, "polished_blackstone_bricks")
    b.set(-4, DECK + 2, 3, "campfire[facing=south,lit=true]")
    for x, z in ((-3, 3), (-4, 2)):
        b.set(x, DECK + 1, z, stairs("polished_blackstone_brick", "west" if x == -3 else "south"))


# ---- Which stone goes where ----

def tidied(b):
    """Slate marks the edges, brown brick fills the walls, and embers show only where the corner broke."""
    old = dict(b.blocks)
    was = lambda x, y, z: old.get((x, y, z), AIR)
    walls(b, old, was)
    corners(b, was)
    crown(b, old, was)
    wound(b)


def walls(b, old, was):
    """Plain brown brick. The dark, purplish blackstone goes, and so do embers far from the break."""
    for (x, y, z), kind in old.items():
        if kind in ("polished_blackstone_bricks", "blackstone", "polished_blackstone") and y > 0:
            b.set(x, y, z, FI + "bricks" if b.noise(x, y, z, 2) < 0.6 else "cracked_forinthry_bricks")
        elif kind.startswith("polished_blackstone_brick_stairs"):
            b.set(x, y, z, FI + "brick" + kind[kind.index("_stairs"):])
        elif kind == "smouldering_forinthry_bricks" and max(abs(x), abs(z)) <= 5 and not open_air(was, x, y, z):
            b.set(x, y, z, FI + "bricks")


def open_air(was, x, y, z):
    """Whether a wall stone lies at the break: next to a gap in its own wall."""
    beside = ((0, 1, 0), (0, 0, 1), (0, 0, -1)) if abs(x) == 4 else ((0, 1, 0), (1, 0, 0), (-1, 0, 0))
    return any(was(x + dx, y + dy, z + dz) == AIR for dx, dy, dz in beside)


def corners(b, was):
    """Slate binds the corners, one long stone and one short in turn, up to the brackets."""
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(5, DECK - 1):
                if was(4 * sx, y, 4 * sz) == AIR or y == 7:
                    continue
                b.set(4 * sx, y, 4 * sz, b.slate())
                for x, z in ((3 * sx, 4 * sz), (4 * sx, 3 * sz)):
                    if y % 2 and "bricks" in was(x, y, z) and not open_air(was, x, y, z):
                        b.set(x, y, z, b.slate())


def crown(b, old, was):
    """An even parapet with slate on its merlons, and one whole roof that is burnt only on the side of the break."""
    for (x, y, z), kind in old.items():
        edge = max(abs(x), abs(z))
        if kind == "iron_bars" and z == -5 and y >= DECK:
            b.dig(x, y, z)
        elif edge == 5 and y == DECK - 1 and "_stairs" in kind:
            # A line of slate brackets sets the crown off from the walls.
            b.set(x, y, z, "deepslate_brick" + kind[kind.index("_stairs"):])
        elif edge == 5 and y == DECK + 2 and kind != AIR and "slab" not in kind and abs(x) != abs(z):
            b.set(x, DECK + 3, z, "deepslate_brick_slab")
        elif edge == 5 and y == DECK + 1 and was(x, y + 1, z) in (AIR, "iron_bars"):
            b.set(x, DECK + 2, z, FI + "brick_slab")
        elif y >= DECK + 4 and "_stairs" in kind:
            burnt = x + z > -3 and b.noise(x, y, z, 2) > 0.35
            b.set(x, y, z, ("charred" if burnt else "deepslate_tile") + kind[kind.index("_stairs"):])


def wound(b):
    """The ends of the floor beams stick out of the break, burnt through."""
    for x, y, z in ((3, 6, 1), (4, DECK - 1, 0), (2, DECK - 1, 2)):
        if b.has(x - 1, y, z) and not b.has(x, y, z):
            b.set(x, y, z, log("x"))
