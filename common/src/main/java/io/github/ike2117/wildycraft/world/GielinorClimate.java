package io.github.ike2117.wildycraft.world;

import net.minecraft.util.Mth;

/** Decides a column's biome from its climate and the height of its ground. Pure functions, called from many threads. */
final class GielinorClimate {
    private static final double SEA_LEVEL = 63;
    /** Ground below this is under water, apart from what the 3D noise adds. */
    private static final double WATERLINE = SEA_LEVEL - 1.5;
    private static final double BEACH_TOP = SEA_LEVEL + 3;
    /** Continentalness of the shore and of the land right behind it, on the vanilla scale. */
    private static final double SHORE = -0.11;
    private static final double BEHIND_SHORE = -0.075;
    /** The same on Fossil Island, which is so low that its beaches would be very wide. */
    private static final double FOSSIL_SHORE = -0.118;
    /** Rivers run where weirdness is near zero, unless erosion is so low that the valley is a mountain pass. */
    private static final double RIVER = 0.05;
    private static final double MOUNTAIN = -0.375;
    private static final double OASIS = 0.13;
    private static final double OASIS_TOP = SEA_LEVEL + 9;
    /** Temperatures between the cold, cool, warm and hot lands beyond the map. */
    private static final double COLD = -0.27;
    private static final double MILD = 0;
    private static final double HOT = 0.31;

    private GielinorClimate() {
    }

    /** The Y of the ground, before 3D noise, from the terrain's depth function at a given Y. */
    static double surfaceHeight(double depth, int y) {
        return y + depth * 128;
    }

    /** Whether a column is in the sea, whatever land it would be otherwise. */
    static boolean isSea(double continents, double height) {
        return height < WATERLINE && isOffshore(continents);
    }

    /** Whether low ground is sea there, and not a lake. */
    static boolean isOffshore(double continents) {
        return continents <= SHORE;
    }

    /** The biome of a column that is not in the sea and whose land, were it dry, is {@code land}. */
    static GielinorBiome classify(GielinorBiome land, double humidity, double continents, double erosion, double weirdness,
            double height) {
        boolean river = Math.abs(weirdness) < RIVER && erosion > MOUNTAIN && continents > SHORE;
        if (height < WATERLINE) {
            return river ? GielinorBiome.GIELINOR_RIVER : drowned(land);
        }
        if (continents < (isFossilIsland(land) ? FOSSIL_SHORE : BEHIND_SHORE) && height < BEACH_TOP && !hasOwnShore(land)) {
            return GielinorBiome.GIELINOR_BEACH;
        }
        if (land == GielinorBiome.KHARIDIAN_DESERT) {
            boolean oasis = Math.abs(weirdness) < OASIS && erosion > MOUNTAIN && height < OASIS_TOP && continents > SHORE;
            return oasis ? GielinorBiome.KHARIDIAN_OASIS : land;
        }
        if (land == GielinorBiome.MISTHALIN_PLAINS) {
            return wooded(humidity, weirdness) ? GielinorBiome.MISTHALIN_WOODS : land;
        }
        return land;
    }

    static boolean isFossilIsland(GielinorBiome land) {
        return land == GielinorBiome.FOSSIL_MUSHROOM_FOREST || land == GielinorBiome.FOSSIL_TAR_SWAMP || land == GielinorBiome.FOSSIL_VALLEY;
    }

    /** Low ground away from the coast and the rivers: the swamps have pools, elsewhere it is a lake. */
    private static GielinorBiome drowned(GielinorBiome land) {
        boolean swamp = land == GielinorBiome.MORYTANIA_SWAMP || land == GielinorBiome.FOSSIL_TAR_SWAMP;
        return swamp ? land : GielinorBiome.GIELINOR_RIVER;
    }

    private static boolean wooded(double humidity, double weirdness) {
        return Mth.clamp(humidity, -0.5, 0.5) * 0.25 + weirdness > 0.15;
    }

