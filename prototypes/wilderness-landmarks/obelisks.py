"""The three obelisks."""
import math

from generate import AIR, BACK, FI, NIGHT, VOLCANIC_SITE, WAYS, Build, stairs, towards


def disc(b, cx, cz, r, y, inside, rim=None, steps=None):
    """A round floor at height y. rim is for its outermost blocks, and steps the kind of stairs around it."""
    cells = {(x, z) for x in range(-10, 11) for z in range(-10, 11) if math.hypot(x - cx, z - cz) <= r}
    for x, z in cells:
        edge = any((x + dx, z + dz) not in cells for dx, dz in WAYS.values())
        b.set(x, 0, z, FI + "stone")
        for low in range(1, y):
            b.put(x, low, z, FI + "stone")
        b.set(x, y, z, rim if edge and rim else inside)
    if steps:
        for x, z in sorted(cells):
            for dx, dz in WAYS.values():
                at = (x + dx, z + dz)
                if at not in cells and not b.has(at[0], y, at[1]):
                    b.set(at[0], y, at[1], stairs(steps, towards(-dx, -dz)))
                    for low in range(0, y):
                        b.put(at[0], low, at[1], FI + "stone")
    return cells


# ---- A: Cleft Waystone ----

def cleft(name):
    """A black monolith that split from its top down, with a violet crystal chained between the two halves."""
    b = Build(name, 21)
    cz = -2

    def dark(x, y, z):
        n = b.noise(x, y, z, 2.6)
        return "obsidian" if n < 0.62 else "polished_blackstone_bricks" if n < 0.74 else "blackstone"

    def grey():
        return b.pick(("deepslate_tiles", 6), ("cracked_deepslate_tiles", 3), ("polished_blackstone", 2))

    def edge_stone():
        return b.pick(("obsidian", 5), ("polished_blackstone", 4), ("polished_blackstone_bricks", 3), ("cracked_polished_blackstone_bricks", 2))

    # A wide low step, which holds the pad in front too, and a higher one below the stone.
    disc(b, 0, 0.5, 7.2, 1, b.paving, grey, "deepslate_tile")
    for x in range(-5, 6):
        for z in range(cz - 3, cz + 4):
            if abs(x) == 5 and abs(z - cz) == 3:
                continue
            edge = abs(x) == 5 or abs(z - cz) == 3
            b.set(x, 1, z, grey)
            face = towards(-x, 0) if abs(x) == 5 else towards(0, cz - z)
            b.set(x, 2, z, stairs("polished_blackstone_brick", face) if edge else grey)
    # Each half: how far it reaches from the crack to the outer side. From y 12 on they lean apart.
    crack = {3: 0, 4: 0, 5: 0, 6: 1, 7: 1, 8: 1, 9: 0, 10: 0, 11: -1, 12: -1, 13: 0}
    for side, top in ((-1, 22), (1, 28)):
        for y in range(3, top + 1):
            lean = max(0, (y - 11) / 2.6)
            inner = 1 + math.floor(lean)
            outer = max(inner, min(3 + round(lean * 0.9), 6) - (y > top - 3))
            inner = min(inner, 4 if y < top - 4 else 5)
            deep = 2 if y <= 9 else 1 if y <= top - 4 else 0
            for i in range(0 if y < 14 else inner, outer + 1):
                for z in range(cz - deep, cz + deep + 1):
                    corner = i == outer and abs(z - cz) == deep and deep
                    b.set(side * i, y, z, edge_stone() if corner else dark(side * i, y, z))
            # Stairs soften every step of the outline.
            wider = min(3 + round(max(0, (y - 10) / 2.6) * 0.9), 6) > min(3 + round(lean * 0.9), 6)
            face = "west" if side > 0 else "east"
            if wider and y + 1 <= top - 5:
                for z in range(cz - deep, cz + deep + 1):
                    b.put(side * (outer + 1), y, z, stairs("polished_blackstone_brick", face, "top"))
        for z, face in ((cz - 1, "south"), (cz + 1, "north")):
            for i in range(1, 7):
                if b.has(side * i, top - 4, z):
                    b.set(side * i, top - 3, z, stairs("polished_blackstone_brick", face))
        x = max(abs(p[0]) for p in b.blocks if p[1] == top and p[0] * side > 0) * side
        b.set(x, top + 1, cz, "polished_blackstone_brick_wall")
    # The foot flares, and stairs cover the step of the taper.
    for side in (-1, 1):
        for z in range(cz - 2, cz + 3):
            b.set(side * 4, 3, z, stairs("polished_blackstone_brick", "west" if side > 0 else "east"))
        for x in range(1, 4):
            for z, face in ((cz + 2, "north"), (cz - 2, "south")):
                b.set(side * x, 10, z, stairs("polished_blackstone_brick", face))
    # The light in the crack lies one deep, and the edges of the stone frame it.
    for y, x in crack.items():
        deep = 2 if y <= 9 else 1
        for z in range(cz - deep, cz + deep + 1):
            b.set(x, y, z, AIR if abs(z - cz) == deep else "amethyst_block" if y % 3 == 0 else "pearlescent_froglight[axis=y]")
        if y in (3, 9):
            b.set(x, y, cz + deep, "amethyst_cluster[facing=south]")
            b.set(x, y, cz - deep, "amethyst_cluster[facing=north]")
    b.set(0, 14, cz, "amethyst_block")
    # Veins that run out from the crack like lightning.
    for z in (cz + 2, cz - 2):
        for x, y in ((-1, 5), (-1, 6), (-2, 7), (-3, 8), (2, 8), (3, 9), (1, 3), (2, 3)):
            b.set(x, y, z, "crying_obsidian")
    for z in (cz + 1, cz - 1):
        for x, y in ((-2, 12), (-3, 13), (-3, 14), (-4, 15), (2, 13), (3, 14), (3, 15), (4, 16), (5, 17)):
            b.set(x, y, z, "crying_obsidian")
    # The crystal, and the chains that hold it.
    for y, r in ((16, 0), (17, 1), (18, 1), (19, 2), (20, 2), (21, 2), (22, 1), (23, 1), (24, 0)):
        for x in range(-r, r + 1):
            for z in range(-1, 2):
                if abs(x) + abs(z) <= r:
                    core = abs(x) + abs(z) < r and r == 2
                    b.set(x, y, cz + z, "pearlescent_froglight[axis=y]" if core else b.pick(("amethyst_block", 6), ("purple_stained_glass", 2)))
    b.set(0, 25, cz, "amethyst_cluster[facing=up]")
    b.set(0, 15, cz, "iron_chain[axis=y]")
    for side in (-1, 1):
        b.set(side * 2, 20, cz, "amethyst_block")
        b.set(side * 1, 22, cz, "amethyst_block")
        for y, i in ((20, 3), (22, 2)):
            while not b.has(side * i, y, cz) and i < 7:
                b.set(side * i, y, cz, "iron_chain[axis=x]")
                i += 1
    cleft_pad(b, grey)
    # What broke off lies half sunk in the ground.
    for x, y, z in ((8, 1, -4), (8, 2, -4), (9, 1, -4), (8, 1, -5), (9, 1, -5), (9, 2, -5), (8, 1, -3), (-8, 1, 4), (-9, 1, 4), (-8, 1, 5)):
        b.set(x, 0, z, "blackstone")
        b.set(x, y, z, "crying_obsidian" if (x, y) == (8, 2) else "obsidian")
    b.set(9, 2, -4, stairs("polished_blackstone_brick", "west"))
    b.set(-8, 2, 4, "amethyst_cluster[facing=up]")
    b.set(8, 1, -2, "blackstone_slab")
    b.set(9, 3, -5, "large_amethyst_bud[facing=up]")
    b.trodden((-1, 1), (8, 16), 0.6, FI + "stone", "cracked_deepslate_tiles", "polished_blackstone")
    b.shot("oa_1_exterior_day", (-12, 9, 25), (0.5, 13.4, -1), 62)
    b.shot("oa_2_detail_pad", (3.6, 4.6, 12.5), (0.3, 6.2, -2), 66)
    b.shot("oa_3_night", (10, 6, 26), (0.5, 14, -1), 62, NIGHT)
    b.shot("oa_4_distance", (26, 12, 49), (0.5, 11, 0), 48)
    return b


