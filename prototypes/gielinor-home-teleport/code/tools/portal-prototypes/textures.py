#!/usr/bin/env python3
"""Draws the prototypes' own textures from code. All of it is original."""
import json, math, random, struct, zlib
from pathlib import Path

A = Path(__file__).resolve().parents[2] / "common/src/main/resources/assets/wildycraft"
T = A / "textures/prototype"
T.mkdir(parents=True, exist_ok=True)


def png(path, w, h, px):
    raw = b"".join(b"\0" + b"".join(struct.pack("4B", *px(x, y)) for x in range(w)) for y in range(h))
    chunk = lambda k, d: struct.pack(">I", len(d)) + k + d + struct.pack(">I", zlib.crc32(k + d))
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


# --- Soft shapes, 4x4 cells of 64 -------------------------------------------------------------------------------------
rnd = random.Random(7)
grid = [[[rnd.random() for _ in range(17)] for _ in range(17)] for _ in range(4)]


def noise(k, x, y):
    x, y = x % 16, y % 16
    i, j = int(x), int(y)
    f, g = x - i, y - j
    f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g)
    n = grid[k]
    return (n[j][i] * (1 - f) + n[j][i + 1] * f) * (1 - g) + (n[j + 1][i] * (1 - f) + n[j + 1][i + 1] * f) * g


def soft(px, py):
    cell = px // 64 + 4 * (py // 64)
    x, y = (px % 64 + .5) / 32 - 1, (py % 64 + .5) / 32 - 1
    r = math.hypot(x, y)
    if cell == 0:    # dot
        a = max(0, 1 - r) ** 2.2
    elif cell == 1:  # line, across v
        a = .75 * max(0, 1 - abs(y) * 3.2) + .45 * max(0, 1 - abs(y)) ** 2
    elif cell in (2, 3, 4, 5):  # puffs of mist
        k = cell - 2
        n = .55 * noise(k, x * 2 + 5, y * 2 + 5) + .3 * noise(k, x * 4 + 3, y * 4 + 8) + .15 * noise(k, x * 7 + 1, y * 7 + 2)
        a = max(0, min(1, (1 - r) * 1.5)) * max(0, min(1, .25 + 1.5 * (n - .25)))
    elif cell == 6:  # ring
        a = max(0, 1 - abs(r - .8) * 7) + .3 * max(0, 1 - abs(r - .8) * 3)
    elif cell == 7:  # column, fading to its top and sides
        a = ((y + 1) / 2) ** 1.4 * max(0, 1 - abs(x)) ** 1.2
    elif cell == 8:  # full
        a = 1
    elif cell == 9:  # curtain, fading to its top only, in strands
        a = ((y + 1) / 2) ** 1.6 * (.55 + .45 * noise(1, (px % 64) / 4, 3))
    else:
        a = 0
    return 255, 255, 255, int(255 * min(1, a))


png(T / "soft.png", 256, 256, soft)
(T / "soft.png.mcmeta").write_text('{"texture": {"blur": true, "clamp": true}}\n')

# --- Pixel shapes, 8x8 cells of 16 ------------------------------------------------------------------------------------
GLYPHS = """
....#....|...#.#...|..#...#..|.#..#..#.|....#....|....#....|...###...|..#...#..|....#....
.#######.|.......#.|......#..|..####...|.#.......|.#.......|..#####..|.......#.|.......#.
...###...|..#...#..|.#..#..#.|.#.#.#.#.|.#..#..#.|..#...#..|...###...|....#....|...###...
.#.....#.|.#.....#.|..#...#..|...#.#...|.###.###.|...#.#...|..#...#..|.#.....#.|.#.....#.
....#....|...##....|..#.#....|....#..#.|....#.#..|....##...|....#....|....#....|.#######.
.#..#..#.|.#..#..#.|.#..#..#.|..#.#.#..|...###...|....#....|....#....|....#....|....#....
..####...|.#....#..|.#..#.#..|.#...#...|..#......|...####..|.......#.|.#.....#.|..#####..
.......#.|......#..|.#...#...|..#.#....|...#.....|..#.#....|.#...#...|......#..|.......#.
...#.#...|...#.#...|.###.###.|.........|.........|.###.###.|...#.#...|...#.#...|.........
.########|.#......#|.#.####.#|.#.#..#.#|.#.##.#.#|.#....#.#|.######.#|........#|.#######.
....#....|..#.#.#..|...###...|.#..#..#.|..#.#.#..|...###...|....#....|....#....|...###...
.#.....#.|..#...#..|...#.#...|....#....|.#######.|....#....|...#.#...|..#...#..|.#.....#.
""".strip().splitlines()
FOOT = """
.....###........
....#####.......
....######......
....######......
....######......
....######......
.....#####......
.....#####......
.....####.......
......###.......
................
.....####.......
.....#####......
.....#####......
......###.......
................
""".strip("\n").splitlines()
STAR = ["#......#", ".#....#.", "..####..", "..####..", "..####..", "..####..", ".#....#.", "#......#"]
FOUR = ["...#...", "...#...", "..###..", "#######", "..###..", "...#...", "...#..."]
cells = {}
for i, g in enumerate(GLYPHS):
    cells[i] = (3, 3, g.split("|"))
