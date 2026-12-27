# Before any optimisation (e8993d4e, 2026-12-26)

Seed 42 on a virtual machine with 12 CPUs and a heap of 6 GB. Compare only with numbers from the same machine.
The tables were made anew from the same measurements when the work of the chunks around an area was added.

## neoforge:26.1.2, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 78.4 (78.3 to 79.1) | 40.29 (39.83 to 40.30) | 46.0 (45.4 to 46.8) | 9.06 (9.00 to 9.11) | 71% | 110 | 26.3 |
| **Overworld** | 43.8 (43.3 to 44.2) | 58.47 (55.16 to 60.92) | 71.1 (67.1 to 74.3) | 17.92 (17.77 to 17.95) | 78% | 56 | 24.1 |
| Gielinor, 20 x 20 chunks | 153.7 (152.7 to 154.0) | 21.24 (21.20 to 21.57) | 23.9 (23.8 to 24.3) | 4.85 (4.82 to 4.87) | 74% | 206 | 14.7 |
| Overworld, 20 x 20 chunks | 93.8 (92.5 to 94.0) | 28.97 (26.76 to 30.08) | 31.9 (31.8 to 33.5) | 8.04 (7.88 to 8.16) | 74% | 124 | 10.7 |
| fossil_mushroom_forest | 78.4 (74.0 to 80.9) | 42.21 (35.65 to 44.47) | 45.8 (42.3 to 56.7) | 8.53 (8.53 to 8.56) | 67% | 117 | 25.8 |
| fossil_tar_swamp | 95.8 (94.5 to 97.9) | 38.33 (37.50 to 39.09) | 43.8 (40.9 to 45.3) | 6.82 (6.67 to 7.07) | 67% | 147 | 24.5 |
| fossil_valley | 78.4 (77.0 to 79.6) | 39.96 (39.84 to 42.65) | 46.6 (43.0 to 48.0) | 8.95 (8.86 to 8.96) | 70% | 112 | 25.8 |
| fremennik_icelands | 68.3 (65.3 to 69.0) | 42.82 (40.35 to 48.23) | 45.5 (44.7 to 53.0) | 11.01 (10.92 to 11.03) | 75% | 91 | 27.1 |
| fremennik_peaks | 66.5 (65.5 to 67.4) | 44.75 (42.11 to 45.05) | 49.7 (48.9 to 53.3) | 11.88 (11.85 to 12.15) | 80% | 84 | 30.1 |
| gielinor_beach | 94.7 (93.6 to 96.5) | 35.95 (31.41 to 36.80) | 40.0 (36.2 to 40.9) | 6.88 (6.83 to 6.90) | 65% | 145 | 24.4 |
| gielinor_ocean | 145.5 (139.1 to 151.3) | 31.06 (28.41 to 34.46) | 35.6 (33.4 to 39.1) | 3.55 (3.52 to 3.55) | 51% | 282 | 21.1 |
| gielinor_river | 95.2 (94.3 to 98.5) | 36.30 (35.66 to 38.64) | 41.9 (39.2 to 42.3) | 7.45 (7.34 to 7.77) | 73% | 134 | 24.3 |
| kandarin_woodlands | 73.2 (72.8 to 76.1) | 39.90 (39.85 to 42.01) | 47.0 (44.8 to 49.7) | 9.50 (9.40 to 9.83) | 72% | 105 | 26.1 |
| karamja_jungle | 80.4 (78.9 to 81.6) | 39.09 (38.13 to 42.46) | 45.9 (42.8 to 45.9) | 9.14 (8.96 to 9.39) | 74% | 109 | 26.2 |
| karamja_volcano | 72.1 (70.6 to 73.6) | 44.25 (42.25 to 46.74) | 50.6 (44.4 to 50.9) | 10.31 (10.25 to 10.39) | 74% | 97 | 29.6 |
| kharidian_desert | 76.9 (75.7 to 81.8) | 39.93 (38.70 to 41.69) | 45.9 (40.8 to 48.8) | 9.12 (9.09 to 9.23) | 70% | 110 | 26.5 |
| kharidian_oasis | 85.6 (83.3 to 87.8) | 34.73 (34.66 to 41.48) | 42.8 (38.8 to 46.1) | 8.07 (8.05 to 8.47) | 71% | 124 | 25.0 |
| misthalin_plains | 71.7 (68.7 to 72.4) | 41.96 (41.26 to 43.68) | 49.5 (49.1 to 56.9) | 9.64 (9.57 to 9.91) | 69% | 104 | 28.2 |
| misthalin_woods | 78.5 (77.6 to 82.4) | 43.86 (35.49 to 44.78) | 51.7 (42.2 to 53.3) | 8.47 (8.47 to 8.73) | 69% | 118 | 25.8 |
| morytania_forest | 95.2 (95.0 to 98.2) | 36.35 (34.77 to 39.61) | 40.5 (38.1 to 42.3) | 7.50 (7.43 to 7.55) | 72% | 133 | 25.0 |
| morytania_swamp | 81.3 (80.4 to 82.6) | 39.28 (35.72 to 40.32) | 44.8 (41.2 to 45.2) | 8.46 (8.44 to 8.54) | 69% | 118 | 25.1 |
| tirannwn_forest | 60.8 (60.4 to 60.9) | 42.07 (40.46 to 44.21) | 52.7 (51.6 to 57.8) | 11.79 (11.36 to 11.89) | 72% | 85 | 29.0 |
| troll_country | 70.6 (67.8 to 70.7) | 44.94 (42.08 to 45.87) | 48.0 (46.1 to 48.9) | 11.02 (11.00 to 11.03) | 78% | 91 | 31.1 |
| varlamore_savannah | 65.3 (65.1 to 66.6) | 40.17 (39.80 to 43.79) | 48.3 (47.8 to 49.2) | 11.64 (11.46 to 11.82) | 77% | 86 | 26.9 |
| wild lands | 85.9 (82.7 to 87.4) | 40.30 (39.51 to 46.42) | 43.3 (42.7 to 52.0) | 8.00 (7.93 to 8.12) | 69% | 125 | 25.3 |
| wilderness | 84.0 (79.6 to 84.9) | 37.90 (37.81 to 39.21) | 48.6 (47.5 to 49.4) | 8.81 (8.80 to 8.91) | 74% | 114 | 25.2 |
| wilderness_volcanic | 65.2 (64.6 to 66.3) | 44.50 (39.10 to 46.88) | 49.8 (46.7 to 52.2) | 11.26 (11.26 to 11.42) | 73% | 89 | 28.0 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 20.65 | 7.55 | 5.66 | 1.68 | 1.68 | 0.02 | 0.52 | 0.33 | 1.98 |
| **Overworld** | 4.55 | 10.92 | 26.96 | 8.30 | 0.86 | 4.14 | 0.03 | 0.75 | 0.40 | 2.85 |
| Gielinor, 20 x 20 chunks | 0.02 | 10.10 | 5.04 | 2.99 | 0.80 | 1.01 | 0.03 | 0.42 | 0.09 | 0.53 |
| Overworld, 20 x 20 chunks | 0.58 | 4.82 | 15.21 | 4.68 | 0.51 | 2.21 | 0.00 | 0.80 | 0.11 | 0.70 |
| fossil_mushroom_forest | 0.03 | 24.56 | 6.82 | 5.19 | 1.75 | 1.55 | 0.02 | 0.62 | 0.29 | 1.87 |
| fossil_tar_swamp | 0.03 | 20.87 | 6.77 | 4.39 | 1.30 | 0.95 | 0.02 | 0.38 | 0.29 | 2.06 |
| fossil_valley | 0.03 | 21.20 | 7.12 | 5.26 | 2.18 | 1.43 | 0.01 | 0.58 | 0.27 | 1.93 |
| fremennik_icelands | 0.03 | 20.11 | 7.37 | 6.93 | 2.62 | 1.39 | 0.02 | 0.35 | 0.29 | 1.98 |
| fremennik_peaks | 0.03 | 19.37 | 9.04 | 7.60 | 2.25 | 1.95 | 0.03 | 0.35 | 0.29 | 1.86 |
| gielinor_beach | 0.02 | 18.49 | 6.88 | 4.40 | 1.23 | 1.21 | 0.02 | 0.37 | 0.26 | 1.93 |
| gielinor_ocean | 0.03 | 18.00 | 7.41 | 1.57 | 0.79 | 1.16 | 0.00 | 0.84 | 0.27 | 1.63 |
| gielinor_river | 0.02 | 19.30 | 7.48 | 4.26 | 1.90 | 1.24 | 0.02 | 0.62 | 0.27 | 1.74 |
| kandarin_woodlands | 0.03 | 20.20 | 7.01 | 5.65 | 1.94 | 1.82 | 0.04 | 0.71 | 0.28 | 1.81 |
| karamja_jungle | 0.03 | 19.76 | 7.23 | 5.23 | 1.51 | 2.22 | 0.02 | 0.88 | 0.28 | 1.74 |
| karamja_volcano | 0.03 | 22.20 | 8.62 | 6.61 | 1.54 | 2.10 | 0.00 | 0.51 | 0.29 | 1.75 |
| kharidian_desert | 0.02 | 21.57 | 7.20 | 6.25 | 1.90 | 0.95 | 0.03 | 0.20 | 0.30 | 1.62 |
| kharidian_oasis | 0.02 | 17.22 | 6.88 | 4.90 | 1.91 | 1.21 | 0.04 | 0.45 | 0.29 | 1.71 |
| misthalin_plains | 0.02 | 21.55 | 8.20 | 6.21 | 1.89 | 1.47 | 0.03 | 0.41 | 0.30 | 1.89 |
| misthalin_woods | 0.03 | 24.46 | 7.49 | 5.19 | 1.47 | 1.78 | 0.06 | 0.84 | 0.32 | 2.00 |
| morytania_forest | 0.03 | 19.59 | 7.14 | 4.62 | 1.54 | 1.30 | 0.02 | 0.49 | 0.28 | 1.62 |
| morytania_swamp | 0.02 | 20.51 | 6.80 | 5.05 | 1.99 | 1.37 | 0.06 | 0.39 | 0.27 | 1.98 |
| tirannwn_forest | 0.03 | 19.49 | 7.56 | 6.87 | 1.63 | 3.18 | 0.04 | 1.01 | 0.27 | 1.75 |
| troll_country | 0.03 | 20.12 | 9.52 | 7.96 | 1.36 | 1.68 | 0.01 | 0.26 | 0.32 | 1.69 |
| varlamore_savannah | 0.03 | 19.16 | 7.24 | 8.26 | 1.93 | 1.36 | 0.04 | 0.49 | 0.28 | 1.56 |
| wild lands | 0.03 | 22.19 | 7.08 | 5.91 | 0.97 | 1.05 | 0.04 | 0.26 | 0.27 | 1.84 |
| wilderness | 0.03 | 18.71 | 7.62 | 4.96 | 1.42 | 2.40 | 0.00 | 0.37 | 0.29 | 2.01 |
| wilderness_volcanic | 0.03 | 19.97 | 7.54 | 6.02 | 1.78 | 3.43 | 0.00 | 0.42 | 0.24 | 1.36 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 6.74 | 3.36 | 2.51 | 0.75 | 1.07 | 0.02 | 0.25 | 0.02 | 0.14 |
| **Overworld** | 0.27 | 3.57 | 11.98 | 3.69 | 0.38 | 2.65 | 0.03 | 0.39 | 0.03 | 0.20 |
| Gielinor, 20 x 20 chunks | 0.00 | 5.98 | 3.50 | 2.08 | 0.56 | 0.83 | 0.03 | 0.34 | 0.02 | 0.12 |
| Overworld, 20 x 20 chunks | 0.09 | 2.85 | 10.56 | 3.25 | 0.36 | 1.82 | 0.00 | 0.68 | 0.03 | 0.16 |
| fossil_mushroom_forest | 0.00 | 8.02 | 3.03 | 2.31 | 0.78 | 0.99 | 0.02 | 0.27 | 0.02 | 0.13 |
| fossil_tar_swamp | 0.00 | 6.81 | 3.01 | 1.95 | 0.58 | 0.61 | 0.02 | 0.28 | 0.02 | 0.15 |
| fossil_valley | 0.00 | 6.92 | 3.16 | 2.34 | 0.97 | 0.92 | 0.01 | 0.28 | 0.02 | 0.14 |
| fremennik_icelands | 0.00 | 6.57 | 3.28 | 3.08 | 1.16 | 0.89 | 0.02 | 0.22 | 0.02 | 0.14 |
| fremennik_peaks | 0.00 | 6.32 | 4.02 | 3.38 | 1.00 | 1.25 | 0.03 | 0.24 | 0.02 | 0.13 |
| gielinor_beach | 0.00 | 6.04 | 3.06 | 1.95 | 0.54 | 0.77 | 0.02 | 0.22 | 0.02 | 0.14 |
| gielinor_ocean | 0.00 | 5.88 | 3.29 | 0.70 | 0.35 | 0.74 | 0.00 | 0.84 | 0.02 | 0.12 |
| gielinor_river | 0.00 | 6.30 | 3.32 | 1.89 | 0.85 | 0.79 | 0.02 | 0.42 | 0.02 | 0.12 |
| kandarin_woodlands | 0.00 | 6.60 | 3.12 | 2.51 | 0.86 | 1.17 | 0.04 | 0.23 | 0.02 | 0.13 |
| karamja_jungle | 0.00 | 6.45 | 3.21 | 2.33 | 0.67 | 1.42 | 0.02 | 0.29 | 0.02 | 0.12 |
| karamja_volcano | 0.00 | 7.25 | 3.83 | 2.94 | 0.68 | 1.34 | 0.00 | 0.24 | 0.02 | 0.12 |
| kharidian_desert | 0.00 | 7.04 | 3.20 | 2.78 | 0.84 | 0.61 | 0.03 | 0.16 | 0.02 | 0.12 |
| kharidian_oasis | 0.00 | 5.62 | 3.06 | 2.18 | 0.85 | 0.77 | 0.04 | 0.22 | 0.02 | 0.12 |
| misthalin_plains | 0.00 | 7.04 | 3.64 | 2.76 | 0.84 | 0.94 | 0.03 | 0.19 | 0.02 | 0.13 |
| misthalin_woods | 0.00 | 7.99 | 3.33 | 2.31 | 0.66 | 1.14 | 0.06 | 0.27 | 0.02 | 0.15 |
| morytania_forest | 0.00 | 6.40 | 3.17 | 2.05 | 0.69 | 0.83 | 0.02 | 0.21 | 0.02 | 0.12 |
| morytania_swamp | 0.00 | 6.70 | 3.02 | 2.24 | 0.88 | 0.88 | 0.06 | 0.14 | 0.02 | 0.14 |
| tirannwn_forest | 0.00 | 6.37 | 3.36 | 3.05 | 0.73 | 2.04 | 0.04 | 0.21 | 0.02 | 0.13 |
| troll_country | 0.00 | 6.57 | 4.23 | 3.54 | 0.60 | 1.07 | 0.01 | 0.16 | 0.02 | 0.12 |
| varlamore_savannah | 0.00 | 6.26 | 3.22 | 3.67 | 0.86 | 0.87 | 0.04 | 0.25 | 0.02 | 0.11 |
| wild lands | 0.00 | 7.24 | 3.15 | 2.63 | 0.43 | 0.67 | 0.04 | 0.19 | 0.02 | 0.14 |
| wilderness | 0.00 | 6.11 | 3.39 | 2.20 | 0.63 | 1.54 | 0.00 | 0.32 | 0.02 | 0.14 |
| wilderness_volcanic | 0.00 | 6.52 | 3.35 | 2.68 | 0.79 | 2.20 | 0.00 | 0.28 | 0.02 | 0.11 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.228 | 0.30 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.128 | 0.27 in fremennik_icelands |
| wildycraft:ore_gravel | 0.109 | 0.14 in tirannwn_forest |
| wildycraft:ore_coal | 0.080 | 0.10 in troll_country |
| wildycraft:grove_tirannwn | 0.077 | 1.77 in tirannwn_forest |
| wildycraft:war_craters | 0.056 | 0.92 in wilderness_volcanic |
| wildycraft:troll_rock | 0.054 | 0.76 in fremennik_peaks |
| minecraft:patch_grass_jungle | 0.052 | 0.36 in fossil_valley |
| wildycraft:grove_kandarin | 0.043 | 0.82 in kandarin_woodlands |
| wildycraft:spring_water | 0.043 | 0.05 in troll_country |
| wildycraft:lava_crack | 0.042 | 0.49 in wilderness |
| wildycraft:grove_karamja_jungle | 0.041 | 0.65 in karamja_jungle |
| wildycraft:ore_iron | 0.041 | 0.04 in fremennik_peaks |
| wildycraft:fossil_island | 0.035 | 0.43 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.033 | 0.21 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.032 | 0.73 in misthalin_woods |
| wildycraft:lava_river | 0.029 | 0.35 in wilderness_volcanic |
| wildycraft:warzone | 0.027 | 0.37 in wilderness |
| wildycraft:lake_water | 0.026 | 0.07 in misthalin_plains |
| wildycraft:grove_karamja_undergrowth | 0.024 | 0.38 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.19 in fremennik_peaks |
| wildycraft:crater_lava | 0.020 | 0.24 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.018 | 0.35 in gielinor_ocean |
| wildycraft:spring_lava | 0.017 | 0.02 in troll_country |
| wildycraft:ore_copper | 0.017 | 0.02 in misthalin_woods |
| wildycraft:ore_redstone | 0.015 | 0.02 in tirannwn_forest |
| minecraft:patch_grass_savanna | 0.015 | 0.26 in varlamore_savannah |
| minecraft:patch_grass_plain | 0.015 | 0.16 in misthalin_plains |
| wildycraft:grove_morytania_forest | 0.014 | 0.33 in morytania_forest |
| minecraft:patch_grass_normal | 0.014 | 0.11 in morytania_forest |

