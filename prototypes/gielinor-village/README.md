# Gielinor village prototype

A village for `misthalin_plains`, in which every building is our own design, on real ground. Nothing here is compiled, tested or shipped: it
lies outside every Gradle source set. There is no worldgen, loot or recipe. The pictures are of Minecraft 26.1.2 (NeoForge) only, with blocks
that 1.20.1 has as well. Nothing is copied from RuneScape's towns or from vanilla's templates.

Round 1 compared this village (C) with one made of vanilla's houses (M). The owner chose C, with the open church interior of M, and **one
wood for the whole village**. M is only in the history of this folder, at `ffcd7b9e`.

| Ground in `PADS` | Building |
| --- | --- |
| `square` | market cross with a bell, two stalls, a tree with a bench, a trough |
| `church` | tall gable, corner tower, eight-sided sanctuary, nothing between the door and the altar |
| `smithy` | forge with twin gables, an open court, and a raised hearth whose fire shows from the lane |
| `hall` | merchant's house with a shop |
| `house1` | weaver's cottage |
| `house2` | hearth cottage |
| `house3` | low cottage |
| `house4` | drover's house |
| `farm` | granary on stone feet, with a garden |

The church has one `wildycraft:prayer_altar`, unchanged, with two candles beside it at its height. They are **not lit**: the player lights
them. The preview lights them for a moment, checks that the altar counts both (`litCandles` 2), and puts them out before the pictures.

## One wood

The buildings are drawn in `wood_planks`, `stripped_wood_log` and so on, and the name of the wood is filled in when a list is written: oak,
spruce or yew (`FRAMES` in `blocks.py`). **Spruce is recommended, the owner has not chosen yet.** `generate.py` counts the wooden blocks by
wood and stops at any second one. What remains in vanilla's own colours is furniture that has only one look, such as barrels, chests and
lecterns, which it lists too.

Beams are always the stripped log, because the bark made round 1 dark. Roofs are of planks, slate or stone.

## A place for a waystone

x 6..8, z -4..-2 from the middle of the square (`WAYSTONE` in `common.py`) is bare paving, between the market cross and the trough and open to
the lane to the east. The optional mod Waystones could later put its village waystone there. `generate.py` stops if something stands on it.

## New blocks

There are two, approved by the owner, as vanilla and Wildycraft have nothing that does the same. `blocks.py` paints them and
`code/VillageBlocks.java` registers them.

| Block | Why | Recipe to propose |
| --- | --- | --- |
| Timbered Plaster (`village_timbered_plaster`, `pattern=cross\|left\|right`) | Logs and calcite only make upright and level timbers, a block thick. Nothing has a slanting brace on plaster. | 4 planks of the village's wood in the corners, 4 sticks at the sides, calcite in the middle: 4 blocks |
| Star Window (`village_star_window`, `axis=x\|z`) | Stained glass is one plain colour. Nothing has a stone frame and a picture. | 4 stone bricks in the corners, 4 blue stained glass panes at the sides, a yellow one in the middle: 4 blocks |

The state `frame` of Timbered Plaster is only here to compare the woods. Proposed for the mod is one block with one fixed frame, in the wood
that the owner chooses.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/gielinor-village/shoot.py spruce blocks   # all pictures of the village in spruce, and the new blocks
python3 prototypes/gielinor-village/shoot.py oak1 yew1       # the first picture in two other woods
python3 prototypes/gielinor-village/shoot.py scout           # lists level meadows, for SITE in common.py
```

The pictures go to `build/look-test/gielinor-village/`, with `woods_*.png` for the woods side by side where all three exist, and the lists of
blocks to `builds/` in there. If the pictures of round 1 are in `round1/`, `before_after_*.png` puts them beside the new ones.

- `common.py` has the ground plan, the cameras, the materials, the walls, roofs and windows, and the count of the woods.
- `custom.py` has the buildings.
- `generate.py` writes the lists. It also stops at a block id that 26.1.2, 1.20.1 or the mod does not have, at blocks that touch nothing, at
  a building beyond its ground, and at places that a player cannot get to or out of (`walk.py`).
- `code/GielinorVillagePreview.java` sets each building at the middle height of its own ground, softens the ground around it, lays the
  lanes with steps of stone where they rise, takes the pictures and puts the land back. It fails on a block that would not stay.
- `shoot.py` wires that class and the new blocks into the mod and the QA harness for one run and takes them out again. It does not start if
  one of those files has changes. If it is killed, restore `QaTests.java`, `qa/tests.json`, `qa/runner/display.py` and
  `WildycraftNeoForge.java` with `git checkout`, and delete `GielinorVillagePreview.java` from the QA source set, the `prototype` package
  in `neoforge`, `village` in `models/block` and `textures/block`, and `blockstates/village_*.json`.
