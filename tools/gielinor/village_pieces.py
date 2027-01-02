"""What every village is put together from: houses on their ground, lanes, jigsaw blocks and pools. misthalin_village.py and desert_village.py say what is
in them, and village_drawing.py what the buildings are drawn with.

Blocks are drawn without a namespace, which `whole_name` adds. They have the names of 1.20.1, as in structures.py.
"""
import math
import random
from typing import NamedTuple

import names
from village_drawing import AIR, barked, named

STREET, ENTRANCE, INSIDE, NOTHING = "minecraft:street", "minecraft:building_entrance", "minecraft:bottom", "minecraft:empty"
GOLEM, CATS = "minecraft:village/common/iron_golem", "minecraft:village/common/cats"
VOID = "minecraft:structure_void"
# Columns of a building's ground with nothing over them are cleared this far up, and roofs have so much air over them.
OPEN, OVER = 5, 2
# How high the box of a lane is. The game keeps houses out of it, also of those that lie higher or lower on a slope.
LANE_HIGH = 10


class Style(NamedTuple):
    """What the villages of one land have in common."""
    # The folder of their templates, such as misthalin_village, and that of their pools, such as village/misthalin/. The mod Waystones looks for a pool by
    # the second, and has some of its own by the names of vanilla's lands.
    templates: str
    folder: str
    # Their one wood, and which of its logs have bark: see `barked`.
    wood: str
    logs: str
    villagers: str
    # The bare ground around a building.
    earth: str
    # The post of a lamp on a lane. Java builds the rest on it, as its arm has to be level whatever the ground is like.
    lamp: str
    # What draws a lane, as a class of blocks and the name of its method, and all the blocks that it uses.
    drawing: type
    track: str
    tracks: tuple
    # A second set of their templates is in a folder of its own, such as zombie/.
    variant: str = ""

    @property
    def streets(self):
        return "wildycraft:" + self.folder + "streets"

    @property
    def houses(self):
        return "wildycraft:" + self.folder + "houses"

    @property
    def planks(self):
        return whole_name(self.wood + "_planks")


def whole_name(block):
    """A block with its namespace: that of the mod for what the mod adds, such as the parts of its own woods."""
    name = block.split("[")[0]
    return block if ":" in name else ("wildycraft:" if name in names.OURS else "minecraft:") + block


def jigsaw(name, target, pool, front, final, joint="aligned"):
    """A jigsaw block as (block, data)."""
    return ("minecraft:jigsaw[orientation=%s]" % front,
            {"id": "minecraft:jigsaw", "name": name, "target": target, "pool": pool, "joint": joint, "final_state": final})


def someone(cells, x, y, z, pool):
    """Lets villagers, a golem or a cat appear on the floor at y."""
    for up in (1, 2):
        if cells.get((x, y + up, z), AIR) != AIR and "carpet" not in cells[(x, y + up, z)]:
            raise ValueError("no room for anybody at %s: %s" % ((x, y, z), cells[(x, y + up, z)]))
    return {(x, y, z): jigsaw(INSIDE, INSIDE, pool, "up_north", whole_name(cells[(x, y, z)]), "rollable")}


def ground(b, area, style):
    """All blocks of a building on its ground, with the air over it. Its edge is ragged where nothing stands."""
    x0, z0, x1, z1 = area
    cells = {pos: whole_name(named(barked(block, style.logs), style.wood)) for pos, block in b.blocks.items()}
    outside = [pos for pos in cells if not (x0 <= pos[0] <= x1 and z0 <= pos[2] <= z1 and pos[1] >= 0)]
    if outside:
        raise ValueError("beyond its ground: %s" % outside[:3])
    r = random.Random(b.seed)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            top = max((y for y in range(0, 40) if (x, y, z) in cells), default=0)
            is_edge = x in (x0, x1) or z in (z0, z1)
            if (x, 0, z) not in cells and not (is_edge and top == 0 and r.random() < 0.5):
                cells[(x, 0, z)] = style.earth
            for y in range(1, max(OPEN, top + OVER if top > 3 else 0) + 1):
                cells.setdefault((x, y, z), AIR)
    return cells


def house(drawn, area, way, people, style):
    """The blocks and the jigsaw blocks of a house. way: the X of the way to its door. people: where its villagers appear."""
    cells = ground(drawn, area, style)
    front = (way, 1, area[3])
    there = cells[front]
    cells[(way, 0, area[3])] = cells.get((way, 0, area[3])) or "minecraft:dirt_path"
    jigsaws = {front: jigsaw(ENTRANCE, ENTRANCE, NOTHING, "south_up", VOID if there == AIR else there)}
    for x, y, z in people:
        jigsaws.update(someone(cells, x, y, z, style.villagers))
    return cells, jigsaws


def square(drawn, size, people, style):
    """The middle of a village, from -size to size. A lane leaves on every side. people: (x, z, pool)."""
    cells = ground(drawn, (-size, -size, size, size), style)
    jigsaws = {(x, 1, z): jigsaw(STREET, STREET, style.streets, side + "_up", VOID)
               for side, x, z in (("north", 0, -size), ("south", 0, size), ("west", -size, 0), ("east", size, 0))}
    for x, z, pool_ in people:
        jigsaws.update(someone(cells, x, 0, z, pool_))
    return cells, jigsaws


# ---- Lanes ----

SIDES = {"north": (0, 1), "south": (0, -1), "west": (1, 0), "east": (-1, 0)}


