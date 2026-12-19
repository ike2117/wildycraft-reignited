# Getting Started

## Pick the right download

Each release has six jars, one for each loader and Minecraft version pair.
The file name tells you which is which:
`wildycraft-legacy-<loader>-<version>+<minecraft>.jar`.
Jars from releases up to 0.1.1 start with `wildycraft-reignited-` instead.

| Minecraft | Loader | Java | Jar |
| --- | --- | --- | --- |
| 1.20.1 | Fabric Loader 0.20.1 or newer | 17 | `wildycraft-legacy-fabric-…+1.20.1.jar` |
| 1.20.1 | Forge 47 or newer | 17 | `wildycraft-legacy-forge-…+1.20.1.jar` |
| 1.21 – 1.21.1 | Fabric Loader 0.20.1 or newer | 21 | `wildycraft-legacy-fabric-…+1.21.1.jar` |
| 1.21 – 1.21.1 | NeoForge 21.0 or newer | 21 | `wildycraft-legacy-neoforge-…+1.21.1.jar` |
| 26.1.2 | Fabric Loader 0.20.1 or newer | 25 | `wildycraft-legacy-fabric-…+26.1.2.jar` |
| 26.1.2 | NeoForge 26.1.2 or newer | 25 | `wildycraft-legacy-neoforge-…+26.1.2.jar` |

> [!TIP]
> The mod has **no dependencies**. You do not need Fabric API or
> Architectury API. Install the loader, then drop in the mod jar.

## Install

1. Install the loader for your Minecraft version.
2. Put the matching jar in your `mods` folder.
3. Start the game. On the first launch, the mod creates
   `config/wildycraft.properties` (see [Configuration](Configuration.md)).

For multiplayer, install the same jar on the server and on every client.

To build the jars yourself, see [Building](../../README.md#building) in
the project README.

## Finding the content

All Wildycraft items are in the Creative inventory. Type a name such as
`rune` or `godsword` into the search box to filter them.

![Creative search for "rune"](images/creative-search-rune.png)

Two keys are worth learning straight away:

| Key | Action |
| --- | --- |
| <kbd>I</kbd> | Open the RuneScape Inventory for your amulet, ring, gloves and shield ([details](Accessories-and-RuneScape-Inventory.md)) |
| <kbd>L</kbd> | Open advancements. The **Wildycraft** tab tracks your progress ([details](Advancements.md)) |

You can rebind <kbd>I</kbd> under **Controls → RuneScape**.

## A suggested path through the mod

Wildycraft has no quest log, but its advancements follow a natural order.
Here is one way to play it in Survival:

1. **Build a portal.** Craft nine Cobblestone into
   [Dense Cobblestone](Terrain-Trees-and-Farming.md#dense-cobblestone).
   Then surround an Iron Sword with Paper to make a
   [Portal Activator](Gielinor.md#building-the-portal). Build a Dense
   Cobblestone frame with a 2 × 3 opening and activate it.
2. **Explore Gielinor.** Visit six biomes, each with its own monsters,
   resources and structures. See [Gielinor](Gielinor.md).
3. **Mine and smith.** Mithril, Adamantite and Runite ores generate only
   in Gielinor. Smelt them into bars, then make
   [tools, weapons and armor](Metals-and-Equipment.md).
4. **Learn magic.** Craft [runes](Magic.md#runes) from Stone, then craft
   staves to cast spells with them.
5. **Gear up.** Make [jewelry, gloves and shields](Accessories-and-RuneScape-Inventory.md)
   and wear them in the RuneScape Inventory.
6. **Take on the bosses.** Fight demons, dragons, General Graardor and
   K'ril Tsutsaroth, then brave the [Arena of Dreams](Creatures.md#the-arena-of-dreams).
7. **Hunt treasure.** Follow [Clue Scrolls](Structures-and-Rewards.md#treasure-trails)
   and open [Crystal Key](Structures-and-Rewards.md#crystal-keys) chests.

## Differences from the 1.7.10 original

The port aims to behave like the original. Wherever modern Minecraft forced
a change—or the original had a clear bug—it is recorded in the
[porting plan](../../PORTING.md) under the "differences to revisit"
sections. The most visible differences are:

- 1.7.10 **achievements** are now **advancements** with the same names
  and parent order.
- Arrows, Chinchompas and spell blasts are not saved with the world.
  They disappear when their chunk unloads.
- Bosses whose 1.7.10 health exceeds the modern limit of 1,024 take
  proportionally less damage. Each fight still takes the same number of hits.
