"""Direction M: vanilla's village houses in the materials of Misthalin, between a square, a church and a smithy that are reworked.

The three keep what one knows vanilla's by: water in the middle of the square, a church that begins with its tower, and a smithy with an open
front, a trough of lava and a chimney. Fronts look south; see common.py.
"""
from common import AIR, HUNG, LANTERN, ROD, Blocks, full, log, slab, stairs, star, timber
from custom import SLATE, TRIM, garden, plaza, stall
from vanilla import house


# ---- Square ----

def fountain():
    """The fountain, now below a roof of slate on four posts, with the bell above its water."""
    b = Blocks(12)
    plaza(b, b.paving)
    for x in range(-3, 4):
        for z in range(-3, 4):
            far = max(abs(x), abs(z))
            if far == 3:
                b.set(x, 0, z, "polished_andesite")
            elif far == 2:
                b.set(x, 1, z, TRIM if min(abs(x), abs(z)) == 2 else "stone_bricks")
            else:
                b.set(x, 0, z, "stone_bricks")
                b.set(x, 1, z, "water")
    b.fill(0, (1, 2), 0, "chiseled_stone_bricks")
    b.set(0, 3, 0, "stone_brick_wall")
    for s in (-1, 1):
        for t in (-1, 0, 1):
            b.set(t, 2, 2 * s, slab("stone_brick"))
            b.set(2 * s, 2, t, slab("stone_brick"))
    for x in (-2, 2):
        for z in (-2, 2):
            b.fill(x, (2, 4), z, "stripped_yew_log[axis=y]")
            b.set(x, 5, z, "yew_log[axis=x]")
    for s in (-1, 1):
        for t in (-1, 0, 1):
            b.set(t, 5, 2 * s, log("x"))
            b.set(2 * s, 5, t, log("z"))
        for t in (-1, 1):
            b.set(t, 4, 2 * s, stairs("yew", "west" if t < 0 else "east", "top"))
            b.set(2 * s, 4, t, stairs("yew", "north" if t < 0 else "south", "top"))
    b.fill((-1, 1), 5, 0, log("x"))
    b.set(0, 4, 0, "bell[attachment=ceiling,facing=north]")
    # A tent of slate: each course one block further in, then a steep point.
    for r, y in ((3, 6), (2, 7), (1, 8)):
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if max(abs(x), abs(z)) == r:
                    way = "south" if z == -r else "north" if z == r else "east" if x == -r else "west"
                    b.set(x, y, z, stairs(SLATE, way))
                elif y < 8:
                    b.set(x, y, z, "yew_planks" if y == 6 else "deepslate_tiles")
    b.fill(0, (8, 9), 0, "deepslate_tiles")
    b.set(0, 10, 0, "deepslate_tile_wall")
    b.set(0, 11, 0, ROD)
    for x in (-3, 3):
        for z in (-3, 3):
            b.set(x, 5, z, HUNG)
    for x, z in ((-2, 3), (2, 3), (-2, -3), (2, -3)):
        b.set(x, 1, z, "potted_cornflower" if x < 0 else "potted_oxeye_daisy")
    stall(b, -5, -6, "south", "blue", ("pumpkin", "barrel[facing=up]", "potted_cornflower"))
    stall(b, 5, 7, "north", "yellow", ("potted_red_tulip", "melon", "composter[level=8]"))
    b.set(7, 1, 5, "hay_block[axis=x]")
    b.set(-7, 1, -4, "barrel[facing=up]")
    for x in range(-7, -4):
        for z in range(5, 8):
            b.set(x, 1, z, "stone_brick_slab[type=bottom]")
    b.set(-6, 1, 6, "grass_block")
    b.tree(-6, 6, 5)
    # A pair of benches and a bed of flowers in the last corner.
    for x in (5, 6, 7):
        b.set(x, 1, -7, stairs("spruce", "north"))
    b.lawn((-9, 9), (-9, 9), 0.2)
    return b


# ---- Church ----

