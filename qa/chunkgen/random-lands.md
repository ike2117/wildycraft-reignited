# Random lands in Gielinor (e6468755, 2026-12-30)

Gielinor generated **45–47% fewer finished chunks per second** than at dd9cb1cb. The Overworld medians stayed within 0.2 chunks per second.

Both revisions used seed 42 on the same idle 12-CPU VM with a 6 GiB heap. Each ran three fresh servers per version, one at a time, with the normal load and completion checks. Other processes used at most 0.04 CPUs during a run. The command for both was

```sh
python3 -B qa/chunkgen.py bench --target neoforge:26.1.2 --target neoforge:1.21.1 --target forge:1.20.1
```

The old world used its checked-in spots. On the new terrain 20 of the 22 old biome centres had changed biome and 17 of 18 warmups had changed. We ran `python3 -B qa/chunkgen.py spots` for the new world, with a wider search and space reserved for spawn and the distant samples. All three seeds have 22 biome centres and 22 warmups. The benchmark uses the second plains sample for timing and measures spawn separately. These are comparable workloads for exploring the two worlds. Terrain, distances between stops, cache reuse and warmup count differ. The measurements cannot isolate a single code change.

## Finished chunks per second

Medians with the lowest and highest of three runs in parentheses. The first column comes from the [previous speed record](after.md). The other columns were measured together. The all-lands figures pool the 22 squares of 8 × 8 chunks and one distant square.

| Version | 7f1a68a8 | dd9cb1cb | e6468755 | Change | Overworld old → new |
|---|---:|---:|---:|---:|---:|
| NeoForge 26.1.2 | 97.2 | 96.9 (94.6–97.7) | 53.2 (52.7–54.0) | −45.1% | 43.9 → 44.0 |
| NeoForge 1.21.1 | 96.0 | 95.2 (93.9–96.3) | 51.8 (51.4–52.1) | −45.6% | 40.4 → 40.2 |
| Forge 1.20.1 | 85.4 | 84.7 (84.3–85.3) | 45.2 (44.9–47.2) | −46.6% | 44.0 → 43.8 |

The same 20 × 20 area centred on (0, 0) also slowed down. It includes Lumbridge Castle in the new world.

| Version | dd9cb1cb | e6468755 |
|---|---:|---:|
| NeoForge 26.1.2 | 171.3 (169.8–174.1) | 95.7 (93.3–97.0) |
| NeoForge 1.21.1 | 166.2 (162.9–169.6) | 94.8 (94.8–96.7) |
| Forge 1.20.1 | 150.9 (148.6–151.9) | 96.0 (96.0–98.4) |

## Work per finished chunk across all lands

The largest increases were in structures and features, both serial stages. A tree or grove can ask for the paths first, so the footpath feature's own timer misses part of their cost. Allocation is cumulative across the work of generating chunks and their neighbours.

| Version | Structures (ms) | Features (ms) | Serial work (ms) | Allocation (MB) |
|---|---:|---:|---:|---:|
| NeoForge 26.1.2 | 0.09 → 4.32 | 1.66 → 5.07 | 8.26 → 16.40 | 10.7 → 13.6 |
| NeoForge 1.21.1 | 0.10 → 4.81 | 1.70 → 5.07 | 8.10 → 16.62 | 15.7 → 18.5 |
| Forge 1.20.1 | 0.11 → 6.67 | 1.71 → 5.01 | 8.91 → 19.12 | 17.3 → 20.2 |

## First request on NeoForge 26.1.2

In a separate diagnostic run per seed, the first request was one finished chunk at (0, 0) with its required neighbours. A temporary Java agent measured elapsed time, thread CPU time and allocated bytes at entry and return of `Footpaths.around` and `FootpathPlanner.plan`. Each first lookup planned 25 cells on a worldgen worker. The castle cell is included in the lookup, which in turn is included in the request. The times include cold JVM costs. The agent was absent from all throughput runs.

| Seed | Whole request (ms) | First lookup (ms) | Lookup CPU (ms) | Lookup allocation (decimal MB) | Castle cell (ms) |
|---|---:|---:|---:|---:|---:|
| 42 | 3227 | 1364 | 1360 | 622 | 666 |
| 1337 | 2979 | 1183 | 1180 | 644 | 402 |
| −7006652 | 2915 | 1245 | 1239 | 451 | 279 |

A second probe on seed 42 timed `FootpathLand.ground` too. Its 1,243 calls to sample actual ground accounted for 573 ms and 408 MB of a 1,269 ms, 602 MB first lookup. These are allocations on that worker, not retained heap. The worker can also incur long delays after warming up. At chunk (3600, 0) on seed 1337 one lookup took 750 ms.

## New land sizes, and a faster ground for footpaths that did not pay off

Measured at eca9043a with new [spots](spots.json), as the lands have moved, so the areas are other ones than above. NeoForge 26.1.2, three runs, median (lowest to highest).

| | New sizes | With the ground of 2 x 2 noise cells at once |
|---|---:|---:|
| Gielinor, all lands, chunks per second | 90.7 (90.6 to 90.7) | 89.6 (89.5 to 90.9) |
| Gielinor, 20 x 20 chunks | 143.8 (143.0 to 147.5) | 143.7 (143.3 to 147.2) |
| Overworld | 43.6 (42.7 to 44.4) | 44.3 (44.0 to 44.4) |
| Serial work, ms per finished chunk | 8.40 (8.36 to 8.49) | 8.46 (8.43 to 8.51) |

`GroundCells` sets up the game's noise anew for every cell of 4 x 4 columns. Doing that once for 2 x 2 cells left every chunk of `identity` on 26.1.2 as it was
and made the tests that plan footpaths some 13 to 20% faster (7.0 instead of 8.1 seconds and 4.7 instead of 5.9). But paths are planned ahead on a thread of their
own, so finished chunks came no faster than chance allows. It was taken out again.

## Full benchmark results for e6468755

