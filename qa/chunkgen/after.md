# After two rounds of changes (7f1a68a8, 2026-12-26)

See [Random lands](random-lands.md) for the newer measurements on both sides of the world generation change.

Same machine and settings as [before.md](before.md). Finished chunks per second in all lands, and work per finished chunk:

| | 26.1.2 | 1.21.1 | 1.20.1 |
|---|---|---|---|
| before | 77.5, 40.89 ms | 76.3, 41.16 ms | 69.3, 44.53 ms |
| shared terrain copies and biome columns (730709d7) | 89.2, 23.60 ms | 86.5, 24.40 ms | 78.1, 24.97 ms |
| and the four smaller changes (7f1a68a8) | 97.2, 21.89 ms | 96.0, 22.08 ms | 85.4, 22.49 ms |
| serial limit, before and now | 109, 123 | 109, 123 | 98, 113 |

The four smaller changes, each measured on its own:

- The carvers' biome lookup remembers the terrain's last values: carving takes 1.03 instead of 1.68 to 1.78 ms per finished chunk, all
  of it on the serial thread. This gives nearly all of the round's gain in chunks per second.
- A cheap `hashCode` for the terrain functions: the biomes stage goes from 0.81 to 0.84 ms down to 0.72 to 0.78 ms. No measurable
  change in chunks per second.
- The map is measured once per column: the biomes stage goes down to 0.48 to 0.50 ms. No measurable change in chunks per second.
- Surface rules in an order that needs 11.8 instead of 15.0 tests per block: the surface stage is 3.4% faster in alternating runs of the
  old and new code on 26.1.2.

Two more ideas gave identical chunks but no more of them per second, so they are not in: a `cache_2d` around the jagged noise, and
`SingleThreadedRandomSource` in the classic carvers (0.72 instead of 0.75 ms per chunk for carving; its chunks were not compared).

[c2me.md](c2me.md) has the speed with the C2ME mod.

