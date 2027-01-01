"""What the buildings of the Fremennik's villages are drawn with, on top of village_drawing.py: walls of rough upright logs, low roofs of boards whose ends
cross like horns, hats of thatch, and the racks, tables and stakes around them. All of the wood is spruce, as no other tree grows there.
"""
import village_drawing
from village_drawing import AIR, WAYS, rim, slab, span, stairs

BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
# Rough logs. They always have their bark, whatever the village does with its beams: see `barked` in village_drawing.py.
BARK = "wood_log[axis=%s]"
# Logs that lost it, and boards that stand upright.
STAVE = "stripped_wood_wood[axis=y]"
FIRE = "campfire[facing=south,lit=true,signal_fire=true]"
TIP = "pointed_dripstone[thickness=tip,vertical_direction=up]"
# Below cloth, which is carpet and needs something to lie on: the thinnest thing there is.
HEM = "wood_trapdoor[facing=south,half=top,open=false]"
FISH = "stone_button[face=floor,facing=%s]"


def trap(facing, half="top", opened=False):
    return "wood_trapdoor[facing=%s,half=%s,open=%s]" % (facing, half, str(opened).lower())


def screen(out):
    """A panel that stands upright at the side of its block that looks `out`."""
    return trap(BACK[out], "bottom", True)


def place(axis, t, s):
    """X and Z from how far something is along a ridge and aside of it."""
    return (s, t) if axis == "z" else (t, s)


def less(cells):
    """What is left of some cells without their rim."""
    return cells - rim(cells)