## neoforge:26.1.2, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 53.2 (52.7 to 54.0) | 29.56 (28.94 to 29.70) | 37.0 (36.7 to 37.9) | 16.40 (16.13 to 16.54) | 87% | 61 | 13.6 |
| **Overworld** | 44.0 (43.4 to 44.3) | 54.68 (53.06 to 55.56) | 68.2 (67.9 to 69.1) | 18.02 (17.89 to 18.25) | 79% | 55 | 24.2 |
| Gielinor, 20 x 20 chunks | 95.7 (93.3 to 97.0) | 16.10 (15.92 to 16.99) | 22.1 (21.8 to 22.2) | 9.11 (9.11 to 9.38) | 88% | 110 | 8.5 |
| Overworld, 20 x 20 chunks | 94.5 (93.8 to 95.4) | 25.89 (25.37 to 26.31) | 29.3 (29.0 to 29.3) | 7.98 (7.93 to 8.11) | 76% | 125 | 10.8 |
| fossil_mushroom_forest | 65.1 (64.4 to 66.3) | 24.44 (23.58 to 25.88) | 32.8 (31.6 to 36.4) | 12.42 (12.41 to 12.95) | 82% | 81 | 11.3 |
| fossil_tar_swamp | 40.7 (40.6 to 40.8) | 33.26 (33.17 to 33.64) | 41.4 (40.6 to 43.1) | 22.22 (22.02 to 22.34) | 91% | 45 | 14.0 |
| fossil_valley | 51.2 (48.7 to 54.4) | 28.50 (28.15 to 29.62) | 35.6 (34.7 to 40.3) | 16.82 (15.77 to 17.89) | 86% | 59 | 10.7 |
| fremennik_icelands | 70.3 (68.5 to 70.4) | 25.04 (23.55 to 27.67) | 31.4 (31.1 to 33.3) | 11.92 (11.66 to 12.26) | 84% | 84 | 12.9 |
| fremennik_peaks | 41.6 (38.9 to 41.7) | 35.88 (34.86 to 36.21) | 45.6 (44.4 to 45.6) | 21.77 (21.47 to 23.10) | 90% | 46 | 20.6 |
| gielinor_beach | 110.7 (109.4 to 117.9) | 20.45 (18.23 to 23.01) | 26.6 (26.2 to 27.8) | 6.71 (6.19 to 7.05) | 74% | 149 | 9.1 |
| gielinor_ocean | 102.2 (100.2 to 127.0) | 21.22 (17.07 to 24.01) | 25.2 (22.3 to 25.5) | 7.44 (5.58 to 7.64) | 76% | 134 | 5.6 |
| gielinor_river | 50.3 (50.2 to 57.9) | 28.73 (27.58 to 28.78) | 35.6 (32.8 to 38.6) | 17.34 (14.83 to 17.35) | 87% | 58 | 12.1 |
| kandarin_woodlands | 35.9 (35.7 to 38.0) | 38.03 (36.66 to 39.13) | 47.0 (45.3 to 51.6) | 25.28 (23.72 to 25.32) | 90% | 40 | 18.1 |
| karamja_jungle | 66.4 (65.8 to 69.2) | 26.26 (25.88 to 26.60) | 37.3 (32.0 to 50.0) | 12.19 (12.10 to 12.70) | 84% | 82 | 14.8 |
| karamja_volcano | 62.3 (62.1 to 63.4) | 25.73 (25.41 to 26.85) | 31.9 (31.4 to 32.3) | 13.42 (13.11 to 13.51) | 83% | 75 | 16.0 |
| kharidian_desert | 55.2 (55.2 to 56.1) | 27.57 (27.31 to 30.42) | 37.2 (33.4 to 38.0) | 15.86 (15.57 to 15.95) | 88% | 63 | 12.2 |
| kharidian_oasis | 48.3 (42.4 to 50.0) | 31.21 (30.41 to 34.30) | 36.7 (36.6 to 40.0) | 18.25 (17.42 to 21.16) | 88% | 55 | 13.1 |
| misthalin_plains | 54.3 (53.1 to 54.4) | 29.68 (29.58 to 31.36) | 37.5 (37.3 to 40.2) | 15.91 (15.83 to 16.37) | 87% | 63 | 13.1 |
| misthalin_woods | 47.7 (38.0 to 48.6) | 31.00 (30.77 to 40.36) | 39.5 (37.8 to 45.2) | 18.05 (17.51 to 23.59) | 86% | 55 | 12.9 |
| morytania_forest | 52.1 (43.1 to 52.1) | 30.21 (29.10 to 32.23) | 35.9 (34.5 to 43.3) | 17.05 (17.04 to 21.08) | 89% | 59 | 15.2 |
| morytania_swamp | 66.1 (64.3 to 66.3) | 24.27 (24.03 to 27.67) | 31.4 (29.4 to 32.5) | 13.13 (12.99 to 13.40) | 86% | 76 | 10.2 |
| tirannwn_forest | 71.7 (64.1 to 74.6) | 25.89 (24.81 to 26.29) | 36.2 (34.1 to 38.0) | 10.91 (10.56 to 12.80) | 79% | 92 | 13.1 |
| troll_country | 64.5 (57.9 to 69.3) | 29.61 (28.73 to 29.89) | 34.2 (33.4 to 40.5) | 13.39 (12.23 to 15.10) | 86% | 75 | 15.8 |
| varlamore_savannah | 34.4 (27.5 to 46.0) | 39.50 (33.30 to 46.81) | 45.8 (39.1 to 57.5) | 27.33 (19.95 to 34.61) | 94% | 37 | 19.0 |
| wild lands | 45.1 (43.4 to 46.6) | 32.39 (30.55 to 33.82) | 39.8 (37.2 to 40.8) | 20.09 (19.45 to 21.07) | 91% | 50 | 13.0 |
| wilderness | 62.6 (53.2 to 66.3) | 24.84 (23.96 to 27.03) | 35.6 (32.5 to 36.6) | 13.56 (12.65 to 16.29) | 85% | 74 | 9.8 |
| wilderness_volcanic | 41.5 (40.9 to 45.8) | 35.18 (35.06 to 36.50) | 42.5 (41.4 to 47.7) | 22.04 (19.40 to 22.37) | 91% | 45 | 18.9 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 4.32 | 1.85 | 8.26 | 5.75 | 0.99 | 5.07 | 0.03 | 0.54 | 0.32 | 2.04 |
| **Overworld** | 4.50 | 10.66 | 22.59 | 8.40 | 0.86 | 4.23 | 0.03 | 0.75 | 0.39 | 2.28 |
| Gielinor, 20 x 20 chunks | 1.49 | 0.93 | 4.75 | 2.82 | 0.56 | 4.24 | 0.02 | 0.55 | 0.09 | 0.59 |
| Overworld, 20 x 20 chunks | 0.56 | 4.30 | 11.89 | 4.70 | 0.49 | 2.26 | 0.00 | 0.82 | 0.12 | 0.64 |
| fossil_mushroom_forest | 4.41 | 1.85 | 6.97 | 5.18 | 0.55 | 2.57 | 0.01 | 0.67 | 0.30 | 1.70 |
| fossil_tar_swamp | 7.37 | 1.82 | 7.01 | 4.61 | 1.12 | 8.96 | 0.10 | 0.31 | 0.29 | 1.70 |
| fossil_valley | 8.59 | 1.86 | 8.04 | 4.69 | 1.43 | 1.81 | 0.03 | 0.56 | 0.28 | 1.63 |
| fremennik_icelands | 2.48 | 1.66 | 9.21 | 7.17 | 0.74 | 1.48 | 0.02 | 0.26 | 0.32 | 1.98 |
| fremennik_peaks | 3.40 | 1.58 | 9.13 | 8.99 | 1.23 | 8.09 | 0.03 | 0.33 | 0.30 | 1.83 |
| gielinor_beach | 0.59 | 2.00 | 7.99 | 4.12 | 0.44 | 1.34 | 0.02 | 0.41 | 0.26 | 1.62 |
| gielinor_ocean | 4.20 | 1.78 | 8.50 | 1.50 | 0.58 | 1.13 | 0.00 | 0.74 | 0.27 | 1.83 |
| gielinor_river | 4.80 | 1.75 | 7.25 | 4.01 | 1.21 | 7.12 | 0.00 | 0.59 | 0.27 | 1.82 |
| kandarin_woodlands | 7.68 | 2.01 | 8.51 | 6.28 | 1.07 | 9.70 | 0.04 | 0.61 | 0.33 | 1.62 |
| karamja_jungle | 0.43 | 1.79 | 8.76 | 6.19 | 0.96 | 4.52 | 0.02 | 0.89 | 0.28 | 2.05 |
| karamja_volcano | 2.10 | 1.77 | 8.22 | 7.86 | 1.14 | 2.27 | 0.00 | 0.55 | 0.28 | 1.60 |
| kharidian_desert | 4.86 | 2.28 | 7.19 | 5.48 | 1.05 | 4.19 | 0.03 | 0.24 | 0.29 | 1.77 |
| kharidian_oasis | 5.16 | 2.59 | 7.83 | 5.26 | 1.92 | 5.91 | 0.02 | 0.54 | 0.28 | 1.71 |
| misthalin_plains | 3.63 | 1.78 | 9.30 | 7.47 | 1.16 | 3.87 | 0.04 | 0.42 | 0.35 | 1.84 |
| misthalin_woods | 5.85 | 1.80 | 8.47 | 5.52 | 0.85 | 5.43 | 0.02 | 0.88 | 0.40 | 2.12 |
| morytania_forest | 3.35 | 1.60 | 7.60 | 6.47 | 1.22 | 6.30 | 0.04 | 0.54 | 0.29 | 1.78 |
| morytania_swamp | 5.06 | 1.63 | 7.38 | 4.63 | 0.90 | 2.57 | 0.07 | 0.38 | 0.29 | 1.66 |
| tirannwn_forest | 0.70 | 1.52 | 8.97 | 5.73 | 0.51 | 3.85 | 0.04 | 1.19 | 0.35 | 1.78 |
| troll_country | 2.71 | 1.74 | 10.95 | 8.11 | 0.82 | 1.74 | 0.02 | 0.28 | 0.29 | 2.16 |
| varlamore_savannah | 8.38 | 1.70 | 8.23 | 6.76 | 0.60 | 11.43 | 0.04 | 0.34 | 0.35 | 1.94 |
| wild lands | 7.74 | 1.96 | 6.59 | 4.66 | 0.96 | 6.63 | 0.06 | 0.73 | 0.28 | 1.71 |
| wilderness | 5.69 | 1.76 | 6.83 | 4.34 | 0.97 | 1.82 | 0.00 | 0.47 | 0.29 | 1.75 |
| wilderness_volcanic | 3.82 | 1.95 | 9.44 | 6.77 | 1.23 | 10.34 | 0.00 | 0.45 | 0.28 | 1.75 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.26 | 0.60 | 3.67 | 2.55 | 0.44 | 3.24 | 0.03 | 0.26 | 0.02 | 0.15 |
| **Overworld** | 0.26 | 3.48 | 10.04 | 3.73 | 0.38 | 2.71 | 0.03 | 0.38 | 0.03 | 0.16 |
| Gielinor, 20 x 20 chunks | 0.24 | 0.55 | 3.30 | 1.96 | 0.39 | 3.50 | 0.02 | 0.30 | 0.02 | 0.13 |
| Overworld, 20 x 20 chunks | 0.09 | 2.54 | 8.25 | 3.27 | 0.34 | 1.86 | 0.00 | 0.63 | 0.03 | 0.15 |
| fossil_mushroom_forest | 0.26 | 0.60 | 3.10 | 2.30 | 0.24 | 1.65 | 0.01 | 0.27 | 0.02 | 0.12 |
| fossil_tar_swamp | 0.43 | 0.59 | 3.12 | 2.05 | 0.50 | 5.74 | 0.10 | 0.22 | 0.02 | 0.12 |
| fossil_valley | 0.50 | 0.61 | 3.57 | 2.09 | 0.64 | 1.16 | 0.03 | 0.28 | 0.02 | 0.12 |
| fremennik_icelands | 0.14 | 0.54 | 4.09 | 3.19 | 0.33 | 0.95 | 0.02 | 0.16 | 0.02 | 0.14 |
| fremennik_peaks | 0.21 | 0.52 | 4.06 | 4.00 | 0.55 | 5.17 | 0.03 | 0.21 | 0.02 | 0.13 |
| gielinor_beach | 0.04 | 0.65 | 3.55 | 1.83 | 0.19 | 0.86 | 0.02 | 0.25 | 0.02 | 0.12 |
| gielinor_ocean | 0.26 | 0.58 | 3.78 | 0.67 | 0.26 | 0.72 | 0.00 | 0.69 | 0.02 | 0.13 |
| gielinor_river | 0.28 | 0.57 | 3.22 | 1.78 | 0.54 | 4.56 | 0.00 | 0.43 | 0.02 | 0.13 |
| kandarin_woodlands | 0.45 | 0.66 | 3.78 | 2.79 | 0.47 | 6.21 | 0.04 | 0.22 | 0.02 | 0.12 |
| karamja_jungle | 0.03 | 0.58 | 3.89 | 2.75 | 0.43 | 2.89 | 0.02 | 0.25 | 0.02 | 0.15 |
| karamja_volcano | 0.12 | 0.58 | 3.65 | 3.49 | 0.51 | 1.46 | 0.00 | 0.43 | 0.02 | 0.11 |
| kharidian_desert | 0.28 | 0.74 | 3.19 | 2.44 | 0.47 | 2.68 | 0.03 | 0.19 | 0.02 | 0.13 |
| kharidian_oasis | 0.30 | 0.84 | 3.48 | 2.34 | 0.85 | 3.78 | 0.02 | 0.29 | 0.02 | 0.12 |
| misthalin_plains | 0.21 | 0.58 | 4.14 | 3.32 | 0.52 | 2.47 | 0.04 | 0.25 | 0.02 | 0.13 |
| misthalin_woods | 0.34 | 0.59 | 3.76 | 2.45 | 0.38 | 3.48 | 0.02 | 0.31 | 0.03 | 0.15 |
| morytania_forest | 0.20 | 0.52 | 3.38 | 2.88 | 0.54 | 4.03 | 0.04 | 0.22 | 0.02 | 0.13 |
| morytania_swamp | 0.30 | 0.53 | 3.28 | 2.06 | 0.40 | 1.65 | 0.07 | 0.15 | 0.02 | 0.12 |
| tirannwn_forest | 0.04 | 0.50 | 3.99 | 2.55 | 0.23 | 2.46 | 0.04 | 0.24 | 0.02 | 0.13 |
| troll_country | 0.16 | 0.57 | 4.87 | 3.60 | 0.36 | 1.11 | 0.02 | 0.19 | 0.02 | 0.15 |
| varlamore_savannah | 0.49 | 0.55 | 3.66 | 3.00 | 0.27 | 7.31 | 0.04 | 0.21 | 0.03 | 0.14 |
| wild lands | 0.45 | 0.64 | 2.93 | 2.07 | 0.43 | 4.24 | 0.06 | 0.26 | 0.02 | 0.12 |
| wilderness | 0.33 | 0.58 | 3.04 | 1.93 | 0.43 | 1.17 | 0.00 | 0.33 | 0.02 | 0.12 |
| wilderness_volcanic | 0.22 | 0.64 | 4.20 | 3.01 | 0.55 | 6.61 | 0.00 | 0.33 | 0.02 | 0.12 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:footpath | 1.281 | 8.04 in wilderness_volcanic |
| wildycraft:grove_kandarin | 0.526 | 6.00 in kandarin_woodlands |
| wildycraft:fossil_island | 0.430 | 8.02 in fossil_tar_swamp |
| wildycraft:grove_varlamore | 0.283 | 3.37 in gielinor_river |
| wildycraft:ore_dirt | 0.247 | 0.32 in kandarin_woodlands |
| wildycraft:grove_kharidian_oasis | 0.211 | 4.85 in kharidian_oasis |
| wildycraft:grove_fremennik_peaks | 0.151 | 3.47 in fremennik_peaks |
| wildycraft:grove_kharidian_desert | 0.143 | 3.29 in kharidian_desert |
| minecraft:freeze_top_layer | 0.132 | 0.27 in fremennik_peaks |
| wildycraft:ore_gravel | 0.119 | 0.15 in karamja_jungle |
| wildycraft:willows | 0.110 | 2.48 in misthalin_plains |
| wildycraft:grove_karamja_undergrowth | 0.102 | 2.35 in karamja_jungle |
| wildycraft:ore_coal | 0.089 | 0.10 in wilderness_volcanic |
| wildycraft:grove_tirannwn | 0.089 | 2.03 in tirannwn_forest |
| wildycraft:trees_misthalin_woods | 0.086 | 1.98 in misthalin_woods |
| wildycraft:grove_morytania_swamp | 0.061 | 1.41 in morytania_swamp |
| minecraft:patch_grass_jungle | 0.056 | 0.33 in fossil_valley |
| wildycraft:troll_rock | 0.055 | 0.72 in fremennik_peaks |
| wildycraft:grove_morytania_forest | 0.045 | 1.04 in morytania_forest |
| wildycraft:ore_iron | 0.044 | 0.05 in morytania_swamp |
| wildycraft:spring_water | 0.043 | 0.05 in karamja_jungle |
| wildycraft:grove_karamja_volcano | 0.036 | 0.83 in karamja_volcano |
| wildycraft:ore_emerald | 0.035 | 0.21 in wilderness_volcanic |
| wildycraft:grove_karamja_jungle | 0.031 | 0.72 in karamja_jungle |
| wildycraft:warzone | 0.030 | 0.39 in wilderness |
| wildycraft:lake_water | 0.028 | 0.09 in fremennik_icelands |
| wildycraft:lava_crack | 0.024 | 0.34 in wilderness |
| wildycraft:snow_drift | 0.023 | 0.18 in troll_country |
| minecraft:seagrass_normal | 0.019 | 0.35 in gielinor_ocean |
| wildycraft:ore_copper | 0.018 | 0.02 in tirannwn_forest |

