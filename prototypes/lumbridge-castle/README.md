# Lumbridge Castle prototypes

Candidate looks for Lumbridge Castle, the safe landmark on the Lum in `misthalin_plains`. The owner chose A with the chapel
of B, which is D. Nothing here
is compiled, tested or shipped: it lies outside every Gradle source set. There is no worldgen or loot. Minecraft 26.1.2 (NeoForge) only,
with blocks that 1.20.1 has as well. The designs are our own, with nothing copied from RuneScape's castle.

| | Design | Method in `generate.py` |
| --- | --- | --- |
| A | Lumford Gatehouse: grey castle with white bands, slate spires, a deep gate and a four-turret keep with a great hall | `gatehouse_keep` |
| B | Willowbank Manor: timbered manor with red tiled roofs, a garden court, a chapel, a belltower and a boathouse | `manor` |
| C | Misthalin Watch: a court below a terrace, and a great eight-sided tower with a copper roof on a dark foot in the river | `citadel` |
| D | Lumford Gatehouse with the chapel of Willowbank Manor against its south wall. `ds` is the same with a slate roof on the chapel | `gatehouse_keep(roof)`, `d_chapel` |

Each has an Oak Prayer Altar, two furnaces, an anvil, a crafting table and two chests. The round of paving between four lamps in each
court is where the Chronicle would set players down. There are no beds, and no bridge.

## D in numbers

Gate to quay (x) 50 blocks, -22 to 27. Side to side (z) 45, -19 to 25. Bushes reach one or two blocks further. The highest lightning rod is
29 above the ground block and the posts of the landing end 9 below it, so 39 in all. Before the turn to the river, that is.

For templates of at most 48 blocks, only x is too long. Split it between x 2 and x 3, where the court meets the keep: 25 by 45 and 25 by 45.
Or make the landing two blocks narrower (x 23 to 25), and the whole castle fits one template of 48 by 45 by 39, with the bushes left out.

The altar stands in the chapel, and a high seat took its place in the hall. The chapel uses the castle's wall as its north side. It is two
blocks longer than B's, so that its door misses the keep's turret, and the smithy moved two blocks to the west to make room for the path.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/lumbridge-castle/shoot.py        # all 30 pictures, about three minutes
python3 prototypes/lumbridge-castle/shoot.py a b4   # all of A, and the fourth of B
python3 prototypes/lumbridge-castle/shoot.py scout  # lists level banks of the Lum, for SITE and FLOOR in castle.py
```

The pictures go to `build/look-test/lumbridge-castle/`, and the lists of blocks to `builds/` in there.

- `castle.py` has the materials, walls, towers and roofs that the designs share. It stops at a block id that 26.1.2, 1.20.1 or the mod
  does not have, and drops blocks that touch nothing. The designs have their river in the east, and it turns them to the north, where the
  river is at the site. Another site may need another turn.
- `code/LumbridgeCastlePreview.java` puts a list on the real bank of the Lum in the QA world, takes the pictures and puts the land back.
  It levels the ground, softens cliffs beside the build, and takes away trees on the site and before the cameras.
- For D it also makes slopes of one block a step around the castle and closes holes in the bank. A, B and C keep the ground they were
  shown on.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and does not start if one of them has changes. If it is killed, restore those three with
  `git checkout` and delete `LumbridgeCastlePreview.java` from the QA source set.
