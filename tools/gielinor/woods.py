"""What each of Gielinor's own woods is made into, from planks to boats, and the prayer altars of all woods.

The Java classes GielinorWood, GielinorBoats and WoodenAltars register the same blocks and items. All shapes, recipes and drops are those of
vanilla's woods: files(..., "minecraft") writes vanilla's own files for a wood of vanilla's. Textures are not made here.
"""

VERSIONS = ("1.20.1", "1.21.1", "26.1.2")
WOODS = ("willow", "yew", "charred", "bleached", "maple", "palm", "magic")
# It has burnt already: neither fire nor furnaces take it, like the woods of the Nether.
FIREPROOF = ("charred",)
# Vanilla's woods whose names are not a rule, by what an altar needs of them.
STRIPPED = {"crimson": "stripped_crimson_stem", "warped": "stripped_warped_stem", "bamboo": "stripped_bamboo_block"}
VANILLA = ("spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped")
# Vanilla's woods that only the newest version has.
VANILLA_NEW = ("pale_oak",)

FACINGS = {"east": 0, "south": 90, "west": 180, "north": 270}
SHELF_FACINGS = {"north": 0, "east": 90, "south": 180, "west": 270}


def turned(model, y=0, x=0, lock=False):
    """A model in a block state, with only the turns that it needs."""
    result = {"model": model}
    if x % 360:
        result["x"] = x % 360
    if y % 360:
        result["y"] = y % 360
    if lock and len(result) > 1:
        result["uvlock"] = True
    return result


def stairs(model):
    shapes = {"straight": ("", 0), "inner_left": ("_inner", -90), "inner_right": ("_inner", 0),
              "outer_left": ("_outer", -90), "outer_right": ("_outer", 0)}
    variants = {}
    for facing, y in FACINGS.items():
        for shape, (kind, turn) in shapes.items():
            bent = "facing=%s,half=%s,shape=" + shape
            variants[bent % (facing, "bottom")] = turned(model + kind, y + turn, lock=True)
            # Upside down, left and right change places.
            variants[bent % (facing, "top")] = turned(model + kind, y + turn + (90 if kind else 0), 180, lock=True)
    return {"variants": variants}


def door(model):
    variants = {}
    for facing, y in FACINGS.items():
        for half, part in (("lower", "_bottom"), ("upper", "_top")):
            for hinge, swing in (("left", 90), ("right", -90)):
                state = "facing=%s,half=%s,hinge=%s,open=" % (facing, half, hinge)
                variants[state + "false"] = turned(model + part + "_" + hinge, y)
                variants[state + "true"] = turned("%s%s_%s_open" % (model, part, hinge), y + swing)
    return {"variants": variants}


def trapdoor(model):
    variants = {}
    for facing, east in FACINGS.items():
        y, state = east + 90, "facing=%s,half=%s,open=%s"
        variants[state % (facing, "bottom", "false")] = turned(model + "_bottom", y)
        variants[state % (facing, "top", "false")] = turned(model + "_top", y)
        variants[state % (facing, "bottom", "true")] = turned(model + "_open", y)
        variants[state % (facing, "top", "true")] = turned(model + "_open", y + 180, 180)
    return {"variants": variants}


def fence(model):
    sides = [{"apply": {**turned(model + "_side", y), "uvlock": True}, "when": {facing: "true"}}
             for facing, y in SHELF_FACINGS.items()]
    return {"multipart": [{"apply": {"model": model + "_post"}}] + sides}


def fence_gate(model):
    variants = {}
    for facing, east in FACINGS.items():
        for wall in ("false", "true"):
            for opened in ("false", "true"):
                kind = ("_wall" if wall == "true" else "") + ("_open" if opened == "true" else "")
                variants["facing=%s,in_wall=%s,open=%s" % (facing, wall, opened)] = {**turned(model + kind, east - 90), "uvlock": True}
    return {"variants": variants}


