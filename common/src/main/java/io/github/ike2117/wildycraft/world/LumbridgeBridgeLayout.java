package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

/**
 * The blocks of the bridge or the dock beside Lumbridge Castle, and the tools to set them. {@link LumbridgeBridgeDesign} and {@link LumbridgeDockDesign}
 * draw on it once, and then {@link LumbridgeBridgePiece} only reads it. All follows from the plan and the place of a block, so each piece gets the same.
 *
 * <p>Places are those of {@link LumbridgeBridgePlan}, with the river in the east. Where one is given as {@code o}, it is so many blocks from the middle of
 * the road, and away from the castle if positive.
 */
final class LumbridgeBridgeLayout {
    /** The middle row of the road, from that of the castle. */
    static final int MID = 26;
    /** The river's highest block, and the boards just above it. */
    static final int WATER = -6;
    static final int BOARDS = WATER + 1;
    /** Where a boat floats, and how much water around it is kept free of lilies. */
    static final double AFLOAT = -5.12;
    private static final double BOAT_ROOM = 2.5;
    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static final BlockState FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    static final BlockState WHITE = Blocks.POLISHED_DIORITE.defaultBlockState();
    static final BlockState BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    static final BlockState PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    static final BlockState WALL = Blocks.STONE_BRICK_WALL.defaultBlockState();
    static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState();
    //? if >=26.1 {
    private static final BlockState CHAIN = Blocks.IRON_CHAIN.defaultBlockState();
    //?} else {
    /*private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    *///?}

    /** A block for each place, as walls of a single kind look dead. */
    interface Material {
        BlockState at(int x, int y, int z);
    }

    /** An ordinary boat, by the wood it is made of. */
    enum Wood { OAK, SPRUCE, DARK_OAK }

    /** @param yaw as in the summon command, before the river is turned to its side */
    record Boat(double x, double z, float yaw, Wood wood) {
    }

    /** A fish in an item frame that lies on the block below it, turned by so many eighths. */
    record Fish(BlockPos at, Item item, int turn) {
    }

    /** Flowers in the grass around a column. */
    record Bed(int x, int z) {
    }

    /** Water so far around a column where no reeds and lilies grow. */
    record Busy(double x, double z, double reach) {
    }

    /**
     * Land that is to have a height, by column. So far around it, the land goes over into its own. Of several, the last one that moves a column wins.
     */
    record Ground(Long2IntMap wanted, int reach) {
        Ground(int reach) {
            this(new Long2IntOpenHashMap(), reach);
        }

        void want(int x, int z, int height) {
            wanted.put(column(x, z), height);
        }
    }

    private final LumbridgeBridgePlan plan;
    private final Long2ObjectMap<BlockState> cells = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectMap<Material> roots = new Long2ObjectOpenHashMap<>();
    private final List<Ground> grounds = new ArrayList<>();
    private final List<Bed> beds = new ArrayList<>();
    private final List<Busy> busy = new ArrayList<>();
    private final List<Boat> boats = new ArrayList<>();
    private final List<Fish> fish = new ArrayList<>();
    private @Nullable BlockPos catchBarrel;

    LumbridgeBridgeLayout(LumbridgeBridgePlan plan) {
        this.plan = plan;
    }

    static LumbridgeBridgeLayout of(LumbridgeBridgePlan plan) {
        LumbridgeBridgeLayout layout = new LumbridgeBridgeLayout(plan);
        if (plan.isDock()) {
            new LumbridgeDockDesign(layout, plan).draw();
        } else {
            new LumbridgeBridgeDesign(layout, plan).draw();
        }
        return layout;
    }

    // ---- Reading ----

    /** What belongs in a place. Null leaves whatever is there, and air takes it away. */
    @Nullable BlockState cell(int x, int y, int z) {
        return cells.get(BlockPos.asLong(x, y, z));
    }

    /** What a column stands on down to the ground, or null if nothing in it has to. */
    @Nullable Material root(int x, int z) {
        return roots.get(column(x, z));
    }

    List<Ground> grounds() {
        return grounds;
    }

    List<Bed> beds() {
        return beds;
    }

    boolean isBusy(int x, int z) {
        for (Busy each : busy) {
            if (Math.hypot(x - each.x(), z - each.z()) < each.reach()) {
                return true;
            }
        }
        return false;
    }

    List<Boat> boats() {
        return boats;
    }

    List<Fish> fish() {
        return fish;
    }

    /** The barrel with the fishing rods, if there is a place to fish from. */
    @Nullable BlockPos catchBarrel() {
        return catchBarrel;
    }

