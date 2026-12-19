# Gielinor

**Gielinor** is the mod's own dimension. It's the only place to find
Wildycraft ores, most Wildycraft creatures and all ten
[structures](Structures-and-Rewards.md).

![Gielinor's Wilderness, with ruins on the Ash plains](images/biome-wilderness.jpg)

## Building the portal

1. **Craft a Portal Activator.** Surround an Iron Sword with eight Paper.
   Crafting it earns **Portal Mage**.

   ![Eight Paper around an Iron Sword make a Portal Activator](images/craft-portal-activator.png)

2. **Build a frame of [Dense Cobblestone](Terrain-Trees-and-Farming.md#dense-cobblestone).**
   Leave an opening 2 blocks wide and 3 blocks tall. The frame can face
   either way, and the corners are optional. A frame with corners uses
   14 blocks.
3. **Use the Portal Activator** on the frame. It isn't used up, so you
   can keep it.

![Lighting a Dense Cobblestone portal with the Portal Activator](images/portal-activation.gif)

![Arriving in Gielinor through the return portal](images/portal-gielinor.jpg)

Stand in the portal for **4 seconds** to travel. Your first trip earns
**Traveler**. To return, step back into the portal you arrived through.

Breaking any part of the frame, or a portal block inside it, removes the
whole portal. Each player has their own portal timer. After arriving, step
out of the portal before using it again.

## Biomes

Gielinor has six biomes. Each one has its own surface block, trees,
creatures and structures.

### Common Forest

Grassy hills of **Gielinor Soil** with oak and Magic trees. This is the
gentlest biome, home to Imps, Unicorns, Turtles, Chinchompas, White
Knights and Green Dragons.

![The Common Forest](images/biome-common-forest.jpg)

**Structures:** Dark Wizards' Circle and Dark Wizards' Tower.

### Common Desert

Dunes of **Gielinor Sand**, which doesn't fall. Watch for Scorpions,
Mummies, Scarab Swarms, Desert Wolves and Desert Lizards. Ugthanki Camels
are the only passive animals here.

![The Common Desert](images/biome-common-desert.jpg)

**Structure:** The Desert Pyramid.

### Wilderness

Gray **Ash** plains with giant Blood Wood trees. This is the most
dangerous biome. Black Knights, Dark Archers, Player Killers, Dark Mages,
Maxed Players, Rogue Archers, Abyssal Demons, Tormented Demons and Red
Dragons roam here.

**Structures:** Wilderness Ruins and the Black Knights' Fortress.

### Fremennik Icelands

Snowfields where water freezes. Dagannoths and the Dagannoth Mother, Rock
Crabs and Blue Dragons live here, alongside vanilla monsters.

![The Fremennik Icelands](images/biome-fremennik-icelands.jpg)

**Structures:** Fremennik Village, the Lighthouse and the Lunar Isle,
which floats high above the snow.

### Morytania

A gloomy land of **Tainted Earth** with giant Blood Wood trees. Tainted
Earth hurts living creatures that stand on it, but it heals undead and
puts out any fire on them. Ghouls and Werewolves spawn here, alongside
vanilla Zombies and Skeletons.

![Morytania](images/biome-morytania.jpg)

**Structure:** The Slayer Tower.

### Volcanic Lands

Black **Basalt** mountains with lava. Lesser, Greater and Black Demons,
Hellhounds and Tormented Demons spawn here.

![The Volcanic Lands](images/biome-volcanic-lands.jpg)

**Structure:** The Volcano.

## Ores

Mithril, Adamantite and Runite ores generate only in Gielinor, and each has
its own height limit:

| Ore | Generates below |
| --- | --- |
| Mithril Ore | Y 60 |
| Adamantite Ore | Y 40 |
| Runite Ore | Y 20 |

See [Metals and Equipment](Metals-and-Equipment.md) for what to make with
them.

## Sleeping and respawning

By default, beds work in Gielinor:

- You can sleep through the night as usual.
- Sleeping sets your respawn point in Gielinor.

Server owners can change this in [Configuration](Configuration.md):

- With `EnableRunescapeSleeping=false`, sleeping no longer skips the night.
- With `EnableRunescapeSpawning=false`, beds in Gielinor explode like
  beds in the Nether. A respawn point already set in Gielinor sends you
  to the Overworld instead.

Gielinor counts as a regular dimension, so worlds where you have visited it
open without the "experimental settings" warning.

## Custom seed

Set `UseCustomSeed=true` and choose a `Seed` to generate Gielinor
independently of the Overworld seed. Any two worlds using the same `Seed`
will generate the same Gielinor.
