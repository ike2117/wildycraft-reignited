package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The oases of a map's Kharidian Desert: hollows in the sand down to the level of the sea, so that there is water in the lowest
 * parts, with desert on all sides. They lie at positions in the world and not at warped ones, or some would be torn. The
 * ground sinks towards them from far outside their biome, and what grows and lies there follows from its height.
 */
final class GielinorOases {
    static final GielinorOases NONE = new GielinorOases(List.of());

    /** Sets the seed of their places apart from all else that follows from the map's. */
    private static final long SALT = 0x0A515L;
    /** Places are tried at one in so many blocks, up to this distance along each axis. */
    private static final int GRID = 32;
    private static final int REACH = 3200;
    private static final int ACROSS = 2 * REACH / GRID;
    private static final int MOST = 9;
    /** With fewer than this, smaller ones fill what room is left. */
    private static final int ENOUGH = 3;
    /** The distance between the middles of two. */
    private static final double APART = 350;
    /** The radii of the biome, before its edge is made ragged. */
    private static final double SMALLEST = 74;
    private static final double LARGEST = 100;
    /** How far the desert has to go on around one, in its radii. Where a desert has no room for that, less will do, for smaller ones. */
    private static final double[] ROOMS = {1.7, 1.4, 1.15, 1, 1, 1};
    private static final double[] SIZES = {1, 0.8, 0.65, 0.5, 0.45, 0.35};
    /** Blocks of desert that there have to be beyond the ragged edge. Less is for deserts that would have no oasis. */
    private static final double[] MARGINS = {52, 52, 52, 52, 16, 8};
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
    record Oasis(double x, double z, double radius, List<Pond> ponds) {
        private static Oasis at(double x, double z, double radius, RandomSource random) {
            List<Pond> ponds = new ArrayList<>();
            ponds.add(new Pond(x, z, radius * (0.27 + 0.06 * random.nextDouble())));
            double angle = random.nextDouble() * TURN;
            int springs = 1 + random.nextInt(3);
            for (int i = 0; i < springs; i++) {
                ponds.add(new Pond(x + 0.58 * radius * StrictMath.cos(angle), z + 0.58 * radius * StrictMath.sin(angle),
                        radius * (0.08 + 0.05 * random.nextDouble())));
                angle += TURN * (0.25 + 0.15 * random.nextDouble());
            }
            return new Oasis(x, z, radius, List.copyOf(ponds));
        }

        private double distanceTo(double blockX, double blockZ) {
            return Math.sqrt(Mth.square(blockX - x) + Mth.square(blockZ - z));
        }
    }

    private final List<Oasis> all;

    private GielinorOases(List<Oasis> all) {
        this.all = List.copyOf(all);
    }

    List<Oasis> all() {
        return all;
    }

    /** Finds places in a map's desert. There is one at the least wherever a desert is wider than a small oasis and the margin around it. */
    static GielinorOases plan(GielinorAtlas atlas) {
        List<Oasis> found = new ArrayList<>();
        byte[] desert = new byte[ACROSS * ACROSS];
        for (int i = 0; i < ROOMS.length && found.size() < (MARGINS[i] == MARGINS[0] ? ENOUGH : 1); i++) {
            plan(atlas, i, found, desert);
        }
        return new GielinorOases(found);
    }

    private static void plan(GielinorAtlas atlas, int attempt, List<Oasis> found, byte[] desert) {
        RandomSource random = RandomSource.create(atlas.seed() ^ SALT);
        int[] cells = new int[ACROSS * ACROSS];
        for (int i = 0; i < cells.length; i++) {
            // In an order drawn by chance, or all would be as far to one side of the desert as they can.
            int other = random.nextInt(i + 1);
            cells[i] = cells[other];
            cells[other] = i;
        }
        for (int i = 0; i < cells.length && found.size() < MOST; i++) {
            int cell = cells[i];
            double x = cell / ACROSS * GRID - REACH;
            double z = cell % ACROSS * GRID - REACH;
            if (!isDesert(atlas, desert, cell, x, z) || found.stream().anyMatch(oasis -> oasis.distanceTo(x, z) < APART)) {
                continue;
            }
            Oasis oasis = Oasis.at(x, z, SIZES[attempt] * Mth.lerp(random.nextDouble(), SMALLEST, LARGEST), random);
            if (hasRoom(atlas, oasis, ROOMS[attempt], MARGINS[attempt])) {
                found.add(oasis);
            }
        }
    }

    private static boolean isDesert(GielinorAtlas atlas, byte[] cache, int cell, double x, double z) {
        byte known = cache[cell];
        if (known == 0) {
            known = atlas.isDesert(x, z) ? (byte) 2 : (byte) 1;
            cache[cell] = known;
        }
        return known == 2;
    }

    private static boolean hasRoom(GielinorAtlas atlas, Oasis oasis, double room, double margin) {
        for (int i = 0; i < 2 * DIRECTIONS; i++) {
            double away = Math.max(oasis.radius() * room, oasis.radius() * WIDEST + margin) * (i < DIRECTIONS ? 1 : 0.5);
            double angle = TURN * i / DIRECTIONS;
            if (!atlas.isDesert(oasis.x() + away * StrictMath.cos(angle), oasis.z() + away * StrictMath.sin(angle))) {
                return false;
            }
        }
        return true;
    }

    /** Whether a position is in an oasis, by its biome. */
    boolean isIn(NormalNoise borders, double x, double z) {
        for (Oasis oasis : all) {
            double distance = oasis.distanceTo(x, z);
            if (distance < oasis.radius() * (1 + RAGGED)) {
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
        for (Oasis oasis : all) {
            double distance = oasis.distanceTo(x, z);
            if (distance < oasis.radius() * DESERT) {
                double raggedness = raggedness(borders, x, z);
                // The ragged part fades out with the oasis itself, or the ground would have a step where that ends.
                double own = 1 - GielinorAtlas.smoothstep(HOLLOW, DESERT, Math.max(distance, distance / raggedness) / oasis.radius());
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
        return SHORE - DEPTH * GielinorAtlas.smoothstep(0, BED, -dry) + BANK * GielinorAtlas.smoothstep(0, BANK_WIDTH, dry)
                + SLOPE * GielinorAtlas.smoothstep(BANK_WIDTH, 0.8 * oasis.radius(), dry);
    }
}
