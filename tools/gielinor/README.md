# Gielinor's data files

The dimension's JSON files differ between Minecraft versions, refer to each other and must agree on the order of
features. `generate.py` writes them all, so change the Python and not the JSON:

```sh
python3 -B tools/gielinor/generate.py            # write the files
python3 -B tools/gielinor/generate.py --check    # fail if a file is not what the script writes
```

`python3 -B qa/tests/test_gielinor_data.py` runs the check as a test.

| File | What it holds |
| --- | --- |
| `biomes.py` | The 22 biomes: climate, colours, sounds, plants, mobs, tags |
| `blocks.py` | The logs, leaves, saplings, mushrooms and cinder: block states, models, loot and tags. `GielinorBlocks` in Java registers them |
| `woods.py` | What each wood is made into, from planks to boats, and the prayer altars of all woods. `GielinorWood`, `GielinorBoats` and `WoodenAltars` in Java register them |
| `stones.py` | What Forinthry Cinder is smelted into, and the stairs, walls and so on of that. `ForinthryStone` in Java registers them |
| `obelisk_blocks.py` | The five blocks of the Wilderness's obelisk, which drop nothing and have no recipes. `ObeliskBlocks` in Java registers them |
| `obelisk_textures.py` | A script of its own that paints their textures. Run it after changing it: `generate.py` does not |
| `village_blocks.py` | What villages are built with and players craft: Timbered Plaster and Star Windows of all woods, and Star Windows of stone. `VillageBlocks` in Java registers them |
| `village_textures.py` | A script of its own that paints their textures, and the masks with which Every Compat recolors them. Run it after changing it |
| `features.py` | Ores, lakes, springs, flowers and trees, and `STEPS`, the one order in which all biomes place features |
| `structures.py` | Structures: templates, jigsaw pools, spacing, biome tags and chest loot. `GielinorStructure` in Java places them |
| `chaos_temple.py` | The blocks of the Wilderness's chaos temple |
| `wilderness_obelisk.py` | The blocks of the Wilderness's obelisk |
| `cinder_keep.py` | The blocks of the Cinder Keep, the Wilderness's watchtower |
| `lumbridge_castle.py` | The blocks of Lumbridge Castle. Its mix of stones is drawn at random from a fixed seed: one draw more or less changes all that come after it. Java builds the bridge and the dock beside it (`LumbridgeBridgeLayout`) |
| `misthalin_village.py` | The villages of Misthalin: the square, the lanes, the pools and how often each house is drawn. In Java, `GielinorVillageStructure` places them, `VillagePlan` says which pieces may stand where, and `VillageGround` finishes them |
| `village_buildings.py`, `village_drawing.py` | The blocks of their houses, and what those are drawn with |
| `desert_village.py` | The villages of the Kharidian Desert, in palm, like those of Misthalin. Also the abandoned ones with zombies: the same pieces once more in `zombie/`, with pools of their own, and `WEAR`, which takes their doors and lights and adds cobwebs. What Java finishes the villages of a land with is in `VillageStyle`, which has to match |
| `desert_buildings.py`, `desert_drawing.py` | The blocks of their houses, and the round domes, arches, cloth and sandstone that those are drawn with |
| `fremennik_village.py`, `fremennik_buildings.py`, `fremennik_drawing.py` | The villages of the Fremennik, low houses of spruce logs and boards, made like those of the desert, with abandoned ones as well |
| `morytania_village.py`, `morytania_buildings.py`, `morytania_drawing.py` | The villages of Morytania after Canifis, houses of willow on stilts. Their villagers come from a pool of their own, with a tag |
| `village_pieces.py` | What all villages are put together from: houses on their ground, lanes, jigsaw blocks and pools. A `Style` says how those of one land differ |
| `names.py` | Which blocks are the mod's own, so that `palm_planks` gets its namespace |
| `nbt.py` | A small writer for the binary format of templates |
| `surface.py` | Surface rules: what the ground is made of |
| `terrain.py` | Dimension, dimension type, noise settings, density functions, carvers |

Where the lands lie is not here but in Java. There is no map: `GielinorClimate` turns the noises `gielinor_temperature` and
`gielinor_humidity` into lands, as a standard Minecraft world does, so all but one of them lie at random. The exception is Misthalin around
X 0 and Z 0, where every player arrives, with the ground for Lumbridge Castle and the river beside it in the same place in each world. `GielinorLands` puts that,
Fossil Island (`FossilIslands`), the volcanoes (`GielinorVolcanoes`), the oases and the rivers of lava on top of the climate. Both the biome source and the terrain
(`wildycraft:landform`) ask it. The sizes of the lands follow from the limits in `GielinorClimate` and the two noises. The test `gielinor.region_sizes` measures
them, so run it after a change to either. The caves are in the `world.carver` package.

