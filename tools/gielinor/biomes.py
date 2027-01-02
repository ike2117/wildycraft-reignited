"""Gielinor's biomes: climate, colours, sounds, plants and animals."""
import features

# ---- Animals and monsters: type, weight, smallest and largest group ----

NIGHT = (("spider", 100, 4, 4), ("zombie", 95, 4, 4), ("zombie_villager", 5, 1, 1), ("skeleton", 100, 4, 4),
         ("creeper", 100, 4, 4), ("slime", 100, 4, 4), ("enderman", 10, 1, 4), ("witch", 5, 1, 1))
FARM = (("sheep", 12, 4, 4), ("pig", 10, 4, 4), ("chicken", 10, 4, 4), ("cow", 8, 4, 4))
BATS = (("bat", 10, 8, 8),)
FOSSIL_NIGHT = (("zombie", 60, 4, 4), ("skeleton", 60, 4, 4), ("spider", 60, 4, 4))
GLOW_SQUID = (("glow_squid", 10, 4, 6),)
# Vanilla deserts got camels after 1.21.1. Older versions have no rule about where one may appear.
CAMELS = (("camel", 4, 1, 1),)


def colours(grass, foliage, water, water_fog, fog, sky):
    return {"grass": grass, "foliage": foliage, "water": water, "water_fog": water_fog, "fog": fog, "sky": sky}


# Patches in the grass: the Java class GielinorTints.
PAINTED = "wildycraft:painted"
# The same, with teal glades.
MYSTIC = "wildycraft:mystic"
SLATE = ("#5f80b8", "#16203a")
TREELESS = ("minecraft:brown_mushroom_normal", "minecraft:red_mushroom_normal")
# Jungle, islands and the sea have no footpaths. Rivers and beaches do, as they are part of the land around them.
PATHLESS = ("karamja_jungle", "karamja_volcano", "fossil_mushroom_forest", "fossil_tar_swamp", "fossil_valley", "gielinor_ocean")
# A quarter of the land there is higher than Y 105, and all of the highest peaks are. The Fremennik's lower fells have no emeralds.
MOUNTAINS = ("troll_country", "fremennik_peaks", "karamja_volcano", "wilderness_volcanic")
METALS = ("ore_mithril", "ore_adamantite", "ore_runite")
WILD_METALS = ("ore_mithril_rich", "ore_adamantite_rich", "ore_runite_rich")
SHORES = ("minecraft:disk_sand", "minecraft:disk_clay", "minecraft:disk_gravel")


def land(climate, look, plants, creatures=FARM, monsters=NIGHT, metals=METALS, **extra):
    temperature, downfall, rain = climate
    return {"temperature": temperature, "downfall": downfall, "rain": rain, "colours": colours(*look),
            "plants": plants, "creatures": creatures, "monsters": monsters, "metals": metals, **extra}


