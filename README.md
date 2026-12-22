# WildyCraft Reignited

A hard fork of the Wildycraft mod for Minecraft 1.7.10, brought to modern Minecraft versions.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Modernization: current Minecraft/loader APIs (including Architectury API) and new features |
| `legacy` | Faithful port of the 1.7.10 mod with no extra runtime dependencies |

> [!NOTE]
> **You are on `main`.** Redesigns, modern Minecraft/loader APIs (including Architectury API), and new features belong here.

## Releases

Both lines publish to the same releases page. Titles, tags and jar names say which is which:

- [Legacy releases](https://github.com/ike2117/wildycraft-reignited/releases?q=Wildycraft+Legacy&expanded=true): tags `legacy-vX.Y.Z`, jars `wildycraft-legacy-…`
- [Reignited releases](https://github.com/ike2117/wildycraft-reignited/releases?q=Wildycraft+Reignited&expanded=true): tags `reignited-vX.Y.Z`, jars `wildycraft-reignited-…`

Legacy releases up to 0.1.1 are tagged `vX.Y.Z` and their jars are named `wildycraft-reignited-…`.

## Targets

Built with [Stonecutter](https://stonecutter.kikugie.dev/) and Architectury Loom (ready to add additional Minecraft versions as needed):

| Minecraft | Loaders | Java | Runtime Dependencies |
| --- | --- | --- | --- |
| 1.20.1 | Fabric, Forge | 17 | Architectury API, plus Fabric API and [Trinkets](https://modrinth.com/mod/trinkets) on Fabric, or [Curios API](https://modrinth.com/mod/curios) on Forge |
| 1.21.1 | Fabric, NeoForge | 21 | Architectury API, plus Fabric API and [Trinkets](https://modrinth.com/mod/trinkets) on Fabric, or [Curios API](https://modrinth.com/mod/curios) on NeoForge |
| 26.1.2 | Fabric, NeoForge | 25 | Architectury API, plus Fabric API and [Trinkets Updated](https://modrinth.com/mod/trinkets-updated) on Fabric, or [Curios API](https://modrinth.com/mod/curios) on NeoForge |

[Apothic Attributes](https://modrinth.com/mod/apothic-attributes) is optional on Forge 1.20.1 and on NeoForge 1.21.1 and 26.1.2 (see [Prayer](#prayer)).

## Prayer

Reignited adds a quick-prayer system with a Prayer skill from level 1 to 99.

- **Training.** Right-click a bone (anything in `#wildycraft:prayer_bones`) to bury it for Prayer XP. Offering one at a **Prayer Altar** gives 2.5 times the XP. Each level raises your maximum Prayer points by one.
- **Recharging.** Right-click a Prayer Altar with an empty hand (or anything that isn't a bone) to restore your points to full.
- **Altar styles.** Oak, Gilded and Dark altars give identical XP and restoration. Each faces you when placed. Surround a bone block on the sides and below with five oak planks, polished deepslate or polished blackstone respectively. Use gold ingots in the top corners and white wool (Oak), another gold ingot (Gilded) or red wool (Dark) between them.
- **The Prayer Book.** Craft it from a book, a gold ingot, two bones and lapis lazuli, then use it to put it in the **Tome** accessory slot (Trinkets on Fabric, Curios on Forge and NeoForge). Prayers only work while it is there.
- **Activating.** With the book equipped, a prayer orb appears next to your inventory. Left-click it to turn your selected preset on or off, scroll over it to change presets, and right-click it to open the book. *Toggle Quick-Prayer* and *Open Prayer Book* are also available as key bindings (unbound by default, under Gameplay in Controls). The orb next to the hotbar shows your points. It fades out while prayers are off, pulses red when points run low, and flashes when they run out.
- **The book screen.** The left page holds a 4×4 grid of 16 prayers, and the right page holds five named presets. Click prayers to add them to the selected preset. Conflicting prayers are cleared for you: only one overhead, an advanced prayer replaces the basic stat prayers, and the basic melee, ranged and magic prayers exclude each other. The page shows the preset's drain rate and how long your points will last.
- **Drain.** Active prayers drain points per minute. At 0 points they switch off. Taking the book out of the Tome slot also switches them off.
- **Prayer bonus.** `wildycraft:prayer_bonus` is a player attribute that equipment can carry like attack damage (it shows in the item's attribute tooltip and in Apothic Attributes). Vanilla gear has none. As with Old School RuneScape's drain resistance of 60 + 2 × bonus, drain is multiplied by 30 / (30 + bonus): +30 halves it, +60 cuts it to a third. The bonus counts from -15 (double drain) to +300.
- **Devotion.** An enchantment for anything Unbreaking can go on, up to level III, that adds +1 Prayer bonus per level on top of the item's own bonus (an item with -2 and Devotion III gives +1). It is in the enchanting table. On 1.21.1 and 26.1.2 it counts in any equipment slot; on 1.20.1 it counts in the slot the item is normally worn or held in.
- **Restore potions.** Prayer potions restore 7 + ¼ of your Prayer level in points, Super restores 8 + ¼ and cure Weakness, Slowness and Mining Fatigue, and Prayer regeneration potions restore 1 point every 3 seconds for a minute. Each has four doses: drinking one leaves the next lower dose and the last leaves a glass bottle. Put partly drunk potions of one kind in a crafting grid to decant them into full ones, with the leftover doses and empty bottles kept in the grid. They have no brewing recipes yet.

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

**Critical hits.** Strength-type prayers only help melee hits: a direct hit with your fists or with an item that adds attack damage in the main hand, including sweeps and spear charges. Other held items (a bow, a stick), arrows, thrown tridents, spells, thorns and Retribution never get the bonus. Without Apothic Attributes, the prayer can turn a grounded, fully charged swing into a normal vanilla crit, and a jump crit is never doubled. With Apothic Attributes installed, the prayer instead adds its chance to Apothic's crit chance for as long as it is active, so it shows on the attribute, and Apothic's own crit rules decide the result (charged or not, grounded or jumping). While any other damage rolls for a crit, Wildycraft takes only its own modifier out, so crit chance from gear still works on it. The one exception is Retribution, which never crits, whatever your crit chance. Wildycraft never changes other mods' modifiers.

## Project layout

- `common/`: shared mod code using Architectury API
- `fabric/`, `forge/` (1.20.1), `neoforge/` (1.21.1 and 26.1.2): loader entrypoints and mod metadata
- `versions/<mc>/gradle.properties`: per-Minecraft-version dependency and toolchain versions
- `common/versions/<mc>/resources`, `fabric/versions/<mc>/resources`: data and assets whose format differs by Minecraft version
- `qa/`, `common/src/qa/`: development-only [gameplay tests](qa/README.md), never shipped

## Building

Requires JDK 25 (Gradle toolchains resolve it automatically or via `~/.gradle/gradle.properties`):

```bash
# Build all loader/version jars into build/libs/
./gradlew collectJars
```

## Testing

On Linux with Python 3, Xvfb and an OpenGL driver, `./qa/run` builds all six targets, checks the packaged Fabric jar and runs the gameplay tests in real clients. See the [QA guide](qa/README.md).

Gameplay tests for prayer live in the `prayer` suite (`./qa/run --suite prayer`). To also load Apothic Attributes and Placebo in the Forge and NeoForge development clients, set `ORG_GRADLE_PROJECT_qaApothic=true` (development only, never a dependency of the release jar).

## Licensing and attribution

- **Source code.** WildyCraft Reignited is a hard fork of **Wildycraft**, licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).
- **Original mod and upstream credits.**
  - Original mod by **Miyukihime** (CurseForge uploader: **Miyukiku**).
  - 1.7.10 port by **RedRoseWarrior1** (**DevMaster1015**).
  - [Wildycraft on CurseForge](https://www.curseforge.com/minecraft/mc-mods/wildycraft)
  - Upstream source copies: [Nolpfij/Wildycraft](https://github.com/Nolpfij/Wildycraft), [vhsiao96/Wildycraft](https://github.com/vhsiao96/Wildycraft).
- **Trademarks and non-affiliation.** This is an unofficial fan project. It is not affiliated with or endorsed by Jagex Ltd. (RuneScape / Old School RuneScape), Mojang Studios, or Microsoft. RuneScape and Minecraft names, assets, and trademarks belong to their respective owners.
