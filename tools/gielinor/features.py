"""Gielinor's own ores, lakes, springs, trees and flowers, and the one order in which every biome places its features."""

HILLTOP = 127

# ---- Placement ----


def modifier(kind, **values):
    return {"type": "minecraft:" + kind, **values}


SQUARE = modifier("in_square")
BIOME = modifier("biome")
OFF_RIVERS = {"type": "wildycraft:away_from_lava_rivers"}
# Draws no random number, so it moves nothing.
OFF_STRUCTURES = {"type": "wildycraft:away_from_structures"}
# Only from 16 blocks below the structure to 16 above it.
BESIDE_STRUCTURES = {**OFF_STRUCTURES, "any_height": False}


def count(number):
    return modifier("count", count=number)


def varying(*pairs):
    """One of several numbers: (number, weight) pairs. Unlike a uniform one, its format is the same on every version."""
    return {"type": "minecraft:weighted_list",
            "distribution": [{"data": number, "weight": weight} for number, weight in pairs]}


def weighted(*pairs):
    return count(varying(*pairs))


def rarity(chance):
    return modifier("rarity_filter", chance=chance)


def heights(kind, low, high, **values):
    return modifier("height_range", height={"type": "minecraft:" + kind, "min_inclusive": {"absolute": low},
                                            "max_inclusive": {"absolute": high}, **values})


def on(heightmap):
    return modifier("heightmap", heightmap=heightmap)


# Every kind by name: the tag #minecraft:air is not in 1.20.1, where a predicate that names it matches nothing.
AIR = {"type": "minecraft:matching_blocks", "blocks": ["minecraft:air", "minecraft:cave_air", "minecraft:void_air"]}


def feature(name, *placement):
    return {"feature": name if ":" in name else "wildycraft:" + name, "placement": list(placement)}


# ---- Configured features ----


def ore(block, size, discard=0.0):
    return {"type": "minecraft:ore", "config": {
        "size": size, "discard_chance_on_air_exposure": discard,
        "targets": [{"target": {"predicate_type": "minecraft:block_match", "block": "minecraft:stone"},
                     "state": {"Name": block if ":" in block else "minecraft:" + block}}]}}


def spring(fluid):
    return {"type": "minecraft:spring_feature", "config": {
        "state": {"Name": "minecraft:" + fluid, "Properties": {"falling": "true"}},
        "valid_blocks": ["minecraft:stone"], "requires_block_below": True, "rock_count": 4, "hole_count": 1}}


def lake(fluid, barrier):
    def simple(name, **properties):
        state = {"Name": "minecraft:" + name}
        if properties:
            state["Properties"] = properties
        return {"type": "minecraft:simple_state_provider", "state": state}
    # The Java class FirmLakeFeature lets the game make the lake, and then holds up the sand over it.
    return {"type": "wildycraft:firm_lake", "config": {"lake": {"type": "minecraft:lake", "config": {"fluid": simple(fluid, level="0"), "barrier": simple(barrier)}}}}


def mixed(default, *others):
    """One of several trees: (chance, placed feature) pairs, tried in order, or the default."""
    return {"type": "minecraft:random_selector", "config": {
        "features": [{"chance": chance, "feature": name} for chance, name in others], "default": default}}


def tree(kind):
    return {"type": "wildycraft:gielinor_tree", "config": {"kind": kind}}


def kinds(default, *others):
    """Gielinor's own trees: (chance, kind) pairs, tried in order, or the default."""
    def inline(kind):
        return {"feature": tree(kind), "placement": []}
    return mixed(inline(default), *((chance, inline(kind)) for chance, kind in others))


def planted(*kinds):
    """What a sapling becomes: one of (kind, weight) pairs, or (kind, weight, whether it needs sand or anything but sand)."""
    return {"type": "wildycraft:planted_tree", "config": {"trees": [
        {"tree": entry[0], "weight": entry[1], **({"sand": entry[2]} if len(entry) > 2 else {})}
        for entry in kinds]}}


def scatter(tries, spread, *plants):
    return {"type": "wildycraft:scatter", "config": {
        "plants": [{"Name": plant if ":" in plant else "minecraft:" + plant} for plant in plants],
        "tries": tries, "spread": spread}}


