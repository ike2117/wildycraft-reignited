package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Shifts the snow that vanilla has let fall on a chunk: more of it onto trees, and none on most of the bare rock. It looks at
 * every column, so it needs no placement of its own.
 */
public final class SnowDriftFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;

    public SnowDriftFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int minX = SectionPos.blockToSectionCoord(context.origin().getX()) << 4;
        int minZ = SectionPos.blockToSectionCoord(context.origin().getZ()) << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < CHUNK * CHUNK; i++) {
            int x = minX + i % CHUNK;
            int z = minZ + i / CHUNK;
            pos.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
            if (level.getBlockState(pos).is(Blocks.SNOW)) {
                placed |= SnowCover.fall(level, pos);
            }
        }
        return placed;
    }
}
