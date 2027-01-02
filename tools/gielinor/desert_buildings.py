"""The buildings of the villages of the Kharidian Desert, after Al Kharid: pale stone and limewash, turquoise domes of copper, wind towers and pierced
screens. Nothing in them is from a template of Minecraft's or from RuneScape's maps.

Each function draws one with its front to the south (+z) around its own middle; y 0 is the ground. desert_village.py says how much ground each has.
All domes are round: `round_dome` makes them from whole rings.
"""
import math

from desert_drawing import HUNG, TEAL, WEATHERED, Blocks, arch, full, screen, slab, stairs, star
from village_drawing import LANTERN, ROD, WAYS, inward, log, octo, rim

STONE = "smooth_sandstone"
# Kept free on the square, for the camel: 3 x 3, with the lane to the east beside it.
BARE = [(x, z) for x in (6, 7, 8) for z in (-4, -3, -2)]


# ---- Copper ----


def ribbed(cx, cz):
    """Eight ribs that run up a dome without a break and taper towards its point, over older copper between them."""
    def kind(x, z):
        along, across = sorted((abs(x - cx), abs(z - cz)))
        away = math.hypot(along, across)
        straight = along <= (1 if away > 5.6 else 0.5)
        slanted = across - along <= (1 if away > 4.6 else 0)
        return TEAL if straight or slanted or away < 1.5 else WEATHERED
    return kind


def plain(x, z):
    return TEAL


def gored(cx, cz):
    """Eight ribs of the same angle all the way up, so that they narrow with the dome."""
    def kind(x, z):
        away = math.hypot(x - cx, z - cz)
        return TEAL if away < 2.3 or math.cos(8 * math.atan2(z - cz, x - cx)) > 0.1 else WEATHERED
    return kind


# The great dome of the sanctuary, as rings of Blocks.round_dome: a round belly, then a hollow curve into a short point. Rings that meet have the same
# outline, as others leave stubs, and the sides stand upright for two blocks at most.
GREAT = [(4.5, "under"), (5.5, "under"), (6.5, None), (6.5, "under"), (7.5, None), (6.5, "stairs"), (6.5, None), (5.5, "stairs"), (4.5, "stairs"),
         (3.5, "slab"), (2.5, "stairs"), (1.5, "stairs"), (1.5, None), (0.5, "stairs"), (0.5, None)]
# The dome of the market, seven blocks wide, and the small one over a stair or on posts, five wide.
BULB = [(2.5, "under"), (3.5, None), (2.5, "stairs"), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)]
BUD = [(1.5, "under"), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)]


# ---- Parts ----


def finial(b, x, y, z, gold=True):
    """Puts a point on whatever is highest here."""
    b.tip(x, y, z, *(["yellow_concrete"] if gold else []), "sandstone_wall", ROD)


def crown(b, xs, zs, y, every=4, skip=()):
    """Stepped merlons on a parapet around a flat roof."""
    for x in range(xs[0], xs[1] + 1):
        for z in range(zs[0], zs[1] + 1):
            if (x in xs or z in zs) and (x, z) not in skip:
                t = (x - xs[0]) if z in zs else (z - zs[0])
                b.put(x, y, z, full(STONE))
                if (x in xs and z in zs) or t % every == 0:
                    b.put(x, y + 1, z, full(STONE))
                    b.put(x, y + 2, z, slab(STONE))
                elif t % every in (1, every - 1):
                    b.put(x, y + 1, z, slab(STONE))


def wind_tower(b, cx, cz, y, high, vent=4):
    """A tall shaft whose open slots catch the wind, with the ends of its beams showing."""
    b.fill((cx - 1, cx + 1), (y, y + high), (cz - 1, cz + 1), b.lime)
    low = y + high - vent
    b.carve(cx, (low, low + vent - 2), cz)
    for side, (dx, dz) in WAYS.items():
        x, z = cx + dx, cz + dz
        for yy in range(low, low + vent - 1):
            b.set(x, yy, z, screen(side))
        b.set(x + dx, low - 2, z + dz, log("x" if dx else "z"))
    for dx in (-1, 1):
        for dz in (-1, 1):
            b.fill(cx + dx, (low - 1, y + high), cz + dz, full(STONE))
    b.fill((cx - 1, cx + 1), low - 1, (cz - 1, cz + 1), TEAL)
    top = y + high
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            if max(abs(dx), abs(dz)) == 2:
                b.set(cx + dx, top, cz + dz, stairs(STONE, inward(dx, dz), "top"))
    for dx in (-2, 2):
        for dz in (-2, 2):
            b.set(cx + dx, top + 1, cz + dz, "sandstone_wall")
    b.fill((cx - 1, cx + 1), top + 1, (cz - 1, cz + 1), slab(STONE))
    b.set(cx, top + 1, cz, full(TEAL))
    b.set(cx, top + 2, cz, slab(TEAL))


def wind_tower_small(b, cx, cz):
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            for y in range(4, 10):
                middle = 0 in (dx, dz)
                if middle and (dx or dz) and y in (7, 8):
                    b.set(cx + dx, y, cz + dz, screen(next(w for w, d in WAYS.items() if d == (dx, dz))))
                else:
                    b.set(cx + dx, y, cz + dz, full(STONE) if y in (6, 9) else b.lime)
    b.fill((cx - 1, cx + 1), 10, (cz - 1, cz + 1), slab(TEAL))
    b.set(cx, 10, cz, TEAL)


def stall(b, cx, cz, out, colours, goods):
    """A stall of five by three. out: +1 when its counter looks south."""
    b.awning((cx - 2, cx + 2), 4, (cz - 1, cz + 1), "south" if out > 0 else "north", colours, wall=False, lamp=True)
    for dx, thing in zip((-1, 0, 1), goods):
        b.set(cx + dx, 1, cz + out, thing if thing.startswith("barrel[facing=up") else full(STONE) if dx else "barrel[facing=up]")
        if not thing.startswith("barrel"):
            b.set(cx + dx, 2, cz + out, thing)