## neoforge:1.21.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 51.8 (51.4 to 52.1) | 31.37 (31.02 to 31.45) | 37.1 (36.8 to 37.4) | 16.62 (16.45 to 16.69) | 86% | 60 | 18.5 |
| **Overworld** | 40.2 (40.1 to 40.5) | 75.88 (75.11 to 77.56) | 88.6 (87.1 to 89.7) | 18.04 (17.83 to 18.04) | 72% | 55 | 30.3 |
| Gielinor, 20 x 20 chunks | 94.8 (94.8 to 96.7) | 16.30 (16.30 to 17.70) | 22.1 (21.9 to 23.0) | 9.05 (8.89 to 9.11) | 86% | 111 | 11.9 |
| Overworld, 20 x 20 chunks | 83.9 (83.0 to 84.5) | 37.50 (36.73 to 38.16) | 40.5 (39.0 to 41.2) | 8.31 (8.22 to 8.32) | 69% | 120 | 15.9 |
| fossil_mushroom_forest | 63.1 (61.2 to 65.4) | 28.34 (25.36 to 28.49) | 33.3 (30.6 to 33.9) | 12.66 (11.96 to 13.41) | 80% | 79 | 16.6 |
| fossil_tar_swamp | 39.8 (39.5 to 39.9) | 35.36 (34.77 to 36.31) | 40.6 (40.2 to 41.9) | 22.64 (22.61 to 22.74) | 90% | 44 | 18.9 |
| fossil_valley | 48.2 (47.3 to 50.0) | 31.98 (30.30 to 34.00) | 36.7 (36.2 to 39.2) | 17.83 (16.92 to 18.16) | 86% | 56 | 16.1 |
| fremennik_icelands | 67.9 (66.3 to 68.2) | 26.88 (25.30 to 28.56) | 31.2 (29.8 to 33.3) | 12.02 (11.92 to 12.07) | 82% | 83 | 17.7 |
| fremennik_peaks | 40.8 (40.0 to 41.6) | 39.03 (38.02 to 39.59) | 47.3 (42.8 to 49.1) | 21.87 (21.35 to 22.15) | 89% | 46 | 25.0 |
| gielinor_beach | 112.5 (110.2 to 114.9) | 19.62 (19.41 to 20.12) | 23.4 (23.3 to 26.7) | 6.38 (6.33 to 6.60) | 73% | 157 | 14.1 |
| gielinor_ocean | 108.5 (98.9 to 113.3) | 20.26 (19.20 to 23.79) | 23.4 (22.3 to 26.7) | 6.62 (5.91 to 7.53) | 72% | 151 | 10.5 |
| gielinor_river | 50.7 (48.8 to 53.6) | 30.98 (29.68 to 34.65) | 37.8 (35.8 to 39.7) | 16.94 (15.99 to 17.49) | 86% | 59 | 17.0 |
| kandarin_woodlands | 35.7 (34.5 to 35.8) | 38.96 (38.59 to 43.82) | 48.6 (45.6 to 50.3) | 25.25 (25.06 to 25.69) | 90% | 40 | 22.9 |
| karamja_jungle | 67.4 (63.4 to 69.2) | 26.77 (26.59 to 31.20) | 35.5 (33.3 to 36.4) | 11.95 (11.49 to 12.66) | 80% | 84 | 19.8 |
| karamja_volcano | 60.3 (60.2 to 61.4) | 29.44 (28.90 to 31.02) | 34.7 (32.8 to 36.6) | 13.43 (13.43 to 13.68) | 82% | 74 | 20.9 |
| kharidian_desert | 53.9 (51.7 to 54.2) | 29.22 (28.53 to 32.74) | 35.0 (33.9 to 37.0) | 16.04 (15.98 to 16.13) | 87% | 62 | 17.2 |
| kharidian_oasis | 46.2 (40.1 to 47.6) | 34.66 (33.61 to 36.28) | 40.9 (38.1 to 45.2) | 19.01 (17.97 to 22.15) | 88% | 53 | 18.0 |
| misthalin_plains | 51.7 (51.0 to 52.7) | 28.79 (28.60 to 30.84) | 37.7 (34.1 to 40.2) | 16.65 (16.24 to 16.90) | 86% | 60 | 18.1 |
| misthalin_woods | 46.0 (36.3 to 48.3) | 34.97 (31.70 to 36.96) | 40.5 (37.3 to 45.8) | 18.29 (17.63 to 24.46) | 85% | 55 | 17.9 |
| morytania_forest | 48.5 (42.4 to 51.2) | 35.01 (30.37 to 38.18) | 41.4 (34.1 to 43.8) | 17.62 (17.24 to 21.28) | 88% | 57 | 20.0 |
| morytania_swamp | 62.7 (61.5 to 63.1) | 26.16 (24.99 to 27.17) | 31.2 (30.3 to 33.0) | 13.61 (13.32 to 14.05) | 86% | 73 | 15.3 |
| tirannwn_forest | 70.2 (62.3 to 71.5) | 29.85 (25.52 to 30.78) | 36.4 (32.5 to 38.8) | 10.96 (10.49 to 12.97) | 77% | 91 | 18.0 |
| troll_country | 64.4 (63.2 to 64.8) | 30.00 (28.22 to 30.33) | 33.3 (31.6 to 34.7) | 13.13 (13.13 to 13.21) | 85% | 76 | 20.3 |
| varlamore_savannah | 34.4 (26.9 to 42.6) | 39.28 (35.28 to 47.35) | 46.7 (39.8 to 55.0) | 27.11 (21.50 to 35.38) | 93% | 37 | 24.0 |
| wild lands | 43.3 (41.5 to 43.6) | 35.11 (33.81 to 37.39) | 40.9 (38.0 to 41.6) | 20.84 (20.44 to 21.64) | 90% | 48 | 17.9 |
| wilderness | 61.8 (51.1 to 62.1) | 27.23 (25.85 to 29.13) | 35.5 (32.3 to 35.9) | 13.39 (13.31 to 16.88) | 83% | 75 | 14.7 |
| wilderness_volcanic | 42.8 (41.2 to 44.7) | 35.07 (33.93 to 39.83) | 42.7 (40.3 to 44.4) | 21.15 (20.04 to 21.48) | 90% | 47 | 23.5 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 4.81 | 1.89 | 10.46 | 5.67 | 0.97 | 5.07 | 0.02 | 0.59 | 1.64 | 0.00 |
| **Overworld** | 4.14 | 9.16 | 45.91 | 8.35 | 1.13 | 4.26 | 0.02 | 0.88 | 1.80 | 0.00 |
| Gielinor, 20 x 20 chunks | 1.49 | 0.96 | 5.31 | 2.86 | 0.55 | 4.00 | 0.02 | 0.59 | 0.48 | 0.00 |
| Overworld, 20 x 20 chunks | 0.74 | 4.79 | 23.53 | 4.59 | 0.68 | 2.25 | 0.00 | 0.90 | 0.57 | 0.00 |
| fossil_mushroom_forest | 4.45 | 1.99 | 10.25 | 4.96 | 0.54 | 2.64 | 0.00 | 0.76 | 1.59 | 0.00 |
| fossil_tar_swamp | 7.96 | 1.95 | 8.88 | 4.58 | 1.09 | 8.96 | 0.06 | 0.33 | 1.57 | 0.00 |
| fossil_valley | 9.29 | 2.03 | 9.23 | 4.59 | 1.41 | 1.53 | 0.03 | 0.67 | 1.58 | 0.00 |
| fremennik_icelands | 2.76 | 1.77 | 11.20 | 6.99 | 0.72 | 1.46 | 0.01 | 0.29 | 1.56 | 0.00 |
| fremennik_peaks | 3.51 | 1.76 | 12.96 | 8.84 | 1.18 | 8.07 | 0.03 | 0.33 | 1.67 | 0.00 |
| gielinor_beach | 0.54 | 2.07 | 9.47 | 4.04 | 0.43 | 1.33 | 0.02 | 0.41 | 1.51 | 0.00 |
| gielinor_ocean | 3.77 | 1.78 | 9.47 | 1.13 | 0.61 | 1.12 | 0.00 | 0.82 | 1.51 | 0.00 |
| gielinor_river | 4.65 | 1.88 | 9.93 | 4.03 | 1.21 | 6.90 | 0.00 | 0.73 | 1.49 | 0.00 |
| kandarin_woodlands | 8.53 | 2.04 | 9.75 | 6.27 | 1.12 | 9.61 | 0.03 | 0.69 | 1.69 | 0.00 |
| karamja_jungle | 0.46 | 1.85 | 10.87 | 5.90 | 0.92 | 4.23 | 0.02 | 0.93 | 1.60 | 0.00 |
| karamja_volcano | 2.29 | 1.83 | 11.58 | 7.71 | 1.10 | 2.31 | 0.00 | 0.61 | 1.55 | 0.00 |
| kharidian_desert | 5.36 | 2.47 | 8.96 | 5.48 | 1.03 | 4.11 | 0.02 | 0.26 | 1.51 | 0.00 |
| kharidian_oasis | 5.73 | 2.72 | 9.31 | 5.31 | 1.88 | 5.88 | 0.01 | 0.61 | 1.55 | 0.00 |
| misthalin_plains | 4.03 | 1.73 | 8.65 | 7.58 | 1.14 | 3.87 | 0.03 | 0.49 | 1.67 | 0.00 |
| misthalin_woods | 6.47 | 1.76 | 9.53 | 5.46 | 0.84 | 5.52 | 0.02 | 1.03 | 1.77 | 0.00 |
| morytania_forest | 3.65 | 1.72 | 9.83 | 6.40 | 1.19 | 6.51 | 0.03 | 0.59 | 1.52 | 0.00 |
| morytania_swamp | 5.59 | 1.71 | 8.37 | 4.59 | 0.88 | 2.51 | 0.05 | 0.52 | 1.56 | 0.00 |
| tirannwn_forest | 0.74 | 1.71 | 12.34 | 5.64 | 0.50 | 3.93 | 0.03 | 1.32 | 1.56 | 0.00 |
| troll_country | 2.51 | 1.71 | 12.99 | 8.07 | 0.81 | 1.75 | 0.02 | 0.33 | 1.66 | 0.00 |
| varlamore_savannah | 8.82 | 1.77 | 8.27 | 6.67 | 0.61 | 11.56 | 0.04 | 0.42 | 1.57 | 0.00 |
| wild lands | 8.71 | 2.07 | 9.68 | 4.60 | 0.92 | 6.51 | 0.03 | 0.85 | 1.55 | 0.00 |
| wilderness | 6.32 | 1.85 | 8.60 | 4.32 | 0.95 | 1.81 | 0.00 | 0.50 | 1.55 | 0.00 |
| wilderness_volcanic | 3.50 | 1.94 | 9.99 | 6.73 | 1.19 | 9.97 | 0.00 | 0.44 | 1.59 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.28 | 0.62 | 4.65 | 2.52 | 0.43 | 3.25 | 0.02 | 0.28 | 0.11 | 0.00 |
| **Overworld** | 0.24 | 2.99 | 20.41 | 3.71 | 0.50 | 2.73 | 0.02 | 0.40 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.24 | 0.57 | 3.69 | 1.99 | 0.38 | 3.30 | 0.02 | 0.35 | 0.11 | 0.00 |
| Overworld, 20 x 20 chunks | 0.12 | 2.84 | 16.34 | 3.19 | 0.47 | 1.86 | 0.00 | 0.55 | 0.13 | 0.00 |
| fossil_mushroom_forest | 0.26 | 0.65 | 4.56 | 2.20 | 0.24 | 1.69 | 0.00 | 0.26 | 0.11 | 0.00 |
| fossil_tar_swamp | 0.46 | 0.64 | 3.95 | 2.03 | 0.48 | 5.73 | 0.06 | 0.25 | 0.11 | 0.00 |
| fossil_valley | 0.54 | 0.66 | 4.10 | 2.04 | 0.63 | 0.98 | 0.03 | 0.31 | 0.11 | 0.00 |
| fremennik_icelands | 0.16 | 0.58 | 4.98 | 3.11 | 0.32 | 0.93 | 0.01 | 0.17 | 0.11 | 0.00 |
| fremennik_peaks | 0.22 | 0.57 | 5.76 | 3.93 | 0.52 | 5.16 | 0.03 | 0.24 | 0.12 | 0.00 |
| gielinor_beach | 0.03 | 0.68 | 4.21 | 1.79 | 0.19 | 0.85 | 0.02 | 0.26 | 0.11 | 0.00 |
| gielinor_ocean | 0.24 | 0.58 | 4.21 | 0.50 | 0.27 | 0.72 | 0.00 | 0.55 | 0.11 | 0.00 |
| gielinor_river | 0.27 | 0.61 | 4.41 | 1.79 | 0.54 | 4.41 | 0.00 | 0.49 | 0.11 | 0.00 |
| kandarin_woodlands | 0.50 | 0.67 | 4.33 | 2.79 | 0.50 | 6.15 | 0.03 | 0.26 | 0.12 | 0.00 |
| karamja_jungle | 0.03 | 0.60 | 4.83 | 2.62 | 0.41 | 2.70 | 0.02 | 0.24 | 0.11 | 0.00 |
| karamja_volcano | 0.13 | 0.60 | 5.15 | 3.43 | 0.49 | 1.48 | 0.00 | 0.43 | 0.11 | 0.00 |
| kharidian_desert | 0.31 | 0.81 | 3.98 | 2.44 | 0.46 | 2.63 | 0.02 | 0.20 | 0.11 | 0.00 |
| kharidian_oasis | 0.33 | 0.89 | 4.14 | 2.36 | 0.83 | 3.76 | 0.01 | 0.29 | 0.11 | 0.00 |
| misthalin_plains | 0.24 | 0.56 | 3.84 | 3.37 | 0.51 | 2.47 | 0.03 | 0.26 | 0.12 | 0.00 |
| misthalin_woods | 0.38 | 0.58 | 4.24 | 2.42 | 0.37 | 3.54 | 0.02 | 0.32 | 0.13 | 0.00 |
| morytania_forest | 0.21 | 0.56 | 4.37 | 2.85 | 0.53 | 4.16 | 0.03 | 0.25 | 0.11 | 0.00 |
| morytania_swamp | 0.33 | 0.56 | 3.72 | 2.04 | 0.39 | 1.61 | 0.05 | 0.19 | 0.11 | 0.00 |
| tirannwn_forest | 0.04 | 0.56 | 5.49 | 2.51 | 0.22 | 2.51 | 0.03 | 0.27 | 0.11 | 0.00 |
| troll_country | 0.15 | 0.56 | 5.78 | 3.59 | 0.36 | 1.12 | 0.02 | 0.23 | 0.12 | 0.00 |
| varlamore_savannah | 0.52 | 0.58 | 3.68 | 2.96 | 0.27 | 7.40 | 0.04 | 0.27 | 0.11 | 0.00 |
| wild lands | 0.51 | 0.67 | 4.30 | 2.04 | 0.41 | 4.17 | 0.03 | 0.28 | 0.11 | 0.00 |
| wilderness | 0.37 | 0.60 | 3.82 | 1.92 | 0.42 | 1.16 | 0.00 | 0.31 | 0.11 | 0.00 |
| wilderness_volcanic | 0.20 | 0.63 | 4.44 | 2.99 | 0.53 | 6.38 | 0.00 | 0.31 | 0.11 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:footpath | 1.323 | 7.83 in wilderness_volcanic |
| wildycraft:grove_kandarin | 0.496 | 5.80 in kandarin_woodlands |
| wildycraft:fossil_island | 0.433 | 8.00 in fossil_tar_swamp |
| wildycraft:grove_varlamore | 0.276 | 3.33 in gielinor_river |
| wildycraft:ore_dirt | 0.232 | 0.31 in karamja_jungle |
| wildycraft:grove_kharidian_oasis | 0.209 | 4.81 in kharidian_oasis |
| wildycraft:grove_fremennik_peaks | 0.150 | 3.46 in fremennik_peaks |
| wildycraft:grove_kharidian_desert | 0.140 | 3.20 in kharidian_desert |
| minecraft:freeze_top_layer | 0.133 | 0.26 in fremennik_peaks |
| wildycraft:ore_gravel | 0.112 | 0.15 in karamja_jungle |
| wildycraft:willows | 0.108 | 2.44 in misthalin_plains |
| wildycraft:grove_tirannwn | 0.093 | 2.13 in tirannwn_forest |
| wildycraft:trees_misthalin_woods | 0.088 | 2.01 in misthalin_woods |
| wildycraft:grove_karamja_undergrowth | 0.087 | 1.99 in karamja_jungle |
| wildycraft:ore_coal | 0.082 | 0.10 in fremennik_peaks |
| wildycraft:grove_morytania_swamp | 0.062 | 1.42 in morytania_swamp |
| minecraft:patch_grass_jungle | 0.059 | 0.35 in fossil_valley |
| wildycraft:troll_rock | 0.054 | 0.70 in fremennik_peaks |
| wildycraft:grove_morytania_forest | 0.047 | 1.08 in morytania_forest |
| wildycraft:spring_water | 0.044 | 0.05 in kandarin_woodlands |
| wildycraft:ore_iron | 0.043 | 0.04 in tirannwn_forest |
| wildycraft:grove_karamja_volcano | 0.035 | 0.81 in karamja_volcano |
| wildycraft:ore_emerald | 0.035 | 0.21 in wilderness_volcanic |
| wildycraft:grove_karamja_jungle | 0.034 | 0.78 in karamja_jungle |
| wildycraft:warzone | 0.031 | 0.40 in wilderness |
| wildycraft:lake_water | 0.029 | 0.09 in fremennik_icelands |
| wildycraft:lava_crack | 0.026 | 0.37 in wilderness |
| wildycraft:snow_drift | 0.023 | 0.18 in troll_country |
| minecraft:amethyst_geode | 0.022 | 0.51 in tirannwn_forest |
| minecraft:seagrass_normal | 0.018 | 0.33 in gielinor_ocean |