def monster_room(*regions):
    """Vanilla's monster room with a spawner of the region's: (biomes, (mob, weight), ...). Any other land keeps the mob that vanilla picks."""
    return {"type": "wildycraft:monster_room", "config": {"regions": [
        {"biomes": biomes, "mobs": [{"entity": mob if ":" in mob else "minecraft:" + mob, "weight": weight} for mob, weight in mobs]}
        for biomes, *mobs in regions]}}


def grove(biome, cell, chance, trees, rocks=(), **more):
    """All trees of a biome, and the rocks between them: see the Java class GroveFeature.

    ``cell`` is the width of the square that has at most one tree, and ``chance`` how many of 100 have one. Trees are
    (kind, weight) pairs, or (kind, weight, {where it grows}). Rocks are (kind, width of a square, chance), and may have
    the lowest ground they stand on in the same way."""
    return {"type": "wildycraft:grove", "config": {
        "biome": "wildycraft:" + biome, "cell": cell, "chance": chance, **more,
        "trees": [{"tree": entry[0], "weight": entry[1], **(entry[2] if len(entry) > 2 else {})} for entry in trees],
        "rocks": [{"kind": entry[0], "cell": entry[1], "chance": entry[2], **(entry[3] if len(entry) > 3 else {})} for entry in rocks]}}


# "clearings" is the value of the noise gielinor_groves above which there are no trees. "screen" is what
# grows close to another land, whatever that noise is. "bare" is the weight of nothing.
GROVES = {
    "grove_kandarin": grove("kandarin_woodlands", 7, 74, (
        ("maple", 22), ("oak", 26), ("common", 24), ("great_oak", 8), ("yew", 4), ("shrub", 16), ("willow", 70)),
        (("mossy", 28, 45),), clearings=0.3),
    "grove_tirannwn": grove("tirannwn_forest", 6, 96, (
        ("elven_elder", 34, {"teal": False}), ("elven_pine", 52, {"teal": False}), ("elven_elder", 24, {"teal": True}),
        ("elven_pine", 26, {"teal": True}), ("elven_snag", 2), ("shrub", 3), ("isafdar_mushrooms", 26, {"teal": True})),
        # Rare: about one for each 150 by 150 blocks, and it has a glade to itself.
        (("pale", 24, 60),), clearings=0.54, solitary={"tree": "magic_tree", "cell": 112, "chance": 55},
        screen="elven_wall"),
    "grove_morytania_swamp": grove("morytania_swamp", 9, 78, (
        ("mire_log", 42), ("mire_root", 14), ("bog_snag", 24), ("mire_willow", 14), ("haunted_tree", 4), ("mire_mushroom", 2)),
        (("mire_stone", 20, 55), ("mire_roots", 9, 82), ("reeds", 24, 35)),
        solitary={"tree": "mire_patriarch", "cell": 96, "chance": 60}),
    # Between the trees that shut out the light, the dead ones still stand out against the sky.
    "grove_morytania_forest": grove("morytania_forest", 11, 92, (
        ("haunted_tree", 44), ("gloom_tree", 26), ("deadfall", 14), ("bottle_tree", 6), ("shrub", 4), ("mire_mushroom", 4),
        ("mire_log", 4)), (("haunted_stone", 18, 58), ("bramble", 9, 80)), clearings=0.34, apart=8,
        solitary={"tree": "haunted_patriarch", "cell": 96, "chance": 65}),
    "grove_kharidian_desert": grove("kharidian_desert", 13, 17, (
        ("date_palm", 22), ("palm_shrub", 78)), (
        ("cacti", 18, 75),)),
    "grove_kharidian_oasis": grove("kharidian_oasis", 7, 56, (
        ("date_palm", 68, {"below": 66}), ("date_palm", 12, {"from": 66}), ("palm_shrub", 32)), bare=14),
    "grove_karamja_jungle": grove("karamja_jungle", 7, 90, (
        ("jungle_palm", 66), ("palm_shrub", 14), ("mahogany", 8), ("teak", 8), ("coast_palm", 60, {"below": 66})),
        clearings=0.45),
    # What grows between and below them, with room to walk.
    "grove_karamja_undergrowth": grove("karamja_jungle", 8, 78, (
        ("jungle_sapling", 40), ("jungle_bush", 34, {"from": 66})),
        (("bamboo", 21, 70), ("undergrowth", 9, 88)), clearings=0.5, bare=14),
    # Its upper slopes are bare but for a dead tree here and there.
    "grove_karamja_volcano": grove("karamja_volcano", 13, 70, (
        ("jungle_palm", 240, {"below": 84}), ("palm_shrub", 160, {"below": 84}), ("mire_snag", 6, {"from": 84})), bare=30),
    "grove_fremennik": grove("fremennik_icelands", 9, 64, (
        ("arctic_pine", 48), ("wind_pine", 30), ("wind_pine", 30, {"below": 68}), ("frost_snag", 10), ("driftwood", 50, {"below": 65})),
        (("dark", 22, 55), ("ice", 26, 45)), clearings=0.05),
    # In the passes between the mountains, and hardly any higher.
    "grove_fremennik_peaks": grove("fremennik_peaks", 13, 52, (
        ("wind_pine", 40, {"below": 102}), ("frost_snag", 34, {"below": 112})),
        (("ice_crag", 27, 60, {"from": 86}), ("ice", 21, 50)), bare=30),
    "grove_troll_country": grove("troll_country", 11, 60, (
        ("arctic_pine", 45, {"below": 110}), ("wind_pine", 14, {"below": 124})), 
        # The crags stand on the ledges, and not in the valleys below them.
        (("crag", 25, 62, {"from": 74}), ("trollish", 18, 75)), bare=60),
    "grove_varlamore": grove("varlamore_savannah", 13, 70, (
        ("umbrella", 66), ("cypress", 10), ("shrub", 24)), (("weathered", 32, 40),), clearings=0.35),
    "grove_beach": grove("gielinor_beach", 9, 80, (
        ("driftwood", 5), ("coast_palm", 90, {"beside": "wildycraft:karamja_jungle"})), (("shore", 28, 35),), bare=95),
}