def square():
    """A bell under a ribbed dome on eight slender pillars, between two stalls, a bed of cactus with a bench, and a trough."""
    b = Blocks(11)
    for x, z in octo(9):
        ring = (x, z) in rim(octo(6)) or (x, z) in rim(octo(5))
        b.set(x, 0, z, "orange_terracotta" if ring and (x + z) % 2 else "white_terracotta" if ring else b.paving(x, z, (x, z) in rim(octo(9)) and min(abs(x), abs(z)) > 1))
    floor = octo(4)
    for x, z in floor:
        if (x, z) in rim(floor):
            b.set(x, 1, z, stairs(STONE, inward(x, z)))
        else:
            b.set(x, 1, z, "cut_sandstone" if (x, z) in rim(octo(3)) else full(TEAL) if (x, z) == (0, 0) else "smooth_sandstone")
    posts = [(3, 1), (3, -1), (-3, 1), (-3, -1), (1, 3), (-1, 3), (1, -3), (-1, -3)]
    for x, z in posts:
        b.set(x, 2, z, "chiseled_sandstone")
        b.fill(x, (3, 4), z, "sandstone_wall")
        b.set(x, 5, z, "cut_sandstone")
    for x, z in rim(octo(3)):
        b.set(x, 6, z, "smooth_sandstone")
        if (x, z) not in posts:
            b.set(x, 5, z, stairs(STONE, inward(x, z), "top") if 0 in (x, z) else "smooth_sandstone")
    for x, z in rim(octo(4)):
        b.set(x, 6, z, stairs(STONE, inward(x, z), "top"))
    for x, z in octo(4) - octo(3):
        b.put(x, 6, z, full(STONE))
    b.round_dome(0, 0, 7, BULB, ribbed(0, 0))
    finial(b, 0, 13, 0)
    b.fill((-2, 2), 6, 0, log("x"))
    b.set(0, 5, 0, "bell[attachment=ceiling,facing=north]")
    for x, z in ((2, 2), (-2, 2), (2, -2), (-2, -2)):
        b.set(x, 5, z, HUNG)
        b.set(x, 6, z, "smooth_sandstone")
    stall(b, -5, -6, 1, ("red", "white"), ("melon", "barrel[facing=up]", "potted_cactus"))
    stall(b, 5, 6, -1, ("yellow", "white"), ("decorated_pot[facing=north]", "pumpkin", "barrel[facing=up]"))
    b.set(-7, 1, -4, "decorated_pot[facing=south]")
    b.set(7, 1, 3, "decorated_pot[facing=west]")
    # A raised bed of cactus, whose steps are a bench.
    for x in range(-7, -3):
        for z in range(4, 8):
            edge = x in (-7, -4) or z in (4, 7)
            b.set(x, 1, z, stairs(STONE, inward(x + 5.5, z - 5.5)) if edge else "sand")
            if not edge:
                b.set(x, 0, z, "sandstone")
    b.fill(-5, (2, 4), 5, "cactus")
    b.fill(-6, (2, 3), 6, "cactus")
    b.set(-5, 2, 6, "dead_bush")
    b.fill((4, 7), 1, -7, "sandstone_wall")
    b.set(5, 1, -6, "water_cauldron[level=3]")
    b.set(6, 1, -6, "water_cauldron[level=3]")
    b.set(4, 2, -7, "potted_cactus")
    b.set(7, 2, -7, LANTERN)
    for x, z in BARE:
        b.set(x, 0, z, "cut_sandstone" if (x, z) == (7, -3) else "smooth_sandstone")
    return b


