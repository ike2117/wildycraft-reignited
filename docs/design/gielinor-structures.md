# Structures for Gielinor

A plan. The chaos temple ruins, Lumbridge Castle, the villages of Misthalin, the Kharidian Desert and the Fremennik icelands, the Wilderness's obelisks and Cinder Keeps, and monster rooms exist. All else is still to come.

## Approach

- Original builds inspired by each region. No maps, models or layouts copied from RuneScape.
- Data-driven: jigsaw structures from `StructureTemplate` files, with `terrain_adaptation` `beard_thin` for buildings,
  `bury` for crypts and `encapsulate` for whatever lies in caves.
- Each has a biome tag, `#wildycraft:has_structure/<name>`. Vanilla's own `has_structure` and `is_*` tags leave out
  Gielinor's biomes on purpose, so that villages and the like stay away. Adding a biome to one of those brings them back.
- Each has its own loot table, and a test in the `gielinor` QA suite that locates it, visits it and takes a picture.
- No damaged equipment in loot: what a chest holds is new. Rarity and tier keep a chest in its place, not wear.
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
  trees have the placement `wildycraft:away_from_structures`, and so have springs of water and the veins of dirt, gravel, coal, iron and copper. The veins have it with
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
- **Where they stand.** Obelisks and chaos temples share the structure set `wilderness_sites`: one place in each square of 35 chunks. Keeps have `cinder_keep`,
  whose placement `wildycraft:wilderness` (`WildernessPlacement` in Java) looks at the planned land first: there is one wherever there is room for it, at least 35 chunks
  from the next and 7 from any place of the other set. So most Wildernesses have 5 to 7. `ChunkGeneratorMixin` lets `/locate` find them.

## The ground for Lumbridge Castle

Natural banks are too uneven for it. So every world has one square of level ground at the origin, by the Lum, which `LumbridgeSite` describes. The castle
stands on it: see below.

- `LumbridgeSite.find(level)`, or `LumbridgeSite.of(sampler)` before there is any chunk, gives its middle (`x`, `z`), `SURFACE`, the Y of the
  ground's highest block, and `river`, the side with the water. It is null in other dimensions. `middle()` is the first free block in the middle, and
  `covers(x, z, margin)` tells whether a column is in it.
- It reaches from `x - HALF` to `x + HALF - 1`, and the same along Z: 56 x 56 blocks. **Its size is the one number `HALF`**, a multiple of 4.
  `SURFACE` is 68, as in the prototypes, and the river's highest block 62.
- It is in the same place in every world, with its middle at X -12 and Z 0, so that the castle's court is at the origin. The river is always in the east:
  `LumbridgeRiver` draws the Lum past it, whatever the seed. Its bends and its width, and all land beyond the banks, are different in each world.
- The channel `lumbridge` of `wildycraft:landform` levels the planned height and `leeway` keeps the 3D noise from moving it. The ground goes over
  into the land within some 30 to 55 blocks, and within 14 to 18 towards the water.
- Caves and ravines leave it alone from Y 40 up, lakes and trees stay off, and its biome is `misthalin_plains`. Grass and flowers grow on it.
- `./qa/run --quick --tag lumbridge` checks all of that and takes its pictures.

## Lumbridge Castle

Its blocks come from `tools/gielinor/lumbridge_castle.py`: one template of 48 x 39 x 39, with the gate towards the land and a quay with a
landing in the river, which is in the east in the template and in every world.

- **Place.** There is one in every world. The structure set has the placement `wildycraft:lumbridge` (`LumbridgePlacement`), which allows only the chunk in
  the middle of the ground, so there is no spacing or salt. `/locate` knows nothing of such a placement, and `ChunkGeneratorMixin` answers for it.
