# Measuring Wildycraft gameplay tests

## Original Milestone 3 runs

The baseline comes from the six single-player client logs in
`build/qa/m3/` and the six in `build/qa/m3/retest/` on the development VM.
The machine had six virtual CPUs, 15 GiB of RAM and Mesa software rendering
under Xvfb. These were warm launches with cached game assets.

| Target | Terrain and trees | Farming retest |
| --- | ---: | ---: |
| Fabric 1.20.1 | 11m 58s | 8m 32s |
| Fabric 1.21.1 | 12m 01s | 8m 21s |
| Fabric 26.1.2 | 9m 53s | 12m 12s |
| Forge 1.20.1 | 9m 10s | 11m 02s |
| NeoForge 1.21.1 | 9m 18s | 8m 21s |
| NeoForge 26.1.2 | 9m 07s | 10m 55s |
| **Elapsed across all six** | **41m 51s** | **24m 31s** |

Each row measures the first client log timestamp through the last captured
result. The bottom row spans the earliest start through the latest finish,
including gaps between batches. Clients ran concurrently, so adding the rows
would overstate elapsed time. The measurements exclude preparing scripts,
Gradle work before the first log line, and reviewing screenshots.

The first run tested terrain, trees, drops, farming, recipes and smelting.
The second covered hoe durability, blocked tills, last use, offhand, Unbreaking,
plant placement and, on three targets, stem fruit. They tested different
things. Use the second run for a focused farming comparison.

On Fabric 1.20.1, the farming retest reached the world in 7 seconds. The
remaining 505 seconds included 236 chat commands. A dry run of the input
script counted 411 seconds of scheduled pauses, including 330 seconds
around chat input. Some of those pauses let Minecraft do useful work.

## How to compare runs

- Keep the six targets, software rendering and gameplay assertions the same
  where possible. Record the code revision, Java versions, concurrency,
  selected suites and whether assets were cached.
- Measure the full command as well as client execution. Report setup,
  time to join, time in the world and time spent collecting results separately
  when available. Keep failed and interrupted runs visible.
- Check the actual assertion list and screenshots before interpreting
  a faster run. Identify any manual checks, skipped scenarios and differences
  in how input was delivered. A missing result is not a pass.
- Compare full and focused runs separately. The original full run covered
  Milestone 3 only. A new full regression run also exercises earlier milestones.

## Automated harness measurements (Milestone 3.5)

Measured on the same development VM (6 vCPUs, 15 GiB RAM, Mesa `llvmpipe`
software rendering with `LP_NUM_THREADS=3` under `local-Xvfb`, warm Gradle
and Minecraft asset caches, Temurin JDK 17 / 21 / 25, `--jobs 3`, working
tree on top of `68f5a5f`).

### Summary comparison

| Run | Scope | Baseline | New harness | Speedup | Run ID |
| --- | --- | ---: | ---: | ---: | --- |
| Full six-target regression | M1 + M2 + M3 (20 tests × 6 clients, 234 PNGs) + `check` + `collectJars` + 128 packaged checks | 41m 51s *(M3 only)* | **6m 30s** | **6.4×** *(with 3× milestones)* | `20261218-203033-aed2ed` |
| Focused farming retest | `m3.hoes` + `m3.plants` across all 6 clients (18 PNGs) | 24m 31s | **1m 39s** | **14.8×** | `20261218-202728-d4da35` |
| Single-scenario retest | `m2.weapons` across all 6 clients | — | **1m 12s** | — | `20261218-202921-1f6c42` |
| Failure-injection check | `fabric:26.1.2`, `m3.hoes --inject-failure` (exit 1) | — | **31s** | — | `20261218-200956-6bc8ab` |

### Per-target breakdown (`--jobs 3`)

Full regression run (`20261218-203033-aed2ed`): Gradle (`check`, `collectJars`,
`qaPrepare`, `:fabric:26.1.2:qaPackaged` 128/128) took **5.7s**; total wall
time **6m 30s** (`390.5s`), 120/120 tests passed, 234/234 screenshots verified.

| Target | Startup | In-world (20 tests) | Teardown | Client total | Farming retest (`m3.hoes` + `m3.plants`) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Fabric 1.20.1 | 19.5s | 165.7s | 1.4s | 3m 07s | 43s (startup 19.5s, in-world 21.4s) |
| Fabric 1.21.1 | 20.5s | 167.1s | 1.0s | 3m 09s | 41s (startup 19.5s, in-world 19.6s) |
| Fabric 26.1.2 | 20.5s | 168.7s | 1.4s | 3m 11s | 46s (startup 21.0s, in-world 23.5s) |
| Forge 1.20.1 | 26.1s | 169.3s | 1.3s | 3m 17s | 49s (startup 27.5s, in-world 19.5s) |
| NeoForge 1.21.1 | 24.6s | 167.2s | 0.8s | 3m 13s | 46s (startup 25.6s, in-world 19.3s) |
| NeoForge 26.1.2 | 26.5s | 165.4s | 1.3s | 3m 13s | 52s (startup 26.1s, in-world 24.5s) |
| **Elapsed across all six** | — | — | — | **6m 30s** | **1m 39s** *(Gradle 1.6s)* |

### Failed and interrupted runs kept visible

- `20261218-194607-195ca9` (58/66 passed): exposed a multi-action-per-tick
  mining timing race under `--jobs 3`, fixed by snapshotting per-tick tasks in
  `QaClientRuntime.runAll`.
- `20261218-200220-4c5752` (interrupted): killed mid-run after all three Fabric
  targets passed 20/20.
- `20261218-201034-c9e5d0` (117/120 passed, 7m 06s): exposed three test-harness
  timing/randomness flakes (`m2.weapons` cow wandering during weapon cooldown,
  `m3.leaves` racing the 4-tick dispenser delay, `m3.plants` tail latency at
  `randomTickSpeed=500`).
- `20261218-202052-a8a2c7` (119/120 passed, 6m 36s): exposed cow panic-sprinting
  inflating the Rune Longsword baseline in `m2.weapons`, fixed by setting
  `movement_speed` to `0` on the knockback test cow.

### Coverage and input differences

- All 20 gameplay scenarios across Milestones 1–3 run on real single-player
  clients through real key bindings, container clicks, world reload and
  integrated-server assertions, alongside the 128-check packaged Fabric 26.1.2
  probe (`qa/packaged/README.md`) and 35 runner self-tests (`qa/tests/test_runner.py`).
- Visual review of screenshots (39 per client), multiplayer/dedicated-server
  gameplay, natural-tick growth timing / Fortune drop rates, the
  `EnableHealthBoosts=false` restart toggle, and the Fabric 1.21.1 knife crafter
  check remain manual checks as documented in `qa/README.md` and `PORTING.md`.
