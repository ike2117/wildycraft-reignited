"""The stone that Forinthry Cinder is smelted into, and what is made of that: block states, models, loot, recipes and tags.

The Java class ForinthryStone registers the same blocks. Shapes, recipes and drops are like those of vanilla's stones. Textures
are not made here. Nothing here is part of the terrain.
"""
import woods

NS = "wildycraft"
CINDER, STONE, BRICKS = "forinthry_cinder", "forinthry_stone", "forinthry_bricks"
# Each block with the texture that it is cut from.
SHAPES = {"stairs": {"forinthry_stone_stairs": STONE, "forinthry_brick_stairs": BRICKS},
          "slab": {"forinthry_stone_slab": STONE, "forinthry_brick_slab": BRICKS},
          "wall": {"forinthry_stone_wall": STONE, "forinthry_brick_wall": BRICKS}}
CUBES = (STONE, BRICKS, "cracked_forinthry_bricks", "chiseled_forinthry_stone")
PILLAR = "forinthry_pillar"
# Cubes with embers that are drawn at full brightness, but give no light.
SMOULDERING = ("smouldering_forinthry_bricks", "smouldering_chiseled_forinthry_stone")
CUT = {name: (kind, of) for kind, names in SHAPES.items() for name, of in names.items()}
BLOCKS = (*CUBES, PILLAR, *SMOULDERING, *CUT)

# What a crafting table makes: its pattern, what of, and how many. M is magma, which lies in the Wilderness as well.
CRAFTED = {
    BRICKS: (["SS", "SS"], STONE, 4),
    PILLAR: (["S", "S"], STONE, 2),
    "chiseled_forinthry_stone": (["S", "S"], "forinthry_stone_slab", 1),
    "smouldering_forinthry_bricks": (["SSS", "SMS", "SSS"], BRICKS, 8),
    "smouldering_chiseled_forinthry_stone": ([" S ", "SMS", " S "], "chiseled_forinthry_stone", 4),
    **{name: (pattern, of, count) for kind, pattern, count in (
        ("stairs", ["S  ", "SS ", "SSS"], 4), ("slab", ["SSS"], 6), ("wall", ["SSS", "SSS"], 6)) for name, of in SHAPES[kind].items()},
}
SMELTED = {STONE: CINDER, "cracked_forinthry_bricks": BRICKS}
# What a stonecutter makes of a block. Cinder has to be smelted first, and embers need magma.
CARVED = {STONE: [*SHAPES["stairs"], *SHAPES["slab"], *SHAPES["wall"], BRICKS, PILLAR, "chiseled_forinthry_stone"],
          BRICKS: [*(name for name, (_, of) in CUT.items() if of == BRICKS), "chiseled_forinthry_stone"]}


def own(name):
    return "%s:%s" % (NS, name)


def texture(name):
    return "%s:block/%s" % (NS, name)


def wall(model):
    """A post, and a low or a tall side to each neighbour."""
    parts = [{"apply": {"model": model + "_post"}, "when": {"up": "true"}}]
    for height, kind in (("low", "_side"), ("tall", "_side_tall")):
        parts += [{"apply": {**woods.turned(model + kind, y), "uvlock": True}, "when": {facing: height}}
                  for facing, y in woods.SHELF_FACINGS.items()]
    return {"multipart": parts}


def state(name):
    kind, of = CUT.get(name, (None, None))
    model = texture(name)
    if kind == "stairs":
        return woods.stairs(model)
    if kind == "slab":
        return {"variants": {"type=bottom": {"model": model}, "type=double": {"model": texture(of)}, "type=top": {"model": model + "_top"}}}
    if kind == "wall":
        return wall(model)
    return woods.pillar(model) if name == PILLAR else woods.simple(model)