def shelf(model):
    parts = [{"apply": turned(model, y), "when": {"facing": facing}} for facing, y in SHELF_FACINGS.items()]

    def when(kind, *conditions):
        return [{"apply": turned(model + kind, y), "when": {"AND": [{"facing": facing}, *conditions]}}
                for facing, y in SHELF_FACINGS.items()]
    parts += when("_unpowered", {"powered": "false"})
    for part in ("unconnected", "left", "center", "right"):
        parts += when("_" + part, {"powered": "true"}, {"side_chain": part})
    return {"multipart": parts}


def pillar(model):
    return {"variants": {"axis=x": {"model": model, "x": 90, "y": 90}, "axis=y": {"model": model}, "axis=z": {"model": model, "x": 90}}}


def simple(model):
    return {"variants": {"": {"model": model}}}


def block_states(wood, ns):
    block = "%s:block/%s_" % (ns, wood)
    bare = "%s:block/stripped_%s_" % (ns, wood)
    states = {
        wood + "_planks": simple(block + "planks"), wood + "_wood": pillar(block + "wood"),
        "stripped_%s_log" % wood: pillar(bare + "log"), "stripped_%s_wood" % wood: pillar(bare + "wood"),
        wood + "_stairs": stairs(block + "stairs"), wood + "_fence": fence(block + "fence"),
        wood + "_slab": {"variants": {"type=bottom": {"model": block + "slab"}, "type=double": {"model": block + "planks"},
                                      "type=top": {"model": block + "slab_top"}}},
        wood + "_fence_gate": fence_gate(block + "fence_gate"), wood + "_door": door(block + "door"),
        wood + "_trapdoor": trapdoor(block + "trapdoor"),
    }
    for sign in ("sign", "hanging_sign"):
        states["%s_%s" % (wood, sign)] = states["%s_wall_%s" % (wood, sign)] = simple(block + sign)
    return states


def block_models(wood, ns):
    """Models that all versions share. Doors and trapdoors have holes, which older versions have to be told."""
    own, bare = "%s:block/%s_" % (ns, wood), "%s:block/stripped_%s_log" % (ns, wood)
    planks = own + "planks"

    def of(parent, **textures):
        return {"parent": "minecraft:block/" + parent, "textures": textures}

    def cut(parent, **textures):
        return {**of(parent, **textures), "render_type": "minecraft:cutout"}
    sides = {"bottom": planks, "side": planks, "top": planks}
    models = {
        "_planks": of("cube_all", all=planks), "_stairs": of("stairs", **sides),
        "_wood": of("cube_column", end=own + "log", side=own + "log"),
        "_stairs_inner": of("inner_stairs", **sides), "_stairs_outer": of("outer_stairs", **sides),
        "_slab": of("slab", **sides), "_slab_top": of("slab_top", **sides),
        "_fence_post": of("fence_post", texture=planks), "_fence_side": of("fence_side", texture=planks),
        "_fence_inventory": of("fence_inventory", texture=planks),
        "_sign": {"textures": {"particle": planks}}, "_hanging_sign": {"textures": {"particle": bare}},
    }
    for kind in ("", "_open", "_wall", "_wall_open"):
        models["_fence_gate" + kind] = of("template_fence_gate" + kind, texture=planks)
    for kind in ("bottom", "top", "open"):
        models["_trapdoor_" + kind] = cut("template_orientable_trapdoor_" + kind, texture=own + "trapdoor")
    for part in ("bottom", "top"):
        for hinge in ("left", "right"):
            for kind in ("", "_open"):
                name = "door_%s_%s%s" % (part, hinge, kind)
                models["_" + name] = cut(name, bottom=own + "door_bottom", top=own + "door_top")
    result = {wood + name: model for name, model in models.items()}
    result["stripped_%s_log" % wood] = of("cube_column", end=bare + "_top", side=bare)
    result["stripped_%s_wood" % wood] = of("cube_column", end=bare, side=bare)
    return result


