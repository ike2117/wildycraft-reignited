"""The third round's stone: sculptures that are made once and used four times. Built on sculpt.py, which it does not change.

Of anything with four equal sides only a quarter gets models, and block states turn them. Bevels are single leaning faces of 22.5
degrees, and signs are flat, glowing faces in shallow panels, so all of it takes a small part of the second round's models.
"""
import json
import math

from sculpt import CROSS, DIRS, GLOW, GLYPHS, ID, STONE, Canvas, Sculpture, noise, pack, save, spread

FRAMES = 16
TAU = 2 * math.pi
ASH = [(0x1b, 0x16, 0x15), (0x2a, 0x23, 0x22), (0x3a, 0x31, 0x2f), (0x4b, 0x40, 0x3d), (0x5d, 0x50, 0x4b), (0x72, 0x63, 0x5c), (0x8d, 0x7c, 0x72), (0xaa, 0x97, 0x8a)]
LIGHTS = {
    "ember": [(0x4c, 0x12, 0x08), (0x92, 0x2a, 0x0a), (0xd2, 0x51, 0x10), (0xf4, 0x86, 0x20), (0xff, 0xbb, 0x4a), (0xff, 0xec, 0xac)],
    "orchid": [(0x3a, 0x0e, 0x42), (0x66, 0x1c, 0x78), (0x97, 0x31, 0xac), (0xc2, 0x58, 0xd2), (0xe2, 0x98, 0xec), (0xff, 0xe4, 0xff)]}


def tone(value):
    return ASH[max(0, min(7, int(round(value))))]


def ink(index, h, v, size=2):
    """Whether a sign has ink at h, v pixels from its middle. h goes right and v up."""
    col, row = math.floor(h / size + 2.5), math.floor(3.5 - v / size)
    return 0 <= col < 5 and 0 <= row < 7 and GLYPHS[index % len(GLYPHS)][row][col] == "#"


