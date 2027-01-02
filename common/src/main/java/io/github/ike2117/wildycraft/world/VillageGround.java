package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ConcretePowderBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PipeBlock;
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
    private static final int CLEARED = 3;
    /** So much lower than it was, the ground is no longer only made even for the houses beside a lane. */
    private static final int CAVE = 3;

    private final WorldGenLevel level;
    private final ChunkAccess chunk;
    private final BoundingBox area;
    private final VillageLanes lanes;
    private final VillageStyle style;
    private final boolean isAbandoned;
    private final BlockState stone;
    private final BlockState earth;
    private final BlockState step;
    private final BlockState stairs;
    private final BlockState under;
    private final BlockState track;
    private final BlockState shaft;
    private final BlockState fence;
    private final Block boards;
    private final int arm;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    VillageGround(WorldGenLevel level, ChunkAccess chunk, BoundingBox area, VillageLanes lanes, VillageStyle style, boolean isAbandoned) {
        this.level = level;
        this.chunk = chunk;
        this.area = area;
        this.lanes = lanes;
        this.style = style;
        this.isAbandoned = isAbandoned;
        stone = style.ground().stone().get().defaultBlockState();
        earth = style.ground().earth().defaultBlockState();
        step = style.steps().stone().defaultBlockState();
        stairs = style.steps().stairs().defaultBlockState();
        under = style.steps().under().defaultBlockState();
        track = style.lane().track().get(0).defaultBlockState();
        shaft = style.lamp().shaft().get().defaultBlockState();
        fence = style.lamp().fence().get().defaultBlockState();
        boards = style.lane().boards().get();
        arm = style.lamp().arm();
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

    /**
     * To be called once all pieces in the chunk are finished. Powder that the path is made of falls where nothing firm is below it, and hardens beside water. The edge of
     * the path goes on there instead, and so it does in a deep cave: springs keep off villages, but what flows out of one farther away may still get there.
     *
     * @param natural the ground as it was before the caves
     */
    void settle(BoundingBox piece, boolean isHouse, GroundCells natural) {
        for (int x = Math.max(piece.minX(), area.minX()); x <= Math.min(piece.maxX(), area.maxX()); x++) {
            for (int z = Math.max(piece.minZ(), area.minZ()); z <= Math.min(piece.maxZ(), area.maxZ()); z++) {
                int y = isHouse ? piece.minY() : lanes.raised(x, z) - 1;
                if (at(x, y, z).getBlock() instanceof ConcretePowderBlock && !isSafe(x, y, z, isHouse, natural)) {
                    put(x, y, z, under);
                }
            }
        }
    }

    private boolean isSafe(int x, int y, int z, boolean isHouse, GroundCells natural) {
        return isFirm(x, y - 1, z) && !isWet(x, y, z) && (isHouse || lanes.land(x, z) >= natural.height(x, z) - CAVE);
    }

    /** Whether a block is ground that stays. Gravel may be over a cave, and falls as soon as something beside it changes. */
    private boolean isFirm(int x, int y, int z) {
        for (int below = 0; below < FOUNDATION; below++) {
            BlockState state = at(x, y - below, z);
            if (!(state.getBlock() instanceof FallingBlock)) {
                return GroundBlocks.isEarth(state);
            }
        }
        return false;
    }

    /** Whether water is beside or above a block, be it in something. Nobody knows whether the next chunk has its pieces yet, so what will be there is worked out. */
    private boolean isWet(int x, int y, int z) {
        for (Direction way : Direction.values()) {
            if (way == Direction.DOWN) {
                continue;
            }
            int besideX = x + way.getStepX();
            int besideZ = z + way.getStepZ();
            boolean isHere = besideX >= area.minX() && besideX <= area.maxX() && besideZ >= area.minZ() && besideZ <= area.maxZ();
            if (isHere ? at(besideX, y + way.getStepY(), besideZ).getFluidState().is(FluidTags.WATER) : staysWater(besideX, y, besideZ)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the terrain has water at a place in the next chunk that no board of a lane will take. Neither depends on what has been built there. */
    private boolean staysWater(int x, int y, int z) {
        int surface = lanes.land(x, z);
        boolean isWater = y < surface && y >= level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        return isWater && !(y == surface - 1 && lanes.isDrawn(x, z));
    }

    private BlockState at(int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z));
    }

    /** Without a word to the blocks beside it. In a world that stands, powder that is still to be replaced would harden. */
    private void put(int x, int y, int z, BlockState state) {
        // The game also says no if the block was there already.
        if (!level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE) && !at(x, y, z).equals(state)) {
            WildycraftMod.LOGGER.error("Could not put {} into a village at {}, {}, {}", state, x, y, z);
        }
    }

    // ---- Houses ----

    /** Takes a house's lowest layer down to the ground: earth below earth, and stone below its walls. */
    private void support(int x, int lowest, int z) {
        BlockState floor = at(x, lowest, z);
        // The cobwebs of an abandoned village are in place of some stones, which may be in the floor.
        boolean isWeb = isAbandoned && floor.is(Blocks.COBWEB);
        if (!isWeb && !GroundBlocks.isSolid(floor) && floor.getFluidState().isEmpty()) {
            return;
        }
        BlockState more = isEarthen(floor) ? earth : stone;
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
                || state.is(Blocks.GRAVEL) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.MUD) || state.is(Blocks.GRAY_CONCRETE_POWDER) || !state.getFluidState().isEmpty();
    }

    // ---- Lanes ----

    private void lane(BoundingBox piece, int x, int z) {
        int free = lanes.land(x, z);
        BlockState ground = at(x, free - 1, z);
        if (!ground.getFluidState().isEmpty() && lanes.top(x, z) == free) {
            clear(x, free, z);
        } else if (at(x, free, z).is(style.lamp().foot()) && !lanes.isLane(x, z)) {
            lamp(x, free, z, towards(piece, x, z));
        } else if (lanes.isLane(x, z)) {
            clear(x, free, z);
            step(x, free, z);
        }
    }

    /** Nothing stands on water, nor on a lane. */
    private void clear(int x, int free, int z) {
        for (int y = free; y < free + CLEARED; y++) {
            BlockState state = at(x, y, z);
            // The arm of a lamp that stands may be of the same block as the foot.
            if (y == free && state.is(style.lamp().foot()) || style.lane().goods().contains(state.getBlock())) {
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

    /**
     * A post on the foot at y, with a lantern on an arm over the lane. Where the ground there is as high as that, the lantern stands on the post. Nobody has
     * hung one up in an abandoned village.
     */
    private void lamp(int x, int y, int z, Direction way) {
        put(x, y + 1, z, shaft);
        for (int i = 2; i <= arm; i++) {
            put(x, y + i, z, fence);
        }
        int armX = x + way.getStepX();
        int armZ = z + way.getStepZ();
        BlockState lantern = Blocks.LANTERN.defaultBlockState();
        if (lanes.top(armX, armZ) >= y + arm - 1) {
            if (!isAbandoned) {
                put(x, y + arm + 1, z, lantern);
            }
            return;
        }
        put(x, y + arm, z, fence.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(way), true));
        put(armX, y + arm, armZ, fence.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(way.getOpposite()), true));
        if (!isAbandoned) {
            put(armX, y + arm - 1, armZ, lantern.setValue(LanternBlock.HANGING, true));
        }
    }

    /** Where the lane goes on higher, it is raised with stone if it has to be, and a stair lies on that, or track if it is level there. See {@link VillageLanes}. */
    private void step(int x, int free, int z) {
        int raised = lanes.raised(x, z);
        for (int y = free; y < raised; y++) {
            put(x, y, z, step);
        }
        VillageStair stair = lanes.stair(x, z);
        if (stair != null) {
            put(x, raised, z, stair.on(stairs));
        } else if (raised > free) {
            put(x, raised - 1, z, track);
        }
        BlockState ground = at(x, free - 1, z);
        // A path does not stay one below a block. Boards over water do.
        if (lanes.top(x, z) > free && !ground.is(boards)) {
            put(x, free - 1, z, ground.getFluidState().isEmpty() ? under : step);
        }
    }
}
