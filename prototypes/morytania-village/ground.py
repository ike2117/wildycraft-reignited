"""The ground of the sample, after the middle of Canifis: murky grass, a narrow winding path, and swamp with reeds around the edges."""
import math

from common import AREA, HUNG, WAYS, WAYSTONE, log, noise

# The path from south to north, and the way worn from it to the tavern's and the shop's steps.
PATH = ([(3, 40), (2, 29), (5, 21), (4, 13), (0, 5), (1, -2), (4, -9), (3, -17), (6, -26), (11, -40)], 1.9)
SPURS = (([(1, -5), (-4, -4.6), (-8, -5)], 1.5), ([(4, 11), (8, 10), (11, 9.5)], 1.2))
# Ponds as middle and half width: the swamp behind the shop, and the one that the tavern's far end stands over.
PONDS = ((35, 6, 13, 24), (25, 27, 9, 7), (-35, -9, 11, 17), (-27, 13, 13, 6))
MUSHROOMS = ((9, -3), (10, -6), (9, 24), (-17, -3), (21, -9), (-16, 20))
# Each lamp, and the side on which its lantern hangs, over the path.
LAMPS = ((-2, 9, "east"), (2, 19, "east"), (-1, -7, "east"), (7, -10, "west"))


def distance(points, x, z):
    best = 99
    for (ax, az), (bx, bz) in zip(points, points[1:]):
        dx, dz = bx - ax, bz - az
        t = max(0, min(1, ((x - ax) * dx + (z - az) * dz) / (dx * dx + dz * dz)))
        best = min(best, math.hypot(x - ax - t * dx, z - az - t * dz))
    return best


def depth(x, z):
    """Above 0 in a pond, and about how many blocks from its edge otherwise."""
    if math.hypot(x / AREA[0], z / AREA[1]) > 0.94:
        return -9
    wave = (noise(x, z, 5, 21) - 0.5) * 5 + (noise(x, z, 2.2, 22) - 0.5) * 3
    return max((1 - math.hypot((x - cx) / rx, (z - cz) / rz)) * min(rx, rz) for cx, cz, rx, rz in PONDS) + wave


class Ground:
    def __init__(self, village):
        self.v, self.r = village, __import__("random").Random(11)
        self.below = {(x, z) for blocks in village.pads.values() for x, y, z in blocks}
        self.feet = {(x, z) for blocks in village.pads.values() for x, y, z in blocks if y in (0, 1)}

    def lay(self):
        for x in range(-AREA[0], AREA[0] + 1):
            for z in range(-AREA[1], AREA[1] + 1):
                if math.hypot(x / AREA[0], z / AREA[1]) <= 1:
                    self.cell(x, z)

    def cell(self, x, z):
        ground, wet = self.v.ground, depth(x, z)
        way = distance(PATH[0], x, z) - PATH[1]
        way = min([way] + [distance(points, x, z) - wide for points, wide in SPURS]) + (noise(x, z, 2.5, 3) - 0.5) * 1.3
        reeds = noise(x, z, 6, 33) > 0.45 and -3 < wet < 4 and (x, z) not in self.below and not (x < 24 and 12 < z < 19)
        if way < 0:
            ground[(x, 0, z)] = "gray_concrete_powder"
        elif reeds and wet > -2:
            # Every cell of mud in this pattern has water beside it, so the reeds look as if they stood in the swamp.
            if (x + 2 * z) % 5 == 0:
                self.water(x, z)
            else:
                ground[(x, 0, z)] = "mud"
                self.marsh(x, z)
        elif wet > 0:
            self.water(x, z)
        else:
            self.land(x, z, way, wet)

    def marsh(self, x, z):
        """Mostly tall grass, with the reeds in loose clumps between it."""
        dice = self.r.random()
        if dice < (0.5 if noise(x, z, 3, 41) > 0.6 else 0.07):
            for y in range(1, self.r.choice((2, 3, 3, 4))):
                self.v.ground[(x, y, z)] = "sugar_cane"
        elif dice < 0.78:
            self.v.ground[(x, 1, z)], self.v.ground[(x, 2, z)] = "tall_grass[half=lower]", "tall_grass[half=upper]"
        elif dice < 0.92:
            self.v.ground[(x, 1, z)] = "short_grass"

    def prune(self):
        """Takes out the reeds that have no water beside them."""
        for x, z in [(x, z) for (x, y, z), block in self.v.ground.items() if y == 1 and block == "sugar_cane"]:
            if not any(self.v.ground.get((x + dx, 0, z + dz), "").startswith("water") for dx, dz in WAYS.values()):
                self.clear(x, z)

    def water(self, x, z):
        self.v.ground[(x, 0, z)] = "water[level=0]"
        self.v.ground[(x, -1, z)] = "mud"

    def land(self, x, z, way, wet):
        """Grass, which gives way to bare mud beside the path, under the houses and at the water."""
        near = min((max(abs(x - a), abs(z - c)) for a, c in self.below), default=99) if self.v.pads else 99
        damp = max(1 - way / 1.6, 1 - near / 1.8 if near else 1.4, 1 + wet / 2) + (noise(x, z, 3.5, 5) - 0.5) * 1.4
        self.v.ground[(x, 0, z)] = "mud" if damp > 0.72 else "grass_block"
        if damp > 0.72 or near == 0 or (x, z) in WAYSTONE:
            return
        tufts, dice = noise(x, z, 4.5, 13), self.r.random()
        if tufts > 0.62 and dice < 0.16:
            plant = "large_fern" if noise(x, z, 9, 2) > 0.6 else "tall_grass"
            self.v.ground[(x, 1, z)], self.v.ground[(x, 2, z)] = plant + "[half=lower]", plant + "[half=upper]"
        elif dice < (0.75 if tufts > 0.5 else 0.2):
            self.v.ground[(x, 1, z)] = "short_grass" if dice < 0.66 else "fern"

    def clear(self, x, z):
        """Bare ground for something that stands here."""
        for y in range(1, 5):
            self.v.ground.pop((x, y, z), None)
        if self.v.ground[(x, 0, z)].startswith("water"):
            self.v.ground[(x, 0, z)] = "mud"

    def prop(self, blocks):
        for (x, y, z), block in blocks.items():
            if y <= 4:
                self.clear(x, z)
            self.v.props[(x, y, z)] = block

    def props(self):
        for x, z in MUSHROOMS:
            self.prop({(x, 1, z): "sandstone_wall", (x, 2, z): "green_terracotta"})
        for x, z, way in LAMPS:
            dx, dz = WAYS[way]
            self.prop({**{(x, y, z): "nether_brick_fence" for y in range(1, 6)}, (x + dx, 5, z + dz): "nether_brick_fence", (x + dx, 4, z + dz): HUNG})
        self.prop(bell(7, 2))
        self.prop(signpost(9, -17))
        self.prop(claw_tree(-20, 1))
        self.prop(arched_tree(28, 19))