## forge:1.20.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 45.2 (44.9 to 47.2) | 33.43 (32.52 to 33.65) | 43.5 (42.1 to 43.8) | 19.12 (18.28 to 19.28) | 86% | 52 | 20.2 |
| **Overworld** | 43.8 (43.5 to 44.5) | 68.04 (66.71 to 70.20) | 84.3 (80.3 to 84.6) | 17.36 (17.15 to 17.48) | 76% | 58 | 30.0 |
| Gielinor, 20 x 20 chunks | 96.0 (96.0 to 98.4) | 17.12 (16.51 to 17.70) | 24.9 (24.9 to 26.7) | 8.90 (8.56 to 8.97) | 85% | 112 | 12.5 |
| Overworld, 20 x 20 chunks | 85.6 (85.0 to 87.5) | 40.39 (39.48 to 41.96) | 46.9 (45.1 to 47.9) | 8.46 (8.27 to 8.63) | 72% | 118 | 16.8 |
| fossil_mushroom_forest | 55.1 (55.0 to 58.6) | 29.02 (27.63 to 29.49) | 36.6 (34.8 to 38.1) | 15.04 (14.03 to 15.14) | 83% | 66 | 18.2 |
| fossil_tar_swamp | 34.6 (34.0 to 35.9) | 39.56 (39.44 to 42.25) | 51.6 (48.6 to 52.2) | 25.94 (25.11 to 26.34) | 90% | 39 | 20.5 |
| fossil_valley | 35.4 (35.2 to 35.6) | 39.33 (38.80 to 41.84) | 50.8 (48.0 to 52.0) | 25.36 (25.20 to 25.59) | 90% | 39 | 18.2 |
| fremennik_icelands | 61.6 (60.7 to 63.3) | 26.97 (26.88 to 27.34) | 34.8 (34.7 to 35.6) | 13.08 (12.64 to 13.31) | 81% | 76 | 19.2 |
| fremennik_peaks | 35.5 (35.1 to 37.4) | 39.96 (39.59 to 41.91) | 53.6 (49.5 to 56.6) | 24.78 (23.42 to 25.53) | 88% | 40 | 26.7 |
| gielinor_beach | 95.8 (93.8 to 97.0) | 20.73 (20.61 to 23.17) | 29.8 (27.3 to 30.3) | 7.41 (7.25 to 7.49) | 72% | 135 | 15.5 |
| gielinor_ocean | 85.2 (84.3 to 93.3) | 22.55 (21.64 to 22.92) | 28.6 (28.0 to 28.9) | 8.93 (7.79 to 8.97) | 75% | 112 | 12.2 |
| gielinor_river | 42.0 (41.2 to 43.5) | 34.52 (33.81 to 35.05) | 43.6 (42.5 to 45.0) | 20.91 (20.04 to 21.27) | 88% | 48 | 18.5 |
| kandarin_woodlands | 34.6 (33.0 to 35.0) | 40.19 (40.05 to 40.67) | 51.9 (50.2 to 52.5) | 25.81 (25.52 to 27.02) | 89% | 39 | 24.2 |
| karamja_jungle | 61.3 (59.9 to 61.7) | 27.13 (26.01 to 29.17) | 39.1 (38.8 to 49.2) | 12.68 (12.64 to 13.60) | 78% | 79 | 21.5 |
| karamja_volcano | 40.7 (39.6 to 48.1) | 35.86 (33.27 to 36.64) | 44.2 (40.5 to 50.9) | 21.40 (17.70 to 22.18) | 87% | 47 | 22.8 |
| kharidian_desert | 50.0 (49.4 to 52.1) | 31.00 (28.26 to 31.07) | 39.1 (37.5 to 40.2) | 17.15 (16.01 to 17.26) | 85% | 58 | 18.8 |
| kharidian_oasis | 44.8 (39.5 to 48.2) | 33.16 (32.08 to 35.64) | 42.7 (42.3 to 44.5) | 19.20 (18.02 to 22.21) | 87% | 52 | 19.7 |
| misthalin_plains | 49.1 (48.4 to 50.8) | 30.60 (29.63 to 30.89) | 40.2 (40.0 to 40.8) | 17.23 (16.96 to 17.36) | 85% | 58 | 19.7 |
| misthalin_woods | 44.1 (34.7 to 47.2) | 32.89 (32.09 to 43.32) | 44.8 (41.1 to 61.1) | 19.51 (18.03 to 25.73) | 86% | 51 | 19.8 |
| morytania_forest | 42.3 (37.1 to 44.8) | 35.22 (34.76 to 38.57) | 43.6 (43.1 to 48.0) | 20.99 (19.86 to 24.19) | 89% | 48 | 21.7 |
| morytania_swamp | 53.4 (53.0 to 58.1) | 29.45 (26.10 to 31.58) | 37.0 (33.6 to 40.0) | 16.05 (14.58 to 16.17) | 86% | 62 | 16.8 |
| tirannwn_forest | 64.9 (59.0 to 66.2) | 28.37 (28.19 to 28.59) | 39.5 (39.4 to 43.0) | 12.71 (11.88 to 13.95) | 82% | 79 | 19.8 |
| troll_country | 47.5 (47.0 to 55.3) | 32.22 (31.43 to 34.65) | 40.6 (39.8 to 42.0) | 17.86 (15.56 to 18.18) | 85% | 56 | 22.1 |
| varlamore_savannah | 30.5 (26.8 to 37.7) | 43.99 (36.69 to 46.99) | 53.8 (44.8 to 60.2) | 30.15 (23.79 to 35.00) | 92% | 33 | 26.0 |
| wild lands | 35.7 (35.0 to 38.3) | 38.96 (37.55 to 39.94) | 48.0 (47.8 to 51.4) | 25.41 (23.56 to 25.87) | 91% | 39 | 19.9 |
| wilderness | 57.9 (47.5 to 62.8) | 26.60 (25.62 to 39.23) | 39.1 (34.8 to 49.1) | 14.43 (12.91 to 17.91) | 84% | 69 | 16.1 |
| wilderness_volcanic | 38.8 (37.1 to 41.3) | 36.97 (36.78 to 37.67) | 48.0 (46.7 to 49.5) | 23.23 (21.43 to 24.12) | 89% | 43 | 24.9 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 6.67 | 1.77 | 9.85 | 6.42 | 1.00 | 5.01 | 0.04 | 0.72 | 1.85 | 0.00 |
| **Overworld** | 2.81 | 9.18 | 38.61 | 9.57 | 1.15 | 3.81 | 0.03 | 1.05 | 1.85 | 0.00 |
| Gielinor, 20 x 20 chunks | 1.05 | 0.98 | 6.07 | 3.20 | 0.56 | 4.05 | 0.04 | 0.70 | 0.53 | 0.00 |
| Overworld, 20 x 20 chunks | 0.47 | 4.43 | 25.71 | 5.21 | 0.67 | 2.09 | 0.01 | 1.08 | 0.63 | 0.00 |
| fossil_mushroom_forest | 6.34 | 1.78 | 9.42 | 5.57 | 0.54 | 2.52 | 0.02 | 0.86 | 1.75 | 0.00 |
| fossil_tar_swamp | 10.85 | 1.83 | 9.21 | 5.02 | 1.12 | 8.82 | 0.11 | 0.46 | 2.12 | 0.00 |
| fossil_valley | 16.96 | 1.83 | 9.42 | 5.25 | 1.42 | 1.74 | 0.05 | 0.82 | 1.62 | 0.00 |
| fremennik_icelands | 2.80 | 1.59 | 10.25 | 8.05 | 0.75 | 1.48 | 0.02 | 0.31 | 1.78 | 0.00 |
| fremennik_peaks | 5.29 | 1.59 | 12.50 | 10.32 | 1.22 | 7.91 | 0.04 | 0.36 | 1.88 | 0.00 |
| gielinor_beach | 1.07 | 1.92 | 9.30 | 4.50 | 0.48 | 1.29 | 0.04 | 0.51 | 1.78 | 0.00 |
| gielinor_ocean | 6.12 | 1.69 | 9.63 | 1.16 | 0.57 | 1.04 | 0.01 | 0.97 | 1.58 | 0.00 |
| gielinor_river | 8.28 | 1.75 | 9.29 | 4.42 | 1.26 | 6.97 | 0.01 | 0.74 | 1.75 | 0.00 |
| kandarin_woodlands | 7.97 | 1.66 | 10.02 | 7.33 | 1.22 | 9.36 | 0.05 | 0.86 | 1.62 | 0.00 |
| karamja_jungle | 0.53 | 1.77 | 9.95 | 6.99 | 0.94 | 4.16 | 0.04 | 1.11 | 1.61 | 0.00 |
| karamja_volcano | 8.95 | 1.66 | 10.56 | 8.99 | 1.12 | 2.33 | 0.01 | 0.70 | 1.89 | 0.00 |
| kharidian_desert | 5.84 | 2.28 | 9.51 | 6.00 | 1.07 | 4.11 | 0.04 | 0.32 | 1.66 | 0.00 |
| kharidian_oasis | 5.87 | 2.44 | 8.98 | 5.67 | 1.88 | 5.76 | 0.03 | 0.70 | 1.82 | 0.00 |
| misthalin_plains | 3.96 | 1.71 | 9.29 | 8.21 | 1.20 | 3.81 | 0.04 | 0.58 | 2.07 | 0.00 |
| misthalin_woods | 6.68 | 1.63 | 9.18 | 6.35 | 0.87 | 5.48 | 0.04 | 1.20 | 2.01 | 0.00 |
| morytania_forest | 6.15 | 1.63 | 10.15 | 7.31 | 1.23 | 6.21 | 0.03 | 0.74 | 1.83 | 0.00 |
| morytania_swamp | 7.45 | 1.55 | 9.32 | 5.06 | 0.89 | 2.55 | 0.08 | 0.62 | 1.72 | 0.00 |
| tirannwn_forest | 1.12 | 1.68 | 10.91 | 6.46 | 0.53 | 4.00 | 0.04 | 1.55 | 1.75 | 0.00 |
| troll_country | 5.90 | 1.60 | 12.07 | 9.54 | 0.85 | 1.68 | 0.03 | 0.34 | 1.65 | 0.00 |
| varlamore_savannah | 10.21 | 1.64 | 9.00 | 7.51 | 0.66 | 11.39 | 0.06 | 0.54 | 1.76 | 0.00 |
| wild lands | 12.82 | 1.75 | 9.20 | 5.20 | 0.96 | 6.39 | 0.05 | 1.05 | 1.56 | 0.00 |
| wilderness | 6.42 | 1.63 | 8.73 | 5.08 | 0.98 | 1.75 | 0.01 | 0.58 | 1.83 | 0.00 |
| wilderness_volcanic | 4.95 | 1.74 | 9.69 | 7.77 | 1.23 | 10.09 | 0.01 | 0.55 | 1.81 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.39 | 0.58 | 4.38 | 2.85 | 0.44 | 3.21 | 0.04 | 0.25 | 0.12 | 0.00 |
| **Overworld** | 0.16 | 3.00 | 17.16 | 4.25 | 0.51 | 2.44 | 0.03 | 0.36 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.17 | 0.58 | 4.21 | 2.22 | 0.39 | 3.35 | 0.04 | 0.39 | 0.12 | 0.00 |
| Overworld, 20 x 20 chunks | 0.08 | 2.62 | 17.86 | 3.62 | 0.47 | 1.73 | 0.01 | 0.81 | 0.15 | 0.00 |
| fossil_mushroom_forest | 0.37 | 0.58 | 4.18 | 2.48 | 0.24 | 1.61 | 0.02 | 0.28 | 0.12 | 0.00 |
| fossil_tar_swamp | 0.63 | 0.60 | 4.09 | 2.23 | 0.50 | 5.64 | 0.11 | 0.21 | 0.15 | 0.00 |
| fossil_valley | 0.99 | 0.60 | 4.18 | 2.33 | 0.63 | 1.12 | 0.05 | 0.29 | 0.12 | 0.00 |
| fremennik_icelands | 0.16 | 0.52 | 4.56 | 3.58 | 0.33 | 0.95 | 0.02 | 0.14 | 0.13 | 0.00 |
| fremennik_peaks | 0.33 | 0.52 | 5.56 | 4.58 | 0.54 | 5.06 | 0.04 | 0.17 | 0.13 | 0.00 |
| gielinor_beach | 0.07 | 0.63 | 4.13 | 2.00 | 0.21 | 0.83 | 0.04 | 0.23 | 0.13 | 0.00 |
| gielinor_ocean | 0.39 | 0.55 | 4.28 | 0.52 | 0.25 | 0.67 | 0.01 | 0.55 | 0.11 | 0.00 |
| gielinor_river | 0.48 | 0.57 | 4.13 | 1.96 | 0.56 | 4.46 | 0.01 | 0.45 | 0.12 | 0.00 |
| kandarin_woodlands | 0.47 | 0.54 | 4.46 | 3.26 | 0.54 | 5.99 | 0.05 | 0.23 | 0.12 | 0.00 |
| karamja_jungle | 0.03 | 0.58 | 4.42 | 3.11 | 0.42 | 2.66 | 0.04 | 0.25 | 0.11 | 0.00 |
| karamja_volcano | 0.52 | 0.54 | 4.69 | 3.99 | 0.50 | 1.49 | 0.01 | 0.36 | 0.13 | 0.00 |
| kharidian_desert | 0.34 | 0.74 | 4.22 | 2.67 | 0.48 | 2.63 | 0.04 | 0.16 | 0.12 | 0.00 |
| kharidian_oasis | 0.34 | 0.80 | 3.99 | 2.52 | 0.84 | 3.69 | 0.03 | 0.27 | 0.13 | 0.00 |
| misthalin_plains | 0.23 | 0.56 | 4.13 | 3.65 | 0.53 | 2.44 | 0.04 | 0.25 | 0.14 | 0.00 |
| misthalin_woods | 0.39 | 0.53 | 4.08 | 2.82 | 0.39 | 3.51 | 0.04 | 0.30 | 0.14 | 0.00 |
| morytania_forest | 0.36 | 0.53 | 4.51 | 3.25 | 0.54 | 3.97 | 0.03 | 0.25 | 0.13 | 0.00 |
| morytania_swamp | 0.44 | 0.51 | 4.14 | 2.25 | 0.39 | 1.63 | 0.08 | 0.17 | 0.12 | 0.00 |
| tirannwn_forest | 0.07 | 0.55 | 4.85 | 2.87 | 0.23 | 2.56 | 0.04 | 0.21 | 0.12 | 0.00 |
| troll_country | 0.34 | 0.52 | 5.37 | 4.24 | 0.38 | 1.07 | 0.03 | 0.16 | 0.12 | 0.00 |
| varlamore_savannah | 0.60 | 0.54 | 4.00 | 3.34 | 0.29 | 7.29 | 0.06 | 0.22 | 0.13 | 0.00 |
| wild lands | 0.75 | 0.57 | 4.09 | 2.31 | 0.43 | 4.09 | 0.05 | 0.27 | 0.11 | 0.00 |
| wilderness | 0.37 | 0.53 | 3.88 | 2.26 | 0.43 | 1.12 | 0.01 | 0.27 | 0.13 | 0.00 |
| wilderness_volcanic | 0.29 | 0.57 | 4.31 | 3.45 | 0.54 | 6.45 | 0.01 | 0.27 | 0.13 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:footpath | 1.380 | 7.88 in wilderness_volcanic |
| wildycraft:grove_kandarin | 0.551 | 7.16 in kandarin_woodlands |
| wildycraft:fossil_island | 0.429 | 7.90 in fossil_tar_swamp |
| wildycraft:ore_dirt | 0.232 | 0.32 in karamja_jungle |
| wildycraft:grove_kharidian_oasis | 0.205 | 4.73 in kharidian_oasis |
| wildycraft:grove_fremennik_peaks | 0.177 | 4.07 in fremennik_peaks |
| minecraft:freeze_top_layer | 0.143 | 0.27 in troll_country |
| wildycraft:grove_kharidian_desert | 0.140 | 3.21 in kharidian_desert |
| wildycraft:grove_varlamore | 0.132 | 3.03 in varlamore_savannah |
| wildycraft:ore_gravel | 0.110 | 0.15 in karamja_jungle |
| wildycraft:willows | 0.107 | 2.43 in misthalin_plains |
| wildycraft:grove_tirannwn | 0.094 | 2.15 in tirannwn_forest |
| wildycraft:grove_karamja_undergrowth | 0.087 | 2.01 in karamja_jungle |
| wildycraft:ore_coal | 0.079 | 0.10 in troll_country |
| wildycraft:grove_morytania_swamp | 0.064 | 1.46 in morytania_swamp |
| minecraft:patch_grass_jungle | 0.063 | 0.37 in fossil_valley |
| wildycraft:troll_rock | 0.051 | 0.67 in fremennik_peaks |
| wildycraft:grove_morytania_forest | 0.044 | 1.01 in morytania_forest |
| wildycraft:ore_iron | 0.042 | 0.04 in morytania_swamp |
| wildycraft:trees_misthalin_woods | 0.042 | 0.96 in misthalin_woods |
| wildycraft:spring_water | 0.041 | 0.05 in karamja_jungle |
| wildycraft:grove_karamja_volcano | 0.034 | 0.79 in karamja_volcano |
| wildycraft:lake_water | 0.030 | 0.09 in fremennik_icelands |
| wildycraft:ore_emerald | 0.029 | 0.17 in karamja_volcano |
| wildycraft:warzone | 0.029 | 0.37 in wilderness |
| wildycraft:grove_karamja_jungle | 0.028 | 0.65 in karamja_jungle |
| wildycraft:lava_crack | 0.026 | 0.37 in wilderness |
| minecraft:amethyst_geode | 0.023 | 0.54 in tirannwn_forest |
| wildycraft:snow_drift | 0.023 | 0.18 in troll_country |
| minecraft:seagrass_normal | 0.019 | 0.36 in gielinor_ocean |

