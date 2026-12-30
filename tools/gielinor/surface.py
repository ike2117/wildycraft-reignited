"""What the ground is made of in each biome."""


def block(name, **properties):
    state = {"Name": name if ":" in name else "minecraft:" + name}
    if properties:
        state["Properties"] = properties
    return {"type": "minecraft:block", "result_state": state}


def when(condition, *rules):
    return {"type": "minecraft:condition", "if_true": condition, "then_run": first(*rules)}


def first(*rules):
    return rules[0] if len(rules) == 1 else {"type": "minecraft:sequence", "sequence": list(rules)}


def biome(*names):
    return {"type": "minecraft:biome", "biome_is": ["wildycraft:" + name for name in names]}


def by_biome(*cases):
    """Rules for some biomes each, as many ``(names, *rules)``. No biome may be in two of them. The game tries one rule after the
    other for every block, so half of the cases are behind one question, half of those behind another, and so on."""
    names = [name for names, *_ in cases for name in names]
    assert len(names) == len(set(names)), "a biome is in two cases"
    if len(cases) <= 2:
        return [when(biome(*names), *rules) for names, *rules in cases]
    half = len(cases) // 2
    return [when(biome(*(name for names, *_ in cases[:half] for name in names)), *by_biome(*cases[:half])), *by_biome(*cases[half:])]


def noise(low, high=None, name="surface"):
    """Within a range of a noise. "surface" makes patches some 30 blocks wide, and half of it lies within 0.2 of 0."""
    return {"type": "minecraft:noise_threshold", "noise": name if ":" in name else "minecraft:" + name, "min_threshold": low,
            "max_threshold": 1e9 if high is None else high}


def speck(low):
    """Specks of a few blocks each. Half of the ground has a value above 0."""
    return noise(low, name="surface_swamp")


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
# At least 3 blocks more than UNDER.
DEEP = stone_depth(offset=3, thick=True, extra=6)
# As deep as a cliff is high.
CLIFF = stone_depth(offset=18, thick=True)
DRY = water(0)
SHALLOW = water(-1)
FILLED = water(-6, -1, True)
STEEP = {"type": "minecraft:steep"}
GRASS = first(when(DRY, block("grass_block", snowy="false")), block("dirt"))
WATER = block("water", level="0")
CINDER = block("wildycraft:forinthry_cinder")

# Cliffs in the desert and the savannah show their layers from here up.
CLIFF_FOOT = 66
# Snow falls on Troll Country from about here up, too, by its temperature.
SNOW_LINE = 102
# From about here up the Fremennik's fells are rock and snow instead of earth.
FELLS = 92
VOLCANIC = ("wilderness_volcanic", "karamja_volcano")
TRACKS, TAR = "wildycraft:gielinor_tracks", "wildycraft:gielinor_tar"
# Where paths show. Elsewhere the land has taken them back, so that they do not close into rings.
TRACK_BREAKS = "wildycraft:gielinor_track_breaks"
# The Wilderness's broad areas. MagmaVents in Java has the lower number, too.
WASTELAND = "wildycraft:gielinor_wasteland"
# The noise around the runs of the tar swamp, which follow its zero, and in its pools. GielinorGround has the numbers of the water.
TAR_RIM, TAR_POOL = 0.105, 0.47
# Nothing of the sea's or a beach's sand is higher than this.
SAND_TOP = 66


def pools():
    """Pools in the bog, at the water level, as in a vanilla swamp."""
    return when(above(62), when(negate(above(63)), when(biome("morytania_swamp"), when(noise(0.0, name="surface_swamp"), WATER))))