def sanctuary():
    """A great ribbed dome on a drum of star windows, behind three pointed arches, with a slender bell tower at the corner."""
    b = Blocks(5)
    hx, z0, z1 = 6, -7, 5
    b.fill((-hx, hx), 0, (z0, z1 + 5), "sandstone")
    # The hall: stone below, limewash above, a band of tiles between.
    b.shell((-hx, hx), (z0, z1), (1, 8), lambda x, y, z: b.sandstone(x, y, z) if y < 4 else b.lime(x, y, z), full(STONE))
    for x in range(-hx, hx + 1):
        for z in range(z0, z1 + 1):
            if x in (-hx, hx) or z in (z0, z1):
                b.set(x, 4, z, "cut_sandstone")
                b.set(x, 8, z, full(STONE))
    for z in (-4, -1, 2):
        for s in (-1, 1):
            b.fill(s * hx, (5, 6), z, screen("east" if s > 0 else "west"))
            b.set(s * hx, 7, z, "chiseled_sandstone")
    for s in (-1, 1):
        for z in (z0, z1):
            b.fill(s * (hx + 1), (0, 7), z, b.sandstone)
            b.set(s * (hx + 1), 8, z, stairs(STONE, "west" if s > 0 else "east"))
    # The roof with its round opening, and the drum.
    inner = 5.1
    for x in range(-hx, hx + 1):
        for z in range(z0, z1 + 1):
            if math.hypot(x, z + 1) > inner - 0.3:
                b.put(x, 9, z, full(STONE))
    crown(b, (-hx, hx), (z0, z1), 10, 4)
    for dx in range(-7, 8):
        for dz in range(-7, 8):
            away = math.hypot(dx, dz)
            if 4.9 <= away < 6.0:
                x, z = dx, dz - 1
                b.fill(x, (9, 13), z, full(STONE))
                b.set(x, 13, z, TEAL)
                if 0 in (dx, dz):
                    b.fill(x, (11, 12), z, star("x" if dx == 0 else "z"))
                elif 1 in (abs(dx), abs(dz)) or abs(dx) == abs(dz):
                    b.fill(x, (11, 12), z, "smooth_quartz" if abs(dx) != abs(dz) else "yellow_stained_glass")
    b.round_dome(0, -1, 14, GREAT, gored(0, -1))
    finial(b, 0, max(y for x, y, z in b.blocks if (x, z) == (0, -1)), -1)
    # Small domes at the corners.
    for x in (-5, 5):
        for z in (-6, 4):
            if (x, z) != (-5, 4):
                b.fill(x, (10, 11), z, full(STONE))
                b.round_dome(x, z, 12, [(0.5, "under"), (0.5, "stairs"), (0.5, None)], plain)
                b.set(x, 15, z, ROD)
    # Three arches in front: the one in the middle is tall.
    b.carve((-5, 7), (1, 7), (z1 + 1, 10))
    b.fill((-5, 7), (1, 7), 9, lambda x, y, z: b.sandstone(x, y, z) if y < 5 else b.lime(x, y, z))
    b.fill((-2, 2), (1, 10), (9, 10), full(STONE))
    for x in range(-5, 8):
        if abs(x) > 2:
            b.set(x, 7, 9, "cut_sandstone")
            b.set(x, 7, 10, stairs(STONE, "north", "top"))
    b.arch("x", 9, (1, 8), arch(0, 1.5, 4.2, 3.2), STONE, (-3, 3), 1)
    b.arch("x", 9, (1, 6), arch(5, 1.5, 3.2, 2.2), STONE, (3, 7))
    b.fill(-4, (2, 4), 9, screen("south"))
    b.set(-4, 5, 9, "chiseled_sandstone")
    b.fill(7, (1, 7), (6, 8), lambda x, y, z: b.sandstone(x, y, z))
    b.arch("z", 7, (1, 6), arch(7, 1.5, 3.2, 1.8), STONE, (6, 8))
    b.fill((-5, 7), 8, (6, 9), full(STONE))
    for x in range(3, 8):
        b.set(x, 9, 9, full(STONE) if x % 2 else slab(STONE))
    for x in (-5, -4, -3):
        b.set(x, 9, 9, full(STONE) if x % 2 else slab(STONE))
    for z in (6, 7, 8):
        b.set(7, 9, z, full(STONE) if z % 2 else slab(STONE))
    for x in (-2, 2):
        b.fill(x, (1, 11), 10, "cut_sandstone")
        b.set(x, 12, 10, "sandstone_wall")
        b.set(x, 13, 10, LANTERN)
    b.fill((-1, 1), 9, 10, TEAL)
    b.fill((-2, 2), 11, 9, full(STONE))
    b.fill((-1, 1), 11, 10, "chiseled_sandstone")
    b.set(0, 12, 10, slab(STONE))
    b.set(0, 12, 9, slab(STONE))
    for s in (-1, 1):
        b.banner(2 * s, 6, 11, "south")
    for x in (-3, 5):
        b.set(x, 7, 7, HUNG)
    b.lantern(0, 7, 7, 1)
    b.ground([(x, z) for x in range(-5, 8) for z in range(6, 11)], lambda x, y, z: b.paving(x, z))
    for z in (11, 12):
        b.ground([(x, z) for x in range(-2, 3)], lambda x, y, z: b.paving(x, z, abs(x) == 2))
    # The door, open to whoever comes.
    b.fill((-3, 3), (1, 7), z1, full(STONE))
    b.arch("x", z1, (1, 6), arch(0, 1.5, 3.2, 2.8), STONE, (-2, 2))
    for s in (-1, 1):
        b.set(2 * s, 1, 7, "decorated_pot[facing=south]")
        b.set(3 * s, 3, z1, star("x"))
    b.set(0, 7, z1, star("x"))
    # Inside.
    for x in range(-5, 6):
        for z in range(z0 + 1, z1 + 1):
            b.set(x, 0, z, "smooth_quartz" if (x + z) % 2 else "smooth_sandstone")
    b.fill((-1, 1), 1, (-4, 3), "blue_carpet")
    for x in (-5, 5):
        for z in (-6, 4):
            b.fill(x, (1, 7), z, "quartz_pillar[axis=y]")
            b.set(x, 8, z, "chiseled_quartz_block")
    for s in (-1, 1):
        for z in (-3, 0, 3):
            b.fill((3 * s, 4 * s) if s > 0 else (4 * s, 3 * s), 1, z, stairs("wood", "south"))
        for z in (-4, 2):
            b.set(5 * s, 4, z, HUNG)
            b.set(5 * s, 5, z, log("x"))
    # The place of the altar: an arched niche, one step up.
    b.fill((-4, 4), (0, 8), (-11, -8), b.sandstone)
    b.fill((-4, 4), (4, 8), -11, b.lime)
    b.cut((-3, 3), (1, 8), (-10, -7), lambda x, y, z: arch(0, 2.5, 4.2, 3.4)(x, y) and (z > -9.6 or abs(x) < 1.6), STONE)
    b.fill((-4, 4), 9, (-11, -8), full(STONE))
    b.put(0, 9, -8, full(STONE))
    for x in range(-4, 5):
        b.set(x, 10, -11, slab(STONE) if x % 2 else full(STONE))
    for z in (-10, -9, -8):
        for x in (-4, 4):
            b.set(x, 10, z, slab(STONE) if z % 2 else full(STONE))
    b.fill((-2, 2), 1, (-10, -8), "smooth_quartz")
    b.fill((-2, 2), 1, -7, stairs("smooth_quartz", "north"))
    b.fill((-2, 2), 0, (-10, -7), "sandstone")
    for s in (-1, 1):
        b.fill(s, (2, 4), -10, full("smooth_quartz"))
        b.set(s, 2, -9, "white_candle[candles=3,lit=false]")
        b.set(2 * s, 2, -9, "quartz_pillar[axis=y]")
        b.set(2 * s, 3, -9, LANTERN)
        b.fill(3 * s, (4, 5), -9, star("z"))
        b.carve(4 * s, (4, 5), -9)
        b.banner(3 * s, 6, -6, "south")
    b.fill((-1, 1), (2, 6), -10, "smooth_quartz")
    b.set(0, 2, -10, "gold_block")
    b.set(0, 3, -10, slab("smooth_quartz"))
    for x in (-1, 0, 1):
        for y in (4, 5):
            b.set(x, y, -10, star("x"))
            b.drop(x, y, -11)
    b.set(0, 6, -10, star("x"))
    b.drop(0, 6, -11)
    b.set(0, 2, -9, "prayer_altar[facing=south]")
    # A ring of light below the dome.
    b.fill((-5, 5), 10, -1, log("x"))
    for x in (-3, 0, 3):
        b.lantern(x, 9, -1, 1)
    # The bell tower: eight-sided, x -10..-6, z 6..10.
    tx, tz = -8, 8
    for dx, dz in rim(octo(2)):
        b.fill(tx + dx, (0, 15), tz + dz, lambda x, y, z: b.sandstone(x, y, z) if y < 8 else b.lime(x, y, z))
        for y in (8, 15):
            b.set(tx + dx, y, tz + dz, full(STONE) if y == 8 else TEAL)
    b.ground([(tx + dx, tz + dz) for dx, dz in octo(2)], "sandstone")
    for y in (11, 12):
        b.set(tx, y, tz + 2, screen("south"))
        b.set(tx + 2, y, tz, screen("east"))
        b.set(tx, y, tz - 2, screen("north"))
    for dx, dz in (p for p in octo(3) - octo(1) if tx + p[0] >= -10):
        b.put(tx + dx, 16, tz + dz, stairs(STONE, inward(dx, dz), "top") if (dx, dz) in rim(octo(3)) else full(STONE))
    for dx, dz in octo(1):
        b.set(tx + dx, 16, tz + dz, "wood_planks")
    for dx, dz in rim(octo(2)):
        corner = abs(dx) + abs(dz) == 3
        if corner:
            b.fill(tx + dx, (17, 19), tz + dz, "sandstone_wall" )
            b.set(tx + dx, 17, tz + dz, full(STONE))
        else:
            b.set(tx + dx, 17, tz + dz, "wood_fence")
        b.set(tx + dx, 20, tz + dz, full(STONE))
    b.fill((tx - 1, tx + 1), 20, (tz - 1, tz + 1), "wood_planks")
    b.set(tx, 19, tz, "bell[attachment=ceiling,facing=north]")
    b.round_dome(tx, tz, 21, BUD, ribbed(tx, tz))
    finial(b, tx, 25, tz, False)
    b.fill(tx - 1, (1, 16), tz, "ladder[facing=east]")
    b.carve(-6, (1, 2), 8)
    b.carve(-5, (1, 2), 8)
    # The side room with the stand of the healer: x 7..10, z -4..1.
    b.shell((6, 10), (-4, 0), (0, 4), b.sandstone)
    b.fill((6, 10), 5, (-4, 0), full(STONE))
    b.fill((7, 9), 0, (-3, -1), "smooth_sandstone")
    wall = {p: v for p, v in b.blocks.items() if p[0] <= 6}
    b.round_dome(8, -2, 6, [(2.5, None), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)], plain)
    b.blocks.update(wall)
    finial(b, 8, 10, -2, False)
    b.carve(6, (1, 2), -2)
    b.door(6, 1, -2, "east")
    b.set(10, 3, -2, screen("east"))
    b.set(8, 2, -4, screen("north"))
    b.set(9, 1, -3, "brewing_stand")
    b.set(7, 1, -3, "chest[facing=south]")
    b.set(9, 1, -1, "lectern[facing=west]")
    b.set(8, 4, -2, HUNG)
    b.pots((8, 1, 5, "pot"), (9, 1, 5, "cactus"), (8, 1, 6, "barrel[facing=up]"))
    return b


