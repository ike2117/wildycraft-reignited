package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * The oases of the Kharidian Desert: hollows in the sand down to the level of the sea, so that there is water in the lowest
 * parts, with desert on all sides. There is room for one in each cell of a grid. The ground sinks towards them from far outside
 * their biome, and what grows and lies there follows from its height. For one thread.
 */
final class GielinorOases {
    /** Sets the seed of their places apart from all else that follows from the world's. */
    private static final long SALT = 0x0A515L;
    private static final int CELL = 420;
    /** Places are only tried in the middle part of a cell. */
    private static final double FROM = 0.2;
    /** The distance between the middles of two. */
    private static final double APART = 340;
    /** The radii of the biome, before its edge is made ragged. */
    private static final double SMALLEST = 74;
    private static final double LARGEST = 100;
    /** How far the desert has to go on around one, in its radii. Where a desert has no room for that, smaller ones are tried. */
    private static final double ROOM = 1.4;
    private static final double[] SIZES = {1, 1, 1, 1, 1, 1, 0.8, 0.8, 0.8, 0.8, 0.8, 0.65, 0.65, 0.65, 0.65, 0.65, 0.5, 0.5, 0.5, 0.5};
    /** Blocks of desert that there have to be beyond the ragged edge. */
    private static final double MARGIN = 26;
    private static final int DIRECTIONS = 24;
    private static final double TURN = 2 * Math.PI;

    /** In the border noise: the height at which it shapes oases, how much finer it is there, and how much it does. */
    private static final double RAGGED_AT = 160_000;
    private static final double FINER = 3;
    private static final double RAGGED = 0.24;
    /** As far as that mostly moves the edge outwards. */
    private static final double WIDEST = 1.15;
    /** The desert's own ground gives way to that of the oasis between these distances, in radii. */
    private static final double DESERT = 2.1;
    private static final double HOLLOW = 0.8;
    /** Heights: at the shore of its waters, of the lush ground behind that, and what that rises by towards the edge. */
    private static final double SHORE = 62.9;
    private static final double BANK = 1;
    private static final double SLOPE = 3;
    private static final double DEPTH = 5;
    /** Blocks from the shore to the top of the bank, and to the bottom of the pool. */
    private static final double BANK_WIDTH = 6;
    private static final double BED = 9;

    /** A pond, by its middle and radius. */
    private record Pond(double x, double z, double radius) {
    }

    /** An oasis with one larger pond close to its middle and small ones around that. */
    record Oasis(double x, double z, double radius, long rank, List<Pond> ponds) {
        private static Oasis at(double x, double z, double radius, long rank, Random random) {
            List<Pond> ponds = new ArrayList<>();
            ponds.add(new Pond(x, z, radius * (0.27 + 0.06 * random.nextDouble())));
            double angle = random.nextDouble() * TURN;
            int springs = 1 + random.nextInt(3);
            for (int i = 0; i < springs; i++) {
                ponds.add(new Pond(x + 0.58 * radius * StrictMath.cos(angle), z + 0.58 * radius * StrictMath.sin(angle),
                        radius * (0.08 + 0.05 * random.nextDouble())));
                angle += TURN * (0.25 + 0.15 * random.nextDouble());
            }
            return new Oasis(x, z, radius, rank, List.copyOf(ponds));
        }

        private double distanceTo(double blockX, double blockZ) {
            return Math.sqrt(Mth.square(blockX - x) + Mth.square(blockZ - z));
        }
    }

    private final GielinorLands lands;
    private final LandCells<Oasis> places = new LandCells<>(this::seek);
    private final LandCells<Oasis> oases = new LandCells<>(this::settle);

    GielinorOases(GielinorLands lands) {
        this.lands = lands;
    }

    private static int cell(double block) {
        return Mth.floor(block / CELL);
    }

    /** The oasis of a cell, unless one beside it is too close and chance has that go first. */
    private @Nullable Oasis settle(int cellX, int cellZ) {
        Oasis own = places.at(cellX, cellZ);
        if (own == null) {
            return null;
        }
        for (int i = 0; i < 9; i++) {
            Oasis other = i == 4 ? null : places.at(cellX + i % 3 - 1, cellZ + i / 3 - 1);
            if (other != null && other.rank() < own.rank() && other.distanceTo(own.x(), own.z()) < APART) {
                return null;
            }
        }
        return own;
    }

