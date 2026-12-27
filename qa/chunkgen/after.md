# After sharing terrain copies and biome columns (730709d7, 2026-12-26)

Same machine and settings as [before.md](before.md). On the day, the code from before gave 77.5, 76.3 and 69.3 finished chunks per
second in all lands (26.1.2, 1.21.1 and 1.20.1), with 15.10, 15.61 and 16.78 ms of work per chunk.

Two more ideas gave identical chunks but no more of them per second, so they are not in: a `cache_2d` around the jagged noise, and
`SingleThreadedRandomSource` in the classic carvers (0.72 instead of 0.75 ms per chunk for carving; its chunks were not compared).

## neoforge:26.1.2, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per chunk | CPU ms per finished chunk | serial thread busy | MB per finished chunk |
|---|---|---|---|---|---|
| **Gielinor, all lands** | 89.2 (88.3 to 90.2) | 9.41 (9.34 to 9.62) | 29.6 (28.7 to 29.8) | 81% | 10.7 |
| **Overworld** | 44.2 (43.6 to 44.6) | 20.89 (20.87 to 23.10) | 68.7 (66.7 to 72.6) | 79% | 24.2 |
| Gielinor, 20 x 20 chunks | 168.4 (164.7 to 175.5) | 8.66 (8.36 to 8.69) | 15.7 (14.9 to 15.7) | 81% | 6.2 |
| Overworld, 20 x 20 chunks | 95.9 (94.0 to 96.8) | 17.31 (17.17 to 20.76) | 29.4 (29.0 to 33.6) | 76% | 10.6 |
| fossil_mushroom_forest | 90.0 (89.4 to 92.1) | 9.13 (8.46 to 9.20) | 27.5 (26.9 to 28.4) | 77% | 10.2 |
| fossil_tar_swamp | 107.6 (103.2 to 117.4) | 10.52 (7.97 to 11.10) | 29.4 (23.3 to 39.5) | 74% | 8.9 |
| fossil_valley | 90.3 (89.5 to 91.4) | 9.38 (8.71 to 9.56) | 27.2 (27.2 to 30.8) | 81% | 10.1 |
| fremennik_icelands | 75.3 (74.6 to 76.3) | 9.85 (9.36 to 10.02) | 28.9 (27.8 to 29.1) | 83% | 11.5 |
| fremennik_peaks | 73.7 (72.2 to 74.2) | 10.82 (10.46 to 11.15) | 32.8 (31.9 to 36.6) | 89% | 14.5 |
| gielinor_beach | 107.7 (104.6 to 111.9) | 8.36 (8.04 to 8.45) | 24.8 (24.7 to 27.2) | 74% | 8.8 |
| gielinor_ocean | 174.4 (170.7 to 181.8) | 7.01 (6.73 to 7.35) | 22.2 (22.0 to 23.1) | 60% | 5.5 |
| gielinor_river | 109.6 (103.1 to 113.5) | 8.33 (8.21 to 8.74) | 26.2 (23.3 to 27.2) | 85% | 8.8 |
| kandarin_woodlands | 84.9 (84.8 to 85.6) | 9.30 (8.88 to 9.51) | 28.3 (27.8 to 30.9) | 80% | 10.5 |
| karamja_jungle | 91.8 (86.3 to 93.0) | 9.36 (8.91 to 13.15) | 26.4 (25.5 to 34.4) | 84% | 10.6 |
| karamja_volcano | 81.6 (77.7 to 82.3) | 10.02 (9.40 to 11.46) | 29.1 (27.2 to 35.3) | 84% | 14.1 |
| kharidian_desert | 88.3 (84.8 to 90.8) | 9.17 (9.04 to 9.58) | 27.7 (26.1 to 33.3) | 80% | 10.9 |
| kharidian_oasis | 99.5 (98.2 to 101.4) | 8.28 (7.78 to 9.00) | 25.0 (24.4 to 25.6) | 80% | 9.4 |
| misthalin_plains | 79.0 (78.4 to 79.3) | 9.95 (9.69 to 10.47) | 33.6 (31.1 to 38.8) | 77% | 12.6 |
| misthalin_woods | 95.0 (90.8 to 97.4) | 8.92 (8.82 to 9.46) | 31.1 (27.3 to 32.0) | 81% | 10.3 |
| morytania_forest | 112.3 (111.9 to 112.5) | 8.82 (8.56 to 9.00) | 25.0 (24.4 to 26.2) | 85% | 9.4 |
| morytania_swamp | 94.0 (92.0 to 94.8) | 8.52 (8.42 to 8.64) | 26.9 (26.1 to 27.8) | 80% | 9.5 |
| tirannwn_forest | 65.9 (65.4 to 68.7) | 11.26 (11.13 to 11.56) | 40.3 (33.6 to 43.6) | 78% | 13.4 |
| troll_country | 78.7 (73.3 to 80.4) | 11.06 (10.92 to 11.22) | 32.3 (29.7 to 34.1) | 87% | 15.5 |
| varlamore_savannah | 72.9 (71.3 to 73.7) | 10.68 (10.41 to 10.70) | 32.3 (31.9 to 32.8) | 83% | 11.3 |
| wild lands | 100.6 (100.3 to 103.1) | 8.50 (8.35 to 8.82) | 25.6 (24.7 to 26.1) | 81% | 9.7 |
| wilderness | 94.4 (87.9 to 96.4) | 9.46 (8.90 to 9.65) | 31.4 (29.1 to 38.8) | 82% | 9.6 |
| wilderness_volcanic | 74.0 (72.6 to 74.7) | 10.50 (10.48 to 11.05) | 32.5 (30.0 to 33.6) | 83% | 12.4 |

