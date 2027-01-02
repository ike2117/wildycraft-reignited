#!/usr/bin/env python3
"""Paints the textures of the villages' blocks. Only this script writes them, and generate.py does not run it.

    python3 -B tools/gielinor/village_textures.py

Every picture fills one face of 16x16 pixels and closes inside it, so a block looks the same alone or in a wall. No picture has pixels of
Minecraft's: the drawing is ours, and so are the tones, which were chosen to go with the stripped log of each wood.
The owner picked this look from prototypes/gielinor-village, and the Sandstone Star Window from prototypes/desert-village.
"""
import random

from obelisk_textures import FOLDER, png

NEW_FOLDER = FOLDER.parents[6] / "versions/26.1.2/resources/assets/wildycraft/textures/block"
# Not among the blocks' pictures, as no block has them on it.
MASKS = FOLDER.parent / "every_compat"

PATTERNS = ("cross", "left", "right")
# Five tones of each wood, from its joints to its lit edges.
WOODS = {name: [tuple(bytes.fromhex(tone)) for tone in tones.split()] for name, tones in {
    "oak": "866939 9c7c46 a98850 b59459 c1a166",
    "spruce": "4a381f 5e482a 6b5330 775d37 866a42",
    "birch": "9c8850 ae9a60 bba86c c8b679 d6c78b",
    "jungle": "84683a 937447 a27b4e b18658 c29467",
    "acacia": "814a2e 975236 a65739 b45f3f c86c49",
    "dark_oak": "2f2417 3c2e1d 452f1f 4f3c26 5f4a31",
    "mangrove": "592322 6a2b2a 742f2d 7f3a32 8f4a3f",
    "cherry": "b2676a c5797a d08988 da9795 e7abaa",
    "pale_oak": "a39494 b5a7a7 c5b8b8 d9cdcc ece2e0",
    "bamboo": "7e6d30 9a883b b3a046 cbb457 e2ca6b",
    "crimson": "63253e 77304c 843756 913e5e a34b6e",
    "warped": "24706d 2e8380 378f8d 409c9a 4fb0ad",
    "willow": "5b563b 777152 8a8461 9b956e aea881",
    "yew": "743c28 8d4c33 9c573b a96242 b9714f",
    "charred": "120f0f 211c1b 2e2725 3b3230 4e4341",
    "bleached": "7b7365 928a7a a39b8a b7ae9d cfc7b7",
    "maple": "7d4019 a25524 b9672f cc7a3d de9254",
    "palm": "95703c b08a51 c49f65 d5b377 e6c890",
    "magic": "124f53 1a6f70 22897f 299c8d 58b592",
}.items()}
PLASTER = [(0xc6, 0xbe, 0xae), (0xd6, 0xcf, 0xc0), (0xe1, 0xdb, 0xcd), (0xe9, 0xe4, 0xd8), (0xf1, 0xed, 0xe4)]
STONE = [(0x55, 0x55, 0x58), (0x6b, 0x6b, 0x6e), (0x80, 0x80, 0x82), (0x95, 0x95, 0x96), (0xab, 0xab, 0xaa)]
IRON = (0x26, 0x28, 0x2f)
BLUE, PALE_BLUE = (0x2d, 0x5a, 0xc8), (0x55, 0x86, 0xe4)
SAND = [(0xa8, 0x93, 0x5f), (0xc4, 0xb0, 0x78), (0xd6, 0xc8, 0x94), (0xe0, 0xd4, 0xa4), (0xea, 0xe1, 0xba)]
LEAD = (0x35, 0x31, 0x2c)
TURQUOISE, PALE_TURQUOISE = (0x2f, 0x93, 0xca), (0x5c, 0xbb, 0xdc)
AMBER, PALE_AMBER, GLOW = (0xf0, 0xb4, 0x2c), (0xff, 0xda, 0x62), (0xff, 0xf2, 0xb8)


