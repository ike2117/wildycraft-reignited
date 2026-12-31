package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Fits the pieces of a village to the ground of one chunk. Houses get foundations. Lanes take the height of the ground in each column, so what has to be
 * level is only built here: the lamps, whose posts the pieces have a foot for, and the steps where a lane rises.
 *
 * <p>What it goes by is the height that the terrain had before anything was built on it. That is known in the chunks beside this one, too, so the order in
 * which chunks are made does not matter.
 */
final class VillageGround {
    /** How deep a hollow below a house is filled up. */
    private static final int FOUNDATION = 12;
    private static final int POST = 3;
    private static final Direction[] WAYS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int CLEARED = 3;

    private final WorldGenLevel level;
    private final ChunkAccess chunk;
    private final BoundingBox area;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    VillageGround(WorldGenLevel level, ChunkAccess chunk, BoundingBox area) {
        this.level = level;
        this.chunk = chunk;
        this.area = area;
    }

    void finish(BoundingBox piece, boolean isHouse) {
        for (int x = Math.max(piece.minX(), area.minX()); x <= Math.min(piece.maxX(), area.maxX()); x++) {
            for (int z = Math.max(piece.minZ(), area.minZ()); z <= Math.min(piece.maxZ(), area.maxZ()); z++) {
                if (isHouse) {
                    support(x, piece.minY(), z);
                    GielinorStructure.join(chunk, pos.set(x, piece.minY(), z), piece.maxY());
                } else {
                    lane(piece, x, z);
                }
            }
        }
    }

    private BlockState at(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    private void put(int x, int y, int z, BlockState state) {
        level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    /** The first free block over the bare terrain. */
    private int free(int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }

    // ---- Houses ----

    /** Takes a house's lowest layer down to the ground: earth below earth, and stone below its walls. */
    private void support(int x, int lowest, int z) {
        BlockState floor = at(x, lowest, z);
        if (!GroundBlocks.isSolid(floor) && floor.getFluidState().isEmpty()) {
            return;
        }
        BlockState more = (isEarthen(floor) ? Blocks.DIRT : Blocks.COBBLESTONE).defaultBlockState();
        int bottom = Math.max(level.dimensionType().minY(), lowest - FOUNDATION);
        for (int y = lowest - 1; y >= bottom && !GroundBlocks.isEarth(at(x, y, z)); y--) {
            put(x, y, z, more);
        }
        // Grass does not live below other ground.
        if (at(x, lowest - 1, z).is(Blocks.GRASS_BLOCK)) {
            put(x, lowest - 1, z, Blocks.DIRT.defaultBlockState());
        }
    }

    private static boolean isEarthen(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND) || state.is(Blocks.COARSE_DIRT)
                || state.is(Blocks.GRAVEL) || !state.getFluidState().isEmpty();
    }

    // ---- Lanes ----

    private void lane(BoundingBox piece, int x, int z) {
        int free = free(x, z);
        BlockState ground = at(x, free - 1, z);
        if (!ground.getFluidState().isEmpty()) {
            clear(x, free, z);
        } else if (at(x, free, z).is(Blocks.STONE_BRICK_WALL)) {
            lamp(x, free, z, towards(piece, x, z));
        } else if (isTrack(ground) && at(x, free, z).isAir()) {
            step(piece, x, free, z);
        }
    }

    /** Nothing stands on water. */
    private void clear(int x, int free, int z) {
        for (int y = free; y < free + CLEARED; y++) {
            BlockState state = at(x, y, z);
            if (state.is(Blocks.STONE_BRICK_WALL) || state.is(Blocks.HAY_BLOCK) || state.is(Blocks.BARREL)) {
                put(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /** From the edge of a lane's piece to its middle. */
    private static Direction towards(BoundingBox piece, int x, int z) {
        if (x == piece.minX() || x == piece.maxX()) {
            return x == piece.minX() ? Direction.EAST : Direction.WEST;
        }
        int alongX = (piece.minX() + piece.maxX()) / 2 - x;
        int alongZ = (piece.minZ() + piece.maxZ()) / 2 - z;
        boolean isAtEnd = z == piece.minZ() || z == piece.maxZ();
        if (isAtEnd || Math.abs(alongZ) >= Math.abs(alongX)) {
            return alongZ > 0 ? Direction.SOUTH : Direction.NORTH;
        }
        return alongX > 0 ? Direction.EAST : Direction.WEST;
    }

    /** A post on the foot at y, with a lantern on an arm over the lane. Where the ground there is as high as that, the lantern stands on the post. */
    private void lamp(int x, int y, int z, Direction arm) {
        BlockState fence = Blocks.OAK_FENCE.defaultBlockState();
        for (int i = 1; i <= POST; i++) {
            put(x, y + i, z, fence);
        }
        int armX = x + arm.getStepX();
        int armZ = z + arm.getStepZ();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        if (free(armX, armZ) >= y + POST - 1) {
            put(x, y + POST + 1, z, lantern);
            return;
        }
        put(x, y + POST, z, fence.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(arm), true));
        put(armX, y + POST, armZ, fence.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(arm.getOpposite()), true));
        put(armX, y + POST - 1, armZ, lantern.setValue(LanternBlock.HANGING, true));
    }

    private static boolean isTrack(BlockState state) {
        return state.is(Blocks.DIRT_PATH) || state.is(Blocks.GRAVEL) || state.is(Blocks.COARSE_DIRT);
    }

    /** Where the lane goes on one block higher, a stair of stone lies before that, and where it is two, a block to get up on. */
    private void step(BoundingBox piece, int x, int free, int z) {
        for (Direction way : WAYS) {
            int rise = isLane(piece, x + way.getStepX(), z + way.getStepZ()) ? free(x + way.getStepX(), z + way.getStepZ()) - free : 0;
            if (rise <= 0 || free(x - way.getStepX(), z - way.getStepZ()) > free) {
                continue;
            }
            put(x, free, z, rise == 1 ? Blocks.COBBLESTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, way) : Blocks.COBBLESTONE.defaultBlockState());
            // A path does not stay one below a block.
            put(x, free - 1, z, Blocks.DIRT.defaultBlockState());
            return;
        }
    }

    /** Whether the lane goes on there. In the chunk beside this one it may not have been laid yet, so there it does if the piece is as long that way. */
    private boolean isLane(BoundingBox piece, int x, int z) {
        if (x < piece.minX() || x > piece.maxX() || z < piece.minZ() || z > piece.maxZ()) {
            return false;
        }
        if (x < area.minX() || x > area.maxX()) {
            return piece.getXSpan() >= piece.getZSpan();
        }
        if (z < area.minZ() || z > area.maxZ()) {
            return piece.getZSpan() >= piece.getXSpan();
        }
        BlockState ground = at(x, free(x, z) - 1, z);
        return isTrack(ground) || ground.is(Blocks.DIRT) && at(x, free(x, z), z).is(Blocks.COBBLESTONE_STAIRS);
    }
}