def tops():
    """The top block, on land and under at most one block of water."""
    return first(*by_biome(
        (("wilderness",),
         when(STEEP, block("smooth_basalt")),
         when(noise(0.42, name=WASTELAND), block("coarse_dirt")),
         when(noise(-0.3, name=WASTELAND), CINDER),
         block("blackstone")),
        (("karamja_volcano",),
         when(negate(above(84, 2)), when(negate(STEEP), GRASS)),
         volcanic()),
        (("wilderness_volcanic",),
         when(STEEP, block("basalt")),
         when(noise(0.22, name=WASTELAND), block("smooth_basalt")),
         when(noise(-0.3, name=WASTELAND), block("blackstone")),
         block("black_terracotta")),
        (("morytania_swamp",),
         when(DRY, track("coarse_dirt", "mud"), when(noise(0.15), block("mud")),
              # By the water, where the ground is about to give way.
              when(negate(above(65)), when(noise(-0.15), block("mud"))), GRASS),
         block("mud")),
        (("morytania_forest",),
         when(STEEP, first(when(noise(0.1), block("tuff")), block("cobbled_deepslate"))),
         when(DRY, track(), when(noise(0.32), block("coarse_dirt")), when(noise(-10, -0.28), block("podzol")), GRASS),
         block("mud")),
        (("kharidian_desert",),
         when(STEEP, when(above(CLIFF_FOOT), desert_strata())),
         when(DRY, track("dirt_path", "smooth_sandstone")),
         sand()),
        (("kharidian_oasis",),
         # From the water up: lush ground, then dry scrub, in specks that thin out into the desert's sand.
         when(DRY, when(negate(above(65)), when(speck(-0.6), GRASS), block("coarse_dirt")),
              when(negate(above(66)), when(speck(0.05), GRASS), when(speck(-0.3), block("coarse_dirt"))),
              when(negate(above(67)), when(speck(0.4), GRASS), when(speck(0.05), block("coarse_dirt"))),
              when(speck(0.5), block("coarse_dirt"))),
         sand()),
        (("fremennik_icelands",),
         when(STEEP, ice(0.45), slate()),
         when(negate(above(65)), ice(0.15, 0.55, "packed_ice"), when(negate(above(64)), block("gravel"))),
         # Snow does not stay on a trodden path.
         when(DRY, track()),
         # Old ice in long tongues between the snow and the rock.
         ice(0.34, 0.6, "ice"),
         when(noise(0.3), block("snow_block")),
         # The wind keeps most of the snow off it: see the Java class SnowCover.
         when(noise(-10, -0.22), slate()),
         when(above(FELLS, 2), first(when(noise(-0.02), block("snow_block")), slate())),
         GRASS),
        (("fremennik_peaks",),
         # Its walls are from the Java classes TrollRockFeature and GlacialCliff.
         when(STEEP, slate()),
         # The passes: tracks, gravel and frozen ground, but no powder snow for anyone to sink into.
         when(negate(above(98)), when(DRY, track("gravel", "coarse_dirt"))),
         ice(0.3, 0.6, "ice"),
         when(noise(0.45), block("gravel")),
         when(noise(-10, -0.3), slate()),
         block("snow_block")),
        (("troll_country",),
         # Its slopes get their bands of rock from the Java class TrollRockFeature. This is for the ledges.
         when(STEEP, troll_rock()),
         when(above(SNOW_LINE, 2),
              when(noise(0.4, 0.6, "powder_snow"), block("powder_snow")),
              when(noise(0.55), block("gravel")),
              block("snow_block")),
         # Snow lies in patches below the line.
         when(above(SNOW_LINE - 13, 2), when(noise(0.12), block("snow_block"))),
         when(noise(-10, -0.36), GRASS),
         when(noise(-0.36, 0.1), block("gravel")),
         troll_rock()),
        (("tirannwn_forest",),
         when(STEEP, first(when(noise(0.1), block("andesite")), block("stone"))),
         when(DRY, when(noise(0.5), block("moss_block")), when(noise(-10, -0.6), block("podzol"))),
         GRASS),
        (("kandarin_woodlands",),
         when(STEEP, crag()),
         # Kandarin's roads are of grey stone.
         when(DRY, track("gravel", "coarse_dirt"), when(noise(0.6), block("podzol"))),
         GRASS),
        (("misthalin_plains", "misthalin_woods"),
         when(STEEP, crag()),
         when(DRY, track()),
         GRASS),
        (("karamja_jungle",),
         when(DRY, track(), when(noise(0.6), block("podzol"))),
         GRASS),
        (("varlamore_savannah",),
         when(STEEP, when(above(CLIFF_FOOT), savannah_strata())),
         when(DRY, track(), when(noise(0.45), block("coarse_dirt"))),
         GRASS),
        (("fossil_mushroom_forest",),
         when(STEEP, crag()),
         when(DRY, track(), when(noise(0.4), block("moss_block"))),
         GRASS),
        (("fossil_valley",),
         when(STEEP, crag()),
         when(DRY, track()),
         GRASS),
        (("fossil_tar_swamp",), swamp()),
        (("gielinor_beach",), when(above(SAND_TOP), crag()), sand()),
        (("gielinor_ocean",),
         when(above(SAND_TOP), crag()),
         when(DRY, sand()),
         bed()),
        (("gielinor_river",),
         when(DRY, GRASS),
         bed())), GRASS)


def volcanic():
    return first(
        when(noise(0.4), block("smooth_basalt")),
        when(noise(0.05), block("blackstone")),
        when(noise(-0.2), block("basalt")),
        when(noise(-0.45), block("black_terracotta")),
        block("blackstone"))