### Work by stage, ms per chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 0.79 | 3.75 | 2.52 | 0.75 | 1.07 | 0.02 | 0.27 | 0.02 | 0.20 |
| **Overworld** | 0.25 | 3.28 | 9.91 | 3.73 | 0.38 | 2.63 | 0.03 | 0.40 | 0.03 | 0.22 |
| Gielinor, 20 x 20 chunks | 0.00 | 0.77 | 3.96 | 2.06 | 0.56 | 0.84 | 0.03 | 0.26 | 0.02 | 0.15 |
| Overworld, 20 x 20 chunks | 0.09 | 2.70 | 8.34 | 3.25 | 0.35 | 1.79 | 0.00 | 0.67 | 0.03 | 0.19 |
| fossil_mushroom_forest | 0.00 | 0.81 | 3.75 | 2.33 | 0.77 | 1.00 | 0.01 | 0.28 | 0.02 | 0.17 |
| fossil_tar_swamp | 0.00 | 0.86 | 5.96 | 1.98 | 0.59 | 0.64 | 0.02 | 0.31 | 0.02 | 0.16 |
| fossil_valley | 0.00 | 0.78 | 3.85 | 2.34 | 0.96 | 0.92 | 0.02 | 0.35 | 0.02 | 0.16 |
| fremennik_icelands | 0.00 | 0.74 | 3.42 | 3.10 | 1.15 | 0.90 | 0.02 | 0.21 | 0.02 | 0.14 |
| fremennik_peaks | 0.00 | 0.78 | 3.93 | 3.51 | 0.99 | 1.26 | 0.02 | 0.22 | 0.02 | 0.17 |
| gielinor_beach | 0.00 | 0.80 | 3.88 | 1.96 | 0.54 | 0.76 | 0.02 | 0.26 | 0.02 | 0.15 |
| gielinor_ocean | 0.00 | 0.71 | 3.64 | 0.68 | 0.35 | 0.73 | 0.00 | 0.74 | 0.02 | 0.17 |
| gielinor_river | 0.00 | 0.81 | 3.37 | 2.01 | 0.86 | 0.80 | 0.01 | 0.35 | 0.02 | 0.15 |
| kandarin_woodlands | 0.00 | 0.81 | 3.54 | 2.48 | 0.85 | 1.17 | 0.04 | 0.27 | 0.02 | 0.16 |
| karamja_jungle | 0.00 | 0.81 | 3.38 | 2.36 | 0.66 | 1.46 | 0.02 | 0.28 | 0.02 | 0.33 |
| karamja_volcano | 0.00 | 0.79 | 3.90 | 2.94 | 0.69 | 1.35 | 0.00 | 0.19 | 0.02 | 0.13 |
| kharidian_desert | 0.00 | 0.84 | 3.77 | 2.81 | 0.85 | 0.60 | 0.03 | 0.16 | 0.02 | 0.15 |
| kharidian_oasis | 0.00 | 0.80 | 3.24 | 2.18 | 0.85 | 0.78 | 0.04 | 0.21 | 0.02 | 0.16 |
| misthalin_plains | 0.00 | 0.75 | 3.96 | 2.80 | 0.85 | 0.95 | 0.03 | 0.21 | 0.02 | 0.29 |
| misthalin_woods | 0.00 | 0.82 | 3.41 | 2.31 | 0.65 | 1.14 | 0.06 | 0.34 | 0.02 | 0.16 |
| morytania_forest | 0.00 | 0.83 | 3.74 | 2.07 | 0.69 | 0.84 | 0.01 | 0.23 | 0.06 | 0.37 |
| morytania_swamp | 0.00 | 0.81 | 3.30 | 2.25 | 0.87 | 0.88 | 0.06 | 0.13 | 0.02 | 0.17 |
| tirannwn_forest | 0.00 | 0.90 | 4.04 | 2.92 | 0.73 | 2.02 | 0.04 | 0.23 | 0.02 | 0.17 |
| troll_country | 0.00 | 0.78 | 4.67 | 3.56 | 0.59 | 1.07 | 0.01 | 0.18 | 0.02 | 0.16 |
| varlamore_savannah | 0.00 | 0.85 | 4.04 | 3.61 | 0.86 | 0.86 | 0.04 | 0.28 | 0.02 | 0.17 |
| wild lands | 0.00 | 0.61 | 3.81 | 2.64 | 0.43 | 0.67 | 0.04 | 0.20 | 0.02 | 0.17 |
| wilderness | 0.00 | 0.77 | 3.63 | 2.20 | 0.63 | 1.52 | 0.00 | 0.30 | 0.05 | 0.32 |
| wilderness_volcanic | 0.00 | 0.80 | 3.64 | 2.70 | 0.78 | 2.18 | 0.00 | 0.30 | 0.02 | 0.18 |