# What each item looks like: the model of its block, or a flat picture.
ITEM_MODELS = {"planks": "block/%s_planks", "wood": "block/%s_wood", "stairs": "block/%s_stairs", "slab": "block/%s_slab",
               "fence": "block/%s_fence_inventory", "fence_gate": "block/%s_fence_gate", "trapdoor": "block/%s_trapdoor_bottom",
               "door": None, "sign": None, "hanging_sign": None, "boat": None, "chest_boat": None}


def item_models(wood, ns):
    """Item models by name, which 26.1's item definitions only name if they are flat."""
    models, shown = {}, {}
    for kind, block in ITEM_MODELS.items():
        name = "%s_%s" % (wood, kind)
        if block:
            shown[name] = "%s:%s" % (ns, block % wood)
            models[name] = {"parent": shown[name]}
        else:
            shown[name] = "%s:item/%s" % (ns, name)
            models[name] = {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (ns, name)}}
    for name in ("stripped_%s_log" % wood, "stripped_%s_wood" % wood):
        shown[name] = "%s:block/%s" % (ns, name)
        models[name] = {"parent": shown[name]}
    return models, {name: {"model": {"type": "minecraft:model", "model": model}} for name, model in shown.items()}


def shelf_models(wood, ns):
    textures = {"all": "%s:block/%s_shelf" % (ns, wood), "particle": "%s:block/stripped_%s_log" % (ns, wood)}
    return {"%s_shelf%s" % (wood, kind): {"parent": "minecraft:block/template_shelf_" + (kind[1:] or "body"), "textures": textures}
            for kind in ("", "_center", "_inventory", "_left", "_right", "_unconnected", "_unpowered")}


# What is made: how it is sorted, its group, its pattern, how many, and what has to be found first. S is a stripped log.
RECIPES = {
    "wood": ("building", "bark", ["LL", "LL"], 3, "has_log", "L"),
    "stairs": ("building", "wooden_stairs", ["P  ", "PP ", "PPP"], 4, "has_planks", "P"),
    "slab": ("building", "wooden_slab", ["PPP"], 6, "has_planks", "P"),
    "fence": ("misc", "wooden_fence", ["P/P", "P/P"], 3, "has_planks", "P"),
    "fence_gate": ("redstone", "wooden_fence_gate", ["/P/", "/P/"], 1, "has_planks", "P"),
    "door": ("redstone", "wooden_door", ["PP", "PP", "PP"], 3, "has_planks", "P"),
    "trapdoor": ("redstone", "wooden_trapdoor", ["PPP", "PPP"], 2, "has_planks", "P"),
    "sign": ("misc", "wooden_sign", ["PPP", "PPP", " / "], 3, "has_planks", "P"),
    "hanging_sign": ("misc", "hanging_sign", ["C C", "SSS", "SSS"], 6, "has_stripped_logs", "S"),
    "boat": ("misc", "boat", ["P P", "PPP"], 1, None, None),
}
SHELF_RECIPE = ("misc", "shelf", ["SSS", "   ", "SSS"], 6, "has_stripped_log", "S")
# The tabs of the recipe book's advancements.
FOLDERS = {"planks": "building_blocks", "wood": "building_blocks", "stripped_wood": "building_blocks", "stairs": "building_blocks",
           "slab": "building_blocks", "fence": "decorations", "sign": "decorations", "hanging_sign": "decorations", "shelf": "decorations",
           "fence_gate": "redstone", "door": "redstone", "trapdoor": "redstone", "boat": "transportation", "chest_boat": "transportation"}


def ingredient(item, version):
    if version == "26.1.2":
        return item
    return {"tag": item[1:]} if item.startswith("#") else {"item": item}


def result(item, count, version):
    return {"item" if version == "1.20.1" else "id": item, "count": count}


def shaped(pattern, key, made, count, version, category, group):
    used = [letter for letter in key if any(letter in row for row in pattern)]
    return {"type": "minecraft:crafting_shaped", "category": category, "group": group,
            "key": {letter: ingredient(key[letter], version) for letter in used}, "pattern": pattern,
            "result": result(made, count, version)}