class Blocks(village_drawing.Blocks):
    """A set of blocks to draw in, with the shapes and materials of the north."""

    # ---- Ground ----

    def snowy_track(self, x, y, z):
        """A lane. Snow lies neither on trodden ground nor on gravel, of which there are only flecks: a strip of it makes two tracks of one lane."""
        return self.pick(("gravel", 1), ("dirt_path", 2)) if self.noise(x, y, z, 2.2, 13) > 0.7 else "dirt_path"

    def trampled(self, x, y, z):
        """Earth that many feet keep bare. Snow only stays on the coarse dirt."""
        n = self.noise(x, y, z, 2.6, 23)
        if n > 0.72:
            return self.pick(("coarse_dirt", 3), ("gravel", 1))
        if n < 0.27:
            return self.pick(("gravel", 4), ("dirt_path", 1))
        return self.pick(("dirt_path", 14), ("gravel", 1))

    def tread(self, xs, zs):
        """Trodden ground before a building, without its corners."""
        for x in span(xs):
            for z in span(zs):
                if not (x in xs and z == zs[1]):
                    self.put(x, 0, z, self.trampled)

    def settle(self):
        """To be called last. A path below a block would turn to dirt, and snow would lie on that. Nothing is drawn as air."""
        for (x, y, z), block in list(self.blocks.items()):
            if y == 0 and block == "dirt_path" and self.has(x, 1, z):
                self.blocks[(x, y, z)] = "coarse_dirt"
        for pos in [pos for pos, block in self.blocks.items() if block == AIR]:
            self.drop(*pos)

    # ---- Walls ----

    def logs(self, x, high, z):
        """One upright log of a wall, from the ground to `high`. Some lost their bark, but never two beside each other."""
        near = any(self.blocks.get((x + dx, 1, z + dz)) == STAVE for dx, dz in WAYS.values())
        self.fill(x, (0, high), z, STAVE if not near and self.r.random() < 0.2 else BARK % "y")

    def under_roof(self, x, z, block=BARK % "y"):
        """Fills a column of a wall up to the roof that is there already."""
        top = max(y for xx, y, zz in self.blocks if (xx, zz) == (x, z))
        for y in range(top):
            self.put(x, y, z, block)

    def palings(self, xs, zs):
        """Four walls of upright logs below a roof that is there already, with whole bark at the corners."""
        for x in span(xs):
            for z in span(zs):
                if x in xs or z in zs:
                    near = any(self.blocks.get((x + dx, 1, z + dz)) == STAVE for dx, dz in WAYS.values())
                    corner = x in xs and z in zs
                    self.under_roof(x, z, STAVE if not near and not corner and self.r.random() < 0.24 else BARK % "y")

    def opening(self, x, z, side, high=3):
        """A door that one comes in by from `side`, between pale boards."""
        dx, dz = WAYS[side]
        for s in (-1, 1):
            self.fill(x + s * abs(dz), (1, high), z + s * abs(dx), STAVE)
        self.set(x, high, z, STAVE)
        self.door(x, 1, z, BACK[side])

    def hatch(self, x, y, z, side):
        """A small window with shutters."""
        self.window(x, y, z, side, shutters="wood")

    # ---- Roofs of boards ----

    def slope(self, along, s0, y0, courses, axis, step=1, rakes=(True, True)):
        """One side of a roof. It begins at s0 and rises by half a block for each course, so a step and a slab take turns. rakes: which ends have an edge."""
        up, down = ("east", "west") if axis == "z" else ("south", "north")
        for t in span(along):
            edge = any(t == end and rake for end, rake in zip(along, rakes))
            for k in range(courses):
                x, z = place(axis, t, s0 + step * k)
                y = y0 + (k + 1) // 2
                self.set(x, y, z, slab("wood") if k % 2 else stairs("wood", up if step > 0 else down))
                if edge and k % 2:
                    self.put(x, y - 1, z, slab("wood", "top"))

    def boards(self, along, across, y, axis, ridge=None, rakes=(True, True), horns=2):
        """A low roof of boards. Its eaves lie at y, and a ridge aside of the middle makes the longer side end lower. Returns the height of its beam."""
        ridge = (across[0] + across[1]) // 2 if ridge is None else ridge
        sides = ((across[0], ridge - across[0], 1), (across[1], across[1] - ridge, -1))
        beam = y + min(courses for _, courses, _ in sides) // 2
        for s0, courses, step in sides:
            self.slope(along, s0, beam - courses // 2, courses, axis, step, rakes)
        for t in span(along):
            x, z = place(axis, t, ridge)
            self.set(x, beam, z, BARK % axis)
            self.set(x, beam + 1, z, slab("wood"))
        for t, rake in zip(along, rakes):
            if rake and horns:
                self.horns(t, beam, ridge, axis, horns)
        return beam

    def horns(self, t, y, s, axis, size=2):
        """The boards of a gable, which cross above its beam at y. size: how far they reach."""
        up, down = ("east", "west") if axis == "z" else ("south", "north")

        def cell(ds, dy, block):
            x, z = place(axis, t, s + ds)
            self.set(x, y + dy, z, block)
        for ds, out, back in ((-1, down, up), (1, up, down)):
            cell(ds, 0, "wood_planks")
            for i in range(1, size):
                cell(i * ds, i, stairs("wood", back, "top"))
                if i > 1:
                    cell(i * ds, i - 1, stairs("wood", back, "top"))
                    cell((i - 1) * ds, i, slab("wood"))
            cell(size * ds if size > 1 else ds, max(size, 1), stairs("wood", out))
        cell(0, 0, "wood_planks")
        cell(0, 1, slab("wood"))

    def prow(self, t, y, s, axis, way):
        """The end of a ridge's beam, carved as a neck and a head. way: 1 if it looks towards larger numbers."""
        out = {("z", 1): "south", ("z", -1): "north", ("x", 1): "east", ("x", -1): "west"}[(axis, way)]
        back = BACK[out]

        def cell(dt, dy, block):
            x, z = place(axis, t + dt * way, s)
            self.set(x, y + dy, z, block)
        cell(0, 1, "wood_planks")
        cell(-1, 1, stairs("wood", out))
        cell(0, 2, "wood_planks")
        cell(0, 3, stairs("wood", out))
        cell(1, 3, stairs("wood", back, "top"))

    def smoke_hole(self, t, beam, s, axis):
        """Lets the smoke of a hearth out through the ridge. It is as deep as the roof is thick, and whoever falls in lands beside the fire."""
        x, z = place(axis, t, s)
        self.carve(x, (beam, beam + 1), z)

    # ---- Roofs of thatch ----

    def reed(self, x, y, z):
        """Old, dull thatch. Most of it is the straw-colored ground of lanes, whose sides are frayed and on which no snow lies. Nothing of it burns.

        Bales of hay are a bright yellow with red bands, and even a few among the others stand out as single blocks."""
        return self.pick(("dirt_path", 14), ("rooted_dirt", 5), ("packed_mud", 2))

    def thatch(self, hat, heights):
        """A hat of thatch: how high each ring of cells lies, from the outermost in."""
        for k, y in enumerate(heights):
            for x, z in sorted(hat if k == len(heights) - 1 else rim(hat)):
                self.set(x, y, z, self.reed)
                if k > 1:
                    self.set(x, y - 1, z, "wood_planks")
            hat = less(hat)

    # ---- Things ----

    def hearthstone(self, x, y, z):
        """Field stones for what has to stand fire."""
        return self.pick(("cobblestone", 6), ("andesite", 3), ("stone", 1))

    def firewood(self, xs, ys, zs, axis):
        self.fill(xs, ys, zs, BARK % axis)

    def stakes(self, *places):
        """Sharpened logs: (x, z, how high)."""
        for x, z, high in places:
            self.fill(x, (1, high), z, BARK % "y")
            self.set(x, high + 1, z, TIP)

    def rails(self, *places):
        for x, z in places:
            self.set(x, 1, z, "wood_fence")

    def table(self, x0, z0, wide, deep, goods, cloth="white"):
        """An open stall: a table on four thin posts, which also carry the cloth over it. goods: {(x, z) from its corner: what lies there}.

        "fish" lie on a tray of ice with a wide wooden edge, whose steps hide the ice from aside."""
        icy = "fish" in goods.values()
        for dx in range(wide):
            for dz in range(deep):
                x, z = x0 + dx, z0 + dz
                self.set(x, 4, z, cloth + "_carpet")
                if dx in (0, wide - 1) and dz in (0, deep - 1):
                    self.fill(x, (1, 3), z, "wood_fence")
                    continue
                self.set(x, 3, z, HEM)
                thing = goods.get((dx, dz))
                edge = [way for way, out in (("south", dz == 0), ("north", dz == deep - 1), ("east", dx == 0), ("west", dx == wide - 1)) if out]
                if icy:
                    self.set(x, 1, z, stairs("wood", edge[0], "top") if edge else "packed_ice")
                else:
                    self.set(x, 1, z, slab("wood", "top"))
                if thing:
                    self.set(x, 2, z, FISH % self.r.choice(("east", "south")) if thing == "fish" else thing)

    def fish_rack(self, xs, y, zs, axis):
        """A pole on posts with split fish on both of its sides. They are banners, as fremennik_village.py paints them. xs or zs is one number, across `axis`."""
        t0, t1 = xs if axis == "x" else zs
        for t in range(t0, t1 + 1):
            x, z = (t, zs) if axis == "x" else (xs, t)
            self.set(x, y, z, BARK % axis)
            if t in (t0, t1):
                self.fill(x, (1, y - 1), z, "wood_fence")
                continue
            for side in ("north", "south") if axis == "x" else ("west", "east"):
                dx, dz = WAYS[side]
                self.banner(x + dx, y, z + dz, side, "brown")

    def crate(self, x, z, *sides):
        """Fish on ice between boards. sides: where one sees those."""
        self.set(x, 1, z, "packed_ice")
        self.set(x, 2, z, FISH % "east")
        for side in sides:
            dx, dz = WAYS[side]
            self.set(x + dx, 1, z + dz, screen(BACK[side]))


__all__ = ["BACK", "BARK", "Blocks", "FIRE", "STAVE", "less", "screen"]