def grain(u, v, seed, low, high):
    """A number between low and high that comes in small patches."""
    def at(i, j):
        return random.Random(((i % 8) * 7349 + (j % 8) * 9151) ^ seed).random()
    n = 0.55 * at(u // 2, v // 2) + 0.45 * at(u + 31, v + 17)
    return low + min(high - low, int(n * (high - low + 1)))


def sand_grain(u, v):
    """Which of SAND's two middle tones a pixel has. Its patches are wider and flatter than those of grain."""
    def at(i, j):
        return random.Random(((i % 16) * 7349 + (j % 16) * 9151) ^ 3).random()
    return 2 + min(1, int(at(u // 3, v // 2 + 20) + at(u + 31, v + 17)))


def timber(tones, u, v, upright):
    """Grain along the beam."""
    return tones[grain(u, v // 4, 23, 1, 3) if upright else grain(u // 4, v, 23, 1, 3)]


def frame(tones, u, v):
    if u in (0, 15) or v in (0, 15):
        return tones[1 if (u + v) % 5 else 0]
    return tones[4] if u == 1 or v == 1 else timber(tones, u, v, u == 14)


def timbered(tones, plaster, pattern):
    """A frame around plaster, with a brace that falls to the right (left), rises to the right (right), or both (cross)."""
    def paint(u, v, _):
        a, b = min(u, 15 - u), min(v, 15 - v)
        if a < 2 or b < 2:
            return frame(tones, u, v)
        braces = {"left": (u - v,), "right": (u - (15 - v),), "cross": (u - (15 - v), u - v)}[pattern]
        near = min(braces, key=abs)
        if abs(near) <= 1:
            return tones[{-1: 4, 0: 2, 1: 1}[near]] if grain(u, v, 5, 0, 5) else tones[2]
        shadow = u == 2 or v == 2 or near == 2
        return plaster[0 if shadow else grain(u, v, 41, 2, 4)]
    return paint


def is_star(u, v, size, deep):
    """A star with four points, as on the cloth of the prayer altars."""
    x, y = abs(u - 7.5) / size, abs(v - 7.5) / size
    return x ** deep + y ** deep <= 1


def star_glass(sky, lead, rim):
    """Leaded glass: a golden star on a blue sky of two tones, with a pale rim of two. It lets light through."""
    def paint(u, v, _):
        if is_star(u, v, 7.2, 0.5):
            if is_star(u, v, 3.2, 0.8):
                return (*GLOW, 235)
            return (*(PALE_AMBER if v < 8 else AMBER), 225)
        if is_star(u, v, 8.8, 0.5):
            return lead
        if abs(u - 7.5) + abs(v - 7.5) > 8.5:
            return rim[(u + v) % 2]
        return (*sky[0 if (u + 2 * v) % 5 else 1], 205)
    return paint


def dressed(tones, middle):
    """Dressed stone with lit edges above and on the left. middle(u, v) says which tone a pixel between the edges has."""
    def paint(u, v, _):
        if u == 0 or v == 0:
            return tones[4]
        return tones[1 if u == 15 or v == 15 else middle(u, v)]
    return paint


def window_frame(tones):
    """A frame of beams as that of Timbered Plaster, around planks. Those show on the sides of the window and in its corners."""
    def paint(u, v, _):
        if min(u, 15 - u) < 2 or min(v, 15 - v) < 2:
            return frame(tones, u, v)
        return tones[0] if v == 8 else timber(tones, u, v, False)
    return paint


def pictures():
    """Every texture's painter by its file."""
    found = {
        FOLDER / "dressed_stone.png": dressed(STONE, lambda u, v: grain(u, v, 3, 2, 3)),
        FOLDER / "star_glass.png": star_glass((BLUE, PALE_BLUE), IRON, ((*PLASTER[4], 200), (*PLASTER[3], 200))),
        FOLDER / "dressed_sandstone.png": dressed(SAND, sand_grain),
        FOLDER / "sandstone_star_glass.png": star_glass((TURQUOISE, PALE_TURQUOISE), LEAD, ((*SAND[3], 205), (*SAND[4], 205))),
    }
    for wood, tones in WOODS.items():
        folder = NEW_FOLDER if wood == "pale_oak" else FOLDER
        found[folder / ("%s_star_window.png" % wood)] = window_frame(tones)
        for pattern in PATTERNS:
            found[folder / ("%s_timbered_plaster_%s.png" % (wood, pattern))] = timbered(tones, PLASTER, pattern)
    for pattern in PATTERNS:
        # Every Compat gives other mods' woods their colors where a mask is empty, and leaves alone what it covers: the plaster.
        found[MASKS / ("timbered_plaster_%s.png" % pattern)] = timbered([None] * 5, [(255, 255, 255)] * 5, pattern)
    return found


def main():
    found = pictures()
    for path, painter in found.items():
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(png(painter, 1))
    print("%d textures" % len(found))


if __name__ == "__main__":
    main()
