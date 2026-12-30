"""The three watchtowers. Each can be climbed on foot: see walk.py."""
import math

from generate import AIR, BACK, FI, NIGHT, VOLCANIC_SITE, WAYS, Build, log, stairs, towards

SKULL = (("gradient_up", "black"), ("skull", "black"), ("triangles_bottom", "black"))


def lantern(b, x, y, z, links=1, kind="lantern"):
    """A lantern on a chain below the block at y + links + 1."""
    for i in range(1, links + 1):
        b.set(x, y + i, z, "iron_chain[axis=y]")
    b.set(x, y, z, kind + "[hanging=true]")


# ---- A: Cinder Keep ----

def keep(name):
    """A square tower of the Wilderness's own brick. Something tore its south-east corner open from the top down."""
    b = Build(name, 31)
    deck = 14

    def blown(x, y, z):
        away = math.hypot(x - 5, z - 5)
        return y > 6 and away < (y - 5) * 0.72 + 2.6 * (b.noise(x, y, z, 2.3) - 0.5) + 1.2

    def torn(x, y, z):
        return not blown(x, y, z) and any(blown(x + dx, y, z + dz) for dx, dz in WAYS.values()) or not blown(x, y, z) and blown(x, y + 1, z)

    def wall(x, y, z):
        if torn(x, y, z) and b.r.random() < 0.4:
            return "smouldering_forinthry_bricks"
        if y < 4 and b.r.random() < 0.3:
            return b.pick(("blackstone", 1), ("polished_blackstone_bricks", 2))
        return b.brick()

    # The walls, with darker corners and a band at each floor.
    for x in range(-4, 5):
        for z in range(-4, 5):
            edge = max(abs(x), abs(z)) == 4
            corner = abs(x) == abs(z) == 4
            b.set(x, 0, z, FI + "stone")
            b.set(x, 1, z, wall(x, 1, z) if edge else AIR)
            if not edge:
                b.set(x, 0, z, b.paving)
                continue
            for y in range(2, deck + 1):
                if not blown(x, y, z):
                    b.set(x, y, z, b.slate() if corner else "chiseled_forinthry_stone" if y == 7 and (x + z) % 2 == 0 else FI + "stone" if y == 7
                          else wall(x, y, z))
    keep_foot(b)
    keep_floors(b, deck, blown)
    keep_crown(b, deck, blown)
    keep_front(b)
    for x in (-4, -2, 0):
        b.fill(x, (deck + 2, deck + 3), -5, "iron_bars")
    # Slits, wider inside than outside.
    for x, y, z in ((-4, 4, -1), (-4, 4, 1), (4, 4, 1), (-4, 10, 0), (-2, 10, -4), (2, 10, -4), (2, 4, -4), (-2, 4, 4), (-3, 10, 4)):
        b.set(x, y, z, "iron_bars")
        b.dig(x, y + 1, z)
        dx, dz = (int(math.copysign(1, x)), 0) if abs(x) == 4 else (0, int(math.copysign(1, z)))
        b.set(x + dx, y - 1, z + dz, stairs("deepslate_brick", towards(-dx, -dz), "top"))
        b.set(x + dx, y + 2, z + dz, "deepslate_brick_slab")
    keep_rooms(b, deck)
    # What no longer hangs on anything has come down.
    for p in b.loose():
        b.blocks.pop(p)
    scrap = lambda: b.pick((FI + "bricks", 30), ("cracked_forinthry_bricks", 34), ("cobbled_deepslate", 12), ("smouldering_forinthry_bricks", 10), ("blackstone", 14))
    tops = lambda: b.pick((FI + "brick_slab", 4), (stairs(FI + "brick", b.r.choice(tuple(WAYS))), 4), ("cobbled_deepslate_slab", 1))
    b.rubble(6.6, 6.4, 3.4, 3.4, 3.4, scrap, tops)
    b.rubble(8, 0.5, 1.8, 2.5, 1.4, scrap, tops)
    b.rubble(-7.5, -5, 1.8, 2, 1.3, scrap, tops)
    b.set(6, 3, 5, log("z"))
    b.set(6, 3, 6, log("z"))
    b.trodden((-1, 1), (6, 16), 0.6, FI + "stone", "cracked_deepslate_tiles", FI + "bricks")
    b.shot("wa_1_exterior_day", (17, 12, 18), (0.3, 9.6, 0), 60)
    b.shot("wa_2_climb_interior", (-2.2, 3.4, 3.0), (3.4, 4.2, -2.4), 84)
    b.shot("wa_3_summit_loot", (4.6, 18.6, 3.4), (-0.6, 14.6, -3.2), 76)
    b.shot("wa_4_night", (17, 7, 20), (0.3, 9.6, 0), 60, NIGHT)
    b.shot("wa_5_distance", (28, 11, 44), (0.5, 9, 0), 48)
    return b


