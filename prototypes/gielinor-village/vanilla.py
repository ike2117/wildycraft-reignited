"""Reads the houses of vanilla's plains villages from Loom's copy of the game, and rebuilds them in the materials of Misthalin.

Nothing of them is kept in the repository: the templates are Mojang's, and are only read when the pictures are taken.
"""
import gzip
import re
import struct
import zipfile

from common import CACHE, Blocks, full, turned

JAR = CACHE / "26.1.2/minecraft-merged.jar"
FORMATS = {1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}
WOOD = {"oak_log": "yew_log", "stripped_oak_log": "stripped_yew_log", "oak_planks": "willow_planks", "oak_stairs": "yew_stairs", "oak_slab": "yew_slab",
        "oak_fence": "willow_fence", "oak_fence_gate": "willow_fence_gate", "oak_door": "yew_door", "oak_trapdoor": "willow_trapdoor",
        "cobblestone_stairs": "stone_brick_stairs", "cobblestone_slab": "stone_brick_slab", "cobblestone_wall": "stone_brick_wall",
        "white_terracotta": "calcite", "oak_pressure_plate": "yew_slab"}


class Reader:
    def __init__(self, data):
        self.data, self.at = data, 0

    def number(self, kind):
        value = struct.unpack_from(">" + kind, self.data, self.at)[0]
        self.at += struct.calcsize(">" + kind)
        return value

    def text(self):
        size = self.number("H")
        self.at += size
        return self.data[self.at - size:self.at].decode()

    def tag(self, kind):
        if kind in FORMATS:
            return self.number(FORMATS[kind])
        if kind == 8:
            return self.text()
        if kind == 9:
            of, size = self.number("b"), self.number("i")
            return [self.tag(of) for _ in range(size)]
        if kind == 10:
            found = {}
            while (of := self.number("b")) != 0:
                name = self.text()
                found[name] = self.tag(of)
            return found
        return [self.number({7: "b", 11: "i", 12: "q"}[kind]) for _ in range(self.number("i"))]


def template(name):
    with zipfile.ZipFile(JAR) as jar:
        reader = Reader(gzip.decompress(jar.read("data/minecraft/structure/village/plains/%s.nbt" % name)))
    reader.number("b")
    reader.text()
    return reader.tag(10)


def house(name, seed, shift, turns=3, tiles_from=99, tiles="yew"):
    """A vanilla house in our materials, turned until its front is south. Most of the templates have it in the west.
    shift: which of its blocks becomes the middle. Planks from `tiles_from` up are its roof, and take its tiles."""
    b, read = Blocks(seed), template("houses/" + name)
    for each in read["blocks"]:
        state = read["palette"][each["state"]]
        kind, props = state["Name"][10:], dict(state.get("Properties", {}))
        if kind == "jigsaw":
            last = each["nbt"]["final_state"][10:]
            kind = last.split("[")[0]
            props = dict(p.split("=") for p in re.findall(r"\w+=\w+", last))
        if kind in ("air", "structure_void"):
            continue
        x, y, z = each["pos"][0] - shift[0], each["pos"][1] - shift[1], each["pos"][2] - shift[2]
        if y < 0 or kind in ("dirt", "grass_block") and y <= 0:
            continue
        for left_over in ("shape", "waterlogged", "powered", "occupied", "open" if "door" not in kind else "", "has_book") + (("north", "south", "east", "west", "up") if kind != "vine" else ()):
            props.pop(left_over, None)
        kind = full(tiles) if kind == "oak_planks" and y >= tiles_from else tiles + "_stairs" if kind == "oak_stairs" and y >= 3 else WOOD.get(kind, kind)
        block = kind + ("[%s]" % ",".join("%s=%s" % p for p in sorted(props.items())) if props else "")
        for _ in range(turns):
            x, z, block = -z, x, turned(block)
        b.set(x, y, z, {"cobblestone": b.stone, "dirt_path": b.track}.get(kind, block))
    return b