## neoforge:1.21.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 75.8 (75.7 to 76.9) | 40.94 (39.93 to 41.07) | 46.4 (45.7 to 46.8) | 9.25 (9.20 to 9.29) | 70% | 108 | 30.5 |
| **Overworld** | 39.8 (39.6 to 40.2) | 78.99 (75.06 to 80.29) | 92.9 (88.3 to 93.9) | 18.09 (17.93 to 18.25) | 72% | 55 | 30.3 |
| Gielinor, 20 x 20 chunks | 145.3 (142.0 to 145.5) | 21.44 (21.07 to 22.84) | 23.4 (23.0 to 26.8) | 4.88 (4.85 to 5.00) | 71% | 205 | 17.7 |
| Overworld, 20 x 20 chunks | 83.6 (83.3 to 84.1) | 36.59 (35.81 to 37.37) | 41.2 (39.8 to 41.8) | 8.39 (8.23 to 8.41) | 70% | 119 | 15.9 |
| fossil_mushroom_forest | 76.9 (75.8 to 77.2) | 40.22 (37.69 to 40.41) | 46.1 (45.8 to 47.2) | 8.72 (8.69 to 8.80) | 67% | 115 | 30.2 |
| fossil_tar_swamp | 92.8 (88.4 to 95.0) | 39.83 (38.99 to 45.52) | 48.8 (41.9 to 50.6) | 6.91 (6.76 to 6.99) | 64% | 145 | 28.6 |
| fossil_valley | 77.2 (75.2 to 78.4) | 38.46 (36.46 to 38.78) | 42.3 (41.7 to 44.8) | 9.11 (9.01 to 9.42) | 71% | 110 | 30.2 |
| fremennik_icelands | 66.0 (63.7 to 66.0) | 41.33 (39.76 to 45.60) | 46.1 (45.2 to 47.3) | 11.45 (11.35 to 11.57) | 75% | 87 | 31.1 |
| fremennik_peaks | 65.1 (62.8 to 65.4) | 42.13 (40.56 to 44.75) | 54.2 (47.2 to 58.1) | 12.37 (12.17 to 12.61) | 80% | 81 | 33.8 |
| gielinor_beach | 93.7 (92.0 to 94.1) | 34.50 (32.45 to 35.33) | 37.7 (35.8 to 38.8) | 7.02 (7.00 to 7.02) | 66% | 142 | 28.4 |
| gielinor_ocean | 156.5 (141.0 to 157.6) | 29.15 (27.32 to 29.79) | 31.6 (30.0 to 40.9) | 3.18 (3.11 to 3.75) | 50% | 315 | 25.0 |
| gielinor_river | 90.5 (89.5 to 93.8) | 37.80 (37.03 to 41.97) | 44.4 (39.2 to 48.8) | 7.68 (7.49 to 7.83) | 70% | 130 | 28.4 |
| kandarin_woodlands | 73.1 (70.4 to 74.3) | 38.21 (37.58 to 44.37) | 44.4 (43.9 to 47.5) | 9.74 (9.68 to 9.76) | 71% | 103 | 30.0 |
| karamja_jungle | 74.8 (73.8 to 80.0) | 46.21 (37.66 to 46.51) | 49.4 (40.8 to 51.9) | 9.26 (9.23 to 9.28) | 69% | 108 | 30.5 |
| karamja_volcano | 69.2 (67.0 to 72.6) | 41.77 (38.59 to 44.33) | 48.9 (42.7 to 49.5) | 10.73 (10.54 to 10.95) | 76% | 93 | 33.8 |
| kharidian_desert | 76.5 (73.1 to 80.2) | 39.66 (36.18 to 45.69) | 42.8 (39.2 to 52.5) | 9.29 (9.23 to 9.31) | 71% | 108 | 30.4 |
| kharidian_oasis | 84.8 (84.2 to 85.7) | 36.90 (35.11 to 37.56) | 42.3 (37.7 to 46.1) | 8.29 (8.22 to 8.34) | 70% | 121 | 29.1 |
| misthalin_plains | 67.2 (66.9 to 69.9) | 45.98 (43.09 to 50.01) | 56.6 (48.0 to 56.7) | 9.77 (9.72 to 10.21) | 68% | 102 | 31.9 |
| misthalin_woods | 77.5 (77.1 to 77.6) | 41.16 (37.10 to 41.66) | 45.6 (41.6 to 47.0) | 8.52 (8.51 to 8.81) | 66% | 117 | 29.9 |
| morytania_forest | 94.1 (89.3 to 95.5) | 36.53 (36.09 to 42.03) | 40.9 (38.6 to 45.6) | 7.69 (7.66 to 7.82) | 72% | 130 | 29.2 |
| morytania_swamp | 79.9 (77.4 to 80.7) | 39.06 (36.50 to 39.92) | 43.1 (41.9 to 44.8) | 8.61 (8.55 to 8.77) | 69% | 116 | 29.6 |
| tirannwn_forest | 59.0 (57.1 to 59.9) | 45.27 (42.14 to 47.84) | 53.9 (53.3 to 54.5) | 11.83 (11.71 to 11.84) | 70% | 85 | 33.0 |
| troll_country | 67.2 (62.3 to 71.6) | 50.50 (41.24 to 54.37) | 50.9 (43.6 to 59.1) | 11.14 (10.98 to 11.14) | 75% | 90 | 34.7 |
| varlamore_savannah | 64.8 (62.6 to 65.4) | 40.18 (40.17 to 40.94) | 46.6 (45.0 to 47.5) | 11.67 (11.62 to 11.99) | 76% | 86 | 31.3 |
| wild lands | 83.9 (78.7 to 85.1) | 40.84 (40.44 to 49.73) | 44.2 (43.0 to 52.5) | 8.05 (8.04 to 8.15) | 68% | 124 | 29.4 |
| wilderness | 77.7 (69.6 to 81.0) | 40.51 (39.63 to 45.81) | 47.5 (46.7 to 66.2) | 9.27 (9.21 to 9.68) | 72% | 108 | 29.4 |
| wilderness_volcanic | 62.4 (61.2 to 63.9) | 44.63 (41.48 to 47.76) | 53.1 (47.8 to 54.8) | 11.73 (11.70 to 11.79) | 73% | 85 | 32.2 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 20.66 | 8.49 | 5.69 | 1.79 | 1.75 | 0.02 | 0.58 | 1.63 | 0.00 |
| **Overworld** | 4.18 | 9.80 | 48.80 | 8.39 | 1.11 | 4.33 | 0.03 | 0.90 | 1.77 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 10.08 | 5.51 | 2.98 | 0.83 | 1.04 | 0.02 | 0.42 | 0.46 | 0.00 |
| Overworld, 20 x 20 chunks | 0.73 | 4.21 | 23.14 | 4.66 | 0.68 | 2.23 | 0.00 | 0.91 | 0.58 | 0.00 |
| fossil_mushroom_forest | 0.03 | 21.98 | 7.33 | 5.20 | 1.84 | 1.64 | 0.01 | 0.71 | 1.56 | 0.00 |
| fossil_tar_swamp | 0.03 | 22.47 | 9.08 | 4.47 | 1.38 | 0.98 | 0.03 | 0.46 | 1.59 | 0.00 |
| fossil_valley | 0.03 | 19.58 | 7.27 | 5.28 | 2.28 | 1.49 | 0.01 | 0.71 | 1.46 | 0.00 |
| fremennik_icelands | 0.03 | 19.68 | 8.30 | 7.11 | 2.75 | 1.46 | 0.02 | 0.40 | 1.57 | 0.00 |
| fremennik_peaks | 0.03 | 19.26 | 8.82 | 7.87 | 2.38 | 2.04 | 0.04 | 0.43 | 1.46 | 0.00 |
| gielinor_beach | 0.03 | 18.10 | 7.24 | 4.43 | 1.30 | 1.23 | 0.02 | 0.45 | 1.46 | 0.00 |
| gielinor_ocean | 0.03 | 15.49 | 7.67 | 1.19 | 0.83 | 1.13 | 0.00 | 0.86 | 1.46 | 0.00 |
| gielinor_river | 0.03 | 20.99 | 7.49 | 4.28 | 1.98 | 1.29 | 0.02 | 0.64 | 1.43 | 0.00 |
| kandarin_woodlands | 0.03 | 17.98 | 7.68 | 5.68 | 2.05 | 1.89 | 0.03 | 0.89 | 1.63 | 0.00 |
| karamja_jungle | 0.03 | 25.58 | 7.71 | 5.31 | 1.58 | 2.34 | 0.02 | 0.96 | 1.51 | 0.00 |
| karamja_volcano | 0.03 | 19.51 | 8.26 | 6.82 | 1.63 | 2.23 | 0.00 | 0.57 | 1.51 | 0.00 |
| kharidian_desert | 0.03 | 19.47 | 8.67 | 6.26 | 1.98 | 0.98 | 0.03 | 0.22 | 1.51 | 0.00 |
| kharidian_oasis | 0.04 | 19.30 | 7.48 | 4.91 | 2.00 | 1.27 | 0.05 | 0.51 | 1.51 | 0.00 |
| misthalin_plains | 0.03 | 24.39 | 9.40 | 6.24 | 1.99 | 1.48 | 0.03 | 0.39 | 1.63 | 0.00 |
| misthalin_woods | 0.03 | 18.64 | 7.62 | 5.19 | 1.50 | 1.79 | 0.04 | 0.94 | 1.53 | 0.00 |
| morytania_forest | 0.03 | 18.94 | 7.47 | 4.66 | 1.66 | 1.33 | 0.02 | 0.55 | 1.75 | 0.00 |
| morytania_swamp | 0.03 | 18.54 | 9.21 | 5.05 | 2.04 | 1.42 | 0.07 | 0.44 | 1.56 | 0.00 |
| tirannwn_forest | 0.03 | 19.64 | 8.46 | 6.55 | 1.74 | 3.39 | 0.04 | 1.28 | 1.52 | 0.00 |
| troll_country | 0.03 | 22.99 | 12.16 | 8.01 | 1.41 | 1.68 | 0.00 | 0.29 | 1.77 | 0.00 |
| varlamore_savannah | 0.03 | 18.14 | 7.93 | 8.12 | 2.04 | 1.45 | 0.04 | 0.57 | 1.54 | 0.00 |
| wild lands | 0.03 | 23.23 | 7.69 | 5.90 | 1.00 | 1.09 | 0.05 | 0.28 | 1.44 | 0.00 |
| wilderness | 0.05 | 21.62 | 7.81 | 4.96 | 1.55 | 2.71 | 0.00 | 0.40 | 1.50 | 0.00 |
| wilderness_volcanic | 0.03 | 21.82 | 8.78 | 6.02 | 1.89 | 3.78 | 0.00 | 0.47 | 1.45 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 6.75 | 3.77 | 2.53 | 0.79 | 1.12 | 0.02 | 0.27 | 0.11 | 0.00 |
| **Overworld** | 0.24 | 3.20 | 21.69 | 3.73 | 0.50 | 2.77 | 0.03 | 0.41 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.00 | 5.96 | 3.82 | 2.07 | 0.58 | 0.86 | 0.02 | 0.24 | 0.11 | 0.00 |
| Overworld, 20 x 20 chunks | 0.12 | 2.49 | 16.07 | 3.24 | 0.47 | 1.84 | 0.00 | 0.56 | 0.13 | 0.00 |
| fossil_mushroom_forest | 0.00 | 7.18 | 3.26 | 2.31 | 0.82 | 1.05 | 0.01 | 0.26 | 0.11 | 0.00 |
| fossil_tar_swamp | 0.00 | 7.34 | 4.03 | 1.99 | 0.61 | 0.63 | 0.03 | 0.29 | 0.11 | 0.00 |
| fossil_valley | 0.00 | 6.39 | 3.23 | 2.35 | 1.01 | 0.95 | 0.01 | 0.29 | 0.10 | 0.00 |
| fremennik_icelands | 0.00 | 6.42 | 3.69 | 3.16 | 1.22 | 0.94 | 0.02 | 0.22 | 0.11 | 0.00 |
| fremennik_peaks | 0.00 | 6.29 | 3.92 | 3.50 | 1.06 | 1.30 | 0.04 | 0.25 | 0.11 | 0.00 |
| gielinor_beach | 0.00 | 5.91 | 3.22 | 1.97 | 0.58 | 0.79 | 0.02 | 0.26 | 0.10 | 0.00 |
| gielinor_ocean | 0.00 | 5.06 | 3.41 | 0.53 | 0.37 | 0.73 | 0.00 | 0.75 | 0.11 | 0.00 |
| gielinor_river | 0.00 | 6.85 | 3.33 | 1.90 | 0.88 | 0.83 | 0.02 | 0.39 | 0.11 | 0.00 |
| kandarin_woodlands | 0.00 | 5.87 | 3.41 | 2.52 | 0.91 | 1.21 | 0.03 | 0.29 | 0.12 | 0.00 |
| karamja_jungle | 0.00 | 8.35 | 3.42 | 2.36 | 0.70 | 1.50 | 0.02 | 0.28 | 0.11 | 0.00 |
| karamja_volcano | 0.00 | 6.37 | 3.67 | 3.03 | 0.73 | 1.43 | 0.00 | 0.22 | 0.11 | 0.00 |
| kharidian_desert | 0.00 | 6.36 | 3.85 | 2.78 | 0.88 | 0.63 | 0.03 | 0.17 | 0.11 | 0.00 |
| kharidian_oasis | 0.00 | 6.30 | 3.32 | 2.18 | 0.89 | 0.82 | 0.05 | 0.22 | 0.11 | 0.00 |
| misthalin_plains | 0.00 | 7.96 | 4.18 | 2.77 | 0.88 | 0.95 | 0.03 | 0.25 | 0.12 | 0.00 |
| misthalin_woods | 0.00 | 6.09 | 3.39 | 2.31 | 0.67 | 1.15 | 0.04 | 0.31 | 0.12 | 0.00 |
| morytania_forest | 0.00 | 6.18 | 3.32 | 2.07 | 0.74 | 0.85 | 0.02 | 0.25 | 0.12 | 0.00 |
| morytania_swamp | 0.00 | 6.05 | 4.09 | 2.25 | 0.91 | 0.91 | 0.07 | 0.14 | 0.11 | 0.00 |
| tirannwn_forest | 0.00 | 6.41 | 3.76 | 2.91 | 0.77 | 2.17 | 0.04 | 0.27 | 0.11 | 0.00 |
| troll_country | 0.00 | 7.51 | 5.40 | 3.56 | 0.63 | 1.08 | 0.00 | 0.17 | 0.13 | 0.00 |
| varlamore_savannah | 0.00 | 5.92 | 3.53 | 3.61 | 0.91 | 0.93 | 0.04 | 0.29 | 0.11 | 0.00 |
| wild lands | 0.00 | 7.58 | 3.42 | 2.62 | 0.44 | 0.70 | 0.05 | 0.20 | 0.10 | 0.00 |
| wilderness | 0.00 | 7.06 | 3.47 | 2.20 | 0.69 | 1.73 | 0.00 | 0.30 | 0.11 | 0.00 |
| wilderness_volcanic | 0.00 | 7.12 | 3.90 | 2.68 | 0.84 | 2.42 | 0.00 | 0.30 | 0.11 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.222 | 0.30 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.134 | 0.28 in fremennik_icelands |
| wildycraft:ore_gravel | 0.107 | 0.14 in tirannwn_forest |
| wildycraft:grove_tirannwn | 0.083 | 1.92 in tirannwn_forest |
| wildycraft:ore_coal | 0.078 | 0.09 in fremennik_peaks |
| wildycraft:war_craters | 0.063 | 1.04 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.058 | 0.39 in fossil_valley |
| wildycraft:troll_rock | 0.056 | 0.79 in fremennik_peaks |
| wildycraft:lava_crack | 0.048 | 0.60 in wilderness |
| wildycraft:grove_kandarin | 0.047 | 0.90 in kandarin_woodlands |
| wildycraft:spring_water | 0.046 | 0.05 in fremennik_peaks |
| wildycraft:grove_karamja_jungle | 0.045 | 0.71 in karamja_jungle |
| wildycraft:ore_iron | 0.040 | 0.04 in fremennik_peaks |
| wildycraft:fossil_island | 0.038 | 0.48 in fossil_mushroom_forest |
| wildycraft:lava_river | 0.033 | 0.40 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.033 | 0.76 in misthalin_woods |
| wildycraft:ore_emerald | 0.032 | 0.21 in wilderness_volcanic |
| wildycraft:warzone | 0.029 | 0.43 in wilderness |
| wildycraft:lake_water | 0.029 | 0.08 in fremennik_icelands |
| wildycraft:grove_karamja_undergrowth | 0.026 | 0.41 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.19 in fremennik_icelands |
| wildycraft:crater_lava | 0.023 | 0.28 in wilderness_volcanic |
| wildycraft:spring_lava | 0.018 | 0.02 in fremennik_peaks |
| minecraft:seagrass_normal | 0.018 | 0.35 in gielinor_ocean |
| wildycraft:lake_lava | 0.017 | 0.04 in gielinor_beach |
| wildycraft:ore_copper | 0.016 | 0.02 in misthalin_woods |
| minecraft:patch_grass_plain | 0.016 | 0.16 in misthalin_plains |
| minecraft:patch_grass_savanna | 0.016 | 0.29 in varlamore_savannah |
| wildycraft:grove_morytania_forest | 0.015 | 0.35 in morytania_forest |
| wildycraft:ore_redstone | 0.015 | 0.02 in wilderness |

