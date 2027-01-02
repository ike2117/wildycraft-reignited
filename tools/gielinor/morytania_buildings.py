"""The buildings of Morytania's villages, after Canifis in Old School RuneScape: low chamfered houses on stilts, a tavern of two storeys with a terrace, and a hall
for the altar that is made as they are. They are our own designs: only the kinds of walls, stilts and roofs are from there.

Each function draws one with its front to the south (+z) around its own middle; y 0 is the ground. morytania_village.py says how much ground each has.
"""
from morytania_drawing import EDGE, HUNG, LANTERN, Blocks, House, bottles, cut_rect, grown, log, rim, ring_of_stairs, slab, stairs


def yard(h, area, *lines, grass=0.75):
    """The ground around a house, with a path to its steps."""
    h.b.soil(area, h.b.worn(*lines), h.cells | h.trodden, grass)
    return h.b


def square():
    """The green in the middle: a winding crossing, a bell, a signpost and the old dead tree."""
    b = Blocks(11)
    b.claw_tree(-5, -4)
    b.bell(3, -5)
    b.signpost(7, 4)
    for x, z, arm in ((-3, 4, "east"), (3, -3, "west"), (6, 3, "south"), (-7, -2, "south")):
        b.lamp(x, z, arm)
    for x, z in ((7, -7), (8, -5), (-5, 7), (-7, 5), (4, 8)):
        b.mushroom(x, z)
    b.fill(7, 1, 7, "barrel[facing=up]")
    b.fill(8, (1, 2), 7, "barrel[facing=up]")
    b.fill(8, 1, 6, "barrel[facing=south]")
    # Logs to sit on.
    b.fill((-7, -6), 1, 3, log("x"))
    way = b.worn(([(0, -9), (0.9, -5), (-0.5, 0), (0.6, 5), (0, 9)], 1.7), ([(-9, 0), (-5, 0.7), (0, 0), (5, -0.6), (9, 0)], 1.7))

    def crossing(x, z):
        # As wide at every side as the lane that follows.
        return -1 if max(abs(x), abs(z)) == 9 and min(abs(x), abs(z)) <= 1 else way(x, z)
    b.soil((-9, -9, 9, 9), crossing)
    return b


def chapel():
    """The hall with the altar, the tallest of the houses: two rows of panels below one roof, with a lantern on its ridge, and a narrower end for the altar."""
    nave, apse = cut_rect(-6, -5, 6, 5, sw=2, se=2), cut_rect(-4, -10, 4, -3, nw=2, ne=2)
    h = House(5, nave | apse, 3)
    b, y = h.b, h.stand
    posts = {(4, 5), (2, 5), (-2, 5), (-4, 5), (-6, 3), (6, 3), (-6, -1), (6, -1), (-6, -5), (6, -5), (-4, -5), (4, -5), (-4, -8), (4, -8), (-2, -10), (2, -10)}
    h.stilts(posts, [(x, z) for x in (-2, 2) for z in (-7, -2, 2)])
    for high in (3, 7, 11):
        h.beams(high)
    h.planks(3)
    h.storey(posts, (4, 6))
    h.storey(posts, (8, 10))
    h.plate(7)
    h.plate(11)
    h.rafters(posts, 11)
    top = h.roof(12)
    turret(b, top)
    # Stars over the door and behind the altar.
    for z, inwards, low in ((5, -1, 8), (-10, 1, 8)):
        for x, high in ((0, low), (-1, low + 1), (0, low + 1), (1, low + 1), (0, low + 2)):
            b.set(x, high, z, "willow_star_window[axis=x]")
            b.drop(x, high, z + inwards)
    for s in (-1, 1):
        for z in (1, -3):
            h.window(6 * s, z, 5, False)
            h.window(6 * s, z, 9)
    h.doorway(0, 5, y)
    h.steps((-1, 1), 6)
    for s, arm in ((-1, "west"), (1, "east")):
        b.lamp(4 * s, 8, arm)
    chapel_inside(h)
    return yard(h, (-9, -11, 9, 11), ([(0, 9), (0.3, 10), (0, 11)], 1.7))


