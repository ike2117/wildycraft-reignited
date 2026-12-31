"""The villages of Misthalin's plains: a market square, lanes, and the houses of village_buildings.py, all in oak.

They are put together like vanilla's villages, from pools of pieces that jigsaw blocks join at random. The Java class GielinorVillageStructure picks the
place, drops houses that the ground is too steep or too wet for, and finishes the lanes: it lights the lamps and lays a step where a lane rises.
"""
import math
import random

import village_buildings as buildings
from village_drawing import AIR, Blocks, barked, named

WOOD = "oak"
# The logs of all buildings: "stripped", "posts" (bark on the upright ones) or "bark". Changing this one word and running generate.py is all it takes.
LOGS = "bark"
FOLDER = "village/misthalin/"
STREET, ENTRANCE, INSIDE, NOTHING = "minecraft:street", "minecraft:building_entrance", "minecraft:bottom", "minecraft:empty"
VILLAGERS, GOLEM, CATS = "minecraft:village/plains/villagers", "minecraft:village/common/iron_golem", "minecraft:village/common/cats"
STREETS, HOUSES = "wildycraft:" + FOLDER + "streets", "wildycraft:" + FOLDER + "houses"
# Who stands in a house from the start, by where. In front of the church's altar it is a grown villager without a trade, who becomes the Monk. A jigsaw block
# with VILLAGERS would now and then make that a baby or a nitwit, and nobody at all in every fifth church: the game joins nothing to the last piece of a lane.
# It stands on the ground and is pulled down from its first tick, as in vanilla's templates. A villager that is in the air when it first looks for work finds no
# way to any, forgets the five closest places for a while, the altar among them, and walks off to another.
RESIDENTS = {"church": {(0, 2, -9): {"id": "minecraft:villager", "OnGround": 1, "Motion": [0.0, -0.0784000015258789, 0.0],
                                     "VillagerData": {"type": "minecraft:plains", "profession": "minecraft:none", "level": 1}}}}
VOID = "minecraft:structure_void"
# Columns of a building's ground with nothing over them are cleared this far up, and roofs have so much air over them.
OPEN, OVER = 5, 2
# How high the box of a lane is. The game keeps houses out of it, also of those that lie higher or lower on a slope.
LANE_HIGH = 10
# Where the post of a lamp stands on a lane. Java builds the rest on it, as its arm has to be level whatever the ground is like.
LAMP = "stone_brick_wall"

# Each house: how it is drawn, its ground from corner to corner, the X of the way to its door, where its villagers appear, its loot, and how many of the
# pool's draws are for it. With 33 for the church, about 55% of all villages have one, like a temple in vanilla's plains. None has two: the Java class draws
# all pieces of such a village again. So a change of this weight moves that share less than one would expect.
#
# The pool has 166 draws in all and vanilla's plains have 87. Only the shares matter for the houses, but the mod Waystones adds its building as one more draw,
# whatever the others add up to. Our villages use up more draws than vanilla's, as larger houses more often have no room, so one among 88 would put a waystone
# in 76% of them. One among 167 does in about 54%, as in vanilla's plains. Measure both again after a change here: the test waystones.villages prints them.
HOUSES_BY_NAME = {
    "church": (buildings.church, (-11, -13, 11, 11), 0, [], "church", 33),
    "forge": (buildings.forge, (-7, -6, 7, 6), 1, [(-3, 0, -1)], "smithy", 11),
    "merchant": (buildings.merchant, (-7, -6, 7, 6), -2, [(0, 0, -1)], "merchant", 9),
    "granary": (buildings.granary, (-6, -8, 7, 8), -1, [(3, 3, 1)], "granary", 16),
    "weaver": (buildings.weaver, (-6, -6, 6, 6), 0, [(1, 0, 1)], "house", 19),
    "hearth": (buildings.hearth, (-6, -6, 6, 6), 1, [(1, 0, 0)], "house", 18),
    "drover": (buildings.drover, (-6, -6, 6, 6), 0, [(1, 0, 0)], "house", 18),
    "low_cottage": (buildings.low, (-5, -5, 5, 5), 0, [(0, 0, 0)], "house", 23),
}
NO_HOUSE = 19


