#!/usr/bin/env python3
"""Writes the candidate looks of Lumbridge Castle as lists of blocks and camera places. See README.md and castle.py.

x is east (the river), y up and z south. y 0 is the ground's top block, so that one stands at y 1. The gate is in the west.
"""
import math
import sys
import zipfile
from pathlib import Path

from castle import AIR, BACK, EYE, OURS, WATER, WAYS, Castle, inward, log, octo, rim, slab, span, stairs

ROOT = Path(__file__).resolve().parents[2]
CACHE = Path.home() / ".gradle/caches/fabric-loom"
DECK = WATER + 1  # The boards of a landing: just above the river.


def arrival(b, cx, cz, trim, ring, heart, lamp, r=3):
    """Where the Chronicle would set players down: a round of clean paving with a pattern, and lamps around it."""
    for dx, dz in octo(r):
        edge = (dx, dz) in rim(octo(r))
        b.set(cx + dx, 0, cz + dz, trim if edge else ring if (dx, dz) != (0, 0) else heart)
        b.drop(cx + dx, 1, cz + dz)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        b.set(cx + dx, 0, cz + dz, heart)
    for dx in (-r, r):
        for dz in (-r, r):
            lamp(cx + dx, cz + dz)


def table(b, xs, zs, wood="spruce"):
    b.fill(xs, 0, zs, slab(wood, "top"))


# ---- A: Lumford Gatehouse ----

def gatehouse_keep(chapel=False):
    """A, or with `chapel` D: the same castle with a chapel in place of the hall in its keep."""
    b = Castle(3, (22, 19))
    trim, tile = "polished_diorite", "deepslate_tile"
    blue = (("rhombus", "white"), ("border", "yellow"))
    b.road((-54, -20), 0)
    b.green(-24)
    # The bailey's walls and the towers at its corners.
    b.curtain("west", -18, (-14, 14), 8, b.stone, trim, bay=5, shift=1)
    b.curtain("north", -16, (-16, 18), 8, b.stone, trim, shift=3)
    b.curtain("south", 16, (-16, 18), 8, b.stone, trim, shift=3)
    b.quay(SHOREWALL, (-15, 15), b.stone, trim)
    for z in (-15, 15):
        b.tower(-17, z, 3, 11, b.stone, trim=trim, bands=(8,))
        for y in (5, 9):
            b.set(-20, y, z, "iron_bars")
            b.set(-17, y, z + (3 if z > 0 else -3), "iron_bars")
        b.flag(-17, 12, z, "blue", *blue)
    b.tower(19, 15, 3, 11, b.stone, trim=trim, bands=(8,), low=WATER - 2)
    b.tower(19, -15, 3, 14, b.stone, "cone", trim, bands=(8,), low=WATER - 2)
    for y in (4, 11):
        b.set(22, y, -15, "iron_bars")
        b.set(19, y, -18, "iron_bars")
        b.set(22, min(y, 9), 15, "iron_bars")
        b.set(19, min(y, 9), 18, "iron_bars")
    a_gate(b, trim, blue)
    a_keep(b, trim, tile, blue)
    a_bailey(b, trim, tile)
    a_river(b, trim)
    if chapel:
        d_chapel(b, trim)
        d_landing(b)
        d_shots(b)
        return b
    b.shot("a_1_from_the_river", (45, 19, 36), (1, 7.5, -1), 54, clear=8)
    b.shot("a_2_gate_approach", (-49, 7, 9), (-4, 10.5, -0.5), 48, clear=6)
    b.shot("a_3_inside_the_gate", (-13.1, 1 + EYE, 0.5), (4, 7.4, 0.5), 80)
    b.shot("a_4_courtyard", (-0.4, 9.4, -11.4), (-7, 0.6, 3), 74)
    b.shot("a_5_great_hall", (6.5, 5.4, 3.4), (15.5, 5.3, -0.8), 76)
    b.shot("a_6_quay", (40, 5, -31), (13, 11, -3), 66, clear=5)
    return b


SHOREWALL = 22


def a_gate(b, trim, blue):
    b.fill((-19, -13), (0, 10), (-3, 3), b.stone)
    for z in (-6, 6):
        b.tower(-18, z, 3, 13, b.stone, "cone", trim, bands=(6,))
        out = 1 if z > 0 else -1
        for y in (3, 4, 8, 9, 12):
            b.set(-21, y, z, "iron_bars" if y != 12 else trim)
        b.set(-18, 12, z + 3 * out, trim)
        b.set(-15, 12, z, trim)
        b.banner(-22, 11, z, "west", "blue", *blue)
    # The passage: low and vaulted, so that the court opens up behind it.
    b.carve((-19, -13), (1, 5), (-1, 1))
    for x in range(-19, -12):
        b.set(x, 0, 0, b.track)
        for z in (-1, 1):
            b.set(x, 0, z, b.paving)
            b.set(x, 5, z, stairs("stone_brick", "north" if z < 0 else "south", "top"))
        if x in (-19, -16, -13):
            for z in (-2, 2):
                b.fill(x, (1, 5), z, trim)
            b.set(x, 6, 0, trim)
    b.set(-16, 5, 0, "lantern[hanging=true]")
    b.fill(-18, (4, 5), 0, "iron_bars")
    b.fill(-18, 4, (-1, 1), "iron_bars")
    # The arch, a window above it and a parapet that juts out.
    for z in (-2, 2):
        b.fill(-20, (0, 4), z, trim)
        b.set(-20, 5, z, stairs("polished_diorite", "south" if z < 0 else "north"))
    b.set(-20, 5, -1, stairs("polished_diorite", "north", "top"))
    b.set(-20, 5, 1, stairs("polished_diorite", "south", "top"))
    b.fill(-20, 6, (-1, 1), trim)
    b.set(-20, 6, -2, stairs("polished_diorite", "south"))
    b.set(-20, 6, 2, stairs("polished_diorite", "north"))
    b.set(-20, 7, 0, "chiseled_stone_bricks")
    b.set(-20, 5, 0, trim)
    for z in (-2, 2):
        b.set(-19, 8, z, "iron_bars")
    b.banner(-20, 9, 0, "west", "white", ("rhombus", "blue"), ("border", "blue"))
    for x, way in ((-20, "east"), (-12, "west")):
        for z in range(-2, 3):
            b.set(x, 10, z, stairs("stone_brick", way, "top"))
            b.set(x, 11, z, b.stone)
            b.set(x, 12, z, b.stone if z % 2 == 0 else slab("stone_brick"))
            if z % 2 == 0:
                b.set(x, 13, z, slab("stone_brick"))
    b.fill((-19, -13), 11, (-3, 3), slab("smooth_stone"))
    # Towards the court, a timbered watch room on brackets.
    for z in (-2, 2):
        b.set(-12, 6, z, stairs("spruce", "west", "top"))
        b.fill(-12, (1, 4), z, trim)
        b.set(-12, 5, z, stairs("stone_brick", "west"))
    for z in range(-3, 4):
        b.set(-13, 7, z, log("stripped_dark_oak", "z"))
        b.set(-13, 10, z, log("stripped_dark_oak", "z"))
        for y in (8, 9):
            b.set(-13, y, z, log("stripped_dark_oak") if z % 3 == 0 else "glass_pane")
    b.set(-14, 8, 0, "lantern")
    b.carve(-14, (8, 9), (-2, 2))
    b.set(-14, 8, -1, "lantern")
    b.set(-14, 8, 1, "lantern")