def turret(b, top):
    """A small lantern in the middle of a flat roof, whose light one sees from afar."""
    plan = cut_rect(-1, -2, 1, 0)
    b.fill((-1, 1), top, (-2, 0), "willow_planks")
    for x, z in plan - {(0, -1)}:
        b.fill(x, (top + 1, top + 2), z, log() if x and z != -1 else "willow_star_window[axis=%s]" % ("z" if x else "x"))
    b.set(0, top + 1, -1, LANTERN)
    for (x, z), way in ring_of_stairs(rim(grown(plan)), plan).items():
        b.set(x, top + 3, z, stairs("deepslate_brick", way))
    b.fill((-1, 1), top + 3, (-2, 0), "deepslate_bricks")
    b.set(0, top + 4, -1, slab("deepslate_brick"))


def chapel_inside(h):
    b, y = h.b, h.stand
    # The altar on its dais, which goes one further than it, for who looks after it.
    dais = {(x, z) for x, z in h.inside if z <= -7}
    for x, z in dais:
        b.set(x, y, z, "willow_planks")
    for x in range(-2, 3):
        b.set(x, y, -6, stairs("willow", "north"))
    b.set(0, y + 1, -8, "prayer_altar[facing=south]")
    for s in (-1, 1):
        b.set(s, y + 1, -8, "white_candle[candles=3,lit=false]")
        b.banner(2 * s, y + 2, -7, "west" if s > 0 else "east", "red")
    h.ties((-2, 2), 11)
    for x, z in ((-2, 1), (2, 1), (-2, -4), (2, -4)):
        b.lantern(x, 10, z, 2)
    # A runner that ends well before the door, and benches beside it.
    for z in range(-5, 3):
        b.set(0, y, z, "red_carpet")
        for s in (-1, 1):
            b.put(s, y, z, "brown_carpet")
    for z in (2, 0, -2):
        for x in (2, 3):
            for s in (-1, 1):
                if (x * s, z) in h.inside:
                    b.set(x * s, y, z, stairs("willow", "south"))
    # Who looks after it sleeps in the corner.
    b.bed(4, y, -2, "north", "red")
    b.set(-4, y, -3, "chest[facing=east]")
    b.fill(-4, (y, y + 1), -2, "bookshelf")
    b.set(4, y, -1, "barrel[facing=up]")
    b.set(4, y + 1, -1, LANTERN)


def tavern():
    """Two long storeys under one roof, after the Hair of the Dog. The right half comes forward, and a terrace on posts fills the corner before the left half."""
    h = House(8, cut_rect(-10, -6, 10, 1, nw=3, ne=3) | cut_rect(-2, -6, 10, 6, ne=3, sw=2, se=2), 2)
    b = h.b
    shared = {(0, 6), (8, 6), (10, 4), (10, 1), (10, -3), (7, -6), (3, -6), (-1, -6), (-4, -6), (-7, -6), (-10, -3), (-10, 1), (-6, 1), (-2, 1), (-2, 4)}
    ground, upper = shared | {(3, 6), (5, 6)}, shared | {(4, 6)}
    h.stilts(ground)
    for y in (2, 6, 10):
        h.beams(y)
    h.planks(2)
    h.planks(6, log("x"))
    h.storey(ground, (3, 5))
    h.storey(upper, (7, 9))
    h.plate(10)
    h.rafters(upper, 10)
    h.roof(11)
    for x, z in ((1, 6), (6, 6)):
        h.window(x, z, 4, False, 2)
    for y, places in ((4, ((-8, 1), (-4, 1), (10, -1), (1, -6), (5, -6), (-10, -1))),
                      (8, ((-8, 1), (2, 6), (6, 6), (10, -1), (1, -6), (5, -6), (-10, -1)))):
        for x, z in places:
            h.window(x, z, y)
    h.doorway(4, 6, 3)
    h.steps((3, 5), 7)
    b.set(4, 6, 7, "willow_fence")
    b.set(4, 5, 7, HUNG)
    b.fill(8, 5, (7, 8), "willow_fence")
    b.set(8, 4, 8, "willow_hanging_sign[rotation=4,attached=true]")
    terrace(h)
    tavern_inside(h)
    b.mushroom(-9, 8)
    return yard(h, (-11, -7, 11, 9), ([(4, 9), (4, 10)], 1.9))


