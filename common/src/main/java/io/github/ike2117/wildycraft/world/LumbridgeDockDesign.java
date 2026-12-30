package io.github.ike2117.wildycraft.world;

import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.BOARDS;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.BRICKS;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.FENCE;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.LANTERN;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.MID;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.PLANKS;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WALL;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WATER;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WHITE;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.away;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.barrel;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.flag;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.lying;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.post;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.slabOnTop;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.stairs;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.stairsUpsideDown;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.standing;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.water;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The dock, for a river that is too wide for a bridge: steps from the lawn to a quay with a shed, a fish stall and a crane, and a pier with a mast, the
 * ferry's bell and a place to fish at its end. From prototypes/lumbridge-bridge.
 */
final class LumbridgeDockDesign {
    private static final int[] SIDES = {-1, 1};
    /** What stands on the boards. */
    private static final int Y = BOARDS + 1;
    /** Along the river, the quay reaches so far to each side, and out from the bank so far. */
    private static final int QUAY = 9;
    /** Posts in the water: how far out, o, and the Y of their heads. These are not all as high as each other. */
    private static final int[][] PILES = {{5, 9, -4}, {9, 9, -3}, {9, -9, -4}, {1, 9, -4}, {1, -9, -5}, {5, -9, -5}, {9, 3, -4}, {9, -4, -5}, {12, -2, -3},
        {12, 2, -5}, {17, 2, -4}, {17, -2, -5}, {14, 10, -4}, {15, 10, -3}, {14, 6, -5}, {15, 6, -4}, {21, -5, -4}, {21, 6, -4}, {24, 6, -3}, {27, 6, -4},
        {27, -5, -4}, {24, -5, -5}, {27, 1, -5}, {27, -2, -5}};

    private final LumbridgeBridgeLayout b;
    private final LumbridgeBridgePlan plan;
    private final LumbridgePaths paths;
    private final int near;
    private final int far;

    LumbridgeDockDesign(LumbridgeBridgeLayout layout, LumbridgeBridgePlan plan) {
        this.b = layout;
        this.plan = plan;
        this.paths = new LumbridgePaths(layout);
        this.near = plan.near();
        this.far = plan.far();
    }

    void draw() {
        LumbridgeBridgeLayout.Ground ground = b.ground(5);
        int start = Math.min(plan.shore(), near) - 7;
        steps(ground, start);
        boards(ground);
        for (int[] pile : PILES) {
            b.pile(near + pile[0], MID + pile[1], pile[2]);
        }
        shed(near + 2);
        stall(near + 2);
        crane(near + 8);
        alongThePier();
        mast();
        bell();
        fishing();
        goods();
        paths.near(ground, start + 1);
        b.bed(start - 2, MID - 5);
        b.bed(start - 3, MID + 5);
        b.bed(start + 2, MID + 6);
        b.bed(start + 3, MID - 6);
        b.busy(near + 5, MID, 11);
    }

    // ---- The way down, and the boards ----

    /** From the lawn down to the water, between walls like the castle's. */
    private void steps(LumbridgeBridgeLayout.Ground ground, int start) {
        for (int x = start; x < near; x++) {
            int down = Math.max(0, x - near + 6);
            for (int o = -3; o <= 3; o++) {
                int z = MID + o;
                b.rooted(x, -down, z, LumbridgeStone::masonry);
                ground.want(x, z, -down);
                if (Math.abs(o) == 3) {
                    wall(x, -down, z, x == start);
                } else if (down > 0) {
                    Block kind = Math.floorMod(x + o, 4) == 0 ? Blocks.COBBLESTONE_STAIRS : Blocks.STONE_BRICK_STAIRS;
                    b.set(x, 1 - down, z, stairs(kind, Direction.WEST));
                } else {
                    b.set(x, 0, z, LumbridgeStone::paving);
                }
                b.clearAbove(x, 1 - down, z, 6);
            }
        }
        for (int side : SIDES) {
            int z = MID + 3 * side;
            b.flagPillar(start, z, 4);
            b.rooted(near, -3, z, (x, y, at) -> BRICKS);
            b.set(near, -2, z, WHITE);
            b.set(near, -1, z, LANTERN);
        }
    }

