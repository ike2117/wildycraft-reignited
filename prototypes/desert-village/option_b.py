"""B: a frontier town of earth, with leaning walls, beam ends, horned towers and beehive domes. Acacia. Fronts look south; see common.py."""
import math

from common import HUNG, LANTERN, WAYS, WAYSTONE, Blocks, arch, inward, lattice, log, octo, rim, slab, stairs, star

WOOD = "acacia"
GROUND = ("sand", "sandstone", "mud_bricks", "mud_bricks", "mud_brick_stairs[facing=north]")
MUD = "mud_brick"
RED = "smooth_red_sandstone"
BEAM = "wood_log"
HIVE = [(0, 1.0), (0.4, 0.98), (0.7, 0.9), (0.95, 0.77), (1.15, 0.6), (1.3, 0.4), (1.4, 0.0)]


def hive(r, high=1.0):
    return [(t * r * high, w * r) for t, w in HIVE]


def earth(b):
    return lambda *p: (b.mud(*p[-3:]), MUD)


def mass(b, xs, zs, y0, y1, ledge=99, curve=1.0, mat=None):
    """A solid mass with round corners. Above `ledge` it is one block narrower on every side, with a slope between."""
    def inside(x, y, z):
        lean = min(max(y - ledge, 0), 1)
        ax, bx, az, bz = xs[0] - 0.5 + lean, xs[1] + 0.5 - lean, zs[0] - 0.5 + lean, zs[1] + 0.5 - lean
        if not (ax <= x <= bx and az <= z <= bz):
            return False
        dx, dz = max(ax + curve - x, x - bx + curve, 0), max(az + curve - z, z - bz + curve, 0)
        return math.hypot(dx, dz) <= curve
    b.shape(xs, (y0, y1), zs, inside, mat or earth(b), plain=lambda y: y != ledge)


def horn(b, x, y, z, r=0.9, high=4):
    """A pinnacle that stands on a corner, with a pale tip."""
    tall = max(1, round(high * 0.6))
    b.fill(x, (y, y + tall - 1), z, "packed_mud")
    b.set(x, y + tall, z, "mud_brick_wall")
    b.set(x, y + tall + 1, z, slab("red_sandstone")) if r > 0.75 else None


def painted(b, xs, ys, zs):
    """A band of white with a red zigzag, on all that is plain earth."""
    for x in range(xs[0], xs[1] + 1):
        for y in range(ys[0], ys[1] + 1):
            for z in range(zs[0], zs[1] + 1):
                if b.blocks.get((x, y, z)) in ("packed_mud", "mud_bricks"):
                    b.set(x, y, z, RED if (x + z + y) % 2 == 0 and ys[0] != ys[1] else "white_terracotta")


def beam(b, side, x, y, z, long=1):
    """The end of a beam that sticks out of a wall at x, z."""
    dx, dz = WAYS[side]
    for i in range(1, long + 1):
        b.put(x + dx * i, y, z + dz * i, log("x" if dx else "z", BEAM))


def slit(b, x, y, z, axis, high=2):
    """A narrow window in a pale frame."""
    for dy in range(-1, high + 1):
        for s in (-1, 0, 1):
            p = (x + s, y + dy, z) if axis == "x" else (x, y + dy, z + s)
            if b.has(*p):
                b.set(*p, "white_terracotta")
    b.fill(x, (y, y + high - 1), z, lattice(axis))


def paving(b, x, z, edge=False):
    n = b.noise(x, 0, z, 3.0, 9)
    if edge and b.r.random() < 0.45:
        return "sand"
    if n > 0.64:
        return "mud_bricks"
    return b.pick(("packed_mud", 6), ("dirt_path", 2)) if n > 0.36 else b.pick(("dirt_path", 3), ("coarse_dirt", 1))


def track(b, x, z):
    n = b.noise(x, 0, z, 3.5, 13)
    return "packed_mud" if n > 0.6 else "dirt_path" if n > 0.3 else b.pick(("coarse_dirt", 1), ("dirt_path", 2))