def configured():
    features = {
        "ore_dirt": ore("dirt", 32),
        "ore_gravel": ore("gravel", 32),
        "ore_coal": ore("coal_ore", 16),
        "ore_iron": ore("iron_ore", 8),
        "ore_gold": ore("gold_ore", 8),
        "ore_redstone": ore("redstone_ore", 7),
        "ore_diamond": ore("diamond_ore", 7),
        "ore_lapis": ore("lapis_ore", 6),
        "ore_copper": ore("copper_ore", 10),
        # Vanilla's size.
        "ore_emerald": ore("emerald_ore", 3),
        "ore_mithril": ore("wildycraft:mithril_ore", 6),
        "ore_adamantite": ore("wildycraft:adamantite_ore", 5),
        "ore_runite": ore("wildycraft:runite_ore", 4, 0.25),
        "spring_water": spring("water"),
        "spring_lava": spring("lava"),
        # 1.6.4 lined lava lakes with stone and left water lakes as they were.
        "lake_water": lake("water", "air"),
        "lake_lava": lake("lava", "stone"),
        "lake_lava_basalt": lake("lava", "basalt"),
        "crater_lava": {"type": "wildycraft:crater_lava", "config": {}},
        "lava_river": {"type": "wildycraft:lava_river", "config": {}},
        "lava_crack": {"type": "wildycraft:lava_crack", "config": {}},
        "war_craters": {"type": "wildycraft:war_craters", "config": {}},
        "warzone": {"type": "wildycraft:warzone", "config": {}},
        "volcanic_spires": {"type": "wildycraft:volcanic_spires", "config": {}},
        "fossil_island": {"type": "wildycraft:fossil_island", "config": {}},
        "trees_misthalin_plains": kinds("common", (0.34, "oak"), (0.3, "great_oak"), (0.05, "yew")),
        "trees_misthalin_woods": kinds("oak", (0.3, "great_oak"), (0.09, "yew"), (0.5, "common")),
        "shrub": tree("shrub"),
        "willow": tree("willow"),
        # Tried in this order, so that 55 of 100 are charred snags, 15 charred stumps, 22 bleached snags and 8 bleached stumps.
        "trees_wilderness": kinds("charred_snag", (0.15, "charred_stump"), (0.26, "bleached_snag"), (0.13, "bleached_stump")),
        "trees_wilderness_volcanic": kinds("charred_snag", (0.25, "charred_stump")),
        "flowers_misthalin": scatter(40, 6, "cornflower", "azure_bluet", "oxeye_daisy", "dandelion"),
        "fossil_toadstools": scatter(36, 5, "wildycraft:fossil_toadstools"),
        # Where the flax fields of Seers' Village would be.
        "flax_kandarin": scatter(70, 7, "cornflower"),
        "flowers_kandarin": scatter(26, 6, "oxeye_daisy", "dandelion", "lily_of_the_valley"),
        "flowers_tirannwn": scatter(22, 5, "blue_orchid", "oxeye_daisy", "cornflower"),
        "flowers_karamja": scatter(10, 5, "orange_tulip", "red_tulip", "allium"),
        "flowers_oasis": scatter(16, 5, "dandelion", "oxeye_daisy"),
        "lilies_oasis": scatter(10, 6, "lily_pad"),
        "flowers_fremennik": scatter(12, 5, "allium"),
        "flowers_varlamore": scatter(18, 5, "orange_tulip", "red_tulip", "poppy", "orange_tulip", "dandelion"),
        "sunflowers": scatter(6, 3, "sunflower"),
        # No biome has these. Saplings grow into them: see the Java class GielinorSaplingBlock.
        "planted_willow": planted(("willow", 1)),
        "planted_yew": planted(("yew", 1)),
        "planted_maple": planted(("maple", 1)),
        # The palms of the jungle on soil, and those of oases and beaches on sand.
        "planted_palm": planted(("jungle_palm", 3, False), ("date_palm", 1, False), ("date_palm", 1, True), ("coast_palm", 1, True)),
        "planted_magic": planted(("magic_tree", 1)),
        "snow_drift": {"type": "wildycraft:snow_drift", "config": {}},
        "footpath": {"type": "wildycraft:footpath", "config": {}},
        "troll_rock": {"type": "wildycraft:troll_rock", "config": {}},
        "monster_room": monster_room(
            ("#wildycraft:is_morytania", ("zombie", 75), ("skeleton", 15), ("spider", 10)),
            ("#wildycraft:is_kharidian", ("husk", 75), ("skeleton", 15), ("spider", 10)),
            (["wildycraft:troll_country", "wildycraft:fremennik_icelands", "wildycraft:fremennik_peaks"],
             ("stray", 75), ("zombie", 15), ("spider", 10)),
            ("#wildycraft:is_karamja", ("cave_spider", 75), ("spider", 15), ("skeleton", 10)),
            ("#wildycraft:is_wilderness", ("skeleton", 75), ("zombie", 15), ("spider", 10))),
        **GROVES,
    }
    return features