## neoforge:26.1.2, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 97.2 (92.7 to 98.5) | 21.89 (21.60 to 22.00) | 28.7 (28.2 to 28.7) | 8.13 (8.02 to 8.55) | 79% | 123 | 10.9 |
| **Overworld** | 42.8 (42.3 to 43.2) | 59.67 (55.51 to 60.64) | 73.2 (69.4 to 74.6) | 18.28 (17.99 to 18.51) | 78% | 55 | 24.1 |
| Gielinor, 20 x 20 chunks | 182.5 (177.8 to 182.6) | 12.28 (11.71 to 12.32) | 14.6 (14.5 to 15.3) | 4.34 (4.33 to 4.77) | 79% | 231 | 6.3 |
| Overworld, 20 x 20 chunks | 91.8 (84.6 to 92.8) | 29.89 (26.57 to 31.71) | 32.1 (30.3 to 35.0) | 8.28 (7.89 to 8.67) | 73% | 121 | 10.7 |
| fossil_mushroom_forest | 101.3 (95.1 to 102.2) | 22.97 (20.04 to 24.20) | 27.0 (25.3 to 27.0) | 7.46 (7.36 to 8.02) | 76% | 134 | 10.3 |
| fossil_tar_swamp | 125.7 (120.3 to 127.2) | 19.34 (18.56 to 21.71) | 26.6 (23.1 to 27.5) | 5.98 (5.89 to 6.04) | 74% | 167 | 9.0 |
| fossil_valley | 99.4 (98.2 to 99.5) | 21.43 (19.00 to 22.55) | 27.5 (24.5 to 27.7) | 7.85 (7.74 to 8.03) | 78% | 127 | 10.2 |
| fremennik_icelands | 81.8 (75.7 to 81.9) | 22.93 (22.55 to 25.31) | 28.0 (26.7 to 28.1) | 10.09 (10.02 to 10.90) | 83% | 99 | 11.6 |
| fremennik_peaks | 78.0 (76.8 to 82.2) | 24.33 (23.61 to 29.65) | 31.4 (29.1 to 34.1) | 10.89 (10.78 to 11.54) | 89% | 92 | 14.5 |
| gielinor_beach | 115.3 (113.3 to 118.3) | 18.65 (17.81 to 18.86) | 23.4 (22.5 to 25.3) | 6.39 (6.30 to 6.43) | 73% | 156 | 8.9 |
| gielinor_ocean | 186.0 (169.3 to 192.8) | 16.06 (15.26 to 18.82) | 21.2 (20.2 to 22.2) | 3.31 (3.28 to 3.34) | 62% | 302 | 5.5 |
| gielinor_river | 122.1 (112.1 to 124.0) | 19.92 (18.01 to 22.31) | 25.3 (24.4 to 28.0) | 6.32 (6.28 to 6.86) | 77% | 158 | 8.8 |
| kandarin_woodlands | 95.2 (89.6 to 96.0) | 19.81 (19.21 to 22.15) | 26.7 (25.2 to 28.1) | 8.25 (8.16 to 8.67) | 78% | 121 | 10.5 |
| karamja_jungle | 99.7 (93.0 to 104.6) | 22.03 (19.95 to 25.66) | 29.5 (24.4 to 30.8) | 8.37 (7.92 to 8.38) | 83% | 119 | 10.7 |
| karamja_volcano | 85.4 (81.4 to 87.7) | 23.77 (23.42 to 24.24) | 29.2 (28.8 to 32.3) | 9.48 (9.43 to 10.16) | 83% | 105 | 14.1 |
| kharidian_desert | 97.9 (97.4 to 99.7) | 20.18 (19.99 to 22.03) | 25.9 (24.8 to 31.2) | 8.12 (7.90 to 8.20) | 79% | 123 | 11.3 |
| kharidian_oasis | 112.3 (109.8 to 112.7) | 19.31 (18.72 to 21.16) | 22.8 (22.5 to 23.6) | 7.08 (7.08 to 7.18) | 79% | 141 | 9.5 |
| misthalin_plains | 83.1 (81.3 to 84.4) | 24.51 (21.46 to 25.96) | 35.9 (34.8 to 37.2) | 9.22 (9.11 to 9.22) | 77% | 109 | 12.7 |
| misthalin_woods | 104.4 (96.5 to 104.4) | 20.58 (19.97 to 20.68) | 28.8 (26.1 to 31.1) | 7.56 (7.38 to 7.82) | 77% | 132 | 10.2 |
| morytania_forest | 119.4 (118.1 to 119.4) | 20.17 (19.68 to 20.44) | 26.6 (25.2 to 27.0) | 6.96 (6.95 to 7.03) | 83% | 144 | 9.5 |
| morytania_swamp | 98.3 (88.4 to 100.6) | 20.89 (20.55 to 22.70) | 26.9 (26.4 to 28.9) | 7.79 (7.74 to 8.81) | 78% | 128 | 9.6 |
| tirannwn_forest | 71.7 (65.2 to 72.6) | 24.56 (23.00 to 27.69) | 37.8 (37.7 to 38.8) | 10.71 (10.39 to 11.54) | 75% | 93 | 13.6 |
| troll_country | 81.9 (81.8 to 87.0) | 25.59 (24.67 to 26.07) | 30.0 (29.4 to 30.5) | 10.00 (9.85 to 10.61) | 87% | 100 | 15.5 |
| varlamore_savannah | 83.0 (76.5 to 84.8) | 22.99 (22.82 to 25.46) | 30.5 (29.7 to 31.2) | 9.85 (9.55 to 10.75) | 82% | 102 | 12.0 |
| wild lands | 106.7 (101.4 to 108.8) | 20.28 (19.65 to 21.20) | 24.5 (24.1 to 26.2) | 7.48 (7.39 to 7.96) | 80% | 134 | 10.0 |
| wilderness | 98.0 (87.9 to 103.7) | 22.21 (21.65 to 27.35) | 40.9 (33.3 to 49.8) | 8.05 (8.00 to 8.59) | 79% | 124 | 9.7 |
| wilderness_volcanic | 82.2 (75.7 to 84.0) | 22.46 (21.70 to 23.87) | 29.4 (27.7 to 31.1) | 9.91 (9.67 to 10.81) | 81% | 101 | 12.5 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 1.58 | 9.25 | 5.54 | 0.95 | 1.61 | 0.03 | 0.53 | 0.32 | 2.01 |
| **Overworld** | 4.55 | 11.08 | 27.16 | 8.52 | 0.96 | 4.22 | 0.03 | 0.82 | 0.47 | 2.66 |
| Gielinor, 20 x 20 chunks | 0.02 | 0.76 | 6.19 | 2.77 | 0.54 | 0.99 | 0.03 | 0.38 | 0.09 | 0.54 |
| Overworld, 20 x 20 chunks | 0.61 | 4.43 | 16.14 | 4.80 | 0.55 | 2.31 | 0.00 | 0.85 | 0.14 | 0.67 |
| fossil_mushroom_forest | 0.02 | 1.41 | 9.04 | 5.01 | 0.87 | 1.58 | 0.01 | 0.67 | 0.67 | 3.79 |
| fossil_tar_swamp | 0.02 | 1.50 | 8.39 | 4.37 | 0.62 | 0.96 | 0.02 | 0.41 | 0.29 | 1.93 |
| fossil_valley | 0.03 | 1.35 | 9.61 | 5.07 | 1.35 | 1.40 | 0.01 | 0.63 | 0.28 | 1.73 |
| fremennik_icelands | 0.03 | 1.38 | 7.87 | 6.88 | 1.79 | 1.43 | 0.02 | 0.36 | 0.29 | 2.92 |
| fremennik_peaks | 0.02 | 1.29 | 9.00 | 7.48 | 1.40 | 1.97 | 0.03 | 0.39 | 0.30 | 1.85 |
| gielinor_beach | 0.02 | 1.44 | 8.51 | 4.40 | 0.73 | 1.20 | 0.02 | 0.37 | 0.26 | 1.72 |
| gielinor_ocean | 0.03 | 1.25 | 8.68 | 1.61 | 0.50 | 1.17 | 0.00 | 0.77 | 0.25 | 1.83 |
| gielinor_river | 0.03 | 2.13 | 7.98 | 3.96 | 1.08 | 1.25 | 0.02 | 0.63 | 0.27 | 1.73 |
| kandarin_woodlands | 0.02 | 1.25 | 7.10 | 5.28 | 1.13 | 1.81 | 0.04 | 0.72 | 0.28 | 1.83 |
| karamja_jungle | 0.02 | 1.44 | 9.14 | 5.13 | 0.68 | 2.24 | 0.02 | 0.92 | 0.27 | 1.79 |
| karamja_volcano | 0.02 | 1.39 | 10.28 | 6.68 | 0.77 | 2.07 | 0.00 | 0.48 | 0.27 | 1.79 |
| kharidian_desert | 0.03 | 1.46 | 8.33 | 6.08 | 1.03 | 0.95 | 0.03 | 0.21 | 0.28 | 1.82 |
| kharidian_oasis | 0.02 | 1.55 | 7.89 | 4.79 | 1.07 | 1.21 | 0.03 | 0.36 | 0.28 | 1.95 |
| misthalin_plains | 0.03 | 1.44 | 10.01 | 6.39 | 1.25 | 1.45 | 0.03 | 0.41 | 0.32 | 1.98 |
| misthalin_woods | 0.02 | 1.31 | 8.66 | 4.95 | 0.81 | 1.77 | 0.05 | 0.95 | 0.34 | 1.92 |
| morytania_forest | 0.03 | 1.45 | 8.85 | 4.94 | 0.68 | 1.31 | 0.02 | 0.52 | 0.28 | 1.81 |
| morytania_swamp | 0.02 | 1.44 | 9.18 | 5.11 | 1.27 | 1.38 | 0.06 | 0.41 | 0.27 | 1.79 |
| tirannwn_forest | 0.03 | 1.53 | 9.40 | 6.78 | 0.70 | 3.14 | 0.04 | 1.19 | 0.27 | 1.78 |
| troll_country | 0.03 | 1.34 | 11.53 | 7.88 | 0.46 | 1.64 | 0.01 | 0.27 | 0.28 | 1.90 |
| varlamore_savannah | 0.03 | 1.40 | 9.45 | 7.34 | 1.08 | 1.38 | 0.04 | 0.54 | 0.29 | 1.76 |
| wild lands | 0.02 | 1.58 | 8.99 | 5.43 | 0.93 | 1.05 | 0.04 | 0.30 | 0.26 | 1.85 |
| wilderness | 0.03 | 1.40 | 9.64 | 5.27 | 0.60 | 2.18 | 0.00 | 0.38 | 0.29 | 1.91 |
| wilderness_volcanic | 0.03 | 1.40 | 8.86 | 6.19 | 0.96 | 2.73 | 0.00 | 0.40 | 0.22 | 1.60 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 0.52 | 4.11 | 2.46 | 0.42 | 1.03 | 0.03 | 0.27 | 0.02 | 0.15 |
| **Overworld** | 0.27 | 3.62 | 12.07 | 3.79 | 0.43 | 2.70 | 0.03 | 0.42 | 0.03 | 0.19 |
| Gielinor, 20 x 20 chunks | 0.00 | 0.45 | 4.30 | 1.92 | 0.38 | 0.82 | 0.03 | 0.27 | 0.02 | 0.12 |
| Overworld, 20 x 20 chunks | 0.10 | 2.62 | 11.21 | 3.34 | 0.38 | 1.91 | 0.00 | 0.71 | 0.03 | 0.15 |
| fossil_mushroom_forest | 0.00 | 0.46 | 4.02 | 2.23 | 0.39 | 1.01 | 0.01 | 0.31 | 0.05 | 0.27 |
| fossil_tar_swamp | 0.00 | 0.49 | 3.73 | 1.94 | 0.28 | 0.61 | 0.02 | 0.33 | 0.02 | 0.14 |
| fossil_valley | 0.00 | 0.44 | 4.27 | 2.26 | 0.60 | 0.89 | 0.01 | 0.37 | 0.02 | 0.12 |
| fremennik_icelands | 0.00 | 0.45 | 3.50 | 3.06 | 0.80 | 0.92 | 0.02 | 0.21 | 0.02 | 0.21 |
| fremennik_peaks | 0.00 | 0.42 | 4.00 | 3.33 | 0.62 | 1.26 | 0.03 | 0.22 | 0.02 | 0.13 |
| gielinor_beach | 0.00 | 0.47 | 3.78 | 1.96 | 0.32 | 0.77 | 0.02 | 0.23 | 0.02 | 0.12 |
| gielinor_ocean | 0.00 | 0.41 | 3.86 | 0.72 | 0.22 | 0.75 | 0.00 | 0.77 | 0.02 | 0.13 |
| gielinor_river | 0.00 | 0.69 | 3.55 | 1.76 | 0.48 | 0.80 | 0.02 | 0.44 | 0.02 | 0.12 |
| kandarin_woodlands | 0.00 | 0.41 | 3.16 | 2.35 | 0.50 | 1.16 | 0.04 | 0.25 | 0.02 | 0.13 |
| karamja_jungle | 0.00 | 0.47 | 4.06 | 2.28 | 0.30 | 1.43 | 0.02 | 0.30 | 0.02 | 0.13 |
| karamja_volcano | 0.00 | 0.45 | 4.57 | 2.97 | 0.34 | 1.32 | 0.00 | 0.22 | 0.02 | 0.13 |
| kharidian_desert | 0.00 | 0.48 | 3.70 | 2.70 | 0.46 | 0.61 | 0.03 | 0.18 | 0.02 | 0.13 |
| kharidian_oasis | 0.00 | 0.51 | 3.50 | 2.13 | 0.47 | 0.77 | 0.03 | 0.19 | 0.02 | 0.14 |
| misthalin_plains | 0.00 | 0.47 | 4.45 | 2.84 | 0.55 | 0.93 | 0.03 | 0.23 | 0.02 | 0.14 |
| misthalin_woods | 0.00 | 0.43 | 3.85 | 2.20 | 0.36 | 1.13 | 0.05 | 0.33 | 0.02 | 0.14 |
| morytania_forest | 0.00 | 0.47 | 3.93 | 2.19 | 0.30 | 0.84 | 0.02 | 0.22 | 0.02 | 0.13 |
| morytania_swamp | 0.00 | 0.47 | 4.08 | 2.27 | 0.56 | 0.88 | 0.06 | 0.16 | 0.02 | 0.13 |
| tirannwn_forest | 0.00 | 0.50 | 4.18 | 3.01 | 0.31 | 2.01 | 0.04 | 0.26 | 0.02 | 0.13 |
| troll_country | 0.00 | 0.44 | 5.12 | 3.50 | 0.20 | 1.05 | 0.01 | 0.21 | 0.02 | 0.14 |
| varlamore_savannah | 0.00 | 0.46 | 4.20 | 3.26 | 0.48 | 0.88 | 0.04 | 0.30 | 0.02 | 0.13 |
| wild lands | 0.00 | 0.52 | 3.99 | 2.41 | 0.41 | 0.67 | 0.04 | 0.23 | 0.02 | 0.14 |
| wilderness | 0.00 | 0.46 | 4.28 | 2.34 | 0.27 | 1.40 | 0.00 | 0.38 | 0.02 | 0.14 |
| wilderness_volcanic | 0.00 | 0.46 | 3.94 | 2.75 | 0.43 | 1.75 | 0.00 | 0.30 | 0.02 | 0.14 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.226 | 0.30 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.130 | 0.28 in fremennik_icelands |
| wildycraft:ore_gravel | 0.109 | 0.15 in tirannwn_forest |
| wildycraft:ore_coal | 0.080 | 0.09 in fremennik_peaks |
| wildycraft:grove_tirannwn | 0.078 | 1.79 in tirannwn_forest |
| wildycraft:troll_rock | 0.055 | 0.78 in fremennik_peaks |
| minecraft:patch_grass_jungle | 0.052 | 0.36 in fossil_valley |
| wildycraft:spring_water | 0.045 | 0.05 in troll_country |
| wildycraft:grove_kandarin | 0.044 | 0.84 in kandarin_woodlands |
| wildycraft:lava_crack | 0.042 | 0.49 in wilderness |
| wildycraft:grove_karamja_jungle | 0.042 | 0.66 in karamja_jungle |
| wildycraft:ore_iron | 0.041 | 0.04 in morytania_swamp |
| wildycraft:fossil_island | 0.036 | 0.47 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.033 | 0.21 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.033 | 0.75 in misthalin_woods |
| wildycraft:lava_river | 0.030 | 0.36 in wilderness_volcanic |
| wildycraft:warzone | 0.027 | 0.38 in wilderness |
| wildycraft:lake_water | 0.027 | 0.07 in misthalin_plains |
| wildycraft:grove_karamja_undergrowth | 0.024 | 0.38 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.19 in fremennik_peaks |
| wildycraft:crater_lava | 0.021 | 0.25 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.018 | 0.35 in gielinor_ocean |
| wildycraft:spring_lava | 0.018 | 0.02 in fremennik_peaks |
| wildycraft:ore_copper | 0.017 | 0.02 in karamja_jungle |
| minecraft:patch_grass_savanna | 0.016 | 0.29 in varlamore_savannah |
| wildycraft:ore_redstone | 0.015 | 0.02 in misthalin_woods |
| wildycraft:grove_morytania_forest | 0.015 | 0.34 in morytania_forest |
| minecraft:patch_grass_plain | 0.015 | 0.16 in misthalin_plains |
| wildycraft:lake_lava | 0.014 | 0.03 in gielinor_beach |
| minecraft:patch_grass_normal | 0.014 | 0.11 in morytania_swamp |