def cleft_pad(b, grey):
    """The place in front of the stone where one will arrive some day."""
    for x in range(-2, 3):
        for z in range(2, 7):
            away = max(abs(x), abs(z - 4))
            b.set(x, 1, z, "polished_blackstone" if away == 2 else "obsidian" if abs(x) == abs(z - 4) else "chiseled_polished_blackstone")
    for x, z in ((-2, 2), (2, 2), (-2, 6), (2, 6)):
        b.set(x, 1, z, "crying_obsidian")
    b.set(0, 1, 4, "lodestone")
    for x, z, high in ((-4, 4, 3), (4, 4, 3)):
        b.set(x, 1, z, "polished_blackstone_bricks")
        b.set(x, 2, z, "chiseled_polished_blackstone")
        b.set(x, 3, z, "polished_blackstone_brick_wall")
        b.set(x, 4, z, "amethyst_block")
        b.set(x, 5, z, "amethyst_cluster[facing=up]")
    for x, z, n in ((-3, 6, 3), (3, 6, 2), (-4, 5, 4), (5, 5, 3), (4, 3, 2)):
        b.candles(x, 2, z, n, "purple")
    b.set(-5, 2, 4, "wither_skeleton_skull[rotation=2]")


# ---- B: Pyre Needle ----

def needle(name):
    """A slender red and black spire on four arched legs. A fire burns in a cage below its point."""
    b = Build(name, 22)
    disc(b, 0, 0, 6.6, 1, b.paving, "polished_blackstone_bricks", FI + "brick")

    def leg(sx, sz):
        # Each leg goes up in steps and leans in to the crossing.
        for x, z, ys in ((5, 5, (1, 3)), (4, 4, (1, 7)), (5, 4, (1, 5)), (4, 5, (1, 5)), (3, 3, (6, 9)), (4, 3, (6, 8)), (3, 4, (6, 8))):
            for y in range(ys[0], ys[1] + 1):
                b.set(sx * x, y, sz * z, b.slate() if (x, z) == (5, 5) else b.brick())
        ex, ez = towards(-sx, 0), towards(0, -sz)
        b.set(sx * 5, 4, sz * 5, "red_nether_brick_wall")
        b.set(sx * 5, 6, sz * 4, stairs("red_nether_brick", ex))
        b.set(sx * 4, 6, sz * 5, stairs("red_nether_brick", ez))
        # A pinnacle on its shoulder.
        b.set(sx * 4, 8, sz * 4, "chiseled_forinthry_stone")
        b.set(sx * 4, 9, sz * 4, "red_nether_bricks")
        b.fill(sx * 4, (10, 11), sz * 4, "red_nether_brick_wall")
        b.set(sx * 4, 12, sz * 4, "iron_bars")
        b.set(sx * 4, 9, sz * 3, stairs("red_nether_brick", ex))
        b.set(sx * 3, 9, sz * 4, stairs("red_nether_brick", ez))
        b.set(sx * 4, 3, sz * 4, "smouldering_chiseled_forinthry_stone")
        b.set(sx * 5, 1, sz * 5, "polished_blackstone_bricks")
        b.set(sx * 4, 5, sz * 3, stairs("deepslate_brick", ex, "top"))
        b.set(sx * 3, 5, sz * 4, stairs("deepslate_brick", ez, "top"))
        # The rib of the vault.
        b.set(sx * 2, 8, sz * 2, b.slate())
        b.set(sx * 2, 9, sz * 2, b.slate())
        b.set(sx * 2, 7, sz * 3, stairs("deepslate_brick", ez, "top"))
        b.set(sx * 3, 7, sz * 2, stairs("deepslate_brick", ex, "top"))

    for sx in (-1, 1):
        for sz in (-1, 1):
            leg(sx, sz)
    # The four pointed arches between the legs, with a gable over each.
    for facing, (dx, dz) in WAYS.items():
        ax, az = abs(dz), abs(dx)

        def at(out, across, y, block):
            b.set(dx * out + ax * across, y, dz * out + az * across, block)
        left, right = ("east", "west") if ax else ("south", "north")
        for y in (8, 9):
            for across in range(-2, 3):
                at(3, across, y, b.brick())
        at(3, -2, 7, stairs(FI + "brick", BACK[left], "top"))
        at(3, 2, 7, stairs(FI + "brick", BACK[right], "top"))
        at(3, -1, 8, stairs(FI + "brick", BACK[left], "top"))
        at(3, 1, 8, stairs(FI + "brick", BACK[right], "top"))
        at(3, 0, 8, "lantern[hanging=true]")
        at(3, 0, 9, "smouldering_chiseled_forinthry_stone")
        for across in range(-2, 3):
            at(3, across, 10, b.pick(("red_nether_bricks", 3), ("nether_bricks", 1)) if abs(across) < 2 else stairs("red_nether_brick", left if across < 0 else right))
        at(3, -1, 11, stairs("red_nether_brick", left))
        at(3, 1, 11, stairs("red_nether_brick", right))
        at(3, 0, 11, "red_nether_bricks")
        at(3, 0, 12, FI + "pillar[axis=y]")
        at(3, 0, 13, "red_nether_brick_wall")
        at(3, 0, 14, "red_nether_brick_wall")
        # A strut that leans on the shaft.
        at(2, 0, 14, stairs("deepslate_brick", BACK[facing]))
        at(2, 0, 13, stairs("deepslate_brick", facing, "top"))
    # The vault.
    for x in range(-2, 3):
        for z in range(-2, 3):
            b.set(x, 9, z, b.slate())
            b.set(x, 10, z, b.brick())
            b.set(x, 11, z, b.brick() if max(abs(x), abs(z)) < 2 else FI + "brick_slab")
    b.chain(0, (7, 8), 0)
    b.set(0, 6, 0, "lantern[hanging=true]")
    needle_shaft(b)
    needle_cage(b)
    # The pad below.
    for x in range(-2, 3):
        for z in range(-2, 3):
            away = max(abs(x), abs(z))
            b.set(x, 1, z, "red_nether_bricks" if away == 1 else "polished_blackstone" if abs(x) != abs(z) else "smouldering_forinthry_bricks")
    b.set(0, 1, 0, "smouldering_chiseled_forinthry_stone")
    for x, z, n, color in ((3, 5, 3, "red"), (-3, 5, 2, "red"), (-3, 4, 4, "black"), (5, 3, 3, "red"), (-5, 3, 2, "black"), (3, -5, 3, "red"), (-5, -3, 3, "red")):
        b.candles(x, 2, z, n, color)
    b.set(3, 2, 4, "wither_skeleton_skull[rotation=1]")
    b.set(-5, 2, 2, "skeleton_skull[rotation=4]")
    for x, z in ((8, 3), (8, 4), (-8, -2)):
        b.set(x, 0, z, FI + "stone")
        b.set(x, 1, z, b.pick(("cracked_forinthry_bricks", 1), (FI + "brick_slab", 1)))
    b.trodden((-1, 1), (8, 16), 0.6, FI + "stone", "cracked_deepslate_tiles", "red_nether_bricks")
    b.shot("ob_1_exterior_day", (16, 8, 21), (0.5, 14.8, 0.5), 66)
    b.shot("ob_2_detail_pad", (-4.6, 3.4, 11.5), (0.8, 5.6, 0), 66)
    b.shot("ob_3_night", (-15, 6, 23), (0.5, 15.2, 0.5), 66, NIGHT)
    b.shot("ob_4_distance", (26, 12, 49), (0.5, 13, 0), 48)
    return b


