"""Gielinor's own woods, saplings, mushrooms and burnt ground: block states, models, loot, recipes and tags. Other ground is vanilla's.

The Java class GielinorBlocks registers the same blocks. Textures are not made here.
"""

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
# Other looks of a log's bark, picked at random for each block, with how often each comes up. The first is what the item
# looks like. Embers are drawn on the bark, and give no light.
BARKS = {"charred_log": {"charred_log": 3, "charred_log_glowing": 1, "charred_log_glowing_2": 1}}
# The colour of leaves in the inventory: Misthalin's, as items have no biome. The Java class GielinorTints has it too.
FOLIAGE = "#71962f"
# What planks each wood makes: vanilla's closest, so that nobody has to store more kinds of them.
PLANKS = {
    "willow_log": "spruce_planks",
    "yew_log": "mangrove_planks",
    "charred_log": "dark_oak_planks",
    "bleached_log": "birch_planks",
    "maple_log": "jungle_planks",
    "palm_log": "acacia_planks",
    "magic_log": "birch_planks",
}

# Vanilla's leaves and saplings have the same.
COMPOST = 0.3

# How often leaves drop a sapling, without Fortune and with each level of it. Most of vanilla's woods have the first.
SAPLING_CHANCES = [0.05, 0.0625, 0.083333336, 0.1]
# A fifth of that. A magic tree has some 200 leaves that fall, so that one still brings two saplings on average.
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


def item_tags():
    """The same as for blocks. Furnaces, recipes for charcoal, smokers and campfires go by these."""
    return {name: values for name, values in tags().items() if not name.startswith("mineable/") and name != "flower_pots"}


def recipe(log, version):
    """Four planks from a log, in each version's own format."""
    source = "wildycraft:" + log
    return {"type": "minecraft:crafting_shapeless", "category": "building", "group": "planks",
            "ingredients": [source if version == "26.1.2" else {"item": source}],
            "result": {"item" if version == "1.20.1" else "id": "minecraft:" + PLANKS[log], "count": 4}}


def unlock(log, plural):
    """The advancement that shows a recipe to whoever holds the log."""
    source, name = "wildycraft:" + log, "wildycraft:" + planks_from(log)
    return {"parent": "minecraft:recipes/root", "criteria": {
        "has_item": {"trigger": "minecraft:inventory_changed", "conditions": {
            "items": [{"items": [source] if plural else source}]}},
        "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": name}}},
        "requirements": [["has_the_recipe", "has_item"]], "rewards": {"recipes": [name]}}


def planks_from(log):
    return "%s_from_%s" % (PLANKS[log], log)


def stripped(log):
    """Vanilla's stripped log of the same wood as the planks, so that nobody has to store another kind."""
    return "minecraft:stripped_" + PLANKS[log].replace("_planks", "_log")


def tags():
    """Block tags. The one for axes also holds the mod's other blocks, as a tag has one file."""
    return {
        "mineable/axe": ids("oak_prayer_altar") + LOGS + CAPS,
        "mineable/hoe": LEAVES,
        "leaves": LEAVES,
        "logs": LOGS,
        # Not charred_log, which has burnt already.
        "logs_that_burn": [log for log in LOGS if log != "wildycraft:charred_log"],
        # Fuel for furnaces goes by this one.
        "saplings": SAPLINGS,
        "flower_pots": [sapling.replace(":", ":potted_") for sapling in SAPLINGS],
    }


def states(name, look):
    model = {"model": "wildycraft:block/" + name}
    if look == "column":
        lying = {"x": {"x": 90, "y": 90}, "y": {}, "z": {"x": 90}}
        return {"variants": {"axis=%s,bark=%s" % (axis, grown): log_state(name, "_bark" if grown == "true" else "", turn)
                             for axis, turn in lying.items() for grown in ("false", "true")}}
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


def starry(texture, version):
    """Leaves, and over them the same stars once more at full brightness. It gives no light."""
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
        return starry(texture, version)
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
    for name, values in tags().items():
        result[shared + "/data/minecraft/tags/block/%s.json" % name] = {"values": values}
        result[old + "/data/minecraft/tags/blocks/%s.json" % name] = {"values": values}
    for path, tag in DRY_GROUND.items():
        result[versioned % path + "/data/minecraft/tags/block%s/%s.json" % ("s" if path == "1.20.1" else "", tag)] = {
            "values": of("ground")}
    for name, values in item_tags().items():
        result[shared + "/data/minecraft/tags/item/%s.json" % name] = {"values": values}
        result[old + "/data/minecraft/tags/items/%s.json" % name] = {"values": values}
    for version in ("1.20.1", "1.21.1", "26.1.2"):
        s = "s" if version == "1.20.1" else ""
        data = versioned % version + "/data/wildycraft/"
        for log in PLANKS:
            result[data + "recipe%s/%s.json" % (s, planks_from(log))] = recipe(log, version)
    # On Forge, the Java class ForgeWoods does the same.
    for version in ("1.21.1", "26.1.2"):
        maps = versioned % version + "/data/neoforge/data_maps/"
        result[maps + "item/compostables.json"] = {"values": {plant: {"chance": COMPOST} for plant in LEAVES + SAPLINGS}}
        result[maps + "block/strippables.json"] = {"values": {
            "wildycraft:" + log: {"stripped_block": stripped(log)} for log in PLANKS}}
    for log in PLANKS:
        path = "/data/wildycraft/advancement%s/recipes/building_blocks/" + planks_from(log) + ".json"
        result[shared + path % ""] = unlock(log, False)
        result[old + path % "s"] = unlock(log, True)
    return result
