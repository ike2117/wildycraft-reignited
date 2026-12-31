"""The fifth round: the look of od5, built only from blocks that are each complete alone.

Every picture here fills one face of 16x16 pixels and closes inside it, so a block looks the same alone, in a wall or in the obelisk.
"""
import blockwork
from blockwork import FRAMES, HALO, STONE, VIOLET, Maker, box, glass, grain, near, pulse, state
from generate import FI, Build, stairs
from pillars import ground
from sculpt import ID, save

SIDES = ("east", "west", "south", "north", "up", "down")
WALLS = SIDES[:4]
CUBE = ((0, 0, 0), (16, 16, 16))
# The left halves of signs of 10x10 pixels.
EYE = "....# ...## ..##. .##.. ##..# ##..# .##.. ..##. ...## ....#".split()
TRIDENT = "#...# #...# #...# ##..# .##.# ..### ....# ....# ....# ..###".split()
# For floors: the three points of the trident on each of its four sides.
STAR = "#...# .#..# ..#.# ...## ####.".split()
STAR += STAR[::-1]


def ink(rows, u, v):
    u, v = u - 3, v - 3
    return 0 <= u < 10 and 0 <= v < 10 and rows[v][min(u, 9 - u)] == "#"


def bevel(u, v, tone=4):
    """A dressed stone: light on the upper and left edges, dark on the others. It closes on every side, so walls of it have joints."""
    if u == 15 or v == 15:
        return STONE[tone - 3]
    return STONE[tone + 1 if u == 0 or v == 0 else grain(u, v + 50, tone)]


def rune(sign, flat=False):
    """A framed panel, as chiseled Forinthry stone has it, with one whole sign that shines. flat: for floors, where the light has no upper side."""
    test = lambda u, v: ink(sign, u, v)

    def stone(u, v, t):
        if test(u, v):
            return VIOLET[2]
        if not (2 <= u <= 13 and 2 <= v <= 13):
            return bevel(u, v)
        if near(test, u, v):
            return STONE[0] if test(u, v + 1) and not flat else HALO
        return STONE[0 if u == 2 or v == 2 else 3 if u == 13 or v == 13 else 1]

    def light(u, v, t):
        if flat:
            away = max(abs(u - 7.5), abs(v - 7.5))
            return pulse(4 - away * 0.3, away, t) if test(u, v) else None
        return pulse(4 if not test(u, v - 1) else 3.4 if test(u, v + 1) else 2.4, 15 - v, t) if test(u, v) else None
    return stone, light


def inlay():
    """A floor tile: a closed square of light with a small diamond in it. It is the same from all four sides."""
    def level(u, v):
        a, b = abs(u - 7.5), abs(v - 7.5)
        if max(a, b) == 5.5:
            return 3
        return 3.8 if a + b in (2, 3) else None
    lit = lambda u, v: level(u, v) is not None

    def stone(u, v, t):
        return VIOLET[1] if lit(u, v) else STONE[0] if lit(u, v + 1) else HALO if near(lit, u, v) else bevel(u, v, 3)
    return stone, lambda u, v, t: pulse(level(u, v), max(abs(u - 7.5), abs(v - 7.5)), t) if lit(u, v) else None


