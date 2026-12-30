package io.github.ike2117.wildycraft.world;

import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Fossil Islands, which rise from the deep sea far from any other land. There is room for one in each cell of a grid, and it stands where the sea there is the
 * widest. Each has the same three parts around its middle.
 */
final class FossilIslands {
    private static final long SALT = 0x464F5353494CL;
    private static final int CELL = 1200;
    /** Places are tried in so many rows and columns, in the middle part of a cell. */
    private static final int TRIES = 5;
    private static final double FROM = 0.2;
    private static final double PART = 0.6;
    /** The continentalness of the deep sea, where the middle has to be, and of the sea there has to be all around, at so many blocks from there. */
    private static final double DEEP = -0.455;
    private static final double SEA = -0.22;
    private static final double AROUND = 420;
    private static final int DIRECTIONS = 12;
    /** From the origin and from each other. */
    private static final double FAR = 1150;
    private static final double APART = 1050;
    private static final double SMALLEST = 325;
    private static final double LARGEST = 370;
    /** How much closer or farther its shore is in places, and how much finer the noise is there that bends it. */
    private static final double RAGGED = 0.42;
    private static final double RAGGED_AT = 200_000;
    private static final double FINER = 1.7;
    /** Its region reaches this far beyond its shores. */
    static final double SHOALS = 130;
    /** {@link #inside} where there is none about. */
    static final double NONE = -10_000;
    private static final double TURN = 2 * Math.PI;
    private static final List<GielinorBiome> DISTRICTS =
            List.of(GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_VALLEY);

    /**
     * An island by its middle.
     *
     * @param sea the highest continentalness around it. The lower, the more room it has.
     * @param turn where the first of its parts lies
     */
    record Island(double x, double z, double radius, double sea, double turn) {
        double distanceTo(double blockX, double blockZ) {
            return Math.sqrt(Mth.square(blockX - x) + Mth.square(blockZ - z));
        }

        /** The distance to the middle of one of its parts. */
        private double toDistrict(int district, double blockX, double blockZ) {
            double angle = turn + district * TURN / DISTRICTS.size();
            double off = 0.5 * radius;
            return Math.sqrt(Mth.square(blockX - x - off * StrictMath.cos(angle)) + Mth.square(blockZ - z - off * StrictMath.sin(angle)));
        }

        /** The part whose middle is the closest. */
        GielinorBiome district(double blockX, double blockZ) {
            int nearest = 0;
            for (int i = 1; i < DISTRICTS.size(); i++) {
                nearest = toDistrict(i, blockX, blockZ) < toDistrict(nearest, blockX, blockZ) ? i : nearest;
            }
            return DISTRICTS.get(nearest);
        }

        /** Roughly how many blocks a position is inside the tar swamp; negative elsewhere. */
        double insideTar(double blockX, double blockZ) {
            int tar = DISTRICTS.indexOf(GielinorBiome.FOSSIL_TAR_SWAMP);
            double other = Double.MAX_VALUE;
            for (int i = 0; i < DISTRICTS.size(); i++) {
                other = i == tar ? other : Math.min(other, toDistrict(i, blockX, blockZ));
            }
            // Between the two middles, a step changes the one distance as much as the other.
            return (other - toDistrict(tar, blockX, blockZ)) / 2;
        }
    }

    private final GielinorLands lands;
    private final LandCells<Island> places = new LandCells<>(this::seek);
    private final LandCells<Island> islands = new LandCells<>(this::settle);

    FossilIslands(GielinorLands lands) {
        this.lands = lands;
    }

    /** The island closest to a position, or null if there is none about. */
    @Nullable Island near(double x, double z) {
        int cellX = Mth.floor(x / CELL);
        int cellZ = Mth.floor(z / CELL);
        Island nearest = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < 9; i++) {
            Island island = islands.at(cellX + i % 3 - 1, cellZ + i / 3 - 1);
            double distance = island == null ? Double.MAX_VALUE : island.distanceTo(x, z);
            if (distance < least) {
                least = distance;
                nearest = island;
            }
        }
        return nearest;
    }

    /** Roughly how many blocks inside its shore a position is; negative at sea. */
    static double inside(Island island, NormalNoise borders, double x, double z) {
        double ragged = RAGGED * Mth.clamp(borders.getValue(x * FINER, RAGGED_AT, z * FINER), -1, 1);
        return island.radius() * (1 + ragged) - island.distanceTo(x, z);
    }

    /** The place of a cell, unless one beside it is too close and has more room. */
    private @Nullable Island settle(int cellX, int cellZ) {
        Island own = places.at(cellX, cellZ);
        if (own == null) {
            return null;
        }
        for (int i = 0; i < 9; i++) {
            Island other = i == 4 ? null : places.at(cellX + i % 3 - 1, cellZ + i / 3 - 1);
            if (other != null && other.sea() < own.sea() && other.distanceTo(own.x(), own.z()) < APART) {
                return null;
            }
        }
        return own;
    }

    private @Nullable Island seek(int cellX, int cellZ) {
        Random random = new Random(LandCells.hash(lands.seed() ^ SALT, cellX, cellZ));
        double radius = Mth.lerp(random.nextDouble(), SMALLEST, LARGEST);
        double turn = random.nextDouble() * TURN;
        Island best = null;
        for (int i = 0; i < TRIES * TRIES; i++) {
            double x = (cellX + FROM + PART * (i % TRIES + random.nextDouble()) / TRIES) * CELL;
            double z = (cellZ + FROM + PART * (i / TRIES + random.nextDouble()) / TRIES) * CELL;
            double sea = x * x + z * z < FAR * FAR ? Double.MAX_VALUE : sea(x, z);
            if (sea < SEA && (best == null || sea < best.sea())) {
                best = new Island(x, z, radius, sea, turn);
            }
        }
        return best;
    }

    /** The highest continentalness around a place in the deep sea, or the highest number if it is not in that. */
    private double sea(double x, double z) {
        if (lands.probe(x, z).get(LandPlace.Measure.CONTINENTS) > DEEP) {
            return Double.MAX_VALUE;
        }
        double highest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS && highest < SEA; i++) {
            double angle = i * TURN / DIRECTIONS;
            highest = Math.max(highest, lands.probe(x + AROUND * StrictMath.cos(angle), z + AROUND * StrictMath.sin(angle))
                    .get(LandPlace.Measure.CONTINENTS));
        }
        return highest;
    }
}
