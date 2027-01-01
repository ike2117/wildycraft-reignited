"""The villages of the Fremennik in the icelands: a square with a fire and a bell, lanes, and the houses of fremennik_buildings.py, all in spruce.

They are put together like those of Misthalin: see misthalin_village.py and village_pieces.py. VillageStyle in Java has what they are finished with.

Their pools are named after the Fremennik and not "snowy", as the mod Waystones has pools of its own by that name. One village in fifty is abandoned: see
desert_village.py.
"""
import fremennik_buildings as buildings
import fremennik_drawing
import fremennik_rellekka
import village_pieces as pieces_of
from fremennik_drawing import Blocks
from village_pieces import CATS, GOLEM, NOTHING, Lane, Style

WOOD = "spruce"
# Dark bark, which one sees from afar in the snow. "posts" keeps the beams between them pale: see LOGS in village_drawing.py.
LOGS = "bark"
FOLDER = "village/fremennik/"
STYLE = Style(templates="fremennik_village", folder=FOLDER, wood=WOOD, logs=LOGS, villagers="minecraft:village/snowy/villagers", earth="minecraft:snow_block",
              lamp="cobbled_deepslate_wall", drawing=Blocks, track="snowy_track", tracks=("dirt_path", "gravel"))
ABANDONED = STYLE._replace(variant="zombie/", folder=FOLDER + "zombie/", villagers="minecraft:village/snowy/zombie/villagers")
LIVING, LOST = 49, 1


def resident(kind, profession, **more):
    return {(0, 2, -8): {"id": kind, "OnGround": 1, "Motion": [0.0, -0.0784000015258789, 0.0], **more,
                         "VillagerData": {"type": "minecraft:snow", "profession": profession, "level": 1}}}


# Who stands in front of the shrine's altar: see RESIDENTS in desert_village.py.
RESIDENTS = {
    STYLE: {"stave_shrine": resident("minecraft:villager", "minecraft:none")},
    ABANDONED: {"stave_shrine": resident("minecraft:zombie_villager", "wildycraft:monk", PersistenceRequired=1)},
}

# As HOUSES_BY_NAME in misthalin_village.py, which explains the weights.
HOUSES_BY_NAME = {
    "stave_shrine": (buildings.stave_shrine, (-9, -11, 9, 10), 0, [], "shrine", 46),
    "smithy": (buildings.smithy, (-7, -6, 7, 6), 2, [(2, 0, 1)], "smithy", 51),
    "seer_house": (buildings.seer_house, (-6, -6, 6, 7), 0, [(0, 0, 1)], "merchant", 38),
    "smokehouse": (buildings.smokehouse, (-7, -7, 7, 7), -1, [(-1, 0, 2)], "granary", 57),
    "furrier": (buildings.furrier, (-7, -6, 6, 6), -1, [(-1, 0, 2)], "house", 51),
    "quarry_shed": (buildings.quarry_shed, (-6, -6, 6, 6), 2, [(1, 0, 0)], "house", 41),
    "hearth_house": (buildings.hearth_house, (-6, -6, 6, 6), 0, [(0, 0, 2)], "house", 49),
    "turf_hut": (buildings.turf_hut, (-5, -5, 5, 5), -2, [(-1, 0, 1)], "house", 29),
}
NO_HOUSE = 17


def cloth(name):
    """What is painted on the banners of a piece: {colour: patterns}, as of 1.20.1. Those of a stall have a ragged hem."""
    if "market_square" in name:
        return {"blue": CLAN, **{colour: (("bts", "light_blue" if colour == "cyan" else "white"),) for colour in ("cyan", "brown")}}
    return {"blue": CLAN}


# The arms of the clan: a white lozenge with a cross of ice in it.
CLAN = (("mr", "white"), ("sc", "light_blue"), ("bo", "white"))


def is_rellekka():
    """Whether the three pieces of fremennik_rellekka.py are in use."""
    if fremennik_drawing.LOOK not in fremennik_drawing.LOOKS:
        raise ValueError("choose from %s" % (fremennik_drawing.LOOKS,))
    return fremennik_drawing.LOOK == "RELLEKKA"


def house(name, style=STYLE):
    """The blocks and the jigsaw blocks of a house."""
    draw, area, way, people, _, _ = HOUSES_BY_NAME[name]
    draw = fremennik_rellekka.HOUSES.get(name, draw) if is_rellekka() else draw
    return pieces_of.house(draw(), area, way, people, style)


def square(style=STYLE):
    """The place with the fire. Only cats stay where nobody lives."""
    people = ((4, 2, style.villagers), (-4, -2, style.villagers), (1, 6, CATS))
    golem = () if style is ABANDONED else ((-6, 1, GOLEM),)
    drawn = fremennik_rellekka.square() if is_rellekka() else buildings.square()
    return pieces_of.square(drawn, 9, (*people, *golem), style)


def goods(x, z):
    return {(x, 1, z): "barrel[facing=up]", (x, 2, z): "barrel[facing=east]", (x, 1, z + 1): "hay_block[axis=x]"}