def merchant():
    """A merchant's house: a shop behind two arches, a screened balcony above its door, a wind tower, and a small dome over its stairs."""
    b = Blocks(21)
    xs, zs = (-5, 5), (-5, 3)
    b.fill(xs, 0, zs, "sandstone")
    b.fill((-4, 4), 0, (-4, 2), "smooth_sandstone")
    b.shell(xs, zs, (1, 5), b.sandstone, full(STONE))
    b.shell(xs, zs, (6, 10), b.lime, full(STONE))
    for x in range(-5, 6):
        for z in range(-5, 4):
            if x in xs or z in zs:
                b.set(x, 5, z, "cut_sandstone")
                b.set(x, 10, z, full(STONE))
    b.fill((-4, 4), 5, (-4, 2), "wood_planks")
    b.fill((-4, 4), 10, (-4, 2), full(STONE))
    for m in (-3, 3):
        b.arch("x", 3, (2, 5), arch(m, 1.5, 3.4, 1.5, 2), STONE, (m - 2, m + 2))
        b.fill((m - 1, m + 1), 1, 3, "cut_sandstone")
    b.carve(0, (1, 2), 3)
    b.door(0, 1, 3, "north")
    b.transom(0, 3, 3, "south")
    b.pots((-3, 2, 3, "pot"), (-2, 2, 3, "cactus"), (4, 2, 3, "bush"))
    # The balcony: a box of pierced screens on brackets, set back in their frames.
    b.fill((-2, 2), 6, (4, 5), "wood_planks")
    for x in (-2, 2):
        b.fill(x, (7, 9), 5, log())
        b.set(x, 5, 4, stairs("wood", "north", "top"))
        b.set(x, 8, 4, screen("west" if x > 0 else "east"))
        b.set(x, 7, 4, "wood_planks")
        b.set(x, 9, 4, "wood_planks")
    b.set(0, 5, 4, stairs("wood", "north", "top"))
    for x in (-1, 0, 1):
        b.set(x, 7, 5, "wood_planks")
        b.set(x, 8, 5, screen("north"))
        b.set(x, 9, 5, "wood_planks")
    for x in range(-3, 4):
        b.set(x, 10, 6, stairs(TEAL, "north"))
        b.set(x, 11, 5, stairs(TEAL, "north"))
        b.set(x, 10, 5, full(TEAL))
        b.set(x, 10, 4, full(TEAL))
        b.set(x, 11, 4, full(TEAL))
    b.carve((-1, 1), (7, 9), 3)
    b.set(0, 9, 4, HUNG)
    # Cloth over the two counters.
    for m in (-4, 4):
        b.awning((m - 1, m + 1), 4, (4, 6), "south", ("blue", "white"))
    crown(b, xs, zs, 11, 5, [(x, 3) for x in range(-3, 4)])
    b.drop(0, 11, 3)
    b.fill((-2, 2), 11, 3, full(STONE))
    b.fill((-1, 1), 12, 3, slab(STONE))
    # Windows.
    for x, z, out in ((5, 0, "east"), (5, -3, "east"), (-5, -1, "west"), (-2, -5, "north"), (1, -5, "north")):
        b.fill(x, (7, 8), z, screen(out))
        b.set(x, 9, z, TEAL)
    for z in (-3, 0):
        b.set(5, 3, z, screen("east"))
    # Beam ends under the roof.
    for z in (-4, -1, 2):
        b.set(6, 10, z, log("x"))
        b.set(-6, 10, z, log("x"))
    wind_tower(b, 4, -4, 11, 8)
    # The head of the ladder, under a small dome.
    b.shell((-4, -2), (-4, -2), (11, 13), b.lime)
    b.round_dome(-3, -3, 14, BUD, plain)
    finial(b, -3, 18, -3, False)
    b.carve(-2, (11, 12), -3)
    b.drop(-3, 11, -3)
    b.fill(-3, (1, 10), -4, "ladder[facing=south]")
    b.set(-3, 11, -4, b.lime)
    # Inside.
    b.set(-1, 1, -4, "loom[facing=south]")
    b.set(0, 1, -4, "cartography_table")
    b.set(1, 1, -4, "barrel[facing=up]")
    b.set(4, 1, -4, "chest[facing=west]")
    b.set(4, 1, -3, "decorated_pot[facing=west]")
    b.fill((-1, 1), 1, (-2, 0), "red_carpet")
    b.set(0, 4, -1, HUNG)
    b.bed(2, 6, 0, "east", "blue")
    b.bed(2, 6, -2, "east", "cyan")
    b.set(4, 6, -4, "chest[facing=west]")
    b.set(0, 9, -1, HUNG)
    b.awning((1, 3), 13, (-1, 1), "south", ("blue", "white"), wall=False, foot=11)
    b.fill((1, 3), 11, 0, stairs(STONE, "north"))
    b.pots((-6, 1, 4, "pot"), (6, 1, 2, "pot"), (6, 1, 1, "barrel[facing=up]"))
    b.ground([(x, z) for x in range(-5, 6) for z in range(4, 8)], lambda x, y, z: b.paving(x, z, z == 7))
    return b