### Features of all lands, average ms per chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.145 | 0.19 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.083 | 0.17 in fremennik_icelands |
| wildycraft:ore_gravel | 0.070 | 0.09 in tirannwn_forest |
| wildycraft:ore_coal | 0.051 | 0.06 in troll_country |
| wildycraft:grove_tirannwn | 0.051 | 1.17 in tirannwn_forest |
| wildycraft:troll_rock | 0.035 | 0.49 in fremennik_peaks |
| wildycraft:war_craters | 0.033 | 0.55 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.033 | 0.22 in fossil_valley |
| wildycraft:grove_kandarin | 0.028 | 0.54 in kandarin_woodlands |
| wildycraft:spring_water | 0.027 | 0.03 in troll_country |
| wildycraft:lava_crack | 0.027 | 0.32 in wilderness |
| wildycraft:grove_karamja_jungle | 0.026 | 0.42 in karamja_jungle |
| wildycraft:ore_iron | 0.026 | 0.03 in misthalin_plains |
| wildycraft:fossil_island | 0.023 | 0.28 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.021 | 0.14 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.020 | 0.47 in misthalin_woods |
| wildycraft:lava_river | 0.019 | 0.23 in wilderness_volcanic |
| wildycraft:warzone | 0.017 | 0.23 in wilderness |
| wildycraft:lake_water | 0.017 | 0.04 in misthalin_plains |
| wildycraft:grove_karamja_undergrowth | 0.016 | 0.25 in karamja_jungle |
| wildycraft:snow_drift | 0.015 | 0.12 in fremennik_peaks |
| wildycraft:crater_lava | 0.013 | 0.16 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.012 | 0.22 in gielinor_ocean |
| wildycraft:spring_lava | 0.011 | 0.01 in troll_country |
| wildycraft:ore_copper | 0.011 | 0.01 in misthalin_woods |
| wildycraft:grove_morytania_forest | 0.010 | 0.22 in morytania_forest |
| wildycraft:ore_redstone | 0.009 | 0.01 in tirannwn_forest |
| minecraft:patch_grass_plain | 0.009 | 0.10 in misthalin_plains |
| minecraft:patch_grass_savanna | 0.009 | 0.16 in varlamore_savannah |
| wildycraft:lake_lava | 0.009 | 0.02 in gielinor_beach |

