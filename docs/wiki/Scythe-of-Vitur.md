# Scythe of Vitur

A slow, heavy, two-handed melee weapon that hits up to three times per swing.
It is still a prototype.

![Holding the Scythe of Vitur](images/scythe.png)

**Getting it:** it can't be crafted or dropped yet. Take it from the Combat
creative tab, or run `/give @s wildycraft:scythe_of_vitur`.

| Stat | Value |
| --- | --- |
| Attack damage | 40 |
| Swing speed | One every 2 seconds |
| Durability | 2031 (repair with netherite ingots) |
| Enchantments | Sword enchantments, except Sweeping Edge |

## How the hits work

A full swing has three hits, worth **100%, 50% and 25%** damage. How many land on
your target depends on its size:

| Target size | Hits taken | Examples |
| --- | --- | --- |
| Small | 1 | Most smaller mobs |
| Medium | 2 | Spiders, Horses, Iron Golems |
| Large | 3 | Ravagers, Camels, bosses |

Unused hits **cleave** onto nearby mobs in front of you.

![Three hits on a large target](images/scythe-hits.png)

## Good to know

- Damage lands a moment (0.4 seconds) after you click, when the blade connects.
- While you hold it, your off hand does nothing (no shield or totem). The Prayer
  Book in your Tome slot still works.
- For the 3D model, turn on **Wildycraft: 3D Scythe** under Options → Resource
  Packs.
- Operators can change a mob's size with
  `/wildycraft scythe set <mob> <small|medium|large>`.
