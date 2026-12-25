# Gielinor's data files

The dimension's JSON files differ between Minecraft versions, refer to each other and must agree on the order of
features. `generate.py` writes them all, so change the Python and not the JSON:

```sh
python3 -B tools/gielinor/generate.py            # write the files
python3 -B tools/gielinor/generate.py --check    # fail if a file is not what the script writes
```

`python3 -B qa/tests/test_gielinor_data.py` runs the check as a test.

| File | What it holds |
| --- | --- |
| `biomes.py` | The 19 biomes: climate, colours, sounds, plants, mobs, tags |
| `features.py` | Ores, lakes, springs and trees, and `STEPS`, the one order in which all biomes place features |
| `surface.py` | Surface rules: what the ground is made of |
| `terrain.py` | Dimension, dimension type, noise settings, density functions, carvers |

Where the regions lie is not here but in Java, in `GielinorAtlas`, which both the biome source and the terrain
(`wildycraft:landform`) use. The caves are in the `world.carver` package.

## Rules to keep

- A new feature goes into `STEPS` once. If two biomes placed the same two features in opposite orders, the world would
  not load.
- The script does not remove files. After renaming something, delete the old file.
- `dimension` lists the biomes in the order of the enum `GielinorBiome`. The game refuses any other.
- Look at the result: `./qa/run --quick --suite gielinor` draws a map, a cut through the caves and every region.

## Splines

`offset.json`, `factor.json` and `jaggedness.json` in `density_function/gielinor/splines` are Minecraft's own terrain
splines, with Gielinor's noises in place of the overworld's. They are the same in all supported versions. To take them
again from a client jar:

```sh
python3 -B tools/gielinor/generate.py --splines <client.jar>
```
