# Weapons and equipment

The weapons and gear added by WildyCraft Reignited. More will be listed here as
they arrive.

## Optional 3D weapons

Open **Options → Resource Packs** and enable **Wildycraft: 3D Models** to see
all four scimitars, the Abyssal Whip, the Abyssal Tentacle and the Scythe of
Vitur in 3D in either hand. The pack comes with the mod and takes effect
without a restart. If you had **Wildycraft: 3D Scythe** enabled, your choice
carries over.

Weapons use flat sprites by default. Inventory icons, dropped items and items
in frames stay flat with the pack on.

Worn Torva armor and Avernic boots have a few raised plates by default. The
pack replaces them with a full suit of layered plate: a crested helm, bladed
pauldrons, a chest emblem, waist and leg plates, knee guards and stepped boots.
All other armor, tools and the Kraken Tentacle look the same with the pack on
or off. The pack has no effect on combat.

## Ores and metals

| Metal | Ore | Pickaxe needed for the ore |
| --- | --- | --- |
| Mithril | Mithril Ore | Iron |
| Adamant | Adamantite Ore | Mithril or Diamond |
| Rune | Runite Ore | Adamant or Netherite (Diamond isn't enough) |

Each ore drops raw ore, or more with Fortune. Smelt it in a Furnace or Blast
Furnace to get bars. Nine bars or nine raw ores make a storage block.

The ores generate in [Gielinor](Gielinor.md), most of all in the Wilderness. In
Creative, they are in the Wildycraft and Natural Blocks tabs.

## Scimitars and tools

Scimitars are fast one-handed swords: 1.8 swings per second, with the usual sweep
attack. They take every sword enchantment.

| Tier | Scimitar damage | Hatchet damage | Mining speed | Durability | Repair with |
| --- | --- | --- | --- | --- | --- |
| Mithril | 5.5 | 9 | 7 | 500 | Mithril Bar |
| Adamant | 6.25 | 9.5 | 8.5 | 1,750 | Adamant Bar |
| Rune | 7 | 10.5 | 9.5 | 2,250 | Rune Bar |
| Dragon | 7.75 | 11 | 11 | 2,600 | Netherite Ingot |

Craft a Mithril, Adamant or Rune scimitar from three bars and a stick, laid out in a
curve:

| | | |
| --- | --- | --- |
| | Bar | Bar |
| | Bar | |
| Stick | | |

Pickaxes, hatchets, shovels and hoes use the same shapes as Minecraft's own tools.
Dragon scimitars and tools are only in Creative for now, and survive fire and lava.

## Whips

Whips are one-handed, swing 1.8 times per second and reach half a block further
than other weapons. They hit a single target, so they have no sweep attack and
can't take Sweeping Edge.

| Stat | Abyssal Whip | Abyssal Tentacle |
| --- | --- | --- |
| Attack damage | 9 | 9.75 |
| Reach | +0.5 blocks | +0.5 blocks |
| Durability | 3,000 | 3,400 |
| On hit | | 25% chance of Poison I for 4 seconds |

The poison needs a hit that deals damage. Undead mobs and spiders are immune to
it, as to any poison.

To make an Abyssal Tentacle, put an Abyssal Whip and a **Kraken Tentacle** anywhere
in a crafting grid. It keeps the whip's enchantments and name, and starts at full
durability.

No material repairs a whip yet. Use Mending, or combine two of the same kind.

You can't get the Abyssal Whip or the Kraken Tentacle in survival yet. Find them in
the Wildycraft tab in Creative.

## Melee armor

Every piece adds melee damage and melee crit chance. Higher tiers don't protect
better than Netherite; they hit harder. There are no set bonuses, so you can mix
pieces freely.

| Full set | Armor | Toughness | Melee damage | Melee crit chance | Prayer bonus |
| --- | --- | --- | --- | --- | --- |
| Mithril | 15 | 0 | +2% | +4% | 0 |
| Adamant | 17 | 4 | +4% | +8% | 0 |
| Rune | 20 | 8 | +6% | +12% | 0 |
| Dragon | 20 | 8 | +8% | +16% | 0 |
| Fighter | 18 | 6 | +12% | +24% | +3 |
| Bandos | 20 | 10 | +15% | +30% | +5 |
| Torva | 20 | 12 | +20% | +40% | +4 |

| Set | Head | Chest | Legs | Feet |
| --- | --- | --- | --- | --- |
| Mithril to Dragon | Med Helm | Platebody | Platelegs | Boots |
| Fighter | Helm of Neitiznot | Fighter Torso | Obsidian Platelegs | Dragon Boots |
| Bandos | Neitiznot Faceguard | Bandos Chestplate | Bandos Tassets | Primordial Boots |
| Torva | Torva Full Helm | Torva Platebody | Torva Platelegs | Avernic Boots |

Mithril, Adamant and Rune armor is crafted from bars in the usual armor shapes.
The rest is only in Creative for now.

#### Good to know

- The damage bonus works with every melee weapon. Prayers such as Piety multiply
  on top of it.
- Melee crit chance only counts for melee hits, including sweeps. Arrows, thrown
  tridents and spells don't get it.
- Bandos and Torva armor resists some knockback.
- To make the damage bonus weaker or stronger, edit `armorDamageScale` in
  `config/wildycraft/equipment.json` and restart. 1 is normal, 0.5 is half and 0
  turns it off. On a server, change the server's file, and give players the same
  one so their tooltips match.

## Mega rares

The most powerful and hardest to come by items.

### Scythe of Vitur

The **Scythe of Vitur** is a slow, heavy two-handed weapon. It can hit up to
three times per swing.

![Holding the Scythe of Vitur](images/scythe.png)

The scythe is still a prototype. You can't craft it or get it as a drop yet.
Find it in the Wildycraft tab in Creative or run `/give @s wildycraft:scythe_of_vitur`.

| Stat | Value |
| --- | --- |
| Attack damage | 90 (configurable) |
| Swing speed | One swing every 2 seconds |
| Durability | Unbreakable |
| Enchantments | Sword enchantments, except Sweeping Edge |

#### How the hits work

A fully charged swing deals **100%** damage on the first hit, **50%** on the
second and **25%** on the third. Larger targets take more hits.

| Target size | Hits taken | Examples |
| --- | --- | --- |
| Small | 1 | Most smaller mobs |
| Medium | 2 | Spiders, Horses, Iron Golems |
| Large | 3 | Ravagers, Camels, bosses |

Any remaining hits can strike nearby mobs in front of you.

A jump crit counts for all three hits and uses your Crit Damage attribute, which
starts at 150%. Each hit also rolls your Crit Chance on its own.

![A full swing](images/scythe-swing.gif)

![Three hits on a large target](images/scythe-hits.gif)

#### Good to know

- The blade hits 0.4 seconds after you click. Extra attack speed, such as from
  Haste, shortens the delay.
- While you hold the scythe, your off hand is disabled. A Shield or Totem of
  Undying won't work, but a Prayer Book in your Tome slot still does.
- Operators can change how the scythe treats a mob's size with
  `/wildycraft scythe set <mob> <small|medium|large>`.
- To change its damage, edit `attackDamage` in `config/wildycraft/scythe.json`
  and restart. On a server, change the server's file, and give players the same
  one so their tooltips match.

![A swing in first person](images/scythe-swing-first.gif)
