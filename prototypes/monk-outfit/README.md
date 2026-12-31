# Monk outfit prototypes

Four outfits for the Monk villager (`wildycraft:monk`), each with a zombie villager to match. The owner has not chosen yet. Nothing here is
shipped: the mod still has its placeholder texture.

| | Outfit | Taken from Old School RuneScape | Hat of the biome |
| --- | --- | --- | --- |
| A | Brown habit with the hood up, a short cape and a gold cord | The hooded Monk of Entrana. The gold cord is our own | hidden |
| B | The same brown habit with the hood down, a tonsure, a dark red sash and a gold star | Monks of the Edgeville Monastery, and Abbot Langley's star | hidden |
| C | Blue cape and cream stole, trimmed in gold, over the clothes of the biome | Saradomin's colours only | kept |
| D | Undyed wool habit with the hood up, a brown scapular, and the mod's Prayer Book on the left hip | Our own | hidden |

Each folder in `options/` is a resource pack for all three Minecraft versions. To try one in the game, copy it to `resourcepacks/`. To ship one,
copy its four files over `common/src/main/resources/assets/wildycraft/textures/entity/{villager,zombie_villager}/profession/monk.png` and
`monk.png.mcmeta`, and add the textures to **Textures derived from Minecraft** in the main README: the folds of the habits (A, B, D) and of the
cape and scapular come from vanilla's plains villager. Everything else is drawn in `generate.py`. No image of Jagex's was used.

## What a texture cannot do

- The model stays vanilla's. The hood is a box half a pixel larger than the head: no point, no drape and no depth around the face.
- Folded arms cover the chest, so only three rows of it show below the chin. The star of B and C is small for that reason.
- The badge of the villager's level always covers two pixels on the left of the belt, over the stole in C and the scapular in D.
- Shoes are those of the biome, and babies wear no outfit at all, as with every profession.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/monk-outfit/generate.py          # writes options/
python3 prototypes/monk-outfit/shoot.py             # all options on 26.1.2
python3 prototypes/monk-outfit/shoot.py a --all     # one option on all three versions
```

The pictures go to `build/look-test/monk-outfit/<version>/`, and the sheets beside those folders. `shoot.py` wires
`code/MonkOutfitPreview.java` into the QA harness for one run and takes it out again. If it is killed, restore `QaTests.java`, `qa/tests.json`
and `qa/runner/display.py` with `git checkout`, and delete `MonkOutfitPreview.java` from the QA source set. The church in the pictures is
placed from its structure file in the test world, not found in Gielinor.
