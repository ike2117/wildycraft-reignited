package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

public final class GielinorChunkGenerator extends ChunkGenerator {
    //? if >=1.21 {
    static final com.mojang.serialization.MapCodec<GielinorChunkGenerator> CODEC =
            GielinorBiomeSource.CODEC.codec().fieldOf("biome_source").xmap(GielinorChunkGenerator::new, generator -> generator.source);
    //?} else {
    /*static final com.mojang.serialization.Codec<GielinorChunkGenerator> CODEC =
            GielinorBiomeSource.CODEC.fieldOf("biome_source").xmap(GielinorChunkGenerator::new, generator -> generator.source).codec();
    *///?}
    private final GielinorBiomeSource source;
    private volatile ThreadLocal<LegacyTerrain> terrain;

    private GielinorChunkGenerator(GielinorBiomeSource source) {
        super(source);
        this.source = source;
        this.terrain = ThreadLocal.withInitial(() -> new LegacyTerrain(0, source.layers()));
    }

    @Override
    //? if >=1.21 {
    protected com.mojang.serialization.MapCodec<GielinorChunkGenerator> codec() {
    //?} else {
    /*protected com.mojang.serialization.Codec<GielinorChunkGenerator> codec() {
    *///?}
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structures, RandomState random, long seed) {
        long effective = WildycraftConfig.useCustomSeed() ? WildycraftConfig.customSeed() : seed;
        var layers = new GielinorBiomeLayers(effective);
        source.setLayers(layers);
        terrain = ThreadLocal.withInitial(() -> new LegacyTerrain(effective, layers));
        return super.createState(structures, random, effective);
    }

    @Override
    public int getMinY() { return 0; }

    @Override
    public int getGenDepth() { return 256; }

    @Override
    public int getSeaLevel() { return 63; }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(
            //? if <1.21 {
            /*java.util.concurrent.Executor executor,
            *///?}
            Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        Block[] blocks = new Block[32768];
        terrain.get().generateTerrain(chunk.getPos().getMinBlockX() >> 4, chunk.getPos().getMinBlockZ() >> 4, blocks);
        write(chunk, blocks, true);
        return CompletableFuture.completedFuture(chunk);
    }

    private static Block[] read(ChunkAccess chunk) {
        Block[] blocks = new Block[32768];
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < blocks.length; i++) {
            blocks[i] = chunk.getBlockState(pos.set(i >> 11, i & 127, i >> 7 & 15)).getBlock();
        }
        return blocks;
    }

    private static void write(ChunkAccess chunk, Block[] blocks, boolean initial) {
        var floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < blocks.length; i++) {
            int x = i >> 11, y = i & 127, z = i >> 7 & 15;
            pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
            if (initial ? blocks[i] == Blocks.AIR : chunk.getBlockState(pos).is(blocks[i])) continue;
            BlockState state = blocks[i].defaultBlockState();
            //? if >=26.1 {
            chunk.setBlockState(pos, state, 0);
            //?} else {
            /*chunk.setBlockState(pos, state, false);
            *///?}
            floor.update(x, y, z, state);
            surface.update(x, y, z, state);
        }
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState random, ChunkAccess chunk) {
        Block[] blocks = read(chunk);
        terrain.get().replaceSurface(chunk.getPos().getMinBlockX() >> 4, chunk.getPos().getMinBlockZ() >> 4, blocks);
        write(chunk, blocks, false);
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes,
                             StructureManager structures, ChunkAccess chunk
                             //? if <26.1 {
                             /*, net.minecraft.world.level.levelgen.GenerationStep.Carving step
                             *///?}
    ) {
        //? if <26.1 {
        /*if (step != net.minecraft.world.level.levelgen.GenerationStep.Carving.AIR) return;
        *///?}
        int x = chunk.getPos().getMinBlockX() >> 4, z = chunk.getPos().getMinBlockZ() >> 4;
        LegacyTerrain worker = terrain.get();
        worker.selectChunk(x, z);
        Block[] blocks = read(chunk);
        new MapGenCavesRS().generate(worker, x, z, blocks);
        new MapGenRavineRS().generate(worker, x, z, blocks);
        write(chunk, blocks, false);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        if (level.getLevel().dimension() == ModDimensions.GIELINOR) {
            new GielinorDecoration(level, terrain.get(), chunk.getPos()).populate();
        }
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        var center = region.getCenter();
        NaturalSpawner.spawnMobsForChunkGeneration(region, region.getBiome(center.getMiddleBlockPosition(64)), center, region.getRandom());
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
        Block[] blocks = new Block[32768];
        terrain.get().generateTerrain(x >> 4, z >> 4, blocks);
        BlockState[] column = new BlockState[256];
        int start = ((x & 15) * 16 + (z & 15)) * 128;
        for (int y = 0; y < 256; y++) column[y] = (y < 128 ? blocks[start + y] : Blocks.AIR).defaultBlockState();
        return new NoiseColumn(0, column);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor height, RandomState random) {
        var column = getBaseColumn(x, z, height, random);
        for (int y = 127; y >= 0; y--) if (type.isOpaque().test(column.getBlock(y))) return y + 1;
        return 0;
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
    }
}
