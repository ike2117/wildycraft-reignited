"""The buildings of the Fremennik's villages, after Rellekka and Neitiznot in Old School RuneScape: low houses of rough upright logs below shallow roofs of
boards, two round huts with pointed roofs, and a market of open tables. They are our own designs: only the kinds of walls, roofs and stalls are from there.

Each function draws one with its front to the south (+z) around its own middle; y 0 is the ground. fremennik_village.py says how much ground each has.
"""
from fremennik_drawing import BACK, BARK, FIRE, STAVE, Blocks, burning, less, screen, star
from village_drawing import HUNG, LANTERN, log, rim, slab, stairs


def square():
    """The market: tables below plain cloth around a fire, on earth that everybody tramples, with a bell in a frame and a rack of fish beside it."""
    b = Blocks(11)
    for x in range(-9, 10):
        for z in range(-9, 10):
            lane = min(abs(x), abs(z)) <= 1
            if lane or max(abs(x), abs(z)) + 0.5 * min(abs(x), abs(z)) < 11.5 + 3 * (b.noise(x, 0, z, 3.0, 41) - 0.5):
                b.set(x, 0, z, b.trampled)
    # The fire, and logs to sit on.
    b.set(0, 1, 0, FIRE)
    b.fill((-3, -2), 1, 3, slab("wood"))
    b.fill((2, 3), 1, -2, slab("wood"))
    b.fill(3, 1, (3, 4), slab("wood"))
    b.fill(-2, 1, (-4, -3), slab("wood"))
    # The bell.
    for x in (4, 6):
        b.fill(x, (1, 3), -4, "wood_fence")
    b.fill((3, 7), 4, -4, slab("wood"))
    b.set(5, 3, -4, "bell[attachment=ceiling,facing=north]")
    for x in (3, 7):
        b.set(x, 3, -4, HUNG)
    # Four tables: cloth in two sorts, hides, and furs.
    b.table(3, -8, 5, 3, {(1, 0): "blue_carpet", (2, 0): "blue_carpet", (1, 1): "blue_carpet", (3, 1): "white_carpet", (4, 1): "white_carpet",
                          (3, 2): "white_carpet", (3, 0): "flower_pot", (2, 2): LANTERN})
    b.table(-7, 5, 5, 3, {(0, 1): "light_gray_carpet", (1, 1): "light_gray_carpet", (1, 2): "light_gray_carpet", (2, 1): "white_carpet", (2, 0): "gray_carpet",
                          (3, 0): "gray_carpet", (3, 2): "potted_fern", (3, 1): LANTERN})
    b.table(-8, -7, 3, 5, {(1, 1): "brown_carpet", (2, 1): "brown_carpet", (1, 2): "brown_carpet", (0, 2): "white_carpet", (1, 3): "brown_carpet",
                           (2, 3): "brown_carpet", (2, 2): "flower_pot", (1, 0): LANTERN})
    b.table(6, 3, 3, 5, {(0, 1): "white_carpet", (1, 1): "white_carpet", (1, 2): "white_carpet", (2, 2): "brown_carpet", (2, 3): "brown_carpet",
                          (0, 3): "flower_pot", (1, 4): LANTERN})
    b.fish_rack((-7, -3), 3, 3, "x")
    b.set(2, 1, -7, "barrel[facing=up]")
    b.fill(2, (1, 3), -8, log())
    b.banner(1, 3, -8, "west", "brown")
    b.set(-2, 1, 6, "barrel[facing=up]")
    b.set(8, 1, -6, "barrel[facing=up]")
    b.set(-8, 1, 6, "barrel[facing=up]")
    b.set(-5, 1, -7, "barrel[facing=up]")
    b.set(-4, 1, -7, "barrel[facing=south]")
    # Rails at the corners, and stakes against whatever comes out of the snow.
    b.rails((-9, 3), (-9, 4), (-9, 5), (-9, 6), (-9, 7))
    b.rails((3, 9), (4, 9), (5, 9), (6, 9), (7, 9))
    b.rails((9, -3), (9, -4), (9, -5), (9, -6))
    b.stakes((-9, -8, 2), (-9, -7, 1), (-8, -9, 1), (-7, -9, 2), (-6, -9, 1), (9, 9, 2), (8, 9, 1), (9, -9, 2), (8, -9, 1), (9, -8, 1))
    b.settle()
    return b


