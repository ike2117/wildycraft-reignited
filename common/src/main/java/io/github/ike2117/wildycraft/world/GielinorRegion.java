package io.github.ike2117.wildycraft.world;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/**
 * Lands whose biomes belong together, and what their ground is like. {@code erosion} is the vanilla terrain parameter there (-1 is
 * alpine, 1 is flat), {@code variety} how much of the noise's own erosion is added, and {@code uplift} raises the ground, in
 * units of 128 blocks.
 */
enum GielinorRegion {
    TROLL_COUNTRY(GielinorBiome.TROLL_COUNTRY, -0.75, 0.15, 0.1),
    FREMENNIK(GielinorBiome.FREMENNIK_ICELANDS, -0.3, 0.4, 0.02),
    WILDERNESS(GielinorBiome.WILDERNESS, 0.15, 0.5, 0.04),
    MISTHALIN(GielinorBiome.MISTHALIN_PLAINS, 0.35, 0.4, 0.04),
    MORYTANIA(GielinorBiome.MORYTANIA_FOREST, 0.05, 0.4, 0.03),
    KANDARIN(GielinorBiome.KANDARIN_WOODLANDS, 0, 0.5, 0.03),
    TIRANNWN(GielinorBiome.TIRANNWN_FOREST, -0.25, 0.4, 0.03),
    DESERT(GielinorBiome.KHARIDIAN_DESERT, 0.3, 0.4, 0.04),
    VARLAMORE(GielinorBiome.VARLAMORE_SAVANNAH, 0.1, 0.5, 0.04),
    KARAMJA(GielinorBiome.KARAMJA_JUNGLE, 0, 0.4, 0.02),
    /** Not on land but in the deep sea, see {@link FossilIslands}. */
    FOSSIL_ISLAND(GielinorBiome.FOSSIL_MUSHROOM_FOREST, 0.75, 0.1, 0.02);

    private static final GielinorRegion[] ALL = values();
    static final int COUNT = ALL.length;

    private final GielinorBiome biome;
    private final double erosion;
    private final double variety;
    private final double uplift;

    GielinorRegion(GielinorBiome biome, double erosion, double variety, double uplift) {
        this.biome = biome;
        this.erosion = erosion;
        this.variety = variety;
        this.uplift = uplift;
    }

    /** The region that has a biome on most of its land, or null. */
    static @Nullable GielinorRegion of(ResourceKey<Biome> biome) {
        for (GielinorRegion region : ALL) {
            if (region.biome.key() == biome) {
                return region;
            }
        }
        return null;
    }

    /** The biome of most of its land. */
    GielinorBiome biome() {
        return biome;
    }

    double erosion(double noise) {
        return erosion + variety * noise;
    }

    double uplift() {
        return uplift;
    }
}