def jigsaw(name, target, pool, front, final, joint="aligned"):
    """A jigsaw block as (block, data)."""
    return ("minecraft:jigsaw[orientation=%s]" % front,
            {"id": "minecraft:jigsaw", "name": name, "target": target, "pool": pool, "joint": joint, "final_state": final})


def whole_name(block):
    name = block.split("[")[0]
    return block if ":" in name else "minecraft:" + block


def someone(cells, x, y, z, pool):
    """Lets villagers, a golem or a cat appear on the floor at y."""
    for up in (1, 2):
        if cells.get((x, y + up, z), AIR) != AIR and "carpet" not in cells[(x, y + up, z)]:
            raise ValueError("no room for anybody at %s: %s" % ((x, y, z), cells[(x, y + up, z)]))
    return {(x, y, z): jigsaw(INSIDE, INSIDE, pool, "up_north", whole_name(cells[(x, y, z)]), "rollable")}


def ground(b, area):
    """All blocks of a building on its ground, with the air over it. Its edge is ragged where nothing stands."""
    x0, z0, x1, z1 = area
    cells = {pos: whole_name(named(barked(block, LOGS), WOOD)) for pos, block in b.blocks.items()}
    outside = [pos for pos in cells if not (x0 <= pos[0] <= x1 and z0 <= pos[2] <= z1 and pos[1] >= 0)]
    if outside:
        raise ValueError("beyond its ground: %s" % outside[:3])
    r = random.Random(b.seed)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            top = max((y for y in range(0, 40) if (x, y, z) in cells), default=0)
            is_edge = x in (x0, x1) or z in (z0, z1)
            if (x, 0, z) not in cells and not (is_edge and top == 0 and r.random() < 0.5):
                cells[(x, 0, z)] = "minecraft:grass_block"
            for y in range(1, max(OPEN, top + OVER if top > 3 else 0) + 1):
                cells.setdefault((x, y, z), AIR)
    return cells


def house(name):
    """The blocks and the jigsaw blocks of a house."""
    draw, area, way, people, _, _ = HOUSES_BY_NAME[name]
    cells = ground(draw(), area)
    front = (way, 1, area[3])
    there = cells[front]
    cells[(way, 0, area[3])] = cells.get((way, 0, area[3])) or "minecraft:dirt_path"
    jigsaws = {front: jigsaw(ENTRANCE, ENTRANCE, NOTHING, "south_up", VOID if there == AIR else there)}
    for x, y, z in people:
        jigsaws.update(someone(cells, x, y, z, VILLAGERS))
    return cells, jigsaws


def square():
    """The market with the bell. A lane leaves on every side."""
    cells = ground(buildings.market(), (-9, -9, 9, 9))
    jigsaws = {(x, 1, z): jigsaw(STREET, STREET, STREETS, side + "_up", VOID)
               for side, x, z in (("north", 0, -9), ("south", 0, 9), ("west", -9, 0), ("east", 9, 0))}
    for x, z, pool in ((4, 0, VILLAGERS), (0, -5, VILLAGERS), (-5, 2, GOLEM), (2, 5, CATS)):
        jigsaws.update(someone(cells, x, 0, z, pool))
    return cells, jigsaws


# ---- Lanes ----

SIDES = {"north": (0, 1), "south": (0, -1), "west": (1, 0), "east": (-1, 0)}


