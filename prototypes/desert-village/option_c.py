"""C: a white shrine town of lotus columns, blue and gold friezes, water, and deep red loggias. Mangrove. Fronts look south; see common.py."""
import math

from common import HUNG, LANTERN, WAYS, WAYSTONE, Blocks, full, inward, lattice, log, octo, rim, slab, stairs, star

WOOD = "mangrove"
GROUND = ("sand", "sandstone", "sandstone", "sandstone", "smooth_sandstone_stairs[facing=north]")
WHITE, STONE, BLUE, GOLD = "smooth_quartz", "smooth_sandstone", "blue_concrete", "yellow_concrete"
PILLAR = "quartz_pillar[axis=y]"


def lotus(b, x, z, y, high, r, lip=BLUE):
    """A slender column that opens like a flower. Its flat top lies at y + high."""
    b.fill(x, (y, y + high - 1), z, PILLAR)
    b.set(x, y, z, "chiseled_quartz_block")
    k = min(r, 3)
    b.dome(x, z, y + high - math.ceil(k) - 1, [(0, 0.55), (0.4 * k, 0.9), (0.75 * k, 0.5 * r), (k, 0.82 * r), (k + 0.5, r + 0.1), (math.ceil(k) + 1, r + 0.1)], WHITE, 9)
    b.fill(x, (y + 1, y + high - math.ceil(k)), z, PILLAR)
    top = y + high
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if math.hypot(dx, dz) <= r + 0.1:
                edge = math.hypot(dx, dz) > r - 0.9
                b.set(x + dx, top, z + dz, lip if edge else full(WHITE))


def ring(xs, zs):
    """The cells around the edge of a rectangle, with the side that each looks out to."""
    for x in range(xs[0], xs[1] + 1):
        for z in range(zs[0], zs[1] + 1):
            if x in xs or z in zs:
                yield x, z, "south" if z == zs[1] else "north" if z == zs[0] else "east" if x == xs[1] else "west"


def cornice(b, xs, zs, y, kind=WHITE, skip=()):
    """A moulding that leans out by one block all around a wall that fills xs, zs."""
    back = {"south": "north", "north": "south", "east": "west", "west": "east"}
    for x, z, side in ring((xs[0] - 1, xs[1] + 1), (zs[0] - 1, zs[1] + 1)):
        if (x, z) not in skip:
            b.set(x, y, z, stairs(kind, back[side], "top"))
            b.put(x, y + 1, z, slab(kind))


def horns(b, xs, zs, y, high=2):
    """Steps that rise to the corners of a flat roof."""
    for x in xs:
        for z in zs:
            b.fill(x, (y, y + high - 1), z, full(WHITE))
            b.set(x, y + high, z, slab(WHITE))
            for dx, dz in ((1 if x == xs[0] else -1, 0), (0, 1 if z == zs[0] else -1)):
                for i in range(1, high + 1):
                    b.fill(x + dx * i, (y, y + high - i), z + dz * i, full(WHITE)) if i < high else None
                    b.put(x + dx * i, y + high - i, z + dz * i, slab(WHITE))


def white(b):
    return lambda x, y, z: "cut_sandstone" if y <= 1 else full(WHITE)


def frieze(x, z):
    return GOLD if (x + z) % 4 == 0 else BLUE


def paving(b, x, z, edge=False):
    if edge and b.r.random() < 0.4:
        return "sand"
    return "smooth_quartz" if (x + z) % 2 else "cut_sandstone"


def track(b, x, z):
    return paving(b, x, z)


def stall(b, cx, cz, out, colours, goods):
    b.cloth((cx - 2, cx + 2), 4, (min(cz, cz - out), max(cz, cz - out)), colours, lamp=(cx, cz), hem=[(cx + dx, cz + out) for dx in range(-2, 3)])
    for dx in (-2, 2):
        b.fill(cx + dx, (1, 3), cz - out, "wood_fence")
        b.fill(cx + dx, (1, 2), cz + out, "wood_fence")
    for dx, thing in zip((-1, 0, 1), goods):
        up = thing.startswith("barrel")
        b.set(cx + dx, 1, cz + out, thing if up else "wood_planks")
        if not up:
            b.set(cx + dx, 2, cz + out, thing)


