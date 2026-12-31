"""Second round: watchtower WA, the Cinder Keep, refined. It is the same tower, with the same rooms and stairs, and these changes:
pale stone on its edges and a red roof against the brown, a signal fire that shows from afar, war cloths, and splinters of a waystone
in the wound, which is what tore the corner open.
"""
import math
import random

from generate import AIR, FI, stairs
from sculpt import ID, Canvas, block, noise, save
from towers import keep, lantern

FIRE = [(0x6e, 0x14, 0x08), (0xb8, 0x2f, 0x0a), (0xec, 0x68, 0x12), (0xfb, 0xa8, 0x2c), (0xff, 0xec, 0x9c)]
CLOTH = [(0x3a, 0x08, 0x0c), (0x5e, 0x0f, 0x14), (0x86, 0x18, 0x1b), (0xa9, 0x26, 0x22), (0xc9, 0x3a, 0x2c)]
IRON = [(0x1a, 0x18, 0x1c), (0x2a, 0x28, 0x2e), (0x3c, 0x3a, 0x42), (0x55, 0x53, 0x5e), (0x7c, 0x7a, 0x88)]
DECK = 14


def refined(name, assets):
    b = keep(name)
    b.shots = [("wa2" + s[0][2:],) + s[1:] for s in b.shots if not s[0].startswith("wa_4")]
    pieces(assets)
    old = dict(b.blocks)
    was = lambda x, y, z: old.get((x, y, z), AIR)
    r = random.Random(77)
    pale = lambda: r.choices(("stone_bricks", "cracked_stone_bricks"), (5, 3))[0]
    # Pale stones bind the corners, one long and one short in turn.
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(5, DECK):
                if was(4 * sx, y, 4 * sz) != AIR and y != 7:
                    b.set(4 * sx, y, 4 * sz, pale())
                    for x, z in ((3 * sx, 4 * sz), (4 * sx, 3 * sz)):
                        if y % 2 and "bricks" in was(x, y, z) and "smouldering" not in was(x, y, z):
                            b.set(x, y, z, pale())
    for (x, y, z), kind in old.items():
        edge = max(abs(x), abs(z))
        if kind == FI + "stone" and (y == 7 and edge == 4 or y == DECK and edge == 5):
            b.set(x, y, z, pale())
        elif y >= DECK + 2 and edge == 5 and kind == FI + "brick_slab":
            b.set(x, y, z, "stone_brick_slab")
        elif y == DECK - 1 and edge == 5 and "_stairs" in kind:
            b.set(x, y, z, "stone_brick" + kind[kind.index("_stairs"):])
        elif y >= DECK + 4 and "deepslate_tile_stairs" in kind:
            b.set(x, y, z, "red_nether_brick" + kind[kind.index("_stairs"):])
        elif y >= DECK + 4 and kind.startswith("charred_stairs") and r.random() < 0.4:
            b.set(x, y, z, "red_nether_brick" + kind[kind.index("_stairs"):])
    crown(b, was)
    wound(b, was)
    walls(b, was)
    b.shot("wa2_4_back", (-17, 14, -17), (0, 10, 0), 60)
    b.shot("wa2_6_west", (-20, 9, 12), (-0.5, 10, 0), 58)
    return b


def crown(b, was):
    """Iron spikes on the corners, a taller point on the roof, and the watch's fire in a basket."""
    for x, z in ((-5, -5), (5, -5), (-5, 5)):
        if was(x, DECK + 2, z) != AIR:
            b.set(x, DECK + 3, z, "landmark_keep[part=1]")
    top = max(y for x, y, z in b.blocks if x == -2 and z == -3 and b.has(x, y, z))
    b.set(-2, top, -3, "landmark_keep[part=1]")
    b.set(-4, DECK + 1, 3, "chiseled_polished_blackstone")
    b.fill(-4, (DECK + 2, DECK + 3), 3, "polished_blackstone_brick_wall")
    b.set(-4, DECK + 4, 3, "landmark_keep[part=0]")
    # What it is fed with.
    b.set(-2, DECK + 1, 4, "charred_log[axis=x]") if was(-2, DECK + 1, 4) == AIR and b.has(-2, DECK, 4) else None