cells[12] = (0, 0, FOOT)
cells[13] = (0, 0, [r[::-1] for r in FOOT])
cells[14] = (4, 4, FOUR)


def pixel(px, py):
    cell, x, y = px // 16 + 8 * (py // 16), px % 16, py % 16
    if cell == 15:
        return 255, 255, 255, 255
    if cell in (16, 17):  # chalk, worn at the edges
        edge = min(y, 15 - y) / 5
        h = random.Random(px * 91 + py * 7919).random()
        return 255, 255, 255, (255 if h < .9 else 150) if h < .25 + edge else 0
    if cell not in cells:
        return 255, 255, 255, 0
    ox, oy, rows = cells[cell]
    y, x = y - oy, x - ox
    on = 0 <= y < len(rows) and 0 <= x < len(rows[y]) and rows[y][x] == "#"
    return 255, 255, 255, 255 if on else 0


png(T / "pixel.png", 128, 128, pixel)

# --- The woven picture of Misthalin, 64x40 ----------------------------------------------------------------------------
W, H = 64, 40


def picture(x, y):
    r = random.Random(x * 31 + y * 977).random()
    # Castle on the hill
    def tower(cx, top, half):
        if abs(x - cx) <= half and top <= y < 25:
            return True
        return y == top - 1 and abs(x - cx) <= half and (x - cx) % 2 == 0
    if tower(39, 9, 2) or tower(53, 9, 2) or tower(46, 5, 2) or (41 < x < 52 and (13 <= y < 25 or y == 12 and x % 2)):
        if (x, y) in ((39, 13), (53, 13), (46, 9), (46, 10), (43, 17), (49, 17)):
            return 255, 214, 110, 255
        if 45 <= x <= 47 and y >= 20:
            return 74, 50, 38, 255
        v = 150 + (18 if r > .6 else 0) - (22 if (x - 37) % 9 in (3, 4) else 0) - 25 * (y > 22)
        return v, v, v + 12, 255
    # Flags
    if (x, y) in ((40, 5), (41, 5), (40, 6), (54, 5), (55, 5), (54, 6), (47, 1), (48, 1), (47, 2)):
        return 196, 60, 52, 255
    if (x, y) in ((39, 5), (39, 6), (39, 7), (53, 5), (53, 6), (53, 7), (46, 1), (46, 2), (46, 3)):
        return 92, 72, 54, 255
    # River from the hill to the front, with a bridge
    c = 30 - 12 * math.sin((y - 22) / 6.5)
    half = 1 + (y - 22) * .38
    if y >= 24 and abs(x - c) < half:
        if 30 <= y <= 32 or (y in (29,) and abs(x - c) > half - 1):
            pass
        else:
            return (120, 176, 226, 255) if r > .82 else (64, 112, 196, 255)
    c31 = 30 - 12 * math.sin(9 / 6.5)
    if 29 <= y <= 33 and abs(x - c31) <= 7:
        arch = abs(x - c31) < 3.4 and y > 31
        if not arch:
            v = 138 + (22 if r > .5 else 0) + (24 if y == 29 else 0)
            return v, v - 6, v - 16, 255
        return 44, 82, 156, 255
    # Hills
    if y >= 24 + 1.6 * math.sin(x / 7) - 2.5 * math.exp(-((x - 46) / 12) ** 2):
        # A tree or two
        g = 126 + (20 if r > .7 else 0) - (y - 24) * 2
        return 70 + (y - 24), g, 58, 255
    for tx, ty in ((6, 21), (12, 23), (60, 21), (20, 22)):
        if math.hypot(x - tx, (y - ty + 3) * .8) < 3.2:
            return 44 + int(14 * r), 92 + int(18 * r), 48, 255
    if math.hypot(x - 14, y - 10) < 4.2:
        return 255, 236, 170, 255
    t = y / 24
    return int(236 * t + 96 * (1 - t)), int(196 * t + 140 * (1 - t)), int(150 * t + 200 * (1 - t)), 255