def courtyard_house():
    """A small whitewashed house under a ribbed dome, with a walled court in front of it."""
    b = Blocks(31)
    xs, zs = (-5, 2), (-6, 1)
    b.fill(xs, 0, zs, "sandstone")
    b.fill((-4, 1), 0, (-5, 0), "smooth_sandstone")
    b.shell(xs, zs, (1, 5), lambda x, y, z: b.sandstone(x, y, z) if y < 2 else b.lime(x, y, z), full(STONE))
    for x in range(-5, 3):
        for z in range(-6, 2):
            if x in xs or z in zs:
                b.set(x, 5, z, "cut_sandstone")
            if math.hypot(x + 1.5, z + 2.5) > 2.9:
                b.set(x, 6, z, full(STONE))
    for x in xs:
        for z in zs:
            b.set(x, 7, z, full(STONE))
            b.set(x, 8, z, slab(STONE))
    b.round_dome(-1.5, -2.5, 6, [(4, None), (4, None), (3, "stairs"), (3, None), (2, "stairs"), (1, "stairs")], ribbed(-1.5, -2.5))
    b.fill((-2, -1), 12, (-3, -2), slab(TEAL))
    # The door under a pointed arch, and windows.
    b.fill((-3, 0), (1, 5), 1, full(STONE))
    b.carve(-1, (1, 2), 1)
    b.door(-1, 1, 1, "north")
    b.transom(-1, 3, 1, "south")
    b.set(-3, 3, 1, screen("south"))
    b.set(1, 3, 1, screen("south"))
    for z in (-4, -1):
        b.fill(2, (2, 3), z, screen("east"))
        b.fill(-5, (2, 3), z, screen("west"))
    for z in (-5, -3, -1):
        b.set(-6, 5, z, log("x"))
    # The kitchen beside it, flat, with a short wind tower.
    b.shell((2, 6), (-6, -2), (0, 3), b.sandstone)
    b.fill((3, 5), 0, (-5, -3), "smooth_sandstone")
    b.fill((2, 6), 4, (-6, -2), full(STONE))
    b.carve(2, (1, 2), -4)
    b.set(2, 3, -4, "cut_sandstone")
    for dx, dz in ((3, -6), (5, -6), (6, -5), (6, -3), (3, -2), (5, -2)):
        b.set(dx, 5, dz, slab(STONE))
    wind_tower_small(b, 5, -5)
    b.set(6, 2, -3, screen("east"))
    # Inside.
    b.bed(-3, 1, -5, "west", "cyan")
    b.bed(-3, 1, -3, "west", "red")
    b.set(-4, 1, -4, "barrel[facing=up]")
    b.set(0, 1, -5, "chest[facing=south]")
    b.set(4, 1, -5, "smoker[facing=south,lit=false]")
    b.set(5, 1, -3, "barrel[facing=up]")
    b.set(4, 3, -3, HUNG)
    b.fill((-4, 1), 6, -2, log("x"))
    b.set(-1, 5, -2, HUNG)
    b.fill((-2, 0), 1, (-2, -1), "yellow_carpet")
    # The court, behind a low wall with an arched gate.
    for x in range(-5, 7):
        b.set(x, 1, 6, b.sandstone)
        b.set(x, 2, 6, slab(STONE) if x % 2 else "sandstone_wall")
    for z in range(2, 6):
        for x in (-5, 6):
            b.set(x, 1, z, b.sandstone)
            b.set(x, 2, z, slab(STONE) if z % 2 else "sandstone_wall")
    b.fill((-3, 1), (1, 5), 6, full(STONE))
    b.arch("x", 6, (1, 5), arch(-1, 1.5, 2.6, 2.0), STONE, (-3, 1))
    b.fill((-3, 1), 5, 6, "cut_sandstone")
    b.fill((-2, 0), 6, 6, full(STONE))
    b.set(-1, 7, 6, slab(STONE))
    for x in (-3, 1):
        b.set(x, 6, 6, LANTERN)
    b.ground([(x, z) for x in range(-4, 6) for z in range(2, 6)], lambda x, y, z: b.paving(x, z))
    b.ground([(x, 6) for x in range(-2, 1)], "smooth_sandstone")
    b.awning((3, 5), 4, (-1, 3), "south", ("red", "yellow"))
    b.fill((3, 5), 1, -1, stairs("wood", "north"))
    b.set(5, 1, 1, "water_cauldron[level=3]")
    b.pots((-4, 1, 5, "pot"), (-4, 1, 3, "cactus"), (5, 1, 5, "pot"), (4, 1, 5, "cactus"), (-4, 1, 4, "barrel[facing=up]"))
    return b


def room(b, xs, zs, high, stone=2):
    """Four walls of stone up to `stone` and limewash above it, with corners of stone, a course below the roof, a floor and a flat roof on `high`."""
    b.fill(xs, 0, zs, "sandstone")
    b.fill((xs[0] + 1, xs[1] - 1), 0, (zs[0] + 1, zs[1] - 1), "smooth_sandstone")
    b.shell(xs, zs, (1, high - 1), lambda x, y, z: b.sandstone(x, y, z) if y <= stone else b.lime(x, y, z), full(STONE))
    b.fill(xs, high, zs, full(STONE))
    b.shell(xs, zs, high - 1, "cut_sandstone")


def coping(b, xs, zs, y, skip=()):
    """A low parapet, with a taller stone on its corners."""
    for x in range(xs[0], xs[1] + 1):
        for z in range(zs[0], zs[1] + 1):
            if (x in xs or z in zs) and (x, z) not in skip:
                corner = x in xs and z in zs
                b.put(x, y, z, full(STONE) if corner or (x + z) % 2 == 0 else slab(STONE))
                if corner:
                    b.put(x, y + 1, z, slab(STONE))


def pointed(b, side, at, middle, half, spring, trim=None):
    """Cuts a pointed arch through a wall, with a smooth edge of stairs. side x: the wall runs along x and lies at z = at. trim: what frames it."""
    def put(along, y, block):
        where = (middle + along, y, at) if side == "x" else (at, y, middle + along)
        if block is None:
            b.drop(*where)
        else:
            b.set(*where, block)
    low, high = ("west", "east") if side == "x" else ("north", "south")
    for y in range(1, spring + half + 2):
        open_to = half if y <= spring else half - (y - spring - 1)
        for along in range(-open_to, open_to + 1):
            edge = y > spring and abs(along) == open_to
            put(along, y, None if not edge else slab(STONE, "top") if open_to == 0 else stairs(STONE, high if along > 0 else low, "top"))
        for along in (-open_to - 1, open_to + 1) if trim else ():
            put(along, y, trim)