class Masonry(Sculpture):
    """grain(side, across, y, x, z) gives the tone of a place, from 0 to 7, or None for the plain stone."""

    def __init__(self, name, seed, light, glow, grain=None):
        super().__init__(name, seed, light=light)
        self.colors, self.glow, self.grain = LIGHTS[glow], glow, grain
        # {cell: [(element without its texture place, face, atlas, patch number, part of the patch)]}
        self.extra, self.patches = {}, {"slope": [], "ink": []}

    # ---- Paint ----

    @staticmethod
    def across(side, x, z):
        """The place on a side as one sees it, from left to right."""
        return {"south": x, "north": -x, "east": -z, "west": z}[side]

    def plain(self, side, h, y):
        """Worn stone without a seam where a quarter meets the next: in the middle of a side all sides are the same."""
        far = max(-6, min(6, h)) / 3
        n = 0.62 * noise(abs(h) / 5, y / 7, far, self.seed) + 0.38 * noise(abs(h) / 2, y / 2.4, far, self.seed + 1)
        return 3.6 + (n - 0.5) * 5

    def color(self, at, name, value):
        d = DIRS[name]
        axis = 0 if d[0] else 1 if d[1] else 2
        x, y, z = at
        lift = 0
        for t in CROSS[axis]:
            px, py, pz = x + t[0], y + t[1], z + t[2]
            if self.get(px + d[0], py + d[1], pz + d[2]):
                lift = min(lift, -1.4 if t[1] >= 0 else -0.7)
            elif lift >= 0 and not self.get(px, py, pz) and not self.get(px - d[0], py - d[1], pz - d[2]) \
                    and not self.get(px - 2 * d[0], py - 2 * d[1], pz - 2 * d[2]):
                # Corners shine more than the edges of a step, or a tapered stone would be all lines.
                lift = max(lift, 0.8 if axis == 1 or t[1] else 1.9)
        own = self.grain(name, x + 0.5, y + 0.5, z + 0.5) if self.grain else None
        if isinstance(own, tuple):
            return own
        if own is None:
            own = self.plain("south", x + 0.5, z + 0.5) if axis == 1 else self.plain(name, self.across(name, x + 0.5, z + 0.5), y + 0.5)
        return tone(own + lift)

    # ---- Leaning faces and signs ----

    def patch(self, atlas, w, h, paint):
        self.patches[atlas].append((w, h, paint))
        return len(self.patches[atlas]) - 1

    def facet(self, side, y, near, far, low, high, lean=22.5, paint=None, glow=None, wanted=None, dx=0.0, dz=0.0):
        """A face that leans from `near` pixels off the axis at y to `far`. low and high are its ends across, at its foot and at its top,
        in x or z. glow(h, up, t) makes it shine, where up goes from 0 to 1."""
        run = abs(far - near)
        long = run / math.sin(math.radians(lean)) if lean else high[2]
        a, b = min(low[0], high[0]), max(low[1], high[1])
        fine = 4
        across = "x" if side in ("south", "north") else "z"
        off = dx if across == "x" else dz
        middle = [v for v in range(math.floor((a + off) / 16) * 16, math.ceil((b + off) / 16) * 16, 16)]
        for start in middle:
            u0, u1 = max(a + off, start), min(b + off, start + 16)
            if u1 - u0 < 0.05:
                continue
            place = near * (1 if side in ("south", "east") else -1) + (dz if across == "x" else dx)
            reach = max(near, far, key=abs) * (1 if side in ("south", "east") else -1) + (dz if across == "x" else dx)
            inside = reach - (0.01 if side in ("south", "east") else -0.01)
            cell = (start // 16, math.floor(y / 16), math.floor(inside / 16))
            cell = cell if across == "x" else (cell[2], cell[1], cell[0])
            if wanted and not wanted(cell):
                continue

            def at(px, py, t=0.0, u0=u0):
                h, up = u0 - off + (px + 0.5) / fine, 1 - (py + 0.5) / fine / long
                left, right = low[0] + (high[0] - low[0]) * up, low[1] + (high[1] - low[1]) * up
                if not left - 0.12 <= h <= right + 0.12:
                    return None
                h, rise = math.floor(h) + 0.5, math.floor(up * long) + 0.5
                view = h if side in ("south", "west") else -h
                if glow:
                    return glow(h, rise / long, t)
                edge = min(h - left if left < -0.01 or low[0] > 0.01 else 9, right - h if right > 0.01 else 9)
                own = paint(side, view, y + rise) if paint else self.plain(side, view, y + rise)
                return tone(own + (1.7 if edge < 1 else 0) + (0.7 if rise > long - 1 else 0.25 if far < near else -0.9))

            number = self.patch("ink" if glow else "slope", math.ceil((u1 - u0) * fine), math.ceil(long * fine), at)
            lo, hi = [0, y - cell[1] * 16, 0], [0, y - cell[1] * 16 + long, 0]
            i, j = (0, 2) if across == "x" else (2, 0)
            lo[i], hi[i] = u0 - cell[i] * 16, u1 - cell[i] * 16
            lo[j] = hi[j] = place - cell[j] * 16
            element = {"from": [round(v, 4) for v in lo], "to": [round(v, 4) for v in hi]}
            if lean:
                origin = [8, lo[1], 8]
                origin[j] = lo[j]
                sign = {"south": -1, "north": 1, "east": 1, "west": -1}[side] * (1 if far < near else -1)
                element["rotation"] = {"origin": [round(v, 4) for v in origin], "axis": "x" if across == "x" else "z", "angle": sign * lean}
            if glow:
                element.update(shade=False, light_emission=15)
            self.extra.setdefault(cell, []).append((element, side, "ink" if glow else "slope", number, ((u1 - u0) * fine, long * fine)))

    def skirt(self, y, near, far, lean=22.5, paint=None, glow=None):
        """Four leaning faces around the axis, of which only the quarter at +x +z is made."""
        for side in ("south", "east"):
            self.facet(side, y, near, far, (0, near), (0, far), lean, paint, glow)

    def sign(self, side, plane, a, b, paint, wanted=None):
        """A flat face that shines, just before a wall at `plane` or above a floor. a and b: its ends in x or z, and in y (in z on a floor).
        paint(place, place, t) gives a color or None."""
        out = 1 if side in ("south", "east", "up") else -1
        for ca in range(a[0] // 16, (a[1] - 1) // 16 + 1):
            for cb in range(b[0] // 16, (b[1] - 1) // 16 + 1):
                deep = math.floor((plane - out * 0.01) / 16)
                cell = (ca, deep, cb) if side == "up" else (ca, cb, deep) if side in ("south", "north") else (deep, cb, ca)
                if wanted and not wanted(cell):
                    continue
                a0, a1, b0, b1 = max(a[0], ca * 16), min(a[1], ca * 16 + 16), max(b[0], cb * 16), min(b[1], cb * 16 + 16)
                drawn = [(u, v) for u in range(a0, a1) for v in range(b0, b1) if paint(u + 0.5, v + 0.5, 0.0)]
                if not drawn:
                    continue
                # Only as large as what is drawn on it.
                a0, a1 = min(u for u, _ in drawn), max(u for u, _ in drawn) + 1
                b0, b1 = min(v for _, v in drawn), max(v for _, v in drawn) + 1
                if side == "up":
                    at = lambda px, py, t, a0=a0, b0=b0: paint(a0 + px + 0.5, b0 + py + 0.5, t)
                else:
                    at = lambda px, py, t, a0=a0, b1=b1: paint(a0 + px + 0.5, b1 - py - 0.5, t)
                number = self.patch("ink", a1 - a0, b1 - b0, at)
                p = round(plane + 0.04 * out - deep * 16, 4)
                a0, a1, b0, b1 = a0 - ca * 16, a1 - ca * 16, b0 - cb * 16, b1 - cb * 16
                lo, hi = ([a0, p, b0], [a1, p, b1]) if side == "up" else ([a0, b0, p], [a1, b1, p]) if side in ("south", "north") else ([p, b0, a0], [p, b1, a1])
                self.extra.setdefault(cell, []).append(({"from": lo, "to": hi, "shade": False, "light_emission": 15}, side, "ink", number, (a1 - a0, b1 - b0)))

    # ---- Output ----

    def atlas(self, assets, kind):
        """Paints the patches of one kind. Returns their corners and the size of the sheet."""
        patches = self.patches[kind]
        if not patches:
            return {}, 16
        places, size = pack({i: (w + 2, h + 2) for i, (w, h, _) in enumerate(patches)})
        frames = FRAMES if kind == "ink" else 1
        sheet = Canvas(size, size * frames)
        for i, (w, h, paint) in enumerate(patches):
            ox, oy = places[i]
            for f in range(frames):
                for y in range(h):
                    for x in range(w):
                        c = paint(x, y, f / FRAMES)
                        if c:
                            sheet.set(ox + 1 + x, oy + 1 + y + f * size, c)
        if kind == "slope":
            spread(sheet)
        sheet.save(assets / "textures/block/landmark" / ("%s_%s.png" % (self.name, kind)),
                   {"frametime": 2, "interpolate": True, "width": size, "height": size} if kind == "ink" else None)
        return places, size

    def glowing(self, assets):
        """What shines inside of the stone: 32 by 32, and it repeats."""
        sheet = Canvas(32, 32 * FRAMES)
        for f in range(FRAMES):
            t = f / FRAMES * TAU
            for y in range(32):
                for x in range(32):
                    u, v = x / 32 * TAU, y / 32 * TAU
                    w = math.sin(2 * v + 1.6 * math.sin(2 * u) + t) + math.sin(3 * u + 2 * math.sin(v - t)) + 0.7 * math.sin(3 * v - 2 * u + 2 * t)
                    sheet.set(x, y + f * 32, self.colors[max(1, min(4, 3 + round(w * 0.5 - 0.35)))])
        sheet.save(assets / "textures/block/landmark" / (self.name + "_glow.png"), {"frametime": 2, "interpolate": True})

    def boxed(self, wanted):
        """The visible faces of the wanted cells only."""
        whole, self.cells = self.cells, {k: c for k, c in self.cells.items() if wanted(k)}
        own = self.cells
        try:
            seen = {}
            boxes = {k: self.boxes(c) for k, c in own.items()}
            self.cells = whole
            for key, found in boxes.items():
                bx, by, bz = (k * 16 for k in key)
                parts = []
                for x0, y0, z0, x1, y1, z1, value in found:
                    sides = {}
                    for name, (dx, dy, dz) in DIRS.items():
                        xs = (x1 - 1,) if dx > 0 else (x0,) if dx < 0 else range(x0, x1)
                        ys = (y1 - 1,) if dy > 0 else (y0,) if dy < 0 else range(y0, y1)
                        zs = (z1 - 1,) if dz > 0 else (z0,) if dz < 0 else range(z0, z1)
                        open_ = [(bx + x, by + y, bz + z) for x in xs for y in ys for z in zs if not self.get(bx + x + dx, by + y + dy, bz + z + dz)]
                        if open_:
                            sides[name] = open_
                    if sides:
                        parts.append(((x0, y0, z0, x1, y1, z1), value, sides))
                seen[key] = parts
            return seen
        finally:
            self.cells = whole

    def write(self, assets, wanted=lambda cell: True):
        """Writes models, textures and block states with four turns each. Returns {cell: (block, model number, faces)}."""
        faces = self.boxed(wanted)
        islands = {}
        for parts in faces.values():
            for _, value, sides in parts:
                if value & 3 == STONE:
                    for name, seen in sides.items():
                        us, vs = zip(*(self.flat(p, name) for p in seen))
                        old = islands.get((value >> 2, name), (999, 999, -999, -999))
                        islands[(value >> 2, name)] = (min(old[0], *us), min(old[1], *vs), max(old[2], *us), max(old[3], *vs))
        places, size = pack({k: (v[2] - v[0] + 3, v[3] - v[1] + 3) for k, v in islands.items()})
        sheet = Canvas(size, size)
        self.glowing(assets)
        atlases = {kind: self.atlas(assets, kind) for kind in self.patches}
        out, counts = {}, {False: [], True: []}
        for key in sorted(set(faces) | {k for k in self.extra if wanted(k)}):
            elements, shining = [], 0
            for box, value, sides in faces.get(key, ()):
                element, glows = self.element(key, box, value, sides, islands, places, size, sheet)
                elements.append(element)
                shining += glows
            for element, side, kind, number, (w, h) in self.extra.get(key, ()):
                (px, py), full = atlases[kind][0][number], atlases[kind][1]
                uv = [(px + 1) * 16 / full, (py + 1) * 16 / full, (px + 1 + w) * 16 / full, (py + 1 + h) * 16 / full]
                if side in ("north", "east"):
                    uv[0], uv[2] = uv[2], uv[0]
                elements.append({**element, "faces": {side: {"uv": [round(v, 5) for v in uv], "texture": "#" + kind}}})
                shining += (w * h) / 3 if kind == "ink" else 0
            if not elements:
                continue
            lit = shining > 20
            number = len(counts[lit])
            model = "landmark/%s_%s%d" % (self.name, "lit_" if lit else "", number)
            counts[lit].append(model)
            textures = {"particle": ID + "forinthry_stone", "all": ID + "landmark/" + self.name, "glow": ID + "landmark/%s_glow" % self.name}
            textures.update({k: ID + "landmark/%s_%s" % (self.name, k) for k in self.patches if self.patches[k]})
            save(assets / "models/block" / (model + ".json"), {"ambientocclusion": False, "render_type": "minecraft:cutout",
                                                               "textures": textures, "elements": elements})
            out[key] = ("landmark_%s%s" % (self.name, "_lit" if lit else ""), number, sum(len(e["faces"]) for e in elements))
        for lit, models in counts.items():
            if models:
                self.turned(assets, "landmark_%s%s" % (self.name, "_lit" if lit else ""), models, self.light if lit else 0)
        spread(sheet)
        sheet.save(assets / "textures/block/landmark" / (self.name + ".png"))
        return out

    def element(self, key, box, value, sides, islands, places, size, sheet):
        base = [k * 16 for k in key]
        glow, shown, glows = value & 3 == GLOW, {}, 0
        for name, seen in sides.items():
            (ua, va), (ub, vb) = (self.flat([base[i] + box[i + j] for i in range(3)], name) for j in (0, 3))
            if name not in ("up", "down"):
                va, vb = vb + 1, va + 1
            if glow:
                glows += len(seen)
                if name not in ("up", "down"):
                    va, vb = va + 15, vb + 15
                ox, oy, scale = ua // 16 * 16 % 32 - ua // 16 * 16, va // 16 * 16 % 32 - va // 16 * 16, 0.5
            else:
                px, py = places[(value >> 2, name)]
                left, high = islands[(value >> 2, name)][:2]
                ox, oy, scale = px + 1 - left, py + 1 - high, 16 / size
                for p in seen:
                    u, v = self.flat(p, name)
                    sheet.set(u + ox, v + oy, self.color(p, name, value))
            uv = [(ua + ox) * scale, (va + oy) * scale, (ub + ox) * scale, (vb + oy) * scale]
            if name in ("north", "east"):
                uv[0], uv[2] = uv[2], uv[0]
            if name == "down":
                uv[1], uv[3] = uv[3], uv[1]
            shown[name] = {"uv": [round(c, 5) for c in uv], "texture": "#glow" if glow else "#all"}
        element = {"from": list(box[:3]), "to": list(box[3:]), "faces": shown}
        if glow:
            element.update(shade=False, light_emission=15)
        return element, glows

    def turned(self, assets, name, models, light):
        """part = 4 * model + turn. For real this would be a part and a facing."""
        variants = {}
        for i, model in enumerate(models):
            for turn in range(4):
                variants["part=%d" % (4 * i + turn)] = {"model": "wildycraft:block/" + model, **({"y": 90 * turn} if turn else {})}
        save(assets / "blockstates" / (name + ".json"), {"variants": variants})
        with open(assets / "landmark_blocks.txt", "a") as out:
            out.write("%s %d %d %s\n" % (name, 4 * len(models), light, self.glow))


def state(made, turn):
    return "%s[part=%d]" % (made[0], 4 * made[1] + turn % 4)