def needle_shaft(b):
    """A shaft that narrows twice, with a glyph on each side and red collars."""
    for y in range(11, 21):
        for x in (-1, 0, 1):
            for z in (-1, 0, 1):
                corner = abs(x) + abs(z) == 2
                if corner and y > 15:
                    continue
                b.set(x, y, z, FI + "pillar[axis=y]" if abs(x) + abs(z) == 1 else b.slate() if corner else b.brick())
    for facing, (dx, dz) in WAYS.items():
        for y, kind in ((15, "smouldering_chiseled_forinthry_stone"), (17, "smouldering_forinthry_bricks"), (19, "chiseled_forinthry_stone")):
            b.set(dx, y, dz, kind)
        b.set(2 * dx, 20, 2 * dz, stairs("red_nether_brick", BACK[facing], "top"))
    for x in (-1, 1):
        for z in (-1, 1):
            b.fill(x, (16, 17), z, "red_nether_brick_wall")
            b.set(x, 20, z, stairs("red_nether_brick", towards(0, -z), "top"))


def needle_cage(b):
    """The fire in its cage, and the long point above it."""
    red = lambda: b.pick(("red_nether_bricks", 3), ("nether_bricks", 1))
    for x in range(-2, 3):
        for z in range(-2, 3):
            edge, corner = max(abs(x), abs(z)) == 2, abs(x) == abs(z) == 2
            if not corner:
                b.set(x, 21, z, "chiseled_forinthry_stone" if edge and not x * z else "polished_blackstone_bricks" if edge else "magma_block")
            for y in (22, 23, 24):
                if not edge:
                    b.set(x, y, z, "shroomlight" if abs(x) + abs(z) < 2 else "orange_stained_glass")
                elif not corner:
                    b.set(x, y, z, AIR if x * z == 0 and y < 24 else "iron_bars" if x * z == 0 else FI + "brick_wall")
            if not corner:
                b.set(x, 25, z, red)
    for facing, (dx, dz) in WAYS.items():
        for across in (-1, 0, 1):
            b.set(3 * dx + abs(dz) * across, 25, 3 * dz + abs(dx) * across, stairs("red_nether_brick", BACK[facing]))
            b.set(2 * dx + abs(dz) * across, 26, 2 * dz + abs(dx) * across, stairs("red_nether_brick", BACK[facing]))
        b.set(dx, 29, dz, stairs("red_nether_brick", BACK[facing]))
        # Four small points around the large one.
        x, z = (2 * dx or 2 * dz), (2 * dz or -2 * dx)
        b.set(x, 25, z, "red_nether_bricks")
        b.set(x, 24, z, stairs("red_nether_brick", towards(0, -z), "top"))
        b.set(x, 26, z, "red_nether_brick_wall")
        b.set(x, 27, z, "iron_bars")
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            b.fill(x, (26, 27), z, red)
            if x and z:
                b.set(x, 28, z, "red_nether_brick_wall")
            else:
                b.set(x, 28, z, red)
    b.fill(0, (29, 30), 0, "red_nether_bricks")
    b.fill(0, (31, 32), 0, "red_nether_brick_wall")
    b.set(0, 33, 0, "lightning_rod[facing=up]")