## neoforge:1.21.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 96.0 (95.2 to 97.7) | 22.08 (21.38 to 22.39) | 27.4 (26.8 to 27.8) | 8.11 (8.03 to 8.21) | 78% | 123 | 15.9 |
| **Overworld** | 40.7 (40.4 to 41.1) | 75.31 (73.09 to 75.98) | 86.9 (85.7 to 89.6) | 17.86 (17.81 to 17.93) | 73% | 56 | 30.3 |
| Gielinor, 20 x 20 chunks | 175.4 (172.7 to 182.6) | 11.25 (11.18 to 12.08) | 15.0 (14.7 to 15.1) | 4.46 (4.41 to 4.59) | 79% | 224 | 9.5 |
| Overworld, 20 x 20 chunks | 85.1 (84.9 to 86.2) | 35.73 (35.39 to 35.74) | 38.0 (38.0 to 39.1) | 8.30 (8.16 to 8.30) | 70% | 121 | 16.0 |
| fossil_mushroom_forest | 99.2 (98.0 to 101.7) | 18.99 (18.81 to 20.23) | 25.3 (23.3 to 25.9) | 7.51 (7.38 to 7.60) | 75% | 133 | 15.7 |
| fossil_tar_swamp | 125.2 (124.8 to 128.8) | 18.57 (17.32 to 18.75) | 21.6 (19.5 to 21.7) | 5.99 (5.81 to 6.08) | 75% | 167 | 14.0 |
| fossil_valley | 99.2 (98.2 to 102.1) | 20.52 (18.66 to 21.17) | 24.2 (23.1 to 25.9) | 7.90 (7.80 to 7.94) | 78% | 127 | 15.5 |
| fremennik_icelands | 80.4 (75.1 to 81.8) | 23.99 (22.05 to 29.10) | 28.0 (27.0 to 38.4) | 10.34 (9.93 to 10.62) | 81% | 97 | 16.5 |
| fremennik_peaks | 79.4 (78.3 to 80.2) | 24.92 (23.74 to 25.57) | 29.5 (29.4 to 32.5) | 10.90 (10.70 to 10.95) | 86% | 92 | 19.2 |
| gielinor_beach | 113.9 (112.1 to 115.7) | 19.41 (19.27 to 19.98) | 23.1 (22.7 to 24.5) | 6.35 (6.31 to 6.43) | 72% | 157 | 13.8 |
| gielinor_ocean | 187.7 (187.1 to 196.3) | 16.14 (14.90 to 16.77) | 18.6 (17.7 to 19.1) | 2.80 (2.78 to 2.83) | 53% | 357 | 10.3 |
| gielinor_river | 114.9 (110.5 to 121.0) | 24.03 (23.41 to 24.99) | 31.1 (25.0 to 32.8) | 6.65 (6.45 to 6.86) | 76% | 150 | 13.7 |
| kandarin_woodlands | 93.4 (89.8 to 95.7) | 22.11 (20.37 to 24.89) | 26.2 (25.8 to 29.8) | 8.25 (8.19 to 8.38) | 78% | 121 | 15.7 |
| karamja_jungle | 96.5 (96.4 to 103.4) | 24.48 (21.41 to 26.32) | 27.2 (24.2 to 31.7) | 7.88 (7.81 to 8.21) | 79% | 127 | 15.8 |
| karamja_volcano | 85.1 (85.0 to 85.9) | 24.17 (22.99 to 25.14) | 28.4 (28.1 to 28.6) | 9.45 (9.44 to 9.60) | 81% | 106 | 19.2 |
| kharidian_desert | 94.8 (93.2 to 101.7) | 21.96 (20.13 to 22.93) | 28.3 (22.8 to 30.6) | 8.06 (7.96 to 8.27) | 77% | 124 | 16.2 |
| kharidian_oasis | 107.9 (106.7 to 109.6) | 20.48 (19.63 to 21.28) | 23.3 (23.0 to 27.2) | 7.26 (7.17 to 7.35) | 78% | 138 | 14.4 |
| misthalin_plains | 85.4 (84.0 to 86.7) | 23.61 (21.86 to 24.90) | 29.2 (26.9 to 36.7) | 8.78 (8.76 to 8.86) | 75% | 114 | 17.3 |
| misthalin_woods | 97.3 (95.0 to 98.2) | 22.58 (20.85 to 26.06) | 32.7 (24.7 to 38.4) | 7.49 (7.40 to 7.94) | 73% | 133 | 15.2 |
| morytania_forest | 123.6 (119.4 to 124.3) | 20.22 (17.43 to 21.02) | 22.3 (19.4 to 24.1) | 6.61 (6.49 to 6.80) | 81% | 151 | 14.7 |
| morytania_swamp | 98.9 (97.9 to 99.4) | 20.17 (18.70 to 21.49) | 24.5 (24.1 to 24.5) | 7.93 (7.78 to 7.98) | 78% | 126 | 15.0 |
| tirannwn_forest | 73.2 (71.2 to 74.5) | 24.24 (22.10 to 24.96) | 31.2 (31.1 to 32.2) | 10.26 (10.24 to 10.52) | 75% | 97 | 18.5 |
| troll_country | 81.7 (77.7 to 86.7) | 25.18 (22.80 to 27.45) | 32.2 (25.5 to 38.0) | 10.37 (9.84 to 10.39) | 85% | 96 | 20.2 |
| varlamore_savannah | 81.7 (79.8 to 82.4) | 22.55 (21.26 to 24.51) | 30.2 (30.0 to 32.0) | 9.92 (9.87 to 10.07) | 81% | 101 | 17.6 |
| wild lands | 105.4 (104.7 to 107.9) | 20.46 (20.29 to 21.04) | 23.3 (22.8 to 24.1) | 7.45 (7.40 to 7.60) | 80% | 134 | 15.1 |
| wilderness | 99.1 (92.6 to 105.4) | 23.71 (21.20 to 24.22) | 33.3 (29.8 to 34.8) | 8.20 (7.80 to 8.35) | 82% | 122 | 14.9 |
| wilderness_volcanic | 79.1 (77.5 to 81.8) | 23.23 (22.65 to 24.24) | 29.7 (29.2 to 32.7) | 10.17 (9.87 to 10.67) | 81% | 98 | 17.6 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 1.41 | 10.31 | 5.44 | 0.95 | 1.66 | 0.02 | 0.57 | 1.62 | 0.00 |
| **Overworld** | 4.07 | 8.83 | 45.65 | 8.41 | 1.10 | 4.25 | 0.03 | 0.88 | 1.88 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 0.77 | 5.17 | 2.81 | 0.55 | 1.06 | 0.02 | 0.42 | 0.45 | 0.00 |
| Overworld, 20 x 20 chunks | 0.74 | 4.05 | 21.85 | 4.62 | 0.66 | 2.25 | 0.00 | 0.89 | 0.64 | 0.00 |
| fossil_mushroom_forest | 0.03 | 1.39 | 7.70 | 5.00 | 0.89 | 1.65 | 0.01 | 0.75 | 1.57 | 0.00 |
| fossil_tar_swamp | 0.03 | 1.31 | 8.82 | 4.36 | 0.63 | 0.96 | 0.02 | 0.47 | 2.10 | 0.00 |
| fossil_valley | 0.03 | 1.30 | 8.98 | 5.04 | 1.35 | 1.46 | 0.01 | 0.70 | 1.51 | 0.00 |
| fremennik_icelands | 0.03 | 1.40 | 10.66 | 7.10 | 1.82 | 1.39 | 0.02 | 0.38 | 1.60 | 0.00 |
| fremennik_peaks | 0.03 | 1.36 | 10.68 | 7.44 | 1.44 | 1.95 | 0.02 | 0.36 | 1.49 | 0.00 |
| gielinor_beach | 0.03 | 1.40 | 9.63 | 4.35 | 0.75 | 1.21 | 0.02 | 0.45 | 1.56 | 0.00 |
| gielinor_ocean | 0.03 | 1.40 | 9.61 | 1.14 | 0.48 | 1.14 | 0.00 | 0.79 | 1.51 | 0.00 |
| gielinor_river | 0.03 | 1.45 | 14.01 | 4.11 | 1.11 | 1.33 | 0.03 | 0.61 | 1.46 | 0.00 |
| kandarin_woodlands | 0.03 | 1.38 | 9.94 | 5.27 | 1.14 | 1.81 | 0.03 | 0.82 | 1.57 | 0.00 |
| karamja_jungle | 0.03 | 1.42 | 12.37 | 4.92 | 0.67 | 2.26 | 0.02 | 0.99 | 1.51 | 0.00 |
| karamja_volcano | 0.03 | 1.42 | 11.21 | 6.56 | 0.75 | 2.13 | 0.00 | 0.55 | 1.57 | 0.00 |
| kharidian_desert | 0.03 | 1.62 | 10.27 | 6.01 | 1.02 | 0.98 | 0.03 | 0.22 | 1.59 | 0.00 |
| kharidian_oasis | 0.03 | 1.49 | 9.80 | 4.88 | 1.08 | 1.25 | 0.05 | 0.42 | 1.44 | 0.00 |
| misthalin_plains | 0.03 | 1.52 | 11.20 | 6.05 | 1.24 | 1.44 | 0.03 | 0.43 | 1.65 | 0.00 |
| misthalin_woods | 0.03 | 1.42 | 10.53 | 4.84 | 0.77 | 1.79 | 0.05 | 0.93 | 1.53 | 0.00 |
| morytania_forest | 0.03 | 1.33 | 9.71 | 4.62 | 0.66 | 1.29 | 0.02 | 0.55 | 1.63 | 0.00 |
| morytania_swamp | 0.03 | 1.35 | 8.83 | 5.14 | 1.25 | 1.39 | 0.05 | 0.45 | 1.51 | 0.00 |
| tirannwn_forest | 0.03 | 1.42 | 9.71 | 6.33 | 0.69 | 3.23 | 0.04 | 1.25 | 1.58 | 0.00 |
| troll_country | 0.03 | 1.33 | 11.65 | 8.17 | 0.48 | 1.66 | 0.01 | 0.29 | 1.58 | 0.00 |
| varlamore_savannah | 0.03 | 1.38 | 8.92 | 7.43 | 1.06 | 1.36 | 0.04 | 0.57 | 1.54 | 0.00 |
| wild lands | 0.03 | 1.52 | 9.59 | 5.41 | 0.92 | 1.07 | 0.04 | 0.27 | 1.76 | 0.00 |
| wilderness | 0.03 | 1.48 | 9.68 | 5.17 | 0.62 | 2.21 | 0.00 | 0.39 | 1.51 | 0.00 |
| wilderness_volcanic | 0.03 | 1.43 | 9.90 | 6.20 | 1.00 | 2.92 | 0.00 | 0.49 | 1.52 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 0.46 | 4.58 | 2.42 | 0.42 | 1.06 | 0.02 | 0.27 | 0.11 | 0.00 |
| **Overworld** | 0.24 | 2.88 | 20.29 | 3.74 | 0.49 | 2.72 | 0.03 | 0.41 | 0.14 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.00 | 0.46 | 3.59 | 1.95 | 0.38 | 0.88 | 0.02 | 0.28 | 0.11 | 0.00 |
| Overworld, 20 x 20 chunks | 0.12 | 2.40 | 15.17 | 3.21 | 0.46 | 1.86 | 0.00 | 0.57 | 0.14 | 0.00 |
| fossil_mushroom_forest | 0.00 | 0.45 | 3.42 | 2.22 | 0.40 | 1.06 | 0.01 | 0.27 | 0.11 | 0.00 |
| fossil_tar_swamp | 0.00 | 0.43 | 3.92 | 1.94 | 0.28 | 0.61 | 0.02 | 0.32 | 0.15 | 0.00 |
| fossil_valley | 0.00 | 0.43 | 3.99 | 2.24 | 0.60 | 0.93 | 0.01 | 0.33 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 0.46 | 4.74 | 3.16 | 0.81 | 0.89 | 0.02 | 0.25 | 0.11 | 0.00 |
| fremennik_peaks | 0.00 | 0.44 | 4.75 | 3.30 | 0.64 | 1.25 | 0.02 | 0.25 | 0.12 | 0.00 |
| gielinor_beach | 0.00 | 0.46 | 4.28 | 1.94 | 0.34 | 0.77 | 0.02 | 0.28 | 0.11 | 0.00 |
| gielinor_ocean | 0.00 | 0.46 | 4.27 | 0.50 | 0.21 | 0.73 | 0.00 | 0.59 | 0.11 | 0.00 |
| gielinor_river | 0.00 | 0.47 | 6.23 | 1.83 | 0.49 | 0.85 | 0.03 | 0.42 | 0.11 | 0.00 |
| kandarin_woodlands | 0.00 | 0.45 | 4.42 | 2.34 | 0.51 | 1.16 | 0.03 | 0.30 | 0.11 | 0.00 |
| karamja_jungle | 0.00 | 0.46 | 5.50 | 2.19 | 0.30 | 1.45 | 0.02 | 0.31 | 0.11 | 0.00 |
| karamja_volcano | 0.00 | 0.46 | 4.98 | 2.92 | 0.34 | 1.36 | 0.00 | 0.20 | 0.11 | 0.00 |
| kharidian_desert | 0.00 | 0.53 | 4.56 | 2.67 | 0.45 | 0.63 | 0.03 | 0.17 | 0.11 | 0.00 |
| kharidian_oasis | 0.00 | 0.49 | 4.36 | 2.17 | 0.48 | 0.80 | 0.05 | 0.23 | 0.10 | 0.00 |
| misthalin_plains | 0.00 | 0.50 | 4.98 | 2.69 | 0.55 | 0.92 | 0.03 | 0.24 | 0.12 | 0.00 |
| misthalin_woods | 0.00 | 0.46 | 4.68 | 2.15 | 0.34 | 1.14 | 0.05 | 0.33 | 0.12 | 0.00 |
| morytania_forest | 0.00 | 0.43 | 4.32 | 2.05 | 0.29 | 0.83 | 0.02 | 0.24 | 0.12 | 0.00 |
| morytania_swamp | 0.00 | 0.44 | 3.92 | 2.28 | 0.55 | 0.89 | 0.05 | 0.15 | 0.11 | 0.00 |
| tirannwn_forest | 0.00 | 0.46 | 4.32 | 2.81 | 0.31 | 2.06 | 0.04 | 0.26 | 0.11 | 0.00 |
| troll_country | 0.00 | 0.44 | 5.18 | 3.63 | 0.21 | 1.06 | 0.01 | 0.17 | 0.12 | 0.00 |
| varlamore_savannah | 0.00 | 0.45 | 3.97 | 3.30 | 0.47 | 0.87 | 0.04 | 0.30 | 0.11 | 0.00 |
| wild lands | 0.00 | 0.49 | 4.26 | 2.40 | 0.41 | 0.69 | 0.04 | 0.20 | 0.13 | 0.00 |
| wilderness | 0.00 | 0.48 | 4.30 | 2.30 | 0.27 | 1.41 | 0.00 | 0.29 | 0.11 | 0.00 |
| wilderness_volcanic | 0.00 | 0.47 | 4.40 | 2.75 | 0.44 | 1.87 | 0.00 | 0.30 | 0.11 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.225 | 0.29 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.132 | 0.26 in fremennik_icelands |
| wildycraft:ore_gravel | 0.107 | 0.14 in tirannwn_forest |
| wildycraft:ore_coal | 0.079 | 0.09 in fremennik_peaks |
| wildycraft:grove_tirannwn | 0.079 | 1.81 in tirannwn_forest |
| minecraft:patch_grass_jungle | 0.056 | 0.37 in fossil_valley |
| wildycraft:troll_rock | 0.055 | 0.78 in fremennik_peaks |
| wildycraft:spring_water | 0.045 | 0.05 in troll_country |
| wildycraft:grove_kandarin | 0.043 | 0.83 in kandarin_woodlands |
| wildycraft:lava_crack | 0.043 | 0.50 in wilderness |
| wildycraft:grove_karamja_jungle | 0.041 | 0.65 in karamja_jungle |
| wildycraft:ore_iron | 0.040 | 0.04 in morytania_swamp |
| wildycraft:fossil_island | 0.037 | 0.48 in fossil_mushroom_forest |
| wildycraft:ore_emerald | 0.034 | 0.22 in wilderness_volcanic |
| wildycraft:lava_river | 0.033 | 0.40 in wilderness_volcanic |
| wildycraft:trees_misthalin_woods | 0.032 | 0.74 in misthalin_woods |
| wildycraft:lake_water | 0.029 | 0.08 in fremennik_icelands |
| wildycraft:warzone | 0.028 | 0.40 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.025 | 0.39 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.19 in fremennik_peaks |
| wildycraft:crater_lava | 0.023 | 0.28 in wilderness_volcanic |
| wildycraft:spring_lava | 0.018 | 0.02 in fremennik_peaks |
| minecraft:seagrass_normal | 0.017 | 0.34 in gielinor_ocean |
| wildycraft:ore_copper | 0.017 | 0.02 in misthalin_woods |
| wildycraft:lake_lava | 0.016 | 0.04 in gielinor_beach |
| minecraft:patch_grass_savanna | 0.015 | 0.28 in varlamore_savannah |
| minecraft:patch_grass_plain | 0.015 | 0.16 in misthalin_plains |
| wildycraft:ore_redstone | 0.015 | 0.02 in tirannwn_forest |
| wildycraft:grove_morytania_forest | 0.015 | 0.34 in morytania_forest |
| minecraft:patch_grass_normal | 0.014 | 0.12 in morytania_swamp |