# After the review fixes (a4942bdf, 2026-12-30)

Watchtower and footpath decisions are now shared between threads and mostly worked out ahead of time in the background, and the ground is looked up a noise cell at a time. The command and the spots were the same as above, but with `--runs 1`, so there is no spread to judge small differences by. A few biomes on far river banks also changed in between.

Finished chunks per second:

| Version | dd9cb1cb | e6468755 | a4942bdf | Against dd9cb1cb | Overworld now |
|---|---:|---:|---:|---:|---:|
| NeoForge 26.1.2 | 96.9 | 53.2 | 88.9 | −8% | 43.3 |
| NeoForge 1.21.1 | 95.2 | 51.8 | 86.2 | −9% | 39.7 |
| Forge 1.20.1 | 84.7 | 45.2 | 76.0 | −10% | 42.2 |

The 20 × 20 area around (0, 0), which has Lumbridge Castle only in the last two:

| Version | dd9cb1cb | e6468755 | a4942bdf |
|---|---:|---:|---:|
| NeoForge 26.1.2 | 171.3 | 95.7 | 148.3 |
| NeoForge 1.21.1 | 166.2 | 94.8 | 148.1 |
| Forge 1.20.1 | 150.9 | 96.0 | 135.3 |

Work per finished chunk across all lands, dd9cb1cb → e6468755 → a4942bdf. Planning in the background is not part of any stage, only of the CPU time in the full results.

| Version | Structures (ms) | Features (ms) | Serial work (ms) | Allocation (MB) |
|---|---:|---:|---:|---:|
| NeoForge 26.1.2 | 0.09 → 4.32 → 0.21 | 1.66 → 5.07 → 1.70 | 8.26 → 16.40 → 8.73 | 10.7 → 13.6 → 11.6 |
| NeoForge 1.21.1 | 0.10 → 4.81 → 0.22 | 1.70 → 5.07 → 1.75 | 8.10 → 16.62 → 8.76 | 15.7 → 18.5 → 16.8 |
| Forge 1.20.1 | 0.11 → 6.67 → 0.23 | 1.71 → 5.01 → 2.14 | 8.91 → 19.12 → 9.95 | 17.3 → 20.2 → 18.3 |

In a probe that asks for footpaths directly on NeoForge 26.1.2, with nothing worked out ahead, the first lookup of seed 42 went from 832 to 526 ms, and distant ones from 51–451 to 26–209 ms. The probe is not the agent used above, so its times do not compare with that table.

### First request after the fixes on NeoForge 26.1.2

At 107ed46b, each fresh server first generated one finished Gielinor chunk at (0, 0) and its required neighbours. The chunkgen plan used `generate` with size 1 and order `together`, before any warmups or structure surveys. Each run reported one finished chunk. The normal QA timers were on, without the earlier extra agent for footpath timing. These are single cold measurements, so the comparison with the earlier diagnostic runs is approximate.

| Seed | Whole request (ms) | Allocation across JVM threads (MiB) |
|---|---:|---:|
| 42 | 1,421 | 775 |
| 1337 | 1,379 | 789 |
| −7006652 | 1,327 | 768 |

Allocation here covers the whole request, including concurrent work. The earlier table measured allocation on just the worker doing the first lookup. Neither measures retained heap.

