# WildyCraft Reignited

A hard fork of the Wildycraft mod for Minecraft 1.7.10, brought to modern versions.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Modernization: current techniques and APIs (including Architectury API), plus new features |
| `legacy` | Faithful port of the 1.7.10 mod with no extra runtime dependencies |

**You are on `legacy`.** Behavior should match the original 1.7.10 mod: no new features, no redesigns, and no additional runtime mod dependencies (including Architectury API).

## Targets

Built from a single source tree using [Stonecutter](https://stonecutter.kikugie.dev/) and Architectury Loom:

| Minecraft | Loaders | Java |
| --- | --- | --- |
| 1.20.1 | Fabric, Forge | 17 |
| 1.21.1 | Fabric, NeoForge | 21 |
| 26.1.2 | Fabric, NeoForge | 25 |

## Project Layout

- `common/`: shared mod code (uses Java `ServiceLoader` via `PlatformServices` for loader hooks; no Architectury API)
- `fabric/`, `forge/`, `neoforge/`: loader entrypoints, platform implementations, and mod metadata
- `versions/<mc>/gradle.properties`: per-Minecraft-version dependency and toolchain versions
- `upstream/`: read-only reference snapshot of the 1.7.10 Wildycraft source (excluded from Gradle)

## Building

Requires JDK 17, 21, and 25 (Gradle toolchains resolve them automatically or via `~/.gradle/gradle.properties`):

```bash
# Build all six loader/version jars into build/libs/
./gradlew collectJars

# Switch the active Stonecutter version in src/ for IDE editing
./gradlew "Reset active project" # or :setActiveVersion tasks
```

## License

[GPL-3.0](LICENSE). See [CREDITS.md](CREDITS.md).