## forge:1.20.1, 3 runs, median (lowest to highest)

| | finished chunks per second | work, ms per finished chunk | CPU ms per finished chunk | serial work, ms per finished chunk | serial thread busy | serial limit, chunks per second | MB per finished chunk |
|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 85.4 (81.0 to 87.0) | 22.49 (21.80 to 23.43) | 30.4 (29.3 to 32.9) | 8.88 (8.67 to 9.20) | 75% | 113 | 17.5 |
| **Overworld** | 41.4 (41.0 to 42.7) | 71.03 (69.87 to 71.40) | 86.5 (83.9 to 88.3) | 18.24 (17.67 to 18.62) | 76% | 55 | 30.0 |
| Gielinor, 20 x 20 chunks | 157.4 (148.8 to 160.0) | 12.85 (12.30 to 13.23) | 17.4 (16.4 to 19.8) | 4.91 (4.79 to 5.00) | 77% | 204 | 10.5 |
| Overworld, 20 x 20 chunks | 86.1 (83.1 to 86.8) | 37.97 (36.91 to 41.94) | 44.7 (43.0 to 46.5) | 8.64 (8.44 to 8.69) | 73% | 116 | 16.9 |
| fossil_mushroom_forest | 90.4 (86.7 to 91.7) | 20.82 (19.50 to 22.40) | 29.2 (26.2 to 34.4) | 8.05 (7.99 to 8.71) | 73% | 124 | 17.0 |
| fossil_tar_swamp | 110.2 (107.7 to 111.7) | 18.02 (17.59 to 19.42) | 24.8 (22.7 to 27.7) | 6.60 (6.33 to 6.83) | 71% | 152 | 15.4 |
| fossil_valley | 85.3 (79.0 to 90.3) | 19.89 (19.37 to 22.12) | 29.8 (25.2 to 33.0) | 8.57 (8.40 to 9.65) | 76% | 117 | 17.0 |
| fremennik_icelands | 71.8 (67.4 to 73.5) | 23.96 (23.61 to 25.30) | 32.0 (30.3 to 34.2) | 11.13 (10.68 to 11.53) | 78% | 90 | 18.2 |
| fremennik_peaks | 67.4 (64.0 to 69.2) | 26.51 (26.08 to 32.04) | 34.2 (33.8 to 40.3) | 12.14 (11.79 to 12.47) | 82% | 82 | 20.8 |
| gielinor_beach | 101.6 (92.1 to 106.3) | 18.97 (18.88 to 21.85) | 25.0 (24.5 to 28.9) | 6.87 (6.71 to 7.41) | 70% | 146 | 15.4 |
| gielinor_ocean | 180.3 (155.7 to 183.9) | 18.32 (13.70 to 18.36) | 20.9 (18.3 to 26.6) | 2.73 (2.62 to 3.14) | 49% | 367 | 11.9 |
| gielinor_river | 105.3 (103.1 to 110.0) | 20.61 (19.46 to 21.20) | 25.5 (24.4 to 25.8) | 7.07 (6.80 to 7.11) | 73% | 142 | 15.3 |
| kandarin_woodlands | 82.9 (81.7 to 84.5) | 23.10 (22.85 to 23.45) | 31.1 (28.4 to 31.9) | 9.25 (9.06 to 9.36) | 77% | 108 | 17.5 |
| karamja_jungle | 89.3 (89.1 to 90.3) | 21.77 (21.55 to 21.78) | 28.4 (27.5 to 30.6) | 8.49 (8.48 to 8.54) | 76% | 118 | 17.6 |
| karamja_volcano | 72.1 (67.1 to 74.2) | 25.36 (23.03 to 26.87) | 33.9 (29.5 to 42.0) | 10.95 (10.60 to 11.66) | 79% | 91 | 20.9 |
| kharidian_desert | 84.3 (81.0 to 86.3) | 22.09 (21.36 to 22.39) | 28.8 (27.8 to 33.9) | 8.82 (8.77 to 8.95) | 74% | 113 | 17.9 |
| kharidian_oasis | 95.7 (95.2 to 97.1) | 22.78 (21.42 to 23.57) | 29.7 (27.5 to 29.8) | 8.04 (7.77 to 8.12) | 77% | 124 | 16.1 |
| misthalin_plains | 77.2 (72.1 to 77.5) | 24.90 (23.02 to 25.45) | 35.8 (33.1 to 38.6) | 9.77 (9.64 to 10.36) | 75% | 102 | 19.0 |
| misthalin_woods | 86.6 (85.3 to 89.5) | 22.10 (21.76 to 24.34) | 34.2 (31.9 to 34.5) | 8.18 (8.09 to 8.44) | 72% | 122 | 17.1 |
| morytania_forest | 101.4 (98.9 to 103.9) | 20.23 (20.04 to 23.24) | 27.7 (26.1 to 28.6) | 7.23 (7.15 to 7.42) | 73% | 138 | 16.1 |
| morytania_swamp | 88.2 (78.4 to 88.3) | 20.73 (20.54 to 23.05) | 28.3 (27.0 to 31.2) | 8.44 (8.23 to 9.10) | 73% | 118 | 16.5 |
| tirannwn_forest | 66.4 (60.7 to 68.0) | 24.95 (24.22 to 30.10) | 37.2 (33.9 to 42.0) | 11.71 (11.34 to 11.81) | 77% | 85 | 20.0 |
| troll_country | 70.6 (65.2 to 71.0) | 27.44 (26.11 to 27.79) | 34.8 (34.7 to 38.0) | 11.42 (11.32 to 11.90) | 80% | 88 | 21.6 |
| varlamore_savannah | 76.1 (71.0 to 76.2) | 22.78 (21.81 to 26.38) | 31.2 (29.4 to 35.3) | 10.38 (10.33 to 10.65) | 79% | 96 | 19.1 |
| wild lands | 92.2 (87.9 to 95.5) | 21.13 (20.79 to 22.81) | 30.9 (27.7 to 31.7) | 8.28 (7.98 to 8.51) | 76% | 121 | 16.7 |
| wilderness | 86.8 (85.4 to 89.5) | 21.28 (21.27 to 21.38) | 34.1 (33.0 to 38.4) | 8.49 (8.12 to 8.71) | 74% | 118 | 16.3 |
| wilderness_volcanic | 71.7 (64.3 to 74.3) | 25.58 (24.70 to 26.45) | 33.9 (32.8 to 35.0) | 11.42 (10.58 to 11.97) | 79% | 88 | 19.0 |