# ---- Placed features ----


def wood(name, *counts, more=()):
    return feature(name, weighted(*counts), SQUARE, modifier("surface_water_depth_filter", max_water_depth=0),
                   on("OCEAN_FLOOR"), *more, BIOME)


def classic_lake(name, chance, height, *more):
    """1.6.4 let a lake sink through the air to the ground.

    A lake of water also looks at the biomes 2 blocks past its edge, and a chunk that reads more than 16 blocks beyond
    its own border while it generates stops the game. From its position, a lake takes up 0 to 15 before 26.1 and -8 to 7
    since. A step back of 4 keeps both within reach."""
    ground = {"type": "minecraft:all_of", "predicates": [
        {"type": "minecraft:not", "predicate": AIR},
        {"type": "minecraft:inside_world_bounds", "offset": [0, -5, 0]}]}
    return feature(name, rarity(chance), SQUARE, modifier("random_offset", xz_spread=-4, y_spread=0), height,
                   modifier("environment_scan", direction_of_search="down", max_steps=32, target_condition=ground),
                   {"type": "wildycraft:away_from_arrival"}, *more, OFF_STRUCTURES, BIOME)


def lava_lake_heights(low, high):
    """The part between two heights of nextInt(nextInt(120) + 8), which is how 1.6.4 chose a lava lake's height."""
    def uniform(top):
        return {"type": "minecraft:uniform", "min_inclusive": {"absolute": low}, "max_inclusive": {"absolute": top}}
    # For each result of the inner draw, how likely it is to lead to a height in the range, in thousandths.
    weights = {}
    for bound in range(8, 128):
        top = min(bound - 1, high)
        if top >= low:
            weights[top] = weights.get(top, 0) + round(1000 * (top - low + 1) / bound)
    chance = sum(weights.values()) / 120_000
    return chance, modifier("height_range", height={
        "type": "minecraft:weighted_list",
        "distribution": [{"data": uniform(top), "weight": weight} for top, weight in weights.items()]})