## forge:1.20.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 69.6 (69.0 to 70.2) | 44.15 (44.13 to 45.04) | 52.9 (52.7 to 53.1) | 10.11 (10.05 to 10.28) | 71% | 99 | 31.7 |
| **Overworld** | 43.8 (43.7 to 44.5) | 69.02 (67.99 to 70.13) | 82.1 (81.2 to 85.0) | 17.20 (17.00 to 17.37) | 76% | 58 | 30.0 |
| Gielinor, 20 x 20 chunks | 127.2 (126.9 to 128.2) | 25.31 (23.02 to 25.72) | 30.2 (29.1 to 30.4) | 5.51 (5.41 to 5.73) | 71% | 181 | 18.6 |
| Overworld, 20 x 20 chunks | 86.7 (85.8 to 87.9) | 38.59 (36.95 to 42.71) | 44.9 (43.0 to 46.9) | 8.51 (8.51 to 8.56) | 74% | 117 | 16.9 |
| fossil_mushroom_forest | 71.7 (71.2 to 71.8) | 44.76 (43.48 to 46.46) | 53.3 (51.1 to 54.1) | 9.52 (9.46 to 9.92) | 68% | 105 | 31.4 |
| fossil_tar_swamp | 87.9 (86.5 to 89.0) | 37.99 (37.12 to 43.49) | 44.8 (43.0 to 47.8) | 7.43 (7.37 to 7.57) | 65% | 135 | 29.8 |
| fossil_valley | 69.9 (69.9 to 70.3) | 43.37 (40.14 to 43.98) | 49.8 (49.4 to 53.1) | 10.06 (10.00 to 10.44) | 71% | 99 | 31.4 |
| fremennik_icelands | 60.3 (59.1 to 61.6) | 46.75 (42.08 to 47.09) | 53.1 (52.5 to 56.1) | 12.37 (12.16 to 12.48) | 75% | 81 | 32.6 |
| fremennik_peaks | 57.2 (56.8 to 58.7) | 44.96 (44.44 to 51.45) | 57.5 (53.1 to 58.1) | 13.27 (13.09 to 13.89) | 77% | 75 | 35.2 |
| gielinor_beach | 84.9 (84.9 to 85.3) | 35.28 (35.27 to 42.15) | 45.0 (43.1 to 47.0) | 7.71 (7.70 to 8.00) | 66% | 130 | 29.8 |
| gielinor_ocean | 142.2 (137.0 to 146.8) | 31.37 (30.49 to 32.26) | 35.2 (35.0 to 40.8) | 3.19 (3.12 to 3.22) | 46% | 314 | 26.3 |
| gielinor_river | 83.0 (82.8 to 83.6) | 42.19 (40.65 to 43.52) | 47.0 (45.9 to 47.3) | 8.16 (8.09 to 8.19) | 68% | 122 | 29.8 |
| kandarin_woodlands | 67.9 (67.4 to 69.3) | 44.14 (43.88 to 47.80) | 53.4 (51.9 to 55.2) | 10.59 (10.58 to 10.74) | 72% | 94 | 31.8 |
| karamja_jungle | 70.1 (70.0 to 71.6) | 45.50 (45.35 to 47.31) | 52.3 (52.3 to 52.7) | 10.07 (9.95 to 10.33) | 71% | 99 | 32.0 |
| karamja_volcano | 60.9 (60.4 to 61.8) | 46.80 (43.82 to 47.88) | 56.4 (51.7 to 61.1) | 12.11 (12.06 to 12.33) | 75% | 83 | 35.2 |
| kharidian_desert | 67.2 (66.6 to 68.2) | 45.27 (45.27 to 47.88) | 52.2 (51.2 to 56.4) | 10.41 (10.39 to 10.64) | 71% | 96 | 31.9 |
| kharidian_oasis | 77.4 (77.2 to 79.2) | 42.06 (38.43 to 45.60) | 48.1 (44.5 to 50.2) | 8.94 (8.89 to 9.10) | 70% | 112 | 30.5 |
| misthalin_plains | 62.3 (61.5 to 63.5) | 49.34 (48.33 to 52.11) | 59.5 (56.9 to 66.2) | 10.98 (10.79 to 11.29) | 68% | 91 | 33.5 |
| misthalin_woods | 72.2 (70.7 to 72.8) | 44.30 (42.97 to 44.36) | 54.8 (51.7 to 59.2) | 9.68 (9.64 to 9.95) | 70% | 103 | 31.5 |
| morytania_forest | 78.1 (76.4 to 82.8) | 40.89 (40.32 to 45.74) | 49.5 (45.3 to 50.0) | 8.47 (8.24 to 8.55) | 67% | 118 | 30.5 |
| morytania_swamp | 72.6 (69.0 to 73.0) | 44.45 (43.28 to 46.01) | 52.7 (51.2 to 55.2) | 9.45 (9.27 to 9.84) | 68% | 106 | 30.9 |
| tirannwn_forest | 55.9 (55.3 to 55.9) | 48.47 (45.97 to 49.02) | 60.8 (55.0 to 61.4) | 13.18 (13.06 to 13.20) | 73% | 76 | 34.3 |
| troll_country | 59.6 (58.5 to 60.2) | 47.67 (45.29 to 52.18) | 56.4 (55.2 to 57.7) | 12.40 (12.39 to 13.09) | 75% | 81 | 36.0 |
| varlamore_savannah | 58.7 (57.4 to 59.4) | 47.42 (46.67 to 50.71) | 57.5 (57.0 to 64.2) | 12.69 (12.43 to 13.00) | 74% | 79 | 32.6 |
| wild lands | 75.2 (72.1 to 77.2) | 50.13 (46.28 to 51.87) | 60.0 (53.8 to 60.6) | 8.84 (8.83 to 8.88) | 67% | 113 | 30.8 |
| wilderness | 72.2 (64.6 to 74.5) | 43.29 (41.64 to 48.16) | 56.1 (53.4 to 65.0) | 9.78 (9.52 to 9.99) | 71% | 102 | 30.7 |
| wilderness_volcanic | 58.5 (57.3 to 58.8) | 46.48 (46.25 to 49.04) | 56.2 (53.4 to 59.5) | 12.86 (12.85 to 13.34) | 76% | 78 | 33.2 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.04 | 22.46 | 9.20 | 6.41 | 1.79 | 1.75 | 0.09 | 0.69 | 1.68 | 0.00 |
| **Overworld** | 2.75 | 9.80 | 39.97 | 9.41 | 1.11 | 3.74 | 0.04 | 1.11 | 1.85 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 12.99 | 5.78 | 3.40 | 0.86 | 1.05 | 0.09 | 0.53 | 0.52 | 0.00 |
| Overworld, 20 x 20 chunks | 0.44 | 4.72 | 24.15 | 5.35 | 0.67 | 2.04 | 0.01 | 1.13 | 0.59 | 0.00 |
| fossil_mushroom_forest | 0.03 | 22.27 | 8.94 | 5.86 | 1.86 | 1.66 | 0.10 | 0.85 | 1.73 | 0.00 |
| fossil_tar_swamp | 0.03 | 20.87 | 7.48 | 4.92 | 1.38 | 0.98 | 0.08 | 0.56 | 1.56 | 0.00 |
| fossil_valley | 0.03 | 21.85 | 8.74 | 6.14 | 2.31 | 1.54 | 0.10 | 0.87 | 1.59 | 0.00 |
| fremennik_icelands | 0.03 | 22.77 | 8.31 | 8.12 | 2.70 | 1.48 | 0.09 | 0.48 | 1.65 | 0.00 |
| fremennik_peaks | 0.04 | 19.99 | 9.21 | 8.88 | 2.30 | 1.90 | 0.10 | 0.41 | 1.68 | 0.00 |
| gielinor_beach | 0.03 | 17.67 | 7.79 | 5.09 | 1.30 | 1.21 | 0.08 | 0.54 | 1.54 | 0.00 |
| gielinor_ocean | 0.03 | 16.41 | 8.71 | 1.19 | 0.83 | 1.09 | 0.03 | 0.99 | 1.51 | 0.00 |
| gielinor_river | 0.03 | 23.20 | 8.87 | 4.75 | 1.97 | 1.29 | 0.08 | 0.68 | 1.47 | 0.00 |
| kandarin_woodlands | 0.03 | 21.58 | 9.24 | 6.46 | 2.04 | 1.90 | 0.11 | 1.09 | 1.61 | 0.00 |
| karamja_jungle | 0.03 | 24.26 | 9.00 | 5.93 | 1.56 | 2.35 | 0.09 | 1.11 | 1.59 | 0.00 |
| karamja_volcano | 0.04 | 22.31 | 8.71 | 8.12 | 1.61 | 2.23 | 0.07 | 0.61 | 1.52 | 0.00 |
| kharidian_desert | 0.04 | 23.59 | 9.40 | 7.22 | 2.02 | 1.04 | 0.11 | 0.25 | 1.64 | 0.00 |
| kharidian_oasis | 0.04 | 21.28 | 8.98 | 5.48 | 1.99 | 1.26 | 0.13 | 0.63 | 1.60 | 0.00 |
| misthalin_plains | 0.03 | 25.85 | 10.28 | 7.29 | 1.97 | 1.52 | 0.10 | 0.55 | 1.80 | 0.00 |
| misthalin_woods | 0.03 | 22.06 | 9.19 | 5.95 | 1.69 | 1.88 | 0.13 | 1.20 | 1.69 | 0.00 |
| morytania_forest | 0.03 | 21.56 | 8.71 | 5.37 | 1.61 | 1.35 | 0.08 | 0.61 | 1.74 | 0.00 |
| morytania_swamp | 0.04 | 24.26 | 8.90 | 5.70 | 2.08 | 1.45 | 0.13 | 0.55 | 1.55 | 0.00 |
| tirannwn_forest | 0.04 | 22.55 | 9.53 | 7.91 | 1.75 | 3.36 | 0.13 | 1.60 | 1.64 | 0.00 |
| troll_country | 0.03 | 21.52 | 12.00 | 9.29 | 1.44 | 1.59 | 0.07 | 0.30 | 1.45 | 0.00 |
| varlamore_savannah | 0.04 | 22.91 | 9.61 | 8.91 | 2.03 | 1.44 | 0.11 | 0.69 | 1.65 | 0.00 |
| wild lands | 0.04 | 30.49 | 8.87 | 6.59 | 1.02 | 1.13 | 0.06 | 0.35 | 1.57 | 0.00 |
| wilderness | 0.04 | 22.77 | 8.63 | 5.52 | 1.55 | 2.60 | 0.07 | 0.43 | 1.66 | 0.00 |
| wilderness_volcanic | 0.04 | 21.55 | 9.93 | 7.28 | 1.90 | 3.74 | 0.07 | 0.55 | 1.57 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 7.34 | 4.09 | 2.85 | 0.79 | 1.12 | 0.09 | 0.24 | 0.12 | 0.00 |
| **Overworld** | 0.16 | 3.20 | 17.76 | 4.18 | 0.49 | 2.39 | 0.04 | 0.38 | 0.13 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.00 | 7.68 | 4.02 | 2.36 | 0.59 | 0.87 | 0.09 | 0.28 | 0.12 | 0.00 |
| Overworld, 20 x 20 chunks | 0.07 | 2.80 | 16.77 | 3.71 | 0.47 | 1.69 | 0.01 | 0.75 | 0.14 | 0.00 |
| fossil_mushroom_forest | 0.00 | 7.27 | 3.97 | 2.61 | 0.83 | 1.06 | 0.10 | 0.28 | 0.12 | 0.00 |
| fossil_tar_swamp | 0.00 | 6.81 | 3.33 | 2.19 | 0.61 | 0.63 | 0.08 | 0.27 | 0.11 | 0.00 |
| fossil_valley | 0.00 | 7.13 | 3.89 | 2.73 | 1.03 | 0.99 | 0.10 | 0.30 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 7.44 | 3.69 | 3.61 | 1.20 | 0.95 | 0.09 | 0.20 | 0.12 | 0.00 |
| fremennik_peaks | 0.00 | 6.53 | 4.09 | 3.95 | 1.02 | 1.21 | 0.10 | 0.18 | 0.12 | 0.00 |
| gielinor_beach | 0.00 | 5.77 | 3.46 | 2.26 | 0.58 | 0.78 | 0.08 | 0.21 | 0.11 | 0.00 |
| gielinor_ocean | 0.00 | 5.36 | 3.87 | 0.53 | 0.37 | 0.70 | 0.03 | 0.51 | 0.11 | 0.00 |
| gielinor_river | 0.00 | 7.58 | 3.94 | 2.11 | 0.87 | 0.82 | 0.08 | 0.30 | 0.11 | 0.00 |
| kandarin_woodlands | 0.00 | 7.04 | 4.11 | 2.87 | 0.91 | 1.22 | 0.11 | 0.26 | 0.11 | 0.00 |
| karamja_jungle | 0.00 | 7.92 | 4.00 | 2.64 | 0.70 | 1.51 | 0.09 | 0.24 | 0.11 | 0.00 |
| karamja_volcano | 0.00 | 7.28 | 3.87 | 3.61 | 0.72 | 1.43 | 0.07 | 0.19 | 0.11 | 0.00 |
| kharidian_desert | 0.00 | 7.70 | 4.18 | 3.21 | 0.90 | 0.66 | 0.11 | 0.13 | 0.12 | 0.00 |
| kharidian_oasis | 0.00 | 6.95 | 3.99 | 2.43 | 0.89 | 0.81 | 0.13 | 0.22 | 0.11 | 0.00 |
| misthalin_plains | 0.00 | 8.44 | 4.57 | 3.24 | 0.88 | 0.97 | 0.10 | 0.22 | 0.12 | 0.00 |
| misthalin_woods | 0.00 | 7.20 | 4.08 | 2.65 | 0.75 | 1.20 | 0.13 | 0.32 | 0.12 | 0.00 |
| morytania_forest | 0.00 | 7.04 | 3.87 | 2.39 | 0.72 | 0.86 | 0.08 | 0.19 | 0.12 | 0.00 |
| morytania_swamp | 0.00 | 7.92 | 3.95 | 2.53 | 0.93 | 0.93 | 0.13 | 0.16 | 0.11 | 0.00 |
| tirannwn_forest | 0.00 | 7.36 | 4.23 | 3.52 | 0.78 | 2.15 | 0.13 | 0.27 | 0.12 | 0.00 |
| troll_country | 0.00 | 7.03 | 5.33 | 4.13 | 0.64 | 1.02 | 0.07 | 0.13 | 0.12 | 0.00 |
| varlamore_savannah | 0.00 | 7.48 | 4.27 | 3.96 | 0.90 | 0.92 | 0.11 | 0.26 | 0.12 | 0.00 |
| wild lands | 0.00 | 9.96 | 3.94 | 2.93 | 0.45 | 0.72 | 0.06 | 0.16 | 0.11 | 0.00 |
| wilderness | 0.00 | 7.44 | 3.83 | 2.45 | 0.69 | 1.66 | 0.07 | 0.22 | 0.12 | 0.00 |
| wilderness_volcanic | 0.00 | 7.04 | 4.41 | 3.24 | 0.85 | 2.40 | 0.07 | 0.24 | 0.11 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.223 | 0.31 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.142 | 0.28 in fremennik_icelands |
| wildycraft:ore_gravel | 0.106 | 0.15 in tirannwn_forest |
| wildycraft:grove_tirannwn | 0.083 | 1.90 in tirannwn_forest |
| wildycraft:ore_coal | 0.076 | 0.10 in troll_country |
| wildycraft:war_craters | 0.061 | 1.01 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.060 | 0.40 in fossil_valley |
| wildycraft:troll_rock | 0.050 | 0.72 in fremennik_peaks |
| wildycraft:grove_kandarin | 0.046 | 0.89 in kandarin_woodlands |
| wildycraft:lava_crack | 0.046 | 0.54 in wilderness |
| wildycraft:grove_karamja_jungle | 0.044 | 0.69 in karamja_jungle |
| wildycraft:spring_water | 0.041 | 0.04 in troll_country |
| wildycraft:ore_iron | 0.041 | 0.04 in fremennik_peaks |
| wildycraft:fossil_island | 0.040 | 0.49 in fossil_mushroom_forest |
| wildycraft:trees_misthalin_woods | 0.035 | 0.81 in misthalin_woods |
| wildycraft:lava_river | 0.032 | 0.39 in wilderness_volcanic |
| wildycraft:lake_water | 0.030 | 0.07 in fremennik_icelands |
| wildycraft:ore_emerald | 0.029 | 0.18 in wilderness_volcanic |
| wildycraft:warzone | 0.027 | 0.38 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.026 | 0.41 in karamja_jungle |
| wildycraft:snow_drift | 0.023 | 0.19 in fremennik_peaks |
| wildycraft:crater_lava | 0.022 | 0.27 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.017 | 0.33 in gielinor_ocean |
| wildycraft:lake_lava | 0.017 | 0.04 in gielinor_beach |
| minecraft:patch_grass_plain | 0.017 | 0.18 in misthalin_plains |
| wildycraft:spring_lava | 0.016 | 0.02 in fremennik_peaks |
| minecraft:patch_grass_savanna | 0.016 | 0.29 in varlamore_savannah |
| wildycraft:ore_copper | 0.016 | 0.02 in fremennik_peaks |
| minecraft:patch_grass_normal | 0.016 | 0.12 in morytania_forest |
| wildycraft:ore_redstone | 0.015 | 0.02 in fremennik_peaks |

