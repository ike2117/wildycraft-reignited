# Lumbridge Castle prototypes

Candidate looks for Lumbridge Castle, the safe landmark on the Lum in `misthalin_plains`. The owner chose A, with a
chapel inside its keep, which is D. Nothing here is compiled, tested or shipped: it lies outside every Gradle source set. There is no worldgen or loot. Minecraft 26.1.2 (NeoForge) only,
with blocks that 1.20.1 has as well. The designs are our own, with nothing copied from RuneScape's castle.

| | Design | Method in `generate.py` |
| --- | --- | --- |
| A | Lumford Gatehouse: grey castle with white bands, slate spires, a deep gate and a four-turret keep with a great hall | `gatehouse_keep` |
| B | Willowbank Manor: timbered manor with red tiled roofs, a garden court, a chapel, a belltower and a boathouse | `manor` |
| C | Misthalin Watch: a court below a terrace, and a great eight-sided tower with a copper roof on a dark foot in the river | `citadel` |
| D | Lumford Gatehouse with a chapel in its keep, in place of the great hall | `gatehouse_keep(True)`, `d_chapel` |

Each has an Oak Prayer Altar, two furnaces, an anvil, a crafting table and two chests. The round of paving between four lamps in each
court is where the Chronicle would set players down. There are no beds, and no bridge.

## D

From outside, D is A: the same blocks but for a landing two blocks narrower, and two loose panes that stood like a stick before A's middle
river window. The chapel is built last, so that the random choice of stones outside does not change either.

- The chapel takes the whole keep, x 6 to 16 and z -7 to 7, and goes up through the empty floor above A's hall: 14 blocks high.
- It has a nave of nine blocks between two arcades, which stand in line with the buttresses outside, and an aisle on each side.
- All of it is of A's materials: grey stone, white bands, spruce, dark oak, and blue and white cloth with gold borders.
- Its sign is a golden star with four points on blue over the altar, after the mark on the cloth of the Oak Prayer Altar, and
  there are no crosses. `STAR` has its shape. It is of bamboo planks, as gold has no slabs. The mark on the cloth is part of the
  mod's texture.
- The second chest is at the end of the north aisle, and the first is still in the smithy.

Gate to quay (x) 48 blocks, -22 to 25. Side to side (z) 39, -19 to 19. The highest lightning rod is 29 above the ground block and the posts
of the landing end 9 below it, so 39 in all. That is before the turn to the river, and without the road and the bushes. It fits one template
of 48 by 48 by 48 if the few bushes before the gate are left out.

## Taking the pictures again

From the repository root, with a JDK in `JAVA_HOME` (see [qa/README.md](../../qa/README.md) for the rest):

```sh
python3 prototypes/lumbridge-castle/shoot.py        # all 28 pictures, about three minutes
python3 prototypes/lumbridge-castle/shoot.py a b4   # all of A, and the fourth of B
python3 prototypes/lumbridge-castle/shoot.py scout  # lists level banks of the Lum, for SITE and FLOOR in castle.py
```

The pictures go to `build/look-test/lumbridge-castle/`, and the lists of blocks to `builds/` in there.

- `castle.py` has the materials, walls, towers and roofs that the designs share. It stops at a block id that 26.1.2, 1.20.1 or the mod
  does not have, and drops blocks that touch nothing. The designs have their river in the east, and it turns them to the north, where the
  river is at the site. Another site may need another turn.
- `code/LumbridgeCastlePreview.java` puts a list on the real bank of the Lum in the QA world, takes the pictures and puts the land back.
  It levels the ground, softens cliffs beside the build, and takes away trees on the site and before the cameras.
- It can also make slopes of one block a step around a castle and close holes in the bank (`gentle` in `castle.py`). No design uses that now,
  so that D can be compared with A on the same ground.
- `shoot.py` wires that class into the QA harness for one run and takes it out again. It changes `QaTests.java`, `qa/tests.json` and
  `qa/runner/display.py` for that time, and does not start if one of them has changes. If it is killed, restore those three with
  `git checkout` and delete `LumbridgeCastlePreview.java` from the QA source set.
