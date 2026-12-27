package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorTints;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The snow on a square of land. Snow falls on a chunk once all else in it is finished, and then a tree of the next chunk may
 * reach into it. This moves the snow from below such a tree onto it, as if the tree had been there first.
 *
 * <p>In Gielinor's cold lands, snow also lies thick on trees, and the wind sweeps it off bare rock and old ice, but for the caps of the highest mountains.
 */
final class SnowCover {
    private static final int NONE = Integer.MIN_VALUE;
    /** The layers on a tree are this many, and up to two more. */
    private static final int THICK = 5;
    /** From somewhere in so many blocks above this height on, it stays on all rock. */
    private static final int CAPS = 180;
    private static final int CAPS_RAGGED = 24;

    private final WorldGenLevel level;
    private final int minX;
    private final int minZ;
    private final int width;
    /** The first block above each column, in chunks that are finished. */
    private final int[] tops;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    /** Remembers how high a square is before something is placed there. */
    SnowCover(WorldGenLevel level, int middleX, int middleZ, int reach) {
        this.level = level;
        minX = middleX - reach;
        minZ = middleZ - reach;
        width = 2 * reach + 1;
        tops = new int[width * width];
        for (int i = 0; i < tops.length; i++) {
            int x = minX + i % width;
            int z = minZ + i / width;
            tops[i] = isFinished(level.getChunk(x >> 4, z >> 4)) ? top(level, x, z) : NONE;
        }
    }

    /** Whether a chunk has all its features. */
    static boolean isFinished(ChunkAccess chunk) {
        //? if >=1.21 {
        return chunk.getPersistedStatus().isOrAfter(ChunkStatus.FEATURES);
        //?} else {
        /*return chunk.getStatus().isOrAfter(ChunkStatus.FEATURES);
        *///?}
    }

    private static int top(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
    }

    /** Lets snow fall anew on each column that is higher than it was. */
    void renew() {
        for (int i = 0; i < tops.length; i++) {
            int x = minX + i % width;
            int z = minZ + i / width;
            if (tops[i] != NONE && top(level, x, z) > tops[i]) {
                thaw(pos.set(x, tops[i], z));
                fall(level, pos.set(x, top(level, x, z), z));
            }
        }
    }

    /** Takes away what the cold did to a column when it was open to the sky. */
    private void thaw(BlockPos.MutableBlockPos open) {
        if (level.getBlockState(open).is(Blocks.SNOW)) {
            level.setBlock(open, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockState ground = level.getBlockState(open.move(0, -1, 0));
        if (ground.is(Blocks.ICE)) {
            level.setBlock(open, Blocks.WATER.defaultBlockState(), Block.UPDATE_CLIENTS);
        } else if (ground.hasProperty(BlockStateProperties.SNOWY) && ground.getValue(BlockStateProperties.SNOWY)) {
            level.setBlock(open, ground.setValue(BlockStateProperties.SNOWY, false), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Lets snow lie on a column as it does in Gielinor, and returns whether there is any.
     *
     * @param open the first block above it, which is moved
     */
    static boolean fall(WorldGenLevel level, BlockPos.MutableBlockPos open) {
        Holder<Biome> biome = level.getBiome(open);
        if (!biome.value().shouldSnow(level, open)) {
            return false;
        }
        boolean windy = biome.is(GielinorBiome.FREMENNIK_ICELANDS.key()) || biome.is(GielinorBiome.FREMENNIK_PEAKS.key())
                || biome.is(GielinorBiome.TROLL_COUNTRY.key());
        BlockState ground = level.getBlockState(open.move(0, -1, 0));
        open.move(0, 1, 0);
        boolean swept = windy && isRock(ground) && open.getY() < CAPS + chance(open) % CAPS_RAGGED
                && !GielinorTints.isDrift(open.getX(), open.getZ());
        int layers = windy && ground.is(BlockTags.LEAVES) ? THICK + chance(open) % 3 : 1;
        BlockState snow = swept ? Blocks.AIR.defaultBlockState()
                : Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers);
        level.setBlock(open, snow, Block.UPDATE_CLIENTS);
        if (!swept && ground.hasProperty(BlockStateProperties.SNOWY)) {
            level.setBlock(open.move(0, -1, 0), ground.setValue(BlockStateProperties.SNOWY, true), Block.UPDATE_CLIENTS);
        }
        return !swept;
    }

    /** A number that looks random, but is always the same at a place. */
    private static int chance(BlockPos pos) {
        long mixed = (pos.asLong() ^ 0x9E3779B97F4A7C15L) * 0xC2B2AE3D27D4EB4FL;
        return (int) (mixed >>> 40);
    }

    private static boolean isRock(BlockState state) {
        return state.is(Blocks.TUFF) || state.is(Blocks.ANDESITE) || state.is(Blocks.STONE) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.DEEPSLATE) || state.is(Blocks.DRIPSTONE_BLOCK) || state.is(Blocks.COBBLED_DEEPSLATE)
                || state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE);
    }
}