Where two lands meet without water between them, `GielinorLands` mixes their columns in patches over about 100 blocks, and the heights of
both go over into each other. `GielinorGround` has the heights.

## Rules to keep

- A new feature goes into `STEPS` once. If two biomes placed the same two features in opposite orders, the world would
  not load.
- A feature's place within its step is part of its seed in every biome. A new one in the middle of a step changes the plants and
  ruins of all lands that use a later one. Give it a step that is empty, or put it at the end if the biomes' own orders allow
  that. The test `gielinor.steady_seeds` has the places of all features.
- Chests never hold damaged equipment. The test `test_no_damaged_loot` checks it.
- Troll Country has no `ore_dirt` and `ore_gravel`, which would leave holes in its bands of rock.
- Vanilla's features in `STEPS` follow the order of vanilla's own biomes, which `place()` adjusts for 26.1.2. Otherwise a
  data pack that mixes biomes of both could not be loaded. The test `gielinor.mixed_biomes` checks this in the game.
- Emeralds have step 5 (`strongholds`) to themselves, before the other ores, as no biome used it. They only go into
  `MOUNTAINS` in `biomes.py`: lands with at least a quarter of their ground above Y 105.
- Saplings grow the features `planted_<tree>` (`PlantedTreeFeature` in Java), which use the same shapes as the worldgen but none of its
  features, so a change to them moves nothing in any world. `TreePlan` clears only the saplings of the same kind under the tree's own trunk.
- Oaks are made of vanilla's oak, giant mushrooms stand on its stems, and the ground is its blocks, but for the Wilderness's
  cinder. Add a block only where vanilla has nothing that would do, as players have to store it.
- The three parts of Fossil Island are biomes, and `FossilIslands` decides where each lies: around a heart of its own, with borders that `GielinorLands`
  bends and in which each part has patches of its own. The pools and channels of its tar
  swamp are the channel `tar` of `landform`, which follows the noise `gielinor_tar`. `surface.py` has numbers for the same noise. Change both.
- The biome source sees only the planned height of the ground, which the 3D noise then changes. So `terrain.py` keeps ground that is planned
  under water under water (`shallows`) and lets no land rise steeply out of the sea (`coast`). Without that there was dry sand in the
  biome of the sea below Troll Country. The test `gielinor.dry_sea` checks it.
- Trees are made of ordinary logs with rings on their ends, as Minecraft's are. The blocks with bark on all sides are for builders, and
  the state `bark` of the mod's logs is only there for trees that older versions grew.
- The trees of most regions are a "grove" (`GROVES` in `features.py`, `GroveFeature` in Java). The seed decides where each
  stands, and it looks only at the ground and never at other trees. Where two meet, `TreeMerge` decides by the blocks
  alone. That keeps a wood the same in whatever order its chunks are finished. The test `gielinor.groves` checks it.
  Misthalin, the Wilderness and Fossil Island still place theirs one by one, as `GielinorTreeFeature` does.
- A grove's undergrowth (`Thicket` in Java) tries each column once, with a plant that depends on the column alone, and
  `TreeMerge` takes out the whole plant if a tree or its vine needs any part of it. Vines give way to all of a tree's other parts.
- The fog of Tirannwn, Morytania, the Wilderness and the Fremennik is `mist` in `biomes.py`: where it begins, ends, and ends in the sky. Only 26.1 and later read it
  from the biome. The Java class `GielinorFog` has the same numbers for the older versions. Change both. `test_gielinor_data.py` compares them.
  `daylight` (tint and strength), `clouds` and `cloud_end` have no counterpart there. The particle `second` comes from `GielinorAmbience`.
- The same lands also show their fog from outside. `DistantFog` in Java and the shader `distant_fog.glsl` draw it, with the numbers and colors
  of the biomes. A land with a new `mist` needs an entry in `GielinorFog`, and more than seven need more room in the shader.
- `gielinor_beach`, `gielinor_river` and `gielinor_ocean` have a plain look and no sound. On the client, `GielinorAir` in Java gives them the fog, the sky,
  the light, the particles and the sounds of the lands around, less and less from 48 to 128 blocks out. So a land needs nothing in these files for
  its rivers and coasts. They have to stay the last three in the enum `GielinorBiome`. The tests `gielinor.every_shore` and `gielinor.river_air` check it.
- The Fremennik Peaks are where the noise's erosion is low, away from the sea (`GielinorLands.peaks`). `GielinorGround` makes them high, `GlacialCliff` has the rock and ice
  of their walls, and `ice` in `surface.py` the ice on the ground, which `SnowCover` keeps free of snow.
- Footpaths are not noise. `FootpathPlanner` in Java gives most cells of 900 blocks one path that begins where two lands meet, `LumbridgeFootpaths` those from
  the castle, and `Footpaths` ends one that would come close to another. The feature `footpath` lays each chunk's part of them as the very last step, so that
  nothing grows or falls on them afterwards. It is in no biome of Karamja or Fossil Island (`PATHLESS` in `biomes.py`).
