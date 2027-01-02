# AGENTS.md

## T3 Code workflow

- In a top-level T3 Code thread, load the `parallelize` skill when the task looks like it splits into 2+ independent parts and is not intensive (intensive work loads `orchestrator` instead, which fans out itself). Child agents don't load it.

<!-- Comment out the line below to disable automatic orchestration -->
- In a top-level T3 Code thread, load the `orchestrator` skill when the task looks intensive (see the routes below) — **except** on a built-in Antigravity Orchestrator model (any model ID containing `orchestrator` in `<runtime_info>`), where the native Orchestrator handles planning and execution unless explicitly asked otherwise.

<!-- Comment out the line below to turn off the quick routing comparison -->
- In a top-level thread, briefly pick one route before starting: **inline** on the thread's current model for Q&A, small/tightly coupled edits, and UI/design QA; a **single sub-agent** for self-contained specialist work; **`parallelize`** for 2+ independent parts in separate files; or **`orchestrator`** for intensive work (substantial features, refactors, game dev, or UX-heavy UI). If intensive work splits cleanly, stay with `orchestrator` and fan out its implementation step. Load a skill only when you pick its route, and reconsider the route if the task grows or the model changes mid-thread.

## Project context (`main`)

Hard fork of the Wildycraft Minecraft mod (1.7.10). GPL-3.0; keep the Licensing and attribution section of `README.md` accurate.

- **`main`** (this branch): modernization. Modern techniques and APIs (Architectury API allowed; Apothic Attributes, with its library Placebo, is a required dependency); redesigns and new features as the owner decides.
- **`legacy`**: faithful 1.7.10 port with zero extra runtime dependencies. Targets 1.20.1 (Fabric, Forge), 1.21.1 and 26.1.2 (Fabric, NeoForge).
- **Protected branches:** both `main` and `legacy` are permanent primary branches. Never delete or force-push either branch (locally or on `origin`).
- **Build system:** Architectury Loom 1.17 (`loom-no-remap` on 26.1+) + Stonecutter (`vcsVersion = 26.1.2`), targeting 1.20.1 (Forge), 1.21.1 and 26.1.2 (NeoForge). Always reset the Stonecutter active version (in `stonecutter.gradle`) to `26.1.2` before committing.
- **Verification:** see `qa/README.md`, and add tests there with new content.
  - **While developing and during review-fix rounds:**
    - Run `./gradlew check` (compile + Power of 10 checks across all 3 versions).
    - Run selective gameplay tests across **all 3 versions** with `./qa/run --quick --changed` (or `--quick --tag <name>` / `--quick --suite <name>`) (~1–3 min).
    - Add `--pictures` only when visuals changed for the selected feature.
    - Use `--skip-build` to rerun without code changes.
  - **Before opening or merging a PR** (once per PR, when changes are settled):
    - Run the full `./qa/run` across all 3 versions. It includes `check collectJars`, the packaged production server probes and all default gameplay tests, and runs server-only worldgen/tree tests automatically on faster headless servers in parallel with the clients.
    - If visuals changed, add `--pictures-for <suite|tag>` to capture pictures only for the affected area, or full `--pictures` only when global visuals/terrain/assets changed.
  - **CI** (`.github/workflows/power-of-10.yml`) runs `checkstyleRulesTest`, `check collectJars` and the `:qaPackaged` production server probe on every PR.
- **Releases:** `main` and `legacy` share one GitHub release list, so every release names its line:
  - `legacy`: title `Wildycraft Legacy vX.Y.Z — <summary>`, tag `legacy-vX.Y.Z`, jars `wildycraft-legacy-…`; publish with `--latest=false` once Reignited has a release.
  - `main`: title `Wildycraft Reignited vX.Y.Z — <summary>`, tag `reignited-vX.Y.Z`, jars `wildycraft-reignited-…`; publish with `--latest`.
  - Leave the existing `v0.1.0` and `v0.1.1` tags and jars as they are.
- **Test build versions** (`gradle/build-label.gradle`): test builds append the short commit ID to the version (for example `0.1.0+26.1.2.abc1234`), plus `-dirty` (uncommitted changes), `-unpushed` (commit not on GitHub) or `-branch` (pushed but not in `origin/main`); a commit in `origin/main` gets no extra marker. Only one marker is used: `-dirty` wins over `-unpushed`, which wins over `-branch`. Only the version in the mod list carries it, not jar file names. Release builds carry no suffix: build them with `./gradlew collectJars -Prelease`.

## Coding Standards: Power of 10 (Minecraft Modding Adaptation)

Apply these rules to all mod code, especially tick handlers, worldgen, rendering, and network packets. `./gradlew check` enforces what it can (`config/checkstyle/checkstyle.xml`, plus `-Werror`); the rest, including all of rule 7, is on review. Suppress a finding only with `@SuppressWarnings("checkstyle:<id>")` on the smallest scope and a comment saying why (on an import line: `// checkstyle:allow <id>: <reason>`). Rule 1 cannot tell an overload with the same number of parameters from recursion; suppress those.

1. **Simple Control Flow:** Avoid recursion and deep nesting (max 3 levels). Use early returns and guard clauses. Never write recursive block/neighbor updates that can trigger infinite tick loops or stack overflows.
2. **Fixed Loop Bounds:** Every loop (entity scans, block area searches, raycasts, particle bursts) must have an explicit, hard-coded or config-capped upper bound. Never write unbounded `while` loops on the server or render thread.
3. **Zero-Allocation Hot Paths:** Avoid heap allocations inside per-tick (`tick()`), per-frame (`render()`), or high-frequency methods (`getShape()`, `getLightEmission()`). Reuse `BlockPos.MutableBlockPos`, cache `VoxelShape`s and `AABB`s, and avoid stream/lambda allocations in hot loops.
4. **Short Functions (~60 Lines Max):** Keep methods focused on a single responsibility and under ~60 lines. Split complex tick logic, rendering passes, or packet handlers into private helper methods.
5. **Defensive Invariants:** Validate assumptions explicitly at method boundaries. Use `Objects.requireNonNull`, early guards, and clear error logging for impossible states—never silently swallow exceptions or ignore invalid states.
6. **Minimal Scope & Side Safety:** Declare variables at the smallest possible scope. Prefer `private final` fields. Avoid mutable `static` state (which leaks across worlds/integrated server sessions) and strictly isolate client-only code from server logic.
7. **Validate All Inputs & Returns:** Always handle nullable returns (`level.getBlockEntity()`, `getOwner()`, `Optional`) and check non-void return values. Treat all incoming client-to-server network packets as untrusted—validate bounds, distance, and permissions on the server.
8. **Minimize Mixin & Reflection Magic:** Prefer official modloader events, registries, and APIs over Mixins or reflection. When a Mixin is unavoidable, use targeted `@Inject`/`@WrapOperation`—never `@Overwrite`—and document the exact vanilla invariant it relies on.
9. **Limit Dereference Chains:** Avoid deep chained calls (`a.getB().getC().getD()`) that obscure `NullPointerException`s. Extract intermediate references, validate them, and keep callback/event chains shallow and traceable.
10. **Zero-Warning Builds:** Code must compile cleanly with zero new compiler warnings, unchecked casts, or deprecated API usage. Treat static analysis, `@Nullable`/`@NotNull` contracts, and build checks as hard gates before finishing a task.
