#!/usr/bin/env python3
"""Shows the river of each surveyed world: python3 widths.py <land.txt>...

With a widths.txt from `shoot.py widths`, it shows how wide the river is at the bridge in many worlds instead. The first six lines of that are the
seeds of README.md, which are not counted.
"""
import math
import sys

KNOWN = 6


def read(path):
    land = {}
    for line in open(path):
        x, z, top, marks = line.split()
        land[int(x), int(z)] = (int(top), marks[0] == "~", marks[1] == "t")
    return land


def summary(path):
    """How many worlds have a river that is wider than some limits."""
    rows = [line.split() for line in open(path)][KNOWN:]
    wide = sorted(math.inf if last == "none" else int(last) - int(first) + 1 for _, first, last in rows)
    count = len(wide)
    print("%d worlds: narrowest %d, a quarter up to %d, half up to %d, three quarters up to %d, nine tenths up to %d, widest %s" % (
        count, wide[0], wide[count // 4], wide[count // 2], wide[count * 3 // 4], wide[count * 9 // 10], wide[-1]))
    for limit in (48, 64, 80, 96, 130):
        over = sum(w > limit for w in wide)
        print("  wider than %3d: %3d worlds, %.1f %%" % (limit, over, 100 * over / count))
    print("  no far bank: %d worlds" % sum(w == math.inf for w in wide))


if __name__ == "__main__":
    for path in sys.argv[1:]:
        if path.endswith("widths.txt"):
            summary(path)
            continue
        land = read(path)
        print(path)
        for z in (-32, -28, -25, -22, 0, 22, 25, 28, 32):
            wet = [x for x in range(16, 150) if land[x, z][1]]
            if not wet:
                print("  z %d: no river" % z)
                continue
            a = wet[0]
            e = a
            while land.get((e + 1, z), (0, False))[1]:
                e += 1
            print("  z %4d: water x %d..%d (%d wide), deepest %d, near bank %s, far bank %s" % (
                z, a, e, e - a + 1, min(land[x, z][0] for x in range(a, e + 1)),
                [land[x, z][0] for x in range(a - 12, a, 2)], [land[x, z][0] for x in range(e + 1, min(150, e + 24), 2)]))