def terrace(h):
    b = h.b
    deck = {(x, z) for x in range(-10, 0) for z in range(2, 7)} - h.cells
    for x, z in deck:
        b.set(x, 6, z, log("x") if z == 6 else log("z") if x == -10 else "willow_planks")
        if z == 6 or x == -10:
            b.set(x, 7, z, "willow_fence")
    for x in (-10, -6, -2):
        b.fill(x, (0, 5), 6, log())
        for side, way in ((-1, "east"), (1, "west")):
            if (x + side, 6) in deck:
                b.set(x + side, 5, 6, stairs("willow", way, "top"))
    b.set(-10, 5, 5, stairs("willow", "south", "top"))
    b.set(-10, 5, 2, stairs("willow", "north", "top"))
    h.doorway(-4, 1, 7)
    b.set(-9, 7, 4, stairs("willow", "west"))
    b.set(-8, 7, 4, "barrel[facing=up]")
    b.set(-7, 7, 4, stairs("willow", "east"))
    b.set(-4, 5, 4, HUNG)


def tavern_inside(h):
    b = h.b
    # The long dark bar with its red stools, and bottles behind it.
    b.fill((1, 8), 3, -2, "willow_wood[axis=y]")
    for x in (2, 4, 6, 8):
        h.stool(x, 0)
    h.shelf((0, 7), -4, bottles("green", "purple", "light_blue", "red", "lime", "blue"))
    b.set(8, 3, -3, "brewing_stand")
    for x in (3, 7):
        b.set(x, 4, -2, "yellow_candle[candles=3,lit=false]")
    b.set(5, 4, -2, LANTERN)
    h.lights(5, (1, -1), (7, 2), (-4, -2), (-7, -1))
    h.rug((-4, -1), (-2, -1))
    h.table((1, 3), 3)
    h.table((6, 8), 3)
    h.stool(7, 2)
    # The way up.
    for i in range(4):
        b.set(-5 + i, 3 + i, -4, stairs("willow", "east"))
        b.fill(-5 + i, (3, 2 + i), -4, "willow_planks")
    for x in (-5, -4, -3):
        b.drop(x, 6, -4)
        b.set(x, 7, -3, "willow_fence")
    h.stand = 7
    for x in (1, 4, 7):
        b.bed(x, 7, -3, "north", "red")
        b.set(x + 1, 7, -4, "barrel[facing=up]")
    h.rug((1, 7), (0, 3))
    b.set(8, 7, 1, "chest[facing=west]")
    h.ties((-6, -2, 4), 10)
    h.lights(9, (-6, -1), (-2, -2), (4, 1))


def butcher():
    """The butcher's shop on high stilts, after Rufus' Meat Emporium: a bay comes forward at the left, and a hide hangs beside the doors."""
    h = House(5, cut_rect(-6, -8, 1, 4, nw=3, sw=2, se=2) | cut_rect(0, -7, 6, 2), 3)
    b, y = h.b, h.stand
    h.raise_hall({(6, 2), (4, 2), (1, 2), (-1, 4), (-4, 4), (-6, 2), (-6, -2), (-6, -5), (-3, -8), (1, -8), (3, -7), (6, -7), (6, -3)}, [(-2, -4), (-2, 0), (2, -4), (2, -1)])
    for x, z in ((6, -1), (-6, 0), (-6, -3), (-1, -8)):
        h.window(x, z, 5)
    h.window(6, -5, 5)
    h.doorway(2, 2, y)
    h.doorway(3, 2, y, "right")
    h.steps((2, 3), 3)
    # The hide that hangs from a pole beside the door of Canifis's shops.
    b.set(4, 6, 3, log("z"))
    b.set(4, 6, 4, "white_wall_banner[facing=south]")
    h.ties((-2, 2), 7)
    h.lights(6, (-2, -4), (-2, 0), (2, -4), (2, -1))
    h.table((-4, -2), 1)
    h.table((-1, 1), -2)
    b.set(0, y + 1, -2, "white_carpet")
    h.rug((-2, 2), (-4, -1))
    h.crates((-2, -6, 1), (-1, -6, 2), (0, -6, 1))
    b.fill(-4, (y, y + 1), -3, "bookshelf")
    b.set(-4, y, -1, "smoker[facing=east]")
    b.set(-4, y, 0, "barrel[facing=up]")
    b.set(-3, y, -5, "chest[facing=east]")
    b.bed(4, y, -4, "north", "red")
    b.fill(3, (y, y + 1), -5, "bookshelf")
    b.mushroom(5, 5)
    return yard(h, (-7, -9, 7, 7), ([(2.5, 6), (2.5, 8)], 1.7))


