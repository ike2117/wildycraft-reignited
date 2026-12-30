# Structures for Gielinor

A plan. The chaos temple ruins, Lumbridge Castle, and the Wilderness's obelisks and Cinder Keeps exist. All else is still to come.

## Approach

- Original builds inspired by each region. No maps, models or layouts copied from RuneScape.
- Data-driven: jigsaw structures from `StructureTemplate` files, with `terrain_adaptation` `beard_thin` for buildings,
  `bury` for crypts and `encapsulate` for whatever lies in caves.
- Each has a biome tag, `#wildycraft:has_structure/<name>`. Vanilla's own `has_structure` and `is_*` tags leave out
  Gielinor's biomes on purpose, so that villages and the like stay away. Adding a biome to one of those brings them back.
- Each has its own loot table, and a test in the `gielinor` QA suite that locates it, visits it and takes a picture.
- Templates and loot tables of 1.20.1 lie in other folders, but have the same content. Templates say that they are from 1.20.1, and newer versions of the
  game convert them by themselves. So blocks have the names of 1.20.1 in them, such as `chain`.
- Caves are dug before features are placed but after structures are chosen. The classic carvers know nothing of
  structures, so underground rooms need `encapsulate` or walls of their own.

## What there is to build on

`tools/gielinor/structures.py` writes all files of a structure, and its blocks come from a module of their own such as
`chaos_temple.py`. In Java, the structure type `wildycraft:gielinor` (`GielinorStructure`) puts together the pieces of a
jigsaw pool:

- `room` is how far it reaches from its middle. `StructureSites` tries 49 places within 36 blocks of the one that chance
  picked, and takes the closest that is in the right biome, on ground that varies by 6 blocks at most and, with
  `off_lava`, away from the Wilderness's lava rivers and cracks. If there is none, there is no structure, so `spacing`
  has to make up for that.
- The first piece needs one jigsaw block with the name `wildycraft:anchor`, in the middle of its lowest layer. That
  layer replaces the ground.
- Holes below it are filled with blackstone, up to 24 blocks deep. Walls, bars, fences and stairs are joined to what is
  beside them once the chunks around are there.
- Craters, trenches, chasms and skeletons of the Wilderness ask `NearbyStructures` and stay 12 blocks away. Lakes and
  trees have the placement `wildycraft:away_from_structures`, and so have the veins of dirt, gravel, coal, iron and copper. These have it with
  `any_height` false, so they only keep off from 16 blocks below a structure up to 16 above it, and one can mine further down. A new feature that digs
  or builds needs one of the two.
- `guards` names a mob and the part of the template where it appears: from its lowest corner to its highest, with no
  number above 63 and at most 16 layers. `StructureGuards` keeps 12 alive while a player is within 40 blocks. It counts
  only once all chunks up to 24 blocks around are loaded with their entities, and never loads any itself. They are wither skeletons for now, until there are mobs of our own.

**Why not only `spawn_overrides`.** Gielinor's monsters need a block light of 0, and never appear within 24 blocks of a
player. In the test world, with wither skeletons as the temple's only monster in `spawn_overrides`, none appeared inside
in four times 1,200 ticks: by day and by night, with a player inside and 46 blocks away. Around it were 70 other
monsters, which is all that the game allows. So its `spawn_overrides` have an empty list, which keeps creepers from
appearing in it, and the guards come from `StructureGuards`.

## The Wilderness's landmarks

Two structures of the type `wildycraft:gielinor` stand in both parts of the Wilderness. Their looks come from `prototypes/wilderness-landmarks`.

- **The obelisk** (`wilderness_obelisk`, prototype `od7`): four lantern posts on a deck of 11x11 blocks, with a level place of 5x5 in the middle for a
  later teleport. It has no chest. Its five blocks (`ObeliskBlocks` in Java) are each complete alone, have no recipes and drop nothing, however
  they are broken.
- **The Cinder Keep** (`cinder_keep`, prototype `wa3`): a square watchtower with a torn corner. Stairs lead to a watch room and to a chest on top with
  bones and potions. Nobody guards it, so its loot stays below the temple's.
- **Where they stand.** They share the structure set `wilderness_landmarks`, so one square of 14 chunks has one of them at most and two never meet.
  Its `exclusion_zone` keeps both off the places for temples. `/locate` finds each kind on its own.

## The ground for Lumbridge Castle

Natural banks are too uneven for it, and in some worlds there is none in the plains. So every world has one square of level ground by the
Lum, which `LumbridgeSites` finds on the map and `LumbridgeSite` describes. The castle stands on it: see below.