def stave_shrine():
    """The shrine: the clan's longest hall. Its middle rises above its aisles, with windows between both roofs, and beasts are carved into the ends of its ridge."""
    b = Blocks(5)
    b.fill((-6, 6), 0, (-9, 6), "wood_planks")
    along = (-11, 8)
    for s in (-1, 1):
        b.slope(along, 8 * s, 4, 4, "z", -s)
    beam = b.boards(along, (-5, 5), 8, "z", horns=0)
    for s in (-1, 1):
        b.fill(4 * s, 6, (-10, 7), BARK % "z")
        for z in range(-10, 8):
            b.fill(4 * s, (7, 8), z, "glass_pane" if z % 3 == 1 and -9 < z < 6 else BARK % "y")
    b.palings((-7, 7), (-10, 7))
    for z in (-10, 7):
        for x in range(-6, 7):
            b.under_roof(x, z, STAVE if abs(x) in (2, 5) else BARK % "y")
    # Between the aisles and the middle stand posts. Beams tie them together.
    for z in (-9, -6, -3, 0, 3, 6):
        for s in (-1, 1):
            b.fill(4 * s, (0, 5), z, BARK % "y")
            b.set(3 * s, 6, z, stairs("wood", "east" if s > 0 else "west", "top"))
        if z < 6:
            # One more would hide the star over the door.
            b.fill((-3, 3), 8, z, log("x"))
    for z in (-6, 0, 3):
        b.lantern(0, 7, z, 2)
    # The beasts, and horns below them.
    b.horns(8, beam, 0, "z")
    b.horns(-11, beam, 0, "z")
    b.prow(7, beam, 0, "z", 1)
    b.prow(-10, beam, 0, "z", -1)
    # Stars over the door and behind the altar.
    b.fill((-1, 1), (7, 8), 7, star("x"))
    b.set(0, 9, 7, star("x"))
    b.fill((-1, 1), (4, 5), -10, star("x"))
    b.set(0, 6, -10, star("x"))
    for s, side in ((-1, "west"), (1, "east")):
        for z in (-4, 1, 5):
            b.hatch(7 * s, (2, 3), z, side)
    # The porch.
    b.boards((8, 10), (-3, 3), 4, "z", rakes=(False, True), horns=1)
    b.fill((-2, 2), 0, (8, 10), "wood_planks")
    for s in (-1, 1):
        for z in (8, 10):
            b.fill(2 * s, (0, 4), z, log())
    b.fill((-2, 2), 4, 10, log("x"))
    b.opening(0, 7, "south")
    b.lantern(0, 4, 9, 0)
    for s in (-1, 1):
        # A post with the clan's colors, and a fire in front of the hall.
        b.fill(5 * s, (0, 5), 9, log())
        b.set(5 * s, 6, 9, "wood_fence")
        b.banner(5 * s, 5, 10, "south")
        b.set(4 * s, 1, 10, "cobblestone")
        b.set(4 * s, 2, 10, FIRE)
        b.stakes((7 * s, 9, 2), (8 * s, 9, 1), (7 * s, 10, 1))
    # The altar.
    b.fill((-3, 3), 1, (-9, -8), STAVE)
    b.fill((-3, 3), 1, -7, stairs("wood", "north"))
    # Time does not turn this wood to cobwebs, on which candles would not stand: see WEBS in fremennik_village.py.
    b.fill((-1, 1), 1, -9, "wood_wood[axis=y]")
    b.set(0, 2, -9, "prayer_altar[facing=south]")
    for s in (-1, 1):
        b.set(s, 2, -9, "white_candle[candles=3,lit=false]")
        # Nobody has a reason to climb over the candles for a place behind them.
        b.set(2 * s, 2, -9, log())
        b.set(2 * s, 3, -9, LANTERN)
        b.banner(3 * s, 5, -9, "south")
        b.set(3 * s, 2, -9, "bookshelf")
    # Inside: a runner that ends well before the door, and benches.
    b.fill((-1, 1), 1, (-6, 3), "blue_carpet")
    b.fill(0, 1, (-6, 3), "light_blue_carpet")
    for z in (3, 1, -1, -3):
        for s in (-1, 1):
            for x in (2, 3):
                b.set(s * x, 1, z, stairs("wood", "south"))
    for s in (-1, 1):
        for z in (-1, 3):
            b.banner(6 * s, 4, z, "west" if s > 0 else "east")
    # Who looks after it sleeps in a corner of the aisle.
    b.bed(-6, 1, -7, "north")
    b.set(-5, 1, -9, "chest[facing=south]")
    b.set(6, 1, -9, "bookshelf")
    b.set(5, 1, -9, "barrel[facing=up]")
    b.set(6, 2, -9, LANTERN)
    b.tread((-4, 4), (8, 10))
    b.settle()
    return b