def smithy():
    """A forge under a barrel vault of copper, open to the lane through a tall pointed arch, with its chimney behind and the smith's domed room beside it."""
    b = Blocks(41)
    # The smith's room, under a dome.
    room(b, (-7, -1), (-5, 1), 5)
    b.carve((-5, -3), 5, (-3, -1))
    b.round_dome(-4, -2, 6, BULB, gored(-4, -2))
    finial(b, -4, 12, -2, False)
    for x in (-7, -1):
        for z in (-5, 1):
            b.set(x, 6, z, slab(STONE))
    b.fill(-4, (2, 3), 1, screen("south"))
    b.set(-4, 4, 1, TEAL)
    b.set(-7, 3, -2, screen("west"))
    b.set(-5, 3, -5, screen("north"))
    for x in (-6, -4, -2):
        b.set(x, 4, 2, log("z"))
    # The forge: its walls, and the vault, whose ribs stand every third block.
    xs, zs = (-1, 7), (-5, 3)
    b.fill(xs, 0, zs, "sandstone")
    b.fill((0, 6), 0, (-4, 2), lambda x, y, z: b.paving(x, z))
    b.shell(xs, zs, (1, 5), b.sandstone, full(STONE))
    b.shell(xs, zs, 5, "cut_sandstone")
    b.carve((0, 6), (1, 10), (-4, 2))
    halves = [4, 4, 3, 2, 1]
    for z in zs:
        for i, half in enumerate(halves):
            b.fill((3 - half, 3 + half), 6 + i, z, b.lime)
    b.vault(3, 6, (-5, 4), [(4, False), (4, False), (3, True), (2, True), (1, True)], lambda z: TEAL if z in (-5, -2, 1, 4) else WEATHERED)
    for z in range(-5, 5):
        b.set(3, 11, z, slab(TEAL))
    for z in (-5, 4):
        b.set(3, 11, z, full(TEAL))
    b.set(3, 12, 4, ROD)
    pointed(b, "x", 3, 3, 2, 5, full(STONE))
    b.set(3, 9, 3, star("x"))
    for x in (-1, 7):
        b.fill(x, (1, 4), 4, "cut_sandstone")
        b.set(x, 5, 4, "chiseled_sandstone")
    pointed(b, "z", 7, -1, 1, 3)
    # The chimney, over the hearth. Its shaft is open, so that the smoke comes out on top.
    b.fill((2, 4), (1, 9), (-6, -4), b.sandstone)
    b.fill((2, 4), (10, 14), (-6, -4), b.lime)
    b.fill((2, 4), 10, (-6, -4), TEAL)
    b.fill((2, 4), 15, (-6, -4), full(STONE))
    for x in (2, 4):
        for z in (-6, -4):
            b.fill(x, (11, 14), z, full(STONE))
            b.set(x, 16, z, "sandstone_wall")
    b.carve(3, (2, 15), -5)
    b.set(3, 1, -5, "hay_block[axis=y]")
    b.set(3, 2, -5, "campfire[facing=south,lit=true,signal_fire=true]")
    b.carve(3, (2, 3), -4)
    b.set(3, 1, -4, "cut_sandstone")
    b.set(3, 4, -4, "chiseled_sandstone")
    # The smith's things.
    b.set(5, 1, -4, "blast_furnace[facing=south,lit=false]")
    b.set(6, 1, -4, "coal_block")
    b.set(6, 2, -4, "coal_block")
    b.set(1, 1, -4, "smithing_table")
    b.set(0, 1, -4, "barrel[facing=up]")
    b.set(0, 1, 1, "grindstone[face=floor,facing=east]")
    b.set(3, 1, -2, "anvil[facing=east]")
    b.set(6, 1, 2, "water_cauldron[level=3]")
    b.lantern(3, 9, 0, 2)
    b.carve(-1, (1, 2), -1)
    b.door(-1, 1, -1, "west")
    b.bed(-5, 1, -4, "west", "orange")
    b.set(-3, 1, -4, "chest[facing=south]")
    b.set(-6, 1, 0, "barrel[facing=up]")
    b.fill((-5, -4), 1, (-2, -1), "orange_carpet")
    b.set(-4, 5, -2, log("x"))
    b.set(-5, 5, -2, log("x"))
    b.set(-3, 5, -2, log("x"))
    b.set(-4, 4, -2, HUNG)
    # In front: what is for sale, under cloth, and fuel.
    b.awning((-6, -3), 4, (3, 5), "south", ("orange", "white"))
    b.set(-6, 1, 3, "barrel[facing=up]")
    b.set(-5, 1, 3, full(STONE))
    b.set(-4, 1, 3, "barrel[facing=up]")
    b.set(-5, 2, 3, slab("waxed_cut_copper"))
    b.pots((-6, 2, 3, "pot"), (7, 1, 5, "pot"), (-1, 1, 5, "pot"))
    b.ground([(x, z) for x in range(-6, 8) for z in range(4, 7)], lambda x, y, z: b.paving(x, z, z == 6))
    b.ground([(x, z) for x in range(-6, -1) for z in (2, 3)], lambda x, y, z: b.paving(x, z))
    return b


SPICES = ("orange", "yellow", "red", "brown")


def spice_store():
    """A granary: a round tower for the dry goods under a tall egg of a dome, a hall with a wind tower that keeps it cool, and a porch full of spices."""
    b = Blocks(51)
    xs, zs = (-6, 2), (-6, 1)
    room(b, xs, zs, 7, 3)
    crown(b, xs, zs, 8, 4)
    wind_tower(b, -4, -4, 8, 8)
    for x in (-4, -2, 0):
        b.set(x, 6, 2, log("z"))
    # The tower. Its copper begins above a course of tiles.
    cx, cz = 3, 2
    for dx, dz in octo(3):
        b.carve(cx + dx, (1, 11), cz + dz)
        b.set(cx + dx, 0, cz + dz, "sandstone")
    for dx, dz in rim(octo(3)):
        b.fill(cx + dx, (1, 9), cz + dz, lambda x, y, z: b.sandstone(x, y, z) if y < 4 else b.lime(x, y, z))
        b.set(cx + dx, 4, cz + dz, "cut_sandstone")
        b.set(cx + dx, 9, cz + dz, TEAL)
    b.round_dome(cx, cz, 10, [(2.5, "under"), (3.5, None), (3.5, None), (2.5, "stairs"), (2.5, None), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)],
                 ribbed(cx, cz))
    finial(b, cx, 18, cz)
    for x, z, side in ((3, 5, "south"), (6, 2, "east")):
        b.fill(x, (6, 7), z, screen(side))
    # The hoist in front of it, with a barrel on its way up.
    b.fill(3, 8, (5, 7), log("z"))
    b.fill(3, (6, 7), 7, "chain[axis=y]")
    b.set(3, 5, 7, "barrel[facing=up]")
    # From the hall into the tower.
    b.carve(1, (1, 2), 0)
    b.set(1, 3, 0, "cut_sandstone")
    b.fill(5, (1, 3), (1, 3), "hay_block[axis=x]")
    b.fill(3, (1, 2), 4, "hay_block[axis=z]")
    b.set(4, 1, 4, "melon")
    b.set(2, 1, 4, "pumpkin")
    b.lantern(3, 9, 2, 3)
    b.fill((2, 4), 10, 2, log("x"))
    # The hall.
    b.carve(-3, (1, 2), 1)
    b.door(-3, 1, 1, "north")
    b.transom(-3, 3, 1, "south")
    for z in (-4, -1):
        b.fill(-6, (3, 4), z, screen("west"))
    b.fill(-1, (4, 5), -6, screen("north"))
    b.fill(2, (4, 5), -4, screen("east"))
    b.bed(-4, 1, -5, "west", "lime")
    b.set(-5, 1, -3, "chest[facing=east]")
    b.fill((0, 1), 1, -5, "barrel[facing=up]")
    b.set(1, 2, -5, "barrel[facing=up]")
    b.set(1, 1, -4, "hay_block[axis=y]")
    b.set(-1, 1, -5, "pumpkin")
    b.fill((-5, 1), 6, -2, log("x"))
    b.set(-2, 5, -2, HUNG)
    # The porch: barrels heaped with spices.
    b.awning((-6, -1), 4, (2, 5), "south", ("yellow", "white"))
    for z, spice in zip((2, 3, 4), SPICES):
        b.set(-6, 1, z, "barrel[facing=up]")
        b.set(-6, 2, z, spice + "_concrete_powder")
    b.set(-1, 1, 2, "composter[level=4]")
    b.set(-1, 1, 3, "barrel[facing=up]")
    b.set(-1, 2, 3, "lime_concrete_powder")
    b.pots((-1, 1, 4, "pot"), (0, 1, 6, "pot"), (6, 1, 5, "pot"), (5, 1, 6, "cactus"))
    b.ground([(x, z) for x in range(-6, 7) for z in range(2, 8) if not b.has(x, 0, z)], lambda x, y, z: b.paving(x, z, z == 7))
    return b


