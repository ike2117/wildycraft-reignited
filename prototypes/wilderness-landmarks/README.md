# Wilderness landmark prototypes

Candidate looks for the Wilderness's obelisk and ruined watchtower, in five rounds. Nothing here is compiled, tested or shipped: it lies outside
every Gradle source set. There is no worldgen, loot, spawning or teleporting. Minecraft 26.1.2 (NeoForge) only.

| | Design | Function |
| --- | --- | --- |
| `oa` | Cleft Waystone: a black monolith split from its top down, with a violet crystal chained between the halves | `obelisks.cleft` |
| `ob` | Pyre Needle: a slender red and black spire on four arched legs, with a fire in a cage below its point | `obelisks.needle` |
| `oc` | Horned Soulflame: five basalt horns with tips of bone wind up around a stone that burns with soul fire | `obelisks.horns` |
| `wa` | Cinder Keep: a square tower of Forinthry brick with its south-east corner torn open | `towers.keep` |
| `wb` | Beacon Drum: a round slate tower with a pale timber stair around its outside and a signal fire on top | `towers.drum` |
| `wc` | Scorched Watch-house: a stone foot that carries a wider half-timbered house with a steep, burnt red roof | `towers.house` |
| `v` | `oc` and `wb` again, on the ground of `wilderness_volcanic` (`v1` and `v2`) | `volcanic` in both |

The second round came after the owner chose `oa` and `wa`, but found `oa` too much like something built in survival:

| | Design | Function |
| --- | --- | --- |
| `oa1` | Hanging Waystone: the split stone hangs over its dais, in six slices that float apart, with the crystal between them | `waystones.hanging` |
| `oa2` | Orrery Waystone: two curved blades of one split stone. The crystal turns between them, and pieces of stone circle it | `waystones.orrery` |
| `oa3` | Rift Waystone: a leaning stone torn open. Another sky shows through the tear, and one side comes apart into it in cubes | `waystones.rift` |
| `wa2` | Cinder Keep, refined: pale corners, red roof, signal fire, war cloths, and splinters of a waystone in the torn corner | `cinder.refined` |

The third round came after the owner found the waystones too far from Old School RuneScape, and `wa2` a step back from `wa`:

| | Design | Function |
| --- | --- | --- |
| `od1` | Lantern Pillars: four stout pillars with signs in panels. An ember hangs in an open chamber below each blunt cap | `pillars.beacon` |
| `od1v` | The same in violet, only to compare the color | `pillars.beacon` |
| `od2` | Claw Pillars: four stones that bend over the square, each with a seam of light on its inner edge | `pillars.fang` |
| `od3` | Cleft Pillars: four tall obelisks, split from the point down as `oa` was. Their cracks run on over the floor | `pillars.cleft` |
| `wa3` | Cinder Keep, tidied: `wa` from its own materials only. Slate edges, plain brick walls, an even crown and a whole roof | `cinder3.tidied` |

All four stand on the same deck of 9x9 blocks with steps on each side and a square of 3x3 in the middle, as the obelisks of Old School RuneScape
have. Shapes, signs and textures are our own. They take 36 (`od1`), 64 (`od2`) and 58 (`od3`) models, and 2,100 to 2,700 faces.

The fourth round came after the owner chose the violet `od1v` but found its model too 3D for Minecraft, and approved `wa3`. It keeps the design of
`od1v` and builds it from upright boxes on whole pixels, with 16x16 textures in the colors of the Forinthry stones:

| | Design | Function |
| --- | --- | --- |
| `od4` | Totem Pillars: only whole cubes, stairs and slabs. Signs, window and a carved skull are texture | `blockwork.totem` |
| `od5` | Lantern Pillars, in boxes: a foot, a shaft, a collar, four posts around a glowing cube, and a cap in three steps | `blockwork.lantern` |
| `od6` | Spire Pillars: 11.5 blocks tall, two pixels narrower with every tier, with a long window below a stepped point | `blockwork.spire` |

All three share a deck of Forinthry stone and bricks with deepslate brick stairs. Only its 5x5 engraved blocks are new.

The fifth round came after the owner chose `od5` but found its blocks odd one at a time: each should be complete alone, to use again or to craft.

| | Design | Function |
| --- | --- | --- |
| `od7` | Lantern Posts: one block wide on a foot of stairs, only from blocks that are complete alone | `standalone.obelisk` |
| `od7b` | The new blocks one at a time, and a wall, a table and a fence made of them (`od7_blocks.png`) | `standalone.alone` |
| `od8a`, `od8b` | An idea for a multiblock: 2x2 pillars of the same blocks, and `od5` as what they turn into once whole | `standalone.whole` |
| `od8c` | One pillar of `od8` before and after, side by side | `standalone.pair` |

