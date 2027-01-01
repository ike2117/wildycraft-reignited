"""The whole village as it ships, for the owner to look at: every building of desert_village.py once, along lanes as the game might lay them."""
import json
import subprocess
import sys
from pathlib import Path

from common import DAY, Blocks, Village
import option_a

# As PADS in common.py: the level ground of each building, its middle, and where its front looks.
PLAN = {
    "market_square": ((-9, -9, 9, 9), (0, 0), "south"),
    "sanctuary": ((-10, -33, 10, -10), (0, -22), "south"),
    "merchant": ((6, 13, 19, 25), (13, 19), "west"),
    "courtyard_house": ((-18, 12, -6, 24), (-12, 18), "east"),
    "smithy": ((7, 29, 19, 43), (13, 36), "west"),
    "mason": ((-20, 29, -7, 42), (-13, 35), "east"),
    "spice_store": ((19, -17, 31, -3), (25, -10), "south"),
    "terrace_house": ((-27, -15, -15, -3), (-21, -9), "south"),
    "low_house": ((-33, 3, -23, 13), (-28, 8), "north"),
}
# What a name says below the picture, and whether the owner has seen the building before.
LABELS = {
    "1_overview": "The whole village: all nine buildings",
    "2_square": "Market square",
    "3_sanctuary": "Sanctuary with the round dome A (approved)",
    "4_smithy": "NEW: Smithy - forge under a copper vault, working chimney, domed room",
    "5_spice_store": "NEW: Spice store - granary tower, wind tower, porch of spices",
    "6_terrace_house": "NEW: Terrace house - stair over an arch to a shaded roof terrace",
    "7_mason": "Mason - arcades all round, tiled portal, stone pyramid, crane",
    "8_low_house": "Low house - flat roof with an awning, door in a pointed arch",
    "9_merchant": "Merchant",
    "10_courtyard_house": "Courtyard house",
    "11_stall": "A stall on the square",
    "12_shopfront": "The merchant's shopfront",
}
SHOTS = (
    # name, building whose floor heights count from, eye, target, field of view, time of day
    ("1_overview", "market_square", (-46, 36, 58), (-1, 2, 8), 50, DAY),
    ("2_square", "market_square", (-1.5, 5.0, 14.5), (0.8, 5.4, -4), 74, DAY),
    ("3_sanctuary", "sanctuary", (14.5, 8, -2), (-1.2, 13, -21), 70, DAY),
    ("4_smithy", "smithy", (-4, 6.5, 47), (13, 6.3, 35.5), 60, DAY),
    ("5_spice_store", "spice_store", (16, 6.5, 9), (25.5, 9, -9), 64, DAY),
    ("6_terrace_house", "terrace_house", (-15, 9, 10), (-21.5, 7.8, -8), 64, DAY),
    ("7_mason", "mason", (3.5, 7, 45), (-12.5, 6.9, 35.5), 66, DAY),
    ("8_low_house", "low_house", (-36, 7, -5), (-27.8, 5.6, 8), 58, DAY),
    ("9_merchant", "merchant", (-3, 4.6, 29.5), (11.5, 7.4, 18), 70, DAY),
    ("10_courtyard_house", "courtyard_house", (3.5, 4.6, 27.5), (-12, 4.6, 17), 70, DAY),
    ("11_stall", "market_square", (-9.3, 3.5, 0.3), (-5, 2.9, -6.4), 64, DAY),
    ("12_shopfront", "merchant", (2.6, 3.4, 25.6), (10.6, 3.5, 18.4), 66, DAY),
    # To check the other sides and the rooms.
    ("x1_smithy_back", "smithy", (31, 10, 25), (13, 6, 36), 62, DAY),
    ("x2_smithy_forge", "smithy", (8.5, 3.6, 38.6), (18, 3, 38.5), 80, DAY),
    ("x3_spice_back", "spice_store", (42, 12, -26), (25, 7, -10), 62, DAY),
    ("x4_spice_porch", "spice_store", (21.5, 3.2, 2), (21.5, 2.2, -7), 76, DAY),
    ("x5_terrace_roof", "terrace_house", (-8, 13.5, -7), (-20, 8, -9), 70, DAY),
    ("x6_mason_back", "mason", (-33, 10, 48), (-13, 6.3, 35.5), 62, DAY),
    ("x7_low_back", "low_house", (-38, 8, 21), (-28, 4, 8), 62, DAY),
    ("x9_mason_yard", "mason", (2, 5, 24.5), (-12, 4.4, 34), 62, DAY),
    ("x10_stall_behind", "market_square", (9.5, 3.4, 12), (5, 3, 6), 64, DAY),
    ("x8_street", "market_square", (0.5, 4.5, 56), (0, 8, 0), 62, DAY),
)
LAMPS = ((10, 10), (-4, 27), (4, 52), (11, 3), (-12, 3), (-42, 3), (33, -3), (4, 27))
TREES = {(34, 12): 7, (-42, -12): 6, (-46, 20): 5, (24, 51): 6, (38, -12): 5, (-16, -22): 7}
LANES = (("south", [(0, 9), (0.4, 18), (-0.6, 30), (0.6, 42), (0, 56)], 1.9), ("east", [(9, 0), (16, -0.6), (26, 0.6), (38, 0)], 1.7),
         ("west", [(-9, 0), (-18, 0.6), (-28, -0.6), (-38, 0)], 1.7), ("merchant", [(2, 19), (3, 19)], 1.2), ("court", [(-2, 19), (-3, 19)], 1.2),
         ("smithy", [(2, 39), (3, 39)], 1.2), ("mason", [(-2, 38), (-3, 38)], 1.2),
         )
