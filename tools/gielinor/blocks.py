"""Gielinor's own woods, saplings, mushrooms and burnt ground: block states, models, loot, recipes and tags. Other ground is vanilla's.

The Java class GielinorBlocks registers the same blocks. Textures are not made here.
What the woods are made into, such as planks, is in woods.py, and what cinder is made into in stones.py. The obelisk's blocks are in obelisk_blocks.py,
and those of the villages in village_blocks.py.
"""
import obelisk_blocks
import stones
import village_blocks
import woods

# How a block looks. "column" has ends of its own and lies any way, and its ends have bark where it grew,
# "cap" has pale flesh below, "tinted_leaves" take the biome's foliage colour, "plant" is two crossed planes and has no item,
# "starry_leaves" have stars that shine at night and are turned at random, so that they do not all twinkle at once,
# "ground" is turned and mirrored at random, as stone is,
# "sapling" is two crossed planes with a flat item, and "starry_sapling" the same with stars that shine at night.
BLOCKS = {
    "willow_log": "column",
    "willow_leaves": "tinted_leaves",
    "yew_log": "column",
    "yew_leaves": "leaves",
    "charred_log": "column",
    "bleached_log": "column",
    "maple_log": "column",
    "maple_leaves": "leaves",
    "palm_log": "column",
    "palm_leaves": "tinted_leaves",
    "magic_log": "column",
    "magic_leaves": "starry_leaves",
    "yellow_mushroom_cap": "cap",
    "slate_mushroom_cap": "cap",
    "terracotta_mushroom_cap": "cap",
    "teal_mushroom_cap": "cap",
    "fossil_toadstools": "plant",
    "forinthry_cinder": "ground",
    "willow_sapling": "sapling",
    "yew_sapling": "sapling",
    "maple_sapling": "sapling",
    "palm_sapling": "sapling",
    "magic_sapling": "starry_sapling",
}
# How a log is turned that lies along an axis.
LYING = {"x": {"x": 90, "y": 90}, "y": {}, "z": {"x": 90}}
# Other looks of a log's bark, picked at random for each block, with how often each comes up. The first is what the item
# looks like. Embers are drawn on the bark, and give no light.
BARKS = {"charred_log": {"charred_log": 3, "charred_log_glowing": 1, "charred_log_glowing_2": 1}}
# The colour of leaves in the inventory: Misthalin's, as items have no biome. The Java class GielinorTints has it too.
FOLIAGE = "#71962f"
# Vanilla's leaves and saplings have the same.
COMPOST = 0.3

# How often leaves drop a sapling, without Fortune and with each level of it. Most of vanilla's woods have the first.
SAPLING_CHANCES = [0.05, 0.0625, 0.083333336, 0.1]
# A fifth of that. A magic tree has some 300 leaves, so that one still brings three saplings on average.
MAGIC_CHANCES = [0.01, 0.0125, 0.016666667, 0.02]
# Vanilla's for sticks.
STICK_CHANCES = [0.02, 0.022222223, 0.025, 0.033333335, 0.1]

# The tag of what dead bushes stand on, in each version.
DRY_GROUND = {"1.20.1": "dead_bush_may_place_on", "1.21.1": "dead_bush_may_place_on", "26.1.2": "supports_dry_vegetation"}


def ids(*names):
    return ["wildycraft:" + name for name in names]


def of(*looks):
    return ids(*(name for name, look in BLOCKS.items() if look in looks))


LEAVES = of("leaves", "tinted_leaves", "starry_leaves")
LOGS = of("column")
CAPS = of("cap")
SAPLINGS = of("sapling", "starry_sapling")


def item_tags(version):
    """The same as for blocks. Furnaces, recipes for charcoal, smokers and campfires go by these."""
    return merged({name: values for name, values in tags().items() if "mineable/" not in name and not name.endswith("flower_pots")},
                  woods.tags(version, "item"), village_blocks.tags(version, "item"), stones.tags())