- **Towards the river.** The castle stands 17 blocks east of the middle of its ground, so that the quay is in the water. The Lum is straight there.
- **Foundations.** They are in the template, down to 3 blocks below the river's surface, as the game cannot tell a bank from a wall that should go on.
  `afterPlace` extends the lowest layer down to the riverbed, up to 24 blocks. The terrain is not shaped for it, which would fill the river.
- **What keeps off.** Its box counts as 12 blocks wider than it is, so that trees, bushes, lakes and the veins near the surface have
  `wildycraft:away_from_structures` for it too. It belongs to the decoration step `vegetal_decoration`, after the ores, springs and disks of its own chunks.
- **Arrival.** The Chronicle arrives in the middle of its court, facing the keep, at X 0 and Z 0. If that spot was built over, `HomeTeleportSpots` looks for the closest one on the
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
wider than 80 blocks or has no other bank, a dock stands in its place. About one world in five has a dock.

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

## The villages of Misthalin

The structure type `wildycraft:village` (`GielinorVillageStructure`) joins pieces at random as vanilla's villages do. `tools/gielinor/misthalin_village.py`
has the square, the lanes and the pools, and `village_buildings.py` the houses. All is in oak, with its bark on every log: another land's villages would have another wood.

- **Where.** In `misthalin_plains`, 320 blocks or more from the middle of Lumbridge and 100 from any Wilderness, where the land is dry and even enough for
  the square and most of what is around it. The structure set tries one place in every 28 x 28 chunks, more than
  vanilla's 34, as few places pass all of that. In 44 of 48 worlds there is a village within 3,300 blocks of the middle, and in 23 within 2,000.
- **Which houses.** The pool `village/misthalin/houses` has 337 draws, with 49 for the church and 14 for nothing. That puts a church in
  about 55% of villages (350 plans, 26.1.2), about as many as have a temple in vanilla's plains. A village has 14 houses on average, and vanilla's 16 on the
  same ground.
- **What is turned down, and when.** The game itself only asks whether the boxes of two pieces collide. Our pieces are a pool element of their own,
  `wildycraft:village_piece` (`VillagePiece`), which asks `VillagePlan` whenever the game wants to try a piece somewhere. If the plan says no, the game tries the next
  one right there. A piece that were taken out of a finished village would leave a bare plot, or a lane that leads nowhere. The plan turns down
  - a house on ground that is too steep or too wet, or in front of which a lane would lie too high,
  - a house with no free block between it and the next, as wall to wall they can shut a player in,
  - a second church. Two villages may each have one, however close they are,
  - a lane that is wet, too steep, or above or below another one at a cliff,
  - a lane with plots of which none has room for the smallest house, or as deep as the game joins no more houses,
  - a branch without room for all its arms,
  - **a lane beside another.** Two lanes that go the same way have their middles 26 blocks or more apart. The smallest house is 11 blocks wide and a lane 7, so
    closer than 18 no house fits between, and there were two roads side by side. Crossings that were joined straight to each other made those: their arms
    started 9 to 14 blocks apart. Nine in ten villages had that, and none of 616 has it now.
- **Ends.** `VillageEnds` takes off lanes at the end that got no house after all, and puts the closing piece where the last house is. Houses that touch a waystone are left out before that.
- **Enough houses.** With fewer than six, all is drawn again, up to 4 times in all. That is rare: 1.03 times on average.
- **Finishing.** `VillageGround` puts foundations below houses, and builds the lamps and the steps of the lanes, which take the height of the ground. Before ground that
  rises by more than a block, the columns of a lane are raised with cobblestone, so that none is more than a block higher than those around it. `VillageLanes` works that
  out from the templates and the bare terrain alone, so it does not matter which chunk is made first.
- **Steps** count the columns at the corners as well, so that a slope aslant becomes joined bands of steps with inner and outer corners, and not rows of single stairs
  that only touch at their edges. `VillageStair` works out each stair from which of its quarters touch a higher column. Dips are filled up, and so are the
  notches in the ragged edge of the track where the lane rises.