## neoforge:1.21.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per chunk | CPU ms per finished chunk | serial thread busy | MB per finished chunk |
|---|---|---|---|---|---|
| **Gielinor, all lands** | 86.5 (86.5 to 88.1) | 10.28 (9.56 to 10.50) | 30.1 (27.2 to 30.1) | 80% | 15.8 |
| **Overworld** | 40.1 (39.9 to 40.4) | 31.38 (30.91 to 31.83) | 90.1 (88.3 to 90.4) | 72% | 30.3 |
| Gielinor, 20 x 20 chunks | 164.1 (161.5 to 166.1) | 8.66 (8.42 to 9.15) | 15.3 (14.2 to 15.7) | 79% | 9.5 |
| Overworld, 20 x 20 chunks | 84.5 (84.3 to 84.7) | 24.77 (23.99 to 25.39) | 39.7 (39.2 to 40.5) | 70% | 16.0 |
| fossil_mushroom_forest | 88.0 (85.7 to 89.8) | 9.57 (8.84 to 9.62) | 28.3 (25.0 to 32.3) | 77% | 15.5 |
| fossil_tar_swamp | 112.3 (108.3 to 113.7) | 8.62 (7.56 to 10.39) | 23.3 (21.9 to 26.7) | 77% | 13.9 |
| fossil_valley | 87.3 (84.8 to 88.2) | 9.93 (9.16 to 10.78) | 28.4 (25.0 to 30.2) | 79% | 15.5 |
| fremennik_icelands | 74.1 (72.2 to 74.7) | 10.04 (9.84 to 12.67) | 27.2 (26.9 to 32.5) | 83% | 16.4 |
| fremennik_peaks | 72.6 (68.7 to 74.5) | 12.04 (10.80 to 12.21) | 33.9 (28.4 to 42.3) | 88% | 19.1 |
| gielinor_beach | 103.9 (102.4 to 107.2) | 8.78 (7.69 to 9.34) | 24.5 (22.8 to 30.2) | 73% | 13.7 |
| gielinor_ocean | 185.0 (179.8 to 192.2) | 7.30 (6.55 to 7.76) | 20.5 (18.1 to 20.8) | 59% | 10.3 |
| gielinor_river | 107.9 (103.7 to 110.7) | 9.24 (8.23 to 9.67) | 23.1 (23.1 to 27.2) | 81% | 13.7 |
| kandarin_woodlands | 82.5 (80.7 to 83.8) | 10.05 (9.91 to 10.39) | 28.8 (27.8 to 31.7) | 79% | 15.6 |
| karamja_jungle | 90.0 (88.8 to 91.0) | 10.03 (9.96 to 10.35) | 27.3 (26.7 to 27.8) | 82% | 15.9 |
| karamja_volcano | 77.8 (74.7 to 78.5) | 11.44 (10.53 to 13.60) | 31.9 (30.6 to 35.8) | 81% | 19.1 |
| kharidian_desert | 86.6 (84.9 to 89.1) | 9.78 (9.32 to 10.14) | 26.9 (26.2 to 30.9) | 80% | 15.7 |
| kharidian_oasis | 97.4 (95.1 to 97.4) | 9.40 (8.77 to 9.55) | 25.6 (24.4 to 29.1) | 81% | 14.4 |
| misthalin_plains | 78.6 (75.4 to 79.3) | 11.14 (10.25 to 13.28) | 32.8 (29.5 to 41.6) | 76% | 17.2 |
| misthalin_woods | 91.0 (87.2 to 93.6) | 9.29 (8.88 to 10.20) | 28.1 (25.6 to 28.3) | 78% | 15.2 |
| morytania_forest | 104.9 (97.4 to 110.7) | 9.32 (8.25 to 9.51) | 24.2 (22.5 to 37.7) | 83% | 14.5 |
| morytania_swamp | 91.2 (90.5 to 91.3) | 9.51 (9.04 to 9.73) | 26.2 (25.5 to 27.5) | 78% | 14.6 |
| tirannwn_forest | 65.6 (64.6 to 66.2) | 11.38 (11.18 to 11.89) | 38.9 (34.2 to 39.8) | 76% | 18.4 |
| troll_country | 74.9 (74.9 to 79.3) | 11.74 (11.51 to 14.14) | 31.1 (29.2 to 41.2) | 84% | 20.1 |
| varlamore_savannah | 70.3 (70.0 to 72.0) | 11.02 (10.41 to 12.14) | 30.5 (29.8 to 35.3) | 81% | 16.7 |
| wild lands | 100.3 (98.0 to 102.4) | 9.06 (8.14 to 9.59) | 25.3 (22.7 to 27.3) | 81% | 14.7 |
| wilderness | 89.3 (83.4 to 91.8) | 10.01 (9.77 to 10.46) | 32.8 (31.1 to 37.3) | 81% | 14.7 |
| wilderness_volcanic | 71.3 (68.0 to 72.2) | 11.65 (11.49 to 14.43) | 30.9 (30.5 to 37.3) | 83% | 17.4 |