# Profile

## neoforge:26.1.2, 35644 samples

### Kind

| | share |
|---|---|
| 2 called by the mod's code | 43.7% |
| 3 the game's code, working on the mod's data | 36.2% |
| 4 the game's engine | 14.1% |
| 1 the mod's own code | 6.0% |

### Stage

| | share |
|---|---|
| biomes | 46.2% |
| noise | 17.9% |
| surface | 13.8% |
| saving | 8.5% |
| features | 4.1% |
| other | 4.0% |
| carvers | 4.0% |
| light | 1.5% |
| mobs | 0.1% |
| structures | 0.1% |

### Stage and kind

| | share |
|---|---|
| biomes / 2 called by the mod's code | 40.1% |
| noise / 3 the game's code, working on the mod's data | 17.9% |
| surface / 3 the game's code, working on the mod's data | 13.8% |
| saving / 4 the game's engine | 8.5% |
| biomes / 1 the mod's own code | 4.4% |
| other / 4 the game's engine | 4.0% |
| carvers / 2 called by the mod's code | 2.7% |
| features / 3 the game's code, working on the mod's data | 2.7% |
| biomes / 3 the game's code, working on the mod's data | 1.7% |
| light / 4 the game's engine | 1.5% |
| carvers / 1 the mod's own code | 1.1% |
| features / 2 called by the mod's code | 1.0% |
| features / 1 the mod's own code | 0.5% |
| carvers / 3 the game's code, working on the mod's data | 0.2% |
| mobs / 4 the game's engine | 0.1% |
| structures / 4 the game's engine | 0.1% |

