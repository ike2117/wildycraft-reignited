package io.github.ike2117.wildycraft.world;

import net.minecraft.util.Mth;

/**
 * Decides whose land a column is from its climate, and its biome from that and the height of its ground. Pure functions, called
 * from many threads.
 *
 * <p>Temperature splits the world into cold, cool, warm and hot belts, so that cold and hot lands never meet, and humidity splits a
 * belt into lands. The numbers here, together with the two noises in {@code tools/gielinor/terrain.py}, make each land about as
 * wide as it is meant to be. They depend on each other: a land that gets more humidity takes it from its neighbours. The test
 * {@code gielinor.region_sizes} measures them.
 */
final class GielinorClimate {
    static final double SEA_LEVEL = 63;
    private static final double BLOCKS_PER_OFFSET = 128;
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

    /** Temperatures between the cold, cool, warm and hot lands. */
    static final double COLD = -0.181;
    static final double MILD = 0.062;
    static final double HOT = 0.192;
    /** Humidities between which the cold land is Troll Country. It is the Fremennik's on both sides, or it would be too wide. */
    private static final double TROLL_FROM = -0.057;
    private static final double TROLL_TO = 0.237;
    /** The cool lands: the Wilderness below the first, Morytania from the second. */
    private static final double WILD = -0.117;
    private static final double BOGGY = 0.326;
    /** Where the two would meet if there were no Misthalin between them. */
    private static final double BETWEEN = 0.08;
    /** The warm lands: Tirannwn is more humid than this. */
    private static final double ELVEN = 0.283;
    /** The hot lands: desert below the first, and jungle from the second. */
    private static final double ARID = -0.132;
    private static final double JUNGLE = 0.416;
    /** Half the width of the climate over which one land's ground goes over into the next one's. */
    private static final double SOFT = 0.045;
    /** The Wilderness is volcanic so far inside its own climate. */
    private static final double VOLCANIC = 0.0815;

    private GielinorClimate() {
    }