def smithy():
    """The smithy: an open forge below a high roof with a stack of field stones, and the low room of the smith leaning against it."""
    b = Blocks(41)
    b.fill((-4, -1), 0, (-2, 2), "wood_planks")
    b.fill((0, 6), 0, (-4, 4), b.trampled)
    b.boards((-6, -1), (-4, 4), 3, "x", rakes=(True, False))
    b.boards((0, 7), (-5, 5), 5, "x")
    b.palings((-5, 0), (-3, 3))
    for z in range(-4, 5):
        b.under_roof(0, z)
    for s in (-1, 1):
        # Whole logs instead of the slabs below the edge of the high roof, as one would see the sky past them.
        b.set(0, 5, 4 * s, BARK % "y")
        b.set(0, 6, 2 * s, BARK % "y")
    for x in range(1, 7):
        b.under_roof(x, -4, STAVE if x == 2 else BARK % "y")
    for z in range(-3, -1):
        b.under_roof(6, z)
    for x, z in ((6, 4), (6, 0), (3, 4)):
        b.fill(x, (0, 5), z, log())
    b.fill((0, 6), 5, 4, log("x"))
    for z in range(-3, 4):
        # The gable is open below its beam.
        for y in range(5, b.roof_over(6, z)):
            b.put(6, y, z, log("z") if y == 5 else STAVE)
    for x in (2, 4):
        b.set(x, 4, 4, stairs("wood", "west" if x > 3 else "east", "top"))
    b.fill(3, 5, (-3, 3), log("z"))
    b.lantern(3, 4, 2, 0)
    # The forge, and over it a stack of field stones. The fire that smokes is sunk into the crown of that.
    b.fill((3, 5), (0, 8), (-5, -3), b.hearthstone)
    # Its corners end in slabs, below the crown.
    b.fill((3, 5), 9, (-5, -3), slab("cobblestone"))
    b.fill((3, 5), 9, -4, b.hearthstone)
    b.fill(4, 9, (-5, -3), b.hearthstone)
    for x, z, way in ((3, -4, "east"), (5, -4, "west"), (4, -5, "south"), (4, -3, "north")):
        b.set(x, 10, z, stairs("cobblestone", way))
    b.set(4, 10, -4, FIRE)
    b.carve(4, (1, 2), -3)
    b.set(4, 1, -4, burning("furnace"))
    b.carve(4, (2, 3), -4)
    b.set(4, 3, -3, stairs("cobblestone", "north", "top"))
    b.set(2, 1, -3, "blast_furnace[facing=south]")
    b.set(1, 1, -3, "smithing_table")
    b.set(4, 1, 0, "anvil[facing=east]")
    b.set(5, 1, 2, "water_cauldron[level=3]")
    b.set(1, 1, 3, "grindstone[face=floor,facing=east]")
    b.set(5, 1, -2, "barrel[facing=up]")
    # The room.
    b.opening(0, 1, "east")
    b.hatch(-3, 2, 3, "south")
    b.hatch(-5, 2, 0, "west")
    b.bed(-3, 1, -2, "west")
    b.set(-1, 1, -2, "chest[facing=south]")
    b.set(-2, 1, -2, "barrel[facing=up]")
    b.set(-4, 1, 2, "crafting_table")
    b.fill((-3, -2), 1, (-1, 0), "brown_carpet")
    b.fill((-4, -1), 4, 0, log("x"))
    b.lantern(-2, 3, 0, 0)
    # Around it: coal, firewood and iron that waits for the hammer.
    b.tread((-5, 5), (4, 6))
    b.set(-1, 1, 5, "coal_block")
    b.set(-2, 1, 5, "coal_block")
    b.set(-1, 2, 5, slab("cobblestone"))
    b.firewood((-5, -3), 1, 4, "x")
    b.firewood((-5, -4), 2, 4, "x")
    b.set(5, 1, 5, "barrel[facing=up]")
    b.stakes((-7, 4, 1), (-7, 5, 2))
    b.settle()
    return b