def keep_foot(b):
    """The walls get thicker towards the ground, with a buttress in the middle of three sides."""
    for facing, (dx, dz) in WAYS.items():
        for across in range(-5, 6):
            x, z = dx * 5 + abs(dz) * across, dz * 5 + abs(dx) * across
            b.set(x, 0, z, FI + "stone")
            b.set(x, 1, z, b.slate())
            b.set(x, 2, z, stairs("deepslate_brick", BACK[facing]))
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in (2, 3, 4):
                b.set(sx * 5, y, sz * 5, b.slate())
            b.set(sx * 5, 5, sz * 5, "deepslate_brick_wall")
            b.set(sx * 5, 3, sz * 4, stairs("deepslate_brick", towards(0, sz)))
            b.set(sx * 4, 3, sz * 5, stairs("deepslate_brick", towards(sx, 0)))
    for x, z, out in ((-5, 0, "east"), (0, -5, "south"), (5, -1, "west")):
        for y in range(1, 9):
            b.set(x, y, z, FI + "pillar[axis=y]" if y > 1 else "polished_blackstone")
        b.set(x, 9, z, stairs("deepslate_brick", out))


def keep_floors(b, deck, blown):
    # The lower flight: along the east wall, then the north one. Below it all is stone.
    for i in range(5):
        b.set(3, 1 + i, 2 - i, stairs("deepslate_brick", "north"))
        b.fill(3, (1, i), 2 - i, b.brick) if i else None
    b.fill(3, (1, 5), -3, b.brick)
    for i, x in enumerate((2, 1)):
        b.set(x, 6 + i, -3, stairs("deepslate_brick", "west"))
        b.set(x, 5 + i, -3, stairs("deepslate_brick", "east", "top"))
    boards = lambda: b.pick(("charred_planks", 9), ("charred_slab[type=top]", 1))
    hole = {(3, -1), (3, -2), (3, -3), (2, -3), (1, -3)}
    for x in range(-3, 4):
        for z in range(-3, 4):
            if (x, z) not in hole and not blown(x, 7, z):
                b.set(x, 7, z, "charred_planks")
    for z in (-1, 1):
        for x in range(-3, 3):
            b.set(x, 6, z, log("x"))
    # The upper flight: along the west wall, then the north one.
    for i in range(5):
        b.set(-3, 8 + i, 2 - i, stairs("charred", "north"))
        if i:
            b.set(-3, 7 + i, 2 - i, stairs("charred", "south", "top"))
    b.set(-3, 12, -3, "charred_planks")
    b.fill(-3, (8, 11), -3, log("y"))
    for i, x in enumerate((-2, -1)):
        b.set(x, 13 + i, -3, stairs("charred", "east"))
        b.set(x, 12 + i, -3, stairs("charred", "west", "top"))
    hole = {(-3, -1), (-3, -2), (-3, -3), (-2, -3), (-1, -3)}
    for x in range(-4, 5):
        for z in range(-4, 5):
            if (x, z) in hole or blown(x, deck, z):
                continue
            edge = max(abs(x), abs(z)) == 4
            b.set(x, deck, z, b.paving() if edge else boards())
    # Beams. Where the corner is gone, their burnt ends stick out.
    for z, far in ((-2, 3), (0, 3), (2, 1)):
        for x in range(-2, far + 1):
            b.set(x, deck - 1, z, log("x"))
    b.set(2, 7, 3, "charred_slab[type=top]")
    for x, z in ((1, 2),):
        b.put(x, 6, z, "cobweb")


def keep_crown(b, deck, blown):
    """Battlements that jut out on brackets, and a burnt roof over the head of the stairs."""
    for facing, (dx, dz) in WAYS.items():
        for across in range(-5, 6):
            x, z = dx * 5 + abs(dz) * across, dz * 5 + abs(dx) * across
            if blown(x, deck, z):
                continue
            corner = abs(across) == 5
            if not blown(x, deck - 1, z) and not corner:
                b.set(x, deck - 1, z, stairs(FI + "brick", BACK[facing], "top") if across % 2 == 0 else "deepslate_brick_wall")
            b.set(x, deck, z, "chiseled_forinthry_stone" if corner else FI + "stone")
            b.set(x, deck + 1, z, b.slate() if corner else b.brick())
            if across % 2 == 1:
                b.set(x, deck + 2, z, b.slate() if corner else b.brick())
                if b.r.random() < 0.7:
                    b.set(x, deck + 3, z, FI + "brick_slab" if not corner else "deepslate_brick_wall")
            elif b.r.random() < 0.8:
                b.set(x, deck + 2, z, FI + "brick_slab")
    for x, z in ((-4, -4), (0, -4), (-4, 0), (0, -1)):
        b.fill(x, (deck + 1, deck + 3), z, log("y", "stripped_charred_log" if (x, z) == (0, -1) else "charred_log"))
    y = deck + 4
    for ring, r in enumerate((3, 2, 1)):
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                x, z = dx - 2, dz - 3
                if max(abs(dx), abs(dz)) != r or dx + dz > 5 - r * 1.2 + 0.2 * ring:
                    continue
                face = towards(-dx, 0) if abs(dx) == r else towards(0, -dz)
                b.set(x, y + ring, z, stairs("deepslate_tile" if b.noise(x, y, z, 2) < 0.62 else "charred", face))
    b.fill(-2, (y + 1, y + 3), -3, log("y"))
    b.set(-2, y + 4, -3, "charred_fence")
    b.set(-2, y + 5, -3, "iron_bars")
    for x in range(-4, 1):
        b.set(x, y - 1 + 0, -4, log("x")) if x not in (-4, 0) else None
        b.put(x, y - 1, -1, log("x"))
    for z in (-3, -2):
        b.put(-4, y - 1, z, log("z"))
        b.put(0, y - 1, z, log("z"))
    lantern(b, -2, y - 1, -2, 0) if b.has(-2, y, -2) else None


