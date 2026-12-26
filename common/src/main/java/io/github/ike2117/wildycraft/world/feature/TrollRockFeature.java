package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Lays the {@link TrollRock bands of rock} bare wherever Troll Country is steep, on all sides of a mountain. The surface rules
 * only know slopes to the north and the east. It looks at every column of a chunk, and only at the ground as it was before any
 * feature, so it does not matter which chunk is finished first.
 */
public final class TrollRockFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    /** Ground is steep if it falls this much over two blocks. */
    private static final int STEEP = 2;
    /** Rock goes this far down at least, and no farther than the last. */
    private static final int THIN = 2;
    private static final int THICK = 24;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public TrollRockFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Ground ground = new Ground(level);
        int minX = SectionPos.blockToSectionCoord(context.origin().getX()) << 4;
        int minZ = SectionPos.blockToSectionCoord(context.origin().getZ()) << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < CHUNK * CHUNK; i++) {
            int x = minX + i % CHUNK;
            int z = minZ + i / CHUNK;
            int top = ground.bare(x, z);
            if (top != Ground.WET && level.getBiome(pos.set(x, top, z)).is(GielinorBiome.TROLL_COUNTRY.key())) {
                int foot = foot(ground, x, z, top);
                placed |= foot <= top && column(ground, x, z, top, foot);
            }
        }
        return placed;
    }

    /** The lowest block of a column that has to be rock, or one that is higher than its top if the ground is not steep. */
    private static int foot(Ground ground, int x, int z, int top) {
        int beside = top;
        int beyond = top;
        for (int[] side : SIDES) {
            beside = Math.min(beside, height(ground, x + side[0], z + side[1], top));
            beyond = Math.min(beyond, height(ground, x + 2 * side[0], z + 2 * side[1], top));
        }
        return top - Math.min(beside, beyond) < STEEP ? top + 1 : Math.max(top - THICK, Math.min(top - THIN, beside + 1));
    }

    private static int height(Ground ground, int x, int z, int middle) {
        int height = ground.bare(x, z);
        return height == Ground.WET ? middle : height;
    }

    private static boolean column(Ground ground, int x, int z, int top, int foot) {
        boolean placed = false;
        for (int y = foot; y <= top; y++) {
            placed |= isPlain(ground.get(x, y, z)) && ground.set(x, y, z, TrollRock.at(x, y, z));
        }
        return placed;
    }

    /** What the surface rules put there. Ores and lakes stay. */
    private static boolean isPlain(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.TUFF) || state.is(Blocks.ANDESITE) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.DRIPSTONE_BLOCK);
    }
}
