package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Fins of rock that stand in the badlands, all of one neighbourhood in much the same direction. Each has a sheer front and a back
 * that one can climb. No two are closer than {@link #PASS} blocks, so there is always a way around.
 */
final class BasaltRidges {
    private static final long SALT = 0x5249444745533031L;
    private static final int CELL = 27;
    private static final int CHANCE = 85;
    /** They also stand somewhat outside of the badlands. */
    private static final double AROUND = 0.07;
    private static final int LOWEST = 4;
    private static final int HEIGHTS = 4;
    private static final int LONGEST = 13;
    private static final int SHORTEST = 6;
    private static final int PASS = 5;
    private static final double FRONT = 1.5;
    /** The most that a column can be from the middle of a fin. */
    private static final int REACH = LONGEST;
    /** Another height in the noise of the scars, which turns the fins. */
    private static final int STRIKE = 20_000;
    private static final double OFF_LAVA = 3;

    /** One fin: its middle, half its length, its height, and which way it runs. */
    private record Fin(int x, int z, int half, int height, double alongX, double alongZ, long seed) {
    }

    private final Battlefield field;
    private final Fin[] fins = new Fin[9];

    BasaltRidges(Battlefield field) {
        this.field = field;
        for (int i = 0; i < fins.length; i++) {
            int cellX = Math.floorDiv(field.minX + Battlefield.CHUNK / 2, CELL) + i % 3 - 1;
            int cellZ = Math.floorDiv(field.minZ + Battlefield.CHUNK / 2, CELL) + i / 3 - 1;
            fins[i] = fin(cellX, cellZ);
        }
    }

    /** The fin of a cell, or null if it has none or a neighbour's is in the way. */
    private Fin fin(int cellX, int cellZ) {
        RandomSource random = field.random(SALT, cellX, cellZ);
        int x = cellX * CELL + random.nextInt(CELL);
        int z = cellZ * CELL + random.nextInt(CELL);
        int half = SHORTEST + random.nextInt(LONGEST - SHORTEST + 1);
        boolean grows = random.nextInt(100) < CHANCE;
        if (!grows || field.scar(x, z) > Battlefield.BADLANDS + AROUND || yields(cellX, cellZ, x, z, half)) {
            return null;
        }
        double angle = Math.PI * (2 * field.scarAt(x / 4, STRIKE, z / 4) + 0.15 * random.nextDouble());
        return new Fin(x, z, half, LOWEST + random.nextInt(HEIGHTS), Math.cos(angle), Math.sin(angle),
                random.nextLong());
    }

    /** Whether the fin of one of the cells before its own may be too close: the one to the north or west goes first. */
    private boolean yields(int cellX, int cellZ, int x, int z, int half) {
        for (int i = 0; i < 4; i++) {
            RandomSource random = field.random(SALT, cellX + i % 3 - 1, cellZ + i / 3 - 1);
            int otherX = (cellX + i % 3 - 1) * CELL + random.nextInt(CELL);
            int otherZ = (cellZ + i / 3 - 1) * CELL + random.nextInt(CELL);
            int apart = half + SHORTEST + random.nextInt(LONGEST - SHORTEST + 1) + PASS;
            if (random.nextInt(100) < CHANCE && Mth.square(otherX - x) + Mth.square(otherZ - z) < apart * apart) {
                return true;
            }
        }
        return false;
    }

    boolean column(int x, int z) {
        for (Fin fin : fins) {
            if (fin == null || Math.abs(fin.x() - x) > REACH || Math.abs(fin.z() - z) > REACH) {
                continue;
            }
            double along = (x - fin.x()) * fin.alongX() + (z - fin.z()) * fin.alongZ();
            double across = (z - fin.z()) * fin.alongX() - (x - fin.x()) * fin.alongZ();
            boolean volcanic = field.isVolcanic(x, z);
            int height = height(fin, along, across, fin.height() + (volcanic ? 2 : 0));
            if (height > 0 && !field.lava.isNear(x, z, OFF_LAVA)) {
                return field.raise(x, z, height, rock(fin, volcanic));
            }
        }
        return false;
    }

    private static int height(Fin fin, double along, double across, int tallest) {
        double end = 1 - Mth.square(along / fin.half());
        if (across < -FRONT || end <= 0) {
            return 0;
        }
        // It is broken off at another height every few blocks.
        int broken = (int) (fin.seed() >>> 3 * Math.floorMod(Mth.floor(along / 3), 8) & 3);
        double crest = tallest * Math.sqrt(end) - (broken == 3 ? 2 : broken == 2 ? 1 : 0);
        return Mth.floor(crest - Math.max(0, across) * 0.9 + 0.5);
    }

    private static Block rock(Fin fin, boolean volcanic) {
        boolean dark = (fin.seed() & 1) == 0;
        return dark ? GroundBlocks.SCORCHED : volcanic ? Blocks.BASALT : Blocks.SMOOTH_BASALT;
    }
}