    /** Regions whose own ground runs down to the sea, without a sandy beach. */
    private static boolean hasOwnShore(GielinorBiome land) {
        return switch (land) {
            case WILDERNESS, WILDERNESS_VOLCANIC, MORYTANIA_SWAMP, MORYTANIA_FOREST, FREMENNIK_ICELANDS, TROLL_COUNTRY,
                    KHARIDIAN_DESERT -> true;
            default -> false;
        };
    }

    /** The temperature at which {@link #land} chooses a biome, or its like for the islands, which have no part in that. */
    static double warmth(GielinorBiome biome) {
        return switch (biome) {
            case FREMENNIK_ICELANDS, TROLL_COUNTRY -> -0.6;
            case WILDERNESS, WILDERNESS_VOLCANIC, MORYTANIA_FOREST, MORYTANIA_SWAMP -> -0.13;
            case KANDARIN_WOODLANDS, TIRANNWN_FOREST, FOSSIL_MUSHROOM_FOREST -> 0.15;
            case KHARIDIAN_DESERT, KARAMJA_JUNGLE, VARLAMORE_SAVANNAH -> 0.5;
            default -> 0;
        };
    }

    /** The humidity at which {@link #land} chooses a biome. */
    static double wetness(GielinorBiome biome) {
        return switch (biome) {
            case WILDERNESS_VOLCANIC -> -0.6;
            case FOSSIL_MUSHROOM_FOREST -> 0.6;
            case WILDERNESS, TROLL_COUNTRY -> -0.34;
            case KHARIDIAN_DESERT -> -0.4;
            case KANDARIN_WOODLANDS -> 0.05;
            case VARLAMORE_SAVANNAH -> 0.03;
            case KARAMJA_JUNGLE -> 0.24;
            case TIRANNWN_FOREST, MORYTANIA_SWAMP -> 0.4;
            case MORYTANIA_FOREST, FREMENNIK_ICELANDS -> 0.35;
            default -> -0.1;
        };
    }

    /**
     * Whose land it is beyond the map. Temperature changes over several thousand blocks and splits the world into wide
     * belts, so that cold and hot lands never meet, and humidity splits a belt into lands. Erosion, which changes much
     * faster, only tells apart biomes that belong together. Karamja and Fossil Island are islands on the map and nowhere else.
     */
    static GielinorBiome land(double temperature, double humidity, double erosion) {
        if (temperature < COLD) {
            boolean high = humidity - 0.2 * Mth.clamp(-erosion - 0.25, 0, 0.5) < 0.02;
            return high ? GielinorBiome.TROLL_COUNTRY : GielinorBiome.FREMENNIK_ICELANDS;
        }
        if (temperature < MILD) {
            return coolLand(temperature, humidity, erosion);
        }
        if (temperature <= HOT) {
            return warmLand(humidity);
        }
        return humidity < -0.12 ? GielinorBiome.KHARIDIAN_DESERT : GielinorBiome.VARLAMORE_SAVANNAH;
    }

    private static GielinorBiome coolLand(double temperature, double humidity, double erosion) {
        if (humidity < -0.15) {
            // Well inside the Wilderness, away from the snow and from the warm lands.
            boolean volcanic = humidity < -0.42 && temperature >= -0.2 && temperature < -0.04;
            return volcanic ? GielinorBiome.WILDERNESS_VOLCANIC : GielinorBiome.WILDERNESS;
        }
        if (humidity < 0.12) {
            return GielinorBiome.MISTHALIN_PLAINS;
        }
        boolean swamp = erosion > 0.05 && (humidity >= 0.3 || humidity >= 0.18 && erosion > 0.35);
        return swamp ? GielinorBiome.MORYTANIA_SWAMP : GielinorBiome.MORYTANIA_FOREST;
    }

    private static GielinorBiome warmLand(double humidity) {
        if (humidity < -0.1) {
            return GielinorBiome.MISTHALIN_PLAINS;
        }
        return humidity < 0.2 ? GielinorBiome.KANDARIN_WOODLANDS : GielinorBiome.TIRANNWN_FOREST;
    }
}
