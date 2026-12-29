# Chaos temple prototypes

Candidate looks for the Wilderness's "Chaos temple ruins". The owner picked A and asked for more atmosphere inside, so A1 and A2 are
two interiors for it, in A's own shell. The one with A1 was built, with the altar one block lower: see `tools/gielinor/chaos_temple.py`. Nothing here is compiled, tested or shipped: it
lies outside every Gradle source set. There is no worldgen, loot or spawning. Minecraft 26.1.2 (NeoForge) only.

| | Design | Method in `generate.py` |
| --- | --- | --- |
| A | Ashen Nave: ruined chapel with a gable, burnt rafters and a smouldering reredos | `nave` |
| A1 | A with its raised altar, by candles and two smoking hearths in the steps | `vigil` |
| A2 | A with the altar in a sunken pit before the back wall, by soul fire, under a chained weeping stone | `rite` |
| B | Sunken Sanctum: eight-sided shrine under a fallen dome, with the altar in a pit and a crypt behind it | `sanctum` |
| C | Cinder Bastion Shrine: walled court with a blown-open tower and a red-roofed altar pavilion | `bastion` |

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/chaos-temple/shoot.py        # A, B and C, about a minute
python3 prototypes/chaos-temple/shoot.py a1 a2  # only these
python3 prototypes/chaos-temple/shoot.py scout  # lists calm places in the Wilderness, for SITE in generate.py
```

The pictures go to `build/look-test/chaos-temple/` (A1 and A2 to `atmosphere/` in there), and the lists of blocks to `builds/` in there.

- `generate.py` writes each build as a list of blocks and cameras. It stops at a block id that neither the game nor the mod has, and
  drops blocks that touch nothing.
- `code/ChaosTemplePreview.java` puts a list on the real ground of the QA world, takes the pictures and puts the land back. It
  levels the ground around the build a little, as `beard_thin` would, and takes away trees and skeletons of the terrain that reach into the site.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and does not start if one of them has changes. If it is killed, restore those three with
  `git checkout` and delete `ChaosTemplePreview.java` from the QA source set.
