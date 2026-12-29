"""What the designs of Lumbridge Castle have in common: materials, walls, towers, roofs, and writing the list of blocks.

All designs are drawn with the gate in the west (-x) and the river in the east (+x). y 0 is the ground's top block. Writing turns them
towards the real river.
"""
import math
import random
import re
import sys

SITE, FLOOR = (-146, -220), 68
WATER = 62 - FLOOR  # The top layer of the river, seen from the floor.
EYE = 1.62
AIR = "minecraft:air"
WAYS = {"east": (1, 0), "south": (0, 1), "west": (-1, 0), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "north": "south", "south": "north"}
# A quarter turn to the left, which brings the east to the north, where the river is at the site.
LEFT = {"east": "north", "north": "west", "west": "south", "south": "east"}
OURS = set()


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
    def __init__(self, seed, shore):
        # Where the river front ends to the east and to both sides. The ground keeps its shape before it, and falls away beside it.
        self.shore = shore
        # Whether the ground around it becomes slopes that one can walk up, instead of steps of two.
        self.gentle = False
        self.blocks, self.trail, self.shots, self.views, self.r, self.seed = {}, {}, [], [], random.Random(seed), seed

    # ---- Blocks ----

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

    def dark(self, x, y, z):
        n = self.noise(x, y, z)
        if y <= -4:
            return self.pick(("cobbled_deepslate", 5), ("deepslate_bricks", 3), ("mossy_cobblestone", 1))
        return self.pick(("cracked_deepslate_bricks", 3), ("deepslate_bricks", 4)) if n > 0.62 else "deepslate_bricks"

    def plaster(self, x, y, z):
        return self.pick(("calcite", 14), ("diorite", 1))

    def paving(self, x, y, z):
        n = self.noise(x, y, z, 3.0, 9)
        if n > 0.6:
            return self.pick(("andesite", 4), ("cobblestone", 2), ("gravel", 1))
        if n < 0.36:
            return self.pick(("mossy_cobblestone", 3), ("cobblestone", 3), ("gravel", 2))
        return self.pick(("stone_bricks", 4), ("cobblestone", 3), ("andesite", 2), ("stone", 1))

    def track(self, x, y, z):
        return self.pick(("gravel", 5), ("cobblestone", 1)) if self.noise(x, y, z, 3.5, 13) > 0.62 else "dirt_path"

    # ---- Walls ----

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
            if foot:
                self.fill(cx + dx, (low, 0), cz + dz, mat, put=True)
                self.put(cx + dx, 1, cz + dz, stairs(kind, way))
            self.set(cx + dx, high, cz + dz, stairs(kind, way, "top"))
            if crown == "merlon":
                self.set(cx + dx, high + 1, cz + dz, trim)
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

    def cone(self, cx, cz, r, y, kind, steep=2, top="lightning_rod"):
        full = kind if "copper" in kind else kind + ("_planks" if kind in ("spruce", "oak", "dark_oak") else "s")
        for ring in range(r, 0, -1):
            cells = octo(ring)
            for i in range(1 if ring == r else steep):
                last = i == steep - 1 or ring == r
                for dx, dz in sorted(cells):
                    edge = (dx, dz) in rim(cells)
                    self.set(cx + dx, y, cz + dz, stairs(kind, inward(dx, dz)) if edge and last else full)
                y += 1
        self.set(cx, y, cz, full)
        self.set(cx, y + 1, cz, "deepslate_tile_wall" if "copper" in kind else kind + ("_fence" if full.endswith("planks") else "_wall"))
        if top:
            self.set(cx, y + 2, cz, top)
        return y

    # ---- Roofs ----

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

    # ---- Details ----

    def lancet(self, side, face, t, ys, wide=1, glass="glass_pane", trim="polished_andesite", kind="stone_brick", deep=2, sill=True):
        """A pointed window through a wall, with its glass set back by one and a sill outside. t is its first cell, `wide` 1, 2 or 3."""
        dx, dz = WAYS[BACK[side]]

        def at(s, o):
            return (face + dx * o, s) if dx else (s, face + dz * o)

        near, far = ("north", "south") if dx else ("west", "east")
        for s in range(t, t + wide):
            for y in span(ys):
                for o in range(deep):
                    self.drop(at(s, o)[0], y, at(s, o)[1])
                x, z = at(s, min(1, deep - 1))
                self.set(x, y, z, glass)
            if sill:
                x, z = at(s, -1)
                self.put(x, ys[0] - 1, z, stairs(kind, BACK[side], "top"))
        top = ys[1] + 1
        for o in range(deep):
            if wide == 1:
                self.set(at(t, o)[0], top, at(t, o)[1], trim)
            else:
                x, z = at(t, o)
                self.set(x, top, z, stairs(kind, near, "top"))
                x, z = at(t + wide - 1, o)
                self.set(x, top, z, stairs(kind, far, "top"))
                if wide == 3:
                    x, z = at(t + 1, o)
                    self.set(x, top, z, glass if o == min(1, deep - 1) else AIR)
                    self.set(x, top + 1, z, trim)
        if wide > 1:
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

    def flag(self, x, y, z, base, *patterns):
        """A banner on a pole, seen from the west."""
        self.fill(x, (y, y + 2), z, "spruce_fence")
        self.set(x, y + 3, z, "%s_banner[rotation=4]{patterns:[%s]}" % (base, ",".join(
            '{pattern:"minecraft:%s",color:"%s"}' % each for each in patterns)))

    def lantern(self, x, y, z, links, kind="lantern"):
        """Hangs `links` links below the block at y."""
        for i in range(1, links + 1):
            self.set(x, y - i, z, "iron_chain[axis=y]")
        self.set(x, y - links - 1, z, kind + "[hanging=true]")

    def candles(self, x, y, z, count, color="white"):
        self.set(x, y, z, "%s_candle[candles=%d,lit=true]" % (color, count))

    def banner(self, x, y, z, facing, base, *patterns):
        self.set(x, y, z, "%s_wall_banner[facing=%s]{patterns:[%s]}" % (base, facing, ",".join(
            '{pattern:"minecraft:%s",color:"%s"}' % each for each in patterns)))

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
                    self.set(x, 1, z, "short_grass")

    def green(self, gate):
        """Level grass before the gate, as a hump would hide it."""
        self.lawn((-40, gate), (-7, 7), 0.06)

    def bush(self, x, z, r=1.3, kind="oak", y=1):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(0, 3):
                    if math.hypot(dx, dz, dy * 1.2) < r + self.r.uniform(-0.2, 0.3):
                        self.put(x + dx, y + dy, z + dz, kind + "_leaves[persistent=true]")

    def road(self, xs, z, wide=2):
        """The way to the gate. It winds a little and frays at its edges."""
        for x in span(xs):
            mid = z + 1.6 * math.sin((x - xs[1]) * 0.22) * min(1, (xs[1] - x) / 6)
            for zz in range(math.floor(mid - wide - 1), math.ceil(mid + wide + 1) + 1):
                away = abs(zz - mid)
                if away <= wide - 0.4 or away <= wide + 0.8 and self.r.random() < 0.45:
                    if x < -40:
                        self.trail[(x, zz)] = self.track(x, 0, zz)
                    else:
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

    # ---- Cameras ----

    def shot(self, name, eye, target, fov=70, clear=0):
        self.shots.append((name, eye, target, fov))
        if clear:
            for i in range(0, 4):
                part = i / 4
                self.views.append((round(eye[0] + (target[0] - eye[0]) * part), round(eye[2] + (target[2] - eye[2]) * part), clear))

    # ---- Output ----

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

    def write(self, path, new, old):
        for p in sorted(self.loose()):
            print("%s: drops loose %s at %s" % (path.stem, self.blocks.pop(p), p))
        lines = ["site %d %d %d" % (SITE[0], FLOOR, SITE[1]), "river north %d %d" % self.shore]
        lines += ["gentle"] if self.gentle else []
        for (x, y, z), block in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0])):
            bare = name = re.split(r"[\[{]", block)[0]
            name = name if ":" in name else ("wildycraft:" if name in OURS else "minecraft:") + name
            if name not in new:
                sys.exit("26.1.2 has no block " + name)
            if name.replace("iron_chain", "chain").replace("short_grass", "grass") not in old:
                sys.exit("1.20.1 has no block " + name)
            lines.append("b %d %d %d %s%s" % (z, y, -x, name, turned(block[len(bare):])))
        # The road follows the ground.
        lines += ["trail %d %d minecraft:%s" % (z, -x, block) for (x, z), block in self.trail.items()]
        for x, z, r in self.views:
            lines.append("clear %d %d %d" % (z, -x, r))
        for name, eye, target, fov in self.shots:
            (ex, ey, ez), (tx, ty, tz) = [(p[2], p[1], 1 - p[0]) for p in (eye, target)]
            dx, dy, dz = tx - ex, ty - ey, tz - ez
            yaw, pitch = math.degrees(math.atan2(-dx, dz)), -math.degrees(math.atan2(dy, math.hypot(dx, dz)))
            lines.append("shot %s %.2f %.2f %.2f %.1f %.1f %d" % (name, ex, ey - EYE, ez, yaw, pitch, fov))
        path.write_text("\n".join(lines) + "\n")
        real = [p for p, b in self.blocks.items() if b != AIR and p[0] >= -23 and b != "grass_block"]
        size = ["%d..%d" % (min(p[i] for p in real), max(p[i] for p in real)) for i in range(3)]
        print("%s: %d blocks, x %s, z %s, y %s without its road" % (path.stem, len(self.blocks), size[0], size[2], size[1]))


def turned(state):
    """The properties of a block after a quarter turn to the left."""
    cut = state.find("{")
    props, data = (state, "") if cut < 0 else (state[:cut], state[cut:])
    props = re.sub(r"facing=(\w+)", lambda m: "facing=" + LEFT.get(m[1], m[1]), props)
    props = re.sub(r"axis=([xz])", lambda m: "axis=" + ("z" if m[1] == "x" else "x"), props)
    props = re.sub(r"rotation=(\d+)", lambda m: "rotation=%d" % ((int(m[1]) - 4) % 16), props)
    props = re.sub(r"\b(east|north|west|south)=", lambda m: LEFT[m[1]] + "=", props)
    return props + data
