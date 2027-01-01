"""A trial of three pieces of the Fremennik's villages that are closer to Rellekka in Old School RuneScape: a low timber house, a thatched hut and the market.

LOOK in fremennik_drawing.py picks them. They stand on the same ground as the pieces that they replace, with the same doors. All are our own designs: only the
kinds of walls, roofs and stalls are from there. Low walls are rough logs side by side, and there is no stone in them.
"""
import fremennik_drawing
from fremennik_drawing import BACK, STAVE
from village_drawing import HUNG, LANTERN, inward, log, rim, slab, stairs

BARK = "wood_log[axis=%s]"
# Roofs in Rellekka are as dark as the bark of the walls, below pale boards at their edges. Vanilla has no steps of bark, and the planks of spruce are as pale as
# those boards. Dark oak has the color of spruce's bark. "wood" makes the roof of the village's own planks.
BOARDS = "dark_oak"
# Steps of straw. They keep snow off, which lies on hay.
STRAW = "bamboo_mosaic"
# Cloth is carpet, which needs something below it: the thinnest pale thing there is, so that its edge is cream-colored and stands out from the snow.
HEM = "birch_trapdoor[facing=south,half=top,open=false]"
# A heap of small, gray, pointed things, as is a catch of fish: coral that died long ago, with a few buttons of stone.
CATCH = ("dead_tube_coral_fan[waterlogged=false]", "dead_bubble_coral_fan[waterlogged=false]", "dead_horn_coral_fan[waterlogged=false]",
         "stone_button[face=floor,facing=east]")
HEAP = CATCH[0]
TIP = "pointed_dripstone[thickness=tip,vertical_direction=up]"
FIRE = "campfire[facing=south,lit=true]"


class Blocks(fremennik_drawing.Blocks):
    def trampled(self, x, y, z):
        """Earth that many feet keep bare. Snow only stays on the coarse dirt."""
        n = self.noise(x, y, z, 2.6, 23)
        if n > 0.72:
            return self.pick(("coarse_dirt", 3), ("gravel", 1))
        if n < 0.27:
            return self.pick(("gravel", 4), ("dirt_path", 1))
        return self.pick(("dirt_path", 14), ("gravel", 1))

    def tread(self, cells):
        for x, z in sorted(cells):
            self.put(x, 0, z, self.trampled)

    def settle(self):
        """A path below a block would turn to dirt, and snow would lie on that."""
        for (x, y, z), block in list(self.blocks.items()):
            if y == 0 and block == "dirt_path" and self.has(x, 1, z):
                self.blocks[(x, y, z)] = "coarse_dirt"
        self.tidy()

    def stakes(self, *places):
        """Sharpened logs: (x, z, how high)."""
        for x, z, high in places:
            self.fill(x, (1, high), z, BARK % "y")
            self.set(x, high + 1, z, TIP)

    def rails(self, *places):
        for x, z in places:
            self.set(x, 1, z, "wood_fence")

    def stall(self, x0, z0, wide, deep, goods):
        """An open table of boards on four thin posts, which also carry the cloth over it. goods: {(x, z) from its corner: block}."""
        for dx in range(wide):
            for dz in range(deep):
                x, z = x0 + dx, z0 + dz
                self.set(x, 4, z, "white_carpet")
                if dx in (0, wide - 1) and dz in (0, deep - 1):
                    self.fill(x, (1, 3), z, "wood_fence")
                    continue
                self.set(x, 1, z, slab("wood", "top"))
                self.set(x, 3, z, HEM)
                if (dx, dz) in goods:
                    self.set(x, 2, z, goods[(dx, dz)])

    def catch(self, x, y, z):
        return self.r.choice(CATCH)