def seer_house():
    """The seer's lodge: the great round hut, with a stove whose flue leaves through the top of its pointed roof, and a porch of carved posts."""
    b = Blocks(52)
    hat = {(x, z) for x in range(-6, 7) for z in range(-6, 5) if abs(x) + abs(z + 1) <= 8}
    wall, room = rim(less(hat)), less(less(hat))
    for x, z in sorted(wall):
        b.logs(x, 4, z)
    top = b.cone(hat, 4)
    for x, z in room:
        b.set(x, 0, z, "packed_mud" if abs(x) < 2 and abs(z + 1) < 2 else "wood_planks")
    # The flue goes up through the point of the roof, which has boards below its cap.
    b.smoke_box(0, (top - 1, top + 1), -1)
    b.stove(0, -1, top - 2)
    b.opening(0, 3, "south")
    b.fill((-4, 4), 4, -3, log("x"))
    b.fill((-4, 4), 4, 1, log("x"))
    for x in (-2, 2):
        b.lantern(x, 3, 1, 0)
    for x in (-5, 5):
        b.set(x, 2, -1, star("z"))
        b.set(x, 2, 0, star("z"))
    for x in (-2, 2):
        b.hatch(x, 2, 3, "south")
    # What the seer reads, draws and brews.
    b.bed(-3, 1, -3, "west")
    b.bed(-3, 1, -1, "west", "white")
    b.fill(-2, (1, 2), -4, "bookshelf")
    b.fill(-1, (1, 2), -4, "bookshelf")
    b.set(0, 1, -4, "bookshelf")
    b.set(1, 1, -4, "cartography_table")
    b.set(2, 1, -4, "chest[facing=south]")
    b.set(3, 1, -4, "barrel[facing=up]")
    b.set(4, 1, -2, "brewing_stand")
    b.set(4, 1, -1, "barrel[facing=up]")
    b.set(4, 2, -1, "potted_allium")
    b.set(3, 1, 1, "lectern[facing=west]")
    b.set(-3, 1, 1, stairs("wood", "west"))
    # The porch: two posts with a beam like antlers.
    for s in (-1, 1):
        b.fill(2 * s, (0, 4), 6, log())
        b.set(2 * s, 5, 6, "wood_fence")
        b.set(3 * s, 4, 6, stairs("wood", "west" if s > 0 else "east", "top"))
        b.set(3 * s, 5, 6, "wood_fence")
        b.set(s, 3, 6, HUNG)
        b.banner(2 * s, 3, 7, "south")
    b.fill((-1, 1), 4, 6, log("x"))
    b.tread((-3, 3), (4, 7))
    b.stakes((5, 5, 2), (6, 5, 1), (6, 4, 2), (-5, 5, 1), (-6, 4, 1))
    b.settle()
    return b


