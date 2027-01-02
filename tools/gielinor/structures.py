"""Gielinor's structures: templates, jigsaw pools, where they stand, biome tags and loot.

Each has an entry in STRUCTURES, and its blocks come from a module of its own. The Java class GielinorStructure picks the place,
and StructureGuards keeps mobs in it. Every version reads the same template: it says that it is from 1.20.1, and the game brings
it up to date by itself, as it does with its own. So blocks have the names of 1.20.1 here.
"""
import chaos_temple
import cinder_keep
import desert_village
import fremennik_village
import lumbridge_castle
import misthalin_village
import morytania_village
import names
import nbt
import wilderness_obelisk

NS = "wildycraft"
# Minecraft 1.20.1.
DATA_VERSION = 3465
EMPTY = "minecraft:empty"
ANCHOR = "wildycraft:anchor"
WHITE, YELLOW, BLUE, BLACK = 0, 4, 11, 15
COLOURS = {"light_gray": 8, "white": WHITE, "orange": 1, "light_blue": 3, "yellow": YELLOW, "cyan": 9, "blue": BLUE, "brown": 12, "red": 14, "black": BLACK}


def banner(*patterns):
    """Patterns are (name, colour)."""
    return {"id": "minecraft:banner", "Patterns": [{"Pattern": name, "Color": color} for name, color in patterns]}


def chest_of(table):
    return {"id": "minecraft:chest", "LootTable": "wildycraft:chests/" + table}


# What the blocks hold that are more than a state.
TEMPLE_DATA = {
    chaos_temple.CLOTH: banner(*((name, BLACK) for name in ("gru", "gru", "sku", "bts"))),
    "chest[facing=west]": chest_of("chaos_temple"),
}
KEEP_DATA = {
    **{cloth: banner(*((name, BLACK) for name in ("gru", "sku", "bts"))) for cloth in cinder_keep.CLOTHS.values()},
    cinder_keep.CHEST: chest_of("cinder_keep"),
}
# A lozenge with a border: white and gold on blue, and blue on white over the gate. Each chest faces another way.
CASTLE_CLOTH = banner(("mr", WHITE), ("bo", YELLOW))
CASTLE_DATA = {
    **{"blue_wall_banner[facing=%s]" % side: CASTLE_CLOTH for side in ("north", "south", "west")},
    "blue_banner[rotation=4]": CASTLE_CLOTH,
    "white_wall_banner[facing=west]": banner(("mr", BLUE), ("bo", BLUE)),
    "chest[facing=east]": chest_of("lumbridge_castle_smithy"),
    "chest[facing=west]": chest_of("lumbridge_castle_chapel"),
}


def split(block):
    """A block written as in a command, as the game stores a state."""
    name, _, rest = block.partition("[")
    if ":" not in name:
        name = ("wildycraft:" if name in names.OURS else "minecraft:") + name
    state = {"Name": name}
    if rest:
        state["Properties"] = dict(pair.split("=") for pair in rest.rstrip("]").split(","))
    return state


def template(cells, inside, data, anchor=None, jigsaws=None, corners=None, residents=None):
    """A template from {(x, y, z): block}. Columns that are inside are cleared up to the top, and others keep the land's blocks.

    Returns the template and the corner that the positions count from. The anchor's column is the one that the place picked for
    a structure is about, however it is turned. Pieces that others join have jigsaws instead: {position: (block, data)}. The corners say how
    large a piece is that has more room than blocks. Residents are the entities in it: {position: data}."""
    jigsaws = jigsaws or {}
    cells = {**cells, **{pos: block for pos, (block, _) in jigsaws.items()}}
    low, high = corners or ([min(p[i] for p in cells) for i in range(3)], [max(p[i] for p in cells) for i in range(3)])
    full = {(x, y, z): "minecraft:air" for x in range(low[0], high[0] + 1) for z in range(low[2], high[2] + 1) if inside(x, z)
            for y in range(1, high[1] + 1)}
    full.update(cells)
    palette, written = {}, []
    for (x, y, z), block in sorted(full.items(), key=lambda e: (e[0][1], e[0][0], e[0][2])):
        entry = {"pos": [x - low[0], y - low[1], z - low[2]]}
        more = jigsaws[(x, y, z)][1] if (x, y, z) in jigsaws else data.get(block)
        if (x, y, z) == anchor:
            more = {"id": "minecraft:jigsaw", "name": ANCHOR, "target": EMPTY, "pool": EMPTY, "joint": "aligned", "final_state": split(block)["Name"]}
            block = "minecraft:jigsaw[orientation=up_south]"
        entry["state"] = palette.setdefault(block, len(palette))
        if more:
            entry["nbt"] = more
        written.append(entry)
    entities = [{"pos": [x - low[0] + 0.5, float(y - low[1]), z - low[2] + 0.5], "blockPos": [x - low[0], y - low[1], z - low[2]], "nbt": about}
                for (x, y, z), about in (residents or {}).items()]
    return {"DataVersion": DATA_VERSION, "size": [high[i] - low[i] + 1 for i in range(3)],
            "palette": [split(block) for block in palette], "blocks": written, "entities": entities}, low


