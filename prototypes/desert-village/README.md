# Kharidian desert village prototypes, round 2

The owner chose **A**, with its copper domes and the Sandstone Star Window, and turned down the Sandstone Lattice. B and C are rejected and only
kept so that `generate.py` still reads them, with iron bars where their lattice was. Round 2 of A has round domes without lumps, and pierced palm
trapdoors instead of the lattice. Round 1 is commit 29147ad7.

Three designs for a village in `kharidian_desert`, in the game on real ground, for the owner to choose from. Nothing here is compiled, tested or
shipped: it lies outside every Gradle source set. There is no worldgen, loot or recipe. The pictures are of Minecraft 26.1.2 (NeoForge) only, with
vanilla blocks that 1.20.1 has as well. Nothing is copied from RuneScape's towns or from vanilla's templates.

| | Design | Wood |
| --- | --- | --- |
| **A** (chosen) | Al Kharid: pale stone and limewash, ribbed turquoise domes, wind towers, screened balconies | palm |
| B | Kasbah: leaning earth walls with beam ends, horned towers, beehive domes, painted bands | acacia |
| C | Shrine town: white lotus columns, blue and gold friezes, water, red loggias | mangrove |

Each has the same four buildings on the same ground (`PADS` in `common.py`):

| Ground | Building |
| --- | --- |
| `square` | the bell under a roof of its own, two stalls, a seat or a well |
| `sanctuary` | the desert's church: one `wildycraft:prayer_altar` with two unlit candles, a healer's cell, and a second bell that one can climb to |
| `house_trade` | a shop below and two beds above, with a roof to stand on |
| `house_small` | a small house with two beds and a walled court |

The preview lights the candles for a moment, checks that the altar counts both (`litCandles` 2), and puts them out before the pictures.
x 6..8, z -4..-2 from the middle of the square stays bare paving, for a village waystone of the optional mod Waystones.
No design has a pyramid, an obelisk or an oasis pond, which are kept for other structures.

## The new block

One, approved. `blocks.py` paints it and `code/DesertVillageBlocks.java` registers it for the run. It is complete by itself, as
`blocks_1_alone.png` shows.

| Block | Why | Recipe to propose |
| --- | --- | --- |
| Sandstone Star Window (`desert_proto_star_window`, `axis=x\|z`) | The Star Window of Misthalin has a grey stone frame, which clashes with sandstone and earth. | 4 cut sandstone in the corners, 4 blue stained glass panes at the sides, a yellow one in the middle: 4 blocks |

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/desert-village/shoot.py a b c vanilla blocks   # everything
python3 prototypes/desert-village/shoot.py a4 b5                  # the fourth picture of A and the fifth of B
python3 prototypes/desert-village/shoot.py full                   # the village as it ships: all nine buildings
python3 prototypes/desert-village/shoot.py full:7,x6 awninga:11  # some pictures by number, here also with awnings of kind A
python3 prototypes/desert-village/shoot.py scout                  # photographs level places in the desert, for SITE in common.py
python3 -B prototypes/desert-village/generate.py /tmp/lists       # only the checks, without the game
```

The pictures go to `build/look-test/desert-village/`. `compare_*.png` has the designs side by side, and `vs_vanilla_*.png` also vanilla's own desert
village on the same ground (`vanilla_ref.py` reads it from Loom's copy of the game, and nothing of it is kept here).

- `full` takes its blocks from `tools/gielinor/desert_village.py` (`shipped.py` reads them, `full.py` has the ground plan and the cameras), so it shows
  what the templates hold. Its pictures go to `build/look-test/desert-village/full/` with their names on them, and back sides and rooms to `full/more/`.
- `awninga`, `awningb` and `awningc` are `full` with each kind of awning. Their pictures go to `awnings/`. `AWNING` in
  `tools/gielinor/desert_drawing.py` is the switch for what ships. `code/Grid.java` puts pictures on a sheet.
- `common.py` has the ground plan, the cameras, the materials and the shapes: domes, arches and leaning walls are given as formulas, and each cell
  takes the block, stair or slab that fits best.
- `round_dome` in `common.py` makes the domes of A from whole rings, each one block wide, with stairs that the game joins by itself. A radius that
  changes by less than a block leaves single blocks standing out, which were the lumps of round 1.
- Round 3 has three rounder great domes for the sanctuary of A, as `GREAT_DOMES` in `option_a.py`: a bulb, a flame and a turban. The villages
  `aa`, `ab` and `ac` are A with one of them, such as `shoot.py aa4 ab4 ac4`. `a` keeps the dome of round 2 until the owner picks; `DOME` in
  `option_a.py` is the switch. The sheets are in `build/look-test/desert-village/round3/`.
- `option_a.py`, `option_b.py` and `option_c.py` have the buildings.
- `generate.py` writes the lists. It stops at a second wood in a village or a building without its wood, at a block id that 26.1.2, 1.20.1 or the
  mod does not have, at decoration that is an entity, at blocks that touch nothing, at a building beyond its ground, at something on the place of
  the waystone, and at places that a player cannot get to or out of (`walk.py`).
- `code/DesertVillagePreview.java` sets each building at the middle height of its own ground, softens the sand around it, lays the lanes, takes
  the pictures and puts the land back. It notes each block that would not stay.
- `shoot.py` wires that class and the new block into the mod and the QA harness for one run and takes them out again. It does not start if one
  of those files has changes. If it is killed, restore `QaTests.java`, `qa/tests.json`, `qa/runner/display.py` and `WildycraftNeoForge.java`
  with `git checkout`, and delete `DesertVillagePreview.java` from the QA source set, the `prototype` package in `neoforge`, `desert_village` in
  `models/block` and `textures/block`, and `blockstates/desert_proto_*.json`.