- `../sounds/arctic.py` makes the sounds of the Fremennik lands from noise and simple waves, and checks them for clicks and clipping.
- Tirannwn's rivers are narrower than others because `GielinorGround` brings their banks closer. Drier land
  would do that too, but breaks them up into ponds.
- The oases are hollows in the desert at places that `GielinorOases` picks from the seed. It says where their biome is, and the
  channel `oases` of `landform` lowers the ground, which `offset.json` adds to the density function `land`. What the ground is made of
  follows from its height, in `surface.py`.
- The level ground for Lumbridge Castle (`LumbridgeSite` in Java) is the channel `lumbridge` of `landform`, which `offset.json` adds last of all, and
  `leeway`, which limits the 3D noise there in `levelled()` in `terrain.py`. Everywhere else that limit is beyond any density, so it changes nothing.
- The dimension is 384 blocks high from Y 0 (`MIN_Y` and `HEIGHT` in `terrain.py`), so its caves, ores and lava keep their heights
  from the bottom. Only the mountains use what is above Y 256: Troll Country, the inland fells of the Fremennik and the volcanoes. The
  tests `gielinor.height`, `gielinor.peaks` and `gielinor.summit` check it. `CLOUDS` in `terrain.py` only reaches 26.1 and later. The Java
  class `GielinorSky` has the same number for the older versions. Change both.
- Troll Country's steps are the channel `terraces` of `landform`, which follows the density function `slopes` and also stretches the
  mountains, after the steps, so that these keep broad ledges. The bands on its
  walls come from the feature `troll_rock`, as the surface rule `steep` only knows slopes to the north and the east. It is the
  very first feature, and also does the edges of the chunks beside its own, or veins of ore would depend on their order.
- Snow falls on a chunk before its neighbours have their trees. `SnowCover` moves it when a tree reaches over, and the feature
  `snow_drift` comes after `freeze_top_layer`, so that both leave the same snow.
- A new wood goes into `WOODS` in `woods.py` and `GielinorWood.ALL`, which gives it its whole set, an altar, Timbered Plaster and a Star Window. It needs its
  textures and names, and its tones in `village_textures.py`. New leaves go into `COMPOST` and `GielinorBlocks.LEAVES`.
- `woods.py` can write vanilla's own files, with `minecraft` as the namespace. Compare them with those in Minecraft's jar after a change.
- The blocks of `stones.py` are for builders and structures. They are not in `BLOCKS` in `blocks.py`, whose `ground` grows plants. A recipe is named after
  what it makes, and those for a stonecutter after what they take as well, so that none overwrites another.
- The chaos temple, the obelisk and the Cinder Keep draw random numbers for their wear. One draw more or less changes every stone after it.
- The obelisk and the chaos temple share the structure set `wilderness_sites`, so that they never meet. The Cinder Keep has a set of its own, as there are more of
  them. Its placement `wildycraft:wilderness` spreads them by the land and keeps off one other set, so a new landmark of the Wilderness should go into one of the two.
- `data/waystones/` holds a pool for the villages of each land, for the optional mod Waystones, which finds it by its name: `village/misthalin/houses` with
  `waystones` for the last word. Those of another land need one like it, and `VillageWaystones` in Java has to know their houses. Nothing uses them without that mod.
  Never name the pools of a land as vanilla does, such as `village/desert/`: that mod has its own by those names, which ours would replace.
- `VILLAGER_TYPES` in `biomes.py` says what villagers that are born in a land wear. `ForgeVillagers` in Java says the same for 1.20.1, which has no file for it.
- Compressed templates are compared by what is in them, as not every Python compresses alike.
- A new wood of vanilla's goes into `VANILLA` in `woods.py` and `WoodenAltars.planks`, which gives it an altar, Timbered Plaster and a Star Window. It needs its
  tones in `village_textures.py`. Until then its planks make those of oak.
- No tree reaches farther than 7 blocks from its trunk, and a feature may not ask for
  a biome more than 12 blocks outside its chunk.
- Magic leaves and smouldering stone have a second layer that is drawn at full brightness. Each version has its own word for that, so their model
  is written once for each.
- Name blocks, not `#minecraft:air`, in predicates: 1.20.1 does not have that tag.
- The script does not remove files. After renaming something, delete the old file.
- `dimension` lists the biomes in the order of the enum `GielinorBiome`. The game refuses any other.
- Look at the result: `./qa/run --quick --suite gielinor` draws a map, a cut through the caves and every region.

## Terrain curves

The type `wildycraft:terrain_curve` (`TerrainCurve` in Java) stands for the overworld's offset, factor and jaggedness
curves. The game builds them with its own `TerrainProvider`, so no file of Minecraft's is copied into this repository.
Keep it that way.
