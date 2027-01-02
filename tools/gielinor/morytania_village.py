"""The villages of Morytania's forest, after Canifis: a green with a bell and a dead tree, a winding path, and the houses of morytania_buildings.py, all in willow.

They are put together like those of Misthalin: see misthalin_village.py and village_pieces.py. VillageStyle in Java has what they are finished with. None is
abandoned.

Vanilla has no villagers of the swamp in its templates, so the pool of those is our own. They have a tag, by which one can tell who was born a villager of
Morytania. The Monk does not have it, as it is not one of them.
"""
import morytania_buildings as buildings
import village_pieces as pieces_of
from morytania_drawing import EDGE, LAMP, TRACK, Blocks
from village_pieces import AIR, CATS, Style

WOOD = "willow"
FOLDER = "village/morytania/"
VILLAGERS = "wildycraft:village/morytania/villagers"
STYLE = Style(templates="morytania_village", folder=FOLDER, wood=WOOD, logs="bark", villagers=VILLAGERS, earth="minecraft:grass_block", lamp=LAMP,
              drawing=Blocks, track="path", tracks=(TRACK,))
CLOTHES = "minecraft:swamp"
TAG = "wildycraft:morytania_villager"


def villager(profession="minecraft:none", **more):
    """One that stands on the ground and is pulled down from its first tick: see RESIDENTS in misthalin_village.py."""
    return {"id": "minecraft:villager", "OnGround": 1, "Motion": [0.0, -0.0784000015258789, 0.0], **more,
            "VillagerData": {"type": CLOTHES, "profession": profession, "level": 1}}


# Who stands in front of the altar from the start, and becomes the Monk.
RESIDENTS = {"chapel": {(0, 5, -7): villager()}}
# Who appears in the other houses and on the green, as often as in vanilla's villages.
PEOPLE = {
    "unemployed": (villager(Tags=[TAG]), 10),
    "nitwit": (villager("minecraft:nitwit", Tags=[TAG]), 1),
    "baby": (villager(Age=-24000, Tags=[TAG]), 1),
}

# As HOUSES_BY_NAME in misthalin_village.py, which explains the weights.
HOUSES_BY_NAME = {
    "chapel": (buildings.chapel, (-9, -11, 9, 11), 0, [], "chapel", 41),
    "tavern": (buildings.tavern, (-11, -7, 11, 9), 4, [(-3, 2, -2)], "merchant", 43),
    "butcher": (buildings.butcher, (-7, -9, 7, 7), 2, [(3, 3, -2)], "granary", 40),
    "counting_house": (buildings.counting_house, (-7, -7, 7, 7), -4, [(0, 3, -1)], "merchant", 36),
    "haberdasher": (buildings.haberdasher, (-7, -6, 7, 6), -3, [(2, 3, 0)], "house", 38),
    "smithy": (buildings.smithy, (-7, -7, 7, 7), 3, [(3, 2, 1)], "smithy", 34),
    "general_store": (buildings.general_store, (-8, -6, 8, 6), -3, [(0, 2, 0)], "granary", 34),
    "stilt_cottage": (buildings.stilt_cottage, (-5, -5, 5, 5), 0, [(0, 3, 0)], "house", 24),
}
NO_HOUSE = 14


def cloth(name):
    """What is painted on the banners beside the altar. The white ones are plain: hides and linen."""
    return {"red": (("mr", "light_gray"), ("bo", "black"))}


def house(name):
    """The blocks and the jigsaw blocks of a house."""
    draw, area, way, people, _, _ = HOUSES_BY_NAME[name]
    return pieces_of.house(draw(), area, way, people, STYLE)


def square():
    """The green. No golem guards it."""
    return pieces_of.square(buildings.square(), 9, ((4, 3, VILLAGERS), (-4, -3, VILLAGERS), (2, 6, CATS)), STYLE)


class Lane(pieces_of.Lane):
    """A lane between edges of mud, which are no part of the track: they stay on the ground wherever that is raised."""

    def made(self):
        track = [(x, z) for (x, y, z), block in self.cells.items() if block == TRACK]
        for x, z in track:
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                beside = (x + dx, 0, z + dz)
                if 0 <= beside[0] < self.wide and 0 <= beside[2] < self.long and self.b.noise(*beside, 2.4, 17) > 0.42:
                    self.cells.setdefault(beside, EDGE)
        return super().made()


def goods(x, z):
    return {(x, 1, z): "barrel[facing=up]", (x, 2, z): "barrel[facing=up]", (x, 1, z + 1): "barrel[facing=east]"}


def mushroom(x, z):
    return {(x, 1, z): "sandstone_wall", (x, 2, z): "green_terracotta"}


def water(x, z):
    return {(x, 1, z): "water_cauldron[level=3]", (x, 1, z + 1): "barrel[facing=up]"}


