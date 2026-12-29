#!/usr/bin/env python3
"""Writes the three candidate chaos temple ruins as lists of blocks and camera places. See README.md.

x is east, y up and z south. y 0 is the ground's top block, and the floors lie one step above it. South is the entrance.
"""
import math
import random
import re
import sys
import zipfile
from pathlib import Path

SITE = (-1038, -944)
ROOT = Path(__file__).resolve().parents[2]
JAR = Path.home() / ".gradle/caches/fabric-loom/26.1.2/minecraft-client.jar"
F = 1
EYE = 1.62
AIR = "minecraft:air"
FI = "forinthry_"


class Build:
    def __init__(self, seed):
        self.blocks, self.shots, self.r = {}, [], random.Random(seed)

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

    # ---- Cameras ----

    def shot(self, name, eye, target, fov=70):
        dx, dy, dz = (target[i] - eye[i] for i in range(3))
        yaw = math.degrees(math.atan2(-dx, dz))
        pitch = -math.degrees(math.atan2(dy, math.hypot(dx, dz)))
        self.shots.append((name, eye[0], eye[1] - EYE, eye[2], yaw, pitch, fov))

    # ---- Output ----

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

    def write(self, path, known):
        for p in self.loose():
            print("%s: drops loose %s at %s" % (path.stem, self.blocks.pop(p), p))
        lines = ["site %d %d" % SITE]
        for (x, y, z), block in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0])):
            bare = name = re.split(r"[\[{]", block)[0]
            name = name if ":" in name else ("wildycraft:" if name in OURS else "minecraft:") + name
            if name not in known:
                sys.exit("no block " + name)
            lines.append("b %d %d %d %s%s" % (x, y, z, name, block[len(bare):]))
        lines += ["shot %s %.2f %.2f %.2f %.1f %.1f %d" % s for s in self.shots]
        path.write_text("\n".join(lines) + "\n")
        size = [max(p[i] for p in self.blocks) - min(p[i] for p in self.blocks) + 1 for i in range(3)]
        print("%s: %d blocks, %dx%dx%d with its rubble" % (path.stem, len(self.blocks), size[0], size[2], size[1]))


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def log(axis):
    return "charred_log[axis=%s]" % axis


# ---- A: Ashen Nave ----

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
    b.shot("a_ashen_nave_1_exterior", (19, 10, 25), (0.5, 6, -1), 50)
    b.shot("a_ashen_nave_2_entrance", (0.5, 4.2, 13.7), (0.5, 5.4, -8), 64)
    b.shot("a_ashen_nave_3_altar", (3.0, 5.6, 0.8), (0.4, 4.6, -7.5), 70)
    b.shot("a_ashen_nave_4_gable", (17, 9, -27), (0.5, 6.5, -3), 50)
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
            b.set(x, y, z, "iron_chain[axis=y]")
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


# ---- A1 and A2: the Ashen Nave with more inside. The shell is A's own. ----

# A red cloth with a black skull. The black at its foot reads as burnt and torn.
CLOTH = "red_wall_banner[facing=south]{patterns:[%s]}" % ",".join(
    '{pattern:"minecraft:%s",color:"black"}' % each for each in ("gradient_up", "gradient_up", "skull", "triangles_bottom"))


def vigil():
    """A1: the raised altar, in the warm light of candles and braziers."""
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
    b.set(0, F + 3, -6, "smouldering_chiseled_forinthry_stone")
    b.set(0, F + 4, -6, "dark_prayer_altar[facing=south]")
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
    takes(b, "a1", (-0.6, 5.5, -1.7), (1.2, 4.5, -7.2))
    return b


