# Configuration

The mod creates `config/wildycraft.properties` on its first launch. It is a
plain Java properties file where each line uses the format `Key=value`,
keeping the option names from the 1.7.10 Forge configuration file.

- If you delete an option, the mod adds it back with its default value.
- Options you set yourself are never overwritten.
- If the file can't be read, the mod uses the defaults and leaves the file alone.

> [!IMPORTANT]
> Edit the file while the game or server is closed, then start it again.
> In single-player, the file is in the instance's `config` folder. In
> multiplayer, the server's copy controls gameplay.

## Options

### Gameplay

| Option | Default | What it does |
| --- | --- | --- |
| `EnableHealthBoosts` | `true` | Armor pieces with a health bonus, such as Rune, raise your maximum health ([details](Metals-and-Equipment.md#health-boosts)). Set to `false` to disable the bonus. |
| `useVanillaBalanceMode` | `false` | Read and saved for compatibility only. The 1.7.10 mod never used this value, and neither does the port. |

### Recipes

| Option | Default | What it does |
| --- | --- | --- |
| `EnableAlternateCobbleRecipe` | `false` | Replaces the 9 Cobblestone recipe for [Dense Cobblestone](Terrain-Trees-and-Farming.md#dense-cobblestone) with 8 Cobblestone around 1 Iron Ingot. |
| `useQuartzRecipe` | `false` | Adds a cheaper Astral Rune recipe: 8 Stone around 1 Nether Quartz makes 1 Astral Rune. |
| `useLapisRecipe` | `false` | Lets Lapis Lazuli replace Sapphire in the Sapphire Amulet (us) and Sapphire Ring recipes. |

### Gielinor

| Option | Default | What it does |
| --- | --- | --- |
| `EnableRunescapeSleeping` | `true` | Lets you sleep through the night in a bed in Gielinor. |
| `EnableRunescapeSpawning` | `true` | Lets a bed in Gielinor set your respawn point. When this is off, beds in Gielinor explode and an existing Gielinor respawn point sends you to the Overworld. |
| `UseCustomSeed` | `false` | Generates Gielinor from `Seed` instead of the world seed. |
| `Seed` | `Runescape` | The Gielinor seed when `UseCustomSeed=true`. Numbers are used as-is; any other text is converted to a number, just like vanilla world seeds. |

### Visuals and spawning

| Option | Default | What it does |
| --- | --- | --- |
| `EnableRunescapeParticleEffects` | `true` | Shows the white Freezing Aura particles around anyone wearing a full Blue d'hide set. |
| `OverrideVanillaSpawnCaps` | `false` | Replaces the vanilla per-chunk cap for passive animals with `Animal Spawn Cap`. |
| `Animal Spawn Cap` | `10` | The animal cap to use when the override is on. Values below 1 count as 1. If the value isn't a number, the default is used. |

The `Animal Spawn Cap` key contains spaces, which the properties format
escapes. In the file, it appears as `Animal\ Spawn\ Cap=10`.

## Example

The file with all defaults:

```properties
#WildyCraft Reignited general options
useVanillaBalanceMode=false
EnableHealthBoosts=true
EnableAlternateCobbleRecipe=false
useQuartzRecipe=false
useLapisRecipe=false
EnableRunescapeSleeping=true
EnableRunescapeSpawning=true
UseCustomSeed=false
Seed=Runescape
EnableRunescapeParticleEffects=true
OverrideVanillaSpawnCaps=false
Animal\ Spawn\ Cap=10
```

Java does not guarantee the order of keys in a properties file, so your
file may list them in a different order.