class Lane:
    """A piece of a lane, which takes the height of the ground in every column. Nothing but track is drawn, so that the land goes on beside it."""

    def __init__(self, style, seed, wide, long):
        self.style = style
        self.b, self.wide, self.long, self.cells, self.jigsaws = style.drawing(seed), wide, long, {}, {}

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
                    self.cells.setdefault((x, 0, z), getattr(self.b, self.style.track)(x, 0, z))

    def join(self, side, x, z):
        """Another piece of the lane follows."""
        self.jigsaws[(x, 1, z)] = jigsaw(STREET, STREET, self.style.streets, side + "_up", VOID)
        return self

    def plot(self, side, x, z):
        """A house with its door to the lane, and the way there."""
        dx, dz = SIDES[side]
        self.path((x, z), (x + 3 * dx, z + 3 * dz), half=1.05)
        self.jigsaws[(x, 1, z)] = jigsaw(ENTRANCE, ENTRANCE, self.style.houses, side + "_up", VOID)
        return self

    def lamps(self, *places):
        for x, z in places:
            self.put({(x, 1, z): self.style.lamp})
        return self

    def put(self, blocks):
        for pos, block in blocks.items():
            if (pos[0], 0, pos[2]) in self.cells or pos in self.cells:
                raise ValueError("%s stands in the way at %s" % (block, pos))
        self.cells.update(blocks)
        return self

    def made(self):
        return {pos: whole_name(block) for pos, block in self.cells.items()}, self.jigsaws, ((0, 0, 0), (self.wide - 1, LANE_HIGH - 1, self.long - 1))


def bridges(style):
    """Water carries a lane on boards."""
    return {"processors": [{"processor_type": "minecraft:rule", "rules": [
        {"input_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:" + track},
         "location_predicate": {"predicate_type": "minecraft:block_match", "block": "minecraft:water"},
         "output_state": {"Name": style.planks}} for track in style.tracks]}]}


def waystones(style, building):
    """If the optional mod Waystones is set to put one of its waystones in every village, it draws the first house of each from this pool instead, which it finds
    by the name of ours. It is the same as the one it has for vanilla's villages of that kind. Without that mod, nothing ever uses it. In its usual setting it
    adds the same building to the pool of the houses, which the Java class VillageWaystones sees to."""
    return {"fallback": style.houses, "elements": [{"weight": 1, "element": {
        "element_type": "minecraft:legacy_single_pool_element", "location": building, "projection": "rigid", "processors": {"processors": []}}}]}


# ---- Abandoned villages ----


def becomes(after, predicate, **more):
    return {"input_predicate": {"predicate_type": "minecraft:" + predicate, **more}, "location_predicate": {"predicate_type": "minecraft:always_true"},
            "output_state": {"Name": "minecraft:" + after}}


def wear(webs, cold=()):
    """Takes the doors and lanterns, puts out the fires and leaves cobwebs, much as vanilla's zombie_desert. webs: {block: how often one is in its place}
    cold: kinds of furnaces that burn elsewhere and no longer do here. They face south."""
    return {"processors": [{"processor_type": "minecraft:rule", "rules": [
        becomes("air", "tag_match", tag="minecraft:doors"), becomes("air", "block_match", block="minecraft:lantern"),
        # The fire below a chimney, whose smoke one would see from afar.
        {**becomes("campfire", "block_match", block="minecraft:campfire"),
         "output_state": {"Name": "minecraft:campfire", "Properties": {"facing": "south", "lit": "false", "signal_fire": "true", "waterlogged": "false"}}},
        *({**becomes(kind, "blockstate_match", block_state={"Name": "minecraft:" + kind, "Properties": {"facing": "south", "lit": "true"}}),
           "output_state": {"Name": "minecraft:" + kind, "Properties": {"facing": "south", "lit": "false"}}} for kind in cold),
        *(becomes("cobweb", "random_block_match", block=block, probability=share) for block, share in webs.items())]}]}


# ---- Pools ----


def element(style, name, projection, processors=NOTHING):
    # The Java class VillagePiece, which asks VillagePlan whether the piece suits its place.
    return {"element_type": "wildycraft:village_piece", "location": "wildycraft:%s/%s%s" % (style.templates, style.variant, name), "projection": projection,
            "processors": processors}


def pool(entries, fallback=NOTHING):
    return {"fallback": fallback, "elements": [{"weight": weight, "element": each} for each, weight in entries]}


def pools(style, center, houses, no_house, lanes, ends, processors, wear=NOTHING):
    """The four pools of a village. houses, lanes and ends: {name: how often}. no_house: how often a plot stays empty. wear: the processors of all that is no lane."""
    ending = "wildycraft:" + style.folder + "terminators"
    return {
        style.folder + "town_centers": pool([(element(style, center, "rigid", wear), 1)]),
        style.folder + "streets": pool([(element(style, "streets/" + name, "terrain_matching", processors), weight) for name, weight in lanes.items()], ending),
        style.folder + "houses": pool([*((element(style, "houses/" + name, "rigid", wear), weight) for name, weight in houses.items()),
                                       ({"element_type": "minecraft:empty_pool_element"}, no_house)], ending),
        style.folder + "terminators": pool([(element(style, "terminators/" + name, "terrain_matching", processors), weight)
                                            for name, weight in ends.items()]),
    }


def both_kinds(living, lost, style, abandoned, often, seldom):
    """The pools of villages with people and of abandoned ones, which only share the one that the square is drawn from."""
    squares = [(living[style.folder + "town_centers"], often), (lost.pop(abandoned.folder + "town_centers"), seldom)]
    return {**living, **lost, style.folder + "town_centers": pool([(each["elements"][0]["element"], weight) for each, weight in squares])}
