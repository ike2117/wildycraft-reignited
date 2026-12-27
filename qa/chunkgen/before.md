# Before any optimisation (e8993d4e, 2026-12-26)

Seed 42 on a virtual machine with 12 CPUs and a heap of 6 GB. Compare only with numbers from the same machine.

## neoforge:26.1.2, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per chunk | CPU ms per finished chunk | serial thread busy | MB per finished chunk |
|---|---|---|---|---|---|
| **Gielinor, all lands** | 78.4 (78.3 to 79.1) | 14.93 (14.75 to 14.97) | 46.0 (45.4 to 46.8) | 71% | 26.3 |
| **Overworld** | 43.8 (43.3 to 44.2) | 22.72 (21.01 to 23.79) | 71.1 (67.1 to 74.3) | 78% | 24.1 |
| Gielinor, 20 x 20 chunks | 153.7 (152.7 to 154.0) | 13.54 (13.45 to 13.89) | 23.9 (23.8 to 24.3) | 74% | 14.7 |
| Overworld, 20 x 20 chunks | 93.8 (92.5 to 94.0) | 19.38 (17.84 to 20.08) | 31.9 (31.8 to 33.5) | 74% | 10.7 |
| fossil_mushroom_forest | 78.4 (74.0 to 80.9) | 15.34 (13.29 to 16.12) | 45.8 (42.3 to 56.7) | 67% | 25.8 |
| fossil_tar_swamp | 95.8 (94.5 to 97.9) | 13.70 (13.28 to 14.18) | 43.8 (40.9 to 45.3) | 67% | 24.5 |
| fossil_valley | 78.4 (77.0 to 79.6) | 14.74 (14.22 to 15.77) | 46.6 (43.0 to 48.0) | 70% | 25.8 |
| fremennik_icelands | 68.3 (65.3 to 69.0) | 15.39 (15.10 to 17.88) | 45.5 (44.7 to 53.0) | 75% | 27.1 |
| fremennik_peaks | 66.5 (65.5 to 67.4) | 17.06 (16.21 to 17.32) | 49.7 (48.9 to 53.3) | 80% | 30.1 |
| gielinor_beach | 94.7 (93.6 to 96.5) | 13.13 (11.68 to 13.65) | 40.0 (36.2 to 40.9) | 65% | 24.4 |
| gielinor_ocean | 145.5 (139.1 to 151.3) | 11.62 (10.84 to 12.91) | 35.6 (33.4 to 39.1) | 51% | 21.1 |
| gielinor_river | 95.2 (94.3 to 98.5) | 13.47 (13.40 to 14.32) | 41.9 (39.2 to 42.3) | 73% | 24.3 |
| kandarin_woodlands | 73.2 (72.8 to 76.1) | 14.83 (14.24 to 15.50) | 47.0 (44.8 to 49.7) | 72% | 26.1 |
| karamja_jungle | 80.4 (78.9 to 81.6) | 14.69 (14.29 to 15.90) | 45.9 (42.8 to 45.9) | 74% | 26.2 |
| karamja_volcano | 72.1 (70.6 to 73.6) | 16.73 (15.34 to 17.41) | 50.6 (44.4 to 50.9) | 74% | 29.6 |
| kharidian_desert | 76.9 (75.7 to 81.8) | 14.76 (13.87 to 15.31) | 45.9 (40.8 to 48.8) | 70% | 26.5 |
| kharidian_oasis | 85.6 (83.3 to 87.8) | 12.91 (12.86 to 15.12) | 42.8 (38.8 to 46.1) | 71% | 25.0 |
| misthalin_plains | 71.7 (68.7 to 72.4) | 15.59 (15.42 to 16.20) | 49.5 (49.1 to 56.9) | 69% | 28.2 |
| misthalin_woods | 78.5 (77.6 to 82.4) | 16.02 (13.28 to 16.27) | 51.7 (42.2 to 53.3) | 69% | 25.8 |
| morytania_forest | 95.2 (95.0 to 98.2) | 13.34 (12.92 to 14.56) | 40.5 (38.1 to 42.3) | 72% | 25.0 |
| morytania_swamp | 81.3 (80.4 to 82.6) | 14.20 (13.34 to 14.32) | 44.8 (41.2 to 45.2) | 69% | 25.1 |
| tirannwn_forest | 60.8 (60.4 to 60.9) | 16.01 (15.45 to 16.67) | 52.7 (51.6 to 57.8) | 72% | 29.0 |
| troll_country | 70.6 (67.8 to 70.7) | 16.91 (16.03 to 16.98) | 48.0 (46.1 to 48.9) | 78% | 31.1 |
| varlamore_savannah | 65.3 (65.1 to 66.6) | 15.22 (15.14 to 16.44) | 48.3 (47.8 to 49.2) | 77% | 26.9 |
| wild lands | 85.9 (82.7 to 87.4) | 14.49 (14.27 to 16.77) | 43.3 (42.7 to 52.0) | 69% | 25.3 |
| wilderness | 84.0 (79.6 to 84.9) | 14.37 (13.80 to 14.87) | 48.6 (47.5 to 49.4) | 74% | 25.2 |
| wilderness_volcanic | 65.2 (64.6 to 66.3) | 17.65 (15.32 to 17.94) | 49.8 (46.7 to 52.2) | 73% | 28.0 |

