package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Fills the part of a volcano's crater that lies in one chunk with lava, up to the level {@link GielinorAtlas} gives.
 * It looks at every column of the chunk, so it needs no placement of its own.
 */
final class CraterLavaFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    /** The most lava in a column, in case a ravine cut the crater's floor. */
    private static final int MAX_DEPTH = 24;

    CraterLavaFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ServerChunkCache chunks = level.getLevel().getChunkSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        BlockPos origin = context.origin();
        int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int x = minX; x < minX + CHUNK; x++) {
            for (int z = minZ; z < minZ + CHUNK; z++) {
                int top = lavaAt(x, z, sampler);
                placed |= top != GielinorAtlas.NO_LAVA && fill(level, pos.set(x, top, z));
            }
        }
        return placed;
    }

    private static int lavaAt(int x, int z, Climate.Sampler sampler) {
        DensityFunction.SinglePointContext column = new DensityFunction.SinglePointContext(x, 0, z);
        return GielinorAtlas.craterLava(GielinorAtlas.warpX(x, z, sampler.temperature().compute(column)),
                GielinorAtlas.warpZ(x, z, sampler.humidity().compute(column)));
    }

    /** Lava from a position down to the first block that is not air. */
    private static boolean fill(WorldGenLevel level, BlockPos.MutableBlockPos pos) {
        BlockState lava = Blocks.LAVA.defaultBlockState();
        int depth = 0;
        while (depth < MAX_DEPTH && level.isEmptyBlock(pos)) {
            level.setBlock(pos, lava, Block.UPDATE_CLIENTS);
            pos.move(0, -1, 0);
            depth++;
        }
        return depth > 0;
    }
}
