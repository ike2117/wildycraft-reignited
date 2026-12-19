package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

public final class GielinorBiomeSource extends BiomeSource {
    //? if >=1.21 {
    static final com.mojang.serialization.MapCodec<GielinorBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance ->
    //?} else {
    /*static final com.mojang.serialization.Codec<GielinorBiomeSource> CODEC = RecordCodecBuilder.create(instance ->
    *///?}
            instance.group(
                    Biome.CODEC.fieldOf("forest").forGetter(source -> source.biomes.get(0)),
                    Biome.CODEC.fieldOf("desert").forGetter(source -> source.biomes.get(1)),
                    Biome.CODEC.fieldOf("wilderness").forGetter(source -> source.biomes.get(2)),
                    Biome.CODEC.fieldOf("snow").forGetter(source -> source.biomes.get(3)),
                    Biome.CODEC.fieldOf("morytania").forGetter(source -> source.biomes.get(4)),
                    Biome.CODEC.fieldOf("volcanic").forGetter(source -> source.biomes.get(5)),
                    Biome.CODEC.fieldOf("ocean").forGetter(source -> source.biomes.get(6)),
                    Biome.CODEC.fieldOf("river").forGetter(source -> source.biomes.get(7)),
                    Biome.CODEC.fieldOf("beach").forGetter(source -> source.biomes.get(8)),
                    Biome.CODEC.fieldOf("mushroom_fields").forGetter(source -> source.biomes.get(9))
            ).apply(instance, GielinorBiomeSource::new));

    private final List<Holder<Biome>> biomes;
    private volatile GielinorBiomeLayers layers = new GielinorBiomeLayers(0);
    private final ThreadLocal<Tile> cache = ThreadLocal.withInitial(Tile::new);

    @SafeVarargs
    private GielinorBiomeSource(Holder<Biome>... biomes) {
        this.biomes = List.of(biomes);
    }

    GielinorBiomeLayers layers() {
        return layers;
    }

    void setLayers(GielinorBiomeLayers layers) {
        this.layers = layers;
    }

    @Override
    //? if >=1.21 {
    protected com.mojang.serialization.MapCodec<GielinorBiomeSource> codec() {
    //?} else {
    /*protected com.mojang.serialization.Codec<GielinorBiomeSource> codec() {
    *///?}
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        Tile tile = cache.get();
        var current = layers;
        if (tile.layers != current || tile.x != x >> 4 || tile.z != z >> 4) {
            tile.layers = current;
            tile.x = x >> 4;
            tile.z = z >> 4;
            tile.ids = current.sampleQuarterArea(tile.x * 16, tile.z * 16, 16, 16);
        }
        return biomes.get(GielinorBiomeLayers.index(tile.ids[(x & 15) + (z & 15) * 16]));
    }

    private static final class Tile {
        GielinorBiomeLayers layers;
        int x, z;
        int[] ids;
    }
}