def stall(b, cx, cz, out, colours, goods):
    """A stall between two thick posts of earth, its cloth on round beams."""
    for dx in (-2, 2):
        b.fill(cx + dx, (1, 3), cz - out, "mud_brick_wall")
        b.fill(cx + dx, (1, 2), cz + out, "mud_brick_wall")
        b.set(cx + dx, 3, cz, "wood_fence")
    b.cloth((cx - 2, cx + 2), 4, (min(cz, cz - out), max(cz, cz - out)), colours, lamp=(cx, cz), hem=[(cx + dx, cz + out) for dx in range(-2, 3)])
    for dx, thing in zip((-1, 0, 1), goods):
        up = thing.startswith("barrel")
        b.set(cx + dx, 1, cz + out, thing if up else "barrel[facing=up]" if dx else "mud_bricks")
        if not up:
            b.set(cx + dx, 2, cz + out, thing)


def square():
    """The bell hangs in an open beehive on four legs. Around it: two stalls, a round well, and a bed of cactus."""
    b = Blocks(12)
    for x, z in octo(9):
        ring = (x, z) in rim(octo(6))
        b.set(x, 0, z, RED if ring and (x + z) % 2 else paving(b, x, z, (x, z) in rim(octo(9)) and min(abs(x), abs(z)) > 1))
    profile = [(0, 4.4), (4, 4.4), (5.5, 4.0), (7, 3.1), (8, 2.1), (9, 0.6), (9.4, 0)]
    b.dome(0, 0, 1, profile, earth(b), 1.5, 0, 0, 8, 4)
    painted(b, (-5, 5), (6, 6), (-5, 5))
    for x in range(-2, 3):
        for y in range(1, 7):
            for z in (-4, 4):
                for p in ((x, y, z), (z, y, x)):
                    if b.has(*p):
                        b.set(*p, RED)
    gate = arch(0, 1.5, 3.6, 2.6, 1)
    b.cut((-2, 2), (1, 6), (-5, 5), lambda x, y, z: gate(x, y), RED)
    b.cut((-5, 5), (1, 6), (-2, 2), lambda x, y, z: gate(z, y), RED)
    b.tip(0, 8, 0, "mud_brick_wall", "mud_brick_wall")
    for y, r in ((8, 2),):
        for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
            b.put(dx * r, y, dz * r, log("y", BEAM))
        for side, (dx, dz) in WAYS.items():
            at = 0
            while b.has(dx * at, y, dz * at) or at < r:
                at += 1
            b.put(dx * at, y, dz * at, log("x" if dx else "z", BEAM))
    for s in (-1, 1):
        for t in (-1, 1):
            horn(b, 4 * s, 1, 4 * t, 0.9, 7)
    b.fill((-3, 3), 6, 0, log("x", BEAM))
    b.set(0, 5, 0, log("x", BEAM))
    b.set(0, 4, 0, "bell[attachment=ceiling,facing=north]")
    for x in (-2, 2):
        b.lantern(x, 5, 0, 0)
    for x, z in octo(2):
        b.set(x, 0, z, RED if (x, z) in rim(octo(2)) else "chiseled_red_sandstone" if (x, z) == (0, 0) else "cut_red_sandstone")
    stall(b, -5, -6, 1, ("orange", "yellow"), ("melon", "barrel[facing=up]", "decorated_pot[facing=south]"))
    stall(b, 5, 6, -1, ("purple", "orange"), ("potted_cactus", "decorated_pot[facing=north]", "barrel[facing=up]"))
    # The well: a round curb, and a beam on two posts.
    for x, z in rim(octo(2)):
        b.set(x - 6, 1, z + 6, stairs(MUD, inward(x, z)) if 0 not in (x, z) else "mud_bricks")
    for x, z in octo(1):
        b.set(x - 6, 1, z + 6, "water_cauldron[level=3]")
    for s in (-1, 1):
        b.fill(-6 + 2 * s, (2, 3), 6, "mud_brick_wall")
        b.set(-6 + 2 * s, 4, 6, "mud_bricks")
    b.fill((-7, -5), 4, 6, log("x", BEAM))
    b.lantern(-6, 3, 6, 1)
    # Cactus in a raised bed.
    for x in range(3, 8):
        for z in (-8, -7, -6):
            edge = x in (3, 7) or z in (-8, -6)
            b.set(x, 1, z, "mud_bricks" if edge and (x + z) % 2 else "cut_red_sandstone" if edge else "sand")
    for x, high in ((4, 2), (6, 3)):
        b.fill(x, (2, 1 + high), -7, "cactus")
    b.set(5, 2, -7, "dead_bush")
    b.fill((4, 6), 1, -5, stairs("wood", "north"))
    b.pots((3, 2, -6, "pot"), (-8, 1, -4, "pot"), (8, 1, 4, "pot"))
    for x, z in WAYSTONE:
        b.set(x, 0, z, "chiseled_red_sandstone" if (x, z) == (7, -3) else RED)
    return b