def placed():
    low_chance, low_lava = lava_lake_heights(0, 62)
    high_chance, high_lava = lava_lake_heights(63, HILLTOP)

    def vein(name, number, height, *more):
        return feature(name, count(number), SQUARE, height, *more, BIOME)

    def pool(chance):
        return feature("lake_lava_basalt", rarity(chance), SQUARE, on("WORLD_SURFACE_WG"), OFF_RIVERS, OFF_STRUCTURES, BIOME)

    def flowers(name, chance):
        return feature(name, rarity(chance), SQUARE, on("MOTION_BLOCKING"), BIOME)

    return {
        # Once for each chunk.
        **{name: feature(name) for name in GROVES},
        "flax_kandarin": flowers("flax_kandarin", 11),
        **{"flowers_" + land: flowers("flowers_" + land, chance) for land, chance in (
            ("kandarin", 4), ("tirannwn", 3), ("karamja", 7), ("oasis", 3), ("fremennik", 14), ("varlamore", 5))},
        "sunflowers": flowers("sunflowers", 3),
        "lilies_oasis": flowers("lilies_oasis", 1),
        "snow_drift": feature("snow_drift"),
        "footpath": feature("footpath"),
        "troll_rock": feature("troll_rock"),
        # 1.6.4's tries per chunk and heights. Most find no cave to open into.
        "monster_room": vein("monster_room", 8, heights("uniform", 0, HILLTOP), {"type": "wildycraft:away_from_arrival"}, BESIDE_STRUCTURES),
        # 1.6.4: a water lake in one chunk of four, and lava in one of eight at a height drawn at random,
        # where nine of ten above the sea were dropped.
        "lake_water": classic_lake("lake_water", 4, heights("uniform", 0, HILLTOP)),
        "lake_lava": classic_lake("lake_lava", round(8 / low_chance), low_lava, OFF_RIVERS),
        "lake_lava_high": classic_lake("lake_lava", round(80 / high_chance), high_lava, OFF_RIVERS),
        "lake_lava_wilderness": pool(14),
        "lake_lava_volcanic": pool(4),
        # Once for each chunk, and looks at all of it.
        "crater_lava": feature("crater_lava"),
        # 1.6.4's veins: tries per chunk and heights. Gold, diamonds and lapis lazuli have a fifth more tries than there.
        # The veins that reach up to the surface keep off structures, as they would be in the stone and andesite of walls: those of the
        # chunks beside a structure's come after it, whatever its step is.
        # Deeper down there are as many as anywhere.
        "ore_dirt": vein("ore_dirt", 20, heights("uniform", 0, HILLTOP), BESIDE_STRUCTURES),
        "ore_gravel": vein("ore_gravel", 10, heights("uniform", 0, HILLTOP), BESIDE_STRUCTURES),
        "ore_coal": vein("ore_coal", 20, heights("uniform", 0, HILLTOP), BESIDE_STRUCTURES),
        "ore_iron": vein("ore_iron", 20, heights("uniform", 0, 63), BESIDE_STRUCTURES),
        "ore_gold": vein("ore_gold", varying((2, 3), (3, 2)), heights("uniform", 0, 31)),
        "ore_redstone": vein("ore_redstone", 8, heights("uniform", 0, 15)),
        "ore_diamond": vein("ore_diamond", varying((1, 4), (2, 1)), heights("uniform", 0, 15)),
        "ore_lapis": vein("ore_lapis", varying((1, 4), (2, 1)), heights("trapezoid", 0, 30)),
        # Newer metals, and what each region is known for.
        "ore_copper": vein("ore_copper", 6, heights("uniform", 16, 96), BESIDE_STRUCTURES),
        # As in vanilla's mountains: more of it the higher the ground, up to a height that few mountains have. Vanilla tries
        # 100 times, from -16 to 480 with the most at 232, and some 14 of those are in the ground of its mountains. These heights
        # have the most at 200, and put about as many into Troll Country.
        "ore_emerald": vein("ore_emerald", 180, heights("trapezoid", 20, 380)),
        "ore_coal_rich": vein("ore_coal", 10, heights("uniform", 30, HILLTOP)),
        "ore_iron_rich": vein("ore_iron", 22, heights("uniform", 64, 290)),
        "ore_gold_rich": vein("ore_gold", 6, heights("uniform", 10, 64)),
        "ore_mithril": vein("ore_mithril", 6, heights("uniform", 10, 60)),
        "ore_mithril_rich": vein("ore_mithril", 10, heights("uniform", 10, 60)),
        "ore_adamantite": vein("ore_adamantite", 5, heights("uniform", 5, 36)),
        "ore_adamantite_rich": vein("ore_adamantite", varying((8, 1), (9, 1)), heights("uniform", 5, 36)),
        "ore_runite": vein("ore_runite", varying((2, 1), (3, 1)), heights("uniform", 2, 18)),
        "ore_runite_rich": vein("ore_runite", 5, heights("uniform", 2, 18)),
        # 1.6.4's springs, which trickle into caves. Water hardens the path of Morytania's villages, and comes down from any height to where a cave has opened a lane.
        "spring_water": vein("spring_water", 50, heights("biased_to_bottom", 0, HILLTOP, inner=8), OFF_STRUCTURES),
        "spring_lava": vein("spring_lava", 20, heights("very_biased_to_bottom", 0, 119, inner=8)),
        # Its name is older than what it places. Another would change its place in STEPS.
        "basalt_columns": feature("volcanic_spires", rarity(3), SQUARE, on("WORLD_SURFACE_WG"), BIOME),
        "lava_river": feature("lava_river"),
        "lava_crack": feature("lava_crack"),
        # Like rivers and cracks, once for each chunk.
        "war_craters": feature("war_craters"),
        "warzone": feature("warzone"),
        "trees_misthalin_plains": wood("trees_misthalin_plains", (0, 14), (1, 5), (3, 2), more=(OFF_STRUCTURES,)),
        "trees_misthalin_woods": wood("trees_misthalin_woods", (3, 4), (5, 5), (6, 3), more=(OFF_STRUCTURES,)),
        # They look for water themselves, and most find none.
        "willows": wood("willow", (4, 1), (6, 1), more=(OFF_STRUCTURES,)),
        "shrubs": wood("shrub", (0, 4), (1, 3), (4, 2), more=(OFF_STRUCTURES,)),
        "flowers_misthalin": feature("flowers_misthalin", rarity(3), SQUARE, on("MOTION_BLOCKING"), BIOME),
        "fossil_island": feature("fossil_island", weighted((5, 1), (7, 1)), SQUARE, on("OCEAN_FLOOR"), BIOME),
        "fossil_toadstools": feature("fossil_toadstools", SQUARE, on("MOTION_BLOCKING"), BIOME),
        "trees_wilderness": wood("trees_wilderness", (0, 9), (1, 2), more=(OFF_STRUCTURES,)),
        "trees_wilderness_volcanic": wood("trees_wilderness_volcanic", (0, 4), (1, 1), more=(OFF_STRUCTURES,)),
    }