def keep_front(b):
    """The gate: a deep arch with a red cloth above it."""
    for y in (1, 2, 3):
        for x in (-1, 0, 1):
            b.dig(x, y, 4)
            b.dig(x, y, 5)
    b.dig(0, 4, 4)
    for x in (-1, 0, 1):
        b.set(x, 0, 5, b.paving)
        b.set(x, 0, 4, b.paving)
    for x, face in ((-1, "west"), (1, "east")):
        b.set(x, 4, 4, stairs("deepslate_brick", face, "top"))
        b.set(3 * x, 4, 6, "lantern[hanging=true]")
        b.set(3 * x, 5, 6, "charred_fence")
        b.fill(3 * x, (3, 5), 5, b.slate)
        for z in (5,):
            b.fill(2 * x, (1, 4), z, FI + "pillar[axis=y]")
            b.set(2 * x, 5, z, "smouldering_chiseled_forinthry_stone")
            b.set(2 * x, 6, z, "deepslate_brick_slab")
            b.set(x, 4, z, stairs("deepslate_brick", face, "top"))
            b.set(x, 5, z, b.slate)
    b.set(0, 5, 5, "chiseled_forinthry_stone")
    b.set(0, 6, 5, stairs("deepslate_brick", "north"))
    for x in (-1, 1):
        b.set(x, 6, 5, stairs("deepslate_brick", "north"))
    b.set(0, 5, 4, b.brick)
    for x in (-3, -1):
        y = max((y for y in range(8, 13) if b.has(x, y, 4) and b.has(x, y - 1, 4)), default=0)
        if y:
            b.banner(x, y, 5, "south", "red", *SKULL)
    b.banner(-5, 10, 2, "west", "red", *SKULL)


def keep_rooms(b, deck):
    # Ground floor: stores, bones and a cold hearth.
    b.set(-3, 1, 3, "barrel[facing=up]")
    b.set(-3, 2, 3, "barrel[facing=south]")
    b.set(-3, 1, 2, "barrel[facing=east]")
    b.candles(-3, 2, 2, 3)
    b.set(-3, 1, -3, "bone_block[axis=x]")
    b.set(-2, 1, -3, "bone_block[axis=z]")
    b.set(-3, 2, -3, "skeleton_skull[rotation=6]")
    b.set(-3, 1, -2, "skeleton_skull[rotation=3]")
    b.set(1, 1, -2, "cauldron")
    lantern(b, 0, 4, -1, 1)
    for p in ((-3, 6, -3), (-3, 5, 3), (2, 6, 3)):
        b.set(*p, "cobweb")
    # The watch room: brewing, and a view through the hole.
    b.set(-1, 8, -3, "charred_planks")
    b.set(-1, 9, -3, "brewing_stand")
    b.set(0, 8, -3, "water_cauldron[level=2]")
    b.set(-2, 8, 3, "barrel[facing=north]")
    b.candles(-2, 9, 3, 4)
    b.set(3, 8, 0, "bone_block[axis=z]")
    b.set(3, 9, 0, "wither_skeleton_skull[rotation=5]")
    b.set(0, 8, 0, "campfire[facing=south,lit=true]")
    lantern(b, -1, 11, 0, 1)
    b.set(-1, 13, 0, log("x"))
    b.set(2, 8, -1, "skeleton_skull[rotation=2]")
    # The top: a chest by the parapet, and the watch's fire basket.
    b.set(2, deck + 1, -4, "chest[facing=south]")
    b.set(1, deck + 1, -4, "bone_block[axis=x]")
    b.candles(1, deck + 2, -4, 3)
    b.set(3, deck + 1, -4, "barrel[facing=up]")
    b.set(3, deck + 2, -4, "wither_skeleton_skull[rotation=7]")
    b.set(-4, deck + 1, 3, "polished_blackstone_bricks")
    b.set(-4, deck + 2, 3, "campfire[facing=south,lit=true]")
    for x, z in ((-3, 3), (-4, 2)):
        b.set(x, deck + 1, z, stairs("polished_blackstone_brick", "west" if x == -3 else "south"))


# ---- B: Beacon Drum ----

