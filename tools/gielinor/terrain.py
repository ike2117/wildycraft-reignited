"""The dimension, its noise settings and density functions, and the carvers."""

MIN_Y, HEIGHT, SEA_LEVEL = 0, 384, 63
# Above all land but the peaks. The Java class GielinorSky has the same height for the versions before 26.1.
CLOUDS = 256
# The overworld subtracts this from its offset curve.
BASE_OFFSET = -0.5037500262260437
# Mounds stand on ground from this height, and are as high as they get on ground this much higher.
MOUNDS_FROM, MOUNDS_RISE = 65.2, 0.7
# The same as in the Java class GielinorClimate: lower ground is under water.
WATERLINE = 61.5
# How far the borders between lands are bent. Up to so many blocks, times about 6.
BENDS = 20.0
# The land may rise steeply from so many blocks behind the shore.
COAST = 13


def add(a, b):
    return {"type": "minecraft:add", "argument1": a, "argument2": b}


def mul(a, b):
    return {"type": "minecraft:mul", "argument1": a, "argument2": b}


def wrap(kind, value):
    return {"type": "minecraft:" + kind, "argument": value}


def gradient(from_y, to_y, from_value, to_value):
    return {"type": "minecraft:y_clamped_gradient", "from_y": from_y, "to_y": to_y,
            "from_value": from_value, "to_value": to_value}


def climate(noise, scale):
    return {"type": "minecraft:shifted_noise", "noise": noise, "shift_x": "wildycraft:gielinor/bend_x", "shift_y": 0.0,
            "shift_z": "wildycraft:gielinor/bend_z", "xz_scale": scale, "y_scale": 0.0}


def flat_noise(noise):
    return {"type": "minecraft:noise", "noise": noise, "xz_scale": 1.0, "y_scale": 0.0}


def landform(channel, noise=0.0):
    return {"type": "wildycraft:landform", "channel": channel, "noise": noise,
            "climate": {"temperature": "wildycraft:gielinor/temperature", "humidity": "wildycraft:gielinor/humidity",
                        **{noise: "minecraft:overworld/" + noise for noise in ("continents", "erosion", "ridges")}},
            "borders": "wildycraft:gielinor_borders"}


def curve(name):
    """One of the overworld's three terrain curves, which the game makes itself, on Gielinor's noises."""
    # Curves read ridges with their sign, so they get the ones that do not jump where it changes.
    inputs = {"continents": "continents", "erosion": "erosion", "ridges": "crests", "ridges_folded": "ridges_folded"}
    return {"type": "wildycraft:terrain_curve", "curve": name,
            **{field: "wildycraft:gielinor/" + noise for field, noise in inputs.items()}}


def cached(value):
    return wrap("flat_cache", wrap("cache_2d", value))


def mounds():
    """Fossil Island's mounds. None by the water or on a beach, where they would move the shore."""
    dry = add(-offset_of(MOUNDS_FROM), "wildycraft:gielinor/ground")
    return mul(landform("mounds", flat_noise("wildycraft:gielinor_mounds")),
               {"type": "minecraft:clamp", "input": mul(128.0 / MOUNDS_RISE, dry), "min": 0.0, "max": 1.0})


def coast():
    """How high the land may be planned, as an offset: it rises gently from the shore for some 13 blocks and then as it likes, and
    falls away under the sea. Without this, mountains stand in the sea, where the ground is raised as it is on land."""
    # In blocks from the shore, on land. At sea a block counts for more.
    inland = add(150.0, mul(1000.0, "wildycraft:gielinor/continents"))
    return {"type": "minecraft:max",
            "argument1": add(offset_of(63.5), mul(0.2 / 128, inland)),
            "argument2": add(offset_of(63.5 - 4 * COAST), mul(4.0 / 128, inland))}


def shallows():
    """Air above the water wherever the ground is planned to be below it. The 3D noise would raise some of that out of the sea and the
    rivers, and biomes only know the plan. Just beside the water the ground may be somewhat higher, and soon as high as any."""
    # How far the plan has the ground above the height at which GielinorClimate takes it for water.
    over = {"type": "minecraft:max", "argument1": 0.0, "argument2": add(-offset_of(WATERLINE), "wildycraft:gielinor/offset")}
    # In blocks: that height, plus so many for each of those, minus Y.
    return mul(0.25, add(add(WATERLINE - 0.6, mul(128.0 * 8, over)), gradient(MIN_Y, MIN_Y + HEIGHT, -float(MIN_Y), -float(MIN_Y + HEIGHT))))