## a4942bdf, neoforge:26.1.2, one run

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 88.9 | 21.81 | 29.5 | 8.73 | 78% | 114 | 11.6 |
| **Overworld** | 43.3 | 56.68 | 72.2 | 18.21 | 79% | 55 | 24.0 |
| Gielinor, 20 x 20 chunks | 148.3 | 12.07 | 17.7 | 5.51 | 82% | 181 | 6.5 |
| Overworld, 20 x 20 chunks | 94.6 | 27.12 | 29.4 | 7.92 | 75% | 126 | 10.7 |
| fossil_mushroom_forest | 97.4 | 19.02 | 27.8 | 7.41 | 72% | 135 | 10.6 |
| fossil_tar_swamp | 102.6 | 17.70 | 28.0 | 7.28 | 75% | 137 | 10.3 |
| fossil_valley | 92.9 | 18.69 | 28.4 | 8.09 | 75% | 124 | 9.6 |
| fremennik_icelands | 81.7 | 22.07 | 28.8 | 9.85 | 81% | 102 | 13.1 |
| fremennik_peaks | 66.0 | 29.79 | 35.5 | 12.25 | 81% | 82 | 16.8 |
| gielinor_beach | 124.8 | 16.19 | 21.7 | 5.90 | 74% | 170 | 9.1 |
| gielinor_ocean | 167.5 | 19.29 | 19.5 | 3.70 | 62% | 270 | 3.5 |
| gielinor_river | 107.6 | 16.92 | 24.5 | 6.48 | 70% | 154 | 9.0 |
| kandarin_woodlands | 76.8 | 27.68 | 36.6 | 9.92 | 76% | 101 | 13.5 |
| karamja_jungle | 83.2 | 23.20 | 31.4 | 9.62 | 80% | 104 | 13.8 |
| karamja_volcano | 73.9 | 23.78 | 32.5 | 10.71 | 79% | 93 | 15.5 |
| kharidian_desert | 98.5 | 22.07 | 28.0 | 7.80 | 77% | 128 | 10.2 |
| kharidian_oasis | 87.9 | 20.13 | 28.8 | 8.63 | 76% | 116 | 10.1 |
| misthalin_plains | 78.6 | 22.83 | 34.5 | 10.11 | 80% | 99 | 11.9 |
| misthalin_woods | 82.1 | 20.41 | 29.7 | 9.30 | 76% | 108 | 11.2 |
| morytania_forest | 86.3 | 22.39 | 30.8 | 9.27 | 80% | 108 | 12.9 |
| morytania_swamp | 106.7 | 19.42 | 25.3 | 7.22 | 77% | 139 | 9.2 |
| tirannwn_forest | 78.5 | 24.11 | 33.1 | 9.67 | 76% | 103 | 12.9 |
| troll_country | 76.8 | 24.51 | 30.8 | 10.80 | 83% | 93 | 15.8 |
| varlamore_savannah | 90.4 | 20.77 | 28.4 | 9.17 | 83% | 109 | 12.3 |
| wild lands | 95.8 | 20.50 | 29.5 | 8.49 | 81% | 118 | 11.3 |
| wilderness | 90.4 | 21.81 | 30.3 | 8.43 | 76% | 119 | 9.8 |
| wilderness_volcanic | 76.1 | 28.34 | 34.8 | 10.82 | 82% | 92 | 14.6 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.21 | 1.71 | 8.27 | 5.76 | 1.04 | 1.70 | 0.03 | 0.53 | 0.32 | 2.25 |
| **Overworld** | 4.68 | 11.95 | 22.98 | 8.37 | 0.91 | 4.22 | 0.03 | 0.75 | 0.42 | 2.36 |
| Gielinor, 20 x 20 chunks | 0.24 | 0.93 | 4.49 | 2.89 | 0.60 | 1.76 | 0.02 | 0.50 | 0.10 | 0.54 |
| Overworld, 20 x 20 chunks | 0.57 | 5.15 | 12.09 | 4.61 | 0.52 | 2.22 | 0.00 | 0.79 | 0.21 | 0.96 |
| fossil_mushroom_forest | 0.04 | 1.55 | 7.14 | 5.08 | 0.56 | 1.72 | 0.00 | 0.66 | 0.33 | 1.94 |
| fossil_tar_swamp | 0.05 | 1.70 | 6.38 | 4.70 | 1.23 | 1.23 | 0.07 | 0.34 | 0.28 | 1.72 |
| fossil_valley | 0.04 | 1.55 | 6.49 | 5.09 | 1.50 | 1.43 | 0.03 | 0.57 | 0.28 | 1.71 |
| fremennik_icelands | 0.04 | 1.60 | 8.18 | 7.36 | 0.86 | 1.57 | 0.02 | 0.28 | 0.30 | 1.86 |
| fremennik_peaks | 0.03 | 1.57 | 10.91 | 9.02 | 1.27 | 1.91 | 0.03 | 0.32 | 0.30 | 4.44 |
| gielinor_beach | 0.04 | 1.59 | 6.37 | 4.13 | 0.44 | 1.27 | 0.02 | 0.43 | 0.28 | 1.62 |
| gielinor_ocean | 0.25 | 1.77 | 7.47 | 1.52 | 0.79 | 1.14 | 0.00 | 0.70 | 0.66 | 4.99 |
| gielinor_river | 0.05 | 1.50 | 6.39 | 3.98 | 1.31 | 1.14 | 0.00 | 0.56 | 0.29 | 1.69 |
| kandarin_woodlands | 0.22 | 1.68 | 13.29 | 6.37 | 1.04 | 2.25 | 0.04 | 0.56 | 0.28 | 1.95 |
| karamja_jungle | 0.03 | 1.71 | 8.97 | 6.06 | 0.98 | 2.52 | 0.02 | 0.87 | 0.30 | 1.74 |
| karamja_volcano | 0.05 | 1.76 | 8.81 | 8.08 | 1.16 | 1.42 | 0.00 | 0.53 | 0.30 | 1.67 |
| kharidian_desert | 0.11 | 2.23 | 8.16 | 5.57 | 1.12 | 0.97 | 0.02 | 0.24 | 0.29 | 3.36 |
| kharidian_oasis | 0.10 | 2.10 | 6.79 | 5.23 | 1.98 | 1.29 | 0.03 | 0.52 | 0.30 | 1.79 |
| misthalin_plains | 0.04 | 1.64 | 8.62 | 7.31 | 1.21 | 1.50 | 0.04 | 0.45 | 0.30 | 1.72 |
| misthalin_woods | 0.51 | 1.66 | 6.63 | 5.46 | 0.87 | 2.42 | 0.03 | 0.87 | 0.28 | 1.66 |
| morytania_forest | 0.04 | 1.57 | 9.08 | 6.32 | 1.31 | 1.56 | 0.04 | 0.47 | 0.30 | 1.69 |
| morytania_swamp | 0.12 | 1.55 | 8.23 | 4.63 | 0.97 | 1.42 | 0.07 | 0.42 | 0.30 | 1.70 |
| tirannwn_forest | 0.06 | 1.71 | 9.37 | 5.70 | 0.52 | 3.36 | 0.03 | 1.19 | 0.38 | 1.78 |
| troll_country | 0.05 | 1.61 | 9.55 | 8.13 | 0.87 | 1.73 | 0.02 | 0.29 | 0.30 | 1.96 |
| varlamore_savannah | 0.05 | 1.48 | 7.36 | 7.03 | 0.63 | 1.42 | 0.04 | 0.42 | 0.39 | 1.95 |
| wild lands | 1.02 | 1.84 | 7.45 | 4.61 | 1.01 | 1.81 | 0.04 | 0.66 | 0.30 | 1.76 |
| wilderness | 1.26 | 2.00 | 8.87 | 4.36 | 1.05 | 1.76 | 0.00 | 0.42 | 0.30 | 1.79 |
| wilderness_volcanic | 0.63 | 1.86 | 9.65 | 6.76 | 1.27 | 2.17 | 0.00 | 0.42 | 0.32 | 5.25 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.01 | 0.56 | 3.67 | 2.56 | 0.46 | 1.09 | 0.03 | 0.26 | 0.02 | 0.16 |
| **Overworld** | 0.27 | 3.90 | 10.22 | 3.72 | 0.41 | 2.70 | 0.03 | 0.39 | 0.03 | 0.17 |
| Gielinor, 20 x 20 chunks | 0.04 | 0.55 | 3.12 | 2.01 | 0.42 | 1.46 | 0.02 | 0.29 | 0.02 | 0.12 |
| Overworld, 20 x 20 chunks | 0.09 | 3.05 | 8.40 | 3.20 | 0.36 | 1.83 | 0.00 | 0.63 | 0.05 | 0.22 |
| fossil_mushroom_forest | 0.00 | 0.50 | 3.17 | 2.26 | 0.25 | 1.10 | 0.00 | 0.28 | 0.02 | 0.14 |
| fossil_tar_swamp | 0.00 | 0.55 | 2.84 | 2.09 | 0.55 | 0.79 | 0.07 | 0.24 | 0.02 | 0.12 |
| fossil_valley | 0.00 | 0.51 | 2.88 | 2.26 | 0.67 | 0.92 | 0.03 | 0.29 | 0.02 | 0.12 |
| fremennik_icelands | 0.00 | 0.52 | 3.64 | 3.27 | 0.38 | 1.01 | 0.02 | 0.16 | 0.02 | 0.13 |
| fremennik_peaks | 0.00 | 0.51 | 4.85 | 4.01 | 0.56 | 1.22 | 0.03 | 0.19 | 0.02 | 0.32 |
| gielinor_beach | 0.00 | 0.52 | 2.83 | 1.84 | 0.19 | 0.81 | 0.02 | 0.27 | 0.02 | 0.12 |
| gielinor_ocean | 0.02 | 0.58 | 3.32 | 0.67 | 0.35 | 0.73 | 0.00 | 0.60 | 0.05 | 0.35 |
| gielinor_river | 0.00 | 0.49 | 2.84 | 1.77 | 0.58 | 0.73 | 0.00 | 0.43 | 0.02 | 0.12 |
| kandarin_woodlands | 0.01 | 0.55 | 5.91 | 2.83 | 0.46 | 1.44 | 0.04 | 0.25 | 0.02 | 0.14 |
| karamja_jungle | 0.00 | 0.56 | 3.99 | 2.69 | 0.44 | 1.61 | 0.02 | 0.22 | 0.02 | 0.12 |
| karamja_volcano | 0.00 | 0.58 | 3.92 | 3.59 | 0.52 | 0.91 | 0.00 | 0.42 | 0.02 | 0.12 |
| kharidian_desert | 0.01 | 0.73 | 3.63 | 2.48 | 0.50 | 0.62 | 0.02 | 0.20 | 0.02 | 0.24 |
| kharidian_oasis | 0.01 | 0.69 | 3.02 | 2.32 | 0.88 | 0.83 | 0.03 | 0.28 | 0.02 | 0.13 |
| misthalin_plains | 0.00 | 0.53 | 3.83 | 3.25 | 0.54 | 0.96 | 0.04 | 0.23 | 0.02 | 0.12 |
| misthalin_woods | 0.03 | 0.54 | 2.95 | 2.43 | 0.39 | 1.55 | 0.03 | 0.29 | 0.02 | 0.12 |
| morytania_forest | 0.00 | 0.51 | 4.04 | 2.81 | 0.58 | 1.00 | 0.04 | 0.21 | 0.02 | 0.12 |
| morytania_swamp | 0.01 | 0.51 | 3.66 | 2.06 | 0.43 | 0.91 | 0.07 | 0.18 | 0.02 | 0.12 |
| tirannwn_forest | 0.00 | 0.56 | 4.17 | 2.53 | 0.23 | 2.15 | 0.03 | 0.23 | 0.03 | 0.13 |
| troll_country | 0.00 | 0.53 | 4.25 | 3.61 | 0.39 | 1.11 | 0.02 | 0.19 | 0.02 | 0.14 |
| varlamore_savannah | 0.00 | 0.48 | 3.27 | 3.12 | 0.28 | 0.91 | 0.04 | 0.24 | 0.03 | 0.14 |
| wild lands | 0.06 | 0.60 | 3.31 | 2.05 | 0.45 | 1.16 | 0.04 | 0.24 | 0.02 | 0.13 |
| wilderness | 0.07 | 0.65 | 3.94 | 1.94 | 0.46 | 1.13 | 0.00 | 0.32 | 0.02 | 0.13 |
| wilderness_volcanic | 0.04 | 0.61 | 4.29 | 3.00 | 0.56 | 1.39 | 0.00 | 0.32 | 0.02 | 0.37 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.240 | 0.33 in fremennik_icelands |
| minecraft:freeze_top_layer | 0.134 | 0.28 in fremennik_icelands |
| wildycraft:ore_gravel | 0.116 | 0.16 in fremennik_icelands |
| wildycraft:ore_coal | 0.085 | 0.10 in fremennik_icelands |
| wildycraft:grove_kandarin | 0.080 | 1.06 in kandarin_woodlands |
| wildycraft:grove_tirannwn | 0.076 | 1.75 in tirannwn_forest |
| wildycraft:trees_misthalin_woods | 0.058 | 1.34 in misthalin_woods |
| wildycraft:fossil_island | 0.057 | 0.54 in fossil_mushroom_forest |
| wildycraft:troll_rock | 0.055 | 0.71 in fremennik_peaks |
| minecraft:patch_grass_jungle | 0.054 | 0.32 in fossil_valley |
| wildycraft:spring_water | 0.043 | 0.05 in fremennik_icelands |
| wildycraft:ore_iron | 0.043 | 0.05 in fremennik_icelands |
| wildycraft:ore_emerald | 0.035 | 0.21 in wilderness_volcanic |
| wildycraft:grove_karamja_jungle | 0.032 | 0.74 in karamja_jungle |
| wildycraft:warzone | 0.031 | 0.39 in wilderness |
| wildycraft:lake_water | 0.028 | 0.10 in fremennik_icelands |
| wildycraft:lava_crack | 0.025 | 0.36 in wilderness |
| wildycraft:snow_drift | 0.022 | 0.17 in troll_country |
| wildycraft:grove_morytania_forest | 0.020 | 0.45 in morytania_forest |
| minecraft:seagrass_normal | 0.019 | 0.34 in gielinor_ocean |
| wildycraft:grove_karamja_undergrowth | 0.018 | 0.41 in karamja_jungle |
| wildycraft:ore_copper | 0.017 | 0.02 in tirannwn_forest |
| wildycraft:spring_lava | 0.017 | 0.02 in fremennik_icelands |
| minecraft:amethyst_geode | 0.017 | 0.39 in tirannwn_forest |
| wildycraft:lake_lava | 0.017 | 0.04 in kharidian_desert |
| wildycraft:ore_redstone | 0.015 | 0.02 in morytania_swamp |
| minecraft:patch_grass_normal | 0.014 | 0.11 in morytania_swamp |
| minecraft:disk_sand | 0.014 | 0.16 in gielinor_river |
| wildycraft:grove_morytania_swamp | 0.013 | 0.29 in morytania_swamp |
| minecraft:patch_grass_savanna | 0.012 | 0.26 in varlamore_savannah |

