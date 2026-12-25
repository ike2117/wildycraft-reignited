"""Gielinor's biomes: climate, colours, sounds, plants and animals."""
import features

# ---- Animals and monsters: type, weight, smallest and largest group ----

NIGHT = (("spider", 100, 4, 4), ("zombie", 95, 4, 4), ("zombie_villager", 5, 1, 1), ("skeleton", 100, 4, 4),
         ("creeper", 100, 4, 4), ("slime", 100, 4, 4), ("enderman", 10, 1, 4), ("witch", 5, 1, 1))
FARM = (("sheep", 12, 4, 4), ("pig", 10, 4, 4), ("chicken", 10, 4, 4), ("cow", 8, 4, 4))
BATS = (("bat", 10, 8, 8),)
GLOW_SQUID = (("glow_squid", 10, 4, 6),)
# Vanilla deserts got camels after 1.21.1. Older versions have no rule about where one may appear.
CAMELS = (("camel", 4, 1, 1),)


def colours(grass, foliage, water, water_fog, fog, sky):
    return {"grass": grass, "foliage": foliage, "water": water, "water_fog": water_fog, "fog": fog, "sky": sky}


GREEN = ("#79c05a", "#59ae30")
SLATE = ("#5f80b8", "#16203a")
BLUE = ("#3f76e4", "#050533")
CLEAR = ("#c0d8ff", "#78a7ff")
TREELESS = ("minecraft:brown_mushroom_normal", "minecraft:red_mushroom_normal")
METALS = ("ore_mithril", "ore_adamantite", "ore_runite")
WILD_METALS = ("ore_mithril_rich", "ore_adamantite_rich", "ore_runite_rich")
SHORES = ("minecraft:disk_sand", "minecraft:disk_clay", "minecraft:disk_gravel")


def land(climate, look, plants, creatures=FARM, monsters=NIGHT, metals=METALS, **extra):
    temperature, downfall, rain = climate
    return {"temperature": temperature, "downfall": downfall, "rain": rain, "colours": colours(*look),
            "plants": plants, "creatures": creatures, "monsters": monsters, "metals": metals, **extra}


