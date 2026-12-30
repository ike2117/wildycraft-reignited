"""Lumbridge Castle, block by block: a grey gatehouse castle with slate spires, and a chapel in its keep.

x is east, y up and z south. The gate is in the west (-x) and the river in the east (+x): LumbridgeCastleStructure in Java turns it towards the
real one. y 0 is the ground's top block, so that one stands at y 1. The numbers behind the stones are drawn in a fixed order: one draw more or
less changes every stone after it. The owner picked this look from prototypes/lumbridge-castle, where it is design D, so compare its pictures
after any change. The design is our own, with nothing copied from RuneScape's castle.
"""
import math
import random
import re

WATER = -6  # The river's highest block.
DECK = WATER + 1  # The boards of the landing: just above the river.
BOTTOM = WATER - 3
AIR = "minecraft:air"
WAYS = {"east": (1, 0), "south": (0, 1), "west": (-1, 0), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
QUAY = 22
LANDING = (-17, -9)  # From the arch in the river tower to the outer steps.
# No template may be longer than 48 blocks, which is from here to the posts of the landing.
WEST = -22
# Where the Chronicle sets players down. HomeTeleportSpots in Java has the same place.
ARRIVAL = (-5, 1, 0)
# What the prototype drew for grass and bushes outside of the walls, which are not part of the castle.
MEADOW_DRAWS, BUSH_DRAWS = 223, 7 * 75
# And for the steps to the wall walk, which stood across the alley beside the keep.
OLD_STEPS = 87


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def slab(kind, half="bottom"):
    return "%s_slab[type=%s]" % (kind, half)


def log(kind, axis="y"):
    return "%s_log[axis=%s]" % (kind, axis)


def octo(r):
    """The cells of an eight-sided floor."""
    most = {0: 0, 1: 1, 2: 3, 3: 4, 4: 6, 5: 7, 6: 9, 7: 10, 8: 12, 9: 13, 10: 15, 11: 16}[r]
    return {(x, z) for x in range(-r, r + 1) for z in range(-r, r + 1) if abs(x) + abs(z) <= most}


def rim(cells):
    return {c for c in cells if any((c[0] + dx, c[1] + dz) not in cells for dx, dz in WAYS.values())}


def inward(dx, dz):
    """The way to the middle."""
    if abs(dx) >= abs(dz):
        return "west" if dx > 0 else "east"
    return "north" if dz > 0 else "south"


class Castle:
    def __init__(self, seed):
        self.blocks, self.r, self.seed = {}, random.Random(seed), seed

    def set(self, x, y, z, block):
        self.blocks[(x, y, z)] = block(x, y, z) if callable(block) else block

    def put(self, x, y, z, block):
        """Only where nothing is yet."""
        if not self.has(x, y, z):
            self.set(x, y, z, block)

    def dig(self, x, y, z):
        self.blocks[(x, y, z)] = AIR

    def drop(self, x, y, z):
        self.blocks.pop((x, y, z), None)

    def has(self, x, y, z):
        return self.blocks.get((x, y, z), AIR) != AIR

    def fill(self, xs, ys, zs, block, put=False):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    (self.put if put else self.set)(x, y, z, block)

    def carve(self, xs, ys, zs):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    self.drop(x, y, z)

    def pick(self, *weighted):
        return self.r.choices([b for b, _ in weighted], [w for _, w in weighted])[0]

    def skip(self, draws):
        """Leaves out random numbers, so that all after them stay the same."""
        for _ in range(draws):
            self.r.random()

    # ---- Materials. Kinds change in patches, as single stones at random look like noise. ----

    def noise(self, x, y, z, size=4.0, salt=0):
        def at(i, j, k):
            return random.Random((i * 73856093) ^ (j * 19349663) ^ (k * 83492791) ^ (self.seed * 7919 + salt)).random()
        px, py, pz = x / size, y / size, z / size
        i, j, k = math.floor(px), math.floor(py), math.floor(pz)
        u, v, w = px - i, py - j, pz - k
        total = 0
        for a in (0, 1):
            for c in (0, 1):
                for d in (0, 1):
                    total += at(i + a, j + c, k + d) * (u if a else 1 - u) * (v if c else 1 - v) * (w if d else 1 - w)
        return total

    def stone(self, x, y, z):
        n, m = self.noise(x, y, z), self.noise(x, y, z, 3.0, 5)
        if y <= -4:
            return self.pick(("mossy_cobblestone", 5), ("cobblestone", 4), ("mossy_stone_bricks", 3))
        if y < 1 + 3 * m:
            return self.pick(("cobblestone", 5), ("mossy_cobblestone", 2), ("stone_bricks", 3), ("andesite", 2))
        if n > 0.64:
            return self.pick(("andesite", 4), ("stone_bricks", 3), ("stone", 2))
        if n < 0.33:
            return self.pick(("cracked_stone_bricks", 3), ("mossy_stone_bricks", 3 if y < 9 else 0.5), ("stone_bricks", 4))
        return self.pick(("stone_bricks", 90), ("cracked_stone_bricks", 4), ("stone", 6))

    def paving(self, x, y, z):
        n = self.noise(x, y, z, 3.0, 9)
        if n > 0.6:
            return self.pick(("andesite", 4), ("cobblestone", 2), ("gravel", 1))
        if n < 0.36:
            return self.pick(("mossy_cobblestone", 3), ("cobblestone", 3), ("gravel", 2))
        return self.pick(("stone_bricks", 4), ("cobblestone", 3), ("andesite", 2), ("stone", 1))

    def track(self, x, y, z):
        return self.pick(("gravel", 5), ("cobblestone", 1)) if self.noise(x, y, z, 3.5, 13) > 0.62 else "dirt_path"

    def curtain(self, side, face, along, high, mat, trim="polished_andesite", kind="stone_brick", bay=6, shift=0, inner="spruce", low=0):
        """A wall with a leaning foot, piers, slits, a parapet on brackets and a wooden walk inside. Its outer face is at `face`."""
        out, way = side, BACK[side]
        dx, dz = WAYS[way]

        def at(t, o):
            return (face + dx * o, t) if dx else (t, face + dz * o)

        for t in span(along):
            pier, slit = (t + shift) % bay == 0, (t + shift) % bay == bay // 2
            merlon = (t + shift) % 3 != 1
            for o in (0, 1):
                x, z = at(t, o)
                self.fill(x, (low, high - 1), z, mat)
                self.set(x, high, z, trim if o == 0 else slab("smooth_stone"))
            x, z = at(t, -1)
            self.fill(x, (low, 0), z, mat)
            self.put(x, 1, z, stairs(kind, way))
            if pier:
                self.fill(x, (1, high - 3), z, mat)
                self.set(x, high - 2, z, stairs(kind, way))
            self.set(x, high - 1, z, stairs(kind, way, "top"))
            self.set(x, high, z, mat)
            if merlon:
                self.set(x, high + 1, z, mat)
                self.set(x, high + 2, z, slab(kind))
            else:
                self.set(x, high + 1, z, slab(kind))
            if slit:
                x, z = at(t, 0)
                for y in (3, 4):
                    self.set(x, y, z, "iron_bars")
                self.set(x, 5, z, trim)
            x, z = at(t, 2)
            self.put(x, high - 1, z, stairs(inner, out, "top"))
            x, z = at(t, 2)
            self.put(x, high, z, slab(inner))

    def tower(self, cx, cz, r, high, mat, crown="merlon", trim="polished_andesite", kind="stone_brick", roof="deepslate_tile", low=0,
              bands=(), full=False, foot=True, steep=2):
        body = octo(r)
        edge = rim(body)
        for dx, dz in sorted(body):
            shell = (dx, dz) in edge or full
            for y in range(low, high + 1):
                if shell or y in (0, high):
                    self.set(cx + dx, y, cz + dz, trim if y in bands and shell else mat)
                else:
                    self.drop(cx + dx, y, cz + dz)
        wide = octo(r + 1) - body
        for dx, dz in sorted(wide):
            way = inward(dx, dz)
            # On the wide chamfer, face the two end treads along the short axis.
            # Their neighbours can then form alternating outer and inner corners.
            if r == 3 and {abs(dx), abs(dz)} == {2, 4}:
                way = inward(0, dz) if abs(dx) == 4 else inward(dx, 0)
            if foot:
                self.fill(cx + dx, (low, 0), cz + dz, mat, put=True)
                self.put(cx + dx, 1, cz + dz, stairs(kind, way))
            self.set(cx + dx, high, cz + dz, stairs(kind, way, "top"))
            if crown == "merlon":
                self.set(cx + dx, high + 1, cz + dz, trim)
        if r == 2:
            self.corners(cx, high, cz, r + 1, kind, "top")
        if crown == "merlon":
            for dx, dz in sorted(rim(octo(r + 1))):
                self.set(cx + dx, high + 1, cz + dz, mat)
                if (dx + dz) % 2 == r % 2:
                    self.set(cx + dx, high + 2, cz + dz, mat)
                    self.set(cx + dx, high + 3, cz + dz, slab(kind))
                else:
                    self.set(cx + dx, high + 2, cz + dz, slab(kind))
        else:
            self.cone(cx, cz, r + 1, high + 1, roof, steep)

    def corners(self, cx, y, cz, r, kind, half):
        """Close diagonal gaps where two runs of the octagon only touch at their tips."""
        cells = octo(r)
        for dx in range(1, r + 1):
            for dz in range(1, r + 1):
                if (dx, dz) in cells or (dx - 1, dz) not in cells or (dx, dz - 1) not in cells:
                    continue
                for x in (-dx, dx):
                    for z in (-dz, dz):
                        self.put(cx + x, y, cz + z, stairs(kind, inward(0, z) if dx > dz else inward(x, 0), half))

    def cone(self, cx, cz, r, y, kind, steep=2, top="lightning_rod"):
        full = kind if "copper" in kind else kind + ("_planks" if kind in ("spruce", "oak", "dark_oak") else "s")
        for ring in range(r, 0, -1):
            cells = octo(ring)
            for i in range(1 if ring == r else steep):
                last = i == steep - 1 or ring == r
                for dx, dz in sorted(cells):
                    edge = (dx, dz) in rim(cells)
                    self.set(cx + dx, y, cz + dz, stairs(kind, inward(dx, dz)) if edge and last else full)
                if last:
                    self.corners(cx, y, cz, ring, kind, "bottom")
                y += 1
        self.set(cx, y, cz, full)
        self.set(cx, y + 1, cz, "deepslate_tile_wall" if "copper" in kind else kind + ("_fence" if full.endswith("planks") else "_wall"))
        if top:
            self.set(cx, y + 2, cz, top)
        return y

    def gable(self, xs, zs, y, axis, kind, wall, lining="spruce", barge=None, eaves=1, verge=1, put=False, ends=(True, True)):
        """A roof with its ridge along an axis, over the walls xs and zs, whose lowest tiles lie at y. The ends are filled with `wall`."""
        a, c = (zs, xs) if axis == "z" else (xs, zs)
        low, high = c[0] - eaves, c[1] + eaves
        up, down = ("east", "west") if axis == "z" else ("south", "north")
        do = self.put if put else self.set

        def cell(t, s, yy, block, how):
            x, z = (s, t) if axis == "z" else (t, s)
            how(x, yy, z, block)

        step = 0
        while low + step <= high - step:
            left, right, yy = low + step, high - step, y + step
            for t in range(a[0] - verge, a[1] + verge + 1):
                outer = verge and t in (a[0] - verge, a[1] + verge)
                under = barge if outer and barge else lining
                filled = step and (t == a[0] and ends[0] or t == a[1] and ends[1])
                if filled:
                    for s in range(max(left, c[0]), min(right, c[1]) + 1):
                        cell(t, s, yy - 1, wall, do)
                if left == right:
                    cell(t, left, yy, slab(kind), do)
                    if filled:
                        continue
                    cell(t, left, yy - 1, log("stripped_" + under if under in ("oak", "spruce", "dark_oak") else under, axis), do)
                    continue
                tile = kind
                cell(t, left, yy, stairs(tile, up), do)
                cell(t, right, yy, stairs(tile, down), do)
                if step and not filled:
                    cell(t, left, yy - 1, stairs(under, down, "top"), do)
                    cell(t, right, yy - 1, stairs(under, up, "top"), do)
            if left + 1 == right:
                for t in range(a[0] - verge, a[1] + verge + 1):
                    cell(t, left, yy + 1, slab(kind), do)
                    cell(t, right, yy + 1, slab(kind), do)
            step += 1
        return y + step

    def lancet(self, side, face, t, ys, wide=1, glass="glass_pane", trim="polished_andesite", kind="stone_brick", deep=2, sill=True):
        """A pointed window through a wall, with a sill outside. t is its first cell, `wide` 1, 2 or 3.

        Panes cannot follow a slope. So only the wall's outer layer has the arch, and the glass behind it is a whole rectangle that reaches up
        to a flat lintel: seen through the arch, it fills all of it."""
        dx, dz = WAYS[BACK[side]]

        def at(s, o):
            return (face + dx * o, s) if dx else (s, face + dz * o)

        near, far = ("north", "south") if dx else ("west", "east")
        top = ys[1] + 1
        for s in range(t, t + wide):
            for o in range(deep):
                for y in span(ys):
                    self.drop(at(s, o)[0], y, at(s, o)[1])
            x, z = at(s, min(1, deep - 1))
            self.fill(x, (ys[0], ys[1] if wide == 1 else top), z, glass)
            if sill:
                x, z = at(s, -1)
                self.put(x, ys[0] - 1, z, stairs(kind, BACK[side], "top"))
        if wide == 1:
            for o in range(deep):
                self.set(at(t, o)[0], top, at(t, o)[1], trim)
            return
        for s, way in ((t, near), (t + wide - 1, far)):
            x, z = at(s, 0)
            self.set(x, top, z, stairs(kind, way, "top"))
        if wide == 3:
            self.dig(at(t + 1, 0)[0], top, at(t + 1, 0)[1])
            for o in range(deep):
                self.set(at(t + 1, o)[0], top + 1, at(t + 1, o)[1], trim)
        for s in (t - 1, t + wide):
            for y in span(ys):
                x, z = at(s, 0)
                self.set(x, y, z, trim)

    def chimney(self, x, z, ys, mat="bricks", top="polished_andesite"):
        """A stack of three by three, with the fire that makes its smoke sunk into the top."""
        self.fill((x - 1, x + 1), ys, (z - 1, z + 1), mat)
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if dx or dz:
                    self.set(x + dx, ys[1] + 1, z + dz, top)
                    self.set(x + dx, ys[1] + 2, z + dz, slab("brick"))
        self.set(x, ys[1] + 1, z, "campfire[facing=south,lit=true]")
        self.drop(x, ys[1] + 2, z)

    def flag(self, x, y, z):
        """A banner on a pole, seen from the west."""
        self.fill(x, (y, y + 2), z, "spruce_fence")
        self.set(x, y + 3, z, "blue_banner[rotation=4]")

    def lantern(self, x, y, z, links, kind="lantern"):
        """Hangs `links` links below the block at y."""
        for i in range(1, links + 1):
            self.set(x, y - i, z, "chain[axis=y]")
        self.set(x, y - links - 1, z, kind + "[hanging=true]")

    def candles(self, x, y, z, count, color="white"):
        self.set(x, y, z, "%s_candle[candles=%d,lit=true]" % (color, count))

    def banner(self, x, y, z, facing, base="blue"):
        """structures.py has the pattern of each colour."""
        self.set(x, y, z, "%s_wall_banner[facing=%s]" % (base, facing))

    def ivy(self, x, z, ys, wall):
        """Vines in the free cell (x, z) on the wall that lies that way. They only grow where there is one."""
        dx, dz = WAYS[wall]
        for y in range(ys[1], ys[0] - 1, -1):
            behind = self.blocks.get((x + dx, y, z + dz), AIR)
            if behind != AIR and not self.has(x, y, z) and not re.search("stairs|slab|bars|pane|wall|chain|door|fence", behind):
                self.set(x, y, z, "vine[%s=true]" % wall)

    def lawn(self, xs, zs, flowers=0.12, kinds=("cornflower", "oxeye_daisy", "dandelion", "azure_bluet")):
        for x in span(xs):
            for z in span(zs):
                if self.has(x, 0, z):
                    continue
                self.set(x, 0, z, "grass_block")
                if self.has(x, 1, z):
                    continue
                n = self.noise(x, 0, z, 3.0, 21)
                if n > 0.55 and self.r.random() < flowers * 3.5:
                    self.set(x, 1, z, kinds[int(self.noise(x, 0, z, 5.0, 3) * 3.99)])
                elif self.r.random() < 0.22:
                    self.set(x, 1, z, "grass")

    def bush(self, x, z, r=1.3, kind="oak", y=1):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(0, 3):
                    if math.hypot(dx, dz, dy * 1.2) < r + self.r.uniform(-0.2, 0.3):
                        self.put(x + dx, y + dy, z + dz, kind + "_leaves[persistent=true]")

    def road(self, xs, z, wide=2):
        """The way to the gate, of which build() keeps the end. It winds a little and frays at its edges."""
        for x in span(xs):
            mid = z + 1.6 * math.sin((x - xs[1]) * 0.22) * min(1, (xs[1] - x) / 6)
            for zz in range(math.floor(mid - wide - 1), math.ceil(mid + wide + 1) + 1):
                away = abs(zz - mid)
                if away <= wide - 0.4 or away <= wide + 0.8 and self.r.random() < 0.45:
                    self.put(x, 0, zz, self.track)

    def quay(self, x, zs, mat, trim, kind="stone_brick", bay=5, parapet=True):
        """The wall in the river, with buttresses and a parapet."""
        for z in span(zs):
            self.fill((x - 1, x), (WATER - 2, 0), z, mat)
            self.set(x, 0, z, trim)
            if z % bay == 0:
                self.fill(x + 1, (WATER - 2, -3), z, mat)
                self.set(x + 1, -2, z, stairs(kind, "west"))
            if parapet:
                self.set(x, 1, z, mat)
                self.set(x, 2, z, mat if z % bay == 0 else slab(kind))
                if z % bay == 0:
                    self.set(x, 3, z, slab(kind))

    def loose(self):
        """Blocks that hang on nothing: those with no way through touching blocks to the ground."""
        solid = {p for p, b in self.blocks.items() if b != AIR}
        todo = [p for p in solid if p[1] <= 0]
        seen = set(todo)
        faces = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
        edges = [(dx, dy, dz) for dx, dz in WAYS.values() for dy in (1, -1)]
        while todo:
            x, y, z = todo.pop()
            for d in faces + edges:
                p = (x + d[0], y + d[1], z + d[2])
                # Only the steps of a roof may meet at their edges.
                if d in edges and "_stairs" not in self.blocks.get(p, ""):
                    continue
                if p in solid and p not in seen:
                    seen.add(p)
                    todo.append(p)
        return solid - seen

def arrival(b, cx, cz, trim, ring, heart, lamp, r=3):
    """Where the Chronicle would set players down: a round of clean paving with a pattern, and lamps around it."""
    for dx, dz in octo(r):
        edge = (dx, dz) in rim(octo(r))
        b.set(cx + dx, 0, cz + dz, trim if edge else ring if (dx, dz) != (0, 0) else heart)
        b.drop(cx + dx, 1, cz + dz)
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        b.set(cx + dx, 0, cz + dz, heart)
    for dx in (-r, r):
        for dz in (-r, r):
            lamp(cx + dx, cz + dz)


def build():
    """The whole castle, without the road and the bushes that the prototype had before its gate."""
    b = Castle(3)
    trim, tile = "polished_diorite", "deepslate_tile"
    b.road((-54, -20), 0)
    b.skip(MEADOW_DRAWS)
    # The bailey's walls and the towers at its corners.
    b.curtain("west", -18, (-14, 14), 8, b.stone, trim, bay=5, shift=1)
    b.curtain("north", -16, (-16, 18), 8, b.stone, trim, shift=3)
    b.curtain("south", 16, (-16, 18), 8, b.stone, trim, shift=3)
    b.quay(QUAY, (-15, 15), b.stone, trim)
    for z in (-15, 15):
        b.tower(-17, z, 3, 11, b.stone, trim=trim, bands=(8,))
        for y in (5, 9):
            b.set(-20, y, z, "iron_bars")
            b.set(-17, y, z + (3 if z > 0 else -3), "iron_bars")
        b.flag(-17, 12, z)
    b.tower(19, 15, 3, 11, b.stone, trim=trim, bands=(8,), low=WATER - 2)
    b.tower(19, -15, 3, 14, b.stone, "cone", trim, bands=(8,), low=WATER - 2)
    for y in (4, 11):
        b.set(22, y, -15, "iron_bars")
        b.set(19, y, -18, "iron_bars")
        b.set(22, min(y, 9), 15, "iron_bars")
        b.set(19, min(y, 9), 18, "iron_bars")
    gate(b, trim)
    # Where the outer stair of a tower meets the curtain, back it with solid stone.
    for z in (-12, -10, 10, 12):
        b.set(-19, 1, z, "stone_bricks")
    keep(b, trim, tile)
    bailey(b, trim, tile)
    river(b, trim)
    chapel(b, trim)
    landing(b)
    wall_steps(b, trim)
    alley(b)
    water_gate(b, trim)
    b.blocks = {(x, y, z): block for (x, y, z), block in b.blocks.items() if x >= WEST}
    for at in b.loose():
        del b.blocks[at]
    foundations(b)
    return b.blocks


def foundations(b):
    """Down to the lowest layer, from where Java goes on until there is ground: the castle reaches farther towards the river than level ground does.

    What begins between the ground and the water hangs over the river, as the boards of the landing and the band above the drain do."""
    for z in (-14, 14):
        b.fill((-16, 15), 0, z, "grass_block", put=True)  # Behind the walls, where the ground may be gone already.
    lowest = {}
    for (x, y, z), block in b.blocks.items():
        if block != AIR and "ladder" not in block:
            lowest[x, z] = min(y, lowest.get((x, z), y))
    columns = {at for at, y in lowest.items() if y == 0 or y <= WATER}
    seen = rim(columns)
    for x, z in sorted(columns):
        soil = b.blocks[x, lowest[x, z], z] in ("grass_block", "dirt", "gravel", "dirt_path")
        b.fill(x, (BOTTOM, lowest[x, z] - 1), z, "dirt" if soil else b.stone if (x, z) in seen else "cobblestone")


def gate(b, trim):
    b.fill((-19, -13), (0, 10), (-3, 3), b.stone)
    for z in (-6, 6):
        b.tower(-18, z, 3, 13, b.stone, "cone", trim, bands=(6,))
        out = 1 if z > 0 else -1
        for y in (3, 4, 8, 9, 12):
            b.set(-21, y, z, "iron_bars" if y != 12 else trim)
        b.set(-18, 12, z + 3 * out, trim)
        b.set(-15, 12, z, trim)
        b.banner(-22, 11, z, "west")
    # The passage: low and vaulted, so that the court opens up behind it.
    b.carve((-19, -13), (1, 5), (-1, 1))
    for x in range(-19, -12):
        b.set(x, 0, 0, b.track)
        for z in (-1, 1):
            b.set(x, 0, z, b.paving)
            b.set(x, 5, z, stairs("stone_brick", "north" if z < 0 else "south", "top"))
        if x in (-19, -16, -13):
            for z in (-2, 2):
                b.fill(x, (1, 5), z, trim)
            b.set(x, 6, 0, trim)
    b.set(-16, 5, 0, "lantern[hanging=true]")
    b.fill(-18, (4, 5), 0, "iron_bars")
    b.fill(-18, 4, (-1, 1), "iron_bars")
    # The arch, a window above it and a parapet that juts out.
    for z in (-2, 2):
        b.fill(-20, (0, 4), z, trim)
        b.set(-20, 5, z, stairs("polished_diorite", "south" if z < 0 else "north"))
    b.set(-20, 5, -1, stairs("polished_diorite", "north", "top"))
    b.set(-20, 5, 1, stairs("polished_diorite", "south", "top"))
    b.fill(-20, 6, (-1, 1), trim)
    b.set(-20, 6, -2, stairs("polished_diorite", "south"))
    b.set(-20, 6, 2, stairs("polished_diorite", "north"))
    b.set(-20, 7, 0, "chiseled_stone_bricks")
    b.set(-20, 5, 0, trim)
    for z in (-2, 2):
        b.set(-19, 8, z, "iron_bars")
    b.banner(-20, 9, 0, "west", "white")
    for x, way in ((-20, "east"), (-12, "west")):
        for z in range(-2, 3):
            b.set(x, 10, z, stairs("stone_brick", way, "top"))
            b.set(x, 11, z, b.stone)
            b.set(x, 12, z, b.stone if z % 2 == 0 else slab("stone_brick"))
            if z % 2 == 0:
                b.set(x, 13, z, slab("stone_brick"))
    b.fill((-19, -13), 11, (-3, 3), slab("smooth_stone"))
    # Towards the court, a timbered watch room on brackets.
    for z in (-2, 2):
        b.set(-12, 6, z, stairs("spruce", "west", "top"))
        b.fill(-12, (1, 4), z, trim)
        b.set(-12, 5, z, stairs("stone_brick", "west"))
    for z in range(-3, 4):
        b.set(-13, 7, z, log("stripped_dark_oak", "z"))
        b.set(-13, 10, z, log("stripped_dark_oak", "z"))
        for y in (8, 9):
            b.set(-13, y, z, log("stripped_dark_oak") if z % 3 == 0 else "glass_pane")
    b.set(-14, 8, 0, "lantern")
    b.carve(-14, (8, 9), (-2, 2))
    b.set(-14, 8, -1, "lantern")
    b.set(-14, 8, 1, "lantern")


def keep(b, trim, tile):
    x0, x1, z0, z1, top = 4, 18, -9, 9, 17
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            edge = x in (x0, x0 + 1, x1 - 1, x1) or z in (z0, z0 + 1, z1 - 1, z1)
            if edge:
                b.fill(x, (WATER if x > 16 else 0, top), z, b.stone)
                b.set(x, 11, z, trim if x in (x0, x1) or z in (z0, z1) else b.stone)
            else:
                b.set(x, 0, z, b.stone)
                b.set(x, 1, z, "stone")
                b.set(x, 2, z, "polished_andesite" if (x + z) % 2 else "stone_bricks")
    # A leaning foot, and piers that end under the parapet.
    ring = [(x0 - 1, z, "east") for z in range(z0, z1 + 1)] + [(x1 + 1, z, "west") for z in range(z0, z1 + 1)]
    ring += [(x, z0 - 1, "south") for x in range(x0, x1 + 1)] + [(x, z1 + 1, "north") for x in range(x0, x1 + 1)]
    piers = {z: 1 for z in (-6, -2, 2, 6)}
    for x, z, way in ring:
        b.fill(x, (0, 1), z, b.stone)
        b.set(x, 2, z, stairs("stone_brick", way))
        at = z if way in ("east", "west") else x - 11
        if (at in piers) if way in ("east", "west") else at in (-4, 0, 4):
            b.fill(x, (2, 14), z, b.stone)
            b.set(x, 11, z, trim)
            b.set(x, 15, z, stairs("stone_brick", way))
        b.set(x, 16, z, stairs("stone_brick", way, "top"))
        b.set(x, 17, z, trim)
        b.set(x, 18, z, b.stone if at % 3 else slab("stone_brick"))
        if at % 3:
            b.set(x, 19, z, slab("stone_brick"))
    b.gable((x0 + 1, x1 - 1), (z0 + 1, z1 - 1), 18, "z", tile, b.stone, "spruce", eaves=0, verge=0)
    for z, out in ((z0 + 1, "north"), (z1 - 1, "south")):
        b.lancet(out, z, 10, (19, 21), 3, "light_blue_stained_glass_pane", sill=False)
        # The gable is one block thick, so its glass has a frame of its own inside the roof.
        b.fill((9, 13), (18, 22), z + (1 if out == "north" else -1), trim, put=True)
        # A pane cannot connect to the side of the roof's stairs here, so the frame replaces them.
        for x in (9, 13):
            b.set(x, 21, z + (1 if out == "north" else -1), trim)
        # The gable's coping stands above the tiles.
        for i in range(7):
            for x, way in ((x0 + 1 + i, "east"), (x1 - 1 - i, "west")):
                b.set(x, 18 + i, z, trim)
                b.set(x, 19 + i, z, stairs("polished_diorite", way) if i < 6 else "chiseled_stone_bricks")
        b.set(11, 26, z, "stone_brick_wall")
    for x in (x0, x1):
        for z in (z0, z1):
            b.tower(x, z, 2, 21, b.stone, "cone", trim, bands=(11, 17), low=WATER if x == x1 else 0, foot=False)
            for y in (6, 7, 14, 15, 20):
                b.set(x + (2 if x == x1 else -2), y, z, "iron_bars" if y != 20 else trim)
    # A dormer over the front.
    b.gable((4, 9), (-2, 2), 20, "x", tile, b.stone, "spruce", put=True, ends=(True, False), verge=0)
    # Stop the main slope inside the dormer so the valleys turn at the intersection.
    for i in range(3):
        b.fill(7 + i, 20 + i, (i - 2, 2 - i), "deepslate_tiles")
    for z in (-3, -2, 2, 3):
        b.drop(9, 20, z)
    b.fill(4, (17, 20), (-2, 2), b.stone)
    b.lancet("west", 4, 0, (19, 20), 1, "light_blue_stained_glass_pane", deep=1, sill=False)
    # The front: tall windows between the piers, and the doorway under a small gable.
    for z in (-5, 4):
        b.lancet("west", x0, z, (5, 8), 2, "glass_pane")
        b.lancet("west", x0, z, (13, 14), 2, "glass_pane")
        b.lancet("east", x1, z, (5, 8), 2, "light_blue_stained_glass_pane")
        b.lancet("east", x1, z, (13, 14), 2, "glass_pane")
    b.lancet("west", x0, -1, (13, 14), 3, "glass_pane")
    for x in (8, 13):
        for side, z in (("north", z0), ("south", z1)):
            b.lancet(side, z, x, (5, 8), 1, "glass_pane")
            b.lancet(side, z, x, (13, 14), 1, "glass_pane")
    b.carve((3, 5), (3, 6), (-1, 1))
    for x in (4, 5):
        b.set(x, 6, -1, stairs("polished_diorite", "north", "top"))
        b.set(x, 6, 1, stairs("polished_diorite", "south", "top"))
        b.fill(x, 2, (-1, 1), trim)
    b.fill((2, 3), (0, 1), (-2, 2), b.stone)
    b.fill((2, 3), 2, (-2, 2), trim)
    b.fill(1, (0, 0), (-2, 2), b.stone)
    b.fill(1, 1, (-2, 2), b.stone)
    b.fill(1, 2, (-2, 2), stairs("stone_brick", "east"))
    b.fill(0, 1, (-3, 3), stairs("stone_brick", "east"))
    b.fill((1, 3), (0, 1), (-3, -3), b.stone)
    b.fill((1, 3), (0, 1), (3, 3), b.stone)
    for z in (-3, 3):
        b.set(1, 2, z, trim)
        b.set(1, 3, z, "lantern")
        b.fill((2, 3), 2, z, slab("stone_brick"))
    for z in (-2, 2):
        b.fill(2, (3, 5), z, "stone_brick_wall")
        b.fill(3, (3, 6), z, trim)
        b.set(2, 6, z, trim)
    b.gable((2, 3), (-2, 2), 7, "x", tile, "stone_bricks", "spruce", verge=0)
    b.fill((2, 3), 6, (-1, 1), log("stripped_spruce", "z"))
    b.lantern(2, 6, 0, 0)
    for z in (-6, 6):
        b.banner(2, 10, z, "west")
    b.lancet("east", x1, -1, (5, 9), 3, "light_blue_stained_glass_pane")


def bailey(b, trim, tile):
    # Paths, the arrival round and lawns.
    for x in range(-12, 2):
        for z in range(-2, 3):
            if abs(z) < 2 or b.r.random() < 0.6:
                b.put(x, 0, z, b.paving)
    for z in range(3, 12):
        for x in (-6, -5, -4):
            if x == -5 or b.r.random() < 0.75:
                b.put(x, 0, z, b.paving)
    for z in range(-9, -2):
        for x in (-7, -6):
            b.put(x, 0, z, b.paving)

    def lamp(x, z):
        b.set(x, 0, z, "stone_bricks")
        b.set(x, 1, z, "chiseled_stone_bricks")
        b.set(x, 2, z, "stone_brick_wall")
        b.set(x, 3, z, "lantern")

    arrival(b, ARRIVAL[0], ARRIVAL[2], trim, "smooth_stone", "chiseled_stone_bricks", lamp)
    smithy(b)
    # A well with its own roof.
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            b.set(-10 + dx, 0, -6 + dz, "cobblestone")
            b.set(-10 + dx, 1, -6 + dz, "water_cauldron[level=3]" if (dx, dz) == (0, 0) else b.pick(("cobblestone", 2), ("mossy_cobblestone", 1)))
    for dx in (-1, 1):
        b.fill(-10 + dx, (2, 3), -6, "spruce_fence")
    b.gable((-11, -9), (-6, -6), 4, "z", "spruce", "spruce_planks", "spruce", eaves=0, verge=1)
    b.skip(OLD_STEPS)
    # Supplies along the north wall, and seats near the arrival.
    for x, y, z, what in ((-14, 1, -9, "barrel[facing=up]"), (-14, 1, -8, "barrel[facing=west]"), (-14, 2, -9, "barrel[facing=up]")):
        b.set(x, 0, z, b.paving)
        b.set(x, y, z, what)
    for z, way in ((-5, "north"), (5, "south")):
        for x in (-10, -9) if z > 0 else (-2, -1):
            b.set(x, 1, z, stairs("spruce", way))
    # A tree with a bench's worth of shade, beds of flowers before the keep and the walls.
    x, z = -11, -11
    b.set(x, 0, z, "dirt")
    b.fill(x, (1, 5), z, log("oak"))
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            for dy in range(4, 9):
                if math.hypot(dx, dz, (dy - 5.6) * 1.25) < 2.9 + b.r.uniform(-0.35, 0.35):
                    b.put(x + dx, dy, z + dz, "oak_leaves[persistent=true]")
    for z in (*range(-8, -3), *range(4, 9)):
        b.put(2, 0, z, "grass_block")
        b.put(2, 1, z, b.pick(("cornflower", 3), ("oxeye_daisy", 2), ("oak_leaves[persistent=true]", 2)))
    b.lawn((-16, 3), (-13, 13), 0.10)
    for x, z in ((-14, 7), (-14, -5)):
        b.bush(x, z, 1.2)
    # Ivy outside.
    b.ivy(-19, -11, (2, 6), "east")
    b.ivy(-19, -10, (4, 6), "east")
    b.ivy(-19, 11, (1, 5), "east")
    for x, low in ((-8, 2), (-7, 1), (-6, 3), (4, 3), (5, 2)):
        b.ivy(x, 17, (low, 6), "north")
        b.ivy(x + 2, -17, (low, 6), "south")
    b.skip(BUSH_DRAWS)


def smithy(b):
    """An open shed on the south wall, with the forge, the anvil and the first chest."""
    x0, x1, z0, z1 = -11, -2, 9, 13
    b.fill((x0, x1), 0, (z0, z1), b.paving)
    for x in (x0, -7, x1):
        b.fill(x, (1, 4), z0, log("stripped_spruce"))
        b.set(x, 1, z0, "cobblestone")
    b.fill((x0, x1), 4, z0, log("stripped_spruce", "x"))
    # Two layers of slabs that rise by half a block a step, and a beam below their front.
    for i, z in enumerate(range(z0 - 1, z1 + 1)):
        for y in (5 + i // 2, 4 + i // 2) if i > 1 else (5,):
            b.fill((x0 - 1, x1 + 1), y, z, slab("deepslate_tile", "top" if i % 2 else "bottom"))
    b.fill((x0 - 1, x1 + 1), 4, z0, log("stripped_spruce", "x"))
    for x in (x0, x1):
        b.fill(x, 5, (z0 + 1, z1), "spruce_planks")
        b.fill(x, 6, (z0 + 3, z1), "spruce_planks")
        b.fill(x, (1, 4), z1, log("stripped_spruce"))
    # The hearth and its chimney, which leads up past the wall.
    b.fill((-9, -5), 1, 13, "bricks")
    for x in (-9, -5):
        b.fill(x, (1, 4), 13, "bricks")
    b.set(-8, 1, 13, "furnace[facing=north,lit=true]")
    b.set(-6, 1, 13, "furnace[facing=north,lit=true]")
    b.set(-7, 1, 13, "campfire[facing=north,lit=true]")
    b.fill((-8, -6), 3, 13, stairs("brick", "south", "top"))
    b.fill((-8, -6), 4, 13, "bricks")
    b.chimney(-7, 13, (4, 11))
    b.fill((x0, x1), 5, 11, log("stripped_spruce", "x"))
    b.set(-6, 1, 10, "anvil[facing=east]")
    b.set(-6, 0, 10, "polished_diorite")
    b.set(-9, 1, 10, "water_cauldron[level=3]")
    b.set(-10, 1, 12, "chest[facing=east]")
    b.set(-10, 1, 13, "barrel[facing=up]")
    b.set(-3, 1, 13, "crafting_table")
    b.set(-3, 1, 12, "barrel[facing=up]")
    b.candles(-3, 2, 12, 2)
    b.set(-9, 4, 11, "lantern[hanging=true]")
    b.set(-4, 4, 11, "lantern[hanging=true]")


def river(b, trim):
    # The terrace behind the keep.
    for x in range(19, 22):
        for z in range(-12, 13):
            b.put(x, 0, z, b.paving)
    for x in range(4, 20):
        for z in (*range(-13, -9), *range(10, 14)):
            b.put(x, 0, z, b.paving if abs(z) == 11 or b.r.random() < 0.3 else "grass_block")
    # A drain in the quay, and steps down to a landing.
    for z in (3, 4, 5):
        # A template does not take water from the river, so the bars below its surface bring their own.
        b.set(22, WATER, z, "iron_bars[waterlogged=true]")
        b.fill(22, (WATER + 1, WATER + 2), z, "iron_bars")
        b.set(23, WATER + 3, z, trim)
    for z in (2, 6):
        b.fill(23, (WATER - 1, WATER + 2), z, trim)
        b.set(23, WATER + 3, z, stairs("polished_diorite", "south" if z < 3 else "north"))
    b.carve(22, (1, 3), (-3, -1))
    for z in (-4, 0):
        b.fill(22, (1, 2), z, trim)
        b.set(22, 3, z, "lantern")
    b.fill((23, 24), 0, (-3, -1), trim)
    b.fill((23, 24), (WATER - 2, -1), (-3, -1), b.stone)
    for i in range(1, 6):
        for x in (23, 24):
            z = -3 - i
            # The high half of the first tread must meet the terrace at y=1.
            b.set(x, 1 - i, z, stairs("stone_brick", "south"))
            b.set(x, -i, z, "stone_bricks")
            b.fill(x, (WATER - 2, -i - 1), z, b.stone)
            for y in range(2 - i, 2):
                b.dig(x, y, z)
    b.set(24, 1, -1, "stone_brick_wall")
    b.set(24, 1, -2, "stone_brick_wall")
    b.set(24, 1, -3, "stone_brick_wall")
    b.set(23, 1, -1, "stone_brick_wall")


def landing(b):
    for x in range(23, 26):
        for z in range(LANDING[0], LANDING[1] + 1):
            for y in range(DECK + 1, 1):
                if not b.has(x, y, z):
                    b.dig(x, y, z)
            b.set(x, DECK, z, slab("spruce", "top"))
    for z in LANDING:
        b.fill(25, (BOTTOM, DECK + 1), z, log("spruce"))
        b.set(25, DECK + 2, z, "lantern")
    b.set(23, DECK + 1, -12, "barrel[facing=up]")
    b.set(23, DECK + 1, -11, "barrel[facing=east]")
    # For whoever swims here.
    for y in range(WATER - 1, DECK + 2):
        b.set(25, y, LANDING[1] + 1, "ladder[facing=south,waterlogged=%s]" % str(y <= WATER).lower())


def wall_steps(b, trim):
    """Stone steps against the north wall. They begin in the open court and rise towards the keep, so the alley beside that stays free."""
    b.carve((-8, 2), (1, 7), (-14, -13))
    b.carve((-4, -1), (7, 8), -14)
    for i in range(7):
        b.fill(-7 + i, (0, i), (-14, -13), b.stone)
        b.fill(-7 + i, i + 1, (-14, -13), stairs("stone_brick", "east"))
    b.fill((0, 1), (0, 6), (-14, -13), b.stone)
    b.fill((0, 1), 7, (-14, -13), trim)
    # Hay is kept dry in an arch below them.
    b.carve((-2, 0), (1, 3), -13)
    b.set(-2, 3, -13, stairs("stone_brick", "west", "top"))
    b.set(0, 3, -13, stairs("stone_brick", "east", "top"))
    b.fill((-2, -1), 1, -13, "hay_block[axis=x]")
    b.set(-2, 2, -13, "hay_block[axis=z]")
    b.set(0, 1, -13, "barrel[facing=up]")


def alley(b):
    """Paving from the court along the north side of the keep to the river tower."""
    for x in range(-8, 17):
        for z in range(-14, -9):
            middle = z in (-14, -13, -12) if x > 2 else z in (-12, -11)
            if b.has(x, 1, z) and not re.search("grass|cornflower|daisy|dandelion|bluet", b.blocks[x, 1, z]) or x > 2 and z == -10:
                continue
            if middle or b.r.random() < 0.45:
                b.set(x, 0, z, b.paving)
                b.drop(x, 1, z)
    # Beams of the wall walk that carry lights.
    for x in (4, 11):
        b.set(x, 7, -14, log("stripped_spruce", "z"))
        b.set(x, 6, -14, "lantern[hanging=true]")


def water_gate(b, trim):
    """The river tower has the castle's way to the water: from the alley through an arch, down inside of it, and out to the landing.

    The terrace is on the same floor as the alley."""
    x0, z0 = 19, -15
    # Its walls and floors, down to the river.
    b.fill((17, 21), (DECK, 0), (z0 - 1, z0 + 1), b.stone)
    b.fill((18, 20), (DECK, 0), (z0 - 2, z0 + 2), b.stone)
    b.fill(17, 0, (z0 - 1, z0 + 1), b.paving)
    # A wall with an arch across the alley. Behind it, a passage goes straight on to the terrace, with the steps on its left.
    b.fill(16, (1, 5), (-14, -11), b.stone)
    b.fill(17, (1, 5), (-12, -11), b.stone, put=True)
    b.carve(15, 1, (-14, -12))
    b.carve((16, 20), (1, 3), (-13, -12))
    b.carve((20, 21), 1, (-12, -11))
    b.fill((16, 20), 0, (-13, -12), b.paving)
    for z, way in ((-14, "north"), (-11, "south")):
        b.fill(16, (1, 4), z, trim)
        b.set(16, 4, z + (1 if z == -14 else -1), stairs("polished_diorite", way, "top"))
    b.fill(16, 5, (-14, -11), trim)
    b.fill(16, 6, (-14, -11), stairs("stone_brick", "east"))
    b.carve((17, 20), 4, (-13, -12))
    b.fill((18, 20), 5, -12, trim)
    b.set(18, 4, -12, "lantern[hanging=true]")
    # Broad steps down to the river, and the arch to the landing.
    for i in range(5):
        x = 18 + i
        for z in range(z0 - 1, z0 + 2):
            for y in range(1 - i, 1):
                b.dig(x, y, z)
            b.set(x, -i, z, stairs("stone_brick", "west"))
            b.set(x, -i - 1, z, "stone_bricks")
    for z in range(z0 - 1, z0 + 2):
        b.set(22, 0, z, trim)
        for y in range(DECK + 1, 0):
            b.dig(23, y, z)
    b.fill(23, 0, (z0 - 2, z0 + 2), trim)
    for z, way in ((z0 - 1, "north"), (z0 + 1, "south")):
        b.set(23, -1, z, stairs("polished_diorite", way, "top"))
    for z in (z0 - 2, z0 + 2):
        b.fill(23, (DECK + 1, -1), z, trim)
    # A boarded ceiling, and what is kept for the river.
    for dx, dz in sorted(octo(3) - rim(octo(3))):
        b.set(x0 + dx, 5, z0 + dz, log("stripped_dark_oak", "z") if dx in (-1, 1) else "spruce_planks")
    for x in (18, 20):
        b.set(x, 4, z0, "lantern[hanging=true]")
    b.set(18, 1, z0 - 2, "barrel[facing=up]")
    b.set(19, 1, z0 - 2, "barrel[facing=south]")
    b.set(18, 2, z0 - 2, "barrel[facing=south]")


NAVE = 5  # The row of the arcades, to both sides of the middle.
BAYS = (7, 11, 15)  # In line with the buttresses outside.
# Whole blocks (#), and slabs in the lower (_) or upper half (-): the mark on the cloth of the Oak Prayer Altar. Two rows of blue above it
# keep its top point clear of the beam, as one looks up at it, and blue shows below it as well.
STAR = ("       ",
        "       ",
        "   #   ",
        "  _#_  ",
        " ##### ",
        "  -#-  ",
        "   #   ")
STAR_OF = "bamboo"  # Gold itself has no slabs.


def chapel(b, trim):
    """Inside the keep: a nave between two arcades, all of the castle's own materials."""
    b.carve((6, 16), (3, 17), (-7, 7))
    b.carve((6, 16), 18, (-4, 4))
    arcades(b, trim)
    ceiling(b)
    sanctuary(b, trim)
    pews(b)
    aisles(b)


def arcades(b, trim):
    """Pillars, arches three wide, a white band above them like those of the walls, and the ceilings of the aisles."""
    for x in range(6, 17):
        for z, out in ((-NAVE, -1), (NAVE, 1)):
            b.fill(x, (9, 17), z, "stone_bricks")
            b.set(x, 9, z, trim)
            for zz in (z + out, z + 2 * out):
                b.set(x, 10, zz, "spruce_planks")
            if x in BAYS:
                b.fill(x, (3, 8), z, trim)
                b.set(x, 3, z, "chiseled_stone_bricks")
                for zz in (z + out, z + 2 * out):
                    b.set(x, 9, zz, log("stripped_dark_oak", "z"))
    for z in (-NAVE, NAVE):
        for x in BAYS:
            for dx, way in ((-1, "east"), (1, "west")):
                b.set(x + dx, 8, z, stairs("stone_brick", way, "top"))
    # The band goes on over the door.
    b.fill(5, 9, (-4, 4), trim)


def ceiling(b):
    """A coved ceiling of boards, high enough for the star, on arched braces, with one whole truss over the pews."""
    under = (18, 18, 18, 17, 16)  # Its height from the middle out.
    for x in range(6, 17):
        rib = x in BAYS[:2]
        for s in range(5):
            for z, way in ((-s, "north"), (s, "south")):
                if s < 3:
                    b.set(x, 18, z, log("stripped_dark_oak", "z" if rib else "x") if rib or s == 0 else "spruce_planks")
                else:
                    b.set(x, under[s], z, "dark_oak_planks" if rib else stairs("spruce", way, "top"))
                    b.fill(x, (under[s] + 1, 18), z, "spruce_planks")
                if rib and s > 1:
                    b.set(x, under[s] - 1, z, stairs("dark_oak", way, "top"))
    x = BAYS[1]
    b.fill(x, 15, (-4, 4), log("stripped_dark_oak", "z"))
    b.fill(x, (16, 17), 0, log("stripped_dark_oak"))
    for z, way in ((-1, "south"), (1, "north")):
        b.set(x, 16, z, stairs("dark_oak", way))
        b.set(x, 17, z, "dark_oak_planks")
    for z, way in ((-4, "north"), (4, "south")):
        b.set(x, 14, z, stairs("dark_oak", way, "top"))
    for z in (-3, 3):
        b.lantern(BAYS[0], 16, z, 7)
        b.lantern(x, 15, z, 6)
        b.set(x, 16, z, "lantern")  # Light for the star and the boards.


def star(b, trim):
    """A golden star with four points before blue cloth. The cloth lies in the inner layer of the wall, unseen from the river."""
    b.fill(17, 10, (-3, 3), trim)
    for row, line in enumerate(STAR):
        for z, kind in enumerate(line, -3):
            y = 17 - row
            b.set(17, y, z, "blue_wool")
            if kind != " ":
                b.set(16, y, z, {"#": STAR_OF + "_planks", "_": slab(STAR_OF), "-": slab(STAR_OF, "top")}[kind])
    for z in (-4, 4):
        b.fill(16, (10, 15), z, "stone_bricks")
        b.set(16, 9, z, stairs("stone_brick", "east", "top"))


def sanctuary(b, trim):
    """The altar on two steps before the middle window to the river, and the star over it."""
    b.fill(13, 3, (-4, 4), stairs("polished_diorite", "east"))
    b.fill((14, 16), 3, (-4, 4), trim)
    b.fill(14, 4, (-2, 2), stairs("polished_diorite", "east"))
    b.fill((15, 16), 4, (-2, 2), trim)
    star(b, trim)
    # A pillar with a banner on each side of the window.
    for z in (-3, 3):
        b.set(16, 4, z, "chiseled_stone_bricks")
        b.fill(16, (5, 7), z, trim)
        b.set(16, 8, z, stairs("polished_diorite", "east", "top"))
        b.set(16, 9, z, "lantern")
        b.banner(15, 7, z, "west")
    b.set(15, 5, 0, "oak_prayer_altar[facing=west]")
    for z in (-2, 2):
        b.set(16, 5, z, "chiseled_stone_bricks")
        b.candles(16, 6, z, 4)
        b.candles(15, 5, z, 3, "yellow")
    b.set(14, 4, -4, "chiseled_stone_bricks")
    b.candles(14, 5, -4, 4)
    b.set(14, 4, 4, "lectern[facing=west]")


def pews(b):
    for x in range(6, 13):
        for z in (-1, 0, 1):
            b.set(x, 3, z, "blue_carpet" if z == 0 else "white_carpet")
    for x in (8, 10, 12):
        b.fill(x, 3, (-4, -2), stairs("spruce", "west"))
        b.fill(x, 3, (2, 4), stairs("spruce", "west"))
    for z, way in ((-4, "south"), (4, "north")):
        b.banner(11, 8, z, way)
    # A font beside the door, and books on the other side.
    b.set(6, 3, -3, "water_cauldron[level=3]")
    b.fill(6, 3, (3, 4), "bookshelf")
    b.set(6, 4, 4, "potted_cornflower")
    b.candles(6, 4, 3, 2)


def aisles(b):
    """A vestry with the second chest at the end of the north aisle, and a shrine at that of the south one."""
    b.set(16, 3, -7, "barrel[facing=up]")
    b.candles(16, 4, -7, 2)
    b.set(16, 3, -6, "chest[facing=west]")
    b.fill((14, 15), 3, -7, "bookshelf")
    b.set(14, 4, -7, "potted_oxeye_daisy")
    b.fill(16, 3, (6, 7), "chiseled_stone_bricks")
    b.candles(16, 4, 6, 3, "yellow")
    b.candles(16, 4, 7, 4)
    b.set(15, 3, 7, "potted_cornflower")
    for x in (9, 13):
        for z in (-6, 6):
            b.lantern(x, 10, z, 0)
