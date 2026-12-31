# Gielinor village prototypes

Two candidate looks for the villages of Gielinor, both in `misthalin_plains`, on the same real ground and with the same cameras. The owner
has not chosen yet. Nothing here is compiled, tested or shipped: it lies outside every Gradle source set. There is no worldgen, loot or
recipe. The pictures are of Minecraft 26.1.2 (NeoForge) only, with blocks that 1.20.1 has as well. The designs are our own, with nothing
copied from RuneScape's towns.

| | Direction | File |
| --- | --- | --- |
| M | Mixed: vanilla's plains houses in Misthalin's materials, around three buildings of our own | `mixed.py` |
| C | Custom: every building is our own | `custom.py` |

| Ground in `PADS` | M | C |
| --- | --- | --- |
| `square` | roofed fountain with a bell | market cross with a bell |
| `church` | tower over the door, narrow nave | tall gable, corner tower, eight-sided sanctuary |
| `smithy` | one great yew roof over an open front | forge with twin gables, an open court and a tall chimney |
| `hall` | `plains_library_2` | merchant's house with a shop |
| `house1` | `plains_medium_house_1` | weaver's cottage |
| `house2` | `plains_big_house_1` | hearth cottage |
| `house3` | `plains_small_house_3` | thatched cob cottage |
| `house4` | `plains_small_house_1` | drover's house |
| `farm` | `plains_large_farm_1` | granary on stone feet, with a garden |

Both have the lanes, stalls, villagers and animals in common. Each church has one `wildycraft:prayer_altar`, unchanged, with two candles
beside it at its height. They are **not lit**: the player lights them. The preview lights them for a moment, checks that the altar counts
both (`litCandles` 2), and puts them out before the pictures.

## New blocks

There are two, as vanilla and Wildycraft have nothing that does the same. `blocks.py` paints them and `code/VillageBlocks.java` registers them.

| Block | Why | Recipe to propose |
| --- | --- | --- |
| Timbered Plaster (`village_timbered_plaster`, `pattern=cross\|left\|right`) | Logs and calcite only make upright and level timbers, a block thick. Nothing has a slanting brace on plaster. | 4 yew planks in the corners, 4 sticks at the sides, calcite in the middle: 4 blocks |
| Star Window (`village_star_window`, `axis=x\|z`) | Stained glass is one plain colour. Nothing has a stone frame and a picture. | 4 stone bricks in the corners, 4 blue stained glass panes at the sides, a yellow one in the middle: 4 blocks |

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/gielinor-village/shoot.py        # both villages and the new blocks, under two minutes
python3 prototypes/gielinor-village/shoot.py c m4   # all of C, and the fourth of M
python3 prototypes/gielinor-village/shoot.py scout  # lists level meadows, for SITE in common.py
```

The pictures go to `build/look-test/gielinor-village/`, with `compare_*.png` for M and C side by side, and the lists of blocks to `builds/`
in there.

- `common.py` has the ground plan, the cameras, the materials, and the walls, roofs and windows that the designs share.
- `vanilla.py` reads vanilla's houses from Loom's cached game when the pictures are taken, and changes their materials. They are Mojang's:
  **never commit them, or the lists in `builds/`**. Build the mod once first, so that the cache is there.
- `generate.py` writes the lists. It stops at a block id that 26.1.2, 1.20.1 or the mod does not have, at blocks that touch nothing, at a
  building beyond its ground, and at places that a player cannot get to or out of (`walk.py`).
- `code/GielinorVillagePreview.java` sets each building at the middle height of its own ground, softens the ground around it, lays the
  lanes, takes the pictures and puts the land back. It fails on a block that would not stay.
- `shoot.py` wires that class and the new blocks into the mod and the QA harness for one run and takes them out again. It does not start if
  one of those files has changes. If it is killed, restore `QaTests.java`, `qa/tests.json`, `qa/runner/display.py` and
  `WildycraftNeoForge.java` with `git checkout`, and delete `GielinorVillagePreview.java` from the QA source set, the `prototype` package
  in `neoforge`, `village` in `models/block` and `textures/block`, and `blockstates/village_*.json`.