    static double smoothstep(double from, double to, double value) {
        double t = Mth.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** The depth function has the ground at Y = 128 + 128 * offset. */
    static double offsetOf(double y) {
        return y / BLOCKS_PER_OFFSET - 1;
    }

    static double heightOf(double offset) {
        return (offset + 1) * BLOCKS_PER_OFFSET;
    }

    /** So many blocks as a height offset. */
    static double offsets(double blocks) {
        return blocks / BLOCKS_PER_OFFSET;
    }

    /** The Y of the ground, before 3D noise, from the terrain's depth function at a given Y. */
    static double surfaceHeight(double depth, int y) {
        return y + depth * BLOCKS_PER_OFFSET;
    }

    static boolean isUnderWater(double height) {
        return height < WATERLINE;
    }

    /** Whether a column is in the sea, whatever land it would be otherwise. */
    static boolean isSea(double continents, double height) {
        return isUnderWater(height) && isOffshore(continents);
    }

    /** Whether low ground is sea there, and not a lake. */
    static boolean isOffshore(double continents) {
        return continents <= SHORE;
    }

    /** The biome of a column that is neither in the sea nor in an oasis and whose land, were it dry, is {@code land}. */
    static GielinorBiome classify(GielinorBiome land, double humidity, double continents, double erosion, double weirdness,
            double height) {
        boolean river = Math.abs(weirdness) < RIVER && erosion > MOUNTAIN && continents > SHORE;
        if (isUnderWater(height)) {
            return river ? GielinorBiome.GIELINOR_RIVER : drowned(land);
        }
        if (continents < (isFossilIsland(land) ? FOSSIL_SHORE : BEHIND_SHORE) && height < BEACH_TOP && !hasOwnShore(land)) {
            return GielinorBiome.GIELINOR_BEACH;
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
            case WILDERNESS, WILDERNESS_VOLCANIC, MORYTANIA_SWAMP, MORYTANIA_FOREST, FREMENNIK_ICELANDS, FREMENNIK_PEAKS,
                    TROLL_COUNTRY, KHARIDIAN_DESERT -> true;
            default -> false;
        };
    }

    // ---- Whose land it is ----

    /**
     * Whose land it is by the climate alone.
     *
     * @param room how much of its climate Misthalin has: 1 nearly everywhere, and less the closer one is to the Misthalin around the
     *        origin. So no other part of it lies against that one, which would make it larger in some worlds than in others.
     */
    static GielinorRegion region(double temperature, double humidity, double room) {
        if (temperature < COLD) {
            return humidity >= TROLL_FROM && humidity < TROLL_TO ? GielinorRegion.TROLL_COUNTRY : GielinorRegion.FREMENNIK;
        }
        if (temperature < MILD) {
            if (humidity < wild(room)) {
                return GielinorRegion.WILDERNESS;
            }
            return humidity < boggy(room) ? GielinorRegion.MISTHALIN : GielinorRegion.MORYTANIA;
        }
        if (temperature < HOT) {
            return humidity < ELVEN ? GielinorRegion.KANDARIN : GielinorRegion.TIRANNWN;
        }
        if (humidity < ARID) {
            return GielinorRegion.DESERT;
        }
        return humidity < JUNGLE ? GielinorRegion.VARLAMORE : GielinorRegion.KARAMJA;
    }

    /**
     * How much of a position is each region's, which goes from 1 to 0 around its borders. All of them together are 1. More than half
     * is only ever the share of the {@link #region} itself.
     */
    static void shares(double temperature, double humidity, double room, double[] shares) {
        double notCold = above(temperature, COLD);
        double notCool = above(temperature, MILD);
        double hot = above(temperature, HOT);
        double cold = 1 - notCold;
        double cool = notCold - notCool;
        double warm = notCool - hot;
        double troll = above(humidity, TROLL_FROM) - above(humidity, TROLL_TO);
        shares[GielinorRegion.TROLL_COUNTRY.ordinal()] = cold * troll;
        shares[GielinorRegion.FREMENNIK.ordinal()] = cold * (1 - troll);
        double notWild = above(humidity, wild(room));
        double boggy = above(humidity, boggy(room));
        shares[GielinorRegion.WILDERNESS.ordinal()] = cool * (1 - notWild);
        shares[GielinorRegion.MISTHALIN.ordinal()] = cool * (notWild - boggy);
        shares[GielinorRegion.MORYTANIA.ordinal()] = cool * boggy;
        double elven = above(humidity, ELVEN);
        shares[GielinorRegion.KANDARIN.ordinal()] = warm * (1 - elven);
        shares[GielinorRegion.TIRANNWN.ordinal()] = warm * elven;
        double notArid = above(humidity, ARID);
        double jungle = above(humidity, JUNGLE);
        shares[GielinorRegion.DESERT.ordinal()] = hot * (1 - notArid);
        shares[GielinorRegion.VARLAMORE.ordinal()] = hot * (notArid - jungle);
        shares[GielinorRegion.KARAMJA.ordinal()] = hot * jungle;
        shares[GielinorRegion.FOSSIL_ISLAND.ordinal()] = 0;
    }

    private static double above(double value, double border) {
        return smoothstep(border - SOFT, border + SOFT, value);
    }

    private static double wild(double room) {
        return Mth.lerp(room, BETWEEN, WILD);
    }

    private static double boggy(double room) {
        return Mth.lerp(room, BETWEEN, BOGGY);
    }

    /** How far inside the volcanic part of the Wilderness a climate is; negative outside. That is the middle of a Wilderness, away from other lands. */
    static double volcanic(double temperature, double humidity) {
        return Math.min(WILD - humidity, Math.min(temperature - COLD, MILD - temperature)) - VOLCANIC;
    }

    /** Whether a volcano may be about: only in and beside the Wilderness and Karamja. */
    static boolean mayHaveVolcano(double temperature, double humidity) {
        double beside = 4 * SOFT;
        return temperature > COLD - beside && temperature < MILD + beside && humidity < BETWEEN + beside
                || temperature > HOT - beside && humidity > JUNGLE - beside;
    }
}
