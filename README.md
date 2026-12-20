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
| 26.1.2 | Fabric, NeoForge | 25 | Architectury API (plus Fabric API on Fabric) |

## Project layout

- `common/`: shared mod code using Architectury API
- `fabric/`, `neoforge/`: loader entrypoints and mod metadata
- `versions/<mc>/gradle.properties`: per-Minecraft-version dependency and toolchain versions
- `qa/`, `common/src/qa/`: development-only [gameplay tests](qa/README.md), never shipped

## Building

Requires JDK 25 (Gradle toolchains resolve it automatically or via `~/.gradle/gradle.properties`):

```bash
# Build all loader/version jars into build/libs/
./gradlew collectJars
```

## Testing

On Linux with Python 3, Xvfb and an OpenGL driver, `./qa/run` builds both targets, checks the packaged Fabric jar and runs the gameplay tests in real clients. See the [QA guide](qa/README.md).

## Licensing and attribution

- **Source code.** WildyCraft Reignited is a hard fork of **Wildycraft**, licensed under the [GNU General Public License v3.0](LICENSE) (`GPL-3.0-only`).
- **Original mod and upstream credits.**
  - Original mod by **Miyukihime** (CurseForge uploader: **Miyukiku**).
  - 1.7.10 port by **RedRoseWarrior1** (**DevMaster1015**).
  - [Wildycraft on CurseForge](https://www.curseforge.com/minecraft/mc-mods/wildycraft)
  - Upstream source copies: [Nolpfij/Wildycraft](https://github.com/Nolpfij/Wildycraft), [vhsiao96/Wildycraft](https://github.com/vhsiao96/Wildycraft).
- **Trademarks and non-affiliation.** This is an unofficial fan project. It is not affiliated with or endorsed by Jagex Ltd. (RuneScape / Old School RuneScape), Mojang Studios, or Microsoft. RuneScape and Minecraft names, assets, and trademarks belong to their respective owners.