class Lane:
    """A piece of a lane, which takes the height of the ground in every column. Nothing but track is drawn, so that the land goes on beside it."""

    def __init__(self, seed, wide, long):
        self.b, self.wide, self.long, self.cells, self.jigsaws = Blocks(seed), wide, long, {}, {}

    def path(self, *points, half=1.75, faint=False):
        """Trodden ground along some points, with a ragged edge that wavers but is whole and three wide where it meets the next piece."""
        for (ax, az), (bx, bz) in zip(points, points[1:]):
            steps = max(1, int(max(abs(bx - ax), abs(bz - az)) * 2))
            for i in range(steps + 1):
                part = i / steps
                self.tread(ax + (bx - ax) * part, az + (bz - az) * part, half * (1 - 0.7 * part if faint else 1))
        return self

    def tread(self, cx, cz, half):
        for x in range(max(0, math.floor(cx - 3)), min(self.wide - 1, math.ceil(cx + 3)) + 1):
            for z in range(max(0, math.floor(cz - 3)), min(self.long - 1, math.ceil(cz + 3)) + 1):
                ragged = 1.5 * (self.b.noise(x, 0, z, 2.6, 31) - 0.42)
                is_end = min(x, z, self.wide - 1 - x, self.long - 1 - z) == 0
                if math.hypot(x - cx, z - cz) <= half + (0 if is_end else ragged):
                    self.cells.setdefault((x, 0, z), self.b.track(x, 0, z))

    def join(self, side, x, z):
        """Another piece of the lane follows."""
        self.jigsaws[(x, 1, z)] = jigsaw(STREET, STREET, STREETS, side + "_up", VOID)
        return self

    def plot(self, side, x, z):
        """A house with its door to the lane, and the way there."""
        dx, dz = SIDES[side]
        self.path((x, z), (x + 3 * dx, z + 3 * dz), half=1.05)
        self.jigsaws[(x, 1, z)] = jigsaw(ENTRANCE, ENTRANCE, HOUSES, side + "_up", VOID)
        return self

    def lamps(self, *places):
        for x, z in places:
            self.put({(x, 1, z): LAMP})
        return self

    def put(self, blocks):
        for pos, block in blocks.items():
            if (pos[0], 0, pos[2]) in self.cells or pos in self.cells:
                raise ValueError("%s stands in the way at %s" % (block, pos))
        self.cells.update(blocks)
        return self

    def made(self):
        return {pos: whole_name(block) for pos, block in self.cells.items()}, self.jigsaws, ((0, 0, 0), (self.wide - 1, LANE_HIGH - 1, self.long - 1))


def hay(x, z):
    return {(x, 1, z): "hay_block[axis=x]", (x, 2, z): "hay_block[axis=x]", (x, 1, z + 1): "hay_block[axis=y]"}


def barrels(x, z):
    return {(x, 1, z): "barrel[facing=up]", (x, 2, z): "barrel[facing=up]", (x, 1, z + 1): "barrel[facing=up]"}


def lanes():
    """{name: (lane, how often)}"""
    return {
        # A plot on either side, as far from both ends, so that houses keep their distance in whatever way pieces follow each other.
        "straight_01": (Lane(1, 7, 17).path((3, 0), (3.4, 5), (2.6, 11), (3, 16)).plot("west", 0, 4).plot("east", 6, 12)
                        .lamps((6, 4), (0, 12)).join("north", 3, 0).join("south", 3, 16), 12),
        "straight_02": (Lane(2, 7, 17).path((3, 0), (2.6, 6), (3.4, 12), (3, 16)).plot("west", 0, 12).plot("east", 6, 4)
                        .lamps((0, 5)).put(barrels(6, 11)).join("north", 3, 0).join("south", 3, 16), 9),
        "straight_03": (Lane(3, 7, 15).path((3, 0), (3.3, 7), (3, 14)).plot("east", 6, 7).lamps((0, 3)).put(hay(0, 9))
                        .join("north", 3, 0).join("south", 3, 14), 6),
        "corner_01": (Lane(4, 9, 9).path((4, 8), (4.1, 5.4), (2.8, 4), (0, 4)).plot("north", 4, 0).plot("east", 8, 4).lamps((1, 7), (8, 0))
                      .join("south", 4, 8).join("west", 0, 4), 6),
        "tee_01": (Lane(5, 17, 9).path((0, 4), (8, 4.4), (16, 4)).path((8, 4), (8, 8)).plot("north", 8, 0).lamps((11, 7), (4, 1))
                   .join("west", 0, 4).join("east", 16, 4).join("south", 8, 8), 6),
        "cross_01": (Lane(6, 9, 9).path((0, 4), (8, 4)).path((4, 0), (4, 8)).lamps((1, 1), (7, 7))
                     .join("west", 0, 4).join("east", 8, 4).join("north", 4, 0).join("south", 4, 8), 6),
        # It ends at a small green, which leaves room for what is large.
        "end_01": (Lane(7, 11, 13).path((5, 12), (5, 5.5), half=1.5).path((5, 5), (5, 5.5), half=2.7).plot("north", 5, 0).plot("west", 0, 5).plot("east", 10, 5)
                   .lamps((1, 1), (9, 9)).join("south", 5, 12), 4),
    }


