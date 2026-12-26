package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Shallow holes full of magma with a dark rim, in volcanic land and on the scorched flats. One step leads out of them. */
final class MagmaVents {
    private static final long SALT = 0x56454E5453303031L;
    private static final int CELL = 26;
    private static final int CHANCE = 45;
    private static final double SMALLEST = 1.2;
    private static final double RIM = 1.2;
    private static final int REACH = 4;
    private static final double OFF_LAVA = 3;
    /** Where the flats are scorched: below this value of the noise, as in surface.py. */
    private static final double FLATS = -0.3;

    private final Battlefield field;
    private final NormalNoise wasteland;

    MagmaVents(Battlefield field) {
        this.field = field;
        wasteland = Ground.noise(field.level, "gielinor_wasteland");
    }

    /** Digs the parts of the vents of four cells that are in the chunk. No vent reaches past the cells beside its own. */
    boolean place() {
        boolean placed = false;
        for (int i = 0; i < 9; i++) {
            int cellX = Math.floorDiv(field.minX, CELL) + i % 3 - 1;
            int cellZ = Math.floorDiv(field.minZ, CELL) + i / 3 - 1;
            RandomSource random = field.random(SALT, cellX, cellZ);
            int x = cellX * CELL + random.nextInt(CELL);
            int z = cellZ * CELL + random.nextInt(CELL);
            double radius = SMALLEST + 0.8 * random.nextDouble();
            if (random.nextInt(100) < CHANCE) {
                placed |= vent(x, z, radius);
            }
        }
        return placed;
    }

    private boolean vent(int middleX, int middleZ, double radius) {
        boolean scorched = wasteland.getValue(middleX, 0, middleZ) < FLATS;
        boolean placed = false;
        for (int x = middleX - REACH; x <= middleX + REACH; x++) {
            for (int z = middleZ - REACH; z <= middleZ + REACH; z++) {
                double off = Math.sqrt(Mth.square(x - middleX) + Mth.square(z - middleZ)) - radius;
                boolean mine = off < RIM && field.contains(x, z) && field.isWild(x, z);
                if (mine && (scorched || field.isVolcanic(x, z)) && field.isUntouched(x, z) && !field.lava.isNear(x, z, OFF_LAVA)) {
                    placed |= off < 0 ? field.sink(x, z, field.ground.bare(x, z) - 1, Blocks.MAGMA_BLOCK)
                            : field.face(x, z, 2, GroundBlocks.SCORCHED);
                }
            }
        }
        return placed;
    }
}