def counting_house():
    """Where money is changed, after the bank: many corners, and a counter with panes between those who count and those who wait."""
    h = House(17, cut_rect(-6, -6, 6, 1, nw=3, ne=3) | cut_rect(-6, -3, 1, 3, se=3), 3)
    b, y = h.b, h.stand
    h.raise_hall({(-6, 3), (-2, 3), (1, 1), (4, 1), (6, 1), (6, -3), (3, -6), (0, -6), (-3, -6), (-6, -3), (-6, 0)}, [(-3, -2), (1, -2), (4, -1)])
    for x, z in ((6, -1), (-6, 2), (-6, -2), (-1, -6), (2, -6)):
        h.window(x, z, 5)
    h.window(2, 1, 5, True, 2)
    h.doorway(-4, 3, y)
    h.steps((-5, -3), 4)
    # The counter, with a way through at its right end.
    for x in range(-4, 3):
        b.set(x, y, -2, "willow_wood[axis=y]")
        b.set(x, y + 1, -2, log() if x in (-4, -1, 2) else "glass_pane[east=true,west=true]")
        b.set(x, y + 2, -2, "stripped_willow_log[axis=x]")
    b.set(-1, y, -4, "lectern[facing=north]")
    b.set(1, y, -4, "cartography_table")
    b.set(0, y, -4, "barrel[facing=up]")
    b.set(0, y + 1, -4, "white_candle[candles=2,lit=false]")
    b.set(-2, y, -4, "chest[facing=south]")
    b.bed(-4, y, -3, "east", "red")
    h.crates((2, -4, 2))
    h.table((1, 3), -1)
    h.rug((-4, -1), (-1, 0))
    h.lights(6, (-3, -3), (1, -3), (-2, 0), (4, -1))
    h.ties((-3, 1), 7)
    b.mushroom(5, 4)
    b.mushroom(3, 3)
    return yard(h, (-7, -7, 7, 7), ([(-4, 7), (-4, 8)], 1.9))


def haberdasher():
    """The tailor's long house, after Barker's: both ends are cut, white cloth hangs beside the door, and there is a tub in which hides are soaked."""
    h = House(23, cut_rect(-6, -5, 6, 2, nw=3, ne=2, se=2), 3)
    b, y = h.b, h.stand
    h.raise_hall({(-6, 2), (-4, 2), (-2, 2), (1, 2), (4, 2), (6, 0), (6, -3), (4, -5), (1, -5), (-3, -5), (-6, -2)}, [(-3, -2), (0, -2), (3, -2)])
    for x, z in ((0, 2), (3, 2), (6, -2), (-6, 0), (3, -5), (-1, -5)):
        h.window(x, z, 5)
    h.doorway(-3, 2, y)
    h.steps((-4, -2), 3)
    b.set(-1, 6, 3, log("z"))
    b.set(-1, 6, 4, "white_wall_banner[facing=south]")
    h.ties((-3, 1), 7)
    h.lights(6, (-3, -2), (1, -1))
    b.set(-4, y, -1, "water_cauldron[level=3]")
    b.set(-4, y, 0, "barrel[facing=up]")
    b.set(-2, y, -3, "loom[facing=south]")
    # Rolls of cloth on a shelf, and a table on which it is cut.
    h.crates((-1, -3, 1), (0, -3, 1), (1, -3, 1))
    for x, colour in ((-1, "red"), (0, "white"), (1, "brown")):
        b.set(x, y + 1, -3, colour + "_wool")
    h.table((-1, 1), -1)
    b.set(0, y + 1, -1, "white_carpet")
    h.rug((-2, 2), (-2, 0))
    b.bed(3, y, -2, "north", "red")
    b.bed(4, y, -1, "north", "brown")
    b.set(4, y, 0, "chest[facing=west]")
    b.mushroom(5, 4)
    return yard(h, (-7, -6, 7, 6), ([(-3, 6), (-3, 7)], 1.9))


