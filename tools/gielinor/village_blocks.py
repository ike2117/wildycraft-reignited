"""The blocks that Gielinor's villages add, which players can craft: Timbered Plaster of every wood, and Star Windows.

The Java class VillageBlocks registers them, village_textures.py paints them, and recipes, loot and models are written here.
"""
import obelisk_blocks
import woods

PATTERNS = ("cross", "left", "right")
PLASTER = "timbered_plaster"
# Each window's name, the textures of its frame and its pane, and the vanilla block that is crafted into its frame.
WINDOWS = (("star_window", "dressed_stone", "star_glass", "stone_bricks"),
           ("sandstone_star_window", "dressed_sandstone", "sandstone_star_glass", "cut_sandstone"))
# Woods of the Nether and burnt ones, which neither fire nor furnaces take.
FIREPROOF = ("crimson", "warped", *woods.FIREPROOF)


def plasters(version):
    """The woods that there is Timbered Plaster of."""
    return ("oak", *woods.altars(version))


def tags(version, kind):
    """{tag: values} for "block" or "item". That axes break Timbered Plaster is in blocks.py."""
    found = {"wildycraft:timbered_plasters": ["wildycraft:%s_%s" % (wood, PLASTER) for wood in plasters(version)]}
    if kind == "item":
        found["minecraft:non_flammable_wood"] = ["wildycraft:%s_%s" % (wood, PLASTER) for wood in FIREPROOF]
    return found


def recipes(version):
    """{name of the recipe: (recipe, what unlocks it)}"""
    made = {}
    for wood in plasters(version):
        name = "%s_%s" % (wood, PLASTER)
        key = {"P": "%s:%s_planks" % ("wildycraft" if wood in woods.WOODS else "minecraft", wood), "/": "minecraft:stick", "C": "minecraft:calcite"}
        made[name] = woods.shaped(["P/P", "/C/", "P/P"], key, "wildycraft:" + name, 4, version, "building", PLASTER), "calcite"
    for name, _, _, frame in WINDOWS:
        key = {"S": "minecraft:" + frame, "B": "minecraft:blue_stained_glass_pane", "Y": "minecraft:yellow_stained_glass_pane"}
        made[name] = woods.shaped(["SBS", "BYB", "SBS"], key, "wildycraft:" + name, 4, version, "building", "star_window"), frame
    return made


def window(version, frame, pane_texture):
    """A frame of stone, whose corners make the opening eight-sided, with a pane in it. Each version is told in its own words that one sees through."""
    def stone(low, high):
        return obelisk_blocks.box(low, high, "#stone", "#stone")
    beams = [stone((0, 0, 4), (16, 2, 12)), stone((0, 14, 4), (16, 16, 12)), stone((0, 2, 4), (2, 14, 12)), stone((14, 2, 4), (16, 14, 12))]
    corners = [stone((x, y, 5), (x + 2, y + 2, 11)) for x in (2, 12) for y in (2, 12)]
    pane = {"from": [2, 2, 7.5], "to": [14, 14, 8.5], "faces": {side: {"texture": "#glass"} for side in ("south", "north")}}
    dressed, glass = "wildycraft:block/" + frame, "wildycraft:block/" + pane_texture
    new = version == "26.1.2"
    return {"parent": "minecraft:block/block", **({} if new else {"render_type": "minecraft:translucent"}),
            "textures": {"particle": dressed, "stone": dressed,
                         "glass": {"sprite": glass, "force_translucent": True} if new else glass},
            "elements": [*beams, *corners, pane]}


def looks(name, state, model):
    """The files of assets that every block has: its states, its item before 26.1, and since."""
    return {"blockstates/%s.json" % name: state, "models/item/%s.json" % name: {"parent": model},
            "items/%s.json" % name: {"model": {"type": "minecraft:model", "model": model}}}


def plaster_looks(wood):
    name = "%s_%s" % (wood, PLASTER)
    own = "wildycraft:block/%s_" % name
    result = looks(name, {"variants": {"pattern=" + pattern: {"model": own + pattern} for pattern in PATTERNS}}, own + "cross")
    for pattern in PATTERNS:
        result["models/block/%s_%s.json" % (name, pattern)] = {"parent": "minecraft:block/cube_all", "textures": {"all": own + pattern}}
    return result


def files(shared, versioned):
    """Every file but the tags, by path."""
    result = {}
    assets, new = "/assets/wildycraft/", versioned % "26.1.2"
    old_loot = versioned % "1.20.1" + "/data/wildycraft/loot_tables/blocks/%s.json"
    for wood in plasters("26.1.2"):
        name = "%s_%s" % (wood, PLASTER)
        place = new if wood in woods.VANILLA_NEW else shared
        result.update({place + assets + path: value for path, value in plaster_looks(wood).items()})
        result[place + "/data/wildycraft/loot_table/blocks/%s.json" % name] = woods.loot(name, "wildycraft")
        if wood not in woods.VANILLA_NEW:
            result[old_loot % name] = woods.loot(name, "wildycraft")
    for name, *_ in WINDOWS:
        model = "wildycraft:block/" + name
        state = {"variants": {"axis=x": woods.turned(model), "axis=z": woods.turned(model, 90)}}
        result.update({shared + assets + path: value for path, value in looks(name, state, model).items()})
        result[shared + "/data/wildycraft/loot_table/blocks/%s.json" % name] = woods.loot(name, "wildycraft")
        result[old_loot % name] = woods.loot(name, "wildycraft")
    for version in woods.VERSIONS:
        for name, frame, pane, _ in WINDOWS:
            result[versioned % version + assets + "models/block/%s.json" % name] = window(version, frame, pane)
        s, data = "s" if version == "1.20.1" else "", versioned % version + "/data/wildycraft/"
        for name, (recipe, first) in recipes(version).items():
            result[data + "recipe%s/%s.json" % (s, name)] = recipe
            result[data + "advancement%s/recipes/building_blocks/%s.json" % (s, name)] = woods.unlock(
                "wildycraft:" + name, "has_" + first, woods.found("minecraft:" + first, version))
        # Planks that no other Timbered Plaster is made of make that of oak. Its Java class, OtherPlanksTimberedPlasterRecipe, has the pattern.
        result[data + "recipe%s/timbered_plaster_of_other_planks.json" % s] = {
            "type": "wildycraft:timbered_plaster_of_other_planks", "category": "building"}
    return result
