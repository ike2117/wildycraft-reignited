# Metals and Equipment

Wildycraft adds three metals: **Mithril**, **Adamant** and **Rune**. Each
makes a full set of tools and armor. Stronger gear, such as Dragon, Bandos
and the godswords, drops only from creatures.

## Ores, bars and storage blocks

![Mithril, Adamantite and Runite ores with their storage blocks](images/metal-blocks.jpg)

| Ore | Pickaxe needed | Smelts into | Storage block |
| --- | --- | --- | --- |
| Mithril Ore | Iron or better | Mithril Bar | Block of Mithril |
| Adamantite Ore | Diamond or better | Adamant Bar | Block of Adamant |
| Runite Ore | Diamond or better | Rune Bar | Block of Rune |

- **Finding ore.** All three ores generate only in
  [Gielinor](Gielinor.md#ores). Each ore has its own maximum height.
- **Mining.** Breaking an ore with a weaker pickaxe destroys it and drops
  nothing. Storage blocks drop with any pickaxe.
- **Smelting.** A regular furnace turns one ore into one bar and gives 1 XP.
  Blast furnaces don't accept Wildycraft ores.
- **Storage blocks.** Nine bars craft into a block, and a block crafts back
  into nine bars.

![Crafting nine bars into a storage block, then back into bars](images/metal-crafting.gif)

Mining Runite Ore earns **Expert Miner**. Smelting it earns
**Expert Smelter**. See [Advancements](Advancements.md).

## Tools and weapons

Each metal makes a longsword, pickaxe, hatchet, shovel and hoe. The recipes
use the vanilla shapes, with bars in place of ingots. The longsword uses the
vanilla sword shape.

| Metal | Durability | Mining speed | Longsword damage |
| --- | ---: | ---: | ---: |
| Mithril | 500 | 7 | 10 |
| Adamant | 1,000 | 10 | 17 |
| Rune | 2,000 | 14 | 35 |
| Dragon *(drop only)* | 3,000 | 25 | 55 |

Longsword damage shows a fully charged, non-critical hit against an
unarmored target, including the player's base damage.

Pickaxe tiers matter for the Wildycraft ores:

- A **Mithril Pickaxe** can mine Mithril Ore.
- An **Adamant** or **Rune Pickaxe** can mine all three ores.

![Mining Runite Ore with a Rune Pickaxe](images/mine-rune-pickaxe.jpg)

## Armor

Each metal makes a Med Helm, Platebody, Platelegs and Boots.

![Rune, Bandos and Dragon gear in third person](images/armor-showcase.gif)

| Set | Armor, head to feet | Health bonus | Special |
| --- | --- | --- | --- |
| Mithril | 2 / 7 / 5 / 2 | — | — |
| Adamant | 3 / 8 / 6 / 3 | — | Absorbs extra damage from attacks that armor can block |
| Rune, Rune (t), Rune (g) | 4 / 9 / 7 / 4 | +20 for the full set | The trimmed (t) and gold (g) versions come from [Treasure Trails](Structures-and-Rewards.md#treasure-trails) |
| Black, White | 2 / 6 / 5 / 2 | +20 for the full set | Dropped by Black and White Knights |
| Dragon *(drop only)* | 5 / 10 / 8 / 5 | +40 for the full set | Absorbs extra damage, like Adamant |
| Bandos *(drop only)* | 6 / 14 / 10 / 6 | +32 for the full set | Absorbs extra damage, like Dragon. +38% melee damage for the full set. The pieces are the Bandos Chestplate, Tassets and Boots |

### Health boosts

Some armor pieces add **Health Boost**. Each piece's tooltip shows its
bonus, and those bonuses add up across the pieces you wear. A full Rune set
adds 20 health, which is 10 extra hearts. The server refreshes the effect
about once per second. After you take off the last piece, the bonus can
last up to 10 seconds longer.

Server owners can turn the bonus off with `EnableHealthBoosts=false`
in [Configuration](Configuration.md).

### Damage reduction compared

The Adamant, Dragon and Bandos sets reduce damage further on top of their
armor points. For a hit of 20 that armor can block:

| Wearing | Damage taken |
| --- | ---: |
| Full Adamant | 2 |
| Full Dragon or Bandos | 0.4 |

Damage that bypasses armor, such as Super Poison, ignores this reduction.

## Special weapons

These weapons cannot be crafted. Most drop from the creatures listed below,
while a few are Creative only. See [Creatures](Creatures.md) for where to
find each creature.

![Creative search for godswords](images/creative-search-godsword.png)

| Weapon | Damage | Effect | Dropped by |
| --- | ---: | --- | --- |
| Bandos Godsword | 90 | 1 in 4 hits makes the target take 20% more damage for 15 seconds | General Graardor |
| Zamorak Godsword | 90 | 1 in 4 hits slows the target | K'ril Tsutsaroth |
| Saradomin Godsword | 90 | 1 in 4 hits heals you by a fifth of the damage dealt | — *(Creative only)* |
| Armadyl Godsword | 90 | 1 in 10 hits deals up to four times its damage, plus a random bonus | — *(Creative only)* |
| Zamorakian Spear | 26 | Every hit inflicts Super Poison II for 5 seconds | K'ril Tsutsaroth |
| Granite Maul | 45 | Launches the target up and away from you | Gargoyle |
| Abyssal Whip | 75 | — | Abyssal Demon |
| Sword of the Abyss | 75 | — | Abyssal Demon |
| K'ril Tsutsaroth's Cleaver | 67 | — | K'ril Tsutsaroth |
| Suqah Cleaver | 45 | — | Suqah |
| Fremennik Blade | 19 | — | Dagannoth, Dagannoth Mother |
| Balmung | 26 | Deals 3 to 7 times its damage to Dagannoths | Dagannoth Mother |
| Silverlight | 6.5 | Knocks down a Tormented Demon's shield for 60 seconds | Delrith, White Knight |
| Wolfbane Dagger | 7 | Hits a Werewolf in human form without making it transform | Ghoul |
| Chaotic Longsword | 125 | — | Maxed Player |
| Drygore, Promethium and Primal Longswords | 205 / 305 / 505 | — | — *(Creative only)* |

The 1.7.10 mod used these very large numbers. Its bosses had health to
match, so the port keeps them unchanged.

![A Dragon Platebody with a Granite Maul, held in third person](images/armor-dragon-maul-3p.jpg)

> [!NOTE]
> On 26.1.2, the Granite Maul has a 3D model when held. On 1.20.1 and
> 1.21.1, it shows as a flat icon, like most items.

## The Knife

Two Iron Ingots above a [Magic Wood Stick](Terrain-Trees-and-Farming.md#wood-recipes)
make a **Knife**. Use it as a crafting tool:

![Two Iron Ingots over a Magic Wood Stick make a Knife](images/craft-knife.png)

- Knife + Nether Star → 4 Astral Shards ([Magic](Magic.md#astral-shards))
- Knife + a filled Box Trap → butchers the creature inside ([Creatures](Creatures.md#box-traps))

Each use costs one durability, and the knife stays in the crafting grid
until it breaks.