MOBS = (
    ("villager", -3.4, -3.8, 1, "market_square", -130, "mason"),
    ("villager", 4.6, 3.4, 1, "market_square", 60, "shepherd"),
    ("iron_golem", -5.5, 0.8, 1, "market_square", -60, None),
    ("camel", 7.5, -2.5, 1, "market_square", 130, None),
    ("villager", 9.5, 40.5, 1, "smithy", 70, "weaponsmith"),
    ("villager", 20.5, -4.0, 1, "spice_store", 10, "farmer"),
    ("villager", -18.4, -8.6, 6, "terrace_house", -60, "leatherworker"),
    ("villager", -10.0, 33.0, 1, "mason", -70, "mason"),
    ("villager", -28.0, 3.6, 1, "low_house", -150, "fletcher"),
    ("villager", 5.0, 12.0, 1, "-", 140, "cartographer"),
    ("villager", 0.0, -24.0, 1, "sanctuary", 30, "none"),
)


# The name of a list: the kind of awning that it shows, and None for the one that ships.
AWNINGS = {"full": None, "awninga": "A", "awningb": "B", "awningc": "C"}


def village(lane, name="full"):
    """lane: what lays a lane, in generate.py."""
    v = Village(name, option_a.WOOD, option_a.GROUND)
    v.plan = PLAN
    made = json.loads(subprocess.run([sys.executable, "-B", str(Path(__file__).with_name("shipped.py")), *filter(None, [AWNINGS[name]])], capture_output=True, text=True, check=True).stdout)
    if set(made) != set(PLAN):
        raise ValueError("these have no place or are not there: %s" % (set(made) ^ set(PLAN)))
    for pad, blocks in made.items():
        b = Blocks(1)
        for x, y, z, block in blocks:
            block = block.replace("minecraft:chain[", "minecraft:iron_chain[")
            b.blocks[(x, y, z)] = block
        v.place(pad, b, False)
    b = Blocks(3)
    for way, points, wide in LANES:
        lane(v, way, points, wide, option_a.track, b)
    v.props += [(at, option_a.lamp()) for at in LAMPS] + [(at, option_a.palm(high)) for at, high in TREES.items()]
    for kind, x, z, up, pad, yaw, job in MOBS:
        v.mobs.append((kind, x, z, up, pad, yaw, "VillagerData:{type:desert,profession:%s,level:3}" % job if job else ""))
    for shot in SHOTS:
        v.shots.append(shot)
        (ex, _, ez), (tx, _, tz) = shot[2:4]
        v.views += [(round(ex + (tx - ex) * i / 6), round(ez + (tz - ez) * i / 6), 7) for i in range(5)]
    return v
