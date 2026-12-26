package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** The surface of a world that is being generated, for features that dig it up or build on it. */
final class Ground {
    static final int WET = Integer.MIN_VALUE;
    /** More than the height of any tree. */
    private static final int TALLEST = 40;

    private final WorldGenLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    Ground(WorldGenLevel level) {
        this.level = level;
    }

    /** One of the noises in the data files, seeded for the world. */
    static NormalNoise noise(WorldGenLevel level, String name) {
        return level.getLevel().getChunkSource().randomState()
                .getOrCreateNoise(ResourceKey.create(Registries.NOISE, WildycraftMod.id(name)));
    }

    /** The Y of the highest block of a column, plants and fluids included. */
    int top(int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
    }

    /** The same without fluids and plants. */
    int floor(int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
    }

    BlockState get(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    boolean isSolid(int x, int y, int z) {
        return GroundBlocks.isSolid(get(x, y, z));
    }

    /** Whether a block is part of the ground, and not of something that grew or lies on it. */
    boolean isEarth(int x, int y, int z) {
        return GroundBlocks.isEarth(get(x, y, z));
    }

    boolean isWet(int x, int y, int z) {
        return !get(x, y, z).getFluidState().isEmpty();
    }

    /** Sets a block and returns whether that changed anything, as all of these do. */
    boolean set(int x, int y, int z, BlockState state) {
        return level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    boolean put(int x, int y, int z, Block block) {
        return set(x, y, z, block.defaultBlockState());
    }

    /** Sets a block only where nothing but air or a plant is. */
    boolean fill(int x, int y, int z, BlockState state) {
        BlockState old = get(x, y, z);
        return (old.isAir() || old.canBeReplaced() && old.getFluidState().isEmpty()) && set(x, y, z, state);
    }

    /** Whether no column in a square has water or lava on top. */
    boolean isDry(int middleX, int middleZ, int radius) {
        for (int x = middleX - radius; x <= middleX + radius; x++) {
            for (int z = middleZ - radius; z <= middleZ + radius; z++) {
                if (isWet(x, top(x, z), z)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether a square is dry ground with nothing on it, no more than so many blocks higher or lower than the middle. */
    boolean isEven(int middleX, int middleZ, int radius, int most) {
        int height = floor(middleX, middleZ);
        for (int x = middleX - radius; x <= middleX + radius; x++) {
            for (int z = middleZ - radius; z <= middleZ + radius; z++) {
                if (!isLevel(x, z, height, most)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The same for one column and a given height. */
    boolean isLevel(int x, int z, int height, int most) {
        int floor = floor(x, z);
        return Math.abs(floor - height) <= most && isEarth(x, floor, z) && !isWet(x, top(x, z), z);
    }

    /**
     * The Y of the ground below all trees and plants, or {@link #WET} if there is a fluid on it. It is the same before and after
     * trees grow there, in this chunk or in one beside it.
     */
    int earth(int x, int z) {
        int top = top(x, z);
        for (int y = top; y > top - TALLEST; y--) {
            BlockState state = get(x, y, z);
            // Water freezes when its chunk is finished.
            if (!state.getFluidState().isEmpty() || state.is(Blocks.ICE)) {
                return WET;
            }
            if (GroundBlocks.isEarth(state)) {
                return y;
            }
        }
        return WET;
    }

    /** The Y of the surface of water that is one block deep, below trees and plants, or {@link #WET} if there is none. */
    int shallows(int x, int z) {
        int top = top(x, z);
        for (int y = top; y > top - TALLEST; y--) {
            BlockState state = get(x, y, z);
            if (!state.getFluidState().isEmpty() || GroundBlocks.isEarth(state)) {
                return state.is(Blocks.WATER) && isEarth(x, y - 1, z) ? y : WET;
            }
        }
        return WET;
    }

    /** Whether a column has water or lava on top, below trees and plants, no more than so many blocks from a height. */
    boolean isWetNear(int x, int z, int height, int most) {
        int top = top(x, z);
        for (int y = top; y > top - TALLEST; y--) {
            BlockState state = get(x, y, z);
            if (!state.getFluidState().isEmpty() || GroundBlocks.isEarth(state)) {
                return (state.is(Blocks.WATER) || state.is(Blocks.ICE)) && Math.abs(y - height) <= most;
            }
        }
        return false;
    }

    /**
     * The Y of the ground as the carvers left it, or {@link #WET} if water covers it. Features do not change it as long as the
     * chunk there stays loaded. But the game does not save these heights for a chunk that has its caves. If one is unloaded
     * before it is finished, it later gets them anew from its blocks, with all that features of the chunks beside it, such as
     * lakes, have dug or built there.
     */
    int bare(int x, int z) {
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1 == floor ? floor : WET;
    }

    /** The same for a column that may be under water: the Y of the bed. */
    int bareUnderWater(int x, int z) {
        return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
    }

    /** The same as {@link #bare}, but powder snow does not count as water. */
    int bareBelowSnow(int x, int z) {
        int bare = bare(x, z);
        boolean snowy = bare == WET && get(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1, z).is(Blocks.POWDER_SNOW);
        return snowy ? level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 : bare;
    }
}