def terrace_house():
    """A house in steps: a stair on an arch climbs its front to a shaded terrace, and beside that a tower room carries a small dome on posts."""
    b = Blocks(61)
    xs, zs = (-5, 5), (-5, 2)
    room(b, xs, zs, 5)
    upper, deep = (-5, 0), (-5, 2)
    b.shell(upper, deep, (6, 8), b.lime, full(STONE))
    b.shell(upper, deep, 9, TEAL)
    b.fill(upper, 10, deep, full(STONE))
    b.fill((-4, -1), 5, (-4, 1), "wood_planks")
    coping(b, upper, deep, 11)
    # The dome on posts.
    cx, cz = -3, -2
    for dx in (-1, 1):
        for dz in (-1, 1):
            b.set(cx + dx, 11, cz + dz, "chiseled_sandstone")
            b.fill(cx + dx, (12, 13), cz + dz, "sandstone_wall")
    b.fill((cx - 1, cx + 1), 14, (cz - 1, cz + 1), full(STONE))
    b.round_dome(cx, cz, 15, BUD, plain)
    finial(b, cx, 19, cz)
    b.set(cx, 13, cz, HUNG)
    # The stair along the front, with an arch below it.
    for i, x in enumerate(range(-1, 4)):
        for z in (3, 4):
            b.fill(x, (0, i), z, b.sandstone)
            b.set(x, i + 1, z, stairs(STONE, "east"))
    b.fill((4, 5), (0, 4), (3, 4), b.sandstone)
    b.fill((4, 5), 5, (3, 4), full(STONE))
    b.fill((4, 5), 6, 4, full(STONE))
    b.set(5, 6, 3, full(STONE))
    b.set(5, 7, 4, LANTERN)
    pointed(b, "x", 4, 3, 1, 2)
    b.set(2, 1, 4, "barrel[facing=up]")
    b.pots((4, 1, 4, "pot"),)
    # The terrace.
    coping(b, (1, 5), (-5, 2), 6, [(3, 2), (4, 2)] + [(1, z) for z in range(-4, 2)])
    b.awning((1, 3), 9, (-4, 0), "east", ("cyan", "white"), foot=6)
    b.fill(1, 6, (-4, -3), stairs("wood", "west"))
    b.pots((4, 6, -4, "pot"), (4, 6, 1, "cactus"))
    b.carve(0, (6, 7), -1)
    b.door(0, 6, -1, "west")
    # The upper room.
    for z in (-3, 0):
        b.fill(-5, (7, 8), z, screen("west"))
    b.arch("x", 2, (6, 10), arch(-2.5, 1, 7.4, 1.5, 7), STONE, (-4, -1))
    b.fill((-3, -2), (7, 8), 2, screen("south"))
    b.bed(-3, 6, -4, "west", "cyan")
    b.bed(-3, 6, 0, "west", "white")
    b.set(-1, 6, -4, "chest[facing=south]")
    b.set(-2, 9, -2, HUNG)
    # The lower one.
    b.carve(-3, (1, 2), 2)
    b.door(-3, 1, 2, "north")
    b.transom(-3, 3, 2, "south")
    for x in (-5, -3):
        b.set(x, 5, 3, log("z"))
    for z in (-3, 0):
        b.set(5, 3, z, screen("east"))
        b.set(-5, 3, z, screen("west"))
        b.set(6, 5, z, log("x"))
    b.set(6, 5, -5, log("x"))
    b.set(-4, 1, -4, "water_cauldron[level=3]")
    b.fill((-3, -2), 1, -4, "barrel[facing=up]")
    b.set(4, 1, -4, "barrel[facing=up]")
    b.set(4, 2, -4, "potted_cactus")
    b.set(4, 1, 1, "decorated_pot[facing=north]")
    b.fill((0, 2), 1, (-2, -1), "cyan_carpet")
    b.set(1, 4, -1, HUNG)
    b.pots((-5, 1, 3, "pot"), (-5, 1, 4, "cactus"))
    b.ground([(x, z) for x in range(-5, 6) for z in range(3, 7) if not b.has(x, 0, z)], lambda x, y, z: b.paving(x, z, z == 6))
    return b