def drum(name, site=None):
    """A round tower of slate and basalt. A burnt timber stair winds around it, and a signal fire burns on top."""
    b = Build(name, 32, site) if site else Build(name, 32)
    mid, deck = 7, 15
    body = {(x, z) for x in range(-5, 6) for z in range(-5, 6) if math.hypot(x, z) <= 4.6}
    room = {(x, z) for x, z in body if math.hypot(x, z) <= 3.7}
    ring = {(x + dx, z + dz) for x, z in body for dx in (-1, 0, 1) for dz in (-1, 0, 1)} - body

    def angle(x, z):
        return math.degrees(math.atan2(z, x)) % 360

    def gone(x, y, z):
        """The bite out of the top, above the front. It is deepest in its middle."""
        off = abs((angle(x, z) - 28 + 180) % 360 - 180)
        return math.hypot(x, z) > 2.9 and off < 62 and y > 10.6 + (off / 62) ** 2 * 5 + 3 * (b.noise(x, y, z, 2) - 0.5)

    def stone(x, y, z):
        n = b.noise(x, y, z, 2.8) + (y - 8) * 0.03
        if (abs(x), abs(z)) in ((4, 0), (0, 4), (3, 3)):
            return "polished_basalt[axis=y]"
        return b.pick(("cobbled_deepslate", 5), ("blackstone", 2)) if n < 0.36 else b.slate() if n < 0.66 else b.pick(("deepslate_tiles", 3), ("cracked_deepslate_tiles", 2))

    for x, z in body:
        b.set(x, 0, z, b.paving if (x, z) in room else "blackstone")
        for y in range(1, deck + 1):
            if (x, z) in room:
                b.set(x, y, z, AIR)
            elif not gone(x, y, z):
                b.set(x, y, z, "chiseled_deepslate" if y in (mid, deck - 2) and (abs(x), abs(z)) not in ((4, 0), (0, 4), (3, 3)) else stone(x, y, z))
    for x, z in room:
        b.set(x, mid, z, "charred_planks")
        b.set(x, deck, z, b.pick(("deepslate_tiles", 3), ("cracked_deepslate_tiles", 2), ("polished_deepslate", 2)))
    for x in range(-3, 4):
        for z, y in ((-2, mid), (2, mid), (-2, deck), (1, deck)):
            b.set(x, y - 1, z, log("x"))
    # A skirt of rough stone at the foot.
    for x, z in ring:
        b.set(x, 0, z, "blackstone")
        b.set(x, 1, z, stairs("cobbled_deepslate", towards(-x, -z)) if abs(abs(x) - abs(z)) > 1 else b.pick(("cobbled_deepslate", 2), ("blackstone", 1)))
    drum_crown(b, ring, deck, gone)
    drum_stair(b, sorted(ring, key=lambda p: angle(*p)), angle, mid, deck)
    # The door on the ground, below the stair.
    for x in (-4, -5):
        for y in (1, 2, 3):
            b.dig(x, y, -1)
            b.dig(x, y, 0)
        b.set(x, 0, 0, b.paving)
        b.set(x, 0, -1, b.paving)
    b.set(-4, 3, -1, stairs("deepslate_brick", "north", "top"))
    b.set(-4, 3, 0, stairs("deepslate_brick", "south", "top"))
    # The ladder from the watch room to the top.
    for y in range(mid + 1, deck + 1):
        b.set(1, y, -3, "ladder[facing=south]")
        b.put(1, y, -4, "deepslate_bricks")
    for x, z in ((4, 1), (4, -2), (-2, 4), (-2, -4), (1, 4)):
        for y in (4, 10):
            if b.has(x, y, z) and b.has(x, y + 2, z):
                b.set(x, y, z, "iron_bars")
                b.set(x, y + 1, z, AIR)
    drum_rooms(b, mid, deck)
    scrap = lambda: b.pick(("cobbled_deepslate", 3), ("cracked_deepslate_bricks", 3), ("deepslate_tiles", 2), ("blackstone", 2), ("smooth_basalt", 1))
    tops = lambda: b.pick(("deepslate_brick_slab", 3), ("cobbled_deepslate_slab", 2), (stairs("cobbled_deepslate", b.r.choice(tuple(WAYS))), 3))
    b.rubble(6.5, 6.6, 3.2, 2.8, 2.8, scrap, tops)
    b.rubble(0, 7.6, 2.5, 1.6, 1.3, scrap, tops)
    b.rubble(7.6, -3, 1.6, 2, 1.4, scrap, tops)
    b.trodden((-14, -6), (-1, 0), 0.55, "blackstone", "smooth_basalt", "cobbled_deepslate")
    if site:
        return b
    b.shot("wb_1_exterior_day", (19, 12, -14), (0.3, 10, 0), 60)
    b.shot("wb_2_climb_interior", (-15, 7.6, -3.5), (-1, 7.4, 0.4), 62)
    b.shot("wb_3_summit_loot", (5.4, 19.8, 4.6), (0.6, 16.4, -1.8), 78)
    b.shot("wb_4_night", (18, 9, -14), (0.3, 10.2, 0), 60, NIGHT)
    b.shot("wb_5_distance", (28, 11, 44), (0.5, 9, 0), 48)
    return b


