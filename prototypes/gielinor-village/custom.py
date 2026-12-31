"""Direction C: a village in which every building is our own. Fronts look south; see common.py."""
from common import AIR, HUNG, LANTERN, ROD, WAYS, Blocks, full, log, octo, rim, slab, stairs, star, timber

SLATE = "deepslate_tile"
TRIM = "polished_diorite"


# ---- Square ----

def plaza(b, inner):
    """An eight-sided place with rings of paler stone, which fades into the grass."""
    for x, z in octo(9):
        far = (x, z) in rim(octo(9))
        ring = (x, z) in rim(octo(6))
        lane = min(abs(x), abs(z)) <= 1
        if far and not lane and b.r.random() < 0.45:
            continue
        b.set(x, 0, z, "polished_andesite" if ring else b.track if far or (x, z) in rim(octo(8)) and b.r.random() < 0.4 else inner)


def stall(b, cx, cz, front, colour, goods):
    """A market stall of five by three with a striped awning. front: north or south."""
    out = 1 if front == "south" else -1
    for dx in (-2, 2):
        b.fill(cx + dx, (1, 3), cz - out, "yew_fence")
        b.fill(cx + dx, (1, 2), cz + out, "yew_fence")
    for dx in range(-2, 3):
        cloth = (colour if dx % 2 == 0 else "white") + "_wool"
        b.set(cx + dx, 4, cz - out, cloth)
        b.set(cx + dx, 4, cz, cloth)
        b.set(cx + dx, 3, cz + out, cloth)
    for dx, thing in zip(range(-1, 2), goods):
        b.set(cx + dx, 1, cz + out, thing if thing in ("barrel[facing=up]", "composter[level=8]") else "barrel[facing=%s]" % front)
        if thing.startswith(("potted", "cake", "melon", "pumpkin")):
            b.set(cx + dx, 2, cz + out, thing)
    b.set(cx, 3, cz, "lantern[hanging=true]")


def market():
    """The bell under an open cross of stone, between two stalls, a tree with a bench, and a trough."""
    b = Blocks(11)
    plaza(b, b.paving)
    # Steps, a floor, four piers and the arches between them.
    for x in range(-3, 4):
        for z in range(-3, 4):
            far = max(abs(x), abs(z))
            if far == 3:
                way = "south" if z == -3 else "north" if z == 3 else "east" if x == -3 else "west"
                b.set(x, 1, z, stairs("stone_brick", way))
            else:
                b.set(x, 1, z, "polished_andesite" if far == 2 else TRIM if far else "chiseled_stone_bricks")
    for x in (-2, 2):
        for z in (-2, 2):
            b.set(x, 2, z, "chiseled_stone_bricks")
            b.fill(x, (3, 4), z, "stone_bricks")
            b.set(x, 5, z, TRIM)
    for t in (-1, 1):
        for face in (-2, 2):
            b.set(t, 4, face, stairs("stone_brick", "west" if t < 0 else "east", "top"))
            b.set(face, 4, t, stairs("stone_brick", "north" if t < 0 else "south", "top"))
    b.fill((-2, 2), 5, (-2, 2), TRIM, put=True)
    b.set(0, 4, 0, "bell[attachment=ceiling,facing=north]")
    # The roof: wide eaves, a gablet with a star on every side, and a steep point.
    b.fill((-2, 2), 6, (-2, 2), "deepslate_tiles")
    for x in range(-3, 4):
        for z in range(-3, 4):
            if max(abs(x), abs(z)) == 3:
                way = "south" if z == -3 else "north" if z == 3 else "east" if x == -3 else "west"
                b.set(x, 6, z, stairs(SLATE, way))
    for x in range(-2, 3):
        for z in range(-2, 3):
            if max(abs(x), abs(z)) == 2:
                way = "south" if z == -2 else "north" if z == 2 else "east" if x == -2 else "west"
                b.set(x, 7, z, stairs(SLATE, way))
    b.fill((-1, 1), (7, 8), (-1, 1), "deepslate_tiles")
    for side, (dx, dz) in WAYS.items():
        x, z = 3 * dx, 3 * dz
        b.set(x, 6, z, "stone_bricks")
        b.set(x, 7, z, star("x" if dz else "z"))
        for s in (-1, 1):
            b.set(x + s * abs(dz), 6, z + s * abs(dx), "stone_bricks")
            b.set(x + s * abs(dz), 7, z + s * abs(dx), stairs("stone_brick", ("west" if s > 0 else "east") if dz else ("north" if s > 0 else "south")))
        b.set(2 * dx, 7, 2 * dz, "deepslate_tiles")
        b.set(x, 8, z, stairs(SLATE, {"south": "north", "north": "south", "east": "west", "west": "east"}[side]))
        b.set(2 * dx, 8, 2 * dz, slab(SLATE))
    for x in range(-1, 2):
        for z in range(-1, 2):
            if x or z:
                way = "south" if z == -1 else "north" if z == 1 else "east" if x == -1 else "west"
                b.set(x, 9, z, stairs(SLATE, way))
    b.fill(0, (9, 11), 0, "deepslate_tiles")
    b.set(0, 12, 0, "deepslate_tile_wall")
    b.set(0, 13, 0, ROD)
    for x in (-3, 3):
        for z in (-3, 3):
            b.set(x, 5, z, HUNG)
    stall(b, -5, -6, "south", "blue", ("pumpkin", "barrel[facing=up]", "potted_cornflower"))
    stall(b, 5, 7, "north", "red", ("potted_red_tulip", "melon", "composter[level=8]"))
    b.set(7, 1, 5, "hay_block[axis=x]")
    b.set(-7, 1, -4, "barrel[facing=up]")
    # A tree with a bench around it, and a trough with flowers.
    for x in range(-7, -4):
        for z in range(5, 8):
            b.set(x, 1, z, slab("spruce"))
    b.set(-6, 1, 6, "grass_block")
    b.tree(-6, 6, 5)
    for x in range(4, 8):
        b.set(x, 1, -7, stairs("stone_brick", "south" if x in (5, 6) else "east" if x == 4 else "west", "top"))
    b.set(5, 1, -6, "water_cauldron[level=3]")
    b.set(6, 1, -6, "water_cauldron[level=3]")
    for x, plant in ((4, "potted_oxeye_daisy"), (5, "potted_cornflower"), (6, "potted_poppy"), (7, "potted_oxeye_daisy")):
        b.set(x, 2, -7, plant)
    b.lawn((-9, 9), (-9, 9), 0.2)
    return b


