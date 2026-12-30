package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The chunk that a part of a footpath is laid in. All that belongs to the path goes through this, and nothing outside of the chunk changes, so chunks fit
 * together in whatever order they are made.
 */
final class FootpathChunk {
    static final int SIDE = 16;
    static final int NONE = Integer.MIN_VALUE;
    /** More than the height of any tree. */
    private static final int TALLEST = 44;
    /** From here to the origin, a path only lies on earth and grass and not on what was built for the castle. */
    private static final int LUMBRIDGE = 260;

    final WorldGenLevel level;
    final int minX;
    final int minZ;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    FootpathChunk(WorldGenLevel level, int minX, int minZ) {
        this.level = level;
        this.minX = minX;
        this.minZ = minZ;
    }

    boolean has(int x, int z) {
        return x >= minX && x < minX + SIDE && z >= minZ && z < minZ + SIDE;
    }

    BlockState get(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    boolean set(int x, int y, int z, BlockState state) {
        return level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    boolean put(int x, int y, int z, Block block) {
        return set(x, y, z, block.defaultBlockState());
    }

    /** The Y of the highest block of the ground or of water and ice on it, below all trees and plants. */
    int top(int x, int z) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (int y = top; y > top - TALLEST; y--) {
            BlockState state = get(x, y, z);
            if (!state.getFluidState().isEmpty() || GroundBlocks.isEarth(state)) {
                return y;
            }
        }
        return NONE;
    }

    /** The Y of the ground below water, from its surface down. */
    int bed(int x, int surface, int z) {
        for (int y = surface; y > surface - TALLEST; y--) {
            BlockState state = get(x, y, z);
            if (GroundBlocks.isEarth(state) && !state.is(Blocks.ICE)) {
                return y;
            }
        }
        return NONE;
    }

    static boolean isWater(BlockState state) {
        return state.is(Blocks.ICE) || state.getFluidState().is(FluidTags.WATER);
    }

    /** Whether a block of the ground is the land's own. */
    static boolean isLand(BlockState state, int x, int z) {
        if (Math.max(Math.abs(x), Math.abs(z)) > LUMBRIDGE) {
            return GroundBlocks.isEarth(state);
        }
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL) || state.is(Blocks.SAND);
    }

    /** Takes plants, snow and leaves away over a block, but no wood. */
    void clear(int x, int y, int z, int height) {
        for (int i = 1; i <= height; i++) {
            BlockState state = get(x, y + i, z);
            boolean isPlant = !GroundBlocks.isSolid(state) && state.getFluidState().isEmpty();
            if (!state.isAir() && (isPlant || state.is(BlockTags.LEAVES) || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW))) {
                put(x, y + i, z, Blocks.AIR);
            }
        }
    }

    /** Takes the ground itself away from one height down to right above another, and what grew on it. */
    void cut(int x, int from, int to, int z) {
        clear(x, from, z, 2);
        for (int y = from; y > to; y--) {
            put(x, y, z, Blocks.AIR);
        }
    }

    /** Makes room over a height for somebody who walks there: takes away the bank too where that is higher. */
    void cutDown(int x, int y, int z, int height) {
        clear(x, y, z, height);
        for (int i = height; i > 0; i--) {
            if (GroundBlocks.isEarth(get(x, y + i, z))) {
                put(x, y + i, z, Blocks.AIR);
            }
        }
    }

    /** A post from a height down to the ground, through water. */
    void root(int x, int y, int z, BlockState state) {
        for (int at = y; at > y - TALLEST; at--) {
            if (at < y && GroundBlocks.isEarth(get(x, at, z)) && !get(x, at, z).is(Blocks.ICE)) {
                return;
            }
            set(x, at, z, state);
        }
    }
}
