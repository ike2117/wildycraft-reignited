package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
//? if >=1.20.5 {
import net.minecraft.core.RegistrationInfo;
//?}

public final class ModDimensions {
    public static final ResourceKey<Level> GIELINOR = ResourceKey.create(Registries.DIMENSION, WildycraftMod.id("gielinor"));
    public static final ResourceKey<LevelStem> GIELINOR_STEM = ResourceKey.create(Registries.LEVEL_STEM, WildycraftMod.id("gielinor"));
    public static final ResourceKey<DimensionType> GIELINOR_TYPE = ResourceKey.create(Registries.DIMENSION_TYPE, WildycraftMod.id("gielinor"));
    public static final ResourceKey<Biome> COMMON_FOREST = ResourceKey.create(Registries.BIOME, WildycraftMod.id("common_forest"));
    public static final ResourceKey<Biome> COMMON_DESERT = ResourceKey.create(Registries.BIOME, WildycraftMod.id("common_desert"));
    public static final ResourceKey<Biome> WILDERNESS = ResourceKey.create(Registries.BIOME, WildycraftMod.id("wilderness"));
    public static final ResourceKey<Biome> FREMENNIK_ICELANDS = ResourceKey.create(Registries.BIOME, WildycraftMod.id("fremennik_icelands"));
    public static final ResourceKey<Biome> MORYTANIA = ResourceKey.create(Registries.BIOME, WildycraftMod.id("morytania"));
    public static final ResourceKey<Biome> VOLCANIC_LANDS = ResourceKey.create(Registries.BIOME, WildycraftMod.id("volcanic_lands"));

    /**
     * Whether a level stem is Wildycraft's own Gielinor, which world generation settings count as stable like the
     * vanilla dimensions. Vanilla marks every other dimension experimental, so reopening a world asked about
     * experimental settings; 1.7.10 Forge dimensions never did.
     */
    public static boolean isStableGielinor(ResourceKey<LevelStem> key, LevelStem stem) {
        return key.equals(GIELINOR_STEM) && stem.type().is(GIELINOR_TYPE) && stem.generator() instanceof GielinorChunkGenerator;
    }

    /**
     * Before 26.1 the baked dimension registry is experimental whenever it holds more than the three vanilla
     * dimensions. It counts as stable when it holds the vanilla dimensions and Gielinor, and every entry is stable,
     * so dimensions of other datapacks or mods stay experimental.
     */
    public static boolean isStableCompleteWithGielinor(Registry<LevelStem> dimensions) {
        if (!dimensions.containsKey(GIELINOR_STEM) || !dimensions.containsKey(LevelStem.OVERWORLD)
                || !dimensions.containsKey(LevelStem.NETHER) || !dimensions.containsKey(LevelStem.END)) {
            return false;
        }
        for (var entry : dimensions.entrySet()) {
            //? if >=1.20.5 {
            Lifecycle lifecycle = dimensions.registrationInfo(entry.getKey()).map(RegistrationInfo::lifecycle).orElse(Lifecycle.experimental());
            //?} else {
            /*Lifecycle lifecycle = dimensions.lifecycle(entry.getValue());
            *///?}
            if (lifecycle != Lifecycle.stable()) {
                return false;
            }
        }
        return true;
    }

    private ModDimensions() {
    }
}