- **Footpaths and trees.** `NearbyStructures` counts a village piece by piece, so that trees stand between the houses. A footpath gets one spur to it.
- **The church** has a villager without work beside its Gilded altar, who usually becomes its Monk. The villager is in the template itself, not drawn from a
  pool: the game joins nothing to the last piece of a lane, which left about one church in five empty. The template also says that the villager stands on
  the ground (`OnGround`, `Motion`). Otherwise the first look for work is made in the air, finds no way to any job site, and the altar is forgotten for a while.
  Up to one in seven still misses the altar, as a villager's first steps are random, and may take up another trade. The altar stays free for any other.
- **Its carpet ends before the door.** On a carpet a villager is too high for the door, and got stuck in it.
- **Loot.** Five tables, `chests/misthalin_village_*`, with nothing better than iron.

**Waystones.** That mod adds its building `waystones:village/common/waystone` to vanilla's pools of houses when a server starts, once among 88 draws,
unless its settings turn that off. `VillageWaystones` copies whatever it added for the plains to our pool right after that, so all settings and versions
count here as well. No Waystones class is needed for it but its settings, which only decide whether to log a warning if nothing was added. Set to put one in every village, that
mod looks for the pool `waystones:village/<name>/waystones` when it draws from a pool `village/<name>/houses`, so there is one in our data. The mod's own
code also sees to it that no two of its village waystones are within 100 blocks. A waystone is never left out for its ground, and does not count as a house.

That mod always adds one draw, whatever the pool's others add up to, so the size of our pool decides how much that is. Where a house has no room, the game tries
the next piece that it drew, and that small building nearly always fits. Our houses are larger and have to suit the ground, so that comes up more often, and with 87
draws like vanilla's nearly every village would have a waystone. With 337 it is 55%, against 56% of vanilla's plains (some 300 plans each on the same ground, 26.1.2). Nothing in the code
thins them out: off is still 0%, and set to put one in every village it is nearly all of them. Change the weights of all houses together to move that share.

## The villages of the Kharidian Desert

They are the same structure type with another `VillageStyle`, which says what Java finishes them with: sandstone below houses and lanes, as sand would fall into
caves, and palm for the lamps and for boards over water. `tools/gielinor/desert_village.py` has the pieces, and `desert_buildings.py` the houses: sandstone, lime
and waxed copper domes, with palm as the only wood. They differ from Misthalin's in this:

- **Where.** In `kharidian_desert`, one place in every 24 x 24 chunks. Dunes and cliffs leave fewer places even enough, and with 28 chunks there were half as many on
  as much land. In 27 of 48 worlds there is one within 3,300 blocks of the middle, and in 14 within 2,000.
- **Dunes.** `VillagePlan` keeps lanes off cliffs, and a lane is hardly ever raised by more than 3 blocks, so it bends with the ground. Half of the houses used to be left out
  afterwards, which gave ten in a village. Now it has 14, as in vanilla's desert on the same ground, along half as much lane.
- **Steps of mud bricks.** Sandstone ones looked like gaps in the lane from afar. `VillageStyle` names them.
- **Falling sand.** Sand fell near villages when their chunks were loaded. That was not their work: the game's lava lakes hollow out a room below the sand.
  `FirmLakeFeature` turns the lowest loose block above it, or right above the lake at its rim, into stone or sandstone, for all lakes of Gielinor.
- **The sanctuary** is their church: a Gilded altar below a dome 15 blocks wide, in 53% of villages (266 plans, 26.1.2), and its Monk.
- **A camel** appears on the square, from vanilla's pool.
- **Clothes.** The game looks up by biome what a villager wears that is born, and on 1.20.1 and 1.21.1 also a zombie villager that a structure brings.
  Lands that it does not know count as plains. The data map `villager_types` on NeoForge and `ForgeVillagers` on Forge name the desert and its oases.