def square():
    """Four lotus columns hold up their own roof above the bell, on an island in a ring of water."""
    b = Blocks(13)
    for x, z in octo(9):
        b.set(x, 0, z, paving(b, x, z, (x, z) in rim(octo(9)) and min(abs(x), abs(z)) > 1))
    for x, z in rim(octo(6)):
        b.set(x, 0, z, "smooth_quartz")
    for x, z in rim(octo(5)):
        if min(abs(x), abs(z)) > 1:
            b.set(x, 0, z, "water")
            b.set(x, -1, z, "prismarine_bricks")
    for x, z in octo(4):
        edge = (x, z) in rim(octo(4))
        b.set(x, 1, z, stairs(WHITE, inward(x, z)) if edge else BLUE if (x, z) in rim(octo(2)) else GOLD if (x, z) == (0, 0) else "smooth_quartz")
    for s in (-1, 1):
        lotus(b, 2 * s, 2, 2, 6, 2.5)
        lotus(b, 2 * s, -2, 2, 6, 2.5)
    b.fill((-1, 1), 8, (-1, 1), lattice())
    b.fill((-1, 1), 7, 0, log("x"))
    b.set(0, 6, 0, log("y"))
    b.set(0, 5, 0, "bell[attachment=ceiling,facing=north]")
    # A lantern of stars on top.
    for x in (-1, 1):
        for z in (-1, 1):
            b.fill(x, (9, 10), z, PILLAR)
    for dx, dz in WAYS.values():
        b.set(dx, 9, dz, star("x" if dz else "z"))
        b.set(dx, 10, dz, star("x" if dz else "z"))
    b.set(0, 9, 0, LANTERN)
    b.fill((-1, 1), 11, (-1, 1), full(WHITE))
    cornice(b, (-1, 1), (-1, 1), 11)
    b.set(0, 12, 0, GOLD)
    b.set(0, 13, 0, "lightning_rod[facing=up]")
    for x, z in ((3, 3), (-3, 3), (3, -3), (-3, -3)):
        b.set(x, 7, z, full(WHITE)) if not b.has(x, 7, z) else None
    stall(b, -5, -7, 1, ("blue", "white"), ("melon", "barrel[facing=up]", "potted_cactus"))
    stall(b, 5, 7, -1, ("blue", "yellow"), ("decorated_pot[facing=north]", "pumpkin", "barrel[facing=up]"))
    # Benches with a tall planter.
    for x in (-8, -7, -6, -5):
        b.set(x, 1, 7, stairs(WHITE, "south")) if x < -5 else None
    b.set(-8, 1, 6, "chiseled_sandstone")
    b.set(-8, 2, 6, "potted_cactus")
    b.set(-5, 1, 7, "chiseled_sandstone")
    b.set(-5, 2, 7, LANTERN)
    for x, z in WAYSTONE:
        b.set(x, 0, z, "chiseled_sandstone" if (x, z) == (7, -3) else "smooth_quartz")
    b.pots((8, 1, 4, "pot"), (-8, 1, -4, "pot"))
    return b