def wound(b, was):
    """Splinters of a waystone stick in the torn corner, and what they broke has not come down yet."""
    for x, y, z, part in ((3, 8, 2, 7), (2, 8, 3, 6), (5, 4, 6, 7), (7, 3, 6, 6), (6, 4, 7, 8), (8, 1, 3, 7)):
        while y > 1 and not b.has(x, y - 1, z):
            y -= 1
        while b.has(x, y, z) and y < 12:
            y += 1
        b.set(x, y, z, "landmark_shard[part=%d]" % part)
    for x, y, z, part in ((5, 9, 5, 2), (6, 11, 3, 3), (4, 12, 6, 4), (7, 8, 5, 4), (6, 14, 5, 2), (6, 17, 4, 4), (8, 11, 6, 2), (4, 10, 3, 4)):
        if not b.has(x, y, z):
            b.set(x, y, z, "landmark_keep[part=%d]" % part)


def walls(b, was):
    """Long cloths, light behind the slits, a hoist on the west side and the old small cloths gone."""
    for part in (5, 6):
        y = 12 if part == 5 else 9
        b.set(-2, y, 5, "landmark_keep[part=%d]" % part)
        b.set(-5, y, 2, "landmark_keep[part=%d]" % (part + 2))
        b.set(-2, y, -5, "landmark_keep[part=%d]" % (part + 4))
    for at in list(b.blocks):
        if "red_wall_banner" in b.blocks[at]:
            b.dig(*at)
    # A hoist for stores over the east side's back corner.
    for x in (5, 6, 7):
        b.set(x, 12, -3, "charred_log[axis=x]")
    b.set(5, 11, -3, stairs("charred", "west", "top"))
    b.fill(7, (8, 11), -3, "iron_chain[axis=y]")
    b.set(7, 7, -3, "barrel[facing=up]")
    # The watch room has light, so its slits show from outside.
    lantern(b, 1, 12, -2, 0)


# ---- The models ----