def a_keep(b, trim, tile, blue):
    x0, x1, z0, z1, top = 4, 18, -9, 9, 17
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x0 + 1, x1 - 1, x1) or z in (z0, z0 + 1, z1 - 1, z1)
            if edge:
                b.fill(x, (WATER if x > 16 else 0, top), z, b.stone)
                b.set(x, 11, z, trim if x in (x0, x1) or z in (z0, z1) else b.stone)
            else:
                b.set(x, 0, z, b.stone)
                b.set(x, 1, z, "stone")
                b.set(x, 2, z, "polished_andesite" if (x + z) % 2 else "stone_bricks")
                b.set(x, 12, z, "spruce_planks")
    # A leaning foot, and piers that end under the parapet.
    ring = [(x0 - 1, z, "east") for z in range(z0, z1 + 1)] + [(x1 + 1, z, "west") for z in range(z0, z1 + 1)]
    ring += [(x, z0 - 1, "south") for x in range(x0, x1 + 1)] + [(x, z1 + 1, "north") for x in range(x0, x1 + 1)]
    piers = {z: 1 for z in (-6, -2, 2, 6)}
    for x, z, way in ring:
        b.fill(x, (0, 1), z, b.stone)
        b.set(x, 2, z, stairs("stone_brick", way))
        at = z if way in ("east", "west") else x - 11
        if (at in piers) if way in ("east", "west") else at in (-4, 0, 4):
            b.fill(x, (2, 14), z, b.stone)
            b.set(x, 11, z, trim)
            b.set(x, 15, z, stairs("stone_brick", way))
        b.set(x, 16, z, stairs("stone_brick", way, "top"))
        b.set(x, 17, z, trim)
        b.set(x, 18, z, b.stone if at % 3 else slab("stone_brick"))
        if at % 3:
            b.set(x, 19, z, slab("stone_brick"))
    b.gable((x0 + 1, x1 - 1), (z0 + 1, z1 - 1), 18, "z", tile, b.stone, "spruce", eaves=0, verge=0)
    for z, out in ((z0 + 1, "north"), (z1 - 1, "south")):
        b.lancet(out, z, 10, (19, 21), 3, "light_blue_stained_glass_pane", deep=1, sill=False)
        # The gable's coping stands above the tiles.
        for i in range(7):
            for x, way in ((x0 + 1 + i, "east"), (x1 - 1 - i, "west")):
                b.set(x, 18 + i, z, trim)
                b.set(x, 19 + i, z, stairs("polished_diorite", way) if i < 6 else "chiseled_stone_bricks")
        b.set(11, 26, z, "stone_brick_wall")
    for x in (x0, x1):
        for z in (z0, z1):
            b.tower(x, z, 2, 21, b.stone, "cone", trim, bands=(11, 17), low=WATER if x == x1 else 0, foot=False)
            for y in (6, 7, 14, 15, 20):
                b.set(x + (2 if x == x1 else -2), y, z, "iron_bars" if y != 20 else trim)
    # A dormer over the front.
    b.gable((4, 9), (-2, 2), 20, "x", tile, b.stone, "spruce", put=True, ends=(True, False), verge=0)
    b.fill(4, (17, 20), (-2, 2), b.stone)
    b.lancet("west", 4, 0, (19, 20), 1, "light_blue_stained_glass_pane", deep=1, sill=False)
    # The front: tall windows between the piers, and the doorway under a small gable.
    for z in (-5, 4):
        b.lancet("west", x0, z, (5, 8), 2, "glass_pane")
        b.lancet("west", x0, z, (13, 14), 2, "glass_pane")
        b.lancet("east", x1, z, (5, 8), 2, "light_blue_stained_glass_pane")
        b.lancet("east", x1, z, (13, 14), 2, "glass_pane")
    b.lancet("west", x0, -1, (13, 14), 3, "glass_pane")
    for x in (8, 13):
        for side, z in (("north", z0), ("south", z1)):
            b.lancet(side, z, x, (5, 8), 1, "glass_pane")
            b.lancet(side, z, x, (13, 14), 1, "glass_pane")
    b.carve((3, 5), (3, 6), (-1, 1))
    for x in (4, 5):
        b.set(x, 6, -1, stairs("polished_diorite", "north", "top"))
        b.set(x, 6, 1, stairs("polished_diorite", "south", "top"))
        b.fill(x, 2, (-1, 1), trim)
    for z in (-1, 1):
        b.set(5, 3, z, "spruce_door[facing=%s,half=lower,open=true,hinge=%s]" % ("east", "left" if z < 0 else "right"))
        b.set(5, 4, z, "spruce_door[facing=%s,half=upper,open=true,hinge=%s]" % ("east", "left" if z < 0 else "right"))
    b.fill((2, 3), (0, 1), (-2, 2), b.stone)
    b.fill((2, 3), 2, (-2, 2), trim)
    b.fill(1, (0, 0), (-2, 2), b.stone)
    b.fill(1, 1, (-2, 2), b.stone)
    b.fill(1, 2, (-2, 2), stairs("stone_brick", "east"))
    b.fill(0, 1, (-3, 3), stairs("stone_brick", "east"))
    b.fill((1, 3), (0, 1), (-3, -3), b.stone)
    b.fill((1, 3), (0, 1), (3, 3), b.stone)
    for z in (-3, 3):
        b.set(1, 2, z, trim)
        b.set(1, 3, z, "lantern")
        b.fill((2, 3), 2, z, slab("stone_brick"))
    for z in (-2, 2):
        b.fill(2, (3, 5), z, "stone_brick_wall")
        b.fill(3, (3, 6), z, trim)
        b.set(2, 6, z, trim)
    b.gable((2, 3), (-2, 2), 7, "x", tile, "stone_bricks", "spruce", verge=0)
    b.fill((2, 3), 6, (-1, 1), log("stripped_spruce", "z"))
    b.lantern(2, 6, 0, 0)
    for z in (-6, 6):
        b.banner(2, 10, z, "west", "blue", *blue)
    # The hall: posts and beams, an apse with the altar in the light from the river.
    b.fill((6, 16), 11, (-7, 7), "spruce_planks")
    for x in (8, 12):
        b.fill(x, 10, (-7, 7), log("stripped_dark_oak", "z"))
        for z, way in ((-6, "north"), (6, "south")):
            b.fill(x, (3, 9), z - (1 if z < 0 else -1), log("stripped_dark_oak"))
            b.set(x, 9, z, stairs("dark_oak", way, "top"))
        for z in (-3, 3):
            b.lantern(x, 10, z, 1)
    b.fill((6, 12), 10, 0, log("stripped_dark_oak", "x"))
    b.fill((13, 16), 3, (-3, 3), "polished_diorite")
    b.fill(12, 3, (-3, 3), stairs("polished_diorite", "east"))
    for x in range(13, 17):
        for z, way in ((-4, "south"), (4, "north")):
            b.set(x, 3, z, stairs("polished_diorite", way))
    b.fill((6, 12), 3, (-1, 1), "blue_carpet")
    b.fill((6, 11), 3, -1, "white_carpet")
    b.fill((6, 11), 3, 1, "white_carpet")
    b.drop(12, 3, 0)
    b.fill(12, 3, (-3, 3), stairs("polished_diorite", "east"))
    b.fill((13, 14), 4, 0, "blue_carpet")
    b.lancet("east", x1, -1, (5, 9), 3, "light_blue_stained_glass_pane")
    b.fill(18, (7, 8), 0, "white_stained_glass_pane")
    b.set(15, 4, 0, "oak_prayer_altar[facing=west]")
    for z in (-2, 2):
        b.set(16, 4, z, "chiseled_stone_bricks")
        b.candles(16, 5, z, 4)
        b.candles(15, 4, z, 3, "yellow")
        b.fill(16, (4, 8), z * 2 - (1 if z > 0 else -1), "polished_diorite")
        b.set(16, 9, z * 2 - (1 if z > 0 else -1), stairs("polished_diorite", "east", "top"))
        b.banner(15, 8, z * 2 - (1 if z > 0 else -1), "west", "blue", *blue)
    b.set(15, 3, -5, "chest[facing=west]")
    b.set(16, 3, -5, "barrel[facing=up]")
    b.candles(16, 4, -5, 2)
    b.fill(16, (3, 4), (-7, -6), "bookshelf")
    b.fill(16, (3, 4), (6, 7), "bookshelf")
    b.set(15, 3, 6, "lectern[facing=west]")
    # A long table and benches on each side, and a hearth in the north wall.
    for z in (4, ):
        for x in (7, 9, 10):
            b.set(x, 3, z, slab("spruce", "top"))
        b.set(8, 3, z, slab("spruce", "top"))
        b.fill((7, 10), 3, z + 1, stairs("spruce", "south"))
        b.candles(8, 4, z, 3)
        b.set(10, 4, z, "potted_cornflower")
    b.fill((9, 11), (3, 6), -7, "bricks")
    b.set(10, 3, -7, "campfire[facing=south,lit=true]")
    b.set(10, 4, -7, AIR)
    b.fill((9, 11), 5, -7, stairs("brick", "north", "top"))
    b.fill((9, 11), 3, -6, slab("smooth_stone"))
    for x in (9, 11):
        b.set(x, 3, -5, stairs("spruce", "west" if x < 10 else "east"))


def a_bailey(b, trim, tile):
    # Paths, the arrival round and lawns.
    for x in range(-12, 2):
        for z in range(-2, 3):
            if abs(z) < 2 or b.r.random() < 0.6:
                b.put(x, 0, z, b.paving)
    for z in range(3, 12):
        for x in (-6, -5, -4):
            if x == -5 or b.r.random() < 0.75:
                b.put(x, 0, z, b.paving)
    for z in range(-9, -2):
        for x in (-7, -6):
            b.put(x, 0, z, b.paving)

    def lamp(x, z):
        b.set(x, 0, z, "stone_bricks")
        b.set(x, 1, z, "chiseled_stone_bricks")
        b.set(x, 2, z, "stone_brick_wall")
        b.set(x, 3, z, "lantern")

    arrival(b, -5, 0, trim, "smooth_stone", "chiseled_stone_bricks", lamp)
    a_smithy(b)
    # A well with its own roof.
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            b.set(-10 + dx, 0, -6 + dz, "cobblestone")
            b.set(-10 + dx, 1, -6 + dz, "water_cauldron[level=3]" if (dx, dz) == (0, 0) else b.pick(("cobblestone", 2), ("mossy_cobblestone", 1)))
    for dx in (-1, 1):
        b.fill(-10 + dx, (2, 3), -6, "spruce_fence")
    b.gable((-11, -9), (-6, -6), 4, "z", "spruce", "spruce_planks", "spruce", eaves=0, verge=1)
    # Stone steps to the walk, along the north wall.
    for i in range(7):
        for z in (-13, -12):
            if i:
                b.fill(2 - i, (0, i), z, b.stone)
            b.set(2 - i, i + 1, z, stairs("stone_brick", "west"))
            b.put(2 - i, 0, z, b.stone)
    b.fill((-6, -5), (0, 6), (-13, -12), b.stone)
    b.fill((-6, -5), 7, (-13, -12), "polished_diorite")
    b.carve((-6, 2), (8, 9), -13)
    # Supplies along the north wall, and seats near the arrival.
    for x, y, z, what in ((2, 1, -10, "hay_block[axis=x]"), (2, 2, -10, "hay_block[axis=z]"), (1, 1, -10, "hay_block[axis=z]"),
                          (-14, 1, -9, "barrel[facing=up]"), (-14, 1, -8, "barrel[facing=west]"), (-14, 2, -9, "barrel[facing=up]")):
        b.set(x, 0, z, b.paving)
        b.set(x, y, z, what)
    for z, way in ((-5, "north"), (5, "south")):
        for x in (-10, -9) if z > 0 else (-2, -1):
            b.set(x, 1, z, stairs("spruce", way))
    # A tree with a bench's worth of shade, beds of flowers before the keep and the walls.
    x, z = -11, -11
    b.set(x, 0, z, "dirt")
    b.fill(x, (1, 5), z, log("oak"))
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy in range(4, 9):
                if math.hypot(dx, dz, (dy - 5.6) * 1.25) < 2.9 + b.r.uniform(-0.35, 0.35):
                    b.put(x + dx, dy, z + dz, "oak_leaves[persistent=true]")
    for z in (*range(-8, -3), *range(4, 9)):
        b.put(2, 0, z, "grass_block")
        b.put(2, 1, z, b.pick(("cornflower", 3), ("oxeye_daisy", 2), ("oak_leaves[persistent=true]", 2)))
    b.lawn((-16, 3), (-13, 13), 0.10)
    for x, z in ((-14, 7), (-14, -5)):
        b.bush(x, z, 1.2)
    # Ivy outside.
    b.ivy(-19, -11, (2, 6), "east")
    b.ivy(-19, -10, (4, 6), "east")
    b.ivy(-19, 11, (1, 5), "east")
    for x, low in ((-8, 2), (-7, 1), (-6, 3), (4, 3), (5, 2)):
        b.ivy(x, 17, (low, 6), "north")
        b.ivy(x + 2, -17, (low, 6), "south")
    for x, z in ((-23, 11), (-22, -11), (-10, 19), (3, 19), (12, 19), (-9, -19), (6, -19)):
        b.set(x, 0, z, "grass_block")
        b.bush(x, z, 1.4)


