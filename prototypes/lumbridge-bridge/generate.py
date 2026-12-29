#!/usr/bin/env python3
"""Writes the bridges and the dock beside Lumbridge Castle as lists of blocks and camera places. See README.md.

    generate.py <folder with land.txt from the scout> <seed> [long] [design]...

The frame is that of the castle: x goes over the river, z along it, and y 0 is the top block of the castle's ground. Every bridge runs along x
in the row MID. It is measured to the river of the world: whole spans of a width that fits, never a cut-off one.
"""
import math
import re
import sys
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path[:0] = [str(HERE), str(ROOT / "tools/gielinor")]

from lumbridge_castle import AIR, WATER, Castle, inward, log, octo, rim, slab, stairs  # noqa: E402
from widths import read  # noqa: E402

CACHE = Path.home() / ".gradle/caches/fabric-loom"
VERSIONS = ("26.1.2", "1.21.1", "1.20.1")
MID = 26
WHITE = "polished_diorite"
SPRING = WATER + 1  # Where arches begin: just above the water.
SIDES = ((-1, "south"), (1, "north"))  # Each side of the road, and the way back to it.
PATTERN = '{patterns:[{pattern:"minecraft:%s",color:"%s"},{pattern:"minecraft:border",color:"%s"}]}'
CLOTH = {"blue": PATTERN % ("rhombus", "white", "yellow"), "white": PATTERN % ("rhombus", "blue", "blue")}