# Only for the Fremennik: tools/sounds/arctic.py makes these sounds. The ice groans about once a minute.
ARCTIC = {"loop": "wildycraft:ambient.arctic.loop", "additions": ("wildycraft:ambient.arctic.additions", 0.0008)}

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
        (0.65, 0.75, True), ("#8eb844", "#619933", "#4d82b8", "#13233b", "#d6e0ce", "#88b4de"),
        ("grove_kandarin", "flax_kandarin", "flowers_kandarin", "minecraft:patch_tall_grass_2",
         "minecraft:patch_grass_forest", "minecraft:patch_berry_rare", "minecraft:patch_sugar_cane",
         "ore_coal_rich") + TREELESS + SHORES,
        (("sheep", 8, 4, 4), ("cow", 8, 4, 4), ("horse", 4, 2, 6), ("fox", 6, 2, 4), ("wolf", 5, 4, 4),
         ("rabbit", 6, 2, 3))),
    "wilderness": land(
        (0.5, 0.1, True), ("#5c5238", "#4a412c", "#571f1f", "#1c0808", "#3d2e29", "#1e1819"),
        ("trees_wilderness", "minecraft:patch_dead_bush", "lake_lava_wilderness", "lava_river", "lava_crack", "war_craters", "warzone"),
        (), (("skeleton", 110, 4, 4), ("zombie", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4),
             ("enderman", 25, 1, 4), ("wither_skeleton", 15, 1, 3)),
        WILD_METALS, particle=("ash", 0.025), second=("smoke", 0.006), mood="ambient.nether_wastes.mood",
        loop="ambient.nether_wastes.loop", additions=("ambient.nether_wastes.additions", 0.008),
        clouds="#aa2b2321", daylight=("#ead6c9", 0.85), mist=(24, 110, 110), cloud_end=140, lakes=("lake_lava", "lake_lava_high")),
    "wilderness_volcanic": land(
        (2.0, 0.0, False), ("#362924", "#2b201c", "#7a1d14", "#260705", "#472219", "#160c0b"),
        ("crater_lava", "lake_lava_volcanic", "basalt_columns", "lava_river", "lava_crack", "war_craters", "warzone",
         "trees_wilderness_volcanic"),
        (), (("skeleton", 80, 4, 4), ("wither_skeleton", 35, 1, 4), ("enderman", 20, 1, 4), ("magma_cube", 10, 1, 3)),
        WILD_METALS, particle=("white_ash", 0.055), second=("small_flame", 0.003), mood="ambient.basalt_deltas.mood",
        loop="ambient.basalt_deltas.loop", additions=("ambient.basalt_deltas.additions", 0.011),
        clouds="#cc2a1410", daylight=("#ecc3b0", 0.78), mist=(17, 87, 87), cloud_end=112,
        lakes=("lake_lava", "lake_lava_high")),
    "morytania_swamp": land(
        (0.7, 0.9, True), ("#385343", "#334530", "#2b453e", "#091411", "#24312b", "#161e1b"),
        ("grove_morytania_swamp", "minecraft:patch_grass_normal", "minecraft:patch_dead_bush",
         "minecraft:patch_waterlily", "minecraft:brown_mushroom_swamp", "minecraft:patch_sugar_cane_swamp",
         "minecraft:seagrass_swamp"),
        (("frog", 10, 2, 5),),
        (("zombie", 120, 4, 4), ("skeleton", 100, 4, 4), ("spider", 90, 4, 4), ("slime", 80, 4, 4),
         ("witch", 25, 1, 1), ("cave_spider", 20, 1, 3)),
        particle=("ash", 0.035), mood="ambient.crimson_forest.mood", mood_delay=3600,
        loop="ambient.crimson_forest.loop", additions=("ambient.crimson_forest.additions", 0.008), clouds="#771c2622",
        mist=(8, 64, 64), murk=10, daylight=("#8ea89c", 0.62)),
    "morytania_forest": land(
        (0.5, 0.85, True), ("#566142", "#3d4a31", "#31473d", "#0d1712", "#2b342d", "#1b221e"),
        ("grove_morytania_forest", "minecraft:patch_grass_normal", "minecraft:patch_dead_bush",
         "minecraft:brown_mushroom_taiga", "minecraft:patch_pumpkin"),
        (("wolf", 10, 4, 4),),
        (("zombie", 120, 4, 4), ("skeleton", 100, 4, 4), ("spider", 100, 4, 4), ("witch", 20, 1, 1),
         ("enderman", 15, 1, 4)),
        particle=("ash", 0.032), mood="ambient.soul_sand_valley.mood", mood_delay=3600,
        loop="ambient.soul_sand_valley.loop", additions=("ambient.soul_sand_valley.additions", 0.011), clouds="#66222924",
        mist=(12, 82, 82), murk=14, daylight=("#9aa38e", 0.68)),
    "kharidian_desert": land(
        (2.0, 0.0, False), ("#c4b452", "#8f9c3a", "#4a9bb8", "#123947", "#eddab2", "#94c4f0"),
        ("grove_kharidian_desert", "minecraft:patch_dead_bush_2", "minecraft:patch_sugar_cane_desert",
         "minecraft:fossil_upper", "ore_gold_rich"),
        (("rabbit", 6, 2, 3),),
        (("husk", 100, 4, 4), ("skeleton", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4),
         ("enderman", 10, 1, 4)),
        modern_creatures=CAMELS, lakes=("lake_lava", "lake_lava_high")),
    "kharidian_oasis": land(
        (1.5, 0.5, False), ("#86b846", "#64a035", "#469ec2", "#0e4350", "#e6dfc2", "#8cc2f0"),
        ("grove_kharidian_oasis", "flowers_oasis", "minecraft:patch_grass_plain", "minecraft:patch_sugar_cane",
         "minecraft:patch_melon", "lilies_oasis", "minecraft:seagrass_river", "minecraft:disk_sand", "minecraft:disk_clay"),
        (("rabbit", 6, 2, 3), ("frog", 8, 2, 5), ("parrot", 4, 1, 2)),
        modern_creatures=CAMELS, lakes=()),
    "karamja_jungle": land(
        (0.95, 0.9, True), ("#7cb535", "#58a02a", "#3fa6ab", "#0b3d40", "#c4dfc8", "#7cbdea"),
        ("grove_karamja_jungle", "grove_karamja_undergrowth", "flowers_karamja", "minecraft:patch_large_fern", "minecraft:patch_grass_jungle",
         "minecraft:patch_sugar_cane", "minecraft:patch_melon", "ore_gold_rich") + SHORES,
        (("parrot", 30, 1, 2), ("chicken", 10, 4, 4), ("pig", 10, 4, 4), ("ocelot", 4, 1, 3), ("panda", 2, 1, 2))),
    "karamja_volcano": land(
        (1.8, 0.1, False), ("#5c7a3b", "#49692d", "#4a6b6e", "#172629", "#6e5c55", "#5e6b78"),
        ("crater_lava", "lake_lava_volcanic", "grove_karamja_volcano", "minecraft:patch_grass_jungle", "ore_gold_rich"),
        (), (("skeleton", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4), ("enderman", 15, 1, 4),
             ("magma_cube", 10, 1, 3)),
        ("ore_mithril", "ore_adamantite_rich", "ore_runite"),
        particle=("ash", 0.025), mood="ambient.basalt_deltas.mood", clouds="#664f4542", lakes=("lake_lava", "lake_lava_high")),
    "fremennik_icelands": land(
        (-0.5, 0.8, True), ("#53695b", "#3f574b", "#2c4961", "#081320", "#8799ab", "#536270"),
        ("grove_fremennik", "snow_drift", "flowers_fremennik", "minecraft:patch_grass_taiga_2", "minecraft:patch_berry_common"),
        (("wolf", 8, 4, 4), ("fox", 6, 2, 4), ("rabbit", 6, 2, 3), ("goat", 5, 1, 3), ("polar_bear", 4, 1, 2)),
        (("stray", 80, 4, 4), ("zombie", 80, 4, 4), ("spider", 80, 4, 4), ("creeper", 60, 4, 4),
         ("skeleton", 40, 4, 4), ("enderman", 10, 1, 4)), particle=("wildycraft:arctic_wind", 0.012), clouds="#b05e6c78",
        daylight=("#c8d6e4", 0.92), mist=(10, 120, 104), **ARCTIC),
    # Their mountains.
    "fremennik_peaks": land(
        (-0.7, 0.9, True), ("#475952", "#374c45", "#233c52", "#060e18", "#788c9e", "#43515e"),
        ("troll_rock", "grove_fremennik_peaks", "snow_drift", "ore_coal_rich", "ore_iron_rich"),
        (("goat", 10, 1, 3), ("wolf", 4, 2, 4)),
        (("stray", 110, 4, 4), ("zombie", 60, 4, 4), ("spider", 60, 4, 4), ("creeper", 60, 4, 4),
         ("skeleton", 40, 4, 4), ("enderman", 10, 1, 4)),
        ("ore_mithril_rich", "ore_adamantite", "ore_runite"), particle=("wildycraft:arctic_wind", 0.028), clouds="#c44f5c69",
        daylight=("#bccbdb", 0.86), mist=(0, 92, 80), **ARCTIC),
    "troll_country": land(
        (0.18, 0.9, True), ("#7a7f5c", "#66704e", "#466c9e", "#0e1e38", "#c9d3de", "#8aa8cc"),
        ("troll_rock", "grove_troll_country", "snow_drift", "ore_coal_rich", "ore_iron_rich"),
        (("goat", 10, 1, 3), ("polar_bear", 3, 1, 2)),
        (("stray", 90, 4, 4), ("zombie", 80, 4, 4), ("spider", 70, 4, 4), ("skeleton", 60, 4, 4),
         ("creeper", 60, 4, 4), ("enderman", 10, 1, 4)),
        ("ore_mithril_rich", "ore_adamantite", "ore_runite"), particle=("snowflake", 0.01)),
    "tirannwn_forest": land(
        (0.6, 0.95, True), ("#5c874a", "#3b7658", "#3a8e94", "#0b2830", "#86aba4", "#58858e"),
        ("minecraft:glow_lichen", "grove_tirannwn", "flowers_tirannwn", "minecraft:patch_large_fern",
         "minecraft:patch_grass_normal", "minecraft:brown_mushroom_taiga", "minecraft:amethyst_geode",
         "minecraft:patch_sugar_cane") + SHORES,
        (("fox", 6, 2, 4), ("rabbit", 6, 2, 3), ("parrot", 6, 1, 2), ("wolf", 4, 4, 4)),
        (("skeleton", 90, 4, 4), ("spider", 90, 4, 4), ("creeper", 70, 4, 4), ("enderman", 20, 1, 4),
         ("witch", 15, 1, 1)),
        particle=("spore_blossom_air", 0.008), mood="ambient.warped_forest.mood", grass=MYSTIC, clouds="#669ab5ae",
        # Before 26.1 no biome has these: see the Java class GielinorFog, which has the same numbers for all lands.
        mist=(20, 96, 136)),
    "varlamore_savannah": land(
        (1.2, 0.15, False), ("#c9ae45", "#7f9031", "#4c94b8", "#10394d", "#efd9aa", "#8bb7e4"),
        ("grove_varlamore", "flowers_varlamore", "sunflowers", "minecraft:patch_tall_grass",
         "minecraft:patch_grass_savanna", "minecraft:patch_sugar_cane", "minecraft:patch_melon") + SHORES,
        (("horse", 8, 2, 6), ("llama", 8, 4, 4), ("sheep", 8, 4, 4), ("cow", 8, 4, 4), ("goat", 4, 1, 3),
         ("rabbit", 4, 2, 3))),
    "fossil_mushroom_forest": land(
        (0.85, 0.9, True), ("#97b544", "#74a337", "#3f9ba3", "#0c363b", "#b9d0c0", "#86b9d2"),
        ("fossil_island", "fossil_toadstools", "minecraft:patch_grass_jungle", "minecraft:fossil_upper"),
        (("parrot", 8, 1, 2), ("rabbit", 6, 2, 3)), FOSSIL_NIGHT, particle=("spore_blossom_air", 0.008), lakes=()),
    "fossil_tar_swamp": land(
        (0.85, 0.9, True), ("#7d8440", "#6b7434", "#5d6347", "#23251a", "#9fa88f", "#8aa7ab"),
        ("fossil_island", "minecraft:patch_dead_bush", "minecraft:patch_waterlily", "minecraft:patch_sugar_cane_swamp",
         "minecraft:seagrass_swamp", "minecraft:fossil_upper"),
        (("frog", 8, 2, 5),), FOSSIL_NIGHT, lakes=()),
    "fossil_valley": land(
        (0.85, 0.9, True), ("#8fc04a", "#66a838", "#3f9ba3", "#0c363b", "#bcd6c4", "#86b9d2"),
        ("fossil_island", "minecraft:patch_large_fern", "minecraft:patch_grass_jungle", "minecraft:fossil_upper"),
        (("parrot", 8, 1, 2), ("rabbit", 6, 2, 3)), FOSSIL_NIGHT, lakes=()),
    "gielinor_beach": land(
        (0.8, 0.4, True), ("#a2b84c", "#749c36", "#5288b0", "#132a3d", "#d6e0cf", "#86b4dc"),
        ("grove_beach", "minecraft:patch_sugar_cane", "minecraft:seagrass_normal") + SHORES, (("turtle", 5, 2, 5),)),
    "gielinor_river": land(
        (0.5, 0.5, True), ("#94b04c", "#6b9134") + SLATE + ("#d3ddd2", "#87b2da"),
        ("minecraft:patch_grass_normal", "minecraft:patch_sugar_cane", "minecraft:seagrass_river") + SHORES,
        (("frog", 4, 2, 5),), NIGHT + (("drowned", 100, 1, 1),),
        water=(("squid", 2, 1, 4),), fish=(("salmon", 5, 1, 5),)),
    "gielinor_ocean": land(
        (0.5, 0.5, True), ("#7fa84c", "#5e8f34", "#4372ad", "#0d1c36", "#c4d6e0", "#7eaad4"),
        ("minecraft:seagrass_normal", "minecraft:kelp_cold") + SHORES,
        (), NIGHT + (("drowned", 5, 1, 1),),
        water=(("squid", 4, 1, 4), ("dolphin", 2, 1, 2)), fish=(("cod", 10, 3, 6), ("salmon", 5, 1, 5))),
}