    private void wall(int x, int ground, int z, boolean isPillar) {
        if (ground < 0) {
            b.set(x, ground + 1, z, LumbridgeStone::masonry);
            b.set(x, ground + 2, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
        } else if (!isPillar) {
            b.set(x, 1, z, WALL);
        }
    }

    private boolean isBoards(int x, int o) {
        return x >= near && x <= far && Math.abs(o) <= 2 || x >= near && x <= near + QUAY && Math.abs(o) <= QUAY
                || x >= far - 6 && x <= far && o >= -5 && o <= 6 || (x == near + 14 || x == near + 15) && o >= 3 && o <= 10;
    }

    /** Boards with a stout edge. */
    private void boards(LumbridgeBridgeLayout.Ground ground) {
        for (int x = near; x <= far; x++) {
            for (int o = -QUAY; o <= QUAY + 1; o++) {
                if (!isBoards(x, o)) {
                    continue;
                }
                boolean isEnd = !isBoards(x + 1, o) || !isBoards(x - 1, o) && x > near;
                boolean isSide = !isBoards(x, o - 1) || !isBoards(x, o + 1);
                b.set(x, BOARDS, MID + o, isEnd ? post(Axis.Z) : isSide ? post(Axis.X) : b.boards(x, BOARDS, MID + o));
                b.clearAbove(x, BOARDS, MID + o, 7);
                if (x <= near + QUAY) {
                    ground.want(x, MID + o, WATER);
                }
            }
        }
    }

    // ---- The quay ----

    /** Under slate and open to the quay: boats and gear are mended there, and goods kept dry. */
    private void shed(int from) {
        int to = from + 6;
        int back = MID - 9;
        int front = MID - 5;
        for (int x = from; x <= to; x++) {
            for (int z = back; z <= front; z++) {
                boolean isCorner = (x == from || x == to) && (z == back || z == front) || x == from + 3 && z == back;
                if (isCorner) {
                    b.column(x, Y, Y + 2, z, post());
                } else if (z == back || x == from) {
                    b.column(x, Y, Y + 1, z, PLANKS);
                    b.set(x, Y + 2, z, x == from ? PLANKS : FENCE);
                }
            }
        }
        LumbridgeBridgeHouse.gable(b, new LumbridgeBridgeHouse.Span(from, to), new LumbridgeBridgeHouse.Span(back, front), Y + 3, Axis.X);
        b.alongX(from, to, Y + 3, back, post(Axis.X));
        b.alongX(from, to, Y + 3, front, post(Axis.X));
        b.alongZ(to, Y + 3, back, front, post(Axis.Z));
        b.lantern(from + 3, Y + 5, MID - 7, 1);
        b.set(to + 1, Y + 4, MID - 7, LumbridgeBridgeHouse.wallBanner(Direction.EAST));
        // A bench for the work, and what is stored.
        b.set(from + 1, Y, back + 1, barrel(Direction.UP));
        b.set(from + 1, Y + 1, back + 1, barrel(Direction.SOUTH));
        b.set(from + 1, Y, back + 2, barrel(Direction.EAST));
        b.set(from + 2, Y, back + 1, loom());
        b.set(from + 3, Y, back + 1, Blocks.CRAFTING_TABLE);
        b.set(from + 5, Y, back + 1, lying(Blocks.HAY_BLOCK, Axis.Z));
        b.set(from + 5, Y + 1, back + 1, Blocks.WHITE_CARPET);
        // A rail to the river.
        b.alongZ(to, Y, back + 1, back + 2, FENCE);
        b.flowerBox(from + 1, from + 2, Y, front + 1, 1);
    }

    private static BlockState loom() {
        return Blocks.LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
    }

    /** The catch of the day, under a cloth in the castle's colours. */
    private void stall(int from) {
        int front = MID + 5;
        int back = MID + 8;
        for (int x : new int[] {from - 1, from + 3}) {
            b.column(x, Y, Y + 2, back, FENCE);
            b.column(x, Y, Y + 1, front, FENCE);
        }
        for (int i = 0; i < 5; i++) {
            BlockState cloth = (i % 2 == 0 ? Blocks.BLUE_WOOL : Blocks.WHITE_WOOL).defaultBlockState();
            b.alongZ(from - 1 + i, Y + 3, front + 1, back, cloth);
            b.set(from - 1 + i, Y + 2, front, cloth);
        }
        b.set(from, Y, front, barrel(Direction.UP));
        b.set(from + 1, Y, front, slabOnTop(Blocks.SPRUCE_SLAB));
        b.set(from + 2, Y, front, barrel(Direction.UP));
        b.set(from, Y, back, water(3));
        b.set(from + 2, Y, back, barrel(Direction.NORTH));
    }

    /** For goods, over the boat that brings them. */
    private void crane(int x) {
        b.column(x, Y, Y + 4, MID + 8, post());
        b.alongZ(x, Y + 5, MID + 7, MID + 12, post(Axis.Z));
        b.set(x, Y + 4, MID + 9, stairsUpsideDown(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        b.set(x, Y + 4, MID + 7, stairsUpsideDown(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        b.chain(x, Y + 3, Y + 4, MID + 12);
        b.set(x, Y + 2, MID + 12, barrel(Direction.UP));
        if (plan.isDeep()) {
            goodsBoat(x - 4, MID + 12);
        }
        b.drum(x - 1, Y, MID + 7, Axis.Z);
        b.set(x + 1, Y, MID + 6, barrel(Direction.UP));
        b.set(x + 1, Y, MID + 5, lying(Blocks.HAY_BLOCK, Axis.X));
    }

    /** A river boat with sides of thin boards. It is too large for one of the game's own, so it is built. */
    private void goodsBoat(int from, int z) {
        int to = from + 6;
        BlockState floor = Blocks.SPRUCE_TRAPDOOR.defaultBlockState();
        for (int x = from; x <= to; x++) {
            boolean isTip = x == from || x == to;
            int half = isTip ? 0 : 1;
            for (int o = -half; o <= half; o++) {
                b.set(x, BOARDS, z + o, floor);
                b.set(x, WATER, z + o, isTip ? stairsUpsideDown(Blocks.DARK_OAK_STAIRS, x > from ? Direction.WEST : Direction.EAST)
                        : slabOnTop(Blocks.DARK_OAK_SLAB));
            }
            for (int side : SIDES) {
                b.set(x, BOARDS, z + side * (half + 1), standing(Blocks.SPRUCE_TRAPDOOR, away(side)));
            }
        }
        b.set(from - 1, BOARDS, z, standing(Blocks.SPRUCE_TRAPDOOR, Direction.WEST));
        b.set(to + 1, BOARDS, z, standing(Blocks.SPRUCE_TRAPDOOR, Direction.EAST));
        // A thwart, and what it carries.
        b.alongZ(to - 2, BOARDS, z - 1, z + 1, Blocks.SPRUCE_SLAB.defaultBlockState());
        b.set(from + 1, BOARDS, z, barrel(Direction.UP));
        b.set(from + 2, BOARDS, z - 1, lying(Blocks.HAY_BLOCK, Axis.X));
        b.set(from + 2, BOARDS, z, Blocks.WHITE_WOOL);
        b.set(from + 2, BOARDS, z + 1, barrel(Direction.EAST));
        b.busy(from + 3, z, 5.5);
    }

    // ---- The pier ----

    /** Two lamps, boats at the jetty, and a flag on a pole in the water. */
    private void alongThePier() {
        for (int[] lamp : new int[][] {{near + 12, -1}, {near + 17, 1}}) {
            int z = MID + 2 * lamp[1];
            b.set(lamp[0], Y, z, post());
            b.column(lamp[0], Y + 1, Y + 3, z, FENCE);
            b.arm(lamp[0], Y + 3, z - lamp[1]);
        }
        b.set(near + 15, -2, MID + 10, LANTERN);
        b.pile(near + 18, MID + 8, -3);
        b.column(near + 18, -2, 0, MID + 8, FENCE);
        b.set(near + 18, 1, MID + 8, flag(Blocks.WHITE_BANNER, 2));
        b.boat(near + 12.4, MID + 6.2, 3, LumbridgeBridgeLayout.Wood.SPRUCE);
        b.boat(near + 17.2, MID + 5.4, -172, LumbridgeBridgeLayout.Wood.OAK);
        b.set(near + 14, Y, MID + 9, barrel(Direction.UP));
    }

    /** It stands on stone, as it is the tallest thing here. */
    private void mast() {
        int x = far - 2;
        b.set(x, Y, MID, Blocks.CHISELED_STONE_BRICKS);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            b.set(x + side.getStepX(), Y, MID + side.getStepZ(), stairs(Blocks.STONE_BRICK_STAIRS, side.getOpposite()));
            if (side.getAxis() == Axis.X) {
                b.set(x + side.getStepX(), Y, MID - 1, stairs(Blocks.STONE_BRICK_STAIRS, side.getOpposite()));
                b.set(x + side.getStepX(), Y, MID + 1, stairs(Blocks.STONE_BRICK_STAIRS, side.getOpposite()));
            }
        }
        b.column(x, Y + 1, Y + 5, MID, post());
        b.alongZ(x, Y + 5, MID - 2, MID + 2, post(Axis.Z));
        b.lantern(x, Y + 5, MID - 2, 1);
        b.lantern(x, Y + 5, MID + 2, 1);
        b.column(x, Y + 6, Y + 7, MID, FENCE);
        b.set(x, Y + 8, MID, flag(Blocks.BLUE_BANNER, 4));
    }

    /** It calls the ferry. */
    private void bell() {
        b.column(far, Y, Y + 2, MID + 3, FENCE);
        b.column(far, Y, Y + 2, MID + 5, FENCE);
        b.alongZ(far, Y + 3, MID + 3, MID + 5, post(Axis.Z));
        b.set(far, Y + 2, MID + 4, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)
                .setValue(BellBlock.FACING, Direction.EAST));
    }

    /** Two seats, the barrel with the rods, a bucket, and a short rail. */
    private void fishing() {
        b.alongZ(far - 2, Y, MID - 4, MID - 3, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST));
        b.catchBarrel(far - 4, Y, MID - 5);
        b.set(far - 5, Y, MID - 5, water(2));
        b.alongZ(far, Y, MID - 4, MID - 2, FENCE);
    }

    /** They wait for the ferry to the other bank. */
    private void goods() {
        b.set(far - 5, Y, MID + 5, barrel(Direction.UP));
        b.set(far - 5, Y, MID + 6, barrel(Direction.WEST));
        b.set(far - 4, Y, MID + 5, lying(Blocks.HAY_BLOCK, Axis.Z));
        b.set(far - 5, Y + 1, MID + 5, Blocks.POTTED_CORNFLOWER);
        b.drum(far - 3, Y, MID + 5, Axis.Z);
        b.boat(far - 2.0, MID + 8.2, 96, LumbridgeBridgeLayout.Wood.SPRUCE);
    }
}