# In the order of the Java enum GielinorBiome.
BIOMES = {
    "misthalin_plains": land(
        (0.8, 0.4, True), ("#bcc650", "#7fa638") + SLATE + ("#dde3cd", "#8db6dc"),
        ("trees_misthalin_plains", "willows", "shrubs", "flowers_misthalin", "minecraft:patch_tall_grass_2",
         "minecraft:patch_grass_plain", "minecraft:patch_sugar_cane") + TREELESS + SHORES,
        FARM + (("horse", 5, 2, 6), ("donkey", 1, 1, 3))),
    "misthalin_woods": land(
        (0.7, 0.7, True), ("#a3b548", "#6f9a35") + SLATE + ("#c9d6bb", "#7fa9c9"),
        ("trees_misthalin_woods", "willows", "shrubs", "flowers_misthalin", "minecraft:patch_large_fern",
         "minecraft:patch_grass_forest", "minecraft:patch_sugar_cane") + TREELESS + SHORES,
        FARM + (("wolf", 5, 4, 4), ("rabbit", 4, 2, 3)), particle=("spore_blossom_air", 0.002)),
    "kandarin_woodlands": land(
        (0.65, 0.75, True), ("#88b848", "#c2842a", "#3b82d6", "#050533", "#c8dcff", "#7faeff"),
        ("trees_kandarin_woodlands", "minecraft:flower_meadow", "minecraft:patch_tall_grass_2",
         "minecraft:patch_grass_forest", "minecraft:patch_berry_rare", "minecraft:patch_sugar_cane",
         "minecraft:patch_pumpkin", "ore_coal_rich") + TREELESS + SHORES,
        (("sheep", 8, 4, 4), ("cow", 8, 4, 4), ("horse", 4, 2, 6), ("fox", 6, 2, 4), ("wolf", 5, 4, 4),
         ("rabbit", 6, 2, 3))),
    "wilderness": land(
        (0.5, 0.1, True), ("#5c5238", "#4a412c", "#571f1f", "#1c0808", "#372f31", "#282125"),
        ("trees_wilderness", "minecraft:patch_dead_bush", "lake_lava_wilderness", "lava_river", "lava_crack", "war_craters", "warzone"),
        (), (("skeleton", 110, 4, 4), ("zombie", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4),
             ("enderman", 25, 1, 4), ("wither_skeleton", 15, 1, 3)),
        WILD_METALS, particle=("ash", 0.045), mood="ambient.soul_sand_valley.mood", clouds="#55362e2e", lakes=("lake_lava", "lake_lava_high")),
    "wilderness_volcanic": land(
        (2.0, 0.0, False), ("#362924", "#2b201c", "#7a1d14", "#260705", "#2f1b18", "#1f1010"),
        ("crater_lava", "lake_lava_volcanic", "basalt_columns", "lava_river", "lava_crack", "war_craters", "warzone",
         "trees_wilderness_volcanic"),
        (), (("skeleton", 80, 4, 4), ("wither_skeleton", 35, 1, 4), ("enderman", 20, 1, 4), ("magma_cube", 10, 1, 3)),
        WILD_METALS, particle=("white_ash", 0.06), mood="ambient.basalt_deltas.mood", clouds="#662b1c1a",
        loop="ambient.basalt_deltas.loop", additions=("ambient.basalt_deltas.additions", 0.008),
        lakes=("lake_lava", "lake_lava_high")),
    "morytania_swamp": land(
        (0.7, 0.9, True), ("#4d5e37", "#3e4d2c", "#5f8272", "#1b2412", "#4a5443", "#282e23"),
        ("trees_morytania_dead", "minecraft:trees_swamp", "minecraft:flower_swamp", "minecraft:patch_grass_normal",
         "minecraft:patch_dead_bush", "minecraft:patch_waterlily", "minecraft:brown_mushroom_swamp",
         "minecraft:red_mushroom_swamp", "minecraft:patch_sugar_cane_swamp", "minecraft:seagrass_swamp"),
        (("frog", 10, 2, 5),),
        (("zombie", 120, 4, 4), ("skeleton", 100, 4, 4), ("spider", 90, 4, 4), ("slime", 80, 4, 4),
         ("witch", 25, 1, 1), ("cave_spider", 20, 1, 3)),
        particle=("mycelium", 0.015), mood="ambient.crimson_forest.mood"),
    "morytania_forest": land(
        (0.5, 0.85, True), ("#414f32", "#334026", "#455930", "#141c0f", "#3c443a", "#232924"),
        ("trees_morytania_forest", "minecraft:patch_large_fern", "minecraft:patch_grass_taiga",
         "minecraft:patch_dead_bush", "minecraft:brown_mushroom_taiga", "minecraft:red_mushroom_taiga",
         "minecraft:patch_pumpkin"),
        (("wolf", 10, 4, 4),),
        (("zombie", 120, 4, 4), ("skeleton", 100, 4, 4), ("spider", 100, 4, 4), ("witch", 20, 1, 1),
         ("enderman", 15, 1, 4)),
        particle=("ash", 0.012), mood="ambient.soul_sand_valley.mood"),
    "kharidian_desert": land(
        (2.0, 0.0, False), ("#bfb755", "#aea42a", "#43a5c4", "#123d4d", "#e8d7b0", "#8ec4ff"),
        ("minecraft:patch_dead_bush_2", "minecraft:patch_cactus_desert", "minecraft:patch_sugar_cane_desert",
         "minecraft:fossil_upper", "ore_gold_rich"),
        (("rabbit", 6, 2, 3),),
        (("husk", 100, 4, 4), ("skeleton", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4),
         ("enderman", 10, 1, 4)),
        modern_creatures=CAMELS, lakes=("lake_lava", "lake_lava_high")),
    "kharidian_oasis": land(
        (1.5, 0.5, False), ("#6cc24a", "#55b532", "#3bc2cf", "#0d4a52", "#d6e6d8", "#85c2ff"),
        ("minecraft:trees_sparse_jungle", "minecraft:trees_savanna", "minecraft:flower_default",
         "minecraft:patch_grass_plain", "minecraft:patch_sugar_cane", "minecraft:patch_melon",
         "minecraft:seagrass_river", "minecraft:disk_sand", "minecraft:disk_clay"),
        (("rabbit", 6, 2, 3), ("frog", 8, 2, 5), ("parrot", 4, 1, 2)),
        modern_creatures=CAMELS),
    "karamja_jungle": land(
        (0.95, 0.9, True), ("#45c43b", "#2db825", "#2eb8b0", "#0a4240", "#b8e3d8", "#6fb8ff"),
        ("minecraft:bamboo_light", "minecraft:trees_jungle", "minecraft:flower_default", "minecraft:patch_grass_jungle",
         "minecraft:patch_sugar_cane", "minecraft:patch_melon", "minecraft:vines", "ore_gold_rich") + SHORES,
        (("parrot", 30, 1, 2), ("chicken", 10, 4, 4), ("pig", 10, 4, 4), ("ocelot", 4, 1, 3), ("panda", 2, 1, 2))),
    "karamja_volcano": land(
        (1.8, 0.1, False), ("#5c7a3b", "#49692d", "#4a6b6e", "#172629", "#6e5c55", "#5e6b78"),
        ("crater_lava", "lake_lava_volcanic", "minecraft:trees_sparse_jungle", "minecraft:patch_grass_jungle", "ore_gold_rich"),
        (), (("skeleton", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4), ("enderman", 15, 1, 4),
             ("magma_cube", 10, 1, 3)),
        ("ore_mithril", "ore_adamantite_rich", "ore_runite"),
        particle=("ash", 0.025), mood="ambient.basalt_deltas.mood", lakes=("lake_lava", "lake_lava_high")),
    "fremennik_icelands": land(
        (-0.5, 0.8, True), ("#5c8c78", "#487564", "#395e9e", "#081633", "#b8d0e8", "#7da6d9"),
        ("trees_fremennik_icelands", "minecraft:patch_large_fern", "minecraft:patch_grass_taiga_2",
         "minecraft:patch_berry_common", "minecraft:forest_rock"),
        (("wolf", 8, 4, 4), ("fox", 6, 2, 4), ("rabbit", 6, 2, 3), ("goat", 5, 1, 3), ("polar_bear", 4, 1, 2)),
        (("stray", 80, 4, 4), ("zombie", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4),
         ("skeleton", 40, 4, 4), ("enderman", 10, 1, 4))),
    "troll_country": land(
        (-0.7, 0.9, True), ("#6b8f7a", "#577a66", "#3a66a8", "#0a1a38", "#c9ddf0", "#8cb5e8"),
        ("trees_troll_country", "minecraft:ice_patch", "ore_coal_rich", "ore_iron_rich"),
        (("goat", 10, 1, 3), ("polar_bear", 3, 1, 2)),
        (("stray", 90, 4, 4), ("zombie", 80, 4, 4), ("spider", 70, 4, 4), ("skeleton", 60, 4, 4),
         ("creeper", 60, 4, 4), ("enderman", 10, 1, 4)),
        ("ore_mithril_rich", "ore_adamantite", "ore_runite")),
    "tirannwn_forest": land(
        (0.6, 0.95, True), ("#34a875", "#248f60", "#2e9e9b", "#0b3d3b", "#8cc4b8", "#6cb8c4"),
        ("minecraft:glow_lichen", "trees_tirannwn_forest", "minecraft:flower_meadow", "minecraft:patch_large_fern",
         "minecraft:patch_grass_taiga", "minecraft:brown_mushroom_taiga", "minecraft:forest_rock",
         "minecraft:amethyst_geode", "minecraft:patch_sugar_cane") + SHORES,
        (("fox", 6, 2, 4), ("rabbit", 6, 2, 3), ("parrot", 6, 1, 2), ("wolf", 4, 4, 4)),
        (("skeleton", 90, 4, 4), ("spider", 90, 4, 4), ("creeper", 70, 4, 4), ("enderman", 20, 1, 4),
         ("witch", 15, 1, 1)),
        particle=("spore_blossom_air", 0.008), mood="ambient.warped_forest.mood"),
    "varlamore_savannah": land(
        (1.2, 0.15, False), ("#bfa847", "#a89332", "#3ca3c4", "#0e3c4d", "#e3d9b8", "#8ac4ff"),
        ("minecraft:trees_savanna", "minecraft:flower_default", "minecraft:patch_tall_grass",
         "minecraft:patch_grass_savanna", "minecraft:patch_sugar_cane", "minecraft:patch_melon") + SHORES,
        (("horse", 8, 2, 6), ("llama", 8, 4, 4), ("sheep", 8, 4, 4), ("cow", 8, 4, 4), ("goat", 4, 1, 3),
         ("rabbit", 4, 2, 3))),
    "fossil_mushroom_forest": land(
        (0.85, 0.9, True), ("#97b544", "#74a337", "#3f9ba3", "#0c363b", "#b9d0c0", "#86b9d2"),
        ("fossil_island", "fossil_toadstools", "minecraft:patch_large_fern", "minecraft:patch_grass_jungle",
         "minecraft:fossil_upper", "minecraft:seagrass_normal"),
        (("frog", 8, 2, 5), ("turtle", 6, 2, 4), ("parrot", 8, 1, 2)),
        (("zombie", 60, 4, 4), ("skeleton", 60, 4, 4), ("spider", 60, 4, 4)),
        particle=("spore_blossom_air", 0.008)),
    "gielinor_beach": land(
        (0.8, 0.4, True), GREEN + BLUE + CLEAR,
        ("minecraft:patch_sugar_cane", "minecraft:seagrass_normal") + SHORES, (("turtle", 5, 2, 5),)),
    "gielinor_river": land(
        (0.5, 0.5, True), ("#94b04c", "#6b9134") + SLATE + ("#d3ddd2", "#87b2da"),
        ("minecraft:patch_grass_normal", "minecraft:patch_sugar_cane", "minecraft:seagrass_river") + SHORES,
        (("frog", 4, 2, 5),), NIGHT + (("drowned", 100, 1, 1),),
        water=(("squid", 2, 1, 4),), fish=(("salmon", 5, 1, 5),)),
    "gielinor_ocean": land(
        (0.5, 0.5, True), ("#71b856", "#56a332", "#3668c9", "#050533") + CLEAR,
        ("minecraft:seagrass_normal", "minecraft:kelp_cold") + SHORES,
        (), NIGHT + (("drowned", 5, 1, 1),),
        water=(("squid", 4, 1, 4), ("dolphin", 2, 1, 2)), fish=(("cod", 10, 3, 6), ("salmon", 5, 1, 5))),
}

