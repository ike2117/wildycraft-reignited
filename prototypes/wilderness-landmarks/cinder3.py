"""Third round: watchtower WA, the Cinder Keep, tidied. Same tower, same rooms and stairs, and nothing that WA was not already made of.

What changes is where the materials are. Slate marks the edges, brown brick fills the walls, and embers show only where the corner broke.
"""
from generate import AIR, FI, WAYS, log, stairs
from towers import keep

DECK = 14


def tidied(name, assets=None):
    b = keep(name)
    b.shots = [("wa3" + s[0][2:],) + s[1:] for s in b.shots if not s[0].startswith("wa_4")]
    old = dict(b.blocks)
    was = lambda x, y, z: old.get((x, y, z), AIR)
    walls(b, old, was)
    corners(b, was)
    crown(b, old, was)
    wound(b, was)
    b.shot("wa3_4_back", (-17, 14, -17), (0, 10, 0), 60)
    b.shot("wa3_6_west", (-20, 9, 12), (-0.5, 10, 0), 58)
    return b


def walls(b, old, was):
    """Plain brown brick. The dark, purplish blackstone goes, and so do embers far from the break."""
    for (x, y, z), kind in old.items():
        if kind in ("polished_blackstone_bricks", "blackstone", "polished_blackstone") and y > 0:
            b.set(x, y, z, FI + "bricks" if b.noise(x, y, z, 2) < 0.6 else "cracked_forinthry_bricks")
        elif kind.startswith("polished_blackstone_brick_stairs"):
            b.set(x, y, z, FI + "brick" + kind[kind.index("_stairs"):])
        elif kind == "smouldering_forinthry_bricks" and max(abs(x), abs(z)) <= 5 and not open_air(was, x, y, z):
            b.set(x, y, z, FI + "bricks")


def open_air(was, x, y, z):
    """Whether a wall stone lies at the break: next to a gap in its own wall."""
    beside = ((0, 1, 0), (0, 0, 1), (0, 0, -1)) if abs(x) == 4 else ((0, 1, 0), (1, 0, 0), (-1, 0, 0))
    return any(was(x + dx, y + dy, z + dz) == AIR for dx, dy, dz in beside)


def corners(b, was):
    """Slate binds the corners, one long stone and one short in turn, up to the brackets."""
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(5, DECK - 1):
                if was(4 * sx, y, 4 * sz) == AIR or y == 7:
                    continue
                b.set(4 * sx, y, 4 * sz, b.slate())
                for x, z in ((3 * sx, 4 * sz), (4 * sx, 3 * sz)):
                    if y % 2 and "bricks" in was(x, y, z) and not open_air(was, x, y, z):
                        b.set(x, y, z, b.slate())


def crown(b, old, was):
    """An even parapet with slate on its merlons, and one whole roof that is burnt only on the side of the break."""
    for (x, y, z), kind in old.items():
        edge = max(abs(x), abs(z))
        if kind == "iron_bars" and z == -5 and y >= DECK:
            b.dig(x, y, z)
        elif edge == 5 and y == DECK - 1 and "_stairs" in kind:
            # A line of slate brackets sets the crown off from the walls.
            b.set(x, y, z, "deepslate_brick" + kind[kind.index("_stairs"):])
        elif edge == 5 and y == DECK + 2 and kind != AIR and "slab" not in kind and max(abs(x), abs(z)) != min(abs(x), abs(z)):
            b.set(x, DECK + 3, z, "deepslate_brick_slab")
        elif edge == 5 and y == DECK + 1 and was(x, y + 1, z) in (AIR, "iron_bars"):
            b.set(x, DECK + 2, z, FI + "brick_slab")
        elif y >= DECK + 4 and "_stairs" in kind:
            burnt = x + z > -3 and b.noise(x, y, z, 2) > 0.35
            b.set(x, y, z, ("charred" if burnt else "deepslate_tile") + kind[kind.index("_stairs"):])


def wound(b, was):
    """The ends of the floor beams stick out of the break, burnt through, and embers lie along its lip."""
    for x, y, z, axis in ((3, 6, 1, "x"), (4, DECK - 1, 0, "x"), (2, DECK - 1, 2, "x")):
        if b.has(x - 1, y, z) and not b.has(x, y, z):
            b.set(x, y, z, log(axis))


TIDIED = {"wa3": tidied}