def smokehouse():
    """Where the catch is smoked: logs that lie on each other and cross at the corners, a long louver in the ridge, and racks of split fish beside it."""
    b = Blocks(63)
    xs, zs = (-5, 3), (-4, 4)
    b.fill((-4, 2), 0, (-3, 3), b.trampled)
    beam = b.boards((-6, 4), (-5, 5), 4, "x", horns=1)
    for x in range(-5, 4):
        for z in zs:
            b.under_roof(x, z, BARK % "x")
    for z in range(-4, 5):
        for x in xs:
            b.under_roof(x, z, BARK % "z")
    for x, dx in ((-5, -1), (3, 1)):
        for z, dz in ((-4, -1), (4, 1)):
            for y in range(0, 5):
                b.set(x, y, z, BARK % ("x" if y % 2 else "z"))
                if 0 < y < 4:
                    b.set(*((x + dx, y, z) if y % 2 else (x, y, z + dz)), BARK % ("x" if y % 2 else "z"))
    # The louver. It has a lid, out of which only the fire that smokes looks, between boards that rise to it.
    for x in range(-4, 3):
        end = x in (-4, 2)
        for s, out in ((-1, "north"), (1, "south")):
            b.set(x, beam + 1, s, "wood_planks" if end else screen(out))
            b.set(x, beam + 2, s, stairs("wood", BACK[out]))
        b.set(x, beam + 1, 0, "wood_planks")
        b.set(x, beam + 2, 0, slab("wood"))
    b.fill(-1, (beam, beam + 1), 0, b.hearthstone)
    b.set(-1, beam + 2, 0, FIRE)
    for x, way in ((-2, "east"), (0, "west")):
        b.set(x, beam + 2, 0, stairs("wood", way))
    b.opening(-1, 4, "south")
    for x in (-3, 1):
        b.hatch(x, 2, 4, "south")
    b.hatch(-5, 2, 1, "west")
    # The stove that smokes the fish around it, and another smoker.
    b.stove(-1, 0, beam - 1, kind="smoker")
    for z in (-2, 2):
        b.fill((-4, 2), 4, z, log("x"))
    for x in (-4, 2):
        b.lantern(x, 3, 2, 0)
    for x in range(-3, 2):
        b.banner(x, 4, -1, "south", "brown")
    b.set(2, 1, 1, "barrel[facing=up]")
    b.set(2, 1, 0, "smoker[facing=west]")
    b.set(2, 1, 2, "barrel[facing=up]")
    b.set(2, 1, 3, "barrel[facing=up]")
    b.bed(-4, 1, -2, "north")
    b.bed(-3, 1, -2, "north", "white")
    b.set(-4, 1, 3, "chest[facing=east]")
    b.set(-4, 1, 2, "barrel[facing=up]")
    # The racks, and what was caught today.
    b.fish_rack(6, 3, (-5, -1), "z")
    b.fish_rack(6, 3, (1, 5), "z")
    b.set(1, 1, 6, "barrel[facing=up]")
    b.set(3, 1, 6, "barrel[facing=up]")
    b.set(-4, 1, 6, "composter[level=4]")
    b.tread((-3, 7), (5, 7))
    b.tread((4, 7), (-6, 7))
    b.firewood((-6, -5), 1, 6, "z")
    b.settle()
    return b