def temple():
    """Vanilla's stone temple, grown up: the tower over its door, a bay on each side of that, and the nave behind."""
    b = Blocks(6)
    panes = ("blue_stained_glass_pane", "yellow_stained_glass_pane", "white_stained_glass_pane")
    # The nave: x -4..4, z -9..5, with buttresses between the windows.
    b.fill((-4, 4), 0, (-9, 6), "stone_bricks")
    b.shell((-4, 4), (-9, 5), (1, 7), b.stone)
    for s in (-1, 1):
        for z in (-9, -6, -3, 0, 3):
            b.fill(5 * s, (0, 4), z, b.stone)
            b.set(5 * s, 5, z, stairs("stone_brick", "west" if s > 0 else "east"))
        for z in range(-9, 6):
            b.set(4 * s, 6, z, TRIM)
            b.put(5 * s, 6, z, stairs("stone_brick", "west" if s > 0 else "east", "top"))
        for z in (-8, -5, -2, 1):
            for w in (z, z + 1):
                for y in (3, 4):
                    b.set(4 * s, y, w, panes[(y + w) % 3])
                b.set(4 * s, 5, w, star("z"))
                b.set(5 * s, 2, w, slab("stone_brick", "top"))
    b.roof((-10, 5), (-5, 5), 7, "z", SLATE, (1, 1, 2, 1, 2), lining="yew", gable=lambda s, y: b.stone(s, y, -9), base=7, walls=(1, 0), barge="stone_brick")
    for z in range(-9, 5):
        if z % 2:
            b.set(0, 15, z, "deepslate_tile_wall")
    # Inside: posts, beams, pews on both sides of a runner.
    for x in range(-3, 4):
        for z in range(-8, 6):
            b.set(x, 0, z, "polished_andesite" if (x + z) % 2 else "stone_bricks")
    b.fill((-1, 1), 1, (-3, 5), "blue_carpet")
    for z in (-6, -3, 0, 3):
        for s in (-1, 1):
            b.set(3 * s, 5, z, stairs("yew", "east" if s > 0 else "west", "top"))
            b.set(3 * s, 6, z, "stripped_yew_log[axis=y]")
            b.set(3 * s, 7, z, log("x"))
            b.set(2 * s, 7, z, stairs("yew", "east" if s > 0 else "west", "top"))
        b.fill((-3, 3), 8, z, log("x"))
        b.fill(0, (9, 12), z, log())
    b.chandelier(0, 7, 3, 0)
    b.chandelier(0, 7, -3, 0)
    for z in (2, 0, -2):
        for s in (-1, 1):
            for x in (2, 3):
                b.put(s * x, 1, z, stairs("yew", "south"))
    # The altar, on a dais with a step all around it.
    for x in range(-3, 4):
        b.set(x, 1, -4, stairs("smooth_quartz", "north"))
        for z in range(-8, -4):
            b.set(x, 1, z, "smooth_quartz")
    b.set(0, 2, -7, "wildycraft:prayer_altar[facing=south]")
    for s in (-1, 1):
        b.set(s, 2, -7, "white_candle[candles=3,lit=false]")
        b.set(2 * s, 2, -8, "quartz_pillar[axis=y]")
        b.set(3 * s, 2, -7, "quartz_pillar[axis=y]")
        b.set(3 * s, 3, -7, LANTERN)
        b.fill(2 * s, (3, 5), -8, "quartz_pillar[axis=y]")
        b.banner(3 * s, 4, -8, "south")
        b.set(3 * s, 2, -8, "potted_oxeye_daisy")
    b.fill((-2, 2), 6, -8, slab("smooth_quartz"))
    b.set(0, 2, -8, "gold_block")
    for s in (-1, 1):
        b.set(s, 2, -8, "chiseled_quartz_block")
    for x in (-1, 0, 1):
        b.set(x, 3, -8, slab("smooth_quartz"))
        for y in (4, 5):
            b.set(x, y, -9, panes[(x + y) % 3])
        b.set(x, 6 if x else 7, -9, star("x"))
    b.set(0, 6, -9, star("x"))
    b.set(0, 6, -8, AIR)
    b.fill((-1, 1), 6, -8, AIR)
    # The tower: x -3..3, z 6..12.
    b.shell((-3, 3), (6, 12), (0, 17), b.stone)
    b.fill((-3, 3), 0, (6, 12), "stone_bricks")
    b.carve((-1, 1), (1, 4), (5, 6))
    for z in (5, 6):
        for s in (-1, 1):
            b.set(s, 4, z, stairs("stone_brick", "west" if s < 0 else "east", "top"))
    b.fill((-1, 1), 1, (6, 11), "blue_carpet")
    for y in (7, 12):
        b.fill((-3, 3), y, 12, TRIM)
        for x in (-3, 3):
            b.fill(x, y, (6, 12), TRIM)
        b.fill((-3, 3), y, 6, TRIM)
    # Buttresses at its corners, which it needs to look as heavy as it is.
    for s in (-1, 1):
        b.fill(4 * s, (0, 8), 12, b.stone)
        b.set(4 * s, 9, 12, stairs("stone_brick", "west" if s > 0 else "east"))
        # The bays, as vanilla's temple has them, with a roof of slate.
        for z in range(7, 11):
            for y in range(0, 5):
                b.set(5 * s, y, z, b.stone)
            b.set(5 * s, 5, z, stairs(SLATE, "west" if s > 0 else "east"))
            b.set(4 * s, 6, z, stairs(SLATE, "west" if s > 0 else "east"))
            b.set(4 * s, 5, z, "stone_bricks")
        for z in (7, 10):
            b.fill(4 * s, (0, 4), z, b.stone)
        b.fill(4 * s, 0, (7, 10), "stone_bricks")
        b.fill(3 * s, (1, 3), (8, 9), AIR)
        for z in (8, 9):
            b.set(5 * s, 2, z, panes[z % 3])
            b.set(5 * s, 3, z, star("z"))
    # The cleric's place in one bay, a chest in the other.
    b.set(4, 1, 8, "brewing_stand")
    b.set(4, 1, 9, "cauldron")
    b.set(-4, 1, 8, "chest[facing=east]")
    b.set(-4, 1, 9, "bookshelf")
    for s in (-1, 1):
        b.set(4 * s, 4, 8, HUNG)
        b.set(4 * s, 4, 9, "stone_bricks")
    # The door below a pointed hood, and a star above it.
    b.set(0, 3, 12, "polished_diorite")
    b.door(0, 1, 12, "north", "yew")
    for s in (-1, 1):
        b.fill(s, (1, 3), 12, "stone_bricks")
        b.fill(2 * s, (1, 3), 13 - 1, "stone_bricks")
        b.set(s, 4, 12, "stone_bricks")
    b.set(0, 4, 12, "stone_bricks")
    b.fill((-1, 1), 9, 12, star("x"))
    b.fill((-1, 1), 10, 12, star("x"))
    for s in (-1, 1):
        for z in (8, 9, 10):
            b.set(3 * s, 9, z, star("z"))
    for x in (-1, 0, 1):
        b.set(x, 8, 12, "stone_bricks")
    b.set(0, 5, 12, star("x"))
    for s in (-1, 1):
        b.set(s, 3, 13, HUNG)
        b.banner(2 * s, 6, 13, "south")
    for x in (-1, 0, 1):
        b.set(x, 4, 13, stairs(SLATE, "north"))
    b.fill((-1, 1), 0, 13, b.paving)
    # The belfry: an opening of three to every side.
    b.fill((-2, 2), 13, (7, 11), "yew_planks")
    for t in (-1, 0, 1):
        for x, z, along in ((t, 12, True), (t, 6, True), (-3, 9 + t, False), (3, 9 + t, False)):
            b.carve(x, (14, 16), z)
            b.set(x, 14, z, "stone_brick_wall")
            b.set(x, 16, z, stairs("stone_brick", ("east" if t > 0 else "west") if along else ("south" if t > 0 else "north"), "top") if t else TRIM)
    b.fill((-2, 2), 17, (7, 11), "yew_planks")
    b.set(0, 16, 9, "bell[attachment=ceiling,facing=north]")
    b.fill(2, (1, 13), 7, "ladder[facing=south]")
    # Its roof in steps: battlements, then two courses of slate, then a point.
    b.fill((-2, 2), 18, (7, 11), "deepslate_tiles")
    for x in range(-4, 5):
        for z in range(5, 14):
            far = max(abs(x), abs(z - 9))
            way = "south" if z == 5 else "north" if z == 13 else "east" if x == -4 else "west"
            if far == 4 and z <= 13:
                if z < 13:
                    b.put(x, 17, z, stairs("stone_brick", way, "top"))
            if far == 3:
                b.set(x, 18, z, "stone_bricks")
                b.set(x, 19, z, "stone_brick_wall" if abs(x) == 3 and abs(z - 9) == 3 else slab("stone_brick"))
    for x in (-3, 3):
        for z in (6, 12):
            b.set(x, 19, z, "chiseled_stone_bricks")
            b.set(x, 20, z, "stone_brick_wall")
    y = 19
    for r, high in ((2, 2), (1, 3)):
        for i in range(high):
            for x in range(-r, r + 1):
                for z in range(-r, r + 1):
                    if max(abs(x), abs(z)) == r and i == high - 1:
                        way = "south" if z == -r else "north" if z == r else "east" if x == -r else "west"
                        b.set(x, y, 9 + z, stairs(SLATE, way))
                    else:
                        b.set(x, y, 9 + z, full(SLATE))
            y += 1
    b.set(0, y, 9, full(SLATE))
    b.set(0, y + 1, 9, "deepslate_tile_wall")
    b.set(0, y + 2, 9, ROD)
    b.lantern(0, 12, 9, 6)
    # The churchyard.
    for z in range(-8, 6):
        if z % 3:
            for s in (-1, 1):
                b.put(8 * s, 1, z, "mossy_cobblestone_wall" if (z + s) % 4 else "cobblestone_wall")
    for x, z in ((7, 2), (7, -2), (-7, 0)):
        b.set(x, 1, z, "chiseled_stone_bricks")
        b.set(x, 2, z, slab("stone_brick"))
        b.set(x, 1, z + 1, ("poppy", "azure_bluet", "cornflower")[z % 3])
    b.hedge([(s * x, 12) for s in (-1, 1) for x in (6, 7, 9, 10)])
    b.lawn((-11, 11), (-13, 12), 0.16)
    return b


