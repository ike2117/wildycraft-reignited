"""The blocks that Gielinor's villages add, which players can craft: Timbered Plaster and a Star Window of every wood, and Star Windows of stone.

The Java class VillageBlocks registers them, village_textures.py paints them, and recipes, loot and models are written here.
"""
import obelisk_blocks
import woods

PATTERNS = ("cross", "left", "right")
PLASTER = "timbered_plaster"
WINDOW = "star_window"
# Every window of wood has this model, with a frame of its own.
WOODEN = "wooden_star_window"
# Each stone window's name, the textures of its frame and its pane, and the vanilla block that is crafted into its frame.
WINDOWS = (("star_window", "dressed_stone", "star_glass", "stone_bricks"),
           ("sandstone_star_window", "dressed_sandstone", "sandstone_star_glass", "cut_sandstone"))
PANES = {"B": "minecraft:blue_stained_glass_pane", "Y": "minecraft:yellow_stained_glass_pane"}
# Woods of the Nether and burnt ones, which neither fire nor furnaces take.
FIREPROOF = ("crimson", "warped", *woods.FIREPROOF)


def plasters(version):
    """The woods that there is Timbered Plaster and a Star Window of."""
    return ("oak", *woods.altars(version))


def tags(version, kind):
    """{tag: values} for "block" or "item". That axes break both is in blocks.py."""
    found = {"wildycraft:%ss" % many: ["wildycraft:%s_%s" % (wood, made) for wood in plasters(version)]
             for many, made in ((PLASTER, PLASTER), (WOODEN, WINDOW))}
    if kind == "item":
        found["minecraft:non_flammable_wood"] = ["wildycraft:%s_%s" % (wood, made) for made in (PLASTER, WINDOW) for wood in FIREPROOF]
    return found


def recipes(version):
    """{name of the recipe: (recipe, what unlocks it)}"""
    made = {}
    for wood in plasters(version):
        name = "%s_%s" % (wood, PLASTER)
        planks = {"P": "%s:%s_planks" % ("wildycraft" if wood in woods.WOODS else "minecraft", wood)}
        key = {**planks, "/": "minecraft:stick", "C": "minecraft:calcite"}
        made[name] = woods.shaped(["P/P", "/C/", "P/P"], key, "wildycraft:" + name, 4, version, "building", PLASTER), "calcite"
        name = "%s_%s" % (wood, WINDOW)
        made[name] = woods.shaped(["PBP", "BYB", "PBP"], {**planks, **PANES}, "wildycraft:" + name, 4, version, "building", WOODEN), "yellow_stained_glass_pane"
    for name, _, _, frame in WINDOWS:
        key = {"S": "minecraft:" + frame, **PANES}
        made[name] = woods.shaped(["SBS", "BYB", "SBS"], key, "wildycraft:" + name, 4, version, "building", WINDOW), frame
    return made


def window(version, frame, pane_texture):
    """A frame, whose corners make the opening eight-sided, with a pane in it. Each version is told in its own words that one sees through.

    Without a texture for the frame it is the model that all windows of wood have in common. The grain of their posts is turned upright."""
    def part(low, high):
        return obelisk_blocks.box(low, high, "#frame", "#frame")
    posts = [part((0, 2, 4), (2, 14, 12)), part((14, 2, 4), (16, 14, 12))]
    if not frame:
        for post in posts:
            for side in ("west", "east"):
                post["faces"][side] = {**post["faces"][side], "uv": [2, 4, 14, 12], "rotation": 90}
    beams = [part((0, 0, 4), (16, 2, 12)), part((0, 14, 4), (16, 16, 12)), *posts]
    corners = [part((x, y, 5), (x + 2, y + 2, 11)) for x in (2, 12) for y in (2, 12)]
    pane = {"from": [2, 2, 7.5], "to": [14, 14, 8.5], "faces": {side: {"texture": "#glass"} for side in ("south", "north")}}
    glass = "wildycraft:block/" + pane_texture
    new = version == "26.1.2"
    return {"parent": "minecraft:block/block", **({} if new else {"render_type": "minecraft:translucent"}),
            "textures": {"particle": "#frame", **({"frame": "wildycraft:block/" + frame} if frame else {}),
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


def window_looks(name):
    model = "wildycraft:block/" + name
    return looks(name, {"variants": {"axis=x": woods.turned(model), "axis=z": woods.turned(model, 90)}}, model)


def wooden_window_looks(wood):
    name = "%s_%s" % (wood, WINDOW)
    return {**window_looks(name),
            "models/block/%s.json" % name: {"parent": "wildycraft:block/" + WOODEN, "textures": {"frame": "wildycraft:block/" + name}}}


def files(shared, versioned):
    """Every file but the tags, by path."""
    result = {}
    assets, new = "/assets/wildycraft/", versioned % "26.1.2"
    old_loot = versioned % "1.20.1" + "/data/wildycraft/loot_tables/blocks/%s.json"
    for wood in plasters("26.1.2"):
        place = new if wood in woods.VANILLA_NEW else shared
        for kind, look in ((PLASTER, plaster_looks(wood)), (WINDOW, wooden_window_looks(wood))):
            name = "%s_%s" % (wood, kind)
            result.update({place + assets + path: value for path, value in look.items()})
            result[place + "/data/wildycraft/loot_table/blocks/%s.json" % name] = woods.loot(name, "wildycraft")
            if wood not in woods.VANILLA_NEW:
                result[old_loot % name] = woods.loot(name, "wildycraft")
    for name, *_ in WINDOWS:
        result.update({shared + assets + path: value for path, value in window_looks(name).items()})
        result[shared + "/data/wildycraft/loot_table/blocks/%s.json" % name] = woods.loot(name, "wildycraft")
        result[old_loot % name] = woods.loot(name, "wildycraft")
    for version in woods.VERSIONS:
        for name, frame, pane, _ in (*WINDOWS, (WOODEN, None, "star_glass", None)):
            result[versioned % version + assets + "models/block/%s.json" % name] = window(version, frame, pane)
        s, data = "s" if version == "1.20.1" else "", versioned % version + "/data/wildycraft/"
        for name, (recipe, first) in recipes(version).items():
            result[data + "recipe%s/%s.json" % (s, name)] = recipe
            result[data + "advancement%s/recipes/building_blocks/%s.json" % (s, name)] = woods.unlock(
                "wildycraft:" + name, "has_" + first, woods.found("minecraft:" + first, version))
        # Planks that no other of a kind is made of make that of oak. The Java classes OtherPlanksTimberedPlasterRecipe and
        # OtherPlanksStarWindowRecipe have the patterns.
        for kind in (PLASTER, WINDOW):
            result[data + "recipe%s/%s_of_other_planks.json" % (s, kind)] = {"type": "wildycraft:%s_of_other_planks" % kind, "category": "building"}
    return result