def sanctuary():
    """A fortress of earth: a tall gate tower with the bell, two lower ones, horns along its walls, and a beehive above the altar."""
    b = Blocks(6)
    mass(b, (-7, 7), (-9, 6), 0, 9, 99, 1.5)
    b.carve((-5, 5), (1, 8), (-7, 5))
    b.fill((-5, 5), 0, (-7, 5), "smooth_sandstone")
    for z in (-7, -3, 1, 5):
        for s in (-1, 1):
            b.fill(8 * s, (0, 8), z, b.mud)
            b.fill(9 * s, (0, 2), z, b.mud)
            b.set(9 * s, 3, z, stairs(MUD, "west" if s > 0 else "east"))
            b.set(8 * s, 9, z, "mud_bricks")
            horn(b, 8 * s, 10, z, 0.8, 2.6)
    for s in (-1, 1):
        for z in range(-8, 6):
            if z % 2 == 0:
                beam(b, "east" if s > 0 else "west", 7 * s, 7, z)
            b.put(7 * s, 10, z, slab(MUD))
        for z in (-5, -1, 3):
            slit(b, 7 * s, 4, z, "z")
            b.carve(6 * s, (4, 5), z)
    for x in range(-6, 7):
        b.put(x, 10, -9, slab(MUD) if x % 3 else "mud_bricks")
    # The beehive above the altar.
    for x in range(-4, 5):
        for z in range(-8, 1):
            if math.hypot(x, z + 4) < 3.4:
                b.drop(x, 9, z)
    b.dome(0, -4, 10, hive(4.7, 1.3), lambda *p: ("packed_mud", MUD), 1.4, 0, 0, 7)
    for y, turn in ((14, 1),):
        for i in range(8):
            a = math.pi / 4 * (i + turn / 2)
            for r in range(2, 7):
                x, z = round(r * math.cos(a)), -4 + round(r * math.sin(a))
                if not b.has(x, y, z):
                    near = [(x + dx, y, z + dz) for dx, dz in WAYS.values() if b.has(x + dx, y, z + dz)]
                    if near:
                        b.set(x, y, z, log("x" if abs(math.cos(a)) >= 0.7 else "z", BEAM))
                    break
    top = max(p[1] for p in b.blocks if (p[0], p[2]) == (0, -4))
    b.tip(0, top, -4, "mud_brick_wall", "mud_brick_wall")
    painted(b, (-6, 6), (10, 11), (-9, 1))
    # The towers in front.
    for s in (-1, 1):
        mass(b, (min(5 * s, 9 * s), max(5 * s, 9 * s)), (5, 9), 0, 12, 7, 1.0)
        for y in (4, 9):
            for t in (-1, 1):
                reach = 9 if y < 7 else 8
                beam(b, "south", 7 * s + t, y, reach)
                beam(b, "east" if s > 0 else "west", reach * s, y, 7 + t)
        for dx in (-1, 1):
            for dz in (-1, 1):
                horn(b, 7 * s + dx, 13, 7 + dz, 0.7, 2.5)
        slit(b, 7 * s, 10, 8, "x", 1)
    mass(b, (-4, 4), (4, 10), 0, 17, 8, 1.2)
    b.carve((-3, 3), (1, 8), (4, 5))
    for dx in (-3, 3):
        for dz in (5, 9):
            horn(b, dx, 18, dz, 0.9, 4)
    for dx, z in ((0, 9), (0, 5), (-3, 7), (3, 7)):
        b.set(dx, 18, z, "mud_bricks")
        b.set(dx, 19, z, slab(MUD))
    for y in (11, 16):
        for t in (-2, 0, 2):
            if y > 11 or t:
                beam(b, "south", t, y, 9)
        for z in (5, 9) if y == 11 else (6, 8):
            beam(b, "west", -3, y, z)
            beam(b, "east", 3, y, z)
    painted(b, (-4, 4), (14, 15), (4, 10))
    painted(b, (-9, -5), (11, 12), (5, 9))
    painted(b, (5, 9), (11, 12), (5, 9))
    # The gate: a red horseshoe in a pale field.
    gate = arch(0, 1.5, 3.4, 3.0, 1, 0.5)
    for x in range(-3, 4):
        for y in range(1, 8):
            b.set(x, y, 10, RED if abs(x) < 3 and y < 7 else "white_terracotta" if b.has(x, y, 10) else "packed_mud")
    b.arch("x", 6, (1, 7), gate, RED, (-3, 3), 4)
    b.fill((-3, 3), 8, 10, "white_terracotta")
    b.fill((-1, 1), 8, 10, "chiseled_red_sandstone")
    for s in (-1, 1):
        b.set(3 * s, 4, 11, "orange_wall_banner[facing=south]{patterns:[{pattern:\"minecraft:rhombus\",color:\"white\"},{pattern:\"minecraft:border\",color:\"yellow\"}]}")
        b.set(3 * s, 1, 11, "decorated_pot[facing=south]")
    b.ground([(x, z) for x in range(-1, 2) for z in range(6, 11)], RED)
    b.ground([(x, z) for x in range(-5, 6) for z in (11, 12)], lambda x, y, z: paving(b, x, z, abs(x) > 2))
    b.set(0, 6, 8, HUNG)
    b.set(0, 7, 8, "packed_mud")
    # The bell, in the head of the tower. One gets to it over the roof.
    b.carve((-2, 2), (10, 14), (6, 8))
    bow = arch(0, 1.5, 12.2, 2.6, 10, 0.0)
    b.cut((-2, 2), (10, 15), (9, 9), lambda x, y, z: bow(x, y), MUD)
    b.cut((-2, 2), (10, 15), (4, 5), lambda x, y, z: bow(x, y), MUD)
    side = arch(7, 1.5, 12.2, 2.4, 11)
    for x in (-3, 3):
        b.cut((x, x), (11, 14), (5, 9), lambda px, y, z: side(z, y), MUD)
    for x in (-1, 0, 1):
        b.set(x, 10, 9, "wood_fence")
    b.fill((-2, 2), 15, 7, log("x", BEAM))
    b.set(0, 14, 7, "bell[attachment=ceiling,facing=north]")
    b.fill(-5, (1, 9), 6, "packed_mud")
    b.fill(-5, (1, 9), 5, "ladder[facing=north]")
    # Inside: two ribs of earth, and a red arch before the altar.
    for z in (-3, 2):
        b.fill((-5, 5), (1, 8), z, b.mud, put=True)
        b.arch("x", z, (1, 9), arch(0, 4.5, 5.0, 3.6), MUD, (-5, 5))
    for x in range(-5, 6):
        for z in range(-7, 6):
            if b.has(x, 0, z):
                b.set(x, 0, z, "terracotta" if (x + z) % 2 else "smooth_sandstone")
    b.fill((-1, 1), 1, (-3, 4), "red_carpet")
    b.fill((-4, 4), 1, (-7, -6), RED)
    b.fill((-5, 5), 1, (-7, -6), RED, put=True)
    b.fill((-4, 4), 1, -5, stairs(RED, "north"))
    for x in (-5, 5):
        b.set(x, 1, -5, stairs(RED, "north"))
    b.set(0, 2, -7, "wildycraft:prayer_altar[facing=south]")
    for s in (-1, 1):
        b.set(s, 2, -7, "yellow_candle[candles=3,lit=false]")
        b.fill(3 * s, (2, 6), -7, "cut_red_sandstone")
        b.set(3 * s, 7, -7, "chiseled_red_sandstone")
        b.set(2 * s, 2, -7, "decorated_pot[facing=south]")
        b.set(4 * s, 2, -7, LANTERN)
        b.banner(3 * s, 5, -6, "south")
        b.set(5 * s, 4, 0, HUNG)
        b.set(5 * s, 5, 0, log("x"))
        for z in (0, 3) if s > 0 else (0,):
            b.fill((min(3 * s, 4 * s), max(3 * s, 4 * s)), 1, z, stairs("wood", "south"))
    b.fill((-2, 2), (2, 7), -8, "blue_wool")
    b.fill((-2, 2), 2, -8, "yellow_concrete")
    b.set(0, 2, -8, "gold_block")
    for x in (-1, 0, 1):
        b.set(x, 5, -8, star("x"))
        b.drop(x, 5, -9)
    b.set(0, 6, -8, star("x"))
    b.drop(0, 6, -9)
    b.set(0, 4, -8, star("x"))
    b.drop(0, 4, -9)
    b.fill((-3, 3), 11, -4, log("x", BEAM), put=True)
    for x in (-2, 2):
        b.lantern(x, 10, -4, 2)
    b.lantern(0, 8, 3, 1)
    # The healer's cell, in the foot of the right tower.
    b.carve((6, 8), (1, 3), (6, 8))
    b.fill((6, 8), 0, (6, 8), "packed_mud")
    b.carve((2, 5), (1, 2), 7)
    b.door(4, 1, 7, "east")
    b.set(8, 1, 6, "brewing_stand")
    b.set(7, 1, 6, "chest[facing=south]")
    b.set(8, 1, 8, "lectern[facing=west]")
    b.set(7, 3, 8, HUNG)
    b.set(9, 2, 7, lattice("z"))
    b.pots((9, 1, 11, "pot"), (8, 1, 11, "cactus"), (-9, 1, 11, "barrel[facing=up]"), (-8, 1, 11, "pot"))
    return b


