"""What the buildings of Morytania's villages are drawn with, after Canifis in Old School RuneScape: houses on stilts with braces, panels of boards between dark
posts, plaster inside and low hipped roofs of slate. Then what stands around them: bare dead trees, green mushrooms and lamps. All of the wood is willow, as no
other tree grows there.

A house is a floor plan, which is a set of cells, and is drawn around it.
"""
import math

import village_drawing
from village_drawing import HUNG, LANTERN, WAYS, slab, stairs

BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
AROUND = [(dx, dz) for dx in (-1, 0, 1) for dz in (-1, 0, 1) if dx or dz]
# The path, which the game lets fall where nothing is below it, and hardens where it touches water. VillageGround in Java sees to both.
TRACK = "gray_concrete_powder"
EDGE = "mud"
PLASTER = "mushroom_stem"
SLATES = {"deepslate_brick": "deepslate_bricks", "cobbled_deepslate": "cobbled_deepslate"}
# The ring of a roof, counted from the eaves, from which on it is flat.
FLAT = 6
LAMP = "nether_brick_fence"


def log(axis="y"):
    return "willow_log[axis=%s]" % axis


def shutter(facing):
    return "willow_trapdoor[facing=%s,half=bottom,open=true]" % facing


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
    way = ways[p]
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


def distance(points, x, z):
    """From a place to a line along some points."""
    best = math.inf
    for (ax, az), (bx, bz) in zip(points, points[1:]):
        dx, dz = bx - ax, bz - az
        t = max(0, min(1, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz)))
        best = min(best, math.hypot(x - ax - t * dx, z - az - t * dz))
    return best


class Blocks(village_drawing.Blocks):
    """A set of blocks to draw in, with what stands in the villages of Morytania."""

    def path(self, x, y, z):
        """A lane. VillageGround in Java only knows this one block, and morytania_village.py adds the mud beside it."""
        return TRACK

    # ---- Ground ----

    def worn(self, *lines):
        """A winding path of even ground along some lines, each as (points, half its width), between edges of mud."""
        def way(x, z):
            return min(distance(points, x, z) - half for points, half in lines) + (self.noise(x, 0, z, 2.5, 3) - 0.5) * 1.1
        return way

    def soil(self, area, way, houses=frozenset(), grass=0.75):
        """Path, mud beside it and below what stands there, and grass with tufts in it. way(x, z): below 0 on the path. To be called last."""
        x0, z0, x1, z1 = area
        feet = {(x, z) for x, y, z in self.blocks if y in (0, 1)}
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if self.has(x, 0, z):
                    continue
                near = min((max(abs(x - a), abs(z - c)) for a, c in houses), default=99)
                off = way(x, z)
                damp = max(1 - off / 1.6, 1 - near / 1.8 if near else 1.4) + (self.noise(x, 0, z, 3.5, 5) - 0.5) * 1.4
                if off < 0 and near:
                    self.set(x, 0, z, TRACK)
                elif damp > 0.72 or not near:
                    self.set(x, 0, z, EDGE)
                elif (x, z) not in feet and x not in (x0, x1) and z not in (z0, z1):
                    self.tuft(x, z, grass)

    def tuft(self, x, z, share):
        if any(self.has(x, y, z) for y in (1, 2)):
            return
        tufts, dice = self.noise(x, 0, z, 4.5, 13), self.r.random()
        if tufts > 0.62 and dice < 0.16:
            self.set(x, 0, z, "grass_block")
            for half, y in (("lower", 1), ("upper", 2)):
                self.set(x, y, z, "tall_grass[half=%s]" % half)
        elif dice < (share if tufts > 0.5 else 0.2):
            self.set(x, 0, z, "grass_block")
            self.set(x, 1, z, "grass" if dice < 0.66 else "fern")

    # ---- What stands around ----

    def mushroom(self, x, z):
        self.set(x, 1, z, "sandstone_wall")
        self.set(x, 2, z, "green_terracotta")

    def lamp(self, x, z, arm, high=5):
        """A dark post with a lantern on an arm."""
        dx, dz = WAYS[arm]
        self.fill(x, (1, high), z, LAMP)
        self.set(x + dx, high, z + dz, LAMP)
        self.set(x + dx, high - 1, z + dz, HUNG)

    def bare_tree(self, x, z, *limbs):
        """A dead tree of bark. Its limbs are one block thick, climb corner to corner and keep a block of air between them, so they look slender."""
        for limb in limbs:
            for a, y, c in limb:
                self.set(x + a, y, z + c, "willow_wood[axis=y]")

    def claw_tree(self, x, z):
        """The crooked one in the middle of Canifis: it leans, and its limbs claw up and out."""
        self.bare_tree(
            x, z, ((0, 1, 0), (0, 2, 0), (0, 3, 0), (1, 4, 0), (1, 5, 0), (2, 6, 0), (3, 7, 0), (3, 8, 0), (4, 9, 0)),
            ((-1, 4, 0), (-2, 5, 0), (-3, 6, 0), (-3, 7, 0), (-4, 8, 0)), ((0, 6, 0), (0, 7, 0), (-1, 8, 0), (-1, 9, 0)),
            ((1, 6, -1), (1, 7, -2), (1, 8, -3)))

    def snag(self, x, z):
        """What is left of a small one, which reaches over to the east."""
        self.bare_tree(x, z, ((0, 1, 0), (0, 2, 0), (0, 3, 0), (1, 4, 0), (2, 5, 0)), ((-1, 4, 0), (-1, 5, 0)), ((0, 4, -1), (0, 5, -2)))

    def bell(self, x, z):
        """A small one in a plain frame."""
        for i in (0, 2):
            self.fill(x + i, (1, 2), z, "willow_fence")
        self.fill((x, x + 2), 3, z, log("x"))
        self.set(x + 1, 2, z, "bell[attachment=ceiling,facing=north]")

    def signpost(self, x, z):
        self.fill(x, (1, 4), z, "willow_fence")
        self.set(x - 1, 4, z, "willow_fence")
        self.set(x - 1, 3, z, "willow_hanging_sign[rotation=0,attached=true]")