**Abandoned villages.** One square in fifty is that of a village without people, as in vanilla's deserts (17 of 811 planned villages). Its jigsaw blocks only ask for pools in
`village/kharidian/zombie/`, so the whole village is made of such pieces: the same buildings, with zombie villagers from vanilla's pool. 1.20.1 cannot redirect pools,
which is why the templates are there twice. The processor list `zombie_kharidian` takes doors and lanterns, puts out the fires and turns some stones into cobwebs, and `VillageGround`
leaves the lanterns off the lamps. In the sanctuary stands the Monk as a zombie, who does not despawn and can be cured. To do without such villages, leave
the second square out of `town_centers` in `pools()` of `desert_village.py`.

**Doors.** Over six of them is a carved stone (`lintel` in `desert_drawing.py`), and so it is over the door of Misthalin's church. A star window was there first, but it
stands in the middle of the wall and a closed door at its face, which left a slot between them. The owner chose the stone over a pierced panel in line with the door.

**Waystones.** As above, but after vanilla's desert, whose waystone is of sandstone. The pool has 278 draws here: 46% of villages have one, as in vanilla's desert on the same ground. Abandoned villages have none, neither vanilla's nor ours. The land's pools must not be named `village/desert/`, or the one for that mod would take the place of
its own for vanilla's desert.

## The villages of the Fremennik

The same again in the snow. `tools/gielinor/fremennik_village.py` has the pieces, `fremennik_buildings.py` the houses, and `fremennik_drawing.py` what they are drawn
with. They look like Rellekka and Neitiznot in Old School RuneScape: low houses of rough upright logs below shallow roofs of boards, whose ends cross like horns. All
of their wood is spruce, as no other tree grows there. They differ from the others in this:

- **Where.** In `fremennik_icelands`, one place in every 28 x 28 chunks. In 48 worlds that gave 101 villages, 0.73 for each square kilometer of that land. In 33 of
  the worlds there is one within 3,300 blocks of the middle, and in 17 within 2,000. Over 192 worlds it is 383 villages, and two worlds in three have one that close.
  They have 14 houses on average, and vanilla's 16 on the same ground. The Peaks are too steep.
- **The houses** differ by their shape. The shrine is a hall with aisles, the smithy has a low room beside a high open forge, the smokehouse is of crossed logs with a
  closed louver and a chimney through the middle of that, the furrier's roof comes down over a gallery, the quarry shed has a single slope, and the hearth house turns its gable to the lane. The seer's house and the
  small hut (still called `turf_hut` in its files) are round, with pointed roofs.
- **Snow.** It lies neither on stairs nor on bottom slabs, so roofs are of those in turns, and rise by half a block for each course. `VillageGround` knows snow as ground,
  sets houses on slopes on piles of logs, and raises lanes with logs and spruce stairs.
- **Round roofs** are rings of spruce stairs, each a whole block higher than the last, with a cap of slabs. They are steeper than the other roofs and have neither ridge nor
  horns. They were of thatch once, mostly dirt path, but the owner found that it looked like dirt.
- **Smoke.** The smithy, the smokehouse, the hearth house and the seer's lodge each have one fire, in a fireplace of field stones, and a hollow chimney from it up through
  the roof (`chimney` in `fremennik_drawing.py`). Its mouth is open and stands at least two blocks above the whole roof, and no roof has any other hole. The fireplace opens
  below a hood that is one block high, so nobody walks into the fire. A chain for a pot hangs down the whole flue: it leaves 6.5 of 16 pixels on either side, enough for smoke but not for a player,
  a grown villager or a grown zombie. Their babies are narrow enough to drop past it. It starts right over the fire, because smoke gets stuck below the end of a chain but not beside one. The fires are drawn with the state
  `signal_fire`, whose smoke rises some 20 blocks instead of 6, without hay below them. Holes over open fires were tried first, but one looked and fell into the houses,
  and then closed stoves below a fire in the ridge, which looked like a hole as well.