### Work by stage, ms per chunk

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

### Features of all lands, average ms per chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.146 | 0.19 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.082 | 0.17 in fremennik_icelands |
| wildycraft:ore_gravel | 0.070 | 0.09 in tirannwn_forest |
| wildycraft:ore_coal | 0.051 | 0.06 in troll_country |
| wildycraft:grove_tirannwn | 0.049 | 1.13 in tirannwn_forest |
| wildycraft:war_craters | 0.036 | 0.59 in wilderness_volcanic |
| wildycraft:troll_rock | 0.035 | 0.49 in fremennik_peaks |
| minecraft:patch_grass_jungle | 0.033 | 0.23 in fossil_valley |
| wildycraft:grove_kandarin | 0.028 | 0.53 in kandarin_woodlands |
| wildycraft:spring_water | 0.027 | 0.03 in troll_country |
| wildycraft:lava_crack | 0.027 | 0.31 in wilderness |
| wildycraft:grove_karamja_jungle | 0.026 | 0.41 in karamja_jungle |
| wildycraft:ore_iron | 0.026 | 0.03 in fremennik_peaks |
| wildycraft:fossil_island | 0.022 | 0.28 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.021 | 0.14 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.020 | 0.47 in misthalin_woods |
| wildycraft:lava_river | 0.019 | 0.23 in wilderness_volcanic |
| wildycraft:warzone | 0.017 | 0.23 in wilderness |
| wildycraft:lake_water | 0.017 | 0.04 in misthalin_plains |
| wildycraft:grove_karamja_undergrowth | 0.016 | 0.24 in karamja_jungle |
| wildycraft:snow_drift | 0.015 | 0.12 in fremennik_peaks |
| wildycraft:crater_lava | 0.013 | 0.16 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.012 | 0.22 in gielinor_ocean |
| wildycraft:spring_lava | 0.011 | 0.01 in troll_country |
| wildycraft:ore_copper | 0.011 | 0.01 in misthalin_woods |
| wildycraft:ore_redstone | 0.010 | 0.01 in tirannwn_forest |
| minecraft:patch_grass_savanna | 0.009 | 0.17 in varlamore_savannah |
| minecraft:patch_grass_plain | 0.009 | 0.10 in misthalin_plains |
| wildycraft:grove_morytania_forest | 0.009 | 0.21 in morytania_forest |
| minecraft:patch_grass_normal | 0.009 | 0.07 in morytania_forest |

