# WildyCraft Reignited

A hard fork of the Wildycraft mod for Minecraft 1.7.10, brought to modern Minecraft versions.

> [!NOTE]
> **Disclaimer:** This is an AI port of the original 1.7.10 Wildycraft mod. While verified with automated builds and gameplay checks, bugs or subtle differences from the original may still occur.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Modernization: current Minecraft/loader APIs (including Architectury API) and new features |
| `legacy` | Faithful port of the 1.7.10 mod with no extra runtime dependencies |

> [!NOTE]
> **You are on `legacy`.** Behavior should match the original 1.7.10 mod: no new features, no redesigns, and no additional runtime mod dependencies (including Architectury API).

See the [porting plan](PORTING.md) for the implementation order, source references and gameplay checks.

## Releases

Both lines publish to the same releases page. Titles, tags and jar names say which is which:

- [Legacy releases](https://github.com/ike2117/wildycraft-reignited/releases?q=Wildycraft+Legacy&expanded=true): tags `legacy-vX.Y.Z`, jars `wildycraft-legacy-…`
- [Reignited releases](https://github.com/ike2117/wildycraft-reignited/releases?q=Wildycraft+Reignited&expanded=true): tags `reignited-vX.Y.Z`, jars `wildycraft-reignited-…`

Legacy releases up to 0.1.1 are tagged `vX.Y.Z` and their jars are named `wildycraft-reignited-…`.

## Wiki

The [player wiki](docs/wiki/Home.md) covers every feature of the mod, with screenshots: installation, metals and equipment, magic, accessories, the Gielinor dimension, creatures, structures, advancements and configuration.

## Targets

Built from a single source tree using [Stonecutter](https://stonecutter.kikugie.dev/) and Architectury Loom:

| Minecraft | Loaders | Java |
| --- | --- | --- |
| 1.20.1 | Fabric, Forge | 17 |
| 1.21.1 | Fabric, NeoForge | 21 |
| 26.1.2 | Fabric, NeoForge | 25 |

## Project layout

- `common/`: shared mod code (uses Java `ServiceLoader` via `PlatformServices` for loader hooks; no Architectury API)
- `fabric/`, `forge/`, `neoforge/`: loader entrypoints, platform implementations, and mod metadata
- `versions/<mc>/gradle.properties`: per-Minecraft-version dependency and toolchain versions
- `qa/`: development-only [gameplay tests and benchmarks](qa/README.md)
- `upstream/`: read-only reference snapshot of the 1.7.10 Wildycraft source (excluded from Gradle)

## Building

Requires JDK 17, 21, and 25 (Gradle toolchains resolve them automatically or via `~/.gradle/gradle.properties`):

```bash
# Build all six loader/version jars into build/libs/
./gradlew collectJars

# Switch the active Stonecutter version in src/ for IDE editing
./gradlew "Reset active project" # or :setActiveVersion tasks
```

## Gameplay tests

Run `./qa/run` on a Linux development machine with Python 3, Xvfb and an
OpenGL driver. The [QA guide](qa/README.md) covers software rendering,
focused retests and where to find screenshots. The build commands above
work independently of the gameplay tests.

## Licensing and attribution

- **Source code.** WildyCraft Reignited is a hard fork of **Wildycraft**, licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).
- **Original mod and upstream credits.**
  - Original mod by **Miyukihime** (CurseForge uploader: **Miyukiku**).
  - 1.7.10 port by **RedRoseWarrior1** (**DevMaster1015**).
  - [Wildycraft on CurseForge](https://www.curseforge.com/minecraft/mc-mods/wildycraft)
  - Upstream source copies: [Nolpfij/Wildycraft](https://github.com/Nolpfij/Wildycraft), [vhsiao96/Wildycraft](https://github.com/vhsiao96/Wildycraft).
  - A read-only 1.7.10 reference snapshot lives in [`upstream/`](upstream/README.md).
- **Trademarks and non-affiliation.** This is an unofficial fan project. It is not affiliated with or endorsed by Jagex Ltd. (RuneScape / Old School RuneScape), Mojang Studios, or Microsoft. RuneScape and Minecraft names, assets, and trademarks belong to their respective owners.