def furrier():
    """The furrier's longhouse: its roof comes down in front over a gallery as long as the house, in which hides dry."""
    b = Blocks(74)
    b.fill((-5, 4), 0, (-3, 2), "wood_planks")
    b.boards((-7, 6), (-5, 6), 4, "x", ridge=-1)
    b.palings((-6, 5), (-4, 3))
    b.fill((-6, 5), 0, (4, 5), "wood_planks")
    for x in (-6, -3, 1, 5):
        b.fill(x, (0, 3), 5, log())
    for x in (-6, 5):
        b.set(x, 1, 4, "wood_fence")
    b.opening(-1, 3, "south")
    for x in (-4, 2):
        b.hatch(x, 2, 3, "south")
    b.hatch(-3, 2, -4, "north")
    b.hatch(2, 2, -4, "north")
    b.hatch(-6, 2, 0, "west")
    # Hides on tables between the posts of the gallery, and barrels.
    for x, hide in ((-5, "brown_carpet"), (-4, "white_carpet"), (2, "brown_carpet"), (4, "brown_carpet")):
        b.set(x, 1, 5, slab("wood", "top"))
        b.set(x, 2, 5, hide)
    for x in (-5, 4):
        b.set(x, 1, 4, "barrel[facing=up]")
    for x in (-3, 1):
        b.set(x, 3, 4, HUNG)
    # Inside: the loom, the bench for arrows, furs and two beds.
    for x in (-4, 2):
        b.fill(x, 5, (-2, 1), log("z"))
    b.lantern(-4, 4, 0, 0)
    b.lantern(2, 4, 0, 0)
    b.set(4, 1, 0, "loom[facing=west]")
    b.set(4, 1, 2, "fletching_table")
    b.set(4, 1, 1, "barrel[facing=up]")
    b.set(4, 1, -3, "brown_wool")
    b.set(4, 2, -3, "white_wool")
    b.set(3, 1, -3, "white_wool")
    b.bed(-4, 1, -3, "west", "brown")
    b.bed(-4, 1, -1, "west", "white")
    b.set(-5, 1, 2, "chest[facing=east]")
    b.set(0, 1, -3, "barrel[facing=up]")
    b.fill((-2, 1), 1, (-1, 0), "brown_carpet")
    b.fill((-1, 0), 1, (-1, 0), "white_carpet")
    # A table on which hides are cut.
    for x, hide in ((1, "brown_carpet"), (2, "white_carpet")):
        b.set(x, 1, 2, slab("wood", "top"))
        b.set(x, 2, 2, hide)
    # The tub to soak them in.
    b.set(3, 1, 6, "water_cauldron[level=3]")
    b.tread((-3, 2), (6, 6))
    b.settle()
    return b


def quarry_shed():
    """Where timber and stone are cut: a shed with a single slope, open to its yard, a cabin at its end, and a crane of logs."""
    b = Blocks(85)
    b.fill((-4, -2), 0, (-3, 1), "wood_planks")
    b.slope((-6, 6), -5, 2, 9, "x")
    b.palings((-5, -1), (-4, 2))
    for x in range(0, 6):
        b.under_roof(x, -4)
    for z in range(-4, -1):
        b.under_roof(5, z)
    for x in (2, 5):
        b.fill(x, (0, 5), 2, log())
    b.fill((0, 5), 5, 2, log("x"))
    b.set(3, 4, 2, stairs("wood", "west", "top"))
    b.set(1, 4, 2, stairs("wood", "east", "top"))
    b.opening(-1, 0, "east")
    b.hatch(-3, (2, 3), 2, "south")
    b.hatch(-5, 2, -1, "west")
    # The cabin.
    b.bed(-4, 1, -2, "north")
    b.set(-2, 1, -3, "chest[facing=south]")
    b.set(-4, 1, 1, "barrel[facing=up]")
    b.set(-3, 1, 1, "crafting_table")
    b.fill((-4, -2), 4, 0, log("x"))
    b.lantern(-3, 3, 0, 0)
    # The bench, a log on trestles, and what was cut.
    b.tread((0, 5), (-3, 3))
    b.set(1, 1, -3, "stonecutter[facing=south]")
    b.set(2, 1, -3, "barrel[facing=up]")
    b.fill((3, 4), 1, -3, "stone")
    b.set(4, 2, -3, "andesite")
    b.set(4, 1, -2, "andesite")
    b.fill((3, 4), 0, 0, b.trampled)
    for x in (3, 4):
        b.set(x, 1, 0, "wood_fence")
    b.fill((3, 4), 2, 0, BARK % "x")
    b.set(2, 4, 1, HUNG)
    # Timber in front.
    b.tread((-5, 6), (3, 6))
    b.firewood((-5, -2), 1, (4, 5), "x")
    b.firewood((-5, -2), 2, 4, "x")
    # The crane.
    b.fill(5, (0, 7), 5, log())
    for x, z, way in ((4, 5, "east"), (6, 5, "west"), (5, 4, "south"), (5, 6, "north")):
        b.set(x, 1, z, stairs("wood", way))
    b.fill((2, 6), 8, 5, log("x"))
    b.set(4, 7, 5, stairs("wood", "east", "top"))
    b.fill(2, (5, 7), 5, "chain[axis=y]")
    b.fill((1, 3), 4, 5, BARK % "x")
    b.settle()
    return b


