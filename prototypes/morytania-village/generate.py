#!/usr/bin/env python3
"""Writes the sample as a list of blocks and cameras: generate.py folder [a] [b]. See README.md.

It stops at any wood but willow, at a block that 26.1.2 or 1.20.1 does not have, at blocks that hang on nothing, at a building that is larger than
its ground, at something on the waystone's place, and at places in a building that a player does not get to or out of.
"""
import shutil
import sys
from pathlib import Path

import blocks
from common import Village, known_blocks

# The checks of ways through a building are those of the desert village.
sys.path.append(str(Path(__file__).resolve().parents[1] / "desert-village"))

MOBS = (
    # x, height, z, yaw
    (-5.5, 1, 3.5, -60), (2.5, 1, 9.5, 150), (6.5, 1, -7.5, 70), (8.5, 1, 12.5, 100), (-9.5, 7, -10.5, 10), (-5.5, 3, -18.0, 0),
)


def sample(style):
    """The sample with the walls of a style of buildings.py."""
    import buildings
    from ground import Ground
    buildings.STYLE = style
    v = Village(style)
    v.place("tavern", buildings.tavern())
    v.place("shop", buildings.shop())
    ground = Ground(v)
    ground.lay()
    ground.props()
    ground.prune()
    for x, y, z, yaw in MOBS:
        v.mobs.append(("villager", x, y, z, yaw, "VillagerData:{type:swamp,profession:none,level:1}"))
    return v


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    shutil.rmtree(out / "assets", ignore_errors=True)
    blocks.make(out / "assets")
    known, wrong = known_blocks(), []
    for style in sys.argv[2:] or ["b"]:
        wrong += ["%s: %s" % (style, w) for w in sample(style).write(out / (style + ".txt"), known)]
    if wrong:
        sys.exit("\n".join(wrong))


if __name__ == "__main__":
    main()