### Work by stage, ms per chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 0.86 | 4.59 | 2.48 | 0.79 | 1.08 | 0.02 | 0.27 | 0.11 | 0.00 |
| **Overworld** | 0.24 | 3.14 | 20.32 | 3.72 | 0.49 | 2.74 | 0.02 | 0.41 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.00 | 0.74 | 4.04 | 2.06 | 0.58 | 0.84 | 0.02 | 0.26 | 0.11 | 0.00 |
| Overworld, 20 x 20 chunks | 0.12 | 2.48 | 15.98 | 3.17 | 0.46 | 1.84 | 0.00 | 0.56 | 0.14 | 0.00 |
| fossil_mushroom_forest | 0.00 | 0.84 | 4.02 | 2.27 | 0.82 | 1.04 | 0.01 | 0.28 | 0.12 | 0.00 |
| fossil_tar_swamp | 0.00 | 0.84 | 4.15 | 1.97 | 0.62 | 0.62 | 0.02 | 0.29 | 0.11 | 0.00 |
| fossil_valley | 0.00 | 0.78 | 4.29 | 2.32 | 1.02 | 0.94 | 0.01 | 0.33 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 0.84 | 3.64 | 3.11 | 1.20 | 0.90 | 0.02 | 0.23 | 0.11 | 0.00 |
| fremennik_peaks | 0.00 | 0.84 | 4.87 | 3.37 | 1.04 | 1.24 | 0.02 | 0.26 | 0.12 | 0.00 |
| gielinor_beach | 0.00 | 0.83 | 4.26 | 1.96 | 0.59 | 0.78 | 0.02 | 0.25 | 0.11 | 0.00 |
| gielinor_ocean | 0.00 | 0.81 | 4.14 | 0.51 | 0.37 | 0.72 | 0.00 | 0.61 | 0.11 | 0.00 |
| gielinor_river | 0.00 | 0.85 | 4.22 | 1.86 | 0.89 | 0.80 | 0.02 | 0.43 | 0.11 | 0.00 |
| kandarin_woodlands | 0.00 | 0.83 | 4.25 | 2.48 | 0.90 | 1.17 | 0.03 | 0.27 | 0.11 | 0.00 |
| karamja_jungle | 0.00 | 0.85 | 4.22 | 2.30 | 0.70 | 1.46 | 0.02 | 0.31 | 0.11 | 0.00 |
| karamja_volcano | 0.00 | 0.89 | 5.22 | 2.98 | 0.73 | 1.39 | 0.00 | 0.20 | 0.11 | 0.00 |
| kharidian_desert | 0.00 | 0.90 | 4.26 | 2.76 | 0.89 | 0.63 | 0.03 | 0.18 | 0.11 | 0.00 |
| kharidian_oasis | 0.00 | 0.83 | 4.30 | 2.18 | 0.89 | 0.78 | 0.04 | 0.25 | 0.11 | 0.00 |
| misthalin_plains | 0.00 | 0.85 | 5.31 | 2.78 | 0.89 | 0.93 | 0.04 | 0.26 | 0.12 | 0.00 |
| misthalin_woods | 0.00 | 0.81 | 3.88 | 2.27 | 0.67 | 1.12 | 0.04 | 0.31 | 0.13 | 0.00 |
| morytania_forest | 0.00 | 0.88 | 4.29 | 2.08 | 0.75 | 0.87 | 0.02 | 0.22 | 0.11 | 0.00 |
| morytania_swamp | 0.00 | 0.90 | 4.25 | 2.27 | 0.91 | 0.88 | 0.05 | 0.15 | 0.12 | 0.00 |
| tirannwn_forest | 0.00 | 0.92 | 4.38 | 2.86 | 0.77 | 2.08 | 0.04 | 0.27 | 0.11 | 0.00 |
| troll_country | 0.00 | 0.89 | 5.45 | 3.47 | 0.64 | 1.06 | 0.01 | 0.17 | 0.11 | 0.00 |
| varlamore_savannah | 0.00 | 0.90 | 4.30 | 3.59 | 0.90 | 0.87 | 0.04 | 0.26 | 0.12 | 0.00 |
| wild lands | 0.00 | 0.60 | 4.36 | 2.63 | 0.44 | 0.68 | 0.04 | 0.21 | 0.11 | 0.00 |
| wilderness | 0.00 | 0.83 | 4.24 | 2.21 | 0.68 | 1.62 | 0.00 | 0.29 | 0.11 | 0.00 |
| wilderness_volcanic | 0.00 | 0.83 | 4.48 | 2.66 | 0.84 | 2.34 | 0.00 | 0.31 | 0.11 | 0.00 |

