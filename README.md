# WildyCraft Reignited

A hard fork of the Wildycraft mod for Minecraft 1.7.10, brought to modern versions.

## Branches

| Branch | Purpose |
| --- | --- |
| `main` | Modernization: current techniques and APIs (including Architectury API), plus new features |
| `legacy` | Faithful port of the 1.7.10 mod with no extra runtime dependencies |

**You are on `main`.** Redesigns, modern Minecraft/loader APIs (including Architectury API), and new features belong here.

## Targets

Built with [Stonecutter](https://stonecutter.kikugie.dev/) and Architectury Loom (ready to add additional Minecraft versions as needed):

| Minecraft | Loaders | Java | Runtime Dependencies |
| --- | --- | --- | --- |
| 26.1.2 | Fabric, NeoForge | 25 | Architectury API (plus Fabric API on Fabric) |

## Project Layout

- `common/`: shared mod code using Architectury API
- `fabric/`, `neoforge/`: loader entrypoints and mod metadata
- `versions/<mc>/gradle.properties`: per-Minecraft-version dependency and toolchain versions

## Building

Requires JDK 25 (Gradle toolchains resolve it automatically or via `~/.gradle/gradle.properties`):

```bash
# Build all loader/version jars into build/libs/
./gradlew collectJars
```

## License

[GPL-3.0](LICENSE). See [CREDITS.md](CREDITS.md).
