# AGENTS.md

## T3 Code workflow

- At the start of every thread in T3 Code, load the `parallelize` skill so we can see whether it's effective for the task at hand.

<!-- Comment out the line below to disable automatic orchestration -->
- At the start of every top-level thread in T3 Code, and again after a mid-thread model switch, load the `orchestrator` skill — **except** on a built-in Antigravity Orchestrator model (any model ID containing `orchestrator` in `<runtime_info>`), where the native Orchestrator handles planning and execution unless explicitly asked otherwise.

<!-- Comment out the line below to turn off the quick routing comparison -->
- In a top-level thread, briefly pick one route before starting: **inline** for Q&A and small/tightly coupled edits; **Gemini Helium (`medium`/`high`)** for a single-thread routine feature; **`parallelize`** for 2+ independent parts in separate files; or **`orchestrator`** for intensive work (substantial features, refactors, game dev, or UX-heavy UI). If intensive work splits cleanly, stay with `orchestrator` and fan out its implementation step. Only route to a loaded skill; otherwise work inline.

## Project context (`legacy`)

Hard fork of the Wildycraft Minecraft mod (1.7.10). GPL-3.0; keep the Licensing and attribution section of `README.md` accurate.

- **`main`**: modernization. Modern techniques and APIs (Architectury API allowed); new features as the owner decides.
- **`legacy`** (this branch): faithful 1.7.10 port. Targets 1.20.1 (Fabric, Forge), 1.21.1 (Fabric, NeoForge), and 26.1.2 (Fabric, NeoForge).
- **Protected branches:** both `main` and `legacy` are permanent primary branches. Never delete or force-push either branch (locally or on `origin`).
- **Porting rules:**
  - Match original 1.7.10 behavior; no new features or redesigns.
  - Keep **zero extra runtime dependencies** (no Architectury API or third-party library mods). Use `PlatformServices` (`ServiceLoader`) for loader-specific hooks.
  - Reference 1.7.10 source lives in `upstream/` (read-only reference, excluded from Gradle).
- **Build system:** Architectury Loom 1.17 + Stonecutter (`vcsVersion = 26.1.2`, active in `stonecutter.gradle`). Always reset Stonecutter active version to `26.1.2` before committing.
- **Verification:** run `./gradlew collectJars` to verify all six targets build cleanly.
- **Releases:** `main` and `legacy` share one GitHub release list, so every release names its line:
  - `legacy`: title `Wildycraft Legacy vX.Y.Z — <summary>`, tag `legacy-vX.Y.Z`, jars `wildycraft-legacy-…`; publish with `--latest=false` once Reignited has a release.
  - `main`: title `Wildycraft Reignited vX.Y.Z — <summary>`, tag `reignited-vX.Y.Z`, jars `wildycraft-reignited-…`; publish with `--latest`.
  - Leave the existing `v0.1.0` and `v0.1.1` tags and jars as they are.
