package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Lays the {@link TrollRock bands of rock} bare wherever Troll Country is steep, on all sides of a mountain, and {@link GlacialCliff
 * rock and ice} on the mountains of the Fremennik. The surface rules
 * only know slopes to the north and the east. It looks at the {@link Ground#bare ground as the carvers left it}, which features
 * of the chunks beside it can change if an unfinished chunk is unloaded in between.
 *
 * <p>It has to come before all other features, those of the chunks beside it included: ore replaces stone but not tuff, so a vein
 * that reaches over a chunk's border would be cut off or not, depending on which chunk is finished first. So whichever is first
 * also does the columns of its neighbours that are {@link #MARGIN close to it}, and they leave those alone later.
 */
public final class TrollRockFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    /**
     * Veins of ore and patches of gravel or clay reach less far over a chunk's border. It is no more than half a chunk, so that
     * all chunks this close to a column are neighbours of each other, and one can see whether another was first.
     *
     * <p>The game's classic lakes can reach farther, up to 12 blocks over the border. So where one lies on a cliff, the bands
     * beyond the margin can, on rare occasions, differ with the order in which the chunks are finished.
     */
    private static final int MARGIN = 8;
    private static final int WIDTH = CHUNK + 2 * MARGIN;
    /** Ground is steep if it falls this much over two blocks. */
    private static final int STEEP = 2;
    /** Rock goes this far down at least, and no farther than the last. */
    private static final int THIN = 2;
    private static final int THICK = 240;
    /** Where less of the ground is Troll Country's than this, it has no more cliffs of that land. */
    private static final double FADED = 0.05;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    public TrollRockFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Ground ground = new Ground(level);
        int minX = (SectionPos.blockToSectionCoord(context.origin().getX()) << 4) - MARGIN;
        int minZ = (SectionPos.blockToSectionCoord(context.origin().getZ()) << 4) - MARGIN;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < WIDTH * WIDTH; i++) {
            int x = minX + i % WIDTH;
            int z = minZ + i / WIDTH;
            if (isDone(level, x, z)) {
                continue;
            }
            int top = ground.bareBelowSnow(x, z);
            if (top == Ground.WET) {
                continue;
            }
            Holder<Biome> biome = level.getBiome(pos.set(x, top, z));
            int foot = foot(ground, x, z, top);
            boolean icy = biome.is(GielinorBiome.FREMENNIK_PEAKS.key());
            if (foot <= top && (icy || biome.is(GielinorBiome.TROLL_COUNTRY.key()) || isTrollLand(level, x, z))) {
                placed |= column(ground, x, z, top, foot, icy);
            }
        }
        return placed;
    }

    /** Whether a cliff is there because of Troll Country, and only its biome another's: a patch of the land beside it, a river or the sea. */
    private static boolean isTrollLand(WorldGenLevel level, int x, int z) {
        return GielinorBiomeSource.share(level.getLevel(), GielinorBiome.TROLL_COUNTRY.key(), x, z) > FADED;
    }

    /** Whether a chunk that is finished has been close enough to a column to do it. */
    private static boolean isDone(WorldGenLevel level, int x, int z) {
        for (int i = 0; i < 4; i++) {
            int nearX = x + ((i & 1) == 0 ? -MARGIN : MARGIN);
            int nearZ = z + (i < 2 ? -MARGIN : MARGIN);
            if (SnowCover.isFinished(level.getChunk(SectionPos.blockToSectionCoord(nearX), SectionPos.blockToSectionCoord(nearZ)))) {
                return true;
            }
        }
        return false;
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
        int height = ground.bareBelowSnow(x, z);
        if (height != Ground.WET) {
            return height;
        }
        // A wall goes on below the water that it stands in.
        return Math.min(middle, ground.bareUnderWater(x, z));
    }

    private static boolean column(Ground ground, int x, int z, int top, int foot, boolean icy) {
        boolean placed = false;
        for (int y = foot; y <= top; y++) {
            placed |= isPlain(ground.get(x, y, z)) && ground.set(x, y, z, icy ? GlacialCliff.at(x, y, z) : TrollRock.at(x, y, z));
        }
        return placed;
    }

    /** What the surface rules put there. */
    private static boolean isPlain(BlockState state) {
        return state.is(Blocks.STONE) || state.is(Blocks.TUFF) || state.is(Blocks.ANDESITE) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.DRIPSTONE_BLOCK) || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
    }
}