def drum_stair(b, path, angle, mid, deck):
    """The stair outside: from the ground to the upper door, and on around the back to the hole in the crown."""
    first = next(i for i, p in enumerate(path) if angle(*p) >= 192)

    def lay(way, y, last, flat):
        """Follows the ring up (way 1) or down (way -1) and climbs wherever it runs straight."""
        cells = []
        for n in range(len(path)):
            i = first + way * n
            here, before, after = (path[(i + d) % len(path)] for d in (0, -1, 1))
            climb = (here[0] - before[0], here[1] - before[1])
            straight = climb == (after[0] - here[0], after[1] - here[1])
            level = n < flat or not straight or y == last
            if way > 0 and not level:
                y += 1
            cells.append((here, y, None if level else towards(*climb)))
            if way < 0 and not level:
                y -= 1
            if way < 0 and y == 0 or way > 0 and y == last and angle(*here) > 14 and angle(*here) < 90:
                break
        return cells

    down, up = lay(-1, mid, 0, 2), lay(1, mid, deck, 3)
    steps = down + up[1:]
    taken = {(x, h, z) for (x, z), y, _ in steps for h in range(y, y + 4)}
    for (x, z), y, face in steps:
        b.set(x, y, z, stairs("bleached", face) if face else "bleached_planks")
        for h in range(1, 4):
            b.dig(x, y + h, z)
        for low in range(2, y):
            if (x, low, z) not in taken:
                b.blocks.pop((x, low, z), None)
    for n, ((x, z), y, face) in enumerate(steps):
        ox, oz = (x + int(math.copysign(1, x)), z) if abs(x) >= abs(z) else (x, z + int(math.copysign(1, z)))
        if n % 3 == 0 and y > 2:
            # A prop that slants back to the wall, or a post where the stair is still low.
            if y <= 5 and not any((x, h, z) in taken for h in range(1, y)):
                b.fill(x, (1, y - 1), z, log("y", "bleached_log"))
            elif (x, y - 1, z) not in taken:
                b.set(x, y - 1, z, stairs("bleached", towards(-x, -z), "top"))
        if n % 2 and not face and y > 4 and not any((x, y - h, z) in taken for h in (1, 2, 3, 4)) and not b.has(x, y - 1, z):
            b.set(x, y - 1, z, "lantern[hanging=true]")
        if (ox, oz) not in path and y > 1 and not b.has(ox, y + 1, oz):
            if b.r.random() < 0.85:
                b.set(ox, y, oz, "bleached_fence")
                b.set(ox, y + 1, oz, "bleached_fence")
    # The door that the landing leads to.
    for x, z in ((-4, -1), (-4, -2)):
        for h in (1, 2, 3):
            b.dig(x, mid + h, z)
        b.set(x, mid, z, "charred_planks")
    b.set(-4, mid + 4, -1, stairs("deepslate_brick", "south", "top"))
    return steps


def drum_crown(b, ring, deck, gone):
    for x, z in sorted(ring):
        if gone(x, deck, z):
            continue
        inward = towards(-x, -z)
        b.set(x, deck - 1, z, stairs("deepslate_brick", inward, "top"))
        if not gone(x, deck - 2, z) and (x + z) % 2 == 0:
            b.set(x, deck - 2, z, "deepslate_brick_wall")
        b.set(x, deck, z, b.slate())
        b.set(x, deck + 1, z, b.slate())
        if (x + 2 * z) % 3 != 0:
            b.set(x, deck + 2, z, b.slate() if b.r.random() < 0.75 else "deepslate_brick_slab")
        if abs(x) == abs(z) or 0 in (x, z):
            b.set(x, deck + 1, z, "polished_basalt[axis=y]")
            b.set(x, deck + 2, z, "polished_basalt[axis=y]")
            b.set(x, deck + 3, z, "polished_blackstone_brick_wall")


def drum_rooms(b, mid, deck):
    # The store on the ground.
    for p, face in (((2, 1, 2), "up"), ((1, 1, 3), "north"), ((2, 2, 2), "west")):
        b.set(*p, "barrel[facing=%s]" % face)
    b.candles(1, 2, 3, 3, "white")
    for p, axis in (((3, 1, -1), "z"), ((3, 1, 0), "x"), ((3, 2, -1), "z"), ((2, 1, -2), "x")):
        b.set(*p, "bone_block[axis=%s]" % axis)
    b.set(3, 2, 0, "skeleton_skull[rotation=12]")
    b.set(0, 1, -3, "skeleton_skull[rotation=1]")
    lantern(b, 0, 4, 0, 2)
    b.set(-2, 6, 3, "cobweb")
    # The watch room.
    b.set(3, mid + 1, 0, "charred_planks")
    b.set(3, mid + 2, 0, "brewing_stand")
    b.set(3, mid + 1, 1, "water_cauldron[level=3]")
    b.set(3, mid + 1, -1, "barrel[facing=up]")
    b.candles(3, mid + 2, -1, 4)
    b.set(-2, mid + 1, 2, "barrel[facing=up]")
    b.set(-2, mid + 2, 2, "wither_skeleton_skull[rotation=6]")
    b.set(-1, mid + 1, 3, "bone_block[axis=x]")
    b.candles(-1, mid + 2, 3, 2, "white")
    b.set(-2, mid + 1, 3, "bone_block[axis=y]")
    b.set(2, 1, 3, "barrel[facing=up]")
    b.set(-2, mid + 1, -2, "skeleton_skull[rotation=13]")
    lantern(b, 0, deck - 3, 0, 2)
    # The signal fire on a step, in a basket of iron.
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            corner = x and z
            b.set(x, deck + 1, z, "polished_blackstone_bricks" if corner else "chiseled_polished_blackstone")
            b.set(x, deck + 2, z, "polished_blackstone_bricks" if corner else "hay_block[axis=y]" if not (x or z) else "polished_blackstone")
            b.set(x, deck + 3, z, "campfire[facing=south,lit=true%s]" % (",signal_fire=true" if not (x or z) else ""))
    for x in (-1, 1):
        for z in (-1, 1):
            b.set(x, deck + 3, z, "polished_blackstone_brick_wall")
            b.set(x, deck + 4, z, "iron_bars")
    for facing, (dx, dz) in WAYS.items():
        b.set(2 * dx, deck + 2, 2 * dz, stairs("polished_blackstone_brick", BACK[facing], "top"))
    b.set(2, deck + 1, -2, "chest[facing=south]")
    b.set(3, deck + 1, -2, "bone_block[axis=x]")
    b.candles(3, deck + 2, -2, 3)
    b.set(-2, deck + 1, -3, "barrel[facing=south]")
    b.set(-2, deck + 2, -3, "skeleton_skull[rotation=14]")


