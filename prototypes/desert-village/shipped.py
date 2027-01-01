#!/usr/bin/env python3
"""Prints the blocks of the village's buildings as tools/gielinor/desert_village.py ships them, for generate.py: {name: [[x, y, z, block], ...]}.

It runs by itself, as both folders have a module `blocks`."""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools/gielinor"))
import desert_drawing  # noqa: E402
import desert_village  # noqa: E402

NOT_THERE = ("minecraft:air", "minecraft:structure_void")
# The patterns of banners have other names since 1.20.5.
NEW = {"mr": "rhombus", "bo": "border", "bts": "triangles_bottom"}


def painted(block, cloth):
    """A banner with its patterns, as in a command."""
    name = block.split("[")[0].split(":")[1]
    patterns = cloth.get(name.removesuffix("_wall_banner")) if name.endswith("_wall_banner") else None
    return block + "{patterns:[%s]}" % ",".join('{pattern:"minecraft:%s",color:"%s"}' % (NEW[kind], dye) for kind, dye in patterns) if patterns else block


def main():
    if sys.argv[1:]:
        desert_drawing.AWNING = sys.argv[1]
    made = {}
    for name, (cells, jigsaws, _, _, _) in desert_village.pieces().items():
        if name.startswith(desert_village.ABANDONED.variant):
            continue
        folder, name = name.split("/")
        if folder in ("streets", "terminators"):
            continue
        # What a jigsaw block leaves behind.
        final = {**cells, **{pos: data["final_state"] for pos, (_, data) in jigsaws.items()}}
        made[name] = [[*pos, painted(block, desert_village.cloth(folder + "/" + name))] for pos, block in final.items() if block not in NOT_THERE]
    print(json.dumps(made))


if __name__ == "__main__":
    main()
