#!/usr/bin/env python3
"""Writes both villages and the sheet of new blocks as lists of blocks and cameras: generate.py folder. See README.md.

It stops at a block that 26.1.2 or 1.20.1 does not have, at blocks that hang on nothing, at a building that is larger than its ground,
and at places in one that a player does not get to or out of.
"""
import math
import random
import shutil
import sys
from pathlib import Path

import blocks
import custom
import mixed
from common import DAY, PADS, SHOTS, Blocks, Village, known_blocks, star, timber

VILLAGERS = (
    # type, x, z, height, pad whose floor it stands on or "-" for the ground, yaw, profession
    ("villager", 3.4, -9.5, 1, "church", 20, "cleric"),
    ("villager", 19.5, -7.2, 1, "smithy", 30, "weaponsmith"),
    ("villager", -4.4, -3.6, 1, "square", -30, "farmer"),
    ("villager", 4.6, 3.6, 1, "square", 60, "fletcher"),
    ("villager", 1.6, 16.5, 1, "-", 150, "shepherd"),
    ("villager", -1.8, 29.4, 1, "-", -140, "butcher"),
    ("villager", -15.5, -2.5, 1, "-", 80, "librarian"),
    ("iron_golem", -5.5, 1.8, 1, "square", -60, None),
    ("cat", 3.4, 24.6, 1, "-", 100, None),
    ("chicken", -5.5, 25.4, 1, "-", 40, None),
    ("chicken", -4.6, 26.5, 1, "-", 200, None),
    ("chicken", -3.2, 27.0, 1, "-", 120, None),
)


def lane(v, points, wide, blocks_):
    """Lays a trodden way through points, on the ground as it is and around what is built."""
    r = random.Random(7)
    built = [PADS[p][0] for p in v.pads]
    for (ax, az), (bx, bz) in zip(points, points[1:]):
        steps = int(max(abs(bx - ax), abs(bz - az)) * 2)
        for i in range(steps + 1):
            cx, cz = ax + (bx - ax) * i / steps, az + (bz - az) * i / steps
            for x in range(math.floor(cx - 3), math.ceil(cx + 3) + 1):
                for z in range(math.floor(cz - 3), math.ceil(cz + 3) + 1):
                    away = math.hypot(x - cx, z - cz)
                    if (x, z) in v.trail or any(p[0] <= x <= p[2] and p[1] <= z <= p[3] for p in built):
                        continue
                    if away <= wide or away <= wide + 0.9 and r.random() < 0.12:
                        v.trail[(x, z)] = blocks_.track(x, 0, z)


def lamp(style):
    """A post with a lantern beside the lane."""
    if style == "m":
        return {(0, 1, 0): "cobblestone_wall", (0, 2, 0): "willow_fence", (0, 3, 0): "willow_fence", (0, 4, 0): "lantern[hanging=false]"}
    return {(0, 1, 0): "stone_brick_wall", (0, 2, 0): "yew_fence", (0, 3, 0): "yew_fence", (0, 4, 0): "yew_fence", (1, 4, 0): "yew_fence",
            (1, 3, 0): "lantern[hanging=true]"}


def village(name, buildings):
    v = Village(name)
    for pad, make in buildings.items():
        v.place(pad, make())
    b = Blocks(3)
    lane(v, [(0, 9), (0.4, 18), (-0.6, 27), (0.6, 36), (-0.5, 46), (1, 60)], 1.7, b)
    lane(v, [(9, 0), (18, -0.8), (27, 0.6), (38, -1), (50, 2)], 1.6, b)
    lane(v, [(-9, 0), (-18, 0.6), (-28, -0.8), (-40, 1), (-52, 0)], 1.6, b)
    # What joins the doors that lie further from the lanes.
    lane(v, [(27, 1), (27, 5)], 0.8, b)
    lane(v, [(20, -1), (20, -5)], 1.0, b)
    lane(v, [(-20, 1), (-20 - (2 if name == "c" else 0), -5)], 0.9, b)
    for x, z in ((3, 10), (-4, 31), (4, 26), (11, 4), (-11, -3), (32, 3), (-29, 2), (-4, 38), (-3, 13)):
        if (x, z) not in v.trail:
            v.props.append(((x, z), lamp(name)))
    v.props.append(((-9, 11), {(0, 1, 0): "hay_block[axis=y]", (1, 1, 0): "hay_block[axis=x]", (0, 2, 0): "hay_block[axis=x]"}))
    v.props.append(((12, -3), {(0, 1, 0): "barrel[facing=up]", (0, 1, -1): "barrel[facing=south]", (0, 2, -1): "barrel[facing=up]"}))
    for kind, x, z, up, pad, yaw, job in VILLAGERS:
        v.mobs.append((kind, x, z, up, pad, yaw, "VillagerData:{type:plains,profession:%s,level:3}" % job if job else ""))
    v.shots = list(SHOTS)
    for _, _, eye, target, _, _ in SHOTS:
        for i in range(4):
            part = i / 5
            v.views.append((round(eye[0] + (target[0] - eye[0]) * part), round(eye[2] + (target[2] - eye[2]) * part), 6 if i else 8))
    return v


def alone():
    """The new blocks one at a time in front, and what else they can make behind."""
    v = Village("blocks")
    b = Blocks(9)
    b.fill((-7, 7), 0, (-4, 5), "polished_andesite")
    for x, block in zip((-4, -2, 0, 3), (timber(), timber("left"), timber("right"), star())):
        b.set(x, 1, 3, block)
    b.set(5, 1, 3, star("z"))
    # A wall of panels, and a round window of nine.
    for x in range(-6, 0):
        b.set(x, 1, -2, "stone_bricks")
        b.set(x, 2, -2, timber("left" if x % 2 else "right"))
        b.set(x, 3, -2, timber("right" if x % 2 else "left"))
        b.set(x, 4, -2, timber())
    b.fill((1, 5), (1, 5), -2, "stone_bricks")
    b.fill((2, 4), (2, 4), -2, star())
    v.pads["square"] = b.blocks
    v.shots = [("1_alone", "square", (0.6, 4.6, 10.5), (0.3, 2.0, 0), 58, DAY)]
    v.views = [(0, 5, 10), (0, 12, 8)]
    return v


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    shutil.rmtree(out / "assets", ignore_errors=True)
    blocks.make(out / "assets")
    known, wrong = known_blocks(), []
    for v in (village("m", mixed.BUILDINGS), village("c", custom.BUILDINGS), alone()):
        wrong += v.write(out / (v.name + ".txt"), known)
    if wrong:
        sys.exit("\n".join(wrong))


if __name__ == "__main__":
    main()
