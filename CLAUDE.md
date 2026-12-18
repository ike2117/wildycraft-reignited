# WildyCraft Reignited

Hard fork of the Wildycraft Minecraft mod (1.7.10). GPL-3.0; keep `CREDITS.md` accurate.

- `main`: modernization. Modern techniques and APIs (Architectury API allowed); new features as the owner decides.
- `legacy`: faithful 1.7.10 port. Targets 1.20.1 (Fabric, Forge), 1.21.1 (Fabric, NeoForge), and 26.1.2 (Fabric, NeoForge).

This branch is `legacy`.
- Match original 1.7.10 behavior; no new features or redesigns.
- Keep **zero extra runtime dependencies** (no Architectury API or third-party library mods). Use `PlatformServices` (`ServiceLoader`) for loader-specific hooks.
- Build system: Architectury Loom 1.17 + Stonecutter (`vcsVersion = 26.1.2`, active in `stonecutter.gradle`). Always reset Stonecutter active version to `26.1.2` before committing.
- Reference 1.7.10 source lives in `upstream/` (read-only reference, excluded from Gradle).
- Verify changes with `./gradlew collectJars`.