def lanes():
    """{name: (lane, how often)}. Their shapes are those that VillagePlan in Java keeps apart, as in the other villages."""
    return {
        "straight_01": (Lane(STYLE, 1, 7, 17).path((3, 0), (3.6, 5), (2.4, 11), (3, 16)).plot("west", 0, 4).plot("east", 6, 12)
                        .lamps((6, 4), (0, 12)).put(mushroom(0, 8)).join("north", 3, 0).join("south", 3, 16), 12),
        "straight_02": (Lane(STYLE, 2, 7, 17).path((3, 0), (2.4, 6), (3.6, 12), (3, 16)).plot("west", 0, 12).plot("east", 6, 4)
                        .lamps((0, 5)).put(goods(6, 8)).join("north", 3, 0).join("south", 3, 16), 9),
        "straight_03": (Lane(STYLE, 3, 7, 15).path((3, 0), (3.3, 7), (3, 14)).plot("east", 6, 7).lamps((0, 3)).put(water(0, 9))
                        .join("north", 3, 0).join("south", 3, 14), 6),
        "corner_01": (Lane(STYLE, 4, 9, 9).path((4, 8), (4.1, 5.4), (2.8, 4), (0, 4)).plot("north", 4, 0).plot("east", 8, 4).lamps((1, 7), (8, 0))
                      .join("south", 4, 8).join("west", 0, 4), 6),
        "tee_01": (Lane(STYLE, 5, 17, 9).path((0, 4), (8, 4.4), (16, 4)).path((8, 4), (8, 8)).plot("north", 8, 0).lamps((11, 7), (4, 1))
                   .put(mushroom(3, 7)).join("west", 0, 4).join("east", 16, 4).join("south", 8, 8), 6),
        "cross_01": (Lane(STYLE, 6, 9, 9).path((0, 4), (8, 4)).path((4, 0), (4, 8)).lamps((1, 1), (7, 7))
                     .join("west", 0, 4).join("east", 8, 4).join("north", 4, 0).join("south", 4, 8), 6),
        "end_01": (Lane(STYLE, 7, 11, 13).path((5, 12), (5, 5.5), half=1.5).path((5, 5), (5, 5.5), half=2.7).plot("north", 5, 0).plot("west", 0, 5).plot("east", 10, 5)
                   .lamps((1, 1), (9, 9)).put(mushroom(1, 9)).join("south", 5, 12), 4),
    }


def ends():
    """Where a lane stops: it gets narrower and is lost in the mud."""
    return {
        "terminator_01": (Lane(STYLE, 8, 5, 5).path((2, 0), (2, 4), half=1.45, faint=True).join("north", 2, 0), 2),
        "terminator_02": (Lane(STYLE, 9, 5, 7).path((2, 0), (1.8, 4), (2.2, 6), half=1.45, faint=True).lamps((4, 2)).join("north", 2, 0), 1),
    }


def bridges():
    """Boards carry a lane over water, whose mud stays where the land is. The game only lowers a lane to the ground after these rules, which would look for water at the height
    that its piece was joined at. So it is lowered before them here, in the same way. Doing that twice changes nothing."""
    made = pieces_of.bridges(STYLE)
    made["processors"].insert(0, {"processor_type": "minecraft:gravity", "heightmap": "WORLD_SURFACE_WG", "offset": -1})
    made["processors"][1]["rules"].append({
        "input_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:" + EDGE},
        "location_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:water"},
        "output_state": {"Name": "minecraft:water", "Properties": {"level": "0"}}})
    return made


PROCESSORS = bridges()
WAYSTONES = pieces_of.waystones(STYLE, "waystones:village/common/waystone")


def person(name):
    """A piece with nobody but one villager in it, which stands on the floor of a house or on the ground."""
    jigsaw = pieces_of.jigsaw(pieces_of.INSIDE, pieces_of.INSIDE, pieces_of.NOTHING, "down_north", AIR, "rollable")
    return {}, {(0, 0, 0): jigsaw}, None, None, {(0, 0, 0): PEOPLE[name][0]}


def pieces():
    """{name: (blocks, jigsaw blocks, corners or None, the loot of its chests or None, who stands in it)}"""
    made = {"town_centers/market_square": (*square(), None, None, {})}
    for name, about in HOUSES_BY_NAME.items():
        made["houses/" + name] = (*house(name), None, "morytania_village_" + about[4], RESIDENTS.get(name, {}))
    for folder, all_ in (("streets", lanes()), ("terminators", ends())):
        for name, (lane, _) in all_.items():
            made["%s/%s" % (folder, name)] = (*lane.made(), None, {})
    for name in PEOPLE:
        made["villagers/" + name] = person(name)
    return made


def pools():
    people = pieces_of.pool([({"element_type": "minecraft:single_pool_element", "location": "wildycraft:%s/villagers/%s" % (STYLE.templates, name),
                               "projection": "rigid", "processors": pieces_of.NOTHING}, weight) for name, (_, weight) in PEOPLE.items()])
    return {**pieces_of.pools(STYLE, "town_centers/market_square", {name: about[5] for name, about in HOUSES_BY_NAME.items()}, NO_HOUSE,
                              {name: weight for name, (_, weight) in lanes().items()}, {name: weight for name, (_, weight) in ends().items()},
                              "wildycraft:street_morytania"),
            FOLDER + "villagers": people}
