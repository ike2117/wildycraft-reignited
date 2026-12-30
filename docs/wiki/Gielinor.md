# Gielinor

Gielinor is a dimension of its own, with 22 biomes laid out like the regions of
RuneScape and with the caves of Minecraft 1.6.4.

![Maples among the oaks of Kandarin](images/gielinor-kandarin.jpg)

## Getting there

Hold **The Chronicle**, a blue spellbook, and use it. Your character draws a
circle with chalk, sits down in it and reads, and after about 13 seconds the
light of the book takes you to the court of [Lumbridge
Castle](#lumbridge-castle) in Misthalin. Use it again in Gielinor to go back to
the exact spot you left, in whatever dimension that was.

- The book is in the creative tabs. It cannot be crafted yet.
- You need solid, dry ground under you and room to stand.
- Walking, jumping, attacking, switching to another item or taking damage breaks
  off the reading. You can start again at once.
- After a teleport the book cannot be used for five minutes. Leaving the game or
  dying does not shorten that. In Creative mode there is no wait.
- Teleporting within Gielinor keeps your way back. Dying, or leaving Gielinor
  without the book, loses it.
- Without a way back, or if the spot is no longer safe, the book finds a safe
  place nearby, your bed or respawn anchor outside Gielinor, or the world's spawn.
  If none of these is safe, you stay where you are. That costs nothing, and the
  book remembers your way back.

A server can keep the book from working in some dimensions with
`barredDimensions` in `config/wildycraft/home_teleport.json`, or with the data
pack tag `#wildycraft:home_teleport_blocked` for dimension types. The book then
takes nobody from there or back there. Barring Gielinor only closes the way in:
whoever is there already can still leave.

An operator, or anyone in a world with cheats, can also go there with a command:

```
/execute in wildycraft:gielinor run tp @s 0 100 0
```

The way back is `/execute in minecraft:overworld run tp @s 0 100 0`.

**Switch to Creative mode first**, with `/gamemode creative`. Both commands drop you from
Y 100, and the ground is some 30 blocks further down, which kills a player in
Survival mode.

Worlds without the dimension get it the next time they are opened. A world that
already had Gielinor when it was only 256 blocks high should be made anew.
Minecraft may then warn once that the world uses experimental settings. It says
that about dimensions from any mod.

You can sleep in Gielinor and set your spawn there. Nether portals do not work.

## The map

You always arrive in Misthalin. What lies around it depends on the world's seed.
Two to five of eight lands border on it, some with a long border and some with a
short one, and in about two of five worlds one side of Misthalin is open
coast. The other lands lie behind the neighbours, within some 2,800 blocks of
the arrival point, and beyond them the mainland goes on into the wild lands on
several sides. So the desert may begin beside Misthalin in one world, and be a
long walk through Kandarin and Varlamore in the next.

One rule holds everywhere: cold lands and hot ones are never side by side. Regions
that belong together, such as the two halves of the Wilderness or of Morytania,
stay together. Another holds for Karamja and Fossil Island: they are always islands in the open
sea, a boat trip away from any other land.

![Six worlds, each 7,200 blocks across, with the arrival point in the middle](images/gielinor-seeds-near.png)

The table explains the colours. The map below it shows the second of these worlds, seed 42,
from closer up.

| On the maps | Region | What to expect |
| --- | --- | --- |
| Light and dark green, around the red cross | **Misthalin** | Plains and light woods along the River Lum. The middle of the map is always dry land here, and no cave or lake opens within 8 blocks of it. [Lumbridge Castle](#lumbridge-castle), where the Chronicle arrives, is in this land. |
| Grey | **Wilderness** | A dark warzone of Forinthry Cinder, a burnt ground that a pickaxe digs, in broad areas of cinder and dark rock, with charred dead trees that still smoulder in places, some bleached ones, clustered craters, trenches, dry chasms and, rarely, a whole skeleton. Smoke hangs in the air, and cracks in the ground glow with lava. There is a way out of every hole. No animals, and the richest Mithril, Adamantite and Runite. |
| Dark red, on the side of the Wilderness away from the snow | **Volcanic Wilderness** | Basalt and blackstone with leaning spires, embers in the air, craters full of lava, and rivers of it that run down from the volcanoes into the Wilderness. The same rich ores. |
| White | **Troll Country** | The highest land of all: bare mountains with peaks up to about Y 300, that rise in steps like Trollheim: walls with level bands of olive, grey, dark and brown rock, ledges with snow on them from about Y 100 up, jagged crags, boulders and a few pines. Extra coal, iron and Mithril. Where they border on Misthalin, White Wolf Mountain stands on that border and reaches into it. |
| Pale blue | **Fremennik Icelands** | A storm that never ends: low dark clouds, mist, snow that the wind drives past, and the wind itself, with ice that groans far away. Snowy coast and small islands, old blue ice between the drifts and the bare grey rock, and pines that the wind has bent or killed. |
| Slate blue | **Fremennik Peaks** | High mountains in the middle of the Icelands, up to about Y 310, of nearly black rock with long tongues of ice on their walls. Passes run between them, low enough to walk through, but one hardly sees farther than 90 blocks. Goats, wolves and strays, emeralds, and extra coal, iron and Mithril. |
| Orange | **Kandarin** | Green oak woods with copper-red maples among them, mossy rocks, grey roads and patches of blue flowers. Extra coal. |
| Teal | **Tirannwn** | A secluded old forest behind a wall of evergreens: huge elder trees with a roof of leaves high over your head, dark pines between them, cool mist that hides all that is farther than some 95 blocks, narrow rivers, and small hidden glades with teal mushrooms, pale rocks and, rarely, a magic tree. Amethyst geodes below. |
| Olive and very dark green | **Morytania** | Two dark lands with mist on the ground. Mort Myre is a wide muddy bog of shallow pools with knotted roots, fallen logs, weeping willows and reeds, and bubbles that rise and burst. The Haunted Woods have brambles, dark stones and dead trees that claw at the sky, between others whose flat roof shuts out the light. Where the two meet, the River Salve runs all along the border to Misthalin. |
| Sand | **Kharidian Desert** | Dunes, clusters of cacti, banded sandstone cliffs and husks, and extra gold. Oases lie out in the sand: ponds in a green hollow with date palms, flowers and melons, which passes through dry scrub into the dunes. |
| Bright green with a red dot | **Karamja** | A thick jungle around a tall, almost bare volcano with a lake of lava in its crater: straight, bent and twin palms, some with vines on them, over young trees, bamboo, ferns and broad leaves. Extra gold. Always an island in open sea. |
| Gold | **Varlamore** | Golden savannah with wide, flat-topped trees, a few cypresses, sunflowers, tulips and poppies, weathered standing stones, horses and llamas, and tablelands with cliffs of red and white bands. |
| Purple, pink and near black | **Fossil Island** | Always an island, with a narrow beach with palms around three large parts: a forest of giant mushrooms, a verdant valley of tall trees, and a tar swamp of mud, murky pools and winding channels, with sulliusceps, bleached dead trees and the ribs of something huge. Small mounds in the forest and the valley. |

The Wilderness, Morytania, Tirannwn and the Fremennik lands have fog of their own. You can see it from outside too: it lies over
the land up to some 40 blocks above the ground, thickens toward the inside, and drifts slowly. Most shader packs leave out the fog of the game, so while
one of Iris or Oculus is on, this fog is also the one around you above ground, and as solid in the distance as the game's. It stays close to the ground, just as it
does when seen from outside, so from high up on a mountain you can often see farther than without a pack. It is drawn after the pack is done, so its colours may not quite match
the pack's sky, and a pack that keeps the game's fog shows both. Sodium, or Iris without a pack, changes nothing.

Oaks here have shapes of their own, but are made of Minecraft's oak. All leaves can be composted.

### Woods to build with

Willow, yew, maple, palm, magic, bleached and charred wood each have a full set of their own: planks, stairs, slabs, fences,
fence gates, doors, trapdoors, signs, hanging signs, boats, boats with chests, stripped logs, wood and stripped wood. On
Minecraft 26.1.2 there are shelves, too. There are no buttons or pressure plates of them.

The recipes are Minecraft's, starting with four planks from a log, and an axe strips the logs. The planks and logs also work in any
recipe that takes any wood, also mixed with others. Each wood makes a [Prayer Altar](Prayer.md#prayer-altars) of its own.

Charred wood has burnt already. Fire and lava leave it alone, and it is no fuel and makes no charcoal. The others burn like Minecraft's
woods.

### Forinthry Stone

Smelt Forinthry Cinder from the Wilderness in a furnace to get Forinthry Stone, one for one. It is a warm, dark stone for
building, and any pickaxe digs it.

| Block | How to make it |
| --- | --- |
| Forinthry Stone | Smelt Forinthry Cinder |
| Forinthry Bricks | 4 Forinthry Stone in a square make 4 |
| Cracked Forinthry Bricks | Smelt Forinthry Bricks |
| Forinthry Pillar | 2 Forinthry Stone, one above the other, make 2 |
| Chiseled Forinthry Stone | 2 Forinthry Stone Slabs, one above the other, make 1 |
| Smouldering Forinthry Bricks | 8 Forinthry Bricks around a Magma Block make 8 |
| Smouldering Chiseled Forinthry Stone | 4 Chiseled Forinthry Stone beside a Magma Block, above, below, left and right, make 4 |

The stone and the bricks each have stairs, slabs and walls with Minecraft's usual recipes. A stonecutter makes all but the cracked
and smouldering blocks from Forinthry Stone, and stairs, slabs, walls and the chiseled stone from Forinthry Bricks. It takes no cinder.

The embers of the smouldering blocks pulse slowly and can be seen in the dark. They give no light, so mobs still spawn around
them, and they do not burn you. Magma lies in the Wilderness, too.

### Saplings

Willow, yew, maple, palm and magic leaves drop saplings, and sticks, as often as Minecraft's oak leaves do. Fortune
helps, and shears or Silk Touch bring the leaves instead. The saplings need the same ground, light and bone meal as
Minecraft's, grow into the trees you see in Gielinor, and grow in any dimension with enough light. A single sapling is
enough, even for the thick trunks, but it needs room for the whole tree. Where there is none, it stays a sapling and tries
again later. A thick trunk takes the place of saplings of its own kind beside it, but never of others. Palms also grow on
sand, where some become the leaning palms of the coast. Saplings can be composted, burnt as fuel and put in flower pots.

A magic sapling is another matter. Its leaves drop one in 100 instead of one in 20, and it grows ten times as slowly:
some 44 bone meal on average instead of 4 or 5, or some 2 hours 40 minutes of waiting instead of a quarter of an hour.

### Magic trees

A magic tree stands alone in a glade of Tirannwn. They are rare: some 150 blocks of forest lie between one and the next. Its
round crown is full of small stars that twinkle, and some sink from it and fade. They shine at night, too, but give no
light, so monsters can still appear below them. Shears or Silk Touch bring the leaves home, and they go on twinkling there.

![A magic tree in Tirannwn](images/gielinor-magic-tree.jpg)

![The world with seed 42 around the arrival point, 6,600 blocks across](images/gielinor-atlas.png)

### The lands beyond

The mapped lands pass into the wild lands without a border: on most sides you can
walk there, and on others there is a sea to cross. The same biomes return there as lands of their own, but for those of Karamja and Fossil Island,
typically some 750 blocks wide and often several thousand. The climate groups them:
ice and snow in one direction, desert, savannah and jungle in another, and woods,
swamps and plains between the two. Close to the mapped lands the climate is that of the
nearest region, so the snow usually goes on beyond Troll Country.

![The same six worlds, 24,000 blocks across](images/gielinor-seeds-far.png)

Chunks that were generated by an earlier version of the mod keep their old land.
Where new chunks meet them, the ground can change abruptly.

![Mount Karamja's crater](images/gielinor-volcano.jpg)

![Cliffs in the Kharidian Desert](images/gielinor-desert.jpg)

To find a biome, use `/locate biome wildycraft:karamja_volcano` while you are in
Gielinor, or `wildycraft:kharidian_oasis` for the nearest oasis. Data packs and other mods can use the tag `#wildycraft:is_gielinor`
and those for single regions, such as `#wildycraft:is_wilderness` or `#wildycraft:is_fossil_island`.

## Caves

Caves are dug the way Minecraft 1.6.4 dug them: tangles of round tunnels and
rooms with lots of solid stone in between, deep ravines, and lava from Y 10
down. There are no cheese or noodle caves, aquifers, deepslate or large ore
veins. The world is 384 blocks high, from Y 0 to Y 383, so there are no
negative heights.

![A ravine deep below Misthalin](images/gielinor-cave.jpg)

With the same seed, the caves run exactly where 1.6.4 had them, wherever there
is ground for them to run through. Ravines have the old shape and number but not
the old places.

Ores are at the heights they had in 1.6.4, too, with a fifth more veins of gold,
lapis lazuli and diamond, and five newer ones:

| Ore | Height | Best |
| --- | --- | --- |
| Coal | 0 to 127 | More in Kandarin, Troll Country and the Fremennik Peaks, from Y 30 |
| Iron | 0 to 63 | More in Troll Country and the Fremennik Peaks, from Y 64 to 290 |
| Gold | 0 to 31 | More in the desert and on Karamja, from Y 10 to 64 |
| Lapis lazuli | 0 to 30 | Around Y 15 |
| Redstone, diamond | 0 to 15 | |
| Copper | 16 to 96 | |
| Emerald | 20 and up | The higher, the more, up to Y 200. Only in Troll Country, the Fremennik Peaks and the volcanic lands of Karamja and the Wilderness |
| Mithril | 10 to 60 | More in the Wilderness, Troll Country and the Fremennik Peaks |
| Adamantite | 5 to 36 | More in the Wilderness and under Karamja's volcano |
| Runite | 2 to 18 | More in the Wilderness |

Lakes of water and, less often, lava lie on the ground and in caves.

## Lumbridge Castle

One castle stands in every world, on the bank of the river Lum in Misthalin and
within some 650 blocks of the middle of the map. The Chronicle takes you to its
court. `/locate structure wildycraft:lumbridge_castle` points to it.

- **The chapel.** It is on the ground floor of the keep, across the court from the gate.
  Below the golden star stands an [Oak Prayer Altar](Prayer.md#prayer-altars).
- **The smithy.** In the court, with two furnaces, an anvil and a crafting table.
- **The chests.** The one in the smithy holds coal, iron, torches, food and worn
  tools. The one in the chapel holds bones, candles, books, food and now and
  then a prayer potion.
- **The wall.** Stone steps lead up to it from the court, to the left of the keep.
- **The landing.** Follow the paving past those steps, along the left side of the keep, to the
  arch of the river tower. Steps inside the tower lead down to a small landing on the river,
  and straight on is the terrace behind the keep.
- **The bridge.** A paved path leads from the gate past the castle to a timber
  bridge over the Lum, with a roofed house in its middle. Boats fit below it.
  Longer bridges also have a place to fish, and all but the shortest a landing with two boats.
- **The dock.** Where the river is too wide for a bridge, the path ends at a dock
  with a shed, a fish stall, a crane and boats.
- **The fishing rods.** Each place to fish has a barrel with three of them.
- No monsters appear inside, on the bridge or on the dock. There are no beds.

## Chaos temples

Ruined temples stand in the Wilderness, about one for every 450 by 450 blocks
near the middle of the map and fewer in the wild lands. They keep to level
ground away from lava, and never stand in the Volcanic Wilderness.
`/locate structure wildycraft:chaos_temple` points to a place within some 40
blocks of one, though not always of the closest.

- **The altar.** On the steps at the far end stands a [Dark Prayer
  Altar](Prayer.md#prayer-altars). Use it where it is: it drops nothing when
  it is broken. Explosions do not harm it.
- **The guards.** Twelve wither skeletons fill the temple soon after you come
  near. While you are inside, a new one appears every five seconds as long as
  fewer than twelve are left, by day and by night. They do not follow you far.
  Once you leave, all of them come back. In Peaceful there are none. With the
  game rule for mob spawning (`doMobSpawning`, or `spawn_mobs` from 26.1) off,
  no new ones appear.
- **The chest.** It stands at the end of the aisle to the right of the altar,
  behind the steps. It holds bones, prayer potions, Mithril and Adamant, with
  a small chance of a Rune Bar or Dragon Bones.

## Obelisks and Cinder Keeps

Two smaller landmarks stand in the Wilderness and the Volcanic Wilderness, on level ground away from lava. They never stand beside each other or
beside a temple. `/locate structure wildycraft:wilderness_obelisk` and `/locate structure wildycraft:cinder_keep` point to a place within some 40
blocks of one.

- **The obelisk.** Four posts with violet lanterns around a square of glowing tiles. It does nothing yet. Its Eye Runestones, Trident Runestones, Inlay
  Tiles, Violet Lanterns and Obelisk Capstones drop nothing when they are broken, not even with Silk Touch, and cannot be crafted. They are in the
  creative inventory.
- **The Cinder Keep.** A ruined watchtower. Go in through the gate in front and take the stairs: first to the watch room, with a brewing stand,
  and from there to the top. The chest there holds bones, prayer potions, super restores and brewing supplies. Nobody guards it.

There are no monster rooms, villages or other structures yet.
