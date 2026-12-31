"""What the buildings have in common: the ground plan, cameras, materials, walls, roofs, props, checks, and writing the lists of blocks.

A building is drawn with its front to the south (+z) around its own middle, and turned towards its lane when it is placed.
y 0 is the ground's top block, so one stands at y 1.

Everything wooden is drawn as "wood_planks", "stripped_wood_log" and so on: a village has one wood, whose name is filled in as its list is
written. That is also where a block of any other wood is an error.
"""
import math
import random
import re
import zipfile
from pathlib import Path

from blocks import NAMES as OWN

ROOT = Path(__file__).resolve().parents[2]
CACHE = Path.home() / ".gradle/caches/fabric-loom"
SITE = (-346, -58)
AIR = "minecraft:air"
WAYS = {"east": (1, 0), "south": (0, 1), "west": (-1, 0), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
RIGHT = {"south": "west", "west": "north", "north": "east", "east": "south"}
TURNS = {"south": 0, "west": 1, "north": 2, "east": 3}
DAY, DUSK = 4000, 12700

# The ground plan: the level ground of each building, its middle, and where its front looks.
PADS = {
    "square": ((-9, -9, 9, 9), (0, 0), "south"),
    "church": ((-11, -36, 11, -10), (0, -23), "south"),
    "smithy": ((13, -17, 27, -5), (20, -11), "south"),
    "hall": ((-27, -17, -13, -5), (-20, -11), "south"),
    "house1": ((6, 12, 18, 24), (12, 18), "west"),
    "house2": ((-18, 12, -6, 24), (-12, 18), "east"),
    "house3": ((6, 27, 16, 38), (11, 33), "west"),
    "farm": ((-22, 26, -6, 39), (-14, 33), "east"),
    "house4": ((21, 5, 33, 17), (27, 11), "north"),
}

# Kept free on the square, beside the lane to the east: 3x3 where the optional mod Waystones could later put its village waystone.
WAYSTONE = [(x, z) for x in (6, 7, 8) for z in (-4, -3, -2)]

# name, pad whose floor heights count from, eye, target, field of view, time of day
SHOTS = (
    ("1_overview", "square", (37, 33, 51), (0, 2, -2), 52, DAY),
    ("2_approach", "square", (1.2, 4.6, 45), (-0.6, 8.5, -10), 58, DAY),
    ("3_square", "square", (-2.4, 3.6, 12.4), (2.6, 5.4, -8), 74, DAY),
    ("4_church_ext", "church", (12, 7, 0.5), (-2.2, 11.5, -20), 74, DAY),
    ("5_church_int", "church", (0.5, 4.3, -20.4), (0.5, 4.2, -33), 68, DAY),
    ("6_smithy_street", "smithy", (29.5, 3.8, 3.5), (19.6, 4.0, -9), 70, DAY),
    ("7_houses", "house1", (-2.4, 4.6, 27.2), (11, 4.8, 15.5), 72, DAY),
    ("8_dusk", "square", (-13, 6.4, 2.6), (1.5, 7.8, -13), 74, DUSK),
    ("9_farm", "square", (3.4, 6.2, 23.5), (-14, 2.6, 33), 70, DAY),
    ("10_forge", "smithy", (22.6, 2.7, 1.5), (22.4, 3.6, -14), 70, DAY),
    ("11_low_cottage", "house3", (-0.5, 3.0, 28.5), (11, 4.2, 34), 70, DAY),
    ("12_behind", "square", (-37, 27, -47), (0, 2, 0), 56, DAY),
)


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def slab(kind, half="bottom"):
    return "%s_slab[type=%s]" % (kind, half)


def log(axis="y", kind="stripped_wood_log"):
    """A beam or post. They are all stripped, which is paler and calmer than bark."""
    return "%s[axis=%s]" % (kind, axis)


def full(kind):
    """The whole block of a kind of stairs."""
    if kind == "wood":
        return "wood_planks"
    return kind if kind in ("cobblestone", "mossy_cobblestone") else kind + "s"


def timber(pattern="cross"):
    return "village_timbered_plaster[frame=wood,pattern=%s]" % pattern


def mirrored(block):
    """The same panel for the other end of a house, where left and right change places."""
    if not isinstance(block, str) or "pattern=" not in block:
        return block
    return block.replace("=left", "=r").replace("=right", "=left").replace("=r]", "=right]")


def star(axis="x"):
    return "village_star_window[axis=%s]" % axis


LANTERN = "lantern[hanging=false]"
HUNG = "lantern[hanging=true]"
ROD = "lightning_rod[facing=up]"


def octo(r):
    """The cells of an eight-sided floor."""
    most = {0: 0, 1: 1, 2: 3, 3: 4, 4: 6, 5: 7, 6: 9, 7: 10, 8: 12, 9: 13, 10: 15, 11: 16}[r]
    return {(x, z) for x in range(-r, r + 1) for z in range(-r, r + 1) if abs(x) + abs(z) <= most}


def rim(cells):
    return {c for c in cells if any((c[0] + dx, c[1] + dz) not in cells for dx, dz in WAYS.values())}


def inward(dx, dz):
    if abs(dx) >= abs(dz):
        return "west" if dx > 0 else "east"
    return "north" if dz > 0 else "south"


class Blocks:
    """A set of blocks to draw in, with the materials."""

    def __init__(self, seed):
        self.blocks, self.r, self.seed = {}, random.Random(seed), seed

    def set(self, x, y, z, block):
        if block == AIR:
            self.drop(x, y, z)
        else:
            self.blocks[(x, y, z)] = block(x, y, z) if callable(block) else block

    def put(self, x, y, z, block):
        """Only where nothing is yet."""
        if not self.has(x, y, z):
            self.set(x, y, z, block)

    def drop(self, x, y, z):
        self.blocks.pop((x, y, z), None)

    def has(self, x, y, z):
        return (x, y, z) in self.blocks

    def fill(self, xs, ys, zs, block, put=False):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    (self.put if put else self.set)(x, y, z, block)

    def carve(self, xs, ys, zs):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    self.drop(x, y, z)

    def pick(self, *weighted):
        return self.r.choices([b for b, _ in weighted], [w for _, w in weighted])[0]

    # ---- Materials. Kinds change in patches, as single stones at random look like noise. ----

    def noise(self, x, y, z, size=4.0, salt=0):
        def at(i, j, k):
            return random.Random((i * 73856093) ^ (j * 19349663) ^ (k * 83492791) ^ (self.seed * 7919 + salt)).random()
        px, py, pz = x / size, y / size, z / size
        i, j, k = math.floor(px), math.floor(py), math.floor(pz)
        u, v, w = px - i, py - j, pz - k
        total = 0
        for a in (0, 1):
            for c in (0, 1):
                for d in (0, 1):
                    total += at(i + a, j + c, k + d) * (u if a else 1 - u) * (v if c else 1 - v) * (w if d else 1 - w)
        return total

    def stone(self, x, y, z):
        """Dressed stone, rougher and mossier towards the ground."""
        n = self.noise(x, y, z)
        if y < 0.6 + 2.2 * self.noise(x, y, z, 3.0, 5):
            return self.pick(("cobblestone", 5), ("mossy_cobblestone", 2), ("stone_bricks", 2), ("andesite", 1))
        if n > 0.66:
            return self.pick(("andesite", 3), ("stone_bricks", 4))
        if n < 0.33:
            return self.pick(("cracked_stone_bricks", 3), ("mossy_stone_bricks", 2 if y < 6 else 0.4), ("stone_bricks", 4))
        return self.pick(("stone_bricks", 92), ("cracked_stone_bricks", 3), ("stone", 3))

    def rubble(self, x, y, z):
        """Field stones, as in the walls of cottages."""
        n = self.noise(x, y, z, 3.0, 8)
        if n > 0.62:
            return self.pick(("andesite", 3), ("cobblestone", 2))
        if n < 0.36 and y < 4:
            return self.pick(("mossy_cobblestone", 4), ("cobblestone", 2))
        return self.pick(("cobblestone", 8), ("stone_bricks", 3), ("andesite", 1))

    def paving(self, x, y, z):
        n = self.noise(x, y, z, 3.0, 9)
        if n > 0.62:
            return self.pick(("andesite", 4), ("cobblestone", 2), ("gravel", 1))
        if n < 0.36:
            return self.pick(("mossy_cobblestone", 3), ("cobblestone", 3), ("gravel", 1))
        return self.pick(("stone_bricks", 4), ("cobblestone", 3), ("andesite", 2))

    def track(self, x, y, z):
        n = self.noise(x, y, z, 3.5, 13)
        return self.pick(("gravel", 3), ("coarse_dirt", 1)) if n > 0.8 else "dirt_path"

    # ---- Things ----

    def banner(self, x, y, z, facing, base="blue", patterns=(("rhombus", "white"), ("border", "yellow"))):
        self.set(x, y, z, "%s_wall_banner[facing=%s]{patterns:[%s]}" % (base, facing, ",".join(
            '{pattern:"minecraft:%s",color:"%s"}' % each for each in patterns)))

    def lantern(self, x, y, z, links=0, what="lantern[hanging=true]"):
        """Hangs something on `links` links, the uppermost of them at y."""
        for i in range(links):
            self.set(x, y - i, z, "iron_chain[axis=y]")
        self.set(x, y - links, z, what)

    def chandelier(self, x, y, z, links=1, wood="wood"):
        """A cross of wood on a chain, with a lantern at each of its ends. y is where the chain begins."""
        self.lantern(x, y, z, links, wood + "_fence")
        for dx, dz in WAYS.values():
            self.set(x + dx, y - links, z + dz, wood + "_fence")
            self.set(x + dx, y - links - 1, z + dz, HUNG)

    def door(self, x, y, z, inwards, kind="wood", hinge="left"):
        for half, up in (("lower", 0), ("upper", 1)):
            self.set(x, y + up, z, "%s_door[facing=%s,half=%s,hinge=%s]" % (kind, inwards, half, hinge))

    def bed(self, x, y, z, facing, color="blue"):
        """x, z is the foot, and `facing` where the head is."""
        dx, dz = WAYS[facing]
        self.set(x, y, z, "%s_bed[facing=%s,part=foot]" % (color, facing))
        self.set(x + dx, y, z + dz, "%s_bed[facing=%s,part=head]" % (color, facing))

    def window(self, x, ys, z, side, glass="glass_pane", shutters=None, flowers=None, sill="wood"):
        """Glass in a wall whose outer side is `side`, with shutters and a box of flowers outside."""
        dx, dz = WAYS[side]
        for y in span(ys):
            self.set(x, y, z, glass)
            if shutters:
                for s in (-1, 1):
                    self.put(x + dx + s * abs(dz), y, z + dz + s * abs(dx), "%s_trapdoor[facing=%s,half=bottom,open=true]" % (shutters, side))
        if flowers:
            low = span(ys)[0]
            self.set(x + dx, low - 1, z + dz, "%s_trapdoor[facing=%s,half=top,open=false]" % (sill, side))
            self.set(x + dx, low, z + dz, "potted_" + flowers)

    def lawn(self, xs, zs, flowers=0.12, kinds=("cornflower", "oxeye_daisy", "dandelion", "azure_bluet", "poppy")):
        """Flowers and grass on what is still free of the level ground."""
        for x in span(xs):
            for z in span(zs):
                if self.has(x, 0, z) or self.has(x, 1, z) or self.has(x, 2, z):
                    continue
                if self.noise(x, 0, z, 3.0, 21) > 0.52 and self.r.random() < flowers * 3.5:
                    self.set(x, 1, z, kinds[int(self.noise(x, 0, z, 5.0, 3) * (len(kinds) - 0.01))])
                elif self.r.random() < 0.2:
                    self.set(x, 1, z, "short_grass")

    def hedge(self, cells, y=1):
        for x, z in cells:
            self.put(x, y, z, "wood_leaves[persistent=true]")

    def tree(self, x, z, high=5):
        """A small round tree in a garden."""
        self.fill(x, (1, high), z, "wood_log[axis=y]")
        for dx in range(-2, 3):
            for dy in range(-1, 3):
                for dz in range(-2, 3):
                    if math.hypot(dx, dy * 1.15, dz) < 2.45 + self.r.uniform(-0.25, 0.2):
                        self.put(x + dx, high + dy, z + dz, "wood_leaves[persistent=true]")

    # ---- Roofs ----

    def roof(self, along, across, y, axis, kind, rises=(), lining="wood", barge=None, gable=None, base=None, walls=(1, 1), parapet=None):
        """A roof whose ridge runs along an axis. Its lowest tiles lie at y above both ends of `across`, and each next course is one of
        `rises` higher (1 without). gable(s, y): what fills its ends from `base` up, `walls` blocks from the ends of `along`. barge: the tiles
        of the outermost slices. parapet: stone that covers the ends instead."""
        up, down = ("east", "west") if axis == "z" else ("south", "north")

        def cell(t, s, yy, block, how=self.set):
            x, z = (s, t) if axis == "z" else (t, s)
            how(x, yy, z, block)

        heights, k, h = [], 0, y
        while across[0] + k <= across[1] - k:
            rise = rises[k - 1] if 0 < k <= len(rises) else 1
            h = h + rise if k else y
            heights.append((h, rise if k else 1))
            k += 1
        ends = (along[0] + walls[0], along[1] - walls[1])
        for k, (h, rise) in enumerate(heights):
            left, right = across[0] + k, across[1] - k
            for t in range(along[0], along[1] + 1):
                outer = t in along
                tile = barge if outer and barge else kind
                stone = parapet if outer else None
                for s, way, off in ((left, up, down), (right, down, up)):
                    lift = 1 if stone else 0
                    if stone:
                        cell(t, s, h, full(stone))
                        tile = stone
                    if left == right:
                        cell(t, s, h + lift, slab(tile))
                    else:
                        cell(t, s, h + lift, stairs(tile, way))
                    for low in range(1, rise + (1 if stone else 0)):
                        cell(t, s, h + lift - low, full(tile))
                    if not outer and gable is not None and t in ends or k == 0 or stone:
                        continue
                    if left == right:
                        cell(t, s, h - rise, log(axis), self.put)
                    else:
                        cell(t, s, h - rise, stairs(lining, off, "top"), self.put)
                if left + 1 == right:
                    cell(t, left, h + 1 + (1 if stone else 0), slab(tile))
                    cell(t, right, h + 1 + (1 if stone else 0), slab(tile))
            if gable is not None:
                for t in set(ends):
                    for s in {left, right}:
                        if k:
                            for yy in range(base if base is not None else y, h - rise + 1):
                                cell(t, s, yy, mirrored(gable(s, yy)) if t == (ends[1] if axis == "x" else ends[0]) else gable(s, yy))
        return heights[-1][0]

    def spire(self, cx, cz, r, y, kind="deepslate_tile", steep=3, foot=1):
        """An eight-sided roof with a rod on its point. Returns the height of that."""
        for ring in range(r, 0, -1):
            cells = octo(ring)
            for i in range(foot if ring == r else steep):
                last = ring == r and i == foot - 1 or ring != r and i == steep - 1
                for dx, dz in sorted(cells):
                    edge = (dx, dz) in rim(cells)
                    self.set(cx + dx, y, cz + dz, stairs(kind, inward(dx, dz)) if edge and last else full(kind))
                y += 1
        self.set(cx, y, cz, full(kind))
        self.set(cx, y + 1, cz, kind + "_wall")
        self.set(cx, y + 2, cz, ROD)
        return y + 2

    # ---- Walls ----

    def frame(self, xs, zs, ys, panel, posts=(), post="stripped_wood_log"):
        """The four walls of a half-timbered storey: beams below and above, posts, and what panel(side, t, y) says between them.
        posts: places along each wall where one stands, as (side, t)."""
        for side, face in (("south", zs[1]), ("north", zs[0]), ("east", xs[1]), ("west", xs[0])):
            wide = xs if side in ("south", "north") else zs
            for t in range(wide[0], wide[1] + 1):
                x, z = (t, face) if side in ("south", "north") else (face, t)
                corner = t in wide
                for y in range(ys[0], ys[1] + 1):
                    if corner or (side, t) in posts and ys[0] < y < ys[1]:
                        self.set(x, y, z, log("y", post))
                    elif y in ys:
                        self.set(x, y, z, log("x" if side in ("south", "north") else "z", post))
                    else:
                        self.set(x, y, z, panel(side, t, y))

    def shell(self, xs, zs, ys, mat, corner=None):
        """The four walls of a stone storey."""
        for x in span(xs):
            for z in span(zs):
                if x in xs or z in zs:
                    for y in span(ys):
                        self.set(x, y, z, corner if corner and x in xs and z in zs else mat)


class Village:
    def __init__(self, name, wood):
        self.name, self.wood, self.pads, self.props, self.trail, self.mobs, self.views, self.shots = name, wood, {}, [], {}, [], [], []
        self.wrong = []

    def place(self, pad, building, check=True):
        """Turns a building towards its lane and puts it on its ground."""
        (x0, z0, x1, z1), (cx, cz), front = PADS[pad]
        placed = {}
        for (x, y, z), block in building.blocks.items():
            for _ in range(TURNS[front]):
                x, z, block = -z, x, turned(block)
            placed[(cx + x, y, cz + z)] = block
        out = sorted(p for p in placed if not (x0 <= p[0] <= x1 and z0 <= p[2] <= z1))
        if out:
            self.wrong.append("%s: %d blocks beyond its ground, such as %s" % (pad, len(out), out[:3]))
        self.wrong += ["%s: loose %s at %s of the village" % (pad, placed[p], p) for p in loose(placed)]
        if check:
            from walk import check_walk
            self.wrong += ["%s: %s" % (pad, w) for w in check_walk(placed, (x0, z0, x1, z1))]
        if pad == "square":
            self.wrong += ["%s stands on the waystone's place at %s" % (b, p) for p, b in placed.items() if p[1] > 0 and (p[0], p[2]) in WAYSTONE]
        self.pads[pad] = placed

    def write(self, path, known):
        lines = ["site %d %d" % SITE]
        for name, blocks in self.pads.items():
            lines.append("pad %s %d %d %d %d" % ((name,) + PADS[name][0]))
            lines += self.listed(blocks, known)
        for (x, z), blocks in self.props:
            lines.append("prop %d %d" % (x, z))
            lines += self.listed(blocks, known)
        lines += ["trail %d %d %s %s %s %d" % ((x, z, self.named(b, known)) + way) for (x, z), (b, way) in sorted(self.trail.items())]
        lines += ["clear %d %d %d" % v for v in self.views]
        lines += ["mob %s %.2f %.2f %d %s %.0f %s" % m for m in self.mobs]
        for name, pad, eye, target, fov, time in self.shots:
            lines.append("shot %s_%s %s %.2f %.2f %.2f %.2f %.2f %.2f %d %d" % ((self.name, name, pad) + tuple(eye) + tuple(target) + (fov, time)))
        path.write_text("\n".join(l.rstrip() for l in lines) + "\n")
        woods, furniture = audit(lines)
        self.wrong += ["it also has the wood %s: %s" % each for each in woods.items() if self.wood == self.name != each[0]]
        for wood, kinds in woods.items():
            print("%s: %d blocks of %s: %s" % (self.name, sum(kinds.values()), wood, ", ".join("%s %d" % k for k in sorted(kinds.items()))))
        print("%s: furniture without a choice of wood: %s" % (self.name, ", ".join("%s %d" % k for k in sorted(furniture.items()))))
        print("%s: %s" % (self.name, ", ".join("%s %d blocks, top %d" % (n, len(b), max(p[1] for p in b)) for n, b in self.pads.items())))
        return ["%s: %s" % (self.name, w) for w in sorted(set(self.wrong))]

    def listed(self, blocks, known):
        for (x, y, z), block in sorted(blocks.items(), key=lambda e: (e[0][1], e[0])):
            yield "b %d %d %d %s" % (x, y, z, self.named(block, known))

    def named(self, block, known):
        block = re.sub(r"\b(stripped_)?wood_", lambda m: (m[1] or "") + self.wood + "_", block).replace("frame=wood", "frame=" + self.wood)
        bare = name = re.split(r"[\[{]", block)[0]
        if re.search("item_frame|armor_stand|display", bare):
            self.wrong.append("decoration that is an entity: " + bare)
        if ":" not in name:
            name = ("wildycraft:" if name in OWN or "wildycraft:" + name in known["26.1.2"] else "minecraft:") + name
        if bare not in OWN:
            if name not in known["26.1.2"]:
                self.wrong.append("26.1.2 has no block " + name)
            if name.replace("iron_chain", "chain").replace("short_grass", "grass") not in known["1.20.1"]:
                self.wrong.append("1.20.1 has no block " + name)
        return name + block[len(bare):].replace(" ", "")


WOODS = ("dark_oak", "pale_oak", "oak", "spruce", "birch", "jungle", "acacia", "mangrove", "cherry", "bamboo", "crimson", "warped",
         "yew", "willow", "maple", "magic", "palm", "bleached", "charred")
# Furniture that only exists in one look, whatever wood it is made of.
FURNITURE = ("barrel", "bookshelf", "cartography_table", "chest", "composter", "crafting_table", "fletching_table", "ladder", "lectern", "loom",
             "smithing_table", "campfire", "smoker", "bell", "grindstone")


def audit(lines):
    """Counts the wooden blocks of a list by wood and kind, and the furniture that has no choice of wood."""
    woods, furniture = {}, {}
    for line in lines:
        name = next((w for w in line.split() if ":" in w), "").split("[")[0].split("{")[0].split(":")[-1]
        bare = name.removeprefix("stripped_").removeprefix("potted_")
        wood = next((w for w in WOODS if bare.startswith(w + "_")), None)
        kind = bare[len(wood) + 1:] if wood else name
        if name == "village_timbered_plaster":
            wood, kind = re.search(r"frame=(\w+)", line)[1], "timbered_plaster"
        if wood:
            kinds = woods.setdefault(wood, {})
            kinds[kind] = kinds.get(kind, 0) + 1
        elif name in FURNITURE or name.endswith("_bed"):
            furniture[name] = furniture.get(name, 0) + 1
    return woods, furniture


def known_blocks():
    ours = {"wildycraft:" + p.stem for p in (ROOT / "common/src/main/resources/assets/wildycraft/blockstates").glob("*.json")}
    known = {}
    for version in ("26.1.2", "1.20.1"):
        with zipfile.ZipFile(CACHE / version / "minecraft-client.jar") as jar:
            known[version] = ours | {"minecraft:" + Path(n).stem for n in jar.namelist() if n.startswith("assets/minecraft/blockstates/")}
    return known


def loose(blocks):
    """Blocks that hang on nothing: those with no way through touching blocks to the ground."""
    todo = [p for p in blocks if p[1] <= 1]
    seen = set(todo)
    faces = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
    edges = [(dx, dy, dz) for dx, dz in WAYS.values() for dy in (1, -1)]
    while todo:
        x, y, z = todo.pop()
        for d in faces + edges:
            p = (x + d[0], y + d[1], z + d[2])
            # Only the steps of a roof may meet at their edges.
            if d in edges and "_stairs" not in blocks.get(p, ""):
                continue
            if p in blocks and blocks[p] != AIR and p not in seen:
                seen.add(p)
                todo.append(p)
    return sorted(set(blocks) - seen)


def turned(state):
    """The properties of a block after a quarter turn to the right."""
    cut = state.find("{")
    props, data = (state, "") if cut < 0 else (state[:cut], state[cut:])
    props = re.sub(r"facing=(\w+)", lambda m: "facing=" + RIGHT.get(m[1], m[1]), props)
    props = re.sub(r"axis=([xz])\b", lambda m: "axis=" + ("z" if m[1] == "x" else "x"), props)
    props = re.sub(r"rotation=(\d+)", lambda m: "rotation=%d" % ((int(m[1]) + 4) % 16), props)
    props = re.sub(r"\b(east|north|west|south)=", lambda m: RIGHT[m[1]] + "=", props)
    return props + data