def water(x, z):
    return {(x, 1, z): "hay_block[axis=x]", (x, 2, z): "hay_block[axis=x]", (x, 1, z + 1): "water_cauldron[level=3]"}


def lanes(style=STYLE):
    """{name: (lane, how often)}. Their shapes are those that VillagePlan in Java keeps apart, as in the other villages."""
    return {
        "straight_01": (Lane(style, 1, 7, 17).path((3, 0), (3.4, 5), (2.6, 11), (3, 16)).plot("west", 0, 4).plot("east", 6, 12)
                        .lamps((6, 4), (0, 12)).join("north", 3, 0).join("south", 3, 16), 12),
        "straight_02": (Lane(style, 2, 7, 17).path((3, 0), (2.6, 6), (3.4, 12), (3, 16)).plot("west", 0, 12).plot("east", 6, 4)
                        .lamps((0, 5)).put(goods(6, 11)).join("north", 3, 0).join("south", 3, 16), 9),
        "straight_03": (Lane(style, 3, 7, 15).path((3, 0), (3.3, 7), (3, 14)).plot("east", 6, 7).lamps((0, 3)).put(water(0, 9))
                        .join("north", 3, 0).join("south", 3, 14), 6),
        "corner_01": (Lane(style, 4, 9, 9).path((4, 8), (4.1, 5.4), (2.8, 4), (0, 4)).plot("north", 4, 0).plot("east", 8, 4).lamps((1, 7), (8, 0))
                      .join("south", 4, 8).join("west", 0, 4), 6),
        "tee_01": (Lane(style, 5, 17, 9).path((0, 4), (8, 4.4), (16, 4)).path((8, 4), (8, 8)).plot("north", 8, 0).lamps((11, 7), (4, 1))
                   .join("west", 0, 4).join("east", 16, 4).join("south", 8, 8), 6),
        "cross_01": (Lane(style, 6, 9, 9).path((0, 4), (8, 4)).path((4, 0), (4, 8)).lamps((1, 1), (7, 7))
                     .join("west", 0, 4).join("east", 8, 4).join("north", 4, 0).join("south", 4, 8), 6),
        "end_01": (Lane(style, 7, 11, 13).path((5, 12), (5, 5.5), half=1.5).path((5, 5), (5, 5.5), half=2.7).plot("north", 5, 0).plot("west", 0, 5).plot("east", 10, 5)
                   .lamps((1, 1), (9, 9)).join("south", 5, 12), 4),
    }


def ends(style=STYLE):
    """Where a lane stops: it gets narrower and is lost in the snow."""
    return {
        "terminator_01": (Lane(style, 8, 5, 5).path((2, 0), (2, 4), half=1.45, faint=True).join("north", 2, 0), 2),
        "terminator_02": (Lane(style, 9, 5, 7).path((2, 0), (1.8, 4), (2.2, 6), half=1.45, faint=True).lamps((4, 2)).join("north", 2, 0), 1),
    }


PROCESSORS = pieces_of.bridges(STYLE)
WAYSTONES = pieces_of.waystones(STYLE, "waystones:village/common/waystone")
# What time has done to an abandoned village: see WEAR in desert_village.py.
WEBS = {"minecraft:spruce_planks": 0.08, "minecraft:stripped_spruce_wood": 0.06, "minecraft:cobbled_deepslate": 0.08, "minecraft:deepslate_bricks": 0.08,
        "minecraft:spruce_stairs": 0.06, "minecraft:spruce_slab": 0.08}
WEAR = pieces_of.wear(WEBS)


def pieces():
    """{name: (blocks, jigsaw blocks, corners or None, the loot of its chests or None, who stands in it)}"""
    made = {}
    for style in (STYLE, ABANDONED):
        made[style.variant + "town_centers/market_square"] = (*square(style), None, None, {})
        for name, about in HOUSES_BY_NAME.items():
            made["%shouses/%s" % (style.variant, name)] = (*house(name, style), None, "fremennik_village_" + about[4], RESIDENTS[style].get(name, {}))
        for folder, all_ in (("streets", lanes(style)), ("terminators", ends(style))):
            for name, (lane, _) in all_.items():
                made["%s%s/%s" % (style.variant, folder, name)] = (*lane.made(), None, {})
    return made


def pools_of(style, wear=NOTHING):
    return pieces_of.pools(style, "town_centers/market_square", {name: about[5] for name, about in HOUSES_BY_NAME.items()}, NO_HOUSE,
                           {name: weight for name, (_, weight) in lanes(style).items()}, {name: weight for name, (_, weight) in ends(style).items()},
                           "wildycraft:street_fremennik", wear)


def pools():
    """Those of both kinds of village, which only share the one that the square is drawn from."""
    return pieces_of.both_kinds(pools_of(STYLE), pools_of(ABANDONED, "wildycraft:zombie_fremennik"), STYLE, ABANDONED, LIVING, LOST)