### Features of all lands, average ms per chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.143 | 0.19 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.084 | 0.17 in fremennik_icelands |
| wildycraft:ore_gravel | 0.069 | 0.09 in tirannwn_forest |
| wildycraft:ore_coal | 0.051 | 0.06 in fremennik_peaks |
| wildycraft:grove_tirannwn | 0.051 | 1.17 in tirannwn_forest |
| wildycraft:war_craters | 0.036 | 0.61 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.036 | 0.25 in fossil_valley |
| wildycraft:troll_rock | 0.034 | 0.49 in fremennik_peaks |
| wildycraft:lava_crack | 0.029 | 0.34 in wilderness |
| wildycraft:grove_kandarin | 0.028 | 0.54 in kandarin_woodlands |
| wildycraft:spring_water | 0.028 | 0.03 in troll_country |
| wildycraft:grove_karamja_jungle | 0.027 | 0.42 in karamja_jungle |
| wildycraft:ore_iron | 0.026 | 0.03 in morytania_forest |
| wildycraft:fossil_island | 0.024 | 0.30 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.022 | 0.14 in wilderness_volcanic |
| wildycraft:lava_river | 0.021 | 0.26 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.021 | 0.47 in misthalin_woods |
| wildycraft:lake_water | 0.018 | 0.05 in fremennik_icelands |
| wildycraft:warzone | 0.017 | 0.25 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.016 | 0.25 in karamja_jungle |
| wildycraft:snow_drift | 0.015 | 0.12 in fremennik_peaks |
| wildycraft:crater_lava | 0.015 | 0.18 in wilderness_volcanic |
| wildycraft:spring_lava | 0.011 | 0.01 in troll_country |
| minecraft:seagrass_normal | 0.011 | 0.22 in gielinor_ocean |
| wildycraft:ore_copper | 0.011 | 0.01 in karamja_jungle |
| wildycraft:lake_lava | 0.010 | 0.03 in gielinor_beach |
| wildycraft:grove_morytania_forest | 0.010 | 0.22 in morytania_forest |
| wildycraft:ore_redstone | 0.010 | 0.01 in morytania_forest |
| minecraft:patch_grass_savanna | 0.010 | 0.17 in varlamore_savannah |
| minecraft:patch_grass_plain | 0.010 | 0.10 in misthalin_plains |

## forge:1.20.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per chunk | CPU ms per finished chunk | serial thread busy | MB per finished chunk |
|---|---|---|---|---|---|
| **Gielinor, all lands** | 78.1 (77.0 to 78.1) | 10.47 (10.47 to 10.55) | 33.4 (33.1 to 33.4) | 78% | 17.4 |
| **Overworld** | 43.9 (43.2 to 43.9) | 28.45 (28.32 to 29.84) | 83.2 (82.1 to 85.7) | 76% | 30.1 |
| Gielinor, 20 x 20 chunks | 140.8 (140.6 to 142.6) | 10.11 (8.98 to 10.77) | 20.0 (19.1 to 20.9) | 77% | 10.6 |
| Overworld, 20 x 20 chunks | 85.5 (84.7 to 87.3) | 26.74 (26.72 to 27.47) | 46.0 (44.3 to 46.8) | 75% | 16.9 |
| fossil_mushroom_forest | 79.7 (79.0 to 81.4) | 10.08 (9.23 to 11.68) | 34.7 (32.2 to 35.0) | 75% | 17.0 |
| fossil_tar_swamp | 99.7 (98.6 to 101.1) | 8.67 (8.65 to 8.90) | 27.5 (26.7 to 27.8) | 73% | 15.4 |
| fossil_valley | 78.7 (76.7 to 79.0) | 10.00 (9.88 to 10.36) | 33.1 (30.6 to 34.1) | 78% | 17.0 |
| fremennik_icelands | 66.8 (64.8 to 67.7) | 11.19 (10.48 to 11.50) | 33.8 (30.9 to 34.5) | 81% | 18.2 |
| fremennik_peaks | 62.1 (61.5 to 63.2) | 12.57 (12.35 to 13.73) | 39.4 (37.0 to 41.9) | 84% | 20.8 |
| gielinor_beach | 96.4 (94.8 to 97.0) | 8.71 (8.68 to 8.82) | 26.9 (26.4 to 27.2) | 71% | 15.4 |
| gielinor_ocean | 164.1 (162.4 to 166.2) | 7.35 (7.14 to 9.16) | 24.5 (23.8 to 25.5) | 52% | 11.9 |
| gielinor_river | 95.1 (93.8 to 97.9) | 9.25 (9.03 to 9.40) | 26.7 (26.2 to 27.0) | 77% | 15.4 |
| kandarin_woodlands | 76.6 (74.9 to 77.7) | 10.59 (10.56 to 10.78) | 33.0 (32.2 to 33.8) | 80% | 17.5 |
| karamja_jungle | 79.1 (78.7 to 80.4) | 10.01 (9.65 to 10.35) | 30.2 (29.8 to 32.2) | 78% | 17.6 |
| karamja_volcano | 67.7 (64.8 to 69.3) | 11.74 (11.63 to 11.81) | 35.8 (35.0 to 41.9) | 81% | 20.9 |
| kharidian_desert | 74.2 (73.6 to 76.2) | 10.68 (10.35 to 11.98) | 34.5 (32.7 to 34.5) | 77% | 17.5 |
| kharidian_oasis | 86.5 (85.0 to 86.8) | 9.94 (9.60 to 10.99) | 31.6 (28.8 to 32.0) | 76% | 16.1 |
| misthalin_plains | 71.7 (68.1 to 72.3) | 11.17 (11.15 to 11.25) | 35.6 (33.1 to 41.6) | 77% | 19.1 |
| misthalin_woods | 80.9 (80.7 to 81.4) | 10.19 (9.91 to 10.90) | 34.1 (31.9 to 39.4) | 77% | 17.2 |
| morytania_forest | 92.6 (88.4 to 93.0) | 9.05 (8.98 to 10.01) | 27.3 (26.9 to 31.1) | 76% | 16.2 |
| morytania_swamp | 81.2 (81.2 to 81.7) | 9.57 (9.55 to 11.09) | 33.9 (31.9 to 34.5) | 78% | 16.1 |
| tirannwn_forest | 60.4 (60.3 to 61.5) | 12.45 (12.30 to 12.55) | 42.8 (40.6 to 43.6) | 79% | 20.0 |
| troll_country | 64.3 (63.6 to 64.3) | 12.69 (12.58 to 12.78) | 37.5 (36.2 to 44.2) | 81% | 21.6 |
| varlamore_savannah | 64.1 (63.3 to 64.8) | 11.48 (10.89 to 11.56) | 35.5 (33.6 to 35.9) | 81% | 18.2 |
| wild lands | 87.7 (87.3 to 87.7) | 9.10 (8.90 to 9.22) | 29.5 (29.5 to 30.0) | 77% | 16.4 |
| wilderness | 80.4 (76.3 to 81.9) | 10.09 (10.01 to 10.30) | 39.5 (35.0 to 39.8) | 78% | 16.2 |
| wilderness_volcanic | 64.6 (62.6 to 65.1) | 12.04 (11.93 to 13.16) | 36.7 (36.1 to 39.8) | 81% | 18.9 |