# ---- Church ----

def church():
    """The parish church: a wide nave under an open roof, an eight-sided sanctuary, and a tall tower at one corner."""
    b = Blocks(5)
    panes = ("blue_stained_glass_pane", "white_stained_glass_pane", "yellow_stained_glass_pane")
    # The nave: x -5..5, z -5..7. Buttresses stand between the windows.
    b.fill((-5, 5), 0, (-6, 7), "stone_bricks")
    b.shell((-5, 5), (-6, 7), (1, 8), b.stone)
    for z in range(-5, 8, 3):
        for s in (-1, 1):
            b.fill(6 * s, (0, 5), z, b.stone)
            b.set(6 * s, 6, z, stairs("stone_brick", "west" if s > 0 else "east"))
            b.set(7 * s, 0, z, b.stone)
            b.set(7 * s, 1, z, b.stone)
            b.set(7 * s, 2, z, stairs("stone_brick", "west" if s > 0 else "east"))
    for s in (-1, 1):
        for z in range(-6, 8):
            b.set(5 * s, 7, z, TRIM)
            b.put(6 * s, 7, z, stairs("stone_brick", "west" if s > 0 else "east", "top"))
        for z in (-4, -1, 2, 5):
            for w in (z, z + 1):
                for y in (3, 4, 5):
                    b.set(5 * s, y, w, panes[(y + w) % 3])
                b.set(5 * s, 6, w, star("z"))
                b.set(6 * s, 2, w, slab("stone_brick", "top"))
    b.roof((-6, 7), (-6, 6), 8, "z", SLATE, (1, 1, 2, 1, 2, 2), lining="yew", gable=lambda s, y: b.stone(s, y, 7), base=8, walls=(0, 0), parapet="stone_brick")
    # A crest on the ridge.
    top = 8 + 9
    for z in range(-5, 7):
        b.put(0, top + 1, z, "deepslate_tile_wall") if z % 2 else None
    for z in (-6, 7):
        b.set(0, top + 2, z, ROD)
    # The front: a porch of yew, a rose of nine stars above it, and one star in the gable.
    b.fill((-2, 2), (1, 5), 7, b.stone)
    b.carve(0, (1, 3), 7)
    b.set(0, 3, 7, star("x"))
    b.door(0, 1, 7, "north", "yew")
    for s in (-1, 1):
        b.fill(2 * s, (1, 4), 7, "stone_brick_wall")
        b.set(2 * s, 5, 7, TRIM)
    b.fill((-2, 2), (8, 12), 7, TRIM)
    b.fill((-1, 1), (9, 11), 7, star("x"))
    b.set(0, 14, 7, star("x"))
    for x in (-2, 2):
        b.set(x, 8, 7, b.stone)
        b.set(x, 12, 7, b.stone)
    b.fill((-2, 2), 0, (8, 10), "polished_andesite")
    for s in (-1, 1):
        b.fill(2 * s, (1, 3), 10, log())
        b.set(2 * s, 1, 9, "yew_fence")
        b.set(2 * s, 1, 8, "yew_fence")
        b.set(2 * s, 3, 9, stairs("yew", "north", "top"))
        b.set(1 * s, 3, 10, stairs("yew", "east" if s > 0 else "west", "top"))
        b.set(2 * s, 4, 8, log("z"))
        b.set(2 * s, 4, 9, log("z"))
    b.set(0, 4, 10, "yew_planks")
    b.set(-2, 4, 10, log("x"))
    b.set(2, 4, 10, log("x"))
    for s in (-1, 1):
        b.set(s, 4, 10, log("x"))
    b.roof((8, 11), (-3, 3), 4, "z", SLATE, lining="yew", gable=lambda s, y: timber() if s == 0 and y == 5 else "yew_planks", base=5, walls=(0, 1), barge="yew")
    b.lantern(0, 5, 9)
    for s in (-1, 1):
        b.banner(4 * s, 7, 8, "south")
    # Inside: a runner between the pews, posts that carry the beams, and lanterns that hang from them.
    for x in range(-4, 5):
        for z in range(-5, 7):
            b.set(x, 0, z, "polished_andesite" if (x + z) % 2 else "smooth_stone")
    b.fill((-1, 1), 1, (-4, 6), "blue_carpet")
    for z in (-5, -2, 1, 4):
        for s in (-1, 1):
            b.set(4 * s, 1, z, "chiseled_stone_bricks")
            b.fill(4 * s, (2, 6), z, "quartz_pillar[axis=y]")
            b.set(4 * s, 7, z, TRIM)
            b.set(4 * s, 8, z, log("x"))
            b.set(3 * s, 8, z, stairs("yew", "east" if s > 0 else "west", "top"))
            b.set(3 * s, 9, z, log("x"))
            b.set(2 * s, 9, z, log("x"))
        b.fill((-1, 1), 9, z, log("x"))
        for s in (-2, 2):
            b.fill(s, (10, 11), z, log())
        b.fill(0, (10, 14), z, log())
        b.chandelier(0, 8, z) if z in (-2, 4) else None
    for z in (5, 3, 1, -1):
        for s in (-1, 1):
            for x in range(2, 5):
                # The way into the tower stays free.
                if (s * x, z) != (-4, 5):
                    b.put(s * x, 1, z, stairs("yew", "south"))
    # The sanctuary: eight-sided, two steps up, with the altar in its middle.
    b.fill((-4, 4), (1, 8), (-8, -6), b.stone)
    for dx, dz in octo(4):
        if dz <= 0:
            edge = (dx, dz) in rim(octo(4))
            b.fill(dx, (0, 8), dz - 8, b.stone) if edge else b.set(dx, 0, dz - 8, "stone_bricks")
            if edge:
                b.set(dx, 7, dz - 8, TRIM)
    b.carve((-3, 3), (1, 8), (-8, -6))
    for dx, dz in octo(4) - rim(octo(4)):
        if dz <= 0:
            b.carve(dx, (1, 8), dz - 8)
    b.fill((-3, 3), 0, (-8, -6), "stone_bricks")
    # The arch before it.
    for s in (-1, 1):
        b.fill(3 * s, (1, 6), -6, "quartz_pillar[axis=y]")
        b.set(3 * s, 7, -6, TRIM)
        b.set(2 * s, 7, -6, stairs("smooth_quartz", "east" if s > 0 else "west", "top"))
        b.set(2 * s, 8, -6, TRIM)
        b.set(1 * s, 8, -6, stairs("smooth_quartz", "east" if s > 0 else "west", "top"))
    b.fill((-4, 4), (9, 15), -6, lambda x, y, z: b.stone(x, y, z) if abs(x) <= 17 - y else None)
    b.fill((-1, 1), 9, -6, TRIM)
    b.fill((-1, 1), (11, 12), -6, TRIM)
    b.set(0, 12, -6, star("x"))
    for x in range(-4, 5):
        for y in range(9, 16):
            if b.blocks.get((x, y, -6), 0) is None:
                b.drop(x, y, -6)
    for x in range(-2, 3):
        b.set(x, 1, -6, stairs("smooth_quartz", "north"))
    b.fill((-3, 3), 1, (-8, -7), "smooth_quartz")
    for x in range(-3, 4):
        b.set(x, 2, -8, stairs("smooth_quartz", "north") if abs(x) < 3 else "smooth_quartz")
    for dx, dz in octo(4) - rim(octo(4)):
        if dz < 0:
            b.fill(dx, (1, 2), dz - 8, "smooth_quartz")
    b.set(0, 2, -9, "blue_wool")
    b.set(0, 3, -10, "wildycraft:prayer_altar[facing=south]")
    for s in (-1, 1):
        b.set(s, 3, -10, "white_candle[candles=3,lit=false]")
        b.set(3 * s, 3, -9, "quartz_pillar[axis=y]")
        b.set(3 * s, 4, -9, LANTERN)
        b.set(3 * s, 2, -7, "potted_oxeye_daisy")
    # Behind it: a screen with gold and the cloth of Misthalin, below three tall windows.
    b.set(0, 3, -11, "chiseled_quartz_block")
    b.set(0, 4, -11, "gold_block")
    b.set(0, 5, -11, slab("smooth_quartz"))
    for s in (-1, 1):
        b.fill(s, (3, 4), -11, "quartz_pillar[axis=y]")
        b.set(s, 5, -11, slab("smooth_quartz"))
        b.banner(2 * s, 6, -11, "south")
    for x in (-1, 0, 1):
        for y in (6, 7):
            b.set(x, y, -12, panes[(x + y) % 3])
        b.set(x, 8, -12, star("x"))
    b.set(0, 9, -12, star("x"))
    b.set(-1, 7, -12, "yellow_stained_glass_pane")
    b.set(1, 7, -12, "yellow_stained_glass_pane")
    for s in (-1, 1):
        for z in (-9, -8):
            for y in (4, 5):
                b.set(4 * s, y, z, panes[(y + z) % 3])
            b.set(4 * s, 6, z, star("z"))
    # Its roof: a gable that ends in half a cone.
    for k in range(6):
        for z in range(-8, -6):
            for s in (-1, 1):
                x = (5 - k) * s
                b.set(x, 8 + k, z, stairs(SLATE, "west" if s > 0 else "east") if k < 5 else slab(SLATE))
                if 0 < k < 5:
                    b.put(x, 7 + k, z, stairs("yew", "east" if s > 0 else "west", "top"))
    for r in range(5, 0, -1):
        for dx, dz in rim(octo(r)):
            if dz < 0:
                way = "south" if abs(dz) > abs(dx) else "west" if dx > 0 else "east"
                b.set(dx, 8 + 5 - r, dz - 8, stairs(SLATE, way))
                if r < 5:
                    b.put(dx, 7 + 5 - r, dz - 8, "yew_planks")
        for dx, dz in octo(r) - rim(octo(r)):
            if dz < 0 and (dx, dz) not in octo(r - 1):
                b.put(dx, 8 + 5 - r, dz - 8, full(SLATE))
    for s in (-1, 1):
        b.put(4 * s, 9, -9, stairs(SLATE, "west" if s > 0 else "east"))
    b.chandelier(0, 11, -8, 2)
    # The tower: x -10..-6, z 3..7.
    b.shell((-10, -6), (3, 7), (0, 18), b.stone)
    b.fill((-9, -7), 0, (4, 6), "stone_bricks")
    for y in (8, 13):
        for x in range(-10, -5):
            for z in range(3, 8):
                if x in (-10, -6) or z in (3, 7):
                    b.set(x, y, z, TRIM)
    for x, z, way in ((-11, 3, "east"), (-11, 7, "east"), (-10, 8, "north"), (-6, 8, "north"), (-10, 2, "south")):
        b.fill(x, (0, 5), z, b.stone)
        b.set(x, 6, z, stairs("stone_brick", way))
    for x, z, axis in ((-8, 7, "x"), (-10, 5, "z"), (-8, 3, "x")):
        for y in (4, 5):
            if x != -8 or z != 3:
                b.set(x, y, z, "iron_bars")
        b.set(x, 10, z, "yellow_stained_glass_pane")
        b.set(x, 11, z, star(axis))
    for x in (-10, -6):
        for z in (3, 7):
            b.fill(x, (14, 17), z, "stone_bricks")
    for t in (-1, 0, 1):
        for x, z in ((-8 + t, 7), (-8 + t, 3), (-10, 5 + t), (-6, 5 + t)):
            b.carve(x, (14, 17), z)
            along = z in (3, 7)
            b.set(x, 14, z, "stone_brick_wall")
            if t:
                b.set(x, 17, z, stairs("stone_brick", ("east" if t > 0 else "west") if along else ("south" if t > 0 else "north"), "top"))
            else:
                b.set(x, 17, z, TRIM)
    b.fill((-9, -7), 13, (4, 6), "yew_planks")
    b.fill((-9, -7), 18, (4, 6), "yew_planks")
    for dx, dz in rim(octo(3)):
        b.put(-8 + dx, 18, 5 + dz, stairs("stone_brick", "west" if dx == 3 else "east" if dx == -3 else "north" if dz > 0 else "south", "top"))
    b.set(-8, 17, 5, "bell[attachment=ceiling,facing=north]")
    b.spire(-8, 5, 3, 19, steep=3)
    b.fill(-9, (1, 13), 4, "ladder[facing=south]")
    # A way into it from the nave.
    b.carve((-6, -5), (1, 2), 5)
    b.set(-5, 3, 5, "stone_bricks")
    b.set(-6, 3, 5, "stone_bricks")
    for y in (4, 5):
        b.set(-5, y, 5, "stone_bricks")
        b.set(-5, y, 6, "stone_bricks")
        b.set(-5, y, 2, panes[y % 3])
    for y in (3, 6):
        b.set(-5, y, 6, "stone_bricks")
        b.set(-5, y, 5, "stone_bricks")
    for z in (3,):
        for y in range(3, 7):
            b.set(-5, y, z, "stone_bricks")
    b.set(-8, 12, 5, "lantern[hanging=true]")
    # The vestry with the cleric's stand: x 6..10, z -6..-2.
    b.carve((6, 10), (0, 8), (-6, -2))
    b.shell((6, 10), (-6, -2), (0, 4), b.stone)
    b.fill((7, 9), 0, (-5, -3), "spruce_planks")
    for y in range(3, 7):
        for w in (-4, -3):
            b.set(5, y, w, "stone_bricks")
    b.fill(5, (5, 6), (-6, -2), b.stone)
    b.set(6, 7, -5, stairs("stone_brick", "west", "top"))
    for i, x in enumerate(range(6, 12)):
        for z in range(-7, 0):
            b.set(x, 7 - (i + 1) // 2 if i else 7, z, slab(SLATE, "bottom" if i % 2 == 0 else "top"))
        for z in (-6, -2):
            if x <= 10:
                b.fill(x, (5, 6 - (i + 1) // 2 if i else 6), z, b.stone)
    b.carve((5, 6), (1, 2), -3)
    b.carve(5, (1, 2), -3)
    b.door(5, 1, -3, "east", "yew")
    b.set(5, 0, -3, "stone_bricks")
    b.set(9, 1, -5, "brewing_stand")
    b.set(8, 1, -5, "bookshelf")
    b.set(8, 2, -5, "bookshelf")
    b.set(7, 1, -5, "chest[facing=south]")
    b.set(9, 1, -3, "cauldron")
    b.set(8, 4, -4, "lantern[hanging=true]")
    b.fill((7, 9), 5, (-5, -3), AIR)
    b.fill((7, 10), 5, (-5, -3), "yew_planks")
    b.set(10, 2, -4, "yellow_stained_glass_pane")
    b.set(10, 3, -4, star("z"))
    b.set(10, 2, -3, "blue_stained_glass_pane")
    b.set(10, 3, -3, star("z"))
    # The churchyard.
    b.fill((-1, 1), 0, 11, b.track)
    for x in (4, 5, 7, 8, 10, 11):
        b.put(x, 1, 10, "mossy_cobblestone_wall" if x % 3 else "cobblestone_wall")
    for z in range(1, 11):
        b.put(11, 1, z, "cobblestone_wall" if z % 4 else "mossy_cobblestone_wall")
    for x, z in ((8, 7), (8, 3), (10, 5)):
        b.set(x, 1, z, "mossy_cobblestone_wall" if x == 10 else "chiseled_stone_bricks")
        b.set(x, 1 if x == 10 else 2, z, "stone_brick_slab[type=bottom]") if x != 10 else None
        b.set(x, 1, z + 1, ("poppy", "azure_bluet", "cornflower")[x % 3])
    b.hedge([(-4, 9), (-5, 9), (-8, 9), (-9, 9)], "oak")
    b.lawn((-11, 11), (-13, 11), 0.16)
    return b


# ---- Houses ----

def cottage(seed, hx, z0, z1, lower, tile, jetty=1, up=True, barge="spruce", dormers=(0,), door=0, windows=(-3, 3), flowers="cornflower",
            shutters="willow", rises=(), pattern="left right", low=3, verge=1, cross=None):
    """A house with its ridge along the lane. Stone below, and, with `up`, half-timbered above and wider by `jetty` at front and back."""
    b = Blocks(seed)
    mat = {"stone": b.stone, "rubble": b.rubble, "cob": b.cob}[lower]
    xs, zs = (-hx, hx), (z0, z1)
    b.fill(xs, 0, zs, "cobblestone")
    b.fill((-hx + 1, hx - 1), 0, (z0 + 1, z1 - 1), "spruce_planks")
    b.shell(xs, zs, (1, low), mat, "stone_bricks" if lower != "cob" else log())
    b.fill((-hx + 1, hx - 1), low + 1, (z0 + 1, z1 - 1), "spruce_planks")
    top = low + 1
    if up:
        uz = (z0 - jetty, z1 + jetty)

        def panel(side, t, y):
            if y == top + 1:
                kinds = pattern.split()
                return timber(kinds[(t + (0 if t < 0 else 1)) % len(kinds)] if len(kinds) > 1 else kinds[0])
            return "calcite"
        posts = [(s, t) for s in ("south", "north") for t in range(-hx, hx + 1) if (t + hx) % 3 == 0 and t not in (-hx, hx)]
        posts += [(s, (uz[0] + uz[1]) // 2) for s in ("east", "west")]
        b.frame(xs, uz, (top, top + 3), panel, posts)
        b.fill((-hx + 1, hx - 1), top, (uz[0] + 1, uz[1] - 1), "spruce_planks")
        if jetty:
            # The ends of the joists, and brackets below the overhang.
            for t in range(-hx, hx + 1):
                if (t + hx) % 2 == 0:
                    for face, way in ((uz[1], "north"), (uz[0], "south")):
                        b.put(t, top - 1, face, stairs("yew", way, "top"))
        wall, eaves = top + 3, (uz[0] - 1, uz[1] + 1)
    else:
        uz, wall, eaves = zs, low, (z0 - 1, z1 + 1)
        for x in range(-hx, hx + 1):
            for z in zs:
                b.set(x, low + 1, z, log("x"))
        for z in range(z0, z1 + 1):
            for x in xs:
                b.set(x, low + 1, z, log("z"))
        wall = low + 1

    middle = (uz[0] + uz[1]) / 2

    def gable(s, y):
        if abs(s - middle) < 1 and y > wall + 1 or abs(s - middle) > 4.4:
            return log("y") if abs(s - middle) < 0.6 and (y - wall) % 2 == 0 else "calcite"
        return timber("left" if s < middle else "right") if (y - wall) % 3 == 1 else "calcite"
    ridge = b.roof((-hx - verge, hx + verge), eaves, wall, "x", tile, rises, gable=gable, base=wall + 1, walls=(verge, verge), barge=barge)
    # Dormers in the front of the roof.
    for x0 in dormers:
        face = uz[1]
        b.fill((x0 - 1, x0 + 1), wall + 1, face, timber())
        b.set(x0, wall + 1, face, "glass_pane")
        b.set(x0, wall + 2, face, "calcite")
        b.fill((x0 - 1, x0 + 1), wall, face, log("x"))
        for z in range(face - 3, face + 2):
            for dx in (-2, 2):
                if z >= face - 1:
                    b.set(x0 + dx, wall + 1, z, stairs(tile, "east" if dx < 0 else "west"))
            for dx in (-1, 1):
                if z >= face - 2:
                    b.set(x0 + dx, wall + 2, z, stairs(barge if z == face + 1 else tile, "east" if dx < 0 else "west"))
            b.set(x0, wall + 3, z, slab(barge if z == face + 1 else tile))
            if z == face + 1:
                for dx in (-2, 2):
                    b.set(x0 + dx, wall + 1, z, stairs(barge, "east" if dx < 0 else "west"))
        b.fill((x0 - 1, x0 + 1), (wall + 1, wall + 1), (face - 2, face - 1), AIR)
    front = z1
    b.door(door, 1, front, "north", "yew")
    for x in windows:
        b.window(x, 2, front, "south", shutters=shutters, flowers=flowers)
    for x in (windows[0] + 1, windows[-1] - 1):
        b.window(x, 2, z0, "north", shutters=shutters)
    for s in (-1, 1):
        b.window(hx * s, 2, (z0 + z1) // 2, "east" if s > 0 else "west", shutters=shutters)
    if up:
        for x in windows:
            b.window(x, (top + 2, top + 2), uz[1], "south", shutters=shutters)
            b.window(x, (top + 2, top + 2), uz[0], "north", shutters=shutters)
        for s in (-1, 1):
            b.window(hx * s, top + 2, (uz[0] + uz[1]) // 2 + 2, "east" if s > 0 else "west")
            b.window(hx * s, top + 2, (uz[0] + uz[1]) // 2 - 2, "east" if s > 0 else "west")
        # A ladder between the floors.
        b.fill(hx - 1, (1, top), z0 + 1, "ladder[facing=south]")
    b.set(0 if not door == 0 else 1, low, 0, "lantern[hanging=true]")
    b.set(-1, top + 1 if up else 1, 0, "lantern[hanging=false]") if up else None
    return b, dict(top=top, wall=wall, ridge=ridge, uz=uz, eaves=eaves)


def stack(b, x, zs, ys, top, mat=None, out="stone_brick"):
    """A chimney outside a wall: three wide at its foot, then one."""
    mat = mat or b.rubble
    for z in range(zs - 1, zs + 2):
        b.fill(x, (0, ys), z, mat)
        if z != zs:
            b.set(x, ys + 1, z, stairs(out, "south" if z < zs else "north"))
    b.fill(x, (ys + 1, top), zs, mat)
    b.set(x, top + 1, zs, "chiseled_stone_bricks")
    b.smoke(x, top + 2, zs)


def garden(b, cells, gate=(), kind="willow"):
    for x, z in cells:
        b.put(x, 1, z, kind + ("_fence_gate[facing=south]" if (x, z) in gate else "_fence"))


def weaver():
    """The weaver's cottage: a jettied, half-timbered floor under a steep roof of yew, with a dormer."""
    b, at = cottage(21, 4, -3, 2, "stone", "yew", windows=(-3, 3), rises=(1, 1, 1), flowers="cornflower")
    b.put(-1, 1, -2, "loom[facing=south]")
    b.put(-2, 1, -2, "loom[facing=south]")
    b.put(-3, 1, -2, "chest[facing=south]")
    b.put(-3, 1, 0, "blue_wool")
    b.put(-3, 2, 0, "white_wool")
    b.put(-3, 1, 1, "yellow_wool")
    b.bed(-2, at["top"] + 1, 0, "west", "blue")
    b.bed(-2, at["top"] + 1, 2, "west", "white")
    stack(b, 5, -1, 4, at["ridge"] + 1)
    b.fill(0, 0, (3, 6), b.track)
    b.fill((-1, 1), 0, 3, "cobblestone")
    # Cloth that dries on a line, and a garden in front.
    garden(b, [(x, 5) for x in (-6, -5, -4, -3, -2, -1, 1, 2, 3, 4, 5, 6)] + [(-6, z) for z in range(-3, 5)] + [(0, 5)], ((0, 5),))
    for x, plant in ((-5, "white_tulip"), (-4, "cornflower"), (-3, "allium"), (-2, "cornflower"), (2, "oxeye_daisy"), (3, "allium"), (4, "cornflower")):
        b.put(x, 1, 4, plant)
    b.lawn((-6, 6), (-6, 6))
    return b


def hearth():
    """The hearth cottage: a tall slate roof over field stones, a great chimney, and a porch with a bench."""
    b, at = cottage(33, 4, -3, 3, "rubble", SLATE, up=False, dormers=(), door=1, windows=(-2, 3), rises=(1, 2, 1), flowers="poppy", shutters="yew", barge=SLATE)
    # A loft with a window in each end.
    top, ridge = at["top"], at["ridge"]
    for s in (-1, 1):
        b.window(4 * s, (top + 2, top + 3), 0, "east" if s > 0 else "west", shutters="yew")
    b.fill(3, (1, top + 1), 1, "ladder[facing=west]")
    b.bed(-1, 1, -2, "west", "yellow")
    b.bed(0, top + 1, 0, "west", "white")
    b.put(-3, 1, 2, "smoker[facing=north]")
    b.put(-3, 1, 0, "chest[facing=east]")
    b.put(3, 1, 2, "crafting_table")
    b.put(2, 1, -2, "potted_poppy")
    stack(b, -5, 0, ridge - 1, ridge + 1)
    # The porch.
    b.fill((-1, 3), 0, (4, 5), "cobblestone")
    b.carve((-1, 3), (1, 3), (4, 5))
    b.window(3, 2, 3, "south")
    b.window(-2, 2, 3, "south", shutters=None, flowers="poppy")
    for x in (-1, 3):
        b.fill(x, (1, 3), 5, log("y", "stripped_yew_log"))
    b.fill((-1, 3), 4, 5, log("x", "stripped_yew_log"))
    for z in (4, 5, 6):
        b.set(1, 6, z, slab("spruce"))
        for s in (-1, 1):
            b.set(1 + s, 5, z, stairs("spruce", "east" if s < 0 else "west"))
            b.set(1 + 2 * s, 4, z, stairs("spruce", "east" if s < 0 else "west"))
    b.set(1, 5, 5, timber())
    b.set(1, 5, 4, "spruce_planks")
    b.fill((0, 2), 4, 5, log("x", "stripped_yew_log"))
    b.set(1, 3, 5, "lantern[hanging=true]")
    b.set(3, 1, 4, stairs("spruce", "east"))
    b.set(-1, 1, 4, "barrel[facing=up]")
    b.set(-1, 2, 4, "potted_oxeye_daisy")
    b.fill(1, 0, 6, b.track)
    # Firewood along the wall, and a vegetable patch.
    b.fill((-4, -3), 1, 4, "oak_log[axis=z]")
    b.set(-4, 2, 4, "oak_log[axis=z]")
    for x in range(-4, 4):
        b.set(x, 0, -5, "farmland[moisture=7]")
        b.set(x, 1, -5, "carrots[age=7]" if x % 2 else "beetroots[age=3]")
    garden(b, [(x, -6) for x in range(-5, 5)] + [(4, -5), (-5, -5)], kind="willow")
    b.lawn((-6, 6), (-6, 6))
    return b


def merchant():
    """The merchant's house: an open shop below, two jettied floors' worth of timber above, and a cross gable."""
    b, at = cottage(47, 5, -4, 2, "stone", SLATE, windows=(-4, 4), door=-2, dormers=(), rises=(1, 1, 1, 1), pattern="cross", flowers="oxeye_daisy", shutters="yew")
    top, wall = at["top"], at["wall"]
    face = at["uz"][1]
    # The cross gable: five wide, with a window of three.
    for x in range(-2, 3):
        for y in range(wall, wall + 4 - abs(x)):
            b.set(x, y, face, log("x") if y == wall else timber("left" if x < 0 else "right") if x and y == wall + 1 and abs(x) == 2 else "calcite")
    for x in (-1, 0, 1):
        b.set(x, wall + 1, face, "glass_pane")
        b.set(x, wall + 2, face, timber() if x else "glass_pane")
    b.set(0, wall + 3, face, timber())
    for z in range(face - 4, face + 2):
        kind = "spruce" if z == face + 1 else SLATE
        for k, dx in enumerate((3, 2, 1)):
            if z >= face - k - 1:
                for s in (-1, 1):
                    b.set(dx * s, wall + k + 1, z, stairs(kind, "west" if s > 0 else "east"))
        b.set(0, wall + 4, z, slab(kind))
        if z < face:
            b.fill((-2, 2), wall + 1, z, AIR)
            b.fill((-1, 1), wall + 2, z, AIR)
    b.set(0, wall + 4, face + 1, slab("spruce"))
    # The shop: a wide window with a counter below an awning.
    for x in (1, 2, 3):
        b.carve(x, (1, 3), 2)
        b.set(x, 1, 2, "barrel[facing=south]")
        b.set(x, 2, 2, AIR)
        b.set(x, 3, 2, stairs("yew", "west" if x == 1 else "east", "top") if x != 2 else slab("yew", "top"))
    b.carve((3, 5), (1, 2), 3)
    b.set(4, 2, 2, b.stone)
    b.set(1, 2, 2, "potted_cornflower")
    b.set(3, 2, 2, "cake")
    for x in range(0, 5):
        b.set(x, 3, 3, ("blue" if x % 2 else "white") + "_wool")
    b.set(2, 1, 0, "cartography_table")
    b.put(4, 1, -1, "barrel[facing=up]")
    b.put(4, 1, 0, "chest[facing=west]")
    b.put(-4, 1, -2, "bookshelf")
    b.put(-4, 2, -2, "bookshelf")
    b.put(-4, 1, -1, "lectern[facing=east]")
    b.bed(-2, top + 1, -2, "west", "blue")
    b.bed(-2, top + 1, 0, "west", "yellow")
    # A sign of the trade: a gilded star on a bracket.
    stack(b, -6, -2, 4, at["ridge"] + 1)
    b.fill((-3, -1), 0, 3, "polished_andesite")
    b.fill(-2, 0, (4, 6), b.track)
    b.set(5, 1, 4, "barrel[facing=up]")
    b.set(6, 1, 3, "hay_block[axis=y]")
    b.set(6, 1, 4, "composter[level=8]")
    b.hedge([(-6, 4), (-5, 4), (-4, 5), (-6, 5)])
    b.lawn((-7, 7), (-6, 6))
    return b


def cob():
    """The low cottage: walls of cob on a foot of field stones, below a thick thatch."""
    b = Blocks(64)
    b.fill((-4, 3), 0, (-3, 2), "cobblestone")
    b.fill((-3, 2), 0, (-2, 1), "spruce_planks")
    b.shell((-4, 3), (-3, 2), (1, 3), b.cob)
    for x in range(-4, 4):
        for z in range(-3, 3):
            if x in (-4, 3) or z in (-3, 2):
                b.set(x, 1, z, b.rubble)
    for x in (-4, 3):
        for z in (-3, 2):
            b.fill(x, (1, 3), z, log("y", "stripped_yew_log"))
    top = 4
    for s, z in enumerate(range(-4, 4)):
        k = min(s, 7 - s)
        for x in range(-5, 5):
            b.set(x, top - 1 + k, z, "hay_block[axis=x]")
            if k and x not in (-5, 4):
                b.put(x, top - 2 + k, z, "hay_block[axis=x]")
        if k:
            for x in (-4, 3):
                b.fill(x, (4, top - 2 + k), z, lambda x, y, z: timber("cross") if y == 4 and z in (-1, 0) else "calcite")
    for x in range(-5, 5):
        # The ridge, tied down with rods.
        for z in (-1, 0):
            b.set(x, top + 3, z, slab("spruce"))
    b.fill((-3, 2), 4, (-2, 1), AIR)
    b.fill((-3, 2), 5, (-1, 0), AIR)
    b.door(0, 1, 2, "north", "yew")
    b.window(-2, 2, 2, "south", shutters="willow", flowers="oxeye_daisy")
    b.window(2, 2, 2, "south", flowers="poppy")
    b.window(-1, 2, -3, "north", shutters="willow")
    b.window(3, 2, 0, "east", shutters="willow")
    b.bed(-2, 1, -2, "west", "white")
    b.set(2, 1, -2, "chest[facing=west]")
    b.set(2, 1, -1, "crafting_table")
    b.set(-3, 1, 1, "bookshelf")
    b.set(1, 1, -2, "lantern[hanging=false]")
    stack(b, -5, 0, 2, 8, out="cobblestone")
    b.fill((-1, 1), 0, 3, "cobblestone")
    b.fill(0, 0, (4, 5), b.track)
    garden(b, [(x, 5) for x in range(-5, 6)] + [(5, z) for z in range(-4, 5)] + [(-5, 4), (-5, 3)], ((0, 5),))
    for x in (-4, -3, -2, -1, 1, 2, 3, 4):
        b.put(x, 1, 4, ("poppy", "oxeye_daisy", "dandelion", "azure_bluet")[x % 4])
    b.set(4, 1, 2, "composter[level=5]")
    # Hives beside the flowers.
    b.set(4, 1, 0, "hay_block[axis=y]")
    b.lawn((-5, 5), (-5, 5), 0.3)
    return b


def drover():
    """The drover's house: rubble below and timber above without an overhang, a roof of yew, and an outer stair."""
    b, at = cottage(58, 4, -4, 2, "rubble", "yew", jetty=0, windows=(-3, 3), dormers=(-2, 2), pattern="right left", flowers="red_tulip", shutters="willow", barge="dark_oak")
    top = at["top"]
    b.bed(-2, top + 1, -2, "west", "yellow")
    b.bed(-2, 1, -3, "west", "white")
    b.put(-3, 1, 0, "chest[facing=east]")
    b.put(-3, 1, 1, "fletching_table")
    b.put(3, 1, 0, "crafting_table")
    stack(b, 5, -1, 4, at["ridge"] + 1)
    # A lean-to for wood and hay.
    for z in range(-3, 2):
        b.set(-5, 3, z, slab("yew", "top"))
        b.set(-6, 3, z, slab("yew"))
    for z in (-3, 1):
        b.fill(-6, (1, 2), z, "yew_fence")
    b.fill(-5, (1, 2), (-2, -1), "oak_log[axis=x]")
    b.set(-5, 1, 0, "hay_block[axis=z]")
    b.fill((-1, 1), 0, 3, "cobblestone")
    b.fill(0, 0, (4, 6), b.track)
    b.hedge([(x, 5) for x in (-6, -5, -4, -3, -2, 2, 3, 4, 5, 6)])
    b.lawn((-6, 6), (-6, 6))
    return b


# ---- Work ----

def forge():
    """The forge: an open court under a gable of timber, a hearth with a tall stack, and the smith's rooms beside it."""
    b = Blocks(77)
    # The smith's rooms: x -7..-1, z -4..3, with a jettied floor.
    b.fill((-7, 6), 0, (-4, 4), b.paving)
    b.shell((-6, 0), (-4, 2), (1, 3), b.stone, "stone_bricks")
    b.fill((-5, -1), 0, (-3, 1), "spruce_planks")

    def panel(side, t, y):
        return timber("left" if t % 2 else "right") if y == 5 else "calcite"
    b.frame((-6, 0), (-4, 3), (4, 7), panel, [("south", -3), ("north", -3), ("west", -1), ("east", -1)])
    b.fill((-5, -1), 4, (-3, 2), "spruce_planks")
    for x in range(-6, 1, 2):
        b.set(x, 3, 3, stairs("yew", "north", "top"))

    def gable(s, y):
        return "glass_pane" if s == -3 and y == 9 else timber("cross") if y == 8 else timber("left" if s < -3 else "right") if y == 9 else "calcite"
    b.roof((-5, 4), (-7, 1), 7, "z", SLATE, gable=gable, base=8, walls=(1, 1), barge="spruce")
    b.door(-3, 1, 2, "north")
    b.window(-5, 2, 2, "south", shutters=None, flowers="oxeye_daisy")
    b.window(-1, 2, 2, "south", shutters=None, flowers="poppy")
    b.window(-6, 2, -1, "west", shutters="yew")
    for x in (-5, -4, -2, -1):
        b.window(x, 6, 3, "south")
    b.window(-6, 6, 1, "west")
    b.window(-2, 6, -4, "north")
    b.fill(-1, (1, 4), -3, "ladder[facing=south]")
    b.bed(-4, 5, -2, "west", "blue")
    b.set(-5, 1, -3, "chest[facing=south]")
    b.set(-5, 1, 0, "barrel[facing=up]")
    b.set(-3, 3, -1, "lantern[hanging=true]")
    b.set(-2, 5, 1, "lantern[hanging=false]")
    # The court: x 1..6. Posts with braces, and a roof whose gable is open timber.
    for x, z in ((6, 4), (6, 0), (6, -4), (1, 4)):
        b.set(x, 1, z, "stone_bricks")
        b.fill(x, (2, 4), z, log())
    b.fill(1, 4, (-4, 3), log("z"))
    b.fill(6, 4, (-3, 3), log("z"))
    for z in (4, 0):
        b.fill((2, 5), 4, z, log("x"))
        b.put(2, 3, z, stairs("yew", "west", "top"))
        b.set(5, 3, z, stairs("yew", "east", "top"))
    b.set(6, 3, 1, stairs("yew", "north", "top"))
    b.set(6, 3, -1, stairs("yew", "south", "top"))
    b.set(6, 3, 3, stairs("yew", "south", "top"))
    for z in range(-5, 6):
        tile = "spruce" if z in (-5, 5) else "yew"
        b.set(7, 4, z, stairs(tile, "west"))
        b.set(6, 5, z, stairs(tile, "west"))
        b.set(5, 6, z, stairs(tile, "west"))
        b.set(4, 7, z, slab(tile))
        b.set(3, 7, z, slab(tile))
        b.set(4, 6, z, full(tile))
        b.set(3, 6, z, full(tile))
        b.set(2, 6, z, stairs(tile, "east"))
        b.set(1, 5, z, stairs(tile, "east"))
    b.set(2, 5, 4, timber("right"))
    b.set(5, 5, 4, timber("left"))
    b.fill((3, 4), 5, 4, timber("cross"))
    # The hearth and its stack at the back.
    b.fill((1, 6), (1, 3), -4, b.stone)
    b.fill((2, 5), (0, 5), (-6, -5), b.stone)
    b.fill((2, 5), (1, 3), -4, "stone_bricks")
    b.carve((3, 4), (1, 2), (-5, -4))
    b.fill((3, 4), 1, -5, "magma_block")
    for x in (3, 4):
        b.set(x, 1, -4, "campfire[facing=south,lit=true]")
    b.set(2, 3, -4, "chiseled_stone_bricks")
    b.set(5, 3, -4, "chiseled_stone_bricks")
    b.set(2, 1, -4, "blast_furnace[facing=south,lit=true]")
    b.set(5, 1, -4, "blast_furnace[facing=south,lit=true]")
    for x in range(2, 6):
        b.set(x, 3, -3, stairs("stone_brick", "north", "top"))
        b.set(x, 6, -6, stairs("stone_brick", "south"))
    b.fill((2, 5), (4, 5), -4, b.stone)
    b.fill((3, 4), (6, 11), (-6, -5), b.stone)
    for x in (3, 4):
        for z in (-6, -5):
            b.set(x, 12, z, TRIM)
            b.set(x, 13, z, "campfire[facing=south,lit=true]")
    for x, z, way in ((2, -6, "west"), (2, -5, "west"), (5, -6, "east"), (5, -5, "east"), (3, -4, "south"), (4, -4, "south")):
        b.set(x, 13, z, "iron_trapdoor[facing=%s,half=bottom,open=true]" % way)
    # The work.
    b.set(4, 1, 1, "anvil[facing=east]")
    b.set(2, 1, -1, "grindstone[face=floor,facing=south]")
    b.set(5, 1, -2, "smithing_table")
    b.set(5, 1, 3, "water_cauldron[level=3]")
    b.set(6, 1, 2, "barrel[facing=up]")
    b.set(6, 1, 3, "coal_block")
    b.set(6, 1, -2, "barrel[facing=up]")
    b.set(6, 2, -2, "barrel[facing=west]")
    b.set(6, 1, -3, "chest[facing=west]")
    b.lantern(3, 5, 2, 0, HUNG)
    b.set(3, 5, 2, "iron_chain[axis=y]")
    b.set(3, 4, 2, HUNG)
    # Before it: a brazier on a stone, and stacks of iron and coal.
    b.fill((-7, 7), 0, 5, b.paving)
    b.set(-4, 0, 6, "dirt_path")
    b.set(7, 1, 1, "oak_log[axis=z]")
    b.set(7, 1, 0, "oak_log[axis=z]")
    b.set(7, 2, 0, "oak_log[axis=z]")
    b.set(7, 1, -1, "oak_log[axis=z]")
    b.set(-7, 1, 0, "hay_block[axis=z]")
    b.set(-7, 1, 1, "barrel[facing=up]")
    b.lawn((-7, 7), (-6, 6))
    return b


def granary():
    """The granary on its stone feet, with a hoist, beside a fenced garden."""
    b = Blocks(90)
    # Stone feet with caps, and open ground below the floor. z is towards the lane.
    # The garden lies on the side, x -6..0 before turning.
    x0, x1, z0, z1 = 0, 6, -5, 3
    for x in (0, 3, 6):
        for z in (-5, -1, 3):
            b.set(x, 1, z, "stone_brick_wall")
            b.set(x, 2, z, "polished_andesite")
    b.fill((x0, x1), 3, (z0, z1), "spruce_planks")
    b.frame((x0, x1), (z0, z1), (3, 7), lambda side, t, y: timber("cross") if y == 4 else "yew_planks" if y == 5 else timber("left" if t % 2 else "right"),
            [("north", 3), ("east", -1), ("west", -1)])
    b.roof((z0 - 1, z1 + 2), (x0 - 1, x1 + 1), 7, "z", "yew", (1, 1, 2), gable=lambda s, y: "calcite" if y > 10 else timber("left" if s < 3 else "right"), base=8,
           walls=(1, 2), barge="spruce")
    # The hatch, with a beam to hoist from, and a stair up to the door.
    b.carve((2, 4), (4, 6), z1)
    b.set(2, 5, z1, "yew_planks")
    for x in (2, 4):
        b.fill(x, (4, 6), z1, log())
    b.door(3, 4, z1, "north", "yew")
    b.set(3, 6, z1, log("x"))
    b.set(3, 8, z1, AIR)
    b.set(3, 9, z1, AIR)
    b.set(3, 10, z1 + 1, log("z"))
    b.set(3, 10, z1, log("z"))
    b.lantern(3, 9, z1 + 1, 1)
    b.fill((1, 5), 3, z1 + 1, slab("spruce", "top"))
    for i, x in enumerate((0, -1, -2)):
        b.set(x, 3 - i, z1 + 1, stairs("spruce", "east"))
        if i < 2:
            b.fill(x, (1, 2 - i), z1 + 1, "spruce_planks")
    b.set(5, 4, z1 + 1, "yew_fence")
    for x in (3, 5):
        b.fill(x, (1, 2), z1 + 1, "yew_fence")
    # What is stored in it, and below it.
    b.fill((1, 5), 4, -4, "hay_block[axis=x]")
    b.fill((1, 2), 5, -4, "hay_block[axis=x]")
    b.fill(1, 4, (-3, -2), "barrel[facing=up]")
    b.set(5, 4, -3, "chest[facing=west]")
    b.fill((1, 5), 7, -1, log("x"))
    b.set(3, 6, -1, "lantern[hanging=true]")
    b.fill((4, 5), 1, (-4, -3), "hay_block[axis=x]")
    b.set(5, 2, -4, "hay_block[axis=z]")
    b.set(1, 1, 1, "barrel[facing=up]")
    b.set(2, 1, 1, "barrel[facing=up]")
    # The garden: beds between paths, a scarecrow, water.
    for x in range(-5, -1):
        for z in range(-6, 3):
            if z == -2:
                b.set(x, 0, z, "dirt_path")
            elif x == -4 and z in (-4, 0):
                b.set(x, 0, z, "water")
            else:
                b.set(x, 0, z, "farmland[moisture=7]")
                b.set(x, 1, z, "wheat[age=%d]" % b.r.choice((6, 7, 7)) if z < -2 else "carrots[age=7]" if x < -3 else "potatoes[age=7]")
    b.set(-3, 0, -4, "farmland[moisture=7]")
    b.set(-3, 0, 0, "coarse_dirt")
    b.set(-3, 1, 0, "willow_fence")
    b.set(-3, 2, 0, "hay_block[axis=y]")
    b.set(-3, 3, 0, "carved_pumpkin[facing=south]")
    edge = [(x, 3) for x in range(-6, -2)] + [(-6, z) for z in range(-7, 3)] + [(x, -7) for x in range(-5, 0)] + [(-1, z) for z in range(-6, 4)]
    garden(b, edge)
    b.set(-1, 1, -2, "willow_fence_gate[facing=east]")
    b.set(-1, 1, 3, "willow_fence")
    b.set(6, 1, 5, "composter[level=8]")
    b.fill((-2, 0), 0, (5, 8), b.track)
    b.lawn((-6, 6), (-8, 8))
    return b


BUILDINGS = {"square": market, "church": church, "smithy": forge, "hall": merchant, "house1": weaver, "house2": hearth, "house3": cob, "farm": granary,
             "house4": drover}