    static long column(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    // ---- Setting ----

    void set(int x, int y, int z, BlockState state) {
        cells.put(BlockPos.asLong(x, y, z), state);
    }

    void set(int x, int y, int z, Block block) {
        cells.put(BlockPos.asLong(x, y, z), block.defaultBlockState());
    }

    void set(int x, int y, int z, Material material) {
        cells.put(BlockPos.asLong(x, y, z), material.at(x, y, z));
    }

    /** Only where nothing is yet. */
    void put(int x, int y, int z, BlockState state) {
        if (!has(x, y, z)) {
            set(x, y, z, state);
        }
    }

    void drop(int x, int y, int z) {
        cells.remove(BlockPos.asLong(x, y, z));
    }

    boolean has(int x, int y, int z) {
        BlockState state = cell(x, y, z);
        return state != null && !state.isAir();
    }

    boolean has(int x, int y, int z, BlockState wanted) {
        return cell(x, y, z) == wanted;
    }

    /** A post, or anything else that is one block wide. */
    void column(int x, int fromY, int toY, int z, Material material) {
        for (int y = fromY; y <= toY; y++) {
            set(x, y, z, material);
        }
    }

    void column(int x, int fromY, int toY, int z, BlockState state) {
        for (int y = fromY; y <= toY; y++) {
            set(x, y, z, state);
        }
    }

    void alongX(int fromX, int toX, int y, int z, BlockState state) {
        for (int x = fromX; x <= toX; x++) {
            set(x, y, z, state);
        }
    }

    void alongZ(int x, int y, int fromZ, int toZ, BlockState state) {
        for (int z = fromZ; z <= toZ; z++) {
            set(x, y, z, state);
        }
    }

    /** Stands in the river, or in the bank: from the highest block down to the ground, however deep that is. */
    void rooted(int x, int top, int z, Material material) {
        column(x, LumbridgeBridgePlan.LOWEST, top, z, material);
        roots.put(column(x, z), material);
    }

    void pile(int x, int z, int top) {
        BlockState wood = Blocks.SPRUCE_LOG.defaultBlockState();
        rooted(x, top, z, (a, b, c) -> wood);
    }

    /** For what stands on the ground, and has none where a river's bank has a hole. */
    void root(int x, int z, Material material) {
        roots.put(column(x, z), material);
    }

    void clearAbove(int x, int y, int z, int blocks) {
        for (int up = 1; up <= blocks; up++) {
            put(x, y + up, z, AIR);
        }
    }

    Ground ground(int reach) {
        Ground ground = new Ground(reach);
        grounds.add(ground);
        return ground;
    }

    void bed(int x, int z) {
        beds.add(new Bed(x, z));
    }

    void boat(double x, double z, float yaw, Wood wood) {
        boats.add(new Boat(x, z, yaw, wood));
        busy(x, z, BOAT_ROOM);
    }

    void busy(double x, double z, double reach) {
        busy.add(new Busy(x, z, reach));
    }

    void fish(int x, int y, int z, Item item, int turn) {
        fish.add(new Fish(new BlockPos(x, y, z), item, turn));
    }

    /** A barrel with fishing rods in it, and a fish on it. */
    void catchBarrel(int x, int y, int z, Item item) {
        set(x, y, z, barrel(Direction.UP));
        fish(x, y + 1, z, item, 7);
        catchBarrel = new BlockPos(x, y, z);
    }

    // ---- States ----

    static BlockState stairs(Block block, Direction facing) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    static BlockState stairsUpsideDown(Block block, Direction facing) {
        return stairs(block, facing).setValue(BlockStateProperties.HALF, Half.TOP);
    }

    static BlockState slabOnTop(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
    }

    /** A log, a bale of hay or anything else with an axis. */
    static BlockState lying(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    static BlockState post() {
        return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
    }

    static BlockState post(Direction.Axis axis) {
        return lying(Blocks.STRIPPED_DARK_OAK_LOG, axis);
    }

    static BlockState beam(Direction.Axis axis) {
        return lying(Blocks.STRIPPED_SPRUCE_LOG, axis);
    }

    static BlockState barrel(Direction facing) {
        return Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, facing);
    }

    /** A board that stands on its edge. */
    static BlockState standing(Block trapdoor, Direction facing) {
        return trapdoor.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing).setValue(TrapDoorBlock.OPEN, true);
    }

    static BlockState flag(Block banner, int turn) {
        return banner.defaultBlockState().setValue(BlockStateProperties.ROTATION_16, turn);
    }

