#!/usr/bin/env python3
"""Shows the river of each surveyed world: python3 widths.py <land.txt>..."""
import sys


def read(path):
    land = {}
    for line in open(path):
        x, z, top, marks = line.split()
        land[int(x), int(z)] = (int(top), marks[0] == "~", marks[1] == "t")
    return land


if __name__ == "__main__":
    for path in sys.argv[1:]:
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
