package io.github.ike2117.wildycraft.world;

import java.util.List;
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
    /** Rivers run where weirdness is near zero, unless erosion is so low that the valley is a mountain pass. */
    private static final double RIVER = 0.05;
    private static final double MOUNTAIN = -0.375;
    private static final double OASIS = 0.13;
    private static final double OASIS_TOP = SEA_LEVEL + 9;
    /** How much a step away from a biome's ideal climate counts, next to a step out of its region on the map. */
    private static final double CLIMATE_WEIGHT = 3;

    /** The climate a biome likes best, for the lands beyond the map. */
    private record Niche(GielinorBiome biome, double temperature, double humidity, double erosion) {
        double fit(double t, double h, double e) {
            return -CLIMATE_WEIGHT * (Mth.square(t - temperature) + Mth.square(h - humidity) + 0.5 * Mth.square(e - erosion));
        }
    }

    private static final List<Niche> NICHES = List.of(
            new Niche(GielinorBiome.MISTHALIN_PLAINS, 0.05, -0.25, 0.3),
            new Niche(GielinorBiome.KANDARIN_WOODLANDS, 0.15, 0.25, 0),
            new Niche(GielinorBiome.WILDERNESS, -0.25, -0.5, 0.25),
            new Niche(GielinorBiome.WILDERNESS_VOLCANIC, -0.15, -0.6, -0.55),
            new Niche(GielinorBiome.MORYTANIA_SWAMP, -0.1, 0.4, 0.7),
            new Niche(GielinorBiome.MORYTANIA_FOREST, -0.25, 0.2, 0),
            new Niche(GielinorBiome.KHARIDIAN_DESERT, 0.7, -0.25, 0.2),
            new Niche(GielinorBiome.KARAMJA_JUNGLE, 0.5, 0.45, 0.1),
            new Niche(GielinorBiome.KARAMJA_VOLCANO, 0.5, 0.3, -0.7),
            new Niche(GielinorBiome.FREMENNIK_ICELANDS, -0.6, 0.25, 0.15),
            new Niche(GielinorBiome.TROLL_COUNTRY, -0.55, 0, -0.65),
            new Niche(GielinorBiome.TIRANNWN_FOREST, 0.15, 0.6, -0.25),
            new Niche(GielinorBiome.VARLAMORE_SAVANNAH, 0.4, -0.2, 0.1),
            new Niche(GielinorBiome.FOSSIL_MUSHROOM_FOREST, 0.3, 0.55, 0.75));

    private GielinorClimate() {
    }

    /** The Y of the ground, before 3D noise, from the terrain's depth function at a given Y. */
    static double surfaceHeight(double depth, int y) {
        return y + depth * 128;
    }

    static GielinorBiome classify(double x, double z, double temperature, double humidity, double continents, double erosion,
            double weirdness, double height) {
        double wx = GielinorAtlas.warpX(x, z, temperature);
        double wz = GielinorAtlas.warpZ(x, z, humidity);
        GielinorBiome land = land(wx, wz, temperature, humidity, erosion);
        boolean river = Math.abs(weirdness) < RIVER && erosion > MOUNTAIN && continents > SHORE;
        if (height < WATERLINE) {
            if (continents <= SHORE) {
                return GielinorBiome.GIELINOR_OCEAN;
            }
            return river ? GielinorBiome.GIELINOR_RIVER : drowned(land);
        }
        if (continents < BEHIND_SHORE && height < BEACH_TOP && !hasOwnShore(land)) {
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

    /** Low ground away from the coast and the rivers: the swamp has pools, elsewhere it is a lake. */
    private static GielinorBiome drowned(GielinorBiome land) {
        return land == GielinorBiome.MORYTANIA_SWAMP ? land : GielinorBiome.GIELINOR_RIVER;
    }

    private static boolean wooded(double humidity, double weirdness) {
        return humidity * 0.6 + weirdness > 0.12;
    }

    /** Regions whose own ground runs down to the sea, without a sandy beach. */
    private static boolean hasOwnShore(GielinorBiome land) {
        return switch (land) {
            case WILDERNESS, WILDERNESS_VOLCANIC, MORYTANIA_SWAMP, MORYTANIA_FOREST, FREMENNIK_ICELANDS, TROLL_COUNTRY,
                    FOSSIL_MUSHROOM_FOREST, KHARIDIAN_DESERT -> true;
            default -> false;
        };
    }

    /** The region with the best mix of a near place on the map and a fitting climate. */
    private static GielinorBiome land(double wx, double wz, double temperature, double humidity, double erosion) {
        double authority = GielinorAtlas.authority(wx, wz);
        if (authority > 0 && GielinorAtlas.onVolcano(wx, wz)) {
            return GielinorBiome.KARAMJA_VOLCANO;
        }
        GielinorBiome best = GielinorBiome.MISTHALIN_PLAINS;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Niche niche : NICHES) {
            double score = 0;
            if (authority > 0) {
                score += authority * GielinorAtlas.affinity(niche.biome(), wx, wz);
            }
            if (authority < 1) {
                score += (1 - authority) * niche.fit(temperature, humidity, erosion);
            }
            if (score > bestScore) {
                bestScore = score;
                best = niche.biome();
            }
        }
        return best;
    }
}