## neoforge:1.21.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per chunk | CPU ms per finished chunk | serial thread busy | MB per finished chunk |
|---|---|---|---|---|---|
| **Gielinor, all lands** | 75.8 (75.7 to 76.9) | 15.49 (15.11 to 15.50) | 46.4 (45.7 to 46.8) | 70% | 30.5 |
| **Overworld** | 39.8 (39.6 to 40.2) | 32.59 (30.88 to 33.11) | 92.9 (88.3 to 93.9) | 72% | 30.3 |
| Gielinor, 20 x 20 chunks | 145.3 (142.0 to 145.5) | 13.67 (13.52 to 14.66) | 23.4 (23.0 to 26.8) | 71% | 17.7 |
| Overworld, 20 x 20 chunks | 83.6 (83.3 to 84.1) | 24.65 (24.02 to 25.03) | 41.2 (39.8 to 41.8) | 70% | 15.9 |
| fossil_mushroom_forest | 76.9 (75.8 to 77.2) | 14.97 (14.19 to 15.01) | 46.1 (45.8 to 47.2) | 67% | 30.2 |
| fossil_tar_swamp | 92.8 (88.4 to 95.0) | 15.11 (14.35 to 16.71) | 48.8 (41.9 to 50.6) | 64% | 28.6 |
| fossil_valley | 77.2 (75.2 to 78.4) | 14.46 (13.81 to 14.61) | 42.3 (41.7 to 44.8) | 71% | 30.2 |
| fremennik_icelands | 66.0 (63.7 to 66.0) | 15.78 (15.25 to 17.37) | 46.1 (45.2 to 47.3) | 75% | 31.1 |
| fremennik_peaks | 65.1 (62.8 to 65.4) | 16.38 (15.88 to 17.39) | 54.2 (47.2 to 58.1) | 80% | 33.8 |
| gielinor_beach | 93.7 (92.0 to 94.1) | 12.96 (12.27 to 13.17) | 37.7 (35.8 to 38.8) | 66% | 28.4 |
| gielinor_ocean | 156.5 (141.0 to 157.6) | 11.17 (10.37 to 11.42) | 31.6 (30.0 to 40.9) | 50% | 25.0 |
| gielinor_river | 90.5 (89.5 to 93.8) | 14.15 (13.97 to 15.69) | 44.4 (39.2 to 48.8) | 70% | 28.4 |
| kandarin_woodlands | 73.1 (70.4 to 74.3) | 14.42 (14.29 to 16.56) | 44.4 (43.9 to 47.5) | 71% | 30.0 |
| karamja_jungle | 74.8 (73.8 to 80.0) | 17.13 (14.23 to 17.42) | 49.4 (40.8 to 51.9) | 69% | 30.5 |
| karamja_volcano | 69.2 (67.0 to 72.6) | 16.10 (14.91 to 16.75) | 48.9 (42.7 to 49.5) | 76% | 33.8 |
| kharidian_desert | 76.5 (73.1 to 80.2) | 14.88 (13.71 to 17.48) | 42.8 (39.2 to 52.5) | 71% | 30.4 |
| kharidian_oasis | 84.8 (84.2 to 85.7) | 13.86 (13.13 to 14.10) | 42.3 (37.7 to 46.1) | 70% | 29.1 |
| misthalin_plains | 67.2 (66.9 to 69.9) | 17.34 (16.23 to 18.76) | 56.6 (48.0 to 56.7) | 68% | 31.9 |
| misthalin_woods | 77.5 (77.1 to 77.6) | 15.48 (14.03 to 15.76) | 45.6 (41.6 to 47.0) | 66% | 29.9 |
| morytania_forest | 94.1 (89.3 to 95.5) | 13.60 (13.44 to 15.75) | 40.9 (38.6 to 45.6) | 72% | 29.2 |
| morytania_swamp | 79.9 (77.4 to 80.7) | 14.55 (13.75 to 14.80) | 43.1 (41.9 to 44.8) | 69% | 29.6 |
| tirannwn_forest | 59.0 (57.1 to 59.9) | 17.68 (16.28 to 18.11) | 53.9 (53.3 to 54.5) | 70% | 33.0 |
| troll_country | 67.2 (62.3 to 71.6) | 18.76 (15.90 to 20.52) | 50.9 (43.6 to 59.1) | 75% | 34.7 |
| varlamore_savannah | 64.8 (62.6 to 65.4) | 15.50 (15.33 to 15.67) | 46.6 (45.0 to 47.5) | 76% | 31.3 |
| wild lands | 83.9 (78.7 to 85.1) | 15.14 (15.02 to 18.18) | 44.2 (43.0 to 52.5) | 68% | 29.4 |
| wilderness | 77.7 (69.6 to 81.0) | 15.54 (14.22 to 17.83) | 47.5 (46.7 to 66.2) | 72% | 29.4 |
| wilderness_volcanic | 62.4 (61.2 to 63.9) | 17.55 (16.43 to 18.54) | 53.1 (47.8 to 54.8) | 73% | 32.2 |

### Work by stage, ms per chunk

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