### Own time

| | share |
|---|---|
| java.util.Objects.hashCode | 5.8% |
| java.util.HashMap.computeIfAbsent | 4.7% |
| net.minecraft.util.Mth.lerp | 3.5% |
| net.minecraft.world.level.levelgen.synth.SimplexNoise.dot | 3.3% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.p | 3.0% |
| net.minecraft.world.level.levelgen.NoiseChunk$CacheAllInCell.compute | 2.4% |
| net.minecraft.world.level.chunk.PalettedContainer.reencodeContents | 2.3% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.noise | 2.3% |
| java.util.zip.Deflater.deflateBytesBytes | 2.2% |
| net.minecraft.world.level.levelgen.NoiseChunk.wrap | 2.0% |
| net.minecraft.world.level.levelgen.DensityFunctions$HolderHolder.mapAll | 1.8% |
| net.minecraft.world.level.levelgen.SurfaceRules$LazyCondition.test | 1.7% |
| java.lang.runtime.ObjectMethods.hashCombiner | 1.4% |
| net.minecraft.world.level.chunk.PalettedContainer.get | 1.3% |
| net.minecraft.world.level.biome.BiomeManager.getFiddledDistance | 1.2% |
| net.minecraft.world.level.levelgen.DensityFunctions$Mapped.transform | 1.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.inland | 1.1% |
| net.minecraft.world.level.levelgen.synth.PerlinNoise.getValue | 1.1% |
| net.minecraft.world.level.levelgen.NoiseChunk.lambda$new$0 | 1.1% |
| net.minecraft.util.SimpleBitStorage.get | 1.0% |
| net.minecraft.world.level.levelgen.DensityFunctions$MarkerOrMarked.mapAll | 1.0% |
| net.minecraft.util.CubicSpline$Multipoint.create | 1.0% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.gradDot | 0.9% |
| java.util.HashMap.hash | 0.9% |
| net.minecraft.world.level.levelgen.synth.BlendedNoise.compute | 0.8% |