def shapeless(ingredients, made, count, version, category, group):
    return {"type": "minecraft:crafting_shapeless", "category": category, "group": group,
            "ingredients": [ingredient(item, version) for item in ingredients], "result": result(made, count, version)}


def found(item, version):
    """The criterion that somebody holds an item, or one of a tag."""
    if version == "1.20.1":
        test = {"tag": item[1:]} if item.startswith("#") else {"items": [item]}
    else:
        test = {"items": item}
    return {"trigger": "minecraft:inventory_changed", "conditions": {"items": [test]}}


def unlock(recipe, name, criterion):
    """The advancement that shows a recipe in the book."""
    return {"parent": "minecraft:recipes/root", "criteria": {
        name: criterion, "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": recipe}}},
        "requirements": [["has_the_recipe", name]], "rewards": {"recipes": [recipe]}}


def crafting(wood, ns, version):
    """{name of the recipe: (recipe, the folder of its advancement, advancement)}"""
    own, logs = "%s:%s_" % (ns, wood), "#%s:%s_logs" % (ns, wood)
    key = {"P": own + "planks", "L": own + "log", "S": "%s:stripped_%s_log" % (ns, wood), "/": "minecraft:stick",
           "C": "minecraft:iron_chain" if version == "26.1.2" else "minecraft:chain"}
    made = {}

    def add(kind, recipe, name, criterion, item=None):
        item = item or own + kind
        made[item.split(":")[1]] = (recipe, FOLDERS[kind], unlock(item, name, criterion))
    add("planks", shapeless([logs], own + "planks", 4, version, "building", "planks"), "has_log", found(logs, version))
    bare = "%s:stripped_%s_wood" % (ns, wood)
    add("stripped_wood", shaped(["SS", "SS"], key, bare, 3, version, "building", "bark"), "has_log", found(key["S"], version), bare)
    recipes = {**RECIPES, "shelf": SHELF_RECIPE} if version == "26.1.2" else RECIPES
    for kind, (category, group, pattern, count, name, first) in recipes.items():
        criterion = found(key[first], version) if first else {"trigger": "minecraft:enter_block", "conditions": {"block": "minecraft:water"}}
        add(kind, shaped(pattern, key, own + kind, count, version, category, group), name or "in_water", criterion)
    add("chest_boat", shapeless(["minecraft:chest", own + "boat"], own + "chest_boat", 1, version, "misc", "chest_boat"),
        "has_boat", found("#minecraft:boats", version))
    return made


