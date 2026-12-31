package io.github.ike2117.wildycraft.world;

import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.AIR;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.BOARDS;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.FENCE;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.LANTERN;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.MID;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.PLANKS;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WALL;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WATER;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.WHITE;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.away;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.barrel;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.beam;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.flag;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.lying;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.post;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.stairs;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.stairsUpsideDown;
import static io.github.ike2117.wildycraft.world.LumbridgeBridgeLayout.water;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The timber bridge: a gentle hump on stone feet, 7 blocks wide, with a roofed house over its middle pier. The owner picked this look from
 * prototypes/lumbridge-bridge, where it is design D. It has whole spans only, so a short one leaves out what it has no room for.
 */
final class LumbridgeBridgeDesign {
    private static final int[] SIDES = {-1, 1};
    private static final int HALF = 3;
    /** How far the stone heads reach into the banks. */
    private static final int HEAD = 6;
    /** Two half steps up at most, four for the longest. */
    private static final int MOST_HALVES = 4;
    /** From this length on there is room for steps down to rowing boats. */
    private static final int LANDING = 28;

    private final LumbridgeBridgeLayout b;
    private final LumbridgeBridgePlan plan;
    private final LumbridgePaths paths;
    private final int near;
    private final int far;

    LumbridgeBridgeDesign(LumbridgeBridgeLayout layout, LumbridgeBridgePlan plan) {
        this.b = layout;
        this.plan = plan;
        this.paths = new LumbridgePaths(layout);
        this.near = plan.near();
        this.far = plan.far();
    }

    void draw() {
        abutments();
        deck();
        int house = plan.count() / 2;
        for (int i = 1; i < plan.count(); i++) {
            if (i != house) {
                trestle(pier(i));
            }
        }
        for (int side : SIDES) {
            b.brace(near, MID + HALF * side, -4, floor(near) - 1, 1);
            b.brace(far, MID + HALF * side, -4, floor(far) - 1, -1);
        }
        LumbridgeBridgeHouse.build(b, pier(house) + 1, floor(pier(house) + 1));
        boolean isLong = plan.count() > 2;
        int middle = near + plan.span() / 2;
        b.flowerBox(middle - 1, middle + 1, ceiling(middle), MID - 4, -1);
        if (isLong) {
            nook(pier(1) + 1);
            porter(pier(plan.count() - 1) + 1);
            betweenTheOthers(house);
            int last = far - plan.span() / 2;
            b.flowerBox(last - 1, last + 1, ceiling(last), MID + 4, 1);
        }
        keepsakes();
        heads();
        banks();
    }

    // ---- Measures ----

    /** How high the road is, in halves: up by one every few blocks, and level in the middle, where the house stands. */
    private int halves(int x) {
        int length = plan.length();
        int slope = Math.max(2, Math.min(6, Math.round(length / 12f)));
        int steps = Math.min(MOST_HALVES, (length / 2 - 5) / slope) / 2 * 2;
        return Math.max(0, Math.min(Math.floorDiv(Math.min(x - near, far - x), slope), steps));
    }

    private int floor(int x) {
        return halves(x) / 2;
    }

    private int ceiling(int x) {
        return (halves(x) + 1) / 2;
    }

    private boolean isHalf(int x) {
        return halves(x) % 2 == 1;
    }

    /** The first free y above the road, for what stands beside it. */
    private int top(int x) {
        return ceiling(x) + 1;
    }

    private boolean climbs(int x) {
        return Math.max(halves(x - 1), halves(x + 1)) > halves(x);
    }

    /** The first x of a pier, counted from 1. */
    private int pier(int i) {
        return near + i * (plan.span() + LumbridgeBridgePlan.PIER) - LumbridgeBridgePlan.PIER;
    }

    // ---- The way over ----

    /** The solid ends in the banks. */
    private void abutments() {
        for (int i = 0; i <= HEAD; i++) {
            for (int o = -HALF; o <= HALF; o++) {
                b.rooted(near - 1 - i, 0, MID + o, LumbridgeStone::masonry);
                b.rooted(far + 1 + i, 0, MID + o, LumbridgeStone::masonry);
            }
        }
    }

