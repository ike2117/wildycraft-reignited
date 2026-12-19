# AGENTS.md

## T3 Code workflow

- At the start of every thread in T3 Code, load the `parallelize` skill so we can see whether it's effective for the task at hand.

<!-- Comment out the line below to disable automatic Neon–Opus orchestration -->
- At the start of every top-level thread in T3 Code, and again after a mid-thread model switch, load the `neon-opus-orchestrator` skill so we can see whether it's effective for the task at hand — **except** on a built-in Antigravity Orchestrator model: any model ID containing `orchestrator` (e.g. `gemini-pro-orchestrator-neon`), which `<runtime_info>` names as `… through the Antigravity harness, as <model-id>`. There, skip the skill and let the native Orchestrator plan and execute unless the user explicitly asks for Opus delegation.

<!-- Comment out the line below to turn off the quick routing comparison -->
- In a top-level thread, before starting the work, do a quick comparison to pick one route: **inline** for Q&A and small or tightly coupled changes; **`parallelize`** for 2+ minor, independent items in separate files, fanned out quickly on fast models; **`neon-opus-orchestrator`** for real intensive work (a substantial feature, cross-cutting refactor, or UX-heavy UI) where a plan, Opus-quality code, and review pay off. If intensive work also splits cleanly, stay with `neon-opus-orchestrator` and fan out its implementation step. On an Orchestrator model, the native Orchestrator takes the intensive route instead of Opus. Only route to a skill that was loaded above; otherwise work inline.

## Project context (`main`)

Hard fork of the Wildycraft Minecraft mod (1.7.10). GPL-3.0; keep the Licensing and attribution section of `README.md` accurate.

- **`main`** (this branch): modernization. Modern techniques and APIs (Architectury API and Fabric API allowed); redesigns and new features as the owner decides.
- **`legacy`**: faithful 1.7.10 port with zero extra runtime dependencies. Targets 1.20.1, 1.21.1, and 26.1.2.
- **Protected branches:** both `main` and `legacy` are permanent primary branches. Never delete or force-push either branch (locally or on `origin`).
- **Build system:** Architectury Loom 1.17 (`loom-no-remap` on 26.1+) + Stonecutter (`vcsVersion = 26.1.2`), targeting 26.1.2 Fabric and NeoForge.
- **Verification:** run `./gradlew collectJars` to verify all targets build cleanly.
- **Releases:** `main` and `legacy` share one GitHub release list, so every release names its line:
  - `legacy`: title `Wildycraft Legacy vX.Y.Z — <summary>`, tag `legacy-vX.Y.Z`, jars `wildycraft-legacy-…`; publish with `--latest=false` once Reignited has a release.
  - `main`: title `Wildycraft Reignited vX.Y.Z — <summary>`, tag `reignited-vX.Y.Z`, jars `wildycraft-reignited-…`; publish with `--latest`.
  - Leave the existing `v0.1.0` and `v0.1.1` tags and jars as they are.
