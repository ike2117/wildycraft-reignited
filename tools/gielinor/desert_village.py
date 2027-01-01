"""The villages of the Kharidian Desert: a market under a copper dome, lanes, and the houses of desert_buildings.py, all in palm wood.

They are put together like those of Misthalin: see misthalin_village.py and village_pieces.py. VillageStyle in
Java has what they are finished with.

Their pools are named after the Kharidian Desert and not just "desert": the mod Waystones finds a pool of its own by the folder's name, and has one for vanilla's
desert, which ours would take the place of.
"""
import desert_buildings as buildings
import village_pieces as pieces_of
from desert_drawing import Blocks
from village_drawing import AIR
from village_pieces import CATS, GOLEM, NOTHING, Lane, Style

WOOD = "palm"
LOGS = "stripped"
FOLDER = "village/kharidian/"
VILLAGERS, CAMEL = "minecraft:village/desert/villagers", "minecraft:village/desert/camel"
STYLE = Style(templates="kharidian_village", folder=FOLDER, wood=WOOD, logs=LOGS, villagers=VILLAGERS, earth="minecraft:sand", lamp="chiseled_sandstone",
              drawing=Blocks, track="sandy_track", tracks=("dirt_path", "cut_sandstone", "sandstone"))
# Who stands in front of the sanctuary's altar from the start and becomes the Monk. RESIDENTS in misthalin_village.py says why this is no jigsaw block.
RESIDENTS = {"sanctuary": {(0, 2, -8): {"id": "minecraft:villager", "OnGround": 1, "Motion": [0.0, -0.0784000015258789, 0.0],
                                        "VillagerData": {"type": "minecraft:desert", "profession": "minecraft:none", "level": 1}}}}

# As HOUSES_BY_NAME in misthalin_village.py, which explains the weights. These also add up to 166 draws with NO_HOUSE, for the same reasons. The
# sanctuary has more of them than a church, as a building of its size is more often left out on dunes. So a good half of the villages have one, as in Misthalin.
HOUSES_BY_NAME = {
    "sanctuary": (buildings.sanctuary, (-10, -11, 10, 12), 0, [], "sanctuary", 46),
    "merchant": (buildings.merchant, (-6, -6, 6, 7), 0, [(0, 0, -1)], "merchant", 9),
    "courtyard_house": (buildings.courtyard_house, (-6, -6, 6, 6), -1, [(-1, 0, -2)], "house", 16),
    "smithy": (buildings.smithy, (-7, -6, 7, 6), 3, [(2, 0, 0)], "smithy", 10),
    "spice_store": (buildings.spice_store, (-6, -7, 6, 7), -3, [(-2, 0, -3)], "granary", 14),
    "terrace_house": (buildings.terrace_house, (-6, -6, 6, 6), -3, [(1, 0, -1)], "house", 16),
    "mason": (buildings.mason, (-7, -7, 6, 6), -2, [(-2, 0, -2)], "house", 15),
    "low_house": (buildings.low_house, (-5, -5, 5, 5), 0, [(0, 0, -1)], "house", 21),
}
NO_HOUSE = 19


def cloth(name):
    """What is painted on the banners of a piece: {colour: patterns}, as of 1.20.1. Those on the edge of an awning have a zigzag for a hem,
    in the other colour of the cloth."""
    if name == "houses/sanctuary":
        return {"blue": (("mr", "white"), ("bo", "yellow"))}
    hem = {"merchant": "blue", "smithy": "orange", "terrace_house": "cyan", "mason": "red"}.get(name.split("/")[1], "yellow")
    return {"white": (("bts", hem),), **{colour: (("bts", "white"),) for colour in ("red", "yellow", "blue", "orange", "cyan")}}


def house(name):
    """The blocks and the jigsaw blocks of a house."""
    draw, area, way, people, _, _ = HOUSES_BY_NAME[name]
    return pieces_of.house(draw(), area, way, people, STYLE)


def camel(cells, x, z):
    """Lets a camel appear on the floor. Its piece of vanilla's is two blocks long and four high and, unlike that of a villager, looks for a jigsaw block
    without a name that says which way it lies."""
    for dz in (-1, 0, 1):
        for y in range(1, 5):
            if cells.get((x, y, z + dz), AIR) != AIR:
                raise ValueError("no room for a camel at %s" % ((x, y, z + dz),))
    return {(x, 0, z): pieces_of.jigsaw(NOTHING, NOTHING, CAMEL, "up_south", cells[(x, 0, z)])}


def square():
    """The market with the bell."""
    cells, jigsaws = pieces_of.square(buildings.square(), 9, ((4, 3, VILLAGERS), (-4, -3, VILLAGERS), (-6, 0, GOLEM), (0, 6, CATS)), STYLE)
    return cells, {**jigsaws, **camel(cells, 7, -3)}


def hay(x, z):
    return {(x, 1, z): "hay_block[axis=x]", (x, 2, z): "hay_block[axis=x]", (x, 1, z + 1): "water_cauldron[level=3]"}


def goods(x, z):
    return {(x, 1, z): "barrel[facing=up]", (x, 2, z): "decorated_pot[facing=west]", (x, 1, z + 1): "decorated_pot[facing=west]"}


def lanes():
    """{name: (lane, how often)}"""
    return {
        # A plot on either side, as far from both ends, so that houses keep their distance in whatever way pieces follow each other.
        "straight_01": (Lane(STYLE, 1, 7, 17).path((3, 0), (3.4, 5), (2.6, 11), (3, 16)).plot("west", 0, 4).plot("east", 6, 12)
                        .lamps((6, 4), (0, 12)).join("north", 3, 0).join("south", 3, 16), 12),
        "straight_02": (Lane(STYLE, 2, 7, 17).path((3, 0), (2.6, 6), (3.4, 12), (3, 16)).plot("west", 0, 12).plot("east", 6, 4)
                        .lamps((0, 5)).put(goods(6, 11)).join("north", 3, 0).join("south", 3, 16), 9),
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
    """Where a lane stops: it gets narrower and is lost in the sand."""
    return {
        "terminator_01": (Lane(STYLE, 8, 5, 5).path((2, 0), (2, 4), half=1.45, faint=True).join("north", 2, 0), 2),
        "terminator_02": (Lane(STYLE, 9, 5, 7).path((2, 0), (1.8, 4), (2.2, 6), half=1.45, faint=True).lamps((4, 2)).join("north", 2, 0), 1),
    }


PROCESSORS = pieces_of.bridges(STYLE)


def pieces():
    """{name: (blocks, jigsaw blocks, corners or None, the loot of its chests or None, who stands in it)}"""
    made = {"town_centers/market_square": (*square(), None, None, {})}
    for name, about in HOUSES_BY_NAME.items():
        made["houses/" + name] = (*house(name), None, "kharidian_village_" + about[4], RESIDENTS.get(name, {}))
    for folder, all_ in (("streets", lanes()), ("terminators", ends())):
        for name, (lane, _) in all_.items():
            made["%s/%s" % (folder, name)] = (*lane.made(), None, {})
    return made


def pools():
    return pieces_of.pools(STYLE, "town_centers/market_square", {name: about[5] for name, about in HOUSES_BY_NAME.items()}, NO_HOUSE,
                           {name: weight for name, (_, weight) in lanes().items()}, {name: weight for name, (_, weight) in ends().items()},
                           "wildycraft:street_kharidian")