def a_smithy(b):
    """An open shed on the south wall, with the forge, the anvil and the first chest."""
    x0, x1, z0, z1 = -11, -2, 9, 13
    b.fill((x0, x1), 0, (z0, z1), b.paving)
    for x in (x0, -7, x1):
        b.fill(x, (1, 4), z0, log("stripped_spruce"))
        b.set(x, 1, z0, "cobblestone")
    b.fill((x0, x1), 4, z0, log("stripped_spruce", "x"))
    for i, z in enumerate(range(z0 - 1, z1 + 1)):
        for x in range(x0 - 1, x1 + 2):
            b.set(x, 4 + i // 2 if i else 4, z, slab("deepslate_tile", "top" if i % 2 else "bottom")) if z != z0 else None
    for x in range(x0 - 1, x1 + 2):
        for i, z in enumerate(range(z0 - 1, z1 + 1)):
            b.set(x, 5 + i // 2, z, slab("deepslate_tile", "top" if i % 2 else "bottom"))
            b.drop(x, 4, z) if z not in (z0,) else None
        for z in (z0, ):
            b.set(x, 4, z, log("stripped_spruce", "x"))
    for x in (x0, x1):
        b.fill(x, 5, (z0 + 1, z1), "spruce_planks")
        b.fill(x, 6, (z0 + 3, z1), "spruce_planks")
        b.fill(x, (1, 4), z1, log("stripped_spruce"))
    # The hearth and its chimney, which leads up past the wall.
    b.fill((-9, -5), 1, 13, "bricks")
    for x in (-9, -5):
        b.fill(x, (1, 4), 13, "bricks")
    b.set(-8, 1, 13, "furnace[facing=north,lit=true]")
    b.set(-6, 1, 13, "furnace[facing=north,lit=true]")
    b.set(-7, 1, 13, "campfire[facing=north,lit=true]")
    b.fill((-8, -6), 3, 13, stairs("brick", "south", "top"))
    b.fill((-8, -6), 4, 13, "bricks")
    b.chimney(-7, 13, (4, 11))
    b.fill((x0, x1), 5, 11, log("stripped_spruce", "x"))
    b.set(-6, 1, 10, "anvil[facing=east]")
    b.set(-6, 0, 10, "polished_diorite")
    b.set(-9, 1, 10, "water_cauldron[level=3]")
    b.set(-10, 1, 12, "chest[facing=east]")
    b.set(-10, 1, 13, "barrel[facing=up]")
    b.set(-3, 1, 13, "crafting_table")
    b.set(-3, 1, 12, "barrel[facing=up]")
    b.candles(-3, 2, 12, 2)
    b.set(-9, 4, 11, "lantern[hanging=true]")
    b.set(-4, 4, 11, "lantern[hanging=true]")


def a_river(b, trim):
    # The terrace behind the keep.
    for x in range(19, 22):
        for z in range(-12, 13):
            b.put(x, 0, z, b.paving)
    for x in range(4, 20):
        for z in (*range(-13, -9), *range(10, 14)):
            b.put(x, 0, z, b.paving if abs(z) == 11 or b.r.random() < 0.3 else "grass_block")
    # A drain in the quay, and steps down to a landing.
    for z in (3, 4, 5):
        b.fill(22, (WATER, WATER + 2), z, "iron_bars")
        b.set(23, WATER + 3, z, trim)
    for z in (2, 6):
        b.fill(23, (WATER - 1, WATER + 2), z, trim)
        b.set(23, WATER + 3, z, stairs("polished_diorite", "south" if z < 3 else "north"))
    b.carve(22, (1, 3), (-3, -1))
    for z in (-4, 0):
        b.fill(22, (1, 2), z, trim)
        b.set(22, 3, z, "lantern")
    b.fill((23, 24), 0, (-3, -1), trim)
    b.fill((23, 24), (WATER - 2, -1), (-3, -1), b.stone)
    for i in range(1, 6):
        for x in (23, 24):
            z = -3 - i
            b.set(x, -i, z, stairs("stone_brick", "south"))
            b.fill(x, (WATER - 2, -i - 1), z, b.stone)
            for y in range(1 - i, 2):
                b.dig(x, y, z)
    b.set(24, 1, -1, "stone_brick_wall")
    b.set(24, 1, -2, "stone_brick_wall")
    b.set(24, 1, -3, "stone_brick_wall")
    b.set(23, 1, -1, "stone_brick_wall")
    landing(b, (23, 27), (-15, -9), "spruce", posts=((27, -15), (27, -9)))


def landing(b, xs, zs, wood, posts):
    for x in span(xs):
        for z in span(zs):
            for y in range(DECK + 1, 1):
                b.dig(x, y, z) if not b.has(x, y, z) else None
            b.set(x, DECK, z, slab(wood, "top"))
    for x, z in posts:
        b.fill(x, (WATER - 3, DECK + 1), z, log(wood))
        b.set(x, DECK + 2, z, "lantern" if (x + z) % 2 == 0 else slab(wood))
    x = xs[0] + 1
    b.set(x, DECK + 1, zs[0] + 1, "barrel[facing=up]")
    b.set(x + 1, DECK + 1, zs[0] + 1, "barrel[facing=south]")


# ---- B: Willowbank Manor ----

def manor():
    b = Castle(8, (21, 22))
    green = (("flower", "yellow"), ("border", "white"))
    b.road((-54, -21), 0)
    b.green(-23)
    b_walls(b)
    b_hall(b)
    b_belltower(b)
    b_chapel(b)
    b_bakehouse(b)
    b_gate(b, green)
    b_court(b, green)
    b_river(b)
    b.shot("b_1_from_the_river", (46, 19, 33), (2, 5.5, -1), 52, clear=8)
    b.shot("b_2_gate_approach", (-47, 7, -10), (-4, 8.6, -0.5), 48, clear=6)
    b.shot("b_3_inside_the_gate", (-14.6, 1 + EYE, 0.5), (5, 6.2, -1.2), 80)
    b.shot("b_4_courtyard", (0.1, 8.4, 6.6), (-8, 0.4, -3.6), 76)
    b.shot("b_5_chapel", (-4.6, 3.4, 15.9), (7, 4.1, 14.7), 76)
    b.shot("b_6_boathouse", (41, 4, -28), (13, 9.5, -4), 66, clear=5)
    return b


def frame(b, side, face, along, ys, windows=(), wood="stripped_dark_oak", every=4, start=0, shutters=True):
    """A timbered wall: a sill, posts and a top plate with plaster between. Windows are two wide, with shutters."""
    dx, dz = WAYS[BACK[side]]
    axis = "z" if dx else "x"
    first, last = along
    for t in span(along):
        for y in span(ys):
            at = (face, y, t) if dx else (t, y, face)
            if y in ys:
                b.set(*at, log(wood, axis))
            elif t in along or (t - first - start) % every == 0:
                b.set(*at, log(wood))
            else:
                b.set(*at, b.plaster)
    for t in windows:
        y = ys[0] + 1
        for s in (t, t + 1):
            for yy in (y, y + 1):
                b.set(*((face, yy, s) if dx else (s, yy, face)), "glass_pane")
            box = (face - dx, y - 1, s) if dx else (s, y - 1, face - dz)
            if not b.has(*box):
                b.set(*box, stairs("spruce", BACK[side], "top"))
                b.set(box[0], y, box[2], b.pick(("oak_leaves[persistent=true]", 1), ("potted_dandelion", 1), ("potted_cornflower", 1), ("potted_oxeye_daisy", 1)))
        for s in (t - 1, t + 2) if shutters else ():
            for yy in (y, y + 1):
                spot = (face - dx, yy, s) if dx else (s, yy, face - dz)
                if not b.has(*spot):
                    b.set(*spot, "spruce_trapdoor[facing=%s,open=true,half=bottom]" % side)


def timber_end(b, axis, at, middle, y, wood="stripped_dark_oak"):
    """What fills a gable: a king post, and rails with plaster between."""
    def block(x, yy, z):
        s = (x if axis == "z" else z) - middle
        if s == 0 or abs(s) % 3 == 0 and yy < y + 3:
            return log(wood)
        return log(wood, "x" if axis == "z" else "z") if (yy - y) % 3 == 2 else b.plaster(x, yy, z)
    return block


TILE = "brick"


def tiles(b):
    """Some tiles are of another red. Stairs of one shape only turn into stairs of the same shape."""
    for p, block in list(b.blocks.items()):
        if block.startswith("brick_stairs") and p[1] > 5 and b.noise(p[0], p[1], p[2], 2.5, 40) > 0.66:
            b.blocks[p] = "granite" + block[5:]


def b_walls(b):
    """The garden wall: low, with a coping of tiles."""
    def piece(x, z, way):
        dx, dz = WAYS[way]
        b.fill(x, (0, 4), z, b.stone)
        b.set(x, 5, z, slab(TILE))
        for s in (-1, 1):
            face = BACK[way] if s == 1 else way
            b.set(x + dx * s, 4, z + dz * s, stairs(TILE, face))
        b.set(x - dx, 0, z - dz, b.stone)
        b.put(x - dx, 1, z - dz, stairs("cobblestone", way))

    for z in range(-19, 20):
        piece(-19, z, "east")
    for x in range(-18, 20):
        piece(x, -20, "south")
        if x < -8 or x > 12:
            piece(x, 19, "north")
    for x, z in ((-19, -20), (-19, 19), (-19, -12), (-19, 11), (-9, -20), (3, -20), (-10, 19), (13, 19), (20, 19), (20, -20)):
        b.fill((x - 1, x + 1), (0, 5), (z - 1, z + 1), b.stone)
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                b.set(x + dx, 6, z + dz, stairs(TILE, inward(dx, dz)) if (dx, dz) != (0, 0) else "bricks")
        b.set(x, 7, z, "stone_brick_wall")
        b.set(x, 8, z, "lantern")


def b_gate(b, green):
    x0, x1, z0, z1 = -20, -14, -5, 5
    b.fill((x0, x1), (0, 5), (z0, z1), b.stone)
    b.carve((x0, x1), (1, 4), (-2, 2))
    for x in range(x0, x1 + 1):
        for z in range(-2, 3):
            b.set(x, 0, z, b.paving)
        for z in (-2, 2):
            b.set(x, 4, z, stairs("stone_brick", "north" if z < 0 else "south", "top"))
        if x % 2 == 0:
            b.fill(x, 5, (-2, 2), log("stripped_dark_oak", "z"))
    for x, way in ((x0 - 1, "east"), (x1 + 1, "west")):
        for z in (-3, 3):
            b.fill(x, (0, 4), z, "polished_andesite")
        for z in range(z0 - 1, z1 + 2):
            b.set(x, 5, z, stairs("dark_oak", way, "top"))
        for z in (-5, 5):
            b.fill(x, (0, 1), z, b.stone)
            b.set(x, 2, z, stairs("stone_brick", way))
    # The upper floor juts out all around.
    b.fill((x0 - 1, x1 + 1), 6, (z0 - 1, z1 + 1), "spruce_planks")
    for x in (x0, -17, x1):
        for z, way in ((z0 - 1, "south"), (z1 + 1, "north")):
            b.set(x, 5, z, stairs("dark_oak", way, "top"))
    frame(b, "north", z0 - 1, (x0 - 1, x1 + 1), (6, 10), (-18,))
    frame(b, "south", z1 + 1, (x0 - 1, x1 + 1), (6, 10), (-18,))
    frame(b, "west", x0 - 1, (z0 - 1, z1 + 1), (6, 10), (-5, 4), start=2, shutters=False)
    frame(b, "east", x1 + 1, (z0 - 1, z1 + 1), (6, 10), (-5, 4), start=2, shutters=False)
    for x in (x0 - 1, x1 + 1):
        b.fill(x, (7, 9), -2, log("stripped_dark_oak"))
        b.fill(x, (7, 9), 2, log("stripped_dark_oak"))
        b.fill(x, (7, 9), (-1, 1), "glass_pane")
        b.fill(x, 6, (-6, 6), log("stripped_dark_oak", "z"))
    b.set(-17, 7, 0, "lantern")
    b.set(-19, 7, 0, "lantern")
    b.set(-15, 7, 0, "lantern")
    b.gable((x0 - 1, x1 + 1), (-3, 3), 11, "x", TILE, timber_end(b, "x", 0, 0, 11), "dark_oak", "dark_oak", eaves=1)
    b.gable((x0 - 1, x1 + 1), (z0 - 1, z1 + 1), 11, "z", TILE, timber_end(b, "z", 0, -17, 11), "dark_oak", "dark_oak", put=True)
    # The great roof's eaves would run across the gables.
    for x in (x0 - 2, x1 + 2):
        b.carve(x, 11, (-3, 3))
    for z in (-4, 4):
        b.banner(x0 - 1, 4, z, "west", "green", *green)
    b.lantern(-17, 5, 0, 0)


def b_hall(b):
    x0, x1, z0, z1 = 5, 16, -12, 8
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b.set(x, 0, z, b.stone)
            if x in (x0, x1) or z in (z0, z1):
                b.fill(x, (0, 5), z, b.stone)
            else:
                b.set(x, 0, z, "spruce_planks" if (x // 2) % 2 else "yew_planks")
    b.fill((x0, x1), 6, (z0, z1), "spruce_planks")
    for z in range(z0, z1 + 1):
        for x, way in ((x0 - 1, "east"), (x1 + 1, "west")):
            b.set(x, 5, z, stairs("dark_oak", way, "top"))
    frame(b, "west", x0 - 1, (z0, z1), (6, 10), (-11, -7, 1, 5))
    frame(b, "east", x1 + 1, (z0, z1), (6, 10), (-11, -7, 1, 5))
    frame(b, "north", z0, (x0 - 1, x1 + 1), (6, 10), (6,), start=1)
    frame(b, "south", z1, (x0 - 1, x1 + 1), (6, 10), (6, 13), start=1)
    # Gables across the middle, towards the court and the river.
    for x, xs in ((x0 - 2, (x0 - 2, 9)), (x1 + 2, (12, x1 + 2))):
        way = "west" if x < 9 else "east"
        for z in range(-5, 2):
            b.set(x, 5, z, stairs("dark_oak", BACK[way], "top"))
            b.set(x + (1 if x < 9 else -1), 6, z, "spruce_planks")
            b.set(x + (1 if x < 9 else -1), 10, z, log("stripped_dark_oak", "z"))
        frame(b, way, x, (-5, 1), (6, 10), ())
        for z in (-3, -1):
            b.fill(x, (7, 9), z, log("stripped_dark_oak"))
        b.fill(x, (7, 9), -2, "glass_pane")
        for z in (-4, 0):
            b.fill(x, (7, 9), z, "glass_pane")
        for z in (-5, 1):
            inner = x + (1 if x < 9 else -1)
            b.fill(inner, (7, 9), z, b.plaster)
        b.fill(x + (1 if x < 9 else -1), (7, 9), (-4, 0), AIR)
        b.gable(xs, (-5, 1), 11, "x", TILE, timber_end(b, "x", 0, -2, 11), "dark_oak", "dark_oak", ends=(x < 9, x > 9))
        b.set(x, 14, -2, "glass_pane")
    b.gable((x0 - 1, x1 + 1), (z0, z1), 11, "z", TILE, timber_end(b, "z", 0, 10, 11), "dark_oak", "dark_oak", put=True)
    for z in (z0, z1):
        b.fill((10, 11), (13, 14), z, "glass_pane")
    # Windows and doors below. The hall opens to both sides.
    for z in (-10, 4):
        b.lancet("west", x0, z, (2, 3), 2, "glass_pane", deep=1)
    for z in (-10, -6, 1, 5):
        b.lancet("east", x1, z, (2, 3), 2, "glass_pane", deep=1)
    for x in (x0, x1):
        b.carve(x, (1, 4), (-3, -1))
        b.set(x, 4, -3, stairs("polished_andesite", "north", "top"))
        b.set(x, 4, -1, stairs("polished_andesite", "south", "top"))
        for z in (-4, 0):
            b.fill(x, (1, 4), z, "polished_andesite")
    # Inside: a hearth, a table, seats, shelves and the wayfarers' chest.
    b.fill((9, 13), (1, 5), -11, "bricks")
    b.fill((10, 12), (1, 2), -11, AIR)
    b.fill((10, 12), 1, -11, "campfire[facing=south,lit=true]")
    b.fill((10, 12), 3, -11, stairs("brick", "north", "top"))
    b.fill((9, 13), 1, -10, slab("brick"))
    b.set(14, 1, -10, "chest[facing=west]")
    b.fill((6, 7), (1, 3), -11, "bookshelf")
    b.fill((9, 12), 1, -5, slab("spruce", "top"))
    b.fill((9, 12), 1, -6, stairs("spruce", "north"))
    b.candles(10, 2, -5, 3)
    b.set(12, 2, -5, "potted_oxeye_daisy")
    b.fill((9, 12), 1, 3, slab("spruce", "top"))
    b.fill((9, 12), 1, 4, stairs("spruce", "south"))
    b.candles(11, 2, 3, 3)
    b.fill((6, 15), 1, (-3, -1), "green_carpet")
    for z in (-9, -5, -1, 3, 7):
        b.fill((6, 15), 5, z, log("stripped_dark_oak", "x"))
    for x in (8, 13):
        for z in (-9, 3):
            b.lantern(x, 5, z, 0)
    b.set(8, 7, -2, "lantern")
    b.set(13, 7, -2, "lantern")
    b.set(5, 7, 2, "lantern")
    b.set(16, 7, 2, "lantern")
    b.chimney(10, -14, (0, 20))
    b.fill((9, 11), (0, 5), (-15, -13), b.stone)


def b_belltower(b):
    cx, cz, r = 16, -16, 3
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            edge = abs(x - cx) == r or abs(z - cz) == r
            corner = abs(x - cx) == r and abs(z - cz) == r
            if edge:
                b.fill(x, (WATER - 2, 15), z, b.stone)
                for y in (6, 12):
                    b.set(x, y, z, "polished_andesite")
                if corner:
                    b.fill(x, (1, 15), z, "polished_andesite")
            b.set(x, 15, z, "spruce_planks" if not edge else "polished_andesite")
            b.set(x, 0, z, b.stone)
    for t in range(-r - 1, r + 2):
        for x, z, way in ((cx + t, cz - r - 1, "south"), (cx + t, cz + r + 1, "north"), (cx - r - 1, cz + t, "east"), (cx + r + 1, cz + t, "west")):
            b.put(x, 0, z, b.stone)
            b.put(x, 1, z, stairs("stone_brick", way))
            b.set(x, 15, z, stairs("polished_andesite", way, "top"))
            b.set(x, 16, z, "stone_brick_wall")
    # The belfry, open on all sides.
    for dx in (-2, 2):
        for dz in (-2, 2):
            b.fill(cx + dx, (16, 19), cz + dz, log("stripped_dark_oak"))
        for t in (-1, 1):
            way = "east" if t > 0 else "west"
            b.set(cx + t, 19, cz + dx, stairs("dark_oak", way, "top"))
            b.set(cx + dx, 19, cz + t, stairs("dark_oak", "south" if t > 0 else "north", "top"))
    b.fill((cx - 2, cx + 2), 20, (cz - 2, cz + 2), "dark_oak_planks")
    b.fill(cx, 19, (cz - 2, cz + 2), log("stripped_dark_oak", "z"))
    b.set(cx, 18, cz, "bell[attachment=ceiling,facing=west]")
    b.set(cx, 16, cz, "lantern")
    y = 20
    for ring, layers in ((3, 1), (2, 2), (1, 3)):
        for i in range(layers):
            for dx in range(-ring, ring + 1):
                for dz in range(-ring, ring + 1):
                    if max(abs(dx), abs(dz)) == ring:
                        b.set(cx + dx, y, cz + dz, stairs(TILE, inward(dx, dz)) if i == layers - 1 else "bricks")
                    else:
                        b.set(cx + dx, y, cz + dz, "bricks")
            y += 1
    b.fill(cx, y, cz, "bricks")
    b.set(cx, y + 1, cz, "brick_wall")
    b.set(cx, y + 2, cz, "lightning_rod")
    for side, face, t in (("north", cz - r, cx), ("east", cx + r, cz), ("west", cx - r, cz)):
        b.lancet(side, face, t, (8, 10), 1, "glass_pane", deep=1)
        b.lancet(side, face, t, (3, 4), 1, "glass_pane", deep=1)


def b_chapel(b):
    x0, x1, z0, z1 = -7, 11, 11, 19
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) or z in (z0, z1):
                b.fill(x, (0, 7), z, b.stone)
                b.set(x, 7, z, "polished_andesite")
            else:
                b.set(x, 0, z, "polished_andesite" if (x + z) % 2 else "stone_bricks")
    for x in range(x0, x1 + 1):
        for z, way in ((z0 - 1, "south"), (z1 + 1, "north")):
            b.put(x, 0, z, b.stone)
            if (x - x0) % 4 == 0:
                b.fill(x, (0, 4), z, b.stone)
                b.set(x, 5, z, stairs("stone_brick", way))
            elif z > z1:
                b.put(x, 1, z, stairs("stone_brick", way))
    b.gable((x0, x1), (z0, z1), 8, "x", TILE, b.stone, "dark_oak", "dark_oak")
    for x in (-5, -1, 3, 7):
        b.lancet("south", z1, x, (3, 5), 1, "yellow_stained_glass_pane", deep=1)
        if x > 4:
            b.lancet("north", z0, x, (3, 5), 1, "white_stained_glass_pane", deep=1)
        # Collar beams under the roof.
        b.fill(x, 8, (z0 + 1, z1 - 1), log("stripped_dark_oak", "z"))
        b.fill(x, (9, 11), 15, log("stripped_dark_oak"))
        for z, way in ((z0 + 1, "north"), (z1 - 1, "south")):
            b.set(x, 7, z, stairs("dark_oak", way, "top"))
        b.lantern(x, 8, 13, 1)
        b.lantern(x, 8, 17, 1)
    # The east window, high above the altar, and a round one in the west.
    b.lancet("east", x1, 14, (4, 8), 3, "white_stained_glass_pane", deep=1)
    b.fill(x1, (4, 8), 15, "yellow_stained_glass_pane")
    b.fill(x1, 7, (14, 16), "yellow_stained_glass_pane")
    b.set(x1, 9, 15, "white_stained_glass_pane")
    b.fill(x0, (5, 7), (14, 16), "yellow_stained_glass_pane")
    b.set(x0, 6, 15, "white_stained_glass_pane")
    # The way in from the court.
    b.carve((-3, -1), (1, 4), z0)
    b.set(-3, 4, z0, stairs("polished_andesite", "west", "top"))
    b.set(-1, 4, z0, stairs("polished_andesite", "east", "top"))
    for x in (-4, 0):
        b.fill(x, (1, 5), z0, "polished_andesite")
    b.fill((-3, -1), 0, z0, "polished_andesite")
    chapel_inside(b, x0, x1, 15, (-1, 1, 3))


def chapel_inside(b, x0, x1, mid, pews):
    """Altar, candles, pews and the runner between them. The altar stands in the east, and `mid` is the row through the middle."""
    b.fill((x1 - 5, x1 - 1), 1, (mid - 2, mid + 2), "polished_andesite")
    b.fill((x1 - 4, x1 - 1), 1, (mid - 1, mid + 1), "yew_planks")
    b.fill(x1 - 6, 1, (mid - 2, mid + 2), stairs("polished_andesite", "east"))
    for x in range(x1 - 5, x1):
        b.set(x, 1, mid - 3, stairs("polished_andesite", "south"))
        b.set(x, 1, mid + 3, stairs("polished_andesite", "north"))
    b.set(x1 - 3, 2, mid, "oak_prayer_altar[facing=west]")
    for z in (mid - 2, mid + 2):
        b.set(x1 - 2, 2, z, "chiseled_stone_bricks")
        b.candles(x1 - 2, 3, z, 4)
        b.candles(x1 - 4, 2, z, 3, "yellow")
        b.set(x1 - 1, 2, z, "oak_leaves[persistent=true]")
    for x in range(x0 + 2, x1 - 6):
        for z in (mid - 1, mid, mid + 1):
            b.set(x, 1, z, "green_carpet" if z == mid else "white_carpet")
    for x in pews:
        b.fill(x, 1, (mid - 3, mid - 2), stairs("oak", "west"))
        b.fill(x, 1, (mid + 2, mid + 3), stairs("oak", "west"))
    for z in (mid - 3, mid + 3):
        b.banner(x1 - 1, 6, z, "west", "green", ("flower", "yellow"), ("border", "white"))
    b.fill(x0 + 1, (1, 2), (mid + 2, mid + 3), "bookshelf")
    b.set(x0 + 1, 3, mid + 3, "potted_oxeye_daisy")


def b_bakehouse(b):
    x0, x1, z0, z1 = -14, -1, -18, -12
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            b.set(x, 0, z, b.paving)
            if (x in (x0, x1) or z == z0):
                b.fill(x, (0, 4), z, b.stone)
    for x in (x0, -10, -5, x1):
        b.fill(x, (1, 4), z1, log("stripped_dark_oak"))
        b.set(x, 1, z1, "polished_andesite")
        for dx, way in ((1, "west"), (-1, "east")):
            if x0 < x + dx < x1:
                b.set(x + dx, 4, z1, stairs("dark_oak", way, "top"))
    b.fill((x0, x1), 5, z1, log("stripped_dark_oak", "x"))
    b.fill((x0, x1), 5, z0, log("stripped_dark_oak", "x"))
    b.fill(x0, 5, (z0, z1), log("stripped_dark_oak", "z"))
    b.fill(x1, 5, (z0, z1), log("stripped_dark_oak", "z"))
    b.gable((x0, x1), (z0, z1), 6, "x", TILE, timber_end(b, "x", 0, -15, 6), "dark_oak", "dark_oak")
    for x in (-12, -4):
        b.lancet("north", z0, x, (2, 3), 1, "glass_pane", deep=1)
    # Two ovens under one great chimney.
    b.fill((-10, -5), (1, 4), -17, "bricks")
    b.fill((-9, -6), (1, 2), -17, AIR)
    b.fill((-9, -6), 3, -17, stairs("brick", "north", "top"))
    b.set(-9, 1, -17, "furnace[facing=south,lit=true]")
    b.set(-6, 1, -17, "furnace[facing=south,lit=true]")
    b.fill((-8, -7), 1, -17, "campfire[facing=south,lit=true]")
    b.chimney(-7, -16, (5, 14))
    b.set(-7, 1, -14, "anvil[facing=east]")
    b.set(-3, 1, -17, "crafting_table")
    b.set(-2, 1, -17, "barrel[facing=up]")
    b.set(-2, 2, -17, "barrel[facing=south]")
    b.set(-2, 1, -16, "chest[facing=west]")
    b.set(-13, 1, -17, "hay_block[axis=x]")
    b.set(-13, 2, -17, "hay_block[axis=z]")
    b.set(-13, 1, -16, "hay_block[axis=y]")
    b.set(-12, 1, -17, "barrel[facing=up]")
    b.set(-11, 1, -13, "water_cauldron[level=3]")
    b.fill((-4, -3), 1, -13, slab("spruce", "top"))
    b.set(-4, 2, -13, "potted_dandelion")
    for x in (-12, -7, -3):
        b.fill(x, 5, (-17, -13), log("stripped_dark_oak", "z"))
        b.lantern(x, 5, -14, 0)


def b_court(b, green):
    b.fill((-13, 4), 0, (-2, 2), b.paving, put=True)
    for z in range(-11, 11):
        for x in (-3, -2, -1):
            if x == -2 or b.r.random() < 0.8:
                b.put(x, 0, z, b.paving)
    for x in range(-13, 0):
        for z in (-11, -10):
            if z == -11 or b.r.random() < 0.6:
                b.put(x, 0, z, b.paving)

    def lamp(x, z):
        b.set(x, 0, z, "grass_block")
        b.fill(x, (1, 2), z, "willow_fence")
        b.set(x, 3, z, "lantern")
        for dx, dz in WAYS.values():
            if (x + dx + 7, z + dz) not in octo(3) and b.r.random() < 0.6:
                b.set(x + dx, 0, z + dz, "grass_block")
                b.set(x + dx, 1, z + dz, b.pick(("cornflower", 1), ("oxeye_daisy", 1), ("dandelion", 1)))

    arrival(b, -7, 0, "bricks", "smooth_stone", "chiseled_stone_bricks", lamp)
    # The covered walk before the hall.
    for z in range(-9, 9):
        b.put(3, 0, z, b.paving)
        b.put(2, 0, z, b.paving)
        b.put(4, 0, z, b.paving)
    for z in (-9, -6, 2, 5, 8):
        b.fill(2, (1, 3), z, log("stripped_willow"))
        b.set(2, 1, z, "polished_andesite")
    for zs in ((-10, -6), (2, 9)):
        b.fill(2, 4, zs, log("stripped_willow", "z"))
        b.fill(1, 4, zs, slab(TILE))
        b.fill(2, 5, zs, slab(TILE), put=True)
        b.fill(3, 4, zs, slab(TILE, "top"))
        b.fill(3, 5, zs, slab(TILE), put=True)
        b.fill(2, 4, zs, slab(TILE, "top"))
        for z in span(zs):
            b.set(4, 5, z, slab(TILE, "top"))
    for z in (-8, 6):
        b.set(3, 4, z, "willow_planks")
        b.lantern(3, 4, z, 0)
        b.set(4, 1, z, stairs("willow", "east"))
        b.set(4, 1, z - 1, stairs("willow", "east"))
    # The willow over the pond.
    x, z = -9, 7
    for dx in range(-3, 3):
        for dz in range(-1, 3):
            if math.hypot(dx + 0.5, (dz - 0.5) * 1.3) < 2.7:
                b.set(-10 + dx, 0, z + dz, "water")
                b.set(-10 + dx, -1, z + dz, "clay")
    willow(b, -7, 8)
    b.set(-11, 1, 7, "lily_pad")
    b.set(-10, 1, 9, "lily_pad")
    for x, zz in ((-14, 7), (-14, 8), (-12, 10), (-9, 5), (-11, 5)):
        b.set(x, 0, zz, "grass_block")
        b.set(x, 1, zz, b.pick(("fern", 1), ("cornflower", 2), ("oak_leaves[persistent=true]", 1)))
    b.fill((-10, -9), 1, 4, stairs("willow", "north"))
    for x in (-11, -10, -5, -4):
        b.fill(x, 0, -5, "grass_block")
        b.set(x, 1, -5, stairs("willow", "south")) if x < -9 else None
    # Beds of flowers before the bakehouse.
    for x in range(-12, -4):
        for zz in (-8, -7):
            b.set(x, 0, zz, "grass_block")
            b.set(x, 1, zz, b.pick(("cornflower", 2), ("oxeye_daisy", 2), ("dandelion", 1), ("allium", 1)) if zz == -8 else "oak_leaves[persistent=true]" if x % 4 == 0 else b.pick(("azure_bluet", 1), ("oxeye_daisy", 1)))
    b.lawn((-18, 19), (-19, 18), 0.12)
    for z in (-10, 12, 10):
        b.ivy(-20, z, (1, 3), "east")
    for x, z in ((-22, 9), (-22, -9), (-14, 21), (-22, 15)):
        b.set(x, 0, z, "grass_block")
        b.bush(x, z, 1.4)
    for x in (4, 5, 6):
        b.ivy(x, 21, (1, 6), "north")
    for z in (-14, -15):
        b.ivy(12, z, (2 - z % 2, 11), "east")


def willow(b, x, z):
    b.fill(x, (0, 6), z, log("willow"))
    b.set(x + 1, 1, z, log("willow", "x"))
    b.set(x, 5, z + 1, log("willow", "z"))
    b.set(x - 1, 6, z, log("willow", "x"))
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            d = math.hypot(dx, dz)
            for y in range(5, 9):
                if math.hypot(d, (y - 5.4) * 1.5) < 3.7 + b.r.uniform(-0.3, 0.3):
                    b.put(x + dx, y, z + dz, "willow_leaves[persistent=true]")
            if 2.4 < d < 4.1 and b.has(x + dx, 5, z + dz):
                for y in range(4, 4 - b.r.randint(0, 3), -1):
                    b.put(x + dx, y, z + dz, "willow_leaves[persistent=true]")


def b_river(b):
    b.quay(21, (-18, 17), b.stone, "polished_andesite", bay=6)
    for zs in ((-21, -19), (18, 20)):
        for x in (20, 21):
            b.fill(x, (WATER - 2, -1), zs, b.stone)
    for x in range(17, 21):
        for z in range(-12, 12):
            b.put(x, 0, z, b.paving)
    # The loggia: an open walk with a roof on stone arches.
    for z in (-11, -7, 3, 7):
        b.fill(20, (1, 4), z, "polished_andesite")
        b.set(20, 1, z, "stone_bricks")
        for dz, way in ((1, "north"), (-1, "south")):
            b.set(20, 4, z + dz, stairs("stone_brick", way, "top"))
    for zs in ((-12, -6), (2, 8)):
        b.fill(20, 5, zs, "stone_bricks")
        b.fill(21, 5, zs, stairs(TILE, "west"))
        b.fill((18, 20), 6, zs, slab(TILE), put=True)
        b.fill((18, 19), 5, zs, "spruce_planks", put=True)
        for z in range(zs[0] + 2, zs[1], 4):
            b.lantern(19, 5, z, 0)
    b.set(17, 1, 5, stairs("willow", "west"))
    b.set(17, 1, 6, stairs("willow", "west"))
    # Steps to the boathouse.
    b.carve(21, (1, 3), (-3, -1))
    for z in (-4, 0):
        b.fill(21, (1, 2), z, "polished_andesite")
        b.set(21, 3, z, "lantern")
    b.fill((22, 23), (WATER - 2, 0), (-3, -1), b.stone)
    b.fill((22, 23), 0, (-3, -1), "polished_andesite")
    for i in range(1, 6):
        for x in (22, 23):
            z = -1 + i
            b.set(x, -i, z, stairs("stone_brick", "north"))
            b.fill(x, (WATER - 2, -i - 1), z, b.stone)
            for y in range(1 - i, 3):
                b.dig(x, y, z)
    for z in (-3, -2, -1):
        b.set(23, 1, z, "stone_brick_wall")
    b.set(22, 1, -3, "stone_brick_wall")
    boathouse(b, (22, 28), (5, 11))
    b.set(23, 1, -1, "stone_brick_wall")
    tiles(b)


def boathouse(b, xs, zs):
    for x in span(xs):
        for z in span(zs):
            for y in range(DECK + 1, 4):
                if not b.has(x, y, z):
                    b.dig(x, y, z)
            inside = x > xs[0] + 2 and zs[0] + 1 < z < zs[1] - 1
            if not inside:
                b.set(x, DECK, z, slab("spruce", "top"))
            else:
                b.set(x, DECK, z, AIR)
    for x in (xs[0], xs[0] + 3, xs[1]):
        for z in zs:
            b.fill(x, (WATER - 3, DECK + 4), z, log("stripped_dark_oak"))
    y = DECK + 4
    for z in zs:
        b.fill(xs, y, z, log("stripped_dark_oak", "x"))
    b.fill(xs[1], y, zs, log("stripped_dark_oak", "z"))
    b.gable(xs, zs, y + 1, "x", TILE, timber_end(b, "x", 0, (zs[0] + zs[1]) // 2, y + 1), "dark_oak", "dark_oak", ends=(False, True))
    b.lantern(xs[1], y, (zs[0] + zs[1]) // 2, 0)
    b.set(xs[0] + 1, DECK + 1, zs[1] - 1, "barrel[facing=up]")
    b.set(xs[0] + 2, DECK + 1, zs[1] - 1, "barrel[facing=east]")


# ---- C: Misthalin Watch ----

def citadel():
    b = Castle(5, (22, 18))
    trim, sand = "cut_sandstone", "smooth_sandstone"
    gold = (("half_vertical", "blue"), ("rhombus", "white"))
    b.road((-54, -23), 0, 3)
    b.green(-24)
    b.curtain("west", -18, (-14, 14), 7, b.stone, trim, bay=5, shift=1)
    b.curtain("north", -16, (-16, 4), 7, b.stone, trim, shift=2)
    b.curtain("south", 16, (-16, 4), 7, b.stone, trim, shift=2)
    c_terrace(b, trim, sand)
    for z in (-15, 15):
        b.tower(-17, z, 3, 10, b.stone, "cone", trim, bands=(7,), roof="spruce", steep=1)
        b.set(-20, 5, z, "iron_bars")
        b.set(-17, 5, z + (3 if z > 0 else -3), "iron_bars")
    c_keep(b, trim, sand, gold)
    c_barbican(b, trim, sand, gold)
    c_ward(b, trim, sand)
    c_river(b, trim, sand)
    b.shot("c_1_from_the_river", (48, 20, 36), (2, 10.5, -1), 58, clear=8)
    b.shot("c_2_gate_approach", (-51, 7, 9), (-2, 13.5, -0.5), 50, clear=6)
    b.shot("c_3_inside_the_gate", (-14.4, 1 + EYE, 0.5), (6, 11, 0.5), 84)
    b.shot("c_4_courtyard", (-12.2, 8.4, -6.9), (-3.8, 0.9, 4), 80)
    b.shot("c_5_sanctuary", (7.6, 7.0, 2.5), (16.5, 7.6, -0.8), 80)
    b.shot("c_6_bastion", (42, 3, -30), (13, 9.5, -2), 62, clear=5)
    return b


KEEP = 13
COPPER = "waxed_oxidized_cut_copper"


def c_terrace(b, trim, sand):
    """The upper ward: four blocks above the lower one, on a dark foot in the river."""
    for x in range(1, 22):
        for z in range(-15, 16):
            edge = x == 1 or x == 21 or abs(z) == 15
            if edge:
                low = WATER - 2 if x > 16 else 0
                b.fill(x, (low, 3), z, b.dark if x > 7 else b.stone)
                b.set(x, 4, z, trim)
            else:
                b.fill(x, (0, 3), z, "stone")
                b.set(x, 4, z, b.paving)
    # The river front leans, with piers of dark stone.
    for z in range(-15, 16):
        b.fill(22, (WATER - 2, -2), z, b.dark)
        b.set(22, -1, z, stairs("deepslate_brick", "west"))
        if z % 5 == 0:
            b.fill(22, (-1, 2), z, b.dark)
            b.set(22, 3, z, stairs("deepslate_brick", "west"))
            b.fill(23, (WATER - 2, -3), z, b.dark)
            b.set(23, -2, z, stairs("deepslate_brick", "west"))
    for x in range(8, 22):
        for z, way in ((-16, "south"), (16, "north")):
            b.fill(x, (WATER - 2 if x > 16 else 0, 0), z, b.dark)
            b.set(x, 1, z, stairs("deepslate_brick", way))
            if x % 4 == 0:
                b.fill(x, (1, 2), z, b.dark)
                b.set(x, 3, z, stairs("deepslate_brick", way))
    # Parapets.
    for z in range(-15, 16):
        for x in (21, 1):
            if x == 1 and abs(z) < 5:
                continue
            b.set(x, 5, z, b.stone)
            b.set(x, 6, z, b.stone if z % 3 == 0 else slab("stone_brick"))
            if z % 3 == 0:
                b.set(x, 7, z, slab(sand))
    for x in range(1, 22):
        for z in (-15, 15):
            b.set(x, 5, z, b.stone)
            b.set(x, 6, z, b.stone if x % 3 == 0 else slab("stone_brick"))
            if x % 3 == 0:
                b.set(x, 7, z, slab(sand))
    for z in (-14, 14):
        b.tower(19, z, 3, 10, b.stone, trim=trim, bands=(4,), low=WATER - 2, foot=False)
        b.set(22, 7, z, "iron_bars")
        b.set(22, 8, z, "iron_bars")
        b.set(19, 7, z + (3 if z > 0 else -3), "iron_bars")
    # The wall towards the lower ward: blind arches, and the stair between them.
    for z in (-14, -10, -6, 6, 10, 14):
        b.fill(0, (0, 3), z, trim)
        b.set(0, 4, z, stairs("sandstone", "east"))
    for z in (*range(-13, -6), *range(7, 14)):
        if abs(z) != 10:
            b.set(0, 3, z, stairs("stone_brick", "east", "top"))
            b.set(0, 4, z, slab(sand))
    b.fill((-4, 0), (0, 0), (-5, 5), b.stone)
    for i in range(4):
        b.fill(-4 + i, i + 1, (-3, 3), stairs("stone_brick", "east"))
        b.fill((-3 + i, 0), i + 1, (-3, 3), b.stone)
        b.fill(-4 + i, i + 1, 0, stairs("sandstone", "east"))
    b.fill(0, 4, (-3, 3), trim)
    for z in (-4, 4):
        b.fill((-4, 0), (0, 2), z, b.stone)
        b.fill((-4, 0), 3, z, trim)
        b.fill((-2, 0), 4, z, trim)
        b.set(-4, 4, z, "sandstone_wall")
        b.set(-4, 5, z, "lantern")
        b.set(0, 5, z, "sandstone_wall")
        b.set(0, 6, z, "lantern")
        b.set(1, 5, z, "sandstone_wall")


def c_keep(b, trim, sand, gold):
    cx, floor, top = KEEP, 4, 19
    shell, room = octo(8), octo(6)
    for dx, dz in sorted(shell):
        x = cx + dx
        low = WATER - 2 if x > 16 else 0
        if (dx, dz) in room:
            b.set(x, floor, dz, "polished_andesite" if (dx + dz) % 2 else "stone_bricks")
            b.fill(x, (floor + 1, top - 1), dz, AIR)
            b.fill(x, (16, 16), dz, b.stone)
            b.set(x, top, dz, b.stone)
        else:
            b.fill(x, (low, 3), dz, b.dark)
            b.fill(x, (4, top), dz, b.stone)
            for y in (4, 12):
                b.set(x, y, dz, trim)
    # The keep's own foot steps out over the river.
    for dx, dz in sorted(octo(9) - shell):
        x = cx + dx
        if x > 20:
            b.fill(x, (WATER - 2, 4), dz, b.dark)
            b.set(x, 5, dz, stairs("deepslate_brick", inward(dx, dz)))
        else:
            b.set(x, 5, dz, stairs("stone_brick", inward(dx, dz)))
    for dx, dz in sorted(octo(10) - octo(9)):
        if cx + dx > 21:
            b.fill(cx + dx, (WATER - 2, 0), dz, b.dark)
            b.set(cx + dx, 1, dz, stairs("deepslate_brick", inward(dx, dz)))
    # Ribs up the corners, a ring of brackets and the watch above it.
    for dx, dz in ((-9, -4), (-9, 4), (9, -4), (9, 4), (-4, -9), (4, -9), (-4, 9), (4, 9)):
        b.fill(cx + dx, (5 if cx + dx < 21 else 5, 16), dz, trim)
        b.set(cx + dx, 17, dz, stairs("sandstone", inward(dx, dz)))
        b.set(cx + dx, 12, dz, "chiseled_sandstone")
    for dx, dz in sorted(octo(9) - shell):
        b.set(cx + dx, 18, dz, stairs("sandstone", inward(dx, dz), "top"))
        b.set(cx + dx, 19, dz, trim)
    for dx, dz in sorted(rim(octo(9))):
        b.set(cx + dx, 20, dz, b.stone)
        if (dx + dz) % 3 != 0:
            b.set(cx + dx, 21, dz, b.stone)
            b.set(cx + dx, 22, dz, slab(sand))
        else:
            b.set(cx + dx, 21, dz, slab(sand))
    # The lantern crown: timber and glass, lit from inside.
    for dx, dz in sorted(rim(octo(5))):
        post = (abs(dx), abs(dz)) in ((5, 2), (2, 5), (4, 3), (3, 4))
        b.fill(cx + dx, (19, 20), dz, b.stone)
        b.fill(cx + dx, (21, 23), dz, log("stripped_dark_oak") if post else "glass_pane")
        b.set(cx + dx, 21, dz, "dark_oak_planks")
        b.set(cx + dx, 24, dz, "dark_oak_planks")
    for dx, dz in sorted(octo(5) - rim(octo(5))):
        b.set(cx + dx, 24, dz, "dark_oak_planks")
    for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        b.set(cx + dx, 23, dz, "lantern[hanging=true]")
    b.cone(cx, 0, 6, 25, COPPER, 2)
    # Windows: two tiers of tall ones, and slits.
    for z in (-1,):
        b.lancet("east", cx + 8, z, (7, 12), 3, "light_blue_stained_glass_pane", trim, "sandstone")
        b.fill(cx + 8, (9, 11), 0, "white_stained_glass_pane")
        b.lancet("north", -8, cx - 1, (7, 12), 3, "light_blue_stained_glass_pane", trim, "sandstone")
        b.lancet("south", 8, cx - 1, (7, 12), 3, "light_blue_stained_glass_pane", trim, "sandstone")
        b.lancet("west", cx - 8, z, (13, 15), 3, "light_blue_stained_glass_pane", trim, "sandstone")
    # The portal.
    b.carve((cx - 8, cx - 7), (5, 8), (-1, 1))
    for x in (cx - 8, cx - 7):
        b.set(x, 8, -1, stairs("sandstone", "north", "top"))
        b.set(x, 8, 1, stairs("sandstone", "south", "top"))
        b.set(x, 9, 0, trim)
    for z in (-2, 2):
        b.fill(cx - 9, (5, 8), z, trim)
        b.set(cx - 9, 9, z, stairs("sandstone", "south" if z < 0 else "north"))
        b.set(cx - 9, 5, z, "chiseled_sandstone")
    b.set(cx - 9, 9, -1, trim)
    b.set(cx - 9, 9, 1, trim)
    b.set(cx - 9, 9, 0, trim)
    b.set(cx - 9, 10, -1, stairs("sandstone", "south"))
    b.set(cx - 9, 10, 1, stairs("sandstone", "north"))
    b.set(cx - 9, 10, 0, "chiseled_sandstone")
    b.set(cx - 9, 5, -1, AIR)
    b.set(cx - 9, 5, 0, AIR)
    b.set(cx - 9, 5, 1, AIR)
    for z in (-3, 3):
        b.banner(cx - 9, 10, z, "west", "yellow", *gold)
    # The stair turret at its shoulder is what makes the outline.
    b.tower(cx - 6, -8, 2, 24, b.stone, "cone", trim, bands=(12, 19), roof=COPPER, low=4, foot=False)
    for y in (9, 15, 22):
        b.set(cx - 8, y, -8, "iron_bars")
        b.set(cx - 6, y, -10, "iron_bars")
    # The sanctuary: ribs, a vault in steps, the altar on an eight-sided plinth.
    for dx, dz in octo(5):
        b.set(cx + dx, 16, dz, sand)
    for r, y in ((6, 13), (5, 14), (4, 15)):
        for dx, dz in sorted(rim(octo(r))):
            b.set(cx + dx, y, dz, stairs("stone_brick" if r == 5 else "smooth_sandstone", BACK[inward(dx, dz)], "top"))
        for dx, dz in sorted(octo(6) - octo(r)):
            b.set(cx + dx, y, dz, b.stone)
    for dx, dz in ((-6, -3), (-6, 3), (6, -3), (6, 3), (-3, -6), (3, -6), (-3, 6), (3, 6)):
        b.fill(cx + dx, (5, 12), dz, sand)
        b.set(cx + dx, 5, dz, "chiseled_sandstone")
        b.set(cx + dx, 12, dz, "chiseled_sandstone")
    for dx, dz in octo(3):
        edge = (dx, dz) in rim(octo(3))
        b.set(cx + 3 + dx, 5, dz, stairs("smooth_sandstone", inward(dx, dz)) if edge else sand)
    b.set(cx + 4, 6, 0, "oak_prayer_altar[facing=west]")
    b.fill((cx - 6, cx - 1), 5, 0, "blue_carpet")
    for z in (-1, 1):
        b.fill((cx - 6, cx - 1), 5, z, "yellow_carpet")
    for z in (-2, 2):
        b.candles(cx + 4, 6, z, 4)
        b.candles(cx + 3, 6, z, 3, "yellow")
        b.candles(cx + 5, 6, z, 2)
    for dx, dz, n in ((0, 0, 4), (-3, -2, 2), (-3, 2, 2), (2, -3, 2), (2, 3, 2)):
        y = 16 if max(abs(dx), abs(dz)) < 4 else 15
        b.lantern(cx + dx, y, dz, n)
    for z in (-5, 5):
        b.fill((cx - 1, cx + 1), 5, z, stairs("spruce", "north" if z < 0 else "south"))
    b.set(cx - 4, 5, -4, "chest[facing=south]")
    b.fill(cx - 3, (5, 6), 5, "bookshelf")


def c_barbican(b, trim, sand, gold):
    for z in (-6, 6):
        b.tower(-19, z, 3, 11, b.stone, trim=trim, bands=(7,))
        for y in (3, 4, 9):
            b.set(-22, y, z, "iron_bars")
        b.set(-22, 5, z, trim)
        b.banner(-23, 10, z, "west", "yellow", *gold)
        b.flag(-19, 12, z, "yellow", *gold)
    b.fill((-19, -15), (0, 9), (-3, 3), b.stone)
    b.carve((-19, -15), (1, 5), (-2, 2))
    for x in range(-19, -14):
        b.fill(x, 0, (-2, 2), b.paving)
        for z in (-2, 2):
            b.set(x, 5, z, stairs("stone_brick", "north" if z < 0 else "south", "top"))
    # An arch in three steps, each further out.
    for x, h in ((-20, 6), (-14, 6)):
        for z in (-3, 3):
            b.fill(x, (0, h - 1), z, trim)
            b.set(x, 0, z, b.stone)
            b.set(x, 1, z, "chiseled_sandstone")
        b.set(x, 5, -2, stairs("sandstone", "north", "top"))
        b.set(x, 5, 2, stairs("sandstone", "south", "top"))
        b.fill(x, 6, (-3, 3), trim)
        b.set(x, 6, 0, "chiseled_sandstone")
        b.set(x, 7, -3, stairs("sandstone", "south"))
        b.set(x, 7, 3, stairs("sandstone", "north"))
        b.fill(x, 7, (-2, 2), b.stone)
        for z in range(-3, 4):
            b.set(x, 8, z, stairs("sandstone", "east" if x < -18 else "west", "top"))
            b.set(x, 9, z, trim)
            b.set(x, 10, z, b.stone)
            b.set(x, 11, z, b.stone if z % 2 == 0 else slab(sand))
            if z % 2 == 0:
                b.set(x, 12, z, slab(sand))
        for z in (-2, 2):
            b.set(x, 8, z, stairs("sandstone", "east" if x < -18 else "west", "top"))
    b.fill((-19, -15), 10, (-3, 3), slab("smooth_stone"))
    b.lantern(-17, 6, 0, 0)
    b.fill(-18, 5, (-1, 1), "iron_bars")


def c_ward(b, trim, sand):
    for x in range(-14, -4):
        for z in range(-3, 4):
            if abs(z) < 3 or b.r.random() < 0.6:
                b.put(x, 0, z, b.paving)
    for x in (-3, -2, -1):
        for z in (*range(-14, -5), *range(6, 15)):
            if x > -3 or b.r.random() < 0.7:
                b.put(x, 0, z, b.paving)
    for z in range(4, 8):
        for x in (-5, -4):
            b.put(x, 0, z, b.paving)

    def lamp(x, z):
        b.set(x, 0, z, trim)
        b.set(x, 1, z, "chiseled_sandstone")
        b.set(x, 2, z, "sandstone_wall")
        b.set(x, 3, z, "lantern")

    arrival(b, -9, 0, trim, "smooth_stone", "chiseled_sandstone", lamp)
    # The forge: a bay in the wall of the terrace.
    b.carve((1, 5), (1, 3), (7, 9))
    b.carve((1, 5), (1, 3), (11, 13))
    b.carve((0, 0), (1, 2), (7, 9))
    b.carve((0, 0), (1, 2), (11, 13))
    for z in (*range(7, 10), *range(11, 14)):
        b.fill((1, 4), 0, z, b.paving)
        b.fill((1, 5), 4, z, b.paving)
        b.set(1, 4, z, trim)
    b.carve((2, 4), (1, 3), 10)
    for z in range(7, 14):
        b.fill((2, 4), (1, 3), z, AIR)
        b.fill(5, (1, 3), z, "bricks" if z < 10 else b.stone)
        b.fill((2, 4), 0, z, b.paving)
    b.fill(1, (0, 3), 10, trim)
    for z, way in ((7, "north"), (9, "south"), (11, "north"), (13, "south")):
        b.set(0, 3, z, stairs("sandstone", way, "top"))
        b.set(1, 3, z, stairs("sandstone", way, "top"))
    for z in (8, 12):
        b.set(0, 3, z, AIR)
        b.set(0, 4, z, trim)
    b.set(4, 1, 7, "furnace[facing=west,lit=true]")
    b.set(4, 1, 9, "furnace[facing=west,lit=true]")
    b.set(4, 1, 8, "campfire[facing=west,lit=true]")
    b.fill(4, 3, (7, 9), stairs("brick", "east", "top"))
    b.set(-1, 1, 10, "anvil[facing=north]")
    b.set(-1, 0, 10, "polished_andesite")
    b.set(4, 1, 12, "crafting_table")
    b.set(4, 1, 13, "barrel[facing=up]")
    b.set(4, 2, 13, "barrel[facing=west]")
    b.set(4, 1, 11, "barrel[facing=up]")
    b.set(-1, 1, 14, "water_cauldron[level=3]")
    b.lantern(2, 4, 8, 0)
    b.lantern(2, 4, 12, 0)
    b.chimney(3, 8, (5, 7), b.stone, trim)
    # The guards' shed on the north wall, with the wayfarers' chest.
    x0, x1, z0, z1 = -13, -5, -13, -10
    b.fill((x0, x1), 0, (z0, z1), "spruce_planks")
    for x in (x0, -9, x1):
        b.fill(x, (1, 3), z1, log("stripped_dark_oak"))
        b.set(x, 1, z1, trim)
    b.fill((x0, x1), 4, z1, log("stripped_dark_oak", "x"))
    for i, z in enumerate((z1 + 1, z1, z1 - 1, z1 - 2, z1 - 3)):
        b.fill((x0 - 1, x1 + 1), 4 + (i + 1) // 2, z, slab("spruce", "bottom" if i % 2 else "top"), put=True)
    for x in (x0, x1):
        b.fill(x, (1, 4), z0, log("stripped_dark_oak"))
        b.fill(x, 5, (z0, z0 + 1), "spruce_planks")
        b.fill(x, 4, (z0, z1), log("stripped_dark_oak", "z"))
    b.set(-10, 1, z0, "chest[facing=south]")
    b.set(-12, 1, z0, "barrel[facing=up]")
    b.set(-12, 2, z0, "barrel[facing=south]")
    b.set(-11, 1, z0, "barrel[facing=south]")
    b.fill((-8, -7), 1, -12, slab("spruce", "top"))
    b.fill((-8, -7), 1, z0, stairs("spruce", "north"))
    b.candles(-8, 2, -12, 3)
    b.lantern(-11, 4, z1, 0)
    b.lantern(-7, 4, z1, 0)
    # A well in the south, a tree, lawns.
    for dx, dz in octo(2):
        edge = (dx, dz) in rim(octo(2))
        b.set(-10 + dx, 0, 9 + dz, "stone_bricks" if edge else "water")
        b.set(-10 + dx, -1, 9 + dz, "stone_bricks")
        if edge:
            b.set(-10 + dx, 1, 9 + dz, trim if (dx + dz) % 2 else sand)
        else:
            b.set(-10 + dx, 1, 9 + dz, "water")
    b.set(-10, 0, 9, trim)
    b.set(-10, 1, 9, trim)
    b.set(-10, 2, 9, "sandstone_wall")
    b.set(-10, 3, 9, "chiseled_sandstone")
    b.set(-10, 4, 9, "lantern")
    for z, way in ((-6, "south"),):
        b.fill((-8, -7), 1, z, stairs("spruce", "north"))
    b.fill((-7, -6), 1, 13, stairs("spruce", "south"))
    b.lawn((-16, 0), (-14, 14), 0.12)
    for z in (-13, -12, -8, -7):
        b.set(-1, 0, z, "grass_block")
        b.set(-1, 1, z, b.pick(("cornflower", 1), ("oak_leaves[persistent=true]", 1), ("dandelion", 1)))
    for x, z in ((-15, 12), (-15, -7), (-4, 13)):
        b.bush(x, z, 1.2)
    b.ivy(-19, -12, (1, 5), "east")
    b.ivy(-19, 11, (2, 5), "east")
    for x, low in ((-9, 2), (-8, 1), (-1, 3), (0, 1)):
        b.ivy(x, 17, (low, 5), "north")
        b.ivy(x, -17, (low, 5), "south")
    for x, z in ((-24, 11), (-23, -11), (-8, 19), (4, 19), (-8, -19), (3, -19)):
        b.set(x, 0, z, "grass_block")
        b.bush(x, z, 1.4)
    # Planters and seats on the upper terrace.
    for z in (-12, 12):
        for x in (6, 7, 8, 11, 12, 13):
            b.set(x, 5, z, "oak_leaves[persistent=true]" if x % 2 else "flowering_azalea_leaves[persistent=true]")
            b.set(x, 4, z, "grass_block")


def c_river(b, trim, sand):
    # Stairs in the bastion's north flank, from the terrace down to the water.
    b.carve(21, (5, 7), (-10, -9))
    for z in (-11, -8):
        b.fill(21, (5, 6), z, trim)
        b.set(21, 7, z, "lantern")
    b.fill((22, 24), (WATER - 2, 3), (-10, -9), b.dark)
    b.fill((22, 24), 4, (-10, -9), trim)
    for i in range(1, 10):
        z, y = -10 - i, 4 - i
        for x in (23, 24):
            b.fill(x, (WATER - 2, y - 1), z, b.dark)
            b.set(x, y, z, stairs("stone_brick", "south"))
            for up in range(y + 1, 6):
                b.dig(x, up, z)
        b.fill(22, (WATER - 2, y), z, b.dark, put=True)
    b.fill(25, (WATER - 2, 4), (-10, -9), b.dark)
    # What holds the bank behind the stairs.
    b.fill(22, (WATER - 2, -1), (-19, -16), b.dark)
    b.fill(22, 0, (-19, -16), trim)
    b.fill(21, (WATER - 2, -1), (-20, -18), b.dark)
    b.fill((21, 25), (WATER - 2, -3), -24, b.dark)
    b.fill(21, (WATER - 2, -3), (-23, -21), b.dark)
    for z in (-10, -9):
        b.set(25, 5, z, "stone_brick_wall")
    b.set(25, 4, -10, trim)
    b.set(25, 4, -9, trim)
    b.fill((22, 25), (WATER - 2, DECK - 1), (-23, -20), b.dark)
    b.fill((22, 25), DECK, (-23, -20), trim)
    for x in range(22, 26):
        for z in range(-23, -19):
            for y in range(DECK + 1, 2):
                b.dig(x, y, z)
    for x, z in ((25, -23), (22, -23)):
        b.set(x, DECK + 1, z, trim)
        b.set(x, DECK + 2, z, "sandstone_wall")
        b.set(x, DECK + 3, z, "lantern")


# ---- D: Lumford Gatehouse with the chapel of Willowbank Manor ----

# ---- D: A with a chapel in its keep ----
#
# The outside is that of A. Inside, a nave between two arcades takes the place of the hall, x 6 to 16, and goes up through the
# empty floor above it. Everything in it is of A's own materials: grey stone, white bands, spruce, dark oak and blue cloth.

NAVE = 5  # The row of the arcades, to both sides of the middle.
BAYS = (7, 11, 15)  # In line with the buttresses outside.
BLUE = ("rhombus", "white"), ("border", "yellow")


def d_chapel(b, trim):
    """Runs after all of A, so that chance gives every block outside the same stone as in A."""
    b.carve((6, 16), (3, 17), (-7, 7))
    d_arcades(b, trim)
    d_ceiling(b)
    d_sanctuary(b, trim)
    d_pews(b)
    d_aisles(b)


def d_arcades(b, trim):
    """Pillars, arches three wide, a white band above them like those of the walls, and the ceilings of the aisles."""
    for x in range(6, 17):
        for z, out in ((-NAVE, -1), (NAVE, 1)):
            b.fill(x, (9, 17), z, "stone_bricks")
            b.set(x, 9, z, trim)
            for zz in (z + out, z + 2 * out):
                b.set(x, 10, zz, "spruce_planks")
            if x in BAYS:
                b.fill(x, (3, 8), z, trim)
                b.set(x, 3, z, "chiseled_stone_bricks")
                for zz in (z + out, z + 2 * out):
                    b.set(x, 9, zz, log("stripped_dark_oak", "z"))
    for z in (-NAVE, NAVE):
        for x in BAYS:
            for dx, way in ((-1, "east"), (1, "west")):
                b.set(x + dx, 8, z, stairs("stone_brick", way, "top"))
    # The band goes on over the door.
    b.fill(5, 9, (-4, 4), trim)


def d_ceiling(b):
    """A coved ceiling of boards, high enough for the star, on arched braces, with one whole truss over the pews."""
    under = (17, 17, 17, 16, 15)  # Its height from the middle out.
    for x in range(6, 17):
        rib = x in BAYS[:2]
        for s in range(5):
            for z, way in ((-s, "north"), (s, "south")):
                if s < 3:
                    b.set(x, 17, z, log("stripped_dark_oak", "z" if rib else "x") if rib or s == 0 else "spruce_planks")
                else:
                    b.set(x, under[s], z, stairs("dark_oak" if rib else "spruce", way, "top"))
                    b.fill(x, (under[s] + 1, 17), z, "spruce_planks")
                if rib and s > 1:
                    b.set(x, under[s] - 1, z, stairs("dark_oak", way, "top"))
    x = BAYS[1]
    b.fill(x, 14, (-4, 4), log("stripped_dark_oak", "z"))
    b.fill(x, (15, 16), 0, log("stripped_dark_oak"))
    for z, way in ((-1, "south"), (1, "north")):
        b.set(x, 15, z, stairs("dark_oak", way))
        b.set(x, 16, z, stairs("dark_oak", BACK[way], "top"))
    for z, way in ((-4, "north"), (4, "south")):
        b.set(x, 13, z, stairs("dark_oak", way, "top"))
    for z in (-3, 3):
        b.lantern(BAYS[0], 15, z, 6)
        b.lantern(x, 14, z, 5)
        b.set(x, 15, z, "lantern")  # Light for the star and the boards.


# Whole blocks (#), slabs in the lower half (_), and stairs that lack one corner: the lower left (\\), lower right (/) or upper
# outer one (J on the left, L on the right).
STAR = ("   _   ",
        "   #   ",
        "___#___",
        " \\###/ ",
        "  ###  ",
        " J/ \\L ")


def d_star(b, trim):
    """A white star before blue cloth, over the window. The cloth lies in the inner layer of the wall, unseen from the river."""
    b.fill(17, 10, (-3, 3), trim)
    for row, line in enumerate(STAR):
        for z, kind in enumerate(line, -3):
            y = 16 - row
            b.set(17, y, z, "blue_wool")
            if kind != " ":
                b.set(16, y, z, {"#": "smooth_quartz", "_": slab("smooth_quartz"),
                                 "J": stairs("smooth_quartz", "south"), "L": stairs("smooth_quartz", "north"),
                                 "\\": stairs("smooth_quartz", "south", "top"),
                                 "/": stairs("smooth_quartz", "north", "top")}[kind])
    for z in (-4, 4):
        b.fill(16, (10, 14), z, "stone_bricks")
        b.set(16, 9, z, stairs("stone_brick", "east", "top"))


def d_sanctuary(b, trim):
    """The altar on two steps before A's middle window to the river, and over it a white star on blue."""
    b.fill(13, 3, (-4, 4), stairs("polished_diorite", "east"))
    b.fill((14, 16), 3, (-4, 4), trim)
    b.fill(14, 4, (-2, 2), stairs("polished_diorite", "east"))
    b.fill((15, 16), 4, (-2, 2), trim)
    d_star(b, trim)
    b.carve(18, (7, 8), 0)  # A has two loose panes here, which look like a stick before the window.
    # A pillar with a banner on each side of the window.
    for z in (-3, 3):
        b.set(16, 4, z, "chiseled_stone_bricks")
        b.fill(16, (5, 7), z, trim)
        b.set(16, 8, z, stairs("polished_diorite", "east", "top"))
        b.set(16, 9, z, "lantern")
        b.banner(15, 7, z, "west", "blue", *BLUE)
    b.set(15, 5, 0, "oak_prayer_altar[facing=west]")
    for z in (-2, 2):
        b.set(16, 5, z, "chiseled_stone_bricks")
        b.candles(16, 6, z, 4)
        b.candles(15, 5, z, 3, "yellow")
    b.set(14, 4, -4, "chiseled_stone_bricks")
    b.candles(14, 5, -4, 4)
    b.set(14, 4, 4, "lectern[facing=west]")


def d_pews(b):
    for x in range(6, 13):
        for z in (-1, 0, 1):
            b.set(x, 3, z, "blue_carpet" if z == 0 else "white_carpet")
    for x in (8, 10, 12):
        b.fill(x, 3, (-4, -2), stairs("spruce", "west"))
        b.fill(x, 3, (2, 4), stairs("spruce", "west"))
    for z, way in ((-4, "south"), (4, "north")):
        b.banner(11, 8, z, way, "blue", *BLUE)
    # A font beside the door, and books on the other side.
    b.set(6, 3, -3, "water_cauldron[level=3]")
    b.fill(6, 3, (3, 4), "bookshelf")
    b.set(6, 4, 4, "potted_cornflower")
    b.candles(6, 4, 3, 2)


def d_aisles(b):
    """A vestry with the second chest at the end of the north aisle, and a shrine at that of the south one."""
    b.set(16, 3, -7, "barrel[facing=up]")
    b.candles(16, 4, -7, 2)
    b.set(16, 3, -6, "chest[facing=west]")
    b.fill((14, 15), 3, -7, "bookshelf")
    b.set(14, 4, -7, "potted_oxeye_daisy")
    b.fill(16, 3, (6, 7), "chiseled_stone_bricks")
    b.candles(16, 4, 6, 3, "yellow")
    b.candles(16, 4, 7, 4)
    b.set(15, 3, 7, "potted_cornflower")
    for x in (9, 13):
        for z in (-6, 6):
            b.lantern(x, 10, z, 0)


def d_landing(b):
    """Two blocks narrower than that of A, so that all of D fits one template."""
    for p in [p for p in b.blocks if p[0] > 25]:
        b.drop(*p)
    for z in (-15, -9):
        b.fill(25, (WATER - 3, DECK + 1), z, log("spruce"))
        b.set(25, DECK + 2, z, "lantern")


def d_shots(b):
    b.shot("d_1_from_the_river", (45, 19, 36), (1, 7.5, -1), 54, clear=8)
    b.shot("d_2_gate_approach", (-49, 7, 9), (-4, 10.5, -0.5), 48, clear=6)
    b.shot("d_3_courtyard", (-11.6, 9.4, 6), (4, 8.6, -1.4), 84)
    b.shot("d_4_keep_entrance", (-9.5, 1 + EYE, 0.5), (4, 7, 0.5), 76)
    b.shot("d_5_chapel_from_the_door", (5.4, 3 + EYE, 0.5), (17, 8.2, 0.5), 84)
    b.shot("d_6_chapel_altar", (8.2, 7.2, 1.7), (17, 9.7, 0.4), 78)
    b.shot("d_7_river_face", (49, 7, 5), (19, 8.5, 0.5), 50, clear=6)
    b.shot("d_8_quay", (40, 5, -31), (13, 11, -3), 66, clear=5)
    b.shot("d_9_from_the_altar", (14.4, 5 + EYE, 0.5), (4, 8, 0.5), 80)
    b.shot("d_0_altar_cloth", (13.4, 6.4, 0.9), (15.5, 5.6, 0.5), 50)


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    # Without those of 26.1.2 alone.
    OURS.update(p.stem for p in (ROOT / "common/src/main/resources/assets/wildycraft/blockstates").glob("*.json"))
    known = []
    for version in ("26.1.2", "1.20.1"):
        with zipfile.ZipFile(CACHE / version / "minecraft-client.jar") as jar:
            known.append({"minecraft:" + Path(n).stem for n in jar.namelist() if n.startswith("assets/minecraft/blockstates/")}
                         | {"wildycraft:" + n for n in OURS})
    for name, build in (("a", gatehouse_keep), ("b", manor), ("c", citadel),
                        ("d", lambda: gatehouse_keep(True))):
        build().write(out / (name + ".txt"), *known)


if __name__ == "__main__":
    main()