- `LumbridgeSite.find(level)`, or `LumbridgeSite.of(sampler)` before there is any chunk, gives its middle (`x`, `z`), `SURFACE`, the Y of the
  ground's highest block, and `river`, the side with the water. It is null in other dimensions. `middle()` is the first free block in the middle, and
  `covers(x, z, margin)` tells whether a column is in it.
- It reaches from `x - HALF` to `x + HALF - 1`, and the same along Z: 56 x 56 blocks. **Its size is the one number `HALF`**, a multiple of 4.
  `SURFACE` is 68, as in the prototypes, and the river's highest block 62.
- The place depends on the seed alone. It is the one closest to the origin whose side follows the bank, where a shore one block closer to the side is worth
  some blocks of distance. In 200 worlds its middle was 180 to 630 blocks from the origin, half of them within 270, and the water 7 to 12
  blocks from its side on average. The castle moves towards the river by those.
- The channel `lumbridge` of `wildycraft:landform` levels the planned height and `leeway` keeps the 3D noise from moving it. The ground goes over
  into the land within some 30 to 55 blocks, and within 14 to 18 towards the water. At least 24 blocks
  of the Lum on the map are always outside of the square, so that this leaves a river.
- If no bank will do, the ground is at the one that comes closest, near the origin, dry and in Misthalin if there is any, and the log has an error.
  None of 20,000 worlds needed that.
- Caves and ravines leave it alone from Y 40 up, lakes and trees stay off, and its biome is `misthalin_plains`. Grass and flowers grow on it.
- `./qa/run --quick --tag lumbridge` checks all of that and takes its pictures.

## Lumbridge Castle

Its blocks come from `tools/gielinor/lumbridge_castle.py`: one template of 48 x 39 x 39, with the gate towards the land and a quay with a
landing in the river. In the template the river is in the east, and `LumbridgeCastleStructure` turns it to where the river is.

- **Place.** There is one in every world. The structure set has the placement `wildycraft:lumbridge` (`LumbridgePlacement`), which allows only the chunk in
  the middle of the ground, so there is no spacing or salt. `/locate` knows nothing of such a placement, and `ChunkGeneratorMixin` answers for it.
- **Towards the river.** The castle moves from the middle of its ground until the quay stands in the water: by 12 to 22 blocks, from the shore on the map
  along the quay and the landing. A bank wider than that would leave the quay partly on land.
- **Foundations.** They are in the template, down to 3 blocks below the river's surface, as the game cannot tell a bank from a wall that should go on.
  `afterPlace` extends the lowest layer down to the riverbed, up to 24 blocks. The terrain is not shaped for it, which would fill the river.
- **What keeps off.** Its box counts as 12 blocks wider than it is, so that trees, bushes, lakes and the veins near the surface have
  `wildycraft:away_from_structures` for it too. It belongs to the decoration step `vegetal_decoration`, after the ores, springs and disks of its own chunks.
- **Arrival.** The Chronicle arrives in the middle of its court, facing the keep. If that spot was built over, `HomeTeleportSpots` looks for the closest one on the
  same floor, then nearby, then on the surface, and only then near the origin. In a world whose land there is older than the castle, it arrives on the
  surface of that land.
- **No monsters.** Its `spawn_overrides` have an empty list, and it is lit.
- **The way to the river.** Paving leads from the court along the north side of the keep, under an arch and into the river tower. Straight on is the
  terrace. To the left, broad steps go down inside the tower and out through its water gate to the landing, from where the outer steps lead up to the
  terrace again. The chapel has no door to the river.
- **The steps to the wall** begin in the open court and rise towards the keep, close against the wall. So they leave the alley beside the keep three
  blocks wide, and nothing lies behind them.
- **No pockets.** Whoever walks, jumps or falls into any place in it can leave that without building or breaking. The same goes for the bridge and the dock.
  A ladder at the landing helps swimmers out.
- **Windows.** Panes cannot follow a slope. So the arch of a window wider than one block is only in the wall's outer layer (`lancet`), and the glass behind it
  is a whole rectangle that ends at a flat lintel.
- **Its loot** is for the first day: `chests/lumbridge_castle_smithy` and `chests/lumbridge_castle_chapel`.

## The bridge and the dock beside it

A path leads from the castle's gate to the river. There a timber bridge with a roofed house in its middle crosses to the other bank. Where the river is
wider than 80 blocks or has no other bank, a dock stands in its place. In 206 worlds, about one in five had a dock.