def bare_tree(x, z, *limbs):
    """A dead tree of bark. Its limbs are one block thick, climb corner to corner and keep a block of air between them, so they look slender."""
    return {(x + a, y, z + c): "willow_wood" for limb in limbs for a, y, c in limb}


def claw_tree(x, z):
    """The crooked one in front of the Hair of the Dog: it leans, and its limbs claw up and out."""
    return bare_tree(
        x, z, ((0, 1, 0), (0, 2, 0), (0, 3, 0), (1, 4, 0), (1, 5, 0), (2, 6, 0), (3, 7, 0), (3, 8, 0), (4, 9, 0)),
        ((-1, 4, 0), (-2, 5, 0), (-3, 6, 0), (-3, 7, 0), (-4, 8, 0)), ((0, 6, 0), (0, 7, 0), (-1, 8, 0), (-1, 9, 0)),
        ((1, 6, -1), (1, 7, -2), (1, 8, -3)))


def arched_tree(x, z):
    """The one beside Rufus' shop, which reaches over with one long limb."""
    return bare_tree(
        x, z, ((0, 1, 0), (0, 2, 0), (0, 3, 0), (1, 4, 0), (1, 5, 0), (0, 6, 0), (0, 7, 0), (-1, 8, 0), (-2, 8, 0), (-3, 8, 0), (-4, 7, 0),
               (-5, 7, 0), (-6, 6, 0), (-7, 6, 0), (-8, 5, 0)),
        ((-2, 9, 0), (-1, 10, 0)), ((2, 6, 0), (3, 7, 0), (3, 8, 0), (4, 9, 0)))


def bell(x, z):
    """Not in Canifis, but a village needs its bell: a small one in a plain frame."""
    posts = {(x + i, y, z): "willow_fence" for i in (0, 2) for y in (1, 2)}
    return {**posts, **{(x + i, 3, z): log("x") for i in range(3)}, (x + 1, 2, z): "bell[attachment=ceiling,facing=north]"}


def signpost(x, z):
    return {**{(x, y, z): "willow_fence" for y in range(1, 5)}, (x - 1, 4, z): "willow_fence", (x - 1, 3, z): "willow_hanging_sign[rotation=0,attached=true]"}