### Features of all lands, average ms per chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.142 | 0.19 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.086 | 0.18 in fremennik_icelands |
| wildycraft:ore_gravel | 0.069 | 0.09 in tirannwn_forest |
| wildycraft:grove_tirannwn | 0.053 | 1.23 in tirannwn_forest |
| wildycraft:ore_coal | 0.050 | 0.06 in fremennik_peaks |
| wildycraft:war_craters | 0.041 | 0.66 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.037 | 0.25 in fossil_valley |
| wildycraft:troll_rock | 0.036 | 0.51 in fremennik_peaks |
| wildycraft:lava_crack | 0.031 | 0.38 in wilderness |
| wildycraft:grove_kandarin | 0.030 | 0.58 in kandarin_woodlands |
| wildycraft:spring_water | 0.029 | 0.03 in fremennik_peaks |
| wildycraft:grove_karamja_jungle | 0.029 | 0.45 in karamja_jungle |
| wildycraft:ore_iron | 0.026 | 0.03 in fremennik_peaks |
| wildycraft:fossil_island | 0.024 | 0.30 in fossil_mushroom_forest |
| wildycraft:lava_river | 0.021 | 0.26 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.021 | 0.49 in misthalin_woods |
| wildycraft:ore_emerald | 0.021 | 0.13 in wilderness_volcanic |
| wildycraft:warzone | 0.019 | 0.28 in wilderness |
| wildycraft:lake_water | 0.019 | 0.05 in fremennik_icelands |
| wildycraft:grove_karamja_undergrowth | 0.017 | 0.26 in karamja_jungle |
| wildycraft:snow_drift | 0.015 | 0.12 in fremennik_icelands |
| wildycraft:crater_lava | 0.015 | 0.18 in wilderness_volcanic |
| wildycraft:spring_lava | 0.012 | 0.01 in fremennik_peaks |
| minecraft:seagrass_normal | 0.011 | 0.22 in gielinor_ocean |
| wildycraft:lake_lava | 0.011 | 0.03 in gielinor_beach |
| wildycraft:ore_copper | 0.010 | 0.01 in misthalin_woods |
| minecraft:patch_grass_plain | 0.010 | 0.11 in misthalin_plains |
| minecraft:patch_grass_savanna | 0.010 | 0.18 in varlamore_savannah |
| wildycraft:grove_morytania_forest | 0.010 | 0.22 in morytania_forest |
| wildycraft:ore_redstone | 0.010 | 0.01 in wilderness |

## forge:1.20.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per chunk | CPU ms per finished chunk | serial thread busy | MB per finished chunk |
|---|---|---|---|---|---|
| **Gielinor, all lands** | 69.6 (69.0 to 70.2) | 16.68 (16.66 to 16.93) | 52.9 (52.7 to 53.1) | 71% | 31.7 |
| **Overworld** | 43.8 (43.7 to 44.5) | 28.58 (27.85 to 28.93) | 82.1 (81.2 to 85.0) | 76% | 30.0 |
| Gielinor, 20 x 20 chunks | 127.2 (126.9 to 128.2) | 16.06 (14.67 to 16.17) | 30.2 (29.1 to 30.4) | 71% | 18.6 |
| Overworld, 20 x 20 chunks | 86.7 (85.8 to 87.9) | 26.16 (24.93 to 28.73) | 44.9 (43.0 to 46.9) | 74% | 16.9 |
| fossil_mushroom_forest | 71.7 (71.2 to 71.8) | 16.72 (16.24 to 17.63) | 53.3 (51.1 to 54.1) | 68% | 31.4 |
| fossil_tar_swamp | 87.9 (86.5 to 89.0) | 13.96 (13.81 to 16.01) | 44.8 (43.0 to 47.8) | 65% | 29.8 |
| fossil_valley | 69.9 (69.9 to 70.3) | 16.42 (15.10 to 16.55) | 49.8 (49.4 to 53.1) | 71% | 31.4 |
| fremennik_icelands | 60.3 (59.1 to 61.6) | 17.61 (16.08 to 17.95) | 53.1 (52.5 to 56.1) | 75% | 32.6 |
| fremennik_peaks | 57.2 (56.8 to 58.7) | 17.42 (17.10 to 19.58) | 57.5 (53.1 to 58.1) | 77% | 35.2 |
| gielinor_beach | 84.9 (84.9 to 85.3) | 13.27 (13.26 to 16.06) | 45.0 (43.1 to 47.0) | 66% | 29.8 |
| gielinor_ocean | 142.2 (137.0 to 146.8) | 11.39 (11.21 to 11.73) | 35.2 (35.0 to 40.8) | 46% | 26.3 |
| gielinor_river | 83.0 (82.8 to 83.6) | 15.80 (15.04 to 16.20) | 47.0 (45.9 to 47.3) | 68% | 29.8 |
| kandarin_woodlands | 67.9 (67.4 to 69.3) | 16.66 (16.65 to 17.89) | 53.4 (51.9 to 55.2) | 72% | 31.8 |
| karamja_jungle | 70.1 (70.0 to 71.6) | 17.26 (17.03 to 17.67) | 52.3 (52.3 to 52.7) | 71% | 32.0 |
| karamja_volcano | 60.9 (60.4 to 61.8) | 17.79 (16.86 to 18.48) | 56.4 (51.7 to 61.1) | 75% | 35.2 |
| kharidian_desert | 67.2 (66.6 to 68.2) | 17.23 (16.99 to 17.24) | 52.2 (51.2 to 56.4) | 71% | 31.9 |
| kharidian_oasis | 77.4 (77.2 to 79.2) | 15.83 (14.49 to 16.91) | 48.1 (44.5 to 50.2) | 70% | 30.5 |
| misthalin_plains | 62.3 (61.5 to 63.5) | 18.51 (18.17 to 19.63) | 59.5 (56.9 to 66.2) | 68% | 33.5 |
| misthalin_woods | 72.2 (70.7 to 72.8) | 16.61 (16.24 to 16.68) | 54.8 (51.7 to 59.2) | 70% | 31.5 |
| morytania_forest | 78.1 (76.4 to 82.8) | 15.26 (14.92 to 16.86) | 49.5 (45.3 to 50.0) | 67% | 30.5 |
| morytania_swamp | 72.6 (69.0 to 73.0) | 16.58 (16.26 to 17.08) | 52.7 (51.2 to 55.2) | 68% | 30.9 |
| tirannwn_forest | 55.9 (55.3 to 55.9) | 18.57 (17.52 to 18.72) | 60.8 (55.0 to 61.4) | 73% | 34.3 |
| troll_country | 59.6 (58.5 to 60.2) | 18.47 (17.60 to 19.96) | 56.4 (55.2 to 57.7) | 75% | 36.0 |
| varlamore_savannah | 58.7 (57.4 to 59.4) | 17.95 (17.91 to 19.13) | 57.5 (57.0 to 64.2) | 74% | 32.6 |
| wild lands | 75.2 (72.1 to 77.2) | 18.34 (16.98 to 18.99) | 60.0 (53.8 to 60.6) | 67% | 30.8 |
| wilderness | 72.2 (64.6 to 74.5) | 16.49 (15.99 to 18.02) | 56.1 (53.4 to 65.0) | 71% | 30.7 |
| wilderness_volcanic | 58.5 (57.3 to 58.8) | 18.24 (18.18 to 19.43) | 56.2 (53.4 to 59.5) | 76% | 33.2 |

