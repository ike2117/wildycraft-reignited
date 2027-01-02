"""What the buildings of the desert's villages are drawn with, on top of village_drawing.py: domes, arches, cloth, sandstone and limewash.

Shapes are given as formulas, and each cell takes the block, stair or slab that fits best.
"""
import math
import re
from functools import lru_cache

import village_drawing
from village_drawing import HUNG, WAYS, inward, octo, rim, span

BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
# Copper that no longer changes: green, and a browner green between the ribs of a dome.
TEAL, WEATHERED = "waxed_oxidized_cut_copper", "waxed_weathered_cut_copper"
# How every stall, porch and terrace is shaded: see Blocks.awning. This is the one place to change it.
#   A  a pergola: a frame of palm with open slats, and a strip of cloth on each of them
#   B  a thin roof of palm with banners hanging from its front edge, and from the back too where it stands free
#   C  a tent: cloth that rises to a ridge, or to the wall behind it, and ends in a thin edge
AWNINGS = ("A", "B", "C")
AWNING = "B"


def full(kind):
    """The whole block of a kind of stairs."""
    return "wood_planks" if kind == "wood" else kind


def stairs(kind, facing, half="bottom"):
    return village_drawing.stairs(kind, facing, half)


def slab(kind, half="bottom"):
    return village_drawing.slab(kind, half)


def trap(facing, half="top", opened=False):
    return "wood_trapdoor[facing=%s,half=%s,open=%s]" % (facing, half, str(opened).lower())


def star(axis="x"):
    return "sandstone_star_window[axis=%s]" % axis


def screen(out):
    """A pierced panel in an opening, flush with the face that looks `out`: a trapdoor that stands open."""
    return trap(BACK[out], "bottom", True)


# ---- Shapes ----
# A cell is cut into eight parts, and takes the block that fills most nearly the same ones.

PARTS = [(i, j, k) for i in (0, 1) for j in (0, 1) for k in (0, 1)]


def fillings():
    yield "full", frozenset(PARTS)
    yield "slab bottom", frozenset(p for p in PARTS if p[1] == 0)
    yield "slab top", frozenset(p for p in PARTS if p[1] == 1)
    for way, (dx, dz) in WAYS.items():
        side = {p for p in PARTS if (p[0] == (dx > 0) if dx else p[2] == (dz > 0))}
        yield "stairs %s bottom" % way, frozenset(side | {p for p in PARTS if p[1] == 0})
        yield "stairs %s top" % way, frozenset(side | {p for p in PARTS if p[1] == 1})


FILLINGS = list(fillings())


@lru_cache(None)
def nearest(parts):
    if len(parts) < 3:
        return None
    return min(FILLINGS, key=lambda f: (len(f[1] ^ parts), -len(f[1])))[0]


def parts_of(x, y, z, inside):
    """The parts of a cell that lie inside. A cell reaches from x - 0.5 to x + 0.5, and from y to y + 1."""
    return frozenset(p for p in PARTS if inside(x - 0.25 + p[0] * 0.5, y + 0.25 + p[1] * 0.5, z - 0.25 + p[2] * 0.5))


def built_as(filling, kind):
    what = filling.split(" ")
    return full(kind) if what[0] == "full" else slab(kind, what[1]) if what[0] == "slab" else stairs(kind, what[1], what[2])


def along(points, t):
    """The value at t of a line through points."""
    if t <= points[0][0]:
        return points[0][1]
    for (a, u), (b, v) in zip(points, points[1:]):
        if t <= b:
            return u + (v - u) * (t - a) / (b - a)
    return -1


def arch(middle, half, spring, rise, foot=1, horse=0.0, power=2.0):
    """An opening as a test of (place along the wall, height). Pointed with a low power, and a horseshoe with `horse`."""
    def opening(u, v):
        u = abs(u - middle)
        if v < foot:
            return False
        if v <= spring:
            return u < half
        t = (v - spring) / rise
        return t < 1 and u < (half + horse * (1 if t < 0.5 else 0)) * (1 - t ** power) ** (1 / 1.6)
    return opening