def block_tags(version):
    return merged(tags(), woods.tags(version, "block"), village_blocks.tags(version, "block"), stones.tags())


def merged(*parts):
    result = {}
    for part in parts:
        for name, values in part.items():
            result.setdefault(name, []).extend(values)
    return result


def tags():
    """Block tags. The one for axes also holds the mod's other blocks, as a tag has one file."""
    return {
        "minecraft:mineable/axe": ["#wildycraft:wooden_prayer_altars", "#wildycraft:timbered_plasters", "#wildycraft:wooden_star_windows"] + CAPS,
        "minecraft:mineable/hoe": LEAVES,
        "minecraft:leaves": LEAVES,
        # Fuel for furnaces goes by this one.
        "minecraft:saplings": SAPLINGS,
        "minecraft:flower_pots": [sapling.replace(":", ":potted_") for sapling in SAPLINGS],
    }


def states(name, look):
    model = {"model": "wildycraft:block/" + name}
    if look == "column":
        return {"variants": {"axis=%s,bark=%s" % (axis, grown): log_state(name, "_bark" if grown == "true" else "", turn)
                             for axis, turn in LYING.items() for grown in ("false", "true")}}
    if look == "ground":
        mirrored = {"model": model["model"] + "_mirrored"}
        return {"variants": {"": [model, mirrored, {**model, "y": 180}, {**mirrored, "y": 180}]}}
    if look == "starry_sapling":
        return {"multipart": [{"apply": model}, {"apply": {"model": model["model"] + "_glow"}}]}
    if look == "starry_leaves":
        return {"variants": {"": [{**model, "x": x, "y": y} for x in (0, 180) for y in (0, 90, 180, 270)]}}
    return {"variants": {"": model}}


def barks(name):
    return BARKS.get(name, {name: 1})


def log_state(name, ends, turn):
    """The model of a log that lies one way, or all it can have with their weights."""
    models = [{"model": "wildycraft:block/" + look + ends, **turn, "weight": weight} for look, weight in barks(name).items()]
    if len(models) == 1:
        del models[0]["weight"]
        return models[0]
    return models


def cut(name, look):
    """A log with cut ends, which are the same whatever its bark looks like."""
    block = "wildycraft:block/"
    return {"parent": "minecraft:block/cube_column", "textures": {"end": block + name + "_top", "side": block + look}}


def bark(name):
    """A log that has bark on its ends, too."""
    side = "wildycraft:block/" + name
    return {"parent": "minecraft:block/cube_column", "textures": {"end": side, "side": side}}


def cube(name, mirrored=False):
    return {"parent": "minecraft:block/cube_mirrored_all" if mirrored else "minecraft:block/cube_all",
            "textures": {"all": "wildycraft:block/" + name}}


# The words for an unlit layer of a model, in each version and its loader.
UNLIT = {
    "1.20.1": {"forge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}},
    "1.21.1": {"neoforge_data": {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}},
    "26.1.2": {"light_emission": 15},
}


def glowing(texture, version):
    """A cube, and over it a second layer at full brightness: the stars of leaves or the embers of stone. It gives no light."""
    def cube(layer):
        return {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
            side: {"uv": [0, 0, 16, 16], "texture": layer, "cullface": side}
            for side in ("down", "up", "north", "south", "west", "east")}}
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout_mipped",
            "textures": {"particle": texture, "all": texture, "glow": texture + "_glow"},
            "elements": [cube("#all"), {**cube("#glow"), "shade": False, **UNLIT[version]}]}


def crossed_stars(name, version, low, side):
    """The stars of a sapling at full brightness, on its two planes: from a height up, and so far from the sides."""
    def plane(start, end, *faces):
        return {"from": start, "to": end, "shade": False, **UNLIT[version],
                "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True},
                "faces": {face: {"uv": [0, 0, 16, 16], "texture": "#glow"} for face in faces}}
    texture = "wildycraft:block/%s_glow" % name
    return {"ambientocclusion": False, "render_type": "minecraft:cutout", "textures": {"particle": texture, "glow": texture},
            "elements": [plane([side, low, 8], [16 - side, 16, 8], "north", "south"),
                         plane([8, low, side], [8, 16, 16 - side], "west", "east")]}