### Work by stage, ms per chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 0.85 | 4.47 | 2.82 | 0.79 | 1.11 | 0.09 | 0.25 | 0.12 | 0.00 |
| **Overworld** | 0.16 | 3.10 | 17.60 | 4.22 | 0.51 | 2.42 | 0.04 | 0.37 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.01 | 0.79 | 4.80 | 2.31 | 0.58 | 0.86 | 0.09 | 0.28 | 0.11 | 0.00 |
| Overworld, 20 x 20 chunks | 0.07 | 2.43 | 17.59 | 3.67 | 0.47 | 1.69 | 0.01 | 0.78 | 0.13 | 0.00 |
| fossil_mushroom_forest | 0.00 | 0.87 | 4.03 | 2.61 | 0.81 | 1.04 | 0.10 | 0.30 | 0.12 | 0.00 |
| fossil_tar_swamp | 0.00 | 0.86 | 4.03 | 2.17 | 0.61 | 0.61 | 0.09 | 0.27 | 0.11 | 0.00 |
| fossil_valley | 0.00 | 0.85 | 3.97 | 2.68 | 1.00 | 0.95 | 0.10 | 0.33 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 0.86 | 4.11 | 3.51 | 1.20 | 0.92 | 0.09 | 0.20 | 0.12 | 0.00 |
| fremennik_peaks | 0.00 | 0.86 | 4.95 | 4.07 | 1.02 | 1.21 | 0.10 | 0.18 | 0.12 | 0.00 |
| gielinor_beach | 0.00 | 0.81 | 4.03 | 2.19 | 0.57 | 0.77 | 0.08 | 0.21 | 0.11 | 0.00 |
| gielinor_ocean | 0.00 | 0.79 | 4.33 | 0.52 | 0.36 | 0.67 | 0.03 | 0.55 | 0.11 | 0.00 |
| gielinor_river | 0.00 | 0.83 | 4.13 | 2.08 | 0.86 | 0.82 | 0.09 | 0.33 | 0.12 | 0.00 |
| kandarin_woodlands | 0.00 | 0.85 | 4.35 | 2.81 | 0.89 | 1.23 | 0.11 | 0.27 | 0.12 | 0.00 |
| karamja_jungle | 0.00 | 0.83 | 3.85 | 2.60 | 0.68 | 1.49 | 0.09 | 0.25 | 0.11 | 0.00 |
| karamja_volcano | 0.00 | 0.86 | 4.71 | 3.51 | 0.71 | 1.44 | 0.07 | 0.19 | 0.11 | 0.00 |
| kharidian_desert | 0.00 | 0.91 | 4.55 | 3.23 | 0.88 | 0.67 | 0.12 | 0.13 | 0.11 | 0.00 |
| kharidian_oasis | 0.00 | 0.89 | 4.33 | 2.42 | 0.88 | 0.79 | 0.13 | 0.23 | 0.11 | 0.00 |
| misthalin_plains | 0.00 | 0.81 | 4.93 | 3.18 | 0.87 | 0.96 | 0.09 | 0.20 | 0.13 | 0.00 |
| misthalin_woods | 0.00 | 0.86 | 4.19 | 2.58 | 0.75 | 1.16 | 0.11 | 0.32 | 0.13 | 0.00 |
| morytania_forest | 0.00 | 0.84 | 3.99 | 2.31 | 0.72 | 0.84 | 0.08 | 0.19 | 0.12 | 0.00 |
| morytania_swamp | 0.00 | 0.85 | 3.97 | 2.64 | 0.92 | 0.90 | 0.12 | 0.15 | 0.11 | 0.00 |
| tirannwn_forest | 0.00 | 0.91 | 4.64 | 3.48 | 0.77 | 2.18 | 0.12 | 0.26 | 0.12 | 0.00 |
| troll_country | 0.00 | 0.86 | 5.58 | 4.26 | 0.63 | 1.03 | 0.06 | 0.13 | 0.11 | 0.00 |
| varlamore_savannah | 0.00 | 0.89 | 4.26 | 3.96 | 0.90 | 0.91 | 0.11 | 0.26 | 0.11 | 0.00 |
| wild lands | 0.00 | 0.55 | 4.08 | 2.93 | 0.44 | 0.71 | 0.06 | 0.17 | 0.11 | 0.00 |
| wilderness | 0.00 | 0.84 | 4.18 | 2.42 | 0.69 | 1.58 | 0.07 | 0.23 | 0.11 | 0.00 |
| wilderness_volcanic | 0.00 | 0.86 | 4.54 | 3.11 | 0.83 | 2.32 | 0.06 | 0.28 | 0.12 | 0.00 |

