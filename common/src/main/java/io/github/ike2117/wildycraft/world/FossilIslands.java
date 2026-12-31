package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Fossil Islands, which rise from the deep sea far from any other land. There is room for one in each cell of a grid, and it stands where the sea there is the
 * widest. Each has the same three parts, which wind around each other and mix where they meet.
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
    /** From the origin and from each other, from middle to middle. */
    private static final double FAR = 1150;
    private static final double APART = 3000;
    /** So many cells away in each direction, another place may still be closer than that. */
    private static final int BESIDE = 3;
    private static final int ACROSS = 2 * BESIDE + 1;
    /** The width of the grid of places that is remembered: {@link #near} asks for those in 9 x 9 cells. */
    private static final int KNOWN = 16;
    private static final double SMALLEST = 325;
    private static final double LARGEST = 370;
    /** How much closer or farther its shore is in places, and how much finer the noise is there that bends it. */
    private static final double RAGGED = 0.42;
    private static final double RAGGED_AT = 200_000;
    private static final double FINER = 1.7;
    /** And by how many blocks at its bays and headlands, and at the coves between those, with the width of both. */
    private static final double BAYS = 46;
    private static final double BAY = 1 / 170.0;
    private static final double COVES = 20;
    private static final double COVE = 1 / 62.0;
    /** Its region reaches this far beyond its shores. */
    static final double SHOALS = 130;
    /** {@link #inside} where there is none about. */
    static final double NONE = -10_000;
    private static final double TURN = 2 * Math.PI;
    /** {@link Island} counts on this order. */
    private static final List<GielinorBiome> DISTRICTS =
            List.of(GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_VALLEY);

    /** How far from the island's middle the hearts of its parts lie, in radii, and how far each is turned from where three equal ones would lie. */
    private static final double HEART_FROM = 0.38;
    private static final double HEART_TO = 0.62;
    private static final double HEART_TURN = 0.5;
    /** By how many blocks a part may push its borders out, or have them pushed in. */
    private static final double PULL = 20;
    /** By how many blocks a part reaches into the others in its patches. */
    private static final double MIXED = 160;

    /** What a part of an island lies around. The larger its pull, the more room the part has. */
    private record Heart(double x, double z, double pull) {
        /** The part whose heart has the highest number has a place. */
        private double claim(double blockX, double blockZ) {
            return pull - Math.sqrt(Mth.square(blockX - x) + Mth.square(blockZ - z));
        }
    }

    /**
     * An island by its middle.
     *
     * @param sea the highest continentalness around it. The lower, the more room it has.
     * @param hearts in the order of the {@link #DISTRICTS}
     */
    record Island(double x, double z, double radius, double sea, List<Heart> hearts) {
        double distanceTo(double blockX, double blockZ) {
            return Math.sqrt(Mth.square(blockX - x) + Mth.square(blockZ - z));
        }

        private double claim(int district, double blockX, double blockZ) {
            return hearts.get(district).claim(blockX, blockZ);
        }

        /**
         * The part that a place belongs to. Each has patches of its own, given by a number from 0 to 1, in which it reaches into the others. With the same
         * for all of them, the borders are lines.
         */
        GielinorBiome district(double blockX, double blockZ, double forestPatch, double tarPatch, double valleyPatch) {
            double forest = claim(0, blockX, blockZ) + MIXED * forestPatch;
            double tar = claim(1, blockX, blockZ) + MIXED * tarPatch;
            double valley = claim(2, blockX, blockZ) + MIXED * valleyPatch;
            return DISTRICTS.get(forest >= tar && forest >= valley ? 0 : tar >= valley ? 1 : 2);
        }

        /** Roughly how many blocks a position is inside the tar swamp; negative elsewhere. */
        double insideTar(double blockX, double blockZ) {
            // Between two hearts, a step changes the one distance as much as the other.
            return (claim(1, blockX, blockZ) - Math.max(claim(0, blockX, blockZ), claim(2, blockX, blockZ))) / 2;
        }
    }

    /** Which of two places too close to each other gets the island: the first one. The sea alone would let both have one if it were the same. */
    private static final Comparator<Island> ROOMIEST =
            Comparator.comparingDouble(Island::sea).thenComparingDouble(Island::x).thenComparingDouble(Island::z);

    private final GielinorLands lands;
    private final LandCells<Island> places = new LandCells<>(KNOWN, this::seek);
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

    /** By how many blocks headlands and coves move the shore out or in. The sea's bed farther out has none of them. */
    static double coves(SimplexNoise coasts, double inside, double x, double z) {
        double near = GielinorClimate.smoothstep(-SHOALS, 0, inside);
        return near <= 0 ? 0 : near * (BAYS * coasts.getValue(x * BAY, z * BAY) + COVES * coasts.getValue(x * COVE, z * COVE));
    }

    /** The place of a cell, unless one close to it has more room. Asks for places alone, not for what became of them, so the order never matters. */
    private @Nullable Island settle(int cellX, int cellZ) {
        Island own = places.at(cellX, cellZ);
        if (own == null) {
            return null;
        }
        for (int i = 0; i < ACROSS * ACROSS; i++) {
            int stepX = i % ACROSS - BESIDE;
            int stepZ = i / ACROSS - BESIDE;
            boolean isAsked = (stepX != 0 || stepZ != 0) && Mth.square(gap(stepX)) + Mth.square(gap(stepZ)) < APART * APART;
            Island other = isAsked ? places.at(cellX + stepX, cellZ + stepZ) : null;
            if (other != null && ROOMIEST.compare(other, own) < 0 && other.distanceTo(own.x(), own.z()) < APART) {
                return null;
            }
        }
        return own;
    }

    /** The least distance along one axis of the places in two cells that are so many apart. */
    private static double gap(int cells) {
        return CELL * Math.max(0, Math.abs(cells) - PART);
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
                best = new Island(x, z, radius, sea, List.of());
            }
        }
        return best == null ? null : new Island(best.x(), best.z(), radius, best.sea(), hearts(best.x(), best.z(), radius, turn, random));
    }

    /** Hearts for all parts, all around the middle but neither equally far from it nor from each other. */
    private static List<Heart> hearts(double x, double z, double radius, double turn, Random random) {
        List<Heart> hearts = new ArrayList<>(DISTRICTS.size());
        for (int i = 0; i < DISTRICTS.size(); i++) {
            double angle = turn + i * TURN / DISTRICTS.size() + HEART_TURN * (2 * random.nextDouble() - 1);
            double off = radius * Mth.lerp(random.nextDouble(), HEART_FROM, HEART_TO);
            hearts.add(new Heart(x + off * StrictMath.cos(angle), z + off * StrictMath.sin(angle), PULL * (2 * random.nextDouble() - 1)));
        }
        return List.copyOf(hearts);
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
