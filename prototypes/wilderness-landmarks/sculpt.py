"""Turns shapes made of single pixels (16 to a block) into the block models and textures of the second round. Standard library only.

A Sculpture is cut into cells of one block. Every cell gets a model of its own, made of boxes that stay inside the cell and never turn,
so 1.20.1 can load them too. The texture is painted from the shape: light along sharp edges and dark in the corners.
"""
import json
import math
import random
import struct
import zlib
from concurrent.futures import ProcessPoolExecutor
from multiprocessing import get_context

STONE, GLOW = 1, 2
ID = "wildycraft:block/"
DIRS = {"east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0), "south": (0, 0, 1), "north": (0, 0, -1)}
CROSS = {0: ((0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)), 1: ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)),
         2: ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0))}
GLOOM = [(0x15, 0x11, 0x1f), (0x1f, 0x1a, 0x2d), (0x2a, 0x23, 0x3c), (0x37, 0x2e, 0x4d), (0x47, 0x3c, 0x62), (0x64, 0x56, 0x86), (0x8c, 0x7c, 0xb4)]
VIOLET = [(0x2a, 0x0e, 0x4a), (0x47, 0x1a, 0x80), (0x6d, 0x2f, 0xc2), (0x98, 0x55, 0xee), (0xc4, 0x90, 0xff), (0xf3, 0xe0, 0xff)]
SHEET = 64
GLYPHS = [g.split("|") for g in (
    "..#..|.###.|#.#.#|..#..|..#..|.#.#.|#...#", "#...#|#...#|.###.|..#..|.###.|#...#|#...#",
    ".###.|#....|#.##.|#..#.|#.##.|#....|.###.", "..#..|.#.#.|#...#|#.#.#|#...#|.#.#.|..#..",
    "#.#.#|#.#.#|#.#.#|.###.|..#..|..#..|.###.", "####.|...#.|.###.|.#...|.###.|...#.|####.",
    "..#..|..#..|#####|..#..|.#.#.|.#.#.|#...#", "#...#|##..#|#.#.#|#..##|#...#|.....|#####",
    ".#.#.|.#.#.|##.##|.....|##.##|.#.#.|.#.#.", "#####|....#|.##.#|.#..#|.####|.#...|.####")]


def png(path, width, height, pixels):
    """pixels: a bytearray of RGBA."""
    rows = b"".join(b"\0" + bytes(pixels[y * width * 4:(y + 1) * width * 4]) for y in range(height))
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))


class Canvas:
    def __init__(self, width, height):
        self.width, self.height, self.data = width, height, bytearray(width * height * 4)

    def set(self, x, y, rgb, alpha=255):
        i = (y * self.width + x) * 4
        self.data[i:i + 4] = bytes((*rgb, alpha))

    def save(self, path, animation=None):
        path.parent.mkdir(parents=True, exist_ok=True)
        png(path, self.width, self.height, self.data)
        if animation:
            path.with_name(path.name + ".mcmeta").write_text(json.dumps({"animation": animation}))


def lerp(points, at):
    """A line through points of (place, value), and level beyond its ends."""
    if at <= points[0][0]:
        return points[0][1]
    for (a, u), (b, v) in zip(points, points[1:]):
        if at <= b:
            return u + (v - u) * (at - a) / (b - a)
    return points[-1][1]


_corner = {}


def noise(x, y, z, seed):
    """Smooth noise from 0 to 1 with a grain of one unit."""
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - ix, y - iy, z - iz
    fx, fy, fz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)
    total = 0
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1):
                key = (ix + i, iy + j, iz + k, seed)
                value = _corner.get(key)
                if value is None:
                    value = _corner[key] = random.Random(key[0] * 73856093 ^ key[1] * 19349663 ^ key[2] * 83492791 ^ seed).random()
                total += (fx if i else 1 - fx) * (fy if j else 1 - fy) * (fz if k else 1 - fz) * value
    return total