# ---- Order ----

UNDERGROUND = ("ore_dirt", "ore_gravel", "ore_coal", "ore_iron", "ore_gold", "ore_redstone", "ore_diamond",
               "ore_lapis", "ore_copper")

UNDERGROWTH = "grove_karamja_undergrowth"
# In a step whose list is short, so that it is the last there and moves nothing.
PEAKS = "grove_fremennik_peaks"
SUGAR_CANE, PUMPKIN = "minecraft:patch_sugar_cane", "minecraft:patch_pumpkin"

# By decoration step. A biome picks from these lists and keeps their order: the game refuses to load biomes that
# disagree about which of two features comes first. Vanilla's own features are in an order that vanilla's biomes agree
# with, so that a data pack can put both in one dimension. The test gielinor.mixed_biomes checks it.
# A feature's place in its list is also part of the seed that it gets, in all biomes. One more in the middle of a list would
# change every land that uses a later one, also in worlds that exist. The test gielinor.steady_seeds checks it. So the
# newer ones have the steps that were empty.
STEPS = (
    # Before the ores, which would otherwise be cut off at the borders of chunks.
    ("troll_rock",),
    ("crater_lava", "lava_river", "lake_water", "lake_lava", "lake_lava_high", "lake_lava_wilderness", "lake_lava_volcanic",
     "lava_crack"),
    ("minecraft:amethyst_geode", "minecraft:forest_rock"),
    ("minecraft:fossil_upper", "monster_room"),
    ("war_craters", "basalt_columns", "warzone", "minecraft:ice_patch"),
    # Not with the other ores, where it would move those that come later in other lands.
    ("ore_emerald",),
    UNDERGROUND + ("ore_coal_rich", "ore_iron_rich", "ore_gold_rich", "ore_mithril", "ore_mithril_rich",
                   "ore_adamantite", "ore_adamantite_rich", "ore_runite", "ore_runite_rich",
                   "minecraft:disk_sand", "minecraft:disk_clay", "minecraft:disk_gravel"),
    # Groves come out the same in any order, so this one can come before the trees.
    (UNDERGROWTH,),
    ("spring_water", "spring_lava", PEAKS),
    ("minecraft:glow_lichen",
     "trees_misthalin_plains", "trees_misthalin_woods", "trees_wilderness", *(name for name in GROVES if name not in (UNDERGROWTH, PEAKS)), "willows", "shrubs",
     "trees_wilderness_volcanic", "fossil_island",
     "flowers_misthalin", "fossil_toadstools", "flax_kandarin", "flowers_kandarin", "flowers_tirannwn", "flowers_karamja",
     "flowers_oasis", "flowers_fremennik", "flowers_varlamore", "sunflowers",
     "minecraft:patch_tall_grass_2", "minecraft:flower_plains", "minecraft:patch_tall_grass",
     "minecraft:patch_large_fern", "minecraft:flower_default",
     "minecraft:patch_grass_plain", "minecraft:flower_meadow",
     "minecraft:patch_grass_forest", "minecraft:patch_grass_normal",
     "minecraft:patch_grass_taiga", "minecraft:patch_grass_taiga_2", "minecraft:patch_grass_savanna",
     "minecraft:patch_grass_jungle",
     "minecraft:patch_dead_bush", "minecraft:patch_dead_bush_2", "minecraft:patch_waterlily",
     "minecraft:brown_mushroom_swamp", "minecraft:red_mushroom_swamp", "minecraft:brown_mushroom_taiga",
     "minecraft:red_mushroom_taiga", "minecraft:brown_mushroom_normal", "minecraft:red_mushroom_normal",
     SUGAR_CANE, "minecraft:patch_sugar_cane_desert", "minecraft:patch_sugar_cane_swamp", PUMPKIN,
     "minecraft:patch_cactus_desert", "minecraft:seagrass_swamp",
     "minecraft:patch_berry_common", "minecraft:patch_berry_rare", "minecraft:vines", "minecraft:patch_melon",
     "minecraft:seagrass_normal", "minecraft:seagrass_river", "minecraft:kelp_cold"),
    # Footpaths come last of all, as they clear away what grows and lies on them.
    ("minecraft:freeze_top_layer", "snow_drift", "lilies_oasis", "footpath"),
)


def place(name, modern):
    """What a feature is sorted by within its step. Vanilla swapped sugar cane and pumpkins after 1.21.1."""
    return {SUGAR_CANE: PUMPKIN, PUMPKIN: SUGAR_CANE}.get(name, name) if modern else name


def ordered(names, modern):
    """A biome's features by step, in the common order."""
    wanted = set(names)
    unknown = wanted - {name for step in STEPS for name in step}
    if unknown:
        raise ValueError("not in STEPS: %s" % sorted(unknown))
    return [[name if ":" in name else "wildycraft:" + name
             for name in sorted(wanted.intersection(step), key=lambda name: step.index(place(name, modern)))]
            for step in STEPS]
