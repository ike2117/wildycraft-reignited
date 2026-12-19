package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;

public final class ModDimensions {
    public static final ResourceKey<Level> GIELINOR = ResourceKey.create(Registries.DIMENSION, WildycraftMod.id("gielinor"));
    public static final ResourceKey<DimensionType> GIELINOR_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, WildycraftMod.id("gielinor"));
    public static final ResourceKey<Biome> COMMON_FOREST = ResourceKey.create(Registries.BIOME, WildycraftMod.id("common_forest"));
    public static final ResourceKey<Biome> COMMON_DESERT = ResourceKey.create(Registries.BIOME, WildycraftMod.id("common_desert"));
    public static final ResourceKey<Biome> WILDERNESS = ResourceKey.create(Registries.BIOME, WildycraftMod.id("wilderness"));
    public static final ResourceKey<Biome> FREMENNIK_ICELANDS = ResourceKey.create(Registries.BIOME, WildycraftMod.id("fremennik_icelands"));
    public static final ResourceKey<Biome> MORYTANIA = ResourceKey.create(Registries.BIOME, WildycraftMod.id("morytania"));
    public static final ResourceKey<Biome> VOLCANIC_LANDS = ResourceKey.create(Registries.BIOME, WildycraftMod.id("volcanic_lands"));

    private ModDimensions() {
    }
}