- **The market** has four wooden tables below white cloth, with carpets, a pot and a lantern on each, and barrels beside them. Fish as stone buttons on packed ice and whole
  blocks of wool as goods were tried and turned down.
- **Fish** are painted on brown banners, a lozenge and a triangle, along the poles on which they dry. There is no block that looks like a heap of fish.
- **The shrine** is their church: a Gilded altar at the end of the longest hall, 14 blocks high, in 46% of villages (46 of 101 plans, 26.1.2), and its Monk. Its files are
  called `stave_shrine`. The candles stand right beside the altar, as others do not count.

**Abandoned villages** are made as in the desert, with `zombie_fremennik`, and as often.

**Waystones.** After vanilla's snowy villages, whose waystone they share. The pool has 379 draws here: 44% of villages have one, against 42% of vanilla's snowy ones on the
same ground (some 750 plans each, 26.1.2). With 262 it was 54%. Abandoned villages have none.

## The villages of Morytania

After Canifis in Old School RuneScape: pale boards between thick rough logs, on stilts over mud, below wide hipped roofs of dark tiles. `tools/gielinor/morytania_village.py` has
the pieces, `morytania_buildings.py` the houses, and `morytania_drawing.py` what they are drawn with. All of their wood is willow. They differ from the others in this:

- **Where.** In `morytania_forest`, one place in every 20 x 20 chunks: closer than elsewhere, as the land is uneven and wet. In 48 worlds that gave 121 villages, 1.96 for each square
  kilometer of that land. In 32 of the worlds there is one within 3,300 blocks of the middle, and in 14 within 2,000. With 24 chunks it was 22 and 13. They have 12 houses on
  average, and vanilla's taiga 13 on the same ground. The swamp has none.
- **The path** is of gray concrete powder between edges of mud, as the owner picked. The powder falls where nothing holds it and hardens beside water, but only once something next
  to it changes. `VillageGround.settle` runs when everything in a chunk stands, and puts mud in its place where the ground below is not firm, where water is beside it, and in lanes that a
  cave has opened by more than 3 blocks. At the border of a chunk it goes by the terrain and the templates, never by what the next chunk has already built, so the order of chunks
  does not matter. Springs are made after villages and flow later, so `spring_water` keeps 16 blocks off all structures, at any height. Boards of willow lie over water.
  Where a lane rises it has steps of cobbled deepslate. About one column in 200 is mud for these reasons.
- **Boards over water.** The game lowers a lane to the ground only after its rules have looked for water, at the height that the piece was joined at. So `street_morytania` has
  the processor `minecraft:gravity` before them. The lists of the other lands do not, as vanilla's do not, so a sloping lane there may lie in the water without boards.
- **The chapel** is their church, in 50% of villages (61 of 121 plans, 26.1.2): a Gilded altar at the end of a tall eight-sided hall with a turret, and its Monk.
- **The other houses** are a tavern with a terrace, after the Hair of the Dog, a butcher, a counting house, a haberdasher, a smithy, a general store and small cottages on stilts.
- **On the green** are bare trees, a bell, a sign and mushrooms of sandstone and green terracotta. The lamps are of nether brick fences, one block higher than elsewhere
  (`arm` in `VillageStyle`).
- **The people** come from our own pool `village/morytania/villagers`, as often as from vanilla's. Each of them has the tag `wildycraft:morytania_villager`, but the Monk of the
  chapel has not, so that later features can tell them apart. Who is born later has none either. They wear what villagers of a swamp do. There is no iron golem.
- **Monsters.** It is dark below the stilts, so `spawn_overrides` keeps monsters from appearing in the pieces of a village. Around it they do.
- **None are abandoned.**

**Waystones.** After vanilla's taiga, whose waystone they share. The pool has 304 draws here: 45% of villages have one, against 43% of vanilla's taiga on the
same ground (some 400 plans each, 26.1.2). With 379 it was 36%.

## Monster rooms