### Work by stage, ms per finished chunk

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.03 | 1.43 | 9.79 | 6.24 | 0.92 | 1.65 | 0.03 | 0.67 | 1.74 | 0.00 |
| **Overworld** | 3.04 | 9.51 | 40.26 | 9.85 | 1.24 | 4.02 | 0.04 | 1.16 | 1.86 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.02 | 0.80 | 5.97 | 3.18 | 0.53 | 1.13 | 0.04 | 0.53 | 0.53 | 0.00 |
| Overworld, 20 x 20 chunks | 0.46 | 4.02 | 23.86 | 5.33 | 0.67 | 2.06 | 0.01 | 1.13 | 0.62 | 0.00 |
| fossil_mushroom_forest | 0.03 | 1.43 | 8.92 | 5.52 | 0.84 | 1.64 | 0.02 | 0.82 | 1.70 | 0.00 |
| fossil_tar_swamp | 0.04 | 1.34 | 7.73 | 4.86 | 0.63 | 0.96 | 0.03 | 0.54 | 1.66 | 0.00 |
| fossil_valley | 0.03 | 1.32 | 7.68 | 5.72 | 1.32 | 1.53 | 0.03 | 0.82 | 1.54 | 0.00 |
| fremennik_icelands | 0.03 | 1.39 | 9.61 | 7.87 | 1.75 | 1.45 | 0.03 | 0.47 | 1.82 | 0.00 |
| fremennik_peaks | 0.04 | 1.43 | 10.88 | 8.83 | 1.37 | 1.88 | 0.03 | 0.41 | 1.79 | 0.00 |
| gielinor_beach | 0.03 | 1.37 | 8.91 | 4.89 | 0.72 | 1.20 | 0.02 | 0.52 | 1.80 | 0.00 |
| gielinor_ocean | 0.03 | 1.35 | 9.43 | 1.21 | 0.45 | 1.03 | 0.01 | 0.98 | 1.64 | 0.00 |
| gielinor_river | 0.03 | 1.43 | 9.82 | 4.56 | 1.03 | 1.29 | 0.03 | 0.69 | 1.53 | 0.00 |
| kandarin_woodlands | 0.04 | 1.51 | 9.67 | 6.02 | 1.14 | 1.90 | 0.05 | 1.06 | 1.72 | 0.00 |
| karamja_jungle | 0.03 | 1.43 | 9.15 | 5.45 | 0.66 | 2.34 | 0.03 | 1.09 | 1.62 | 0.00 |
| karamja_volcano | 0.04 | 1.49 | 10.51 | 7.87 | 0.78 | 2.25 | 0.02 | 0.60 | 1.68 | 0.00 |
| kharidian_desert | 0.04 | 1.51 | 10.01 | 6.74 | 0.99 | 1.06 | 0.05 | 0.25 | 1.58 | 0.00 |
| kharidian_oasis | 0.03 | 1.53 | 9.60 | 5.40 | 1.05 | 1.24 | 0.07 | 0.63 | 1.51 | 0.00 |
| misthalin_plains | 0.04 | 1.41 | 11.12 | 7.03 | 1.18 | 1.49 | 0.05 | 0.55 | 1.78 | 0.00 |
| misthalin_woods | 0.04 | 1.45 | 9.35 | 5.47 | 0.76 | 1.86 | 0.08 | 1.19 | 1.70 | 0.00 |
| morytania_forest | 0.03 | 1.45 | 9.40 | 5.13 | 0.67 | 1.33 | 0.02 | 0.60 | 1.56 | 0.00 |
| morytania_swamp | 0.04 | 1.38 | 8.79 | 5.70 | 1.24 | 1.39 | 0.07 | 0.55 | 1.84 | 0.00 |
| tirannwn_forest | 0.04 | 1.42 | 8.75 | 7.47 | 0.70 | 3.36 | 0.05 | 1.48 | 1.62 | 0.00 |
| troll_country | 0.04 | 1.43 | 12.43 | 9.32 | 0.46 | 1.63 | 0.02 | 0.31 | 1.65 | 0.00 |
| varlamore_savannah | 0.03 | 1.35 | 8.57 | 7.86 | 1.04 | 1.44 | 0.05 | 0.64 | 1.63 | 0.00 |
| wild lands | 0.04 | 1.43 | 9.59 | 6.12 | 0.91 | 1.10 | 0.05 | 0.33 | 1.88 | 0.00 |
| wilderness | 0.04 | 1.48 | 9.45 | 5.67 | 0.57 | 2.20 | 0.01 | 0.40 | 1.49 | 0.00 |
| wilderness_volcanic | 0.04 | 1.48 | 10.53 | 7.54 | 0.93 | 2.90 | 0.01 | 0.55 | 1.62 | 0.00 |