png(T / "tapestry.png", W, H, picture)

# --- Runic chalk ------------------------------------------------------------------------------------------------------
# A stub of chalk with a band of blue runes, held like a stick.
PAL = {".": (0, 0, 0, 0), "o": (104, 108, 128, 255), "w": (246, 246, 240, 255), "l": (214, 218, 224, 255), "s": (168, 174, 192, 255),
       "b": (84, 150, 226, 255), "d": (52, 96, 176, 255), "p": (255, 255, 255, 255)}
ICON = """
................
...........oo...
..........opwo..
.........opwwlo.
........owwwlso.
.......owbwlso..
......owwbbso...
.....owbwldo....
....owwbblo.....
...opwwldo......
...owwlso.......
..owwlso........
..owlso.........
..osoo..........
...o............
................
""".strip("\n").splitlines()
png(A / "textures/item/runic_chalk.png", 16, 16, lambda x, y: PAL[ICON[y][x]])
(A / "models/item").mkdir(exist_ok=True)
(A / "models/item/runic_chalk.json").write_text(json.dumps({"parent": "minecraft:item/handheld", "textures": {"layer0": "wildycraft:item/runic_chalk"}}, indent=2) + "\n")
items = A.parents[4] / "versions/26.1.2/resources/assets/wildycraft/items"
(items / "runic_chalk.json").write_text(json.dumps({"model": {"type": "minecraft:model", "model": "wildycraft:item/runic_chalk"}}, indent=2) + "\n")

# --- The book and chalk that the jointed player holds, 64x32 ------------------------------------------------------------
# Cover 14x18 at 0,0; its lining at 14,0; right page 12x16 at 28,0; left page at 40,0; paper edge 28,18; leather 0,20; chalk 14,20.
EMBLEM = GLYPHS[2].split("|")


def book(x, y):
    r = random.Random(x * 57 + y * 1301).random()
    if y < 18 and x < 14:  # deep blue leather, brass corners, a rune
        edge = min(x, 13 - x, y, 17 - y)
        if min(x, 13 - x) + min(y, 17 - y) < 3:
            return (226, 190, 104, 255) if min(x, 13 - x) + min(y, 17 - y) != 2 else (164, 122, 60, 255)
        if 0 <= x - 2 < 9 and 0 <= y - 5 < 9 and EMBLEM[y - 5][min(8, x - 2)] == "#":
            return 150, 244, 236, 255
        if edge == 0:
            return 20, 34, 66, 255
        if edge == 1:
            return 58, 92, 146, 255
        v = 8 if r > .7 else -5 if r < .25 else 0
        return 36 + v, 62 + v, 112 + v, 255
    if y < 18 and x < 28:
        edge = min(x - 14, 27 - x, y, 17 - y)
        return (28, 46, 86, 255) if edge < 1 else (48, 78, 130, 255)
    if y < 16 and 28 <= x < 52:
        right = x < 40
        c = x - 28 if right else x - 40
        near = c if right else 11 - c  # from the spine
        v = -46 if near == 0 else -20 if near == 1 else 6 if r > .75 else 0
        base = (238 + v, 228 + v, 200 + v)
        k = c - 2 if right else c - 1
        if right and 2 <= y <= 8 and 2 <= c <= 8 and ["..#.#..", "..###..", "##.#.##", ".##.##.", "##.#.##", "..###..", "..#.#.."][y - 2][c - 2] == "#":
            return 40, 150, 160, 255
        ink = y in (10, 12, 14) if right else y in (2, 4, 6, 8, 10, 12, 14)
        if ink and 0 <= k < 9 and random.Random(k * 7 + y * 131 + right).random() < .72 and near > 1:
            return 96, 104, 128, 255
        return tuple(min(255, a) for a in base) + (255,)
    if 18 <= y < 20 and 28 <= x < 40:
        return (222, 210, 178, 255) if y == 18 else (194, 180, 146, 255)
    if 20 <= y < 22 and x < 12:
        return 34, 56, 100, 255
    if 20 <= y < 22 and 14 <= x < 20:
        if x == 15:
            return 84, 150, 226, 255
        return (250, 250, 246, 255) if r > .35 else (224, 228, 236, 255)
    if 20 <= y < 22 and 20 <= x < 22:
        return 255, 255, 255, 255
    return 0, 0, 0, 0


png(T / "home_props.png", 64, 32, book)
