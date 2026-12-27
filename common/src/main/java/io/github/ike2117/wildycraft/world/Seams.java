package io.github.ike2117.wildycraft.world;

import net.minecraft.util.Mth;

/**
 * A web of lines through a world: where the cells of a jittered grid meet. It depends on the seed and the position alone, so it
 * goes on from chunk to chunk. Works out one position at a time, so make one for each chunk.
 */
public final class Seams {
    /** The distance where no line is near. */
    public static final int NONE = 100;
    private static final int NEIGHBOURS = 9;

    private final long seed;
    private final int cell;
    /** One line in so many of 100 is left out. */
    private final int shut;
    /** The squares of the distances to the points of the three closest cells, and where those points are. */
    private final double[] near = new double[3];
    private final double[] pointX = new double[3];
    private final double[] pointZ = new double[3];
    private final long[] hashes = new long[3];
    private double distance;

    public Seams(long seed, int cell, int shut) {
        this.seed = seed;
        this.cell = cell;
        this.shut = shut;
    }

    /** The distance to the line between the two closest cells, or {@link #NONE} if that one is left out. */
    public double at(double x, double z) {
        find(x, z);
        distance = to(1);
        return Math.floorMod((hashes[0] >>> 32) + (hashes[1] >>> 32), 100) < shut ? NONE : distance;
    }

    /** How far the last position is from the next place where three lines meet: roughly, and never too much. */
    public double toCrossing() {
        return Math.max(0, to(2) - distance);
    }

    /** How far along its line the last position is from the middle between the two points. The same from both sides of it. */
    public double along(double x, double z) {
        double dx = pointX[1] - pointX[0];
        double dz = pointZ[1] - pointZ[0];
        double offX = x - (pointX[0] + pointX[1]) / 2;
        double offZ = z - (pointZ[0] + pointZ[1]) / 2;
        return Math.abs(offZ * dx - offX * dz) / Math.max(Math.sqrt(dx * dx + dz * dz), 1);
    }

    /** Whether the last position is on the one side of its line, which is the same side all along it. */
    public boolean isLeft() {
        return hashes[0] < hashes[1];
    }

    private double to(int other) {
        double apart = Math.sqrt(Mth.square(pointX[other] - pointX[0]) + Mth.square(pointZ[other] - pointZ[0]));
        return (near[other] - near[0]) / (2 * Math.max(apart, 1));
    }

    private void find(double x, double z) {
        int column = Mth.floor(x / cell);
        int row = Mth.floor(z / cell);
        for (int i = 0; i < near.length; i++) {
            near[i] = Double.MAX_VALUE;
        }
        for (int i = 0; i < NEIGHBOURS; i++) {
            long hash = hash(column + i % 3 - 1, row + i / 3 - 1);
            double cellX = (column + i % 3 - 1 + (hash & 0xFFFF) / 65536.0) * cell;
            double cellZ = (row + i / 3 - 1 + (hash >>> 16 & 0xFFFF) / 65536.0) * cell;
            insert(Mth.square(cellX - x) + Mth.square(cellZ - z), cellX, cellZ, hash);
        }
    }

    private void insert(double square, double x, double z, long hash) {
        int place = near.length;
        while (place > 0 && square < near[place - 1]) {
            place--;
        }
        for (int i = near.length - 1; i > place; i--) {
            near[i] = near[i - 1];
            pointX[i] = pointX[i - 1];
            pointZ[i] = pointZ[i - 1];
            hashes[i] = hashes[i - 1];
        }
        if (place < near.length) {
            near[place] = square;
            pointX[place] = x;
            pointZ[place] = z;
            hashes[place] = hash;
        }
    }

    private long hash(int column, int row) {
        long hash = seed ^ column * 0x9E3779B97F4A7C15L ^ row * 0xC2B2AE3D27D4EB4FL;
        hash = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return hash ^ hash >>> 31;
    }
}
