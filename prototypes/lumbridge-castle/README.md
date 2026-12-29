# Lumbridge Castle prototypes

Candidate looks for Lumbridge Castle, the safe landmark on the Lum in `misthalin_plains`. The owner has not picked one yet. Nothing here
is compiled, tested or shipped: it lies outside every Gradle source set. There is no worldgen or loot. Minecraft 26.1.2 (NeoForge) only,
with blocks that 1.20.1 has as well. The designs are our own, with nothing copied from RuneScape's castle.

| | Design | Method in `generate.py` |
| --- | --- | --- |
| A | Lumford Gatehouse: grey castle with white bands, slate spires, a deep gate and a four-turret keep with a great hall | `gatehouse_keep` |
| B | Willowbank Manor: timbered manor with red tiled roofs, a garden court, a chapel, a belltower and a boathouse | `manor` |
| C | Misthalin Watch: a court below a terrace, and a great eight-sided tower with a copper roof on a dark foot in the river | `citadel` |

Each has an Oak Prayer Altar, two furnaces, an anvil, a crafting table and two chests. The round of paving between four lamps in each
court is where the Chronicle would set players down. There are no beds, and no bridge.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/lumbridge-castle/shoot.py        # all 18 pictures, about two minutes
python3 prototypes/lumbridge-castle/shoot.py a b4   # all of A, and the fourth of B
python3 prototypes/lumbridge-castle/shoot.py scout  # lists level banks of the Lum, for SITE and FLOOR in castle.py
```

The pictures go to `build/look-test/lumbridge-castle/`, and the lists of blocks to `builds/` in there.

- `castle.py` has the materials, walls, towers and roofs that the designs share. It stops at a block id that 26.1.2, 1.20.1 or the mod
  does not have, and drops blocks that touch nothing. The designs have their river in the east, and it turns them to the north, where the
  river is at the site. Another site may need another turn.
- `code/LumbridgeCastlePreview.java` puts a list on the real bank of the Lum in the QA world, takes the pictures and puts the land back.
  It levels the ground, softens cliffs beside the build, and takes away trees on the site and before the cameras.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and does not start if one of them has changes. If it is killed, restore those three with
  `git checkout` and delete `LumbridgeCastlePreview.java` from the QA source set.