# Patches in the grass: the Java class GielinorTints.
PAINTED = "wildycraft:painted"
CARVERS = ["wildycraft:classic_cave", "wildycraft:classic_ravine"]


def number(colour):
    return int(colour[1:], 16)


def mood(data):
    return {"sound": "minecraft:" + data.get("mood", "ambient.cave"), "tick_delay": 6000, "block_search_extent": 8,
            "offset": 2.0}


def spawners(data, modern):
    def group(entries):
        return [{"type": "minecraft:" + kind, "weight": weight, "minCount": low, "maxCount": high}
                for kind, weight, low, high in entries]
    creatures = data["creatures"] + (data.get("modern_creatures", ()) if modern else ())
    return {"monster": group(data["monsters"]), "creature": group(creatures), "ambient": group(BATS), "axolotls": [],
            "underground_water_creature": group(GLOW_SQUID), "water_creature": group(data.get("water", ())),
            "water_ambient": group(data.get("fish", ())), "misc": []}


def placed_features(data, modern):
    names = set(features.UNDERGROUND) | {"spring_water", "spring_lava", "minecraft:freeze_top_layer"}
    names |= set(data.get("lakes", ("lake_water", "lake_lava", "lake_lava_high")))
    return features.ordered(names | set(data["metals"]) | set(data["plants"]), modern)


