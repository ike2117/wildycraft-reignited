# Morytania village: a sample after Canifis

Two houses and the green between them, for the owner to approve before the whole village is built. Nothing here ships, and the village is not in
the game yet. The houses are a shop on stilts after Rufus' Meat Emporium and a two-storey tavern after the Hair of the Dog.

```sh
export JAVA_HOME=~/.jdks/temurin-25
python3 -B prototypes/morytania-village/generate.py build/look-test/morytania-village/builds  # only the checks, without the game
python3 -B prototypes/morytania-village/shoot.py           # every picture, in NeoForge 26.1.2
python3 -B prototypes/morytania-village/shoot.py b:1,5     # some of them, by number
python3 -B prototypes/morytania-village/shoot.py scout     # level places in Morytania, for SITE in common.py
```

**The owner chose style b**, which has no new blocks, and it is the default. Style a is only kept to show what was compared, and is made by
naming it (`shoot.py a`). All but the walls is the same in both:

- **a** has five new blocks: weathered boards, the same with a brace across a corner (two), stairs and a fence.
- **b** only has blocks that exist already: willow planks, with a willow stair in each corner of a panel that lets the dark bark behind it show.

Any other name takes a list that is already in `builds/`, which is how the "before" pictures were made: from the first version of the sample, with the
cameras of this one. That version is not kept here, so its pictures (`before_*.png`) cannot be made again from these files.

The pictures go to `build/look-test/morytania-village/`, and `compare_*.png` has them beside the real town. Those pictures of Canifis are from the
[OSRS Wiki](https://oldschool.runescape.wiki/w/Canifis) and are Jagex's, so they are read from `/tmp/canifis-refs/` and never belong in the
repository. Without them there are no comparisons. The pictures are taken with the game's Brightness at "Bright", as Morytania is dim even at noon.

- `common.py` has the place, the cameras, the floor plans and the checks.
- `buildings.py` has what every house in Canifis shares (stilts, braced panels, rafters, the low hipped roof) and the two houses.
- `ground.py` has the grass, the path, the swamp with its reeds, the lamps, the mushrooms and the dead trees.
- `blocks.py` paints the five blocks of style a. They exist only during a run, and the village does not need them.
- `generate.py` writes the list of blocks. It stops at any wood but willow, at a block that 26.1.2 or 1.20.1 does not have, at blocks that hang on
  nothing, at reeds without water, at a path of concrete powder that touches water, at something on the place kept for a waystone, and at places that a player cannot get to or out of.
- `code/MorytaniaVillagePreview.java` levels an ellipse of land, builds the sample, takes the pictures and puts the land back.
- `shoot.py` wires that class and the boards into the mod for one run and takes them out again. It does not start if one of those files has changes.
  If it is killed, restore `QaTests.java`, `qa/tests.json`, `qa/runner/display.py` and `WildycraftNeoForge.java` with `git checkout`, and delete
  `MorytaniaVillagePreview.java` from the QA source set, the `prototype` package in `neoforge`, and `morytania_proto_*` in the mod's `blockstates`,
  `models/block` and `textures/block`.
