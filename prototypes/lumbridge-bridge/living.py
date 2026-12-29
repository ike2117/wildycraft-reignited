"""The second round: timber with life in it. D is a bridge, and the dock is for rivers that are too wide for one. See README.md.

Both have the frame of generate.py. Places across the road are given as `o`, so many blocks from its middle: + is away from the castle.
"""
import math
import random
import re

from generate import MID, SIDES, WHITE, Bridge, pillar
from lumbridge_castle import AIR, WATER, Castle, log, slab, stairs

BOARDS = WATER + 1  # The boards of a landing: just above the river.
FREE = -5.12  # Where a boat floats.
POST, BEAM, PILE = "stripped_dark_oak", "stripped_spruce", "spruce"
PASS = re.compile("lantern|banner|air$|grass|cornflower|daisy|dandelion|tulip|bluet|carpet|vine|cane|fern|allium|poppy")
FLOWERS = ("cornflower", "oxeye_daisy", "dandelion", "cornflower", "white_tulip")
FACING = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}
YAW = {(0, 1): 0, (-1, 0): 90, (0, -1): 180, (1, 0): -90}
STAND = (',ShowArms:1b,equipment:{mainhand:{id:"minecraft:fishing_rod",count:1},head:{id:"minecraft:leather_helmet",count:1},'
         'chest:{id:"minecraft:leather_chestplate",count:1}},Pose:{RightArm:[-50f,0f,0f],LeftArm:[-35f,0f,0f]}')  # As 26.1.2 writes it.
GEARS = ("rack", "pole", "angler")  # The ways to show that people fish here.
GEAR = "rack"  # The one that D and the dock have.