def potted(name):
    return {"parent": "minecraft:block/flower_pot_cross", "render_type": "minecraft:cutout",
            "textures": {"plant": "wildycraft:block/" + name}}


def model(name, look, version="26.1.2"):
    texture = "wildycraft:block/" + name
    if look == "ground":
        return cube(name)
    if look == "column":
        return cut(name, name)
    if look == "cap":
        return {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "bottom": "wildycraft:block/fossil_mushroom_gills", "side": texture, "top": texture}}
    if look == "starry_leaves":
        return glowing(texture, version)
    if look == "tinted_leaves":
        return {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped",
                "textures": {"all": texture}}
    if look == "leaves":
        return {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout_mipped",
                "textures": {"all": texture}}
    return {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": texture}}


def item(name, look):
    """26.1's item definition."""
    shown = {"type": "minecraft:model", "model": "wildycraft:%s/" % ("item" if "sapling" in look else "block") + name}
    if look == "tinted_leaves":
        shown["tints"] = [{"type": "minecraft:constant", "value": int(FOLIAGE[1:], 16) - (1 << 24)}]
    return {"model": shown}


def old_item(name, look):
    """What an item looks like, which 26.1's item definition of a sapling refers to as well."""
    if "sapling" in look:
        return {"parent": "minecraft:item/generated", "textures": {"layer0": "wildycraft:block/" + name}}
    return {"parent": "wildycraft:block/" + name}


def drop(block, *conditions):
    entry = {"type": "minecraft:item", "name": block}
    return {**entry, "conditions": list(conditions)} if conditions else entry


def by_fortune(chances):
    return {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": chances}


def potted_loot(name):
    """The pot, and what is in it."""
    return {"type": "minecraft:block", "pools": [
        {"bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:survives_explosion"}], "entries": [drop(item)], "rolls": 1.0}
        for item in ("minecraft:flower_pot", "wildycraft:" + name)], "random_sequence": "wildycraft:blocks/potted_" + name}