def biome(name, modern):
    data = BIOMES[name]
    look = data["colours"]
    common = {"has_precipitation": data["rain"], "temperature": data["temperature"], "downfall": data["downfall"]}
    rest = {"features": placed_features(data, modern), "spawners": spawners(data, modern), "spawn_costs": {}}
    if modern:
        attributes = {"minecraft:visual/fog_color": look["fog"], "minecraft:visual/sky_color": look["sky"],
                      "minecraft:visual/water_fog_color": look["water_fog"]}
        if "clouds" in data:
            attributes["minecraft:visual/cloud_color"] = data["clouds"]
        if "particle" in data:
            particle, probability = data["particle"]
            attributes["minecraft:visual/ambient_particles"] = [
                {"particle": {"type": "minecraft:" + particle}, "probability": probability}]
        sounds = {"mood": mood(data)}
        if "loop" in data:
            sounds["loop"] = "minecraft:" + data["loop"]
        if "additions" in data:
            sounds["additions"] = {"sound": "minecraft:" + data["additions"][0], "tick_chance": data["additions"][1]}
        attributes["minecraft:audio/ambient_sounds"] = sounds
        effects = {"water_color": look["water"], "grass_color": look["grass"], "foliage_color": look["foliage"],
                   "grass_color_modifier": PAINTED}
        return {**common, "attributes": attributes, "effects": effects, "carvers": CARVERS, **rest}

    effects = {"fog_color": number(look["fog"]), "sky_color": number(look["sky"]),
               "water_color": number(look["water"]), "water_fog_color": number(look["water_fog"]),
               "grass_color": number(look["grass"]), "foliage_color": number(look["foliage"]),
               "grass_color_modifier": PAINTED, "mood_sound": mood(data)}
    if "particle" in data:
        effects["particle"] = {"options": {"type": "minecraft:" + data["particle"][0]},
                               "probability": data["particle"][1]}
    if "loop" in data:
        effects["ambient_sound"] = "minecraft:" + data["loop"]
    if "additions" in data:
        effects["additions_sound"] = {"sound": "minecraft:" + data["additions"][0], "tick_chance": data["additions"][1]}
    return {**common, "effects": effects, "carvers": {"air": CARVERS}, **rest}


