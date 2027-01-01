"""The villages of the Kharidian Desert: a market under a copper dome, lanes, and the houses of desert_buildings.py, all in palm wood.

They are put together like those of Misthalin: see misthalin_village.py and village_pieces.py. VillageStyle in
Java has what they are finished with.

Their pools are named after the Kharidian Desert and not just "desert": the mod Waystones finds a pool of its own by the folder's name, and has one for vanilla's
desert, which ours would take the place of.

One village in fifty is abandoned, as in vanilla's deserts: the same buildings with zombies in them, without doors and lights and full of cobwebs.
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
# The abandoned ones. Their pieces join each other alone, so the square decides for the whole village. 1.20.1 has no other way for that than templates of their own.
ABANDONED = STYLE._replace(variant="zombie/", folder=FOLDER + "zombie/", villagers="minecraft:village/desert/zombie/villagers")
# How often the square is that of a village with people and of one without: as in vanilla.
LIVING, LOST = 49, 1


def resident(kind, profession, **more):
    return {(0, 2, -8): {"id": kind, "OnGround": 1, "Motion": [0.0, -0.0784000015258789, 0.0], **more,
                         "VillagerData": {"type": "minecraft:desert", "profession": profession, "level": 1}}}


# Who stands in front of the sanctuary's altar from the start and becomes the Monk. RESIDENTS in misthalin_village.py says why this is no jigsaw block.
# In an abandoned one that is the Monk as a zombie, who stays until somebody comes and can be cured.
RESIDENTS = {
    STYLE: {"sanctuary": resident("minecraft:villager", "minecraft:none")},
    ABANDONED: {"sanctuary": resident("minecraft:zombie_villager", "wildycraft:monk", PersistenceRequired=1)},
}

# As HOUSES_BY_NAME in misthalin_village.py, which explains the weights. These add up to 136 draws with NO_HOUSE: one more for a waystone puts one in 48% of
# 794 planned villages, and in 46% of 956 of vanilla's desert on the same ground. With 166 as in Misthalin it was 41% of 264. The
# sanctuary has more of them than a church, as a building of its size is more often left out on dunes. So a good half of the villages have one, as in Misthalin.
HOUSES_BY_NAME = {
    "sanctuary": (buildings.sanctuary, (-10, -11, 10, 12), 0, [], "sanctuary", 38),
    "merchant": (buildings.merchant, (-6, -6, 6, 7), 0, [(0, 0, -1)], "merchant", 7),
    "courtyard_house": (buildings.courtyard_house, (-6, -6, 6, 6), -1, [(-1, 0, -2)], "house", 13),
    "smithy": (buildings.smithy, (-7, -6, 7, 6), 3, [(2, 0, 0)], "smithy", 8),
    "spice_store": (buildings.spice_store, (-6, -7, 6, 7), -3, [(-2, 0, -3)], "granary", 12),
    "terrace_house": (buildings.terrace_house, (-6, -6, 6, 6), -3, [(1, 0, -1)], "house", 13),
    "mason": (buildings.mason, (-7, -7, 6, 6), -2, [(-2, 0, -2)], "house", 12),
    "low_house": (buildings.low_house, (-5, -5, 5, 5), 0, [(0, 0, -1)], "house", 17),
}
NO_HOUSE = 16


def cloth(name):
    """What is painted on the banners of a piece: {colour: patterns}, as of 1.20.1. Those on the edge of an awning have a zigzag for a hem,
    in the other colour of the cloth."""
    name = name.removeprefix(ABANDONED.variant)
    if name == "houses/sanctuary":
        return {"blue": (("mr", "white"), ("bo", "yellow"))}
    hem = {"merchant": "blue", "smithy": "orange", "terrace_house": "cyan", "mason": "red"}.get(name.split("/")[1], "yellow")
    return {"white": (("bts", hem),), **{colour: (("bts", "white"),) for colour in ("red", "yellow", "blue", "orange", "cyan")}}


def house(name, style=STYLE):
    """The blocks and the jigsaw blocks of a house."""
    draw, area, way, people, _, _ = HOUSES_BY_NAME[name]
    return pieces_of.house(draw(), area, way, people, style)


def camel(cells, x, z):
    """Lets a camel appear on the floor. Its piece of vanilla's is two blocks long and four high and, unlike that of a villager, looks for a jigsaw block
    without a name that says which way it lies."""
    for dz in (-1, 0, 1):
        for y in range(1, 5):
            if cells.get((x, y, z + dz), AIR) != AIR:
                raise ValueError("no room for a camel at %s" % ((x, y, z + dz),))
    return {(x, 0, z): pieces_of.jigsaw(NOTHING, NOTHING, CAMEL, "up_south", cells[(x, 0, z)])}


def square(style=STYLE):
    """The market with the bell. Only cats stay where nobody lives."""
    people = ((4, 3, style.villagers), (-4, -3, style.villagers), (0, 6, CATS))
    if style is ABANDONED:
        return pieces_of.square(buildings.square(), 9, people, style)
    cells, jigsaws = pieces_of.square(buildings.square(), 9, (*people, (-6, 0, GOLEM)), style)
    return cells, {**jigsaws, **camel(cells, 7, -3)}


def hay(x, z):
    return {(x, 1, z): "hay_block[axis=x]", (x, 2, z): "hay_block[axis=x]", (x, 1, z + 1): "water_cauldron[level=3]"}


def goods(x, z):
    return {(x, 1, z): "barrel[facing=up]", (x, 2, z): "decorated_pot[facing=west]", (x, 1, z + 1): "decorated_pot[facing=west]"}


def lanes(style=STYLE):
    """{name: (lane, how often)}"""
    return {
        # A plot on either side, as far from both ends, so that houses keep their distance in whatever way pieces follow each other.
        "straight_01": (Lane(style, 1, 7, 17).path((3, 0), (3.4, 5), (2.6, 11), (3, 16)).plot("west", 0, 4).plot("east", 6, 12)
                        .lamps((6, 4), (0, 12)).join("north", 3, 0).join("south", 3, 16), 12),
        "straight_02": (Lane(style, 2, 7, 17).path((3, 0), (2.6, 6), (3.4, 12), (3, 16)).plot("west", 0, 12).plot("east", 6, 4)
                        .lamps((0, 5)).put(goods(6, 11)).join("north", 3, 0).join("south", 3, 16), 9),
        "straight_03": (Lane(style, 3, 7, 15).path((3, 0), (3.3, 7), (3, 14)).plot("east", 6, 7).lamps((0, 3)).put(hay(0, 9))
                        .join("north", 3, 0).join("south", 3, 14), 6),
        "corner_01": (Lane(style, 4, 9, 9).path((4, 8), (4.1, 5.4), (2.8, 4), (0, 4)).plot("north", 4, 0).plot("east", 8, 4).lamps((1, 7), (8, 0))
                      .join("south", 4, 8).join("west", 0, 4), 6),
        "tee_01": (Lane(style, 5, 17, 9).path((0, 4), (8, 4.4), (16, 4)).path((8, 4), (8, 8)).plot("north", 8, 0).lamps((11, 7), (4, 1))
                   .join("west", 0, 4).join("east", 16, 4).join("south", 8, 8), 6),
        "cross_01": (Lane(style, 6, 9, 9).path((0, 4), (8, 4)).path((4, 0), (4, 8)).lamps((1, 1), (7, 7))
                     .join("west", 0, 4).join("east", 8, 4).join("north", 4, 0).join("south", 4, 8), 6),
        # It ends at a small green, which leaves room for what is large.
        "end_01": (Lane(style, 7, 11, 13).path((5, 12), (5, 5.5), half=1.5).path((5, 5), (5, 5.5), half=2.7).plot("north", 5, 0).plot("west", 0, 5).plot("east", 10, 5)
                   .lamps((1, 1), (9, 9)).join("south", 5, 12), 4),
    }


def ends(style=STYLE):
    """Where a lane stops: it gets narrower and is lost in the sand."""
    return {
        "terminator_01": (Lane(style, 8, 5, 5).path((2, 0), (2, 4), half=1.45, faint=True).join("north", 2, 0), 2),
        "terminator_02": (Lane(style, 9, 5, 7).path((2, 0), (1.8, 4), (2.2, 6), half=1.45, faint=True).lamps((4, 2)).join("north", 2, 0), 1),
    }


PROCESSORS = pieces_of.bridges(STYLE)
WAYSTONES = pieces_of.waystones(STYLE, "waystones:village/desert/waystone")


def becomes(after, predicate, **more):
    return {"input_predicate": {"predicate_type": "minecraft:" + predicate, **more}, "location_predicate": {"predicate_type": "minecraft:always_true"},
            "output_state": {"Name": "minecraft:" + after}}


# What time has done to an abandoned village, much as in vanilla's zombie_desert. Plain sandstone stays, as there: it is the ground around the buildings.
WEBS = {"minecraft:smooth_sandstone": 0.08, "minecraft:cut_sandstone": 0.1, "minecraft:smooth_quartz": 0.08, "minecraft:terracotta": 0.08,
        "minecraft:smooth_sandstone_stairs": 0.08, "minecraft:smooth_sandstone_slab": 0.08, "wildycraft:palm_planks": 0.08}
WEAR = {"processors": [{"processor_type": "minecraft:rule", "rules": [
    becomes("air", "tag_match", tag="minecraft:doors"), becomes("air", "block_match", block="minecraft:lantern"),
    # The fire below a chimney, whose smoke one would see from afar.
    {**becomes("campfire", "block_match", block="minecraft:campfire"),
     "output_state": {"Name": "minecraft:campfire", "Properties": {"facing": "south", "lit": "false", "signal_fire": "true", "waterlogged": "false"}}},
    *(becomes("cobweb", "random_block_match", block=block, probability=share) for block, share in WEBS.items())]}]}


def pieces():
    """{name: (blocks, jigsaw blocks, corners or None, the loot of its chests or None, who stands in it)}"""
    made = {}
    for style in (STYLE, ABANDONED):
        made[style.variant + "town_centers/market_square"] = (*square(style), None, None, {})
        for name, about in HOUSES_BY_NAME.items():
            made["%shouses/%s" % (style.variant, name)] = (*house(name, style), None, "kharidian_village_" + about[4], RESIDENTS[style].get(name, {}))
        for folder, all_ in (("streets", lanes(style)), ("terminators", ends(style))):
            for name, (lane, _) in all_.items():
                made["%s%s/%s" % (style.variant, folder, name)] = (*lane.made(), None, {})
    return made


def pools_of(style, wear=NOTHING):
    return pieces_of.pools(style, "town_centers/market_square", {name: about[5] for name, about in HOUSES_BY_NAME.items()}, NO_HOUSE,
                           {name: weight for name, (_, weight) in lanes(style).items()}, {name: weight for name, (_, weight) in ends(style).items()},
                           "wildycraft:street_kharidian", wear)


def pools():
    """Those of both kinds of village, which only share the one that the square is drawn from."""
    living, lost = pools_of(STYLE), pools_of(ABANDONED, "wildycraft:zombie_kharidian")
    squares = [(living[FOLDER + "town_centers"], LIVING), (lost.pop(ABANDONED.folder + "town_centers"), LOST)]
    centers = pieces_of.pool([(each["elements"][0]["element"], weight) for each, weight in squares])
    return {**living, **lost, FOLDER + "town_centers": centers}