    private @Nullable Oasis seek(int cellX, int cellZ) {
        Random random = new Random(LandCells.hash(lands.seed() ^ SALT, cellX, cellZ));
        long rank = random.nextLong();
        for (double size : SIZES) {
            double x = (cellX + FROM + (1 - 2 * FROM) * random.nextDouble()) * CELL;
            double z = (cellZ + FROM + (1 - 2 * FROM) * random.nextDouble()) * CELL;
            double radius = size * Mth.lerp(random.nextDouble(), SMALLEST, LARGEST);
            if (hasRoom(x, z, radius)) {
                return Oasis.at(x, z, radius, rank, random);
            }
        }
        return null;
    }

    private boolean hasRoom(double x, double z, double radius) {
        if (!lands.isOpenDesert(lands.probe(x, z))) {
            return false;
        }
        for (int i = 0; i < 2 * DIRECTIONS; i++) {
            double away = Math.max(radius * ROOM, radius * WIDEST + MARGIN) * (i < DIRECTIONS ? 1 : 0.5);
            double angle = TURN * i / DIRECTIONS;
            if (!lands.isOpenDesert(lands.probe(x + away * StrictMath.cos(angle), z + away * StrictMath.sin(angle)))) {
                return false;
            }
        }
        return true;
    }

    /** The one whose middle is the closest to a position, or null if none is within so many blocks. */
    @Nullable Oasis near(double x, double z, double reach) {
        Oasis nearest = null;
        double least = reach;
        for (int i = 0; i < 9; i++) {
            Oasis oasis = oases.at(cell(x) + i % 3 - 1, cell(z) + i / 3 - 1);
            double distance = oasis == null ? Double.MAX_VALUE : oasis.distanceTo(x, z);
            if (distance < least) {
                least = distance;
                nearest = oasis;
            }
        }
        return nearest;
    }

    /** Whether a position is in an oasis, by its biome. */
    boolean isIn(NormalNoise borders, double x, double z) {
        for (int i = 0; i < 9; i++) {
            Oasis oasis = oases.at(cell(x) + i % 3 - 1, cell(z) + i / 3 - 1);
            double distance = oasis == null ? Double.MAX_VALUE : oasis.distanceTo(x, z);
            if (oasis != null && distance < oasis.radius() * (1 + RAGGED)) {
                return distance < oasis.radius() * raggedness(borders, x, z);
            }
        }
        return false;
    }

    private static double raggedness(NormalNoise borders, double x, double z) {
        return 1 + RAGGED * Mth.clamp(borders.getValue(x * FINER, RAGGED_AT, z * FINER), -1, 1);
    }

    /**
     * What an oasis adds to the terrain's height, or takes away, in blocks. Two of them may be so close that both shape the ground
     * between them: it is then at a height between theirs, closer to that of the nearer one, and never has a step.
     */
    double shape(NormalNoise borders, double x, double z, double height) {
        double most = 0;
        double sum = 0;
        double ground = 0;
        for (int i = 0; i < 9; i++) {
            Oasis oasis = oases.at(cell(x) + i % 3 - 1, cell(z) + i / 3 - 1);
            double distance = oasis == null ? Double.MAX_VALUE : oasis.distanceTo(x, z);
            if (oasis != null && distance < oasis.radius() * DESERT) {
                double raggedness = raggedness(borders, x, z);
                // The ragged part fades out with the oasis itself, or the ground would have a step where that ends.
                double own = 1 - GielinorClimate.smoothstep(HOLLOW, DESERT, Math.max(distance, distance / raggedness) / oasis.radius());
                if (own > 0) {
                    most = Math.max(most, own);
                    sum += own;
                    // The mean of all so far. With only one, this is exactly its own.
                    ground += (ground(oasis, x, z, raggedness) - ground) * (own / sum);
                }
            }
        }
        return most > 0 ? most * (ground - height) : 0;
    }

    /** The height of the ground in an oasis. */
    private static double ground(Oasis oasis, double x, double z, double raggedness) {
        double dry = Double.MAX_VALUE;
        for (Pond pond : oasis.ponds()) {
            double distance = Math.sqrt(Mth.square(x - pond.x()) + Mth.square(z - pond.z()));
            dry = Math.min(dry, distance / raggedness - pond.radius());
        }
        return SHORE - DEPTH * GielinorClimate.smoothstep(0, BED, -dry) + BANK * GielinorClimate.smoothstep(0, BANK_WIDTH, dry)
                + SLOPE * GielinorClimate.smoothstep(BANK_WIDTH, 0.8 * oasis.radius(), dry);
    }
}