# ---- C: Horned Soulflame ----

def horns(name, site=None):
    """Horns of basalt with tips of bone, each one higher, wind up around a stone with a soul fire on it."""
    b = Build(name, 23, site) if site else Build(name, 23)

    def slate():
        return b.pick(("deepslate_tiles", 6), ("cracked_deepslate_tiles", 3), ("polished_deepslate", 2))

    disc(b, 0, 0, 7.3, 1, slate, "polished_blackstone", "deepslate_tile")
    disc(b, 0, 0, 4.4, 2, slate, "polished_blackstone_bricks", "deepslate_tile")
    # Rays of soul light in the floor.
    for i in range(12):
        a = i * math.pi / 6
        x, z = round(6 * math.cos(a)), round(6 * math.sin(a))
        b.set(x, 1, z, "gilded_blackstone" if i % 2 else "chiseled_polished_blackstone")
    # The stone in the middle: it narrows, with a lit rune on each side.
    for y in range(3, 18):
        r = 2 if y < 6 else 1
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                corner = abs(x) == abs(z) == r
                if corner and y == 5:
                    b.set(x, y, z, "polished_blackstone_brick_wall")
                    continue
                b.set(x, y, z, ("polished_blackstone_bricks" if b.noise(x, y, z, 2) < 0.6 else "blackstone") if corner else "sea_lantern" if not (x or z) else slate)
        if r == 1:
            for facing, (dx, dz) in WAYS.items():
                lit = 7 <= y <= 14 and y != 11
                b.set(dx, y, dz, AIR if lit else "chiseled_polished_blackstone" if y in (6, 11, 15) else slate())
    for facing, (dx, dz) in WAYS.items():
        for across in (-1, 0, 1):
            b.set(2 * dx + abs(dz) * across, 5, 2 * dz + abs(dx) * across, stairs("deepslate_tile", BACK[facing]))
        b.set(dx * 2, 17, dz * 2, stairs("polished_blackstone_brick", BACK[facing], "top"))
        b.set(dx * 2, 18, dz * 2, stairs("polished_blackstone_brick", facing))
    # The bowl.
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            b.set(x, 17, z, "polished_blackstone_bricks")
            b.set(x, 18, z, "soul_soil")
            b.set(x, 19, z, "soul_fire" if x or z else "soul_soil")
    b.set(0, 20, 0, "soul_fire")
    for x in (-2, 2):
        for z in (-1, 1):
            b.set(x, 18, z, "polished_blackstone_brick_wall")
            b.set(z, 18, x, "polished_blackstone_brick_wall")
    horn_ring(b)
    # The pad: the floor before the stone, in the gap between the first horn and the last.
    for x in (-1, 0, 1):
        for z in (4, 5, 6):
            b.set(x, 2, z, "chiseled_polished_blackstone" if (x, z) == (0, 5) else "gilded_blackstone" if abs(x) == abs(z - 5) else "polished_blackstone")
            b.set(x, 1, z, FI + "stone")
    for x, face in ((-2, "east"), (2, "west")):
        for z in (5, 6):
            b.set(x, 2, z, stairs("deepslate_tile", face))
    for x in (-1, 0, 1):
        b.set(x, 2, 7, stairs("deepslate_tile", "north"))
        b.set(x, 1, 7, FI + "stone")
        b.put(x, 1, 8, stairs("deepslate_tile", "north"))
        b.put(x, 0, 8, FI + "stone")
    b.set(0, 1, 5, "sea_lantern")
    for x, z, n, color in ((-3, 3, 3, "white"), (3, 3, 4, "cyan"), (-2, 4, 2, "cyan"), (3, 2, 2, "white"), (-4, 1, 3, "cyan"), (3, -3, 3, "white")):
        if b.has(x, 2, z):
            b.candles(x, 3, z, n, color)
    b.set(2, 3, 3, "skeleton_skull[rotation=1]")
    b.set(-3, 3, 2, "wither_skeleton_skull[rotation=14]")
    ground = ("blackstone", "smooth_basalt", "basalt") if site else (FI + "stone", "cracked_deepslate_tiles", "smooth_basalt")
    b.trodden((-1, 1), (9, 16), 0.6, *ground)
    if site:
        return b
    b.shot("oc_1_exterior_day", (15, 9, 21), (0.5, 12.6, 0), 62)
    b.shot("oc_2_detail_pad", (-2.6, 4.8, 13.5), (0.4, 7, 0), 68)
    b.shot("oc_3_night", (-16, 7, 21), (0.5, 13, 0), 62, NIGHT)
    b.shot("oc_4_distance", (26, 12, 49), (0.5, 10, 0), 48)
    return b