# ---- Smithy ----

def smithy():
    """The weaponsmith's: a workshop below one great roof whose front is open, with a trough of lava and a chimney."""
    b = Blocks(78)
    b.fill((-6, 6), 0, (-5, 5), b.paving)
    b.shell((-5, 5), (-5, -1), (1, 4), b.stone, "stone_bricks")
    b.fill((-4, 4), 0, (-4, -2), "spruce_planks")
    # The open front: posts on stones, a beam, and braces.
    for x in (-5, -1, 5):
        b.set(x, 1, 4, "stone_bricks")
        b.fill(x, (2, 3), 4, log())
    b.fill((-5, 5), 4, 4, log("x"))
    for x in (-5, 5):
        b.fill(x, 4, (0, 3), log("z"))
    for x, way in ((-4, "west"), (-2, "east"), (0, "west"), (4, "east")):
        b.set(x, 3, 4, stairs("yew", way, "top"))

    def gable(s, y):
        return timber() if y == 5 else timber("left" if s < -0.5 else "right") if y == 6 else "willow_planks"
    b.roof((-6, 6), (-6, 5), 4, "x", "yew", gable=gable, base=5, walls=(1, 1), barge="spruce")
    b.fill((-4, 4), 5, (-4, -1), "spruce_planks")
    b.fill((-4, 4), 5, -1, log("x"))
    # The workshop.
    b.door(-3, 1, -1, "north")
    b.window(-1, 2, -1, "south", shutters="willow")
    b.window(-3, 2, -5, "north", shutters="willow")
    b.window(-5, 2, -3, "west", shutters="willow")
    b.set(-4, 1, -4, "chest[facing=south]")
    b.set(-2, 1, -4, "crafting_table")
    b.set(-1, 1, -4, "barrel[facing=up]")
    b.set(0, 1, -4, "bookshelf")
    b.set(-2, 4, -3, HUNG)
    # The forge on the right: a hood over the lava, two furnaces, and the chimney that goes up through the roof.
    b.fill((1, 5), (1, 4), (-4, 0), b.stone)
    b.fill((2, 4), 1, (0, 1), "stone_bricks")
    b.fill((2, 4), 1, 0, "lava")
    b.set(1, 1, 0, "stone_bricks")
    b.set(5, 1, 0, "stone_bricks")
    b.set(1, 1, 1, "stone_bricks")
    b.set(5, 1, 1, "stone_bricks")
    b.fill((2, 4), (2, 3), 0, AIR)
    b.fill((1, 5), 2, 1, "iron_bars")
    b.fill((2, 4), 3, 0, stairs("stone_brick", "north", "top"))
    b.set(1, 2, 0, "blast_furnace[facing=west,lit=true]")
    b.set(2, 2, -1, "blast_furnace[facing=south,lit=true]")
    b.set(4, 2, -1, "blast_furnace[facing=south,lit=true]")
    b.set(3, 2, -1, "chiseled_stone_bricks")
    b.fill((2, 4), (5, 10), (-3, -1), b.stone)
    for x in range(2, 5):
        for z in range(-3, 0):
            b.set(x, 11, z, TRIM)
            if (x, z) != (3, -2):
                b.set(x, 12, z, slab("stone_brick"))
    b.set(3, 11, -2, "campfire[facing=south,lit=true]")
    # The work.
    b.set(-1, 1, 1, "anvil[facing=east]")
    b.set(-4, 1, 1, "grindstone[face=floor,facing=south]")
    b.set(-4, 1, 0, "smithing_table")
    b.set(-4, 1, 3, "water_cauldron[level=3]")
    b.set(4, 1, 3, "barrel[facing=up]")
    b.set(3, 1, 3, "coal_block")
    b.lantern(-2, 7, 1, 2)
    b.set(6, 1, 1, "oak_log[axis=z]")
    b.set(6, 1, 0, "oak_log[axis=z]")
    b.set(6, 2, 0, "oak_log[axis=z]")
    b.set(6, 1, -1, "oak_log[axis=z]")
    b.set(-6, 1, 1, "hay_block[axis=z]")
    b.set(-6, 1, 0, "barrel[facing=up]")
    b.lawn((-7, 7), (-6, 6))
    return b


