package io.github.ike2117.wildycraft.world.carver;

import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.WorldCarver;

/**
 * Runs a 1.6.4 generator as a modern carver. It never asks the aquifer, which would fill everything below sea level with
 * water while aquifers are off.
 *
 * <p>The game seeds each carver with the world seed plus its place in the biome's list. Caves have to come first in
 * every biome of the dimension: then they lie where 1.6.4 would have put them for the same seed. Ravines come second, so
 * they have 1.6.4's shape and frequency but not its places.
 */
abstract class ClassicCarver extends WorldCarver<ClassicCarverConfig> {
    ClassicCarver() {
        super(ClassicCarverConfig.CODEC);
    }

    abstract boolean carve(CarveArea area, RandomSource random, int startX, int startZ, int rarity);

    @Override
    public int getRange() {
        return ClassicTunnel.RANGE;
    }

    /** Always true: 1.6.4 draws other random numbers before the one that decides. */
    @Override
    public boolean isStartChunk(ClassicCarverConfig config, RandomSource random) {
        return true;
    }

    @Override
    public boolean carve(CarvingContext context, ClassicCarverConfig config, ChunkAccess chunk,
            Function<BlockPos, Holder<Biome>> biomes, RandomSource random, Aquifer aquifer, ChunkPos start, CarvingMask mask) {
        CarveArea area = new ChunkArea(chunk, config, mask, context.getMinGenY());
        return carve(area, random, start.getMinBlockX(), start.getMinBlockZ(), config.rarity());
    }

    private static final class ChunkArea implements CarveArea {
        private final ChunkAccess chunk;
        private final ClassicCarverConfig config;
        private final CarvingMask mask;
        private final int minX;
        private final int minY;
        private final int minZ;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        ChunkArea(ChunkAccess chunk, ClassicCarverConfig config, CarvingMask mask, int minY) {
            this.chunk = chunk;
            this.config = config;
            this.mask = mask;
            this.minX = chunk.getPos().getMinBlockX();
            this.minY = minY;
            this.minZ = chunk.getPos().getMinBlockZ();
        }

        @Override
        public int minBlockX() {
            return minX;
        }

        @Override
        public int minBlockZ() {
            return minZ;
        }

        @Override
        public BlockState get(int x, int y, int z) {
            return chunk.getBlockState(cursor.set(minX + x, minY + y, minZ + z));
        }

        @Override
        public void set(int x, int y, int z, BlockState state) {
            cursor.set(minX + x, minY + y, minZ + z);
            //? if >=26.1 {
            chunk.setBlockState(cursor, state);
            //?} else {
            /*chunk.setBlockState(cursor, state, false);
            *///?}
            mask.set(x, minY + y, z);
        }

        @Override
        public boolean carvable(BlockState state) {
            return state.is(config.replaceable);
        }
    }
}