### Within mod methods

| | share |
|---|---|
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll | 31.7% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.getNoiseBiome | 12.5% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.classify | 12.5% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.land | 9.9% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.land | 9.8% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.warpX | 4.5% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.warpZ | 4.4% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendX | 4.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendZ | 4.0% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute | 4.0% |
| io.github.ike2117.wildycraft.world.GielinorLandform.hashCode | 3.8% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.height | 2.0% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver.carve | 1.8% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.beyond | 1.6% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaveCarver.carve | 1.5% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.carve | 1.5% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.inland | 1.5% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.tunnel | 1.5% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.walk | 1.5% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.dig | 1.4% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.region | 0.9% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.touchesWater | 0.7% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.waterInColumn | 0.7% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.get | 0.7% |
| io.github.ike2117.wildycraft.qa.bootstrap.QaBridge.onTick | 0.7% |

### Called from the mod

| | share |
|---|---|
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$HolderHolder.mapAll | 23.7% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendX:433 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 4.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendZ:437 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 4.0% |
| io.github.ike2117.wildycraft.world.GielinorLandform.hashCode:19 -> java.lang.invoke.Invokers$Holder.linkToTargetMethod | 3.7% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$MulOrAdd.mapAll | 2.2% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$MarkerOrMarked.mapAll | 1.6% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.get:88 -> net.minecraft.world.level.chunk.ProtoChunk.getBlockState | 0.7% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise.compute | 0.6% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.NoiseChunk$$Lambda | 0.4% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.land:484 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.3% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.replace:118 -> net.minecraft.world.level.chunk.ChunkAccess.setBlockState | 0.2% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$Noise.compute | 0.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.waterInColumn:151 -> net.minecraft.core.TypedInstance.is | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.continents:517 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.1% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.put:335 -> net.minecraft.world.level.LevelWriter.setBlock | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.height:101 -> net.minecraft.world.level.levelgen.DensityFunctions$Ap2.compute | 0.1% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.put:330 -> net.minecraft.world.level.LevelWriter.setBlock | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorOases.raggedness:145 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.carvable:94 -> net.minecraft.core.TypedInstance.is | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$PureTransformer.compute | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.smoothstep:1076 -> net.minecraft.util.Mth.clamp | 0.1% |
| io.github.ike2117.wildycraft.world.feature.Ground.set:63 -> net.minecraft.world.level.LevelWriter.setBlock | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorLandform.equals:19 -> java.lang.invoke.Invokers$Holder.linkToTargetMethod | 0.0% |
| io.github.ike2117.wildycraft.world.feature.GielinorTree.isByWater:185 -> net.minecraft.server.level.WorldGenRegion.getHeight | 0.0% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.land:116 -> net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise.compute | 0.0% |
## forge:1.20.1, 4473 samples