class Living(Bridge):
    """What the bridge and the dock share."""

    def __init__(self, *args, **more):
        super().__init__(*args, **more)
        self.begin()

    def begin(self):
        self.props, self.goals = [], []

    # ---- Wood ----

    def boards(self, x, y, z):
        """Boards across the road: each row has one kind, a few are paler, and here and there someone has put in a new one."""
        row = random.Random(x * 7919 + 5)
        kind = row.random()
        fresh = row.randint(-9, 8)
        if kind < 0.13 and fresh <= z - MID <= fresh + 1:
            return "oak_planks"
        return log(BEAM, "z") if kind > 0.74 else "spruce_planks"

    def level(self, x):
        """A long, gentle hump: half a block every few blocks, and level in the middle, where the house stands."""
        slope = min(6, max(2, round(self.length / 12)))
        steps = min(int(self.rise * 2), (self.length // 2 - 5) // slope) // 2 * 2
        return max(0, min(min(x - self.near, self.far - x) // slope, steps)) / 2

    def brace(self, x, z, y, high, way, kind="spruce"):
        """A slanting strut that goes up from (x, y) towards `way` (1 is east) until it meets the beam at y `high`."""
        up, down = ("east", "west") if way > 0 else ("west", "east")
        while y < high:
            self.set(x, y, z, stairs(kind, down, "top"))
            if y + 1 < high:
                self.set(x, y + 1, z, stairs(kind, up))
            x, y = x + way, y + 1

    def pile(self, x, z, top, kind=PILE):
        """Down to the bed of the river."""
        self.fill(x, (self.bed(x, z) - 1, top), z, log(kind))

    def arm(self, x, z, y, dx, dz, links=0):
        """An arm at the head of a post, with a lantern that hangs from it."""
        self.set(x + dx, y, z + dz, "spruce_fence")
        self.lantern(x + dx, y, z + dz, links)

    def box(self, xs, z, y, out):
        """Flowers in a box outside of a rail. `out` is -1 or 1."""
        way, lid = ("south", "north") if out > 0 else ("north", "south"), 0
        for x in range(xs[0], xs[1] + 1):
            self.set(x, y, z, "rooted_dirt")
            self.set(x, y + 1, z, FLOWERS[(x * 3 + z + (x // 3)) % len(FLOWERS)])
            self.set(x, y, z + out, "spruce_trapdoor[facing=%s,open=true,half=bottom]" % way[lid])
            self.set(x, y - 1, z, stairs("spruce", way[1], "top"))
        for x, side in ((xs[0] - 1, "west"), (xs[1] + 1, "east")):
            self.set(x, y, z, "spruce_trapdoor[facing=%s,open=true,half=bottom]" % side)

    # ---- What lies about ----

    def prop(self, x, y, z, yaw, kind, data=""):
        self.props.append("prop %.3f %.3f %.3f %.1f minecraft:%s %s" % (x, y, z, yaw, kind, data or ",Silent:1b"))

    def frame(self, x, y, z, facing, item, turn=0):
        """An item frame in the cell (x, y, z) that looks to `facing`, with an item turned by so many eighths."""
        self.props.append("frame %d %d %d %s %d minecraft:%s" % (x, y, z, facing, turn, item))

    def fish(self, x, y, z, kind, turn=0):
        """A fish on a tray: a frame that lies on the block below."""
        self.frame(x, y, z, "up", kind, turn)

    def rack(self, cells, y, facing):
        """Boards on the rail, under a narrow roof, with real rods in frames. `cells` are those of the boards, from one post to the other."""
        dx, dz = next(d for d, name in FACING.items() if name == facing)
        for i, (x, z) in enumerate(cells):
            end = i in (0, len(cells) - 1)
            self.set(x, y, z, log(POST) if end else "spruce_fence")
            self.set(x, y + 1, z, log(POST) if end else "spruce_planks")
            self.set(x, y + 2, z, slab("dark_oak"))
            if not end:
                self.frame(x + dx, y + 1, z + dz, facing, "fishing_rod", 7)

    def pole(self, x, y, z, way):
        """A pole of timber that is fixed to the rail and climbs out over the river, with a line down to a copper float."""
        dx, dz = way
        self.set(x + dx, y, z + dz, log(POST))
        for out, up in ((1, 1), (2, 1), (2, 2), (3, 2)):
            self.set(x + out * dx, y + up, z + out * dz, "spruce_fence")
        self.fill(x + 3 * dx, (WATER + 1, y + 1), z + 3 * dz, "chain[axis=y]")
        self.set(x + 3 * dx, WATER, z + 3 * dz, "lightning_rod[facing=up]")

    def angler(self, x, y, z, way):
        """A straw man with a rod, who looks over the river."""
        self.prop(x + 0.5, y, z + 0.5, YAW[way], "armor_stand", STAND)

    def drum(self, x, y, z, axis="x"):
        """A drum of rope."""
        self.set(x, y, z, "hay_block[axis=%s]" % axis)
        for d, facing in ((-1, "west"), (1, "east")) if axis == "x" else ((-1, "north"), (1, "south")):
            self.set(x + (d if axis == "x" else 0), y, z + (d if axis == "z" else 0), "dark_oak_trapdoor[facing=%s,open=true,half=bottom]" % facing)

    def skiff(self, x0, z, long=7, cargo=True):
        """A river boat with sides of thin boards, for goods. Too large for the game's own, so it is built. Along x, and z is its middle."""
        y = BOARDS
        for x in range(x0, x0 + long):
            tip = x in (x0, x0 + long - 1)
            half = 0 if tip else 1
            for o in range(-half, half + 1):
                self.set(x, y, z + o, "spruce_trapdoor[facing=north,open=false,half=bottom]")
                # The hull below the water.
                self.set(x, y - 1, z + o, slab("dark_oak", "top") if not tip else stairs("dark_oak", "west" if x > x0 else "east", "top"))
            for s, facing in ((-1, "north"), (1, "south")):
                self.set(x, y, z + s * (half + 1), "spruce_trapdoor[facing=%s,open=true,half=bottom]" % facing)
        for x, facing in ((x0 - 1, "west"), (x0 + long, "east")):
            self.set(x, y, z, "spruce_trapdoor[facing=%s,open=true,half=bottom]" % facing)
        # A thwart, and what it carries.
        for o in (-1, 0, 1):
            self.set(x0 + long - 3, y, z + o, slab("spruce"))
        if cargo:
            self.set(x0 + 1, y, z, "barrel[facing=up]")
            self.set(x0 + 2, y, z - 1, "hay_block[axis=x]")
            self.set(x0 + 2, y, z, "white_wool")
            self.set(x0 + 2, y, z + 1, "barrel[facing=east]")

    def bank(self, rows, near=(), thick=0.5):
        """Reeds and lilies where the river is quiet: in patches at its edge, for the rows given. `near` are places to leave free, (x, z, r)."""
        def is_wet(x, z):
            return self.land.get((x, z), (0, False))[1] and (x, WATER, z) not in self.blocks

        r = random.Random(77)
        for (x, z), (top, wet, _) in sorted(self.land.items()):
            if not rows[0] <= z <= rows[1] or x < self.near - 14 or any(math.hypot(x - a, z - b) < c for a, b, c in near):
                continue
            patch = self.noise(x, 0, z, 5.0, 31)
            beside = any(is_wet(x + dx, z + dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            free = not any((x, y, z) in self.blocks for y in range(WATER, 2))
            luck = r.random()
            if not free or patch < thick - 0.06:
                continue
            if not wet and beside and self.ground.get((x, z), top) == WATER and luck < 0.75:
                for y in range(BOARDS, BOARDS + 1 + int(luck * 4.2)):
                    self.set(x, y, z, "sugar_cane")
            elif wet and luck < 0.32 and patch > thick:
                shore = min((math.hypot(dx, dz) for dx in range(-4, 5) for dz in range(-4, 5)
                             if (x + dx, z + dz) in self.land and not self.land[x + dx, z + dz][1]), default=9)
                if shore < 4.3:
                    self.set(x, BOARDS, z, "lily_pad")

    def beds(self, spots, r=2.3):
        """Flowers in the grass around (x, z)."""
        for cx, cz in spots:
            for x in range(cx - 3, cx + 4):
                for z in range(cz - 3, cz + 4):
                    h = self.ground.get((x, z), self.land.get((x, z), (0, True))[0])
                    if z <= 20 or math.hypot(x - cx, z - cz) > r or self.land.get((x, z), (0, True))[1] or (x, h, z) in self.blocks or (x, h + 1, z) in self.blocks:
                        continue
                    if self.r.random() < 0.62:
                        # The earth has to be there, whatever the world has.
                        self.set(x, h, z, "grass_block")
                        self.set(x, h + 1, z, FLOWERS[int(self.noise(x, 0, z, 2.5, 3) * 4.99)])

    def level_ground(self, wanted, reach=5):
        self.smooth(wanted, reach)

    # ---- Checks and output ----

    def loose(self):
        """Flower beds lie on ground that is not in the list."""
        return {p for p in super().loose() if not any(self.blocks.get((p[0], p[1] - i, p[2])) == "grass_block" for i in (0, 1))}

    def places(self, x, z):
        """The heights at which one can stand in a column. A stair has two."""
        ground = self.ground.get((x, z), self.bed(x, z))

        def rises(y):
            block = self.blocks.get((x, y, z), "stone" if y <= ground else AIR)
            if PASS.search(re.split(r"[\[{]", block)[0]):
                return ()
            if "_slab[type=bottom]" in block:
                return (0.5,)
            if "_stairs" in block and "half=bottom" in block:
                return 0.5, 1
            return (9,) if re.search("wall|fence|bars|trapdoor|door|chain|rod|pot", block) else (1,)

        out = []
        for y in range(-7, 9):
            for high in rises(y):
                if high <= 1 and not rises(y + 1) and not rises(y + 2):
                    out.append(y + high)
        return out

    def check(self):
        start = next((x, z, 1.0) for x, z in ((-24, 0), (-24, 1)) if 1.0 in self.places(x, z))
        seen, todo = {start}, [start]
        while todo:
            x, z, y = todo.pop()
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1), (0, 0)):
                c = (x + dx, z + dz)
                if c in self.land and (not self.land[c][1] or any((*c[:1], yy, c[1]) in self.blocks for yy in range(BOARDS, 6))):
                    for h in self.places(*c):
                        if abs(h - y) <= 0.5 and (*c, h) not in seen:
                            seen.add((*c, h))
                            todo.append((*c, h))
        reached = {(x, z) for x, z, _ in seen}
        for name, x, z in self.goals:
            print("%s: %s %s" % (self.name, name, "can be walked to" if (x, z) in reached else "CANNOT BE REACHED at %d, %d" % (x, z)))
        self.boats()

    def boats(self):
        heights = []
        for i in range(self.count):
            x0 = self.near + i * (self.span + self.pier)
            for x in range(x0 + self.span // 2 - 1, x0 + self.span // 2 + 1):
                heights.append(next(k for k in range(1, 12) if any((x, WATER + k, MID + o) in self.blocks and "lily" not in self.blocks[x, WATER + k, MID + o]
                                                                  for o in range(-7, 8))) - 1)
        print("%s: free height over the water by span %s%s" % (self.name, [min(heights[i:i + 2]) for i in range(0, len(heights), 2)],
                                                               "" if min(heights) >= 3 else ", TOO LOW FOR BOATS"))

    def write(self, path, known):
        seed = path.parent.name
        self.shots = [(name.replace("_", "_seed%s_" % seed, 1), *rest) for name, *rest in self.shots]
        super().write(path, known)
        with open(path, "a") as out:
            out.write("".join(p + "\n" for p in self.props))


# ---- D: the timber bridge ----

def living(land, name="d", gear=GEAR):
    b = Living(name, land, (8, 11, 13), 3, 3, even=True, rise=2.0)
    b.abutments(3, 7)
    deck(b)
    piers = b.piers()
    house_at = piers[len(piers) // 2]
    for i, p in enumerate(piers):
        if p == house_at:
            continue
        trestle(b, p)
    for face, way in ((b.near, 1), (b.far, -1)):
        for s, _ in SIDES:
            b.brace(face, MID + 3 * s, -4, math.floor(b.level(face)) - 1, way)
    house(b, house_at)
    small = len(piers) < 3
    if not small:
        nook(b, piers[0] + 1, gear)
        porter(b, piers[-1])
        for p in piers[1:-1]:
            if p != house_at:
                post(b, p + 1, 1, "lantern")
                post(b, p + 1, -1, "flag")
    # A few flowers, not at every span.
    middle = b.near + b.span // 2
    b.box((middle - 1, middle + 1), MID - 4, math.ceil(b.level(middle)), -1)
    far = b.far - b.span // 2
    if not small:
        b.box((far - 1, far + 1), MID + 4, math.ceil(b.level(far)), 1)
    keepsakes(b)
    heads(b)
    extra = landing(b) if b.length >= 28 else {}
    b.near_way()
    if extra:
        b.level_ground({c: h for c, h in extra.items() if c in b.land}, 4)
        for (x, z), h in extra.items():
            for y in range(h + 1, 3):
                b.put(x, y, z, AIR)
    ground = dict(b.ground)
    wanted = b.far_way(b.far + 7)
    wanted.update({(x, z): 0 for x in range(b.far + 1, b.far + 7) for z in range(MID - 3, MID + 4) if not land[x, z][1]})
    b.smooth(wanted, 7)
    b.ground.update({c: h for c, h in ground.items() if c[0] < b.far - 3})
    seat(b, b.far + 11, MID - 3, b.ground.get((b.far + 11, MID - 3), land[min(150, b.far + 11), MID - 3][0]) + 1)
    b.beds([(b.near - 9, MID - 5), (b.near - 13, MID + 5), (b.far + 9, MID + 6), (b.far + 13, MID - 5)])
    b.bank((MID - 7, MID + 26), [(b.near + 3, MID + 10, 5)])
    c = house_at + 1
    b.goals += [("the far bank", b.far + 9, MID), ("the bench in the house", c, MID + 3), ("the lookout to the castle", c, MID - 4)]
    if not small:
        b.goals.append(("the fishing place", piers[0] + 1, MID + 5))
    if extra:
        b.goals.append(("the landing", b.near + 1, MID + 11))
    pictures(b, c, piers, gear)
    return b


def deck(b):
    for x in range(b.near - 6, b.far + 7):
        y = math.floor(b.level(x))
        dry = x < b.near or x > b.far
        for o in range(-3, 4):
            z = MID + o
            if dry:
                b.set(x, 0, z, WHITE if abs(o) == 3 else b.paving)
                if abs(o) == 3:
                    b.set(x, 1, z, "stone_brick_wall")
                continue
            if abs(o) == 3:
                b.set(x, y, z, log(POST, "x"))
                if b.level(x) % 1:
                    b.set(x, y + 1, z, log(POST, "x"))
                b.set(x, b.top(x), z, "spruce_fence")
            else:
                b.road(x, z, b.boards, slab("spruce"))
            if o in (-3, 0, 3):
                b.set(x, y - 1, z, log(BEAM, "x"))
        # A stouter post in the rail wherever the road climbs.
        if not dry and max(b.level(x - 1), b.level(x + 1)) > b.level(x):
            for s, _ in SIDES:
                b.set(x, b.top(x), MID + 3 * s, log(POST))


def foot(b, p, half, top):
    """The stone foot of a pier, pointed against the river, with moss where it is wet."""
    for x in range(p, p + 3):
        for z in range(MID - half, MID + half + 1):
            b.fill(x, (b.bed(x, z) - 1, top), z, b.stone)
        for s, back in SIDES:
            z = MID + (half + 1) * s
            b.fill(x, (b.bed(x, z) - 1, -5), z, b.stone)
            b.set(x, -4, z, stairs("mossy_stone_brick" if (x + p) % 3 else "stone_brick", back))
    for s, back in SIDES:
        z = MID + (half + 2) * s
        if (p + 1, z) in b.land:
            b.fill(p + 1, (b.bed(p + 1, z) - 1, -6), z, b.stone)
            b.set(p + 1, -5, z, stairs("mossy_cobblestone", back))


def trestle(b, p):
    """Stone in the river, and on it a frame of timber that spreads its arms to both sides."""
    c = p + 1
    high = math.floor(b.level(c)) - 1
    foot(b, p, 3, -4)
    for o in (-3, 0, 3):
        b.fill(c, (-3, high), MID + o, log(POST))
        for way in (1, -1):
            b.brace(c + way, MID + o, -3, min(math.floor(b.level(c + way * i)) for i in (0, 2, 4)) - 1, way)
    b.fill(c, high, (MID - 3, MID + 3), log(POST, "z"))
    # Struts across, seen from the water.
    for s, back in SIDES:
        b.set(c, high - 1, MID + s, stairs("spruce", "south" if s < 0 else "north", "top"))
        b.set(c, high - 1, MID + 2 * s, stairs("spruce", "north" if s < 0 else "south", "top"))
    for x, o in ((p, 2), (p + 2, -2), (p, -1), (p + 2, 1)):
        b.put(x, -3, MID + o, "moss_carpet")


def post(b, x, s, kind):
    """A tall post in the rail."""
    z, t = MID + 3 * s, b.top(x)
    b.set(x, t, z, log(POST))
    b.fill(x, (t + 1, t + 2), z, "spruce_fence")
    if kind == "flag":
        b.set(x, t + 3, z, "blue_banner[rotation=%d]" % (0 if s > 0 else 8))
    else:
        b.arm(x, z, t + 2, 0, s)


def house(b, p):
    """Shelter over the middle pier: a slate roof on posts, with a bay to each side of the river. A bench is in one, a lookout in the other."""
    c, y = p + 1, int(b.level(p + 1))
    foot(b, p, 4, y - 1)
    for x in range(p, p + 3):
        b.fill(x, -3, (MID - 4, MID + 4), WHITE)
    for s, back in SIDES:
        out = "south" if s > 0 else "north"
        for dx in range(-2, 3):
            for o in (4, 5):
                b.set(c + dx, y, MID + o * s, b.boards if o == 4 else log(POST, "x"))
        for dx in (-1, 0, 1):
            b.set(c + dx, y - 1, MID + 5 * s, stairs("stone_brick", back, "top"))
            b.drop(c + dx, y + 1, MID + 3 * s)
            b.set(c + dx, y, MID + 3 * s, b.boards)
            b.set(c + dx, y + 1, MID + 5 * s, "spruce_fence")
        for dx, facing in ((-2, "east"), (2, "west")):
            for o in (3, 4):
                b.set(c + dx, y - 1, MID + o * s, stairs("stone_brick", facing, "top"))
            b.set(c + dx, y - 2, MID + 3 * s, stairs("stone_brick", facing, "top"))
            b.set(c + dx, y + 1, MID + 3 * s, "spruce_fence")
            b.set(c + dx, y + 1, MID + 4 * s, "spruce_fence")
            b.fill(c + dx, (y + 1, y + 3), MID + 5 * s, log(POST))
            b.set(c + dx, y + 4, MID + 4 * s, log(POST, "z"))
        for dx in (-3, 3):
            b.fill(c + dx, (y + 1, y + 3), MID + 3 * s, log(POST))
        b.box((c - 1, c + 1), MID + 6 * s, y, s)
    # Ivy has got hold of one side of the pier.
    for z in range(MID - 4, MID + 3):
        hang = b.noise(p, 0, z, 2.0, 17)
        if hang > 0.45:
            b.ivy(p - 1, z, (-4 + int((1 - hang) * 5), y - 2), "east")
    roof(b, c, y + 4)
    # Bay for a rest, back to the river.
    for dx in (-1, 0, 1):
        b.set(c + dx, y + 1, MID + 4, stairs("spruce", "south"))
    # Bay to look at the castle from.
    b.set(c - 1, y + 1, MID - 4, "barrel[facing=up]")
    b.set(c - 1, y + 2, MID - 4, "potted_oxeye_daisy")
    b.set(c + 1, y + 1, MID - 4, "barrel[facing=south]")
    b.candles(c + 1, y + 2, MID - 4, 3)


def roof(b, c, y):
    """Over the road along x, and at y the eaves. A gable to each side of the river stands over each bay."""
    b.gable((c - 3, c + 3), (MID - 3, MID + 3), y, "x", "deepslate_tile", "spruce_planks", barge="dark_oak")
    cross = Castle(1)
    cross.gable((c - 2, c + 2), (MID - 5, MID + 5), y, "z", "deepslate_tile", "spruce_planks", barge="dark_oak")
    for o in (-4, -3, -2, 2, 3, 4):
        main = y + 4 - abs(o)
        for dx in (-2, -1, 0, 1, 2):
            if main < y + 3 - abs(dx):
                b.drop(c + dx, main, MID + o)
                b.drop(c + dx, main - 1, MID + o)
    for (x, yy, z), block in sorted(cross.blocks.items()):
        if abs(z - MID) >= 2 and yy >= y + 4 - abs(z - MID):
            b.set(x, yy, z, block)
    for s, _ in SIDES:
        b.fill((c - 3, c + 3), y, MID + 3 * s, log(POST, "x"))
        b.fill((c - 2, c + 2), y, MID + 5 * s, log(POST, "x"))
        b.banner(c, y + 1, MID + 6 * s, "south" if s > 0 else "north")
    for dx in (-3, 3):
        b.fill(c + dx, y, (MID - 3, MID + 3), log(POST, "z"))
        b.banner(c + dx + (1 if dx > 0 else -1), y + 1, MID, "east" if dx > 0 else "west")
    b.set(c, y + 4, MID, "deepslate_tiles")
    b.set(c, y + 5, MID, "deepslate_tile_wall")
    b.set(c, y + 6, MID, "lightning_rod")
    b.lantern(c, y + 3, MID, 1)


def nook(b, c, gear):
    """A place to fish from, on piles of its own beside a pier, away from the castle. The rail is open there."""
    y = math.ceil(b.level(c))
    for dx in range(-2, 3):
        for o in range(4, 8):
            b.set(c + dx, y, MID + o, log(POST, "x") if o == 7 else log(POST, "z") if abs(dx) == 2 else b.boards)
        b.set(c + dx, y - 1, MID + 7, log(BEAM, "x"))
        b.set(c + dx, y + 1, MID + 7, "spruce_fence")
    for dx in (-2, 2):
        b.pile(c + dx, MID + 7, y - 1)
        for o in (4, 5, 6):
            b.set(c + dx, y + 1, MID + o, "spruce_fence")
            b.set(c + dx, y - 1, MID + o, log(BEAM, "z"))
        b.brace(c + (1 if dx < 0 else -1), MID + 7, y - 2, y - 1, 1 if dx < 0 else -1)
    for dx in (-1, 0, 1):
        for up in range(math.floor(b.level(c + dx)) + 1, y + 2):
            b.drop(c + dx, up, MID + 3)
        b.set(c + dx, math.floor(b.level(c + dx)), MID + 3, b.boards)
        if b.level(c + dx) % 1:
            b.set(c + dx, math.ceil(b.level(c + dx)), MID + 3, slab("spruce"))
    # A seat, the catch, a bucket, and the gear. One post has the light for the evening.
    b.set(c - 1, y + 1, MID + 5, stairs("spruce", "north"))
    b.set(c + 1, y + 1, MID + 6, "barrel[facing=up]")
    b.fish(c + 1, y + 2, MID + 6, "cod", 7)
    b.set(c + 1, y + 1, MID + 5, "water_cauldron[level=3]")
    b.set(c + 2, y + 1, MID + 7, log(POST))
    b.fill(c + 2, (y + 2, y + 3), MID + 7, "spruce_fence")
    b.arm(c + 2, MID + 7, y + 3, -1, 0)
    if gear == "rack":
        b.rack([(c - 2, MID + o) for o in (3, 4, 5, 6, 7)], y + 1, "east")
    elif gear == "pole":
        b.pole(c - 1, y + 1, MID + 6, (0, 1))
    else:
        b.angler(c, y + 1, MID + 6, (0, 1))
    # The other side of the road has the flag.
    post(b, c, -1, "flag")


def porter(b, p):
    """Goods that wait to be carried on, against the rail towards the castle, and room to walk past."""
    c = p + 1
    y = {dx: math.floor(b.level(c + dx)) + (2 if b.level(c + dx) % 1 else 1) for dx in range(-3, 4)}
    stack = [(-1, 0, "barrel[facing=up]"), (0, 0, "hay_block[axis=z]"), (0, 1, "barrel[facing=south]"), (1, 0, "white_wool"), (2, 0, "barrel[facing=south]")]
    for dx, up, block in stack:
        if b.level(c + dx) % 1:
            b.set(c + dx, y[dx] - 1, MID - 2, "spruce_planks")
        b.set(c + dx, y[dx] + up, MID - 2, block)
    b.set(c + 1, y[1] + 1, MID - 2, "blue_carpet")
    post(b, c - 2, -1, "lantern")
    post(b, c, 1, "flag")


def keepsakes(b):
    """Lights and flowers that people have put on the posts of the rail, on some and not on others."""
    climbs = [x for x in range(b.near, b.far + 1) if max(b.level(x - 1), b.level(x + 1)) > b.level(x)]
    things = {(0, 1): "lantern", (1, -1): "potted_cornflower", (2, 1): "potted_oxeye_daisy", (-1, -1): "lantern", (-2, 1): "potted_dandelion"}
    for (i, s), block in things.items():
        if len(climbs) < 5 and block != "lantern":
            continue
        x, z = climbs[i], MID + 3 * s
        if b.blocks.get((x, b.top(x), z)) == log(POST):
            b.put(x, b.top(x) + 1, z, block)


def heads(b):
    """Stone at both ends, in the castle's manner: flags to the land, and lanterns to the river."""
    for outer, inner in ((b.near - 6, b.near - 1), (b.far + 6, b.far + 1)):
        for s, _ in SIDES:
            z = MID + 3 * s
            pillar(b, inner, z, 1, 1)
            b.fill(outer, (1, 2), z, "stone_bricks")
            b.set(outer, 3, z, WHITE)
            b.fill(outer, (4, 5), z, "spruce_fence")
            b.set(outer, 6, z, "%s_banner[rotation=%d]" % ("blue", 4 if outer < b.near else 12))


def landing(b):
    """Steps down from the lawn to boards along the bank, where rowing boats lie. Returns the ground that it wants."""
    n, wanted = b.near, {}
    for x in (n - 9, n - 8, n - 7):
        for o in range(3, 7):
            b.pave(x, 0, MID + o, False)
            wanted[x, MID + o] = 0
    for k in range(5):
        x = n - 6 + k
        for o in (4, 5, 6, 7):
            wanted[x, MID + o] = -k - 1
            b.fill(x, (-8, -k - 1), MID + o, b.stone)
        for o in (5, 6):
            b.set(x, -k, MID + o, stairs("cobblestone" if (k + o) % 3 == 0 else "stone_brick", "west"))
        for o in (4, 7):
            b.set(x, -k, MID + o, b.stone)
            b.set(x, -k + 1, MID + o, stairs("stone_brick", "west"))
    y = BOARDS
    for x in range(n - 1, n + 3):
        for o in range(4, 16):
            b.set(x, y, MID + o, log(POST, "z") if x == n + 2 else b.boards)
            wanted[x, MID + o] = WATER
        b.set(x, y, MID + 16, log(POST, "x"))
        wanted[x, MID + 16] = WATER
    for x in (n - 1, n + 2):
        for o, top in ((4, -4), (8, -4), (12, -3), (16, -4)):
            if x == n + 2 or o != 4:
                b.pile(x, MID + o, top if x == n + 2 else y - 1)
    b.set(n + 2, -2, MID + 12, "lantern")
    b.set(n + 2, -3, MID + 4, "lantern")
    # A rope drum and what came over the river last.
    b.drum(n, y + 1, MID + 15)
    b.set(n - 1, y + 1, MID + 11, "barrel[facing=up]")
    b.set(n - 1, y + 1, MID + 10, "barrel[facing=east]")
    b.set(n - 1, y + 2, MID + 11, "potted_cornflower")
    b.prop(n + 4.1, FREE, MID + 7.2, 4, "spruce_boat")
    b.prop(n + 4.4, FREE, MID + 13.6, -14, "dark_oak_boat")
    return wanted


def seat(b, x, z, y):
    """A bench beside the way."""
    for c in ((x + dx, z + dz) for dx in (0, 1, 2) for dz in (-1, 0, 1)):
        if c in b.land and (c[0], y - 1, c[1]) not in b.blocks:
            b.ground[c] = y - 1
            b.put(c[0], y, c[1], AIR)
    for dx in (0, 1):
        b.set(x + dx, y - 1, z, "grass_block")
        b.set(x + dx, y, z, stairs("spruce", "north"))
    b.set(x + 2, y - 1, z, "grass_block")
    b.set(x + 2, y, z, "barrel[facing=up]")
    b.set(x + 2, y + 1, z, "potted_dandelion")


def pictures(b, c, piers, gear):
    near, far, top = b.near, b.far, b.level(c)
    b.shot(1, "from_the_river", (near + 0.62 * b.length, 8.5, MID + 34), (near + 0.36 * b.length, 1.5, 18), 72, 7)
    b.shot(2, "approach", (near - 17, 3.4, MID + 3.4), (near + 12, 1.9, MID - 0.6), 70, 4)
    b.shot(3, "walking_across", (near + 7.5, b.level(near + 7) + 2.62, MID - 1.3), (near + 17.5, b.level(near + 7) + 2.2, MID + 1.7), 76)
    b.shot("3b", "walking_back", (far - 6.5, b.level(far - 7) + 2.62, MID + 1.6), (far - 16.5, b.level(far - 7) + 2.5, MID - 1.4), 76)
    b.shot(4, "the_house", (c - 8.5, top + 4.6, MID + 10.5), (c + 0.5, top + 2.9, MID + 0.5), 66)
    b.shot(5, "in_the_house", (c + 3.2, top + 2.75, MID + 2.2), (c - 3.2, top + 2.5, MID - 4.5), 86)
    b.shot(6, "looking_back", (far + 15, 6.8, MID + 10), (near + 12, 3.5, 15), 68, 6)
    if len(piers) > 2:
        p = piers[0] + 1
        y = math.ceil(b.level(p)) + 1
        if gear == "pole":
            b.shot(7, "fishing_place", (p - 3.4, y + 2.4, MID + 1.6), (p + 0.2, y + 0.9, MID + 7.6), 74)
            b.shot("7b", "rods_from_the_side", (p + 8, y + 0.8, MID + 13.5), (p - 0.4, y - 1.6, MID + 8), 70)
        else:
            b.shot(7, "fishing_place", (p + 1.9, y + 2.2, MID + 0.9), (p - 0.7, y + 0.9, MID + 6.6), 74)
            b.shot("7b", "rods_from_the_side", (p + 5.6, y + 2.3, MID + 5.2), (p - 1.4, y + 0.7, MID + 5.9), 62)
        b.shot("7c", "rods_from_the_water", (p - 7.6, y - 0.6, MID + 12.2), (p + 0.4, y - 1.7, MID + 8), 66)
        b.shot("7d", "rods_and_catch", (p + 0.4, y + 2.1, MID + 4.6), (p + 1.5, y + 1.0, MID + 6.5), 60)
    b.shot(8, "landing", (near + 11, 0.5, MID + 22), (near - 1, -3.4, MID + 7), 70, 4)
    b.shot(9, "by_boat", (c + 17, WATER + 3.2, MID + 17), (c - 4, 1.2, MID), 74)


# ---- The dock ----

class Dock(Living):
    LONG = 28

    def __init__(self, land):
        Castle.__init__(self, 11)
        self.name, self.land, self.pier, self.half = "dock", land, 3, 3
        self.shots, self.clear, self.ground, self.lamps = [], [], {}, set()
        first = [next(x for x in range(16, 140) if land[x, z][1]) for z in range(MID - 3, MID + 4)]
        self.near, self.rise, self.count, self.span, self.length = min(first), 0, 1, self.LONG, self.LONG
        self.far = self.near + self.LONG - 1
        self.river = (min(first), 149)
        self.begin()

    def boats(self):
        print("dock: %d blocks out into the river" % self.LONG)

    def deck(self, xs, os, along="x"):
        """Boards with a stout edge."""
        for x in range(xs[0], xs[1] + 1):
            for o in range(os[0], os[1] + 1):
                self.set(x, BOARDS, MID + o, self.boards)
        return xs, os

    def edge(self, cells):
        for x, z in cells:
            out = [(dx, dz) for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (x + dx, z + dz) not in cells and (self.land.get((x + dx, z + dz), (0, True))[1])]
            if out:
                self.set(x, BOARDS, z, log(POST, "z" if out[0][0] else "x"))


def dock(land, gear=GEAR):
    b = Dock(land)
    n, e, y = b.near, b.far, BOARDS
    wanted = steps(b)
    b.deck((n, e), (-2, 2))
    b.deck((n, n + 9), (-9, 9))
    b.deck((e - 6, e), (-5, 6))
    b.deck((n + 14, n + 15), (3, 10))
    cells = {(x, z) for (x, yy, z), block in b.blocks.items() if yy == BOARDS and x >= n}
    b.edge(cells)
    for x, z in cells:
        if x < n + 10:
            wanted[x, z] = WATER
    # Piles where the boards need them. Their heads are not all as high as each other.
    for x, o, top in ((n + 5, 9, -4), (n + 9, 9, -3), (n + 9, -9, -4), (n + 1, 9, -4), (n + 1, -9, -5), (n + 5, -9, -5), (n + 9, 3, -4), (n + 9, -4, -5), (n + 12, -2, -3),
                      (n + 12, 2, -5), (n + 17, 2, -4), (n + 17, -2, -5), (n + 14, 10, -4), (n + 15, 10, -3), (n + 14, 6, -5), (n + 15, 6, -4), (e - 6, -5, -4), (e - 6, 6, -4),
                      (e - 3, 6, -3), (e, 6, -4), (e, -5, -4), (e - 3, -5, -5), (e, 1, -5), (e, -2, -5)):
        b.pile(x, MID + o, top)
    net_shed(b, n + 2)
    fish_stall(b, n + 2)
    hoist(b, n + 8)
    pier_life(b)
    pier_end(b, gear)
    b.near_way()
    b.level_ground({c: h for c, h in wanted.items() if c in land}, 5)
    for (x, z), h in wanted.items():
        for up in range(h + 1, 3):
            b.put(x, up, z, AIR)
    b.beds([(n - 9, MID - 5), (n - 10, MID + 5), (n - 5, MID + 6), (n - 4, MID - 6)])
    b.bank((MID - 14, MID + 30), [(n + 5, MID, 11)], 0.47)
    b.goals += [("the end of the pier", e - 1, MID), ("the jetty", n + 14, MID + 8), ("the net shed", n + 5, MID - 6), ("the quay", n + 8, MID + 5)]
    b.shot(1, "from_the_river", (n + 38, 5.5, MID + 27), (n + 9, 0.5, MID - 5), 70, 0)
    b.shot(2, "walking_onto_it", (n - 6.2, 2.62, MID + 0.9), (n + 12, -5.2, MID + 0.7), 80, 4)
    b.shot(3, "the_end", (e - 9.5, y + 2.7, MID + 0.2), (e, y + 1.9, MID + 0.5), 78)
    b.shot("3b", "rods_from_the_side", (e + 0.6, y + 2.3, MID + 1.4), (e - 1.7, y + 0.8, MID - 4.6), 72)
    b.shot("3c", "rods_from_the_water", (e + 6, y + 2.8, MID - 0.8), (e - 1.5, y + 1.6, MID - 4), 60)
    b.shot("3d", "rods_and_catch", (e - 4.4, y + 3.3, MID - 2.3), (e - 2.9, y + 2.1, MID - 4.8), 66)
    b.shot(4, "quay", (n + 17, 0.8, MID + 14), (n + 2, -3.6, MID - 1), 72)
    b.shot("4b", "fish_stall", (n + 3.7, y + 2.6, MID + 2.4), (n + 3.5, y + 1.6, MID + 5.5), 70)
    b.shot(5, "looking_back", (e + 5, 0.4, MID - 9), (n - 4, 2.5, MID - 3), 74)
    b.shot(6, "jetty", (n + 21.5, -1.2, MID + 12.5), (n + 11, -4.8, MID + 4), 70)
    return b


def steps(b):
    """From the lawn down to the water, between walls like the castle's."""
    n, wanted = b.near, {}
    for x in range(n - 7, n):
        k = x - (n - 5)
        for o in range(-3, 4):
            h = min(0, -k - 1) if k >= 0 else 0
            wanted[x, MID + o] = h
            b.fill(x, (-8, h), MID + o, b.stone)
            if abs(o) == 3:
                if k >= 0:
                    b.set(x, h + 1, MID + o, b.stone)
                    b.set(x, h + 2, MID + o, stairs("stone_brick", "west"))
                elif x > n - 7:
                    b.set(x, 1, MID + o, "stone_brick_wall")
            elif k >= 0:
                b.set(x, -k, MID + o, stairs("stone_brick" if (x + o) % 4 else "cobblestone", "west"))
            else:
                b.set(x, 0, MID + o, b.paving)
    for s, _ in SIDES:
        z = MID + 3 * s
        b.fill(n - 7, (1, 2), z, "stone_bricks")
        b.set(n - 7, 3, z, WHITE)
        b.fill(n - 7, (4, 5), z, "spruce_fence")
        b.set(n - 7, 6, z, "blue_banner[rotation=4]")
        b.fill(n, (-9, -3), z, "stone_bricks")
        b.set(n, -2, z, WHITE)
        b.set(n, -1, z, "lantern")
    return wanted


def net_shed(b, x0):
    """A shed under slate, open to the quay: boats and gear are mended there, and goods kept dry."""
    y, x1, z0, z1 = BOARDS + 1, x0 + 6, MID - 9, MID - 5
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            post = x in (x0, x1) and z in (z0, z1) or z in (z0, z1) and x == x0 + 3 and z == z0
            wall = z == z0 or x == x0
            for up in range(3):
                if post:
                    b.set(x, y + up, z, log(POST))
                elif wall:
                    b.set(x, y + up, z, "spruce_planks" if up < 2 or x == x0 else "spruce_fence")
    b.gable((x0, x1), (z0, z1), y + 3, "x", "deepslate_tile", "spruce_planks", barge="dark_oak")
    for z in (z0, z1):
        b.fill((x0, x1), y + 3, z, log(POST, "x"))
    b.fill(x1, y + 3, (z0, z1), log(POST, "z"))
    b.lantern(x0 + 3, y + 5, MID - 7, 1)
    b.banner(x1 + 1, y + 4, MID - 7, "east")
    # A bench for the work, and what is stored.
    b.set(x0 + 1, y, z0 + 1, "barrel[facing=up]")
    b.set(x0 + 1, y + 1, z0 + 1, "barrel[facing=south]")
    b.set(x0 + 1, y, z0 + 2, "barrel[facing=east]")
    b.set(x0 + 2, y, z0 + 1, "loom[facing=south]")
    b.set(x0 + 3, y, z0 + 1, "crafting_table")
    b.set(x0 + 5, y, z0 + 1, "hay_block[axis=z]")
    b.set(x0 + 5, y + 1, z0 + 1, "white_carpet")
    # A rail to the river.
    b.set(x1, y, z0 + 1, "spruce_fence")
    b.set(x1, y, z0 + 2, "spruce_fence")
    b.box((x0 + 1, x0 + 2), z1 + 1, y, 1)


def fish_stall(b, x0):
    """The catch of the day, under a cloth in the castle's colours."""
    y, z0, z1 = BOARDS + 1, MID + 5, MID + 8
    for x in (x0 - 1, x0 + 3):
        b.fill(x, (y, y + 2), z1, "spruce_fence")
        b.fill(x, (y, y + 1), z0, "spruce_fence")
    for i, x in enumerate(range(x0 - 1, x0 + 4)):
        cloth = "blue_wool" if i % 2 == 0 else "white_wool"
        for z in range(z0 + 1, z1 + 1):
            b.set(x, y + 3, z, cloth)
        b.set(x, y + 2, z0, cloth)
    b.set(x0, y, z0, "barrel[facing=up]")
    b.set(x0 + 1, y, z0, slab("spruce", "top"))
    b.set(x0 + 2, y, z0, "barrel[facing=up]")
    b.fish(x0, y + 1, z0, "cod", 7)
    b.fish(x0 + 2, y + 1, z0, "salmon")
    b.set(x0, y, z1, "water_cauldron[level=3]")
    b.set(x0 + 2, y, z1, "barrel[facing=north]")


def hoist(b, x):
    """A crane for goods, over the boat that brings them."""
    y, z = BOARDS + 1, MID + 8
    b.fill(x, (y, y + 4), z, log(POST))
    for o in range(7, 13):
        b.set(x, y + 5, MID + o, log(POST, "z"))
    b.set(x, y + 4, MID + 9, stairs("spruce", "north", "top"))
    b.set(x, y + 4, MID + 7, stairs("spruce", "south", "top"))
    b.fill(x, (y + 3, y + 4), MID + 12, "chain[axis=y]")
    b.set(x, y + 2, MID + 12, "barrel[facing=up]")
    b.skiff(x - 4, MID + 12)
    b.drum(x - 1, y, MID + 7, "z")
    b.set(x + 1, y, MID + 6, "barrel[facing=up]")
    b.set(x + 1, y, MID + 5, "hay_block[axis=x]")


def pier_life(b):
    """Along the pier: two lamps, boats at the jetty, and a flag on a pole in the water."""
    n, y = b.near, BOARDS + 1
    for x, s in ((n + 12, -1), (n + 17, 1)):
        z = MID + 2 * s
        b.set(x, y, z, log(POST))
        b.fill(x, (y + 1, y + 3), z, "spruce_fence")
        b.arm(x, z, y + 3, 0, -s)
    b.set(n + 15, -2, MID + 10, "lantern")
    b.pile(n + 18, MID + 8, -3)
    b.fill(n + 18, (-2, 0), MID + 8, "spruce_fence")
    b.set(n + 18, 1, MID + 8, "white_banner[rotation=2]")
    b.prop(n + 12.4, FREE, MID + 6.2, 3, "spruce_boat")
    b.prop(n + 17.2, FREE, MID + 5.4, -172, "oak_boat")
    b.set(n + 14, y, MID + 9, "barrel[facing=up]")


def pier_end(b, gear):
    """A wide end: the mast with its lanterns, the bell that calls the ferry, and a place to fish."""
    e, y = b.far, BOARDS + 1
    # The mast stands on stone, as it is the tallest thing here.
    b.fill((e - 3, e - 2), (y, y), (MID, MID), "stone_bricks")
    b.set(e - 2, y, MID, "chiseled_stone_bricks")
    b.set(e - 3, y, MID, stairs("stone_brick", "east"))
    b.set(e - 1, y, MID, stairs("stone_brick", "west"))
    b.set(e - 2, y, MID - 1, stairs("stone_brick", "south"))
    b.set(e - 2, y, MID + 1, stairs("stone_brick", "north"))
    b.fill(e - 2, (y + 1, y + 5), MID, log(POST))
    b.fill(e - 2, y + 5, (MID - 2, MID + 2), log(POST, "z"))
    b.lantern(e - 2, y + 5, MID - 2, 1)
    b.lantern(e - 2, y + 5, MID + 2, 1)
    b.fill(e - 2, (y + 6, y + 7), MID, "spruce_fence")
    b.set(e - 2, y + 8, MID, "blue_banner[rotation=4]")
    # The bell, towards the river.
    for o in (3, 5):
        b.fill(e, (y, y + 2), MID + o, "spruce_fence")
    b.fill(e, y + 3, (MID + 3, MID + 5), log(POST, "z"))
    b.set(e, y + 2, MID + 4, "bell[attachment=ceiling,facing=east]")
    # Where one fishes.
    b.set(e - 2, y, MID - 4, stairs("spruce", "west"))
    b.set(e - 2, y, MID - 3, stairs("spruce", "west"))
    b.set(e - 4, y, MID - 5, "barrel[facing=up]")
    b.fish(e - 4, y + 1, MID - 5, "salmon", 7)
    b.set(e - 5, y, MID - 5, "water_cauldron[level=2]")
    # A short rail from the head of the corner pile, and the gear.
    b.fill(e, y, (MID - 4, MID - 2), "spruce_fence")
    if gear == "rack":
        b.rack([(e - i, MID - 5) for i in (3, 2, 1, 0)], y, "south")
    elif gear == "pole":
        b.pole(e - 1, y, MID - 3, (1, 0))
    else:
        b.angler(e - 1, y, MID - 3, (1, 0))
    # Goods for the other bank.
    b.set(e - 5, y, MID + 5, "barrel[facing=up]")
    b.set(e - 5, y, MID + 6, "barrel[facing=west]")
    b.set(e - 4, y, MID + 5, "hay_block[axis=z]")
    b.set(e - 5, y + 1, MID + 5, "potted_cornflower")
    b.drum(e - 3, y, MID + 5, "z")
    b.prop(e - 2.0, FREE, MID + 8.2, 96, "spruce_boat")


def option(gear):
    """D with one kind of fishing gear, and only the pictures of that."""
    def build(land):
        b = living(land, gear, gear)
        b.shots = [shot for shot in b.shots if "_7" in shot[0]]
        return b
    return build


DESIGNS = {"d": living, "dock": dock, **{gear: option(gear) for gear in GEARS}}