    static BlockState water(int level) {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, level);
    }

    static Direction away(int side) {
        return side > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    // ---- What both have ----

    /** A slanting strut that goes up from a place until it meets the beam above. {@code way} is 1 to the east and -1 to the west. */
    void brace(int fromX, int z, int fromY, int beam, int way) {
        Direction up = way > 0 ? Direction.EAST : Direction.WEST;
        for (int i = 0; fromY + i < beam; i++) {
            int x = fromX + i * way;
            set(x, fromY + i, z, stairsUpsideDown(Blocks.SPRUCE_STAIRS, up.getOpposite()));
            if (fromY + i + 1 < beam) {
                set(x, fromY + i + 1, z, stairs(Blocks.SPRUCE_STAIRS, up));
            }
        }
    }

    /** Hangs below the block at y, on so many links of a chain. */
    void lantern(int x, int y, int z, int links) {
        for (int i = 1; i <= links; i++) {
            set(x, y - i, z, CHAIN);
        }
        set(x, y - links - 1, z, LANTERN.setValue(LanternBlock.HANGING, true));
    }

    void chain(int x, int fromY, int toY, int z) {
        column(x, fromY, toY, z, CHAIN);
    }

    /** An arm at the head of a post, with a lantern that hangs from it. */
    void arm(int x, int y, int z) {
        set(x, y, z, FENCE);
        lantern(x, y, z, 0);
    }

    /** Three blocks of flowers in a box outside of a rail. */
    void flowerBox(int fromX, int toX, int y, int z, int side) {
        for (int x = fromX; x <= toX; x++) {
            set(x, y, z, Blocks.ROOTED_DIRT);
            set(x, y + 1, z, flower(Math.floorMod(x * 3 + z + Math.floorDiv(x, 3), 5)));
            set(x, y, z + side, standing(Blocks.SPRUCE_TRAPDOOR, away(side)));
            set(x, y - 1, z, stairsUpsideDown(Blocks.SPRUCE_STAIRS, away(-side)));
        }
        set(fromX - 1, y, z, standing(Blocks.SPRUCE_TRAPDOOR, Direction.WEST));
        set(toX + 1, y, z, standing(Blocks.SPRUCE_TRAPDOOR, Direction.EAST));
    }

    static BlockState flower(int kind) {
        return switch (kind) {
            case 1 -> Blocks.OXEYE_DAISY.defaultBlockState();
            case 2 -> Blocks.DANDELION.defaultBlockState();
            case 4 -> Blocks.WHITE_TULIP.defaultBlockState();
            default -> Blocks.CORNFLOWER.defaultBlockState();
        };
    }

    /** A drum of rope, between two boards. */
    void drum(int x, int y, int z, Direction.Axis axis) {
        set(x, y, z, lying(Blocks.HAY_BLOCK, axis));
        for (Direction.AxisDirection end : Direction.AxisDirection.values()) {
            Direction side = Direction.fromAxisAndDirection(axis, end);
            set(x + side.getStepX(), y, z + side.getStepZ(), standing(Blocks.DARK_OAK_TRAPDOOR, side));
        }
    }

    /** A pillar of the castle's kind: grey with a white head, and a lantern on it. */
    void pillar(int x, int y, int z) {
        set(x, y, z, BRICKS);
        set(x, y + 1, z, Blocks.CHISELED_STONE_BRICKS);
        set(x, y + 2, z, WHITE);
        set(x, y + 3, z, LANTERN);
    }

    /** A taller one with a flag. */
    void flagPillar(int x, int z, int turn) {
        column(x, 1, 2, z, BRICKS);
        set(x, 3, z, WHITE);
        column(x, 4, 5, z, FENCE);
        set(x, 6, z, flag(Blocks.BLUE_BANNER, turn));
    }

    /** Vines in a free cell, on the wall in the east of it. */
    void ivy(int x, int fromY, int toY, int z) {
        for (int y = toY; y >= fromY; y--) {
            BlockState behind = cell(x + 1, y, z);
            if (behind != null && behind.canOcclude() && !behind.hasProperty(BlockStateProperties.STAIRS_SHAPE) && !has(x, y, z)) {
                set(x, y, z, Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true));
            }
        }
    }

    // ---- Kinds of stone and wood ----

    /** Boards across the road: each row has one kind, a few are paler, and here and there someone has put in a new one. */
    BlockState boards(int x, int y, int z) {
        double kind = LumbridgeStone.luck(x, 0, 0, 5);
        int fresh = (int) (LumbridgeStone.luck(x, 0, 0, 6) * 18) - 9;
        if (kind < 0.13 && z - MID >= fresh && z - MID <= fresh + 1) {
            return Blocks.OAK_PLANKS.defaultBlockState();
        }
        return kind > 0.74 ? beam(Direction.Axis.Z) : PLANKS;
    }

    LumbridgeBridgePlan plan() {
        return plan;
    }
}