def quarters(x, z, core):
    """The quarters of a cell, as (east, south), that touch a cell of `core` at a side or a corner."""
    return frozenset((i, j) for i in (0, 1) for j in (0, 1)
                     if core & {(x + 2 * i - 1, z), (x, z + 2 * j - 1), (x + 2 * i - 1, z + 2 * j - 1)})


def high_side(way):
    dx, dz = WAYS[way]
    return frozenset((i, j) for i in (0, 1) for j in (0, 1) if (i == (dx > 0) if dx else j == (dz > 0)))


def stair_quarters(p, ways):
    """The high quarters of a stair among others of the same half, by the game's own rule for corners."""
    way, (dx, dz) = ways[p], WAYS[ways[p]]
    near = {side: ways.get((p[0] + sx, p[1] + sz)) for side, (sx, sz) in WAYS.items()}
    ahead, behind = near[way], near[BACK[way]]
    if ahead and ahead not in (way, BACK[way]) and near[BACK[ahead]] != way:
        return high_side(way) & high_side(ahead)
    if behind and behind not in (way, BACK[way]) and near[behind] != way:
        return high_side(way) | high_side(behind)
    return high_side(way)


def ring_of_stairs(ring, core):
    """Which way each stair of a ring faces, so that the game joins them into an unbroken step around `core`. Where the ring has no stair
    that would make an inner corner, a straight one is left. Also gives the places where nothing fits."""
    order = ("east", "west", "south", "north")
    wish = {p: quarters(p[0], p[1], core) for p in ring}
    ways = {p: max(order, key=lambda w: len(high_side(w) & wish[p])) for p in sorted(ring)}
    for _ in range(4):
        for p in sorted(ring):
            around = [p] + [q for q in ((p[0] + dx, p[1] + dz) for dx, dz in WAYS.values()) if q in ring]
            ways[p] = min(order, key=lambda w: sum(len(stair_quarters(q, {**ways, p: w}) ^ wish[q]) for q in around))
    return ways, sorted(p for p in ring if not (stair_quarters(p, ways) <= wish[p] and len(wish[p]) - len(stair_quarters(p, ways)) <= (len(wish[p]) == 3)))


