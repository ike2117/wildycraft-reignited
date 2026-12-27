# After sharing terrain copies and biome columns (730709d7, 2026-12-26)

Same machine and settings as [before.md](before.md). On the day, the code from before gave 77.5, 76.3 and 69.3 finished chunks per
second in all lands (26.1.2, 1.21.1 and 1.20.1), with 40.89, 41.16 and 44.53 ms of work per finished chunk. The serial limit has
not moved: neither change touches what runs on that thread.

`bench` did not yet check that every chunk was finished when this and before.md were measured. The recorded calls of the stages show
that all were, and one more run of the old and of the new code with that check gave the same speeds within 2% in all lands.

Two more ideas gave identical chunks but no more of them per second, so they are not in: a `cache_2d` around the jagged noise, and
`SingleThreadedRandomSource` in the classic carvers (0.72 instead of 0.75 ms per chunk for carving; its chunks were not compared).

## neoforge:26.1.2, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 89.2 (88.3 to 90.2) | 23.60 (23.44 to 23.61) | 29.6 (28.7 to 29.8) | 9.08 (8.97 to 9.11) | 81% | 110 | 10.7 |
| **Overworld** | 44.2 (43.6 to 44.6) | 55.28 (54.39 to 58.77) | 68.7 (66.7 to 72.6) | 17.77 (17.72 to 17.91) | 79% | 56 | 24.2 |
| Gielinor, 20 x 20 chunks | 168.4 (164.7 to 175.5) | 12.90 (12.44 to 13.11) | 15.7 (14.9 to 15.7) | 4.86 (4.83 to 4.86) | 81% | 206 | 6.2 |
| Overworld, 20 x 20 chunks | 95.9 (94.0 to 96.8) | 26.10 (25.91 to 30.99) | 29.4 (29.0 to 33.6) | 7.89 (7.88 to 7.92) | 76% | 127 | 10.6 |
| fossil_mushroom_forest | 90.0 (89.4 to 92.1) | 22.79 (20.73 to 23.06) | 27.5 (26.9 to 28.4) | 8.60 (8.41 to 8.68) | 77% | 116 | 10.2 |
| fossil_tar_swamp | 107.6 (103.2 to 117.4) | 25.68 (22.03 to 26.93) | 29.4 (23.3 to 39.5) | 6.81 (6.66 to 7.18) | 74% | 147 | 8.9 |
| fossil_valley | 90.3 (89.5 to 91.4) | 23.05 (21.73 to 23.14) | 27.2 (27.2 to 30.8) | 8.96 (8.82 to 8.97) | 81% | 112 | 10.1 |
| fremennik_icelands | 75.3 (74.6 to 76.3) | 24.32 (22.73 to 25.28) | 28.9 (27.8 to 29.1) | 11.00 (10.97 to 11.14) | 83% | 91 | 11.5 |
| fremennik_peaks | 73.7 (72.2 to 74.2) | 25.64 (25.20 to 27.30) | 32.8 (31.9 to 36.6) | 12.12 (12.01 to 12.19) | 89% | 83 | 14.5 |
| gielinor_beach | 107.7 (104.6 to 111.9) | 20.88 (19.73 to 20.89) | 24.8 (24.7 to 27.2) | 6.91 (6.79 to 7.01) | 74% | 145 | 8.8 |
| gielinor_ocean | 174.4 (170.7 to 181.8) | 16.58 (15.92 to 18.43) | 22.2 (22.0 to 23.1) | 3.50 (3.46 to 3.51) | 60% | 285 | 5.5 |
| gielinor_river | 109.6 (103.1 to 113.5) | 20.69 (20.01 to 21.35) | 26.2 (23.3 to 27.2) | 7.67 (7.46 to 7.78) | 85% | 130 | 8.8 |
| kandarin_woodlands | 84.9 (84.8 to 85.6) | 23.08 (21.48 to 23.50) | 28.3 (27.8 to 30.9) | 9.42 (9.29 to 9.44) | 80% | 106 | 10.5 |
| karamja_jungle | 91.8 (86.3 to 93.0) | 25.58 (24.04 to 31.25) | 26.4 (25.5 to 34.4) | 9.11 (9.10 to 9.15) | 84% | 110 | 10.6 |
| karamja_volcano | 81.6 (77.7 to 82.3) | 24.64 (22.66 to 27.42) | 29.1 (27.2 to 35.3) | 10.29 (10.19 to 10.58) | 84% | 97 | 14.1 |
| kharidian_desert | 88.3 (84.8 to 90.8) | 22.75 (22.47 to 23.41) | 27.7 (26.1 to 33.3) | 9.28 (9.06 to 9.28) | 80% | 108 | 10.9 |
| kharidian_oasis | 99.5 (98.2 to 101.4) | 20.21 (19.54 to 22.65) | 25.0 (24.4 to 25.6) | 8.09 (8.03 to 8.12) | 80% | 124 | 9.4 |
| misthalin_plains | 79.0 (78.4 to 79.3) | 26.08 (25.41 to 27.27) | 33.6 (31.1 to 38.8) | 9.78 (9.71 to 10.07) | 77% | 102 | 12.6 |
| misthalin_woods | 95.0 (90.8 to 97.4) | 22.18 (22.02 to 23.21) | 31.1 (27.3 to 32.0) | 8.54 (8.54 to 8.58) | 81% | 117 | 10.3 |
| morytania_forest | 112.3 (111.9 to 112.5) | 24.84 (24.59 to 24.85) | 25.0 (24.4 to 26.2) | 7.58 (7.52 to 7.58) | 85% | 132 | 9.4 |
| morytania_swamp | 94.0 (92.0 to 94.8) | 21.56 (20.67 to 21.75) | 26.9 (26.1 to 27.8) | 8.48 (8.42 to 8.63) | 80% | 118 | 9.5 |
| tirannwn_forest | 65.9 (65.4 to 68.7) | 28.37 (27.08 to 28.83) | 40.3 (33.6 to 43.6) | 11.41 (11.41 to 11.90) | 78% | 88 | 13.4 |
| troll_country | 78.7 (73.3 to 80.4) | 27.04 (26.07 to 27.17) | 32.3 (29.7 to 34.1) | 11.04 (10.84 to 11.06) | 87% | 91 | 15.5 |
| varlamore_savannah | 72.9 (71.3 to 73.7) | 25.75 (25.64 to 26.25) | 32.3 (31.9 to 32.8) | 11.46 (11.45 to 11.57) | 83% | 87 | 11.3 |
| wild lands | 100.6 (100.3 to 103.1) | 21.07 (20.43 to 21.83) | 25.6 (24.7 to 26.1) | 8.08 (7.88 to 8.10) | 81% | 124 | 9.7 |
| wilderness | 94.4 (87.9 to 96.4) | 23.71 (23.14 to 25.24) | 31.4 (29.1 to 38.8) | 8.73 (8.70 to 8.82) | 82% | 115 | 9.6 |
| wilderness_volcanic | 74.0 (72.6 to 74.7) | 24.39 (23.62 to 26.09) | 32.5 (30.0 to 33.6) | 11.27 (11.15 to 11.39) | 83% | 89 | 12.4 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.02 | 2.43 | 8.44 | 5.67 | 1.68 | 1.67 | 0.02 | 0.53 | 0.34 | 2.75 |
| **Overworld** | 4.34 | 10.04 | 22.31 | 8.38 | 0.87 | 4.12 | 0.03 | 0.77 | 0.41 | 3.15 |
| Gielinor, 20 x 20 chunks | 0.02 | 1.30 | 5.70 | 2.97 | 0.81 | 1.02 | 0.03 | 0.38 | 0.09 | 0.67 |
| Overworld, 20 x 20 chunks | 0.56 | 4.57 | 12.01 | 4.67 | 0.50 | 2.17 | 0.00 | 0.80 | 0.12 | 0.84 |
| fossil_mushroom_forest | 0.02 | 2.47 | 8.43 | 5.24 | 1.73 | 1.56 | 0.01 | 0.64 | 0.30 | 2.38 |
| fossil_tar_swamp | 0.02 | 2.64 | 13.41 | 4.45 | 1.32 | 0.99 | 0.02 | 0.43 | 0.31 | 2.19 |
| fossil_valley | 0.02 | 2.37 | 8.66 | 5.27 | 2.17 | 1.44 | 0.02 | 0.62 | 0.28 | 2.29 |
| fremennik_icelands | 0.02 | 2.28 | 7.69 | 6.98 | 2.58 | 1.40 | 0.02 | 0.34 | 0.28 | 1.92 |
| fremennik_peaks | 0.02 | 2.39 | 8.84 | 7.91 | 2.23 | 1.97 | 0.02 | 0.35 | 0.29 | 2.33 |
| gielinor_beach | 0.02 | 2.44 | 8.73 | 4.40 | 1.22 | 1.19 | 0.02 | 0.39 | 0.27 | 2.11 |
| gielinor_ocean | 0.02 | 2.17 | 8.20 | 1.54 | 0.78 | 1.14 | 0.00 | 0.78 | 0.24 | 2.32 |
| gielinor_river | 0.02 | 2.49 | 7.58 | 4.52 | 1.94 | 1.25 | 0.01 | 0.62 | 0.29 | 2.14 |
| kandarin_woodlands | 0.02 | 2.48 | 7.96 | 5.57 | 1.91 | 1.83 | 0.04 | 0.77 | 0.30 | 2.16 |
| karamja_jungle | 0.02 | 2.50 | 7.60 | 5.31 | 1.50 | 2.28 | 0.02 | 0.92 | 0.29 | 4.66 |
| karamja_volcano | 0.02 | 2.43 | 8.78 | 6.62 | 1.55 | 2.10 | 0.00 | 0.48 | 0.28 | 1.87 |
| kharidian_desert | 0.02 | 2.58 | 8.48 | 6.32 | 1.91 | 0.94 | 0.03 | 0.19 | 0.28 | 2.16 |
| kharidian_oasis | 0.02 | 2.44 | 7.30 | 4.90 | 1.92 | 1.21 | 0.04 | 0.37 | 0.28 | 2.22 |
| misthalin_plains | 0.02 | 2.29 | 8.90 | 6.30 | 1.91 | 1.48 | 0.03 | 0.43 | 0.33 | 4.13 |
| misthalin_woods | 0.02 | 2.50 | 7.67 | 5.20 | 1.47 | 1.78 | 0.06 | 0.95 | 0.33 | 2.15 |
| morytania_forest | 0.02 | 2.53 | 8.41 | 4.66 | 1.55 | 1.31 | 0.01 | 0.50 | 0.78 | 5.26 |
| morytania_swamp | 0.02 | 2.49 | 7.42 | 5.07 | 1.96 | 1.38 | 0.06 | 0.35 | 0.27 | 2.41 |
| tirannwn_forest | 0.03 | 2.75 | 9.09 | 6.58 | 1.64 | 3.15 | 0.04 | 1.08 | 0.28 | 2.41 |
| troll_country | 0.03 | 2.40 | 10.50 | 8.01 | 1.32 | 1.67 | 0.01 | 0.27 | 0.29 | 2.25 |
| varlamore_savannah | 0.03 | 2.62 | 9.10 | 8.12 | 1.94 | 1.35 | 0.04 | 0.51 | 0.30 | 2.30 |
| wild lands | 0.02 | 1.87 | 8.58 | 5.94 | 0.97 | 1.05 | 0.04 | 0.26 | 0.26 | 2.30 |
| wilderness | 0.02 | 2.35 | 8.17 | 4.94 | 1.42 | 2.37 | 0.00 | 0.37 | 0.75 | 4.44 |
| wilderness_volcanic | 0.03 | 2.45 | 8.18 | 6.07 | 1.77 | 3.40 | 0.00 | 0.41 | 0.23 | 2.14 |