# ---- C: Scorched Watch-house ----

def house(name):
    """A small stone tower that carries a wider timber house. Fire ate the front corner of its steep red roof."""
    b = Build(name, 33)
    floor = 9

    def burnt(x, y, z):
        away = (4.8 - x) * 0.75 + (5.6 - z) * 0.62
        return x > -1 and y > floor + 0.9 and away < 1.3 + (y - floor) * 0.42 + 1.8 * (b.noise(x, y, z, 2) - 0.5)

    house_base(b, floor)
    house_stairs(b, floor)
    house_room(b, floor, burnt)
    house_roof(b, floor, burnt)
    house_props(b, floor)
    # Rafters that no longer hang on anything have come down.
    for p in b.loose():
        b.blocks.pop(p)
    scrap = lambda: b.pick((FI + "bricks", 3), ("cracked_forinthry_bricks", 3), ("charred_planks", 2), ("nether_bricks", 1), ("smouldering_forinthry_bricks", 1), ("blackstone", 2))
    tops = lambda: b.pick((FI + "brick_slab", 3), ("charred_slab", 3), (stairs("red_nether_brick", b.r.choice(tuple(WAYS))), 2))
    b.rubble(6.4, 6, 2.6, 2.6, 2.2, scrap, tops)
    b.rubble(-6.5, -4.5, 1.7, 2, 1.3, scrap, tops)
    for i in range(3):
        b.set(5 + i, 1, 3 - 1, log("x"))
        b.set(5 + i, 0, 2, FI + "stone")
    b.set(5, 1, 7, log("z"))
    b.set(5, 1, 8, log("z"))
    b.trodden((-1, 1), (5, 16), 0.6, FI + "stone", "cracked_deepslate_tiles", "coarse_dirt")
    b.shot("wc_1_exterior_day", (17, 9, 20), (0.3, 11, 0), 62)
    b.shot("wc_2_climb_interior", (-0.6, 3.3, 2.7), (0.7, 4.0, -2.4), 92)
    b.shot("wc_3_summit_loot", (5.6, 17.4, 5.2), (-2.4, 13.6, -0.4), 66)
    b.shot("wc_4_night", (15, 6, 21), (0.3, 11.2, 0), 62, NIGHT)
    b.shot("wc_5_distance", (28, 11, 44), (0.5, 9.5, 0), 48)
    return b


def house_base(b, floor):
    for x in range(-3, 4):
        for z in range(-3, 4):
            edge = max(abs(x), abs(z)) == 3
            b.set(x, 0, z, FI + "stone" if edge else b.paving)
            for y in range(1, floor):
                corner = abs(x) == abs(z) == 3
                b.set(x, y, z, AIR if not edge else b.slate() if corner else
                      b.pick(("cobbled_deepslate", 2), ("blackstone", 2), (FI + "bricks", 3)) if b.noise(x, y, z, 2.4) + y * 0.04 < 0.5 else b.brick())
    # Buttresses at the corners, in three steps.
    for sx in (-1, 1):
        for sz in (-1, 1):
            for (x, z), high in (((4, 4), 2), ((4, 3), 5), ((3, 4), 5)):
                b.set(sx * x, 0, sz * z, FI + "stone")
                b.fill(sx * x, (1, high), sz * z, b.slate)
            b.set(sx * 4, 3, sz * 4, "deepslate_brick_wall")
            b.set(sx * 4, 6, sz * 3, stairs("deepslate_brick", towards(-sx, 0)))
            b.set(sx * 3, 6, sz * 4, stairs("deepslate_brick", towards(0, -sz)))
    for facing, (dx, dz) in WAYS.items():
        for across in range(-2, 3):
            x, z = dx * 4 + abs(dz) * across, dz * 4 + abs(dx) * across
            b.set(x, 0, z, FI + "stone")
            b.set(x, 1, z, stairs("cobbled_deepslate", BACK[facing]))
    # The door.
    for y in (1, 2, 3):
        for z in (3, 4):
            b.dig(0, y, z)
        for x in (-1, 1):
            b.set(x, y, 4, FI + "pillar[axis=y]")
    for x, face in ((-1, "east"), (1, "west")):
        b.set(x, 4, 4, stairs("red_nether_brick", face))
    b.set(0, 4, 4, "smouldering_chiseled_forinthry_stone")
    b.set(0, 5, 4, stairs("red_nether_brick", "north"))
    for z in (3, 4):
        b.set(0, 0, z, b.paving)
    for x, y, z in ((-3, 4, 0), (3, 4, 0), (0, 5, -3), (-3, 7, 1), (3, 7, 1)):
        b.set(x, y, z, "iron_bars")
        b.set(x, y - 1, z, "polished_blackstone")
        b.set(x, y + 1, z, "chiseled_forinthry_stone")


