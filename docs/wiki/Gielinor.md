# Gielinor

Gielinor is a dimension of its own, with 19 biomes laid out like the regions of
RuneScape and with the caves of Minecraft 1.6.4.

![Autumn woods in Kandarin](images/gielinor-kandarin.jpg)

## Getting there

There is no portal yet. An operator, or anyone in a world with cheats, can go
there with a command:

```
/execute in wildycraft:gielinor run tp @s 0 100 0
```

The way back is `/execute in minecraft:overworld run tp @s 0 100 0`.

**Switch to Creative mode first**, with `/gamemode creative`. Both commands drop you from
Y 100, and the ground is some 30 blocks further down, which kills a player in
Survival mode.

Existing worlds get the dimension the next time they are opened. Minecraft may
then warn once that the world uses experimental settings. It says that about
dimensions from any mod.

You can sleep in Gielinor and set your spawn there. Nether portals do not work.

## The map

Every world has the same regions in the same places, give or take a few hundred
blocks, but its own coasts, borders, hills and rivers.

![Map of the regions around the middle, 6,600 blocks across](images/gielinor-atlas.png)

| Where | Region | What to expect |
| --- | --- | --- |
| Middle | **Misthalin** | Plains and light woods along the River Lum. The world's middle is always dry land here, and no cave or lake opens within 8 blocks of it. |
| North | **Wilderness** | Ash wastes of tuff, gravel and basalt with crooked dead trees, under a grey sky. No animals, and the richest Mithril, Adamantite and Runite. |
| Far north | **Volcanic Wilderness** | Basalt, blackstone, veins of magma and craters with lava. The same rich ores. |
| Northwest | **Troll Country** | High, snowy mountains with extra coal, iron and Mithril. A spur of them, White Wolf Mountain, runs south between Misthalin and Kandarin. |
| Far northwest | **Fremennik Icelands** | Snowy spruce coast and small islands. |
| West | **Kandarin** | Oak woods in autumn colours, with extra coal. |
| Southwest | **Tirannwn** | Tall, misty evergreens over moss, with amethyst geodes below. |
| Far west, over the sea | **Varlamore** | Golden savannah with horses and llamas, and tablelands with cliffs of red and white bands. |
| East, over the River Salve | **Morytania** | Mort Myre in the south, a wide bog of shallow pools, and a dark forest in the north. |
| Southeast | **Kharidian Desert** | Dunes, banded sandstone cliffs and husks, extra gold, and green banks along the River Elid. |
| South, an island | **Karamja** | Jungle around a volcano with a lake of lava in its crater. Extra gold. |
| Northeast, an island | **Fossil Island** | Mycelium and giant mushrooms. |

About 2,800 blocks from the middle the map ends, and from 3,400 on the climate
decides: the same biomes turn up in new places, in every direction.

![Mount Karamja's crater](images/gielinor-volcano.jpg)

![Cliffs in the Kharidian Desert](images/gielinor-desert.jpg)

To find a biome, use `/locate biome wildycraft:karamja_volcano` while you are in
Gielinor. Data packs and other mods can use the tag `#wildycraft:is_gielinor`
and those for single regions, such as `#wildycraft:is_wilderness`.

## Caves

Caves are dug the way Minecraft 1.6.4 dug them: tangles of round tunnels and
rooms with lots of solid stone in between, deep ravines, and lava from Y 10
down. There are no cheese or noodle caves, aquifers, deepslate or large ore
veins. The world is 256 blocks high and its bottom is at Y 0.

![A ravine deep below Misthalin](images/gielinor-cave.jpg)

With the same seed, the caves run exactly where 1.6.4 had them, wherever there
is ground for them to run through. Ravines have the old shape and number but not
the old places.

Ores are where they were in 1.6.4, too, with four newer ones:

| Ore | Height | Best |
| --- | --- | --- |
| Coal | 0 to 127 | More in Kandarin and Troll Country, from Y 30 |
| Iron | 0 to 63 | More in Troll Country, from Y 64 to 180 |
| Gold | 0 to 31 | More in the desert and on Karamja, from Y 10 to 64 |
| Lapis lazuli | 0 to 30 | Around Y 15 |
| Redstone, diamond | 0 to 15 | |
| Copper | 16 to 96 | |
| Mithril | 10 to 60 | More in the Wilderness and Troll Country |
| Adamantite | 5 to 36 | More in the Wilderness and under Karamja's volcano |
| Runite | 2 to 18 | More in the Wilderness |

Lakes of water and, less often, lava lie on the ground and in caves. There are
no monster rooms, villages or other structures yet.
