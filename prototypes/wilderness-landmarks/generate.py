#!/usr/bin/env python3
"""Writes the candidate obelisks and watchtowers as lists of blocks and camera places. See README.md.

x is east, y up and z south. y 0 is the ground's top block, so one stands at y 1. South is the front.
"""
import math
import os
import random
import re
import shutil
import sys
import zipfile
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

from walk import check_climb

SITE = (-1038, -944)
VOLCANIC_SITE = (-1282, -761)
ROOT = Path(__file__).resolve().parents[2]
JARS = Path.home() / ".gradle/caches/fabric-loom"
AIR = "minecraft:air"
FI = "forinthry_"
WAYS = {"east": (1, 0), "west": (-1, 0), "south": (0, 1), "north": (0, -1)}
BACK = {"east": "west", "west": "east", "south": "north", "north": "south"}
DAY, NIGHT = 5000, 18000
ROOM = 10


def span(v):
    return range(v[0], v[1] + 1) if isinstance(v, tuple) else (v,)


def stairs(kind, facing, half="bottom"):
    return "%s_stairs[facing=%s,half=%s]" % (kind, facing, half)


def log(axis, kind="charred_log"):
    return "%s[axis=%s]" % (kind, axis)


def towards(dx, dz):
    """The side that a step of (dx, dz) mostly goes to."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


class Build:
    def __init__(self, name, seed, site=SITE):
        self.name, self.site = name, site
        self.blocks, self.shots, self.clips, self.r = {}, [], [], random.Random(seed)
        self.seed = seed
        # Whether its own blocks are ordinary ones that hold others.
        self.standalone = False

    def set(self, x, y, z, block):
        self.blocks[(x, y, z)] = block() if callable(block) else block

    def put(self, x, y, z, block):
        if not self.has(x, y, z):
            self.set(x, y, z, block)

    def dig(self, x, y, z):
        self.blocks[(x, y, z)] = AIR

    def has(self, x, y, z):
        return self.blocks.get((x, y, z), AIR) != AIR

    def fill(self, xs, ys, zs, block):
        for x in span(xs):
            for y in span(ys):
                for z in span(zs):
                    self.set(x, y, z, block)

    def pick(self, *weighted):
        return self.r.choices([b for b, _ in weighted], [w for _, w in weighted])[0]

    def noise(self, x, y, z, size):
        """Smooth noise from 0 to 1, so that worn stones lie together."""
        def at(i, j, k):
            return random.Random((i * 73856093) ^ (j * 19349663) ^ (k * 83492791) ^ self.seed).random()
        p = (x / size, y / size, z / size)
        lo = [math.floor(v) for v in p]
        f = [v - w for v, w in zip(p, lo)]
        f = [v * v * (3 - 2 * v) for v in f]
        total = 0
        for i in (0, 1):
            for j in (0, 1):
                for k in (0, 1):
                    share = (f[0] if i else 1 - f[0]) * (f[1] if j else 1 - f[1]) * (f[2] if k else 1 - f[2])
                    total += share * at(lo[0] + i, lo[1] + j, lo[2] + k)
        return total

    # ---- Materials ----

    def brick(self):
        return self.pick((FI + "bricks", 66), ("cracked_forinthry_bricks", 22), ("polished_blackstone_bricks", 12))

    def slate(self):
        return self.pick(("deepslate_bricks", 62), ("cracked_deepslate_bricks", 26), ("deepslate_tiles", 12))

    def paving(self):
        return self.pick((FI + "stone", 36), ("deepslate_tiles", 26), ("cracked_deepslate_tiles", 18), (FI + "bricks", 14), ("forinthry_cinder", 6))

    # ---- Parts ----

    def rubble(self, cx, cz, rx, rz, high, scrap, tops, base=1):
        """A heap that is highest in the middle and has loose half blocks on it. It only fills what is empty."""
        for x in range(math.floor(cx - rx), math.ceil(cx + rx) + 1):
            for z in range(math.floor(cz - rz), math.ceil(cz + rz) + 1):
                away = math.hypot((x - cx) / rx, (z - cz) / rz)
                h = high * (1 - away) + self.r.uniform(-0.5, 0.6)
                y = base
                if h > 0.35:
                    self.put(x, base - 1, z, scrap)
                while h >= 1 and not self.has(x, y, z):
                    self.set(x, y, z, scrap)
                    y, h = y + 1, h - 1
                if h > 0.35 and not self.has(x, y, z) and self.has(x, y - 1, z):
                    self.set(x, y, z, tops)

    def trodden(self, xs, zs, chance, *kinds):
        """What is left of a path, level with the ground."""
        for x in span(xs):
            for z in span(zs):
                if not self.has(x, 0, z) and self.r.random() < chance:
                    self.set(x, 0, z, self.r.choice(kinds))

    def candles(self, x, y, z, count, color="red"):
        self.set(x, y, z, "%s_candle[candles=%d,lit=true]" % (color, count))

    def chain(self, x, ys, z):
        self.fill(x, ys, z, "iron_chain[axis=y]")

    def banner(self, x, y, z, facing, base, *patterns):
        self.set(x, y, z, "%s_wall_banner[facing=%s]{patterns:[%s]}" % (base, facing, ",".join(
            '{pattern:"minecraft:%s",color:"%s"}' % each for each in patterns)))

    # ---- Cameras ----

    def shot(self, name, eye, target, fov=70, time=DAY):
        self.shots.append((name,) + tuple(eye) + tuple(target) + (fov, time))

    def clip(self, name, eye, target, fov, frames):
        """Pictures of what moves, 15 for each second."""
        self.clips.append((name,) + tuple(eye) + tuple(target) + (fov, frames))

    # ---- Output ----

    def loose(self):
        """Blocks that hang on nothing: those with no way through touching blocks to the ground. Stairs may meet at their edges."""
        # The second round's own stones float, and are meant to.
        solid = {p for p, b in self.blocks.items() if b != AIR and (self.standalone or not b.startswith("landmark_"))}
        todo = [p for p in solid if p[1] <= 0]
        seen = set(todo)
        faces = [(1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)]
        edges = [(dx, dy, dz) for dx, dz in WAYS.values() for dy in (1, -1)]
        while todo:
            x, y, z = todo.pop()
            for d in faces + edges:
                p = (x + d[0], y + d[1], z + d[2])
                if d in edges and "_stairs" not in self.blocks.get(p, ""):
                    continue
                if p in solid and p not in seen:
                    seen.add(p)
                    todo.append(p)
        return sorted(solid - seen)

    def problems(self):
        """What would make a template of it fail."""
        found = ["loose %s at %s" % (self.blocks[p], p) for p in self.loose()]
        if any(max(abs(p[0]), abs(p[2])) > ROOM for p, b in self.blocks.items() if p[1] > 0 and b != AIR):
            found.append("wider than its room")
        real = [p for p, b in self.blocks.items() if b != AIR]
        if any(max(p[i] for p in real) - min(p[i] for p in real) >= 48 for i in range(3)):
            found.append("larger than a template")
        if not self.has(0, 0, 0):
            found.append("nothing below its middle")
        found += ["decoration that is an entity: " + b for b in self.blocks.values() if re.search("frame|armor_stand|display", b)]
        return found

    def write(self, path, new, old):
        found = self.problems()
        lines = ["site %d %d" % self.site]
        for (x, y, z), block in sorted(self.blocks.items(), key=lambda e: (e[0][1], e[0])):
            bare = name = re.split(r"[\[{]", block)[0]
            name = name if ":" in name else ("wildycraft:" if "wildycraft:" + name in new else "minecraft:") + name
            if bare.startswith("landmark_"):
                name = "wildycraft:" + bare
            elif name not in new:
                found.append("26.1.2 has no block " + name)
            if not bare.startswith("landmark_") and name.replace("iron_chain", "chain") not in old:
                found.append("1.20.1 has no block " + name)
            lines.append("b %d %d %d %s%s" % (x, y, z, name, block[len(bare):]))
        lines += ["shot %s %.2f %.2f %.2f %.2f %.2f %.2f %d %d" % s for s in self.shots]
        lines += ["clip %s %.2f %.2f %.2f %.2f %.2f %.2f %d %d" % c for c in self.clips]
        path.write_text("\n".join(lines) + "\n")
        real = [p for p, b in self.blocks.items() if b != AIR and p[1] > 0]
        print("%s: %d blocks, x %d..%d, z %d..%d, top %d" % (
            path.stem, len(self.blocks), min(p[0] for p in real), max(p[0] for p in real), min(p[2] for p in real),
            max(p[2] for p in real), max(p[1] for p in real)))
        return ["%s: %s" % (path.stem, f) for f in sorted(set(found))]


def make(name, out, known):
    """Writes one design and returns what is wrong with it."""
    from blockwork import BLOCKWORK
    from cinder import REFINED
    from cinder3 import TIDIED
    from obelisks import OBELISKS
    from pillars import PILLARS
    from standalone import STANDALONE
    from towers import TOWERS
    from waystones import WAYSTONES
    second = {**WAYSTONES, **REFINED, **PILLARS, **TIDIED, **BLOCKWORK, **STANDALONE}
    b = second[name](name, out / "assets") if name in second else {**OBELISKS, **TOWERS}[name](name)
    wrong = b.write(out / (name + ".txt"), known["26.1.2"], known["1.20.1"])
    return wrong + (["%s: %s" % (name, w) for w in check_climb(b.blocks)] if name in TOWERS or name in REFINED or name in TIDIED else [])


def main():
    import sculpt
    from blockwork import BLOCKWORK
    from cinder import REFINED
    from cinder3 import TIDIED
    from obelisks import OBELISKS
    from pillars import PILLARS
    from standalone import STANDALONE
    from towers import TOWERS
    from waystones import WAYSTONES
    out = Path(sys.argv[1])
    designs = {**OBELISKS, **TOWERS, **WAYSTONES, **REFINED, **PILLARS, **TIDIED, **BLOCKWORK, **STANDALONE}
    wanted = sys.argv[2:] or list(designs)
    # The models and textures of the second round's blocks. shoot.py lends them to the mod for one run.
    assets = out / "assets"
    shutil.rmtree(assets, ignore_errors=True)
    assets.mkdir(parents=True)
    if set(wanted) & (set(WAYSTONES) | set(REFINED) | set(PILLARS) | set(BLOCKWORK) | set(STANDALONE)):
        sculpt.shared(assets)
    ours = {"wildycraft:" + p.stem for p in (ROOT / "common/src/main/resources/assets/wildycraft/blockstates").glob("*.json")}
    known = {}
    for version in ("26.1.2", "1.20.1"):
        with zipfile.ZipFile(JARS / version / "minecraft-client.jar") as jar:
            known[version] = ours | {"minecraft:" + Path(n).stem for n in jar.namelist() if n.startswith("assets/minecraft/blockstates/")}
    with ProcessPoolExecutor(min(8, os.cpu_count() or 1)) as pool:
        wrong = [w for found in pool.map(make, wanted, [out] * len(wanted), [known] * len(wanted)) for w in found]
    if wrong:
        sys.exit("\n".join(wrong))


if __name__ == "__main__":
    main()
