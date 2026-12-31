package io.github.ike2117.wildycraft.world;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Where a footpath goes over water: a footbridge over a river or stepping stones in a brook, always straight along X or Z. It is known before there is any
 * chunk, so each chunk builds its own part and they fit together.
 *
 * @param x        the last dry column before the water, in the middle of the path
 * @param z        the same along Z
 * @param along    the way over
 * @param length   how many columns on the first dry one on the other side is
 * @param near     the Y of the highest block of the ground there
 * @param far      the same on the other side
 * @param isBridge whether it is a bridge
 * @param biome    whose land the banks are
 */
record FootpathCrossing(int x, int z, Direction along, int length, int near, int far, boolean isBridge, GielinorBiome biome) {
    /** Wider rivers have no bridge, and the path ends there. */
    static final int WIDEST = 48;
    /** The same for the ways from Lumbridge Castle, which have to come out of Misthalin. */
    static final int WIDEST_OF_CASTLE = 88;
    /** And where that is not enough for any land, as on an island in a wide river. */
    static final int WIDEST_OF_ALL = 128;
    /** Up to so many blocks of water, stones will do. */
    private static final int BROOK = 17;
    private static final int HIGHEST_STONES = 64;
    private static final int HIGHEST_BANK = 71;
    private static final int UNEVEN = 6;
    /** How far from where the river is planned its water is looked for. */
    private static final int ASTRAY = 12;
    /** The land behind a bank may be so much higher, this many blocks on, or one would have to climb a cliff from the bridge. */
    private static final int BEHIND = 9;
    private static final int STEEP = 7;
    /** The real bank may be so much closer than the planned one. */
    private static final int EARLY = 5;
    /** A river's bank begins with so many dry columns. */
    private static final int BANK = 2;
    /** The rows that have to be dry there, to each side of the middle. */
    private static final int ROWS = 1;

    /** What was found at a place where a river is planned: a way over, or none, or that it is dry after all. */
    record Found(@Nullable FootpathCrossing crossing, boolean isDry) {
        private static final Found NONE = new Found(null, false);
        private static final Found DRY = new Found(null, true);
    }

    /** Looks for the shorter way over, along X or Z, between two places on either side of the water. */
    static Found seek(FootpathLand land, double fromX, double fromZ, double toX, double toZ, int widest) {
        int middleX = (int) Math.floor((fromX + toX) / 2);
        int middleZ = (int) Math.floor((fromZ + toZ) / 2);
        Direction alongX = toX > fromX ? Direction.EAST : Direction.WEST;
        Direction alongZ = toZ > fromZ ? Direction.SOUTH : Direction.NORTH;
        boolean isAlongX = Math.abs(toX - fromX) >= Math.abs(toZ - fromZ);
        Found usual = over(land, middleX, middleZ, isAlongX ? alongX : alongZ, widest);
        boolean isDiagonal = Math.min(Math.abs(toX - fromX), Math.abs(toZ - fromZ)) > 0.5 * Math.max(Math.abs(toX - fromX), Math.abs(toZ - fromZ));
        if (usual.isDry() || !isDiagonal) {
            return usual;
        }
        Found other = over(land, middleX, middleZ, isAlongX ? alongZ : alongX, widest);
        boolean isShorter = other.crossing() != null && (usual.crossing() == null || other.crossing().length() < usual.crossing().length());
        return isShorter ? other : usual;
    }

