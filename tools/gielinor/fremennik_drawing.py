"""What the buildings of the Fremennik's villages are drawn with, on top of village_drawing.py: walls of upright staves, dark stone, steep roofs with
carved ends, skirts of tiles around a building, and hoods that let smoke out.
"""
import village_drawing
from village_drawing import AIR, WAYS, log, slab, span, stairs

SLATE = "deepslate_tile"
STONE = "cobbled_deepslate"
BRICK = "deepslate_brick"
# What lies on the roofs of houses and workshops. The shrine always has slate, and the hut always has turf. This is the one place to change it.
#   SLATE  dark tiles
#   TURF   moss between boards, much of it under snow
ROOFS = ("SLATE", "TURF")
ROOF = "SLATE"
# Which designs the hearth house, the turf hut and the market have. This is the one place to change it.
#   CLAN      dark stone and steep slate, as all others have
#   RELLEKKA  rough logs, boards, straw and plain cloth: see fremennik_rellekka.py. A trial, which only those three have so far
LOOKS = ("CLAN", "RELLEKKA")
LOOK = "CLAN"
BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
# Boards that stand upright. They are pale whatever `barked` does to the beams around them.
STAVE = "stripped_wood_wood[axis=y]"
FIRE = "campfire[facing=south,lit=true,signal_fire=true]"
PANE = "light_blue_stained_glass_pane"


def trap(facing, half="top", opened=False):
    return "wood_trapdoor[facing=%s,half=%s,open=%s]" % (facing, half, str(opened).lower())


def screen(out):
    """A panel that stands upright at the side of its block that looks `out`."""
    return trap(BACK[out], "bottom", True)


def place(axis, t, s):
    """X and Z from how far something is along a ridge and aside of it."""
    return (s, t) if axis == "z" else (t, s)


