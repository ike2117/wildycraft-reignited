package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * One part of the bridge or the dock beside Lumbridge Castle. In each chunk it first moves the ground of its columns, then sets their blocks and leads
 * down to the ground what has to stand on it, and last come the boats and the fish.
 */
public final class LumbridgeBridgePiece extends StructurePiece {
    static final StructurePieceType TYPE = (StructurePieceType.ContextlessType) LumbridgeBridgePiece::new;
    /** As much of the land is taken away above a column, and as much of the bed looked for below one. */
    private static final int ABOVE = 6;
    private static final int DEEPEST = 40;
    /** So much soil is below the grass of ground that was moved. */
    private static final int SOIL = 3;
    private static final double BED = 2.3;
    private static final int TALLEST_REED = 4;

    private final LumbridgeBridgePlan plan;
    /** Built when it is first needed. Two chunks that do so at once get the same. */
    private volatile @Nullable LumbridgeBridgeLayout layout;

    LumbridgeBridgePiece(LumbridgeBridgePlan plan, BoundingBox box) {
        super(TYPE, 0, box);
        this.plan = plan;
    }

    private LumbridgeBridgePiece(CompoundTag tag) {
        super(TYPE, tag);
        this.plan = LumbridgeBridgePlan.read(tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        plan.write(tag);
    }

    public LumbridgeBridgePlan plan() {
        return plan;
    }

    LumbridgeBridgeLayout layout() {
        LumbridgeBridgeLayout made = layout;
        if (made == null) {
            made = LumbridgeBridgeLayout.of(plan);
            layout = made;
        }
        return made;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox chunkBox,
            ChunkPos chunkPos, BlockPos pivot) {
        LumbridgeBridgeLayout blocks = layout();
        LumbridgeBank bank = new LumbridgeBank(level, generator, plan, blocks);
        ChunkAccess chunk = level.getChunk(chunkPos.getWorldPosition());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(boundingBox.minX(), chunkBox.minX()); x <= Math.min(boundingBox.maxX(), chunkBox.maxX()); x++) {
            for (int z = Math.max(boundingBox.minZ(), chunkBox.minZ()); z <= Math.min(boundingBox.maxZ(), chunkBox.maxZ()); z++) {
                Column column = new Column(plan.localX(x, z), plan.localZ(x, z), x, z);
                boolean isWet = bank.isWet(column.x, column.z);
                int ground = isWet ? 0 : land(level, bank, column, pos);
                build(level, column, pos);
                if (isWet) {
                    lilies(level, bank, column, pos);
                } else {
                    flowers(level, column, ground, pos);
                    reeds(level, bank, column, pos);
                }
                GielinorStructure.join(chunk, pos.set(x, y(LumbridgeBridgePlan.LOWEST), z), boundingBox.maxY());
            }
        }
        new LumbridgeFurnishing(level, plan, blocks, boundingBox, chunkBox).place(random);
    }

    /** In the frame of the plan, and in the world. */
    private record Column(int x, int z, int blockX, int blockZ) {
    }

    private int y(int y) {
        return plan.anchor().getY() + y;
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    // ---- The land ----

    /** Moves the ground of a dry column to where it should be, and returns how high that is. */
    private int land(WorldGenLevel level, LumbridgeBank bank, Column column, BlockPos.MutableBlockPos pos) {
        int top = top(level, column, pos) - plan.anchor().getY();
        int wanted = bank.ground(column.x, column.z, top);
        if (wanted == top) {
            return top;
        }
        for (int y = Math.max(top, wanted) + ABOVE; y > wanted; y--) {
            BlockState state = level.getBlockState(pos.set(column.blockX, y(y), column.blockZ));
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                set(level, pos, Blocks.AIR.defaultBlockState());
            }
        }
        for (int y = Math.min(top, wanted - SOIL); y < wanted; y++) {
            set(level, pos.set(column.blockX, y(y), column.blockZ), Blocks.DIRT.defaultBlockState());
        }
        set(level, pos.set(column.blockX, y(wanted), column.blockZ), LumbridgeBridgeLayout.GRASS);
        return wanted;
    }

