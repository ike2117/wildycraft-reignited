package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.world.level.WorldGenLevel;

/**
 * The parts of Fossil Island. The surface rules in {@code tools/gielinor/surface.py} read the same two noises and use the
 * same numbers, so that tar, sand and turf lie where these say.
 */
enum FossilZone {
    COAST, SWAMP, MUSHROOMS, VALLEY;

    /** At and below this Y there are beaches. */
    static final int BEACH = 65;
    private static final int LOWLAND = 71;
    private static final double SWAMPY = 0.22;
    private static final double FUNGAL = 0.1;

    static FossilZone at(WorldGenLevel level, int x, int y, int z) {
        if (y <= LOWLAND && Ground.noise(level, "gielinor_fossil_swamp").getValue(x, 0, z) > SWAMPY) {
            return SWAMP;
        }
        if (y <= BEACH) {
            return COAST;
        }
        return Ground.noise(level, "gielinor_fossil_fungus").getValue(x, 0, z) > FUNGAL ? MUSHROOMS : VALLEY;
    }
}