### Average of each stage, ms for one chunk, finished or not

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

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.227 | 0.30 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.130 | 0.27 in fremennik_icelands |
| wildycraft:ore_gravel | 0.110 | 0.14 in tirannwn_forest |
| wildycraft:ore_coal | 0.080 | 0.10 in troll_country |
| wildycraft:grove_tirannwn | 0.079 | 1.82 in tirannwn_forest |
| wildycraft:troll_rock | 0.054 | 0.76 in fremennik_peaks |
| wildycraft:war_craters | 0.051 | 0.87 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.051 | 0.35 in fossil_valley |
| wildycraft:grove_kandarin | 0.044 | 0.84 in kandarin_woodlands |
| wildycraft:spring_water | 0.043 | 0.05 in troll_country |
| wildycraft:lava_crack | 0.043 | 0.49 in wilderness |
| wildycraft:grove_karamja_jungle | 0.041 | 0.66 in karamja_jungle |
| wildycraft:ore_iron | 0.041 | 0.04 in misthalin_plains |
| wildycraft:fossil_island | 0.036 | 0.44 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.033 | 0.21 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.032 | 0.73 in misthalin_woods |
| wildycraft:lava_river | 0.029 | 0.36 in wilderness_volcanic |
| wildycraft:warzone | 0.026 | 0.36 in wilderness |
| wildycraft:lake_water | 0.026 | 0.07 in misthalin_plains |
| wildycraft:grove_karamja_undergrowth | 0.024 | 0.39 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.19 in fremennik_peaks |
| wildycraft:crater_lava | 0.020 | 0.25 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.018 | 0.35 in gielinor_ocean |
| wildycraft:spring_lava | 0.017 | 0.02 in troll_country |
| wildycraft:ore_copper | 0.017 | 0.02 in misthalin_woods |
| wildycraft:grove_morytania_forest | 0.015 | 0.34 in morytania_forest |
| wildycraft:ore_redstone | 0.015 | 0.02 in tirannwn_forest |
| minecraft:patch_grass_plain | 0.015 | 0.16 in misthalin_plains |
| minecraft:patch_grass_savanna | 0.014 | 0.25 in varlamore_savannah |
| wildycraft:lake_lava | 0.014 | 0.03 in gielinor_beach |