    /** The Y of the ground's highest block. */
    private static int top(WorldGenLevel level, Column column, BlockPos.MutableBlockPos pos) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.blockX, column.blockZ) - 1;
        for (int i = 0; i < DEEPEST && !GroundBlocks.isEarth(level.getBlockState(pos.set(column.blockX, y, column.blockZ))); i++) {
            y--;
        }
        return y;
    }

    // ---- Blocks ----

    private void build(WorldGenLevel level, Column column, BlockPos.MutableBlockPos pos) {
        LumbridgeBridgeLayout blocks = layout();
        int lowest = Integer.MAX_VALUE;
        for (int y = LumbridgeBridgePlan.LOWEST; y <= LumbridgeBridgePlan.HIGHEST; y++) {
            BlockState state = blocks.cell(column.x, y, column.z);
            if (state == null) {
                continue;
            }
            pos.set(column.blockX, y(y), column.blockZ);
            boolean isWater = level.getFluidState(pos).is(Fluids.WATER);
            if (state.isAir()) {
                if (!isWater) {
                    set(level, pos, state);
                }
                continue;
            }
            lowest = Math.min(lowest, y);
            BlockState turned = state.rotate(plan.rotation());
            set(level, pos, isWater && turned.hasProperty(BlockStateProperties.WATERLOGGED) ? turned.setValue(BlockStateProperties.WATERLOGGED, true) : turned);
        }
        LumbridgeBridgeLayout.Material root = blocks.root(column.x, column.z);
        if (root != null && lowest != Integer.MAX_VALUE) {
            support(level, column, lowest, root, pos);
        }
    }

    /** Goes on down to the ground or the bed of the river. */
    private void support(WorldGenLevel level, Column column, int lowest, LumbridgeBridgeLayout.Material root, BlockPos.MutableBlockPos pos) {
        for (int y = lowest - 1; y >= lowest - DEEPEST; y--) {
            if (GroundBlocks.isEarth(level.getBlockState(pos.set(column.blockX, y(y), column.blockZ)))) {
                return;
            }
            set(level, pos, root.at(column.x, y, column.z));
        }
    }

    // ---- Plants ----

    private void flowers(WorldGenLevel level, Column column, int ground, BlockPos.MutableBlockPos pos) {
        LumbridgeBridgeLayout blocks = layout();
        for (LumbridgeBridgeLayout.Bed bed : blocks.beds()) {
            boolean isBare = blocks.cell(column.x, ground, column.z) == null && blocks.cell(column.x, ground + 1, column.z) == null;
            if (isBare && Math.hypot(column.x - bed.x(), column.z - bed.z()) <= BED && LumbridgeStone.luck(column.x, 0, column.z, 8) < 0.62) {
                set(level, pos.set(column.blockX, y(ground), column.blockZ), LumbridgeBridgeLayout.GRASS);
                set(level, pos.set(column.blockX, y(ground + 1), column.blockZ),
                        LumbridgeBridgeLayout.flower((int) (LumbridgeStone.noise(column.x, 0, column.z, 2.5, 3) * 4.99)));
                return;
            }
        }
    }

    /** Whether reeds or lilies may grow in a column: in patches, where the river is quiet and nothing is built. */
    private boolean isQuiet(Column column, double least) {
        LumbridgeBridgeLayout blocks = layout();
        if (LumbridgeStone.noise(column.x, 0, column.z, 5, 31) < least || blocks.isBusy(column.x, column.z)) {
            return false;
        }
        for (int y = LumbridgeBridgeLayout.WATER; y <= 2; y++) {
            if (blocks.cell(column.x, y, column.z) != null) {
                return false;
            }
        }
        return true;
    }

    private void reeds(WorldGenLevel level, LumbridgeBank bank, Column column, BlockPos.MutableBlockPos pos) {
        double luck = LumbridgeStone.luck(column.x, 0, column.z, 9);
        if (luck >= 0.75 || !bank.isAtShore(column.x, column.z) || !isQuiet(column, 0.44)) {
            return;
        }
        BlockState reed = Blocks.SUGAR_CANE.defaultBlockState();
        int blocks = Math.min(TALLEST_REED, 1 + (int) (luck * 4.2));
        for (int i = 0; i < blocks; i++) {
            pos.set(column.blockX, y(LumbridgeBridgeLayout.BOARDS + i), column.blockZ);
            if (!level.isEmptyBlock(pos) || !reed.canSurvive(level, pos)) {
                return;
            }
            set(level, pos, reed);
        }
    }

    private void lilies(WorldGenLevel level, LumbridgeBank bank, Column column, BlockPos.MutableBlockPos pos) {
        if (LumbridgeStone.luck(column.x, 0, column.z, 9) >= 0.32 || !isQuiet(column, 0.5) || !bank.isNearLand(column.x, column.z)) {
            return;
        }
        BlockState lily = Blocks.LILY_PAD.defaultBlockState();
        pos.set(column.blockX, y(LumbridgeBridgeLayout.BOARDS), column.blockZ);
        if (level.isEmptyBlock(pos) && lily.canSurvive(level, pos)) {
            set(level, pos, lily);
        }
    }
}