def tags():
    """Not in here: vanilla's is_forest, is_mountain and so on, which would let vanilla structures generate."""
    def ids(*names):
        return ["wildycraft:" + name for name in names]
    return {
        "wildycraft:is_gielinor": ids(*BIOMES),
        "wildycraft:is_misthalin": ids("misthalin_plains", "misthalin_woods"),
        "wildycraft:is_wilderness": ids("wilderness", "wilderness_volcanic"),
        "wildycraft:is_morytania": ids("morytania_swamp", "morytania_forest"),
        "wildycraft:is_kharidian": ids("kharidian_desert", "kharidian_oasis"),
        "wildycraft:is_karamja": ids("karamja_jungle", "karamja_volcano"),
        "minecraft:allows_surface_slime_spawns": ids("morytania_swamp"),
        "minecraft:more_frequent_drowned_spawns": ids("gielinor_river"),
        "minecraft:spawns_cold_variant_frogs": ids("fremennik_icelands", "troll_country"),
        "minecraft:spawns_warm_variant_frogs": ids("karamja_jungle", "kharidian_oasis"),
        "minecraft:spawns_snow_foxes": ids("fremennik_icelands", "troll_country"),
        "minecraft:spawns_white_rabbits": ids("fremennik_icelands", "troll_country"),
        "minecraft:spawns_gold_rabbits": ids("kharidian_desert", "kharidian_oasis"),
        "minecraft:spawns_cold_variant_farm_animals": ids("fremennik_icelands", "troll_country"),
        "minecraft:spawns_warm_variant_farm_animals": ids("varlamore_savannah", "karamja_jungle", "kharidian_oasis"),
        "minecraft:water_on_map_outlines": ids("gielinor_ocean", "gielinor_river", "morytania_swamp"),
    }
