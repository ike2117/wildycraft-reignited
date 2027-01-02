# WildyCraft Reignited

A hard fork of the Wildycraft mod for Minecraft 1.7.10, brought to modern Minecraft versions.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Modernization: current Minecraft/loader APIs (including Architectury API) and new features |
| `legacy` | Faithful port of the 1.7.10 mod with no extra runtime dependencies |

> [!NOTE]
> **You are on `main`.** Redesigns, modern Minecraft/loader APIs (including Architectury API), and new features belong here.

## Wiki

The [player wiki](https://github.com/ike2117/wildycraft-reignited/wiki) covers both lines. Reignited's pages are in [docs/wiki](docs/wiki/Home.md).

## Releases

Both lines publish to the same releases page. Titles, tags and jar names say which is which:

- [Legacy releases](https://github.com/ike2117/wildycraft-reignited/releases?q=Wildycraft+Legacy&expanded=true): tags `legacy-vX.Y.Z`, jars `wildycraft-legacy-…`
- [Reignited releases](https://github.com/ike2117/wildycraft-reignited/releases?q=Wildycraft+Reignited&expanded=true): tags `reignited-vX.Y.Z`, jars `wildycraft-reignited-…`

Legacy releases up to 0.1.1 are tagged `vX.Y.Z` and their jars are named `wildycraft-reignited-…`.

## Targets

Built with [Stonecutter](https://stonecutter.kikugie.dev/) and Architectury Loom (ready to add additional Minecraft versions as needed):

| Minecraft | Loader | Java | Runtime Dependencies |
| --- | --- | --- | --- |
| 1.20.1 | Forge | 17 | Architectury API, [Curios API](https://modrinth.com/mod/curios), [Apothic Attributes](https://modrinth.com/mod/apothic-attributes) and [Placebo](https://modrinth.com/mod/placebo) |
| 1.21.1 | NeoForge | 21 | Architectury API, [Curios API](https://modrinth.com/mod/curios), [Apothic Attributes](https://modrinth.com/mod/apothic-attributes) and [Placebo](https://modrinth.com/mod/placebo) |
| 26.1.2 | NeoForge | 25 | Architectury API, [Curios API](https://modrinth.com/mod/curios), [Apothic Attributes](https://modrinth.com/mod/apothic-attributes) and [Placebo](https://modrinth.com/mod/placebo) |

Apothic Attributes is required: Strength-type prayers and melee armor add to its crit chance (see [Prayer](#prayer)). Placebo is its library. The full Apotheosis mod is not needed.

## Prayer

Reignited adds a quick-prayer system with a Prayer skill from level 1 to 99.

- **Training.** Right-click a bone (anything in `#wildycraft:prayer_bones`) to bury it for Prayer XP, or use it on a **Prayer Altar** for more: one click offers every matching item you carry. Bone blocks, blaze rods and blaze powder can only be offered at an altar. Better bones drop from certain mobs killed by a player (see the [wiki](docs/wiki/Prayer.md#levelling-up)). Each level raises your maximum Prayer points by one.
- **Recharging.** Right-click a Prayer Altar with an empty hand (or anything that isn't a bone) to restore your points to full.
- **Altar styles.** Oak gives 2 times the burying XP. Gilded gives 2.5 times, plus 0.5 for each lit candle beside it (up to 3.5). Dark gives 3.5 times, and each offering has a 50% chance not to be used up. There is one like the Oak altar for each of Minecraft's woods and Gielinor's, and only these can be crafted: surround a bone block on the sides and below with five planks, with gold ingots in the top corners and white wool between them. Other mods' planks make the Oak altar, or one of their own wood if [Every Compat](https://modrinth.com/mod/every-compat) is installed, which is optional. Gilded and Dark altars are Creative only for now. A Gilded altar needs Silk Touch to move, and a Dark altar never drops. Each faces you when placed.
- **The Prayer Book.** Craft it from a book, a gold ingot, two bones and lapis lazuli, then use it to put it in the **Tome** accessory slot (added through Curios). Prayers only work while it is there.
- **Activating.** With the book equipped, a prayer orb appears next to your inventory. Left-click it to turn your selected preset on or off, scroll over it to change presets, and right-click it to open the book. *Toggle Quick-Prayer* and *Open Prayer Book* are also available as key bindings (unbound by default, under Gameplay in Controls). The orb next to the hotbar shows your points. It fades out while prayers are off, pulses red when points run low, and flashes when they run out.
- **The book screen.** The left page holds a 4×4 grid of 16 prayers, and the right page holds five named presets. Click prayers to add them to the selected preset. Conflicting prayers are cleared for you: only one overhead, an advanced prayer replaces the basic stat prayers, and the basic melee, ranged and magic prayers exclude each other. The page shows the preset's drain rate and how long your points will last.
- **Drain.** Active prayers drain points per minute. At 0 points they switch off. Taking the book out of the Tome slot also switches them off.
- **Prayer bonus.** `wildycraft:prayer_bonus` is a player attribute that equipment can carry like attack damage (it shows in the item's attribute tooltip and in Apothic Attributes). Vanilla gear has none. As with Old School RuneScape's drain resistance of 60 + 2 × bonus, drain is multiplied by 30 / (30 + bonus): +30 halves it, +60 cuts it to a third. The bonus counts from -15 (double drain) to +300.
- **Devotion.** An enchantment for anything Unbreaking can go on, up to level III, that adds +1 Prayer bonus per level on top of the item's own bonus (an item with -2 and Devotion III gives +1). It is in the enchanting table. On 1.21.1 and 26.1.2 it counts in any equipment slot; on 1.20.1 it counts in the slot the item is normally worn or held in.
- **Restore potions.** Prayer potions restore 7 + ¼ of your Prayer level in points, Super restores restore 8 + ¼ and cure all harmful effects, and Prayer regeneration potions restore 1 point every 3 seconds for a minute. Each has four doses: drinking one leaves the next lower dose and the last leaves a glass bottle. Put partly drunk potions of one kind in a crafting grid to decant them into full ones, with the leftover doses and empty bottles kept in the grid. They have no brewing recipes yet, but a Monk sells two of the three kinds, and some chests in Gielinor hold potions.
- **Monk.** A villager without work who finds a free wooden or Gilded Prayer Altar becomes a Monk. Dark altars do not count. Monks buy charcoal, honeycomb, amethyst shards and glow ink sacs, and sell Prayer potions, Big Bones, Ender Bones, Prayer regeneration potions and a book of Devotion III (see the [wiki](docs/wiki/Prayer.md#monk) for the prices). The churches, sanctuaries, shrines and chapels of Gielinor's villages have a villager who usually becomes one.

| Prayers | Effect |
| --- | --- |
| Attack, Strength, Defence, Ranged, Magic | Five stat prayers with three tiers each that upgrade as you level: melee damage, melee crit chance, damage reduction, ranged damage and magic damage |
| Rapid Heal | Heals half a heart every 4 s, but only while the `naturalRegeneration` game rule is on and your food bar is at least 18; uses some hunger |
| Protect from Magic / Missiles / Melee | 40% less damage of that type; shown above your head to other players |
| Retribution | Deals magic damage to enemies within 3.5 blocks when you die |
| Redemption | When a hit leaves you below 10% health, heals up to 5 hearts and uses all your points |
| Smite | Your hits drain the other player's Prayer points |
| Chivalry, Piety, Rigour, Augury | Stronger melee, ranged and magic prayers that combine damage, crit chance and defence |

**Damage types.** The damage type tags `#wildycraft:prayer_melee`, `#wildycraft:prayer_ranged` and `#wildycraft:prayer_magic` decide which protection prayer and damage bonus applies. Magic mods can add their damage types to `#wildycraft:prayer_magic` (`#c:is_magic` is included when present).

**Critical hits.** Strength-type prayers only help melee hits: a direct hit with your fists or with an item that adds attack damage in the main hand, including sweeps and spear charges. Other held items (a bow, a stick), arrows, thrown tridents, spells, thorns and Retribution never get the bonus. The melee crit chance of [armor](#equipment) (`wildycraft:melee_crit_chance`) follows the same rule and adds to the prayer's. The prayer adds its chance to Apothic Attributes' crit chance for as long as it is active, and armor for as long as it is worn, so it shows on the attribute, and Apothic rolls each hit by its own rules, charged or not, grounded or jumping. While any other damage rolls for a crit, Wildycraft takes only its own modifiers out, so crit chance from gear still works on it. The one exception is Retribution, which never crits, whatever your crit chance. Wildycraft never changes other mods' modifiers.

## Equipment

- **Metals.** Mithril, Adamantite and Runite ore drop raw ore that smelts into Mithril, Adamant and Rune bars. The ores generate in [Gielinor](#gielinor). Mithril ore needs an Iron pickaxe, Adamantite ore Mithril or Diamond, and Runite ore Adamant or Netherite; Diamond is not enough.
- **Scimitars and tools.** Mithril, Adamant and Rune scimitars, pickaxes, hatchets, shovels and hoes are crafted from bars and sticks. A scimitar takes three bars and a stick in a curve and swings 1.8 times per second, with a sword's sweep and enchantments. Dragon ones are Creative only.
- **Melee armor.** Seven tiers: Mithril, Adamant and Rune, which are crafted from bars, and Dragon, Fighter, Bandos and Torva, which are Creative only. None defends better than Netherite. Instead, every piece adds melee damage and melee crit chance, from +2% and +4% for a full Mithril set to +20% and +40% for Torva, and some add Prayer bonus. There are no set bonuses, so mix pieces as you like.
- **How armor adds up.** The damage bonuses of all pieces are added together and apply to any melee weapon, from any mod. Prayers such as Piety multiply the result. Melee crit chance is the attribute `wildycraft:melee_crit_chance`; it only counts for melee hits (see [Critical hits](#prayer)).
- To make the armor's damage bonus weaker or stronger, set `armorDamageScale` in `config/wildycraft/equipment.json` (1 by default, from 0 to 10) and restart. On a server, players need the same setting for their tooltips to match.
- **Whips.** The Abyssal Whip (9 damage) and Abyssal Tentacle (9.75) are one-handed, swing 1.8 times per second and reach half a block further than other weapons. They strike one target: no sweep and no Sweeping Edge. The tentacle's hits have a 25% chance to poison for 4 seconds (Poison I). No material repairs a whip, but Mending works, and so does combining two of the same kind.
- **Abyssal Tentacle recipe.** Combine an Abyssal Whip with a Kraken Tentacle in any crafting grid. Enchantments, name and other data are kept, and the durability starts over. The whip and the Kraken Tentacle are Creative only until something drops them.
- **Scythe of Vitur (prototype).** A slow, heavy melee weapon: 90 attack damage (set `attackDamage` in `config/wildycraft/scythe.json` to change it), one full swing every two seconds. It never wears out, and neither do scythes from worlds made when it still did. It takes every sword enchantment except Sweeping Edge. A fully charged swing has three hits worth 100%, 50% and 25%. Medium mobs such as Spiders, Horses and Iron Golems take two of them, and large ones such as Ravagers, Camels and bosses take all three. Hits the target does not take cleave onto the nearest mobs in an arc three blocks wide in front of you, skipping armor stands, allies, your mount and fellow passengers, players you may not harm, and pets that are yours or theirs. If the first hit is blocked or refused, the others are lost.
- A jump crit multiplies all three hits by your crit damage, an Apothic Attributes stat that starts at 150%: at 200% crit damage, a large target takes 180 + 90 + 45 with the default damage. If another mod changes, forces or prevents the crit of the first hit, the other hits follow it. A part of a multipart mob, such as the Ender Dragon's head, takes no jump crits, as in vanilla, but other mobs that the swing goes on to do. Crit chance is separate: Apothic rolls it for each hit on its own, on top of a jump crit.
- A click starts the swing, its sound and the two-second cooldown. The hits land together 0.4 seconds (8 ticks) later, when the blade connects. The charge, a jump crit and a sprint hit go by the moment of the click. The swing hits nothing if, before it lands, you or the target die or change dimension, you put that scythe away, or the target gets more than two blocks out of your reach. Attacks during that time do nothing. A click that the target or another mod refuses, such as in a protected area, starts no swing and no wait on the server.
- Like any weapon, the scythe goes through one cooldown when you switch to it, and rises into view while it does. A swing during that time brings it up at once.
- Extra attack speed, from Haste or other mods, shortens that delay, the swing, the slash and the sound by the same amount, down to a delay of one tick. Minecraft plays no sound at more than twice its speed, so past that (a delay under 4 ticks) the sound peaks up to three ticks after the hit. Attack speed below the scythe's own only lengthens the cooldown.
- After a hit, only the attacker sees crimson drops scattered across each target. Each drop marks one hit that dealt damage to that target. The drops fade after a second and hide with the HUD.
- The scythe is two-handed. While you hold it, the item in your off hand stays there but does nothing: no blocking, using, placing, luring animals, totem, attributes or enchantments. It works again as soon as you switch weapons. The Prayer Book's Tome slot still works. A scythe in the off hand gives nothing.
- It cannot be crafted or dropped: take it from the Combat creative tab or use `/give @s wildycraft:scythe_of_vitur`.
- For 3D scimitars, the Abyssal Whip, the Abyssal Tentacle and the Scythe of Vitur in hand, enable **Wildycraft: 3D Models** under Options → Resource Packs. Torva and Avernic boots have raised plates by default, and the Neitiznot helms and Primordial boots have small raised wings, with or without the pack. Babies and small armor stands wear only the flat armor. The pack replaces the plates with a full suit of layered plate: a crested helm with short side blades, bladed pauldrons with inlaid gems, a chest emblem, waist lames, tassets, knee guards and stepped boots. It also animates both abyssal weapons. By default these weapons use flat sprites. Inventory icons stay flat either way. If you enabled **3D Scythe**, the new pack stays enabled.
- A mob's size is the volume of its standing hitbox (width × width × height): medium from 1.75 cubic blocks and 0.8 blocks wide, large from 6 cubic blocks and 1.2 blocks wide. Poses do not change it; babies, slimes and scaled mobs count as big as they are. Anything mods tag as a boss (`#c:bosses`, `#forge:bosses`) is large, and a mob with several hitboxes counts them all.
- `/wildycraft scythe inspect <entity>` and `/wildycraft scythe inspect type <mob>` tell anyone how many hits a mob takes and why. Operators change it with `/wildycraft scythe set <mob> <small|medium|large>`, `clear`, `list` and `reload`. The settings, including the limits above, are in `config/wildycraft/scythe_targets.json`, which the first `set` creates. They win over all tags.
- Data packs can override how many hits a mob takes with the entity type tags `#wildycraft:scythe_single_hit_targets`, `#wildycraft:scythe_medium_targets` (two hits) and `#wildycraft:scythe_large_targets` (three; the Wither and the Warden by default).

## Gielinor

A dimension with the caves of Minecraft 1.6.4 and 22 biomes after RuneScape's regions. You always arrive in Misthalin, at Lumbridge Castle. All around it the seed decides, as in any Minecraft world: lands lie at random, grouped by climate, and go on without an end. Where two of them touch, they blend into each other. The [wiki](docs/wiki/Gielinor.md) has maps.

- **Getting there.** Use **The Chronicle**, a blue spellbook. Your character draws a chalk circle, sits down in it and reads until its light takes them to the court of [Lumbridge Castle](docs/wiki/Gielinor.md#lumbridge-castle) in Misthalin, which takes about 13 seconds. Used in Gielinor, it takes you back to the exact spot and dimension you left. It is in the creative tabs, or use `/give @s wildycraft:chronicle`; it cannot be crafted yet.
- **The Chronicle's rules.** You need solid, dry ground and room to stand. Walking, attacking, switching items or taking damage breaks off the reading, which costs nothing. After a teleport the book cannot be used for five minutes, also after a relog or a death, except in Creative mode. The way back is forgotten once it is used, if you die, or if you leave Gielinor some other way. Then, or if the spot is no longer safe, the book takes you to a safe place nearby, to your bed or respawn anchor outside Gielinor, or to the world's spawn. If none of these is safe, you stay where you are, at no cost. To keep it from working in some dimensions, list them under `barredDimensions` in `config/wildycraft/home_teleport.json` on the server and restart, or add their types to the data pack tag `#wildycraft:home_teleport_blocked`. The book then takes nobody from there or back there, but whoever is in a barred Gielinor can still leave.
- **Regions.** There is no fixed map. Only the Misthalin around X 0 and Z 0, with Lumbridge Castle, is there in every world. All else follows from the seed, and every land comes again and again, mostly some 900 to 1,500 blocks across. Cold lands never border on hot ones. Fossil Island is always an island in the deep ocean.
- **Footpaths.** Separate paths of very different lengths link the lands, with footbridges and stepping stones. They soon end in Tirannwn and the Wilderness, and Karamja and Fossil Island have none. Those from Lumbridge Castle always lead to another land.
- **Caves.** The carvers repeat the 1.6.4 generator draw for draw. With the same seed, caves are in the same places as in 1.6.4, as far as the terrain allows. Ravines have the same shapes and frequency but different places, because current versions of the game give each carver its own seed. Terrain goes from Y 0 up to Y 383, without noise caves, aquifers, deepslate or ore veins.
- **Ores.** 1.6.4's amounts and heights for the old ores, but with a fifth more veins of gold, lapis lazuli and diamond, plus copper, Mithril, Adamantite and Runite, with more in some regions. Veins get their shape from the current game, which differs a little from 1.6.4.
- **Fog.** The Wilderness, Morytania, Tirannwn and the Fremennik lands show their fog from outside as well. With a shader pack of Iris or Oculus, this fog also stands in for the fog inside them above ground, which most packs leave out.
- **Forinthry Stone.** Forinthry Cinder, the ground of the Wilderness, smelts into a building stone with bricks, stairs, slabs, walls, a pillar, chiseled and cracked blocks, and two with glowing embers. The [wiki](docs/wiki/Gielinor.md#forinthry-stone) has the recipes.
- **Timbered Plaster and Star Windows.** Craftable building blocks: plaster in a timber frame, in each of Minecraft's woods and Gielinor's, whose brace an axe turns, and leaded glass with a golden star, framed with each of those woods, grey stone or sandstone. Other mods' planks make the oak ones, or some of their own wood if [Every Compat](https://modrinth.com/mod/every-compat) is installed, which is optional. The [wiki](docs/wiki/Gielinor.md#timbered-plaster-and-star-windows) has the recipes.
- **Existing worlds** get the dimension when they are next opened. Minecraft can warn once about experimental settings, as with any modded dimension.
- **Structures.** The Wilderness has rare, ruined [chaos temples](docs/wiki/Gielinor.md#chaos-temples), each with a Dark Prayer Altar and a chest and swarming with wither skeletons, and smaller [landmarks](docs/wiki/Gielinor.md#obelisks-and-cinder-keeps): obelisks, which do nothing yet, and Cinder Keeps, ruined watchtowers with a chest on top. Lumbridge Castle stands once in every world, by the river in Misthalin: the Chronicle arrives in its court, and it has a chapel with an Oak Prayer Altar, a smithy and two chests for the first day. Beside it a timber bridge crosses the river, or a dock stands where the river is too wide. [Villages](docs/wiki/Gielinor.md#misthalin-villages) of timber stand in Misthalin's plains, and [others](docs/wiki/Gielinor.md#kharidian-desert-villages) of sandstone with copper domes in the Kharidian Desert, [others](docs/wiki/Gielinor.md#fremennik-villages) of low log houses with horned gables in the Fremennik Icelands and [others](docs/wiki/Gielinor.md#morytania-villages) on stilts, after Canifis, in Morytania's forest. Some have a church, a sanctuary, a shrine or a chapel with a Gilded Prayer Altar, and a few in the desert and the north only have zombies left. With the optional mod Waystones they get its waystones like Minecraft's villages do. Underground are [monster rooms](docs/wiki/Gielinor.md#monster-rooms) with mobs that depend on the land. There are no others yet. The [plan](docs/design/gielinor-structures.md) lists what is meant to come.
- Data packs can use the biome tags `#wildycraft:is_gielinor`, `is_misthalin`, `is_wilderness`, `is_morytania`, `is_kharidian`, `is_karamja`, `is_fremennik` and `is_fossil_island`. The data files come from [a generator](tools/gielinor/README.md).

## Project layout

- `common/`: shared mod code using Architectury API
- `forge/` (1.20.1), `neoforge/` (1.21.1 and 26.1.2): loader entrypoints and mod metadata
- `versions/<mc>/gradle.properties`: per-Minecraft-version dependency and toolchain versions
- `common/packs/`, `common/versions/<mc>/packs`: built-in resource packs that players can turn on
- `common/versions/<mc>/resources`: data and assets whose format differs by Minecraft version
- `tools/gielinor/`: writes Gielinor's data files for every Minecraft version
- `tools/sounds/`: makes the wind and the ice of the Fremennik lands, and the sounds of the home teleport
- `qa/`, `common/src/qa/`: development-only [gameplay tests](qa/README.md), never shipped

## Building

Requires JDK 25 (Gradle toolchains resolve it automatically or via `~/.gradle/gradle.properties`):

```bash
# Build all loader/version jars into build/libs/
./gradlew collectJars

# The same, for a release
./gradlew collectJars -Prelease
```

Without `-Prelease`, the version in the game's mod list ends with the commit it was built from, plus `-dirty`, `-unpushed` or `-branch` when that code is not yet in `origin/main`.

## Testing

On Linux with Python 3, Xvfb and an OpenGL driver, `./qa/run` builds all three targets and runs the gameplay tests in real clients. See the [QA guide](qa/README.md).

Gameplay tests for prayer live in the `prayer` suite (`./qa/run --suite prayer`), and those for weapons, tools and armor in the `equipment` suite. The `gielinor` suite covers the dimension: it compares its caves with hashes taken from the original 1.6.4 code, and draws maps and pictures of every region. The `teleport` suite covers The Chronicle. The development clients and servers load Apothic Attributes and Placebo, as players do.

## Licensing and attribution

- **Source code.** WildyCraft Reignited is a hard fork of **Wildycraft**, licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).
- **Original mod and upstream credits.**
  - Original mod by **Miyukihime** (CurseForge uploader: **Miyukiku**).
  - 1.7.10 port by **RedRoseWarrior1** (**DevMaster1015**).
  - [Wildycraft on CurseForge](https://www.curseforge.com/minecraft/mc-mods/wildycraft)
  - Upstream source copies: [Nolpfij/Wildycraft](https://github.com/Nolpfij/Wildycraft), [vhsiao96/Wildycraft](https://github.com/vhsiao96/Wildycraft).
- **Textures derived from Minecraft.** The ore, raw ore and metal block textures, and the item icons of the raw ores, bars, scimitars, tools and armor (Mithril, Adamant, Rune, Dragon, Fighter torso, Obsidian platelegs, Helm of Neitiznot, Neitiznot faceguard, Bandos, Primordial, Avernic and Torva), are recolored and edited versions of Minecraft's own textures. The originals belong to Mojang Studios, and these derived textures are **not** covered by the GPL. The files are:
  - `common/src/main/resources/wildycraft_icon.png`, the mod's icon, which shows the dragon scimitar.
  - In `common/src/main/resources/assets/wildycraft/textures/block/`: `*_ore.png`, `raw_*_block.png`, `mithril_block.png`, `adamant_block.png` and `rune_block.png`.
  - In `common/src/main/resources/assets/wildycraft/textures/item/`: `raw_*.png`, `*_bar.png`, `*_scimitar.png`, `*_hatchet.png`, `*_pickaxe.png`, `*_shovel.png`, `*_hoe.png`, `*_med_helm.png`, `*_platebody.png`, `*_platelegs.png`, `*_boots.png`, `fighter_torso.png`, `helm_of_neitiznot.png`, `neitiznot_faceguard.png`, `bandos_*.png`, `torva_full_helm.png`.
- **The Chronicle's icon.** `common/src/main/resources/assets/wildycraft/textures/item/chronicle.png` is a recolored and edited version of Minecraft's book. The original belongs to Mojang Studios, and this derived texture is **not** covered by the GPL.
- **The home teleport.** The open book, the chalk, the runes and the light (`assets/wildycraft/textures/entity/home_teleport/`), and the animation, were made for this fork. So were its sounds (`assets/wildycraft/sounds/home_teleport/`), which `tools/sounds/home_teleport.py` computes without any recording.
- **Praying and offering at an altar.** The animations, the ribbon of light around an offering and the golden star over a prayer (`assets/wildycraft/textures/entity/altar_star.png`) were made for this fork. The offering was designed after watching RuneScape's own, and nothing of Jagex's is copied. Their soft light is drawn with a texture of the home teleport.
- **Trees, mushrooms and ground of Gielinor.** The textures of its leaves, willow, yew and maple saplings, log ends, mushroom caps and their undersides, willow, maple, palm and magic bark and bleached wood are redrawn from Minecraft's own, and are **not** covered by the GPL either, and neither is Forinthry Cinder, redrawn from Minecraft's coarse dirt. The originals belong to Mojang Studios. In `common/src/main/resources/assets/wildycraft/textures/block/`: `willow_log.png`, `maple_log.png`, `palm_log.png`, `magic_log.png`, `bleached_log.png`, `*_log_top.png`, `*_leaves.png`, `magic_leaves_glow.png`, `*_mushroom_*.png`, `forinthry_cinder.png`, `willow_sapling.png`, `yew_sapling.png`, `maple_sapling.png`. The bark of the other logs (`yew_log.png`, `charred_log.png`, `charred_log_glowing.png`, `charred_log_glowing_2.png`) `fossil_toadstools.png`, `palm_sapling.png`, `magic_sapling.png` and `magic_sapling_glow.png`, and the star `magic_star.png`, the snow `arctic_wind_*.png`, the mist `mire_mist.png` and the bubble `swamp_bubble.png` in `textures/particle/`, were drawn for this fork. The Old School RuneScape Wiki served as a visual reference for shapes and colors, and none of its images are included.
- **Building sets and altars of wood.** The textures of planks, stripped logs, doors, trapdoors, shelves, signs, hanging signs and boats of Gielinor's woods, and their items, are recolored and edited versions of Minecraft's, with some details drawn for this fork, and the frames of the wooden Prayer Altars are made from the planks of each wood. The originals belong to Mojang Studios, and these derived textures are **not** covered by the GPL. In `common/src/main/resources/assets/wildycraft/textures/`: `block/*_planks.png`, `block/stripped_*.png`, `block/*_door_*.png`, `block/*_trapdoor.png`, `block/*_prayer_altar.png`, `item/*_door.png`, `item/*_sign.png`, `item/*_boat.png`, `entity/signs/`, `entity/boat/`, `entity/chest_boat/` and `gui/hanging_signs/`. The shelves, `block/*_shelf.png`, and the pale oak altar, `block/pale_oak_prayer_altar.png`, are in `common/versions/26.1.2/resources/assets/wildycraft/textures/`.
- **Forinthry Stone.** The textures of the stone, bricks, pillar, chiseled and smouldering blocks were drawn for this fork. In `common/src/main/resources/assets/wildycraft/textures/block/`: `*forinthry_*.png`, but for `forinthry_cinder.png`, which is redrawn from Minecraft's (see above).
- **Obelisk blocks.** The textures of the runestones, inlay tile, violet lantern and capstone were drawn for this fork, and `tools/gielinor/obelisk_textures.py` paints them. In `common/src/main/resources/assets/wildycraft/textures/block/`: `obelisk_*.png`.
- **Timbered Plaster and Star Windows.** The textures were drawn for this fork, and `tools/gielinor/village_textures.py` paints them. They hold no pixels of Minecraft's: only the tones of each timber frame, which the plaster and the window of a wood share, were chosen to go with that wood's stripped log. In `common/src/main/resources/assets/wildycraft/textures/`: `block/*_timbered_plaster_*.png`, `block/*_star_window.png`, `block/star_glass.png`, `block/dressed_stone.png`, those of the Sandstone Star Window, `block/sandstone_star_glass.png` and `block/dressed_sandstone.png`, and the masks for Every Compat in `every_compat/`. Those of pale oak, `block/pale_oak_timbered_plaster_*.png` and `block/pale_oak_star_window.png`, are in `common/versions/26.1.2/resources/assets/wildycraft/textures/`.
- **Every Compat.** Prayer Altars, Timbered Plaster and Star Windows of other mods' woods use the API of [Every Compat](https://modrinth.com/mod/every-compat) and [Moonlight Lib](https://modrinth.com/mod/moonlight) by MehVahdJukaar, if they are installed. They are proprietary, optional and not included, and the mod works without them.
- **Waystones.** The rule for warps at Gielinor's border uses the API of [Waystones](https://modrinth.com/mod/waystones) and its library [Balm](https://modrinth.com/mod/balm) by BlayTheNinth, if they are installed. On 26.1.2 it is also compiled against the API of [Shogi](https://modrinth.com/mod/shogi), another library of Waystones by the same author. The license files in the jars of all three say "All Rights Reserved" (that of Balm for 26.1.2 says so of its binaries, next to the Apache License 2.0; the metadata in Shogi's jar says MIT, unlike its license file). They are optional and not included, and the mod works without them.
- **Terrain modeled on Minecraft.** Gielinor's density functions, noise settings and dimension types follow the structure of Minecraft's files. The overworld's terrain curves are not copied: the game builds them itself while it runs.
- **1.6.4 caves.** The classes in `io.github.ike2117.wildycraft.world.carver` were written for this fork to dig the same caves and ravines as Minecraft 1.6.4. The original server was studied and run for comparison. None of its code or files are included.
- **Equipment art.** The whip, Kraken tentacle and scythe icons, the worn armor and the 3D models were drawn and modeled for this fork, with visual references from the [Old School RuneScape Wiki](https://oldschool.runescape.wiki/). The reference images and game meshes are not included.
- **Arctic sounds.** The wind and the groaning ice of the Fremennik lands (`assets/wildycraft/sounds/ambient/arctic/`) are original. `tools/sounds/arctic.py` computes them from noise and simple waves, without any recording.
- **Prayer art.** The potion, Boss Remains, Big Bones, Superior Bones, Charred Bones, Ender Bones, Dragon Bones and Prayer Book icons, and the Prayer orb, were drawn for this fork, also with visual references from the Old School RuneScape Wiki.
- **The Monk's clothes.** The textures of the villager and the zombie villager, `profession/monk.png` in `common/src/main/resources/assets/wildycraft/textures/entity/villager/` and `zombie_villager/`, are drawn for this fork by `prototypes/monk-outfit/generate.py`. The folds of the habit and cape come from Minecraft's plains villager texture, which belongs to Mojang Studios, so these two files are **not** covered by the GPL.
- **Trademarks and non-affiliation.** This is an unofficial fan project. It is not affiliated with or endorsed by Jagex Ltd. (RuneScape / Old School RuneScape), Mojang Studios, or Microsoft. RuneScape and Minecraft names, assets, and trademarks belong to their respective owners.