    private static Found over(FootpathLand land, int middleX, int middleZ, Direction along, int widest) {
        int wet = Integer.MIN_VALUE;
        for (int i = 0; i <= 2 * ASTRAY && wet == Integer.MIN_VALUE; i++) {
            int off = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
            wet = land.ground(middleX + off * along.getStepX(), middleZ + off * along.getStepZ()) < FootpathLand.WATER ? off : wet;
        }
        if (wet == Integer.MIN_VALUE) {
            return Found.DRY;
        }
        int nearPlan = planned(land, middleX, middleZ, along, wet, -1, widest);
        int farPlan = planned(land, middleX, middleZ, along, wet, 1, widest);
        if (nearPlan + farPlan > widest + 2 * EARLY) {
            return Found.NONE;
        }
        int near = bank(land, middleX, middleZ, along, wet, nearPlan, -1, widest);
        if (near == Integer.MIN_VALUE) {
            return Found.NONE;
        }
        int x = middleX + near * along.getStepX();
        int z = middleZ + near * along.getStepZ();
        int nearY = land.ground(x, z);
        // Before the other bank is looked for, which takes the longest.
        if (nearY > HIGHEST_BANK || land.height(x - BEHIND * along.getStepX(), z - BEHIND * along.getStepZ()) - nearY > STEEP) {
            return Found.NONE;
        }
        int far = bank(land, middleX, middleZ, along, wet, farPlan, 1, widest);
        int length = far - near;
        if (far == Integer.MIN_VALUE || length - 1 > widest) {
            return Found.NONE;
        }
        int farY = land.ground(x + length * along.getStepX(), z + length * along.getStepZ());
        double after = land.height(x + (length + BEHIND) * along.getStepX(), z + (length + BEHIND) * along.getStepZ());
        if (after - farY > STEEP || farY > HIGHEST_BANK || Math.abs(nearY - farY) > UNEVEN) {
            return Found.NONE;
        }
        boolean isBridge = length - 1 > BROOK || Math.max(nearY, farY) > HIGHEST_STONES;
        return new Found(new FootpathCrossing(x, z, along, length, nearY, farY, isBridge, land.biome(x, z)), false);
    }

    /** How many blocks on from a wet column the bank to one side is planned, which is quick to find out, or too many. */
    private static int planned(FootpathLand land, int middleX, int middleZ, Direction along, int wet, int side, int widest) {
        for (int i = 1; i <= widest; i++) {
            int off = wet + side * i;
            if (land.height(middleX + off * along.getStepX(), middleZ + off * along.getStepZ()) >= FootpathLand.WET) {
                return i;
            }
        }
        return 2 * widest;
    }

    /** The first dry column to one side of a wet one, or the lowest number if the water goes on for too long. Looks only around where the bank is planned. */
    private static int bank(FootpathLand land, int middleX, int middleZ, Direction along, int wet, int planned, int side, int widest) {
        int dry = 0;
        for (int i = Math.max(1, planned - EARLY); i <= widest + BANK; i++) {
            int off = wet + side * i;
            dry = isDry(land, middleX + off * along.getStepX(), middleZ + off * along.getStepZ(), along) ? dry + 1 : 0;
            if (dry == BANK) {
                return off - side * (BANK - 1);
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isDry(FootpathLand land, int x, int z, Direction along) {
        for (int row = -ROWS; row <= ROWS; row++) {
            if (land.ground(x + row * along.getStepZ(), z + row * along.getStepX()) < FootpathLand.WATER) {
                return false;
            }
        }
        return true;
    }

    // ---- Places ----

    /** The middle of a column so many blocks on from the first one. */
    double[] point(int on) {
        return new double[] {x + on * along.getStepX() + 0.5, z + on * along.getStepZ() + 0.5};
    }

    /** How far on a column is. */
    int along(int blockX, int blockZ) {
        return (blockX - x) * along.getStepX() + (blockZ - z) * along.getStepZ();
    }

    /** How far beside the middle it is, to one side or the other. */
    int beside(int blockX, int blockZ) {
        return (blockX - x) * along.getStepZ() + (blockZ - z) * along.getStepX();
    }

    int blockX(int on, int beside) {
        return x + on * along.getStepX() + beside * along.getStepZ();
    }

    int blockZ(int on, int beside) {
        return z + on * along.getStepZ() + beside * along.getStepX();
    }

    /** The height of the boards' upper side over Y 0 in half blocks: from one bank up to a flat middle over the water and down to the other. */
    int halves(int on) {
        int first = 2 * (near + 1);
        int last = 2 * (far + 1);
        int middle = Math.max(2 * (FootpathLand.WATER + 3), Math.max(first, last));
        return Math.min(middle, Math.min(first + on, last + length - on));
    }
}
