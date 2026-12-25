"""Gielinor's own woods and mushrooms: block states, models, loot and block tags. Its ground is all vanilla blocks.

The Java class GielinorBlocks registers the same blocks. Textures are not made here.
"""

# How a block looks. "column" has ends of its own and lies any way,
# "cap" has gills below, "tinted_leaves" take the biome's foliage colour, "plant" is two crossed planes and has no item.
BLOCKS = {
    "gielinor_oak_log": "column",
    "gielinor_oak_leaves": "tinted_leaves",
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
}
# The colour of leaves in the inventory: Misthalin's, as items have no biome. The Java class GielinorTints has it too.
FOLIAGE = "#71962f"


def ids(*names):
    return ["wildycraft:" + name for name in names]


def of(*looks):
    return ids(*(name for name, look in BLOCKS.items() if look in looks))


LEAVES = of("leaves", "tinted_leaves")
LOGS = of("column")[:-1]
CAPS = of("cap")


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
        return {"variants": {"axis=x": {**model, "x": 90, "y": 90}, "axis=y": model, "axis=z": {**model, "x": 90}}}
    return {"variants": {"": model}}


def model(name, look):
    texture = "wildycraft:block/" + name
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


def files(shared, old):
    """Every file, under the two resource folders: one for all versions, and one for 1.20.1 with its plural names."""
    result = {}
    for name, look in BLOCKS.items():
        assets = shared + "/assets/wildycraft/"
        result[assets + "blockstates/%s.json" % name] = states(name, look)
        result[assets + "models/block/%s.json" % name] = model(name, look)
        if look != "plant":
            # What an item looks like before 26.1 and since.
            result[assets + "models/item/%s.json" % name] = {"parent": "wildycraft:block/" + name}
            result[assets + "items/%s.json" % name] = item(name, look)
        result[shared + "/data/wildycraft/loot_table/blocks/%s.json" % name] = loot(name, look, False)
        result[old + "/data/wildycraft/loot_tables/blocks/%s.json" % name] = loot(name, look, True)
    for name, values in tags().items():
        result[shared + "/data/minecraft/tags/block/%s.json" % name] = {"values": values}
        result[old + "/data/minecraft/tags/blocks/%s.json" % name] = {"values": values}
    return result
