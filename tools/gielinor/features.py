"""Gielinor's own ores, lakes, springs and trees, and the one order in which every biome places its features."""

HILLTOP = 127

# ---- Placement ----


def modifier(kind, **values):
    return {"type": "minecraft:" + kind, **values}


SQUARE = modifier("in_square")
BIOME = modifier("biome")
OFF_RIVERS = {"type": "wildycraft:away_from_lava_rivers"}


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


def only(predicate):
    return modifier("block_predicate_filter", predicate=predicate)


def standing_on(*blocks):
    return only({"type": "minecraft:matching_blocks", "offset": [0, -1, 0],
                 "blocks": ["minecraft:" + block for block in blocks]})


# A dead tree needs no soil.
WASTES = standing_on("tuff", "gravel", "basalt", "coarse_dirt", "dirt", "grass_block", "podzol", "mud",
                     "cobbled_deepslate", "cyan_terracotta", "blackstone", "black_terracotta", "smooth_basalt")
# Every kind by name: the tag #minecraft:air is not in 1.20.1, where a predicate that names it matches nothing.
AIR = {"type": "minecraft:matching_blocks", "blocks": ["minecraft:air", "minecraft:cave_air", "minecraft:void_air"]}


def feature(name, *placement):
    return {"feature": name if ":" in name else "wildycraft:" + name, "placement": list(placement)}


def trees(modern):
    """Features whose format differs: 26.1 describes the block under a trunk in a new way."""
    def state(name, **properties):
        provider = {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:" + name}}
        if properties:
            provider["state"]["Properties"] = properties
        return provider

    if modern:
        ground = {"below_trunk_provider": {"type": "minecraft:rule_based_state_provider", "rules": [{
            "if_true": {"type": "minecraft:not", "predicate": {
                "type": "minecraft:matching_block_tag", "tag": "minecraft:cannot_replace_below_tree_trunk"}},
            "then": state("dirt")}]}}
    else:
        ground = {"dirt_provider": state("dirt"), "force_dirt": False}

    def bare(trunk_placer):
        """A trunk and limbs, with air for leaves."""
        return {"type": "minecraft:tree", "config": {
            **ground,
            "decorators": [],
            "foliage_placer": {"type": "minecraft:blob_foliage_placer", "radius": 0, "offset": 0, "height": 0},
            "foliage_provider": state("air"),
            "ignore_vines": True,
            "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "upper_size": 0,
                             "min_clipped_height": 4},
            "trunk_placer": trunk_placer,
            "trunk_provider": state("dark_oak_log", axis="y")}}

    # Boughs that reach out to both sides and turn up, like a bare cherry tree's.
    branched = bare({
        "type": "minecraft:cherry_trunk_placer", "base_height": 6, "height_rand_a": 3, "height_rand_b": 1,
        "branch_count": varying((1, 1), (2, 4), (3, 4)),
        "branch_horizontal_length": varying((2, 3), (3, 3), (4, 1)),
        "branch_start_offset_from_top": {"min_inclusive": -5, "max_inclusive": -3},
        "branch_end_offset_from_top": varying((-2, 1), (-1, 2), (0, 2))})
    # A trunk that leans and splits, like an acacia's.
    crooked = bare({"type": "minecraft:forking_trunk_placer", "base_height": 4, "height_rand_a": 2, "height_rand_b": 2})
    return {"dead_tree": {"type": "minecraft:random_selector", "config": {
        "features": [{"chance": 0.45, "feature": {"feature": crooked, "placement": []}}],
        "default": {"feature": branched, "placement": []}}}}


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
    return {"type": "minecraft:lake", "config": {"fluid": simple(fluid, level="0"), "barrier": simple(barrier)}}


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


