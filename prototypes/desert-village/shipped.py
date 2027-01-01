#!/usr/bin/env python3
"""Prints the blocks of the village's buildings as tools/gielinor/desert_village.py ships them, for generate.py: {name: [[x, y, z, block], ...]}.

It runs by itself, as both folders have a module `blocks`."""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools/gielinor"))
import desert_village  # noqa: E402

NOT_THERE = ("minecraft:air", "minecraft:structure_void")


def main():
    made = {}
    for name, (cells, jigsaws, _, _, _) in desert_village.pieces().items():
        folder, name = name.split("/")
        if folder in ("streets", "terminators"):
            continue
        # What a jigsaw block leaves behind.
        final = {**cells, **{pos: data["final_state"] for pos, (_, data) in jigsaws.items()}}
        made[name] = [[*pos, block] for pos, block in final.items() if block not in NOT_THERE]
    print(json.dumps(made))


if __name__ == "__main__":
    main()