def rite():
    """A2: the altar in a sunken pit before the back wall, in the cold light of soul fire."""
    b = nave()
    b.fill((0, 3), F + 1, 1, AIR)
    dressing(b, lambda: "red_candle")
    chancel(b)
    pit = {(x, z) for x in range(-4, 5) for z in range(-7, 0) if abs(x) <= (4 if -6 <= z <= -2 else 3)}
    for x in range(-6, 7):
        for z in range(-8, 1):
            if (x, z) in pit:
                b.drop(x, F + 1, z)
                for y in (-1, 0, F):
                    b.dig(x, y, z)
                b.set(x, -2, z, b.pick(("deepslate_tiles", 45), ("cracked_deepslate_tiles", 25), ("polished_blackstone", 18), ("soul_soil", 12)))
                b.set(x, -3, z, "blackstone")
            elif any((x + dx, z + dz) in pit for dx in (-1, 0, 1) for dz in (-1, 0, 1)):
                b.set(x, F, z, b.pick(("polished_blackstone", 6), ("polished_blackstone_bricks", 3), ("chiseled_polished_blackstone", 1)))
                b.set(x, 0, z, b.pick(("chiseled_forinthry_stone", 3), (FI + "bricks", 5), ("nether_bricks", 2)))
                b.set(x, -1, z, b.pick((FI + "bricks", 5), ("cracked_forinthry_bricks", 3), ("nether_bricks", 2)))
                b.set(x, -2, z, "blackstone")
    # Steps down from the aisle.
    for x in (-1, 0, 1):
        b.set(x, F, 0, stairs("red_nether_brick", "south"))
        b.set(x, 0, 0, b.wall())
        b.set(x, 0, -1, stairs("red_nether_brick", "south"))
        b.set(x, -1, -1, b.wall())
        b.set(x, -1, -2, stairs("red_nether_brick", "south"))
        b.set(x, F, 1, "red_nether_bricks")
    for x in (-3, 3):
        b.set(x, F, 0, "polished_blackstone")
        b.set(x, F + 1, 0, "polished_blackstone_wall")
    b.candles(-3, F + 2, 0, 3)
    b.set(3, F + 2, 0, "wither_skeleton_skull[rotation=9]")
    # The screen now goes down to the floor of the pit.
    reredos(b, F + 1)
    for x in range(-3, 4):
        for y in (-1, 0, F):
            b.set(x, y, -8, {0: "smouldering_chiseled_forinthry_stone" if y == 0 else "smouldering_forinthry_bricks", 2: FI + "pillar[axis=y]"}.get(abs(x), "nether_bricks"))
    # Red lines run from the altar to the corners, where the stone weeps.
    for x, z in ((2, -5), (3, -5), (4, -5), (-2, -5), (-3, -5), (2, -3), (-2, -3), (0, -3), (2, -7), (-2, -7), (0, -7)):
        b.set(x, -2, z, "red_nether_bricks")
    for x in (-3, 3):
        b.set(x, -2, -2, "crying_obsidian")
    for x in (-1, 0, 1):
        for z in (-6, -5, -4):
            b.set(x, -1, z, "red_nether_bricks" if x and z != -5 else "polished_blackstone_bricks")
    b.set(0, -1, -3, stairs("polished_blackstone_brick", "north"))
    b.set(0, 0, -5, "smouldering_chiseled_forinthry_stone")
    b.set(0, F, -5, "dark_prayer_altar[facing=south]")
    b.candles(-1, 0, -4, 4)
    b.candles(1, 0, -6, 3)
    b.candles(-1, 0, -6, 3)
    b.candles(1, 0, -4, 2)
    for x in (-3, 3):
        b.set(x, -1, -6, "chiseled_polished_blackstone")
        b.set(x, 0, -6, "soul_soil")
        b.set(x, F, -6, "soul_fire")
    # A weeping stone hangs in chains over the altar.
    for y in (F + 5, F + 6):
        b.set(0, y, -5, "iron_chain[axis=y]")
    b.set(0, F + 4, -5, "crying_obsidian")
    for x in (-3, 3):
        for y in (F + 4, F + 5, F + 6):
            b.set(x, y, -5, "iron_chain[axis=y]")
        b.fill((min(x, x // 3), max(x, x // 3)), F + 4, -5, "iron_chain[axis=x]")
    # The chest lies in a barred hole in the side of the pit.
    for z in (-5, -4, -3):
        for y in (-1, 0):
            b.set(-6, y, z, b.wall())
            b.dig(-5, y, z)
        b.set(-5, -2, z, "blackstone")
    b.set(-5, -1, -4, "chest[facing=east]")
    b.fill(-5, (-1, 0), -5, "iron_bars")
    b.set(-5, 0, -3, "iron_bars")
    b.set(-5, -1, -3, "skeleton_skull[rotation=12]")
    b.rubble(3.8, -3, 1.3, 1.6, 1.4, -1)
    # Round the rim.
    for x, z, n in ((-5, -7, 3), (5, -6, 2), (-5, -1, 1), (5, -2, 1)):
        b.candles(x, F + 1, z, n)
    b.set(6, F + 1, -7, "skeleton_skull[rotation=6]")
    lantern(b, -5, -5, 1, "soul_lantern")
    takes(b, "a2", (2.9, 2.5, -1.6), (0.1, 1.0, -5.6))
    return b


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
        b.set(x, y, z, "iron_chain[axis=y]")
    if kind:
        b.set(x, F + 6 - links, z, kind + "[hanging=true]")


def dressing(b, candle):
    """What both takes have in the nave: a loft and a gallery for shadow, pews, cloths, a screen and candles."""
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
            b.set(x, y, z, "iron_chain[axis=y]")


def takes(b, name, close, target):
    b.shots = []
    b.shot(name + "_1_doorway", (0.5, F + 0.5 + EYE, 10.4), (0.5, 4.0, -8), 70)
    b.shot(name + "_2_mid_nave", (0.5, F + 1 + EYE, 3.3), (0.5, 3.4 if name == "a1" else 2.4, -8), 70)
    b.shot(name + "_3_altar", close, target, 70)
    b.shot(name + "_4_from_above", (6.3, 13.4, -0.6), (-0.4, 1.0, -4.6), 75)
    b.shot(name + "_5_exterior", (19, 10, 25), (0.5, 6, -1), 50)


# ---- B: Sunken Sanctum ----

def eight(x, z, r):
    return max(abs(x), abs(z)) <= r and abs(x) + abs(z) <= math.floor(r * 1.42)


def sanctum():
    b = Build(23)
    b.plinth(lambda x, z: eight(x, z, 8) or (abs(x) <= 4 and -15 <= z <= -8))
    sanctum_pit(b)
    # The ring wall between the piers. It is low where the dome fell out over it.
    for x in range(-8, 9):
        for z in range(-8, 9):
            if not eight(x, z, 8) or eight(x, z, 7) or abs(x) <= 2 and z > 0:
                continue
            south_east = (x + z) / 11.0
            high = 4.6 - 2.9 * south_east + b.r.uniform(-0.7, 0.7)
            for y in range(F + 1, F + 1 + max(1, round(high))):
                b.set(x, y, z, b.wall())
            if b.r.random() < 0.5:
                b.set(x, F + 1 + max(1, round(high)), z, b.scrap_top())
    for x, z in ((-8, 0), (8, 0)):
        for y in range(F + 2, F + 5):
            b.drop(x, y, z)
    sanctum_crypt(b)
    for x, z, reach in ((-3, -8, 90), (3, -8, 74), (-8, -3, 84), (8, -3, 50), (-8, 3, 58), (8, 3, 17), (-3, 8, 40), (3, 8, 8)):
        rib(b, x, z, reach)
    sanctum_dome(b)
    # Where the rest of the dome lies.
    b.rubble(9.5, 6.5, 3.5, 3.2, 2.4, lambda x, z: 1 if not eight(x, z, 8) else F + 1)
    b.rubble(-9.8, 5, 1.8, 2.4, 1.6, 1)
    b.rubble(6.4, 0, 1.4, 3, 1.4, F + 1)
    b.trodden((-2, 2), (9, 18), 0.55)
    b.fill((-2, 2), F, 9, stairs(FI + "stone", "north"))
    b.shot("b_sunken_sanctum_1_exterior", (16, 14, 25), (0, 5.2, -1.5), 50)
    b.shot("b_sunken_sanctum_2_entrance", (0.5, 5.4, 9.8), (0.5, 3.2, -4), 75)
    b.shot("b_sunken_sanctum_3_altar", (2.9, 3.0, 4.6), (0.4, 1.7, -0.6), 65)
    return b


def sanctum_pit(b):
    for x in range(-6, 7):
        for z in range(-6, 7):
            if eight(x, z, 5):
                b.dig(x, F, z)
                b.dig(x, 0, z)
                b.set(x, -1, z, b.pick(("deepslate_tiles", 40), ("cracked_deepslate_tiles", 25), ("polished_blackstone", 15), ("soul_soil", 20)))
                b.set(x, -2, z, "blackstone")
            elif eight(x, z, 6):
                b.set(x, F, z, "polished_deepslate")
                b.set(x, 0, z, b.pick(("chiseled_forinthry_stone", 3), (FI + "bricks", 5)))
                b.set(x, -1, z, "blackstone")
    # Red lines run from the plinth to the wall, with crying obsidian where they end.
    for i in range(2, 6):
        for x, z in ((i, 0), (-i, 0), (0, -i)):
            b.set(x, -1, z, "red_nether_bricks")
    for x, z in ((3, 3), (-3, 3), (3, -3), (-3, -3)):
        b.set(x, -1, z, "crying_obsidian")
        b.set(x - (x > 0) + (x < 0), -1, z - (z > 0) + (z < 0), "red_nether_bricks")
    # Steps down from the south.
    for x in (-1, 0, 1):
        b.set(x, 0, 5, b.wall())
        b.set(x, F, 5, stairs(FI + "stone", "south"))
        b.set(x, 0, 4, stairs(FI + "stone", "south"))
        b.set(x, F, 6, "red_nether_bricks")
        b.set(x, F, 7, "red_nether_bricks")
        b.set(x, F, 8, b.pick(("red_nether_bricks", 3), (FI + "stone", 1)))
    for x in (-2, 2):
        b.set(x, 0, 5, b.wall())
        b.set(x, F, 5, "polished_deepslate")
        b.set(x, F + 1, 6, FI + "brick_wall")
    b.candles(-2, F + 2, 6, 3)
    # The plinth and the altar.
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            b.set(x, 0, z, "red_nether_bricks" if x and z else "polished_blackstone_bricks")
    b.set(0, 0, 0, "smouldering_chiseled_forinthry_stone")
    b.set(0, 0, 1, stairs("polished_blackstone_brick", "north"))
    b.set(0, F, 0, "dark_prayer_altar[facing=south]")
    for x, z, n in ((-1, 1, 3), (1, -1, 4), (-1, -1, 2)):
        b.candles(x, F, z, n)
    b.set(1, F, 1, "wither_skeleton_skull[rotation=7]")
    for x in (-3, 3):
        b.set(x, 0, -3, "soul_soil")
        b.set(x, F, -3, "soul_fire")
    # Pieces of the dome lie where they fell.
    b.rubble(3.8, 2.6, 1.7, 2.2, 1.7, 0)
    b.rubble(-4, 1.6, 1.3, 1.6, 1.2, 0)


def rib(b, px, pz, reach):
    """One rib of the dome: a pier, then an arch towards the middle as far as it still stands, in degrees."""
    spring, radius = F + 6, 7.4
    turn = math.atan2(pz, px)
    ux, uz = math.cos(turn), math.sin(turn)
    ox = (1 if px > 0 else -1) if abs(px) == 8 else 0
    oz = (1 if pz > 0 else -1) if abs(pz) == 8 else 0
    up = spring if reach > 12 else F + 3
    for y in range(F + 1, up + 1):
        b.set(px, y, pz, b.slate())
    b.set(px, F + 1, pz, "polished_deepslate")
    # The foot outside, with a sloping top.
    b.set(px + ox, 0, pz + oz, FI + "stone")
    foot = min(up - 1, F + 4)
    for y in range(1, foot):
        b.set(px + ox, y, pz + oz, b.slate())
    face = {(1, 0): "west", (-1, 0): "east", (0, 1): "north", (0, -1): "south"}[(ox, oz)]
    b.set(px + ox, foot, pz + oz, stairs("deepslate_brick", face))
    if reach <= 12:
        b.set(px, up + 1, pz, "deepslate_brick_wall")
        return
    b.set(px, spring, pz, "chiseled_deepslate")
    last = (px, spring, pz)
    for i in range(0, int(reach * 4) + 1):
        a = math.radians(i / 4)
        r, y = 8.4 * math.cos(a), spring + radius * math.sin(a)
        p = (round(ux * r), round(y), round(uz * r))
        if p == last:
            continue
        # No step may touch only at an edge.
        for axis in (1, 0, 2):
            if last[axis] != p[axis]:
                last = tuple(p[k] if k == axis else last[k] for k in range(3))
                b.set(*last, b.slate())
        if a < math.radians(30):
            b.set(last[0], last[1] - 1, last[2], b.slate())
    if reach < 80:
        b.set(last[0], last[1] + 1, last[2], "deepslate_brick_wall")


def sanctum_dome(b):
    """The shell that is left between the northern and western ribs, with a torn edge."""
    for i in range(0, 721):
        turn = math.radians(180 + i / 8)
        share = i / 720
        edge = 50 - 38 * abs(share - 0.42) + 9 * math.sin(i / 23) + 6 * math.sin(i / 9.0)
        for j in range(0, int(edge * 2)):
            a = math.radians(j / 2)
            r, y = 8.0 * math.cos(a), F + 6 + 7.0 * math.sin(a)
            p = (round(math.cos(turn) * r), round(y), round(math.sin(turn) * r))
            if not b.has(*p):
                b.set(*p, b.wall())
    # A course of stone closes the gap between the wall and the shell.
    for x in range(-8, 1):
        for z in range(-8, 1):
            if eight(x, z, 8) and not eight(x, z, 7) and abs(x) + abs(z) > 8 and not (abs(x) <= 2):
                for y in range(F + 1, F + 7):
                    if not b.has(x, y, z) or "slab" in b.blocks[(x, y, z)] or "stairs" in b.blocks[(x, y, z)]:
                        b.set(x, y, z, "chiseled_forinthry_stone" if y == F + 5 else b.wall())


def sanctum_crypt(b):
    """A low vault behind the ring. Its bars are bent open."""
    for x in range(-4, 5):
        for z in range(-15, -8):
            edge = abs(x) == 4 or z == -15
            for y in range(F + 1, F + 5):
                if edge:
                    b.set(x, y, z, b.wall())
                else:
                    b.drop(x, y, z)
            if abs(x) <= 4:
                b.set(x, F + 5, z, "deepslate_tiles" if abs(x) < 3 else stairs("deepslate_tile", "east" if x < 0 else "west"))
    for z in range(-15, -8):
        for x in (-2, 2):
            b.set(x, F + 6, z, stairs("deepslate_tile", "east" if x < 0 else "west"))
        for x in (-1, 0, 1):
            b.set(x, F + 6, z, "deepslate_tile_slab" if x else "polished_deepslate")
    b.set(4, F + 5, -12, AIR)
    b.set(3, F + 5, -12, AIR)
    # The doorway in the ring.
    for x in range(-2, 3):
        for y in range(F + 1, F + 7):
            b.set(x, y, -8, b.wall())
    for x in (-1, 0, 1):
        for y in range(F + 1, F + 5):
            b.dig(x, y, -8)
    b.set(-1, F + 4, -8, stairs("deepslate_brick", "west", "top"))
    b.set(1, F + 4, -8, stairs("deepslate_brick", "east", "top"))
    b.set(0, F + 5, -8, "smouldering_chiseled_forinthry_stone")
    b.set(-1, F + 1, -8, "iron_bars")
    b.set(-1, F + 2, -8, "iron_bars")
    b.set(-1, F + 3, -8, "iron_bars")
    b.set(1, F + 1, -8, "iron_bars")
    b.set(1, F + 3, -8, "iron_bars")
    b.set(0, F, -8, FI + "stone")
    b.set(0, F + 1, -13, "chest[facing=south]")
    b.set(-2, F + 1, -13, FI + "stone")
    b.candles(-2, F + 2, -13, 3, "black")
    b.set(2, F + 1, -13, "skeleton_skull[rotation=9]")
    b.set(3, F + 4, -14, "cobweb")
    b.set(-3, F + 4, -10, "cobweb")


# ---- C: Cinder Bastion Shrine ----

def bastion():
    b = Build(37)
    b.plinth(lambda x, z: abs(x) <= 9 and -7 <= z <= 7)
    b.fill((2, 4), F, (-2, 7), lambda: b.pick(("red_nether_bricks", 8), (FI + "stone", 2)))
    bastion_walls(b)
    bastion_tower(b)
    bastion_gate(b)
    bastion_shrine(b)
    b.rubble(-2, 1.5, 2.8, 2.6, 2.4, F + 1)
    b.rubble(10.5, 2.5, 2.8, 3, 2.3, lambda x, z: 1 if x > 9 else F + 1)
    b.rubble(6.5, 9.5, 2.4, 1.8, 1.8, 1)
    b.rubble(-8, 9.5, 2, 1.6, 1.2, 1)
    b.trodden((1, 5), (8, 17), 0.55)
    # Basalt that came up through the ground beside it.
    for x, z, high in ((12, -6, 5), (13, -5, 3), (12, -4, 2), (11, -8, 3), (13, -7, 6), (14, -6, 2), (-12, 3, 3), (-12, 4, 4), (-13, 4, 2)):
        b.set(x, 0, z, "basalt[axis=y]")
        b.fill(x, (1, high), z, "basalt[axis=y]")
    b.shot("c_cinder_bastion_1_exterior", (20, 12, 24), (-0.5, 6.4, -1), 50)
    b.shot("c_cinder_bastion_2_entrance", (3.5, 4.0, 13.0), (3.3, 5.8, -5), 66)
    b.shot("c_cinder_bastion_3_altar", (5.6, 4.7, 0.6), (3.3, 4.4, -5), 65)
    b.shot("c_cinder_bastion_4_landing", (0.5, 12.6, 1.5), (-5.8, 9.2, -6), 60)
    return b


def bastion_walls(b):
    def column(x, z, high):
        for y in range(F + 1, F + 1 + high):
            b.set(x, y, z, b.wall())

    for x in range(-2, 10):
        column(x, -7, 5 if x < 7 else 4)
        if x % 2 == 0:
            b.set(x, F + 6 if x < 7 else F + 5, -7, FI + "brick_wall" if x > 6 else FI + "bricks")
    for i, high in enumerate((4, 5, 4, 4, 3, 2, 1, 0, 0, 0, 1, 2, 3, 4, 4)):
        column(9, i - 7, high)
        if high == 4 and i % 2:
            b.set(9, F + 5, i - 7, FI + "bricks")
    for z in range(0, 8):
        column(-9, z, 4)
        if z % 2:
            b.set(-9, F + 5, z, FI + "bricks" if z != 3 else FI + "brick_slab")
    for x in list(range(-9, 0)) + [7, 8, 9]:
        high = 4 if x < -4 or x > 7 else 3
        column(x, 7, high)
        if x % 2 and high == 4:
            b.set(x, F + 5, 7, FI + "bricks")
    for x, z in ((9, 7), (-9, 7), (9, -7)):
        b.fill(x, (F + 1, F + 5), z, "basalt[axis=y]")
        b.set(x, F + 6, z, "polished_blackstone_wall")


def bastion_tower(b):
    top = 14
    x0, x1, z0, z1 = -9, -3, -7, -1

    def blown(x, y, z):
        """The south-east corner is gone, the more so the higher up."""
        away = math.hypot(x - (x1 + 0.5), z - (z1 + 0.5))
        torn = 0.8 * math.sin(y * 2.3 + x) + 0.6 * math.sin(z * 1.9 + y)
        return away < (y - 5.5) * 0.72 + torn and y > 5

    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            for y in range(F + 1, top + 1):
                if edge and not blown(x, y, z):
                    course = y in (F + 7, top - 1)
                    b.set(x, y, z, "basalt[axis=y]" if corner else "chiseled_forinthry_stone" if course else b.wall())
                elif edge:
                    b.drop(x, y, z)
    # Its foot leans outward on the two free sides.
    for y in (0, 1, 2):
        for z in range(z0 - 1, z1 + 2):
            b.set(x0 - 1, y, z, FI + "stone" if y == 0 else b.slate() if y == 1 else stairs("deepslate_brick", "east"))
        for x in range(x0 - 1, x1 + 2):
            b.set(x, y, z0 - 1, FI + "stone" if y == 0 else b.slate() if y == 1 else stairs("deepslate_brick", "south"))
    # A crown that juts out on brackets.
    for x in range(x0 - 1, x1 + 2):
        for z in range(z0 - 1, z1 + 2):
            out = x in (x0 - 1, x1 + 1) or z in (z0 - 1, z1 + 1)
            if not out or blown(x, top, z) or x > x1 - 1 or z > z1 - 1:
                continue
            face = "east" if x < x0 else "south"
            b.set(x, top - 1, z, stairs(FI + "brick", face, "top"))
            b.set(x, top, z, b.wall())
            if (x + z) % 2 == 0:
                b.set(x, top + 1, z, b.wall())
                if b.r.random() < 0.3:
                    b.drop(x, top + 1, z)
    b.set(x0 - 1, top + 1, z0 - 1, "basalt[axis=y]")
    b.set(x0 - 1, top + 2, z0 - 1, "polished_blackstone_wall")
    # Slits and doors.
    for y in (F + 4, F + 5, F + 9, F + 10):
        b.drop(x0, y, -3)
        b.drop(-6, y, z0)
    for y in range(F + 1, F + 4):
        b.dig(x1, y, -4)
    b.set(x1, F + 4, -4, "chiseled_forinthry_stone")
    # The upper landing: what is left of a floor, with the chest, and a ladder.
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if math.hypot(x - x1, z - z1) > 3.4 + 0.6 * math.sin(x * 3 + z):
                b.set(x, F + 7, z, b.pick(("charred_planks", 8), ("charred_slab[type=top]", 2)))
    b.fill((x0 + 1, x1 - 1), F + 7, -6, "charred_planks")
    for x in (-8, -6):
        b.fill(x, F + 6, (-6, -3), log("z"))
    for y in range(F + 1, F + 8):
        b.set(x0 + 1, y, -4, "ladder[facing=east]")
    b.set(-6, F + 8, -6, "chest[facing=south]")
    b.candles(-5, F + 8, -6, 3)
    b.set(-8, F + 8, -6, "skeleton_skull[rotation=6]")


def bastion_gate(b):
    # Two gate towers beside the aisle. The eastern one broke off.
    for x0, high in ((-1, 8), (5, 5)):
        for x in (x0, x0 + 1, x0 + 2):
            for z in (6, 7, 8):
                b.set(x, 0, z, FI + "stone")
                outer = x in (x0, x0 + 2) and z in (6, 8)
                h = high if x0 < 0 else high - (x - x0) - (z == 6)
                for y in range(1, F + h + 1):
                    b.set(x, y, z, "basalt[axis=y]" if outer and z == 8 else b.wall())
                if x0 < 0 and (outer or z == 7 and x == x0 + 1):
                    b.set(x, F + h + 1, z, FI + "brick_wall" if outer else FI + "bricks")
        b.set(x0 + 1, F + 4, 8, "smouldering_chiseled_forinthry_stone")
    b.set(0, F + 10, 7, stairs(FI + "brick", "north"))
    # The arch between them ends in the air.
    b.set(2, F + 5, 7, stairs("deepslate_brick", "west", "top"))
    b.fill((2, 3), F + 6, 7, lambda: b.slate())
    b.set(3, F + 6, 7, stairs("deepslate_brick", "west", "top"))
    b.set(2, F + 7, 7, stairs("deepslate_brick", "west"))
    b.set(2, F + 1, 7, "iron_bars")
    b.set(2, F + 2, 7, "iron_bars")
    b.fill((2, 4), F, 8, stairs("red_nether_brick", "north"))
    b.set(0, F + 3, 9, "red_wall_banner[facing=south]")
    b.set(-2, F + 6, -4, "red_wall_banner[facing=east]")


def bastion_shrine(b):
    red = "red_nether_bricks"
    b.fill((0, 6), F + 1, (-6, -3), red)
    b.fill((0, 6), F + 1, -2, stairs("red_nether_brick", "north"))
    b.fill((2, 4), F + 2, (-6, -5), red)
    b.fill((2, 4), F + 2, -4, stairs("red_nether_brick", "north"))
    # A niche in the north wall behind the altar.
    for x in range(0, 7):
        for y in range(F + 2, F + 7):
            b.set(x, y, -7, FI + "pillar[axis=y]" if x in (1, 5) else red if 1 < x < 5 else b.wall())
    b.set(3, F + 5, -7, "smouldering_chiseled_forinthry_stone")
    b.set(2, F + 4, -7, "smouldering_chiseled_forinthry_stone")
    b.set(4, F + 4, -7, "smouldering_chiseled_forinthry_stone")
    for x in (0, 6):
        for z in (-6, -3):
            b.set(x, F + 2, z, "chiseled_forinthry_stone")
            b.fill(x, (F + 3, F + 5), z, FI + "pillar[axis=y]")
    # The hood: a steep red roof with its south-east corner gone.
    y = F + 6
    for x in range(-1, 8):
        for z in range(-8, -1):
            ring = max(abs(x - 3) - 1, abs(z + 5))
            if x in (0, 6) or z in (-7, -3):
                if 0 <= x <= 6 and -7 <= z <= -3:
                    b.set(x, y, z, "polished_blackstone_bricks")
    for step in range(0, 5):
        half_x, half_z = 4 - step, 3 - step
        for x in range(3 - half_x, 4 + half_x):
            for z in range(-5 - max(0, half_z), -4 + max(0, half_z)):
                on_x, on_z = abs(x - 3) == half_x, abs(z + 5) == max(0, half_z)
                if not (on_x or on_z) or (x >= 5 and z >= -4 + (step > 1) and step < 3):
                    continue
                face = ("west" if x > 3 else "east") if on_x and not (on_z and half_z > 0 and abs(x - 3) < half_x) else ("north" if z > -5 else "south")
                # Tiles are missing, most of them near the hole, and soot has darkened others.
                if step < 3 and b.r.random() < (0.3 if x >= 4 and z >= -5 else 0.07):
                    continue
                kind = b.pick(("red_nether_brick", 82), ("nether_brick", 18))
                b.set(x, y + 1 + step, z, stairs(kind, face) if half_x or half_z > 0 else red)
    b.set(3, y + 5, -5, red)
    b.set(3, y + 6, -5, "red_nether_brick_wall")
    b.set(3, y + 7, -5, "iron_bars")
    b.set(3, F + 3, -5, "dark_prayer_altar[facing=south]")
    b.candles(2, F + 3, -6, 4)
    b.candles(4, F + 3, -6, 2)
    b.set(4, F + 3, -5, "wither_skeleton_skull[rotation=9]")
    b.set(3, y, -3, "polished_blackstone_bricks")
    b.set(3, y - 1, -3, "soul_lantern[hanging=true]")
    b.set(0, y - 1, -6, FI + "pillar[axis=y]")
    b.set(1, F + 2, -3, FI + "brick_slab")


OURS = set()


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    for folder in (ROOT / "common/src/main/resources", ROOT / "common/versions/26.1.2/resources"):
        OURS.update(p.stem for p in (folder / "assets/wildycraft/blockstates").glob("*.json"))
    with zipfile.ZipFile(JAR) as jar:
        known = {"minecraft:" + Path(n).stem for n in jar.namelist() if n.startswith("assets/minecraft/blockstates/")}
    known |= {"wildycraft:" + n for n in OURS}
    for name, build in (("a", nave), ("a1", vigil), ("a2", rite), ("b", sanctum), ("c", bastion)):
        build().write(out / (name + ".txt"), known)


if __name__ == "__main__":
    main()