def scatter(tries, spread, *plants):
    return {"type": "wildycraft:scatter", "config": {
        "plants": [{"Name": plant if ":" in plant else "minecraft:" + plant} for plant in plants],
        "tries": tries, "spread": spread}}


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
        "fossil_island": {"type": "wildycraft:fossil_island", "config": {}},
        "trees_misthalin_plains": kinds("common", (0.34, "oak"), (0.3, "great_oak"), (0.05, "yew")),
        "trees_misthalin_woods": kinds("oak", (0.3, "great_oak"), (0.09, "yew"), (0.5, "common")),
        "shrub": tree("shrub"),
        "willow": tree("willow"),
        "trees_wilderness": kinds("bleached_snag", (0.22, "charred_snag"), (0.14, "bleached_stump"),
                                  (0.08, "charred_stump")),
        "trees_wilderness_volcanic": kinds("charred_snag", (0.25, "charred_stump")),
        "flowers_misthalin": scatter(40, 6, "cornflower", "azure_bluet", "oxeye_daisy", "dandelion"),
        "fossil_toadstools": scatter(36, 5, "wildycraft:fossil_toadstools"),
        "trees_kandarin": mixed("minecraft:oak_checked", (0.4, "minecraft:fancy_oak_checked"),
                                (0.08, "minecraft:birch_checked")),
        "trees_morytania": mixed("minecraft:spruce_checked", (0.45, "minecraft:dark_oak_checked"),
                                 (0.5, "wildycraft:dead_tree_checked")),
        "trees_tirannwn": mixed("minecraft:spruce_checked", (0.3, "minecraft:mega_spruce_checked"),
                                (0.12, "minecraft:mega_pine_checked"), (0.2, "minecraft:fancy_oak_checked")),
        "trees_fremennik": mixed("minecraft:spruce_checked", (0.4, "minecraft:pine_checked")),
    }
    return features


# ---- Placed features ----


def grove(name, *counts):
    return feature(name, weighted(*counts), SQUARE, modifier("surface_water_depth_filter", max_water_depth=0),
                   on("OCEAN_FLOOR"), BIOME)


def dead_trees(*counts):
    return feature("dead_tree", weighted(*counts), SQUARE, modifier("surface_water_depth_filter", max_water_depth=0),
                   on("OCEAN_FLOOR"), WASTES, BIOME)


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
                   {"type": "wildycraft:away_from_arrival"}, *more, BIOME)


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

    def vein(name, number, height):
        return feature(name, count(number), SQUARE, height, BIOME)

    def pool(chance):
        return feature("lake_lava_basalt", rarity(chance), SQUARE, on("WORLD_SURFACE_WG"), OFF_RIVERS, BIOME)

    return {
        # 1.6.4: a water lake in one chunk of four, and lava in one of eight at a height drawn at random,
        # where nine of ten above the sea were dropped.
        "lake_water": classic_lake("lake_water", 4, heights("uniform", 0, HILLTOP)),
        "lake_lava": classic_lake("lake_lava", round(8 / low_chance), low_lava, OFF_RIVERS),
        "lake_lava_high": classic_lake("lake_lava", round(80 / high_chance), high_lava, OFF_RIVERS),
        "lake_lava_wilderness": pool(14),
        "lake_lava_volcanic": pool(4),
        # Once for each chunk, and looks at all of it.
        "crater_lava": feature("crater_lava"),
        # 1.6.4's veins: tries per chunk and heights.
        "ore_dirt": vein("ore_dirt", 20, heights("uniform", 0, HILLTOP)),
        "ore_gravel": vein("ore_gravel", 10, heights("uniform", 0, HILLTOP)),
        "ore_coal": vein("ore_coal", 20, heights("uniform", 0, HILLTOP)),
        "ore_iron": vein("ore_iron", 20, heights("uniform", 0, 63)),
        "ore_gold": vein("ore_gold", 2, heights("uniform", 0, 31)),
        "ore_redstone": vein("ore_redstone", 8, heights("uniform", 0, 15)),
        "ore_diamond": vein("ore_diamond", 1, heights("uniform", 0, 15)),
        "ore_lapis": vein("ore_lapis", 1, heights("trapezoid", 0, 30)),
        # Newer metals, and what each region is known for.
        "ore_copper": vein("ore_copper", 6, heights("uniform", 16, 96)),
        "ore_coal_rich": vein("ore_coal", 10, heights("uniform", 30, HILLTOP)),
        "ore_iron_rich": vein("ore_iron", 12, heights("uniform", 64, 180)),
        "ore_gold_rich": vein("ore_gold", 5, heights("uniform", 10, 64)),
        "ore_mithril": vein("ore_mithril", 6, heights("uniform", 10, 60)),
        "ore_mithril_rich": vein("ore_mithril", 10, heights("uniform", 10, 60)),
        "ore_adamantite": vein("ore_adamantite", 4, heights("uniform", 5, 36)),
        "ore_adamantite_rich": vein("ore_adamantite", 7, heights("uniform", 5, 36)),
        "ore_runite": vein("ore_runite", 2, heights("uniform", 2, 18)),
        "ore_runite_rich": vein("ore_runite", 4, heights("uniform", 2, 18)),
        # 1.6.4's springs, which trickle into caves.
        "spring_water": vein("spring_water", 50, heights("biased_to_bottom", 0, HILLTOP, inner=8)),
        "spring_lava": vein("spring_lava", 20, heights("very_biased_to_bottom", 0, 119, inner=8)),
        "basalt_columns": feature("minecraft:small_basalt_columns", rarity(3), SQUARE, on("WORLD_SURFACE_WG"), BIOME),
        "dead_tree_checked": feature("dead_tree", WASTES),
        "lava_river": feature("lava_river"),
        "lava_crack": feature("lava_crack"),
        # Like rivers and cracks, once for each chunk.
        "war_craters": feature("war_craters"),
        "warzone": feature("warzone", weighted((1, 3), (2, 1)), SQUARE, on("OCEAN_FLOOR"), BIOME),
        "trees_misthalin_plains": grove("trees_misthalin_plains", (0, 14), (1, 5), (3, 2)),
        "trees_misthalin_woods": grove("trees_misthalin_woods", (3, 4), (5, 5), (6, 3)),
        # They look for water themselves, and most find none.
        "willows": grove("willow", (4, 1), (6, 1)),
        "shrubs": grove("shrub", (0, 4), (1, 3), (4, 2)),
        "flowers_misthalin": feature("flowers_misthalin", rarity(3), SQUARE, on("MOTION_BLOCKING"), BIOME),
        "fossil_island": feature("fossil_island", weighted((5, 1), (7, 1)), SQUARE, on("OCEAN_FLOOR"), BIOME),
        "fossil_toadstools": feature("fossil_toadstools", SQUARE, on("MOTION_BLOCKING"), BIOME),
        "trees_kandarin_woodlands": grove("trees_kandarin", (4, 5), (7, 5)),
        "trees_wilderness": grove("trees_wilderness", (0, 6), (1, 4)),
        "trees_wilderness_volcanic": grove("trees_wilderness_volcanic", (0, 4), (1, 1)),
        "trees_morytania_dead": dead_trees((0, 5), (1, 4)),
        "trees_morytania_forest": grove("trees_morytania", (10, 5), (13, 5)),
        "trees_tirannwn_forest": grove("trees_tirannwn", (9, 5), (12, 5)),
        "trees_fremennik_icelands": grove("trees_fremennik", (1, 3), (3, 4), (5, 3)),
        "trees_troll_country": grove("trees_fremennik", (0, 7), (1, 3)),
    }