class Bridge(Castle):
    """What the three have in common: fitting the spans, the banks, the ways to both heads, and writing the list."""

    def __init__(self, name, land, spans, pier, half, even=False, rise=0.0):
        super().__init__(11)
        self.name, self.land, self.pier, self.half = name, land, pier, half
        self.shots, self.clear, self.ground, self.lamps = [], [], {}, set()
        rows = range(MID - half, MID + half + 1)
        # The river is what every row has water in, from the castle's bank on.
        first = [next(x for x in range(16, 140) if land[x, z][1]) for z in rows]
        last = []
        for z, x in zip(rows, first):
            while land.get((x + 1, z), (0, False))[1]:
                x += 1
            last.append(x)
        if max(last) >= 140:
            raise SystemExit("%s: the river goes on beyond the survey, more than %d blocks" % (name, 150 - min(first)))
        self.river = (min(first), max(last))
        wide = self.river[1] - self.river[0] + 1
        fits = [(abs(n * s + (n - 1) * pier - wide) + 0.35 * abs(s - spans[1]), n, s) for n in range(1, 30) for s in range(spans[0], spans[2] + 1)
                if not (even and n % 2)]
        _, self.count, self.span = min(fits)
        self.length = self.count * self.span + (self.count - 1) * pier
        # The faces of the two abutments: the first and the last open column between them.
        self.near = self.river[0] + (wide - self.length) // 2
        self.far = self.near + self.length - 1
        self.rise = rise

    # ---- Measures ----

    def level(self, x):
        """How high the road is, in half blocks: it climbs half a block every two, and is flat in the middle and at both ends."""
        steps = min(x - self.near, self.far - x) // 2
        return max(0, min(steps, int(self.rise * 2), self.length // 5)) / 2

    def piers(self):
        return [self.near + i * (self.span + self.pier) - self.pier for i in range(1, self.count)]

    def bed(self, x, z):
        return self.land.get((x, z), (WATER, False))[0]

    def road(self, x, z, block, half):
        """One cell of the road at its height: a whole block, and a slab on it where it climbs."""
        y = self.level(x)
        self.set(x, math.floor(y), z, block)
        if y % 1:
            self.set(x, math.floor(y) + 1, z, half)

    def top(self, x):
        """The first free y above the road, for what stands beside it."""
        return math.ceil(self.level(x)) + 1

    # ---- Banks ----

    def lay(self, line, wide, end=None):
        """A path along points (x, z), one block a step, frayed at its edges. Returns its columns, and whether each is at its edge."""
        cells = {}
        for i in range(len(line) - 1):
            (ax, az), (bx, bz) = line[i:i + 2]
            for k in range(41):
                px, pz = ax + (bx - ax) * k / 40, az + (bz - az) * k / 40
                for x in range(math.floor(px - 4), math.ceil(px + 4) + 1):
                    for z in range(math.floor(pz - 4), math.ceil(pz + 4) + 1):
                        cells[x, z] = min(cells.get((x, z), 9), math.hypot(x - px, z - pz))
        out = {}
        for (x, z), away in sorted(cells.items()):
            if away <= wide or away <= wide + 1 and self.r.random() < 0.4:
                out[x, z] = away > wide - 0.45
        return out

    def pave(self, x, y, z, edge):
        """Stone in the middle like the paths of the court, gravel at the edges, and no grass on either."""
        self.set(x, y, z, self.pick(("gravel", 3), ("cobblestone", 1)) if edge else self.paving)
        for up in (1, 2):
            self.put(x, y + up, z, AIR)

    def smooth(self, wanted, reach):
        """Moves the land beside `wanted` columns (their heights) towards those, less and less with the distance."""
        edges = list(wanted.items())
        for (x, z), (top, wet, _) in self.land.items():
            if wet or (x, z) in wanted or -23 <= x <= 27 and abs(z) <= 20:
                continue
            best = min(((math.hypot(x - a, z - b), h) for (a, b), h in edges if abs(x - a) <= reach and abs(z - b) <= reach), default=(99, 0))
            if best[0] >= reach:
                continue
            part = best[0] / reach
            part = part * part * (3 - 2 * part)
            target = round(best[1] + (top - best[1]) * part)
            # Down at the water the bank stays a bank.
            shore = min((math.hypot(dx, dz) for dx in range(-4, 5) for dz in range(-4, 5) if self.land.get((x + dx, z + dz), (0, False))[1]), default=9)
            target = min(target, max(top, WATER + round(1.2 * shore)))
            if target != top:
                self.ground[x, z] = target
        for at, h in wanted.items():
            if not self.land[at][1] and self.land[at][0] != h:
                self.ground[at] = h

    # ---- Checks ----

    def stands(self, x, z):
        """The heights at which one can stand in a column, where there is room for a player."""
        ground = self.ground.get((x, z), self.bed(x, z))

        def rises(y):
            block = self.blocks.get((x, y, z), "stone" if y <= ground else AIR)
            if block == AIR or re.search("lantern|banner", block):
                return None
            if "_slab[type=bottom]" in block:
                return 0.5
            return 9 if re.search("wall|fence|stairs|bars|type=top", block) else 1

        out = []
        for y in range(-3, 9):
            high = rises(y)
            if high in (0.5, 1) and rises(y + 1) is None and rises(y + 2) is None and (high == 1 or rises(y + 3) is None):
                out.append(y + high)
        return out

    def check(self):
        """One can walk from the castle's gate to the end of the far path without a jump, both ways, and a boat passes every span."""
        start = next((x, z, 1.0) for x, z in ((-24, 0), (-24, 1)) if 1.0 in self.stands(x, z))
        seen, todo = {start}, [start]
        while todo:
            x, z, y = todo.pop()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                if (x + dx, z + dz) in self.land and not self.land[x + dx, z + dz][1] or self.near - 8 <= x + dx <= self.far + 8:
                    for h in self.stands(x + dx, z + dz):
                        if abs(h - y) <= 0.5 and (x + dx, z + dz, h) not in seen:
                            seen.add((x + dx, z + dz, h))
                            todo.append((x + dx, z + dz, h))
        reached = max(x for x, _, _ in seen)
        end = max(x for (x, y, z) in self.blocks)
        if reached < min(end, 150) - 2:
            print("%s: CANNOT WALK beyond x %d of %d" % (self.name, reached, end))
        spans = []
        for i in range(self.count):
            x0 = self.near + i * (self.span + self.pier)
            spans.append(min(max(n for n in range(1, 12) if all((x, WATER + k, MID + dz) not in self.blocks for k in range(1, n) for dz in range(-self.half, self.half + 1)))
                             for x in (x0 + self.span // 2 - 1, x0 + self.span // 2)) - 1)
        if min(spans) < 3:
            print("%s: TOO LOW FOR BOATS" % self.name)
        print("%s: walkable to x %d; free height over the water by span %s" % (self.name, reached, spans))

    def lamp(self, x, z, y):
        """The lamp of the path: a post like those of the castle's landing."""
        self.lamps |= {(x, i, z) for i in range(-9, 9)}
        self.fill(x, (y - 1, y), z, "stone_bricks")
        self.set(x, y + 1, z, "cobblestone_wall")
        self.set(x, y + 2, z, "spruce_fence")
        self.set(x, y + 3, z, "lantern")

    def near_way(self):
        """From before the gate around the corner of the castle to the bridge, on the level ground."""
        curve = [(-24, 0), (-29, 2), (-32, 8), (-32, 15), (-28, 21), (-21, 25), (-12, MID), (self.near - 6, MID)]
        cells = {c: edge for c, edge in self.lay(smooth_line(curve), 1.7).items() if c in self.land}
        self.smooth({c: 0 for c in cells if c not in self.blocks}, 5)
        for (x, z), edge in sorted(cells.items()):
            if (x <= -23 or abs(z) >= 20) and (x, 0, z) not in self.blocks:
                self.pave(x, 0, z, edge)
        for x, z in ((-34, 11), (-19, 22), (-3, 29)):
            self.lamp(x, z, 1)

    def far_way(self, start, wide=1.45):
        """From the far head on to the land, half a block down or up at a time."""
        z_end = MID + 5
        end = start + 24
        ground = [self.land[min(150, end + i), z_end + j][0] for i in range(-2, 3) for j in (-2, 0, 2)]
        goal = sorted(ground)[len(ground) // 2]
        line = smooth_line([(start, MID), (start + 6, MID), (start + 14, MID + 2), (end, z_end)])
        cells = {c: edge for c, edge in self.lay(line, wide + 0.25).items() if c[0] >= start and c in self.land}
        wanted, halves = {}, {}
        for x, z in cells:
            # Half a block each two.
            y = max(-(x - start) // 2 / 2 + 0.0, goal) if goal < 0 else min((x - start) // 2 / 2, goal)
            wanted[x, z], halves[x, z] = math.floor(y), y % 1
        for (x, z), h in sorted(wanted.items()):
            self.pave(x, h, z, cells[x, z] and not halves[x, z])
            if halves[x, z]:
                self.set(x, h + 1, z, slab("cobblestone"))
        for x, z in ((start + 8, MID - 3), (start + 18, MID + 7)):
            if (x, z) not in self.land:
                continue
            near = min(wanted, key=lambda c: math.hypot(c[0] - x, c[1] - z))
            wanted[x, z] = wanted[near]
            self.lamp(x, z, wanted[near] + 1)
        return wanted

    def abutments(self, half, deep=5):
        """The solid ends of the bridge in the banks, up to the road. Wider by one stone at their foot."""
        for face, way in ((self.near - 1, -1), (self.far + 1, 1)):
            for i in range(deep):
                x = face + way * i
                for z in range(MID - half, MID + half + 1):
                    low = min(self.bed(x, z), 0) - 2
                    self.fill(x, (low, 0), z, self.stone)

    # ---- Pictures and output ----

    def shot(self, number, name, eye, target, fov=70, clear=0):
        self.shots.append(("bridge-%s_%s_%s" % (self.name, number, name), eye, target, fov))
        for i in range(6 if clear else 0):
            part = i / 7
            self.clear.append((round(eye[0] + (target[0] - eye[0]) * part), round(eye[2] + (target[2] - eye[2]) * part), clear))

    def views(self, tall=0.0):
        far, mid = self.far, (self.near + self.far) / 2
        reach = min(far, self.near + 62)
        self.shot(1, "from_the_river", (reach - 8 - tall / 2, 15 + tall / 4, MID + 42 + tall * 1.6),
                  (self.near + (0.36 + tall / 60) * (reach - self.near), tall / 4, 14), 70, 6)
        self.shot(2, "path_from_the_gate", (-36, 9, 31), (4, 1, 21), 70, 5)
        self.shot(3, "bridge_head", (self.near - 18, 3.4, MID + 3.5), (self.near + 14, 1.6 + tall / 4, MID - 3), 74, 4)
        x = self.near + 0.3 * (far - self.near)
        self.shot(4, "walking_across", (x, self.level(int(x)) + 2.62, MID + 0.5), (far + 6, 2.4 + tall / 5, MID + 0.5), 74)
        self.shot(5, "looking_back", (far + 19 + tall, 9 + tall, MID + 13 + 2.4 * tall), (self.near + 4 + tall, 4, 14), 68, 5)
        self.shot(6, "by_boat", (mid + 13, WATER + 2.6, MID + 19), (mid - 5, -1, MID), 72)
        self.shot(7, "far_landing", (far - 7, 9, MID + 17), (far + 8, 0, MID - 1), 70, 5)

    def long_view(self, seed):
        self.shots.clear()
        reach = min(self.far, self.near + 105)
        self.shots.append(("bridge-%s_8_seed_%s" % (self.name, seed), (reach + 2, 20, MID + 22 + 0.42 * (reach - self.near)),
                           (self.near + 0.42 * (reach - self.near), 0, 16), 72))
        eye = self.shots[0][1]
        self.clear += [(round(eye[0]), round(eye[2]), 9), (round(eye[0] - 6), round(eye[2] - 9), 8)]

    def write(self, path, known):
        for p in sorted(self.loose()):
            if p[1] > 0 and not any((p[0], y, p[2]) in self.lamps for y in range(-9, 9)):
                print("%s: loose %s at %s" % (self.name, self.blocks[p], p))
        for (x, y, z), block in list(self.blocks.items()):
            if x < self.near or x > self.far:
                self.put(x, y + 1, z, self.blocks.get((x, y + 1, z), AIR))
        lines = ["ground %d %d %d" % (x, h, z) for (x, z), h in sorted(self.ground.items())]
        for (x, y, z), block in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0])):
            bare = re.split(r"[\[{]", block)[0]
            name, rest = bare.replace("minecraft:", ""), block[len(bare):]
            name = {"chain": "iron_chain", "grass": "short_grass"}.get(name, name)
            for version, blocks in known.items():
                old = {"iron_chain": "chain", "short_grass": "grass" if version == "1.20.1" else name}.get(name, name)
                if (name if version == "26.1.2" else old) not in blocks:
                    sys.exit("%s has no block %s" % (version, name))
            color = name.split("_")[0]
            rest += CLOTH[color] if name.endswith("banner") else ""
            lines.append("b %d %d %d minecraft:%s%s" % (x, y, z, name, rest))
        # No tree over the bridge and its ways.
        beside = {(x // 4 * 4, z // 4 * 4) for (x, _, z) in self.blocks}
        lines += ["clear %d %d 5" % (x + 2, z + 2) for x, z in sorted(beside)]
        lines += ["clear %d %d %d" % c for c in self.clear]
        for name, eye, target, fov in self.shots:
            lines.append("shot %s %.2f %.2f %.2f %.2f %.2f %.2f %d" % (name, *eye, *target, fov))
        path.write_text("\n".join(lines) + "\n")
        self.check()
        moved = [(h - self.land[c][0]) for c, h in self.ground.items() if c[0] > self.far - 3]
        print("%s: river x %d..%d (%d wide), %d spans of %d and piers of %d, bridge %d; %d blocks; far bank: %d columns moved, at most %d up and %d down, "
              "%d blocks of earth" % (self.name, *self.river, self.river[1] - self.river[0] + 1, self.count, self.span, self.pier, self.length,
                                      len(self.blocks), len(moved), max([0] + moved), -min([0] + moved), sum(map(abs, moved))))


def smooth_line(points):
    """A soft curve through points (Catmull-Rom)."""
    out = []
    ps = [points[0]] + points + [points[-1]]
    for i in range(1, len(ps) - 2):
        for k in range(6):
            t = k / 6
            out.append(tuple(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)
                             for a, b, c, d in zip(*ps[i - 1:i + 3])))
    return out + [points[-1]]


def pillar(b, x, z, y, high=2, banner=None):
    """A pillar of the castle's kind with a lantern: grey, with a white head. `banner` is the side that its cloth hangs on."""
    b.fill(x, (y, y + high - 1), z, "stone_bricks")
    b.set(x, y + high, z, "chiseled_stone_bricks")
    b.set(x, y + high + 1, z, slab(WHITE))
    if banner:
        dx = -1 if banner == "west" else 1
        b.banner(x + dx, y + high, z, banner)
    else:
        b.set(x, y + high + 1, z, WHITE)
        b.set(x, y + high + 2, z, "lantern")


# ---- A: a timber deck on stone piers ----

def timber(land):
    b = Bridge("a", land, (7, 8, 10), 3, 3)
    beam = "stripped_spruce"
    b.abutments(2, 6)
    for x in range(b.near - 6, b.far + 7):
        for z in range(MID - 2, MID + 3):
            edge = abs(z - MID) == 2
            on_land = x < b.near or x > b.far
            b.set(x, 0, z, (WHITE if edge else b.paving) if on_land else log("stripped_dark_oak", "x") if edge else "spruce_planks")
            if not on_land and edge:
                b.set(x, -1, z, log(beam, "x"))
        for s, _ in SIDES:
            if b.near <= x <= b.far:
                b.set(x, 1, MID + 2 * s, "spruce_fence")
            else:
                b.set(x, 1, MID + 2 * s, "stone_brick_wall")
    for p in b.piers():
        for x in (p, p + 1, p + 2):
            for z in range(MID - 3, MID + 4):
                out = abs(z - MID) == 3
                b.fill(x, (b.bed(x, z) - 1, -4 if out else -3), z, b.stone)
                if out:
                    b.set(x, -3, z, stairs("stone_brick", "south" if z < MID else "north"))
            b.fill(x, -2, (MID - 2, MID + 2), WHITE)
            b.fill(x, -1, (MID - 1, MID + 1), log("stripped_dark_oak", "z"))
        for s, _ in SIDES:
            z = MID + 2 * s
            for x, way in ((p - 1, "east"), (p + 3, "west")):
                b.set(x, -2, z, stairs("spruce", way, "top"))
            # A post for a lantern over every pier.
            b.set(p + 1, 1, z, log("stripped_dark_oak"))
            b.set(p + 1, 2, z, "lantern")
    for x, way in ((b.near - 1, "west"), (b.far + 1, "east")):
        for s, _ in SIDES:
            z = MID + 2 * s
            b.set(x + (1 if way == "west" else -1), -2, z, stairs("spruce", way, "top"))
            outer = b.near - 6 if way == "west" else b.far + 6
            pillar(b, outer, z, 1, 1)
            pillar(b, x, z, 1, 1)
    b.near_way()
    wanted = b.far_way(b.far + 7)
    wanted.update({(x, z): 0 for x in range(b.far + 1, b.far + 7) for z in range(MID - 2, MID + 3) if not land[x, z][1]})
    b.smooth(wanted, 7)
    b.views()
    return b


# ---- B: round arches of stone ----

def arch(b, x0, crown, half, pointed=False):
    """One span from x0: stone from the arch up to the road. `crown` is the highest open y of a middle column."""
    s = b.span
    high = crown - SPRING + 1

    def under(i):
        """How many blocks are open over the springing in column i."""
        t = abs((i + 0.5) - s / 2) / (s / 2)
        if pointed:
            # Two circles that meet at a point.
            return high * math.sqrt(max(0.0, 1 - ((t + 0.42) / 1.42) ** 2)) / math.sqrt(1 - (0.42 / 1.42) ** 2)
        return high * math.sqrt(max(0.0, 1 - t ** 2.4))

    for i in range(s):
        x = x0 + i
        half_open = round(2 * under(i)) / 2
        low = SPRING + math.floor(half_open)
        rising = i < s / 2
        for z in range(MID - half, MID + half + 1):
            b.fill(x, (low, math.floor(b.level(x))), z, b.stone)
            if half_open % 1 and low < b.level(x):
                # Where two columns are as high as each other, only the one closer to the pier is a step.
                inner = i + (-1 if rising else 1)
                flat = 0 <= inner < s and round(2 * under(inner)) == round(2 * under(i))
                b.set(x, low, z, slab("stone_brick", "top") if flat else stairs("stone_brick", "west" if rising else "east", "top"))
    return under


def spandrel(b, half):
    """The road, the white band along both sides below it, and the parapet, all of which climb with the bridge."""
    for x in range(b.near - 7, b.far + 8):
        y = b.level(x)
        for z in range(MID - half, MID + half + 1):
            if abs(z - MID) == half:
                b.set(x, math.floor(y), z, WHITE)
            else:
                b.road(x, z, b.paving, slab("stone_brick" if (x + z) % 3 else "cobblestone"))
        t = b.top(x)
        for s, _ in SIDES:
            z = MID + half * s
            if y % 1:
                b.set(x, math.ceil(y), z, "stone_bricks")
            b.set(x, t, z, b.pick(("stone_bricks", 90), ("cracked_stone_bricks", 6), ("mossy_stone_bricks", 4)))


def arches(land):
    b = Bridge("b", land, (9, 11, 13), 3, 4, rise=1.5)
    half = 3
    b.abutments(half, 8)
    for i in range(b.count):
        x0 = b.near + i * (b.span + b.pier)
        middle = x0 + b.span // 2
        arch(b, x0, math.floor(b.level(middle)) - 2, half)
    for p in b.piers():
        for x in range(p, p + 3):
            for z in range(MID - half, MID + half + 1):
                b.fill(x, (b.bed(x, z) - 1, math.floor(b.level(x))), z, b.stone)
    spandrel(b, half)
    for p in b.piers():
        c = p + 1
        for s, back in SIDES:
            z = MID + (half + 1) * s
            # A cutwater with a sloped head, and a pier that carries a recess with a lantern.
            for x in range(p, p + 3):
                b.fill(x, (b.bed(x, z) - 1, -4), z, b.stone)
                b.set(x, -3, z, stairs("stone_brick", back))
            if (c, z + s) in land:
                b.fill(c, (b.bed(c, z + s) - 1, -5), z + s, b.stone)
                b.set(c, -4, z + s, stairs("stone_brick", back))
            y = math.floor(b.level(c))
            b.fill(c, (-3, y - 1), z, "stone_bricks")
            b.set(c, y, z, WHITE)
            t = b.top(c)
            b.set(c, t, z, stairs("stone_brick", back))
            pillar(b, c, MID + half * s, t, 1)
    for x in (b.near - 7, b.near - 1, b.far + 1, b.far + 7):
        for s, _ in SIDES:
            pillar(b, x, MID + half * s, 1, 2 if x in (b.near - 7, b.far + 7) else 1)
    b.near_way()
    wanted = b.far_way(b.far + 8, 1.9)
    wanted.update({(x, z): 0 for x in range(b.far + 1, b.far + 8) for z in range(MID - half, MID + half + 1) if not land[x, z][1]})
    b.smooth(wanted, 8)
    b.views()
    return b


# ---- C: pointed arches, turrets in the middle and a gatehouse on the far bank ----

def gated(land):
    b = Bridge("c", land, (10, 12, 16), 3, 5, even=True, rise=2.5)
    half = 3
    b.abutments(half, 8)
    for i in range(b.count):
        x0 = b.near + i * (b.span + b.pier)
        arch(b, x0, math.floor(b.level(x0 + b.span // 2)) - 2, half, True)
    piers = b.piers()
    for p in piers:
        for x in range(p, p + 3):
            for z in range(MID - half, MID + half + 1):
                b.fill(x, (b.bed(x, z) - 1, math.floor(b.level(x))), z, b.stone)
    spandrel(b, half)
    # Merlons like those of the castle's walls.
    for x in range(b.near - 7, b.far + 8):
        for s, _ in SIDES:
            z, t = MID + half * s, b.top(x)
            if (x - b.near) % 3 != 1:
                b.set(x, t + 1, z, slab("stone_brick"))
    middle = piers[len(piers) // 2]
    for p in piers:
        for s, back in SIDES:
            if p == middle:
                turret(b, p + 1, MID + (half + 2) * s, s, back)
            else:
                buttress(b, p, half, s, back)
    for s, _ in SIDES:
        for x in (b.near - 7, b.near - 1):
            pillar(b, x, MID + half * s, 1, 3 if x < b.near - 1 else 2)
        b.banner(b.near - 8, 3, MID + half * s, "west")
    gatehouse(b, b.far + 5)
    b.near_way()
    start = b.far + 13
    wanted = b.far_way(start, 1.9)
    wanted.update({(x, z): 0 for x in range(b.far + 1, start) for z in range(MID - 8, MID + 9) if not land[x, z][1]
                   and (land[x, z][0] > -3 or abs(z - MID) <= half)})
    b.smooth(wanted, 9)
    b.views(8)
    b.shot(8, "middle_turret", (middle + 0.2, b.level(middle + 1) + 2.62, MID - 1.4), (middle + 1.6, b.level(middle + 1) + 2.7, MID + 6), 80)
    b.shot(9, "far_gatehouse", (b.far + 30, 5.5, MID + 13), (b.far + 4, 6, MID), 62, 5)
    return b


def buttress(b, p, half, s, back):
    """A cutwater and a slim pier up to a lantern, with a banner over the water."""
    c, z = p + 1, MID + (half + 1) * s
    for x in range(p, p + 3):
        b.fill(x, (b.bed(x, z) - 1, -4), z, b.stone)
        b.set(x, -3, z, stairs("stone_brick", back))
    b.fill(c, (b.bed(c, z + s) - 1, -5), z + s, b.stone)
    b.set(c, -4, z + s, stairs("stone_brick", back))
    y = math.floor(b.level(c))
    b.fill(c, (-3, y - 1), z, "stone_bricks")
    b.set(c, y, z, WHITE)
    t = b.top(c)
    b.set(c, t, z, stairs("stone_brick", back))
    pillar(b, c, MID + half * s, t, 2)


def turret(b, x, z, s, back):
    """A small turret on the middle pier, open to the road, where one can step aside and look over the river."""
    floor = math.floor(b.level(x))
    lowest = min(b.bed(x + dx, z + dz) for dx, dz in octo(2))
    b.tower(x, z, 2, floor + 6, b.stone, "cone", WHITE, low=lowest - 1, bands=(floor,), foot=False)
    for dx, dz in octo(2):
        if (dx, dz) not in rim(octo(2)):
            b.fill(x + dx, (lowest - 1, floor - 1), z + dz, "cobblestone")
        b.set(x + dx, floor, z + dz, WHITE if (dx, dz) in rim(octo(2)) else "stone_bricks")
    high = b.top(x)
    # The doorway, and a window to each other side.
    for zz in (z - 2 * s, z - s * 1):
        b.carve(x, (floor + 1, floor + 3), zz)
    b.carve((x - 1, x + 1), (floor + 1, floor + 4), z)
    b.carve(x, (floor + 1, floor + 4), z + s)
    b.carve(x, (floor + 1, floor + 3), MID + 3 * s)
    b.set(x, floor, MID + 3 * s, "stone_bricks")
    for dx, dz in ((-2, 0), (2, 0), (0, 2 * s)):
        b.fill(x + dx, (floor + 2, floor + 3), z + dz, "iron_bars")
        b.set(x + dx, floor + 4, z + dz, WHITE)
    if b.level(x) % 1:
        for dx, dz in octo(2) - rim(octo(2)) | {(0, -2 * s)}:
            b.set(x + dx, floor + 1, z + dz, slab("stone_brick"))
        b.set(x, floor + 1, MID + 3 * s, slab("stone_brick"))
    b.set(x, floor + 5, z, "lantern[hanging=true]")
    b.set(x, floor + 4, z - 2 * s, WHITE)
    b.banner(x, floor + 4, z + 3 * s, "south" if s > 0 else "north")
    assert high


def gatehouse(b, x0):
    """The gate on the far bank: two slim towers with slate roofs and a room over the passage, a small sister of the castle's own gate."""
    x1, mid = x0 + 4, MID
    for x in range(x0, x1 + 1):
        for z in range(mid - 3, mid + 4):
            b.fill(x, (min(b.bed(x, z), 0) - 2, 9), z, b.stone)
    for z in (mid - 5, mid + 5):
        out = 1 if z > mid else -1
        lowest = min(b.bed(x0 + 2 + dx, z + dz) for dx, dz in octo(3))
        b.tower(x0 + 2, z, 2, 11, b.stone, "cone", WHITE, bands=(6,), low=min(0, lowest) - 1)
        for y in (3, 4, 8, 9):
            b.set(x0 + 2, y, z + 2 * out, "iron_bars")
        for y in (8, 9):
            b.set(x0, y, z, "iron_bars")
            b.set(x1, y, z, "iron_bars")
    b.carve((x0, x1), (1, 5), (mid - 1, mid + 1))
    for x in range(x0 - 1, x1 + 2):
        for z in (mid - 1, mid, mid + 1):
            b.set(x, 0, z, b.paving)
            b.drop(x, 1, z)
        for z in (mid - 1, mid + 1):
            b.set(x, 5, z, stairs("stone_brick", "north" if z < mid else "south", "top"))
    for x, way, out in ((x0 - 1, "east", "west"), (x1 + 1, "west", "east")):
        # The white arch of the castle's gate, a banner, two windows and a parapet on brackets.
        for z in (mid - 2, mid + 2):
            b.fill(x, (0, 4), z, WHITE)
            b.set(x, 5, z, stairs(WHITE, "south" if z < mid else "north"))
            b.set(x - (-1 if way == "east" else 1), 8, z, "iron_bars")
            b.set(x, 6, z, stairs(WHITE, "south" if z < mid else "north"))
        b.set(x, 5, mid - 1, stairs(WHITE, "north", "top"))
        b.set(x, 5, mid + 1, stairs(WHITE, "south", "top"))
        b.set(x, 5, mid, AIR)
        b.fill(x, 6, (mid - 1, mid + 1), WHITE)
        b.set(x, 7, mid, "chiseled_stone_bricks")
        b.banner(x, 9, mid, out)
        for z in range(mid - 2, mid + 3):
            b.set(x, 10, z, stairs("stone_brick", way, "top"))
            b.set(x, 11, z, b.stone if (z - mid) % 2 == 0 else slab("stone_brick"))
            if (z - mid) % 2 == 0:
                b.set(x, 12, z, slab("stone_brick"))
    b.fill((x0, x1), 10, (mid - 2, mid + 2), slab("smooth_stone"))
    b.set(x0 + 2, 5, mid, "lantern[hanging=true]")
    # The road between the bridge and the gate, and a small forecourt behind it.
    for x in range(b.far + 1, x1 + 4):
        for z in range(mid - 2, mid + 3):
            if x < x0 - 1 or x > x1 + 1:
                b.set(x, 0, z, b.paving)
                b.fill(x, (min(b.bed(x, z), 0) - 1, -1), z, "cobblestone")
    for z in (mid - 3, mid + 3):
        pillar(b, x1 + 3, z, 1, 1)
        b.fill(x1 + 3, (min(b.bed(x1 + 3, z), 0) - 1, 0), z, b.stone)


def main():
    out, seed = Path(sys.argv[1]), sys.argv[2]
    land = read(out / "land.txt")
    known = {}
    for version in VERSIONS:
        with zipfile.ZipFile(CACHE / version / "minecraft-client.jar") as jar:
            known[version] = {Path(n).stem for n in jar.namelist() if n.startswith("assets/minecraft/blockstates/")}
    from living import DESIGNS
    designs = {"a": timber, "b": arches, "c": gated, **DESIGNS}
    for name in [n for n in sys.argv[3:] if n != "long"] or designs:
        b = designs[name](land)
        if "long" in sys.argv[3:]:
            b.long_view(seed)
        b.write(out / (b.name + ".txt"), known)


if __name__ == "__main__":
    main()