def loot(name, look, plural):
    """What a block drops. Before 1.21 the condition for Silk Touch was written another way."""

    whole = {"condition": "minecraft:survives_explosion"}
    touch = {"levels": {"min": 1}}
    silk = {"condition": "minecraft:match_tool", "predicate":
            {"enchantments": [{"enchantment": "minecraft:silk_touch", **touch}]} if plural else
            {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", **touch}]}}}
    own = "wildycraft:" + name
    entries, conditions = [drop(own)], [whole]
    if look == "plant":
        # No item of its own, so that nobody has to store it.
        entries = [drop("minecraft:brown_mushroom")]
    elif own in LEAVES:
        shears = {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}}
        cut = {"condition": "minecraft:any_of", "terms": [shears, silk]}
        chances = MAGIC_CHANCES if look == "starry_leaves" else SAPLING_CHANCES
        entries = [{"type": "minecraft:alternatives", "children": [
            drop(own, cut), drop(own.replace("_leaves", "_sapling"), whole, by_fortune(chances))]}]
        sticks = {**drop("minecraft:stick", by_fortune(STICK_CHANCES)), "functions": [
            {"function": "minecraft:set_count", "add": False,
             "count": {"type": "minecraft:uniform", "min": 1.0, "max": 2.0}}, {"function": "minecraft:explosion_decay"}]}
        return {"type": "minecraft:block", "pools": [
            {"bonus_rolls": 0.0, "entries": entries, "rolls": 1.0},
            {"bonus_rolls": 0.0, "conditions": [{"condition": "minecraft:inverted", "term": cut}], "entries": [sticks], "rolls": 1.0}],
            "random_sequence": "wildycraft:blocks/" + name}
    pool = {"bonus_rolls": 0.0, "entries": entries, "rolls": 1.0, "conditions": conditions}
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": "wildycraft:blocks/" + name}


def in_pot(name, look, shared, versioned):
    """A sapling in a flower pot, and the stars of both."""
    pot, assets = "potted_" + name, "/assets/wildycraft/"
    result = {
        shared + assets + "blockstates/%s.json" % pot: states(pot, look),
        shared + assets + "models/block/%s.json" % pot: potted(name),
        shared + "/data/wildycraft/loot_table/blocks/%s.json" % pot: potted_loot(name),
        versioned % "1.20.1" + "/data/wildycraft/loot_tables/blocks/%s.json" % pot: potted_loot(name),
    }
    for version in UNLIT if look == "starry_sapling" else ():
        # The planes of vanilla's models for plants on the ground and in pots.
        models = versioned % version + assets + "models/block/"
        result[models + name + "_glow.json"] = crossed_stars(name, version, 0, 0.8)
        result[models + pot + "_glow.json"] = crossed_stars(name, version, 4, 2.6)
    return result


def files(shared, versioned):
    """Every file, under the resource folders: one for all versions, and one for each, where 1.20.1 has plural names."""
    old = versioned % "1.20.1"
    result = {}
    for name, look in BLOCKS.items():
        assets = shared + "/assets/wildycraft/"
        result[assets + "blockstates/%s.json" % name] = states(name, look)
        if look == "starry_leaves":
            for version in UNLIT:
                path = versioned % version + "/assets/wildycraft/models/block/%s.json" % name
                result[path] = model(name, look, version)
        else:
            result[assets + "models/block/%s.json" % name] = model(name, look)
        if look == "column":
            for kind in barks(name):
                result[assets + "models/block/%s.json" % kind] = cut(name, kind)
                result[assets + "models/block/%s_bark.json" % kind] = bark(kind)
        if look == "ground":
            result[assets + "models/block/%s_mirrored.json" % name] = cube(name, mirrored=True)
        if "sapling" in look:
            result.update(in_pot(name, look, shared, versioned))
        if look != "plant":
            # What an item looks like before 26.1 and since.
            result[assets + "models/item/%s.json" % name] = old_item(name, look)
            result[assets + "items/%s.json" % name] = item(name, look)
        result[shared + "/data/wildycraft/loot_table/blocks/%s.json" % name] = loot(name, look, False)
        result[old + "/data/wildycraft/loot_tables/blocks/%s.json" % name] = loot(name, look, True)
    for version in woods.VERSIONS:
        s = "s" if version == "1.20.1" else ""
        for kind, found in (("block", block_tags(version)), ("item", item_tags(version)), ("entity_type", woods.entity_tags(version))):
            for name, values in found.items():
                path = "/data/%s/tags/%s%s/%s.json" % (name.split(":")[0], kind, s, name.split(":")[1])
                result[versioned % version + path] = {"values": values}
    for path, tag in DRY_GROUND.items():
        result[versioned % path + "/data/minecraft/tags/block%s/%s.json" % ("s" if path == "1.20.1" else "", tag)] = {
            "values": of("ground")}
    # On Forge, the Java class ForgeWoods does the same.
    for version in ("1.21.1", "26.1.2"):
        maps = versioned % version + "/data/neoforge/data_maps/"
        result[maps + "item/compostables.json"] = {"values": {plant: {"chance": COMPOST} for plant in LEAVES + SAPLINGS}}
        result[maps + "block/strippables.json"] = {"values": woods.strippables()}
    result.update(woods.files(shared, versioned))
    result.update(stones.files(shared, versioned, glowing))
    result.update(obelisk_blocks.files(shared, versioned, UNLIT))
    result.update(village_blocks.files(shared, versioned))
    # Bark all around, which looks different from block to block for some woods.
    for wood in woods.WOODS:
        result[shared + "/assets/wildycraft/blockstates/%s_wood.json" % wood] = {"variants": {
            "axis=" + axis: log_state(wood + "_log", "_bark", turn) for axis, turn in LYING.items()}}
    return result
