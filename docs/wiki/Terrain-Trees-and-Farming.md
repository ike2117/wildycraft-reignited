# Terrain, Trees and Farming

Gielinor is built from its own set of blocks. Most of them can be collected
and used anywhere.

![Wildycraft terrain blocks, from Dense Cobblestone to Magic Leaves](images/terrain-blocks.jpg)

## Blocks

| Block | Where it's found | Notes |
| --- | --- | --- |
| Dense Cobblestone | Crafted | The portal frame block ([Gielinor](Gielinor.md#building-the-portal)) |
| Gielinor Soil | Common Forest surface | Can be tilled and supports Magic Saplings |
| Gielinor Farmland | Made by tilling Gielinor Soil | Water hydrates it from farther away than vanilla farmland |
| Gielinor Sand | Common Desert surface | Doesn't fall. One block smelts into **four** Glass |
| Ash | Wilderness surface | — |
| Tainted Earth | Morytania surface | Hurts living creatures that stand on it. Heals undead and puts out any fire on them |
| Basalt | Volcanic Lands surface | — |
| Magic Wood, Blood Wood | Gielinor trees | Two different logs. Each drops itself |
| Magic Leaves, Magic Sapling | Magic trees | Purple leaves. See below |
| Kalphite Sand, Kalphite Hive | Creative only | Unused in world generation, as in 1.7.10 |

### Dense Cobblestone

Craft **nine Cobblestone** in a 3 × 3 grid. With
`EnableAlternateCobbleRecipe=true`, the recipe becomes eight Cobblestone
around an Iron Ingot instead ([Configuration](Configuration.md)).

Crafting your first block earns **Artisan**.

![Nine Cobblestone crafting into Dense Cobblestone](images/craft-dense-cobblestone.png)

## Magic trees

Plant a **Magic Sapling** on Gielinor Soil and wait, or apply Bone Meal.
It grows a trunk six to eight blocks tall with four layers of purple
Magic Leaves. A sapling planted on vanilla Dirt never grows, and if there
isn't enough room above it, it stays a sapling.

![A Magic Sapling growing into a Magic tree with bone meal](images/magic-tree-growth.gif)

### Leaf drops and Bird's Nests

Breaking Magic Leaves can drop a Magic Sapling, a Bird's Nest or both. The
two drops are rolled separately. Shears and Silk Touch drop the leaves
themselves.

| Fortune | Magic Sapling | Bird's Nest |
| --- | ---: | ---: |
| None | 1 in 20 | 1 in 50 |
| I | 1 in 16 | 1 in 40 |
| II | 1 in 12 | 1 in 40 |
| III | 1 in 10 | 1 in 40 |

Natural leaves decay when no log is nearby. Leaves you place never decay.

Right-click with a **Bird's Nest** to open it. It contains one of the
following: Eggs, Wheat, Pumpkin or Melon Seeds, Gold Nuggets, a Golden
Apple, a Sapphire Ring or a Diamond Ring. If your inventory can't hold
the whole reward, nothing happens and you keep the nest.

![Holding a Bird's Nest](images/birds-nest.jpg)

### Wood recipes

| Ingredients | Result |
| --- | --- |
| 1 Magic Wood | 4 Magic Wood Planks |
| 2 Magic Wood Planks, stacked vertically | 4 Magic Wood Sticks |
| Coal or Charcoal above 1 Magic Wood Stick | 8 Torches |
| 2 Iron Ingots above 1 Magic Wood Stick | [Knife](Metals-and-Equipment.md#the-knife) |

Blood Wood can't be made into planks. It's used for Blood Runes
([Magic](Magic.md#runes)).

| Magic Wood → Planks | Planks → Magic Wood Sticks | Stick → 8 Torches |
| --- | --- | --- |
| ![Magic Wood to Planks](images/craft-planks.png) | ![Planks to Sticks](images/craft-stick.png) | ![Stick to Torches](images/craft-torch.png) |

## Farming

Till **Gielinor Soil** with any hoe to make **Gielinor Farmland**. It works
much like vanilla farmland, with these differences:

- **Wider irrigation.** Water up to five blocks away horizontally, and up
  to two blocks higher, keeps it hydrated.
- **Back to soil.** Dry, empty farmland turns back into Gielinor Soil,
  not Dirt. Breaking it or using Pick Block also gives Gielinor Soil.
- **Crops.** Wheat, other crops, melon and pumpkin stems, flowers and
  saplings all grow on it. Melons and pumpkins can grow onto nearby
  Gielinor Soil or Gielinor Farmland.
- **Hoe durability.** Tilling Gielinor Soil costs an unenchanted hoe two
  points of durability, as in 1.7.10. If a block above stops the tilling,
  the hoe takes no damage.

![A farm planted on Gielinor Farmland](images/farm.jpg)

| Seeds planted | A block above stops tilling |
| --- | --- |
| ![Freshly planted seeds](images/farm-planted.jpg) | ![A hoe blocked by a block above](images/farm-blocked-till.jpg) |