def hearth_house():
    """A long, low house of upright logs. Its boards lie along the ridge, two courses for each block that they rise, between pale beams that cross at the ends."""
    b = Blocks(96)
    b.fill((-5, 5), 0, (-3, 3), BARK % "y")
    b.fill((-4, 4), 0, (-2, 2), "wood_planks")
    b.shell((-5, 5), (-3, 3), (1, 4), BARK % "y")
    # The gables, and a few logs that lost their bark.
    for x in (-5, 5):
        b.fill(x, 5, (-1, 1), BARK % "y")
    for x, z in ((-4, 3), (2, 3), (4, 3), (-5, -2), (-5, 1), (5, -2), (5, 2), (-4, -3), (-1, -3), (0, -3), (3, -3)):
        b.fill(x, (1, 4), z, log("y", "stripped_wood_wood"))
    # Every other course is a step and a slab, so that the roof is half as steep as usual.
    for x in range(-6, 7):
        end = abs(x) == 6
        kind = "wood" if end else BOARDS
        for s, way in ((-1, "south"), (1, "north")):
            b.set(x, 4, 4 * s, stairs(kind, way))
            b.set(x, 5, 3 * s, slab(kind))
            b.set(x, 5, 2 * s, stairs(kind, way))
            b.set(x, 6, s, slab(kind))
            if end:
                b.set(x, 4, 3 * s, slab("wood", "top"))
                b.set(x, 5, s, slab("wood", "top"))
                # The boards of the gable cross above it.
                b.set(x, 6, s, "wood_planks")
                b.set(x, 7, s, stairs("wood", way, "top"))
                b.set(x, 8, 2 * s, stairs("wood", BACK[way]))
        b.set(x, 6, 0, "wood_planks" if end else BARK % "x")
        b.set(x, 7, 0, slab(kind))
    for x in (-6, 6):
        b.set(x, 5, 0, log("x"))
    # Posts below the eaves, and the door between pale boards.
    for x in (-5, 5):
        for z in (-4, 4):
            b.fill(x, (1, 3), z, BARK % "y")
    for x in (-1, 1):
        b.fill(x, (1, 4), 3, STAVE)
    b.door(0, 1, 3, "north")
    b.set(0, 3, 3, STAVE)
    b.set(0, 4, 3, log("x"))
    b.window(-3, 2, 3, "south", shutters="wood")
    b.window(2, 2, -3, "north", shutters="wood")
    b.window(5, 2, 0, "east", shutters="wood")
    # Inside: the hearth on beaten clay, beds at one end and the stores at the other.
    b.fill((0, 2), 0, (-2, 0), "packed_mud")
    b.set(1, 1, -1, FIRE)
    for x in (-2, 3):
        b.fill(x, 5, (-1, 1), log("z"))
        b.lantern(x, 4, 0, 0)
    b.bed(-3, 1, -2, "west")
    b.bed(-3, 1, 0, "west", "white")
    b.set(-4, 1, -1, "barrel[facing=up]")
    b.set(-4, 1, 2, "bookshelf")
    b.fill((-2, -1), 1, (-1, 0), "brown_carpet")
    b.set(4, 1, -2, "chest[facing=west]")
    b.set(4, 1, 2, "crafting_table")
    b.set(4, 1, -1, "barrel[facing=up]")
    b.set(4, 1, 1, "barrel[facing=up]")
    b.fill((2, 3), 1, 2, stairs("wood", "south"))
    # Around it.
    b.tread((x, z) for x in range(-5, 6) for z in (4, 5, 6) if z < 6 or abs(x) < 3)
    b.firewood((2, 4), 1, 4, "x")
    b.set(3, 2, 4, BARK % "x")
    b.set(-3, 1, 5, "composter[level=3]")
    b.rails((-6, 6), (-5, 6), (-4, 6), (-3, 6))
    b.stakes((5, 6, 1), (6, 6, 2), (6, 5, 1))
    b.rails((-4, -6), (-3, -6), (-2, -6), (-1, -6), (0, -6))
    b.firewood((1, 3), 1, -5, "x")
    b.settle()
    return b


def less(cells):
    return cells - rim(cells)


