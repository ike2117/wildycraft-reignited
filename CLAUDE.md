# WildyCraft Reignited

Hard fork of the Wildycraft Minecraft mod (1.7.10). GPL-3.0; keep `CREDITS.md` accurate.

- `main`: modernization. Modern techniques and APIs (Architectury API allowed); new features as the owner decides.
- `legacy`: faithful 1.7.10 port with zero extra runtime dependencies. Targets 1.20.1, 1.21.1, and 26.1.2.

This branch is `main`.
- Redesigns, modern Minecraft APIs, and new features belong here.
- Architectury API (and Fabric API on Fabric) are enabled for cross-loader shared code.
- Build system: Architectury Loom 1.17 (`loom-no-remap` on 26.1+) + Stonecutter (`vcsVersion = 26.1.2`), targeting 26.1.2 Fabric and NeoForge.
- Verify changes with `./gradlew collectJars`.