### Features of all lands, average ms per chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.143 | 0.20 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.089 | 0.17 in fremennik_icelands |
| wildycraft:ore_gravel | 0.068 | 0.09 in karamja_volcano |
| wildycraft:grove_tirannwn | 0.053 | 1.23 in tirannwn_forest |
| wildycraft:ore_coal | 0.049 | 0.06 in troll_country |
| minecraft:patch_grass_jungle | 0.039 | 0.25 in fossil_valley |
| wildycraft:war_craters | 0.036 | 0.61 in wilderness_volcanic |
| wildycraft:troll_rock | 0.032 | 0.46 in fremennik_peaks |
| wildycraft:grove_kandarin | 0.030 | 0.58 in kandarin_woodlands |
| wildycraft:lava_crack | 0.029 | 0.34 in wilderness |
| wildycraft:grove_karamja_jungle | 0.027 | 0.43 in karamja_jungle |
| wildycraft:ore_iron | 0.026 | 0.03 in troll_country |
| wildycraft:spring_water | 0.026 | 0.03 in troll_country |
| wildycraft:fossil_island | 0.025 | 0.31 in fossil_mushroom_forest |
| wildycraft:trees_misthalin_woods | 0.022 | 0.50 in misthalin_woods |
| wildycraft:lava_river | 0.021 | 0.25 in wilderness_volcanic |
| wildycraft:lake_water | 0.019 | 0.05 in fremennik_icelands |
| wildycraft:ore_emerald | 0.019 | 0.12 in wilderness_volcanic |
| wildycraft:warzone | 0.017 | 0.24 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.017 | 0.26 in karamja_jungle |
| wildycraft:snow_drift | 0.015 | 0.12 in fremennik_peaks |
| wildycraft:crater_lava | 0.014 | 0.18 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.011 | 0.21 in gielinor_ocean |
| minecraft:patch_grass_plain | 0.011 | 0.11 in misthalin_plains |
| wildycraft:lake_lava | 0.010 | 0.03 in gielinor_beach |
| wildycraft:spring_lava | 0.010 | 0.01 in troll_country |
| minecraft:patch_grass_savanna | 0.010 | 0.19 in varlamore_savannah |
| wildycraft:ore_copper | 0.010 | 0.01 in troll_country |
| minecraft:patch_grass_normal | 0.010 | 0.08 in morytania_forest |
| wildycraft:ore_redstone | 0.010 | 0.01 in troll_country |