def turf_hut():
    """A round-cornered hut of upright logs below a hat of straw that reaches far over them. Nothing in it burns but lanterns, as hay catches fire."""
    b = Blocks(107)
    hat = {(x, z) for x in range(-5, 6) for z in range(-5, 5) if 5 - abs(x) + 4 - z > 1 and 5 - abs(x) + z + 5 > 2}
    rings = [hat]
    while rings[-1]:
        rings.append(less(rings[-1]))
    wall, room = rim(rings[1]), rings[2]
    for x, z in wall:
        b.fill(x, (0, 4), z, BARK % "y")
    for x, z in room:
        b.set(x, 0, z, "wood_planks")
    for x, z in ((-4, 0), (-4, -2), (1, -4), (-1, -4), (4, 1), (3, 3)):
        b.fill(x, (1, 4), z, STAVE)
    # The straw: ring by ring steeper at its edge than at its top. Between the bales lie steps of straw, which stay free of snow. None are near a corner, as
    # steps that only meet at their edges leave a gap.
    for k, y in ((0, 4), (1, 5), (2, 6)):
        ring = rim(rings[k])
        corners = {(x, z) for x, z in ring if any((x + s, z) not in rings[k] for s in (-1, 1)) and any((x, z + s) not in rings[k] for s in (-1, 1))}
        for x, z in sorted(ring):
            near = any((x + dx, z + dz) in corners for dx in (-1, 0, 1) for dz in (-1, 0, 1))
            is_step = not near and b.noise(x, y, z, 1.5, 27) < 0.5
            b.set(x, y, z, stairs(STRAW, inward(x, z + 0.5)) if is_step else "hay_block[axis=y]")
    for x, z in rings[3]:
        b.set(x, 6, z, "hay_block[axis=x]")
        b.set(x, 7, z, "hay_block[axis=x]" if (x, z) in rings[4] else slab(STRAW))
    for x, z in rings[4]:
        b.set(x, 8, z, slab(STRAW))
    b.door(-2, 1, 3, "north")
    b.set(-2, 3, 3, STAVE)
    b.set(-2, 4, 3, log("x"))
    b.fill(-1, (1, 4), 3, STAVE)
    b.window(1, 2, 3, "south", shutters="wood")
    b.window(4, 2, -1, "east", shutters="wood")
    # Inside.
    b.fill((-3, 3), 5, -1, log("x"))
    b.set(0, 4, -1, HUNG)
    b.bed(-1, 1, -3, "west")
    b.set(1, 1, -3, "barrel[facing=up]")
    b.set(2, 1, -2, "chest[facing=west]")
    b.set(3, 1, 2, "crafting_table")
    b.set(3, 1, 0, stairs("wood", "east"))
    b.fill((0, 1), 1, (-1, 0), "brown_carpet")
    b.set(-3, 1, 0, "barrel[facing=up]")
    # Around it.
    b.tread((x, z) for x in range(-4, 3) for z in (4, 5))
    b.set(2, 1, 5, "barrel[facing=up]")
    b.set(2, 2, 5, HEAP)
    b.rails((3, 5), (4, 5), (5, 5), (5, 4))
    b.settle()
    return b


def square():
    """The market: tables below plain cloth around a fire, on earth that everybody tramples, with a bell in a frame beside it."""
    b = Blocks(11)
    for x in range(-9, 10):
        for z in range(-9, 10):
            lane = min(abs(x), abs(z)) <= 1
            if lane or max(abs(x), abs(z)) + 0.5 * min(abs(x), abs(z)) < 11.5 + 3 * (b.noise(x, 0, z, 3.0, 41) - 0.5):
                b.set(x, 0, z, b.trampled)
    # The fire, and logs to sit on.
    b.set(0, 1, 0, FIRE.replace("]", ",signal_fire=true]"))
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
    # Two tables with the catch, one with hides, and one that has been sold empty but for a pot.
    fish = {(dx, dz): b.catch for dx in range(5) for dz in range(3)}
    b.stall(3, -8, 5, 3, {**fish, (2, 2): LANTERN})
    b.stall(-7, 5, 5, 3, {**fish, (3, 1): LANTERN})
    b.stall(-8, -7, 3, 5, {(1, 1): "brown_carpet", (2, 1): "brown_carpet", (1, 2): "brown_carpet", (0, 2): "white_carpet", (1, 3): "brown_carpet",
                           (2, 3): "brown_carpet", (2, 2): "flower_pot", (1, 0): LANTERN})
    b.stall(6, 3, 3, 5, {(1, 1): "brown_wool", (1, 2): "white_wool", (0, 3): "flower_pot", (1, 4): LANTERN})
    for x, z in ((2, -7), (8, -6), (-8, 6), (-2, 6)):
        b.set(x, 1, z, "barrel[facing=up]")
        b.set(x, 2, z, HEAP)
    b.set(-5, 1, -7, "barrel[facing=up]")
    b.set(-4, 1, -7, "barrel[facing=south]")
    # Rails at the corners, and stakes against whatever comes out of the snow.
    b.rails((-9, 3), (-9, 4), (-9, 5), (-9, 6), (-9, 7), (-8, 7), (-8, 8))
    b.rails((3, 9), (4, 9), (5, 9), (6, 9), (7, 9))
    b.rails((9, -3), (9, -4), (9, -5), (9, -6))
    b.stakes((-9, -8, 2), (-9, -7, 1), (-8, -9, 1), (-7, -9, 2), (-6, -9, 1), (9, 9, 2), (8, 9, 1), (9, -9, 2), (8, -9, 1), (9, -8, 1))
    b.settle()
    return b


# What replaces the pieces of fremennik_buildings.py by the same names.
HOUSES = {"hearth_house": hearth_house, "turf_hut": turf_hut}
