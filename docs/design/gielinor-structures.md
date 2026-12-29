# Structures for Gielinor

A plan. The chaos temple ruins exist, and the ground for Lumbridge Castle. All else is still to come.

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
  trees have the placement `wildycraft:away_from_structures`. A new feature that digs or builds needs one of the two.
- `guards` names a mob and the part of the template where it appears: from its lowest corner to its highest, with no
  number above 63 and at most 16 layers. `StructureGuards` keeps 12 alive while a player is within 40 blocks. It counts
  only once all chunks up to 24 blocks around are loaded with their entities, and never loads any itself. They are wither skeletons for now, until there are mobs of our own.

**Why not only `spawn_overrides`.** Gielinor's monsters need a block light of 0, and never appear within 24 blocks of a
player. In the test world, with wither skeletons as the temple's only monster in `spawn_overrides`, none appeared inside
in four times 1,200 ticks: by day and by night, with a player inside and 46 blocks away. Around it were 70 other
monsters, which is all that the game allows. So its `spawn_overrides` have an empty list, which keeps creepers from
appearing in it, and the guards come from `StructureGuards`.

## The ground for Lumbridge Castle

Natural banks are too uneven for it, and in some worlds there is none in the plains. So every world has one square of level ground by the
Lum, which `LumbridgeSites` finds on the map and `LumbridgeSite` describes. Nothing stands on it yet.

- `LumbridgeSite.find(level)`, or `LumbridgeSite.of(sampler)` before there is any chunk, gives its middle (`x`, `z`), `SURFACE`, the Y of the
  ground's highest block, and `river`, the side with the water. It is null in other dimensions. `middle()` is the first free block in the middle, and
  `covers(x, z, margin)` tells whether a column is in it.
- It reaches from `x - HALF` to `x + HALF - 1`, and the same along Z: 56 x 56 blocks. **Its size is the one number `HALF`**, a multiple of 4.
  `SURFACE` is 68, as in the prototypes, and the river's highest block 62.
- The place depends on the seed alone. It is the one closest to the origin whose side follows the bank, where a shore one block closer to the side is worth
  some blocks of distance. In 200 worlds its middle was 180 to 630 blocks from the origin, half of them within 270, and the water 7 to 12
  blocks from its side on average. A quay has to bridge those.
- The channel `lumbridge` of `wildycraft:landform` levels the planned height and `leeway` keeps the 3D noise from moving it. The ground goes over
  into the land within some 30 to 55 blocks, and within 14 to 18 towards the water. At least 24 blocks
  of the Lum on the map are always outside of the square, so that this leaves a river.
- If no bank will do, the ground is at the one that comes closest, and the log has an error. None of 20,000 worlds needed that.
- Caves and ravines leave it alone from Y 40 up, lakes and trees stay off, and its biome is `misthalin_plains`. Grass and flowers grow on it.
- `./qa/run --quick --tag lumbridge` checks all of that and takes its pictures.

## Quick follow-up: monster rooms

1.6.4 tried 8 times per chunk between Y 0 and 127 to place a dungeon. Vanilla's `minecraft:monster_room` feature still
makes the same room. It needs one placed feature with count 8 and uniform heights 0 to 127, listed in decoration step 3
in `tools/gielinor/features.py`. It is left out for now because it is a structure to a player, with loot. The old
extreme hills extras, single emeralds and infested stone, would suit Troll Country in the same change.

## Roadmap

| Priority | Biomes | Structure | Size | What it is for |
| --- | --- | --- | --- | --- |
| P0, ground done | `misthalin_plains` | Lumbridge Castle, on the bank of the Lum | Large | A safe landmark near the middle, and where the Chronicle could arrive. Oak Prayer Altar, furnace, anvil, starter chests |
| Done | `wilderness` | Chaos temple ruins | Small to medium | A Dark Prayer Altar to use in place, a chest, and a swarm of wither skeletons |
| P0 | `wilderness`, `wilderness_volcanic` | Obelisk and ruined watchtower | Small | Landmarks to navigate by. Bone and potion loot, and later fast travel |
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
