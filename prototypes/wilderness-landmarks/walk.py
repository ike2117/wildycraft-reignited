"""Checks that a player gets to a watchtower's chests and top, and out of every place in it, without building or breaking."""
import re

REACH = 11
STAND = 1.8
JUMP = 1.25
SAFE_FALL = 3
SIDES = ((1, 0), (-1, 0), (0, 1), (0, -1))
FREE = re.compile("air$|_banner|cobweb|torch|carpet|rail$|ladder|trapdoor.*open=true|fire$|cluster")
HALF = re.compile("candle|skull|lantern|campfire|_slab(?!.*type=(top|double))|trapdoor")
HIGH = re.compile("fence|_wall$|_wall\\[")


def shape(block):
    """The lower and upper end of what one bumps into, or None. It is never less than the real one."""
    name = block.split("{")[0]
    if FREE.search(name.split("[")[0]) or "open=true" in name:
        return None
    if "hanging=true" in name or "type=top" in name:
        return (0.5 if "type=top" in name else 0.0, 1.0)
    if HIGH.search(name):
        return 0.0, 1.5
    return (0.0, 0.5) if HALF.search(name) else (0.0, 1.0)


class Space:
    def __init__(self, blocks):
        self.blocks = blocks
        self.top = max(p[1] for p in blocks) + 1
        self.columns = {}
        for x in range(-REACH, REACH + 1):
            for z in range(-REACH, REACH + 1):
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
        return "ladder" in self.blocks.get((x, y, z), "")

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
                if self.clear(x, z, y, high) and self.clear(x + dx, z + dz, max(y, other), max(y, other) + STAND) \
                        and self.clear(x + dx, z + dz, other, max(y, other) + STAND):
                    yield x + dx, other, z + dz

    def walk(self, start, places, fall):
        seen, todo = set(start), list(start)
        while todo:
            for there in self.moves(todo.pop(), places, fall):
                if there not in seen:
                    seen.add(there)
                    todo.append(there)
        return seen


def check_climb(blocks):
    space = Space(blocks)
    places = set(space.places())
    space.landings = {}
    for x, y, z in places:
        space.landings.setdefault((x, z), []).append(y)
    outside = {p for p in places if max(abs(p[0]), abs(p[2])) == REACH and p[1] <= 1}
    reached = space.walk(outside, places, SAFE_FALL)
    wrong, loot = [], set()
    for (x, y, z), block in blocks.items():
        if block.startswith("chest"):
            near = [p for p in reached if abs(p[0] - x) + abs(p[2] - z) <= 2 and abs(p[1] - y) <= 1]
            loot.update(near)
            if not near:
                wrong.append("nobody gets to the chest at %s" % ((x, y, z),))
            above = blocks.get((x, y + 1, z), "air")
            if shape(above) == (0.0, 1.0) and "stairs" not in above:
                wrong.append("the chest at %s does not open" % ((x, y, z),))
    # From a chest one also gets out on foot. From everywhere else one gets out too, if need be by a longer fall.
    for start, fall, what in ((loot, SAFE_FALL, "no way back from"), (places, 99, "one is stuck at")):
        back = {}
        for p in places:
            for q in space.moves(p, places, fall):
                back.setdefault(q, set()).add(p)
        out, todo = set(outside), list(outside)
        while todo:
            for p in back.get(todo.pop(), ()):
                if p not in out:
                    out.add(p)
                    todo.append(p)
        stuck = sorted(p for p in set(start) - out if p[1] > 0)
        if stuck:
            wrong.append("%s %d places such as %s" % (what, len(stuck), stuck[:6]))
    print("   on foot up to y %.1f, %d places" % (max(p[1] for p in reached), len(reached)))
    return wrong