def glyph(index, u, v):
    """Whether a sign has ink at u, v, both from 0 to 1 and v downwards."""
    if not (0 <= u < 1 and 0 <= v < 1):
        return False
    return GLYPHS[index % len(GLYPHS)][int(v * 7)][int(u * 5)] == "#"


def gloom(x, y, z, sharp, hollow, seed, lift=0):
    """The dark stone: long grains, light where an edge is sharp and dark where something stands over it."""
    n = 0.6 * noise(x / 5, y / 13, z / 5, seed) + 0.4 * noise(x / 2.1, y / 3.7, z / 2.1, seed + 1)
    tone = 1 + int((n - 0.24) * 6.2) + lift
    tone = max(0, min(4, tone))
    if sharp:
        tone = 6 if n > 0.5 else 5
    elif hollow:
        tone = max(0, tone - 2)
    return GLOOM[tone]


_job = None


def _work(number):
    return _job(number)


class Sculpture:
    """name also names its blocks: landmark_<name>, and landmark_<name>_lit for the cells that shine."""

    def __init__(self, name, seed, paint=None, light=9, ink=None):
        self.name, self.seed, self.light = name, seed, light
        self.cells, self.paint, self.ink = {}, paint, ink
        self.quads = 0
        # Thin sheets that share a cell with the stone: {cell: elements}. See sky_blocks in waystones.py.
        self.sheets = {}

    def get(self, x, y, z):
        cell = self.cells.get((x >> 4, y >> 4, z >> 4))
        return cell[(y & 15) << 8 | (z & 15) << 4 | x & 15] if cell else 0

    def set(self, x, y, z, value):
        key = (x >> 4, y >> 4, z >> 4)
        cell = self.cells.get(key)
        if cell is None:
            if not value:
                return
            cell = self.cells[key] = bytearray(4096)
        cell[(y & 15) << 8 | (z & 15) << 4 | x & 15] = value

    def add(self, piece, box, shape, column=None):
        """shape(x, y, z) says what is there, and column(x, y) whether it is worth asking. A piece has its own part of the texture, so one piece must not hide another of itself."""
        global _job
        (x0, x1), (y0, y1), (z0, z1) = box

        def layers(first):
            """Every fourth course of blocks. Courses do not share cells, so four processes can work on them."""
            part = Sculpture(self.name, self.seed)
            for y in range(y0, y1 + 1):
                if (y >> 4) % 4 != first:
                    continue
                for x in range(x0, x1 + 1):
                    if column and not column(x + 0.5, y + 0.5):
                        continue
                    for z in range(z0, z1 + 1):
                        kind = shape(x + 0.5, y + 0.5, z + 0.5)
                        if kind:
                            part.set(x, y, z, piece * 4 + kind)
            return part.cells

        if (x1 - x0) * (y1 - y0) * (z1 - z0) < 400_000 or y1 - y0 < 64:
            found = [layers(i) for i in range(4)]
        else:
            _job = layers
            with ProcessPoolExecutor(4, mp_context=get_context("fork")) as pool:
                found = list(pool.map(_work, range(4)))
        for cells in found:
            for key, new in cells.items():
                own = self.cells.setdefault(key, bytearray(4096))
                if any(own):
                    new = bytearray(n or o for n, o in zip(new, own))
                self.cells[key] = new

    def boxes(self, cell):
        """The cell as few boxes: (x0, y0, z0, x1, y1, z1, value), with the upper ends outside."""
        done, open_, y = [], {}, 0
        for y in range(17):
            rects = {}
            layer = bytearray(cell[y * 256:y * 256 + 256]) if y < 16 else bytearray(256)
            for i in range(256):
                value = layer[i]
                if not value:
                    continue
                z, x = divmod(i, 16)
                x1 = x
                while x1 < 16 and layer[z * 16 + x1] == value:
                    x1 += 1
                z1 = z + 1
                while z1 < 16 and all(layer[z1 * 16 + k] == value for k in range(x, x1)):
                    z1 += 1
                for zz in range(z, z1):
                    layer[zz * 16 + x:zz * 16 + x1] = bytes(x1 - x)
                rects[(x, z, x1, z1, value)] = open_.pop((x, z, x1, z1, value), y)
            for (x, z, x1, z1, value), since in open_.items():
                done.append((x, since, z, x1, y, z1, value))
            open_ = rects
        return done

    def faces(self):
        """All visible faces: per cell a list of (box, {direction: exposed pixels})."""
        found = {}
        for key, cell in sorted(self.cells.items()):
            bx, by, bz = (k * 16 for k in key)
            parts = []
            for x0, y0, z0, x1, y1, z1, value in self.boxes(cell):
                sides = {}
                for name, (dx, dy, dz) in DIRS.items():
                    xs = (x1 - 1,) if dx > 0 else (x0,) if dx < 0 else range(x0, x1)
                    ys = (y1 - 1,) if dy > 0 else (y0,) if dy < 0 else range(y0, y1)
                    zs = (z1 - 1,) if dz > 0 else (z0,) if dz < 0 else range(z0, z1)
                    seen = [(bx + x, by + y, bz + z) for x in xs for y in ys for z in zs
                            if not self.get(bx + x + dx, by + y + dy, bz + z + dz)]
                    if seen:
                        sides[name] = seen
                parts.append(((x0, y0, z0, x1, y1, z1), value, sides))
            found[key] = parts
        return found

    def color(self, at, name, value):
        d = DIRS[name]
        axis = 0 if d[0] else 1 if d[1] else 2
        x, y, z = at
        sharp = hollow = False
        for t in CROSS[axis]:
            px, py, pz = x + t[0], y + t[1], z + t[2]
            if self.get(px + d[0], py + d[1], pz + d[2]):
                hollow = True
            elif not self.get(px, py, pz) and not self.get(px - d[0], py - d[1], pz - d[2]) \
                    and not self.get(px - 2 * d[0], py - 2 * d[1], pz - 2 * d[2]) and not self.get(px - 3 * d[0], py - 3 * d[1], pz - 3 * d[2]):
                sharp = True
        own = self.paint(value >> 2, x, y, z, name, sharp, hollow) if self.paint else None
        return own or gloom(x, y, z, sharp, hollow, self.seed)

    @staticmethod
    def flat(at, name):
        """Where a face lies on its canvas: to the right, and down."""
        x, y, z = at
        return (x, z) if name in ("up", "down") else (x, -y) if name in ("south", "north") else (z, -y)

    def write(self, assets):
        """Writes textures, models and block states. Returns {cell: state}."""
        faces = self.faces()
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
        frames = 8
        inked = Canvas(256, 256 * frames) if self.ink else None
        states, models, counts = {}, [], {False: 0, True: 0}
        for key, parts in faces.items():
            if not any(sides for _, _, sides in parts):
                states[key] = "landmark_gloom"
                continue
            elements, base = [], [k * 16 for k in key]
            glows = 0
            for (x0, y0, z0, x1, y1, z1), value, sides in parts:
                if not sides:
                    continue
                glow, shown, over = value & 3 == GLOW, {}, False
                for name, seen in sides.items():
                    lo, hi = (base[0] + x0, base[1] + y0, base[2] + z0), (base[0] + x1, base[1] + y1, base[2] + z1)
                    (ua, va), (ub, vb) = self.flat(lo, name), self.flat(hi, name)
                    if name not in ("up", "down"):
                        va, vb = vb + 1, va + 1
                    if glow:
                        glows += len(seen)
                        if name not in ("up", "down"):
                            # So that a block's rows begin at a whole block of the texture.
                            va, vb = va + 15, vb + 15
                        ox, oy, scale = -(ua // 16 * 16) + ua // 16 * 16 % SHEET, -(va // 16 * 16) + va // 16 * 16 % SHEET, 16 / SHEET
                    else:
                        px, py = places[(value >> 2, name)]
                        left, high = islands[(value >> 2, name)][:2]
                        ox, oy, scale = px + 1 - left, py + 1 - high, 16 / size
                        for p in seen:
                            u, v = self.flat(p, name)
                            sheet.set(u + ox, v + oy, self.color(p, name, value))
                            if inked and name == "up" and value >> 2 == 0:
                                for f in range(frames):
                                    c = self.ink(p[0], p[2], f / frames)
                                    if c:
                                        over = True
                                        inked.set(p[0] + 120, p[2] + 120 + 256 * f, c)
                    box = [(ua + ox) * scale, (va + oy) * scale, (ub + ox) * scale, (vb + oy) * scale]
                    if name in ("north", "east"):
                        box[0], box[2] = box[2], box[0]
                    if name == "down":
                        box[1], box[3] = box[3], box[1]
                    shown[name] = {"uv": [round(c, 5) for c in box], "texture": "#glow" if glow else "#all"}
                element = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": shown}
                if glow:
                    element.update(shade=False, light_emission=15)
                elements.append(element)
                self.quads += len(shown)
                if over:
                    uv = [(base[0] + x0 + 120) / 16, (base[2] + z0 + 120) / 16, (base[0] + x1 + 120) / 16, (base[2] + z1 + 120) / 16]
                    elements.append({"from": [x0, y1, z0], "to": [x1, y1, z1], "shade": False, "light_emission": 15,
                                     "faces": {"up": {"uv": uv, "texture": "#ink"}}})
                    glows += 6
            elements += self.sheets.get(key, [])
            lit = glows > 24 or key in self.sheets
            model = "landmark/%s_%s%d" % (self.name, "lit_" if lit else "", counts[lit])
            states[key] = "landmark_%s%s[part=%d]" % (self.name, "_lit" if lit else "", counts[lit])
            models.append((lit, model))
            counts[lit] += 1
            textures = {"particle": ID + "landmark/gloom", "all": ID + "landmark/" + self.name, "glow": ID + "landmark/violet"}
            if key in self.sheets:
                textures["sky"] = ID + "landmark/sky"
            if inked:
                textures["ink"] = ID + "landmark/%s_ink" % self.name
            save(assets / "models/block" / (model + ".json"), {"ambientocclusion": False, "render_type": "minecraft:cutout",
                                                               "textures": textures, "elements": elements})
        for lit in (False, True):
            if counts[lit]:
                block(assets, "landmark_%s%s" % (self.name, "_lit" if lit else ""), [m for l, m in models if l == lit], self.light if lit else 0, "part")
        # Paint runs a little past its edge, so that far away nothing else mixes in.
        spread(sheet)
        sheet.save(assets / "textures/block/landmark" / (self.name + ".png"))
        if inked:
            inked.save(assets / "textures/block/landmark" / (self.name + "_ink.png"), {"frametime": 3, "height": 256, "width": 256})
        print("%s: %d cells of %d models, %d faces, texture %d" % (self.name, len(states), sum(counts.values()), self.quads, size))
        return states


def spread(sheet):
    old = bytes(sheet.data)
    w, h = sheet.width, sheet.height
    for i in range(0, len(old), 4):
        if old[i + 3]:
            continue
        for j in (i - 4, i + 4, i - w * 4, i + w * 4):
            if 0 <= j < len(old) and old[j + 3]:
                sheet.data[i:i + 4] = old[j:j + 4]
                break


def pack(sizes):
    """Puts rectangles on shelves of the smallest square that holds them. Returns their corners and its size."""
    for size in (64, 128, 256, 512, 1024, 2048):
        x = y = high = 0
        places = {}
        for key, (w, h) in sorted(sizes.items(), key=lambda e: -e[1][1]):
            if x + w > size:
                x, y, high = 0, y + high, 0
            if x + w > size or y + h > size:
                break
            places[key] = (x, y)
            x, high = x + w, max(high, h)
        else:
            return places, size
    raise ValueError("too large")


def save(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")))


def block(assets, name, models, light, kind):
    """The states of a block with one model per part, and a line for LandmarkBlocks.java."""
    save(assets / "blockstates" / (name + ".json"), {"variants": {"part=%d" % i: {"model": "wildycraft:block/" + m} for i, m in enumerate(models)}}
         if kind != "cube" else {"variants": {"": {"model": "wildycraft:block/" + models[0]}}})
    with open(assets / "landmark_blocks.txt", "a") as out:
        out.write("%s %d %d %s\n" % (name, len(models), light, kind))


# ---- Textures that all of them share ----

def shared(assets):
    folder = assets / "textures/block/landmark"
    stone = Canvas(32, 32)
    r = random.Random(5)
    grain = [[r.random() for _ in range(32)] for _ in range(32)]
    for y in range(32):
        for x in range(32):
            wave = sum(grain[(y + j) % 32][(x + i) % 32] for j in range(-3, 4) for i in (0, 1)) / 14
            stone.set(x, y, GLOOM[max(0, min(4, 2 + round((wave - 0.5) * 9 + (grain[y][x] - 0.5) * 1.6)))])
    stone.save(folder / "gloom.png")
    save(assets / "models/block/landmark/gloom.json", {"parent": "minecraft:block/cube_all", "textures": {"all": ID + "landmark/gloom"}})
    block(assets, "landmark_gloom", ["landmark/gloom"], 0, "cube")
    tau, frames = 2 * math.pi, 16
    violet, sky = Canvas(SHEET, SHEET * frames), Canvas(SHEET, SHEET * frames)
    stars = [(r.randrange(SHEET), r.randrange(SHEET), r.random(), r.random() < 0.28) for _ in range(75)]
    for f in range(frames):
        t = f / frames * tau
        for y in range(SHEET):
            for x in range(SHEET):
                u, v = x / SHEET * tau, y / SHEET * tau
                w = math.sin(3 * v + 2 * math.sin(2 * u) + t) + math.sin(5 * u + 2 * math.sin(v * 2 - t)) + 0.8 * math.sin(4 * v - 3 * u + 2 * t)
                w += (grain[y % 32][x % 32] - 0.5) * 0.9
                violet.set(x, y + f * SHEET, VIOLET[max(2, min(5, 3 + round(w * 0.75)))])
                w = math.sin(u + 1.6 * math.sin(v + t)) + math.sin(2 * v + 1.3 * math.sin(2 * u - t)) + 0.7 * math.sin(3 * u - 2 * v + t)
                w += (grain[y % 32][(x + 9) % 32] - 0.5) * 0.7
                tone = max(0, min(6, 2 + round(w * 1.15)))
                sky.set(x, y + f * SHEET, [(8, 4, 20), (14, 7, 34), (24, 10, 56), (44, 15, 92), (78, 24, 138), (128, 42, 184), (196, 84, 224)][tone])
        for x, y, phase, big in stars:
            shine = 0.5 + 0.5 * math.sin(t + phase * tau)
            c = (255, 246, 255) if shine > 0.55 else (190, 160, 240)
            sky.set(x, y + f * SHEET, c)
            if big and shine > 0.4:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    sky.set((x + dx) % SHEET, (y + dy) % SHEET + f * SHEET, (170, 120, 235))
    violet.save(folder / "violet.png", {"frametime": 3, "interpolate": True})
    sky.save(folder / "sky.png", {"frametime": 4, "interpolate": True})
    crystal(assets)
    shards(assets)


def crystal(assets):
    """The great crystal: part 0 its upper point, 1 its middle and 2 its lower point. The points are four leaning triangles each."""
    fine, wide, w = 4, 40, 15
    long = w / math.sin(math.radians(22.5))
    for name, alpha, shift in (("facet", 255, 0),):
        c = Canvas(wide * fine, wide * fine)
        for ty in range(wide * fine):
            for tx in range(wide * fine):
                x, y = (tx + 0.5) / fine, (ty + 0.5) / fine
                half = w * y / long
                if abs(x - w) > half + 0.15:
                    continue
                ux, uy = int(x), int(y)
                away = abs(ux + 0.5 - w) / max(half, 0.5)
                tone = 3 if ux < w - 0.22 * half else 2
                n = noise(ux / 3 + uy / 9, uy / 5, 0, 77)
                tone += (n > 0.62) - (n < 0.33)
                # A hot core shows through its middle.
                tone += (abs(ux + 0.5 - w + 2.5) < 0.3 * half * uy / long) + (abs(ux + 0.5 - w + 2.5) < 0.13 * half and uy > 12)
                if away > 0.82 or uy < 3:
                    tone = 5 if ux < w else 4
                elif (ux + uy * 0.55) % 11 < 1.2:
                    tone += 1
                c.set(tx, ty, VIOLET[max(1, min(5, tone + shift))], alpha)
        c.save(assets / "textures/block/landmark" / (name + ".png"))
    side = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            n = noise(x / 3 + y / 9, y / 5, 0, 77)
            tone = (3 if x < 12 else 2) + (n > 0.62) - (n < 0.33) + ((x + (32 - y) * 0.55) % 11 < 1.2)
            side.set(x, y, VIOLET[5 if x in (0, 29) or 11 < x < 14 else min(5, tone + (8 < x < 18))])
    side.save(assets / "textures/block/landmark/crystal_side.png")

    def point(up, width, texture, base, emission):
        length = width / math.sin(math.radians(22.5))
        y0, y1 = (base, base + length) if up else (base - length, base)
        uv = [0, 0, 2 * w * 16 / wide, long * 16 / wide]
        flip = lambda uv: uv if up else [uv[0], uv[3], uv[2], uv[1]]
        for name, axis, sign in (("south", "x", -1), ("north", "x", 1), ("east", "z", 1), ("west", "z", -1)):
            at = 8 + width if name in ("south", "east") else 8 - width
            lo, hi = [8 - width, y0, 8 - width], [8 + width, y1, 8 + width]
            i = 2 if axis == "x" else 0
            lo[i] = hi[i] = at
            origin = [8, base, 8]
            origin[i] = at
            inside = {"south": "north", "north": "south", "east": "west", "west": "east"}[name]
            face = {"uv": [round(v, 4) for v in flip(uv)], "texture": texture}
            yield {"from": lo, "to": hi, "rotation": {"origin": origin, "axis": axis, "angle": sign * (22.5 if up else -22.5)},
                   "faces": {name: face, inside: face}, "light_emission": emission}

    models = []
    for part in range(3):
        elements = []
        if part == 1:
            elements.append({"from": [8 - w, -8, 8 - w], "to": [8 + w, 8, 8 + w], "light_emission": 13,
                             "faces": {n: {"uv": [0, 0, 15, 8], "texture": "#side"} for n in ("north", "south", "east", "west")}})
        else:
            base = -8 if part == 0 else 24
            elements += point(part == 0, w, "#facet", base, 13)
        name = "landmark/crystal_%d" % part
        save(assets / "models/block" / (name + ".json"), {
            "ambientocclusion": False, "render_type": "minecraft:cutout", "elements": elements,
            "textures": {"particle": "#side", "side": ID + "landmark/crystal_side", "facet": ID + "landmark/facet"}})
        models.append(name)
    block(assets, "landmark_crystal", models, 13, "crystal")


def shards(assets):
    """Loose stones and splinters, one block each. Parts 0 to 5 are stone, 6 to 8 crystals that lean, 9 a slab with a sign."""
    models = []

    def model(*boxes):
        elements = []
        for lo, hi, turn, texture in boxes:
            size = [b - a for a, b in zip(lo, hi)]
            faces = {}
            for name in DIRS:
                a, b = (size[0], size[2]) if name in ("up", "down") else (size[0], size[1]) if name in ("south", "north") else (size[2], size[1])
                k = 0.25 if texture == "light" else 0.5
                u, v = (abs(lo[0]) * 3 + len(models)) % 5, (abs(lo[1]) + len(name)) % 5
                faces[name] = {"uv": [u * k, v * k, min(16, u * k + a * k), min(16, v * k + b * k)], "texture": "#" + texture}
            element = {"from": lo, "to": hi, "faces": faces}
            if turn:
                element["rotation"] = {"origin": turn[0], "axis": turn[1], "angle": turn[2]}
            if texture != "all":
                element.update(light_emission=15 if texture == "light" else 12)
            elements.append(element)
        name = "landmark/shard_%d" % len(models)
        save(assets / "models/block" / (name + ".json"), {
            "ambientocclusion": False, "render_type": "minecraft:cutout", "elements": elements,
            "textures": {"particle": ID + "landmark/gloom", "all": ID + "landmark/edged", "light": ID + "landmark/violet",
                         "crystal": ID + "landmark/splinter"}})
        models.append(name)

    edged, splinter = Canvas(32, 32), Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            edged.set(x, y, gloom(x, y, 3, x % 13 == 0 and y % 5 < 4 or y % 11 == 0 and x % 7 < 5, False, 8))
            n = noise(x / 2.5, y / 7, 1, 31)
            splinter.set(x, y, VIOLET[5 if x % 8 == 0 else max(1, min(4, 3 + (n > 0.6) - (n < 0.35) - (x % 8 > 4)))])
    edged.save(assets / "textures/block/landmark/edged.png")
    splinter.save(assets / "textures/block/landmark/splinter.png")
    c = [8, 8, 8]
    model(([1, 0, 3], [15, 9, 13], (c, "z", 22.5), "all"), ([4, 9, 5], [11, 15, 11], (c, "z", 22.5), "all"), ([3, -1, 5], [13, 0, 11], (c, "z", 22.5), "light"))
    model(([3, -4, 4], [12, 18, 11], (c, "x", 22.5), "all"), ([5, 18, 5], [10, 22, 9], (c, "x", 22.5), "all"))
    model(([4, 4, 4], [12, 12, 12], (c, "y", 45), "all"), ([6, 2, 6], [10, 14, 10], (c, "y", 45), "all"))
    model(([0, 5, 2], [16, 11, 14], (c, "z", -22.5), "all"), ([2, 11, 4], [12, 14, 12], (c, "z", -22.5), "all"), ([12, 6, 4], [16.5, 10, 12], (c, "z", -22.5), "light"))
    model(([5, 5, 5], [11, 11, 11], (c, "x", 45), "all"))
    model(([6, 6, 6], [10, 10, 10], (c, "z", 45), "all"), ([12, 11, 4], [15, 14, 7], (c, "y", 22.5), "all"), ([2, 3, 11], [4, 5, 13], (c, "y", 22.5), "light"))
    for axis, angle, wide, high in (("z", -22.5, 9, 32), ("z", 22.5, 7, 27), ("x", 22.5, 8, 30)):
        h, foot = wide / 2, [8, 0, 8]
        # A long point of ever thinner pieces, and a small one beside it.
        steps = [(h - 0.5 * i, high - 17 + 17 * (i / (2 * h - 1)) ** 0.8) for i in range(int(2 * h - 1))]
        steps += [(0.4, high)]
        parts, low = [], -6
        for half, top in steps:
            parts.append(([8 - half, low, 8 - half], [8 + half, min(32, top), 8 + half], (foot, axis, angle), "crystal"))
            low = min(32, top)
        parts += [([8 + h - 1, -4, 7], [8 + h + 3, high - 19, 11], (foot, axis, angle), "crystal"),
                  ([8 + h, high - 19, 8], [8 + h + 2, high - 15, 10], (foot, axis, angle), "crystal")]
        model(*parts)
    sign = GLYPHS[3]
    ink = [([3 + 2 * i, 14 - 2 * j, 10.5], [5 + 2 * i, 16 - 2 * j, 11.5], None, "light") for j, row in enumerate(sign) for i, k in enumerate(row) if k == "#"]
    ink += [([3 + 2 * i, 14 - 2 * j, 4.5], [5 + 2 * i, 16 - 2 * j, 5.5], None, "light") for j, row in enumerate(sign) for i, k in enumerate(row) if k == "#"]
    model(([0, -3, 5], [16, 19, 11], None, "all"), ([2, 19, 5], [12, 22, 11], None, "all"), ([4, -6, 5], [16, -3, 11], None, "all"), *ink)
    block(assets, "landmark_shard", models, 5, "shard")
