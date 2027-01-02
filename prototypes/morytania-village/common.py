"""The place, cameras, shapes, checks and the writing of the list of blocks. From prototypes/desert-village/common.py.

A building is drawn with its front to the south (+z) around its own middle, and turned towards the path when it is placed.
y 0 is the ground's top block, so one stands at y 1. All wood is Morytania's own willow: a block of any other wood is an error.
"""
import math
import random
import re
import zipfile
from pathlib import Path

from blocks import NAME as BOARDS, NAMES as OWN

ROOT = Path(__file__).resolve().parents[2]
CACHE = Path.home() / ".gradle/caches/fabric-loom"
SITE = (-1612, 1300)
# Half the width and depth of the level ground, and within how many blocks it goes over into the land.
AREA = (42, 38, 8)
WAYS = {"east": (1, 0), "south": (0, 1), "west": (-1, 0), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
RIGHT = {"south": "west", "west": "north", "north": "east", "east": "south"}
TURNS = {"south": 0, "west": 1, "north": 2, "east": 3}
DAY, DUSK = 6000, 12900

# Each building's ground, its middle, and where its front looks.
PADS = {
    "tavern": ((-27, -23, 0, -6), (-14, -15), "south"),
    "shop": ((11, -4, 31, 16), (18, 6), "west"),
}
# Kept free and level on the green, beside the path: 3x3 where the optional mod Waystones could later put its village waystone.
WAYSTONE = [(x, z) for x in (-4, -3, -2) for z in (0, 1, 2)]

# name, eye, target, field of view, time of day
SHOTS = (
    ("1_overview", (-2, 20, 26), (3.5, 1, -4), 72, DAY),
    ("2_path", (5.5, 4.2, 18), (1, 4.6, -8), 76, DAY),
    ("3_green", (9, 9, 15), (-7, 2.5, -8), 70, DAY),
    ("4_tavern", (-8, 11, 11), (-14, 5, -13), 64, DAY),
    ("5_shop", (5, 8, 23), (19.5, 4.6, 6.5), 58, DAY),
    ("6_stilts", (13.5, 2.8, 20), (21.5, 3.6, 10), 72, DAY),
    ("7_back", (38, 13, 13), (21, 5, 5), 60, DAY),
    ("8_shop_inside", (17.2, 6.7, 11.2), (25, 4.2, 3), 80, DAY),
    ("9_tavern_inside", (-14, 5.5, -14.6), (-5, 3.8, -17.4), 80, DAY),
    ("10_dusk", (5.5, 4.4, 18), (0.5, 5, -8), 76, DUSK),
    ("11_tavern_tree", (-14, 5.5, 13), (-19.5, 5.2, 1), 54, DAY),
    ("12_shop_tree", (23, 5.5, 31), (25, 5.6, 19), 54, DAY),
    ("13_shop_wall", (18.5, 5.6, 20.5), (20, 4.8, 13), 50, DAY),
    ("14_tavern_wall", (-7, 7.5, 0), (-8, 6.6, -9), 54, DAY),
)
# Which pictures go beside each other: a name, and for each its label and file. Those of the real town may name a part as @x,y,width,height.
COMPARE = {
    "overview": (("B: only blocks that exist already", "b_1_overview"), ("Canifis in RuneScape", "canifis_overview")),
    "path": (("Before", "round2_2_path"), ("After", "b_2_path")),
}

FREE_KINDS = {"willow": ("willow_planks", "willow"), "deepslate_tile": ("deepslate_tiles", "deepslate_tile"),
              "deepslate_brick": ("deepslate_bricks", "deepslate_brick")}


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def full(kind):
    return FREE_KINDS.get(kind, (kind,))[0]


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def slab(kind, half="bottom"):
    return "%s_slab[type=%s]" % (kind, half)


def log(axis="y"):
    return "willow_log[axis=%s]" % axis


def trap(facing, half="bottom", opened=True):
    return "willow_trapdoor[facing=%s,half=%s,open=%s]" % (facing, half, str(opened).lower())


STANDING, HUNG = "lantern[hanging=false]", "lantern[hanging=true]"
AROUND = [(dx, dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1) if dx or dz]


# ---- Floor plans, as sets of cells ----

def cut_rect(x0, z0, x1, z1, nw=0, ne=0, sw=0, se=0):
    """A rectangle with its corners cut off at 45 degrees."""
    return {(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)
            if x - x0 + z - z0 >= nw and x1 - x + z - z0 >= ne and x - x0 + z1 - z >= sw and x1 - x + z1 - z >= se}


def rim(cells):
    """The outermost cells, joined at their sides also where the edge runs at 45 degrees."""
    return {(x, z) for x, z in cells if any((x + dx, z + dz) not in cells for dx, dz in AROUND)}


def grown(cells):
    return cells | {(x + dx, z + dz) for x, z in cells for dx, dz in AROUND}


# ---- Stairs around a shape, joined by the game's own rule for corners ----

def quarters(x, z, core):
    """The quarters of a cell, as (east, south), that touch a cell of `core` at a side or a corner."""
    return frozenset((i, j) for i in (0, 1) for j in (0, 1)
                     if core & {(x + 2 * i - 1, z), (x, z + 2 * j - 1), (x + 2 * i - 1, z + 2 * j - 1)})


def high_side(way):
    dx, dz = WAYS[way]
    return frozenset((i, j) for i in (0, 1) for j in (0, 1) if (i == (dx > 0) if dx else j == (dz > 0)))


def stair_quarters(p, ways):
    """The high quarters of a stair among others of the same half."""
    way, (dx, dz) = ways[p], WAYS[ways[p]]
    near = {side: ways.get((p[0] + sx, p[1] + sz)) for side, (sx, sz) in WAYS.items()}
    ahead, behind = near[way], near[BACK[way]]
    if ahead and ahead not in (way, BACK[way]) and near[BACK[ahead]] != way:
        return high_side(way) & high_side(ahead)
    if behind and behind not in (way, BACK[way]) and near[behind] != way:
        return high_side(way) | high_side(behind)
    return high_side(way)


def ring_of_stairs(ring, core):
    """Which way each stair of a ring faces, so that the game joins them into an unbroken step around `core`."""
    order = ("east", "west", "south", "north")
    wish = {p: quarters(p[0], p[1], core) for p in ring}
    ways = {p: max(order, key=lambda w: len(high_side(w) & wish[p])) for p in sorted(ring)}
    for _ in range(4):
        for p in sorted(ring):
            around = [p] + [q for q in ((p[0] + dx, p[1] + dz) for dx, dz in WAYS.values()) if q in ring]
            ways[p] = min(order, key=lambda w: sum(len(stair_quarters(q, {**ways, p: w}) ^ wish[q]) for q in around))
    return ways


def noise(x, z, size, seed):
    """Smooth noise from 0 to 1."""
    def at(i, j):
        return random.Random((i * 73856093) ^ (j * 19349663) ^ (seed * 7919)).random()
    px, pz = x / size, z / size
    i, j = math.floor(px), math.floor(pz)
    u, v = (t * t * (3 - 2 * t) for t in (px - i, pz - j))
    return (at(i, j) * (1 - u) + at(i + 1, j) * u) * (1 - v) + (at(i, j + 1) * (1 - u) + at(i + 1, j + 1) * u) * v


class Blocks:
    """A set of blocks to draw in."""

    def __init__(self, seed):
        self.blocks, self.r, self.seed = {}, random.Random(seed), seed

    def set(self, x, y, z, block):
        self.blocks[(x, y, z)] = block

    def put(self, x, y, z, block):
        """Only where nothing is yet."""
        self.blocks.setdefault((x, y, z), block)

    def drop(self, x, y, z):
        self.blocks.pop((x, y, z), None)

    def has(self, x, y, z):
        return (x, y, z) in self.blocks

    def fill(self, xs, ys, zs, block):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    self.set(x, y, z, block)

    def door(self, x, y, z, inwards, hinge="left", opened=False):
        for half, up in (("lower", 0), ("upper", 1)):
            self.set(x, y + up, z, "willow_door[facing=%s,half=%s,hinge=%s,open=%s]" % (inwards, half, hinge, str(opened).lower()))

    def bed(self, x, y, z, facing, color):
        """x, z is the foot, and `facing` where the head is."""
        dx, dz = WAYS[facing]
        self.set(x, y, z, "%s_bed[facing=%s,part=foot]" % (color, facing))
        self.set(x + dx, y, z + dz, "%s_bed[facing=%s,part=head]" % (color, facing))


class Village:
    def __init__(self, name):
        self.name, self.ground, self.pads, self.props, self.mobs, self.wrong = name, {}, {}, {}, [], []

    def place(self, pad, building):
        """Turns a building towards the path and puts it on its ground."""
        from walk import check_walk
        area, (cx, cz), front = PADS[pad]
        placed = {}
        for (x, y, z), block in building.blocks.items():
            for _ in range(TURNS[front]):
                x, z, block = -z, x, turned(block)
            placed[(cx + x, y, cz + z)] = block
        out = sorted(p for p in placed if not (area[0] <= p[0] <= area[2] and area[1] <= p[2] <= area[3]))
        if out:
            self.wrong.append("%s: %d blocks beyond its ground, such as %s" % (pad, len(out), out[:3]))
        self.wrong += ["%s: loose %s at %s" % (pad, placed[p], p) for p in loose(placed)]
        self.wrong += ["%s: %s" % (pad, w) for w in check_walk(placed, area)]
        self.pads[pad] = placed

    def all(self):
        found = dict(self.ground)
        for blocks in [self.props] + list(self.pads.values()):
            found.update(blocks)
        return found

    def check(self):
        everything = self.all()
        for (x, y, z), block in everything.items():
            if y > 0 and (x, z) in WAYSTONE:
                self.wrong.append("%s stands on the waystone's place at %s" % (block, (x, y, z)))
            if block == "sugar_cane" and everything.get((x, y - 1, z)) != "sugar_cane" \
                    and not any(everything.get((x + dx, y - 1, z + dz), "").startswith("water") for dx, dz in WAYS.values()):
                self.wrong.append("dry reeds at %s" % ((x, y, z),))
            if block.endswith("concrete_powder") and (everything.get((x, y - 1, z), "").startswith("water")
                                                      or any(everything.get((x + dx, y, z + dz), "").startswith("water") for dx, dz in WAYS.values())):
                self.wrong.append("the powder of the path hardens or falls at %s" % ((x, y, z),))
        lost = [p for p in loose(everything)]
        self.wrong += ["loose %s at %s" % (everything[p], p) for p in lost]
        for p in self.props:
            if any(p in blocks for blocks in self.pads.values()):
                self.wrong.append("a prop and a building are both at %s" % (p,))

    def write(self, path, known):
        self.check()
        lines = ["site %d %d" % SITE, "area %d %d %d" % AREA]
        lines += ["b %d %d %d %s" % (p + (self.named(b, known),)) for p, b in sorted(self.all().items(), key=lambda e: (e[0][1], e[0]))]
        lines += ["mob %s %.2f %.2f %.2f %d %s" % m for m in self.mobs]
        for name, eye, target, fov, time in SHOTS:
            lines.append("shot %s_%s %.2f %.2f %.2f %.2f %.2f %.2f %d %d" % ((self.name, name) + eye + target + (fov, time)))
            lines += ["clear %d %d %d" % (round(eye[0] + (target[0] - eye[0]) * i / 6), round(eye[2] + (target[2] - eye[2]) * i / 6), 6)
                      for i in range(-1, 5)]
        path.write_text("\n".join(l.rstrip() for l in lines) + "\n")
        woods, furniture = audit(lines)
        self.wrong += ["it also has the wood %s: %s" % each for each in woods.items() if each[0] != "willow"]
        for wood, kinds in woods.items():
            print("%d blocks of %s: %s" % (sum(kinds.values()), wood, ", ".join("%s %d" % k for k in sorted(kinds.items()))))
        print("of the boards made for this sample: %d" % sum(BOARDS in l for l in lines))
        print("furniture without a choice of wood: " + ", ".join("%s %d" % k for k in sorted(furniture.items())))
        for name, blocks in self.pads.items():
            xs, ys, zs = zip(*blocks)
            print("%s: %d blocks, %dx%d, top %d" % (name, len(blocks), max(xs) - min(xs) + 1, max(zs) - min(zs) + 1, max(ys)))
        return sorted(set(self.wrong))

    def named(self, block, known):
        bare = name = re.split(r"[\[{]", block)[0]
        if re.search("item_frame|armor_stand|display", bare):
            self.wrong.append("decoration that is an entity: " + bare)
        name = ("wildycraft:" if bare in OWN or "wildycraft:" + name in known["26.1.2"] else "minecraft:") + name
        if bare in OWN:
            return name + block[len(bare):]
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
        if not line.startswith("b "):
            continue
        name = re.split(r"[\[{]", line.split()[4])[0].split(":")[-1]
        bare = name.removeprefix("stripped_").removeprefix("potted_")
        wood = next((w for w in WOODS if bare.startswith(w + "_")), None)
        if wood:
            kinds, kind = woods.setdefault(wood, {}), bare[len(wood) + 1:]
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
    todo = [p for p in blocks if p[1] <= 0]
    seen = set(todo)
    faces = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
    edges = [(dx, dy, dz) for dx, dz in WAYS.values() for dy in (1, -1)]
    while todo:
        x, y, z = todo.pop()
        for d in faces + edges:
            p = (x + d[0], y + d[1], z + d[2])
            # Only the steps of a roof or of a flight of stairs, and the limbs of a dead tree, may meet at their edges.
            if d in edges and not re.search("_stairs|willow_wood", blocks.get(p, "")):
                continue
            if p in blocks and p not in seen:
                seen.add(p)
                todo.append(p)
    return sorted(set(blocks) - seen)


def turned(state):
    """The properties of a block after a quarter turn to the right."""
    cut = state.find("{")
    props, data = (state, "") if cut < 0 else (state[:cut], state[cut:])
    props = re.sub(r"facing=(\w+)", lambda m: "facing=" + RIGHT.get(m[1], m[1]), props)
    props = re.sub(r"axis=([xz])\b", lambda m: "axis=" + ("z" if m[1] == "x" else "x"), props)
    return props + data