# ---- Order ----

UNDERGROUND = ("ore_dirt", "ore_gravel", "ore_coal", "ore_iron", "ore_gold", "ore_redstone", "ore_diamond",
               "ore_lapis", "ore_copper")

SUGAR_CANE, PUMPKIN = "minecraft:patch_sugar_cane", "minecraft:patch_pumpkin"

# By decoration step. A biome picks from these lists and keeps their order: the game refuses to load biomes that
# disagree about which of two features comes first. Vanilla's own features are in an order that vanilla's biomes agree
# with, so that a data pack can put both in one dimension. The test gielinor.mixed_biomes checks it.
STEPS = (
    (),
    ("crater_lava", "lava_river", "lake_water", "lake_lava", "lake_lava_high", "lake_lava_wilderness", "lake_lava_volcanic",
     "lava_crack"),
    ("minecraft:amethyst_geode", "minecraft:forest_rock"),
    ("minecraft:fossil_upper",),
    ("war_craters", "basalt_columns", "warzone", "minecraft:ice_patch"),
    (),
    UNDERGROUND + ("ore_coal_rich", "ore_iron_rich", "ore_gold_rich", "ore_mithril", "ore_mithril_rich",
                   "ore_adamantite", "ore_adamantite_rich", "ore_runite", "ore_runite_rich",
                   "minecraft:disk_sand", "minecraft:disk_clay", "minecraft:disk_gravel"),
    (),
    ("spring_water", "spring_lava"),
    ("minecraft:glow_lichen",
     "minecraft:bamboo_light",
     "trees_misthalin_plains", "trees_misthalin_woods", "trees_kandarin_woodlands", "trees_wilderness",
     "trees_morytania_dead", "trees_morytania_forest", "trees_tirannwn_forest", "trees_fremennik_icelands",
     "trees_troll_country", "willows", "shrubs", "trees_wilderness_volcanic", "fossil_island",
     "flowers_misthalin", "fossil_toadstools",
     "minecraft:trees_swamp", "minecraft:trees_jungle", "minecraft:trees_sparse_jungle",
     "minecraft:forest_flowers", "minecraft:flower_swamp",
     "minecraft:patch_tall_grass_2", "minecraft:flower_plains", "minecraft:patch_tall_grass",
     "minecraft:trees_savanna", "minecraft:patch_large_fern", "minecraft:flower_default",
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
    ("minecraft:freeze_top_layer",),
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
