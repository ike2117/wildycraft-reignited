"""Reads four pieces of vanilla's desert village from Loom's copy of the game, to stand on the same ground as the designs.

Nothing of them is kept in the repository: the templates are Mojang's, and are only read when the pictures are taken.
"""
import gzip
import re
import struct
import zipfile

from common import CACHE, Blocks, turned

JAR = CACHE / "26.1.2/minecraft-merged.jar"
FORMATS = {1: "b", 2: "h", 3: "i", 4: "q", 5: "f", 6: "d"}
GROUND = ("sand", "sandstone", "sandstone", "sandstone", "smooth_sandstone_stairs[facing=north]")
WOOD = None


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
        reader = Reader(gzip.decompress(jar.read("data/minecraft/structure/village/desert/%s.nbt" % name)))
    reader.number("b")
    reader.text()
    return reader.tag(10)


def piece(name, turns):
    """A template around its own middle, turned until its front is south."""
    b, read = Blocks(1), template(name)
    mx, mz = read["size"][0] // 2, read["size"][2] // 2
    for each in read["blocks"]:
        state = read["palette"][each["state"]]
        kind, props = state["Name"][10:], dict(state.get("Properties", {}))
        if kind == "jigsaw":
            last = each["nbt"]["final_state"][10:]
            kind, props = last.split("[")[0], dict(p.split("=") for p in re.findall(r"\w+=\w+", last))
        if kind in ("air", "structure_void"):
            continue
        x, y, z = each["pos"][0] - mx, each["pos"][1], each["pos"][2] - mz
        block = kind + ("[%s]" % ",".join("%s=%s" % p for p in sorted(props.items())) if props else "")
        for _ in range(turns):
            x, z, block = -z, x, turned(block)
        b.set(x, y, z, block)
    return b


# Their fronts are in the west, and three quarter turns to the right bring that to the south.
BUILDINGS = {"square": lambda: piece("town_centers/desert_meeting_point_1", 0), "sanctuary": lambda: piece("houses/desert_temple_1", 3),
             "house_trade": lambda: piece("houses/desert_medium_house_1", 3), "house_small": lambda: piece("houses/desert_small_house_1", 3)}


def track(b, x, z):
    return "smooth_sandstone"


def lamp():
    return {}
