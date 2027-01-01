#!/usr/bin/env python3
"""Writes the designs, vanilla's village and the sheet of the new block as lists of blocks and cameras: generate.py folder [name ...]. See README.md.

It stops at a second wood in a village, at a building without that wood, at a block that 26.1.2 or 1.20.1 does not have, at blocks that hang on
nothing, at a building that is larger than its ground, and at places in one that a player does not get to or out of.
"""
import importlib
import math
import shutil
import sys
from pathlib import Path

import blocks
import full
from common import DAY, SHOTS, Blocks, Village, known_blocks, star

MODULES = {"a": "option_a", "b": "option_b", "c": "option_c", "vanilla": "vanilla_ref"}
# The first design again with each of the great domes of round 3. Only made when they are named.
DOMES = {"aa": "a", "ab": "b", "ac": "c"}

MOBS = (
    # type, x, z, height, pad whose floor it stands on or "-" for the ground, yaw, profession
    ("villager", -3.4, -3.8, 1, "square", -130, "mason"),
    ("villager", 4.6, 3.4, 1, "square", 60, "shepherd"),
    ("villager", 1.2, 15.5, 1, "-", 150, "armorer"),
    ("villager", -1.0, 24.4, 1, "-", -140, "cartographer"),
    ("iron_golem", -5.5, 0.8, 1, "square", -60, None),
    ("camel", -11.5, -6.5, 1, "-", -40, None),
)


def lane(v, name, points, wide, track, drawn):
    """Lays a trodden way through points and around what is built. The preview grades it: all of its cells with the same place along it get
    one height, and where that changes it lays a step across."""
    ax, az, bx, bz = points[0] + points[-1]
    axis = "x" if abs(bx - ax) > abs(bz - az) else "z"
    built = [v.plan[p][0] for p in v.pads]
    for (ax, az), (bx, bz) in zip(points, points[1:]):
        steps = int(max(abs(bx - ax), abs(bz - az)) * 2)
        for i in range(steps + 1):
            cx, cz = ax + (bx - ax) * i / steps, az + (bz - az) * i / steps
            for x in range(math.floor(cx - 3), math.ceil(cx + 3) + 1):
                for z in range(math.floor(cz - 3), math.ceil(cz + 3) + 1):
                    if (x, z) in v.trail or any(p[0] <= x <= p[2] and p[1] <= z <= p[3] for p in built):
                        continue
                    if math.hypot(x - cx, z - cz) <= wide:
                        v.trail[(x, z)] = (track(drawn, x, z), (name, axis, x if axis == "x" else z))


def village(name):
    option = importlib.import_module(MODULES["a" if name in DOMES else name])
    if hasattr(option, "DOME"):
        option.DOME = DOMES.get(name)
    v = Village(name, option.WOOD, option.GROUND)
    plain = name == "vanilla"
    for pad, make in option.BUILDINGS.items():
        v.place(pad, make(), not plain)
    b = Blocks(3)
    lane(v, "south", [(0, 9), (0.4, 18), (-0.6, 27), (0.6, 36), (0, 46)], 1.9, option.track, b)
    lane(v, "east", [(9, 0), (16, -0.6), (24, 0.6), (30, 0)], 1.7, option.track, b)
    lane(v, "west", [(-9, 0), (-15, 0.6), (-22, -0.6), (-28, 0)], 1.7, option.track, b)
    lane(v, "merchant", [(2, 19), (6, 19)], 1.2, option.track, b)
    lane(v, "court", [(-2, 19), (-6, 19)], 1.2, option.track, b)
    if not plain:
        for x, z in ((10, 10), (-5, 37), (4, 41), (11, 3), (-12, -3), (16, -3), (-5, 26)):
            v.props.append(((x, z), option.lamp()))
        for (x, z), blocks_ in (PROPS | getattr(option, "TREES", {})).items():
            v.props.append(((x, z), blocks_))
    for kind, x, z, up, pad, yaw, job in MOBS:
        v.mobs.append((kind, x, z, up, pad, yaw, "VillagerData:{type:desert,profession:%s,level:3}" % job if job else ""))
    if not plain:
        x, z, up = getattr(option, "MONK", (2.6, -28.0, 1))
        v.mobs.append(("villager", x, z, up, "sanctuary", 30, "VillagerData:{type:desert,profession:none,level:1}"))
    moved = getattr(option, "SHOTS", {})
    for shot in SHOTS + getattr(option, "MORE", ()):
        if plain and shot[0][0] not in "124":
            continue
        eye, target = moved.get(shot[0], shot[2:4])
        v.shots.append((shot[0], shot[1], eye, target, shot[4], shot[5]))
        for i in range(5):
            part = i / 6
            v.views.append((round(eye[0] + (target[0] - eye[0]) * part), round(eye[2] + (target[2] - eye[2]) * part), 7))
    return v


PROPS = {
    (12, 8): {(0, 1, 0): "hay_block[axis=y]", (-1, 1, 0): "hay_block[axis=x]", (0, 2, 0): "hay_block[axis=x]"},
    (12, -4): {(0, 1, 0): "barrel[facing=up]", (1, 1, 0): "decorated_pot[facing=south]", (0, 1, -1): "barrel[facing=south]"},
    (13, 4): {(0, 1, 0): "hay_block[axis=y]", (1, 1, 0): "water_cauldron[level=3]"},
    (-5, 28): {(0, 1, 0): "decorated_pot[facing=west]", (0, 1, 1): "barrel[facing=up]"},
}


def alone():
    """The new block both ways in front, and behind it openings of one and two by two in the walls of the three designs."""
    v = Village("blocks", None, ("sand", "sandstone", "sandstone", "sandstone", "smooth_sandstone_stairs[facing=north]"))
    b = Blocks(9)
    b.fill((-9, 9), 0, (-5, 6), "smooth_sandstone")
    for x, block in ((-2, star()), (2, star("z"))):
        b.set(x, 1, 3, block)
    for x, wall in ((-6, b.sandstone), (0, b.mud), (6, lambda x, y, z: "smooth_quartz" if y > 1 else "cut_sandstone")):
        b.fill((x - 2, x + 2), (1, 4), -2, wall)
        b.set(x - 1, 2, -2, star())
        b.fill((x, x + 1), (2, 3), -2, star())
    v.pads["square"] = b.blocks
    v.shots = [("1_alone", "square", (0.5, 3.9, 9.6), (0.5, 2.0, 0), 50, DAY)]
    v.views = [(0, 5, 11), (0, 12, 8)]
    return v


def main():
    out = Path(sys.argv[1])
    wanted = sys.argv[2:] or list(MODULES) + ["blocks"]
    out.mkdir(parents=True, exist_ok=True)
    shutil.rmtree(out / "assets", ignore_errors=True)
    blocks.make(out / "assets")
    known, wrong = known_blocks(), []
    for name in wanted:
        v = alone() if name == "blocks" else full.village(lane, name) if name in full.AWNINGS else village(name)
        wrong += v.write(out / (v.name + ".txt"), known)
    if wrong:
        sys.exit("\n".join(wrong))


if __name__ == "__main__":
    main()