def sanctuary():
    """A hall with rows of star windows high above a deep porch of lotus columns, all on a stone base, with the bell on its roof."""
    b = Blocks(7)
    b.fill((-9, 9), 0, (-11, 9), "sandstone")
    b.fill((-9, 9), 1, (-11, 8), "cut_sandstone")
    b.fill((-9, 9), 2, (-11, 8), STONE)
    for x in range(-4, 5):
        b.set(x, 2, 9, stairs(STONE, "north"))
        b.set(x, 1, 9, full(STONE))
        b.set(x, 1, 10, stairs(STONE, "north"))
        b.set(x, 0, 10, STONE)
        for z in (11, 12):
            b.set(x, 0, z, paving(b, x, z, abs(x) > 2))
    for s in (-1, 1):
        b.fill(5 * s, (1, 2), (9, 10), "cut_sandstone")
        b.set(5 * s, 3, 10, "decorated_pot[facing=south]")
        b.set(5 * s, 3, 9, slab(STONE))
    # The porch: its ceiling is red wood, and its edge carries the frieze.
    b.fill((-9, 9), 10, (-11, 8), "wood_planks")
    for x, z, side in ring((-9, 9), (-11, 8)):
        b.set(x, 10, z, frieze(x, z))
        b.set(x, 11, z, full(WHITE))
    cornice(b, (-9, 9), (-11, 8), 11)
    for x, z, side in list(ring((-10, 10), (-12, 9))):
        b.drop(x, 12, z)
    b.fill((-8, 8), 11, (-10, 7), STONE)
    for x in (-8, -4, 4, 8):
        lotus(b, x, 7, 3, 6, 1.6, WHITE)
        b.set(x, 9, 7, full(WHITE))
    for s in (-1, 1):
        for z in (2, -3):
            lotus(b, 8 * s, z, 3, 6, 1.6, WHITE)
    for x in (-6, 0, 6):
        for z in (6,):
            b.set(x, 9, z, HUNG)
    # The hall.
    hx, z0, z1 = 5, -10, 4
    b.shell((-hx, hx), (z0, z1), (3, 17), lambda x, y, z: "cut_sandstone" if y < 5 else full(WHITE))
    b.carve((-4, 4), (3, 17), (z0 + 1, z1 - 1))
    for x, z, side in ring((-hx, hx), (z0, z1)):
        b.set(x, 5, z, "chiseled_sandstone" if (x + z) % 3 == 0 else "cut_sandstone")
        b.set(x, 16, z, frieze(x, z))
        b.set(x, 12, z, STONE)
    for z in range(z0 + 1, z1):
        if (z - z0) % 3:
            for s in (-1, 1):
                b.fill(hx * s, (13, 15), z, star("z"))
        else:
            for s in (-1, 1):
                b.set(hx * s, 15, z, "chiseled_quartz_block")
    for z in (z0, z1):
        for x in (-3, 0, 3):
            b.fill(x, (13, 15), z, star("x"))
        for x in (-4, -2, -1, 1, 2, 4):
            b.fill(x, (13, 15), z, PILLAR)
    b.fill((-hx, hx), 17, (z0, z1), full(WHITE))
    b.fill((-4, 4), 17, (z0 + 1, z1 - 1), "wood_planks")
    cornice(b, (-hx, hx), (z0, z1), 17)
    b.fill((-4, 4), 18, (z0 + 1, z1 - 1), slab(STONE))
    horns(b, (-hx, hx), (z0, z1), 18, 3)
    # The bell, under four small lotus columns.
    for x in (-2, 2):
        for z in (-4, 0):
            lotus(b, x, z, 18, 5, 1.6)
    b.fill((-3, 3), 23, (-5, 1), full(WHITE), put=True)
    b.fill((-1, 1), 23, (-3, -1), log("x"))
    b.set(0, 22, -2, log("y"))
    b.set(0, 21, -2, "bell[attachment=ceiling,facing=north]")
    b.fill((-1, 1), 24, (-3, -1), slab(WHITE))
    b.set(0, 24, -2, GOLD)
    b.set(0, 25, -2, "lightning_rod[facing=up]")
    # The door, twice as high as a man, below a winged lintel.
    b.fill((-3, 3), (3, 9), z1, full(WHITE))
    b.fill((-2, 2), (3, 8), z1, "cut_sandstone")
    b.carve((-1, 1), (3, 7), z1)
    b.fill((-2, 2), 8, z1, BLUE)
    b.set(0, 8, z1, GOLD)
    for s in (-1, 1):
        b.set(3 * s, 8, z1, GOLD)
        b.banner(3 * s, 6, z1 + 1, "south")
        b.set(2 * s, 3, z1 + 1, "decorated_pot[facing=south]")
    # Inside.
    for x in range(-4, 5):
        for z in range(z0 + 1, z1 + 1):
            b.set(x, 2, z, "smooth_quartz" if (x + z) % 2 else STONE)
    b.fill((-1, 1), 3, (-5, 2), "blue_carpet")
    for z in (-7, -4, -1, 2):
        for s in (-1, 1):
            b.fill(4 * s, (3, 11), z, PILLAR)
            b.set(4 * s, 11, z, "chiseled_quartz_block")
            b.set(4 * s, 12, z, log("x"))
            b.set(3 * s, 12, z, stairs("wood", "east" if s > 0 else "west", "top"))
        b.fill((-4, 4), 16, z, log("x"))
    for z in (-4, 2):
        b.lantern(0, 15, z, 4)
    for s in (-1, 1):
        for z in (-3, 0):
            b.fill((min(2 * s, 3 * s), max(2 * s, 3 * s)), 3, z, stairs("wood", "south"))
        b.set(4 * s, 3, 1, "water_cauldron[level=3]")
        b.set(4 * s, 3, -2, LANTERN)
        for z in (-5, 0):
            b.set(hx * s, 7, z, star("z"))
            b.set(hx * s, 8, z, star("z"))
    b.fill((-4, 4), 3, (-9, -7), full(WHITE), put=True)
    b.fill((-4, 4), 3, -9, full(WHITE))
    b.fill((-3, 3), 3, -6, stairs(WHITE, "north"))
    b.set(0, 4, -8, "wildycraft:prayer_altar[facing=south]")
    b.fill((-2, 2), (4, 10), z0, "blue_wool")
    b.set(0, 4, z0, "gold_block")
    for x in (-3, 3):
        b.fill(x, (4, 10), z0, GOLD)
    b.fill((-3, 3), 11, z0, GOLD)
    for x, y in ((0, 9), (0, 8), (0, 7), (-1, 8), (1, 8)):
        b.set(x, y, z0, star("x"))
    for s in (-1, 1):
        b.set(s, 4, -8, "white_candle[candles=3,lit=false]")
        b.fill(3 * s, (4, 5), -8, PILLAR)
        b.set(3 * s, 6, -8, LANTERN)
        b.set(4 * s, 4, -8, "potted_cactus")
    # The healer's cell, under the porch, with the way up to the roof and the bell.
    b.shell((5, 9), (-10, -6), (3, 9), lambda x, y, z: "cut_sandstone" if y < 5 else full(WHITE))
    b.carve((6, 8), (3, 9), (-9, -7))
    for y in (5, 6):
        b.set(9, y, -8, lattice("z"))
        b.set(7, y, -6, lattice("x"))
    b.drop(4, 4, -8)
    b.set(4, 3, -8, full(WHITE))
    b.carve(5, (4, 5), -8)
    b.door(5, 4, -8, "east")
    b.set(5, 6, -8, "cut_sandstone")
    b.set(5, 3, -8, full(WHITE))
    b.set(6, 3, -8, stairs(WHITE, "west"))
    b.set(8, 3, -9, "brewing_stand")
    b.set(7, 3, -9, "chest[facing=south]")
    b.set(8, 3, -7, "lectern[facing=north]")
    b.set(7, 9, -7, HUNG)
    b.carve(6, (10, 12), -7)
    b.fill(6, (3, 17), -7, "ladder[facing=east]")
    b.carve(6, 18, -7)
    b.set(5, 13, -7, full(WHITE))
    b.set(5, 14, -7, full(WHITE))
    b.set(5, 15, -7, full(WHITE))
    b.carve(5, 18, -7)
    return b


