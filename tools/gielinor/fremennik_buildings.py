"""The buildings of the Fremennik's villages, after Rellekka and the stave churches of Norway: walls of upright boards between dark posts, on dark stone, below steep
roofs of slate whose boards cross like horns. Nothing in them is from a template of Minecraft's or from RuneScape's maps.

Each function draws one with its front to the south (+z) around its own middle; y 0 is the ground. fremennik_village.py says how much ground each has.
"""
from fremennik_drawing import BACK, BRICK, FIRE, PANE, SLATE, STAVE, STONE, Blocks, screen, trap
from village_drawing import HUNG, LANTERN, WAYS, log, octo, rim, slab, stairs, star


def standard(b, x, z, facing="south"):
    """A pole with a banner on a carved stone."""
    dx, dz = WAYS[facing]
    b.set(x, 1, z, "chiseled_deepslate")
    b.fill(x, (2, 5), z, log())
    b.set(x, 6, z, "wood_fence")
    b.banner(x + dx, 5, z + dz, facing)
    b.banner(x - dx, 5, z - dz, BACK[facing])


def runestone(b, x, z):
    """A tall stone with carvings, leaning on a few smaller ones."""
    b.fill((x, x + 1), 1, z, "polished_deepslate")
    b.set(x, 2, z, "chiseled_deepslate")
    b.set(x + 1, 2, z, "polished_deepslate")
    b.set(x, 3, z, "polished_deepslate")
    b.set(x + 1, 3, z, "chiseled_deepslate")
    b.set(x, 4, z, "chiseled_deepslate")
    b.set(x + 1, 4, z, stairs("polished_deepslate", "west"))
    b.set(x, 5, z, slab("polished_deepslate"))
    b.set(x - 1, 1, z, stairs(STONE, "east"))
    b.set(x + 2, 1, z, slab(STONE))
    b.set(x, 1, z + 1, slab("polished_deepslate"))