def ends():
    """Where a lane stops: it gets narrower and is lost in the grass."""
    return {
        "terminator_01": (Lane(8, 5, 5).path((2, 0), (2, 4), half=1.45, faint=True).join("north", 2, 0), 2),
        "terminator_02": (Lane(9, 5, 7).path((2, 0), (1.8, 4), (2.2, 6), half=1.45, faint=True).lamps((4, 2)).join("north", 2, 0), 1),
    }


# Water carries a lane on boards.
PROCESSORS = {"processors": [{"processor_type": "minecraft:rule", "rules": [
    {"input_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:" + track},
     "location_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:water"},
     "output_state": {"Name": "minecraft:%s_planks" % WOOD}} for track in ("dirt_path", "gravel", "coarse_dirt")]}]}


def element(name, projection, processors=NOTHING):
    return {"element_type": "minecraft:single_pool_element", "location": "wildycraft:misthalin_village/" + name, "projection": projection,
            "processors": processors}


def pool(entries, fallback=NOTHING):
    return {"fallback": fallback, "elements": [{"weight": weight, "element": each} for each, weight in entries]}


# If the optional mod Waystones is set to put one of its waystones in every village, it draws the first house of each from this pool instead, which it finds
# by the name of ours. It is the same as the one it has for vanilla's plains. Without that mod, nothing ever uses it. In its usual setting it adds
# the same building to the pool of the houses, which the Java class VillageWaystones sees to.
WAYSTONES = {"fallback": HOUSES, "elements": [{"weight": 1, "element": {
    "element_type": "minecraft:legacy_single_pool_element", "location": "waystones:village/common/waystone", "projection": "rigid",
    "processors": {"processors": []}}}]}


def pieces():
    """{name: (blocks, jigsaw blocks, corners or None, the loot of its chests or None, who stands in it)}"""
    made = {"town_centers/market_square": (*square(), None, None, {})}
    for name, about in HOUSES_BY_NAME.items():
        made["houses/" + name] = (*house(name), None, "misthalin_village_" + about[4], RESIDENTS.get(name, {}))
    for folder, all_ in (("streets", lanes()), ("terminators", ends())):
        for name, (lane, _) in all_.items():
            made["%s/%s" % (folder, name)] = (*lane.made(), None, {})
    return made


def pools():
    lane = "wildycraft:street_misthalin"
    ending = "wildycraft:" + FOLDER + "terminators"
    return {
        FOLDER + "town_centers": pool([(element("town_centers/market_square", "rigid"), 1)]),
        FOLDER + "streets": pool([(element("streets/" + name, "terrain_matching", lane), weight) for name, (_, weight) in lanes().items()], ending),
        FOLDER + "houses": pool([*((element("houses/" + name, "rigid"), about[5]) for name, about in HOUSES_BY_NAME.items()),
                                 ({"element_type": "minecraft:empty_pool_element"}, NO_HOUSE)], ending),
        FOLDER + "terminators": pool([(element("terminators/" + name, "terrain_matching", lane), weight) for name, (_, weight) in ends().items()]),
    }