There are five new blocks: Eye Runestone, Trident Runestone, Inlay Tile, Violet Lantern and Capstone. The names are only for now. The rest is
Forinthry stone, bricks, pillar and (in `od8`) chiseled stone, and deepslate brick stairs and slabs. `od8` shows looks only: nothing forms or breaks up.

The owner chose `od7`, with flaws to fix (2026-12-30), and it was changed in place. Its deck is now 11x11 blocks with the posts one block further
out, so the way between the feet is five blocks wide and the 5x5 ring of tiles closes. A fluted Forinthry pillar took the place of the chiseled
stone, whose dark eye repeated the violet one. In `od7` and `od7b` the runestones have tops and bottoms without a direction: a star of the
trident's points, and an eye with even light. `od8` keeps the blocks as they were. The first `od7` is as of commit `78db2295`.

Every obelisk of the first two rounds has a level place of 3x3 for a later teleport: before `oa`, `oc`, `oa2` and `oa3`, below the vault of `ob`, and below the point of `oa1`.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/wilderness-landmarks/shoot.py           # all of them, some six minutes
python3 prototypes/wilderness-landmarks/shoot.py oa wb     # only these
python3 prototypes/wilderness-landmarks/shoot.py oa4 wa2   # single pictures
python3 prototypes/wilderness-landmarks/shoot.py oa1:4 --still  # a single picture of a later round; --still leaves out the clips
python3 prototypes/wilderness-landmarks/shoot.py scout     # lists calm places in the volcanic Wilderness, for VOLCANIC_SITE in generate.py
```

The pictures go to `build/look-test/wilderness-landmarks/`, and the lists of blocks to `builds/` in there.

- `generate.py` writes each build as a list of blocks and cameras. It stops at a block that 26.1.2 or 1.20.1 does not have, at blocks that hang
  on nothing, and at a build that is too large for its room or for a template.
- `walk.py` stops it if a player cannot walk to a tower's chest and back without building or breaking, or is stuck anywhere in it. It knows
  blocks only roughly, and takes most of them for larger than they are.
- `code/WildernessLandmarksPreview.java` puts a list on the real ground of the QA world, takes the pictures and puts the land back. It levels
  the ground around the build a little, as `beard_thin` would, and takes away trees and skeletons of the terrain in the site and before the cameras.
- `sculpt.py` turns shapes made of pixels into block models and textures, one model for each block of a sculpture. `waystones.py` has the shapes
  of the second round's obelisks, and `cinder.py` the changes and models of `wa2`. All models keep to the limits of 1.20.1: angles of 22.5 and
  45 degrees around one axis, and nothing beyond a block's neighbours.
- `masonry.py` builds on `sculpt.py` for the third round. It makes a pillar once, or only a quarter of it, and block states turn it. Bevels are
  single leaning faces, and signs are flat faces that shine. `pillars.py` has the deck and the pillars, and `cinder3.py` the changes of `wa3`.
- `blockwork.py` has the fourth round. It paints one picture for a pillar's side and cuts it into 16x16 textures. A layer of a pillar is one block that
  is turned four times, and the place of a box gives its part of the texture, as in vanilla.
- `standalone.py` has the fifth round. Each picture there fills one face of 16x16 pixels and closes inside it.
- `code/LandmarkBlocks.java` registers those blocks for the run, and `code/LandmarkHeartRenderer.java` moves the crystal and the pieces of
  `oa2`. It is an ordinary block entity renderer. `code/MakeGif.java` makes the clips.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and for the later rounds' own blocks also `WildycraftNeoForge.java` and `WildycraftNeoForgeClient.java`. It does
  not start if one of them has changes. If it is killed, restore those five with `git checkout` and delete what `git status` shows as new
  outside of this folder: `WildernessLandmarksPreview.java`, the package `neoforge/prototype`, and everything named `landmark` in the assets.

## When one of them becomes real

Templates have the names and data of 1.20.1. So `iron_chain` has to become `chain`, and the banners need the old `Patterns`, as in
`tools/gielinor/chaos_temple.py`.

## Kept for later: the waystones

The owner liked `oa1`, `oa2` and `oa3` but found them a step too far from Old School RuneScape for the Wilderness obelisk (2026-12-30).
They are kept for future use. Their pictures are in `reference/waystones/`, and their code is as of commit `f8716dac`.
