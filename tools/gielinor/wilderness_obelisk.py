"""The Wilderness's obelisk, block by block: four lantern posts around a square of violet signs, to be teleported from some day.

x is east, y up and z south, with the middle of the deck at 0, 0. y 0 is the ground's top block and the deck lies on it at y 1. Everything
is the same on all four sides but the worn stones around it. They are drawn at random in a fixed order: one draw more or less changes all
that come after it. The owner picked this look from prototypes/wilderness-landmarks (od7), so compare its pictures after any change.
"""
import random

FI = "forinthry_"
# How far the rim of the deck and the posts are from its middle. The way between the feet of two posts is five blocks wide.
EDGE = 5
POST = 4
TILES = 2
# From the deck up, on a foot of stairs.
POST_BLOCKS = (FI + "stone", "obelisk_trident_runestone", "obelisk_eye_runestone", FI + "pillar[axis=y]", "obelisk_lantern", "obelisk_capstone")
SIDES = ((1, 0), (-1, 0), (0, 1), (0, -1))
# Where the worn stones begin, and how far they go on.
PATH, PATH_LENGTH = 7, 4


def stairs(kind, facing):
    return "%s_stairs[facing=%s,half=bottom]" % (kind, facing)


def deck(blocks):
    """Eleven by eleven blocks with a ring of tiles, and steps on each side."""
    for x in range(-EDGE, EDGE + 1):
        for z in range(-EDGE, EDGE + 1):
            far = max(abs(x), abs(z))
            blocks[x, 1, z] = {EDGE: FI + "bricks", TILES: "obelisk_inlay_tile", 0: "obelisk_eye_runestone"}.get(far, FI + "stone")
    out, corner = EDGE + 1, EDGE - 1
    for side, dx, dz in (("north", 0, 1), ("south", 0, -1), ("west", 1, 0), ("east", -1, 0)):
        for along in range(-corner, corner + 1):
            step = "deepslate_brick_slab[type=bottom]" if abs(along) == corner else stairs("deepslate_brick", side)
            blocks[dx * out + dz * along, 1, dz * out + dx * along] = step


def post(blocks, x, z):
    """One block wide. The stairs of its foot lean on it, and the game turns their corners."""
    for side, corner, dx, dz in (("south", (-1, -1), 0, -1), ("west", (1, -1), 1, 0), ("north", (1, 1), 0, 1), ("east", (-1, 1), -1, 0)):
        for ax, az in (corner, (dx, dz)):
            blocks[x + ax, 2, z + az] = stairs("forinthry_stone", side)
    for y, block in enumerate(POST_BLOCKS, 2):
        blocks[x, y, z] = block


def ground(blocks, r):
    """Solid stone below the deck and its steps, and what is left of the paths that led to it."""
    for x, z in {(x, z) for x, y, z in blocks if y == 1}:
        blocks[x, 0, z] = FI + "stone"
    for dx, dz in SIDES:
        for out in range(PATH_LENGTH):
            for side in range(-2, 3):
                place = dx * (PATH + out) + dz * side, 0, dz * (PATH + out) + dx * side
                if r.random() < 0.75 - 0.17 * out - 0.08 * abs(side):
                    blocks[place] = r.choices((FI + "stone", "cracked_forinthry_bricks", FI + "bricks"), (4, 3, 2))[0]


def build():
    """The obelisk as {(x, y, z): block}."""
    blocks = {}
    deck(blocks)
    for x in (-POST, POST):
        for z in (-POST, POST):
            post(blocks, x, z)
    ground(blocks, random.Random(60))
    return blocks
