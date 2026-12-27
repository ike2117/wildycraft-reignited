package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/**
 * Every biome of the dimension. tools/gielinor/generate.py writes their files. Keep the two in step.
 */
public enum GielinorBiome {
    MISTHALIN_PLAINS("misthalin_plains"),
    MISTHALIN_WOODS("misthalin_woods"),
    KANDARIN_WOODLANDS("kandarin_woodlands"),
    WILDERNESS("wilderness"),
    WILDERNESS_VOLCANIC("wilderness_volcanic"),
    MORYTANIA_SWAMP("morytania_swamp"),
    MORYTANIA_FOREST("morytania_forest"),
    KHARIDIAN_DESERT("kharidian_desert"),
    KHARIDIAN_OASIS("kharidian_oasis"),
    KARAMJA_JUNGLE("karamja_jungle"),
    KARAMJA_VOLCANO("karamja_volcano"),
    FREMENNIK_ICELANDS("fremennik_icelands"),
    FREMENNIK_PEAKS("fremennik_peaks"),
    TROLL_COUNTRY("troll_country"),
    TIRANNWN_FOREST("tirannwn_forest"),
    VARLAMORE_SAVANNAH("varlamore_savannah"),
    FOSSIL_MUSHROOM_FOREST("fossil_mushroom_forest"),
    FOSSIL_TAR_SWAMP("fossil_tar_swamp"),
    FOSSIL_VALLEY("fossil_valley"),
    // The water, which is last. GielinorAir gives it the fog, the sky and the sounds of the lands around.
    GIELINOR_BEACH("gielinor_beach"),
    GIELINOR_RIVER("gielinor_river"),
    GIELINOR_OCEAN("gielinor_ocean");

    public static final List<GielinorBiome> ALL = List.of(values());

    private final String path;
    private final ResourceKey<Biome> key;

    GielinorBiome(String path) {
        this.path = path;
        this.key = ResourceKey.create(Registries.BIOME, WildycraftMod.id(path));
    }

    /** The biome's id without the mod's namespace. */
    public String path() {
        return path;
    }

    public ResourceKey<Biome> key() {
        return key;
    }
}
