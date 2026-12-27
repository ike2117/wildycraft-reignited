package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The shape of one crater, which is different on every side: how far its edge is from the middle, how steep the wall is and how high
 * the rim. One side has slid down. It lies farther out, has hardly any rim, and is never too steep to walk out of the crater.
 */
public final class CraterShape {
    /** In radii, for a side like any other: how deep a crater is, and how high its rim. */
    static final double DEPTH = 0.36;
    private static final double RIM = 0.17;
    private static final double HIGHEST_RIM = 0.25;
    /** The least and the most that the edge is away from the middle, in radii. */
    private static final double NARROW = 0.68;
    private static final double WIDE = 1.38;
    /** How many blocks a wall rises for each one outwards. */
    private static final double SLOPE = 1;
    private static final double SLID = 0.55;
    private static final double SHEER = 1.7;
    /** The floor reaches at least this far from the middle, in radii and, but for small holes, in blocks. */
    private static final double LEAST_FLOOR = 0.15;
    private static final double LEAST_CORE = 3.6;
    private static final int WAVES = 5;

    private final double radius;
    /** For one to five waves around the crater, how much each adds to a side: along its cosine and its sine. */
    private final double[] edges = new double[2 * WAVES];
    private final double[] walls = new double[2 * WAVES];
    /** What {@link #look} found for one side: the distances to its edge and its floor, the slope and the height of the rim. */
    private double edge;
    private double floor;
    private double slope;
    private double rim;

    public CraterShape(RandomSource random, int radius) {
        this.radius = radius;
        double slid = random.nextDouble() * 2 * Math.PI;
        // Longer one way than the other, and longest towards the side that has slid down.
        wave(edges, 1, 0.13, slid);
        wave(edges, 2, 0.08 + 0.12 * random.nextDouble(), slid + (random.nextDouble() - 0.5) * 1.6);
        wave(edges, 3, 0.04 + 0.08 * random.nextDouble(), random.nextDouble() * 2 * Math.PI);
        wave(edges, 5, 0.05 * random.nextDouble(), random.nextDouble() * 2 * Math.PI);
        wave(walls, 1, -0.45, slid);
        wave(walls, 2, 0.1 + 0.2 * random.nextDouble(), random.nextDouble() * 2 * Math.PI);
        wave(walls, 3, 0.1 + 0.25 * random.nextDouble(), random.nextDouble() * 2 * Math.PI);
        wave(walls, 4, 0.15 * random.nextDouble(), random.nextDouble() * 2 * Math.PI);
    }

    private static void wave(double[] waves, int count, double size, double angle) {
        waves[2 * count - 2] = size * Math.cos(count * angle);
        waves[2 * count - 1] = size * Math.sin(count * angle);
    }

    /** No part of any crater of a radius is farther from its middle. */
    public static int reach(int radius) {
        return Mth.ceil(WIDE * radius + apron(HIGHEST_RIM * radius));
    }

    /** How far the ground around a crater is raised. */
    private static double apron(double rim) {
        return 2 + 1.6 * rim;
    }

    /** Works out the side on which a column lies, so many blocks from the middle. */
    private void look(double dx, double dz, double distance) {
        double cos = distance == 0 ? 1 : dx / distance;
        double sin = distance == 0 ? 0 : dz / distance;
        double far = 1;
        double steep = SLOPE;
        double waveCos = 1;
        double waveSin = 0;
        for (int i = 0; i < WAVES; i++) {
            double next = waveCos * cos - waveSin * sin;
            waveSin = waveSin * cos + waveCos * sin;
            waveCos = next;
            far += edges[2 * i] * waveCos + edges[2 * i + 1] * waveSin;
            steep += walls[2 * i] * waveCos + walls[2 * i + 1] * waveSin;
        }
        edge = radius * Mth.clamp(far, NARROW, WIDE);
        slope = Mth.clamp(steep, SLID, SHEER);
        rim = radius * Mth.clamp(RIM * (1 + 1.8 * (steep - SLOPE)), 0, HIGHEST_RIM);
        double least = Math.max(LEAST_FLOOR * radius, Math.min(LEAST_CORE, 0.4 * radius));
        floor = Math.max(least, edge - (DEPTH * radius + rim) / slope);
    }

    /**
     * How much higher the crater makes the ground of a column.
     *
     * @param bend a number around 0 that changes slowly from column to column, for ragged edges
     * @param lump the same for an uneven floor
     */
    public double rise(double dx, double dz, double bend, double lump) {
        double distance = Math.sqrt(dx * dx + dz * dz);
        look(dx, dz, distance);
        // The very middle stays level, as there may be lava in it.
        double off = distance + bend * 0.22 * radius * Battlefield.fade(LEAST_CORE, 2 * LEAST_CORE, distance);
        double heap = lump * 0.18 * radius * Battlefield.fade(LEAST_CORE, 2 * LEAST_CORE, distance);
        double deep = DEPTH * radius;
        if (off >= edge) {
            double out = Battlefield.fade(edge, edge + apron(rim), off);
            return Math.max(0, rim + heap) * (1 - out);
        }
        double up = Mth.clamp((off - floor) / (edge - floor), 0, 1);
        return Mth.lerp(up, heap - deep, Math.max(0, rim + heap));
    }

    /** From 0 on the floor to 1 at the edge, for the column that was last asked about. */
    double part(double distance) {
        return Mth.clamp((distance - floor) / (edge - floor), 0, 1);
    }

    /** Whether the side of the column that was last asked about has slid down. */
    boolean isSlid() {
        return slope < 0.72;
    }
}