class Blocks(Maker):
    def __init__(self, name, assets, floors=False):
        """floors: the runestones have faces without a direction above and below."""
        super().__init__(name, assets)
        self.floors = floors

    def block(self, name, light, kind, elements):
        textures = {"particle": ID + "forinthry_stone"}
        for e in elements:
            for face in e["faces"].values():
                key = next((k for k, v in textures.items() if v == face["texture"] and k != "particle"), "t%d" % len(textures))
                textures[key], face["texture"] = face["texture"], "#" + key
        block = "landmark_%s_%s" % (self.name, name)
        save(self.assets / "models/block/landmark" / (block[9:] + ".json"),
             {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": elements})
        save(self.assets / "blockstates" / (block + ".json"), {"variants": {"": {"model": ID + "landmark/" + block[9:]}}})
        with open(self.assets / "landmark_blocks.txt", "a") as out:
            out.write("%s 1 %d %s\n" % (block, light, kind))
        return block

    def cube(self, name, picture, light, ends=None):
        stone, shine = (dict.fromkeys(SIDES, t) for t in (self.texture(name, picture[0]), self.texture(name + "_glow", picture[1], FRAMES)))
        if ends:
            stone.update(dict.fromkeys(SIDES[4:], self.texture(name + "_top", ends[0])))
            shine.update(dict.fromkeys(SIDES[4:], self.texture(name + "_top_glow", ends[1], FRAMES)))
        return self.block(name, light, "full", [box(*CUBE, stone), box(*CUBE, shine, light_emission=15)])

    def lantern(self):
        """A stone lantern: a foot, four posts, a roof and a cube of violet light between them."""
        def frame(u, v, t):
            if 3 <= v <= 12:
                return STONE[(5, 5, 3)[u] if u < 3 else (5, 3, 2)[u - 13] if u > 12 else 1]
            return STONE[1 if v in (2, 15) or u == 15 else 6 if v in (0, 13) or u == 0 else grain(u, v, 4)]

        def core(u, v, t):
            r = max(abs(u - 7.5), abs(v - 7.5))
            return None if r > 5 else VIOLET[2] if r > 4 else pulse(glass(u, v, r / 5 * 0.8), 15 - v, t)
        side, flat, shine = self.texture("lantern", frame), self.plate(), self.texture("lantern_core", core, FRAMES)
        plates = [box((0, a, 0), (16, a + 3, 16), {**dict.fromkeys(WALLS, side), "up": flat, "down": flat}) for a in (0, 13)]
        posts = [box((x, 3, z), (x + 2, 13, z + 2), dict.fromkeys(WALLS, side)) for x in (1, 13) for z in (1, 13)]
        return self.block("lantern", 14, "cut", plates + posts + [box((3, 3, 3), (13, 13, 13), dict.fromkeys(WALLS, shine), light_emission=15)])

    def plate(self):
        """The flat side of the lantern and the capstone: a dressed stone with a smaller one cut into it."""
        def paint(u, v, t):
            r = max(abs(u - 7.5), abs(v - 7.5))
            return bevel(u, v) if r > 5 else STONE[1 if u == 3 or v == 3 else 6 if u == 12 or v == 12 else grain(u, v, 3)]
        return self.texture("plate", paint)

    def capstone(self):
        """A stepped point for a post or a pillar."""
        steps = ((0, 6, 0), (6, 11, 3), (11, 16, 5))

        def side(u, v, t):
            low, high, w = next(s for s in steps if s[0] <= 15 - v < s[1])
            return STONE[2 if 15 - v == low or u == 15 - w else 6 if 15 - v == high - 1 or u == w else grain(u, v, 4)]

        def top(u, v, t):
            w = max(s[2] for s in steps if s[2] <= min(u, v, 15 - u, 15 - v))
            return STONE[6 if w in (u, v) else 2 if 15 - w in (u, v) else 5 if w == 5 else grain(u, v, 4)]
        side, top, plate = self.texture("capstone", side), self.texture("capstone_top", top), self.plate()
        return self.block("capstone", 0, "cut", [box((w, a, w), (16 - w, b, 16 - w), {**dict.fromkeys(WALLS, side), "up": top, **({} if a else {"down": plate})})
                                                 for a, b, w in steps])

    def all(self):
        eye, star = (rune(sign, True) if self.floors else None for sign in (EYE, STAR))
        return {"eye": self.cube("eye_runestone", rune(EYE), 7, eye), "trident": self.cube("trident_runestone", rune(TRIDENT), 7, star),
                "tile": self.cube("inlay_tile", inlay(), 5), "lantern": self.lantern(), "cap": self.capstone()}


def ring(b, x0, x1, z0, z1, y, kind, half="bottom"):
    """Stairs that lean on what is inside of them. The game turns their corners."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            side = "south" if z == z0 and x < x1 else "west" if x == x1 and z < z1 else "north" if z == z1 and x > x0 else "east" if x == x0 else None
            if side:
                b.set(x, y, z, stairs(kind, side, half))


def deck(b, own, edge=4):
    """od5's deck, with a ring of tiles. edge: how far its rim of bricks is from its middle."""
    for x in range(-edge, edge + 1):
        for z in range(-edge, edge + 1):
            far = max(abs(x), abs(z))
            b.set(x, 1, z, FI + "bricks" if far == edge else own["tile"] if far == 2 else own["eye"] if far == 0 else FI + "stone")
    for side, dx, dz in (("north", 0, 1), ("south", 0, -1), ("west", 1, 0), ("east", -1, 0)):
        out = edge + 1
        for along in range(2 - edge, edge - 1):
            b.set(dx * out + dz * along, 1, dz * out + dx * along, stairs("deepslate_brick", side))
        for along in (1 - edge, edge - 1):
            b.set(dx * out + dz * along, 1, dz * out + dx * along, "deepslate_brick_slab[type=bottom]")


def slim(b, own, x, z):
    """OD7. A post of whole blocks on a stepped foot of stairs."""
    ring(b, x - 1, x + 1, z - 1, z + 1, 2, "forinthry_stone")
    for y, block in enumerate((FI + "stone", own["trident"], own["eye"], "forinthry_pillar[axis=y]", own["lantern"], own["cap"]), 2):
        b.set(x, y, z, block)


def stout(b, own, x, z, y=2):
    """OD8 before it is joined: 2x2 blocks from x and z on, with the signs and the light at the heights where od5 has them."""
    for up, block in enumerate((FI + "bricks", own["trident"], own["eye"], "chiseled_forinthry_stone", own["lantern"], FI + "stone")):
        b.fill((x, x + 1), y + up, (z, z + 1), block)
    ring(b, x, x + 1, z, z + 1, y + 6, "forinthry_stone")


def joined(b, layers, x, z, y=2):
    """OD8 after: each of the same blocks shows its part of od5's pillar."""
    for up, layer in enumerate(layers):
        for turn, (dx, dz) in enumerate(((1, 1), (0, 1), (0, 0), (1, 0))):
            b.set(x + dx, y + up, z + dz, state(layer, turn))


def start(name):
    b = Build(name, 60)
    b.standalone = True
    return b


def obelisk(name, assets):
    b = start(name)
    own = Blocks(name, assets, True).all()
    # The feet leave a way of five blocks between them, all of the ring of tiles.
    deck(b, own, 5)
    for x in (-4, 4):
        for z in (-4, 4):
            slim(b, own, x, z)
    ground(b, 7)
    # The cameras of od5, but for the second, which stands further back for the wider deck.
    b.shot("od7_1_front", (7.6, 5.2, 14.2), (0.1, 4.7, 0), 62)
    b.shot("od7_2_pad", (0.9, 7.4, 10), (0.1, 2.2, -0.6), 74)
    b.shot("od7_3_distance", (26, 12, 49), (0.5, 8, 0), 50)
    b.shot("od7_4_back", (-13, 13, -14), (0, 4.2, 0), 62)
    b.clip("od7_clip", (6.5, 4.6, 11.5), (0, 4.6, -0.5), 72, 64 * 15 // 20)
    return b


def alone(name, assets):
    """Each new block by itself in front, and other things made of them behind."""
    b = start(name)
    own = Blocks(name, assets, True).all()
    b.fill((-7, 7), 0, (-4, 4), "deepslate_tiles")
    for x, block in zip(range(-4, 5, 2), ("eye", "trident", "tile", "lantern", "cap")):
        b.set(x, 1, 2, own[block])
    # The runestones as a floor.
    for x in range(-4, 5):
        b.set(x, 0, 4, own["eye" if x % 2 else "trident"])
    for x in range(-6, -2):
        for y in (1, 2, 3):
            b.set(x, y, -2, own["tile" if y == 2 else "eye" if x % 2 else "trident"])
    b.fill((-1, 1), 1, (-3, -2), own["tile"])
    b.set(0, 2, -2, own["lantern"])
    for x in (3, 4, 5):
        b.set(x, 1, -2, "forinthry_brick_wall")
    for x in (3, 5):
        b.set(x, 2, -2, own["lantern"])
        b.set(x, 3, -2, own["cap"])
    b.set(4, 2, -2, own["cap"])
    b.shot("od7_blocks", (0.8, 4.4, 8.6), (0.5, 1.3, 0), 62)
    return b


def whole(after):
    def make(name, assets):
        b = start(name)
        own, maker = Blocks(name, assets).all(), blockwork.Maker(name + "j", assets)
        if after:
            blockwork.deck(b, maker)
            layers = blockwork.lantern().layers(maker)
            maker.finish()
        else:
            deck(b, own)
        for x in (-4, 3):
            for z in (-4, 3):
                joined(b, layers, x, z) if after else stout(b, own, x, z)
        ground(b)
        tag = "assembled" if after else "unassembled"
        b.shot("od8_%d_%s" % (1 + after, tag), (7.6, 5.2, 14.2), (0.1, 4.7, 0), 62)
        b.shot("od8_%d_%s_pad" % (3 + after, tag), (0.9, 6.2, 7.6), (0.1, 2.2, -0.9), 74)
        return b
    return make


def pair(name, assets):
    """One pillar of od8 before and after, side by side."""
    b = start(name)
    own, maker = Blocks(name, assets).all(), blockwork.Maker(name + "j", assets)
    layers = blockwork.lantern().layers(maker)
    maker.finish()
    b.fill((-5, 5), 0, (-3, 3), "deepslate_tiles")
    stout(b, own, -3, -1, 1)
    joined(b, layers, 2, -1, 1)
    b.shot("od8_5_pillar_before_after", (2.6, 4.6, 9.5), (0.5, 3.6, 0), 60)
    return b


STANDALONE = {"od7": obelisk, "od7b": alone, "od8a": whole(False), "od8b": whole(True), "od8c": pair}
