"""A data pack that changes Gielinor in every way that other packs and mods do. See "Other mods" in qa/chunkgen/README.md."""
import json

NAMESPACE = "wildycraft_qa"
FORMATS = {"1.20.1": {"pack_format": 15}, "1.21.1": {"pack_format": 48}, "26.1.2": {"min_format": 101, "max_format": 101}}
# What each change leaves behind. If one of these is nowhere in the world, something has skipped that change.
MARKERS = {"an ore from a biome modifier": "minecraft:emerald_block", "a plant from a biome modifier": "minecraft:sea_lantern",
           "a carver from a changed biome": "minecraft:magenta_stained_glass", "a surface rule": "minecraft:gold_block",
           "a structure": "minecraft:blue_terracotta"}


def block(name):
    return {"Name": "minecraft:" + name}


def noise(name, scale):
    return {"type": "minecraft:noise", "noise": name, "xz_scale": scale, "y_scale": scale}


def add(first, second):
    return {"type": "minecraft:add", "argument1": first, "argument2": second}


def features():
    here = [{"type": "minecraft:in_square"}]
    in_biome = {"type": "minecraft:biome"}
    yield "configured_feature/ore", {"type": "minecraft:ore", "config": {
        "size": 12, "discard_chance_on_air_exposure": 0.0, "targets": [{"state": block("emerald_block"), "target": {
            "predicate_type": "minecraft:block_match", "block": "minecraft:stone"}}]}}
    yield "placed_feature/ore", {"feature": NAMESPACE + ":ore", "placement": [
        {"type": "minecraft:count", "count": 8}, *here, {"type": "minecraft:height_range", "height": {
            "type": "minecraft:uniform", "min_inclusive": {"absolute": 0}, "max_inclusive": {"absolute": 100}}}, in_biome]}
    yield "configured_feature/plant", {"type": "minecraft:simple_block", "config": {"to_place": {
        "type": "minecraft:simple_state_provider", "state": block("sea_lantern")}}}
    yield "placed_feature/plant", {"feature": NAMESPACE + ":plant", "placement": [
        {"type": "minecraft:count", "count": 2}, *here, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, in_biome]}


def structure(biomes):
    yield "structure/pyramid", {"type": "minecraft:desert_pyramid", "biomes": biomes, "spawn_overrides": {},
                                "step": "surface_structures"}
    yield "structure_set/pyramids", {
        "placement": {"type": "minecraft:random_spread", "salt": 2117, "separation": 2, "spacing": 5},
        "structures": [{"structure": NAMESPACE + ":pyramid", "weight": 1}]}


def carver():
    return {"type": "minecraft:cave", "config": {
        "probability": 0.2, "y": {"type": "minecraft:uniform", "min_inclusive": {"absolute": 8}, "max_inclusive": {"absolute": 90}},
        "yScale": 0.8, "lava_level": {"absolute": 4}, "replaceable": "#minecraft:overworld_carver_replaceables",
        "horizontal_radius_multiplier": 1.2, "vertical_radius_multiplier": 1.2, "floor_level": -0.7,
        "debug_settings": {"debug_mode": True, "air_state": block("magenta_stained_glass"), "water_state": block("magenta_stained_glass"),
                           "lava_state": block("magenta_stained_glass"), "barrier_state": block("magenta_stained_glass")}}}


def changed_settings(settings):
    """More caves, and gold in spots of the ground, as packs do that replace the dimension's noise settings."""
    router = settings["noise_router"]
    router["final_density"] = {"type": "minecraft:min", "argument1": router["final_density"],
                               "argument2": add(0.45, noise("minecraft:cave_layer", 2.0))}
    spots = {"type": "minecraft:condition", "then_run": {"type": "minecraft:block", "result_state": block("gold_block")},
             "if_true": {"type": "minecraft:noise_threshold", "noise": "minecraft:surface", "min_threshold": 0.35, "max_threshold": 9.0}}
    ground = {"type": "minecraft:condition", "then_run": spots, "if_true": {
        "type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "floor"}}
    settings["surface_rule"] = {"type": "minecraft:sequence", "sequence": [ground, settings["surface_rule"]]}
    return settings


def files(resources, version):
    """Path in the pack and content of every file. Takes the mod's own files as they are now and changes them."""
    ours = resources / "versions" / version / "resources" / "data" / "wildycraft" / "worldgen"
    shared = resources / "src" / "main" / "resources" / "data" / "wildycraft" / "worldgen"
    biomes = sorted(path.stem for path in (ours / "biome").glob("*.json"))
    ids = ["wildycraft:" + name for name in biomes]
    yield "pack.mcmeta", {"pack": {"description": "Wildycraft QA", **FORMATS[version]}}
    for path, content in [*features(), *structure(ids), ("configured_carver/cave", carver())]:
        yield "data/%s/worldgen/%s.json" % (NAMESPACE, path), content
    loader = "forge" if version == "1.20.1" else "neoforge"
    for name, stage in (("ore", "underground_ores"), ("plant", "vegetal_decoration")):
        yield "data/%s/%s/biome_modifier/%s.json" % (NAMESPACE, loader, name), {
            "type": loader + ":add_features", "biomes": ids, "features": "%s:%s" % (NAMESPACE, name), "step": stage}
    for name in biomes:
        biome = json.loads((ours / "biome" / (name + ".json")).read_text())
        carvers = biome["carvers"]["air"] if isinstance(biome["carvers"], dict) else biome["carvers"]
        carvers.append(NAMESPACE + ":cave")
        yield "data/wildycraft/worldgen/biome/%s.json" % name, biome
    settings = json.loads((ours / "noise_settings" / "gielinor.json").read_text())
    yield "data/wildycraft/worldgen/noise_settings/gielinor.json", changed_settings(settings)
    land = json.loads((shared / "density_function" / "gielinor" / "land.json").read_text())
    land["argument"]["argument"] = add(0.04, land["argument"]["argument"])  # Five blocks higher.
    yield "data/wildycraft/worldgen/density_function/gielinor/land.json", land


def write(folder, resources, version):
    for path, content in files(resources, version):
        file = folder / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(json.dumps(content))
