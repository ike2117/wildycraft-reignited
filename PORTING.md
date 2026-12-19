# Wildycraft legacy port

Port one playable interaction at a time across the [six targets](README.md#targets).
Keep the original progression, balance, names and art.

## Reference and scope

The [snapshot](upstream/README.md) declares 1.7.2. Use it to trace behavior and
check discrepancies against the 1.7.4 release for Minecraft 1.7.10 before
claiming parity. Record the observed behavior and the test case for any
difference. Keep `upstream/` read-only and outside the build.

The starting inventory below counts call sites with comments excluded. Some
are conditional or register variants, so these counts measure scope only.

| Area | Calls | Reference |
| --- | ---: | --- |
| Items | 298 | [registerItems](upstream/src/main/java/wildycraft/Wildycraft.java#L2089) |
| Blocks | 26 | [registerBlocks](upstream/src/main/java/wildycraft/Wildycraft.java#L2054) |
| Crafting and smelting | 201 + 10 | [load](upstream/src/main/java/wildycraft/Wildycraft.java#L828) and the `Recipes*` classes |
| Mod entities and spawn rules | 78 + 35 | [WildycraftEntities](upstream/src/main/java/wildycraft/WildycraftEntities.java) |

## First milestone — core metals

A player can mine placed ore, smelt it, store the bars as blocks and unpack
them again. This exercises registration, drops, recipes and rendering on each
loader. Runes come later because Blood Runes need Blood Wood, Astral Runes
need Astral Shards by default, and dispensers fire custom projectiles.

[WorldGenHandler](upstream/src/main/java/wildycraft/world/WorldGenHandler.java#L49)
restricts ore generation to Gielinor. Until stage 7, use Creative or
`/give @s wildycraft:mithril_ore 9` and the other IDs below for testing.
There is no temporary Overworld generation.

| Ore | Minimum pickaxe | Furnace output | Storage block |
| --- | --- | --- | --- |
| `mithril_ore` | Iron | `mithril_bar` | `mithril_block` |
| `adamantite_ore` | Diamond | `adamant_bar` | `adamant_block` |
| `runite_ore` | Diamond | `rune_bar` | `rune_block` |

1. Check the nine names and icons in Creative search. Place the six blocks
   and check their textures. Switch to Survival for the remaining checks.
2. Mine each ore at and below its minimum tier. Only a suitable pickaxe
   should yield the ore itself. Any pickaxe should recover a storage block.
3. [Smelt](upstream/src/main/java/wildycraft/Wildycraft.java#L1435) one ore
   in a regular furnace for one bar and 1 XP. Check that a blast furnace
   rejects the ore.
4. [Craft](upstream/src/main/java/wildycraft/Wildycraft.java#L831) a full
   3×3 grid of identical bars into one storage block. Put the block in any
   crafting slot to recover nine bars. Mixed metals should fail.
5. Reload the world and check that placed blocks and stored stacks survive.

## Second milestone — equipment

Of the 77 equipment items in this stage, 27 have
[recipes using the existing bars](upstream/src/main/java/wildycraft/Wildycraft.java#L859).
Each metal makes a longsword, pickaxe, hatchet, hoe, shovel, med helm,
platebody, platelegs and boots. Compare the in-game stats with the
[original materials](upstream/src/main/java/wildycraft/Wildycraft.java#L69).

| Metal | Tool durability | Mining speed | Longsword damage | Armor defense, head to feet |
| --- | ---: | ---: | ---: | --- |
| Mithril | 500 | 7 | 10 | 2 / 7 / 5 / 2 |
| Adamant | 1,000 | 10 | 17 | 3 / 8 / 6 / 3 |
| Rune | 2,000 | 14 | 35 | 4 / 9 / 7 / 4 |

Longsword damage is a fully charged, non-critical hit against an unarmored
target. In Minecraft 1.7.10 the player contributes 1 point, the sword adds 4
and the material supplies the rest. Armor values above are the base material
values. [Adamant armor](upstream/src/main/java/wildycraft/item/AddyArmor.java#L37)
also has a special damage calculation.

- Check pickaxes against the stage 1 ores. Mithril should mine mithril only.
  Adamant and rune should recover all three ores. Also test digging, chopping
  and tilling with the other tools.
- Check armor on a player in third person, including the separate leg layer.
  Combine pieces from different sets, then swap and remove them. Check the
  health effect against [RSArmor](upstream/src/main/java/wildycraft/item/RSArmor.java#L21).
  Mithril and Adamant contribute no health boost. Full Rune grants 20 extra
  health points, including the trimmed and gold variants.
- Compare an unenchanted full Adamant set against Dragon and Bandos.
  For a hit of 20 that armor can absorb, the expected damage is 2 with
  Adamant and 0.4 with Dragon or Bandos. Check armor-bypassing damage
  separately. Verify the [Bandos melee bonus](upstream/src/main/java/wildycraft/RSArmorEvent.java#L86)
  with a melee hit and a projectile.
- The snapshot [reads the balance option](upstream/src/main/java/wildycraft/Wildycraft.java#L707)
  but never uses its value. Keep one set of stats unless release evidence
  shows otherwise. To test the health effect, set `EnableHealthBoosts=false`
  in `config/wildycraft.properties` on the server or in the single-player
  instance. Restart, let any existing effect expire and equip Rune armor.
  Maximum health should stay unchanged. Restore the default (`true`) and
  restart to re-enable the boost.
- The [knife recipe](upstream/src/main/java/wildycraft/Wildycraft.java#L1347)
  needs a Magic Stick. Keep that dependency and check the returned knife's
  damage when the first recipe that consumes its durability is available.

Use Creative or commands to check the other 50 items. Keep the knife recipe
with Magic Sticks in stage 3, monster-specific weapon effects and drops with
their mobs in stage 8, and trimmed and gold Rune loot with Treasure Trails in
stage 9. The Zamorakian Spear inflicts Super Poison II for 5 seconds on every
hit since stage 5.

### Equipment differences to revisit

- The server refreshes Health Boost about once per second. After removing
  the last piece, the effect can last about 9 to 10 seconds.
- The Bandos Godsword tracks its 20% damage increase on the server for
  300 ticks. Modern Minecraft clamps negative Resistance levels, so the
  port tracks the timer separately. Drinking milk clears it, as milk
  removed the negative Resistance effect in 1.7.10. Another Resistance
  effect also ends it.
- NeoForge calculates armor wear before applying the attacker's Bandos
  and godsword bonuses. Compare durability loss independently of health loss.
- The Granite Maul has a 3D model in hand on 26.1.2. The older targets use
  the flat icon. Check the grip and scale of large weapons in both camera
  views when comparing against the release.

### Equipment textures

In 1.20.1 and 1.21.1, item icons share a texture atlas with blocks. On
Fabric, even one 31×31 icon can disable mipmapping for every block. For
these versions the build scales 22 icons up to the next multiple of 16
using nearest-neighbor sampling. The source PNGs and 26.1.2 assets keep
their original dimensions.

With mipmap levels set to 4, check the client log for an atlas size ending
in `x4` on the `minecraft:textures/atlas/blocks.png-atlas` line. In Creative,
check the Black Platebody, Knife and Bandos Godsword for clipped edges.

The build checks the source art against [saved SHA-256 checksums](gradle/equipment-textures.sha256).
To check those against the reference snapshot separately, run this from the project root.

```bash
checksums="$PWD/gradle/equipment-textures.sha256"
(cd upstream/src/main/resources/assets/nolpfij_wildycraft/textures && sha256sum -c "$checksums")
```

## Third milestone — terrain blocks and trees

Use a disposable world and Creative or commands to get the starting blocks.
Natural terrain and tree placement belong to stage 7. Test these interactions
in Survival as well so that drops, tool wear and ingredient counts are visible.

1. Craft nine cobblestone into one Dense Cobblestone. Keep the
   [alternate recipe](upstream/src/main/java/wildycraft/Wildycraft.java#L844)
   with Earth Runes in stage 4.
2. Till Gielinor Soil with air above it using both a vanilla hoe and a
   Wildycraft hoe. An unenchanted hoe should lose two durability points
   in Survival. The [original handler](upstream/src/main/java/wildycraft/MagicEvent.java#L38)
   charges one and [Forge's 1.7.10 hoe patch](https://github.com/MinecraftForge/MinecraftForge/blob/1.7.10/patches/minecraft/net/minecraft/item/ItemHoe.java.patch#L29-L32)
   charges another on `ALLOW`. Check that a blocked attempt costs nothing
   and that vanilla dirt still costs one point. With just one durability
   point left, the hoe should break once and the soil should still turn
   into farmland. Test
   [farmland hydration](upstream/src/main/java/wildycraft/block/BlockRSFarmland.java#L137)
   with a contained water source five blocks away and two blocks higher,
   then repeat at six blocks away in clear weather. Check that planted
   crops survive drying and that dry, empty farmland returns to Gielinor
   Soil. Try wheat, a melon stem, a dandelion, an oak sapling and a
   pitcher pod. Breaking farmland or using pick block should yield soil.
3. Grow a Magic Sapling on Gielinor Soil, then repeat under a low solid
   ceiling. [Bone meal](upstream/src/main/java/wildycraft/MagicEvent.java#L14)
   should attempt growth immediately. A blocked attempt should leave the
   sapling in place. A sapling on vanilla dirt should also stay small.
   Check the [tree shape](upstream/src/main/java/wildycraft/world/WorldGenRSMagicTree.java#L40)
   for a trunk of six to eight blocks and four layers of purple leaves.
   Break both kinds of wood and confirm that each drops its own item.
   The [generator's Ash branch](upstream/src/main/java/wildycraft/world/WorldGenRSMagicTree.java#L139)
   produces Blood Wood, but Ash cannot support a sapling in normal play.
   Use Creative to obtain Blood Wood until stage 7 adds natural trees.
4. Shear Magic Leaves and test their [normal and Fortune drops](upstream/src/main/java/wildycraft/block/BlockRSLeaves.java#L266)
   separately. Replace the trunk with [Blood Wood](upstream/src/main/java/wildycraft/block/BlockRSWood.java#L59).
   Natural leaves should decay while leaves placed by a player remain.
   Open a [Bird's Nest](upstream/src/main/java/wildycraft/item/BirdsNest.java#L25)
   with inventory space and again with a full inventory. The nest can
   contain an unenchanted Sapphire Ring or Diamond Ring. Their crafting
   recipes and equipment slots belong to stage 6.
5. Check the [wood recipes](upstream/src/main/java/wildycraft/Wildycraft.java#L1132).
   One Magic Wood makes four planks. Two vertically stacked planks make four
   Magic Wood Sticks. Coal or charcoal over one stick makes eight torches.
   Two iron ingots above a stick make the [knife](upstream/src/main/java/wildycraft/Wildycraft.java#L1347).
   Blood Wood must not craft into Magic Wood Planks.
6. Place Gielinor Sand over air. It should stay in place. In a regular
   furnace, [smelt two sand](upstream/src/main/java/wildycraft/Wildycraft.java#L1433)
   without emptying the output. Expect four glass after the first smelt
   and eight after the second. With 61 glass already in the output slot,
   the furnace must leave the input intact until four glass fit. Remove
   one glass and check that the next smelt fills the stack to 64. Repeat
   with vanilla sand to confirm that it still produces one glass.

| Fortune level | Magic Sapling chance | Bird's Nest chance |
| --- | ---: | ---: |
| None | 1 in 20 | 1 in 50 |
| I | 1 in 16 | 1 in 40 |
| II | 1 in 12 | 1 in 40 |
| III | 1 in 10 | 1 in 40 |

The two drops roll independently. Shears and Silk Touch yield the leaves
themselves. Test natural growth and leaf decay away from other logs.

### Terrain differences to revisit

Melon and pumpkin stems fruit onto adjacent Gielinor Farmland on all six
targets, as 1.7.10's `canSustainPlant` check allowed. Forge 1.20.1 asks
the soil block, and 26.1.2 reads block tags. On Fabric 1.20.1, Fabric
1.21.1 and NeoForge 1.21.1, `StemBlockMixin` replaces the random tick of
a fully grown stem with the vanilla one plus Gielinor Farmland under the
fruit. A growing stem keeps the vanilla tick.

One inventory edge case differs from 1.7.10. The original could insert
part of a reward and leave the nest available to open again. In Survival,
the port checks that the whole reward fits before giving any of it. To
test this, fill the inventory except for one space in a stack of eggs.
Opening a nest should either add one egg and consume the nest or leave
both the inventory and nest unchanged.

### Magic checks

- Craft Astral Shards from a Nether Star and the Wildycraft Knife; verify
  the knife loses 1 durability (and breaks on its last use) and yields 4
  Astral Shards.
- Craft all 13 runes (8 Stone around the center item) and verify exact
  output counts, including both Soul Rune recipes (16 from Ghast Tear, 32
  from Nether Star), Blood Rune from Blood Wood (not Magic Wood), and
  Nature Rune from Oak Sapling only.
- Toggle `useQuartzRecipe` and `EnableAlternateCobbleRecipe` in
  `wildycraft.properties`: verify Astral Rune from Nether Quartz (1) and
  alternate Dense Cobblestone (8 Cobblestone + 1 Iron Ingot) are disabled by
  default and activate when enabled (with default 9-Cobblestone Dense
  Cobblestone disabling when `EnableAlternateCobbleRecipe=true`).
- Fire Air, Water, Earth and Fire Runes from Dispensers; verify each
  consumes 1 rune and launches its corresponding blast entity (with Air
  Blast carrying knockback 3).
- Test all 20 staves: basic elemental, battlestaves, 15-shot Mystic staves
  (minimum charge 0.8, 1 rune per 3 shots), Body/Death/Blood/Ancient/Polypore
  multi-rune staves (Polypore prefers Brown Mushroom over Red Mushroom),
  Lunar Staff (4 random elemental blasts for 1 Astral Rune and 1 durability)
  and Freeze Staff (places Ice on right-clicked block face for 1 Water Rune
  and 1 durability).
- Verify projectile hit effects (Fire ignites 5s, Ice Slowness VI, Air
  vertical knockback, Earth small explosion, Weaken Weakness scaling with
  target attack damage, Death Wither XI, Polypore Poison XI, Blood heals
  shooter `dmg / 20`), block impact discards without dropping arrows, magic
  damage bypasses Bandos melee boost while respecting armor, and rune
  consumption stays synchronized on a dedicated server.

### Food and ranged combat checks

- In Creative, find the 14 foods and three potions in Food & Drinks; Fishing
  Bait, Unicorn Horn, Potato Cactus, Wine of Zamorak and Rune Arrowheads in
  Ingredients; the Baited Fishing Rod in Tools & Utilities; and both bows,
  Rune Arrows and Chinchompas in Combat. The Dream Potion is a trade from a
  stage 8 creature and waits for it.
- Smelt the six raw foods (one experience each). Cooked Herring, Pike,
  Cavefish, Swordfish and the Spinach Roll stack to 16, can be eaten at full
  hunger and heal 2, 4, 20, 14 and 2 health. Cooked Cavefish also grants
  Speed, Haste, Strength or Resistance for 30 seconds. Wolves accept every
  Wildycraft food.
- Craft the Baited Fishing Rod and fish in open water. A catch is Raw
  Herring 49% of the time, Raw Cavefish 10% of the time when the player is
  below Y 20, and otherwise Raw Pike. It uses one Fishing Bait and wears the
  rod by 1. Without bait or a bite,
  reeling in catches nothing. Undead mobs drop Fishing Bait 20% of the time.
- Craft four Rune Arrowheads from a Rune Bar, four Rune Arrows from an
  arrowhead, a Magic Stick and a feather, and the Magic Short Bow. The bow
  uses Rune Arrows (base damage 12) and wears by 1 per shot. Draws past a
  full pull keep charging to twice the normal value and are critical.
  Infinity spares the arrow. Dispensers fire Rune Arrows.
- The Zaryte Bow needs no ammunition. It fires a gravity-free, critical
  Magic Arrow (base damage 32) that vanishes on a block and can't be
  picked up. Chinchompas are thrown, deal base damage 10 and explode
  without breaking blocks.
- Brew Antipoison (Awkward Potion, Unicorn Horn, Milk Bucket; the bucket
  stays), Super Ranging Potion (Wine of Zamorak) and Super Magic Potion
  (Potato Cactus). Water Bottles do not work. Each potion has four doses
  and leaves a Glass Bottle; Creative players drink for free.
- Antipoison (3 minutes) removes Poison and Super Poison. Bravery removes
  Fear. Super Poison deals 2 damage per level to players and 9 to other
  mobs once a second, ignores armor and can kill. Range Boost and Magic
  Boost (2 minutes) add 50% to projectile and magic damage, summed with
  other bonuses.

### Food and ranged differences to revisit

- Rune Arrows, Magic Arrows and Chinchompas are not saved with the world,
  like the stage 4 spell blasts. A saved modded entity type has no data
  fixer, which Minecraft logs as an error. Arrows stuck in blocks therefore
  vanish when their chunk unloads.
- The Baited Fishing Rod plays the bow sound when cast and no sound when
  reeled in, as in 1.7.10. Before 26.1.2 the port draws its bobber with
  its own renderer, because the vanilla one only draws a line to vanilla
  fishing rods.
- Fishing Bait drops even when `doMobLoot` is off, as 1.7.10's drop event
  did.

### Milestone 6 — Player state checks

- Run `./qa/run --suite m6`. Check the 11 ingredients and 61 wearable
  items, including the two rings from bird's nests. Craft jewelry, gloves
  and shields. Check that only `useLapisRecipe=true` allows lapis in place
  of sapphire in the two gold recipes.
- Open the RuneScape inventory with I. Close it with I, E and Escape.
  Try the wrong equipment in each slot, shift-click armor and accessories,
  split a stack in the shield slot and equip a second sword. Check the
  player preview and both skin widths in third person.
- Compare melee, magic and ranged attacks. Check fire and Wither damage,
  reflected damage, regeneration, wear, break messages and rare drops.
  Try the Ring of Life with and without a personal respawn point.
- With two clients, enter tracking range after equipping gear. Move items,
  break a shield and cross dimensions. Watch the observer for stale gear.
  Reconnect and die with each value of `keepInventory`. Count each stack
  once, either equipped or dropped, and check the surviving bonuses.
  The automated remote-player check exercises packet handling in one client.

### Player state differences to revisit

- The 1.7.2 snapshot checks green d'hide vambraces repeatedly. The port
  uses each color's tooltip bonuses and includes the Anti-Dragon Shield's
  advertised 5% defence.
- Shield wear caps at `(int) (reduction * 100)` for hits over 100. Casting
  before multiplying made that cap zero. The Ring of Recoil reflects once
  per hit, avoiding the snapshot's second damage call.
- Each player has a separate Regen Bracelet timer. The original shared
  timer made healing depend on the number of wearers.
- The left hand omits the snapshot's first-person rendering of non-shield
  items. An off-hand sword still contributes melee damage.

### Milestone 7 — Travel and terrain checks

Run `./qa/run --suite m7 --packaged` for the six clients and the release
jar probe. In a new world, surround an iron sword with paper. Use the
Portal Activator on a Dense Stone frame with a 2 by 3 opening. Test both
axes, with and without corners. Break an interior block or a side of the
frame and check that the entire opening clears.

Stay in the opening for 80 ticks. Step out on arrival for ten ticks and
return through the same frame. Repeat after saving, unloading the original
chunks and restarting the server. Check that a nearby second frame wins
only when it is closer.

Set `UseCustomSeed=true` and compare new worlds with the same `Seed`.
Numeric seeds are signed longs. Other strings use Java's string hash.
Compare river and beach boundaries, all six surfaces, Blood Wood, Oak and
Magic trees, freezing in the Icelands and the three ore ceilings. Check
that Tainted Earth hurts living animals and heals and extinguishes undead.

With `EnableRunescapeSpawning=true`, sleep in a Gielinor bed and respawn
there after death. Turn off `EnableRunescapeSleeping` and repeat at night.
The clock should stay on the same night. Disable spawning and verify
that a previously saved bed redirects respawn to the Overworld and using
another bed causes an explosion.

Save and quit a world that has visited Gielinor, then reopen it from the
world list. It should open without the experimental settings prompt.
Gielinor counts as a stable dimension, like a 1.7.10 Forge dimension.
Dimensions added by other datapacks or mods still make the world
experimental.

### Travel and terrain differences to revisit

- Each player has a separate portal timer and arrival lock. Transfer runs
  during the server player tick after collision detection.
- Tree choice uses the chunk's seeded random stream. The 1.7.2 snapshot
  used `Math.random()` and left `getRandomWorldGenForTrees` unrenamed.
  Its Blood Wood ground check rejected `rsAsh`. The port explicitly selects
  giant trees on Ash, Tainted Earth and Basalt. Blood Wood joins the block
  log tag so the generated oak leaves can maintain their distance to wood.
- Stage 9 structures landed with the planner described under
  [Structures and rewards differences](#structures-and-rewards-differences-to-revisit).

### Milestone 8 — Creatures and encounters checks

Run `./qa/run --suite m8 --packaged` for the six clients and the release
jar probe. Spawn each creature from its egg and let it act for a while.
Compare health, attacks, drops and spawn biomes with the originals. Hit
a Werewolf with and without the Wolfbane Dagger, a Dagannoth with
Balmung, and a Tormented Demon with Silverlight while its shield is up.
Take dragonfire with and without the Anti-Dragon Shield and Fire
Resistance. Trade a Suqah hide and tooth with Cyrisus for a Dream Potion.

Summon each familiar from its pouch. Check that it follows and defends
its owner, sits on command and casts its scroll. Store items in a Pack
Yak and bank them with a Winter Storage Scroll. Save and reload the world,
then check ownership, sitting state, cargo and Desert Lizard sizes.

Walk an animal into a Box Trap and a monster into an Admin Box Trap.
Break each trap, read the tooltip and release the creature elsewhere.
Craft a filled trap with a knife to butcher the creature. Place each Single
Mob Spawner preset and check that it spawns once and leaves air. Light a
fire on a Brazier and pour a Dream Potion on it. Wait for the three
messages and The Inadequacy. Defeat the dream bosses for their Brazier
and Trophy drops.

### Creatures and encounters differences to revisit

- Vanilla caps maximum health at 1024 on some targets. Bosses with more
  health in 1.7.10 scale incoming damage by `maxHealth / originalHealth`,
  so each fight still takes the same number of hits.
- The Druid Pouch only loses charge. Like 1.7.10, each Taint hit on a
  survival player drains one charge from every pouch in the main inventory,
  and the hit still lands. It crafts empty and recharges with plants.
- Moonclan and Lunar armor follow their tooltips. 1.7.10 gave the Moonclan
  skirt and boots and the Lunar helm and boots ten times their advertised
  magic boost.
- Fire has an outline, so the crosshair stops on it. The Dream Potion
  accepts a click on the fire as well as the face beside it.
- A released creature keeps its saved data but receives a new UUID. The
  Brazier saves its countdown, so a reload does not cancel an encounter.
- The Inadequacy appears at the Brazier's corner, as in 1.7.10. Single Mob
  Spawner presets are a `preset` block state, and only the first preset
  is in the creative inventory.
- Lunar tablets, the Monster Examine Book, Crystal Keys and the Stage 9
  structures with their spawners and chests landed in Milestone 9.

### Milestone 9 — Structures and rewards checks

Run `./qa/run --suite m9 --packaged` for the six clients and the release
jar probe. In Gielinor, check all ten structures from 1.7.10
`WorldGenHandler`: Wilderness Ruins, Black Knights' Fortress, Fremennik
Village, Dark Wizards' Circle, Dark Wizards' Tower, Lighthouse Complex
(with underground Dagannoth caves), Desert Pyramid, Slayer Tower,
Volcano and Lunar Isle Complex. Confirm spawner configurations, chest
loot and spawned mobs (Dark Wizards, Yaks, pigs, sheep, Lunar and
Fremennik Villagers, Cyrisus).

Craft the Halloween Candy Box (8 Netherrack around a Pumpkin) and check
its Silk Touch and normal food drops. Combine Tooth Half and Loop Half
(from mobs and the 1% Rare Drop Table roll) into a Crystal Key and use
it in Survival to spawn a chest with a Dragonstone and loot. Follow a
Clue Scroll from initialization through its Treasure Trail screen, each
clue type (coordinates, block below, nearby entity, equipped armor) and
final reward chest.

Craft and test all 14 Lunar tablets and the Monster Examine Book:
Bake Food, Plank Make (including Magic Wood, logs and crafted wooden
items while rejecting Blood Wood), Cure Me/Other/Group, Fertile Soil
(vanilla and Gielinor soil), Instant Farm, Disruption Shield,
Heal Other/Group, Vengeance/Other/Group, recharging the Monster Examine
Book while preserving recorded pages, and Tune Bane weapon tuning
(keeping the book in the grid and boosting damage only against the
last examined mob). Verify Lunar Villager trades include Lunar tablets,
and confirm the unused Kalphite Sand and Kalphite Hive blocks match
their tool tags and loot tables.

### Structures and rewards differences to revisit

- Structure placement uses deterministic multi-chunk planning
  (`GielinorStructurePlanner`) and per-chunk clipping
  (`StructureWriter`), avoiding cascading chunk generation and the
  Y=30 lava sentinel blocks 1.7.10 used for Slayer Tower and Volcano
  spacing.
- The eight schematic structures are packed into compact `.wstruct`
  resources under `common/src/main/resources/wildycraft/structures/`,
  preserving final block states (air included), spawner NBT and chest
  loot kinds; dungeon chest loot lives in `WildyLoot.fillDungeonChest`.
- The Treasure Trail armor clue requires all three listed pieces to be
  equipped instead of passing when slots are empty.
- Heal Group checks for at least one nearby target player before
  draining the caster's health.
- `WildyLoot.placeChest` keeps 1.7.10's `Math.max(5, y - 1)` floor, so
  opening a Crystal Key or completing a Clue Scroll below Y=6 places
  the reward chest at Y=5.
- `kalphite_hive` and `kalphite_sand` remain unused in worldgen as in
  1.7.10.

### Milestone 10 — Parity review checks

Run `./qa/run --suite m10 --test m3.plants --packaged` for the six
clients and the release jar probe. The probe loads the 41 advancements
and checks the new options against `MobCategory.CREATURE`.

The 40 achievements of `Wildycraft.initializeAchievements` are
advancements under `data/wildycraft/advancement` (`advancements` on
1.20.1). Each one has a single `minecraft:impossible` criterion,
`triggered`. `WildyAdvancements` awards it where 1.7.10 called
`addStat`, as follows:

- Crafting and smelting use Forge's and NeoForge's `ItemCraftedEvent`
  and `ItemSmeltedEvent`, or Fabric's `ResultSlot` and
  `FurnaceResultSlot`.
- Breaking Runite Ore awards Expert Miner, in any game mode, like
  `BlockRuniteOre.onBlockHarvested`.
- Every portal transfer, in either direction, awards Traveler.
- A blast fired from a staff awards that staff's spell achievement.
- Killing a mob with a player's blow, after its loot drops, awards
  the kill achievement. A rare drop from that blow awards the drop
  achievement.

The `wildycraft:root` advancement stands for the "Wildycraft"
achievement page. Its `minecraft:tick` criterion completes on the
player's first tick. Its tab shows the Dense Stone background.

In Survival without commands, craft Dense Stone and the Portal
Activator, travel through the portal and back, and mine and smelt
Runite Ore. Smith the five rune pieces, then craft runes and staves.
Cast each elemental, Weaken, Blood, Smoke and Polypore spell and kill
each achievement mob. Open the advancements screen (`L`) and check the
tab layout. The automated test drives the six rare drops through
`WildyAdvancements.onMobDrop`, because their 1–8% rolls make real drops
unreliable.

Test three options from `Wildycraft.java#L720-L724`:

- `EnableRunescapeParticleEffects` (default `true`) shows the Freezing
  Aura dust around anyone wearing full Blue d'hide.
- `OverrideVanillaSpawnCaps` (default `false`) and `Animal Spawn Cap`
  (default `10`) replace the creature category's per-chunk cap.
- The key contains spaces, so the file stores it as
  `Animal\ Spawn\ Cap=10`.

Check that the Recoil, Vengeance and Taint damage types have a
`.player` death message.

### Parity review differences to revisit

- Like 1.7.10's `StatFileWriter.canUnlockAchievement`, an advancement is
  awarded only after its parent. Loot dropped before the kill was
  recorded, so a rare drop on the first kill of a mob does not award its
  achievement. A Dark Archer kill by any player blow awards "Feel my
  arrows!", as `EntityDarkArcher.onDeath` did.
- 1.7.10 spawned the Freezing Aura as `reddust` with red 0. In
  `EntityReddustFX`, red 0 becomes 1, so the particles are white dust
  rather than cyan.
- The creature cap is read through a `MobCategory` mixin on each call,
  so a reloaded configuration applies without a restart. 1.7.10 wrote it
  into `EnumCreatureType` once at startup. A cap below 1 reads as 1, and
  any other non-number reads as the default, like Forge's `getInt`.

## Implementation order

| Stage | Work | How to check it |
| --- | --- | --- |
| 1. Core metals | Register blocks and items, add creative entries, and package assets and data for each version. | Run the metal checks above. |
| 2. Equipment | Port the three metal tool and armor sets, then other melee gear and the knife. | Compare damage, durability, repair rules, armor values and health effects. |
| 3. Terrain blocks and trees | Port dense stone, soil, sand, ash, leaves, saplings, planks and both wood variants. | Distinguish Blood Wood from Magic Wood and check drops. Smelt Gielinor Sand into four glass. |
| 4. Magic | Port Astral Shards, all 13 runes, dispenser behavior, staves, projectiles and spell costs. Connect the optional quartz and alternate dense stone recipes. | Check both Soul Rune outputs, the four elemental dispensers and rune consumption on a dedicated server. |
| 5. Food and ranged combat | Port fishing, food, bows, arrows, thrown weapons, potions and effects. | Compare healing, ammunition consumption, effect duration and projectile drops. |
| 6. Player state | Rebuild [extended inventory](upstream/src/main/java/wildycraft/InventoryExtendedRS.java), jewelry, gloves, shields, menus and key bindings. Validate inventory actions on the server. | Equip accessories, move stacks, die and reconnect. Check two clients for lost, duplicated or stale items and effects. |
| 7. Travel and terrain | Port the [portal](upstream/src/main/java/wildycraft/block/BlockRSPortal.java), activator and return travel with the [dimension generator](upstream/src/main/java/wildycraft/world/), six biomes, vegetation and ores. | Try both frame orientations and broken frames. Compare fixed seeds, biome boundaries, ore heights and return locations. Verify sleep and spawn settings. |
| 8. Creatures and encounters | Add mobs by biome with AI, renderers, spawn rules and loot. Follow with familiars, summoning, traps, spawners and bosses. | Check spawn restrictions, combat, drops, ownership and persistence across chunk reloads. |
| 9. Structures and rewards | Port [structures](upstream/src/main/java/wildycraft/structures/) from small landmarks to multi-part complexes. Include chests, spawners, treasure trails, Lunar tablets and special crafting. | Compare dimensions, orientation, placement frequency and contents at known coordinates. |
| 10. Parity review | Reconcile recipes, configuration, event handlers and achievements with the original. | Play through from portal construction to boss rewards without commands. |

## Checks for every stage

- Run the [gameplay suite](qa/README.md) across all six targets before
  marking a milestone complete. Inspect the screenshots and compare
  the results with the interaction checks above. After a fix, rerun the
  affected tests on every target that uses the changed code.
- Run `./gradlew check` to validate the shared resources and the contents
  of each release jar. For a client playtest, use a task such as
  `./gradlew :fabric:1.20.1:runClient` with the target loader and version.
  Use a disposable world. F2 saves a screenshot under
  `<loader>/versions/<version>/run/screenshots/`.
- On Fabric, test with Fabric Loader alone. Check that `/datapack list enabled`
  includes Wildycraft, then try a recipe. The development launch groups
  the common jar with the Fabric entrypoint, while a release jar bundles
  the resources directly. Check both paths after changing the build.
- Trace each interaction from registration to acquisition and use. Include event
  handlers, client rendering and saved data. Record dependencies left for later
  stages instead of adding temporary ways to obtain items.
- Keep gameplay in `common/` and loader hooks behind `PlatformServices`.
  Use stable `wildycraft` IDs and isolate version differences with Stonecutter
  or version-specific resources. Keep the active version at `26.1.2`.
- Run `./gradlew collectJars`. Inspect the six release jars for the resources
  and service providers they actually ship. Run the focused checks for the
  stage, then smoke-test client loading, dedicated server startup and the
  interaction on each target. Record build results separately from playtests.