def mason():
    """A stonemason's, built to show the craft: blind arcades on every side, a deep tiled portal, an upper room that steps back, and a pyramid of stone
    for a roof. The yard beside it has a crane, and columns in front."""
    b = Blocks(71)
    mx, mz = -2, -2
    xs, zs = (mx - 4, mx + 4), (mz - 4, mz + 4)
    b.fill(xs, 0, zs, "sandstone")
    b.fill((mx - 2, mx + 2), 0, (mz - 2, mz + 2), "smooth_sandstone")
    # The room, and around it a second wall whose pointed arches stand one block in front of the first.
    b.shell((mx - 3, mx + 3), (mz - 3, mz + 3), (1, 3), b.lime)
    b.shell((mx - 3, mx + 3), (mz - 3, mz + 3), (4, 5), TEAL)
    b.shell(xs, zs, (1, 5), b.sandstone, full(STONE))
    for side, at, middle, out in (("x", zs[0], mx, "north"), ("z", xs[0], mz, "west"), ("z", xs[1], mz, "east")):
        for bay in (middle - 2, middle + 2):
            pointed(b, side, at, bay, 1, 3)
            x, z = (bay, at + 1) if side == "x" else (at + (1 if out == "west" else -1), bay)
            b.fill(x, (2, 3), z, screen(out))
        for pier in (middle - 4, middle, middle + 4):
            x, z = (pier, at) if side == "x" else (at, pier)
            b.set(x, 1, z, "chiseled_sandstone")
            b.fill(x, (2, 4), z, "cut_sandstone")
            b.set(x, 5, z, "chiseled_sandstone")
    # A cornice that hangs over, and a parapet.
    b.fill(xs, 6, zs, full(STONE))
    eaves(b, mx, mz, 5, 6)
    crown(b, xs, zs, 7, 4)
    # The upper room.
    b.shell((mx - 2, mx + 2), (mz - 2, mz + 2), (7, 10), b.lime, full(STONE))
    b.shell((mx - 2, mx + 2), (mz - 2, mz + 2), 10, TEAL)
    for side, (dx, dz) in WAYS.items():
        b.fill(mx + 2 * dx, (8, 9), mz + 2 * dz, screen(side))
    b.fill((mx - 2, mx + 2), 11, (mz - 2, mz + 2), full(STONE))
    eaves(b, mx, mz, 3, 11)
    # The pyramid, with a course of tiles.
    for r, y, kind in ((2, 12, STONE), (1, 13, TEAL), (1, 14, STONE)):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                edge = max(abs(dx), abs(dz)) == r
                b.set(mx + dx, y, mz + dz, stairs(kind, inward(dx, dz)) if edge and kind == STONE else full(kind))
    finial(b, mx, 15, mz)
    # The portal: it stands out from the front. Its deep arch has tiles in the corners above it, and the door and its panels in the wall behind.
    px = (mx - 3, mx + 3)
    b.fill(px, (1, 6), (3, 4), full(STONE))
    b.fill(px, (1, 5), 2, b.lime)
    b.fill((mx - 2, mx + 2), (4, 5), 4, TEAL)
    b.carve((mx - 2, mx + 2), (1, 5), 3)
    pointed(b, "x", 4, mx, 2, 2)
    b.fill((mx - 2, mx + 2), 6, 4, "cut_sandstone")
    for x in px:
        b.set(x, 1, 4, "chiseled_sandstone")
        b.fill(x, (2, 5), 4, "cut_sandstone")
        b.set(x, 6, 4, "chiseled_sandstone")
        b.fill(x, 7, (3, 4), full(STONE))
        b.set(x, 8, 4, slab(STONE))
    for x in (mx - 1, mx + 1):
        b.fill(x, 7, (3, 4), slab(STONE))
    b.fill(mx, 7, (3, 4), full(STONE))
    b.set(mx, 7, 4, "chiseled_sandstone")
    b.set(mx, 8, 4, slab(STONE))
    b.carve(mx, (1, 2), (1, 2))
    b.door(mx, 1, 2, "north")
    b.transom(mx, (3, 4), 2, "south")
    b.carve(mx, (3, 4), 1)
    b.ground([(x, z) for x in range(mx - 2, mx + 3) for z in (3, 4)], lambda x, y, z: b.paving(x, z))
    # Columns beside it: one that is done, and one that is not.
    b.set(3, 1, 5, "chiseled_quartz_block")
    b.fill(3, (2, 4), 5, "quartz_pillar[axis=y]")
    b.set(3, 5, 5, "chiseled_quartz_block")
    b.set(3, 6, 5, LANTERN)
    b.set(-6, 1, 5, "chiseled_quartz_block")
    b.set(-6, 2, 5, "quartz_pillar[axis=y]")
    # The shaded place for the work.
    b.awning((3, 5), 4, (-6, -3), "east", ("red", "white"))
    b.set(3, 1, -4, "stonecutter[facing=east]")
    b.set(3, 1, -5, "barrel[facing=up]")
    b.set(3, 1, -6, "smooth_quartz")
    b.set(3, 2, -6, slab("smooth_quartz"))
    b.set(4, 1, -6, "smooth_quartz")
    # The crane: a mast, a jib with its braces, and a stone in the air.
    b.fill(5, (1, 9), 0, log())
    b.set(5, 0, 0, "sandstone")
    for side, (dx, dz) in WAYS.items():
        b.set(5 + dx, 1, dz, stairs(STONE, inward(dx, dz)))
    b.fill(5, 9, (-3, 4), log("z"))
    b.set(5, 10, 0, "wood_fence")
    b.set(5, 8, -1, stairs("wood", "south", "top"))
    b.set(5, 8, 1, stairs("wood", "north", "top"))
    b.fill(5, 8, -3, "packed_mud")
    b.fill(5, (6, 8), 4, "chain[axis=y]")
    b.set(5, 5, 4, "chiseled_sandstone")
    # What waits for it.
    b.fill((5, 6), 1, 3, "quartz_pillar[axis=x]")
    b.set(6, 1, 5, "cut_sandstone")
    b.set(6, 2, 5, slab("cut_sandstone"))
    b.set(5, 1, 5, "sandstone")
    # Inside.
    b.bed(-3, 1, -4, "west", "red")
    b.set(-2, 1, -4, "chest[facing=south]")
    b.fill((-1, 0), 1, -4, "barrel[facing=up]")
    b.set(0, 2, -4, "decorated_pot[facing=south]")
    b.set(0, 1, 0, "decorated_pot[facing=west]")
    b.fill((-3, -1), 1, (-3, -2), "red_carpet")
    b.set(-2, 5, -2, HUNG)
    b.pots((-6, 1, 3, "pot"), (-6, 1, 4, "cactus"))
    b.ground([(x, z) for x in range(-6, 7) for z in range(-6, 7) if not b.has(x, 0, z)], lambda x, y, z: b.paving(x, z, z > 4 or x > 5))
    return b


def eaves(b, cx, cz, r, y):
    """A square ring of steps that hang over a wall."""
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            if max(abs(dx), abs(dz)) == r:
                b.set(cx + dx, y, cz + dz, stairs(STONE, inward(dx, dz), "top"))


def low_house():
    """A cottage with a flat roof to sit on, under an awning in front of the small room that the ladder comes up in. Its door is in a pointed arch."""
    b = Blocks(81)
    xs, zs = (-4, 4), (-4, 2)
    room(b, xs, zs, 4, 1)
    coping(b, xs, zs, 5, [(x, -4) for x in range(0, 5)] + [(4, z) for z in (-3, -2)])
    # The room on the roof.
    upper, deep = (0, 4), (-4, -2)
    b.shell(upper, deep, (5, 7), b.lime, full(STONE))
    b.shell(upper, deep, 7, TEAL)
    b.fill(upper, 8, deep, full(STONE))
    b.shell(upper, deep, 8, "cut_sandstone")
    for x in upper:
        for z in deep:
            b.set(x, 9, z, slab(STONE))
    b.carve(1, (5, 6), -2)
    b.set(0, 6, -3, screen("west"))
    b.set(4, 6, -3, screen("east"))
    b.set(2, 6, -4, screen("north"))
    b.carve(3, 4, -3)
    b.fill(3, (1, 4), -3, "ladder[facing=west]")
    # The terrace in front of it.
    b.awning(upper, 8, (-1, 1), "south", ("yellow", "white"), foot=5)
    b.fill((2, 3), 5, -1, stairs("wood", "north"))
    b.pots((-3, 5, -3, "pot"), (-2, 5, -3, "cactus"), (-3, 5, -2, "barrel[facing=up]"))
    # The arch before the door.
    b.fill((-2, 2), (1, 5), 3, full(STONE))
    b.fill((-1, 1), 6, 3, slab(STONE))
    for x in (-2, 2):
        b.set(x, 6, 3, LANTERN)
    pointed(b, "x", 3, 0, 1, 3)
    b.carve(0, (1, 2), 2)
    b.door(0, 1, 2, "north")
    b.transom(0, 3, 2, "south")
    # A bench beside it.
    b.fill((3, 4), 1, 3, stairs("wood", "north"))
    b.set(3, 2, 2, screen("south"))
    b.set(-3, 2, 2, screen("south"))
    for z in (-3, 0):
        b.set(-4, 2, z, screen("west"))
    b.set(4, 2, 0, screen("east"))
    for x in (-2, 2):
        b.set(x, 2, -4, screen("north"))
    for x in (-3, 0, 3):
        b.set(x, 3, -5, log("z"))
    for z in (-3, 0):
        b.set(-5, 3, z, log("x"))
    b.bed(-2, 1, -3, "west", "yellow")
    b.bed(-2, 1, -1, "west", "white")
    b.set(0, 1, -3, "chest[facing=south]")
    b.set(3, 1, 0, "fletching_table")
    b.set(3, 1, 1, "barrel[facing=up]")
    b.set(0, 3, -1, HUNG)
    b.pots((-3, 1, 3, "pot"), (-4, 1, 3, "cactus"), (-3, 1, 1, "barrel[facing=up]"))
    b.ground([(x, z) for x in range(-3, 6) for z in range(3, 6) if not b.has(x, 0, z)], lambda x, y, z: b.paving(x, z, z == 5))
    return b