def pieces(assets):
    """landmark_keep: 0 fire basket, 1 spike, 2 to 4 broken masonry in the air, 5 to 10 the upper and lower halves of a cloth on three sides."""
    folder = assets / "textures/block/landmark"
    flame(folder)
    cloth(folder)
    iron = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            n = noise(x / 2.2, y / 6, 1, 8)
            iron.set(x, y, IRON[max(0, min(4, 1 + round((n - 0.4) * 4) + (x % 8 == 0)))])
    iron.save(folder / "iron.png")
    models = []

    def box(lo, hi, texture, turn=None, light=0, k=0.5):
        size = [q - p for p, q in zip(lo, hi)]
        faces = {}
        for name in ("up", "down", "north", "south", "east", "west"):
            w, h = (size[0], size[2]) if name in ("up", "down") else (size[0], size[1]) if name in ("north", "south") else (size[2], size[1])
            faces[name] = {"uv": [0, 0, min(16, max(w, 1) * k), min(16, max(h, 1) * k)], "texture": "#" + texture}
        e = {"from": list(lo), "to": list(hi), "faces": faces}
        if turn:
            e["rotation"] = {"origin": turn[0], "axis": turn[1], "angle": turn[2]}
        if light:
            e.update(light_emission=light, shade=False)
        return e

    def model(*elements):
        name = "landmark/keep_%d" % len(models)
        save(assets / "models/block" / (name + ".json"), {
            "ambientocclusion": False, "render_type": "minecraft:cutout", "elements": list(elements),
            "textures": {"particle": ID + "forinthry_bricks", "iron": ID + "landmark/iron", "flame": ID + "landmark/flame", "cloth": ID + "landmark/cloth",
                         "brick": ID + "forinthry_bricks", "coal": ID + "smouldering_forinthry_bricks_glow", "pole": ID + "charred_log",
                         "ember": ID + "landmark/ember"}})
        models.append(name)

    # The basket opens upwards. Its bars lean out, and its fire is two blocks high.
    c = [8, 8, 8]
    parts = [box((5, 0, 5), (11, 2, 11), "iron"), box((7, 2, 7), (9, 5, 9), "iron"), box((2, 5, 2), (14, 7, 14), "iron"), box((3, 7, 3), (13, 10, 13), "ember", light=15)]
    for i in range(4):
        o = -1.0 if i in (0, 2) else 15.0
        a = [(o, 13, -1), (o + 2, 15, 17)] if i < 2 else [(-1, 13, (-1.0 if i == 2 else 15.0)), (17, 15, (1.0 if i == 2 else 17.0))]
        parts.append(box(*a, "iron"))
    for x, z in ((-1.5, -1.5), (14.5, -1.5), (-1.5, 14.5), (14.5, 14.5)):
        parts.append(box((x, 4, z), (x + 3, 19, z + 3), "iron"))
    for t, axis_x in ((-1, True), (15.6, True), (-1, False), (15.6, False)):
        for k in (5, 10):
            parts.append(box((t, 5, k), (t + 1.4, 14, k + 1.4), "iron") if axis_x else box((k, 5, t), (k + 1.4, 14, t + 1.4), "iron"))
    for turn in (45, -45):
        parts.append({"from": [-7, 7, 8], "to": [23, 32, 8], "rotation": {"origin": c, "axis": "y", "angle": turn}, "shade": False, "light_emission": 15,
                      "faces": {n: {"uv": [0, 0, 16, 16], "texture": "#flame"} for n in ("north", "south")}})
    for z in (3, 13):
        parts.append({"from": [-3, 7, z], "to": [19, 25, z], "shade": False, "light_emission": 15,
                      "faces": {n: {"uv": [16, 0, 0, 16] if z == 3 else [0, 0, 16, 16], "texture": "#flame"} for n in ("north", "south")}})
    model(*parts)
    # The spike: a square bar with a collar, two barbs and a long point.
    model(box((6, -2, 6), (10, 6, 10), "iron"), box((4.5, 6, 4.5), (11.5, 8, 11.5), "iron"), box((6.5, 8, 6.5), (9.5, 22, 9.5), "iron"),
          box((7, 22, 7), (9, 28, 9), "iron"), box((7.5, 28, 7.5), (8.5, 32, 8.5), "iron"),
          box((8, 9, 7.2), (10, 18, 8.8), "iron", ([9, 9, 8], "z", -45)), box((6, 9, 7.2), (8, 18, 8.8), "iron", ([7, 9, 8], "z", 45)),
          box((7.2, 9, 8), (8.8, 16, 10), "iron", ([8, 9, 9], "x", 45)), box((7.2, 9, 6), (8.8, 16, 8), "iron", ([8, 9, 7], "x", -45)))
    model(box((0, 3, 2), (15, 12, 12), "brick", (c, "z", 22.5), k=1), box((3, 12, 4), (11, 16, 11), "brick", (c, "z", 22.5), k=1),
          box((2, 2.5, 4), (13, 3, 10), "ember", (c, "z", 22.5), 15))
    model(box((2, 4, 3), (13, 12, 13), "brick", (c, "x", -22.5), k=1), box((13, 5, 5), (13.5, 11, 11), "ember", (c, "x", -22.5), 15),
          box((-5, 13, 9), (-1, 16, 13), "brick", (c, "y", 22.5), k=1))
    model(box((5, 5, 5), (12, 10, 11), "brick", (c, "y", 45), k=1), box((-1, 11, 2), (2, 14, 5), "brick", (c, "z", 45), k=1),
          box((13, 1, 11), (15, 3, 13), "ember", (c, "x", 22.5), 15))
    for side in range(3):
        for half in range(2):
            model(*hanging_cloth(side, half))
    block(assets, "landmark_keep", models, 14, "keep")


def hanging_cloth(side, half):
    """30 pixels wide and 44 for each half, 6 blocks in all. It hangs on a pole, in folds, on the south, west or north side of a wall."""
    out = []
    strips = 4
    for i in range(strips):
        x0, x1 = -7 + i * 7.5, -7 + (i + 1) * 7.5
        deep = 3.2 + (1.4 if i % 2 else 0)
        y0, y1 = (-32 + 16, 14) if half == 0 else (-14, 32)
        u0, u1 = i * 7.5 / 2, (i + 1) * 7.5 / 2
        v0, v1 = (0, 7.5) if half == 0 else (7.5, 15.35 + 0.65)
        out.append((x0, x1, y0, y1, deep, [u0, v0, u1, v1]))
    elements = []
    for x0, x1, y0, y1, deep, uv in out:
        back = [uv[2], uv[1], uv[0], uv[3]]
        if side == 0:
            lo, hi, faces = [x0, y0, deep], [x1, y1, deep], {"south": uv, "north": back}
        elif side == 1:
            lo, hi, faces = [16 - deep, y0, x0], [16 - deep, y1, x1], {"west": uv, "east": back}
        else:
            lo, hi, faces = [16 - x1, y0, 16 - deep], [16 - x0, y1, 16 - deep], {"north": uv, "south": back}
        elements.append({"from": lo, "to": hi, "faces": {n: {"uv": v, "texture": "#cloth"} for n, v in faces.items()}})
    if half == 0:
        lo, hi = ([-9, 13, 2], [25, 16, 5]) if side == 0 else ([11, 13, -9], [14, 16, 25]) if side == 1 else ([-9, 13, 11], [25, 16, 14])
        elements.append({"from": lo, "to": hi, "faces": {n: {"uv": [0, 0, 3, 16] if n not in ("up", "down") else [0, 0, 16, 3], "texture": "#pole"}
                                                         for n in ("up", "down", "north", "south", "east", "west")}})
    return elements