def track(middle="dirt_path", sides="coarse_dirt"):
    """A trodden path with earth to both sides. It goes on from one land into the next, and fades out to earth and
    then to nothing in places."""
    # Most ground is on no path, so that comes first.
    return when(noise(-0.017, 0.017, TRACKS),
                when(noise(-0.12, name=TRACK_BREAKS),
                     when(noise(-0.009, 0.009, TRACKS), when(noise(-0.02, name=TRACK_BREAKS), block(middle))),
                     block(sides)))


def slate():
    """The Fremennik's dark rock."""
    return first(when(noise(0.15), block("andesite")), when(noise(-0.2), block("tuff")), block("stone"))


def ice(low, blue=0.72, name="surface"):
    """Packed ice where a noise is high, and blue in the middle of that. SnowCover keeps the snow off it."""
    return when(noise(low, name=name), when(noise(blue, name=name), block("blue_ice")), block("packed_ice"))


def troll_rock():
    """Trollheim's drab rock, in broad patches."""
    return first(when(noise(-0.2, 0.42), block("tuff")), block("andesite"))


def crag():
    """Bare rock where the land is steep."""
    return first(when(noise(0.2), block("andesite")), when(noise(-10, -0.35), block("mossy_cobblestone")), block("stone"))


def swamp():
    """Mud with tussocks of grass, and tar that has dried in patches along the water."""
    return first(
        when(DRY,
             when(noise(0.12), first(when(noise(-TAR_RIM, TAR_RIM, TAR), tar()), when(noise(TAR_POOL, name=TAR), tar()),
                                     when(noise(-10, -TAR_POOL, TAR), tar()))),
             when(noise(-10, -0.25), GRASS)),
        block("mud"))


def tar():
    return block("black_terracotta")


def strata(*layers):
    """Level layers of rock, as in the badlands: (thickness, block) from the foot of the cliffs up, over and over."""
    levels, y = [], CLIFF_FOOT
    while y < 112:
        for thickness, name in layers:
            levels.append((y, block(name)))
            y += thickness
    return when(above(CLIFF_FOOT), layered(levels))


def layered(levels):
    """The block of the highest level that a position is not below, if it is not below the first. Asks about the middle one first."""
    if len(levels) == 1:
        return levels[0][1]
    half = len(levels) // 2
    return first(when(above(levels[half][0]), layered(levels[half:])), layered(levels[:half]))


# Caves can cut through all of these.
def desert_strata():
    return strata((3, "smooth_sandstone"), (2, "orange_terracotta"), (4, "smooth_sandstone"), (1, "white_terracotta"),
                  (2, "terracotta"))


def savannah_strata():
    return strata((3, "terracotta"), (1, "calcite"), (2, "orange_terracotta"), (2, "terracotta"), (2, "calcite"))


def fillers():
    """Below the top block, a few blocks deep."""
    return first(*by_biome(
        (("wilderness",), CINDER),
        (VOLCANIC, when(biome("karamja_volcano"), when(negate(above(84, 2)), block("dirt"))),
         block("basalt")),
        (("morytania_swamp",), when(noise(0.4), block("mud")), block("dirt")),
        (("morytania_forest",), when(negate(DRY), block("mud")), block("dirt")),
        (("kharidian_desert",), when(STEEP, when(above(CLIFF_FOOT), desert_strata())), sand()),
        (("gielinor_beach", "gielinor_ocean"), when(above(SAND_TOP), crag()), sand()),
        (("fossil_tar_swamp",), block("mud")),
        (("fossil_mushroom_forest", "fossil_valley"), when(STEEP, crag())),
        (("fremennik_icelands",), when(STEEP, slate()), when(above(FELLS, 2), slate())),
        (("fremennik_peaks",), slate()),
        (("troll_country",), when(negate(STEEP), when(above(SNOW_LINE, 2), block("snow_block"))), block("stone")),
        (("varlamore_savannah",), when(above(CLIFF_FOOT), savannah_strata()))), block("dirt"))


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
             when(FILLED,
                  when(UNDER, fillers()),
                  when(sandy, when(DEEP, block("sandstone"))),
                  when(CLIFF, when(above(CLIFF_FOOT),
                                   when(biome("kharidian_desert"), desert_strata()),
                                   when(biome("varlamore_savannah"), savannah_strata())))),
             when(TOP, when(biome("morytania_swamp", "morytania_forest"), block("mud")),
                  # The beds of its pools and runs.
                  when(biome("fossil_tar_swamp"), when(noise(0.15), tar()), block("mud")), bed())))
