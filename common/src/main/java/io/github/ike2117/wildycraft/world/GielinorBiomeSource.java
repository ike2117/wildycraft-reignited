package io.github.ike2117.wildycraft.world;

import com.mojang.datafixers.util.Pair;
//? if <1.21
//import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * Chooses Gielinor's biomes: sea, rivers and beaches from the height the terrain will have, and the land's biomes from
 * {@link GielinorLands its lands}. Biomes do not change with height.
 */
public final class GielinorBiomeSource extends BiomeSource {
    /**
     * Finds its biomes itself. The data files and worlds of earlier versions have a list of them, which is ignored: it would lack
     * those that came later.
     */
    private static final MapCodec<GielinorBiomeSource> MAP_CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(RegistryOps.<Biome, GielinorBiomeSource>retrieveGetter(Registries.BIOME)).apply(instance, GielinorBiomeSource::of));
    //? if >=1.21 {
    static final MapCodec<GielinorBiomeSource> CODEC = MAP_CODEC;
    //?} else {
    /*static final Codec<GielinorBiomeSource> CODEC = MAP_CODEC.codec();
    *///?}

    /** The height all of a column's climate is sampled at. */
    private static final int SAMPLE_Y = 64;
    private static final int MAX_SEARCH_SAMPLES = 1024;

    /** In the order of {@link GielinorBiome}. */
    private final List<Holder<Biome>> biomes;
    /** Chunks generate on several threads at once. */
    private final ThreadLocal<BiomeColumns> columns = ThreadLocal.withInitial(BiomeColumns::new);

    private GielinorBiomeSource(List<Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    private static GielinorBiomeSource of(HolderGetter<Biome> registry) {
        return new GielinorBiomeSource(GielinorBiome.ALL.stream().<Holder<Biome>>map(biome -> registry.getOrThrow(biome.key())).toList());
    }

    @Override
    //? if >=1.21 {
    protected MapCodec<? extends BiomeSource> codec() {
    //?} else {
    /*protected Codec<? extends BiomeSource> codec() {
    *///?}
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        return biomes.get(columns.get().get(quartX, quartZ, sampler).ordinal());
    }

    /** The biome of a column, by quart position. */
    public static GielinorBiome classify(int quartX, int quartZ, Climate.Sampler sampler) {
        DensityFunction.SinglePointContext context = column(quartX, quartZ);
        double continents = sampler.continentalness().compute(context);
        double height = height(context, sampler);
        if (GielinorClimate.isSea(continents, height)) {
            return GielinorBiome.GIELINOR_OCEAN;
        }
        int x = context.blockX();
        int z = context.blockZ();
        if (LumbridgeSite.HERE.covers(x, z, 0)) {
            return GielinorBiome.MISTHALIN_PLAINS;
        }
        GielinorLands lands = GielinorLands.of(sampler);
        LandPlace place = lands.at(x, z);
        if (lands.isOasis(place)) {
            return GielinorBiome.KHARIDIAN_OASIS;
        }
        // The pools of a tar swamp are its own, also below the patches that the other parts of the island have in it.
        GielinorBiome land = GielinorClimate.isUnderWater(height) && place.get(LandPlace.Measure.TAR) > 0
                ? GielinorBiome.FOSSIL_TAR_SWAMP : lands.land(place, true);
        double humidity = place.get(LandPlace.Measure.HUMIDITY);
        return GielinorClimate.classify(land, humidity, continents, sampler.erosion().compute(context), sampler.weirdness().compute(context),
                height);
    }

    /** Whether a column is in the sea. Quicker than to ask for its biome. */
    public static boolean isSea(int quartX, int quartZ, Climate.Sampler sampler) {
        DensityFunction.SinglePointContext context = column(quartX, quartZ);
        double continents = sampler.continentalness().compute(context);
        return GielinorClimate.isOffshore(continents) && GielinorClimate.isSea(continents, height(context, sampler));
    }

    private static double height(DensityFunction.SinglePointContext context, Climate.Sampler sampler) {
        return GielinorClimate.surfaceHeight(sampler.depth().compute(context), SAMPLE_Y);
    }

    /**
     * Whose land a column would be if it were dry: neither sea, river, beach, oasis nor Misthalin's woods. Without the patches in which lands mix
     * around their borders.
     */
    public static GielinorBiome region(int quartX, int quartZ, Climate.Sampler sampler) {
        GielinorLands lands = GielinorLands.of(sampler);
        return lands.land(lands.at(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ)), false);
    }

    /**
     * How much of a column's land is that of a region, from 0 to 1, whatever the biome there: 1 inside, and less where it goes over into
     * the land beside it.
     *
     * @param biome the one of most of the region's land. For any other, and in a level that is not Gielinor, this is 0.
     */
    public static double share(ServerLevel level, ResourceKey<Biome> biome, int x, int z) {
        GielinorLands lands = GielinorLands.find(level);
        GielinorRegion region = lands == null ? null : GielinorRegion.of(biome);
        return region == null ? 0 : lands.at(x, z).share(region);
    }

    private static DensityFunction.SinglePointContext column(int quartX, int quartZ) {
        return new DensityFunction.SinglePointContext(QuartPos.toBlock(quartX), SAMPLE_Y, QuartPos.toBlock(quartZ));
    }

    /** Like the vanilla search, but looks at each column once: biomes do not change with height here. */
    @Override
    public Pair<BlockPos, Holder<Biome>> findClosestBiome3d(BlockPos origin, int radius, int horizontalStep, int verticalStep,
            Predicate<Holder<Biome>> allowed, Climate.Sampler sampler, LevelReader level) {
        if (possibleBiomes().stream().noneMatch(allowed)) {
            return null;
        }
        int samples = Math.min(Math.floorDiv(radius, horizontalStep), MAX_SEARCH_SAMPLES);
        //? if >=26.1 {
        int y = Mth.clamp(origin.getY(), level.getMinY() + 1, level.getMaxY());
        //?} else {
        /*int y = Mth.clamp(origin.getY(), level.getMinBuildHeight() + 1, level.getMaxBuildHeight() - 1);
        *///?}
        for (BlockPos.MutableBlockPos column : BlockPos.spiralAround(BlockPos.ZERO, samples, Direction.EAST, Direction.SOUTH)) {
            int x = origin.getX() + column.getX() * horizontalStep;
            int z = origin.getZ() + column.getZ() * horizontalStep;
            Holder<Biome> biome = getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), sampler);
            if (allowed.test(biome)) {
                return Pair.of(new BlockPos(x, y, z), biome);
            }
        }
        return null;
    }
}