def levelled(density):
    """Keeps the 3D noise from moving the ground of Lumbridge Castle from its planned height, and farther out from moving it far. Both
    limits are beyond any density in the rest of the world, where the leeway is 4."""
    leeway = wrap("flat_cache", landform("leeway", "wildycraft:gielinor/shores"))

    def limit(sign):
        return mul(32.0, add("wildycraft:gielinor/depth", leeway if sign > 0 else mul(-1.0, leeway)))
    return {"type": "minecraft:max", "argument1": {"type": "minecraft:min", "argument1": density, "argument2": limit(1)},
            "argument2": limit(-1)}


def offset_of(y):
    """The offset that puts the ground at a height."""
    return y / 128 - 1


def slide(density):
    """Solid at the bottom of the world and air at the top, as in the overworld."""
    top = add(-0.078125, mul(gradient(MIN_Y + HEIGHT - 24, MIN_Y + HEIGHT, 1.0, 0.0), add(0.078125, density)))
    return add(0.1171875, mul(gradient(0, 24, 0.0, 1.0), add(-0.1171875, top)))


def density_functions():
    functions = {
        # Without these, borders between lands run straight for up to a thousand blocks.
        "bend_x": cached(mul(BENDS, {"type": "minecraft:shift_a", "argument": "wildycraft:gielinor_bends"})),
        "bend_z": cached(mul(BENDS, {"type": "minecraft:shift_b", "argument": "wildycraft:gielinor_bends"})),
        # Which land is where follows from these two, see GielinorClimate. The scales make the lands as large as they are meant to be.
        "temperature": wrap("flat_cache", climate("wildycraft:gielinor_temperature", 0.40)),
        "humidity": wrap("flat_cache", climate("wildycraft:gielinor_humidity", 0.45)),
        "continents": wrap("flat_cache", landform("continents")),
        "erosion": wrap("flat_cache", landform("erosion")),
        "ridges": wrap("flat_cache", landform("ridges")),
        "crests": wrap("flat_cache", landform("crests")),
        # Vanilla's peaks and valleys: -3 * (||w| - 2/3| - 1/3).
        "ridges_folded": mul(-3.0, add(-0.3333333333333333,
                                       wrap("abs", add(-0.6666666666666666,
                                                       wrap("abs", "wildycraft:gielinor/ridges"))))),
        "slopes": cached(landform("offset", add(BASE_OFFSET, curve("offset")))),
        # The steps of Troll Country follow the height of its slopes.
        "ground": cached(add(add("wildycraft:gielinor/slopes", landform("terraces", "wildycraft:gielinor/slopes")),
                             add(landform("dunes", flat_noise("wildycraft:gielinor_dunes")),
                                 landform("mesas", flat_noise("wildycraft:gielinor_mesas"))))),
        "land": cached(add(add("wildycraft:gielinor/ground", mounds()), landform("tar", flat_noise("wildycraft:gielinor_tar")))),
        # Oases lie in hollows of whatever the desert is like there.
        "shores": {"type": "minecraft:min", "argument1": coast(), "argument2":
                   add("wildycraft:gielinor/land", landform("oases", "wildycraft:gielinor/land"))},
        # Level ground for Lumbridge Castle, whatever the land is like there.
        "offset": cached(add("wildycraft:gielinor/shores", landform("lumbridge", "wildycraft:gielinor/shores"))),
        "factor": cached(curve("factor")),
        "jaggedness": cached(curve("jaggedness")),
        "depth": add(gradient(MIN_Y, MIN_Y + HEIGHT, 1.0 - MIN_Y / 128, 1.0 - (MIN_Y + HEIGHT) / 128), "wildycraft:gielinor/offset"),
    }
    jagged = mul("wildycraft:gielinor/jaggedness",
                 wrap("half_negative", {"type": "minecraft:noise", "noise": "minecraft:jagged",
                                        "xz_scale": 1500.0, "y_scale": 0.0}))
    slope = wrap("quarter_negative", mul(add("wildycraft:gielinor/depth", jagged), "wildycraft:gielinor/factor"))
    functions["sloped_cheese"] = {
        "type": "minecraft:min", "argument1": levelled(add(mul(4.0, slope), "minecraft:overworld/base_3d_noise")), "argument2": shallows()}
    return functions