def square():
    """A fire in a ring of seats and the bell, below a roof with a gable on every side. Around it a stall for fish and one for furs, standards and a runestone."""
    b = Blocks(11)
    for x, z in octo(9):
        edge, lane = (x, z) in rim(octo(9)), min(abs(x), abs(z)) <= 1
        if edge and not lane and b.r.random() < 0.4:
            continue
        ring = (x, z) in rim(octo(7))
        b.set(x, 0, z, "polished_andesite" if ring and not lane else b.flags)
    b.fill((-4, 4), 0, (-4, 4), "andesite")
    for x in range(-3, 4):
        for z in range(-3, 4):
            b.set(x, 0, z, "deepslate_bricks" if max(abs(x), abs(z)) == 3 else "polished_deepslate" if (x + z) % 2 else "polished_andesite")
    # The fire and the seats around it.
    b.set(0, 1, 0, FIRE)
    b.set(0, 0, 0, "cobbled_deepslate")
    for dx, dz in WAYS.values():
        b.set(dx, 1, dz, slab(STONE))
    for dx in (-1, 1):
        for dz in (-1, 1):
            b.set(dx, 1, dz, "polished_deepslate_wall")
    # The roof on four staves.
    for x in (-3, 3):
        for z in (-3, 3):
            b.set(x, 1, z, "chiseled_deepslate")
            b.fill(x, (2, 5), z, log())
    for t in range(-4, 5):
        for s in (-3, 3):
            b.set(t, 5, s, log("x"))
            b.set(s, 5, t, log("z"))
    for x in (-3, 3):
        for z in (-3, 3):
            b.set(x, 5, z, log())
            b.set(x - x // 3, 4, z, stairs("wood", "east" if x > 0 else "west", "top"))
            b.set(x, 4, z - z // 3, stairs("wood", "south" if z > 0 else "north", "top"))
    top = gables(b, 0, 0, 4, 5, (1, 1, 2, 2))
    b.fill(0, top, 0, "deepslate_tiles")
    b.spike(0, 0, 1, top, (2, 2))
    b.fill((-2, 2), 5, 0, log("x"))
    b.set(0, 4, 0, "bell[attachment=ceiling,facing=north]")
    for x, z in ((2, 2), (-2, 2), (2, -2), (-2, -2)):
        b.set(x, 5, z, "chain[axis=y]")
        b.set(x, 6, z, "wood_planks") if not b.has(x, 6, z) else None
        b.set(x, 4, z, HUNG)
    b.stall(-6, -6, 1, ("cyan", "white"), ("packed_ice", "barrel[facing=up]", "packed_ice"))
    b.stall(6, 6, -1, ("brown", "white"), ("brown_wool", "barrel[facing=up]", "white_wool"))
    b.set(-8, 1, -4, "water_cauldron[level=3]")
    b.set(-3, 1, -7, "barrel[facing=up]")
    b.set(8, 1, 4, "white_wool")
    b.set(8, 2, 4, "brown_carpet")
    b.set(3, 1, 7, "brown_wool")
    for x, z in ((-4, 7), (4, -7)):
        standard(b, x, z)
    runestone(b, 6, -5)
    # A sledge with firewood.
    for x in range(-8, -5):
        for z in (4, 6):
            b.set(x, 1, z, trap("north" if z == 4 else "south", "bottom"))
        b.set(x, 1, 5, "wood_log[axis=x]")
        b.set(x, 2, 5, "wood_log[axis=x]") if x > -8 else None
    b.set(-5, 1, 5, stairs("wood", "west", "top"))
    b.tidy()
    return b


def gables(b, cx, cz, r, y, rises, tile=SLATE):
    """A roof with a gable on each of its four sides, r blocks out, whose ridges cross."""
    heights = [y]
    for rise in rises:
        heights.append(heights[-1] + rise)
    for dx in range(-r, r + 1):
        for dz in range(-r, r + 1):
            ax, az = abs(dx), abs(dz)
            near, far = min(ax, az), max(ax, az)
            h = heights[r - near]
            kind = "wood" if far == r else tile
            if near == 0:
                way = None
            elif ax < az:
                way = "west" if dx > 0 else "east"
            else:
                way = "north" if dz > 0 else "south"
            rise = rises[r - near - 1] if near < r else 1
            b.set(cx + dx, h, cz + dz, slab(kind) if way is None else stairs(kind, way))
            for low in range(1, rise):
                b.set(cx + dx, h - low, cz + dz, "wood_planks" if kind == "wood" else "deepslate_tiles")
            if near < r and far < r:
                b.put(cx + dx, h - rise, cz + dz, log("x" if az < ax else "z") if way is None else stairs("wood", BACK[way], "top"))
    # What fills the gables, with a star in each.
    for side, (dx, dz) in WAYS.items():
        for s in range(-r + 2, r - 1):
            for yy in range(y + 1, heights[r - abs(s)] - rises[r - abs(s) - 1] + 1):
                x, z = cx + (r - 1) * dx + s * abs(dz), cz + (r - 1) * dz + s * abs(dx)
                b.set(x, yy, z, star("x" if dz else "z") if s == 0 and yy < heights[r] - rises[-1] else STAVE)
        b.horns(r * (dx + dz), heights[r], cx if dz else cz, "z" if dz else "x", small=True)
    return heights[r]


def stave_shrine():
    """The shrine: a nave that rises in steps of roof above roof from a low gallery to a spire, with a porch in front and a choir for the altar."""
    b = Blocks(5)
    # The ground it stands on, and the low walls around it.
    b.fill((-8, 8), 0, (-8, 8), b.dark)
    b.fill((-6, 6), 0, (-6, 6), "wood_planks")
    b.shell((-7, 7), (-7, 7), 1, b.dark)
    b.staved((-7, 7), (-7, 7), (2, 5), 3)
    for s in (-1, 1):
        for t in (-5, -2, 1, 4):
            for w in (t, t + 1):
                b.fill(7 * s, (3, 4), w, PANE)
        for t in (4, 5):
            for z in (-7, 7):
                b.fill(t * s, (3, 4), z, PANE)
    b.skirt((-4, 4), (-4, 4), 5, 4, barge=None)
    # The nave stands on eight staves that go up to its own roof.
    b.shell((-4, 4), (-4, 4), (7, 12), STAVE)
    for t in range(-4, 5):
        for s in (-4, 4):
            for y in (7, 12):
                b.set(t, y, s, log("x"))
                b.set(s, y, t, log("z"))
    for x in (-4, 0, 4):
        for z in (-4, 0, 4):
            if (x, z) != (0, 0):
                b.fill(x, (1 if x else 7, 12), z, log())
    for s in (-1, 1):
        for face in (-4, 4):
            # Brackets on the staves.
            b.set(3 * s, 6, face, stairs("wood", "east" if s > 0 else "west", "top"))
            b.set(face, 6, 3 * s, stairs("wood", "south" if s > 0 else "north", "top"))
            b.set(face, 6, s, stairs("wood", "north" if s > 0 else "south", "top"))
            for t in (2,):
                for y in (9, 10):
                    b.set(t * s, y, face, star("x"))
                    b.set(face, y, t * s, star("z"))
    top = b.steep((-6, 6), (-5, 5), 12, "z", (1, 2, 2, 2, 2), walls=(2, 2), base=13, prow=True)
    for z in (-4, 4):
        for x, y in ((-1, 14), (1, 14), (0, 14), (0, 15), (0, 13)):
            b.set(x, y, z, star("x"))
        b.set(0, 16, z, log("x"))
        b.fill((-1, 1), 16, z, log("x"))
    # Tie beams below its roof.
    for z in (-2, 0, 2):
        b.fill((-3, 3), 12, z, log("x"))
    # The turret, with a light that one sees from afar.
    b.fill((-2, 2), (16, top + 1), (-2, 2), "deepslate_tiles")
    b.carve((-1, 1), (13, 18), (-1, 1))
    b.fill((-1, 1), 19, (-1, 1), "wood_planks")
    b.carve((-2, 2), (top, top + 6), (-2, 2))
    b.staved((-2, 2), (-2, 2), (top - 3, top + 1), 0)
    for x in (-2, 2):
        for z in (-2, 2):
            b.fill(x, (top - 3, top + 4), z, log())
    b.fill((-1, 1), top + 1, (-1, 1), "wood_planks")
    for side, (dx, dz) in WAYS.items():
        for t in (-1, 0, 1):
            x, z = 2 * dx + t * abs(dz), 2 * dz + t * abs(dx)
            b.set(x, top + 2, z, "wood_fence")
            b.set(x, top + 4, z, log("x" if dz else "z"))
            if t:
                b.set(x, top + 3, z, stairs("wood", ("east" if t > 0 else "west") if dz else ("south" if t > 0 else "north"), "top"))
    b.fill((-1, 1), top + 4, (-1, 1), "wood_planks")
    b.set(0, top + 3, 0, HUNG)
    b.spike(0, 0, 3, top + 5, (1, 2, 3, 3))
    # A small gable on either side.
    for s, out in ((1, "east"), (-1, "west")):
        along = (5, 9) if s > 0 else (-9, -5)
        b.steep(along, (-2, 2), 6, "x", (1, 2), walls=(0, 1) if s > 0 else (1, 0), base=7, ends=(s < 0, s > 0), small=True)
        b.fill(8 * s, (1, 5), (-1, 1), STAVE)
        b.fill(8 * s, 1, (-1, 1), b.dark)
        for z in (-1, 1):
            b.fill(8 * s, (2, 6), z, log())
            b.carve(5 * s, (5, 7), z)
        b.fill(8 * s, (3, 5), 0, star("z"))
        b.set(8 * s, 6, 0, log("z"))
        for z in (-2, 2):
            # The lowest step of its roof would leave a gap in the wall.
            b.set(7 * s, 6, z, "deepslate_tiles")
        for z in (-1, 1):
            b.set(5 * s, 7, z, STAVE)
        b.set(8 * s, 7, 0, STAVE)
        b.carve(7 * s, (2, 5), 0)
        b.carve((5 * s, 6 * s) if s > 0 else (6 * s, 5 * s), (1, 6), (-1, 1))
        b.set(7 * s, 2, 0, slab("wood"))
        b.set(7 * s, 1, 0, "polished_deepslate")
    # The choir.
    b.carve((-2, 2), (1, 12), (-8, -5))
    b.fill((-3, 3), 0, (-10, -7), b.dark)
    b.shell((-3, 3), (-10, -7), 1, b.dark)
    b.staved((-3, 3), (-10, -8), (2, 6), 0)
    b.steep((-11, -5), (-4, 4), 6, "z", (1, 2, 2, 2), walls=(1, 0), base=7, ends=(True, False))
    for s in (-1, 1):
        # The lowest step of that roof would leave a gap in the wall of the nave.
        b.set(4 * s, 6, -5, STAVE)
    b.carve((-2, 2), (1, 6), (-8, -5))
    b.carve((-2, 2), (1, 6), -9)
    b.carve((-1, 1), (7, 8), (-8, -5))
    b.carve(0, 9, (-9, -5))
    for x in (-2, 2):
        for z in (-8, -7):
            b.carve(x, (1, 6), z)
    b.fill((-2, 2), 1, (-9, -8), "polished_deepslate")
    b.fill((-2, 2), 1, -7, stairs("polished_deepslate", "north"))
    b.set(0, 2, -9, "prayer_altar[facing=south]")
    for s in (-1, 1):
        b.set(s, 2, -9, "white_candle[candles=3,lit=false]")
        # Nobody has a reason to climb over the candles for a place behind them.
        b.set(2 * s, 2, -9, "chiseled_deepslate")
        b.set(2 * s, 3, -9, "lantern[hanging=false]")
        b.fill(3 * s, (4, 5), -9, star("z"))
        b.banner(3 * s, 5, -6, "south") if b.has(3 * s, 5, -7) else None
    for x in (-1, 0, 1):
        b.fill(x, (4, 6 if x else 7), -10, star("x"))
    for s in (-1, 1):
        b.banner(3 * s, 11, 5, "south")
    # The porch.
    b.fill((-2, 2), 0, (8, 9), "deepslate_bricks")
    b.fill((-1, 1), 0, 10, "deepslate_bricks")
    b.steep((5, 10), (-3, 3), 5, "z", (1, 2, 2), walls=(2, 1), base=6, ends=(False, True))
    for s in (-1, 1):
        # The lowest step of that roof would leave a gap in the wall.
        b.set(3 * s, 5, 7, log("x"))
        b.set(2 * s, 6, 7, "deepslate_tiles")
        b.set(s, 8, 7, "deepslate_tiles")
        b.set(2 * s, 7, 6, "deepslate_tiles")
    b.carve((-2, 2), (1, 6), (5, 6))
    b.carve((-1, 1), (1, 7), (5, 6))
    for s in (-1, 1):
        b.set(2 * s, 1, 9, "chiseled_deepslate")
        b.fill(2 * s, (2, 4), 9, log())
        b.set(2 * s, 5, 8, log("z"))
        b.set(2 * s, 1, 8, "wood_fence")
        b.set(s, 4, 9, stairs("wood", "east" if s > 0 else "west", "top"))
    b.fill((-2, 2), 5, 9, log("x"))
    b.set(0, 6, 9, star("x"))
    b.door(0, 1, 7, "north")
    b.set(0, 3, 7, star("x"))
    b.lantern(0, 6, 8, 1)
    # Inside: a runner that ends well before the door, benches, and a crown of lanterns.
    b.fill((-1, 1), 1, (-6, 3), "blue_carpet")
    b.fill(0, 1, (-6, 3), "light_blue_carpet")
    for z in (3, 1, -1):
        for s in (-1, 1):
            for x in (2, 3):
                b.set(s * x, 1, z, stairs("wood", "south"))
    b.chandelier(0, 11, 0, 2)
    for z in (-2, 2):
        for s in (-1, 1):
            b.lantern(3 * s, 11, z, 1)
    for s in (-1, 1):
        for z in (-4, 4):
            b.banner(5 * s, 4, z, "east" if s > 0 else "west")
    # Who looks after it sleeps in a corner of the gallery.
    b.bed(-6, 1, -5, "north")
    b.set(-5, 1, -6, "chest[facing=south]")
    b.set(6, 1, -6, "bookshelf")
    b.set(5, 1, -6, "barrel[facing=up]")
    b.set(6, 2, -6, LANTERN)
    b.tidy()
    return b


def smithy():
    """The smithy: an open forge below a roof that reaches far out in front, and a great tapering chimney at its end."""
    b = Blocks(41)
    b.fill((-5, 5), 0, (-4, 4), b.dark)
    # The room of the smith, all of stone.
    b.fill((-4, -1), 0, (-3, 2), "wood_planks")
    b.shell((-5, 0), (-4, 3), (1, 4), b.dark, "deepslate_bricks")
    # The forge beside it, open to the lane and to the east.
    b.fill((1, 5), (1, 4), -4, b.dark)
    for x, z in ((5, 3), (5, 0), (1, 3)):
        b.set(x, 1, z, "chiseled_deepslate")
        b.fill(x, (2, 4), z, log())
    b.set(5, 1, -4, "deepslate_bricks")
    b.fill((-5, 5), 5, -4, log("x"))
    b.fill((-5, 5), 5, 3, log("x"))
    b.fill((-5, 5), 6, 3, log("x"))
    for x in (-5, 0, 5):
        b.fill(x, 5, (-4, 3), log("z"))
    for x, way in ((2, "west"), (4, "east")):
        b.set(x, 4, 3, stairs("wood", way, "top"))
    b.set(5, 4, 2, stairs("wood", "south", "top"))
    b.set(5, 4, 1, stairs("wood", "north", "top"))
    # Its roof: short behind, long in front.
    top = b.steep((-6, 6), (-5, 5), 5, "x", (1, 1, 2, 2, 2), base=6)
    for x in (-5, 5):
        b.fill(x, 6, (-3, 3), log("z"))
        b.fill(x, (8, 9), 0, PANE)
    b.fill((1, 4), 5, -2, log("x"))
    b.lantern(2, 5, 1, 1)
    for x in (2, 4):
        b.fill(x, 6, (-3, 2), log("z"))
    b.lantern(4, 5, 1, 1)
    # The chimney, over a hearth that is open to the forge.
    b.fill((1, 3), (1, 3), (-5, -3), b.dark)
    b.fill((1, 3), (4, 8), (-5, -3), b.dark)
    b.carve(2, (1, 2), -3)
    b.set(2, 1, -4, FIRE)
    b.carve(2, (2, 3), -4)
    b.set(2, 3, -3, stairs(BRICK, "north", "top"))
    for s in (1, 3):
        b.set(s, 3, -3, "deepslate_bricks")
    b.fill((1, 3), 9, (-5, -3), "deepslate_bricks")
    b.chimney(2, -4, 10, top + 4, tapers=False)
    for x in (1, 2, 3):
        b.fill(x, (0, 2), -6, b.dark)
        b.set(x, 3, -6, stairs(STONE, "south"))
    b.set(4, 1, -3, "blast_furnace[facing=south]")
    b.set(4, 2, -3, slab(BRICK))
    b.set(3, 1, 0, "anvil[facing=north]")
    b.set(1, 1, 1, "grindstone[face=floor,facing=east]")
    b.set(4, 1, -1, "water_cauldron[level=3]")
    b.set(1, 1, 2, "smithing_table")
    b.set(5, 1, 2, "barrel[facing=up]")
    for z in (-3, -2, -1):
        b.set(5, 1, z, "deepslate_brick_wall")
        b.fill(5, (2, 3), z, "iron_bars")
        b.set(5, 4, z, log("z"))
    # The room: a bed, the chest, and a door to the forge.
    b.door(0, 1, 1, "west")
    b.chink(-3, (2, 3), 3, "south")
    b.chink(-5, (2, 3), 0, "west")
    b.bed(-3, 1, -3, "west")
    b.set(-1, 1, -3, "chest[facing=south]")
    b.set(-2, 1, -3, "barrel[facing=up]")
    b.set(-4, 1, 2, "crafting_table")
    b.fill((-3, -2), 1, (-1, 0), "red_carpet")
    b.lantern(-2, 5, 0, 0)
    b.set(-2, 6, 0, log("x"))
    b.fill((-4, -1), 6, (-3, 2), "wood_planks", put=True)
    b.firewood((-5, -3), 1, 4, "z")
    b.firewood((-5, -4), 2, 4, "z")
    b.set(-1, 1, 4, "barrel[facing=up]")
    b.fill((1, 4), 0, (4, 5), b.flags)
    b.covered()
    b.tidy()
    return b


def seer_house():
    """The seer's lodge: a tall house whose timber floor stands out over its stone foot, with a bay of stars in front and a steep roof with a hood."""
    b = Blocks(52)
    b.fill((-4, 4), 0, (-4, 3), b.dark)
    b.fill((-3, 3), 0, (-3, 2), "wood_planks")
    b.shell((-4, 4), (-4, 3), (1, 4), b.dark, "deepslate_bricks")
    # The floor above.
    b.fill((-5, 5), 5, (-5, 4), "wood_planks")
    b.staved((-5, 5), (-5, 4), (5, 10), 0, posts=(-2, 2))
    for s in (-1, 1):
        for face, way in ((4, "north"), (-5, "south")):
            b.set(4 * s, 4, face, stairs("wood", way, "top"))
            b.set(2 * s, 4, face, stairs("wood", way, "top"))
        for z in (-4, -1, 2):
            b.set(5 * s, 4, z, stairs("wood", "west" if s > 0 else "east", "top"))
    top = b.steep((-6, 5), (-6, 6), 10, "z", (1, 1, 2, 2, 2, 2), base=11, walls=(1, 1), ends=(False, True))
    # The bay, on brackets of its own.
    b.fill((-2, 2), 5, (5, 6), "wood_planks")
    for x in (-2, 2):
        b.fill(x, (5, 9), 6, log())
        b.set(x, 4, 5, stairs("wood", "north", "top"))
        b.fill(x, (6, 9), 5, STAVE)
        b.fill(x, (7, 8), 5, star("z"))
        b.set(x, 9, 5, log("z"))
    b.fill((-1, 1), 6, 6, STAVE)
    b.fill((-1, 1), (7, 8), 6, star("x"))
    b.fill((-1, 1), 9, 6, log("x"))
    b.fill((-1, 1), 5, 6, log("x"))
    b.carve((-1, 1), (6, 9), 4)
    b.steep((4, 7), (-3, 3), 9, "z", (1, 1, 2), walls=(0, 1), base=10, ends=(False, False))
    b.set(0, 11, 6, star("x"))
    b.carve((-1, 1), 10, (3, 4))
    for s in (-1, 1):
        # The steps of that roof would leave gaps in the wall.
        b.set(3 * s, 9, 4, STAVE)
        b.set(2 * s, 10, 4, STAVE)
    for s in (-1, 1):
        b.banner(3 * s, 8, 5, "south")
    b.hood((-3, -1), 0, top, "z")
    b.fill((-4, 4), 11, (-4, 3), "wood_planks", put=True)
    # The gables have a light of their own.
    b.fill(0, (14, 15), (-5, -5), PANE)
    b.fill(0, (16, 17), 4, PANE)
    # Below: books, maps and the stairs up.
    b.door(0, 1, 3, "north")
    b.set(0, 3, 3, star("x"))
    for x in (-2, 2):
        b.chink(x, 2, 3, "south")
    b.chink(-4, 2, 0, "west")
    b.chink(-1, 2, -4, "north")
    for i in range(4):
        b.set(3, 1 + i, 1 - i, stairs("wood", "north"))
        for low in range(1, 1 + i):
            b.set(3, low, 1 - i, "wood_planks")
    b.carve(3, 5, (-2, 1))
    b.set(3, 5, -3, "wood_planks")
    b.fill(3, (1, 4), -3, "bookshelf")
    b.set(-3, 1, -3, "bookshelf")
    b.set(-3, 2, -3, "bookshelf")
    b.set(-3, 1, -2, "cartography_table")
    b.set(-3, 1, 2, "lectern[facing=east]")
    b.set(1, 1, -3, "chest[facing=south]")
    b.set(-2, 1, -3, "barrel[facing=up]")
    b.set(-2, 4, 0, HUNG)
    b.fill((-1, 0), 1, (-2, -1), "blue_carpet")
    # Above: two beds, and what the seer brews.
    for z in (-2, -1, 0, 1):
        b.set(2, 6, z, "wood_fence")
    b.bed(-3, 6, -4, "west")
    b.bed(-3, 6, -2, "west", "white")
    b.set(-4, 6, 0, "brewing_stand")
    b.set(-4, 6, 1, "barrel[facing=up]")
    b.set(-4, 7, 1, "potted_allium")
    b.set(-4, 6, 3, "bookshelf")
    b.set(-4, 7, 3, "bookshelf")
    for s in (-1, 1):
        b.chink(5 * s, 8, 0, "east" if s > 0 else "west")
    b.chink(0, 8, -5, "north")
    b.fill((-1, 1), 6, (4, 5), "light_blue_carpet")
    b.set(0, 10, 0, HUNG)
    b.fill((-1, 1), 0, (4, 6), b.flags)
    b.set(-4, 1, 4, "barrel[facing=up]")
    b.covered()
    b.tidy()
    return b


def smokehouse():
    """Where the catch is smoked and kept for the winter: logs laid on dark stone, a hood along the ridge, and a cold store below a lean-to."""
    b = Blocks(63)
    xs, zs = (-5, 3), (-5, 4)
    b.fill(xs, 0, zs, b.dark)
    b.fill((-4, 2), 0, (-4, 3), b.flags)
    b.shell(xs, zs, (1, 2), b.dark, "deepslate_bricks")
    # Logs whose ends cross at the corners.
    for y in range(3, 7):
        for x in range(-5, 4):
            for z in zs:
                b.set(x, y, z, log("x"))
        for z in range(-5, 5):
            for x in xs:
                b.set(x, y, z, log("z"))
        for x in xs:
            for z in zs:
                if y % 2:
                    b.set(x + (1 if x > 0 else -1), y, z, log("x"))
                else:
                    b.set(x, y, z + (1 if z > 0 else -1), log("z"))
                    b.set(x, y, z, log("x"))
    top = b.steep((-7, 6), (-6, 4), 6, "z", (1, 1, 2, 2, 2), walls=(2, 2), base=7, ends=(False, False))
    b.hood((-5, 4), -1, top, "z", fire=0)
    b.fill((-4, 2), 7, -1, log("x"))
    for z in (-4, 2):
        b.fill((-4, 2), 7, z, log("x"))
    # The door, below the eaves of its own.
    b.carve(-1, (1, 2), 4)
    b.door(-1, 1, 4, "north")
    for x in (-3, 1):
        b.chink(x, (3, 4), 4, "south")
    b.chink(-5, (3, 4), 0, "west")
    b.fill(-1, (9, 10), 4, PANE)
    b.fill((-2, 0), 0, (5, 6), b.flags)
    # The hearth, smokers, and lines on which the catch hangs.
    b.fill((-2, 0), 1, (-2, 0), slab(STONE))
    b.set(-1, 1, -1, FIRE)
    for z in (-2, 0):
        for x in (-3, -1, 1):
            b.set(x, 7, z, log("x")) if not b.has(x, 7, z) else None
    for x in (-3, -1, 1):
        b.fill(x, (5, 6), -1, "chain[axis=y]")
        b.set(x, 4, -1, "wood_fence")
    for x in range(-4, 3):
        b.put(x, 4, -1, "wood_fence")
    b.drop(-1, 4, -1)
    b.set(-1, 5, -1, HUNG)
    b.drop(-1, 6, -1)
    b.set(-1, 6, -1, "chain[axis=y]")
    b.set(2, 1, 2, "smoker[facing=west]")
    b.set(2, 1, 1, "smoker[facing=west]")
    b.set(2, 1, 3, "barrel[facing=up]")
    b.bed(-4, 1, -3, "north")
    b.bed(-3, 1, -3, "north", "white")
    b.set(-4, 1, 3, "chest[facing=east]")
    b.set(-4, 1, 2, "hay_block[axis=y]")
    # The cold store beside it, full of ice.
    b.fill((4, 6), 0, (-4, 1), b.dark)
    b.fill((4, 5), 0, (-3, 0), "packed_ice")
    b.fill((4, 6), (1, 3), -4, b.dark)
    b.fill(6, (1, 3), (-4, 1), b.dark)
    for z in (-2, 0):
        b.set(6, 2, z, "iron_bars")
    for z in range(-5, 3):
        b.set(4, 4, z, slab(SLATE, "top"))
        b.set(5, 4, z, slab(SLATE))
        b.set(6, 3 if z in (-5, 2) else 4, z, slab(SLATE, "top") if z in (-5, 2) else slab(SLATE))
    b.fill((4, 6), 4, (-4, 1), stairs(SLATE, "west"))
    b.fill(4, 5, (-4, 1), stairs(SLATE, "west"))
    b.fill((5, 6), 4, (-4, 1), "deepslate_tiles")
    b.fill(6, 4, (-4, 1), stairs(SLATE, "west"))
    b.fill(5, 5, (-4, 1), slab(SLATE))
    for z in (-5, 2):
        for x in (4, 5, 6):
            b.drop(x, 3, z)
            b.drop(x, 4, z)
    b.fill(6, (1, 3), 1, log())
    b.fill(4, (1, 3), 1, "wood_fence")
    b.fill(4, 1, -3, "packed_ice")
    b.fill(5, (1, 2), -3, "packed_ice")
    b.set(5, 1, -2, "barrel[facing=up]")
    b.set(5, 2, -2, "barrel[facing=west]")
    b.set(4, 2, -3, "barrel[facing=south]")
    b.set(5, 3, -1, HUNG)
    b.set(4, 1, 4, "composter[level=4]")
    b.firewood((-4, -3), 1, 5, "z")
    b.set(-4, 2, 5, "wood_log[axis=z]")
    b.covered()
    b.tidy()
    return b


def furrier():
    """The furrier's hall: its ridge rises towards both ends like the keel of a boat, its walls bow out in the middle, and hides dry on frames at its side."""
    b = Blocks(74)
    c = -1
    b.fill((-6, 4), 0, (-4, 4), b.dark)
    b.fill((-5, 3), 0, (-3, 3), "wood_planks")
    b.shell((-6, 4), (-4, 4), 1, b.dark)
    b.staved((-6, 4), (-4, 4), (2, 4), 0, posts=(-4, -2, 0, 2))
    # The roof, slice by slice: how much higher each course is than the one below it.
    steps = {3: (1, 1, 2, 1, 2), 4: (1, 1, 2, 2, 2), 5: (1, 2, 2, 2, 2), 6: (2, 2, 2, 2, 2)}
    for x in range(-7, 6):
        far = abs(x - c)
        rises = steps.get(far, (1, 1, 2, 1, 1))
        ridge = b.roof((x, x), (-5, 5), 4, "x", "wood" if far == 6 else SLATE, rises)
        h = 4
        for k, rise in enumerate(rises):
            h += rise
            if far == 5:
                for z in {k - 4, 4 - k}:
                    for y in range(5, h - rise + 1):
                        b.set(x, y, z, log("z") if y == 5 else log() if z == 0 else STAVE)
            elif 2 < far < 5 and rise == 1:
                # No lining shows where the next slice is lower.
                for z in {k - 4, 4 - k}:
                    b.set(x, h - 1, z, "deepslate_tiles") if z else None
        if far == 6:
            b.horns(x, ridge, 0, "x")
    for x in (-6, 4):
        b.fill(x, (8, 9), 0, PANE)
        b.chink(x, 3, 2, "west" if x < 0 else "east")
    b.door(c, 1, 4, "north")
    b.set(c, 3, 4, star("x"))
    for s in (-1, 1):
        b.fill(c + s, (1, 4), 4, log())
    b.fill((c - 1, c + 1), 4, 4, log("x"))
    for x in (-3, 1):
        b.set(x, 2, 4, PANE)
        b.set(x, 3, 4, PANE)
        b.set(x, 2, -4, PANE)
    for x in (-4, c, 2):
        b.fill(x, 5, (-3, 3), log("z"))
    b.chandelier(c, 4, 0, 0)
    # Inside: the loom, the bench for arrows, furs and two beds.
    b.set(3, 1, 0, "loom[facing=west]")
    b.set(3, 1, 2, "fletching_table")
    b.set(3, 1, 1, "barrel[facing=up]")
    b.set(3, 1, -2, "brown_wool")
    b.set(3, 2, -2, "white_wool")
    b.set(2, 1, -2, "white_wool")
    b.bed(-4, 1, -2, "west", "brown")
    b.bed(-4, 1, 0, "west", "white")
    b.set(-5, 1, 2, "chest[facing=east]")
    b.set(-1, 1, -3, "barrel[facing=up]")
    b.fill((-2, 1), 1, (-2, -1), "brown_carpet")
    b.fill((-1, 0), 1, (-2, -1), "white_carpet")
    # A table on which hides are cut, with a seat.
    for x, hide in ((0, "brown_carpet"), (1, "white_carpet")):
        b.set(x, 1, 2, slab("wood", "top"))
        b.set(x, 2, 2, hide)
    b.set(-4, 1, 3, stairs("wood", "south"))
    b.set(-3, 1, 3, stairs("wood", "south"))
    # Frames with hides, and the tub to soak them in.
    for x in (3, 5):
        b.fill(x, (1, 3), 6, "wood_fence")
    b.set(4, 3, 6, "wood_fence")
    b.fill(4, (1, 2), 6, "brown_wool")
    b.fill(6, (1, 3), 3, "wood_fence")
    b.fill(6, (1, 3), 5, "wood_fence")
    b.set(6, 3, 4, "wood_fence")
    b.fill(6, (1, 2), 4, "white_wool")
    b.set(5, 1, 2, "water_cauldron[level=3]")
    b.set(-3, 1, 5, "barrel[facing=up]")
    b.fill((-2, 0), 0, (5, 6), b.flags)
    b.covered()
    b.tidy()
    return b


def quarry_shed():
    """Where stone and timber are cut: a narrow cabin with a steep roof, and a yard in which a crane lifts the blocks."""
    b = Blocks(85)
    b.fill((-5, -1), 0, (-4, 3), b.dark)
    b.fill((-4, -2), 0, (-3, 2), "wood_planks")
    b.shell((-5, -1), (-4, 3), (1, 2), b.dark, "deepslate_bricks")
    b.staved((-5, -1), (-4, 3), (3, 6), 0)
    top = b.steep((-6, 5), (-6, 0), 6, "z", (1, 2, 2), walls=(2, 2), base=7, small=True)
    b.set(-3, 9, 3, PANE)
    b.set(-3, 9, -4, PANE)
    b.fill(-3, 7, (-3, 2), log("z"))
    b.fill((-2, -1), (1, 2), 1, "deepslate_bricks")
    b.door(-1, 1, 1, "west")
    b.set(-1, 3, 1, log("z"))
    b.chink(-3, (3, 4), 3, "south")
    b.chink(-5, (4, 5), 0, "west")
    b.drop(-2, 1, 1)
    b.drop(-2, 2, 1)
    b.bed(-4, 1, -2, "north")
    b.set(-2, 1, -3, "chest[facing=south]")
    b.set(-4, 1, 2, "barrel[facing=up]")
    b.set(-3, 6, 0, HUNG)
    b.set(-3, 1, 2, "crafting_table")
    # The yard, and a roof over the bench.
    for x in range(0, 7):
        for z in range(-5, 6):
            if (x, z) not in ((6, -5), (6, 5), (6, 4), (5, 5)):
                b.set(x, 0, z, b.flags)
    for x in (0, 5):
        b.fill(x, (1, 3), -2, log())
        b.fill(x, (1, 4), -5, log())
    b.fill((0, 5), 5, -5, stairs(SLATE, "south"))
    b.fill((0, 5), 4, -5, log("x"))
    b.fill((0, 5), 5, -4, slab(SLATE, "top"))
    b.fill((0, 5), 5, -3, slab(SLATE))
    b.fill((0, 5), 4, -2, slab(SLATE, "top"))
    b.fill((0, 5), 4, -1, slab(SLATE))
    for x in (0, 5):
        b.fill(x, 4, (-4, -2), log("z"))
    b.fill((1, 4), (1, 2), -5, "wood_fence")
    b.set(1, 1, -4, "stonecutter[facing=south]")
    b.set(2, 1, -4, "polished_andesite")
    b.set(3, 1, -4, "barrel[facing=up]")
    b.fill(4, (1, 2), -4, "chiseled_deepslate")
    b.set(3, 4, -3, HUNG)
    b.set(3, 5, -3, log("z"))
    # The crane: a mast with its foot among stones, a boom that is braced, and the block that hangs from it with the weight behind.
    b.ring(5, 1, 3, STONE)
    b.set(5, 1, 3, "chiseled_deepslate")
    b.fill(5, (2, 8), 3, log())
    b.set(5, 9, 3, slab("wood"))
    b.fill((1, 6), 7, 3, log("x"))
    b.set(0, 7, 3, stairs("wood", "east", "top"))
    b.set(4, 6, 3, stairs("wood", "east", "top"))
    b.set(3, 8, 3, slab("wood"))
    b.set(4, 8, 3, stairs("wood", "east"))
    b.set(6, 6, 3, "chain[axis=y]")
    b.set(6, 5, 3, "deepslate_bricks")
    b.fill(2, (4, 6), 3, "chain[axis=y]")
    b.set(2, 3, 3, "polished_andesite")
    # What was cut already.
    b.fill((5, 6), 1, 0, "polished_deepslate")
    b.set(6, 2, 0, slab("polished_deepslate"))
    b.set(6, 1, -1, "chiseled_deepslate")
    for z in (4, 5):
        b.firewood((-4, -2), 1, z, "x")
    b.firewood((-4, -3), 2, 4, "x")
    b.covered()
    b.tidy()
    return b


def hearth_house():
    """A house that is all roof: it reaches down to the ground on both sides, and the smoke of its hearth leaves through the ridge."""
    b = Blocks(96)
    b.fill((-5, 5), 0, (-5, 3), b.dark)
    b.fill((-4, 4), 0, (-4, 2), "wood_planks")
    top = b.steep((-6, 4), (-6, 6), 1, "z", (1, 2, 2, 2, 2, 2), walls=(1, 1), base=1)
    for z in (-5, 3):
        for x in range(-5, 6):
            if b.has(x, 1, z):
                b.set(x, 1, z, b.dark)
        b.fill((-2, 2), 5, z, log("x"))
        for x in (-3, 3):
            b.fill(x, (2, 4), z, log())
        b.fill((-1, 1), (7, 8), z, star("x"))
    b.hood((-3, 0), 0, top, "z", fire=-2)
    # The porch against the snow.
    b.carve((-1, 1), (1, 4), 3)
    for s in (-1, 1):
        b.fill(s, (1, 4), 3, log())
        b.set(2 * s, 1, 5, "chiseled_deepslate")
        b.fill(2 * s, (2, 3), 5, log())
        b.fill(2 * s, 1, 4, b.dark)
        b.fill(2 * s, (2, 3), 4, STAVE)
        b.set(2 * s, 4, 4, log("z"))
        b.set(2 * s, 4, 5, log("x"))
        b.set(s, 4, 5, stairs("wood", "east" if s > 0 else "west", "top"))
    b.set(0, 3, 3, star("x"))
    b.set(0, 4, 3, log("x"))
    b.door(0, 1, 3, "north")
    b.steep((4, 6), (-3, 3), 4, "z", (1, 1, 2), walls=(0, 1), base=5, ends=(False, True), small=True)
    b.carve((-1, 1), (1, 3), 4)
    b.set(0, 4, 4, HUNG)
    b.set(0, 5, 4, log("z"))
    b.fill((-1, 1), 0, (4, 6), b.flags)
    # Inside: the hearth, benches beside it, and the beds behind.
    b.fill((-1, 1), 1, (-2, 0), slab(STONE))
    b.set(0, 1, -1, FIRE)
    b.fill((-2, 2), 6, -3, log("x"))
    b.fill((-2, 2), 6, 1, log("x"))
    for x in (-2, 2):
        b.lantern(x, 5, 1, 0)
        b.lantern(x, 5, -3, 0)
    b.bed(-3, 1, -3, "north")
    b.bed(3, 1, -3, "north", "white")
    b.set(-1, 1, -4, "barrel[facing=up]")
    b.set(0, 1, -4, "chest[facing=south]")
    b.set(0, 2, -5, PANE)
    b.set(1, 1, -4, "barrel[facing=up]")
    b.fill(-3, 1, (-1, 1), stairs("wood", "west"))
    b.fill(3, 1, (-1, 0), stairs("wood", "east"))
    b.set(3, 1, 2, "crafting_table")
    b.set(-3, 1, 2, "bookshelf")
    b.set(4, 1, 5, "composter[level=3]")
    b.set(-3, 1, 5, "potted_allium")
    b.firewood((-5, -4), 1, 5, "z")
    b.covered()
    b.tidy()
    return b


def turf_hut():
    """A low hut of field stones with two wooden gables in front. Its roof is a piece of the meadow, whatever the others have."""
    b = Blocks(107)
    b.fill((-4, 4), 0, (-4, 3), b.dark)
    b.fill((-3, 3), 0, (-3, 2), "wood_planks")
    b.shell((-4, 4), (-4, 3), (1, 3), b.dark)
    for z in range(-4, 4):
        for s in (-1, 1):
            b.set(5 * s, 1, z, b.dark)
            b.set(5 * s, 2, z, stairs(STONE, "west" if s > 0 else "east"))
    high = {0: 4, 1: 5, 2: 6, 3: 5, 4: 4, 5: 3}
    for z in range(-5, 5):
        for x in range(-5, 6):
            h = high[abs(x)]
            way = "east" if x in (-5, -4, -3, 1) else "west"
            if z == 4:
                b.set(x, h, z, slab("wood") if abs(x) == 2 else "wood_planks" if x == 0 else stairs("wood", way))
                if abs(x) == 2:
                    b.set(x, h - 1, z, stairs("wood", "north", "top"))
            elif z > -5 or abs(x) < 5:
                b.set(x, h if z > -5 else h - 1, z, "moss_block")
                if z > -5 and abs(x) < 5:
                    b.put(x, h - 1, z, "wood_planks")
    # The front.
    for x in range(-4, 5):
        for y in range(1, high[abs(x)]):
            b.set(x, y, 3, b.dark if y == 1 else STAVE)
        b.fill(x, (1, high[abs(x)] - 1), -4, b.dark)
    for x in (-4, 0, 4):
        b.fill(x, (1, 3), 3, log())
    b.fill((-3, 3), 4, 3, log("x"))
    b.door(-2, 1, 3, "north")
    b.set(-2, 3, 3, star("x"))
    b.set(-2, 5, 3, PANE)
    b.set(2, 5, 3, PANE)
    b.fill((1, 3), (2, 3), 3, PANE)
    b.set(2, 1, 4, trap("south", "top"))
    b.fill((1, 3), 1, 4, trap("south", "top"))
    b.set(2, 2, 4, "potted_allium")
    b.turf(0.56)
    b.fill((-3, 3), 4, -1, log("x"))
    b.lantern(0, 3, -1, 0)
    b.lantern(-3, 3, 4, 0) if b.has(-3, 4, 4) else None
    b.bed(-2, 1, -3, "west")
    b.set(3, 1, -3, "chest[facing=south]")
    b.set(2, 1, -3, "barrel[facing=up]")
    b.set(3, 1, 2, "crafting_table")
    b.set(3, 1, 0, stairs("wood", "east"))
    b.fill((0, 1), 1, (-1, 0), "brown_carpet")
    b.fill((-3, -1), 0, (4, 5), b.flags)
    b.firewood((4, 5), 1, 4, "z")
    b.tidy()
    return b
