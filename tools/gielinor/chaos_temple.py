"""The Chaos temple ruins of the Wilderness, block by block: a roofless chapel of Forinthry bricks with a Dark Prayer Altar.

x is east, y up and z south, with the middle of the nave at 0, 0. y 0 is the ground's top block, and the floors lie one step above
it. South is the entrance. The numbers behind the wear are drawn in a fixed order: one draw more or less changes every stone
after it. The owner picked this look from prototypes/chaos-temple, so compare its pictures after any change.
"""
import math
import random

F = 1
AIR = "minecraft:air"
FI = "forinthry_"


class Build:
    def __init__(self, seed):
        self.blocks, self.r = {}, random.Random(seed)

    def set(self, x, y, z, block):
        self.blocks[(x, y, z)] = block

    def dig(self, x, y, z):
        self.blocks[(x, y, z)] = AIR

    def drop(self, x, y, z):
        self.blocks.pop((x, y, z), None)

    def has(self, x, y, z):
        return self.blocks.get((x, y, z), AIR) != AIR

    def fill(self, xs, ys, zs, block):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    self.set(x, y, z, block() if callable(block) else block)

    def pick(self, *weighted):
        return self.r.choices([b for b, _ in weighted], [w for _, w in weighted])[0]

    # ---- Materials ----

    def wall(self):
        return self.pick((FI + "bricks", 62), ("cracked_forinthry_bricks", 22), ("polished_blackstone_bricks", 8),
                         ("cracked_polished_blackstone_bricks", 8))

    def slate(self):
        return self.pick(("deepslate_bricks", 60), ("cracked_deepslate_bricks", 30), ("deepslate_tiles", 10))

    def paving(self):
        return self.pick((FI + "stone", 34), ("deepslate_tiles", 26), ("cracked_deepslate_tiles", 16), (FI + "bricks", 14),
                         ("forinthry_cinder", 10))

    def scrap(self):
        return self.pick((FI + "bricks", 30), ("cracked_forinthry_bricks", 30), ("cobbled_deepslate", 12), ("forinthry_cinder", 16),
                         ("smouldering_forinthry_bricks", 6), ("blackstone", 12))

    def scrap_top(self):
        side = self.r.choice(("north", "south", "east", "west"))
        return self.pick((FI + "brick_slab", 40), (stairs(FI + "brick", side), 35), (FI + "stone_slab", 15), ("cobbled_deepslate_slab", 10))

    # ---- Parts ----

    def rubble(self, cx, cz, rx, rz, high, base):
        """A heap that is highest in the middle and has loose half blocks on it. It only fills what is empty."""
        for x in range(math.floor(cx - rx), math.ceil(cx + rx) + 1):
            for z in range(math.floor(cz - rz), math.ceil(cz + rz) + 1):
                away = math.hypot((x - cx) / rx, (z - cz) / rz)
                h = high * (1 - away) + self.r.uniform(-0.5, 0.6)
                y = base(x, z) if callable(base) else base
                while h >= 1 and not self.has(x, y, z):
                    self.set(x, y, z, self.scrap())
                    y, h = y + 1, h - 1
                if h > 0.35 and not self.has(x, y, z):
                    self.set(x, y, z, self.scrap_top())

    def plinth(self, inside, skip=lambda x, z: False):
        """The raised floor of cells, its foundation and a worn step around it."""
        cells = {(x, z) for x in range(-20, 21) for z in range(-20, 21) if inside(x, z)}
        # In the order of the set, which decides who gets which stone. It is the same in every Python since 3.8.
        for x, z in cells:
            self.set(x, 0, z, self.wall())
            self.set(x, F, z, self.paving())
        for x, z in sorted(cells):
            for dx, dz, face in ((1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")):
                at = (x + dx, z + dz)
                if at in cells or self.has(at[0], F, at[1]) or skip(*at):
                    continue
                self.set(at[0], 0, at[1], self.pick((FI + "stone", 5), ("forinthry_cinder", 5)))
                if self.r.random() < 0.8:
                    self.set(at[0], F, at[1], self.pick((stairs(FI + "stone", face), 7), (FI + "stone_slab", 2), (stairs(FI + "brick", face), 3)))
        return cells

    def trodden(self, xs, zs, chance):
        """What is left of a path, level with the ground."""
        for x in span(xs):
            for z in span(zs):
                if not self.has(x, 0, z) and self.r.random() < chance:
                    self.set(x, 0, z, self.pick((FI + "stone", 4), ("cracked_deepslate_tiles", 3), ("polished_blackstone", 2), ("soul_soil", 2)))

    def candles(self, x, y, z, count, color="red"):
        self.set(x, y, z, "%s_candle[candles=%d,lit=true]" % (color, count))

    def loose(self):
        """Blocks that hang on nothing: those with no way through touching blocks to the ground."""
        solid = {p for p, b in self.blocks.items() if b != AIR}
        todo = [p for p in solid if p[1] <= 0]
        seen = set(todo)
        while todo:
            x, y, z = todo.pop()
            faces = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
            edges = [(dx, dy, dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) for dy in (1, -1)]
            for d in faces + edges:
                p = (x + d[0], y + d[1], z + d[2])
                # Only the steps of a roof may meet at their edges.
                if d in edges and "nether_brick_stairs" not in self.blocks.get(p, ""):
                    continue
                if p in solid and p not in seen:
                    seen.add(p)
                    todo.append(p)
        return solid - seen


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def log(axis):
    return "charred_log[axis=%s]" % axis


# A red cloth with a black skull. The black at its foot reads as burnt and torn.
CLOTH = "red_wall_banner[facing=south]"


def build():
    """The chapel with its raised altar, in the warm light of candles and two hearths."""
    b = nave()
    b.drop(0, F + 1, 1)
    b.drop(1, F + 1, 1)
    dressing(b, lambda: b.pick(("red_candle", 3), ("black_candle", 1)))
    chancel(b)
    dark, red = "nether_bricks", "red_nether_bricks"
    for x in range(-3, 4):
        for z in range(-8, -3):
            b.set(x, F + 1, z, red if abs(x) <= 1 else dark)
        b.set(x, F + 1, -3, stairs("red_nether_brick" if abs(x) <= 1 else "nether_brick", "north"))
    for x in range(-2, 3):
        for z in (-8, -7, -6):
            b.set(x, F + 2, z, red if x == 0 else dark)
        b.set(x, F + 2, -5, stairs("red_nether_brick" if abs(x) <= 1 else "nether_brick", "north"))
    b.set(3, F + 1, -3, "nether_brick_slab")
    reredos(b, F + 3)
    # The altar's stone is let into the dais, so that it stands level with the candles beside it.
    b.set(0, F + 2, -6, "smouldering_chiseled_forinthry_stone")
    b.set(0, F + 3, -6, "dark_prayer_altar[facing=south]")
    # Candles climb from the steps to the shoulders of the screen.
    for x in (-2, 2):
        b.set(x, F + 3, -7, "polished_blackstone_bricks")
        b.candles(x, F + 4, -7, 4)
        b.candles(x, F + 3, -6, 4 if x < 0 else 3)
    b.set(-1, F + 3, -7, "polished_blackstone_brick_slab")
    b.set(1, F + 3, -7, "wither_skeleton_skull[rotation=9]")
    for x, y, z, n, color in ((-3, F + 2, -7, 3, "black"), (3, F + 2, -7, 4, "red"), (2, F + 2, -4, 1, "black"),
                              (-2, F + 2, -4, 3, "red")):
        b.candles(x, y, z, n, color)
    # Two hearths let into the steps, so that no pale logs show, whose smoke goes out through the roof.
    for side in (-1, 1):
        b.set(side * 3, F + 2, -5, "campfire[facing=south,lit=true]")
        b.set(side * 3, F + 2, -4, "polished_blackstone_brick_slab")
        b.set(side * 3, F + 2, -6, "polished_blackstone_bricks")
        b.set(side * 4, F + 1, -5, "polished_blackstone_bricks")
        b.set(side * 4, F + 2, -5, "polished_blackstone_brick_slab")
    # Cracks that still glow run from the altar down the aisle.
    for x, z in ((0, -2), (0, -1), (-1, 0), (0, 2), (1, 3), (0, 6)):
        b.set(x, F, z, "smouldering_forinthry_bricks")
    b.set(5, F + 1, -7, "chest[facing=west]")
    b.set(6, F + 1, -8, "polished_blackstone_bricks")
    b.candles(6, F + 2, -8, 2)
    b.set(5, F + 1, -8, FI + "brick_wall")
    b.set(6, F + 1, -6, FI + "brick_slab")
    b.set(-5, F + 1, -7, "skeleton_skull[rotation=10]")
    b.set(-6, F + 1, -7, FI + "brick_slab")
    lantern(b, -2, -5, 1, None)
    lantern(b, 5, -5, 3, None)
    for p in b.loose():
        b.blocks.pop(p)
    return b.blocks


def nave():
    b = Build(11)
    b.plinth(lambda x, z: abs(x) <= 7 and -9 <= z <= 9)
    top = F + 6
    # A red aisle with its stones coming loose.
    for z in range(-3, 10):
        for x in (-1, 0, 1):
            if b.r.random() < 0.86:
                b.set(x, F, z, "red_nether_bricks")
        for x in (-2, 2):
            b.set(x, F, z, b.pick(("polished_blackstone", 7), ("cracked_deepslate_tiles", 3)))
    nave_gable(b, top)
    # Flank walls: how high each column still stands above the floor, from north to south.
    west = [6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 5, 6, 5, 4, 4, 3, 4, 6]
    east = [6, 6, 6, 6, 6, 5, 4, 2, 1, 0, 0, 0, 1, 2, 4, 5, 5, 4, 5]
    for x, side, out in ((-7, west, -1), (7, east, 1)):
        for i, high in enumerate(side):
            z = i - 9
            for y in range(F + 1, F + 1 + high):
                b.set(x, y, z, b.wall())
            if high == 6:
                b.set(x, top, z, "chiseled_forinthry_stone" if z % 4 == 3 else FI + "stone")
        for z in (-7, -3, 1, 5):
            if side[z + 9] < 4:
                continue
            for y in range(F + 2, F + 5):
                b.drop(x, y, z)
            b.set(x, F + 1, z, FI + "stone")
            if side[z + 9] >= 5:
                b.set(x, F + 5, z, "chiseled_forinthry_stone")
            if x < 0 and z != 1:
                b.set(x, F + 2, z, "iron_bars")
                if z == -7:
                    b.set(x, F + 3, z, "iron_bars")
        for z in (-9, -5, -1, 3, 7):
            high = min(5, side[z + 9])
            buttress(b, x, out, z, high)
    # Pillars. Those of the west still carry the roof.
    for x, z, high in ((-4, -1, 6), (-4, 3, 6), (-4, 7, 3), (4, -1, 6), (4, 3, 2), (4, 7, 4)):
        pillar(b, x, z, high)
    nave_roof(b, top)
    nave_portal(b)
    nave_altar(b)
    # The breach, its stones thrown out over the step.
    b.rubble(9, 1, 3.6, 4.5, 2.6, lambda x, z: 1 if x > 7 else F + 1)
    b.rubble(5.6, 1.5, 2.2, 3.4, 1.6, F + 1)
    b.rubble(-9.5, 6.5, 2, 2.5, 1.5, 1)
    b.rubble(4, 9.5, 2.5, 1.6, 1.4, lambda x, z: F + 1 if z <= 9 else 1)
    b.trodden((-2, 2), (10, 19), 0.55)
    for x, high in ((-4, 3), (4, 2)):
        b.set(x, 0, 14, FI + "stone")
        b.set(x, 1, 14, "chiseled_forinthry_stone")
        for y in range(2, high + 1):
            b.set(x, y, 14, FI + "brick_wall")
    b.set(-4, 4, 14, "wither_skeleton_skull[rotation=9]")
    b.set(5, 1, 15, FI + "brick_slab")
    b.set(6, 0, 14, FI + "stone")
    b.set(5, 0, 15, FI + "stone")
    b.set(6, 1, 14, FI + "pillar[axis=x]")
    return b


def buttress(b, wall, out, z, high):
    x = wall + out
    b.set(x, 0, z, FI + "stone")
    face = "west" if out > 0 else "east"
    for y in range(1, max(1, high) + F):
        b.set(x, y, z, b.slate())
    b.set(x, max(1, high) + F, z, stairs("deepslate_brick", face) if high >= 3 else "deepslate_brick_slab")
    b.set(x + out, 0, z, FI + "stone")
    low = min(3, high)
    for y in range(1, low + 1):
        b.set(x + out, y, z, b.slate())
    b.set(x + out, low + 1, z, stairs("deepslate_brick", face))


def pillar(b, x, z, high):
    b.set(x, F, z, "polished_blackstone")
    b.set(x, F + 1, z, "chiseled_forinthry_stone")
    for y in range(F + 2, F + 1 + high):
        b.set(x, y, z, FI + "pillar[axis=y]")
    if high >= 6:
        for dx, dz, face in ((1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")):
            b.set(x + dx, F + high, z + dz, stairs(FI + "stone", face, "top"))
    else:
        b.set(x, F + 1 + high, z, FI + "stone_wall")


def nave_gable(b, top):
    """The north wall with its open window. The storm took the gable's east shoulder."""
    high = {x: top + 7 - abs(x) for x in range(-7, 8)}
    high.update({2: top + 5, 3: top + 2, 4: top + 2, 5: top, 6: top + 1, 7: top})
    for x in range(-7, 8):
        for y in range(F + 1, high[x] + 1):
            b.set(x, y, -9, b.wall())
        if x <= 1:
            coping = stairs("deepslate_brick", "east" if x < 0 else "west") if x else "chiseled_forinthry_stone"
            b.set(x, high[x], -9, coping)
        # A second skin outside keeps it from looking like cardboard.
        for y in range(1, min(high[x], F + 5)):
            b.set(x, y, -10, b.slate() if abs(x) in (3, 7) else b.wall())
        b.set(x, 0, -10, FI + "stone")
        b.set(x, min(high[x], F + 5), -10, stairs("deepslate_brick", "south"))
    b.set(0, top + 8, -9, FI + "stone_wall")
    b.set(4, high[4] + 1, -9, FI + "brick_slab")
    # A tall pointed window above the reredos, open to the sky.
    for x, low, up in ((-1, F + 8, F + 10), (0, F + 8, F + 11), (1, F + 8, F + 10)):
        for y in range(low, up + 1):
            b.drop(x, y, -9)
    b.set(-1, F + 10, -9, stairs(FI + "brick", "west", "top"))
    b.set(1, F + 10, -9, stairs(FI + "brick", "east", "top"))
    b.set(-1, F + 8, -9, "iron_bars")
    b.set(-1, F + 9, -9, "iron_bars")
    b.set(0, F + 8, -9, "iron_bars")
    for x in (-4, 4):
        for y in range(F + 3, F + 6):
            b.set(x, y, -9, "iron_bars" if (x, y) in ((-4, F + 3), (-4, F + 4), (4, F + 3)) else AIR)
            b.drop(x, y, -10)
        b.set(x, F + 2, -10, stairs("deepslate_brick", "south"))


def nave_roof(b, top):
    def rafter(z, side, first, last):
        """A sloping beam of two halves, from the wall (step 0) towards the ridge (step 6)."""
        face, back = ("east", "west") if side < 0 else ("west", "east")
        for step in range(first, last + 1):
            x, y = side * (7 - step), top + 1 + step
            b.set(x, y, z, stairs("charred", face))
            if step:
                b.set(x, y - 1, z, stairs("charred", back, "top"))

    for z in (-8, -5, -1):
        rafter(z, -1, 0, 6)
    rafter(3, -1, 0, 4)
    rafter(-8, 1, 0, 2)
    rafter(-5, 1, 0, 6)
    rafter(-1, 1, 5, 6)
    for z in range(-8, 1):
        b.set(0, top + 7, z, log("z"))
    b.set(0, top + 7, -5, log("y"))
    # Tie beams.
    for z, xs in ((-5, (-6, 6)), (-1, (-6, 4)), (3, (-6, -4))):
        b.fill(xs, top + 1, z, log("x"))
    b.fill(0, (top + 2, top + 6), -5, log("y"))
    b.fill(0, (top + 2, top + 6), -1, log("y"))
    b.fill(-4, top + 1, (-1, 3), log("z"))
    # Boards that are left on the west slope.
    for z in range(-7, 3):
        if z in (-5, -1):
            continue
        for step in range(0, 6 if z < -5 else 4 if z < -1 else 2):
            if b.r.random() < (0.92 if z < -5 else 0.75):
                b.set(-(7 - step), top + 1 + step, z, stairs("charred", "east"))
    # The beam that came down: from the breach to the foot of the pillars, and one across the aisle.
    for i in range(6):
        b.set(6 - i, F + 5 - i + (1 if i == 0 else 0) * 0, 4, log("y" if i % 2 else "x"))
        if i < 5:
            b.set(6 - i, F + 4 - i, 4, stairs("charred", "east", "top"))
    b.fill((1, 3), F + 1, 1, log("x"))
    b.set(0, F + 1, 1, "charred_slab")
    b.fill(-2, F + 1, (4, 5), log("z"))
    for x, z, n in ((-4, -5, 2), (3, -5, 3)):
        for y in range(top + 1 - n, top + 1):
            b.set(x, y, z, "chain[axis=y]")
    for p in ((-6, top, -8), (-6, top - 1, -8), (6, top, -8), (-6, top, -4)):
        b.set(*p, "cobweb")


def nave_portal(b):
    high = {-7: 9, -6: 10, -5: 8, -4: 7, -3: 8, -2: 8, -1: 7, 0: 7, 1: 0, 2: 5, 3: 4, 4: 2, 5: 3, 6: 5, 7: 4}
    for x, h in high.items():
        for y in range(F + 1, F + 1 + h):
            b.set(x, y, 9, b.wall())
    for y in range(F + 1, F + 6):
        for x in (-1, 0):
            b.dig(x, y, 9)
    # Half of a pointed arch.
    for y in range(F + 1, F + 5):
        b.set(-2, y, 9, FI + "pillar[axis=y]")
        b.set(-2, y, 10, b.slate())
        b.set(2, y, 9, FI + "pillar[axis=y]")
        if y < F + 3:
            b.set(2, y, 10, b.slate())
    b.set(-2, 1, 10, b.slate())
    b.set(2, 1, 10, b.slate())
    b.set(-2, F + 5, 10, stairs("deepslate_brick", "north"))
    b.set(2, F + 3, 10, "deepslate_brick_slab")
    b.set(-1, F + 5, 9, stairs("deepslate_brick", "west", "top"))
    b.set(0, F + 6, 9, stairs("deepslate_brick", "west", "top"))
    b.set(-1, F + 6, 9, "smouldering_chiseled_forinthry_stone")
    b.set(2, F + 6, 9, FI + "brick_wall")
    for x in (-7, -6):
        for y in range(1, F + 6):
            b.set(x, y, 10, b.slate())
        b.set(x, 0, 10, FI + "stone")
        b.set(x, F + 6, 10, stairs("deepslate_brick", "north"))
    b.set(-6, F + 11, 9, FI + "stone_wall")
    b.set(-7, F + 10, 9, FI + "brick_slab")
    b.set(-4, F + 8, 9, stairs(FI + "brick", "west"))
    b.set(6, F + 6, 9, FI + "brick_wall")
    b.fill((-1, 1), F, 10, stairs("red_nether_brick", "north"))
    for y in (F + 3, F + 4, F + 5):
        b.set(-4, y, 9, "iron_bars" if y < F + 5 else AIR)


def nave_altar(b):
    red = lambda: "red_nether_bricks"
    b.fill((-3, 3), F + 1, (-8, -4), red)
    b.fill((-3, 3), F + 1, -3, stairs("red_nether_brick", "north"))
    b.fill((-2, 2), F + 2, (-8, -6), red)
    b.fill((-2, 2), F + 2, -5, stairs("red_nether_brick", "north"))
    b.set(3, F + 1, -3, "red_nether_brick_slab")
    # The reredos: a dark screen that never went out.
    ember, stone = "smouldering_chiseled_forinthry_stone", "chiseled_forinthry_stone"
    rows = ["..E..", ".SES.", "PSRSP", "PEREP", "PRERP", "PEREP", "PSRSP"]
    keys = {"E": ember, "S": stone, "P": FI + "pillar[axis=y]", "R": "smouldering_forinthry_bricks"}
    for i, row in enumerate(rows):
        for j, key in enumerate(row):
            if key != ".":
                b.set(j - 2, F + 2 + len(rows) - i, -8, keys[key])
    b.set(-2, F + 8, -8, FI + "stone_wall")
    b.set(2, F + 8, -8, FI + "stone_wall")
    b.set(0, F + 3, -6, "dark_prayer_altar[facing=south]")
    b.candles(-2, F + 3, -6, 4)
    b.candles(2, F + 3, -7, 3)
    b.candles(-2, F + 3, -7, 2, "black")
    b.set(2, F + 3, -6, "wither_skeleton_skull[rotation=9]")
    # Two braziers. Only one still burns.
    for x, bowl in ((-3, "magma_block"), (3, "blackstone")):
        b.set(x, F + 2, -5, "polished_blackstone_wall")
        b.set(x, F + 3, -5, bowl)
    b.set(5, F + 1, -7, "chest[facing=west]")
    b.set(6, F + 1, -6, FI + "brick_slab")
    b.set(6, F + 1, -8, b.scrap())
    b.set(5, F + 1, -8, FI + "brick_wall")
    b.candles(6, F + 2, -8, 2)
    b.set(-5, F + 1, -7, "skeleton_skull[rotation=10]")


def chancel(b):
    """Takes out all that A has between its walls, north of the aisle."""
    for x in range(-6, 7):
        for z in range(-8, -2):
            for y in range(F + 1, F + 7):
                b.drop(x, y, z)
    # The top of A's screen goes on above, so the outline stays.
    for p in ((-6, F + 6, -8), (6, F + 6, -8)):
        b.set(*p, "cobweb")


def reredos(b, foot):
    """A's screen, from its foot to where it always ended, and a red cloth on each side."""
    ember, stone = "smouldering_chiseled_forinthry_stone", "chiseled_forinthry_stone"
    rows = ["..E..", ".SES.", "PSRSP", "PEREP", "PRERP", "PEREP", "PSRSP", "PSESP", "PERSP"]
    keys = {"E": ember, "S": stone, "P": FI + "pillar[axis=y]", "R": "smouldering_forinthry_bricks"}
    for i, row in enumerate(rows):
        y = F + 9 - i
        for j, key in enumerate(row):
            if key != "." and y >= foot:
                b.set(j - 2, y, -8, keys[key])
    for x in (-3, 3):
        b.set(x, F + 6, -8, CLOTH)


def lantern(b, x, z, links, kind):
    """A chain from the tie beam, with or without its light."""
    for y in range(F + 7 - links, F + 7):
        b.set(x, y, z, "chain[axis=y]")
    if kind:
        b.set(x, F + 6 - links, z, kind + "[hanging=true]")


def dressing(b, candle):
    """What is in the nave: a loft and a gallery for shadow, pews, cloths, a screen and candles."""
    top = F + 6
    for x in range(-6, 7):
        for z in range(-8, -1):
            # The loft is open over the altar, with a torn edge.
            edge = (2.4 if x < 0 else 3.6) + b.r.uniform(-0.6, 0.9)
            if abs(x) >= edge and (x < 0 or z <= -4) and not b.has(x, top + 1, z):
                b.set(x, top + 1, z, b.pick(("charred_planks", 8), ("charred_slab[type=top]", 2)))
    # The gallery above the door.
    pillar(b, -4, 7, 5)
    b.drop(-4, F + 6, 7)
    for x in range(-6, 1):
        for z in range(5, 9):
            if z > 5 or x < -2 and b.r.random() < 0.6:
                b.set(x, top, z, "charred_planks" if z > 6 or b.r.random() < 0.7 else "charred_slab[type=top]")
    b.fill((-6, 0), top - 1, 8, log("x"))
    for x in (-6, -5, -3):
        b.set(x, top + 1, 6, "charred_fence")
    # Pews that look to the altar, the best of them in the west.
    for z, xs in ((1, (-6, -5, -3)), (5, (-6, -5, -4, -3)), (6, (3, 4)), (-1, ())):
        for x in xs:
            if not b.has(x, F + 1, z):
                b.set(x, F + 1, z, stairs("charred", "south"))
    # A screen shuts off the aisles.
    for x, high in ((-6, 4), (-5, 3), (5, 2), (6, 4)):
        for y in range(F + 1, F + 1 + high):
            if not b.has(x, y, -1):
                b.set(x, y, -1, "iron_bars")
    for x in (-4, 4):
        b.set(x, F + 5, 0, CLOTH)
    b.set(-4, F + 5, 4, CLOTH)
    # Few and small lights, so that the dark grows towards the altar.
    for x, z, n in ((-2, 7, 2), (2, 7, 1), (-2, 2, 1), (2, 2, 2), (-2, -1, 2), (3, -1, 1), (-5, 3, 1)):
        if not b.has(x, F + 1, z):
            b.set(x, F + 1, z, "%s[candles=%d,lit=true]" % (candle(), n))
    b.set(-3, F + 1, 7, "skeleton_skull[rotation=1]")
    for z, x, n in ((-1, -2, 3), (-1, 2, 1)):
        for y in range(top + 1 - n, top + 1):
            b.set(x, y, z, "chain[axis=y]")