# ---- Vanilla's own ----

def yard(b, half, gate=(0,), flowers=("cornflower", "oxeye_daisy", "poppy")):
    """A fence of willow around a house with a bed of flowers inside it, as vanilla's own houses have none."""
    line = [(x, half) for x in range(-half, half + 1)] + [(s * half, z) for s in (-1, 1) for z in range(half - 5, half)]
    garden(b, line, tuple((x, half) for x in gate))
    for x in range(1 - half, half):
        if x not in gate and not b.has(x, 1, half - 1):
            b.set(x, 1, half - 1, flowers[x % len(flowers)])


def medium():
    b = house("plains_medium_house_1", 41, (6, 1, 4), tiles_from=6)
    b.fill(0, 0, (6, 6), b.track)
    b.lawn((-6, 6), (-6, 6))
    return b


def big():
    b = house("plains_big_house_1", 42, (3, 0, 5), tiles_from=7, tiles=SLATE)
    yard(b, 6, (0,))
    b.fill(0, 0, (3, 6), b.track)
    b.lawn((-6, 6), (-6, 6))
    return b


def small(name, seed, half, tiles):
    def make():
        b = house(name, seed, (3, 0, 3), tiles_from=5, tiles=tiles)
        yard(b, half)
        b.fill(0, 0, (4, half), b.track)
        b.lawn((-half, half), (-half, half))
        return b
    return make


def library():
    b = house("plains_library_2", 43, (3, 0, 4))
    b.fill((-1, 1), 0, (4, 6), b.track)
    b.hedge([(x, 5) for x in (-6, -5, -4, -3, 3, 4, 5, 6)])
    b.lawn((-7, 7), (-6, 6))
    return b


def farm():
    """The large farm, with a scarecrow and what is brought in from the fields beside it."""
    b = house("plains_large_farm_1", 44, (6, 0, 4))
    b.set(3, 1, 7, "willow_fence")
    b.set(3, 2, 7, "hay_block[axis=y]")
    b.set(3, 3, 7, "carved_pumpkin[facing=south]")
    b.set(-5, 1, 6, "hay_block[axis=x]")
    b.set(-6, 1, 6, "hay_block[axis=y]")
    b.set(-5, 2, 6, "hay_block[axis=z]")
    b.set(-4, 1, 7, "barrel[facing=up]")
    b.lawn((-6, 6), (-8, 8))
    return b


BUILDINGS = {"square": fountain, "church": temple, "smithy": smithy, "hall": library, "house1": medium, "house2": big,
             "house3": small("plains_small_house_3", 45, 5, "yew"), "farm": farm, "house4": small("plains_small_house_1", 46, 6, SLATE)}