def house_stairs(b, floor):
    # Up along the east, north and west walls. The middle stays open.
    for i, z in enumerate((1, 0, -1)):
        b.set(2, 1 + i, z, stairs("deepslate_brick", "north"))
        if i:
            b.fill(2, (1, i), z, b.slate)
    b.fill(2, (1, 3), -2, b.slate)
    for i, x in enumerate((1, 0, -1)):
        b.set(x, 4 + i, -2, stairs("deepslate_brick", "west"))
        b.set(x, 3 + i, -2, stairs("deepslate_brick", "east", "top"))
    b.set(-2, 6, -2, "charred_planks")
    b.fill(-2, (1, 5), -2, log("y"))
    b.candles(1, 1, -1, 4, "white")
    for i, z in enumerate((-1, 0, 1)):
        b.set(-2, 7 + i, z, stairs("charred", "south"))
        b.set(-2, 6 + i, z, stairs("charred", "north", "top"))


def house_room(b, floor, burnt):
    hole = {(-2, -2), (-2, -1), (-2, 0), (-2, 1)}
    for x in range(-4, 5):
        for z in range(-4, 5):
            if (x, z) not in hole:
                b.set(x, floor, z, "charred_planks" if max(abs(x), abs(z)) < 4 else log("z" if abs(x) == 4 else "x"))
    # The overhang rests on brackets, and the ends of its beams stick out.
    for facing, (dx, dz) in WAYS.items():
        for across in range(-4, 5):
            x, z = dx * 4 + abs(dz) * across, dz * 4 + abs(dx) * across
            if across in (-2, 0, 2) and (facing, across) != ("east", 2):
                b.set(x, floor - 1, z, stairs("charred", BACK[facing], "top"))
                b.set(dx * 5 + abs(dz) * across, floor, dz * 5 + abs(dx) * across, log("x" if dx else "z", "stripped_bleached_log"))
    posts = {(-4, -4), (4, -4), (-4, 4), (4, 4), (-4, 0), (4, 0), (0, -4), (0, 4)}
    for x in range(-4, 5):
        for z in range(-4, 5):
            if max(abs(x), abs(z)) < 4:
                continue
            for y in range(floor + 1, floor + 5):
                if burnt(x, y, z):
                    continue
                across = z if abs(x) == 4 else x
                window = across in (-2, 2) and y in (floor + 2, floor + 3)
                scorched = burnt(x + 1, y + 1, z + 1) or burnt(x + 1, y, z) or burnt(x, y, z + 1)
                if scorched and ((x, z) in posts or y == floor + 4):
                    b.set(x, y, z, log("y" if (x, z) in posts else "z" if abs(x) == 4 else "x"))
                elif (x, z) in posts:
                    b.set(x, y, z, log("y", "bleached_log"))
                elif y == floor + 4:
                    b.set(x, y, z, log("z" if abs(x) == 4 else "x", "stripped_bleached_log"))
                elif window:
                    b.set(x, y, z, "iron_bars")
                else:
                    b.set(x, y, z, "charred_planks" if y > floor + 1 else log("z" if abs(x) == 4 else "x"))
    # A post of the burnt corner still stands. A rail guards the drop.
    b.fill(4, (floor + 1, floor + 2), 4, log("y"))
    b.fill((1, 3), floor + 1, 4, "charred_fence")
    b.set(4, floor + 1, 2, "charred_fence")
    b.set(4, floor + 1, 1, "charred_fence")
    # Shutters.
    for x, z, face in ((-5, -3, "west"), (-5, -1, "west"), (-5, 1, "west"), (-5, 3, "west"), (-3, 5, "south"), (-1, 5, "south"), (5, -3, "east"), (5, -1, "east")):
        for y in (floor + 2, floor + 3):
            b.set(x, y, z, "charred_trapdoor[facing=%s,open=true]" % face)
    for z in (-2, -1, 0):
        b.set(-1, floor + 1, z, "charred_fence")
    # The loft and the steps to it.
    for i, x in enumerate((2, 1, 0, -1)):
        b.set(x, floor + 1 + i, -3, stairs("charred", "west"))
        if i:
            b.set(x, floor + i, -3, stairs("charred", "east", "top"))
    for x in (-3, -2, -1):
        for z in range(-3, 4):
            if (x, z) != (-1, -3):
                b.set(x, floor + 4, z, "charred_planks")
    b.fill(-1, (floor + 1, floor + 3), 3, log("y", "stripped_bleached_log"))
    for z in (-1, 0, 1, 2, 3):
        b.set(0, floor + 4, z, "charred_slab[type=top]" if z in (0, 1) else "charred_planks")