class Blocks(village_drawing.Blocks):
    """A set of blocks to draw in, with the shapes and materials of the desert."""

    def shape(self, xs, ys, zs, inside, kind, put=False, plain=None):
        """Fills a shape, given as a test of a place. kind: of stairs, or what gives one for a cell. At the heights that are
        `plain`, such as those of upright walls, only whole blocks."""
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    parts = parts_of(x, y, z, inside)
                    filling = nearest(parts) if not (plain and plain(y)) else "full" if len(parts) > 3 else None
                    if filling and not (put and self.has(x, y, z)):
                        found = kind(x, y, z) if callable(kind) else kind
                        # A material may name a whole block that has no stairs, with what to use beside it.
                        whole, rest = found if isinstance(found, tuple) else (full(found), found)
                        self.set(x, y, z, whole if filling == "full" else built_as(filling, rest))

    def cut(self, xs, ys, zs, hole, kind):
        """Takes a shape away from what is there. Blocks that it only touches become stairs and slabs of a kind."""
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    if not self.has(x, y, z):
                        continue
                    left = frozenset(PARTS) - parts_of(x, y, z, hole)
                    if len(left) == 8:
                        continue
                    filling = nearest(left)
                    if filling is None:
                        self.drop(x, y, z)
                    elif filling != "full":
                        self.set(x, y, z, built_as(filling, kind))

    def arch(self, side, at, ys, opening, kind, wide, deep=0):
        """Cuts an arch through a wall. side x: the wall runs along x and lies at z = at..at + deep."""
        depth = (at, at + deep) if deep else at
        if side == "x":
            self.cut(wide, ys, depth, lambda x, y, z: opening(x, y), kind)
        else:
            self.cut(depth, ys, wide, lambda x, y, z: opening(z, y), kind)

    def round_dome(self, cx, cz, y, layers, kind):
        """A smooth hollow dome of whole rings, from y up. layers: (radius of its whole blocks, what goes around them). Around them go
        "stairs" that step in, stairs "under" a bulge, a "slab", or nothing, always one block wide: a radius that changes by less
        than a block leaves single blocks standing out. kind(x, z) gives the copper of a column."""
        def disc(r):
            most = math.ceil(r) + 1
            return {(x, z) for x in range(math.floor(cx) - most, math.ceil(cx) + most + 1)
                    for z in range(math.floor(cz) - most, math.ceil(cz) + most + 1) if math.hypot(x - cx, z - cz) <= r}
        cores = [disc(r) for r, _ in layers] + [set()]
        for i, (r, edge) in enumerate(layers):
            core, ring = cores[i], disc(r + 1) - cores[i] if edge else set()
            for x, z in core:
                beside = {(x + dx, z + dz) for dx, dz in WAYS.values()}
                hidden = (x, z) in cores[i + 1] and beside <= core and beside & cores[i + 1]
                if hidden:
                    self.drop(x, y + i, z)
                else:
                    self.set(x, y + i, z, full(kind(x, z)))
            if edge == "slab":
                for x, z in ring:
                    self.set(x, y + i, z, slab(kind(x, z)))
            elif edge:
                ways, odd = ring_of_stairs(ring, core)
                if odd:
                    raise ValueError("the stairs at %s of a dome do not join" % odd)
                for (x, z), way in ways.items():
                    self.set(x, y + i, z, stairs(kind(x, z), way, "top" if edge == "under" else "bottom"))

    def awning(self, xs, y, zs, front, colours, wall=True, foot=1, lamp=False):
        """Shade with its front edge towards `front`, whose roof lies at y and whose cloth is on top of that. wall: whether something holds its back,
        as it has posts there too otherwise. foot: where its posts begin. Posts reach up into the roof, and the cloth touches what holds it."""
        if AWNING not in AWNINGS:
            raise ValueError("choose from %s" % (AWNINGS,))
        dx, dz = WAYS[front]
        xs, zs = span(xs), span(zs)
        deep, wide = (len(xs), len(zs)) if dx else (len(zs), len(xs))
        corner = (xs[0] if dx >= 0 else xs[-1], zs[0] if dz >= 0 else zs[-1])

        def at(along, out):
            """A place by how far along the front it is, and how far from the back."""
            return (corner[0] + dx * out, zs[along]) if dx else (xs[along], corner[1] + dz * out)
        posts = [(along, out) for along in (0, wide - 1) for out in ((deep - 1,) if wall else (0, deep - 1))]
        middle = (wide // 2, (deep - 1) // 2) if lamp else None
        {"A": self.pergola, "B": self.hung, "C": self.tent}[AWNING](at, y, wide, deep, front, colours, wall, posts, middle, foot)

    def posts(self, at, places, foot, top):
        for place in places:
            x, z = at(*place)
            self.fill(x, (foot, top), z, "wood_fence", put=True)

    def pergola(self, at, y, wide, deep, front, colours, wall, posts, lamp, foot):
        self.posts(at, posts, foot, y)
        for along in range(wide):
            # An even width has its two outer slats and, between them, every other one.
            slat = along % 2 == 0 or along == wide - 1
            for out in range(deep):
                x, z = at(along, out)
                if (along, out) == lamp:
                    self.set(x, y, z, "chain[axis=y]")
                elif slat or out in (0, deep - 1):
                    self.put(x, y, z, trap(front) if out in (0, deep - 1) or along in (0, wide - 1) else slab("wood", "top"))
                if slat:
                    self.set(x, y + 1, z, colours[0] + "_carpet")
        if lamp:
            x, z = at(*lamp)
            self.set(x, y - 1, z, HUNG)

    def hung(self, at, y, wide, deep, front, colours, wall, posts, lamp, foot):
        self.posts(at, posts, foot, y - 1)
        for along in range(wide):
            colour = colours[along % len(colours)]
            for out in range(deep):
                x, z = at(along, out)
                self.set(x, y, z, "wood_planks" if (along, out) in posts else "chain[axis=y]" if (along, out) == lamp else slab("wood", "top"))
                self.set(x, y + 1, z, colour + "_carpet")
            for out, side in ((deep, front),) if wall else ((deep, front), (-1, BACK[front])):
                x, z = at(along, out)
                self.set(x, y, z, "%s_wall_banner[facing=%s]" % (colour, side))
        if lamp:
            x, z = at(*lamp)
            self.set(x, y - 1, z, HUNG)

    def tent(self, at, y, wide, deep, front, colours, wall, posts, lamp, foot):
        self.posts(at, posts, foot, y - 1)
        for along in range(wide):
            colour = colours[along % len(colours)]
            for out in range(deep):
                x, z = at(along, out)
                ridge = out < deep // 2 if wall else 0 < out < deep - 1 and 0 < along < wide - 1
                if ridge:
                    self.set(x, y, z, colour + "_wool")
                else:
                    self.put(x, y - 1, z, trap(front))
                    self.set(x, y, z, colour + "_carpet")
        if lamp:
            x, z = at(*lamp)
            self.set(x, y - 1, z, HUNG)

    def vault(self, cx, y, zs, layers, kind):
        """A barrel vault that runs along z, from y up. layers: (half the width of its whole blocks, whether stairs step in beside them).
        kind(z) gives the copper of a slice."""
        for z in span(zs):
            for i, (half, steps) in enumerate(layers):
                last = i == len(layers) - 1
                for dx in range(-half, half + 1):
                    if last or abs(dx) == half:
                        self.set(cx + dx, y + i, z, full(kind(z)))
                if steps:
                    self.set(cx - half - 1, y + i, z, stairs(kind(z), "east"))
                    self.set(cx + half + 1, y + i, z, stairs(kind(z), "west"))

    def ground(self, cells, block):
        for x, z in cells:
            self.set(x, 0, z, block)

    def transom(self, x, ys, z, out):
        """A pierced panel over a door, flush with it. Glass or a star window there would stand in the middle of the wall, and leave a slot behind the door."""
        self.fill(x, ys, z, screen(out))

    # ---- Materials ----

    def sandstone(self, x, y, z):
        """Walls of blocks, worn in patches and rougher towards the ground."""
        n = self.noise(x, y, z, 3.6)
        if n > 0.64:
            return "sandstone"
        if n < 0.34:
            return self.pick(("cut_sandstone", 4), ("smooth_sandstone", 1))
        return self.pick(("smooth_sandstone", 12), ("sandstone", 1))

    def lime(self, x, y, z):
        """Limewash, which has come off in a few places."""
        return self.pick(("smooth_sandstone", 3), ("sandstone", 1)) if self.noise(x, y, z, 2.4, 4) > 0.79 else "smooth_quartz"

    def paving(self, x, z, edge=False):
        """Flags, with tiles set between them. At an edge, sand has blown over some."""
        if edge and self.r.random() < 0.4:
            return "sand"
        if (x + z) % 4 == 0 and (x - z) % 4 == 0:
            return "terracotta"
        return "cut_sandstone" if self.noise(x, 0, z, 3.0, 9) < 0.6 else "sandstone"

    def sandy_track(self, x, y, z):
        """A lane: trodden ground, and here and there a few of the flags that it once had. They are as pale as the sand, so more of them would break the lane up."""
        return self.pick(("cut_sandstone", 3), ("sandstone", 1)) if self.noise(x, y, z, 3.5, 13) > 0.88 else "dirt_path"

    # ---- Things ----

    def tip(self, x, y, z, *things):
        """Puts things on whatever is highest here from y up, which gets a whole top."""
        while self.has(x, y, z):
            y += 1
        below = self.blocks[(x, y - 1, z)]
        found = re.match(r"(.*)_(stairs|slab)\[", below)
        if found:
            self.set(x, y - 1, z, full(found[1]))
        for i, thing in enumerate(things):
            self.set(x, y + i, z, thing)

    def pots(self, *places):
        for x, y, z, thing in places:
            self.put(x, y, z, {"pot": "decorated_pot[facing=south]", "cactus": "potted_cactus", "bush": "potted_dead_bush"}.get(thing, thing))
