# Structures for Gielinor

A plan. None of these exist yet: Gielinor generates terrain, biomes, caves, ores and plants only.

## Approach

- Original builds inspired by each region. No maps, models or layouts copied from RuneScape.
- Data-driven: jigsaw structures from `StructureTemplate` files, with `terrain_adaptation` `beard_thin` for buildings,
  `bury` for crypts and `encapsulate` for whatever lies in caves.
- Each has a biome tag, `#wildycraft:has_structure/<name>`. Vanilla's own `has_structure` and `is_*` tags leave out
  Gielinor's biomes on purpose, so that villages and the like stay away. Adding a biome to one of those brings them back.
- Each has its own loot table, and a test in the `gielinor` QA suite that locates it, visits it and takes a picture.
- Structure files whose format differs belong in `common/versions/<mc>/resources`. `tools/gielinor` can write them.
- Caves are dug before features are placed but after structures are chosen. The classic carvers know nothing of
  structures, so underground rooms need `encapsulate` or walls of their own.

## Quick follow-up: monster rooms

1.6.4 tried 8 times per chunk between Y 0 and 127 to place a dungeon. Vanilla's `minecraft:monster_room` feature still
makes the same room. It needs one placed feature with count 8 and uniform heights 0 to 127, listed in decoration step 3
in `tools/gielinor/features.py`. It is left out for now because it is a structure to a player, with loot. The old
extreme hills extras, single emeralds and infested stone, would suit Troll Country in the same change.

## Roadmap

| Priority | Biomes | Structure | Size | What it is for |
| --- | --- | --- | --- | --- |
| P0 | `misthalin_plains` | River keep and courtyard, in the manner of Lumbridge | Large | A safe landmark near the middle, and where a portal could arrive. Oak Prayer Altar, furnace, anvil, starter chests |
| P0 | `wilderness` | Chaos temple ruins | Small to medium | A Dark Prayer Altar, which has no survival source yet, guarded by undead |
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
| P3 | `fossil_mushroom_forest` | Fossil dig camp | Small | Tents, pits and bone block skeletons |
| P3 | `kharidian_oasis` | Wayfarer pavilion | Small | A well, beds and food on the way through the desert |

## Where to put them

The seed decides where the regions around Misthalin lie (see `GielinorPlanner`), so a landmark that should exist once
needs a place relative to its region, which `GielinorAtlas` could give, and not fixed coordinates. The keep belongs within a few hundred blocks of the origin, which is always dry
land in Misthalin. The mapped volcanoes have craters at a known height, with lava up to 14 blocks above their floor.
