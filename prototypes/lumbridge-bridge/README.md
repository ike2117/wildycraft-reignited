# Bridges beside Lumbridge Castle: prototypes

Candidate bridges over the Lum, for the owner to choose from. A to C are the first round. The owner picked the timber of A but found it far too
plain, and wants docks at very wide rivers, so D and the dock are the second round. Nothing here is compiled, tested or shipped: it lies outside every Gradle
source set, and there is no worldgen or loot. Pictures are from Minecraft 26.1.2 (NeoForge), with blocks that 1.20.1 and 1.21.1 have as well.
The designs are our own, with nothing copied from RuneScape.

All of them start on the lawn beside the castle, on the side away from its landing, 26 blocks from the castle's middle line. A paved path with
lamps leads there from the gate. They use the castle's stone, white bands and lamps.

| | Design | Method in `generate.py` |
| --- | --- | --- |
| A | Timber deck on stone piers, 5 blocks wide (3 to walk on), flat | `timber` |
| B | Round stone arches with a low parapet, 7 wide (5 to walk on), rises 1.5 blocks | `arches` |
| C | Pointed arches with battlements, two turrets on the middle pier and a gatehouse on the far bank, 7 wide, rises 2.5 blocks | `gated` |
| D | Timber on stone feet, 7 wide (5 to walk on), rises up to 2 blocks: a slate-roofed house over the middle pier, a fishing place, goods, flags and flowers, and steps down to rowing boats | `living` in `living.py` |
| dock | A short pier of the same kind, 28 blocks out: steps, a shed, a fish stall, a crane over a goods boat, a jetty, and a mast with lanterns and a ferry bell at the end | `dock` in `living.py` |

D leaves out what has no room: below 28 blocks the steps and boats, and with only one pier the fishing place and the goods.
## Fishing gear

There are no display entities. All is made of ordinary blocks, boats, item frames or armor stands, which a player can break and take. D and the dock
have the rack (`GEAR` in `living.py`), and `rack`, `pole` and `angler` build D with each kind, for the pictures.

| | What it is | What breaking it gives |
| --- | --- | --- |
| `rack` (recommended) | Boards on the rail under a narrow roof, with real fishing rods in item frames: three on D, two on the dock | First hit the rod, second hit the frame. The boards, posts, fences and slabs give themselves |
| `pole` | A pole of spruce fences, fixed to a post in the rail, with a chain as the line and a lightning rod in the water as a copper float | Fences and post by hand. The chain needs a pickaxe and the lightning rod one of stone or better |
| `angler` | An armor stand in a leather cap and tunic that holds a fishing rod | Two quick hits: the stand, the rod, the cap and the tunic |

The fish lie in item frames on top of the barrels: first hit the fish, second hit the frame. `LumbridgeBridgePreview.breakAll` hits every entity as a
player in survival after the pictures, and notes what drops. The blocks were looked up in the loot tables of the three versions, not broken in a game.

For worldgen: boats have other ids in 1.20.1 and 1.21.1 (`minecraft:boat` with a `Type`) than in 26.1.2, chains are `minecraft:chain` there, and armor
stands keep what they hold and wear in `HandItems` and `ArmorItems`. In 26.1.2 a lightning rod turns green with time.

## How they stretch

`Bridge.__init__` measures the river and picks how many spans there are and how wide each is, so that whole spans fit. Piers are always 3
wide. A span is 7 to 10 blocks in A, 9 to 13 in B, 10 to 16 in C and 8 to 13 in D. C and D have an even number of spans, so that a pier stands in
the middle.
What is left over (up to a few blocks) goes into the ends. Piers follow the riverbed down.

`Bridge.check` makes sure that one can walk from the gate to the end of the far path without a jump and that boats fit below every span.

| Seed | River flows past the castle's | Width at the bridge | Spans A / B / C |
| --- | --- | --- | --- |
| 2 (main pictures) | north | 56 to 59 | 5 / 4 / 4 |
| 1 | north | 31 | 3 / 2 / 2 |
| 4 (second long view) | south | 21 | 2 / 2 / 2 |
| 5 | east | 28 | 3 / 2 / 2 |
| 42 (third long view) | north | 111 | 9 / 8 / 6 |
| 3 | west | more than 130, no far bank in the survey | none |

## How wide the river is

`shoot.py widths` asks the terrain of 400 random worlds, without generating chunks, for the water in the bridge's rows. It gives the same first and last
column as the generated worlds of the table above (for seed 3, the first one: its far bank lies beyond that survey, and the river is 234 wide). Half of the rivers are up to 45 blocks wide.

| Wider than | 48 | 64 | 80 | 96 | 130 | no far bank within 400 blocks |
| --- | --- | --- | --- | --- | --- | --- |
| Share of worlds | 43.8 % | 26.8 % | 19.5 % | 13.8 % | 8.2 % | none |

Proposal: a bridge up to 80 blocks, and the dock beyond that.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/lumbridge-bridge/shoot.py scout --seed 2       # measures a world first, once for each seed
python3 prototypes/lumbridge-bridge/shoot.py d@2,1,4 dock@42,3    # all pictures of the second round, in the worlds after each @
python3 prototypes/lumbridge-bridge/shoot.py rack pole angler     # the kinds of fishing gear
python3 prototypes/lumbridge-bridge/shoot.py a b c                # those of the first round, in seed 2
python3 prototypes/lumbridge-bridge/shoot.py b --only 3,4         # only some of one design
python3 prototypes/lumbridge-bridge/shoot.py a b c --long --seed 42  # the long views in another world
python3 prototypes/lumbridge-bridge/shoot.py widths --seed 42     # the river of 400 worlds, about a minute
python3 prototypes/lumbridge-bridge/widths.py build/look-test/lumbridge-bridge/builds/42/widths.txt
python3 prototypes/lumbridge-bridge/widths.py build/look-test/lumbridge-bridge/builds/*/land.txt
```

Pictures go to `build/look-test/lumbridge-bridge/`, and the measured land and lists of blocks to `builds/<seed>/` in there.

- `generate.py` draws in the castle's frame with the builder in `tools/gielinor/lumbridge_castle.py`. It stops at a block that one of the
  three versions does not have.
- `code/LumbridgeBridgePreview.java` finds the generated castle, builds beside it, takes the pictures and puts the land back.
- `shoot.py` builds once and gives each design a client of its own, as many at a time as the QA harness would. Do not run it beside
  `./qa/run`. It changes `QaTests.java`, `QaSuite.java` and `qa/tests.json` for that time, and does not start if one of them has changes. If it
  is killed, restore those with `git checkout` and delete `LumbridgeBridgePreview.java` from the QA source set.