### Work by stage, ms per chunk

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

### Features of all lands, average ms per chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.143 | 0.20 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.091 | 0.18 in fremennik_icelands |
| wildycraft:ore_gravel | 0.068 | 0.09 in tirannwn_forest |
| wildycraft:grove_tirannwn | 0.053 | 1.22 in tirannwn_forest |
| wildycraft:ore_coal | 0.049 | 0.06 in troll_country |
| wildycraft:war_craters | 0.039 | 0.65 in wilderness_volcanic |
| minecraft:patch_grass_jungle | 0.038 | 0.26 in fossil_valley |
| wildycraft:troll_rock | 0.032 | 0.46 in fremennik_peaks |
| wildycraft:grove_kandarin | 0.030 | 0.57 in kandarin_woodlands |
| wildycraft:lava_crack | 0.029 | 0.34 in wilderness |
| wildycraft:grove_karamja_jungle | 0.028 | 0.44 in karamja_jungle |
| wildycraft:spring_water | 0.026 | 0.03 in troll_country |
| wildycraft:ore_iron | 0.026 | 0.03 in fremennik_peaks |
| wildycraft:fossil_island | 0.025 | 0.31 in fossil_mushroom_forest |
| wildycraft:trees_misthalin_woods | 0.022 | 0.52 in misthalin_woods |
| wildycraft:lava_river | 0.021 | 0.25 in wilderness_volcanic |
| wildycraft:lake_water | 0.019 | 0.05 in fremennik_icelands |
| wildycraft:ore_emerald | 0.019 | 0.11 in wilderness_volcanic |
| wildycraft:warzone | 0.017 | 0.24 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.016 | 0.26 in karamja_jungle |
| wildycraft:snow_drift | 0.015 | 0.12 in fremennik_peaks |
| wildycraft:crater_lava | 0.014 | 0.17 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.011 | 0.21 in gielinor_ocean |
| wildycraft:lake_lava | 0.011 | 0.03 in gielinor_beach |
| minecraft:patch_grass_plain | 0.011 | 0.11 in misthalin_plains |
| wildycraft:spring_lava | 0.010 | 0.01 in fremennik_peaks |
| minecraft:patch_grass_savanna | 0.010 | 0.19 in varlamore_savannah |
| wildycraft:ore_copper | 0.010 | 0.01 in fremennik_peaks |
| minecraft:patch_grass_normal | 0.010 | 0.08 in morytania_forest |
| wildycraft:ore_redstone | 0.010 | 0.01 in fremennik_peaks |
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
