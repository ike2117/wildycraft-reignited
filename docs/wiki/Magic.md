# Magic

Magic in Wildycraft runs on **runes**. Craft runes from Stone and make a
**staff** for the spell you want; each cast consumes runes from your
inventory.

![A Mystic Fire Staff firing a spread of 15 blasts](images/staff-burst.gif)

## Runes

Every rune uses the same pattern: **eight Stone around one center item**.
The center item decides which rune you get and how many.

![Eight Stone around a Ghast Tear make 16 Soul Runes](images/craft-soul-runes.png)

| Rune | Center item | Runes made |
| --- | --- | ---: |
| Air Rune | Feather | 20 |
| Water Rune | Snowball | 20 |
| Earth Rune | Dirt | 20 |
| Fire Rune | Torch | 20 |
| Body Rune | Raw Chicken | 20 |
| Mind Rune | Book | 2 |
| Cosmic Rune | Glowstone Dust | 4 |
| Death Rune | Bone | 4 |
| Nature Rune | Oak Sapling *(Oak only)* | 4 |
| Law Rune | Ender Pearl | 8 |
| Blood Rune | Blood Wood *(not Magic Wood)* | 15 |
| Soul Rune | Ghast Tear | 16 |
| Soul Rune | Nether Star | 32 |
| Astral Rune | Astral Shards | 8 |
| Astral Rune *(optional)* | Nether Quartz | 1 |

The Nether Quartz recipe works only with `useQuartzRecipe=true`
([Configuration](Configuration.md)).

### Astral Shards

Put a Nether Star and a [Knife](Metals-and-Equipment.md#the-knife)
anywhere in a crafting grid to get **4 Astral Shards**. The knife loses one
durability and stays in the grid. Astral Shards also drop from Suqahs and the
[Dream bosses](Creatures.md#the-arena-of-dreams).

![A Nether Star and a Knife make Astral Shards](images/craft-astral-shards.png)

## Staves

Staves work like bows. **Hold right-click to charge**, then release to cast.
Each blast costs one durability. The bow enchantments **Power**, **Punch**
and **Flame** work on staves. **Infinity does not**: runes are always used
up in Survival.

![Drawing a Fire Staff](images/staff-draw.jpg)

### Elemental staves

Each element comes in three tiers. Every cast uses one rune of that element.

| Staff | Recipe | Durability | Extra damage |
| --- | --- | ---: | ---: |
| Fire, Ice, Air or Earth Staff | Ender Pearl, matching rune, Ender Pearl over two Sticks | 300 | — |
| … Battlestaff | The staff over two Blaze Rods | 400 | +20 (Earth: +25) |
| Mystic … Staff | Diamond, Battlestaff, Diamond over six Gold Ingots | 6,000 | +30 (Earth: +35) |

**Mystic staves fire a spread of 15 blasts.** They need at least 80% charge
and use one rune for every three blasts.

![A Fire Staff blast hitting an iron golem](images/magic-blasts.jpg)

### Special staves

| Staff | Runes per cast | Durability | Spell |
| --- | --- | ---: | --- |
| Body Staff | Body, Water and Earth | 200 | Weaken |
| Death Staff | Death and Soul | 200 | Smoke Blitz (Wither) |
| Blood Staff | Soul and Blood | 200 | Blood Blitz (heals you) |
| Ancient Death Staff | Death and Soul | 6,000 | Smoke Blitz, 15-blast spread |
| Ancient Blood Staff | Soul and Blood | 6,000 | Blood Blitz, 15-blast spread |
| Polypore Staff | Fire Rune and a mushroom (brown first, then red) | 200 | Polypore Strike (Poison) |
| Lunar Staff | 1 Astral Rune for 4 random elemental blasts | — | Air, Earth, Fire or Ice |
| Freeze Staff | 1 Water Rune | — | Places Ice on the block face you right-click |

How to get them:

- **Body, Death and Blood Staves:** craft with Ender Pearls, the matching
  rune and a Diamond on Sticks. Craft a Death Staff with a Blood Rune to
  turn it into a Blood Staff, or a Blood Staff with a Death Rune to turn it
  back.
- **Ancient staves:** craft a Death or Blood Staff above two **Ancient
  Staff Pieces**, dropped by Mummies.
- **Polypore Staff:** craft with Ender Pearls and a Fire Rune, a Diamond on
  a Stick, with Brown Mushrooms on both sides.
- **Freeze Staff:** craft with an Ice Staff, a Diamond and a Blaze Rod in a
  column, with Water Runes on both sides.
- **Lunar Staff:** dropped by the [Dream bosses](Creatures.md#the-arena-of-dreams).

![Creative search for staves](images/creative-staves.png)

![A Freeze Staff placing ice](images/freeze-staff.jpg)

## Spell effects

| Spell | Effect on hit |
| --- | --- |
| Fire | Sets the target on fire for 5 seconds |
| Ice | Slowness VI |
| Air | Strong knockback that lifts the target |
| Earth | A small explosion |
| Weaken | Weakness. Stronger against targets that hit harder |
| Smoke Blitz (Death) | Wither XI |
| Polypore Strike | Poison XI |
| Blood Blitz | Heals you by a twentieth of the damage dealt |

Spell damage counts as magic. Armor still reduces it, but the
[Bandos melee bonus](Metals-and-Equipment.md#armor) doesn't apply. Blasts
that hit a block disappear and drop nothing.

Casting each spell for the first time earns an advancement, such as
**Fire Wizard** for Fire Blast. See [Advancements](Advancements.md).

## Dispensers

Put **Air, Water, Earth or Fire Runes** in a dispenser and it fires the
matching blast. Each shot uses one rune. Air blasts from a dispenser have
strong knockback, just like the staff.

![Four dispensers firing elemental blasts](images/dispensers.jpg)

## Magic-boosting gear

Several items add to magic damage:

- The **Super Magic Potion** ([Food and Ranged](Food-Fishing-and-Ranged.md#potions))
- **Mystic**, **Subjugation**, **Moonclan** and **Lunar** armor
  ([Accessories](Accessories-and-RuneScape-Inventory.md#armor-sets-with-combat-bonuses))
- The **Amulet of Magic** and **Seer's Ring**

All of these bonuses add together.