    private void deck() {
        for (int x = near - HEAD; x <= far + HEAD; x++) {
            boolean isHead = x < near || x > far;
            for (int o = -HALF; o <= HALF; o++) {
                boolean isEdge = Math.abs(o) == HALF;
                if (isHead) {
                    b.set(x, 0, MID + o, isEdge ? WHITE : LumbridgeStone.paving(x, 0, MID + o));
                    b.put(x, 1, MID + o, isEdge ? WALL : AIR);
                } else if (isEdge) {
                    edge(x, MID + o);
                } else {
                    road(x, MID + o);
                }
                // A bank may be higher than the road.
                b.clearAbove(x, top(x), MID + o, 4);
            }
            if (!isHead) {
                b.set(x, floor(x) - 1, MID, beam(Axis.X));
            }
        }
    }

    private void road(int x, int z) {
        b.set(x, floor(x), z, b::boards);
        if (isHalf(x)) {
            b.set(x, floor(x) + 1, z, Blocks.SPRUCE_SLAB);
        }
        b.put(x, top(x), z, AIR);
    }

    /** The beams at the side of the road, and the rail on them, with a stouter post wherever the road climbs. */
    private void edge(int x, int z) {
        b.column(x, floor(x), ceiling(x), z, post(Axis.X));
        b.set(x, top(x), z, climbs(x) ? post() : FENCE);
        b.set(x, floor(x) - 1, z, beam(Axis.X));
    }

    // ---- Piers ----

    /** The stone foot of a pier, pointed against the river, with moss where it is wet. */
    static void foot(LumbridgeBridgeLayout b, int first, int half, int top) {
        for (int x = first; x < first + LumbridgeBridgePlan.PIER; x++) {
            for (int o = -half; o <= half; o++) {
                b.rooted(x, top, MID + o, LumbridgeStone::masonry);
            }
            for (int side : SIDES) {
                b.rooted(x, WATER + 1, MID + (half + 1) * side, LumbridgeStone::masonry);
                b.set(x, WATER + 2, MID + (half + 1) * side, stairs(Math.floorMod(x + first, 3) == 0 ? Blocks.STONE_BRICK_STAIRS
                        : Blocks.MOSSY_STONE_BRICK_STAIRS, away(-side)));
            }
        }
        for (int side : SIDES) {
            b.rooted(first + 1, WATER, MID + (half + 2) * side, LumbridgeStone::masonry);
            b.set(first + 1, WATER + 1, MID + (half + 2) * side, stairs(Blocks.MOSSY_COBBLESTONE_STAIRS, away(-side)));
        }
    }

    /** Stone in the river, and on it a frame of timber that spreads its arms to both sides. */
    private void trestle(int first) {
        int c = first + 1;
        int high = floor(c) - 1;
        foot(b, first, HALF, -4);
        for (int o = -HALF; o <= HALF; o += HALF) {
            b.column(c, -3, high, MID + o, post());
            for (int way : SIDES) {
                int beam = Math.min(floor(c), Math.min(floor(c + 2 * way), floor(c + 4 * way))) - 1;
                b.brace(c + way, MID + o, -3, beam, way);
            }
        }
        b.alongZ(c, high, MID - HALF, MID + HALF, post(Axis.Z));
        // Struts across, seen from the water.
        for (int side : SIDES) {
            b.set(c, high - 1, MID + side, stairsUpsideDown(Blocks.SPRUCE_STAIRS, away(side)));
            b.set(c, high - 1, MID + 2 * side, stairsUpsideDown(Blocks.SPRUCE_STAIRS, away(-side)));
        }
        for (int o : new int[] {-2, -1, 1, 2}) {
            b.put(o == 2 || o == -1 ? first : first + 2, -3, MID + o, Blocks.MOSS_CARPET.defaultBlockState());
        }
    }

    // ---- Life ----

    private void betweenTheOthers(int house) {
        for (int i = 2; i < plan.count() - 1; i++) {
            if (i != house) {
                lampPost(pier(i) + 1, 1);
                flagPost(pier(i) + 1, -1);
            }
        }
    }

    /** A tall post in the rail. */
    private int tallPost(int x, int side) {
        int top = top(x);
        b.set(x, top, MID + HALF * side, post());
        b.column(x, top + 1, top + 2, MID + HALF * side, FENCE);
        return top;
    }

    private void lampPost(int x, int side) {
        int top = tallPost(x, side);
        b.arm(x, top + 2, MID + (HALF + 1) * side);
    }