def hearth_house():
    """A home with its gable to the lane: the roof goes on over the door, and the flue of the stove comes out of the ridge."""
    b = Blocks(96)
    b.fill((-3, 3), 0, (-4, 2), "wood_planks")
    beam = b.boards((-6, 5), (-5, 5), 4, "z")
    b.palings((-4, 4), (-5, 3))
    b.stove(0, -1, beam - 1)
    b.smoke_box(0, (beam, beam + 2), -1)
    # The porch.
    b.fill((-4, 4), 0, (4, 5), "wood_planks")
    for x in (-4, 4):
        b.fill(x, (0, 4), 5, log())
    for x in (-2, 2):
        b.fill(x, (0, 3), 5, log())
    b.fill((-4, 4), 4, 5, log("x"))
    for s in (-1, 1):
        b.set(3 * s, 1, 5, "wood_fence")
    b.opening(0, 3, "south")
    b.hatch(0, 5, 3, "south")
    for s, side in ((-1, "west"), (1, "east")):
        b.hatch(4 * s, 2, -1, side)
    b.lantern(1, 3, 5, 0)
    b.set(3, 1, 4, stairs("wood", "north"))
    b.set(-3, 1, 4, "barrel[facing=up]")
    # Inside: the stove on beaten clay with benches beside it, and the beds behind.
    b.fill((-1, 1), 0, (-2, 0), "packed_mud")
    for z in (-3, 1):
        b.fill((-3, 3), 4, z, log("x"))
        for x in (-2, 2):
            b.lantern(x, 3, z, 0)
    b.bed(-3, 1, -3, "north")
    b.bed(3, 1, -3, "north", "white")
    b.set(-1, 1, -4, "barrel[facing=up]")
    b.set(0, 1, -4, "chest[facing=south]")
    b.set(1, 1, -4, "barrel[facing=up]")
    b.fill(-3, 1, (-1, 0), stairs("wood", "west"))
    b.fill(3, 1, (-1, 0), stairs("wood", "east"))
    b.set(3, 1, 2, "crafting_table")
    b.set(-3, 1, 2, "bookshelf")
    # Around it.
    b.firewood(6, 1, (-4, -1), "z")
    b.firewood(6, 2, (-4, -2), "z")
    b.set(-6, 1, 3, "composter[level=3]")
    b.rails((-6, -4), (-6, -3), (-6, -2), (-6, -1), (-6, 0))
    b.tread((-4, 4), (6, 6))
    b.settle()
    return b


def turf_hut():
    """The small hut: round corners and a pointed roof of boards that reaches far over its walls."""
    b = Blocks(107)
    hat = {(x, z) for x in range(-5, 6) for z in range(-5, 5) if 5 - abs(x) + 4 - z > 1 and 5 - abs(x) + z + 5 > 1}
    wall, room = rim(less(hat)), less(less(hat))
    for x, z in sorted(wall):
        b.logs(x, 3, z)
    b.cone(hat, 3)
    for x, z in room:
        b.set(x, 0, z, "wood_planks")
    b.opening(-2, 3, "south")
    b.hatch(1, 2, 3, "south")
    b.hatch(4, 2, -1, "east")
    # Inside.
    b.fill((-3, 3), 4, -1, log("x"))
    b.set(0, 3, -1, HUNG)
    b.bed(-1, 1, -3, "west")
    b.set(1, 1, -3, "barrel[facing=up]")
    b.set(2, 1, -2, "chest[facing=west]")
    b.set(3, 1, 2, "crafting_table")
    b.set(3, 1, 0, stairs("wood", "east"))
    b.fill((0, 1), 1, (-1, 0), "brown_carpet")
    b.set(-3, 1, 0, "barrel[facing=up]")
    # Around it.
    b.tread((-4, 2), (4, 5))
    b.set(2, 1, 5, "barrel[facing=up]")
    b.rails((3, 5), (4, 5), (5, 5))
    b.settle()
    return b