## a4942bdf, neoforge:1.21.1, one run

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 86.2 | 23.30 | 30.0 | 8.76 | 76% | 114 | 16.8 |
| **Overworld** | 39.7 | 79.03 | 90.8 | 18.16 | 72% | 55 | 30.4 |
| Gielinor, 20 x 20 chunks | 148.1 | 13.37 | 17.8 | 5.39 | 80% | 185 | 10.0 |
| Overworld, 20 x 20 chunks | 82.5 | 38.05 | 40.9 | 8.45 | 70% | 118 | 16.0 |
| fossil_mushroom_forest | 97.9 | 19.70 | 25.0 | 7.33 | 72% | 136 | 16.0 |
| fossil_tar_swamp | 100.3 | 23.63 | 31.7 | 6.98 | 70% | 143 | 15.6 |
| fossil_valley | 93.4 | 21.00 | 26.1 | 7.78 | 73% | 129 | 15.0 |
| fremennik_icelands | 80.1 | 27.19 | 31.1 | 9.51 | 76% | 105 | 17.8 |
| fremennik_peaks | 66.3 | 26.40 | 32.5 | 12.30 | 82% | 81 | 21.3 |
| gielinor_beach | 122.4 | 19.81 | 22.7 | 5.81 | 71% | 172 | 14.1 |
| gielinor_ocean | 175.8 | 16.04 | 18.8 | 3.16 | 56% | 316 | 10.3 |
| gielinor_river | 104.2 | 20.60 | 26.6 | 6.59 | 69% | 152 | 14.2 |
| kandarin_woodlands | 74.4 | 24.04 | 37.5 | 10.22 | 76% | 98 | 18.7 |
| karamja_jungle | 77.5 | 24.20 | 33.1 | 10.06 | 78% | 99 | 18.7 |
| karamja_volcano | 72.2 | 26.68 | 31.6 | 10.72 | 77% | 93 | 20.4 |
| kharidian_desert | 92.4 | 23.04 | 30.2 | 7.89 | 73% | 127 | 15.3 |
| kharidian_oasis | 87.9 | 21.22 | 27.2 | 8.56 | 75% | 117 | 15.4 |
| misthalin_plains | 72.7 | 23.94 | 34.8 | 10.84 | 79% | 92 | 17.1 |
| misthalin_woods | 74.5 | 23.15 | 31.6 | 9.92 | 74% | 101 | 16.4 |
| morytania_forest | 85.6 | 22.74 | 30.8 | 9.14 | 78% | 109 | 17.9 |
| morytania_swamp | 103.6 | 20.86 | 27.3 | 7.23 | 75% | 138 | 14.4 |
| tirannwn_forest | 75.7 | 24.74 | 32.7 | 9.83 | 74% | 102 | 18.0 |
| troll_country | 72.6 | 29.76 | 33.8 | 10.82 | 79% | 92 | 20.3 |
| varlamore_savannah | 89.0 | 25.60 | 28.6 | 8.91 | 79% | 112 | 17.7 |
| wild lands | 89.6 | 22.42 | 33.0 | 8.82 | 79% | 113 | 16.8 |
| wilderness | 89.1 | 22.65 | 30.2 | 8.42 | 75% | 119 | 14.8 |
| wilderness_volcanic | 75.0 | 26.41 | 33.9 | 10.71 | 80% | 93 | 19.8 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.22 | 1.86 | 10.42 | 5.79 | 0.98 | 1.75 | 0.02 | 0.58 | 1.67 | 0.00 |
| **Overworld** | 4.18 | 10.22 | 47.94 | 8.47 | 1.15 | 4.33 | 0.03 | 0.88 | 1.83 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.23 | 0.93 | 5.98 | 2.87 | 0.56 | 1.71 | 0.02 | 0.59 | 0.47 | 0.00 |
| Overworld, 20 x 20 chunks | 0.75 | 5.13 | 22.99 | 4.71 | 0.70 | 2.29 | 0.00 | 0.89 | 0.59 | 0.00 |
| fossil_mushroom_forest | 0.05 | 1.71 | 8.38 | 5.00 | 0.52 | 1.75 | 0.00 | 0.70 | 1.58 | 0.00 |
| fossil_tar_swamp | 0.05 | 1.80 | 12.95 | 4.66 | 1.11 | 1.09 | 0.06 | 0.35 | 1.56 | 0.00 |
| fossil_valley | 0.06 | 1.83 | 9.07 | 4.78 | 1.42 | 1.49 | 0.03 | 0.72 | 1.60 | 0.00 |
| fremennik_icelands | 0.05 | 1.70 | 13.92 | 7.19 | 0.74 | 1.50 | 0.02 | 0.31 | 1.75 | 0.00 |
| fremennik_peaks | 0.04 | 1.48 | 10.62 | 9.03 | 1.23 | 1.98 | 0.03 | 0.36 | 1.63 | 0.00 |
| gielinor_beach | 0.06 | 2.18 | 9.66 | 4.03 | 0.41 | 1.30 | 0.02 | 0.39 | 1.77 | 0.00 |
| gielinor_ocean | 0.26 | 1.81 | 8.77 | 1.16 | 0.57 | 1.17 | 0.00 | 0.81 | 1.48 | 0.00 |
| gielinor_river | 0.06 | 1.97 | 9.78 | 4.11 | 1.23 | 1.19 | 0.00 | 0.68 | 1.59 | 0.00 |
| kandarin_woodlands | 0.20 | 1.77 | 9.74 | 6.69 | 1.05 | 2.24 | 0.03 | 0.71 | 1.61 | 0.00 |
| karamja_jungle | 0.04 | 1.74 | 8.78 | 6.40 | 0.93 | 2.66 | 0.02 | 0.84 | 2.78 | 0.00 |
| karamja_volcano | 0.06 | 1.86 | 11.96 | 7.91 | 1.15 | 1.60 | 0.00 | 0.58 | 1.55 | 0.00 |
| kharidian_desert | 0.10 | 4.18 | 9.14 | 5.64 | 1.10 | 1.03 | 0.02 | 0.24 | 1.58 | 0.00 |
| kharidian_oasis | 0.11 | 2.06 | 8.53 | 5.26 | 1.85 | 1.32 | 0.01 | 0.56 | 1.51 | 0.00 |
| misthalin_plains | 0.05 | 1.58 | 9.30 | 7.83 | 1.27 | 1.66 | 0.03 | 0.47 | 1.75 | 0.00 |
| misthalin_woods | 0.55 | 1.49 | 9.12 | 5.74 | 0.92 | 2.68 | 0.03 | 0.95 | 1.67 | 0.00 |
| morytania_forest | 0.05 | 1.60 | 9.73 | 6.35 | 1.20 | 1.49 | 0.04 | 0.58 | 1.70 | 0.00 |
| morytania_swamp | 0.14 | 1.78 | 9.90 | 4.72 | 0.88 | 1.43 | 0.06 | 0.48 | 1.47 | 0.00 |
| tirannwn_forest | 0.06 | 1.48 | 10.61 | 5.75 | 0.49 | 3.51 | 0.02 | 1.16 | 1.66 | 0.00 |
| troll_country | 0.05 | 1.40 | 15.61 | 8.17 | 0.80 | 1.77 | 0.02 | 0.32 | 1.61 | 0.00 |
| varlamore_savannah | 0.05 | 1.57 | 13.08 | 6.77 | 0.58 | 1.47 | 0.04 | 0.41 | 1.62 | 0.00 |
| wild lands | 1.00 | 1.86 | 9.49 | 4.98 | 0.97 | 1.83 | 0.03 | 0.79 | 1.46 | 0.00 |
| wilderness | 1.25 | 1.98 | 10.20 | 4.36 | 0.98 | 1.83 | 0.00 | 0.48 | 1.57 | 0.00 |
| wilderness_volcanic | 0.68 | 1.92 | 11.38 | 6.73 | 1.18 | 2.13 | 0.00 | 0.46 | 1.93 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.01 | 0.61 | 4.63 | 2.58 | 0.44 | 1.12 | 0.02 | 0.27 | 0.12 | 0.00 |
| **Overworld** | 0.24 | 3.34 | 21.31 | 3.76 | 0.51 | 2.77 | 0.03 | 0.41 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.04 | 0.55 | 4.15 | 2.00 | 0.39 | 1.42 | 0.02 | 0.35 | 0.11 | 0.00 |
| Overworld, 20 x 20 chunks | 0.12 | 3.04 | 15.96 | 3.27 | 0.49 | 1.89 | 0.00 | 0.58 | 0.13 | 0.00 |
| fossil_mushroom_forest | 0.00 | 0.56 | 3.72 | 2.22 | 0.23 | 1.12 | 0.00 | 0.24 | 0.11 | 0.00 |
| fossil_tar_swamp | 0.00 | 0.59 | 5.75 | 2.07 | 0.50 | 0.70 | 0.06 | 0.24 | 0.11 | 0.00 |
| fossil_valley | 0.00 | 0.60 | 4.03 | 2.12 | 0.63 | 0.95 | 0.03 | 0.31 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 0.55 | 6.19 | 3.20 | 0.33 | 0.96 | 0.02 | 0.20 | 0.12 | 0.00 |
| fremennik_peaks | 0.00 | 0.48 | 4.72 | 4.01 | 0.54 | 1.27 | 0.03 | 0.23 | 0.12 | 0.00 |
| gielinor_beach | 0.00 | 0.71 | 4.29 | 1.79 | 0.18 | 0.83 | 0.02 | 0.25 | 0.13 | 0.00 |
| gielinor_ocean | 0.02 | 0.59 | 3.90 | 0.51 | 0.25 | 0.75 | 0.00 | 0.57 | 0.11 | 0.00 |
| gielinor_river | 0.00 | 0.64 | 4.35 | 1.82 | 0.55 | 0.76 | 0.00 | 0.43 | 0.11 | 0.00 |
| kandarin_woodlands | 0.01 | 0.58 | 4.33 | 2.97 | 0.47 | 1.44 | 0.03 | 0.26 | 0.11 | 0.00 |
| karamja_jungle | 0.00 | 0.57 | 3.90 | 2.84 | 0.41 | 1.71 | 0.02 | 0.20 | 0.13 | 0.00 |
| karamja_volcano | 0.00 | 0.61 | 5.32 | 3.52 | 0.51 | 1.02 | 0.00 | 0.45 | 0.11 | 0.00 |
| kharidian_desert | 0.01 | 1.37 | 4.06 | 2.51 | 0.49 | 0.66 | 0.02 | 0.19 | 0.11 | 0.00 |
| kharidian_oasis | 0.01 | 0.67 | 3.79 | 2.34 | 0.82 | 0.84 | 0.01 | 0.28 | 0.11 | 0.00 |
| misthalin_plains | 0.00 | 0.51 | 4.13 | 3.48 | 0.56 | 1.06 | 0.03 | 0.25 | 0.12 | 0.00 |
| misthalin_woods | 0.03 | 0.49 | 4.05 | 2.55 | 0.41 | 1.72 | 0.03 | 0.33 | 0.12 | 0.00 |
| morytania_forest | 0.00 | 0.52 | 4.32 | 2.82 | 0.53 | 0.96 | 0.04 | 0.27 | 0.12 | 0.00 |
| morytania_swamp | 0.01 | 0.58 | 4.40 | 2.10 | 0.39 | 0.92 | 0.06 | 0.18 | 0.10 | 0.00 |
| tirannwn_forest | 0.00 | 0.48 | 4.71 | 2.55 | 0.22 | 2.25 | 0.02 | 0.24 | 0.12 | 0.00 |
| troll_country | 0.00 | 0.46 | 6.94 | 3.63 | 0.36 | 1.13 | 0.02 | 0.23 | 0.11 | 0.00 |
| varlamore_savannah | 0.00 | 0.51 | 5.82 | 3.01 | 0.26 | 0.94 | 0.04 | 0.24 | 0.12 | 0.00 |
| wild lands | 0.06 | 0.61 | 4.22 | 2.22 | 0.43 | 1.17 | 0.03 | 0.29 | 0.10 | 0.00 |
| wilderness | 0.07 | 0.65 | 4.53 | 1.94 | 0.44 | 1.17 | 0.00 | 0.30 | 0.11 | 0.00 |
| wilderness_volcanic | 0.04 | 0.63 | 5.06 | 2.99 | 0.52 | 1.36 | 0.00 | 0.28 | 0.14 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.239 | 0.31 in fremennik_icelands |
| minecraft:freeze_top_layer | 0.138 | 0.27 in fremennik_peaks |
| wildycraft:ore_gravel | 0.115 | 0.15 in karamja_jungle |
| wildycraft:ore_coal | 0.084 | 0.10 in fremennik_peaks |
| wildycraft:grove_kandarin | 0.081 | 1.06 in kandarin_woodlands |
| wildycraft:grove_tirannwn | 0.077 | 1.78 in tirannwn_forest |
| wildycraft:trees_misthalin_woods | 0.063 | 1.44 in misthalin_woods |
| minecraft:patch_grass_jungle | 0.061 | 0.35 in fossil_valley |
| wildycraft:troll_rock | 0.056 | 0.74 in fremennik_peaks |
| wildycraft:fossil_island | 0.052 | 0.54 in fossil_mushroom_forest |
| wildycraft:spring_water | 0.046 | 0.05 in karamja_jungle |
| wildycraft:ore_iron | 0.042 | 0.04 in misthalin_woods |
| wildycraft:ore_emerald | 0.036 | 0.21 in wilderness_volcanic |
| wildycraft:grove_karamja_jungle | 0.034 | 0.78 in karamja_jungle |
| wildycraft:lake_water | 0.031 | 0.10 in fremennik_icelands |
| wildycraft:warzone | 0.031 | 0.40 in wilderness |
| wildycraft:lava_crack | 0.027 | 0.38 in wilderness |
| minecraft:amethyst_geode | 0.024 | 0.54 in tirannwn_forest |
| wildycraft:snow_drift | 0.023 | 0.18 in troll_country |
| minecraft:seagrass_normal | 0.020 | 0.36 in gielinor_ocean |
| wildycraft:grove_karamja_undergrowth | 0.019 | 0.44 in karamja_jungle |
| wildycraft:lake_lava | 0.019 | 0.04 in kharidian_desert |
| wildycraft:spring_lava | 0.018 | 0.02 in misthalin_woods |
| wildycraft:ore_copper | 0.017 | 0.02 in misthalin_woods |
| wildycraft:grove_morytania_forest | 0.017 | 0.40 in morytania_forest |
| minecraft:disk_sand | 0.016 | 0.18 in gielinor_river |
| wildycraft:ore_redstone | 0.015 | 0.02 in karamja_volcano |
| minecraft:patch_grass_normal | 0.014 | 0.12 in morytania_swamp |
| wildycraft:grove_morytania_swamp | 0.013 | 0.30 in morytania_swamp |
| minecraft:patch_grass_savanna | 0.013 | 0.29 in varlamore_savannah |