def house_roof(b, floor, burnt):
    """Steep, with a flare at its eaves."""
    base = floor + 5
    levels = {5: (0,), 4: (1,), 3: (2, 3), 2: (4, 5), 1: (6, 7), 0: (8,)}
    red = lambda kind: b.pick(("red_" + kind, 78), (kind, 22))
    for z in range(-5, 6):
        for out, ups in levels.items():
            for side in ((-1, 1) if out else (1,)):
                x, face = side * out, "west" if side > 0 else "east"
                rafter = z in (-1, 1, 3, 5) and out < 5
                hole = burnt(x, base + ups[0], z)
                for up in ups:
                    y = base + up
                    if hole:
                        if rafter and (x < 3 or z < 4) and b.noise(x, y, z, 1.7) < 0.72 - 0.05 * z:
                            b.set(x, y, z, stairs("charred", face) if up == ups[-1] and out else log("y"))
                    elif not out:
                        b.set(x, y, z, "nether_bricks")
                    else:
                        b.set(x, y, z, stairs(red("nether_brick"), face) if up == ups[-1] else red("nether_bricks"))
    # The ends of the roof, half-timbered.
    for z in (-4, 4):
        for x in range(-3, 4):
            for y in range(base, base + levels[abs(x)][0]):
                if burnt(x, y, z):
                    continue
                b.set(x, y, z, log("y", "stripped_bleached_log") if x == 0 else "charred_planks")
        if z < 0:
            b.set(-1, base + 2, z, "iron_bars")
            b.set(1, base + 2, z, "iron_bars")
        else:
            b.set(-1, base + 2, z, "iron_bars")
    for x in range(-3, 1):
        if not burnt(x, base, 5):
            b.set(x, base, 5, "red_nether_brick_slab")
    # The ridge.
    for z in range(-5, 2):
        b.put(0, base + 7, z, log("z")) if abs(z) < 4 else None
        if z % 2:
            b.set(0, base + 9, z, "nether_brick_fence" if z != -5 else "nether_brick_wall")
    b.set(0, base + 10, -5, "iron_bars")
    b.set(0, base + 9, -5, "red_nether_brick_wall")
    for z in (-3, 0):
        for x in (-2, -1, 0, 1):
            b.put(x, base + 3, z, log("x")) if x else None


def house_props(b, floor):
    b.set(-1, 1, 2, "barrel[facing=up]")
    b.set(-2, 1, 2, "barrel[facing=east]")
    b.set(-2, 2, 2, "skeleton_skull[rotation=3]")
    b.candles(-1, 2, 2, 3)
    b.set(-2, 1, 0, "bone_block[axis=x]")
    b.set(-2, 1, -1, "bone_block[axis=z]")
    b.set(-2, 2, -1, "skeleton_skull[rotation=5]")
    b.chain(0, (6, 8), 0)
    b.set(0, 5, 0, "lantern[hanging=true]")
    # The watch room.
    b.set(3, floor + 1, -1, "charred_planks")
    b.set(3, floor + 2, -1, "brewing_stand")
    b.set(3, floor + 1, 0, "water_cauldron[level=2]")
    b.set(3, floor + 1, -2, "barrel[facing=up]")
    b.candles(3, floor + 2, -2, 4)
    lantern(b, 1, floor + 5, -1, 2)
    b.set(1, floor + 8, -1, log("x"))
    b.set(2, floor + 1, 1, "campfire[facing=south,lit=false]")
    b.set(-3, floor + 1, 3, "barrel[facing=up]")
    b.candles(-3, floor + 2, 3, 3)
    b.set(3, floor + 1, 2, "skeleton_skull[rotation=1]")
    b.set(-3, floor + 1, -3, "bone_block[axis=x]")
    # The loft.
    b.set(-3, floor + 5, 1, "chest[facing=east]")
    b.set(-3, floor + 5, 0, "bone_block[axis=z]")
    b.set(-3, floor + 6, 0, "wither_skeleton_skull[rotation=4]")
    b.set(-3, floor + 5, 2, "barrel[facing=up]")
    b.candles(-3, floor + 6, 2, 3)
    b.set(-3, floor + 5, -2, "cobweb")
    # A lamp on a beam that sticks out over the way.
    b.fill(-3, floor, (5, 6), log("z", "stripped_bleached_log"))
    b.chain(-3, (floor - 2, floor - 1), 6)
    b.set(-3, floor - 3, 6, "lantern[hanging=true]")
    b.set(1, 3, 5, "lantern[hanging=true]")
    b.set(1, 4, 5, "charred_fence")
    b.banner(-2, 7, 4, "south", "red", *SKULL)
    b.banner(4, 6, 1, "east", "red", *SKULL)


TOWERS = {"wa": keep, "wb": drum, "wc": house}


def volcanic(name):
    b = drum(name, VOLCANIC_SITE)
    b.shot("v_2_watchtower_volcanic", (17, 11, 19), (0.3, 10, 0), 60)
    return b


TOWERS["v2"] = volcanic