def loot(name, ns, kind=None):
    """What a block drops: itself, unless it is half of a door or two slabs."""
    entry, whole = {"type": "minecraft:item", "name": "%s:%s" % (ns, name)}, [{"condition": "minecraft:survives_explosion"}]
    state = {"condition": "minecraft:block_state_property", "block": "%s:%s" % (ns, name)}
    pool = {"bonus_rolls": 0.0, "entries": [entry], "rolls": 1.0}
    if kind == "door":
        entry["conditions"] = [{**state, "properties": {"half": "lower"}}]
    if kind == "slab":
        entry["functions"] = [{"function": "minecraft:set_count", "add": False, "count": 2.0,
                               "conditions": [{**state, "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
    else:
        pool["conditions"] = whole
    return {"type": "minecraft:block", "pools": [pool], "random_sequence": "%s:blocks/%s" % (ns, name)}


# The tags of each kind, for blocks and for items. The first word says which: b, i or both.
TAGS = {
    "planks": "bi:planks", "stairs": "bi:wooden_stairs", "slab": "bi:wooden_slabs", "fence": "bi:wooden_fences", "fence_gate": "bi:fence_gates",
    "door": "bi:wooden_doors", "trapdoor": "bi:wooden_trapdoors", "sign": "b:standing_signs i:signs", "wall_sign": "b:wall_signs",
    "hanging_sign": "b:ceiling_hanging_signs i:hanging_signs", "wall_hanging_sign": "b:wall_hanging_signs",
    "boat": "i:boats", "chest_boat": "i:chest_boats",
}


def names(wood, version):
    """Everything there is of a wood, but for its trees."""
    kinds = ["wood", *TAGS] + (["shelf"] if version == "26.1.2" else [])
    return ["stripped_%s_log" % wood, "stripped_%s_wood" % wood] + ["%s_%s" % (wood, kind) for kind in kinds]


def tags(version, kind):
    """{tag: values} for "block" or "item". Vanilla's tags for axes, fuel and other recipes contain these."""
    found_tags = {}

    def add(tag, value):
        found_tags.setdefault(tag, []).append(value)
    gates = "forge:fence_gates/wooden" if version == "1.20.1" else "c:fence_gates/wooden"
    for wood in WOODS:
        own = "wildycraft:" + wood
        for log in (own + "_log", own + "_wood", "wildycraft:stripped_%s_log" % wood, "wildycraft:stripped_%s_wood" % wood):
            add(own + "_logs", log)
        add("minecraft:logs", "#%s_logs" % own)
        if wood not in FIREPROOF:
            add("minecraft:logs_that_burn", "#%s_logs" % own)
        for name, places in TAGS.items():
            for where, tag in (place.split(":") for place in places.split()):
                if kind[0] in where:
                    add("minecraft:" + tag, "%s_%s" % (own, name))
        add(gates, own + "_fence_gate")
        if kind == "block":
            add("minecraft:overworld_natural_logs", own + "_log")
        if version != "1.20.1":
            add("c:stripped_logs", "wildycraft:stripped_%s_log" % wood)
            add("c:stripped_woods", "wildycraft:stripped_%s_wood" % wood)
        if version == "26.1.2":
            add("minecraft:wooden_shelves", own + "_shelf")
            add("c:natural_woods", own + "_wood")
        if kind == "item" and wood in FIREPROOF:
            for name in ["%s_log" % wood] + [name for name in names(wood, version) if "wall" not in name]:
                add("minecraft:non_flammable_wood", "wildycraft:" + name)
    for wood in ("oak", *altars(version)):
        add("wildycraft:wooden_prayer_altars", "wildycraft:%s_prayer_altar" % wood)
    return found_tags


def entity_tags(version):
    """Tags of the boats as entities, which there are none for in the oldest version."""
    boats = ["wildycraft:%s_boat" % wood for wood in WOODS]
    chests = ["wildycraft:%s_chest_boat" % wood for wood in WOODS]
    if version == "1.20.1":
        return {}
    return {"c:boats": boats + chests} if version == "1.21.1" else {"minecraft:boat": boats, "c:boats": chests}


def altars(version):
    """The woods with an altar of their own besides oak, whose files are not made here."""
    return VANILLA + (VANILLA_NEW if version == "26.1.2" else ()) + WOODS


def altar_model(wood):
    """The oak altar in another wood: its panels are planks, its light trim is stripped wood, and its dark frame is a darker picture of the planks."""
    trim = "wildycraft:block/stripped_%s_log" % wood if wood in WOODS else "minecraft:block/" + STRIPPED.get(wood, "stripped_%s_log" % wood)
    planks = "%s:block/%s_planks" % ("wildycraft" if wood in WOODS else "minecraft", wood)
    return {"parent": "wildycraft:block/oak_prayer_altar", "textures": {"stone": planks, "trim": trim, "edge": "wildycraft:block/%s_prayer_altar" % wood}}


def altar_recipe(wood, version):
    key = {"G": "minecraft:gold_ingot", "B": "minecraft:bone_block", "C": "minecraft:white_wool",
           "S": ("wildycraft:%s_planks" if wood in WOODS else "minecraft:%s_planks") % wood}
    return shaped(["GCG", "SBS", "SSS"], key, "wildycraft:%s_prayer_altar" % wood, 1, version, "misc", "wooden_prayer_altar")


def set_files(wood, ns, shared, versioned):
    """All files of one wood but tags, by path."""
    files, assets, old = {}, "/assets/%s/" % ns, versioned % "1.20.1"
    new = versioned % "26.1.2"
    for name, value in block_states(wood, ns).items():
        files[shared + assets + "blockstates/%s.json" % name] = value
    for name, value in block_models(wood, ns).items():
        files[shared + assets + "models/block/%s.json" % name] = value
    models, shown = item_models(wood, ns)
    for name, value in models.items():
        files[shared + assets + "models/item/%s.json" % name] = value
        files[shared + assets + "items/%s.json" % name] = shown[name]
    files[new + assets + "blockstates/%s_shelf.json" % wood] = shelf("%s:block/%s_shelf" % (ns, wood))
    for name, value in shelf_models(wood, ns).items():
        files[new + assets + "models/block/%s.json" % name] = value
    files[new + assets + "items/%s_shelf.json" % wood] = {
        "model": {"type": "minecraft:model", "model": "%s:block/%s_shelf_inventory" % (ns, wood)}}
    for version in VERSIONS:
        s, data = "s" if version == "1.20.1" else "", versioned % version + "/data/%s/" % ns
        for name, (recipe, folder, advancement) in crafting(wood, ns, version).items():
            files[data + "recipe%s/%s.json" % (s, name)] = recipe
            files[data + "advancement%s/recipes/%s/%s.json" % (s, folder, name)] = advancement
    for name in names(wood, "26.1.2"):
        if "wall" in name or name.endswith("boat"):
            continue
        table = loot(name, ns, name.rsplit("_", 1)[1])
        if not name.endswith("shelf"):
            files[old + "/data/%s/loot_tables/blocks/%s.json" % (ns, name)] = table
        place = new if name.endswith("shelf") else shared
        files[place + "/data/%s/loot_table/blocks/%s.json" % (ns, name)] = table
    return files


def altar_files(shared, versioned):
    files = {}
    for wood in altars("26.1.2"):
        name = wood + "_prayer_altar"
        place = versioned % "26.1.2" if wood in VANILLA_NEW else shared
        assets, model = place + "/assets/wildycraft/", "wildycraft:block/" + name
        files[assets + "blockstates/%s.json" % name] = {"variants": {
            "facing=" + facing: turned(model, y) for facing, y in SHELF_FACINGS.items()}}
        files[assets + "models/block/%s.json" % name] = altar_model(wood)
        files[assets + "models/item/%s.json" % name] = {"parent": model}
        files[assets + "items/%s.json" % name] = {"model": {"type": "minecraft:model", "model": model}}
        files[place + "/data/wildycraft/loot_table/blocks/%s.json" % name] = loot(name, "wildycraft")
        if wood not in VANILLA_NEW:
            files[versioned % "1.20.1" + "/data/wildycraft/loot_tables/blocks/%s.json" % name] = loot(name, "wildycraft")
    for version in VERSIONS:
        s, data = "s" if version == "1.20.1" else "", versioned % version + "/data/wildycraft/"
        for wood in altars(version):
            name = wood + "_prayer_altar"
            files[data + "recipe%s/%s.json" % (s, name)] = altar_recipe(wood, version)
            files[data + "advancement%s/recipes/misc/%s.json" % (s, name)] = unlock(
                "wildycraft:" + name, "has_item", found("minecraft:bone_block", version))
        # Planks that no other altar is made of make the oak one. Its Java class, OtherPlanksAltarRecipe, has the pattern.
        files[data + "recipe%s/prayer_altar_of_other_planks.json" % s] = {"type": "wildycraft:prayer_altar_of_other_planks", "category": "misc"}
    return files


def strippables():
    return {"wildycraft:%s_%s" % (wood, kind): {"stripped_block": "wildycraft:stripped_%s_%s" % (wood, kind)}
            for wood in WOODS for kind in ("log", "wood")}


def files(shared, versioned):
    result = altar_files(shared, versioned)
    for wood in WOODS:
        result.update(set_files(wood, "wildycraft", shared, versioned))
    return result
