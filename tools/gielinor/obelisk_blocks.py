"""The five blocks that the Wilderness's obelisk is made of: block states, models, items and loot.

The Java class ObeliskBlocks registers them, and obelisk_textures.py paints them. Each is complete alone, to build with. They have no recipes,
and drop nothing whatever breaks them: a loot table without pools says so, and a data pack can change it. What shines is a layer of the model at
full brightness, for which each version has its own word, so those models are written once for each.
"""
TEXTURE = "wildycraft:block/obelisk_"
WALLS = ("north", "south", "west", "east")
ENDS = ("down", "up")
# Which face of a box lies on which side of the block, where one beside it can hide it.
OUTER = {"down": (1, 0), "up": (1, 16), "north": (2, 0), "south": (2, 16), "west": (0, 0), "east": (0, 16)}


def box(low, high, walls, ends=None, **more):
    """A box with one texture around it and one on its ends. The place of the box says which part of them it shows, as no uv is given."""
    faces = {}
    for side in WALLS + ENDS:
        texture = ends if side in ENDS else walls
        if texture:
            axis, edge = OUTER[side]
            touches = (low if edge == 0 else high)[axis] == edge
            faces[side] = {"texture": texture, **({"cullface": side} if touches else {})}
    return {"from": list(low), "to": list(high), "faces": faces, **more}


def shining(unlit):
    return {"shade": False, **unlit}


def cube(name, unlit, ends):
    """A whole block and the light in it. ends: whether it has another picture above and below."""
    end = "_top" if ends else ""
    low, high = (0, 0, 0), (16, 16, 16)
    names = {"side": name, "side_glow": name + "_glow", **({"end": name + end, "end_glow": name + end + "_glow"} if ends else {})}
    return names, [box(low, high, "#side", "#end" if ends else "#side"),
                   box(low, high, "#side_glow", "#end_glow" if ends else "#side_glow", **shining(unlit))]


def lantern(unlit):
    """A foot, four posts, a roof and a cube of violet light between them."""
    plates = [box((0, y, 0), (16, y + 3, 16), "#side", "#plate") for y in (0, 13)]
    posts = [box((x, 3, z), (x + 2, 13, z + 2), "#side") for x in (1, 13) for z in (1, 13)]
    return ({"side": "lantern", "plate": "plate", "core": "lantern_core"},
            [*plates, *posts, box((3, 3, 3), (13, 13, 13), "#core", **shining(unlit))])


def capstone(_):
    """A stepped point for a post or a pillar. Nothing can be seen between its steps."""
    steps = [box((inset, low, inset), (16 - inset, high, 16 - inset), "#side", "#top") for low, high, inset in ((0, 6, 0), (6, 11, 3), (11, 16, 5))]
    steps[0]["faces"]["down"]["texture"] = "#plate"
    for step in steps[1:]:
        del step["faces"]["down"]
    return {"side": "capstone", "top": "capstone_top", "plate": "plate"}, steps


# How each looks. Java has their light, and the boxes that one bumps into.
LIT = {
    "obelisk_eye_runestone": lambda unlit: cube("eye_runestone", unlit, True),
    "obelisk_trident_runestone": lambda unlit: cube("trident_runestone", unlit, True),
    "obelisk_inlay_tile": lambda unlit: cube("inlay_tile", unlit, False),
    "obelisk_lantern": lantern,
}
BLOCKS = {**LIT, "obelisk_capstone": capstone}


def model(name, unlit=None):
    """unlit: the words of a version for a layer at full brightness."""
    textures, elements = BLOCKS[name](unlit or {})
    return {"parent": "minecraft:block/block", **({"render_type": "minecraft:cutout_mipped"} if name in LIT else {}),
            "textures": {"particle": "wildycraft:block/forinthry_stone", **{key: TEXTURE + picture for key, picture in textures.items()}},
            "elements": elements}


def files(shared, versioned, unlit):
    """Every file by path. unlit: the words for a layer at full brightness by version."""
    result = {}
    assets = "/assets/wildycraft/"
    for name in BLOCKS:
        own = "wildycraft:block/" + name
        path = "models/block/%s.json" % name
        if name in LIT:
            for version, words in unlit.items():
                result[versioned % version + assets + path] = model(name, words)
        else:
            result[shared + assets + path] = model(name)
        result[shared + assets + "blockstates/%s.json" % name] = {"variants": {"": {"model": own}}}
        # What an item looks like before 26.1 and since.
        result[shared + assets + "models/item/%s.json" % name] = {"parent": own}
        result[shared + assets + "items/%s.json" % name] = {"model": {"type": "minecraft:model", "model": own}}
        nothing = {"type": "minecraft:block", "random_sequence": "wildycraft:blocks/" + name}
        result[shared + "/data/wildycraft/loot_table/blocks/%s.json" % name] = nothing
        result[versioned % "1.20.1" + "/data/wildycraft/loot_tables/blocks/%s.json" % name] = nothing
    return result
