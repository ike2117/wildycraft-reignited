package io.github.ike2117.wildycraft.world;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * What one thread knows of one column's land. About a dozen of the terrain's functions ask for the same columns of a chunk, one function
 * after the other, and each needs the same climate. So whatever has been measured stays here until the place moves on.
 * It is its own context for the noises, so asking them allocates nothing.
 */
final class LandPlace implements DensityFunction.FunctionContext {
    /** Measurements that several functions need. Those that nobody has taken yet are NaN. */
    enum Measure {
        TEMPERATURE, HUMIDITY, CONTINENTS, EROSION, WEIRDNESS,
        /** The distance from the origin, and the same made ragged. */
        FAR, RAGGED,
        /** As the terrain has them. */
        MAPPED_CONTINENTS, HEIGHT,
        /** How far inside a Fossil Island this is, and how far inside its tar swamp. */
        ISLAND, TAR,
        /** Its position as the parts of a Fossil Island see it, whose borders wind because of that. */
        BENT_X, BENT_Z,
        /** See {@link GielinorGround}. */
        OPEN_LAND, FJELL;

        private static final int COUNT = values().length;
    }

    private final GielinorLands lands;
    private final double[] measures = new double[Measure.COUNT];
    private final double[] shares = new double[GielinorRegion.COUNT];
    private boolean isShared;
    private boolean isVisited;
    private int x;
    private int z;

    LandPlace(GielinorLands lands) {
        this.lands = lands;
    }

    boolean isAt(int blockX, int blockZ) {
        return isVisited && x == blockX && z == blockZ;
    }

    LandPlace moveTo(int blockX, int blockZ) {
        x = blockX;
        z = blockZ;
        isVisited = true;
        isShared = false;
        for (int i = 0; i < Measure.COUNT; i++) {
            measures[i] = Double.NaN;
        }
        return this;
    }

    @Override
    public int blockX() {
        return x;
    }

    @Override
    public int blockY() {
        return 0;
    }

    @Override
    public int blockZ() {
        return z;
    }

    /** A measurement, which is taken now if nobody has asked for it before. */
    double get(Measure measure) {
        double known = measures[measure.ordinal()];
        if (Double.isNaN(known)) {
            known = lands.measure(this, measure);
            measures[measure.ordinal()] = known;
        }
        return known;
    }

    /** How much of this place is a region's: 1 inside, 0 outside, and in between around the border. */
    double share(GielinorRegion region) {
        return shares()[region.ordinal()];
    }

    double[] shares() {
        if (!isShared) {
            lands.share(this, shares);
            isShared = true;
        }
        return shares;
    }

    /** 0 wherever the land is not this region's, and up to 1 farther in. */
    double within(GielinorRegion region) {
        return GielinorClimate.smoothstep(0.5, 0.95, share(region));
    }

    /** Roughly how many blocks this is from the shore; negative at sea. */
    double inland() {
        return 1000 * (get(Measure.MAPPED_CONTINENTS) + 0.15);
    }

    double distanceTo(double blockX, double blockZ) {
        return Math.sqrt(Mth.square(x - blockX) + Mth.square(z - blockZ));
    }
}