def noises():
    # A noise's largest waves are 2^-firstOctave blocks long, and longer by one over the scale where climate() reads it.
    return {
        # Bends the borders between lands, mostly in waves of 512 blocks.
        "gielinor_bends": {"firstOctave": -7, "amplitudes": [1.0, 0.5, 0.25, 0.25]},
        # Mostly waves of 2,560 and 1,280 blocks. The rest makes borders ragged.
        # The empty first octave of the temperature makes all of its waves half as high, so that cold and hot lands are far apart.
        "gielinor_temperature": {"firstOctave": -11, "amplitudes": [0.0, 1.5, 0.6, 0.15, 0.1, 0.06, 0.04]},
        "gielinor_humidity": {"firstOctave": -10, "amplitudes": [1.5, 0.4, 0.3, 0.15, 0.1, 0.06]},
        # Makes shores, oases and the ground of the castle ragged, and gives the lands their seed. Any change to it moves volcanoes and islands.
        "gielinor_borders": {"firstOctave": -10, "amplitudes": [1.0, 1.0, 1.4, 1.2, 0.5]},
        "gielinor_dunes": {"firstOctave": -7, "amplitudes": [1.0, 0.35]},
        "gielinor_mesas": {"firstOctave": -8, "amplitudes": [1.0, 0.55, 0.12]},
        # Mounds are its peaks. The two small waves shape them, and the large one gathers them in groups.
        "gielinor_mounds": {"firstOctave": -7, "amplitudes": [0.06, 0.0, 0.6, 1.4]},
        # Where the lands' trees leave clearings.
        "gielinor_groves": {"firstOctave": -6, "amplitudes": [1.0, 0.5]},
        # Tracks through the lands follow the lines on which this one is 0.
        "gielinor_tracks": {"firstOctave": -8, "amplitudes": [1.0, 0.4, 0.12]},
        # Paths only show where this one is high enough: see surface.py.
        "gielinor_track_breaks": {"firstOctave": -6, "amplitudes": [1.0, 0.5]},
        # Where the Wilderness is broken by cracks and, at another height, by war. The other bends the cracks.
        "gielinor_scars": {"firstOctave": -7, "amplitudes": [1.0, 0.5]},
        "gielinor_cracks": {"firstOctave": -4, "amplitudes": [1.0, 0.6]},
        # The Wilderness's ground, in areas some 100 blocks wide. No small waves: they made the ground change every few steps.
        "gielinor_wasteland": {"firstOctave": -8, "amplitudes": [1.0, 0.35, 0.1]},
        # The water in Fossil Island's tar swamp: runs where it is 0, pools where it is far from that.
        "gielinor_tar": {"firstOctave": -6, "amplitudes": [1.0, 0.45, 0.15]},
    }


def carvers():
    # 1.6.4 cut through stone, dirt and grass only. The rest is what Gielinor's own surfaces are made of, without
    # which a cave would end in a thin crust of them, or leave gravel hanging. Sand and sandstone still stop a cave, as
    # they did then.
    blocks = ["stone", "dirt", "grass_block", "coarse_dirt", "podzol", "mycelium", "moss_block", "mud", "snow_block",
              "packed_ice", "blue_ice", "tuff", "basalt", "smooth_basalt", "blackstone", "calcite", "powder_snow",
              "gravel", "smooth_sandstone", "terracotta", "white_terracotta", "orange_terracotta", "black_terracotta",
              "cyan_terracotta", "cobbled_deepslate", "deepslate", "andesite", "mossy_cobblestone", "dirt_path"]
    replaceable = ["minecraft:" + block for block in blocks] + ["wildycraft:forinthry_cinder"]
    return {
        "classic_cave": {"type": "wildycraft:classic_cave", "config": {"rarity": 15, "replaceable": replaceable}},
        "classic_ravine": {"type": "wildycraft:classic_ravine", "config": {"rarity": 50, "replaceable": replaceable}},
    }


def dimension():
    return {
        "type": "wildycraft:gielinor",
        "generator": {
            "type": "minecraft:noise",
            "settings": "wildycraft:gielinor",
            "biome_source": {"type": "wildycraft:gielinor"},
        },
    }