### Average of each stage, ms for one chunk, finished or not

| | structures | biomes | noise | surface | carvers | features | mobs | light | save | write |
|---|---|---|---|---|---|---|---|---|---|---|
| **Gielinor, all lands** | 0.00 | 0.47 | 4.35 | 2.77 | 0.41 | 1.06 | 0.03 | 0.25 | 0.12 | 0.00 |
| **Overworld** | 0.18 | 3.10 | 17.89 | 4.38 | 0.55 | 2.57 | 0.04 | 0.39 | 0.14 | 0.00 |
| Gielinor, 20 x 20 chunks | 0.00 | 0.47 | 4.15 | 2.21 | 0.37 | 0.93 | 0.04 | 0.30 | 0.12 | 0.00 |
| Overworld, 20 x 20 chunks | 0.07 | 2.38 | 16.57 | 3.70 | 0.47 | 1.71 | 0.01 | 0.81 | 0.15 | 0.00 |
| fossil_mushroom_forest | 0.00 | 0.47 | 3.96 | 2.45 | 0.37 | 1.05 | 0.02 | 0.31 | 0.12 | 0.00 |
| fossil_tar_swamp | 0.00 | 0.44 | 3.43 | 2.16 | 0.28 | 0.61 | 0.03 | 0.28 | 0.12 | 0.00 |
| fossil_valley | 0.00 | 0.43 | 3.41 | 2.54 | 0.59 | 0.98 | 0.03 | 0.31 | 0.11 | 0.00 |
| fremennik_icelands | 0.00 | 0.45 | 4.27 | 3.50 | 0.78 | 0.93 | 0.03 | 0.20 | 0.13 | 0.00 |
| fremennik_peaks | 0.00 | 0.47 | 4.83 | 3.92 | 0.61 | 1.21 | 0.03 | 0.19 | 0.13 | 0.00 |
| gielinor_beach | 0.00 | 0.45 | 3.96 | 2.17 | 0.32 | 0.77 | 0.02 | 0.24 | 0.13 | 0.00 |
| gielinor_ocean | 0.00 | 0.44 | 4.19 | 0.54 | 0.20 | 0.66 | 0.01 | 0.58 | 0.12 | 0.00 |
| gielinor_river | 0.00 | 0.47 | 4.36 | 2.03 | 0.46 | 0.82 | 0.03 | 0.31 | 0.11 | 0.00 |
| kandarin_woodlands | 0.00 | 0.49 | 4.30 | 2.67 | 0.51 | 1.21 | 0.05 | 0.28 | 0.12 | 0.00 |
| karamja_jungle | 0.00 | 0.47 | 4.07 | 2.42 | 0.29 | 1.50 | 0.03 | 0.27 | 0.12 | 0.00 |
| karamja_volcano | 0.00 | 0.48 | 4.67 | 3.50 | 0.35 | 1.44 | 0.02 | 0.20 | 0.12 | 0.00 |
| kharidian_desert | 0.00 | 0.49 | 4.45 | 2.99 | 0.44 | 0.68 | 0.05 | 0.14 | 0.11 | 0.00 |
| kharidian_oasis | 0.00 | 0.50 | 4.27 | 2.40 | 0.46 | 0.79 | 0.07 | 0.24 | 0.11 | 0.00 |
| misthalin_plains | 0.00 | 0.46 | 4.94 | 3.12 | 0.53 | 0.95 | 0.05 | 0.24 | 0.12 | 0.00 |
| misthalin_woods | 0.00 | 0.47 | 4.15 | 2.43 | 0.34 | 1.19 | 0.08 | 0.33 | 0.12 | 0.00 |
| morytania_forest | 0.00 | 0.47 | 4.18 | 2.28 | 0.30 | 0.85 | 0.02 | 0.19 | 0.11 | 0.00 |
| morytania_swamp | 0.00 | 0.45 | 3.90 | 2.54 | 0.55 | 0.89 | 0.07 | 0.16 | 0.13 | 0.00 |
| tirannwn_forest | 0.00 | 0.46 | 3.89 | 3.32 | 0.31 | 2.15 | 0.05 | 0.27 | 0.12 | 0.00 |
| troll_country | 0.00 | 0.47 | 5.52 | 4.14 | 0.21 | 1.05 | 0.02 | 0.13 | 0.13 | 0.00 |
| varlamore_savannah | 0.00 | 0.44 | 3.81 | 3.49 | 0.46 | 0.92 | 0.05 | 0.26 | 0.12 | 0.00 |
| wild lands | 0.00 | 0.47 | 4.26 | 2.72 | 0.41 | 0.70 | 0.05 | 0.17 | 0.13 | 0.00 |
| wilderness | 0.00 | 0.48 | 4.20 | 2.52 | 0.26 | 1.41 | 0.01 | 0.22 | 0.12 | 0.00 |
| wilderness_volcanic | 0.00 | 0.48 | 4.68 | 3.35 | 0.41 | 1.86 | 0.01 | 0.27 | 0.11 | 0.00 |

