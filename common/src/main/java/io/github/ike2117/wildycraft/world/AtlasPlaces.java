package io.github.ike2117.wildycraft.world;

import java.util.Arrays;
import org.jetbrains.annotations.Nullable;

/**
 * What one thread has measured lately on one map. About a dozen of the terrain's functions ask for the same columns of a chunk, one
 * function after the other for all of them, and each needs the same distances to coasts, rivers and regions. So this has
 * room for all columns that the game samples for one chunk, and some more.
 *
 * <p>Everything in it only depends on the map and the position, so it is the same whether it was measured now or before.
 */
final class AtlasPlaces {
    private static final int SIDE = 8;
    private static final int MASK = SIDE - 1;
    /** The game samples one column in this many blocks. */
    private static final int STEP = 4;

    /** By position in the world, which each has kept beside its warped one. */
    private final Place[] columns = new Place[SIDE * SIDE];
    private final int anchors;
    /** The last one asked for, and one for positions that belong to no column. */
    private @Nullable Place last;
    private @Nullable Place stray;

    /** What there is to know about a position, named after the methods of {@link GielinorAtlas} that find it out. */
    enum Measure {
        INLAND, PARTED, BEYOND, RIVER, VALLEY, OPEN_LAND, FJELL, TAR, ISLE,
        /** The distance to the closest anchor. */
        NEAREST,
        /** The weights of all anchors together. */
        WEIGHT;

        private static final int COUNT = values().length;
    }

    /** Measurements at one warped position. Those that nobody has taken yet are NaN. */
    static final class Place {
        private double x = Double.NaN;
        private double z = Double.NaN;
        private double wx = Double.NaN;
        private double wz = Double.NaN;
        private final double[] measures = new double[Measure.COUNT];
        /** Of each anchor. Only valid once {@link Measure#NEAREST} and {@link Measure#WEIGHT} are known. */
        private final double[] distances;
        private final double[] weights;

        private Place(int anchors) {
            distances = new double[anchors];
            weights = new double[anchors];
        }

        private Place moveTo(double newX, double newZ) {
            wx = newX;
            wz = newZ;
            Arrays.fill(measures, Double.NaN);
            return this;
        }

        double wx() {
            return wx;
        }

        double wz() {
            return wz;
        }

        boolean lacks(Measure measure) {
            return Double.isNaN(measures[measure.ordinal()]);
        }

        double get(Measure measure) {
            return measures[measure.ordinal()];
        }

        void set(Measure measure, double value) {
            measures[measure.ordinal()] = value;
        }

        double[] distances() {
            return distances;
        }

        double[] weights() {
            return weights;
        }
    }

    AtlasPlaces(int anchors) {
        this.anchors = anchors;
    }

    /** The column at a position in the world, or null if it has not been here lately. */
    @Nullable Place find(double x, double z) {
        Place place = columns[slot(x, z)];
        if (place == null || place.x != x || place.z != z) {
            return null;
        }
        last = place;
        return place;
    }

    /** Remembers where the warp takes a position in the world. */
    Place put(double x, double z, double wx, double wz) {
        int slot = slot(x, z);
        Place place = columns[slot];
        if (place == null) {
            place = new Place(anchors);
            columns[slot] = place;
        }
        place.x = x;
        place.z = z;
        last = place.moveTo(wx, wz);
        return place;
    }

    /** What is known of a warped position. It stays valid until this is asked for another one. */
    Place at(double wx, double wz) {
        Place place = last;
        if (place != null && place.wx == wx && place.wz == wz) {
            return place;
        }
        place = stray;
        if (place == null) {
            place = new Place(anchors);
            stray = place;
        } else if (place.wx == wx && place.wz == wz) {
            return place;
        }
        return place.moveTo(wx, wz);
    }

    private static int slot(double x, double z) {
        return Math.floorDiv((int) x, STEP) & MASK | (Math.floorDiv((int) z, STEP) & MASK) * SIDE;
    }
}
