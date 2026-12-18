# AGENTS.md

## T3 Code workflow

- At the start of every thread in T3 Code, load the `parallelize` skill so we can see whether it's effective for the task at hand.

<!-- Comment out the line below to disable automatic Neon–Opus orchestration -->
- At the start of every top-level thread in T3 Code, and again after a mid-thread model switch, load the `neon-opus-orchestrator` skill so we can see whether it's effective for the task at hand — **except** on a built-in Antigravity Orchestrator model: any model ID containing `orchestrator` (e.g. `gemini-pro-orchestrator-neon`), which `<runtime_info>` names as `… through the Antigravity harness, as <model-id>`. There, skip the skill and let the native Orchestrator plan and execute unless the user explicitly asks for Opus delegation.

<!-- Comment out the line below to turn off the quick routing comparison -->
- In a top-level thread, before starting the work, do a quick comparison to pick one route: **inline** for Q&A and small or tightly coupled changes; **`parallelize`** for 2+ minor, independent items in separate files, fanned out quickly on fast models; **`neon-opus-orchestrator`** for real intensive work (a substantial feature, cross-cutting refactor, or UX-heavy UI) where a plan, Opus-quality code, and review pay off. If intensive work also splits cleanly, stay with `neon-opus-orchestrator` and fan out its implementation step. On an Orchestrator model, the native Orchestrator takes the intensive route instead of Opus. Only route to a skill that was loaded above; otherwise work inline.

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
