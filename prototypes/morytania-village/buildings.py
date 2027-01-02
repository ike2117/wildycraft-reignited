"""The two houses: a shop on stilts after Rufus' Meat Emporium, and a two-storey tavern after the Hair of the Dog."""
from common import (BACK, BOARDS, HUNG, STANDING, WAYS, Blocks, cut_rect, full, grown, log, noise, rim, ring_of_stairs, slab, stairs, trap)

PLASTER, PLATE, FLOOR = "mushroom_stem", "stripped_willow_log[axis=%s]", "willow_log[axis=x]"
# The ring of a roof, counted from the eaves, from which on it is flat.
FLAT = 6
# The two ways to build the same walls: "a" with the boards of blocks.py, and "b", which the owner chose, with nothing but blocks that are in the mod or the game.
STYLE = "b"


def made(end):
    return (BOARDS if STYLE == "a" else "willow") + end


class House:
    """A floor plan, and what Canifis builds on one: stilts with braces, board walls between posts, and a low hipped roof."""

    def __init__(self, seed, cells):
        self.b, self.cells, self.wall = Blocks(seed), cells, rim(cells)
        self.lining = rim(cells - self.wall)
        self.inside = cells - self.wall - self.lining

    def along(self, cell, ring=None):
        """The axis of a beam in the wall at a cell, or None at a corner and where the wall runs at 45 degrees."""
        (x, z), ring = cell, ring or self.wall
        ends = [(x - 1, z) in ring, (x + 1, z) in ring, (x, z - 1) in ring, (x, z + 1) in ring]
        return "x" if ends[0] and ends[1] and not (ends[2] or ends[3]) else "z" if ends[2] and ends[3] and not (ends[0] or ends[1]) else None

    def beams(self, y):
        """A timber around the house."""
        for cell in self.wall:
            axis = self.along(cell)
            self.b.set(cell[0], y, cell[1], log(axis) if axis else "willow_wood")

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

    def stilts(self, posts, top, inner=()):
        """Posts from the ground up to the floor, with a brace on both sides of each below the timber that they carry."""
        for x, z in list(posts) + list(inner):
            # Stout ones at the corners, and slender ones between them, which the braces join.
            self.b.fill(x, (0, top), z, made("_fence") if (x, z) in posts and self.along((x, z)) else log())
        for between, dx in self.bays(posts):
            back, on = ("west", "east") if dx else ("north", "south")
            self.b.set(between[0][0], top, between[0][1], stairs(made(""), back, "top"))
            self.b.set(between[-1][0], top, between[-1][1], stairs(made(""), on, "top"))

    def storey(self, posts, ys):
        """Boards between posts, and plaster behind them."""
        for x, z in self.wall:
            self.b.fill(x, ys, z, log() if (x, z) in posts else BOARDS if STYLE == "a" else "willow_planks")
        for x, z in self.lining:
            self.b.fill(x, ys, z, PLASTER)
        for between, dx in self.bays(posts):
            self.braces(between, dx, ys)

    def braces(self, between, dx, ys):
        """Timbers across the four corners of a panel."""
        if len(between) < 2:
            return
        # Seen from outside, the left end of the panel comes first.
        ends, ways = [between[0], between[-1]], ("west", "east") if dx else ("north", "south")
        if self.out(between[0]) in (("north",) if dx else ("east",)):
            ends, ways = ends[::-1], ways[::-1]
        if STYLE == "a":
            for (x, z), top, bottom in zip(ends, ("_rising", "_falling"), ("_falling", "_rising")):
                self.b.set(x, ys[1], z, BOARDS + top)
                self.b.set(x, ys[0], z, BOARDS + bottom)
            return
        # Without blocks of our own: a stair in each corner leaves out the quarter beside the post, where the dark timber behind it shows.
        ox, oz = WAYS[self.out(between[0])]
        for (x, z), post in zip(ends, ways):
            for y, half in ((ys[1], "bottom"), (ys[0], "top")):
                self.b.set(x, y, z, stairs("willow", BACK[post], half))
                if (x - ox, z - oz) in self.lining:
                    self.b.set(x - ox, y, z - oz, "willow_wood")

    def floor(self, y, block=FLOOR):
        for x, z in self.inside | self.lining:
            self.b.set(x, y, z, block)

    def rafters(self, posts, y):
        """The ends of the rafters that look out below the eaves, one between each two posts."""
        for between, dx in self.bays(posts):
            x, z = between[len(between) // 2]
            ox, oz = WAYS[self.out((x, z))]
            self.b.put(x + ox, y, z + oz, slab("willow", "top"))

    def window(self, x, z, y, shutters=True, wide=1):
        out = self.out((x, z))
        ox, oz = WAYS[out]
        for i in range(wide):
            px, pz = (x + i, z) if oz else (x, z + i)
            self.b.set(px, y, pz, "glass_pane[%s]" % ("east=true,west=true" if oz else "north=true,south=true"))
            self.b.drop(px - ox, y, pz - oz)
        for side in (-1, wide) if shutters else ():
            px, pz = (x + side, z) if oz else (x, z + side)
            self.b.set(px + ox, y, pz + oz, trap(out))

    def doorway(self, x, z, y, hinge="left", opened=False):
        out = self.out((x, z))
        ox, oz = WAYS[out]
        self.b.door(x, y, z, BACK[out], hinge, opened)
        for up in (0, 1):
            self.b.drop(x - ox, y + up, z - oz)

    def steps(self, xs, z, y):
        """A flight of open wooden steps down to the south from the floor at y."""
        for i in range(y):
            self.b.fill(xs, y - i, z + i, stairs(made(""), "north"))

    def roof(self, y):
        """Slates that rise steeply over the eaves and the wall, then gently, and end in a broad flat top, as on every house in Canifis."""
        rings, left = [], grown(self.cells)
        while left:
            rings.append(rim(left))
            left = left - rings[-1]
        for i, ring in enumerate(rings):
            core, i = set().union(*rings[i + 1:]), min(i, FLAT)
            high = y + i if i < 2 else y + 1 + i // 2
            ways = ring_of_stairs(ring, core) if i < 2 else {}
            for x, z in ring:
                kind = "cobbled_deepslate" if noise(x + 50, z, 3.2, self.b.seed) > 0.68 else "deepslate_brick"
                self.b.set(x, high, z, stairs(kind, ways[(x, z)]) if i < 2 else full(kind) if i % 2 else slab(kind))
                if i:
                    self.b.set(x, high - 1, z, "willow_planks")
                if i == 2:
                    self.b.put(x, high - 2, z, "willow_planks")

    def ties(self, xs, y):
        """Beams across the room under the open roof."""
        for x in xs:
            for z in {c[1] for c in self.inside if c[0] == x}:
                self.b.set(x, y, z, log("z"))

    def rug(self, xs, zs):
        """A wide woven rug."""
        for x in range(xs[0], xs[1] + 1):
            for z in range(zs[0], zs[1] + 1):
                self.b.put(x, self.stand, z, "brown_carpet")

    def table(self, xs, y, z):
        for x in range(xs[0], xs[1] + 1):
            self.b.set(x, y, z, "willow_fence" if x in xs else "air")
            self.b.set(x, y, z, stairs("willow", "west" if x == xs[0] else "east", "top") if x in xs else slab("willow", "top"))

    def stool(self, x, y, z):
        self.b.set(x, y, z, "willow_fence")
        self.b.set(x, y + 1, z, "red_carpet")


def shop():
    """One storey on stilts, deeper than wide, with a bay that comes forward at the left, a step at the back and cut corners."""
    cells = cut_rect(-7, -11, 1, 5, nw=3, sw=3, se=2) | cut_rect(0, -9, 7, 3)
    h = House(5, cells)
    b, h.stand = h.b, 4
    posts = {(7, 3), (4, 3), (1, 3), (-1, 5), (-4, 5), (-7, 2), (-7, -2), (-7, -5), (-7, -8), (-4, -11), (1, -11), (3, -9), (7, -9), (7, -5), (7, -1)}
    h.stilts(posts, 2, [(x, z) for x in (-3, 1, 4) for z in (-7, -3, 1)])
    h.beams(3)
    h.floor(3, "polished_deepslate")
    h.storey(posts, (4, 6))
    h.beams(7)
    for x, z in h.lining:
        b.set(x, 7, z, PLATE % (h.along((x, z), h.lining) or "y"))
    h.rafters(posts, 7)
    h.roof(8)
    for x, z in ((7, -3), (-7, 0), (5, -9)):
        h.window(x, z, 5)
    h.window(-2, -11, 5, True, 2)
    h.doorway(2, 3, 4, "left", True)
    h.doorway(3, 3, 4, "right", True)
    h.steps((2, 3), 4, 3)
    # The hide that hangs from a pole beside the door of Canifis's shops.
    b.set(4, 6, 4, log("z"))
    b.set(4, 6, 5, "white_wall_banner[facing=south]")
    h.ties((-3, 2), 7)
    shop_inside(h)
    return b


def shop_inside(h):
    b, y = h.b, h.stand
    for x, z in ((-3, -6), (-3, 1), (2, -5), (2, -1)):
        b.set(x, 6, z, HUNG)
    h.table((-4, -1), y, 1)
    h.table((-1, 2), y, -3)
    h.rug((-2, 3), (-6, -1))
    # Crates, shelves and a bed along the walls.
    for x, z, up in ((-2, -9, 1), (-1, -9, 2), (-1, -8, 1)):
        b.fill(x, (y, y + up - 1), z, "barrel[facing=up]")
    b.fill(-5, (y, y + 1), (-6, -5), "bookshelf")
    b.set(-5, y, -1, "smoker[facing=east]")
    b.set(-5, y, 0, "barrel[facing=up]")
    b.set(-3, y, -9, "chest[facing=south]")
    b.bed(5, y, -6, "north", "red")
    b.fill(3, (y, y + 1), -7, "bookshelf")


def tavern():
    """Two long storeys under one roof. The right half comes forward, and a terrace on posts fills the corner before the left half."""
    cells = cut_rect(-12, -6, 12, 1, nw=3, ne=3) | cut_rect(0, -6, 12, 6, ne=3, sw=2, se=2)
    h = House(8, cells)
    b, h.stand = h.b, 3
    shared = {(2, 6), (10, 6), (12, 4), (12, 1), (12, -3), (9, -6), (5, -6), (1, -6), (-3, -6), (-6, -6), (-9, -6), (-12, -3), (-12, 1),
              (-8, 1), (-4, 1), (0, 1), (0, 4)}
    ground, upper = shared | {(5, 6), (7, 6)}, shared | {(6, 6)}
    h.stilts(ground, 1)
    for y in (2, 6, 10):
        h.beams(y)
    h.floor(2, "polished_deepslate")
    h.floor(6)
    h.storey(ground, (3, 5))
    h.storey(upper, (7, 9))
    for x, z in h.lining:
        b.set(x, 10, z, PLATE % (h.along((x, z), h.lining) or "y"))
    h.rafters(upper, 10)
    h.roof(11)
    for x, z in ((3, 6), (8, 6)):
        h.window(x, z, 4, False, 2)
    for y, places in ((4, ((-10, 1), (-6, 1), (-2, 1), (12, -1), (3, -6), (7, -6), (-1, -6), (-12, -1))),
                      (8, ((-10, 1), (-6, 1), (4, 6), (8, 6), (12, -1), (3, -6), (7, -6), (-1, -6), (-12, -1)))):
        for x, z in places:
            h.window(x, z, y)
    h.doorway(6, 6, 3)
    h.steps((5, 7), 7, 2)
    b.set(6, 6, 7, "willow_fence")
    b.set(6, 5, 7, HUNG)
    b.fill(10, 5, (7, 8), "willow_fence")
    b.set(10, 4, 8, "willow_hanging_sign[rotation=4,attached=true]")
    terrace(h)
    tavern_inside(h)
    return b


def terrace(h):
    b = h.b
    deck = {(x, z) for x in range(-12, 2) for z in range(2, 7)} - h.cells
    posts = [(-12, 6), (-8, 6), (-4, 6), (0, 6)]
    for x, z in deck:
        b.set(x, 6, z, log("x") if z == 6 else log("z") if x == -12 else "willow_planks")
        if z == 6 or x == -12:
            b.set(x, 7, z, "willow_fence")
    for x, z in posts:
        b.fill(x, (0, 5), z, log())
        for side, way in ((-1, "east"), (1, "west")):
            if (x + side, z) in deck:
                b.set(x + side, 5, z, stairs(made(""), way, "top"))
    b.set(-12, 5, 5, stairs(made(""), "south", "top"))
    b.set(-12, 5, 2, stairs(made(""), "north", "top"))
    h.doorway(-2, 1, 7)
    b.set(-10, 7, 4, stairs("willow", "west"))
    b.set(-9, 7, 4, "barrel[facing=up]")
    b.set(-8, 7, 4, stairs("willow", "east"))
    b.set(-5, 7, 5, stairs("willow", "south"))
    b.set(-4, 5, 4, HUNG)


def tavern_inside(h):
    b = h.b
    # The long dark bar with its red stools, and bottles behind it.
    b.fill((3, 10), 3, -2, "willow_wood")
    for x in (4, 6, 8, 10):
        h.stool(x, 3, 0)
    for x in range(1, 10):
        b.set(x, 3, -4, "barrel[facing=south]" if x % 3 else log())
        colour = ("green", "purple", "light_blue", "red", "lime", "blue")[x % 6]
        b.set(x, 4, -4, "%s_candle[candles=%d,lit=false]" % (colour, 2 + x % 3))
    for x in (5, 9):
        b.set(x, 4, -2, "yellow_candle[candles=3,lit=false]")
    b.set(7, 4, -2, STANDING)
    for x, z in ((3, -1), (9, 2), (-3, -2), (-8, -2)):
        b.set(x, 5, z, HUNG)
    h.rug((-3, 1), (-3, -1))
    h.table((3, 5), 3, 3)
    h.stool(4, 3, 4) if (4, 4) in h.inside else None
    h.table((8, 10), 3, 3)
    h.stool(9, 3, 2)
    # The way up.
    for i in range(4):
        b.set(-7 + i, 3 + i, -4, stairs("willow", "east"))
        for y in range(3, 3 + i):
            b.set(-7 + i, y, -4, "willow_planks")
    for x in (-7, -6, -5):
        b.drop(x, 6, -4)
        b.set(x, 7, -3, "willow_fence")
    b.set(-4, 6, -4, stairs("willow", "east"))
    h.stand = 7
    for x in (3, 6, 9):
        b.bed(x, 7, -3, "north", "red")
        b.set(x + 1, 7, -4, "barrel[facing=up]")
    h.rug((3, 9), (0, 3))
    b.set(10, 7, 1, "chest[facing=west]")
    h.ties((-6, 0, 6), 10)
    for x, z in ((-6, -1), (0, -2), (6, 1)):
        b.set(x, 9, z, HUNG)