def smithy():
    """The smith's house: a cabin, and beside it under the same roof an open forge on a deck, with a stack of dark stone."""
    cabin, whole = cut_rect(-6, -6, 0, 4, nw=2, sw=2), cut_rect(-6, -6, 6, 4, nw=2, sw=2, ne=2)
    h = House(41, cabin, 2)
    b, y = h.b, h.stand
    posts = {(-4, 4), (-2, 4), (0, 4), (-6, 2), (-6, -1), (-6, -4), (-4, -6), (-2, -6), (0, -6), (0, -3), (0, 1)}
    h.stilts(posts, [(-3, -1)])
    h.beams(2)
    h.planks(2)
    h.storey(posts, (3, 5))
    h.beams(6)
    h.plate(6)
    h.rafters({each for each in posts if each[0] < 0 or each[1] == 4}, 6)
    forge(h, whole - cabin)
    h.roof(7, whole)
    stack(b)
    h.window(-3, 4, 4)
    h.window(-1, 4, 4, False)
    for x, z in ((-6, 0), (-6, -3), (-3, -6)):
        h.window(x, z, 4)
    h.doorway(0, -1, y)
    h.steps((2, 4), 5)
    # The cabin.
    b.bed(-3, y, -3, "north", "red")
    b.set(-2, y, -4, "chest[facing=south]")
    b.set(-4, y, 0, "crafting_table")
    b.set(-4, y, 1, "barrel[facing=up]")
    b.set(-2, y, 2, "fletching_table")
    h.rug((-4, -3), (-2, 1))
    h.lights(5, (-3, 0))
    h.ties((-3,), 6)
    h.cells = whole
    return yard(h, (-7, -7, 7, 7), ([(3, 7), (3, 8)], 1.9))


def forge(h, deck):
    """The open half: its deck on stilts, posts that carry the roof, rails, and what the smith works with."""
    b, y = h.b, h.stand
    edge = {(x, z) for x, z in deck if x == 6 or z == 4 or (x, z) in rim(deck) and z < -3}
    for x, z in deck:
        b.set(x, 2, z, log("z") if x == 6 else log("x") if z == 4 else "polished_deepslate")
    for x, z in ((6, 4), (6, 0), (6, -4), (4, -6)):
        b.fill(x, (0, 6), z, log())
    for x, z in ((1, 4), (5, 4), (6, 2), (6, -2)):
        b.set(x, 1, z, "willow_fence")
    for x, z in edge:
        if z == 4 or x == 6:
            b.set(x, 6, z, log("x" if z == 4 and x < 6 else "z"))
            if not b.has(x, y, z) and not 2 <= x <= 4:
                b.set(x, y, z, "willow_fence")
        else:
            b.fill(x, (3, 6), z, "willow_planks")
    for x, z, way in ((2, 4, "west"), (4, 4, "east"), (6, 1, "north"), (6, 3, "south"), (6, -1, "south"), (6, -3, "north")):
        b.set(x, 5, z, stairs("willow", way, "top"))
    b.set(1, y, 1, "smithing_table")
    b.set(1, y, 2, "grindstone[face=floor,facing=east]")
    b.set(4, y, 0, "anvil[facing=east]")
    b.set(5, y, -2, "water_cauldron[level=3]")
    b.set(5, y, 2, "barrel[facing=up]")
    b.fill(1, y, (-4, -3), "coal_block")
    b.set(1, y + 1, -4, "coal_block")
    for z in (-1, 2):
        b.fill((1, 5), 6, z, log("x"))
    for x, z in ((3, 2), (3, -1)):
        b.set(x, 5, z, HUNG)


def stack(b):
    """The smith's hearth of dark stone at the back wall, whose stack goes up through the roof."""
    def stone(x, y, z):
        return "cobbled_deepslate" if b.noise(x, y, z, 2.4, 7) > 0.5 else "deepslate_bricks"
    b.fill((2, 4), (0, 6), (-6, -5), stone)
    b.fill((2, 4), (7, 9), (-6, -5), stone)
    b.fill((2, 4), 10, (-6, -5), slab("deepslate_brick"))
    b.fill(3, (10, 11), (-6, -5), stone)
    b.fill(3, 12, (-6, -5), slab("deepslate_brick"))
    b.set(3, 3, -5, "blast_furnace[facing=south]")
    b.set(3, 4, -5, "iron_bars")
    b.set(3, 5, -4, stairs("cobbled_deepslate", "north", "top"))
    for x in (2, 4):
        b.set(x, 5, -4, stairs("cobbled_deepslate", "north", "top"))
        b.set(x, 3, -4, "cobbled_deepslate_wall")


