"""The villages of Misthalin's plains: a market square, lanes, and the houses of village_buildings.py, all in oak.

They are put together like vanilla's villages, from pools of pieces that jigsaw blocks join at random. The Java class GielinorVillageStructure picks the
place, drops houses that the ground is too steep or too wet for, and finishes the lanes: it lights the lamps and lays a step where a lane rises.
"""
import village_buildings as buildings
import village_pieces as pieces_of
from village_drawing import Blocks
from village_pieces import CATS, GOLEM, Lane, Style

WOOD = "oak"
# The logs of all buildings: "stripped", "posts" (bark on the upright ones) or "bark". Changing this one word and running generate.py is all it takes.
LOGS = "bark"
FOLDER = "village/misthalin/"
VILLAGERS = "minecraft:village/plains/villagers"
STYLE = Style(templates="misthalin_village", folder=FOLDER, wood=WOOD, logs=LOGS, villagers=VILLAGERS, earth="minecraft:grass_block", lamp="stone_brick_wall",
              drawing=Blocks, track="track", tracks=("dirt_path", "gravel", "coarse_dirt"))
# Who stands in a house from the start, by where. In front of the church's altar it is a grown villager without a trade, who becomes the Monk. A jigsaw block
# with VILLAGERS would now and then make that a baby or a nitwit, and nobody at all in every fifth church: the game joins nothing to the last piece of a lane.
# It stands on the ground and is pulled down from its first tick, as in vanilla's templates. A villager that is in the air when it first looks for work finds no
# way to any, forgets the five closest places for a while, the altar among them, and walks off to another.
RESIDENTS = {"church": {(0, 2, -9): {"id": "minecraft:villager", "OnGround": 1, "Motion": [0.0, -0.0784000015258789, 0.0],
                                     "VillagerData": {"type": "minecraft:plains", "profession": "minecraft:none", "level": 1}}}}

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


def house(name):
    """The blocks and the jigsaw blocks of a house."""
    draw, area, way, people, _, _ = HOUSES_BY_NAME[name]
    return pieces_of.house(draw(), area, way, people, STYLE)


def square():
    """The market with the bell."""
    return pieces_of.square(buildings.market(), 9, ((4, 0, VILLAGERS), (0, -5, VILLAGERS), (-5, 2, GOLEM), (2, 5, CATS)), STYLE)


def hay(x, z):
    return {(x, 1, z): "hay_block[axis=x]", (x, 2, z): "hay_block[axis=x]", (x, 1, z + 1): "hay_block[axis=y]"}


def barrels(x, z):
    return {(x, 1, z): "barrel[facing=up]", (x, 2, z): "barrel[facing=up]", (x, 1, z + 1): "barrel[facing=up]"}


def lanes():
    """{name: (lane, how often)}"""
    return {
        # A plot on either side, as far from both ends, so that houses keep their distance in whatever way pieces follow each other.
        "straight_01": (Lane(STYLE, 1, 7, 17).path((3, 0), (3.4, 5), (2.6, 11), (3, 16)).plot("west", 0, 4).plot("east", 6, 12)
                        .lamps((6, 4), (0, 12)).join("north", 3, 0).join("south", 3, 16), 12),
        "straight_02": (Lane(STYLE, 2, 7, 17).path((3, 0), (2.6, 6), (3.4, 12), (3, 16)).plot("west", 0, 12).plot("east", 6, 4)
                        .lamps((0, 5)).put(barrels(6, 11)).join("north", 3, 0).join("south", 3, 16), 9),
        "straight_03": (Lane(STYLE, 3, 7, 15).path((3, 0), (3.3, 7), (3, 14)).plot("east", 6, 7).lamps((0, 3)).put(hay(0, 9))
                        .join("north", 3, 0).join("south", 3, 14), 6),
        "corner_01": (Lane(STYLE, 4, 9, 9).path((4, 8), (4.1, 5.4), (2.8, 4), (0, 4)).plot("north", 4, 0).plot("east", 8, 4).lamps((1, 7), (8, 0))
                      .join("south", 4, 8).join("west", 0, 4), 6),
        "tee_01": (Lane(STYLE, 5, 17, 9).path((0, 4), (8, 4.4), (16, 4)).path((8, 4), (8, 8)).plot("north", 8, 0).lamps((11, 7), (4, 1))
                   .join("west", 0, 4).join("east", 16, 4).join("south", 8, 8), 6),
        "cross_01": (Lane(STYLE, 6, 9, 9).path((0, 4), (8, 4)).path((4, 0), (4, 8)).lamps((1, 1), (7, 7))
                     .join("west", 0, 4).join("east", 8, 4).join("north", 4, 0).join("south", 4, 8), 6),
        # It ends at a small green, which leaves room for what is large.
        "end_01": (Lane(STYLE, 7, 11, 13).path((5, 12), (5, 5.5), half=1.5).path((5, 5), (5, 5.5), half=2.7).plot("north", 5, 0).plot("west", 0, 5).plot("east", 10, 5)
                   .lamps((1, 1), (9, 9)).join("south", 5, 12), 4),
    }


def ends():
    """Where a lane stops: it gets narrower and is lost in the grass."""
    return {
        "terminator_01": (Lane(STYLE, 8, 5, 5).path((2, 0), (2, 4), half=1.45, faint=True).join("north", 2, 0), 2),
        "terminator_02": (Lane(STYLE, 9, 5, 7).path((2, 0), (1.8, 4), (2.2, 6), half=1.45, faint=True).lamps((4, 2)).join("north", 2, 0), 1),
    }


PROCESSORS = pieces_of.bridges(STYLE)


# If the optional mod Waystones is set to put one of its waystones in every village, it draws the first house of each from this pool instead, which it finds
# by the name of ours. It is the same as the one it has for vanilla's plains. Without that mod, nothing ever uses it. In its usual setting it adds
# the same building to the pool of the houses, which the Java class VillageWaystones sees to.
WAYSTONES = {"fallback": STYLE.houses, "elements": [{"weight": 1, "element": {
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
    return pieces_of.pools(STYLE, "town_centers/market_square", {name: about[5] for name, about in HOUSES_BY_NAME.items()}, NO_HOUSE,
                           {name: weight for name, (_, weight) in lanes().items()}, {name: weight for name, (_, weight) in ends().items()},
                           "wildycraft:street_misthalin")