def horn_ring(b):
    """Five horns. Seen from above they turn around the stone, each one higher than the one before it. The front stays open."""
    for i, high in enumerate((9, 12.5, 16, 20, 25)):
        start = math.radians(133 + i * 56)
        last = None
        for step in range(0, 161):
            t = step / 160
            curl = min(1, max(0, (t - 0.25) / 0.75))
            r = 6.0 + 1.6 * math.sin(math.pi * min(1, t * 1.6)) - (1.6 + 0.35 * i) * curl * curl * (3 - 2 * curl)
            a = start + 0.7 * curl
            x, y, z = r * math.cos(a), 1 + high * t, r * math.sin(a)
            thick = 1.3 * (1 - t) ** 0.7 + 0.3
            here = (round(x), round(y), round(z))
            cells = {here}
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        p = (here[0] + dx, here[1] + dy, here[2] + dz)
                        if math.dist(p, (x, y, z)) <= thick:
                            cells.add(p)
            if last:
                # Joins the thin end at its faces.
                p = list(last)
                for axis in (1, 0, 2):
                    while p[axis] != here[axis]:
                        p[axis] += 1 if here[axis] > p[axis] else -1
                        cells.add(tuple(p))
            last = here
            for p in cells:
                if p[1] < 1 or b.has(*p) and p[1] > 2:
                    continue
                n = b.noise(*p, 2.2)
                stone = "smooth_basalt" if n < 0.42 else "polished_basalt[axis=y]" if n < 0.62 else "basalt[axis=y]"
                b.set(*p, "bone_block[axis=y]" if t > 0.7 else stone)
                if p[1] <= 2:
                    b.put(p[0], 0, p[2], "blackstone")
                    b.put(p[0], 1, p[2], "blackstone")
        top = max(p[1] for p in b.blocks if (p[0], p[2]) == (last[0], last[2]))
        b.set(last[0], top + 1, last[2], "end_stone_brick_wall")
        if i > 1:
            # A soul lantern hangs from the highest place of the horn with room below it.
            for x, y, z in sorted(((p[0], p[1], p[2]) for p, k in b.blocks.items() if "bone_block" in k), key=lambda p: -p[1]):
                near = math.dist((x, z), (last[0], last[2])) < 3 and y > top - 8
                if near and not any(b.has(x, y - n, z) for n in range(1, 6)) and math.hypot(x, z) > 2.9:
                    b.chain(x, (y - 2, y - 1), z)
                    b.set(x, y - 3, z, "soul_lantern[hanging=true]")
                    break


OBELISKS = {"oa": cleft, "ob": needle, "oc": horns}


def volcanic(name):
    b = horns(name, VOLCANIC_SITE)
    b.shot("v_1_obelisk_volcanic", (15, 9, 21), (0.5, 12.6, 0), 62)
    return b


OBELISKS["v1"] = volcanic