def cloth(folder):
    """A red war cloth, 32 by 64: a split stone over a flame, both pale, and a hem that has burnt away."""
    c = Canvas(64, 128)
    r = random.Random(3)
    sign = ("......#..##......", ".....##..###.....", ".....##..###.....", "....###..###.....", "....###...##.....", "....####..###....", "....####..###....",
            "...#####...##....", "...####..####....", "...####..#####...", "...#####..####...", "...#####..####...", "..######..#####..", "..#####..######..",
            "..#####..######..", ".................", "#################", ".###############.", ".................", "......#...#......", ".....##..##...#..",
            "..#..###.###.##..", "..##.#######.##..", "..############...", "...####.######...", "...###...####....", "....##...###.....", ".....#...#.......")
    ends = [54 - int(9 * noise(x / 3.2, 1, 0, 6)) - (9 if 12 < x < 17 else 0) for x in range(30)]
    for y in range(60):
        for x in range(30):
            if y > ends[x] or noise(x / 2.6, y / 2.6, 4, 9) > 0.83 and y > 26:
                continue
            tone = 2 + (x % 8 in (2, 3, 4)) - (x % 8 in (7, 0)) + round((noise(x / 4, y / 9, 2, 5) - 0.5) * 2)
            color = CLOTH[max(0, min(4, tone))]
            if y < 2 or x in (0, 29):
                color = CLOTH[0]
            elif x in (2, 27) or y == 4:
                color = (0xb0, 0x8a, 0x4a) if tone > 1 else (0x86, 0x62, 0x30)
            sx, sy = x - 6, y - 9
            if 0 <= sy < len(sign) and 0 <= sx < 17 and sign[sy][sx] == "#":
                color = (0xd8, 0xc8, 0xa4) if tone > 1 else (0xa8, 0x94, 0x72)
            if y > ends[x] - 3:
                color = (0x1c, 0x10, 0x10) if y > ends[x] - 1 or r.random() < 0.5 else (0x44, 0x12, 0x10)
            for i in range(4):
                c.set(x * 2 + i % 2, y * 2 + i // 2, color)
    c.save(folder / "cloth.png")


def flame(folder):
    """A fire of 32 by 32 that flickers and never repeats a jump: its noise wraps around."""
    size, frames = 32, 16
    r = random.Random(12)
    grid = [[r.random() for _ in range(8)] for _ in range(16)]

    def heat(x, y):
        ix, iy = math.floor(x), math.floor(y)
        fx, fy = x - ix, y - iy
        at = lambda i, j: grid[j % 16][i % 8]
        return (at(ix, iy) * (1 - fx) + at(ix + 1, iy) * fx) * (1 - fy) + (at(ix, iy + 1) * (1 - fx) + at(ix + 1, iy + 1) * fx) * fy

    c, coal = Canvas(size, size * frames), Canvas(16, 16)
    for f in range(frames):
        for y in range(size):
            for x in range(size):
                up = (size - y) / size
                n = 0.65 * heat(x / 4.5, y / 5 + f) + 0.35 * heat(x / 2.3 + 3, y / 2.5 + 2 * f)
                sway = 2.2 * up * math.sin(f / frames * 2 * math.pi + up * 4)
                body = 1 - abs(x - 15.5 - sway) / (13.5 * (1 - up) ** 0.6 + 1.5)
                value = body * 1.25 + n * 1.1 - up * 1.0 - 0.42
                if value > 0.08:
                    c.set(x, y + f * size, FIRE[max(0, min(4, int(value * 5.4)))])
    c.save(folder / "flame.png", {"frametime": 2, "interpolate": False})
    for y in range(16):
        for x in range(16):
            n = noise(x / 2.4, y / 2.4, 3, 15)
            coal.set(x, y, FIRE[4 if n > 0.74 else 3 if n > 0.6 else 2 if n > 0.46 else 1 if n > 0.34 else 0])
    coal.save(folder / "ember.png")


REFINED = {"wa2": refined}