CARVERS = ["wildycraft:classic_cave", "wildycraft:classic_ravine"]


def number(colour):
    return int(colour[1:], 16)


def named(name):
    """An id, which is one of vanilla's without a namespace."""
    return name if ":" in name else "minecraft:" + name


def mood(data):
    return {"sound": named(data.get("mood", "ambient.cave")), "tick_delay": data.get("mood_delay", 6000), "block_search_extent": 8,
            "offset": 2.0}


def spawners(data, modern):
    def group(entries):
        return [{"type": "minecraft:" + kind, "weight": weight, "minCount": low, "maxCount": high}
                for kind, weight, low, high in entries]
    creatures = data["creatures"] + (data.get("modern_creatures", ()) if modern else ())
    return {"monster": group(data["monsters"]), "creature": group(creatures), "ambient": group(BATS), "axolotls": [],
            "underground_water_creature": group(GLOW_SQUID), "water_creature": group(data.get("water", ())),
            "water_ambient": group(data.get("fish", ())), "misc": []}


def placed_features(name, data, modern):
    names = set(features.UNDERGROUND) | {"spring_water", "spring_lava", "monster_room", "minecraft:freeze_top_layer"}
    names |= {"ore_emerald"} if name in MOUNTAINS else set()
    names |= {"footpath"} if name not in PATHLESS else set()
    if name in ("troll_country", "fremennik_peaks"):
        # They would leave holes in the bands of rock on its walls.
        names -= {"ore_dirt", "ore_gravel"}
    names |= set(data.get("lakes", ("lake_water", "lake_lava", "lake_lava_high")))
    return features.ordered(names | set(data["metals"]) | set(data["plants"]), modern)