- **Built by Java**, not from a template, as no two rivers are as wide and no two banks as high. `LumbridgeBridgeStructure` measures the bed of the river once
  and keeps what it found as a `LumbridgeBridgePlan` in the structure. `LumbridgeBridgeLayout` makes all blocks from that alone, the same for every chunk:
  `LumbridgeBridgeDesign` with `LumbridgeBridgeHouse`, or `LumbridgeDockDesign`, and `LumbridgePaths` in both cases. Nothing in them may draw random
  numbers in order. `LumbridgeStone` gives each place its own instead.
- **Spans.** 2, 4 or 6 of 8 to 13 blocks, so that the house always stands on a pier. The road rises by steps of half a block, and 3 blocks above the
  water stay free for boats. The river is never filled.
- **Down to the ground.** Each piece takes its piers and posts down to what the finished terrain has there, and smooths the bank along the path
  (`LumbridgeBank`).
- **Why a structure of its own.** The game lets one reach 8 chunks from where it starts, which is too little for the castle and the longest bridge
  together. So `LumbridgeBridgePlacement` starts it 86 blocks out in the river. The castle does not know of it, and no box of it is in that of the castle.
  `/locate` does not know it: look for the castle.
- **What keeps off.** Trees, bushes and lakes as for the castle, and `ClassicCarver` digs no cave from Y 40 up below it. No monsters appear on it.
- **Furnishings.** `LumbridgeFurnishing` places boats, decorates banners and stocks each fishing spot's barrel with three fishing rods
  (`chests/lumbridge_fishing`). The barrels and stall stay clear of item frames. All furnishings can be taken or broken.

## Quick follow-up: monster rooms

1.6.4 tried 8 times per chunk between Y 0 and 127 to place a dungeon. Vanilla's `minecraft:monster_room` feature still
makes the same room. It needs one placed feature with count 8 and uniform heights 0 to 127, listed in decoration step 3
in `tools/gielinor/features.py`. It is left out for now because it is a structure to a player, with loot. The old
extreme hills extras, single emeralds and infested stone, would suit Troll Country in the same change.

## Roadmap

| Priority | Biomes | Structure | Size | What it is for |
| --- | --- | --- | --- | --- |
| Done | `misthalin_plains` | Lumbridge Castle, on the bank of the Lum | Large | A safe landmark near the middle, and where the Chronicle arrives. Oak Prayer Altar, furnaces, anvil, starter chests. A bridge or a dock beside it |
| Done | `wilderness` | Chaos temple ruins | Small to medium | A Dark Prayer Altar to use in place, a chest, and a swarm of wither skeletons |
| Done | `wilderness`, `wilderness_volcanic` | Obelisk and ruined watchtower | Small | Landmarks to navigate by: see below. Bone and potion loot in the tower. Fast travel is still to come |
| P1 | `morytania_forest`, `morytania_swamp` | Slayer spire | Large | Gothic tower, a home for future slayer monsters |
| P1 | `morytania_swamp` | Burial mounds | Six medium mounds | Crypts with high-value loot, and later the Barrows brothers |
| P1 | `kharidian_desert` | Sandstone pyramid | Large | Trapped corridors and gold |
| P1 | `fremennik_icelands` | Longhall outpost | Medium | Spruce hall with a jetty, and the Helm of Neitiznot's home |
| P2 | `kandarin_woodlands` | Guildhall and windmill | Medium | Enchanting and brewing, a candidate for the Gilded Prayer Altar |
| P2 | `karamja_jungle`, `karamja_volcano` | Jungle shrine and obsidian cavern | Medium | The way down to a future TzHaar city, below the crater |
| P2 | `tirannwn_forest` | Crystal clearing and elven pavilion | Medium | Amethyst, quartz and calcite, enchanting loot |
| P2 | `troll_country` | Stronghold gate | Large | War camp ruins, and later the God Wars Dungeon with Bandos armor |
| P3 | `varlamore_savannah` | Colosseum ruin | Large | Calcite and terracotta amphitheatre |
| P3 | `fossil_valley`, `fossil_tar_swamp` | Fossil dig camp | Small | Tents, pits and bone block skeletons |
| P3 | `kharidian_oasis` | Wayfarer pavilion | Small | A well, beds and food on the way through the desert |

## Where to put them

The seed decides where the regions lie (see `GielinorPlanner`), so a landmark that should exist once
needs a place relative to its region, which `GielinorAtlas` could give, and not fixed coordinates. Lumbridge Castle has one:
see above. The origin itself is always dry land in Misthalin. The mapped volcanoes have craters at a known height, with lava up to 14 blocks above their floor.