## neoforge:1.21.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 86.5 (86.5 to 88.1) | 24.40 (22.88 to 24.91) | 30.1 (27.2 to 30.1) | 9.12 (9.09 to 9.21) | 80% | 110 | 15.8 |
| **Overworld** | 40.1 (39.9 to 40.4) | 76.63 (75.24 to 77.21) | 90.1 (88.3 to 90.4) | 17.95 (17.88 to 18.24) | 72% | 56 | 30.3 |
| Gielinor, 20 x 20 chunks | 164.1 (161.5 to 166.1) | 12.81 (12.51 to 13.51) | 15.3 (14.2 to 15.7) | 4.86 (4.82 to 4.87) | 79% | 206 | 9.5 |
| Overworld, 20 x 20 chunks | 84.5 (84.3 to 84.7) | 36.96 (35.78 to 37.74) | 39.7 (39.2 to 40.5) | 8.24 (8.15 to 8.31) | 70% | 121 | 16.0 |
| fossil_mushroom_forest | 88.0 (85.7 to 89.8) | 23.01 (21.26 to 23.11) | 28.3 (25.0 to 32.3) | 8.70 (8.58 to 9.08) | 77% | 115 | 15.5 |
| fossil_tar_swamp | 112.3 (108.3 to 113.7) | 20.71 (18.40 to 24.78) | 23.3 (21.9 to 26.7) | 6.82 (6.82 to 6.87) | 77% | 147 | 13.9 |
| fossil_valley | 87.3 (84.8 to 88.2) | 23.92 (21.81 to 25.48) | 28.4 (25.0 to 30.2) | 9.03 (8.99 to 9.07) | 79% | 111 | 15.5 |
| fremennik_icelands | 74.1 (72.2 to 74.7) | 23.72 (23.32 to 29.74) | 27.2 (26.9 to 32.5) | 11.13 (11.13 to 11.23) | 83% | 90 | 16.4 |
| fremennik_peaks | 72.6 (68.7 to 74.5) | 27.99 (25.28 to 28.27) | 33.9 (28.4 to 42.3) | 11.89 (11.82 to 12.88) | 88% | 84 | 19.1 |
| gielinor_beach | 103.9 (102.4 to 107.2) | 21.38 (18.45 to 22.24) | 24.5 (22.8 to 30.2) | 7.05 (6.94 to 7.07) | 73% | 142 | 13.7 |
| gielinor_ocean | 185.0 (179.8 to 192.2) | 17.66 (15.73 to 18.28) | 20.5 (18.1 to 20.8) | 3.17 (3.11 to 3.18) | 59% | 316 | 10.3 |
| gielinor_river | 107.9 (103.7 to 110.7) | 21.72 (20.14 to 22.68) | 23.1 (23.1 to 27.2) | 7.51 (7.44 to 7.53) | 81% | 133 | 13.7 |
| kandarin_woodlands | 82.5 (80.7 to 83.8) | 24.01 (23.57 to 24.80) | 28.8 (27.8 to 31.7) | 9.50 (9.48 to 9.90) | 79% | 105 | 15.6 |
| karamja_jungle | 90.0 (88.8 to 91.0) | 23.87 (23.63 to 24.54) | 27.3 (26.7 to 27.8) | 9.06 (9.05 to 9.35) | 82% | 110 | 15.9 |
| karamja_volcano | 77.8 (74.7 to 78.5) | 26.87 (24.85 to 31.76) | 31.9 (30.6 to 35.8) | 10.56 (10.37 to 10.69) | 81% | 95 | 19.1 |
| kharidian_desert | 86.6 (84.9 to 89.1) | 23.43 (22.33 to 24.25) | 26.9 (26.2 to 30.9) | 9.25 (9.20 to 9.33) | 80% | 108 | 15.7 |
| kharidian_oasis | 97.4 (95.1 to 97.4) | 22.44 (21.02 to 22.89) | 25.6 (24.4 to 29.1) | 8.27 (8.09 to 8.36) | 81% | 121 | 14.4 |
| misthalin_plains | 78.6 (75.4 to 79.3) | 26.26 (24.40 to 31.06) | 32.8 (29.5 to 41.6) | 9.80 (9.63 to 10.00) | 76% | 102 | 17.2 |
| misthalin_woods | 91.0 (87.2 to 93.6) | 22.25 (21.63 to 24.57) | 28.1 (25.6 to 28.3) | 8.51 (8.39 to 8.65) | 78% | 117 | 15.2 |
| morytania_forest | 104.9 (97.4 to 110.7) | 22.72 (19.94 to 22.86) | 24.2 (22.5 to 37.7) | 7.76 (7.72 to 8.51) | 83% | 129 | 14.5 |
| morytania_swamp | 91.2 (90.5 to 91.3) | 23.30 (21.91 to 24.18) | 26.2 (25.5 to 27.5) | 8.56 (8.54 to 8.66) | 78% | 117 | 14.6 |
| tirannwn_forest | 65.6 (64.6 to 66.2) | 26.88 (26.43 to 28.01) | 38.9 (34.2 to 39.8) | 11.47 (11.47 to 11.91) | 76% | 87 | 18.4 |
| troll_country | 74.9 (74.9 to 79.3) | 27.54 (27.06 to 34.35) | 31.1 (29.2 to 41.2) | 10.92 (10.83 to 11.17) | 84% | 92 | 20.1 |
| varlamore_savannah | 70.3 (70.0 to 72.0) | 26.08 (25.07 to 29.20) | 30.5 (29.8 to 35.3) | 11.55 (11.43 to 11.59) | 81% | 87 | 16.7 |
| wild lands | 100.3 (98.0 to 102.4) | 21.42 (19.41 to 22.48) | 25.3 (22.7 to 27.3) | 8.03 (7.93 to 8.25) | 81% | 124 | 14.7 |
| wilderness | 89.3 (83.4 to 91.8) | 24.12 (23.09 to 25.82) | 32.8 (31.1 to 37.3) | 9.09 (8.97 to 9.16) | 81% | 110 | 14.7 |
| wilderness_volcanic | 71.3 (68.0 to 72.2) | 26.48 (25.91 to 32.57) | 30.9 (30.5 to 37.3) | 11.62 (11.48 to 11.63) | 83% | 86 | 17.4 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 2.64 | 10.33 | 5.58 | 1.78 | 1.70 | 0.02 | 0.57 | 1.63 | 0.00 |
| **Overworld** | 4.16 | 9.61 | 45.72 | 8.37 | 1.11 | 4.28 | 0.02 | 0.89 | 1.78 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 1.25 | 5.82 | 2.96 | 0.84 | 1.02 | 0.02 | 0.41 | 0.48 | 0.00 |
| Overworld, 20 x 20 chunks | 0.74 | 4.19 | 23.01 | 4.57 | 0.66 | 2.22 | 0.00 | 0.89 | 0.63 | 0.00 |
| fossil_mushroom_forest | 0.03 | 2.56 | 9.05 | 5.11 | 1.84 | 1.63 | 0.01 | 0.74 | 1.62 | 0.00 |
| fossil_tar_swamp | 0.03 | 2.58 | 9.33 | 4.42 | 1.40 | 0.97 | 0.02 | 0.45 | 1.62 | 0.00 |
| fossil_valley | 0.03 | 2.39 | 9.66 | 5.21 | 2.29 | 1.47 | 0.01 | 0.72 | 1.52 | 0.00 |
| fremennik_icelands | 0.03 | 2.57 | 8.20 | 7.00 | 2.70 | 1.41 | 0.02 | 0.38 | 1.56 | 0.00 |
| fremennik_peaks | 0.03 | 2.59 | 10.96 | 7.58 | 2.35 | 1.94 | 0.02 | 0.39 | 1.49 | 0.00 |
| gielinor_beach | 0.03 | 2.54 | 9.60 | 4.41 | 1.33 | 1.23 | 0.02 | 0.47 | 1.55 | 0.00 |
| gielinor_ocean | 0.03 | 2.47 | 9.31 | 1.14 | 0.84 | 1.13 | 0.00 | 0.83 | 1.52 | 0.00 |
| gielinor_river | 0.03 | 2.62 | 9.48 | 4.19 | 1.99 | 1.26 | 0.02 | 0.60 | 1.41 | 0.00 |
| kandarin_woodlands | 0.03 | 2.53 | 9.57 | 5.57 | 2.03 | 1.84 | 0.03 | 0.82 | 1.57 | 0.00 |
| karamja_jungle | 0.03 | 2.59 | 9.50 | 5.17 | 1.58 | 2.28 | 0.02 | 0.98 | 1.50 | 0.00 |
| karamja_volcano | 0.03 | 2.73 | 11.74 | 6.70 | 1.64 | 2.18 | 0.00 | 0.55 | 1.52 | 0.00 |
| kharidian_desert | 0.03 | 2.75 | 9.59 | 6.20 | 2.00 | 0.99 | 0.03 | 0.22 | 1.53 | 0.00 |
| kharidian_oasis | 0.03 | 2.55 | 9.67 | 4.91 | 2.00 | 1.22 | 0.04 | 0.42 | 1.53 | 0.00 |
| misthalin_plains | 0.03 | 2.61 | 11.94 | 6.25 | 2.00 | 1.45 | 0.04 | 0.44 | 1.63 | 0.00 |
| misthalin_woods | 0.03 | 2.50 | 8.74 | 5.11 | 1.50 | 1.76 | 0.04 | 0.86 | 1.85 | 0.00 |
| morytania_forest | 0.03 | 2.68 | 9.65 | 4.68 | 1.68 | 1.35 | 0.02 | 0.50 | 1.59 | 0.00 |
| morytania_swamp | 0.03 | 2.76 | 9.57 | 5.10 | 2.04 | 1.37 | 0.05 | 0.43 | 1.81 | 0.00 |
| tirannwn_forest | 0.03 | 2.81 | 9.86 | 6.43 | 1.73 | 3.25 | 0.04 | 1.28 | 1.56 | 0.00 |
| troll_country | 0.03 | 2.73 | 12.26 | 7.80 | 1.43 | 1.66 | 0.01 | 0.29 | 1.54 | 0.00 |
| varlamore_savannah | 0.03 | 2.76 | 9.67 | 8.08 | 2.03 | 1.37 | 0.04 | 0.58 | 1.66 | 0.00 |
| wild lands | 0.03 | 1.85 | 9.82 | 5.92 | 0.98 | 1.06 | 0.04 | 0.28 | 1.53 | 0.00 |
| wilderness | 0.03 | 2.53 | 9.55 | 4.97 | 1.53 | 2.53 | 0.00 | 0.37 | 1.56 | 0.00 |
| wilderness_volcanic | 0.03 | 2.54 | 10.09 | 5.98 | 1.89 | 3.66 | 0.00 | 0.47 | 1.51 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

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

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.224 | 0.30 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.132 | 0.26 in fremennik_icelands |
| wildycraft:ore_gravel | 0.108 | 0.14 in tirannwn_forest |
| wildycraft:ore_coal | 0.080 | 0.09 in fremennik_peaks |
| wildycraft:grove_tirannwn | 0.080 | 1.84 in tirannwn_forest |
| wildycraft:war_craters | 0.057 | 0.95 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.057 | 0.38 in fossil_valley |
| wildycraft:troll_rock | 0.054 | 0.76 in fremennik_peaks |
| wildycraft:lava_crack | 0.045 | 0.53 in wilderness |
| wildycraft:grove_kandarin | 0.044 | 0.85 in kandarin_woodlands |
| wildycraft:spring_water | 0.044 | 0.05 in troll_country |
| wildycraft:grove_karamja_jungle | 0.042 | 0.66 in karamja_jungle |
| wildycraft:ore_iron | 0.040 | 0.04 in morytania_forest |
| wildycraft:fossil_island | 0.037 | 0.47 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.034 | 0.22 in wilderness_volcanic |
| wildycraft:lava_river | 0.033 | 0.40 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.032 | 0.74 in misthalin_woods |
| wildycraft:lake_water | 0.029 | 0.07 in fremennik_icelands |
| wildycraft:warzone | 0.027 | 0.38 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.025 | 0.39 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.19 in fremennik_peaks |
| wildycraft:crater_lava | 0.023 | 0.28 in wilderness_volcanic |
| wildycraft:spring_lava | 0.018 | 0.02 in troll_country |
| minecraft:seagrass_normal | 0.017 | 0.34 in gielinor_ocean |
| wildycraft:ore_copper | 0.017 | 0.02 in karamja_jungle |
| wildycraft:lake_lava | 0.016 | 0.04 in gielinor_beach |
| wildycraft:grove_morytania_forest | 0.015 | 0.35 in morytania_forest |
| wildycraft:ore_redstone | 0.015 | 0.02 in morytania_forest |
| minecraft:patch_grass_savanna | 0.015 | 0.27 in varlamore_savannah |
| minecraft:patch_grass_plain | 0.015 | 0.16 in misthalin_plains |