def biome(name, modern):
    data = BIOMES[name]
    look = data["colours"]
    common = {"has_precipitation": data["rain"], "temperature": data["temperature"], "downfall": data["downfall"]}
    rest = {"features": placed_features(name, data, modern), "spawners": spawners(data, modern), "spawn_costs": {}}
    if modern:
        attributes = {"minecraft:visual/fog_color": look["fog"], "minecraft:visual/sky_color": look["sky"],
                      "minecraft:visual/water_fog_color": look["water_fog"]}
        if "clouds" in data:
            attributes["minecraft:visual/cloud_color"] = data["clouds"]
        if "mist" in data:
            start, end, sky = data["mist"]
            attributes.update({"minecraft:visual/fog_start_distance": start, "minecraft:visual/fog_end_distance": end,
                               "minecraft:visual/sky_fog_end_distance": sky})
        if "murk" in data:
            attributes["minecraft:visual/water_fog_end_distance"] = data["murk"]
        if "cloud_end" in data:
            attributes["minecraft:visual/cloud_fog_end_distance"] = data["cloud_end"]
        if "daylight" in data:
            attributes.update({"minecraft:visual/sky_light_color": data["daylight"][0],
                               "minecraft:visual/sky_light_factor": data["daylight"][1]})
        if "particle" in data:
            # Older biomes have only one: the Java class GielinorAmbience adds the second there.
            attributes["minecraft:visual/ambient_particles"] = [
                {"particle": {"type": named(particle)}, "probability": probability}
                for particle, probability in (data[key] for key in ("particle", "second") if key in data)]
        sounds = {"mood": mood(data)}
        if "loop" in data:
            sounds["loop"] = named(data["loop"])
        if "additions" in data:
            sounds["additions"] = {"sound": named(data["additions"][0]), "tick_chance": data["additions"][1]}
        attributes["minecraft:audio/ambient_sounds"] = sounds
        effects = {"water_color": look["water"], "grass_color": look["grass"], "foliage_color": look["foliage"],
                   "grass_color_modifier": data.get("grass", PAINTED)}
        return {**common, "attributes": attributes, "effects": effects, "carvers": CARVERS, **rest}

    effects = {"fog_color": number(look["fog"]), "sky_color": number(look["sky"]),
               "water_color": number(look["water"]), "water_fog_color": number(look["water_fog"]),
               "grass_color": number(look["grass"]), "foliage_color": number(look["foliage"]),
               "grass_color_modifier": data.get("grass", PAINTED), "mood_sound": mood(data)}
    if "particle" in data:
        effects["particle"] = {"options": {"type": named(data["particle"][0])},
                               "probability": data["particle"][1]}
    if "loop" in data:
        effects["ambient_sound"] = named(data["loop"])
    if "additions" in data:
        effects["additions_sound"] = {"sound": named(data["additions"][0]), "tick_chance": data["additions"][1]}
    return {**common, "effects": effects, "carvers": {"air": CARVERS}, **rest}


