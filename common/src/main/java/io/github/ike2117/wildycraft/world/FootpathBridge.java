package io.github.ike2117.wildycraft.world;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Builds the part of a footpath's crossing that lies in one chunk. A column's blocks follow from its place on the crossing alone, but for how deep it goes. */
final class FootpathBridge {
    /** The rails of a bridge are so far from its middle, and the boards end there. */
    static final int RAIL = 2;
    private static final int BAY = 5;
    private static final int HEADROOM = 3;
    /** Every so many blocks in a brook there is a gap between two stones. */
    private static final int STRIDE = 3;

    private final FootpathChunk chunk;
    private final FootpathCrossing crossing;
    private final FootpathBlocks blocks;

    private FootpathBridge(FootpathChunk chunk, FootpathCrossing crossing) {
        this.chunk = chunk;
        this.crossing = crossing;
        this.blocks = FootpathBlocks.of(crossing.biome());
    }

    static void build(FootpathChunk chunk, FootpathCrossing crossing) {
        FootpathBridge bridge = new FootpathBridge(chunk, crossing);
        for (int i = 0; i < FootpathChunk.SIDE * FootpathChunk.SIDE; i++) {
            int x = chunk.minX + i % FootpathChunk.SIDE;
            int z = chunk.minZ + i / FootpathChunk.SIDE;
            if (covers(crossing, x, z)) {
                bridge.column(x, z, crossing.along(x, z), crossing.beside(x, z));
            }
        }
    }

    /** Whether a column belongs to a crossing and not to the path before and after it. */
    static boolean covers(FootpathCrossing crossing, int x, int z) {
        int on = crossing.along(x, z);
        return on > 0 && on < crossing.length() && Math.abs(crossing.beside(x, z)) <= RAIL;
    }

    private void column(int x, int z, int on, int beside) {
        if (!crossing.isBridge()) {
            stone(x, z, on, beside);
            return;
        }
        int halves = crossing.halves(on);
        // The block that the boards' upper side is in, or right on top of.
        int deck = Math.floorDiv(halves - 1, 2);
        chunk.cutDown(x, deck, z, HEADROOM);
        boolean isRail = Math.abs(beside) == RAIL;
        if (isRail && isPost(on)) {
            chunk.root(x, deck + 1, z, blocks.log().defaultBlockState());
            return;
        }
        boolean isHalf = Math.floorMod(halves, 2) == 1;
        BlockState slab = blocks.slab().defaultBlockState();
        chunk.set(x, deck, z, slab.setValue(SlabBlock.TYPE, isRail && isHalf ? SlabType.DOUBLE : isHalf ? SlabType.BOTTOM : SlabType.TOP));
        if (isRail) {
            chunk.set(x, deck + 1, z, fence(on));
        }
    }

    /** Whether there are posts in a row: at both ends, and about every {@link #BAY} blocks between. */
    private boolean isPost(int on) {
        int last = crossing.length() - 1;
        int bays = Math.max(1, Math.round((float) (last - 1) / BAY));
        int bay = Math.round((float) (on - 1) * bays / Math.max(1, last - 1));
        return on == 1 + Math.round((float) bay * (last - 1) / bays);
    }

    private int railAt(int on) {
        return Math.floorDiv(crossing.halves(on) - 1, 2) + 1;
    }

    private BlockState fence(int on) {
        Direction along = crossing.along();
        boolean isOnEven = railAt(on + 1) == railAt(on);
        boolean isBackEven = railAt(on - 1) == railAt(on);
        return connected(connected(blocks.fence().defaultBlockState(), along, isOnEven), along.getOpposite(), isBackEven);
    }

    private static BlockState connected(BlockState fence, Direction side, boolean isConnected) {
        return switch (side) {
            case NORTH -> fence.setValue(FenceBlock.NORTH, isConnected);
            case SOUTH -> fence.setValue(FenceBlock.SOUTH, isConnected);
            case EAST -> fence.setValue(FenceBlock.EAST, isConnected);
            default -> fence.setValue(FenceBlock.WEST, isConnected);
        };
    }

    /** Stones just out of the water, a step apart and each a little to one side or the other. */
    private void stone(int x, int z, int on, int beside) {
        int step = Math.floorDiv(on - 1, STRIDE);
        int aside = Mth.floor(2 * FootpathBlocks.luck(crossing.x() + step, crossing.z(), 31));
        boolean isGap = Math.floorMod(on - 1, STRIDE) == STRIDE - 1 && on < crossing.length() - 1;
        boolean isCorner = FootpathBlocks.luck(x, z, 32) < 0.2;
        if (isGap || beside < aside - 1 || beside > aside || isCorner && Math.floorMod(on - 1, STRIDE) == 1) {
            return;
        }
        Block stone = blocks.stone(x, z);
        chunk.clear(x, FootpathLand.WATER, z, HEADROOM);
        if (!GroundBlocks.isEarth(chunk.get(x, FootpathLand.WATER, z))) {
            chunk.root(x, FootpathLand.WATER, z, stone.defaultBlockState());
        }
    }
}