def general_store():
    """The long low shop, after Fidelio's: shelves along its whole back wall, a runner, and a muddy yard at its side where things are left to rot."""
    h = House(31, cut_rect(-7, -5, 4, 3, nw=2, ne=2), 2)
    b, y = h.b, h.stand
    h.raise_hall({(-7, 3), (-4, 3), (-2, 3), (1, 3), (4, 3), (4, 0), (4, -3), (2, -5), (-1, -5), (-5, -5), (-7, -3), (-7, 0)}, [(-4, -1), (1, -1)])
    for x, z in ((-7, 2), (-7, -1), (4, -1), (4, 2)):
        h.window(x, z, 4)
    h.window(-6, 3, 4, True, 2)
    h.window(2, 3, 4, True, 2)
    h.doorway(-3, 3, y)
    h.steps((-4, -2), 4)
    h.ties((-4, 1), 6)
    h.lights(5, (-4, 0), (1, 0))
    h.shelf((-4, 1), -3, bottles("red", "light_blue", "brown", "green", "white", "purple"))
    b.bed(2, y, -1, "north", "red")
    b.bed(-5, y, -1, "north", "brown")
    h.table((-2, 0), -1)
    h.rug((-3, 1), (0, 0))
    b.set(2, y, 1, "stonecutter[facing=west]")
    b.set(1, y, 1, "chest[facing=north]")
    b.set(-5, y, 1, "barrel[facing=up]")
    # The yard.
    for x in range(5, 9):
        for z in range(-6, 7):
            if b.noise(x, 0, z, 2.6, 23) > 0.36:
                b.set(x, 0, z, EDGE)
    b.set(6, 1, -2, "composter[level=5]")
    b.fill(7, 1, -3, "barrel[facing=up]")
    b.fill(7, (1, 2), -4, "barrel[facing=up]")
    b.snag(6, 2)
    b.mushroom(7, 4)
    for z in (-5, -4, -3, -2, -1, 0):
        b.put(8, 1, z, "willow_fence")
    b.fill((6, 8), 1, -5, "willow_fence")
    return yard(h, (-8, -6, 8, 6), ([(-3, 6), (-3, 7)], 1.9), grass=0.5)


def stilt_cottage():
    """The smallest home, on high stilts. Its steps go down along its front, as there is little ground before it."""
    h = House(57, cut_rect(-4, -4, 4, 2, nw=1, ne=1, se=1), 3)
    b, y = h.b, h.stand
    h.raise_hall({(-4, 2), (-1, 2), (1, 2), (3, 2), (4, 1), (4, -3), (3, -4), (0, -4), (-3, -4), (-4, -3)} , [(0, -1)])
    for x, z in ((4, -1), (-4, -1), (-3, 2)):
        h.window(x, z, 5)
    h.window(-2, -4, 5, False)
    h.doorway(0, 2, y)
    # A landing before the door, and steps down to the west.
    b.fill((0, 1), 3, 3, log("x"))
    b.fill(1, (1, 2), 3, "willow_fence")
    b.set(1, 4, 3, "willow_fence")
    for i in range(3):
        b.set(-1 - i, 3 - i, 3, stairs("willow", "east"))
    h.trodden |= {(x, 3) for x in range(-3, 2)}
    b.bed(-1, y, -2, "west", "red")
    b.bed(1, y, -2, "east", "brown")
    b.set(0, y, -2, "chest[facing=south]")
    b.set(2, y, 0, "crafting_table")
    b.set(-2, y, 0, "barrel[facing=up]")
    b.set(-2, y + 1, 0, "potted_fern")
    h.lights(6, (0, -1))
    h.ties((0,), 7)
    h.rug((-1, 1), (-1, -1))
    b.mushroom(4, 4)
    return yard(h, (-5, -5, 5, 5), ([(-5, 3.4), (-4, 4), (0, 4.6), (0, 6)], 0.9))