As in 1.6.4, each chunk tries 8 times between Y 0 and 127 to place a dungeon, in decoration step 3. `MonsterRoomFeature` lets vanilla's
`minecraft:monster_room` build it, and then changes the spawner's mob and the chests' loot table. They keep off Lumbridge and all structures, and do not
have sand for a ceiling.

- **Mobs.** `monster_room` in `tools/gielinor/features.py` lists the mobs of each region with their weights: 75 for the usual one, 15 and 10 for two
  others. A mob of the mod's own only has to be added there. Lands without an entry keep the mob that vanilla picks.
- **Loot.** All regions share `chests/monster_room`: vanilla's dungeon chest with big bones, arrows, weak prayer potions, mithril and a rare adamant bar.
  It has to stay below the chaos temple's.

The old extreme hills extras, single emeralds and infested stone, would still suit Troll Country.

## Roadmap

| Priority | Biomes | Structure | Size | What it is for |
| --- | --- | --- | --- | --- |
| Done | `misthalin_plains` | Lumbridge Castle, on the bank of the Lum | Large | A safe landmark near the middle, and where the Chronicle arrives. Oak Prayer Altar, furnaces, anvil, starter chests. A bridge or a dock beside it |
| Done | `wilderness` | Chaos temple ruins | Small to medium | A Dark Prayer Altar to use in place, a chest, and a swarm of wither skeletons |
| Done | `wilderness`, `wilderness_volcanic` | Obelisk and ruined watchtower | Small | Landmarks to navigate by: see below. Bone and potion loot in the tower. Fast travel is still to come |
| Done | `misthalin_plains` | Villages | Large | Villagers, beds, trades and early loot. The Gilded Prayer Altar in some churches |
| Done | `kharidian_desert` | Villages | Large | The same for the desert, with camels, and now and then an abandoned one with zombies. The Gilded Prayer Altar in some sanctuaries |
| Done | `fremennik_icelands` | Villages | Large | The same for the north, and now and then an abandoned one with zombies. The Gilded Prayer Altar in some shrines |
| Done | `morytania_forest` | Villages | Large | The same for Morytania, after Canifis, without abandoned ones. The Gilded Prayer Altar in some chapels |
| P1 | `morytania_forest`, `morytania_swamp` | Slayer spire | Large | Gothic tower, a home for future slayer monsters |
| P1 | `morytania_swamp` | Burial mounds | Six medium mounds | Crypts with high-value loot, and later the Barrows brothers |
| P1 | `kharidian_desert` | Sandstone pyramid | Large | Trapped corridors and gold |
| P1 | `fremennik_icelands` | Longhall outpost | Medium | Spruce hall with a jetty, and the Helm of Neitiznot's home |
| P2 | `kandarin_woodlands` | Guildhall and windmill | Medium | Enchanting and brewing |
| P2 | `karamja_jungle`, `karamja_volcano` | Jungle shrine and obsidian cavern | Medium | The way down to a future TzHaar city, below the crater |
| P2 | `tirannwn_forest` | Crystal clearing and elven pavilion | Medium | Amethyst, quartz and calcite, enchanting loot |
| P2 | `troll_country` | Stronghold gate | Large | War camp ruins, and later the God Wars Dungeon with Bandos armor |
| P3 | `varlamore_savannah` | Colosseum ruin | Large | Calcite and terracotta amphitheatre |
| P3 | `fossil_valley`, `fossil_tar_swamp` | Fossil dig camp | Small | Tents, pits and bone block skeletons |
| P3 | `kharidian_oasis` | Wayfarer pavilion | Small | A well, beds and food on the way through the desert |

## Where to put them

The seed decides where the lands lie, and each comes again and again, as biomes do in the overworld. So a landmark comes with its biome, through a structure set.
Only the Misthalin around the origin is in the same place in every world, and there alone can something exist once, as Lumbridge Castle does:
see above. Volcanoes have craters at a known height, with lava up to 14 blocks above their floor.