## forge:1.20.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 78.1 (77.0 to 78.1) | 24.97 (24.85 to 25.19) | 33.4 (33.1 to 33.4) | 9.95 (9.92 to 10.20) | 78% | 101 | 17.4 |
| **Overworld** | 43.9 (43.2 to 43.9) | 68.92 (68.43 to 72.18) | 83.2 (82.1 to 85.7) | 17.21 (17.16 to 17.65) | 76% | 58 | 30.1 |
| Gielinor, 20 x 20 chunks | 140.8 (140.6 to 142.6) | 14.94 (13.33 to 16.55) | 20.0 (19.1 to 20.9) | 5.46 (5.29 to 5.61) | 77% | 183 | 10.6 |
| Overworld, 20 x 20 chunks | 85.5 (84.7 to 87.3) | 39.49 (39.42 to 40.44) | 46.0 (44.3 to 46.8) | 8.54 (8.47 to 8.72) | 75% | 117 | 16.9 |
| fossil_mushroom_forest | 79.7 (79.0 to 81.4) | 24.12 (22.45 to 27.91) | 34.7 (32.2 to 35.0) | 9.53 (9.21 to 9.87) | 75% | 105 | 17.0 |
| fossil_tar_swamp | 99.7 (98.6 to 101.1) | 20.96 (20.92 to 21.51) | 27.5 (26.7 to 27.8) | 7.35 (7.21 to 7.47) | 73% | 136 | 15.4 |
| fossil_valley | 78.7 (76.7 to 79.0) | 23.86 (23.53 to 24.92) | 33.1 (30.6 to 34.1) | 9.94 (9.73 to 9.94) | 78% | 101 | 17.0 |
| fremennik_icelands | 66.8 (64.8 to 67.7) | 26.64 (24.96 to 27.64) | 33.8 (30.9 to 34.5) | 12.11 (12.00 to 12.55) | 81% | 83 | 18.2 |
| fremennik_peaks | 62.1 (61.5 to 63.2) | 29.44 (28.96 to 32.00) | 39.4 (37.0 to 41.9) | 13.46 (13.16 to 13.82) | 84% | 74 | 20.8 |
| gielinor_beach | 96.4 (94.8 to 97.0) | 20.95 (20.92 to 21.20) | 26.9 (26.4 to 27.2) | 7.52 (7.38 to 7.61) | 71% | 133 | 15.4 |
| gielinor_ocean | 164.1 (162.4 to 166.2) | 17.56 (17.05 to 21.70) | 24.5 (23.8 to 25.5) | 3.11 (3.03 to 3.17) | 52% | 322 | 11.9 |
| gielinor_river | 95.1 (93.8 to 97.9) | 22.26 (21.62 to 22.45) | 26.7 (26.2 to 27.0) | 7.99 (7.90 to 8.21) | 77% | 125 | 15.4 |
| kandarin_woodlands | 76.6 (74.9 to 77.7) | 25.51 (25.22 to 25.84) | 33.0 (32.2 to 33.8) | 10.43 (10.30 to 10.57) | 80% | 96 | 17.5 |
| karamja_jungle | 79.1 (78.7 to 80.4) | 23.85 (22.98 to 25.09) | 30.2 (29.8 to 32.2) | 9.89 (9.75 to 10.06) | 78% | 101 | 17.6 |
| karamja_volcano | 67.7 (64.8 to 69.3) | 27.40 (27.31 to 27.74) | 35.8 (35.0 to 41.9) | 12.06 (11.64 to 12.16) | 81% | 83 | 20.9 |
| kharidian_desert | 74.2 (73.6 to 76.2) | 27.11 (24.74 to 28.34) | 34.5 (32.7 to 34.5) | 10.45 (10.23 to 10.50) | 77% | 96 | 17.5 |
| kharidian_oasis | 86.5 (85.0 to 86.8) | 23.81 (23.14 to 26.08) | 31.6 (28.8 to 32.0) | 8.80 (8.79 to 9.20) | 76% | 114 | 16.1 |
| misthalin_plains | 71.7 (68.1 to 72.3) | 26.56 (26.47 to 27.00) | 35.6 (33.1 to 41.6) | 10.71 (10.69 to 11.23) | 77% | 93 | 19.1 |
| misthalin_woods | 80.9 (80.7 to 81.4) | 24.98 (23.99 to 26.28) | 34.1 (31.9 to 39.4) | 9.57 (9.33 to 9.69) | 77% | 104 | 17.2 |
| morytania_forest | 92.6 (88.4 to 93.0) | 21.84 (21.73 to 24.61) | 27.3 (26.9 to 31.1) | 8.26 (8.17 to 8.46) | 76% | 121 | 16.2 |
| morytania_swamp | 81.2 (81.2 to 81.7) | 22.96 (22.81 to 26.40) | 33.9 (31.9 to 34.5) | 9.54 (9.34 to 9.63) | 78% | 105 | 16.1 |
| tirannwn_forest | 60.4 (60.3 to 61.5) | 29.29 (29.18 to 29.75) | 42.8 (40.6 to 43.6) | 13.12 (12.71 to 13.37) | 79% | 76 | 20.0 |
| troll_country | 64.3 (63.6 to 64.3) | 29.69 (29.37 to 29.86) | 37.5 (36.2 to 44.2) | 12.74 (12.46 to 12.80) | 81% | 78 | 21.6 |
| varlamore_savannah | 64.1 (63.3 to 64.8) | 27.18 (25.83 to 27.52) | 35.5 (33.6 to 35.9) | 12.49 (12.46 to 12.78) | 81% | 80 | 18.2 |
| wild lands | 87.7 (87.3 to 87.7) | 21.90 (21.13 to 24.41) | 29.5 (29.5 to 30.0) | 8.85 (8.78 to 8.85) | 77% | 113 | 16.4 |
| wilderness | 80.4 (76.3 to 81.9) | 23.30 (23.27 to 23.74) | 39.5 (35.0 to 39.8) | 9.73 (9.47 to 9.85) | 78% | 103 | 16.2 |
| wilderness_volcanic | 64.6 (62.6 to 65.1) | 27.31 (27.27 to 29.97) | 36.7 (36.1 to 39.8) | 12.57 (12.42 to 13.31) | 81% | 80 | 18.9 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 2.60 | 10.06 | 6.35 | 1.78 | 1.73 | 0.09 | 0.66 | 1.68 | 0.00 |
| **Overworld** | 2.77 | 9.49 | 39.60 | 9.49 | 1.14 | 3.78 | 0.04 | 1.04 | 1.80 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 1.33 | 6.92 | 3.32 | 0.83 | 1.04 | 0.09 | 0.50 | 0.50 | 0.00 |
| Overworld, 20 x 20 chunks | 0.46 | 4.11 | 25.33 | 5.28 | 0.68 | 2.05 | 0.01 | 1.12 | 0.57 | 0.00 |
| fossil_mushroom_forest | 0.04 | 2.68 | 9.06 | 5.87 | 1.82 | 1.63 | 0.10 | 0.83 | 1.65 | 0.00 |
| fossil_tar_swamp | 0.03 | 2.62 | 9.07 | 4.87 | 1.37 | 0.96 | 0.09 | 0.56 | 1.59 | 0.00 |
| fossil_valley | 0.03 | 2.60 | 8.94 | 6.03 | 2.26 | 1.49 | 0.10 | 0.84 | 1.55 | 0.00 |
| fremennik_icelands | 0.03 | 2.64 | 9.26 | 7.90 | 2.70 | 1.43 | 0.09 | 0.47 | 1.70 | 0.00 |
| fremennik_peaks | 0.03 | 2.63 | 11.13 | 9.16 | 2.29 | 1.89 | 0.10 | 0.39 | 1.66 | 0.00 |
| gielinor_beach | 0.03 | 2.48 | 9.06 | 4.93 | 1.29 | 1.20 | 0.08 | 0.49 | 1.51 | 0.00 |
| gielinor_ocean | 0.03 | 2.41 | 9.74 | 1.17 | 0.81 | 1.05 | 0.03 | 0.90 | 1.49 | 0.00 |
| gielinor_river | 0.03 | 2.55 | 9.30 | 4.69 | 1.94 | 1.28 | 0.09 | 0.71 | 1.56 | 0.00 |
| kandarin_woodlands | 0.04 | 2.60 | 9.78 | 6.32 | 2.01 | 1.92 | 0.11 | 1.02 | 1.66 | 0.00 |
| karamja_jungle | 0.03 | 2.54 | 8.66 | 5.85 | 1.54 | 2.33 | 0.09 | 1.07 | 1.52 | 0.00 |
| karamja_volcano | 0.04 | 2.63 | 10.59 | 7.90 | 1.60 | 2.24 | 0.07 | 0.60 | 1.53 | 0.00 |
| kharidian_desert | 0.04 | 2.79 | 10.24 | 7.27 | 1.98 | 1.04 | 0.12 | 0.24 | 1.60 | 0.00 |
| kharidian_oasis | 0.03 | 2.71 | 9.74 | 5.44 | 1.97 | 1.24 | 0.13 | 0.61 | 1.56 | 0.00 |
| misthalin_plains | 0.03 | 2.49 | 11.09 | 7.16 | 1.95 | 1.51 | 0.09 | 0.51 | 1.84 | 0.00 |
| misthalin_woods | 0.04 | 2.62 | 9.44 | 5.80 | 1.69 | 1.80 | 0.11 | 1.15 | 1.82 | 0.00 |
| morytania_forest | 0.03 | 2.57 | 8.99 | 5.21 | 1.62 | 1.31 | 0.08 | 0.59 | 1.64 | 0.00 |
| morytania_swamp | 0.03 | 2.61 | 8.94 | 5.94 | 2.07 | 1.40 | 0.12 | 0.52 | 1.53 | 0.00 |
| tirannwn_forest | 0.04 | 2.78 | 10.44 | 7.84 | 1.73 | 3.40 | 0.12 | 1.54 | 1.63 | 0.00 |
| troll_country | 0.04 | 2.64 | 12.55 | 9.59 | 1.41 | 1.62 | 0.06 | 0.29 | 1.43 | 0.00 |
| varlamore_savannah | 0.04 | 2.71 | 9.58 | 8.91 | 2.02 | 1.43 | 0.11 | 0.64 | 1.58 | 0.00 |
| wild lands | 0.03 | 1.68 | 9.17 | 6.59 | 1.00 | 1.11 | 0.06 | 0.34 | 1.55 | 0.00 |
| wilderness | 0.04 | 2.56 | 9.41 | 5.45 | 1.55 | 2.46 | 0.07 | 0.41 | 1.42 | 0.00 |
| wilderness_volcanic | 0.04 | 2.63 | 10.22 | 7.00 | 1.87 | 3.63 | 0.06 | 0.56 | 1.65 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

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

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.224 | 0.31 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.139 | 0.27 in fremennik_icelands |
| wildycraft:ore_gravel | 0.106 | 0.15 in karamja_volcano |
| wildycraft:grove_tirannwn | 0.083 | 1.91 in tirannwn_forest |
| wildycraft:ore_coal | 0.077 | 0.10 in troll_country |
| minecraft:patch_grass_jungle | 0.060 | 0.39 in fossil_valley |
| wildycraft:war_craters | 0.056 | 0.96 in wilderness_volcanic |
| wildycraft:troll_rock | 0.050 | 0.72 in fremennik_peaks |
| wildycraft:grove_kandarin | 0.047 | 0.90 in kandarin_woodlands |
| wildycraft:lava_crack | 0.045 | 0.54 in wilderness |
| wildycraft:grove_karamja_jungle | 0.043 | 0.67 in karamja_jungle |
| wildycraft:ore_iron | 0.041 | 0.04 in troll_country |
| wildycraft:spring_water | 0.041 | 0.05 in troll_country |
| wildycraft:fossil_island | 0.039 | 0.48 in fossil_mushroom_forest |
| wildycraft:trees_misthalin_woods | 0.034 | 0.78 in misthalin_woods |
| wildycraft:lava_river | 0.032 | 0.39 in wilderness_volcanic |
| wildycraft:lake_water | 0.030 | 0.07 in fremennik_icelands |
| wildycraft:ore_emerald | 0.030 | 0.18 in wilderness_volcanic |
| wildycraft:warzone | 0.026 | 0.37 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.026 | 0.41 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.18 in fremennik_peaks |
| wildycraft:crater_lava | 0.023 | 0.27 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.017 | 0.33 in gielinor_ocean |
| minecraft:patch_grass_plain | 0.016 | 0.18 in misthalin_plains |
| wildycraft:lake_lava | 0.016 | 0.04 in gielinor_beach |
| wildycraft:spring_lava | 0.016 | 0.02 in troll_country |
| minecraft:patch_grass_savanna | 0.016 | 0.29 in varlamore_savannah |
| wildycraft:ore_copper | 0.016 | 0.02 in troll_country |
| minecraft:patch_grass_normal | 0.015 | 0.12 in morytania_forest |
| wildycraft:ore_redstone | 0.015 | 0.02 in troll_country |