class House:
    """What Canifis builds on a floor plan: stilts with braces, panels of boards between posts, and a low hipped roof. The panels show the dark bark behind them at
    their corners."""

    def __init__(self, seed, cells, floor):
        self.b, self.cells, self.wall = Blocks(seed), cells, rim(cells)
        self.lining = rim(cells - self.wall)
        self.inside = cells - self.wall - self.lining
        # The height of the floor's blocks, and where things stand on them.
        self.floor, self.stand = floor, floor + 1
        # The ground below the steps.
        self.trodden = set()

    def along(self, cell, ring=None):
        """The axis of a beam in the wall at a cell, or None at a corner and where the wall runs at 45 degrees."""
        (x, z), ring = cell, ring or self.wall
        ends = [(x - 1, z) in ring, (x + 1, z) in ring, (x, z - 1) in ring, (x, z + 1) in ring]
        return "x" if ends[0] and ends[1] and not (ends[2] or ends[3]) else "z" if ends[2] and ends[3] and not (ends[0] or ends[1]) else None

    def beams(self, y):
        """A timber around the house."""
        for cell in self.wall:
            axis = self.along(cell)
            self.b.set(cell[0], y, cell[1], log(axis) if axis else "willow_wood[axis=y]")

    def out(self, cell):
        """The side of a straight wall that looks away from the house."""
        return next(w for w, (dx, dz) in WAYS.items() if (cell[0] + dx, cell[1] + dz) not in self.cells)

    def bays(self, posts):
        """The cells between each two posts that stand next to each other in a straight wall."""
        for x, z in sorted(posts):
            for dx, dz in ((1, 0), (0, 1)):
                between, at = [], (x + dx, z + dz)
                while at in self.wall and at not in posts:
                    between.append(at)
                    at = (at[0] + dx, at[1] + dz)
                if between and at in posts and all(self.along(c) for c in between):
                    yield between, dx

    def stilts(self, posts, inner=()):
        """Posts from the ground up to the floor, with a brace on both sides of each below the timber that they carry. Stout ones, which go down to the ground of a
        slope, stand at the corners. Between them are slender ones, which the braces join and which stand on the mud."""
        unknown = sorted(set(posts) - self.wall)
        if unknown:
            raise ValueError("no wall for posts at %s" % unknown)
        top = self.floor - 1
        for x, z in [*posts, *inner]:
            slender = (x, z) in posts and self.along((x, z))
            self.b.fill(x, (1 if slender else 0, top), z, "willow_fence" if slender else log())
        for between, dx in self.bays(posts):
            back, on = ("west", "east") if dx else ("north", "south")
            self.b.set(between[0][0], top, between[0][1], stairs("willow", back, "top"))
            self.b.set(between[-1][0], top, between[-1][1], stairs("willow", on, "top"))

    def storey(self, posts, ys):
        """Boards between posts, and plaster behind them."""
        for x, z in self.wall:
            self.b.fill(x, ys, z, log() if (x, z) in posts else "willow_planks")
        for x, z in self.lining:
            self.b.fill(x, ys, z, PLASTER)
        for between, dx in self.bays(posts):
            self.braces(between, dx, ys)

    def braces(self, between, dx, ys):
        """Timbers across the four corners of a panel: a stair there leaves out the quarter beside the post, where the dark timber behind it shows."""
        if len(between) < 2:
            return
        ends, ways = [between[0], between[-1]], ("west", "east") if dx else ("north", "south")
        ox, oz = WAYS[self.out(between[0])]
        for (x, z), post in zip(ends, ways):
            for y, half in ((ys[1], "bottom"), (ys[0], "top")):
                self.b.set(x, y, z, stairs("willow", BACK[post], half))
                if (x - ox, z - oz) in self.lining:
                    self.b.set(x - ox, y, z - oz, "willow_wood[axis=y]")

    def planks(self, y, block="polished_deepslate"):
        """The floor of a storey."""
        for x, z in self.inside | self.lining:
            self.b.set(x, y, z, block)

    def plate(self, y):
        """A pale timber on top of the plaster."""
        for x, z in self.lining:
            self.b.set(x, y, z, "stripped_willow_log[axis=%s]" % (self.along((x, z), self.lining) or "y"))

    def rafters(self, posts, y):
        """The ends of the rafters that look out below the eaves, one between each two posts."""
        for between, dx in self.bays(posts):
            x, z = between[len(between) // 2]
            ox, oz = WAYS[self.out((x, z))]
            self.b.put(x + ox, y, z + oz, slab("willow", "top"))

    def raise_hall(self, posts, inner=()):
        """All of a house with one storey but for what is in its walls."""
        top = self.floor + 4
        self.stilts(posts, inner)
        self.beams(self.floor)
        self.planks(self.floor)
        self.storey(posts, (self.floor + 1, self.floor + 3))
        self.beams(top)
        self.plate(top)
        self.rafters(posts, top)
        self.roof(top + 1)

    def window(self, x, z, y, shutters=True, wide=1):
        out = self.out((x, z))
        ox, oz = WAYS[out]
        for i in range(wide):
            px, pz = (x + i, z) if oz else (x, z + i)
            self.b.set(px, y, pz, "glass_pane[%s]" % ("east=true,west=true" if oz else "north=true,south=true"))
            self.b.drop(px - ox, y, pz - oz)
        for side in (-1, wide) if shutters else ():
            px, pz = (x + side, z) if oz else (x, z + side)
            self.b.set(px + ox, y, pz + oz, shutter(out))

    def doorway(self, x, z, y, hinge="left"):
        """A closed door, below a beam that reaches the face of the wall as the door does."""
        out = self.out((x, z))
        ox, oz = WAYS[out]
        self.b.door(x, y, z, BACK[out], "willow", hinge)
        self.b.set(x, y + 2, z, log("x" if oz else "z"))
        for up in (0, 1):
            self.b.drop(x - ox, y + up, z - oz)

    def steps(self, xs, z):
        """A flight of open wooden steps down to the south from the floor."""
        self.trodden |= {(x, z + i) for x in range(xs[0], xs[1] + 1) for i in range(self.floor)}
        for i in range(self.floor):
            self.b.fill(xs, self.floor - i, z + i, stairs("willow", "north"))

    def roof(self, y, cells=None):
        """Slates that rise steeply over the eaves and the wall, then gently, and end in a broad flat top, as on every house in Canifis. Returns the height of that."""
        rings, left = [], grown(cells or self.cells)
        while left:
            rings.append(rim(left))
            left = left - rings[-1]
        highest = y
        for number, ring in enumerate(rings):
            core, i = set().union(*rings[number + 1:]), min(number, FLAT)
            high = y + i if i < 2 else y + 1 + i // 2
            ways = ring_of_stairs(ring, core) if i < 2 else {}
            for x, z in ring:
                kind = "cobbled_deepslate" if self.b.noise(x + 50, 0, z, 3.2) > 0.62 else "deepslate_brick"
                self.b.set(x, high, z, stairs(kind, ways[(x, z)]) if i < 2 else SLATES[kind] if i % 2 else slab(kind))
                if i:
                    self.b.set(x, high - 1, z, "willow_planks")
                if i == 2:
                    self.b.put(x, high - 2, z, "willow_planks")
            highest = max(highest, high)
        return highest

    def ties(self, xs, y):
        """Beams across the room under the open roof."""
        for x in xs:
            for z in {c[1] for c in self.inside if c[0] == x}:
                self.b.set(x, y, z, log("z"))

    def lights(self, y, *places):
        for x, z in places:
            self.b.set(x, y, z, HUNG)

    # ---- Furniture ----

    def rug(self, xs, zs, block="brown_carpet"):
        """Woven cloth, where nothing stands."""
        for x in range(xs[0], xs[1] + 1):
            for z in range(zs[0], zs[1] + 1):
                if (x, z) in self.inside:
                    self.b.put(x, self.stand, z, block)

    def table(self, xs, z):
        for x in range(xs[0], xs[1] + 1):
            self.b.set(x, self.stand, z, stairs("willow", "west" if x == xs[0] else "east", "top") if x in xs else slab("willow", "top"))

    def stool(self, x, z):
        self.b.set(x, self.stand, z, "willow_fence")
        self.b.set(x, self.stand + 1, z, "red_carpet")

    def crates(self, *piles):
        """Barrels: (x, z, how many on each other)."""
        for x, z, high in piles:
            self.b.fill(x, (self.stand, self.stand + high - 1), z, "barrel[facing=up]")

    def shelf(self, xs, z, goods):
        """Barrels and posts in a row along a wall, with small things on them."""
        for i, x in enumerate(range(xs[0], xs[1] + 1)):
            self.b.set(x, self.stand, z, "barrel[facing=south]" if i % 3 else log())
            if goods[i % len(goods)]:
                self.b.set(x, self.stand + 1, z, goods[i % len(goods)])


def bottles(*colours):
    """Candles that nobody lights look like bottles and jars."""
    return ["%s_candle[candles=%d,lit=false]" % (colour, 2 + i % 3) for i, colour in enumerate(colours)]