def pool(*pieces):
    """Pieces are (template, weight)."""
    return {"fallback": EMPTY, "elements": [{"weight": weight, "element": {
        "element_type": "minecraft:single_pool_element", "location": "wildycraft:" + name, "projection": "rigid",
        "processors": EMPTY}} for name, weight in pieces]}


def structure(name, step="surface_structures", **more):
    return {
        "type": "wildycraft:gielinor", "biomes": "#wildycraft:has_structure/" + name, "step": step,
        "terrain_adaptation": "beard_thin",
        # No monster of the biome appears in it: neither creepers nor any beyond what StructureGuards counts.
        "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}},
        "start_pool": "wildycraft:%s/start" % name, "start_jigsaw": ANCHOR, "size": 1, **more}


def structure_set(names, spacing, separation, salt, **more):
    """One of them in every square of so many chunks, wherever the land allows it."""
    return {"structures": [{"structure": "wildycraft:" + name, "weight": 1} for name in names],
            "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt, **more}}


# ---- Loot ----


# Never damaged gear: what a chest holds is new.
def item(name, weight, low=1, high=1):
    entry = {"type": "minecraft:item", "name": name if ":" in name else "wildycraft:" + name, "weight": weight}
    functions = []
    if high > 1:
        functions.append({"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}})
    return {**entry, "functions": functions} if functions else entry


def rolls(low, high, *entries, nothing=0):
    entries = [*entries, *([{"type": "minecraft:empty", "weight": nothing}] if nothing else [])]
    return {"rolls": low if low == high else {"type": "minecraft:uniform", "min": low, "max": high}, "entries": entries}


def chest(*pools):
    return {"type": "minecraft:chest", "pools": list(pools)}


TEMPLE_LOOT = chest(
    # What was brought for the altar.
    rolls(2, 3, item("minecraft:bone", 25, 3, 8), item("big_bones", 18, 1, 4), item("charred_bones", 10, 1, 2),
          item("prayer_potion_2", 12), item("prayer_potion_3", 6), item("super_restore_2", 4), item("minecraft:blaze_powder", 8, 1, 3),
          item("minecraft:red_candle", 10, 2, 5)),
    # What the war left.
    rolls(2, 3, item("minecraft:gold_ingot", 16, 2, 6), item("minecraft:gold_nugget", 14, 4, 12), item("minecraft:coal", 14, 4, 10),
          item("minecraft:arrow", 12, 4, 12), item("mithril_bar", 12, 1, 3), item("minecraft:obsidian", 10, 1, 3),
          item("forinthry_bricks", 10, 4, 12), item("adamant_bar", 7, 1, 2), item("smouldering_forinthry_bricks", 6, 2, 6),
          item("rune_bar", 2)),
    rolls(1, 1, item("mithril_scimitar", 12), item("mithril_med_helm", 8),
          item("adamant_scimitar", 6), item("minecraft:golden_apple", 6),
          item("adamant_med_helm", 4), item("dragon_bones", 4), item("prayer_regeneration_potion_2", 3), nothing=55))


# What a lonely watch left behind. The temple, which is guarded, has the better things: here are neither metal nor gear.
KEEP_LOOT = chest(
    rolls(2, 3, item("minecraft:bone", 24, 3, 8), item("big_bones", 20, 2, 5), item("charred_bones", 14, 1, 3),
          item("minecraft:arrow", 12, 4, 12), item("minecraft:bone_block", 10, 1, 2), item("minecraft:red_candle", 10, 2, 5),
          item("minecraft:coal", 10, 3, 8)),
    rolls(2, 3, item("prayer_potion_2", 18), item("prayer_potion_1", 14), item("super_restore_2", 12), item("minecraft:glass_bottle", 12, 2, 4),
          item("prayer_potion_3", 10), item("super_restore_1", 10), item("minecraft:blaze_powder", 10, 1, 3),
          item("minecraft:fermented_spider_eye", 6, 1, 2), item("minecraft:magma_cream", 6, 1, 2), item("super_restore_3", 5)),
    rolls(1, 1, item("prayer_potion_4", 10), item("charred_bones", 10, 2, 4), item("prayer_regeneration_potion_2", 8), item("super_restore_4", 7),
          item("minecraft:golden_apple", 6), item("prayer_regeneration_potion_3", 4), nothing=55))


# For someone who has just arrived: what a village's smith has, and what is offered in a chapel. Nothing that lets one skip ahead.
SMITHY_LOOT = chest(
    rolls(2, 3, item("minecraft:coal", 20, 3, 7), item("minecraft:iron_ingot", 14, 1, 3), item("minecraft:iron_nugget", 16, 3, 8),
          item("minecraft:copper_ingot", 12, 2, 4), item("minecraft:oak_planks", 12, 4, 8), item("minecraft:stick", 10, 3, 6),
          item("minecraft:torch", 14, 4, 8)),
    rolls(1, 2, item("minecraft:bread", 20, 2, 4), item("minecraft:cooked_beef", 12, 1, 3), item("minecraft:apple", 16, 2, 4),
          item("minecraft:leather_boots", 8), item("minecraft:iron_pickaxe", 6),
          item("minecraft:iron_sword", 6), item("minecraft:iron_axe", 6),
          item("minecraft:iron_helmet", 6), item("minecraft:bucket", 6)),
    rolls(1, 1, item("willow_sapling", 15, 1, 2), item("minecraft:oak_boat", 10), item("minecraft:compass", 10), nothing=65))
CHAPEL_LOOT = chest(
    rolls(2, 3, item("minecraft:bone", 22, 3, 7), item("big_bones", 12, 1, 2), item("minecraft:white_candle", 16, 2, 4),
          item("minecraft:yellow_candle", 14, 1, 3), item("minecraft:paper", 14, 2, 5), item("minecraft:book", 10, 1, 2)),
    rolls(1, 2, item("minecraft:bread", 20, 2, 4), item("minecraft:apple", 16, 1, 3), item("minecraft:gold_nugget", 14, 3, 7),
          item("minecraft:emerald", 6, 1, 2), item("prayer_potion_1", 10), item("prayer_potion_2", 4)))


# Villages have a little more to give than the castle, as one has to find them first, but nothing that skips a step: iron at the most, all of it new.
VILLAGE_HOUSE_LOOT = chest(
    rolls(3, 5, item("minecraft:bread", 16, 1, 4), item("minecraft:apple", 14, 1, 4), item("minecraft:wheat", 12, 3, 8), item("minecraft:potato", 10, 2, 5),
          item("minecraft:carrot", 10, 2, 5), item("minecraft:oak_log", 8, 2, 5), item("minecraft:oak_planks", 8, 4, 10), item("minecraft:blue_wool", 6, 1, 3),
          item("minecraft:white_wool", 8, 1, 4), item("minecraft:yellow_wool", 6, 1, 3), item("minecraft:leather", 8, 1, 3), item("minecraft:string", 8, 2, 4),
          item("minecraft:feather", 8, 2, 5), item("minecraft:coal", 8, 2, 5)),
    rolls(1, 1, item("minecraft:emerald", 14, 1, 2), item("minecraft:oak_sapling", 12, 1, 2), item("willow_sapling", 10), item("minecraft:cornflower", 8, 1, 3),
          item("minecraft:oxeye_daisy", 8, 1, 3), nothing=48))
VILLAGE_GRANARY_LOOT = chest(
    rolls(3, 5, item("minecraft:wheat", 22, 4, 12), item("minecraft:hay_block", 12, 1, 3), item("minecraft:bread", 14, 2, 5), item("minecraft:carrot", 12, 3, 7),
          item("minecraft:potato", 12, 3, 7), item("minecraft:beetroot_seeds", 8, 2, 5), item("minecraft:pumpkin", 8, 1, 3), item("minecraft:melon_slice", 8, 3, 8),
          item("minecraft:bone_meal", 10, 3, 8)),
    rolls(1, 1, item("minecraft:emerald", 12, 1, 2), item("minecraft:pumpkin_seeds", 14, 2, 4), item("minecraft:melon_seeds", 14, 2, 4), nothing=60))
VILLAGE_MERCHANT_LOOT = chest(
    rolls(3, 4, item("minecraft:paper", 16, 3, 8), item("minecraft:book", 12, 1, 3), item("minecraft:map", 10, 1, 2), item("minecraft:gold_nugget", 12, 3, 9),
          item("minecraft:bread", 12, 1, 3), item("minecraft:white_candle", 10, 2, 5), item("minecraft:blue_candle", 8, 1, 3), item("minecraft:ink_sac", 10, 1, 4),
          item("minecraft:leather", 10, 2, 4)),
    rolls(1, 1, item("minecraft:emerald", 40, 1, 3), item("minecraft:compass", 20), nothing=40))
VILLAGE_SMITHY_LOOT = chest(
    rolls(2, 4, item("minecraft:coal", 20, 3, 8), item("minecraft:iron_ingot", 16, 1, 4), item("minecraft:iron_nugget", 14, 3, 9),
          item("minecraft:copper_ingot", 12, 2, 6), item("minecraft:oak_planks", 10, 4, 8), item("minecraft:bread", 12, 1, 3), item("minecraft:apple", 12, 1, 3)),
    rolls(1, 1, item("minecraft:iron_sword", 8), item("minecraft:iron_pickaxe", 8), item("minecraft:iron_axe", 8), item("minecraft:iron_shovel", 8),
          item("minecraft:iron_helmet", 6), item("minecraft:iron_boots", 6), item("minecraft:bucket", 10), item("minecraft:shears", 8), nothing=38))
VILLAGE_CHURCH_LOOT = chest(
    rolls(3, 4, item("minecraft:bone", 18, 3, 8), item("big_bones", 14, 1, 2), item("minecraft:white_candle", 14, 2, 5), item("minecraft:yellow_candle", 12, 1, 4),
          item("minecraft:paper", 12, 2, 6), item("minecraft:book", 10, 1, 2), item("minecraft:gold_nugget", 12, 3, 9), item("minecraft:bread", 12, 1, 4)),
    rolls(1, 1, item("prayer_potion_1", 20), item("minecraft:emerald", 20, 1, 2), item("prayer_potion_2", 7), nothing=53))


# The desert's villages have what grows and is traded there, and are worth as much as Misthalin's.
KHARIDIAN_HOUSE_LOOT = chest(
    rolls(3, 5, item("minecraft:bread", 16, 1, 4), item("minecraft:melon_slice", 14, 2, 6), item("minecraft:wheat", 12, 3, 8), item("minecraft:cactus", 10, 1, 4),
          item("minecraft:dried_kelp", 6, 2, 5), item("palm_log", 8, 2, 5), item("palm_planks", 8, 4, 10), item("minecraft:orange_wool", 6, 1, 3),
          item("minecraft:white_wool", 8, 1, 4), item("minecraft:cyan_wool", 6, 1, 3), item("minecraft:leather", 8, 1, 3), item("minecraft:string", 8, 2, 4),
          item("minecraft:clay_ball", 8, 2, 6), item("minecraft:coal", 8, 2, 5)),
    rolls(1, 1, item("minecraft:emerald", 14, 1, 2), item("palm_sapling", 14, 1, 2), item("minecraft:dead_bush", 8, 1, 2), nothing=48))
KHARIDIAN_GRANARY_LOOT = chest(
    rolls(3, 5, item("minecraft:wheat", 22, 4, 12), item("minecraft:hay_block", 12, 1, 3), item("minecraft:bread", 14, 2, 5), item("minecraft:carrot", 12, 3, 7),
          item("minecraft:beetroot", 10, 3, 7), item("minecraft:sugar", 10, 2, 6), item("minecraft:cocoa_beans", 8, 2, 5), item("minecraft:pumpkin", 8, 1, 3),
          item("minecraft:melon_slice", 12, 3, 8), item("minecraft:bone_meal", 8, 3, 8)),
    rolls(1, 1, item("minecraft:emerald", 12, 1, 2), item("minecraft:pumpkin_seeds", 14, 2, 4), item("minecraft:melon_seeds", 14, 2, 4), nothing=60))
KHARIDIAN_MERCHANT_LOOT = chest(
    rolls(3, 4, item("minecraft:paper", 16, 3, 8), item("minecraft:book", 10, 1, 3), item("minecraft:map", 10, 1, 2), item("minecraft:gold_nugget", 12, 3, 9),
          item("minecraft:bread", 12, 1, 3), item("minecraft:orange_dye", 8, 1, 4), item("minecraft:cyan_dye", 8, 1, 4), item("minecraft:blue_carpet", 8, 1, 4),
          item("minecraft:leather", 10, 2, 4)),
    rolls(1, 1, item("minecraft:emerald", 40, 1, 3), item("minecraft:compass", 20), nothing=40))
KHARIDIAN_SMITHY_LOOT = chest(
    rolls(2, 4, item("minecraft:coal", 20, 3, 8), item("minecraft:iron_ingot", 16, 1, 4), item("minecraft:iron_nugget", 14, 3, 9),
          item("minecraft:copper_ingot", 14, 2, 6), item("palm_planks", 10, 4, 8), item("minecraft:bread", 12, 1, 3), item("minecraft:melon_slice", 12, 2, 5)),
    rolls(1, 1, item("minecraft:iron_sword", 8), item("minecraft:iron_pickaxe", 8), item("minecraft:iron_axe", 8), item("minecraft:iron_shovel", 8),
          item("minecraft:iron_helmet", 6), item("minecraft:iron_boots", 6), item("minecraft:bucket", 10), item("minecraft:shears", 8), nothing=38))


# The villages of the Fremennik have fish, furs and wool, and are worth as much.
FREMENNIK_HOUSE_LOOT = chest(
    rolls(3, 5, item("minecraft:cooked_cod", 14, 1, 4), item("minecraft:cooked_salmon", 12, 1, 3), item("minecraft:bread", 12, 1, 4),
          item("minecraft:potato", 10, 2, 5), item("minecraft:sweet_berries", 12, 2, 6), item("minecraft:spruce_log", 8, 2, 5),
          item("minecraft:spruce_planks", 8, 4, 10), item("minecraft:white_wool", 8, 1, 4), item("minecraft:light_blue_wool", 6, 1, 3),
          item("minecraft:blue_wool", 6, 1, 3), item("minecraft:leather", 8, 1, 3), item("minecraft:rabbit_hide", 8, 1, 4), item("minecraft:string", 8, 2, 4),
          item("minecraft:coal", 10, 2, 6)),
    rolls(1, 1, item("minecraft:emerald", 14, 1, 2), item("minecraft:spruce_sapling", 14, 1, 2), item("minecraft:allium", 8, 1, 2), nothing=48))
FREMENNIK_GRANARY_LOOT = chest(
    rolls(3, 5, item("minecraft:cooked_cod", 18, 2, 6), item("minecraft:cooked_salmon", 14, 2, 5), item("minecraft:cod", 12, 2, 6), item("minecraft:salmon", 10, 2, 5),
          item("minecraft:baked_potato", 10, 2, 5), item("minecraft:potato", 10, 3, 7), item("minecraft:sweet_berries", 10, 3, 8), item("minecraft:wheat", 12, 4, 10),
          item("minecraft:hay_block", 8, 1, 3), item("minecraft:bread", 10, 2, 4), item("minecraft:bone_meal", 8, 3, 8)),
    rolls(1, 1, item("minecraft:emerald", 12, 1, 2), item("minecraft:fishing_rod", 14), item("minecraft:pumpkin_seeds", 14, 2, 4), nothing=60))
FREMENNIK_MERCHANT_LOOT = chest(
    rolls(3, 4, item("minecraft:paper", 16, 3, 8), item("minecraft:book", 12, 1, 3), item("minecraft:map", 10, 1, 2), item("minecraft:gold_nugget", 12, 3, 9),
          item("minecraft:bread", 10, 1, 3), item("minecraft:white_candle", 8, 2, 5), item("minecraft:blue_candle", 8, 1, 3),
          item("minecraft:light_blue_dye", 8, 1, 4), item("minecraft:lapis_lazuli", 6, 1, 3), item("minecraft:leather", 10, 2, 4)),
    rolls(1, 1, item("minecraft:emerald", 40, 1, 3), item("minecraft:compass", 20), nothing=40))
FREMENNIK_SMITHY_LOOT = chest(
    rolls(2, 4, item("minecraft:coal", 20, 3, 8), item("minecraft:iron_ingot", 16, 1, 4), item("minecraft:iron_nugget", 14, 3, 9),
          item("minecraft:copper_ingot", 12, 2, 6), item("minecraft:spruce_planks", 10, 4, 8), item("minecraft:cooked_salmon", 12, 1, 3), item("minecraft:bread", 12, 1, 3)),
    rolls(1, 1, item("minecraft:iron_axe", 10), item("minecraft:iron_pickaxe", 8), item("minecraft:iron_sword", 8), item("minecraft:iron_shovel", 6),
          item("minecraft:iron_helmet", 6), item("minecraft:iron_boots", 6), item("minecraft:bucket", 10), item("minecraft:shears", 8), nothing=38))


# Morytania's have meat, mushrooms and what grows in its mud, and are worth as much.
MORYTANIA_HOUSE_LOOT = chest(
    rolls(3, 5, item("minecraft:bread", 14, 1, 4), item("minecraft:cooked_mutton", 12, 1, 3), item("minecraft:potato", 12, 2, 5),
          item("minecraft:brown_mushroom", 10, 1, 4), item("minecraft:red_mushroom", 8, 1, 3), item("willow_log", 8, 2, 5), item("willow_planks", 8, 4, 10),
          item("minecraft:white_wool", 8, 1, 4), item("minecraft:brown_wool", 6, 1, 3), item("minecraft:red_wool", 6, 1, 3), item("minecraft:leather", 8, 1, 3),
          item("minecraft:string", 10, 2, 5), item("minecraft:coal", 8, 2, 5)),
    rolls(1, 1, item("minecraft:emerald", 14, 1, 2), item("willow_sapling", 14, 1, 2), item("minecraft:lantern", 10), nothing=48))
MORYTANIA_GRANARY_LOOT = chest(
    rolls(3, 5, item("minecraft:cooked_beef", 14, 1, 4), item("minecraft:beef", 12, 2, 5), item("minecraft:cooked_mutton", 12, 1, 4), item("minecraft:mutton", 10, 2, 5),
          item("minecraft:bone", 12, 2, 6), item("minecraft:potato", 10, 3, 7), item("minecraft:beetroot", 10, 3, 7), item("minecraft:brown_mushroom", 10, 2, 5),
          item("minecraft:pumpkin", 8, 1, 3), item("minecraft:bread", 10, 2, 4), item("minecraft:bone_meal", 8, 3, 8)),
    rolls(1, 1, item("minecraft:emerald", 12, 1, 2), item("minecraft:pumpkin_seeds", 14, 2, 4), item("minecraft:beetroot_seeds", 14, 2, 4), nothing=60))
MORYTANIA_MERCHANT_LOOT = chest(
    rolls(3, 4, item("minecraft:paper", 16, 3, 8), item("minecraft:glass_bottle", 12, 1, 4), item("minecraft:book", 10, 1, 3), item("minecraft:map", 8, 1, 2),
          item("minecraft:gold_nugget", 12, 3, 9), item("minecraft:bread", 10, 1, 3), item("minecraft:red_dye", 8, 1, 4), item("minecraft:green_dye", 8, 1, 4),
          item("minecraft:white_candle", 8, 2, 5), item("minecraft:leather", 10, 2, 4)),
    rolls(1, 1, item("minecraft:emerald", 40, 1, 3), item("minecraft:compass", 20), nothing=40))
MORYTANIA_SMITHY_LOOT = chest(
    rolls(2, 4, item("minecraft:coal", 20, 3, 8), item("minecraft:iron_ingot", 16, 1, 4), item("minecraft:iron_nugget", 14, 3, 9),
          item("minecraft:copper_ingot", 10, 2, 6), item("minecraft:cobbled_deepslate", 10, 4, 12), item("willow_planks", 10, 4, 8), item("minecraft:bread", 12, 1, 3)),
    rolls(1, 1, item("minecraft:iron_sword", 8), item("minecraft:iron_pickaxe", 8), item("minecraft:iron_axe", 8), item("minecraft:iron_shovel", 8),
          item("minecraft:iron_helmet", 6), item("minecraft:iron_boots", 6), item("minecraft:bucket", 10), item("minecraft:shears", 8), nothing=38))


def monster_room_loot(old):
    """For Gielinor's monster rooms: vanilla's dungeon chest with the region's bones, potions and metals. The temple, which is guarded, has the better things."""
    book = {"function": "minecraft:enchant_randomly", **({} if old else {"options": "#minecraft:on_random_loot"})}
    return chest(
        rolls(1, 3, item("minecraft:saddle", 20), item("minecraft:golden_apple", 15), item("minecraft:enchanted_golden_apple", 2),
              item("minecraft:music_disc_otherside", 2), item("minecraft:music_disc_13", 15), item("minecraft:music_disc_cat", 15),
              item("minecraft:name_tag", 20), item("minecraft:golden_horse_armor", 10), item("minecraft:iron_horse_armor", 15),
              item("minecraft:diamond_horse_armor", 5), {**item("minecraft:book", 10), "functions": [book]}),
        rolls(1, 4, item("minecraft:iron_ingot", 10, 1, 4), item("minecraft:gold_ingot", 5, 1, 4), item("minecraft:bread", 20),
              item("minecraft:wheat", 20, 1, 4), item("minecraft:bucket", 10), item("minecraft:redstone", 15, 1, 4),
              item("minecraft:coal", 15, 1, 4), item("minecraft:melon_seeds", 10, 2, 4), item("minecraft:pumpkin_seeds", 10, 2, 4),
              item("minecraft:beetroot_seeds", 10, 2, 4), item("prayer_potion_1", 8), item("prayer_potion_2", 5),
              item("mithril_bar", 7, 1, 2), item("adamant_bar", 2)),
        rolls(3, 3, item("minecraft:bone", 10, 1, 8), item("minecraft:gunpowder", 10, 1, 8), item("minecraft:rotten_flesh", 10, 1, 8),
              item("minecraft:string", 10, 1, 8), item("big_bones", 10, 1, 2), item("minecraft:arrow", 10, 4, 10)),
        rolls(1, 1, item("mithril_scimitar", 4), item("mithril_med_helm", 4), nothing=92))


# ---- All of them ----


def temple():
    cells = chaos_temple.build()
    made, low = template(cells, lambda x, z: abs(x) <= 7 and -9 <= z <= 9, TEMPLE_DATA, anchor=(0, 0, 4))
    # The nave and its steps, where skeletons appear: from the wall behind the altar to the door.
    nave = {"from": [-6 - low[0], 1, -7 - low[2]], "to": [6 - low[0], 5, 8 - low[2]]}
    return {
        "templates": {"chaos_temple/nave": made},
        "pools": {"chaos_temple/start": pool(("chaos_temple/nave", 1))},
        "structure": structure("chaos_temple", room=16, off_lava=True, guards={"entity": "minecraft:wither_skeleton", **nave}),
        "biomes": ["wildycraft:wilderness"],
        "loot": {"chests/chaos_temple": TEMPLE_LOOT},
    }


def castle():
    # Only the court, its buildings and the landing. The land outside of the walls keeps what is above it.
    made, _ = template(lumbridge_castle.build(), lambda x, z: -18 <= x <= 22 and abs(z) <= 16 or 23 <= x <= 25 and -15 <= z <= -1,
                       CASTLE_DATA, anchor=(0, 0, 0))
    return {
        "templates": {"lumbridge_castle/castle": made},
        "pools": {"lumbridge_castle/start": pool(("lumbridge_castle/castle", 1))},
        # Its place is that of LumbridgeSite in Java. The game must not shape the ground for it, which would fill up the river.
        # It comes before the plants of its step but after the springs and the sand of the banks, which would otherwise be in it.
        "structure": {
            "type": "wildycraft:lumbridge_castle", "biomes": "#wildycraft:has_structure/lumbridge_castle", "step": "vegetal_decoration",
            "terrain_adaptation": "none", "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}},
            "start_pool": "wildycraft:lumbridge_castle/start"},
        "set": {"structures": [{"structure": "wildycraft:lumbridge_castle", "weight": 1}], "placement": {"type": "wildycraft:lumbridge"}},
        "biomes": ["wildycraft:misthalin_plains"],
        "loot": {"chests/lumbridge_castle_smithy": SMITHY_LOOT, "chests/lumbridge_castle_chapel": CHAPEL_LOOT},
    }


def bridge():
    # Java builds it, as no two rivers are as wide: see LumbridgeBridgeLayout. So there is no template.
    return {
        "templates": {},
        "pools": {},
        "structure": {
            "type": "wildycraft:lumbridge_bridge", "biomes": "#wildycraft:has_structure/lumbridge_bridge", "step": "vegetal_decoration",
            "terrain_adaptation": "none", "spawn_overrides": {"monster": {"bounding_box": "piece", "spawns": []}}},
        "set": {"structures": [{"structure": "wildycraft:lumbridge_bridge", "weight": 1}], "placement": {"type": "wildycraft:lumbridge_bridge"}},
        # It is asked about a single place at the river, and the castle has made sure of the land already.
        "biomes": ["#wildycraft:is_gielinor"],
        # In the barrel with the catch, wherever people fish.
        "loot": {"chests/lumbridge_fishing": chest(rolls(3, 3, item("minecraft:fishing_rod", 1)))},
    }


def landmark(name, piece, cells, inside, room, data=None, loot=None):
    """A place to find one's way by in both parts of the Wilderness. SITES and KEEPS say how far apart they are."""
    made, _ = template(cells, inside, data or {}, anchor=(0, 0, 0))
    return {
        "templates": {"%s/%s" % (name, piece): made},
        "pools": {name + "/start": pool(("%s/%s" % (name, piece), 1))},
        "structure": structure(name, room=room, off_lava=True),
        "biomes": ["wildycraft:wilderness", "wildycraft:wilderness_volcanic"],
        "loot": loot or {},
    }


def obelisk():
    # The deck and its steps. There is no chest, as it is a place to pass by.
    return landmark("wilderness_obelisk", "obelisk", wilderness_obelisk.build(), lambda x, z: max(abs(x), abs(z)) <= 6, 10)


def keep():
    # The tower and its gate. The land keeps what is above it around the rubble and the path.
    return landmark("cinder_keep", "keep", cinder_keep.build(), lambda x, z: abs(x) <= 5 and -5 <= z <= 6, 11, KEEP_DATA,
                    {"chests/cinder_keep": KEEP_LOOT})


def village_templates(module):
    """The pieces of the villages of one land. Their chests and banners may face any way."""
    made = {}
    for name, (cells, jigsaws, corners, loot, residents) in module.pieces().items():
        data = {"minecraft:blue_wall_banner[facing=%s]" % side: CASTLE_CLOTH for side in ("north", "south", "west", "east")}
        if hasattr(module, "cloth"):
            data = {"minecraft:%s_wall_banner[facing=%s]" % (colour, side): banner(*((kind, COLOURS[dye]) for kind, dye in patterns))
                    for colour, patterns in module.cloth(name).items() for side in ("north", "south", "west", "east")}
        if loot:
            data.update({"minecraft:chest[facing=%s]" % side: chest_of(loot) for side in ("north", "south", "west", "east")})
        made["%s/%s" % (module.STYLE.templates, name)], _ = template(cells, lambda x, z: False, data, jigsaws=jigsaws, corners=corners, residents=residents)
    return made


def village_structure(name, land, spawns=None):
    # Its place is up to GielinorVillageStructure in Java, and VillageStyle there says what it is finished with. Its mobs are those of any village, so most have no
    # spawn_overrides.
    return {
        "type": "wildycraft:village", "biomes": "#wildycraft:has_structure/" + name, "step": "surface_structures", "terrain_adaptation": "beard_thin",
        "spawn_overrides": spawns or {}, "start_pool": "wildycraft:village/%s/town_centers" % land, "size": 6, "max_distance_from_center": 96, "style": land}


def village():
    return {
        "templates": village_templates(misthalin_village),
        "pools": misthalin_village.pools(),
        "processors": {"street_misthalin": misthalin_village.PROCESSORS},
        "structure": village_structure("misthalin_village", "misthalin"),
        # As often as vanilla's villages, and so far apart that no two can meet.
        "set": structure_set(["misthalin_village"], 28, 12, 1_847_293_519),
        "biomes": ["wildycraft:misthalin_plains"],
        "loot": {"chests/misthalin_village_" + name: table for name, table in (
            ("house", VILLAGE_HOUSE_LOOT), ("granary", VILLAGE_GRANARY_LOOT), ("merchant", VILLAGE_MERCHANT_LOOT), ("smithy", VILLAGE_SMITHY_LOOT),
            ("church", VILLAGE_CHURCH_LOOT))},
    }


def kharidian_village():
    return {
        "templates": village_templates(desert_village),
        "pools": desert_village.pools(),
        "processors": {"street_kharidian": desert_village.PROCESSORS, "zombie_kharidian": desert_village.WEAR},
        "structure": village_structure("kharidian_village", "kharidian"),
        # More places than in Misthalin, as dunes and cliffs leave fewer of them even enough: with 28 chunks there were half as many villages on the same land.
        # The two lands never border on each other, so that their villages do not meet.
        "set": structure_set(["kharidian_village"], 24, 12, 1_924_617_383),
        "biomes": ["wildycraft:kharidian_desert"],
        "loot": {"chests/kharidian_village_" + name: table for name, table in (
            ("house", KHARIDIAN_HOUSE_LOOT), ("granary", KHARIDIAN_GRANARY_LOOT), ("merchant", KHARIDIAN_MERCHANT_LOOT), ("smithy", KHARIDIAN_SMITHY_LOOT),
            ("sanctuary", VILLAGE_CHURCH_LOOT))},
    }


def northern_village():
    return {
        "templates": village_templates(fremennik_village),
        "pools": fremennik_village.pools(),
        "processors": {"street_fremennik": fremennik_village.PROCESSORS, "zombie_fremennik": fremennik_village.WEAR},
        "structure": village_structure("fremennik_village", "fremennik"),
        "set": structure_set(["fremennik_village"], 28, 12, 1_733_905_267),
        "biomes": ["wildycraft:fremennik_icelands"],
        "loot": {"chests/fremennik_village_" + name: table for name, table in (
            ("house", FREMENNIK_HOUSE_LOOT), ("granary", FREMENNIK_GRANARY_LOOT), ("merchant", FREMENNIK_MERCHANT_LOOT), ("smithy", FREMENNIK_SMITHY_LOOT),
            ("shrine", VILLAGE_CHURCH_LOOT))},
    }


def haunted_village():
    return {
        "templates": village_templates(morytania_village),
        "pools": morytania_village.pools(),
        "processors": {"street_morytania": morytania_village.PROCESSORS},
        # It is dark below the houses all day, so the game would fill the space between the stilts with monsters. What is outside of every piece stays as dangerous as
        # the forest is.
        "structure": village_structure("morytania_village", "morytania", {"monster": {"bounding_box": "piece", "spawns": []}}),
        # More places than in Misthalin, as the forest is only a half of Morytania. The swamp beside it has too much water.
        "set": structure_set(["morytania_village"], 20, 12, 1_656_208_847),
        "biomes": ["wildycraft:morytania_forest"],
        "loot": {"chests/morytania_village_" + name: table for name, table in (
            ("house", MORYTANIA_HOUSE_LOOT), ("granary", MORYTANIA_GRANARY_LOOT), ("merchant", MORYTANIA_MERCHANT_LOOT), ("smithy", MORYTANIA_SMITHY_LOOT),
            ("chapel", VILLAGE_CHURCH_LOOT))},
    }


STRUCTURES = {"chaos_temple": temple, "lumbridge_castle": castle, "lumbridge_bridge": bridge, "wilderness_obelisk": obelisk, "cinder_keep": keep,
              "misthalin_village": village, "kharidian_village": kharidian_village, "fremennik_village": northern_village,
              "morytania_village": haunted_village}
# In 1470 x 1470 blocks, which is about as large as a Wilderness is, there are some 2.6 obelisks, 6 keeps and 0.3 temples. Few places have the
# ground for a temple, and the game puts an obelisk where a temple does not fit. So temples are rare although chance picks both as often.
# Two of that grid are 26 chunks apart at least, of which StructureSites may take 36 blocks at either end, and never meet. Keeps
# stay off the grid in the same way, whether or not anything stands there. WildernessPlacement in Java spreads them by the land there is, at least
# `apart` chunks from each other, so that most Wildernesses get 5 to 7: fewer chunks give more keeps.
SITES = structure_set(["wilderness_obelisk", "chaos_temple"], 35, 26, 1_620_041_503)
KEEPS = {"structures": [{"structure": "wildycraft:cinder_keep", "weight": 1}],
         "placement": {"type": "wildycraft:wilderness", "spacing": 36, "apart": 35, "room": 11, "salt": 1_739_284_611,
                       "other_set": "wildycraft:wilderness_sites", "off_others": 7}}
# The sets of structures that have none of their own.
SHARED_SETS = {"wilderness_sites": SITES, "cinder_keep": KEEPS}


def files(shared, versioned):
    """Every file by path: JSON values, and bytes for templates."""
    result = {}
    old = versioned % "1.20.1" + "/data/%s/" % NS
    data = shared + "/data/%s/" % NS
    for name, build in STRUCTURES.items():
        made = build()
        for path, value in made["templates"].items():
            result[data + "structure/%s.nbt" % path] = result[old + "structures/%s.nbt" % path] = nbt.file(value)
        for path, value in made["pools"].items():
            result[data + "worldgen/template_pool/%s.json" % path] = value
        for path, value in made.get("processors", {}).items():
            result[data + "worldgen/processor_list/%s.json" % path] = value
        if "structure" in made:
            result[data + "worldgen/structure/%s.json" % name] = made["structure"]
            result[data + "tags/worldgen/biome/has_structure/%s.json" % name] = {"values": made["biomes"]}
        if "set" in made:
            result[data + "worldgen/structure_set/%s.json" % name] = made["set"]
        for path, value in made["loot"].items():
            result[data + "loot_table/%s.json" % path] = result[old + "loot_tables/%s.json" % path] = value
    for module in (misthalin_village, desert_village, fremennik_village, morytania_village):
        result[shared + "/data/waystones/worldgen/template_pool/%swaystones.json" % module.FOLDER] = module.WAYSTONES
    # Not a structure's: the Java class MonsterRoomFeature names it.
    result[data + "loot_table/chests/monster_room.json"] = monster_room_loot(False)
    result[old + "loot_tables/chests/monster_room.json"] = monster_room_loot(True)
    for name, value in SHARED_SETS.items():
        result[data + "worldgen/structure_set/%s.json" % name] = value
    return result
