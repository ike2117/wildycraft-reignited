"""What the designs have in common: the ground plan, cameras, shapes, props, checks, and writing the lists of blocks.

A building is drawn with its front to the south (+z) around its own middle, and turned towards its lane when it is placed.
y 0 is the ground's top block, so one stands at y 1.

Everything wooden is drawn as "wood_planks", "stripped_wood_log" and so on: a village has one wood, whose name is filled in as its list is
written. That is also where a block of any other wood is an error.
"""
import math
import random
import re
import zipfile
from functools import lru_cache
from pathlib import Path

from blocks import NAMES as OWN

ROOT = Path(__file__).resolve().parents[2]
CACHE = Path.home() / ".gradle/caches/fabric-loom"
SITE = (390, -858)
AIR = "minecraft:air"
WAYS = {"east": (1, 0), "south": (0, 1), "west": (-1, 0), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
RIGHT = {"south": "west", "west": "north", "north": "east", "east": "south"}
TURNS = {"south": 0, "west": 1, "north": 2, "east": 3}
DAY, DUSK = 4000, 12700

# The ground plan: the level ground of each building, its middle, and where its front looks.
PADS = {
    "square": ((-9, -9, 9, 9), (0, 0), "south"),
    "sanctuary": ((-10, -34, 10, -10), (0, -22), "south"),
    "house_trade": ((6, 12, 20, 26), (13, 19), "west"),
    "house_small": ((-18, 12, -6, 24), (-12, 18), "east"),
}

# Kept free on the square, beside the lane to the east: 3x3 where the optional mod Waystones could later put its village waystone.
WAYSTONE = [(x, z) for x in (6, 7, 8) for z in (-4, -3, -2)]

# name, pad whose floor heights count from, eye, target, field of view, time of day
SHOTS = (
    ("1_overview", "square", (-31, 26, 41), (1, 5, -5), 52, DAY),
    ("2_street", "square", (1.5, 4.2, 36), (-0.5, 8.5, -18), 60, DAY),
    ("3_square", "square", (-1.5, 5.0, 14.5), (0.8, 5.4, -4), 74, DAY),
    ("4_sanctuary_ext", "sanctuary", (14.5, 8, -2), (-1.2, 11.5, -21), 64, DAY),
    ("5_sanctuary_int", "sanctuary", (0.5, 3.8, -16.6), (0.5, 5.4, -31), 80, DAY),
    ("6_houses", "house_trade", (-3, 4.6, 29.5), (11.5, 6.4, 18), 70, DAY),
    ("7_dusk", "square", (-14, 7.0, 9.5), (2.0, 7.5, -14), 74, DUSK),
    ("8_small_house", "house_small", (3.5, 4.6, 27.5), (-12, 4.6, 17), 70, DAY),
)


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


# The full block, stairs and slab of each kind. Calcite has none of its own, and smooth quartz is as white.
KINDS = {"wood": ("wood_planks", "wood", "wood"), "mud_brick": ("mud_bricks", "mud_brick", "mud_brick"),
         "packed_mud": ("packed_mud", "mud_brick", "mud_brick"), "calcite": ("calcite", "smooth_quartz", "smooth_quartz"),
         "prismarine_brick": ("prismarine_bricks", "prismarine_brick", "prismarine_brick")}
TEAL, WEATHERED = "waxed_oxidized_cut_copper", "waxed_weathered_cut_copper"


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (KINDS.get(kind, (0, kind))[1], facing, half)


def slab(kind, half="bottom"):
    return "%s_slab[type=%s]" % (KINDS.get(kind, (0, 0, kind))[2], half)


def full(kind):
    """The whole block of a kind of stairs."""
    return KINDS.get(kind, (kind,))[0]


def log(axis="y", kind="stripped_wood_log"):
    return "%s[axis=%s]" % (kind, axis)


def trap(facing, half="top", opened=False, kind="wood"):
    return "%s_trapdoor[facing=%s,half=%s,open=%s]" % (kind, facing, half, str(opened).lower())


def star(axis="x"):
    return "desert_proto_star_window[axis=%s]" % axis


def screen(out):
    """A pierced panel in an opening, flush with the face that looks `out`: a trapdoor that stands open."""
    return trap(BACK[out], "bottom", True)


LANTERN = "lantern[hanging=false]"
HUNG = "lantern[hanging=true]"
ROD = "lightning_rod[facing=up]"


# ---- Shapes ----
# A cell is cut into eight parts, and takes the block that fills most nearly the same ones.

PARTS = [(i, j, k) for i in (0, 1) for j in (0, 1) for k in (0, 1)]


def fillings():
    yield "full", frozenset(PARTS)
    yield "slab bottom", frozenset(p for p in PARTS if p[1] == 0)
    yield "slab top", frozenset(p for p in PARTS if p[1] == 1)
    for way, (dx, dz) in WAYS.items():
        side = {p for p in PARTS if (p[0] == (dx > 0) if dx else p[2] == (dz > 0))}
        yield "stairs %s bottom" % way, frozenset(side | {p for p in PARTS if p[1] == 0})
        yield "stairs %s top" % way, frozenset(side | {p for p in PARTS if p[1] == 1})


FILLINGS = list(fillings())


@lru_cache(None)
def nearest(parts):
    if len(parts) < 3:
        return None
    return min(FILLINGS, key=lambda f: (len(f[1] ^ parts), -len(f[1])))[0]


def parts_of(x, y, z, inside):
    """The parts of a cell that lie inside. A cell reaches from x - 0.5 to x + 0.5, and from y to y + 1."""
    return frozenset(p for p in PARTS if inside(x - 0.25 + p[0] * 0.5, y + 0.25 + p[1] * 0.5, z - 0.25 + p[2] * 0.5))


def built_as(filling, kind):
    what = filling.split(" ")
    return full(kind) if what[0] == "full" else slab(kind, what[1]) if what[0] == "slab" else stairs(kind, what[1], what[2])


def along(points, t):
    """The value at t of a line through points."""
    if t <= points[0][0]:
        return points[0][1]
    for (a, u), (b, v) in zip(points, points[1:]):
        if t <= b:
            return u + (v - u) * (t - a) / (b - a)
    return -1


def arch(middle, half, spring, rise, foot=1, horse=0.0, power=2.0):
    """An opening as a test of (place along the wall, height). Pointed with a low power, and a horseshoe with `horse`."""
    def opening(u, v):
        u = abs(u - middle)
        if v < foot:
            return False
        if v <= spring:
            return u < half
        t = (v - spring) / rise
        return t < 1 and u < (half + horse * (1 if t < 0.5 else 0)) * (1 - t ** power) ** (1 / 1.6)
    return opening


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


def quarters(x, z, core):
    """The quarters of a cell, as (east, south), that touch a cell of `core` at a side or a corner."""
    return frozenset((i, j) for i in (0, 1) for j in (0, 1)
                     if core & {(x + 2 * i - 1, z), (x, z + 2 * j - 1), (x + 2 * i - 1, z + 2 * j - 1)})


def high_side(way):
    dx, dz = WAYS[way]
    return frozenset((i, j) for i in (0, 1) for j in (0, 1) if (i == (dx > 0) if dx else j == (dz > 0)))


def stair_quarters(p, ways):
    """The high quarters of a stair among others of the same half, by the game's own rule for corners."""
    way, (dx, dz) = ways[p], WAYS[ways[p]]
    near = {side: ways.get((p[0] + sx, p[1] + sz)) for side, (sx, sz) in WAYS.items()}
    ahead, behind = near[way], near[BACK[way]]
    if ahead and ahead not in (way, BACK[way]) and near[BACK[ahead]] != way:
        return high_side(way) & high_side(ahead)
    if behind and behind not in (way, BACK[way]) and near[behind] != way:
        return high_side(way) | high_side(behind)
    return high_side(way)


def ring_of_stairs(ring, core):
    """Which way each stair of a ring faces, so that the game joins them into an unbroken step around `core`. Where the ring has no stair
    that would make an inner corner, a straight one is left. Also gives the places where nothing fits."""
    order = ("east", "west", "south", "north")
    wish = {p: quarters(p[0], p[1], core) for p in ring}
    ways = {p: max(order, key=lambda w: len(high_side(w) & wish[p])) for p in sorted(ring)}
    for _ in range(4):
        for p in sorted(ring):
            around = [p] + [q for q in ((p[0] + dx, p[1] + dz) for dx, dz in WAYS.values()) if q in ring]
            ways[p] = min(order, key=lambda w: sum(len(stair_quarters(q, {**ways, p: w}) ^ wish[q]) for q in around))
    return ways, sorted(p for p in ring if not (stair_quarters(p, ways) <= wish[p] and len(wish[p]) - len(stair_quarters(p, ways)) <= (len(wish[p]) == 3)))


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

    def shape(self, xs, ys, zs, inside, kind, put=False, plain=None):
        """Fills a shape, given as a test of a place. kind: of stairs, or what gives one for a cell. At the heights that are
        `plain`, such as those of upright walls, only whole blocks."""
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    parts = parts_of(x, y, z, inside)
                    filling = nearest(parts) if not (plain and plain(y)) else "full" if len(parts) > 3 else None
                    if filling and not (put and self.has(x, y, z)):
                        found = kind(x, y, z) if callable(kind) else kind
                        # A material may name a whole block that has no stairs, with what to use beside it.
                        whole, rest = found if isinstance(found, tuple) else (full(found), found)
                        self.set(x, y, z, whole if filling == "full" else built_as(filling, rest))

    def cut(self, xs, ys, zs, hole, kind):
        """Takes a shape away from what is there. Blocks that it only touches become stairs and slabs of a kind."""
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    if not self.has(x, y, z):
                        continue
                    left = frozenset(PARTS) - parts_of(x, y, z, hole)
                    if len(left) == 8:
                        continue
                    filling = nearest(left)
                    if filling is None:
                        self.drop(x, y, z)
                    elif filling != "full":
                        self.set(x, y, z, built_as(filling, kind))

    def arch(self, side, at, ys, opening, kind, wide, deep=0):
        """Cuts an arch through a wall. side x: the wall runs along x and lies at z = at..at + deep."""
        depth = (at, at + deep) if deep else at
        if side == "x":
            self.cut(wide, ys, depth, lambda x, y, z: opening(x, y), kind)
        else:
            self.cut(depth, ys, wide, lambda x, y, z: opening(z, y), kind)

    def dome(self, cx, cz, y, profile, kind, thick=1.35, ribs=0, swell=0.0, solid=None, upright=0):
        """A dome whose radius at each height above y is a line through `profile`. ribs: how many there are, each standing out by `swell`.
        kind(rib, x, y, z) for the cells between (0) and on (1) the ribs. Above `solid` it is not hollow. Its lowest
        `upright` layers are a plain wall."""
        high = profile[-1][0]
        most = math.ceil(max(r for _, r in profile) + swell) + 1

        def on(x, z):
            return 1 if ribs and math.cos(ribs * math.atan2(z - cz, x - cx)) > 0.1 else 0

        def inside(x, yy, z):
            t, away = yy - y, math.hypot(x - cx, z - cz)
            r = along(profile, t) + (swell if on(x, z) else 0)
            if away > r:
                return False
            return away > r - thick or t > (high if solid is None else solid) or along(profile, t + thick) < away
        self.shape((math.floor(cx) - most, math.ceil(cx) + most), (y, y + math.ceil(high)), (math.floor(cz) - most, math.ceil(cz) + most), inside,
                   lambda x, yy, z: kind(on(x, z), x, yy, z) if callable(kind) else kind,
                   plain=lambda yy: yy < y + upright)

    def round_dome(self, cx, cz, y, layers, kind):
        """A smooth hollow dome of whole rings, from y up. layers: (radius of its whole blocks, what goes around them). Around them go
        "stairs" that step in, stairs "under" a bulge, a "slab", or nothing, always one block wide: a radius that changes by less
        than a block leaves single blocks standing out. kind(x, z) gives the copper of a column."""
        def disc(r):
            most = math.ceil(r) + 1
            return {(x, z) for x in range(math.floor(cx) - most, math.ceil(cx) + most + 1)
                    for z in range(math.floor(cz) - most, math.ceil(cz) + most + 1) if math.hypot(x - cx, z - cz) <= r}
        cores = [disc(r) for r, _ in layers] + [set()]
        for i, (r, edge) in enumerate(layers):
            core, ring = cores[i], disc(r + 1) - cores[i] if edge else set()
            for x, z in core:
                beside = {(x + dx, z + dz) for dx, dz in WAYS.values()}
                hidden = (x, z) in cores[i + 1] and beside <= core and beside & cores[i + 1]
                if hidden:
                    self.drop(x, y + i, z)
                else:
                    self.set(x, y + i, z, full(kind(x, z)))
            if edge == "slab":
                for x, z in ring:
                    self.set(x, y + i, z, slab(kind(x, z)))
            elif edge:
                ways, odd = ring_of_stairs(ring, core)
                if odd:
                    raise ValueError("the stairs at %s of a dome do not join" % odd)
                for (x, z), way in ways.items():
                    self.set(x, y + i, z, stairs(kind(x, z), way, "top" if edge == "under" else "bottom"))

    def cloth(self, xs, y, zs, colours, across="x", posts=(), lamp=None, hem=None):
        """Carpets on a lattice of wood at y, in stripes, on posts. lamp: where a lantern hangs below. hem: a last row that hangs lower."""
        for x in span(xs):
            for z in span(zs):
                colour = colours[(x if across == "x" else z) % len(colours)]
                self.put(x, y, z, "wood_planks" if (x, z) == lamp else trap("south"))
                self.put(x, y + 1, z, colour + "_carpet")
        for x, z in hem or ():
            self.set(x, y - 1, z, colours[(x if across == "x" else z) % len(colours)] + "_wool")
        if lamp:
            self.set(lamp[0], y - 1, lamp[1], HUNG)
        for x, z in posts:
            self.fill(x, (1, y - 1), z, "wood_fence", put=True)

    def ground(self, cells, block):
        for x, z in cells:
            self.set(x, 0, z, block)

    def shell(self, xs, zs, ys, mat, corner=None):
        """The four walls of a storey."""
        for x in span(xs):
            for z in span(zs):
                if x in xs or z in zs:
                    for y in span(ys):
                        self.set(x, y, z, corner if corner and x in xs and z in zs else mat)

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

    def sandstone(self, x, y, z):
        """Walls of blocks, worn in patches and rougher towards the ground."""
        n = self.noise(x, y, z, 3.6)
        if n > 0.64:
            return "sandstone"
        if n < 0.34:
            return self.pick(("cut_sandstone", 4), ("smooth_sandstone", 1))
        return self.pick(("smooth_sandstone", 12), ("sandstone", 1))

    def lime(self, x, y, z):
        """Limewash, which has come off in a few places."""
        return self.pick(("smooth_sandstone", 3), ("sandstone", 1)) if self.noise(x, y, z, 2.4, 4) > 0.79 else "smooth_quartz"

    def mud(self, x, y, z):
        """Earth, with bricks showing where it has worn."""
        n = self.noise(x, y, z, 3.0, 6)
        return "mud_bricks" if n > 0.66 or y < 0.8 + 1.6 * self.noise(x, y, z, 2.4, 2) else "packed_mud"

    # ---- Things ----

    def banner(self, x, y, z, facing, base="blue", patterns=(("rhombus", "white"), ("border", "yellow"))):
        self.set(x, y, z, "%s_wall_banner[facing=%s]{patterns:[%s]}" % (base, facing, ",".join(
            '{pattern:"minecraft:%s",color:"%s"}' % each for each in patterns)))

    def lantern(self, x, y, z, links=0, what="lantern[hanging=true]"):
        """Hangs something on `links` links, the uppermost of them at y."""
        for i in range(links):
            self.set(x, y - i, z, "iron_chain[axis=y]")
        self.set(x, y - links, z, what)

    def door(self, x, y, z, inwards, kind="wood", hinge="left"):
        for half, up in (("lower", 0), ("upper", 1)):
            self.set(x, y + up, z, "%s_door[facing=%s,half=%s,hinge=%s]" % (kind, inwards, half, hinge))

    def bed(self, x, y, z, facing, color="blue"):
        """x, z is the foot, and `facing` where the head is."""
        dx, dz = WAYS[facing]
        self.set(x, y, z, "%s_bed[facing=%s,part=foot]" % (color, facing))
        self.set(x + dx, y, z + dz, "%s_bed[facing=%s,part=head]" % (color, facing))

    def tip(self, x, y, z, *things):
        """Puts things on whatever is highest here from y up, which gets a whole top."""
        while self.has(x, y, z):
            y += 1
        below = self.blocks[(x, y - 1, z)]
        found = re.match(r"(.*)_(stairs|slab)\[", below)
        if found:
            self.set(x, y - 1, z, next((k[0] for k in KINDS.values() if k[2] == found[1]), found[1]))
        for i, thing in enumerate(things):
            self.set(x, y + i, z, thing)

    def pots(self, *places):
        for x, y, z, thing in places:
            self.put(x, y, z, {"pot": "decorated_pot[facing=south]", "cactus": "potted_cactus", "bush": "potted_dead_bush"}.get(thing, thing))

    def palm(self, x, z, high=6):
        """A date palm whose fronds arch out and hang."""
        self.fill(x, (1, high), z, "wood_log[axis=y]")
        leaf = "wood_leaves[persistent=true]"
        self.set(x, high + 1, z, leaf)
        for dx, dz in WAYS.values():
            for step, up in ((1, 1), (2, 1), (3, 1), (3, 0), (4, 0), (4, -1)):
                self.put(x + dx * step, high + up, z + dz * step, leaf)
            sx, sz = dx or 1, dz or dx
            if dz:
                sx = -dz
            for ox, oz, up in ((1, 1, 1), (2, 1, 0), (2, 2, 0), (2, 2, -1)):
                self.put(x + sx * ox, high + up, z + sz * oz, leaf)


class Village:
    def __init__(self, name, wood, ground):
        self.ground = ground
        self.name, self.wood, self.pads, self.props, self.trail, self.mobs, self.views, self.shots = name, wood, {}, [], {}, [], [], []
        self.wrong = []
        self.plan = PADS

    def place(self, pad, building, check=True):
        """Turns a building towards its lane and puts it on its ground."""
        (x0, z0, x1, z1), (cx, cz), front = self.plan[pad]
        placed = {}
        for (x, y, z), block in building.blocks.items():
            for _ in range(TURNS[front]):
                x, z, block = -z, x, turned(block)
            placed[(cx + x, y, cz + z)] = block
        out = sorted(p for p in placed if not (x0 <= p[0] <= x1 and z0 <= p[2] <= z1))
        if out:
            self.wrong.append("%s: %d blocks beyond its ground, such as %s" % (pad, len(out), out[:3]))
        if not check:
            self.pads[pad] = placed
            return
        if not any("wood_" in b for b in placed.values()):
            self.wrong.append("%s has no wood" % pad)
        self.wrong += ["%s: loose %s at %s of the village" % (pad, placed[p], p) for p in loose(placed)]
        from walk import check_walk
        self.wrong += ["%s: %s" % (pad, w) for w in check_walk(placed, (x0, z0, x1, z1))]
        if pad == "square":
            self.wrong += ["%s stands on the waystone's place at %s" % (b, p) for p, b in placed.items() if p[1] > 0 and (p[0], p[2]) in WAYSTONE]
        self.pads[pad] = placed

    def write(self, path, known):
        lines = ["site %d %d" % SITE, "ground " + " ".join("minecraft:" + g for g in self.ground)]
        for name, blocks in self.pads.items():
            lines.append("pad %s %d %d %d %d" % ((name,) + self.plan[name][0]))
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
        self.wrong += ["it also has the wood %s: %s" % each for each in woods.items() if self.wood and self.wood != each[0]]
        for wood, kinds in woods.items():
            print("%s: %d blocks of %s: %s" % (self.name, sum(kinds.values()), wood, ", ".join("%s %d" % k for k in sorted(kinds.items()))))
        print("%s: furniture without a choice of wood: %s" % (self.name, ", ".join("%s %d" % k for k in sorted(furniture.items()))))
        print("%s: %s" % (self.name, ", ".join("%s %d blocks, top %d" % (n, len(b), max(p[1] for p in b)) for n, b in self.pads.items())))
        return ["%s: %s" % (self.name, w) for w in sorted(set(self.wrong))]

    def listed(self, blocks, known):
        for (x, y, z), block in sorted(blocks.items(), key=lambda e: (e[0][1], e[0])):
            yield "b %d %d %d %s" % (x, y, z, self.named(block, known))

    def named(self, block, known):
        block = re.sub(r"\b(stripped_)?wood_", lambda m: (m[1] or "") + self.wood + "_", block)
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
             "smithing_table", "campfire", "smoker", "bell", "grindstone", "trapped_chest")


def audit(lines):
    """Counts the wooden blocks of a list by wood and kind, and the furniture that has no choice of wood."""
    woods, furniture = {}, {}
    for line in lines:
        name = next((w for w in line.split() if ":" in w), "").split("[")[0].split("{")[0].split(":")[-1]
        bare = name.removeprefix("stripped_").removeprefix("potted_")
        wood = next((w for w in WOODS if bare.startswith(w + "_")), None)
        kind = bare[len(wood) + 1:] if wood else name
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
            # Only the steps of a roof and the fronds of a palm may meet at their edges.
            if d in edges and not re.search("_stairs|_leaves", blocks.get(p, "")):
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
