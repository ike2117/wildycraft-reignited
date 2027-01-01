"""A: a trading town under ribbed turquoise domes, with wind towers and screened balconies. Palm. Fronts look south; see common.py."""
import math

from common import DAY, HUNG, LANTERN, ROD, TEAL, WAYS, WAYSTONE, WEATHERED, Blocks, arch, full, inward, log, octo, rim, screen, slab, stairs, star

WOOD = "palm"
GROUND = ("sand", "sandstone", "sandstone", "sandstone", "smooth_sandstone_stairs[facing=north]")
STONE = "smooth_sandstone"
TILE = TEAL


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


# Rounder great domes to choose from (round 3): the rings of Blocks.round_dome above the drum, and the copper. generate.py sets DOME to one of
# them for the villages aa, ab and ac; without it the dome is that of round 2. Rings
# that meet have the same outline, as others leave stubs. The sides stand upright for two blocks at most, and for three at a few corners.
DOME = None
U, N, S, SLAB = "under", None, "stairs", "slab"
GREAT_DOMES = {
    # A bulb: a round belly, then a hollow curve into a short point.
    "a": ([(4.5, U), (5.5, U), (6.5, N), (6.5, U), (7.5, N), (6.5, S), (6.5, N), (5.5, S), (4.5, S), (3.5, SLAB), (2.5, S), (1.5, S), (1.5, N),
           (0.5, S), (0.5, N)], gored(0, -1)),
    # A flame: the belly sits low, and the sides draw in steadily to a tall point.
    "b": ([(4.5, U), (5.5, U), (6.5, U), (7.5, N), (6.5, S), (5.5, S), (5.5, N), (4.5, S), (3.5, S), (3.5, N), (2.5, S), (1.5, S), (1.5, N),
           (0.5, S), (0.5, N), (0.5, N)], gored(0, -1)),
    # A turban: two blocks wider than A, rounder on top, with hardly a point, and of one colour.
    "c": ([(4.5, U), (5.5, U), (6.5, U), (7.5, N), (7.5, U), (8.5, N), (7.5, S), (7.5, N), (6.5, S), (5.5, S), (4.5, S), (3.5, SLAB), (1.5, SLAB),
           (0.5, S), (0.5, N)], plain),
}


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


def paving(b, x, z, edge=False):
    if edge and b.r.random() < 0.4:
        return "sand"
    if (x + z) % 4 == 0 and (x - z) % 4 == 0:
        return "terracotta"
    return "cut_sandstone" if b.noise(x, 0, z, 3.0, 9) < 0.6 else "sandstone"


def track(b, x, z):
    n = b.noise(x, 0, z, 3.5, 13)
    return b.pick(("cut_sandstone", 3), ("sandstone", 1)) if n > 0.74 else "dirt_path"


def stall(b, cx, cz, out, colours, goods):
    """A stall of five by three. out: +1 when its counter looks south."""
    b.cloth((cx - 2, cx + 2), 4, (min(cz, cz - out), max(cz, cz - out)), colours, lamp=(cx, cz), hem=[(cx + dx, cz + out) for dx in range(-2, 3)])
    for dx in (-2, 2):
        b.fill(cx + dx, (1, 3), cz - out, "wood_fence")
        b.fill(cx + dx, (1, 2), cz + out, "wood_fence")
    for dx, thing in zip((-1, 0, 1), goods):
        b.set(cx + dx, 1, cz + out, thing if thing.startswith("barrel[facing=up") else full(STONE) if dx else "barrel[facing=up]")
        if not thing.startswith("barrel"):
            b.set(cx + dx, 2, cz + out, thing)


def square():
    """A bell under a ribbed dome on eight slender pillars, between two stalls, a bed of cactus with a bench, and a trough."""
    b = Blocks(11)
    for x, z in octo(9):
        ring = (x, z) in rim(octo(6)) or (x, z) in rim(octo(5))
        b.set(x, 0, z, "orange_terracotta" if ring and (x + z) % 2 else "white_terracotta" if ring else paving(b, x, z, (x, z) in rim(octo(9)) and min(abs(x), abs(z)) > 1))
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
    b.round_dome(0, 0, 7, [(2.5, "under"), (3.5, None), (2.5, "stairs"), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)], ribbed(0, 0))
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
    for x, z in WAYSTONE:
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
    if DOME:
        layers, kind = GREAT_DOMES[DOME]
        b.round_dome(0, -1, 14, layers, kind)
        finial(b, 0, max(y for x, y, z in b.blocks if (x, z) == (0, -1)), -1)
    else:
        b.round_dome(0, -1, 14, [(5.5, "under"), (6.5, None), (6.5, None), (6.5, None), (5.5, "stairs"), (5.5, None), (4.5, "stairs"), (3.5, "stairs"),
                                 (2.5, "slab"), (0.5, "stairs"), (0.5, None)], ribbed(0, -1))
        finial(b, 0, 25, -1)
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
    b.fill((-1, 1), 9, 10, TILE)
    b.fill((-2, 2), 11, 9, full(STONE))
    b.fill((-1, 1), 11, 10, "chiseled_sandstone")
    b.set(0, 12, 10, slab(STONE))
    b.set(0, 12, 9, slab(STONE))
    for s in (-1, 1):
        b.banner(2 * s, 6, 11, "south")
    for x in (-3, 5):
        b.set(x, 7, 7, HUNG)
    b.lantern(0, 7, 7, 1)
    b.ground([(x, z) for x in range(-5, 8) for z in range(6, 11)], lambda x, y, z: paving(b, x, z))
    for z in (11, 12):
        b.ground([(x, z) for x in range(-2, 3)], lambda x, y, z: paving(b, x, z, abs(x) == 2))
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
    b.set(0, 2, -9, "wildycraft:prayer_altar[facing=south]")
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
    b.round_dome(tx, tz, 21, [(1.5, "under"), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)], ribbed(tx, tz))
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