    private void flagPost(int x, int side) {
        int top = tallPost(x, side);
        b.set(x, top + 3, MID + HALF * side, flag(Blocks.BLUE_BANNER, side > 0 ? 0 : 8));
    }

    /** A place to fish from, on piles of its own beside a pier and away from the castle. The rail is open there. */
    private void nook(int c) {
        int y = ceiling(c);
        for (int dx = -2; dx <= 2; dx++) {
            for (int o = 4; o <= 6; o++) {
                b.set(c + dx, y, MID + o, Math.abs(dx) == 2 ? post(Axis.Z) : b.boards(c + dx, y, MID + o));
            }
            b.set(c + dx, y, MID + 7, post(Axis.X));
            b.set(c + dx, y - 1, MID + 7, beam(Axis.X));
            b.set(c + dx, y + 1, MID + 7, FENCE);
        }
        for (int side : SIDES) {
            b.pile(c + 2 * side, MID + 7, y - 1);
            for (int o = 4; o <= 6; o++) {
                b.set(c + 2 * side, y + 1, MID + o, FENCE);
                b.set(c + 2 * side, y - 1, MID + o, beam(Axis.Z));
            }
            b.brace(c + side, MID + 7, y - 2, y - 1, -side);
        }
        for (int dx = -1; dx <= 1; dx++) {
            int x = c + dx;
            for (int up = floor(x) + 1; up <= y + 1; up++) {
                b.set(x, up, MID + HALF, AIR);
            }
            road(x, MID + HALF);
        }
        // A seat, a bucket, and the barrel with the rods. One post has the light for the evening.
        b.set(c - 1, y + 1, MID + 5, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        b.catchBarrel(c + 1, y + 1, MID + 6);
        b.set(c + 1, y + 1, MID + 5, water(3));
        b.set(c + 2, y + 1, MID + 7, post());
        b.column(c + 2, y + 2, y + 3, MID + 7, FENCE);
        b.arm(c + 1, y + 3, MID + 7);
        flagPost(c, -1);
    }

    /** Goods that wait to be carried on, against the rail towards the castle, and room to walk past. */
    private void porter(int c) {
        int z = MID - 2;
        List<BlockState> goods = List.of(barrel(Direction.UP), lying(Blocks.HAY_BLOCK, Axis.Z), Blocks.WHITE_WOOL.defaultBlockState(), barrel(Direction.SOUTH));
        for (int i = 0; i < goods.size(); i++) {
            int x = c - 1 + i;
            if (isHalf(x)) {
                b.set(x, ceiling(x), z, PLANKS);
            }
            b.set(x, top(x), z, goods.get(i));
        }
        b.set(c, top(c) + 1, z, barrel(Direction.SOUTH));
        b.set(c + 1, top(c + 1) + 1, z, Blocks.BLUE_CARPET);
        lampPost(c - 2, -1);
        flagPost(c, 1);
    }

    /** Lights and flowers that people have put on the posts of the rail, on some and not on others. */
    private void keepsakes() {
        int[] posts = IntStream.rangeClosed(near, far).filter(this::climbs).toArray();
        if (posts.length < 2) {
            return;
        }
        keepsake(posts[0], 1, LANTERN);
        keepsake(posts[posts.length - 1], -1, LANTERN);
        if (posts.length >= 5) {
            keepsake(posts[1], -1, Blocks.POTTED_CORNFLOWER.defaultBlockState());
            keepsake(posts[2], 1, Blocks.POTTED_OXEYE_DAISY.defaultBlockState());
            keepsake(posts[posts.length - 2], 1, Blocks.POTTED_DANDELION.defaultBlockState());
        }
    }

    private void keepsake(int x, int side, BlockState thing) {
        int z = MID + HALF * side;
        if (b.has(x, top(x), z, post())) {
            b.put(x, top(x) + 1, z, thing);
        }
    }

    /** Stone at both ends, in the castle's manner: flags to the land, and lanterns to the river. */
    private void heads() {
        for (int side : SIDES) {
            int z = MID + HALF * side;
            b.pillar(near - 1, 1, z);
            b.pillar(far + 1, 1, z);
            b.flagPillar(near - HEAD, z, 4);
            b.flagPillar(far + HEAD, z, 12);
        }
    }

    // ---- Banks ----

    /** Where the path on the far bank begins, over the river. */
    static int farPath(LumbridgeBridgePlan plan) {
        return plan.far() + HEAD + 1;
    }

    private void banks() {
        b.busy(near + 3, MID + 10, 5);
        LumbridgeBridgeLayout.Ground here = b.ground(5);
        if (plan.length() >= LANDING) {
            landing(b.ground(4));
        }
        for (int i = 1; i <= HEAD; i++) {
            for (int o = -HALF; o <= HALF; o++) {
                here.want(near - i, MID + o, 0);
            }
        }
        paths.near(here, near - HEAD);
        LumbridgeBridgeLayout.Ground there = b.ground(7);
        for (int i = 1; i <= HEAD; i++) {
            for (int o = -HALF; o <= HALF; o++) {
                there.want(far + i, MID + o, 0);
            }
        }
        int start = farPath(plan);
        paths.far(there, start, plan.path(), plan.goal());
        paths.bench(there, start + 4, Math.floorDiv(LumbridgePaths.halves(4, plan.goal()), 2), MID - 3);
        b.bed(near - 9, MID - 5);
        b.bed(near - 13, MID + 5);
        b.bed(far + 9, MID + 6);
        b.bed(far + 13, MID - 5);
    }

    /** Steps down from the lawn to boards along the bank, where rowing boats lie. */
    private void landing(LumbridgeBridgeLayout.Ground ground) {
        for (int x = near - 9; x <= near - 7; x++) {
            for (int o = 3; o <= 6; o++) {
                paths.pave(x, 0, MID + o, false);
                b.root(x, MID + o, LumbridgeStone::masonry);
                ground.want(x, MID + o, 0);
            }
        }
        for (int k = 0; k < 5; k++) {
            for (int o = 4; o <= 7; o++) {
                landingStep(ground, near - HEAD + k, -k, o);
            }
        }
        for (int o = 4; o <= 16; o++) {
            for (int x = near - 1; x <= near + 2; x++) {
                b.set(x, BOARDS, MID + o, o == 16 ? post(Axis.X) : x == near + 2 ? post(Axis.Z) : b.boards(x, BOARDS, MID + o));
                b.clearAbove(x, BOARDS, MID + o, 7);
                ground.want(x, MID + o, WATER);
            }
        }
        for (int[] pile : new int[][] {{2, 4, -4}, {2, 8, -4}, {2, 12, -3}, {2, 16, -4}, {-1, 8, WATER}, {-1, 12, WATER}, {-1, 16, WATER}}) {
            b.pile(near + pile[0], MID + pile[1], pile[2]);
        }
        b.set(near - 1, BOARDS, MID + 16, post(Axis.X));
        b.set(near + 2, -2, MID + 12, LANTERN);
        b.set(near + 2, -3, MID + 4, LANTERN);
        // A drum of rope, and what came over the river last.
        b.drum(near, BOARDS + 1, MID + 15, Axis.X);
        b.set(near - 1, BOARDS + 1, MID + 11, barrel(Direction.UP));
        b.set(near - 1, BOARDS + 1, MID + 10, barrel(Direction.EAST));
        b.set(near - 1, BOARDS + 2, MID + 11, Blocks.POTTED_CORNFLOWER);
        b.boat(near + 4.1, MID + 7.2, 4, LumbridgeBridgeLayout.Wood.SPRUCE);
        b.boat(near + 4.4, MID + 13.6, -14, LumbridgeBridgeLayout.Wood.DARK_OAK);
    }

    private void landingStep(LumbridgeBridgeLayout.Ground ground, int x, int y, int o) {
        int z = MID + o;
        ground.want(x, z, y - 1);
        b.rooted(x, y - 1, z, LumbridgeStone::masonry);
        if (o == 4 || o == 7) {
            b.set(x, y, z, LumbridgeStone::masonry);
            b.set(x, y + 1, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
        } else {
            Block kind = Math.floorMod(-y + o, 3) == 0 ? Blocks.COBBLESTONE_STAIRS : Blocks.STONE_BRICK_STAIRS;
            b.set(x, y, z, stairs(kind, Direction.WEST));
        }
        b.clearAbove(x, y, z, 4);
    }
}