def house_trade():
    """A potter's house in steps: a shop below, a stair outside to a shaded terrace, and a horned tower at the back."""
    b = Blocks(22)
    mass(b, (-6, 4), (-5, 3), 0, 5, 99, 1.2)
    b.carve((-5, 3), (1, 4), (-4, 2))
    b.fill((-5, 3), 0, (-4, 2), "packed_mud")
    mass(b, (-6, -1), (-5, 3), 6, 10, 99, 1.2)
    b.carve((-5, -2), (6, 9), (-4, 2))
    b.fill((-5, -2), 5, (-4, 2), "wood_planks")
    # The shop's two openings, with a low wall before them.
    for m in (-4, 2):
        for x in range(m - 2, m + 3):
            for y in range(1, 6):
                if b.has(x, y, 3) and y > 1:
                    b.set(x, y, 3, "white_terracotta" if y == 5 or abs(x - m) == 2 else RED)
        b.arch("x", 3, (2, 5), arch(m, 1.5, 3.2, 1.9, 2, 0.3), RED, (m - 2, m + 2))
    b.carve(-1, (1, 2), 3)
    b.door(-1, 1, 3, "north")
    b.set(-1, 3, 3, "chiseled_red_sandstone")
    b.pots((1, 2, 3, "pot"), (2, 2, 3, "pot"), (3, 2, 3, "cactus"), (-5, 2, 3, "pot"), (-3, 2, 3, "bush"))
    for x in (-5, -3, -1, 1, 3):
        beam(b, "south", x, 5, 3)
    for z in (-4, -2, 0, 2):
        beam(b, "west", -6, 9, z)
        beam(b, "west", -6, 5, z)
        beam(b, "east", -1, 9, z)
    for x in (-5, -3):
        beam(b, "south", x, 9, 3, 1)
    # The stair along the side that the lane sees.
    for i in range(5):
        z = 3 - i
        b.fill((5, 6), (0, i), z, b.mud)
        b.fill((5, 6), i + 1, z, stairs(MUD, "north"))
    b.fill((5, 6), (0, 5), (-5, -2), b.mud)
    # The terrace and its cloth.
    for x in range(0, 7):
        for z in (-5, 3):
            if x < 5 or z < 0:
                b.put(x, 6, z, "mud_bricks" if x % 2 else slab(MUD))
    for z in range(-5, -1):
        b.put(6, 6, z, "mud_bricks" if z % 2 else slab(MUD))
    b.cloth((0, 3), 9, (-1, 2), ("orange", "purple"), "x", lamp=(2, 0))
    painted(b, (1, 5), (14, 15), (-6, -2))
    painted(b, (-6, -1), (10, 10), (-5, 3))
    for x, z in ((3, 2), (3, -1)):
        b.fill(x, (6, 8), z, "wood_fence")
    b.carve(-1, (6, 7), 1)
    b.door(-1, 6, 1, "west")
    b.fill((1, 2), 6, 2, stairs("wood", "south"))
    b.set(1, 6, -1, "decorated_pot[facing=south]")
    # The tower.
    mass(b, (1, 5), (-6, -2), 0, 15, 9, 1.0)
    b.carve((2, 4), (1, 4), (-4, -3))
    b.carve((2, 2), (1, 4), (-4, -2))
    for dx in (2, 4):
        for dz in (-5, -3):
            horn(b, dx, 16, dz, 0.7, 3)
    for y in (8, 13):
        r = 1 if y < 9 else 0
        for t in (-1, 1):
            beam(b, "south", 3 + t, y, -3 + r)
            beam(b, "east", 4 + r, y, -4 + t)
            beam(b, "west", 2 - r, y, -4 + t)
            beam(b, "north", 3 + t, y, -5 - r)
    for side, (dx, dz) in WAYS.items():
        for y in (11, 12):
            b.set(3 + dx, y, -4 + dz, lattice("x" if dz else "z"))
    # Crowns of the upper room.
    for x, z in ((-6, -5), (-6, 3), (-1, -5), (-1, 3)):
        horn(b, x + (1 if x < -3 else -1), 11, z + (1 if z < 0 else -1), 0.9, 3)
    for x in (-4, -3):
        b.set(x, 11, 3, slab(MUD))
        b.set(x, 11, -5, slab(MUD))
    for z in (-2, -1, 0):
        b.set(-6, 11, z, slab(MUD))
        b.set(-1, 11, z, slab(MUD))
    slit(b, -4, 7, 3, "x")
    slit(b, -6, 7, -1, "z")
    slit(b, 4, 3, 0, "z", 1)
    slit(b, -6, 3, -1, "z", 1)
    # Inside.
    b.set(-5, 1, -4, "blast_furnace[facing=south,lit=false]")
    b.set(-4, 1, -4, "smoker[facing=south,lit=false]")
    b.set(-2, 1, -4, "stonecutter[facing=south]")
    b.set(0, 1, -4, "chest[facing=south]")
    b.set(-5, 1, 1, "barrel[facing=up]")
    b.set(-2, 4, 0, HUNG)
    b.fill((-3, -1), 1, (-2, -1), "orange_carpet")
    b.bed(-4, 6, -3, "west", "orange")
    b.bed(-4, 6, -1, "west", "red")
    b.set(-2, 6, -4, "chest[facing=south]")
    b.set(-3, 9, -2, HUNG)
    b.cloth((-6, -2), 4, 4, ("orange", "purple"), "x", ((-6, 5), (-2, 5)), hem=[(x, 5) for x in range(-6, -1)])
    b.pots((6, 1, 4, "pot"), (5, 1, 4, "bush"), (4, 1, 4, "barrel[facing=up]"), (0, 1, 4, "pot"))
    b.ground([(x, z) for x in range(-6, 6) for z in range(4, 8)], lambda x, y, z: paving(b, x, z, z == 7))
    return b