def house_trade():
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
    b.set(0, 3, 3, star("x"))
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
    for m, colours in ((-4, ("blue", "white")), (4, ("blue", "white"))):
        b.cloth((m - 1, m + 1), 4, (4, 5), colours, posts=((m - 1, 6), (m + 1, 6)), hem=[(x, 6) for x in range(m - 1, m + 2)])
    crown(b, xs, zs, 11, 5, [(x, 3) for x in range(-3, 4)])
    b.drop(0, 11, 3)
    b.fill((-2, 2), 11, 3, full(STONE))
    b.fill((-1, 1), 12, 3, slab(STONE))
    # Windows.
    for x, z, out in ((5, 0, "east"), (5, -3, "east"), (-5, -1, "west"), (-2, -5, "north"), (1, -5, "north")):
        b.fill(x, (7, 8), z, screen(out))
        b.set(x, 9, z, TILE)
    for z in (-3, 0):
        b.set(5, 3, z, screen("east"))
    # Beam ends under the roof.
    for z in (-4, -1, 2):
        b.set(6, 10, z, log("x"))
        b.set(-6, 10, z, log("x"))
    wind_tower(b, 4, -4, 11, 8)
    # The head of the ladder, under a small dome.
    b.shell((-4, -2), (-4, -2), (11, 13), b.lime)
    b.round_dome(-3, -3, 14, [(1.5, "under"), (1.5, "stairs"), (0.5, "stairs"), (0.5, None)], plain)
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
    b.cloth((1, 3), 13, (0, 1), ("blue", "white"))
    for x in (1, 3):
        b.fill(x, (11, 12), 1, "wood_fence")
    b.fill((1, 3), 11, 0, stairs(STONE, "north"))
    b.pots((-6, 1, 4, "pot"), (6, 1, 2, "pot"), (6, 1, 1, "barrel[facing=up]"))
    b.ground([(x, z) for x in range(-5, 6) for z in range(4, 8)], lambda x, y, z: paving(b, x, z, z == 7))
    return b


def house_small():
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
    b.set(-1, 3, 1, star("x"))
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
    b.ground([(x, z) for x in range(-4, 6) for z in range(2, 6)], lambda x, y, z: paving(b, x, z))
    b.ground([(x, 6) for x in range(-2, 1)], "smooth_sandstone")
    b.cloth((3, 5), 4, (-1, 3), ("red", "yellow"), "z", ((3, 3), (5, 3)))
    b.fill((3, 5), 1, -1, stairs("wood", "north"))
    b.set(5, 1, 1, "water_cauldron[level=3]")
    b.pots((-4, 1, 5, "pot"), (-4, 1, 3, "cactus"), (5, 1, 5, "pot"), (4, 1, 5, "cactus"), (-4, 1, 4, "barrel[facing=up]"))
    return b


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


def lamp():
    return {(0, 1, 0): "chiseled_sandstone", (0, 2, 0): "sandstone_wall", (0, 3, 0): "wood_fence", (0, 4, 0): "wood_fence", (1, 4, 0): "wood_fence",
            (1, 3, 0): HUNG}


def palm(high):
    b = Blocks(high)
    b.palm(0, 0, high)
    return b.blocks


# Close pictures of the domes, and of the pierced screens.
MORE = (
    ("9_dome", "sanctuary", (25, 19.5, -17), (0, 19.3, -23), 42, DAY),
    ("10_dome_high", "sanctuary", (16, 27, -6), (0, 18.5, -23), 46, DAY),
    ("11_square_dome", "square", (8.5, 8.5, 11), (0, 9.5, 0), 50, DAY),
    ("12_bell_tower", "sanctuary", (-18, 22, -4), (-7.5, 20, -14.5), 50, DAY),
    ("13_small_dome", "house_small", (-24, 10.5, 30), (-14.2, 8.3, 19.5), 52, DAY),
    ("14_stair_dome", "house_trade", (4.5, 19, 9), (16.3, 16.3, 19), 56, DAY),
    ("15_healer_dome", "sanctuary", (19, 8.5, -14), (7.5, 8.2, -24), 56, DAY),
    ("17_dome_whole", "sanctuary", (34, 22, -15), (0, 21.5, -23), 46, DAY),
    ("18_dome_corner", "sanctuary", (23, 21, 0), (0, 21.5, -23), 50, DAY),
    ("16_balcony", "house_trade", (0.5, 8.5, 25.5), (9.5, 8, 18.8), 56, DAY),
)
TREES = {(-17, -7): palm(7), (24, 5): palm(6), (-22, 7): palm(5)}
BUILDINGS = {"square": square, "sanctuary": sanctuary, "house_trade": house_trade, "house_small": house_small}