def dimension_type(version):
    light = {"min_inclusive": 0, "max_inclusive": 7}
    common = {
        "ambient_light": 0.0,
        "coordinate_scale": 1.0,
        "has_ceiling": False,
        "has_skylight": True,
        "min_y": MIN_Y,
        "height": HEIGHT,
        "logical_height": HEIGHT,
        "infiniburn": "#minecraft:infiniburn_overworld",
        "monster_spawn_block_light_limit": 0,
        "monster_spawn_light_level": {"type": "minecraft:uniform", "value": light} if version == "1.20.1"
        else {"type": "minecraft:uniform", **light},
    }
    if version != "26.1.2":
        return {**common, "effects": "wildycraft:gielinor", "natural": True, "bed_works": True,
                "respawn_anchor_works": False, "piglin_safe": False, "ultrawarm": False, "has_raids": True}
    music = {"min_delay": 12000, "max_delay": 24000}
    return {
        **common,
        "has_ender_dragon_fight": False,
        "default_clock": "minecraft:overworld",
        "timelines": "#minecraft:in_overworld",
        "attributes": {
            "minecraft:audio/ambient_sounds": {"mood": {
                "sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}},
            "minecraft:audio/background_music": {
                "default": {"sound": "minecraft:music.game", **music},
                "creative": {"sound": "minecraft:music.creative", **music}},
            "minecraft:gameplay/bed_rule": {
                "can_set_spawn": "always", "can_sleep": "when_dark",
                "error_message": {"translate": "block.minecraft.bed.no_sleep"}},
            "minecraft:gameplay/nether_portal_spawns_piglin": True,
            "minecraft:gameplay/respawn_anchor_works": False,
            "minecraft:visual/ambient_light_color": "#0a0a0a",
            "minecraft:visual/cloud_color": "#ccffffff",
            "minecraft:visual/cloud_height": CLOUDS + 0.33,
            "minecraft:visual/fog_color": "#c0d8ff",
            "minecraft:visual/sky_color": "#78a7ff",
        },
    }


def preliminary_density():
    """The terrain without jaggedness and 3D noise, from which surface rules learn where the surface is."""
    slope = wrap("quarter_negative", mul("wildycraft:gielinor/depth",
                                         wrap("cache_2d", "wildycraft:gielinor/factor")))
    return slide({"type": "minecraft:clamp", "input": add(-0.703125, mul(4.0, slope)), "min": -64.0, "max": 64.0})


def noise_settings(modern, surface_rule):
    # The one thing 26.1 describes differently. Both find the highest Y whose density is above 0.390625.
    if modern:
        surface = {"preliminary_surface_level": {
            "type": "minecraft:find_top_surface", "density": add(-0.390625, preliminary_density()),
            "upper_bound": float(MIN_Y + HEIGHT), "lower_bound": MIN_Y, "cell_height": 8}}
    else:
        surface = {"initial_density_without_jaggedness": preliminary_density()}
    final = wrap("squeeze", mul(0.64, wrap("interpolated", wrap("blend_density",
                                                                slide("wildycraft:gielinor/sloped_cheese")))))
    target = {"temperature": [-1.0, 1.0], "humidity": [-1.0, 1.0], "continentalness": [-0.11, 1.0],
              "erosion": [-1.0, 1.0], "depth": 0.0, "offset": 0.0}
    return {
        "sea_level": SEA_LEVEL,
        "disable_mob_generation": False,
        # Aquifers, ore veins and noise caves came with 1.18. This underground is solid until the carvers cut it.
        "aquifers_enabled": False,
        "ore_veins_enabled": False,
        "legacy_random_source": False,
        "default_block": {"Name": "minecraft:stone"},
        "default_fluid": {"Name": "minecraft:water", "Properties": {"level": "0"}},
        "noise": {"min_y": MIN_Y, "height": HEIGHT, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": {
            "barrier": 0.0,
            "fluid_level_floodedness": 0.0,
            "fluid_level_spread": 0.0,
            "lava": 0.0,
            "temperature": "wildycraft:gielinor/temperature",
            "vegetation": "wildycraft:gielinor/humidity",
            "continents": "wildycraft:gielinor/continents",
            "erosion": "wildycraft:gielinor/erosion",
            "depth": "wildycraft:gielinor/depth",
            "ridges": "wildycraft:gielinor/ridges",
            **surface,
            "final_density": final,
            "vein_toggle": 0.0,
            "vein_ridged": 0.0,
            "vein_gap": 0.0,
        },
        "spawn_target": [{**target, "weirdness": [-1.0, -0.16]}, {**target, "weirdness": [0.16, 1.0]}],
        "surface_rule": surface_rule,
    }
