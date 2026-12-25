"""What the ground is made of in each biome."""


def block(name, **properties):
    state = {"Name": "minecraft:" + name}
    if properties:
        state["Properties"] = properties
    return {"type": "minecraft:block", "result_state": state}


def when(condition, *rules):
    return {"type": "minecraft:condition", "if_true": condition, "then_run": first(*rules)}


def first(*rules):
    return rules[0] if len(rules) == 1 else {"type": "minecraft:sequence", "sequence": list(rules)}


def biome(*names):
    return {"type": "minecraft:biome", "biome_is": ["wildycraft:" + name for name in names]}


def noise(low, high=None, name="surface"):
    """Within a range of a noise. "surface" makes patches some 30 blocks wide, and half of it lies within 0.2 of 0."""
    return {"type": "minecraft:noise_threshold", "noise": "minecraft:" + name, "min_threshold": low,
            "max_threshold": 1e9 if high is None else high}


def negate(condition):
    return {"type": "minecraft:not", "invert": condition}


def above(y, depth=0):
    """At or above a height, ``depth`` times the ground's varying thickness further up."""
    return {"type": "minecraft:y_above", "anchor": {"absolute": y}, "surface_depth_multiplier": depth,
            "add_stone_depth": False}


def stone_depth(offset=0, thick=False, extra=0, surface="floor"):
    return {"type": "minecraft:stone_depth", "offset": offset, "add_surface_depth": thick,
            "secondary_depth_range": extra, "surface_type": surface}


def water(offset, multiplier=0, stone=False):
    """No water above, or less of it than ``-offset`` blocks."""
    return {"type": "minecraft:water", "offset": offset, "surface_depth_multiplier": multiplier,
            "add_stone_depth": stone}


TOP = stone_depth()
UNDER = stone_depth(thick=True)
DEEP = stone_depth(thick=True, extra=6)
DRY = water(0)
SHALLOW = water(-1)
FILLED = water(-6, -1, True)
STEEP = {"type": "minecraft:steep"}
GRASS = first(when(DRY, block("grass_block", snowy="false")), block("dirt"))
WATER = block("water", level="0")

VOLCANIC = ("wilderness_volcanic", "karamja_volcano")


def pools():
    """Pools in the bog, at the water level, as in a vanilla swamp."""
    return when(biome("morytania_swamp"), when(above(62), when(negate(above(63)), when(noise(0.0, name="surface_swamp"),
                                                                                      WATER))))


def tops():
    """The top block, on land and under at most one block of water."""
    return first(
        when(biome("wilderness"),
             when(STEEP, block("tuff")),
             when(noise(-0.06, 0.06), block("coarse_dirt")),
             when(noise(0.28), block("tuff")),
             when(noise(0.16), block("gravel")),
             when(noise(-10, -0.42), block("basalt")),
             when(noise(-10, -0.26), block("tuff")),
             when(noise(-10, -0.2), block("gravel")),
             block("coarse_dirt")),
        when(biome("karamja_volcano"),
             when(negate(above(84, 2)), when(negate(STEEP), GRASS)),
             volcanic()),
        when(biome("wilderness_volcanic"), volcanic()),
        when(biome("morytania_swamp"),
             when(DRY, when(noise(0.2), block("mud")), when(noise(-0.05, 0.05), block("podzol")), GRASS),
             block("mud")),
        when(biome("morytania_forest"),
             when(DRY, when(noise(0.25), block("coarse_dirt")), when(noise(-0.2), block("podzol"))),
             GRASS),
        when(biome("kharidian_desert"),
             when(STEEP, when(noise(-0.1), block("terracotta")), block("sandstone")),
             block("sand")),
        when(biome("kharidian_oasis"),
             when(above(64, 0), GRASS),
             block("sand")),
        when(biome("fremennik_icelands"),
             when(STEEP, block("stone")),
             when(negate(above(64)), block("gravel")),
             when(noise(0.3), block("snow_block")),
             when(noise(-10, -0.35), block("podzol")),
             GRASS),
        when(biome("troll_country"),
             when(STEEP, block("stone")),
             when(above(105, 2),
                  when(noise(0.35, 0.6, "powder_snow"), block("powder_snow")),
                  when(noise(0.0, 0.2, "packed_ice"), block("packed_ice")),
                  block("snow_block")),
             when(noise(0.2), block("stone")),
             when(noise(-10, -0.3), block("gravel")),
             GRASS),
        when(biome("tirannwn_forest"),
             when(DRY, when(noise(0.12), block("moss_block")), when(noise(-10, -0.25), block("podzol"))),
             GRASS),
        when(biome("kandarin_woodlands"),
             when(DRY, when(noise(0.35), block("podzol")), when(noise(-10, -0.45), block("coarse_dirt"))),
             GRASS),
        when(biome("misthalin_woods"),
             when(DRY, when(noise(0.5), block("coarse_dirt"))),
             GRASS),
        when(biome("karamja_jungle"),
             when(DRY, when(noise(0.4), block("podzol"))),
             GRASS),
        when(biome("varlamore_savannah"),
             when(STEEP, when(above(84), bands())),
             when(DRY, when(noise(0.25), block("coarse_dirt"))),
             GRASS),
        when(biome("fossil_mushroom_forest"),
             when(DRY, when(noise(0.35), block("podzol")), when(noise(-10, -0.4), block("mud")), block("mycelium")),
             block("mud")),
        when(biome("gielinor_beach"), block("sand")),
        when(biome("gielinor_river", "gielinor_ocean"),
             when(DRY, GRASS),
             bed()),
        GRASS)


def volcanic():
    return first(
        when(noise(-0.02, 0.02), when(negate(STEEP), block("magma_block"))),
        when(noise(0.25), block("smooth_basalt")),
        when(noise(-10, -0.2), block("blackstone")),
        block("basalt"))


def bands():
    return first(when(noise(-0.12, 0.12), block("calcite")), when(noise(0.35), block("calcite")), block("terracotta"))


def fillers():
    """Below the top block, a few blocks deep."""
    return first(
        when(biome("wilderness"), when(noise(-0.2, 0.16), block("dirt")), block("tuff")),
        when(biome(*VOLCANIC), when(biome("karamja_volcano"), when(negate(above(84, 2)), block("dirt"))),
             block("basalt")),
        when(biome("morytania_swamp"), when(noise(0.2), block("mud")), block("dirt")),
        when(biome("kharidian_desert"), when(STEEP, block("terracotta")), sand()),
        when(biome("gielinor_beach"), sand()),
        when(biome("troll_country"), when(STEEP, block("stone")), when(above(105, 2), block("snow_block"))),
        when(biome("varlamore_savannah"), when(STEEP, when(above(84), bands()))),
        block("dirt"))


def sand():
    """Sand that has nothing under it would fall."""
    return first(when(stone_depth(surface="ceiling"), block("sandstone")), block("sand"))


def bed():
    """The floor of seas and rivers."""
    return first(when(noise(0.3), block("clay")), when(noise(-0.15), block("gravel")), block("sand"))


def rules():
    bedrock = {"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
               "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}
    sandy = biome("kharidian_desert", "kharidian_oasis", "gielinor_beach")
    return first(
        when(bedrock, block("bedrock")),
        when({"type": "minecraft:above_preliminary_surface"},
             when(TOP, pools(), when(SHALLOW, tops())),
             when(FILLED, when(UNDER, fillers()), when(sandy, when(DEEP, block("sandstone")))),
             when(TOP, when(biome("morytania_swamp"), block("mud")), bed())))