### Kind

| | share |
|---|---|
| 3 the game's code, working on the mod's data | 43.7% |
| 2 called by the mod's code | 35.1% |
| 4 the game's engine | 14.9% |
| 1 the mod's own code | 6.3% |

### Stage

| | share |
|---|---|
| biomes | 33.9% |
| noise | 19.6% |
| surface | 18.7% |
| saving | 7.5% |
| carvers | 6.5% |
| features | 6.1% |
| other | 5.1% |
| light | 2.2% |
| mobs | 0.4% |
| structures | 0.1% |

### Stage and kind

| | share |
|---|---|
| biomes / 2 called by the mod's code | 29.0% |
| noise / 3 the game's code, working on the mod's data | 19.6% |
| surface / 3 the game's code, working on the mod's data | 18.7% |
| saving / 4 the game's engine | 7.5% |
| other / 4 the game's engine | 5.1% |
| carvers / 2 called by the mod's code | 4.3% |
| features / 3 the game's code, working on the mod's data | 4.2% |
| biomes / 1 the mod's own code | 3.9% |
| light / 4 the game's engine | 2.2% |
| carvers / 1 the mod's own code | 1.9% |
| features / 2 called by the mod's code | 1.5% |
| biomes / 3 the game's code, working on the mod's data | 1.0% |
| features / 1 the mod's own code | 0.3% |
| carvers / 3 the game's code, working on the mod's data | 0.3% |
| mobs / 2 called by the mod's code | 0.3% |
| structures / 4 the game's engine | 0.1% |
| mobs / 1 the mod's own code | 0.1% |

### Own time

| | share |
|---|---|
| java.util.HashMap.computeIfAbsent | 4.8% |
| net.minecraft.util.Mth.floor | 3.5% |
| java.util.Objects.hashCode | 3.2% |
| net.minecraft.world.level.levelgen.synth.SimplexNoise.dot | 2.4% |
| net.minecraft.world.level.chunk.PalettedContainer.swapPalette | 2.3% |
| net.minecraft.world.level.levelgen.synth.PerlinNoise.getValue | 2.2% |
| net.minecraft.world.level.chunk.PalettedContainer.get | 2.2% |
| net.minecraft.util.Mth.lerp | 2.2% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.noise | 2.1% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.p | 1.7% |
| net.minecraft.world.level.levelgen.SurfaceRules$Context.<init> | 1.6% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.sampleAndLerp | 1.6% |
| net.minecraft.world.level.biome.BiomeManager.getBiome | 1.6% |
| java.lang.invoke.VarHandleReferences$FieldInstanceReadWrite.compareAndSet | 1.5% |
| net.minecraft.world.level.biome.BiomeManager.getFiddledDistance | 1.4% |
| net.minecraft.world.level.levelgen.NoiseChunk$CacheAllInCell.compute | 1.4% |
| it.unimi.dsi.fastutil.objects.ObjectArrayList$1.hasNext | 1.3% |
| net.minecraft.world.level.levelgen.SurfaceRules$SequenceRule.tryApply | 1.3% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.inland | 1.2% |
| java.util.ArrayList.forEach | 1.1% |
| java.lang.runtime.ObjectMethods.hashCombiner | 1.1% |
| net.minecraft.util.LinearCongruentialGenerator.next | 1.1% |
| net.minecraft.world.level.levelgen.NoiseChunk.method_40530 | 1.1% |
| net.minecraft.world.level.levelgen.NoiseChunk.fillAllDirectly | 1.0% |
| java.lang.Math.floorMod | 1.0% |

### Within mod methods

| | share |
|---|---|
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll | 20.3% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.getNoiseBiome | 14.6% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.classify | 14.5% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.land | 10.4% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.land | 10.4% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute | 5.0% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.warpX | 4.9% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.warpZ | 4.7% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendX | 4.4% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendZ | 4.2% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.height | 3.4% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver.carve | 3.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaveCarver.carve | 2.7% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.carve | 2.7% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.tunnel | 2.5% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.walk | 2.5% |
| io.github.ike2117.wildycraft.world.GielinorLandform.hashCode | 2.4% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.dig | 2.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.beyond | 1.6% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.inland | 1.5% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.touchesWater | 1.3% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.waterInColumn | 1.3% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.get | 1.2% |
| io.github.ike2117.wildycraft.qa.bootstrap.QaBridge.onTick | 1.0% |
| io.github.ike2117.wildycraft.qa.bootstrap.QaBridge.call | 1.0% |