def models(name):
    """Block models by name, but those with embers, which differ between versions."""
    def parent(kind, **textures):
        return {"parent": "minecraft:block/" + kind, "textures": textures}
    kind, of = CUT.get(name, (None, None))
    if kind == "wall":
        return {name + part: parent(shape, wall=texture(of)) for part, shape in (
            ("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"),
            ("_inventory", "wall_inventory"))}
    if kind:
        sides = {side: texture(of) for side in ("bottom", "side", "top")}
        shapes = {"stairs": (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")),
                  "slab": (("", "slab"), ("_top", "slab_top"))}[kind]
        return {name + part: parent(shape, **sides) for part, shape in shapes}
    if name == PILLAR:
        return {name: parent("cube_column", end=texture(name + "_top"), side=texture(name))}
    return {name: parent("cube_all", all=texture(name))}


def smelting(of, made, version):
    return {"type": "minecraft:smelting", "category": "blocks", "cookingtime": 200, "experience": 0.1,
            "ingredient": woods.ingredient(own(of), version), "result": own(made) if version == "1.20.1" else {"id": own(made)}}


def stonecutting(of, made, version):
    count = 2 if made in SHAPES["slab"] else 1
    recipe = {"type": "minecraft:stonecutting", "ingredient": woods.ingredient(own(of), version)}
    if version == "1.20.1":
        return {**recipe, "result": own(made), "count": count}
    return {**recipe, "result": woods.result(own(made), count, version)}


def recipes(version):
    """{name of the recipe: (recipe, what it makes, what has to be found first)}. No two ways to the same block share a name."""
    result = {}
    for made, of in SMELTED.items():
        result[made] = (smelting(of, made, version), made, of)
    for made, (pattern, of, count) in CRAFTED.items():
        kind = "misc" if made in SHAPES["wall"] else "building"
        recipe = woods.shaped(pattern, {"S": own(of), "M": "minecraft:magma_block"}, own(made), count, version, kind, "")
        del recipe["group"]
        result[made] = (recipe, made, of)
    for of, every in CARVED.items():
        for made in every:
            result["%s_from_%s_stonecutting" % (made, of)] = (stonecutting(of, made, version), made, of)
    return result


def tags():
    """Only tags of shapes, for blocks and for items. That for pickaxes is written by hand, as it has all of the mod's blocks.

    These blocks are left out of vanilla's and the loaders' tags for plain stone, so that no recipe or machine takes them for it.
    """
    return {"minecraft:%s" % (kind if kind == "stairs" else kind + "s"): [own(name) for name in names] for kind, names in SHAPES.items()}


def files(shared, versioned, glowing):
    """Every file but tags, by path. glowing(texture, version) is a cube with an unlit layer."""
    result, assets = {}, shared + "/assets/%s/" % NS
    for name in BLOCKS:
        result[assets + "blockstates/%s.json" % name] = state(name)
        shown = texture(name) + ("_inventory" if name in SHAPES["wall"] else "")
        result[assets + "models/item/%s.json" % name] = {"parent": shown}
        result[assets + "items/%s.json" % name] = {"model": {"type": "minecraft:model", "model": shown}}
        if name in SMOULDERING:
            for version in woods.VERSIONS:
                result[versioned % version + "/assets/%s/models/block/%s.json" % (NS, name)] = glowing(texture(name), version)
        else:
            result.update({assets + "models/block/%s.json" % each: model for each, model in models(name).items()})
        table = woods.loot(name, NS, CUT.get(name, (None,))[0])
        result[shared + "/data/%s/loot_table/blocks/%s.json" % (NS, name)] = table
        result[versioned % "1.20.1" + "/data/%s/loot_tables/blocks/%s.json" % (NS, name)] = table
    for version in woods.VERSIONS:
        s, data = "s" if version == "1.20.1" else "", versioned % version + "/data/%s/" % NS
        for name, (recipe, made, of) in recipes(version).items():
            folder = "decorations" if made in SHAPES["wall"] else "building_blocks"
            result[data + "recipe%s/%s.json" % (s, name)] = recipe
            result[data + "advancement%s/recipes/%s/%s.json" % (s, folder, name)] = woods.unlock(
                own(name), "has_" + of, woods.found(own(of), version))
    return result