def house_trade():
    """A weaver's house: an open hall of columns below, and a deep red loggia above it."""
    b = Blocks(23)
    b.fill((-6, 6), 0, (-5, 6), "sandstone")
    b.fill((-6, 6), 0, (3, 6), lambda x, y, z: paving(b, x, z))
    b.shell((-5, 5), (-5, 2), (1, 5), lambda x, y, z: "cut_sandstone" if y < 3 else full(WHITE))
    b.fill((-4, 4), 0, (-4, 1), STONE)
    b.fill((-5, 5), 6, (-5, 5), "wood_planks")
    for x, z, side in ring((-5, 5), (-5, 5)):
        b.set(x, 6, z, frieze(x, z))
    b.set(0, 6, 5, GOLD)
    cornice(b, (-5, 5), (-5, 5), 6)
    for x, z, side in list(ring((-6, 6), (-6, 6))):
        b.drop(x, 7, z)
    for x in (-5, -2, 2, 5):
        lotus(b, x, 5, 1, 5, 1.0, frieze(x, 5))
        b.set(x, 6, 5, GOLD)
    # Openings of the shop.
    for m in (-3, 3):
        b.carve((m - 1, m + 1), (2, 4), 2)
        b.fill((m - 1, m + 1), 1, 2, full(WHITE))
        for x in (m - 1, m + 1):
            b.set(x, 4, 2, stairs(WHITE, "west" if x < m else "east", "top"))
    b.carve(0, (1, 2), 2)
    b.door(0, 1, 2, "north")
    b.set(0, 3, 2, star("x"))
    b.pots((-4, 2, 2, "pot"), (-2, 2, 2, "cactus"), (4, 2, 2, "pot"))
    # The upper floor: a room behind, and the loggia before it.
    b.shell((-5, 5), (-5, 1), (7, 11), lambda x, y, z: full(WHITE))
    for x in range(-5, 6):
        b.set(x, 7, 5, "wood_fence")
    for z in (2, 3, 4):
        for x in (-5, 5):
            b.set(x, 7, z, "wood_fence")
    for x in (-5, -2, 2, 5):
        b.fill(x, (7, 10), 5, log())
        for s in (-1, 1):
            if -5 <= x + s <= 5:
                b.set(x + s, 10, 5, stairs("wood", "west" if s > 0 else "east", "top"))
    b.carve(0, (7, 8), 1)
    b.door(0, 7, 1, "north")
    for m in (-3, 3):
        b.fill((m - 1, m), (8, 9), 1, lattice("x"))
    b.set(0, 9, 1, star("x"))
    # The roof: wide and red, with a turned-up edge.
    b.fill((-5, 5), 11, (-5, 5), "wood_planks")
    for x, z, side in ring((-5, 5), (-5, 5)):
        b.set(x, 11, z, log("x" if side in ("south", "north") else "z"))
    cornice(b, (-5, 5), (-5, 5), 11, "wood")
    for x, z, side in ring((-6, 6), (-6, 6)):
        b.set(x, 12, z, full(WHITE))
    for x, z, side in ring((-7, 7), (-7, 7)):
        if (x + z) % 2 == 0 and abs(x) != abs(z):
            b.set(x, 12, z, log("x" if side in ("east", "west") else "z"))
    b.fill((-5, 5), 12, (-5, 5), full(WHITE))
    horns(b, (-5, 5), (-5, 5), 13, 2)
    # Beams under it, and a shaded place to sleep on top.
    for x in (-4, -1, 1, 4):
        b.set(x, 11, 5, log("z"))
    for x in (0, 4):
        for z in (-4, 0):
            b.fill(x, (13, 15), z, "wood_fence")
    b.cloth((0, 4), 16, (-4, 0), ("blue", "white"), "x")
    b.fill((2, 3), 13, -2, "blue_carpet")
    b.fill(-4, (1, 12), -4, "ladder[facing=south]")
    for z in (-3, 0):
        for x, y in ((5, 8), (5, 9), (-5, 8), (-5, 9)):
            b.set(x, y, z, lattice("z"))
        b.set(5, 10, z, BLUE)
        b.set(-5, 10, z, BLUE)
        b.set(5, 3, z, star("z"))
    for x in (-2, 2):
        b.set(x, 8, -5, lattice("x"))
        b.set(x, 9, -5, lattice("x"))
    # Inside.
    b.set(-1, 1, -4, "loom[facing=south]")
    b.set(0, 1, -4, "loom[facing=south]")
    b.set(1, 1, -4, "blue_wool")
    b.set(1, 2, -4, "white_wool")
    b.set(4, 1, -4, "chest[facing=west]")
    b.set(3, 1, -4, "barrel[facing=up]")
    b.fill((-1, 1), 1, (-2, 0), "blue_carpet")
    b.set(0, 5, -1, HUNG)
    b.set(-3, 5, 4, HUNG)
    b.set(3, 5, 4, HUNG)
    b.bed(3, 7, -3, "east", "blue")
    b.bed(3, 7, -1, "east", "white")
    b.set(1, 7, -4, "chest[facing=south]")
    b.set(0, 10, -2, HUNG)
    b.set(0, 10, 3, HUNG)
    b.pots((-5, 1, 4, "pot"), (-4, 1, 4, "barrel[facing=up]"), (5, 1, 3, "pot"), (4, 7, 4, "cactus"), (-4, 7, 4, "pot"))
    return b