### Called from the mod

| | share |
|---|---|
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$HolderHolder.mapAll | 14.7% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendX:433 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 4.4% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendZ:437 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 4.2% |
| io.github.ike2117.wildycraft.world.GielinorLandform.hashCode:19 -> java.lang.invoke.LambdaForm$MH+0x000074aac43c8c00.2040817866.linkToTargetMethod | 2.4% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$MulOrAdd.mapAll | 1.9% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise.compute | 1.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.get:88 -> net.minecraft.world.level.chunk.ProtoChunk.getBlockState | 1.2% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$MarkerOrMarked.mapAll | 0.9% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.NoiseChunk$$Lambda | 0.4% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.replace:120 -> net.minecraft.world.level.chunk.ProtoChunk.setBlockState | 0.3% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$Noise.compute | 0.3% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.build:352 -> net.minecraft.world.level.block.state.StateHolder.hasProperty | 0.3% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.land:484 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.smoothstep:1076 -> net.minecraft.util.Mth.clamp | 0.2% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.put:335 -> net.minecraft.world.level.LevelWriter.setBlock | 0.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.waterInColumn:151 -> net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase.is | 0.2% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.put:330 -> net.minecraft.world.level.LevelWriter.setBlock | 0.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.continents:517 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.2% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.height:101 -> net.minecraft.world.level.levelgen.DensityFunctions$Ap2.compute | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorOases.raggedness:145 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.carvable:94 -> net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase.is | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorLandform.equals:19 -> java.lang.invoke.LambdaForm$MH+0x000074aac4549c00.893710514.linkToTargetMethod | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.turn:94 -> net.minecraft.world.level.levelgen.BitRandomSource.nextFloat | 0.1% |
| io.github.ike2117.wildycraft.world.feature.Ground.set:63 -> net.minecraft.world.level.LevelWriter.setBlock | 0.1% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.fitCrown:515 -> net.minecraft.world.level.block.state.StateHolder.hasProperty | 0.1% |
## neoforge:1.21.1, 3387 samples

### Kind

| | share |
|---|---|
| 3 the game's code, working on the mod's data | 46.2% |
| 2 called by the mod's code | 34.7% |
| 4 the game's engine | 12.8% |
| 1 the mod's own code | 6.2% |

### Stage

| | share |
|---|---|
| biomes | 30.9% |
| surface | 21.5% |
| noise | 18.2% |
| saving | 8.7% |
| features | 8.4% |
| carvers | 8.3% |
| light | 2.2% |
| other | 1.9% |
| structures | 0.1% |

### Stage and kind

| | share |
|---|---|
| biomes / 2 called by the mod's code | 26.7% |
| surface / 3 the game's code, working on the mod's data | 21.5% |
| noise / 3 the game's code, working on the mod's data | 18.2% |
| saving / 4 the game's engine | 8.7% |
| carvers / 2 called by the mod's code | 6.0% |
| features / 3 the game's code, working on the mod's data | 5.5% |
| biomes / 1 the mod's own code | 3.3% |
| light / 4 the game's engine | 2.2% |
| carvers / 1 the mod's own code | 2.0% |
| features / 2 called by the mod's code | 2.0% |
| other / 4 the game's engine | 1.9% |
| features / 1 the mod's own code | 0.9% |
| biomes / 3 the game's code, working on the mod's data | 0.8% |
| carvers / 3 the game's code, working on the mod's data | 0.3% |
| structures / 4 the game's engine | 0.1% |

### Own time

| | share |
|---|---|
| net.minecraft.util.Mth.floor | 4.8% |
| java.util.HashMap.computeIfAbsent | 3.7% |
| net.minecraft.util.Mth.lerp | 3.4% |
| net.minecraft.world.level.chunk.PalettedContainer.get | 3.4% |
| com.google.common.collect.Iterators$5.computeNext | 3.1% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.noise | 2.8% |
| java.util.Objects.hashCode | 2.7% |
| net.minecraft.world.level.levelgen.synth.SimplexNoise.dot | 2.2% |
| net.minecraft.world.level.biome.BiomeManager.getFiddledDistance | 2.2% |
| net.minecraft.world.level.levelgen.synth.ImprovedNoise.p | 1.8% |
| net.minecraft.world.level.levelgen.synth.PerlinNoise.getValue | 1.4% |
| java.lang.Math.floorMod | 1.4% |
| net.minecraft.util.SimpleBitStorage.get | 1.4% |
| net.minecraft.world.level.biome.BiomeManager.getBiome | 1.4% |
| net.minecraft.world.level.levelgen.NoiseChunk.fillAllDirectly | 1.3% |
| net.minecraft.world.level.levelgen.NoiseChunk$CacheAllInCell.compute | 1.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.inland | 1.1% |
| java.lang.runtime.ObjectMethods.hashCombiner | 1.0% |
| net.minecraft.util.CubicSpline$Multipoint.create | 1.0% |
| net.minecraft.world.level.levelgen.feature.OreFeature.doPlace | 1.0% |
| net.minecraft.util.SimpleBitStorage.cellIndex | 1.0% |
| net.minecraft.world.level.levelgen.DensityFunctions$Mapped.transform | 1.0% |
| net.minecraft.util.LinearCongruentialGenerator.next | 0.9% |
| java.util.ArrayList.forEach | 0.9% |
| it.unimi.dsi.fastutil.objects.ObjectArrayList$1.hasNext | 0.9% |

### Within mod methods

| | share |
|---|---|
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll | 18.4% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.getNoiseBiome | 14.2% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.classify | 14.2% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.land | 9.3% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.land | 9.2% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute | 5.9% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.warpX | 5.2% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendX | 4.9% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.warpZ | 4.7% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendZ | 4.3% |
| io.github.ike2117.wildycraft.world.GielinorBiomeSource.height | 4.0% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver.carve | 3.9% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaveCarver.carve | 3.4% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.carve | 3.3% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.tunnel | 3.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicCaves.walk | 3.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.dig | 2.8% |
| io.github.ike2117.wildycraft.world.GielinorLandform.hashCode | 2.1% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.beyond | 1.5% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.inland | 1.4% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.digColumn | 1.4% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.get | 1.3% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.build | 1.3% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.touchesWater | 1.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.waterInColumn | 1.2% |

### Called from the mod

| | share |
|---|---|
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$HolderHolder.mapAll | 13.8% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendX:433 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 4.9% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.bendZ:437 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 4.2% |
| io.github.ike2117.wildycraft.world.GielinorLandform.hashCode:19 -> java.lang.invoke.LambdaForm$MH.0x000079103c363c00.linkToTargetMethod | 2.1% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise.compute | 1.5% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$MulOrAdd.mapAll | 1.2% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.get:88 -> net.minecraft.world.level.chunk.ProtoChunk.getBlockState | 1.1% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.DensityFunctions$MarkerOrMarked.mapAll | 0.8% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.replace:120 -> net.minecraft.world.level.chunk.ProtoChunk.setBlockState | 0.4% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.land:484 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.3% |
| io.github.ike2117.wildycraft.world.GielinorLandform.mapAll:120 -> net.minecraft.world.level.levelgen.NoiseChunk$$Lambda | 0.3% |
| io.github.ike2117.wildycraft.world.carver.ClassicCarver$ChunkArea.carvable:94 -> net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase.is | 0.3% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.continents:517 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.3% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.put:335 -> net.minecraft.world.level.LevelWriter.setBlock | 0.3% |
| io.github.ike2117.wildycraft.world.GielinorAtlas.smoothstep:1076 -> net.minecraft.util.Mth.clamp | 0.3% |
| io.github.ike2117.wildycraft.world.feature.Ground.set:63 -> net.minecraft.world.level.LevelWriter.setBlock | 0.2% |
| io.github.ike2117.wildycraft.world.GielinorOases.raggedness:145 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.2% |
| io.github.ike2117.wildycraft.world.LavaCracks.edge:51 -> net.minecraft.world.level.levelgen.synth.NormalNoise.getValue | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.isTurf:191 -> net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase.is | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.turn:93 -> net.minecraft.world.level.levelgen.BitRandomSource.nextFloat | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.waterInColumn:151 -> net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase.is | 0.1% |
| io.github.ike2117.wildycraft.world.feature.TreePlan.put:330 -> net.minecraft.world.level.LevelWriter.setBlock | 0.1% |
| io.github.ike2117.wildycraft.world.GielinorLandform.compute:85 -> net.minecraft.world.level.levelgen.DensityFunctions$Noise.compute | 0.1% |
| io.github.ike2117.wildycraft.world.feature.ScatterFeature.place:53 -> net.minecraft.world.level.LevelWriter.setBlock | 0.1% |
| io.github.ike2117.wildycraft.world.carver.ClassicTunnel.turn:94 -> net.minecraft.world.level.levelgen.BitRandomSource.nextFloat | 0.1% |