def house_small():
    """Three beehive huts grown together, behind a round wall."""
    b = Blocks(32)
    huts = ((-2, -2, 3.6, 1.0), (3, -3, 2.6, 1.0), (-4, 3, 1.9, 1.2))
    for x, z, r, high in huts:
        b.ground([(x + dx, z + dz) for dx in range(-4, 5) for dz in range(-4, 5) if math.hypot(dx, dz) < r], "packed_mud")
        tall = 4 if r > 3 else 3
        b.dome(x, z, 1, [(0, r), (tall, r)] + [(t + tall, w) for t, w in hive(r, high)[1:]], lambda *p: ("packed_mud" if p[2] > 1 else "mud_bricks", MUD), 1.15, 0, 0, tall + 1.0 * r * high, tall)
    for x, z, r, high in huts:
        reach = math.ceil(r)
        for dx in range(-reach, reach + 1):
            for dz in range(-reach, reach + 1):
                if math.hypot(dx, dz) < r - 1.1:
                    b.carve(x + dx, (1, 3), z + dz)
        top = max(p[1] for p in b.blocks if (p[0], p[2]) == (x, z))
        b.tip(x, top, z, "mud_brick_wall")
        painted(b, (x - 4, x + 4), (3 + (r > 3), 4 + (r > 3)) if r > 2 else (3, 3), (z - 4, z + 4))
        for y, turn in ((6 + (r > 3), 1),) if r > 2 else ():
            for i in range(8 if r > 3 else 4):
                a = math.pi / (4 if r > 3 else 2) * (i + turn / 2) + (0 if r > 3 else math.pi / 4)
                for away in range(1, 6):
                    p = (x + round(away * math.cos(a)), y, z + round(away * math.sin(a)))
                    if not b.has(*p) and math.hypot(p[0] - x, p[2] - z) > 0.4 * r:
                        if any(b.has(p[0] + ex, y, p[2] + ez) for ex, ez in WAYS.values()):
                            b.set(*p, log("x" if abs(math.cos(a)) > 0.7 else "z", BEAM))
                        break
    # The door, in a red arch that stands out of the hut.
    for x in range(-4, 1):
        for y in range(1, 5):
            b.set(x, y, 2, "white_terracotta" if abs(x + 2) == 2 or y == 4 else RED)
    b.carve((-3, -1), (1, 3), 1)
    b.arch("x", 2, (1, 4), arch(-2, 0.6, 2.9, 1.0, 1), RED, (-3, -1))
    b.carve(-2, (1, 2), 2)
    b.door(-2, 1, 2, "north")
    b.set(-2, 5, 2, "chiseled_red_sandstone")
    b.carve((0, 1), (1, 2), -3)
    b.carve((0, 1), (1, 2), -2)
    b.set(-2, 3, -5, lattice("x"))
    b.set(5, 2, -3, lattice("z"))
    b.set(-5, 3, -2, lattice("z"))
    b.set(3, 2, -1, lattice("x"))
    # The round store opens to the court.
    b.carve((-3, -3), (1, 2), (3, 3))
    # Inside.
    b.bed(-3, 1, -4, "east", "orange")
    b.bed(-4, 1, -1, "north", "yellow")
    b.set(0, 1, -1, "chest[facing=west]")
    b.set(3, 1, -4, "smoker[facing=south,lit=false]")
    b.set(4, 1, -3, "barrel[facing=up]")
    b.set(-4, 1, 3, "barrel[facing=up]")
    b.set(-2, 1, -1, "orange_carpet")
    for x, z in ((-2, -2), (3, -3)):
        y = 3
        while not b.has(x, y, z):
            y += 1
        b.set(x, y, z, "packed_mud")
        b.lantern(x, y - 1, z, max(0, y - 5))
    b.set(-2, 0, 2, RED)
    # The court.
    for x in range(-6, 7):
        for z in range(0, 7):
            away = math.hypot(x, (z - 0.5) * 1.05)
            if 5.3 <= away < 6.3 and not b.has(x, 1, z) and not (abs(x - 1) <= 1 and z > 3):
                b.set(x, 1, z, b.mud)
                b.set(x, 2, z, slab(MUD) if (x + z) % 2 else "mud_brick_wall")
            elif away < 5.3 and not b.has(x, 0, z):
                b.set(x, 0, z, paving(b, x, z))
    b.ground([(x, 6) for x in (0, 1, 2)], "packed_mud")
    for x in (-1, 3):
        b.fill(x, (1, 3), 6, b.mud)
        horn(b, x, 4, 6, 0.8, 2)
    b.fill((0, 2), 4, 6, log("x", BEAM))
    b.set(1, 3, 6, HUNG)
    b.cloth((2, 4), 4, (0, 2), ("orange", "yellow"), "z", ((4, 2), (2, 2)))
    b.set(4, 1, 0, "fletching_table")
    b.set(3, 1, 0, "water_cauldron[level=3]")
    b.pots((4, 1, 3, "pot"), (3, 1, 4, "cactus"), (-1, 1, 4, "pot"), (0, 1, 2, "bush"))
    return b


def lamp():
    return {(0, 1, 0): "mud_bricks", (0, 2, 0): "mud_brick_wall", (0, 3, 0): "mud_brick_wall", (0, 4, 0): "mud_bricks", (1, 4, 0): "wood_fence",
            (1, 3, 0): HUNG, (0, 5, 0): "mud_brick_wall"}


SHOTS = {"5_sanctuary_int": ((0.5, 4.2, -17.4), (0.5, 4.2, -32))}
MONK = (3.4, -27.0, 1)
BUILDINGS = {"square": square, "sanctuary": sanctuary, "house_trade": house_trade, "house_small": house_small}
