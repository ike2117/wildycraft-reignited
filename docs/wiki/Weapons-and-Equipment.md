# Weapons and equipment

The weapons and gear added by WildyCraft Reignited. More will be listed here as
they arrive.

## Mega rares

The most powerful and hardest to come by items.

### Scythe of Vitur

The **Scythe of Vitur** is a slow, heavy two-handed weapon. It can hit up to
three times per swing.

![Holding the Scythe of Vitur](images/scythe.png)

The scythe is still a prototype. You can't craft it or get it as a drop yet.
Find it in the Combat tab in Creative or run `/give @s wildycraft:scythe_of_vitur`.

| Stat | Value |
| --- | --- |
| Attack damage | 90 (configurable) |
| Swing speed | One swing every 2 seconds |
| Durability | 2,031 (repair with Netherite Ingots) |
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
- For the 3D model, turn on **Wildycraft: 3D Scythe** under Options → Resource
  Packs.
- Operators can change how the scythe treats a mob's size with
  `/wildycraft scythe set <mob> <small|medium|large>`.
- To change its damage, edit `attackDamage` in `config/wildycraft/scythe.json`
  and restart. On a server, change the server's file, and give players the same
  one so their tooltips match.

![A swing in first person](images/scythe-swing-first.gif)