# What villagers that are born and zombie villagers that appear in our lands wear, by the land. All others wear what those of the plains do.
VILLAGER_TYPES = {"values": {"#wildycraft:is_kharidian": {"villager_type": "minecraft:desert"}, "#wildycraft:is_fremennik": {"villager_type": "minecraft:snow"},
                             "#wildycraft:is_morytania": {"villager_type": "minecraft:swamp"}}}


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
        "wildycraft:is_fremennik": ids("fremennik_icelands", "fremennik_peaks"),
        "wildycraft:is_fossil_island": ids("fossil_mushroom_forest", "fossil_tar_swamp", "fossil_valley"),
        "minecraft:allows_surface_slime_spawns": ids("morytania_swamp"),
        "minecraft:more_frequent_drowned_spawns": ids("gielinor_river"),
        "minecraft:spawns_cold_variant_frogs": ids("fremennik_icelands", "fremennik_peaks", "troll_country"),
        "minecraft:spawns_warm_variant_frogs": ids("karamja_jungle", "kharidian_oasis"),
        "minecraft:spawns_snow_foxes": ids("fremennik_icelands", "fremennik_peaks", "troll_country"),
        "minecraft:spawns_white_rabbits": ids("fremennik_icelands", "fremennik_peaks", "troll_country"),
        "minecraft:spawns_gold_rabbits": ids("kharidian_desert", "kharidian_oasis"),
        "minecraft:spawns_cold_variant_farm_animals": ids("fremennik_icelands", "fremennik_peaks", "troll_country"),
        "minecraft:spawns_warm_variant_farm_animals": ids("varlamore_savannah", "karamja_jungle", "kharidian_oasis"),
        "minecraft:water_on_map_outlines": ids("gielinor_ocean", "gielinor_river", "morytania_swamp", "fossil_tar_swamp"),
    }
