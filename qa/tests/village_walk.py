"""Checks that a player gets to each chest of a building and out of every place in it, without building or breaking.

From prototypes/wilderness-landmarks/walk.py, for buildings of any size, with doors and water. It knows blocks only roughly.
"""
import re

STAND = 1.8
JUMP = 1.25
SAFE_FALL = 3
SIDES = ((1, 0), (-1, 0), (0, 1), (0, -1))
FREE = re.compile("air$|_banner|torch|carpet|ladder|_door|_gate|vine|sapling|grass$|fern|poppy|cornflower|daisy|dandelion|bluet|tulip|allium|wheat|carrots|potatoes|beetroots|water|rose_bush|peony|lilac|bush$")
HALF = re.compile("candle|lantern|campfire|_slab(?!.*type=(top|double))|trapdoor.*half=bottom|_bed|potted")
HIGH = re.compile("fence|_wall$|_wall\\[|_pane|iron_bars")


def shape(block):
    """The lower and upper end of what one bumps into, or None."""
    name = block.split("{")[0]
    if FREE.search(name.split("[")[0]) or "trapdoor" in name and "open=true" in name:
        return None
    if "hanging=true" in name or "type=top" in name or "trapdoor" in name and "half=top" in name:
        return (0.8 if "trapdoor" in name else 0.5 if "type=top" in name else 0.0, 1.0)
    if HIGH.search(name):
        return 0.0, 1.5
    return (0.0, 0.5) if HALF.search(name) else (0.0, 1.0)


class Space:
    def __init__(self, blocks, area):
        self.blocks, self.area = blocks, area
        self.top = max(p[1] for p in blocks) + 1
        self.columns = {}
        for x in range(area[0] - 1, area[2] + 2):
            for z in range(area[1] - 1, area[3] + 2):
                parts = []
                for y in range(-1, self.top):
                    block = blocks.get((x, y, z), "stone" if y <= 0 else "air")
                    part = shape(block)
                    if part:
                        parts.append((y + part[0], y + part[1], "_stairs" in block))
                self.columns[(x, z)] = parts

    def clear(self, x, z, low, high):
        return all(b <= low or a >= high for a, b, _ in self.columns[(x, z)])

    def places(self):
        for (x, z), parts in self.columns.items():
            for _, top, _ in parts:
                if self.clear(x, z, top, top + STAND):
                    yield x, top, z
            for y in range(0, self.top):
                if self.climbs(x, y, z) and self.clear(x, z, y, y + STAND):
                    yield x, float(y), z

    def climbs(self, x, y, z):
        return re.search("ladder|water", self.blocks.get((x, y, z), ""))

    def steps(self, x, z, top):
        return any(b == top and s for _, b, s in self.columns[(x, z)])

    def moves(self, here, places, fall):
        x, y, z = here
        for dy in (1.0, -1.0, 0.5, -0.5):
            if (x, y + dy, z) in places and (self.climbs(x, int(y), z) or self.climbs(x, int(y + dy), z)):
                yield x, y + dy, z
        for dx, dz in SIDES:
            for other in self.landings.get((x + dx, z + dz), ()):
                rise = other - y
                if rise > JUMP or -rise > fall:
                    continue
                jump = JUMP if rise > 0.5 and not self.steps(x + dx, z + dz, other) else 0
                high = max(max(y, other) + STAND, y + jump + STAND)
                if self.clear(x, z, y, high) and self.clear(x + dx, z + dz, other, max(y, other) + STAND):
                    yield x + dx, other, z + dz


def spread(start, ways):
    seen, todo = set(start), list(start)
    while todo:
        for there in ways(todo.pop()):
            if there not in seen:
                seen.add(there)
                todo.append(there)
    return seen


def check_walk(blocks, area):
    space = Space(blocks, area)
    places = set(space.places())
    space.landings = {}
    for x, y, z in places:
        space.landings.setdefault((x, z), []).append(y)
    outside = {p for p in places if (p[0] in (area[0] - 1, area[2] + 1) or p[2] in (area[1] - 1, area[3] + 1)) and p[1] <= 1}
    reached = spread(outside, lambda p: space.moves(p, places, SAFE_FALL))
    wrong = []
    for (x, y, z), block in blocks.items():
        if re.match("(minecraft:)?(chest|brewing_stand|lectern|loom|cartography|blast_furnace|anvil|smithing|smoker|grindstone|fletching|stonecutter|composter|bell)|wildycraft:prayer_altar|prayer_altar", block) or "part=foot" in block:
            if not any(abs(p[0] - x) + abs(p[2] - z) <= 3 and -3 <= p[1] - y <= 1.5 for p in reached):
                wrong.append("nobody gets to %s at %s" % (block.split("[")[0], (x, y, z)))
    back = {}
    for p in places:
        for q in space.moves(p, places, 99):
            back.setdefault(q, set()).add(p)
    stuck = sorted(p for p in reached - spread(outside, lambda p: back.get(p, ())) if p[1] > 0)
    if stuck:
        wrong.append("one is stuck at %d places such as %s" % (len(stuck), stuck[:6]))
    return wrong