## a4942bdf, forge:1.20.1, one run

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 76.0 | 24.44 | 34.8 | 9.95 | 76% | 101 | 18.3 |
| **Overworld** | 42.2 | 70.91 | 89.7 | 17.93 | 76% | 56 | 29.9 |
| Gielinor, 20 x 20 chunks | 135.3 | 14.71 | 22.6 | 5.86 | 79% | 171 | 10.7 |
| Overworld, 20 x 20 chunks | 83.9 | 40.87 | 46.5 | 8.76 | 74% | 114 | 16.7 |
| fossil_mushroom_forest | 87.8 | 22.34 | 29.8 | 8.10 | 71% | 123 | 17.5 |
| fossil_tar_swamp | 74.8 | 22.48 | 33.4 | 9.98 | 75% | 100 | 17.0 |
| fossil_valley | 87.2 | 20.42 | 28.9 | 8.19 | 71% | 122 | 16.2 |
| fremennik_icelands | 69.5 | 24.58 | 38.1 | 10.64 | 74% | 94 | 19.4 |
| fremennik_peaks | 56.7 | 31.28 | 43.3 | 14.06 | 80% | 71 | 22.7 |
| gielinor_beach | 100.3 | 20.84 | 40.3 | 6.59 | 66% | 152 | 15.5 |
| gielinor_ocean | 158.0 | 18.39 | 24.5 | 3.15 | 50% | 317 | 11.8 |
| gielinor_river | 92.4 | 21.72 | 28.6 | 7.74 | 71% | 129 | 15.7 |
| kandarin_woodlands | 63.3 | 27.15 | 37.2 | 12.46 | 79% | 80 | 20.3 |
| karamja_jungle | 69.5 | 26.24 | 37.2 | 10.88 | 76% | 92 | 20.5 |
| karamja_volcano | 66.2 | 28.31 | 36.2 | 11.87 | 79% | 84 | 22.1 |
| kharidian_desert | 87.2 | 22.20 | 30.8 | 8.32 | 73% | 120 | 16.9 |
| kharidian_oasis | 75.2 | 24.98 | 33.0 | 10.10 | 76% | 99 | 17.0 |
| misthalin_plains | 69.1 | 24.42 | 37.0 | 10.92 | 76% | 92 | 18.2 |
| misthalin_woods | 73.0 | 24.51 | 34.2 | 10.54 | 77% | 95 | 18.0 |
| morytania_forest | 67.8 | 25.87 | 36.2 | 11.88 | 81% | 84 | 19.5 |
| morytania_swamp | 94.7 | 21.28 | 30.9 | 7.75 | 73% | 129 | 16.0 |
| tirannwn_forest | 70.6 | 26.40 | 35.9 | 10.93 | 77% | 92 | 19.9 |
| troll_country | 65.1 | 28.01 | 38.6 | 12.20 | 79% | 82 | 22.0 |
| varlamore_savannah | 79.8 | 23.58 | 30.3 | 9.84 | 79% | 102 | 19.3 |
| wild lands | 77.8 | 24.26 | 34.4 | 10.22 | 79% | 98 | 18.4 |
| wilderness | 75.3 | 22.79 | 41.7 | 9.82 | 74% | 102 | 16.4 |
| wilderness_volcanic | 64.5 | 30.10 | 38.9 | 12.63 | 81% | 79 | 21.4 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.23 | 1.88 | 10.13 | 6.57 | 0.97 | 2.14 | 0.04 | 0.69 | 1.79 | 0.00 |
| **Overworld** | 2.85 | 9.74 | 40.29 | 9.93 | 1.20 | 3.91 | 0.04 | 1.08 | 1.86 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.14 | 1.03 | 6.63 | 3.29 | 0.56 | 1.84 | 0.03 | 0.70 | 0.50 | 0.00 |
| Overworld, 20 x 20 chunks | 0.51 | 4.52 | 26.00 | 5.50 | 0.70 | 2.04 | 0.01 | 1.01 | 0.58 | 0.00 |
| fossil_mushroom_forest | 0.05 | 1.89 | 9.59 | 5.72 | 0.51 | 1.80 | 0.01 | 0.84 | 1.92 | 0.00 |
| fossil_tar_swamp | 0.05 | 1.79 | 8.60 | 5.27 | 1.08 | 3.48 | 0.10 | 0.45 | 1.67 | 0.00 |
| fossil_valley | 0.06 | 1.84 | 8.05 | 5.21 | 1.39 | 1.48 | 0.04 | 0.81 | 1.54 | 0.00 |
| fremennik_icelands | 0.06 | 1.62 | 10.34 | 8.37 | 0.73 | 1.47 | 0.02 | 0.31 | 1.67 | 0.00 |
| fremennik_peaks | 0.04 | 1.68 | 13.42 | 10.93 | 1.17 | 1.87 | 0.04 | 0.37 | 1.75 | 0.00 |
| gielinor_beach | 0.07 | 2.11 | 10.02 | 4.69 | 0.45 | 1.34 | 0.04 | 0.52 | 1.59 | 0.00 |
| gielinor_ocean | 0.25 | 2.84 | 9.75 | 1.26 | 0.59 | 1.04 | 0.01 | 0.94 | 1.70 | 0.00 |
| gielinor_river | 0.06 | 1.99 | 9.74 | 4.56 | 1.23 | 1.87 | 0.01 | 0.75 | 1.51 | 0.00 |
| kandarin_woodlands | 0.21 | 1.82 | 9.85 | 7.46 | 1.12 | 3.60 | 0.06 | 0.86 | 2.15 | 0.00 |
| karamja_jungle | 0.04 | 1.79 | 10.94 | 7.19 | 0.91 | 2.70 | 0.04 | 1.06 | 1.56 | 0.00 |
| karamja_volcano | 0.05 | 1.77 | 12.17 | 9.19 | 1.08 | 1.53 | 0.01 | 0.64 | 1.85 | 0.00 |
| kharidian_desert | 0.06 | 2.37 | 9.71 | 6.20 | 1.03 | 0.99 | 0.04 | 0.30 | 1.50 | 0.00 |
| kharidian_oasis | 0.08 | 2.50 | 9.87 | 5.84 | 1.83 | 2.32 | 0.03 | 0.68 | 1.83 | 0.00 |
| misthalin_plains | 0.06 | 1.59 | 9.82 | 8.13 | 1.14 | 1.55 | 0.05 | 0.55 | 1.53 | 0.00 |
| misthalin_woods | 0.54 | 1.69 | 9.55 | 6.10 | 0.81 | 3.05 | 0.04 | 1.19 | 1.54 | 0.00 |
| morytania_forest | 0.06 | 1.67 | 10.00 | 7.62 | 1.22 | 2.95 | 0.03 | 0.69 | 1.63 | 0.00 |
| morytania_swamp | 0.15 | 1.67 | 9.70 | 5.19 | 0.89 | 1.41 | 0.10 | 0.56 | 1.61 | 0.00 |
| tirannwn_forest | 0.06 | 1.66 | 10.67 | 6.67 | 0.51 | 3.65 | 0.04 | 1.52 | 1.62 | 0.00 |
| troll_country | 0.06 | 1.66 | 12.27 | 9.59 | 0.82 | 1.69 | 0.03 | 0.33 | 1.54 | 0.00 |
| varlamore_savannah | 0.06 | 1.65 | 9.98 | 7.67 | 0.60 | 1.46 | 0.06 | 0.50 | 1.60 | 0.00 |
| wild lands | 1.02 | 1.94 | 9.59 | 5.17 | 1.00 | 2.99 | 0.04 | 0.98 | 1.54 | 0.00 |
| wilderness | 1.41 | 1.87 | 8.88 | 5.13 | 1.08 | 2.20 | 0.02 | 0.56 | 1.65 | 0.00 |
| wilderness_volcanic | 0.69 | 1.86 | 10.44 | 7.94 | 1.19 | 2.80 | 0.01 | 0.50 | 4.67 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.01 | 0.61 | 4.50 | 2.92 | 0.43 | 1.37 | 0.04 | 0.25 | 0.12 | 0.00 |
| **Overworld** | 0.17 | 3.18 | 17.91 | 4.41 | 0.53 | 2.50 | 0.04 | 0.37 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 0.61 | 4.60 | 2.28 | 0.39 | 1.52 | 0.03 | 0.37 | 0.12 | 0.00 |
| Overworld, 20 x 20 chunks | 0.08 | 2.67 | 18.06 | 3.82 | 0.49 | 1.69 | 0.01 | 0.71 | 0.14 | 0.00 |
| fossil_mushroom_forest | 0.00 | 0.62 | 4.26 | 2.54 | 0.23 | 1.15 | 0.01 | 0.29 | 0.14 | 0.00 |
| fossil_tar_swamp | 0.00 | 0.58 | 3.82 | 2.34 | 0.48 | 2.23 | 0.10 | 0.22 | 0.12 | 0.00 |
| fossil_valley | 0.00 | 0.60 | 3.58 | 2.32 | 0.62 | 0.94 | 0.04 | 0.28 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 0.53 | 4.60 | 3.72 | 0.32 | 0.94 | 0.02 | 0.15 | 0.12 | 0.00 |
| fremennik_peaks | 0.00 | 0.55 | 5.97 | 4.86 | 0.52 | 1.20 | 0.04 | 0.16 | 0.12 | 0.00 |
| gielinor_beach | 0.00 | 0.69 | 4.45 | 2.08 | 0.20 | 0.86 | 0.04 | 0.22 | 0.11 | 0.00 |
| gielinor_ocean | 0.02 | 0.93 | 4.33 | 0.56 | 0.26 | 0.66 | 0.01 | 0.52 | 0.12 | 0.00 |
| gielinor_river | 0.00 | 0.65 | 4.33 | 2.03 | 0.55 | 1.20 | 0.01 | 0.44 | 0.11 | 0.00 |
| kandarin_woodlands | 0.01 | 0.60 | 4.38 | 3.32 | 0.50 | 2.30 | 0.06 | 0.23 | 0.15 | 0.00 |
| karamja_jungle | 0.00 | 0.59 | 4.86 | 3.20 | 0.41 | 1.73 | 0.04 | 0.22 | 0.11 | 0.00 |
| karamja_volcano | 0.00 | 0.58 | 5.41 | 4.09 | 0.48 | 0.98 | 0.01 | 0.35 | 0.13 | 0.00 |
| kharidian_desert | 0.00 | 0.77 | 4.32 | 2.75 | 0.46 | 0.63 | 0.04 | 0.15 | 0.11 | 0.00 |
| kharidian_oasis | 0.00 | 0.82 | 4.39 | 2.60 | 0.81 | 1.49 | 0.03 | 0.27 | 0.13 | 0.00 |
| misthalin_plains | 0.00 | 0.52 | 4.36 | 3.62 | 0.50 | 0.99 | 0.05 | 0.21 | 0.11 | 0.00 |
| misthalin_woods | 0.03 | 0.55 | 4.24 | 2.71 | 0.36 | 1.95 | 0.04 | 0.30 | 0.11 | 0.00 |
| morytania_forest | 0.00 | 0.55 | 4.45 | 3.39 | 0.54 | 1.89 | 0.03 | 0.23 | 0.12 | 0.00 |
| morytania_swamp | 0.01 | 0.55 | 4.31 | 2.31 | 0.40 | 0.90 | 0.10 | 0.18 | 0.11 | 0.00 |
| tirannwn_forest | 0.00 | 0.54 | 4.74 | 2.96 | 0.23 | 2.34 | 0.04 | 0.22 | 0.12 | 0.00 |
| troll_country | 0.00 | 0.54 | 5.46 | 4.26 | 0.37 | 1.08 | 0.03 | 0.16 | 0.11 | 0.00 |
| varlamore_savannah | 0.00 | 0.54 | 4.44 | 3.41 | 0.27 | 0.93 | 0.06 | 0.23 | 0.11 | 0.00 |
| wild lands | 0.06 | 0.63 | 4.26 | 2.30 | 0.44 | 1.91 | 0.04 | 0.28 | 0.11 | 0.00 |
| wilderness | 0.08 | 0.61 | 3.95 | 2.28 | 0.48 | 1.41 | 0.02 | 0.25 | 0.12 | 0.00 |
| wilderness_volcanic | 0.04 | 0.61 | 4.64 | 3.53 | 0.53 | 1.79 | 0.01 | 0.25 | 0.16 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.234 | 0.33 in kandarin_woodlands |
| wildycraft:grove_kandarin | 0.189 | 2.37 in kandarin_woodlands |
| wildycraft:fossil_island | 0.161 | 2.56 in fossil_tar_swamp |
| minecraft:freeze_top_layer | 0.144 | 0.27 in fremennik_peaks |
| wildycraft:ore_gravel | 0.111 | 0.16 in karamja_jungle |
| wildycraft:trees_misthalin_woods | 0.085 | 1.97 in misthalin_woods |
| wildycraft:grove_tirannwn | 0.081 | 1.87 in tirannwn_forest |
| wildycraft:ore_coal | 0.080 | 0.10 in troll_country |
| wildycraft:grove_morytania_forest | 0.077 | 1.76 in morytania_forest |
| wildycraft:footpath | 0.064 | 0.75 in gielinor_river |
| minecraft:patch_grass_jungle | 0.062 | 0.36 in fossil_valley |
| wildycraft:grove_kharidian_oasis | 0.055 | 1.26 in kharidian_oasis |
| wildycraft:troll_rock | 0.051 | 0.68 in fremennik_peaks |
| wildycraft:ore_iron | 0.042 | 0.04 in troll_country |
| wildycraft:spring_water | 0.041 | 0.05 in karamja_jungle |
| wildycraft:grove_karamja_jungle | 0.034 | 0.79 in karamja_jungle |
| wildycraft:warzone | 0.031 | 0.42 in wilderness |
| wildycraft:lake_water | 0.030 | 0.09 in fremennik_icelands |
| wildycraft:ore_emerald | 0.030 | 0.17 in wilderness_volcanic |
| wildycraft:lava_crack | 0.028 | 0.41 in wilderness |
| minecraft:amethyst_geode | 0.023 | 0.54 in tirannwn_forest |
| wildycraft:snow_drift | 0.022 | 0.18 in troll_country |
| wildycraft:grove_karamja_undergrowth | 0.020 | 0.46 in karamja_jungle |
| minecraft:seagrass_normal | 0.019 | 0.35 in gielinor_ocean |
| wildycraft:lake_lava | 0.018 | 0.04 in misthalin_woods |
| wildycraft:spring_lava | 0.016 | 0.02 in kandarin_woodlands |
| wildycraft:ore_copper | 0.016 | 0.02 in tirannwn_forest |
| minecraft:patch_grass_normal | 0.016 | 0.12 in morytania_swamp |
| wildycraft:ore_redstone | 0.015 | 0.02 in wilderness |
| minecraft:disk_sand | 0.014 | 0.17 in gielinor_river |