class Blocks(village_drawing.Blocks):
    """A set of blocks to draw in, with the shapes and materials of the north."""

    # ---- Materials ----

    def dark(self, x, y, z):
        """Walls of dark stone in rough courses, with paler field stones at their foot."""
        n = self.noise(x, y, z, 3.2, 4)
        if y <= 1 and n > 0.52:
            return self.pick(("andesite", 3), ("cobblestone", 2))
        if n > 0.64:
            return self.pick(("andesite", 1), ("cobbled_deepslate", 2))
        if n < 0.36:
            return self.pick(("cracked_deepslate_bricks", 1), ("deepslate_bricks", 3))
        return self.pick(("cobbled_deepslate", 7), ("deepslate_bricks", 2))

    def flags(self, x, y, z):
        """Paving. The wind keeps most of these stones free of snow, as SnowCover in Java has it, and it only stays on the cobblestone."""
        n = self.noise(x, y, z, 2.8, 9)
        if n > 0.62:
            return self.pick(("stone", 3), ("andesite", 1))
        if n < 0.36:
            return self.pick(("cobbled_deepslate", 4), ("gravel", 2), ("cobblestone", 1))
        return self.pick(("andesite", 10), ("stone", 2), ("cobblestone", 1))

    def snowy_track(self, x, y, z):
        """A lane. Snow lies neither on trodden ground nor on gravel, of which there are only flecks: a strip of it makes two tracks of one lane."""
        return self.pick(("gravel", 1), ("dirt_path", 2)) if self.noise(x, y, z, 2.2, 13) > 0.7 else "dirt_path"

    # ---- Walls ----

    def staved(self, xs, zs, ys, every=3, posts=()):
        """Four walls of staves between posts that stand `every` few blocks, with a beam below and above."""
        places = {(side, t) for side in WAYS for t in posts}
        if every:
            for side, wide in (("south", xs), ("north", xs), ("east", zs), ("west", zs)):
                places |= {(side, t) for t in range(wide[0], wide[1] + 1) if (t - (wide[0] + wide[1]) // 2) % every == 0}
        self.frame(xs, zs, ys, lambda side, t, y: STAVE, places)

    def floor(self, xs, y, zs, block="wood_planks"):
        self.fill(xs, y, zs, block)

    def chink(self, x, ys, z, side):
        """A narrow window with a shutter that stands open on either side."""
        self.window(x, ys, z, side, glass=PANE, shutters="wood")

    # ---- Roofs ----

    def steep(self, along, across, y, axis, rises, walls=(1, 1), base=None, gable=None, ends=(True, True), tile=SLATE, barge="wood", prow=False, small=False):
        """A roof with boards along its edges whose ends cross above the ridge like horns, or turn up like a prow. Returns the height of its ridge."""
        middle = (across[0] + across[1]) / 2

        def staves(s, yy):
            return log("y") if s == middle else STAVE
        top = self.roof(along, across, y, axis, tile, rises, gable=gable or staves, base=y if base is None else base, walls=walls, barge=barge)
        for end, way in zip((0, 1), (-1, 1)):
            if ends[end] and middle == int(middle):
                if prow:
                    self.prow(along[end], top, int(middle), axis, way)
                else:
                    self.horns(along[end], top, int(middle), axis, small)
        return top

    def horns(self, t, y, s, axis, small=False):
        """The boards of a gable, crossed above it."""
        up, down = ("east", "west") if axis == "z" else ("south", "north")

        def cell(ds, dy, block):
            x, z = place(axis, t, s + ds)
            self.set(x, y + dy, z, block)
        for ds, out, back in ((-1, down, up), (1, up, down)):
            if not small:
                cell(ds, 0, stairs("wood", back, "top"))
            cell(ds, 0 if small else 1, stairs("wood", out))
            cell(2 * ds, 1 if small else 2, stairs("wood", out))
        cell(0, 0, "wood_planks")
        cell(0, 1, slab("wood"))

    def prow(self, t, y, s, axis, way):
        """The ridge's beam, which ends in a carved neck and head."""
        out = {("z", 1): "south", ("z", -1): "north", ("x", 1): "east", ("x", -1): "west"}[(axis, way)]
        back = BACK[out]

        def cell(dt, dy, block):
            x, z = place(axis, t + dt * way, s)
            self.set(x, y + dy, z, block)
        cell(0, 0, "wood_planks")
        cell(0, 1, stairs("wood", back, "top"))
        cell(-1, 1, slab("wood"))
        cell(0, 2, "wood_planks")
        cell(0, 3, stairs("wood", out))
        cell(1, 3, stairs("wood", back, "top"))

    def skirt(self, xs, zs, y, rings, tile=SLATE, barge=None):
        """A roof around all four sides of a box that is higher than it. xs, zs: the walls of that box. y: the lowest tiles, `rings` blocks out."""
        for k in range(rings):
            out = rings - k
            x0, x1, z0, z1 = xs[0] - out, xs[1] + out, zs[0] - out, zs[1] + out
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    if x not in (x0, x1) and z not in (z0, z1):
                        continue
                    way = "south" if z == z0 else "north" if z == z1 else "east" if x == x0 else "west"
                    self.set(x, y + k, z, stairs(barge if barge and k == 0 else tile, way))
                    if k:
                        self.put(x, y + k - 1, z, stairs("wood", BACK[way], "top"))

    def spike(self, cx, cz, r, y, steps, tile=SLATE):
        """A steep roof with four sides, from r blocks out to a rod on its point. steps: how high each ring is."""
        for ring, high in zip(range(r, -1, -1), steps):
            for i in range(high):
                for dx in range(-ring, ring + 1):
                    for dz in range(-ring, ring + 1):
                        edge = max(abs(dx), abs(dz)) == ring
                        way = "south" if dz == -ring else "north" if dz == ring else "east" if dx == -ring else "west"
                        if edge or i == high - 1:
                            self.set(cx + dx, y, cz + dz, stairs(tile, way) if edge and ring and i == high - 1 else village_drawing.full(tile))
                y += 1
        self.set(cx, y, cz, tile + "_wall")
        self.set(cx, y + 1, cz, village_drawing.ROD)
        return y + 1

    def hood(self, along, s, y, axis, fire=None):
        """A small roof of its own over a gap in the ridge, whose height is y, with slats at its sides. fire: where along it the smoke leaves through the top.

        That fire lies in the ridge of the hood, with no block above it. It is no deeper than half a block, so that nobody who falls in is stuck there."""
        up, down = ("east", "west") if axis == "z" else ("south", "north")
        for t in range(along[0], along[1] + 1):
            for ds, out, way in ((-1, down, up), (1, up, down)):
                x, z = place(axis, t, s + ds)
                self.set(x, y, z, log(axis))
                self.set(x, y + 1, z, log("y") if t in along else screen(out))
                self.set(x, y + 2, z, stairs(SLATE, way))
                x, z = place(axis, t, s + 2 * ds)
                self.put(x, y + 2, z, slab(SLATE, "top"))
            x, z = place(axis, t, s)
            self.set(x, y, z, "wood_planks")
            if t in along or t == fire:
                self.set(x, y + 1, z, STAVE)
            if t == fire:
                self.set(x, y + 2, z, FIRE)
                continue
            self.set(x, y + 2, z, log(axis))
            self.set(x, y + 3, z, slab(SLATE))
        for t, way in zip(along, (-1, 1)):
            x, z = place(axis, t + way, s)
            self.set(x, y + 2, z, log(axis))

    def turf(self, patch=0.5):
        """Moss in place of all tiles. Snow lies where no more moss grows on top: it only falls on what is bare."""
        for pos, block in list(self.blocks.items()):
            if SLATE in block:
                self.blocks[pos] = "moss_block"
        for (x, y, z), block in list(self.blocks.items()):
            if block == "moss_block" and not self.has(x, y + 1, z) and self.noise(x, y, z, 2.6, 17) < patch:
                self.set(x, y + 1, z, "moss_carpet")

    def covered(self):
        """To be called for a house once its roof is drawn."""
        if ROOF not in ROOFS:
            raise ValueError("choose from %s" % (ROOFS,))
        if ROOF == "TURF":
            self.turf()

    # ---- Things ----

    def chimney(self, x, z, y0, y1, tapers=True):
        """A stack of three by three, whose smoke comes from a fire in its crown. y1: the height of that."""
        neck = y1 - 5 if tapers else y1 - 2
        self.fill((x - 1, x + 1), (y0, neck), (z - 1, z + 1), self.dark)
        if tapers:
            self.ring(x, neck + 1, z, STONE)
            self.fill(x, (neck + 1, y1 - 2), z, self.dark)
        self.set(x, y1 - 1, z, "deepslate_bricks")
        self.ring(x, y1 - 1, z, BRICK, "top")
        self.fill((x - 1, x + 1), y1, (z - 1, z + 1), slab(BRICK))
        self.set(x, y1, z, FIRE)

    def ring(self, x, y, z, kind, half="bottom"):
        """Eight stairs around a block. With the lower half full they lead up to it, and otherwise they are a cornice."""
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if dx or dz:
                    self.set(x + dx, y, z + dz, stairs(kind, "south" if dz < 0 else "north" if dz > 0 else "east" if dx < 0 else "west", half))

    def stall(self, cx, cz, out, colours, goods):
        """A stall of five by three under cloth that falls to its front. out: 1 when its counter looks south."""
        front, back = ("south", "north") if out > 0 else ("north", "south")
        for dx in (-2, 2):
            for s in (-out, out):
                self.fill(cx + dx, (1, 3), cz + s, "wood_fence")
        for dx in range(-2, 3):
            cloth = colours[dx % len(colours)]
            for s in (-1, 0, 1):
                self.set(cx + dx, 4, cz + s, "wood_planks" if dx in (-2, 2) and s else slab("wood", "top"))
                self.set(cx + dx, 5, cz + s, cloth + "_carpet")
            for side, s in ((front, 2 * out), (back, -2 * out)):
                self.set(cx + dx, 4, cz + s, "%s_wall_banner[facing=%s]" % (cloth, side))
        for dx, thing in zip((-1, 0, 1), goods):
            self.set(cx + dx, 1, cz + out, "barrel[facing=up]" if thing.startswith("barrel") else "barrel[facing=%s]" % front)
            if not thing.startswith("barrel"):
                self.set(cx + dx, 2, cz + out, thing)
        self.set(cx, 3, cz, village_drawing.HUNG)

    def firewood(self, xs, ys, zs, axis):
        self.fill(xs, ys, zs, "wood_log[axis=%s]" % axis)

    def tidy(self):
        """Nothing is drawn as air."""
        for pos in [pos for pos, block in self.blocks.items() if block == AIR]:
            self.drop(*pos)


__all__ = ["BACK", "BRICK", "Blocks", "FIRE", "LOOK", "LOOKS", "PANE", "ROOF", "ROOFS", "SLATE", "STAVE", "STONE", "screen", "span", "trap"]
