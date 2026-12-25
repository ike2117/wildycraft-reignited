"""Gielinor's own woods, mushrooms and burnt ground: block states, models, loot, recipes and tags. Other ground is vanilla's.

The Java class GielinorBlocks registers the same blocks. Textures are not made here.
"""

# How a block looks. "column" has ends of its own and lies any way, and its ends have bark where it grew,
# "cap" has gills below, "tinted_leaves" take the biome's foliage colour, "plant" is two crossed planes and has no item,
# "ground" is turned and mirrored at random, as stone is.
BLOCKS = {
    "willow_log": "column",
    "willow_leaves": "tinted_leaves",
    "yew_log": "column",
    "yew_leaves": "leaves",
    "charred_log": "column",
    "bleached_log": "column",
    "fossil_mushroom_stem": "column",
    "yellow_mushroom_cap": "cap",
    "slate_mushroom_cap": "cap",
    "terracotta_mushroom_cap": "cap",
    "fossil_toadstools": "plant",
    "forinthry_cinder": "ground",
}
# The colour of leaves in the inventory: Misthalin's, as items have no biome. The Java class GielinorTints has it too.
FOLIAGE = "#71962f"
# What planks each wood makes: vanilla's closest, so that nobody has to store more kinds of them.
PLANKS = {
    "willow_log": "spruce_planks",
    "yew_log": "mangrove_planks",
    "charred_log": "dark_oak_planks",
    "bleached_log": "birch_planks",
}

# The tag of what dead bushes stand on, in each version.
DRY_GROUND = {"1.20.1": "dead_bush_may_place_on", "1.21.1": "dead_bush_may_place_on", "26.1.2": "supports_dry_vegetation"}


def ids(*names):
    return ["wildycraft:" + name for name in names]


def of(*looks):
    return ids(*(name for name, look in BLOCKS.items() if look in looks))


LEAVES = of("leaves", "tinted_leaves")
LOGS = of("column")[:-1]
CAPS = of("cap")


def item_tags():
    """The same as for blocks. Furnaces, recipes for charcoal, smokers and campfires go by these."""
    return {name: values for name, values in tags().items() if not name.startswith("mineable/")}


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


def tags():
    """Block tags. The one for axes also holds the mod's other blocks, as a tag has one file."""
    return {
        "mineable/axe": ids("oak_prayer_altar") + LOGS + ids("fossil_mushroom_stem") + CAPS,
        "mineable/hoe": LEAVES,
        "leaves": LEAVES,
        "logs": LOGS,
        # Not charred_log, which has burnt already.
        "logs_that_burn": [log for log in LOGS if log != "wildycraft:charred_log"],
    }


def states(name, look):
    model = {"model": "wildycraft:block/" + name}
    if look == "column":
        bark = {"model": model["model"] + "_bark"}
        lying = {"x": {"x": 90, "y": 90}, "y": {}, "z": {"x": 90}}
        return {"variants": {"axis=%s,bark=%s" % (axis, grown): {**(bark if grown == "true" else model), **turn}
                             for axis, turn in lying.items() for grown in ("false", "true")}}
    if look == "ground":
        mirrored = {"model": model["model"] + "_mirrored"}
        return {"variants": {"": [model, mirrored, {**model, "y": 180}, {**mirrored, "y": 180}]}}
    return {"variants": {"": model}}


def bark(name):
    """A log that has bark on its ends, too."""
    side = "wildycraft:block/" + name
    return {"parent": "minecraft:block/cube_column", "textures": {"end": side, "side": side}}


def cube(name, mirrored=False):
    return {"parent": "minecraft:block/cube_mirrored_all" if mirrored else "minecraft:block/cube_all",
            "textures": {"all": "wildycraft:block/" + name}}


def model(name, look):
    texture = "wildycraft:block/" + name
    if look == "ground":
        return cube(name)
    if look == "column":
        return {"parent": "minecraft:block/cube_column", "textures": {"end": texture + "_top", "side": texture}}
    if look == "cap":
        return {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "bottom": "wildycraft:block/fossil_mushroom_gills", "side": texture, "top": texture}}
    if look == "tinted_leaves":
        return {"parent": "minecraft:block/leaves", "render_type": "minecraft:cutout_mipped",
                "textures": {"all": texture}}
    if look == "leaves":
        return {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout_mipped",
                "textures": {"all": texture}}
    return {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": texture}}


def item(name, look):
    """26.1's item definition."""
    shown = {"type": "minecraft:model", "model": "wildycraft:block/" + name}
    if look == "tinted_leaves":
        shown["tints"] = [{"type": "minecraft:constant", "value": int(FOLIAGE[1:], 16) - (1 << 24)}]
    return {"model": shown}


def loot(name, look, plural):
    """What a block drops. Before 1.21 the condition for Silk Touch was written another way."""
    def drop(block, *conditions):
        entry = {"type": "minecraft:item", "name": block}
        return {**entry, "conditions": list(conditions)} if conditions else entry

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
        stick = {"condition": "minecraft:random_chance", "chance": 0.04}
        entries = [{"type": "minecraft:alternatives", "children": [
            drop(own, {"condition": "minecraft:any_of", "terms": [shears, silk]}), drop("minecraft:stick", whole, stick)]}]
        conditions = []
    pool = {"bonus_rolls": 0.0, "entries": entries, "rolls": 1.0}
    if conditions:
        pool["conditions"] = conditions
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": "wildycraft:blocks/" + name}


def files(shared, versioned):
    """Every file, under the resource folders: one for all versions, and one for each, where 1.20.1 has plural names."""
    old = versioned % "1.20.1"
    result = {}
    for name, look in BLOCKS.items():
        assets = shared + "/assets/wildycraft/"
        result[assets + "blockstates/%s.json" % name] = states(name, look)
        result[assets + "models/block/%s.json" % name] = model(name, look)
        if look == "column":
            result[assets + "models/block/%s_bark.json" % name] = bark(name)
        if look == "ground":
            result[assets + "models/block/%s_mirrored.json" % name] = cube(name, mirrored=True)
        if look != "plant":
            # What an item looks like before 26.1 and since.
            result[assets + "models/item/%s.json" % name] = {"parent": "wildycraft:block/" + name}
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
    for log in PLANKS:
        path = "/data/wildycraft/advancement%s/recipes/building_blocks/" + planks_from(log) + ".json"
        result[shared + path % ""] = unlock(log, False)
        result[old + path % "s"] = unlock(log, True)
    return result
