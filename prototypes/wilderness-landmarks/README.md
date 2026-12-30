# Wilderness landmark prototypes

Candidate looks for the Wilderness's obelisk and ruined watchtower, three of each. Nothing here is compiled, tested or shipped: it lies outside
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

Every obelisk has a level place of 3x3 for a later teleport: before `oa` and `oc`, and below the vault of `ob`.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/wilderness-landmarks/shoot.py           # all of them, some three minutes
python3 prototypes/wilderness-landmarks/shoot.py oa wb     # only these
python3 prototypes/wilderness-landmarks/shoot.py oa4 wa2   # single pictures
python3 prototypes/wilderness-landmarks/shoot.py scout     # lists calm places in the volcanic Wilderness, for VOLCANIC_SITE in generate.py
```

The pictures go to `build/look-test/wilderness-landmarks/`, and the lists of blocks to `builds/` in there.

- `generate.py` writes each build as a list of blocks and cameras. It stops at a block that 26.1.2 or 1.20.1 does not have, at blocks that hang
  on nothing, and at a build that is too large for its room or for a template.
- `walk.py` stops it if a player cannot walk to a tower's chest and back without building or breaking, or is stuck anywhere in it. It knows
  blocks only roughly, and takes most of them for larger than they are.
- `code/WildernessLandmarksPreview.java` puts a list on the real ground of the QA world, takes the pictures and puts the land back. It levels
  the ground around the build a little, as `beard_thin` would, and takes away trees and skeletons of the terrain in the site and before the cameras.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and does not start if one of them has changes. If it is killed, restore those three with
  `git checkout` and delete `WildernessLandmarksPreview.java` from the QA source set.

## When one of them becomes real

Templates have the names and data of 1.20.1. So `iron_chain` has to become `chain`, and the banners need the old `Patterns`, as in
`tools/gielinor/chaos_temple.py`.
