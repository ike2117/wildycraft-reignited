# Chaos temple prototypes

Three candidate looks for the Wilderness's "Chaos temple ruins", to choose one from. Nothing here is compiled, tested or shipped: it
lies outside every Gradle source set. There is no worldgen, loot or spawning. Minecraft 26.1.2 (NeoForge) only.

| | Design | Method in `generate.py` |
| --- | --- | --- |
| A | Ashen Nave: ruined chapel with a gable, burnt rafters and a smouldering reredos | `nave` |
| B | Sunken Sanctum: eight-sided shrine under a fallen dome, with the altar in a pit and a crypt behind it | `sanctum` |
| C | Cinder Bastion Shrine: walled court with a blown-open tower and a red-roofed altar pavilion | `bastion` |

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/chaos-temple/shoot.py        # all three, about a minute
python3 prototypes/chaos-temple/shoot.py b      # one design
python3 prototypes/chaos-temple/shoot.py scout  # lists calm places in the Wilderness, for SITE in generate.py
```

The pictures go to `build/look-test/chaos-temple/`, and the lists of blocks to `builds/` in there.

- `generate.py` writes each build as a list of blocks and cameras. It stops at a block id that neither the game nor the mod has, and
  drops blocks that touch nothing.
- `code/ChaosTemplePreview.java` puts a list on the real ground of the QA world, takes the pictures and puts the land back. It
  levels the ground around the build a little, as `beard_thin` would, and takes away trees and skeletons of the terrain that reach into the site.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and does not start if one of them has changes. If it is killed, restore those three with
  `git checkout` and delete `ChaosTemplePreview.java` from the QA source set.