def house_small():
    """A white house whose round room wears a roof like a great lotus, beside a pool."""
    b = Blocks(33)
    # The round room.
    cx, cz = -2, -2
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            away = math.hypot(dx, dz)
            x, z = cx + dx, cz + dz
            if away < 3.6:
                b.set(x, 0, z, "sandstone" if away >= 2.6 else STONE)
                if away >= 2.6:
                    b.fill(x, (1, 5), z, lambda px, y, pz: "cut_sandstone" if y < 2 else full(WHITE))
                    b.set(x, 5, z, frieze(dx, dz + 1))
    b.dome(cx, cz, 6, [(0, 3.0), (0.5, 3.6), (1.2, 4.1), (2.0, 4.3)], WHITE, 9)
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            away = math.hypot(dx, dz)
            if away < 4.5:
                b.set(cx + dx, 7, cz + dz, "wood_planks" if away < 3.5 else BLUE)
                if away < 3.4:
                    b.set(cx + dx, 8, cz + dz, slab(WHITE))
    b.dome(cx, cz, 8, [(0, 3.2), (0.8, 3.1), (1.6, 2.6), (2.3, 1.7), (2.8, 0.6), (3, 0)], WHITE, 9)
    b.tip(cx, 8, cz, GOLD)
    b.carve((cx - 1, cx + 1), 6, (cz - 1, cz + 1))
    for dx, dz in WAYS.values():
        b.fill(cx + 3 * dx, (2, 3), cz + 3 * dz, lattice("x" if dz else "z"))
    # The kitchen beside it, under a red roof with deep eaves.
    b.shell((1, 5), (-5, 0), (0, 4), lambda x, y, z: "cut_sandstone" if y < 2 else full(WHITE))
    b.fill((2, 4), 0, (-4, -1), STONE)
    for z in range(-4, 0):
        if math.hypot(1 - cx, z - cz) < 2.7:
            b.carve(1, (1, 4), z)
    b.fill((1, 5), 5, (-5, 0), "wood_planks", put=True)
    for x, z, side in ring((2, 6), (-6, 1)):
        if x > 1:
            b.put(x, 5, z, stairs("wood", {"south": "north", "north": "south", "east": "west", "west": "east"}[side], "top"))
    b.fill((3, 5), 6, (-5, 0), slab("wood"), put=True)
    b.set(5, 2, -2, star("z"))
    b.set(5, 2, -3, star("z"))
    b.set(3, 2, -5, lattice("x"))
    # The door, between two columns.
    b.carve(cx, (1, 2), cz + 3)
    b.door(cx, 1, cz + 3, "north")
    b.set(cx, 3, cz + 3, star("x"))
    for x in (cx - 2, cx + 2):
        lotus(b, x, 3, 1, 4, 1.0)
    for x in range(cx - 2, cx + 3):
        b.set(x, 5, 3, frieze(x, 0))
        b.put(x, 5, 2, "wood_planks")
    b.set(cx, 4, 3, HUNG)
    # Inside.
    b.bed(-3, 1, -4, "east", "blue")
    b.set(-4, 1, -2, "chest[facing=east]")
    b.set(-4, 1, -1, "decorated_pot[facing=east]")
    b.set(4, 1, -4, "smoker[facing=west,lit=false]")
    b.set(3, 1, -4, "barrel[facing=up]")
    b.bed(4, 1, -2, "south", "white")
    b.set(cx, 1, cz, "blue_carpet")
    b.set(cx, 6, cz, log("y"))
    b.set(cx, 5, cz, HUNG)
    b.set(3, 4, -3, HUNG)
    # The court: a low white wall, a gate with horns, and a pool.
    for x, z, side in ring((-6, 6), (2, 6)):
        if side != "north" and (abs(x) > 1 or z < 6):
            b.put(x, 1, z, "cut_sandstone")
            b.put(x, 2, z, slab(WHITE))
    for x in (-2, 2):
        b.fill(x, (1, 4), 6, full(WHITE))
        b.set(x, 5, 6, slab(WHITE))
        b.set(x, 1, 6, "cut_sandstone")
    b.fill((-1, 1), 4, 6, frieze(0, 1))
    b.set(0, 4, 6, GOLD)
    b.fill((-1, 1), 5, 6, slab(WHITE))
    for x in range(-5, 6):
        for z in range(2, 6):
            if not b.has(x, 0, z):
                b.set(x, 0, z, paving(b, x, z))
    for x in range(-1, 2):
        b.set(x, 0, 6, STONE)
    for x in range(2, 6):
        for z in (3, 4, 5):
            inside = x in (3, 4) and z == 4
            b.set(x, 0, z, "water" if inside else "smooth_quartz")
            if inside:
                b.set(x, -1, z, "prismarine_bricks")
    b.pots((-5, 1, 5, "pot"), (-5, 1, 4, "cactus"), (5, 1, 5, "cactus"), (5, 1, 2, "fletching_table"))
    return b


def lamp():
    return {(0, 1, 0): "chiseled_quartz_block", (0, 2, 0): PILLAR, (0, 3, 0): PILLAR, (0, 4, 0): BLUE, (1, 4, 0): slab("wood"),
            (-1, 4, 0): slab("wood"), (1, 3, 0): HUNG, (-1, 3, 0): HUNG, (0, 5, 0): slab(WHITE)}


SHOTS = {"5_sanctuary_int": ((0.5, 5.8, -17.2), (0.5, 7.4, -32))}
MONK = (2.7, -27.5, 3)
BUILDINGS = {"square": square, "sanctuary": sanctuary, "house_trade": house_trade, "house_small": house_small}