### Features of all lands, average ms per finished chunk and highest in one land

| feature | average | highest |
|---|---|---|
| wildycraft:ore_dirt | 0.220 | 0.31 in tirannwn_forest |
| minecraft:freeze_top_layer | 0.142 | 0.28 in fremennik_icelands |
| wildycraft:ore_gravel | 0.105 | 0.15 in tirannwn_forest |
| wildycraft:grove_tirannwn | 0.082 | 1.88 in tirannwn_forest |
| wildycraft:ore_coal | 0.076 | 0.10 in troll_country |
| minecraft:patch_grass_jungle | 0.061 | 0.40 in fossil_valley |
| wildycraft:troll_rock | 0.050 | 0.73 in fremennik_peaks |
| wildycraft:grove_kandarin | 0.046 | 0.89 in kandarin_woodlands |
| wildycraft:lava_crack | 0.044 | 0.51 in wilderness |
| wildycraft:grove_karamja_jungle | 0.042 | 0.66 in karamja_jungle |
| wildycraft:spring_water | 0.041 | 0.05 in troll_country |
| wildycraft:ore_iron | 0.041 | 0.04 in troll_country |
| wildycraft:fossil_island | 0.039 | 0.47 in fossil_mushroom_forest |
| wildycraft:trees_misthalin_woods | 0.035 | 0.80 in misthalin_woods |
| wildycraft:lava_river | 0.034 | 0.41 in wilderness_volcanic |
| wildycraft:lake_water | 0.030 | 0.07 in fremennik_icelands |
| wildycraft:ore_emerald | 0.029 | 0.18 in fremennik_peaks |
| wildycraft:warzone | 0.026 | 0.37 in wilderness |
| wildycraft:grove_karamja_undergrowth | 0.026 | 0.39 in karamja_jungle |
| wildycraft:snow_drift | 0.024 | 0.18 in fremennik_peaks |
| wildycraft:crater_lava | 0.023 | 0.29 in wilderness_volcanic |
| minecraft:seagrass_normal | 0.018 | 0.34 in gielinor_ocean |
| wildycraft:lake_lava | 0.017 | 0.04 in gielinor_beach |
| minecraft:patch_grass_plain | 0.017 | 0.18 in misthalin_plains |
| wildycraft:spring_lava | 0.017 | 0.02 in troll_country |
| minecraft:patch_grass_savanna | 0.016 | 0.29 in varlamore_savannah |
| wildycraft:ore_copper | 0.015 | 0.02 in wilderness_volcanic |
| wildycraft:grove_morytania_forest | 0.015 | 0.35 in morytania_forest |
| minecraft:patch_grass_normal | 0.015 | 0.12 in morytania_forest |
| wildycraft:ore_redstone | 0.015 | 0.02 in troll_country |

