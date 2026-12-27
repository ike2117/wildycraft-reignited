package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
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
    private static final int REACH = 6;
    /** Another height in the noise, for ragged edges. */
    private static final int RAGS = 14_000;
    private static final double RAGGED = 1.6;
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
                placed |= vent(random, x, z, radius);
            }
        }
        return placed;
    }

    private boolean vent(RandomSource random, int middleX, int middleZ, double radius) {
        // Longer one way than the other, and leaning.
        double longer = 1.1 + 0.35 * random.nextDouble();
        double turn = random.nextDouble() * Math.PI;
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        boolean scorched = wasteland.getValue(middleX, 0, middleZ) < FLATS;
        boolean placed = false;
        for (int x = Math.max(middleX - REACH, field.minX); x <= Math.min(middleX + REACH, field.minX + Battlefield.CHUNK - 1); x++) {
            for (int z = Math.max(middleZ - REACH, field.minZ); z <= Math.min(middleZ + REACH, field.minZ + Battlefield.CHUNK - 1); z++) {
                double along = ((x - middleX) * cos + (z - middleZ) * sin) / longer;
                double across = ((z - middleZ) * cos - (x - middleX) * sin) * longer;
                double off = Math.sqrt(along * along + across * across) - radius;
                // The noise is never farther than this from 0 by much.
                off += off < 2 * RIM ? RAGGED * field.bends.getValue(3 * x, RAGS, 3 * z) : 0;
                boolean mine = off < RIM && field.isWild(x, z);
                if (mine && (scorched || field.isVolcanic(x, z)) && field.isUntouched(x, z) && !field.lava.isNear(x, z, OFF_LAVA)) {
                    placed |= off < 0 ? field.sink(x, z, field.ground.bare(x, z) - 1, Blocks.MAGMA_BLOCK)
                            : field.face(x, z, 2, GroundBlocks.SCORCHED);
                }
            }
        }
        return placed;
    }
}
