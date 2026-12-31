package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleMap;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** The paved ways on both banks: from the gate of Lumbridge Castle to the bridge or the dock, and from the bridge on to the land. */
final class LumbridgePaths {
    private static final int MID = LumbridgeBridgeLayout.MID;
    /** Between two points of a line, it is looked at in so many places. */
    private static final int BETWEEN = 6;
    /** No path is wider, to each side. */
    private static final int REACH = 4;
    private static final double NEAR_WIDTH = 1.7;
    private static final double FAR_WIDTH = 1.7;
    /** How far beside the bridge's middle the path on the far bank ends. A footpath goes on from there. */
    static final int FAR_ASIDE = 5;

    private final LumbridgeBridgeLayout layout;

    LumbridgePaths(LumbridgeBridgeLayout layout) {
        this.layout = layout;
    }

    /** From before the gate around the corner of the castle, on level ground, to x {@code end} in the middle of the road. */
    void near(LumbridgeBridgeLayout.Ground ground, int end) {
        double[][] line = {{-24, 0}, {-29, 2}, {-32, 8}, {-32, 15}, {-28, 21}, {-21, 25}, {-12, MID}, {end, MID}};
        for (Long2BooleanMap.Entry each : lay(curve(line), NEAR_WIDTH).long2BooleanEntrySet()) {
            int x = BlockPos.getX(each.getLongKey());
            int z = BlockPos.getZ(each.getLongKey());
            if ((x < LumbridgeBridgePlan.CASTLE_WEST || z > LumbridgeBridgePlan.CASTLE_SOUTH) && !layout.has(x, 0, z)) {
                ground.want(x, z, 0);
                pave(x, 0, z, each.getBooleanValue());
                layout.root(x, z, LumbridgeStone::masonry);
            }
        }
        lamp(-34, 0, 11);
        lamp(-19, 0, 22);
        lamp(-3, 0, 29);
    }

    /** From the far head on to the land, half a block down or up at a time. Returns the height at its side, at a place with a bench. */
    void far(LumbridgeBridgeLayout.Ground ground, int start, int length, int goal) {
        int end = start + length;
        double[][] line = {{start, MID}, {start + 6, MID}, {start + 14, MID + 2}, {end, MID + FAR_ASIDE}};
        for (Long2BooleanMap.Entry each : lay(curve(line), FAR_WIDTH).long2BooleanEntrySet()) {
            int x = BlockPos.getX(each.getLongKey());
            int z = BlockPos.getZ(each.getLongKey());
            if (x < start) {
                continue;
            }
            int halves = halves(x - start, goal);
            int height = Math.floorDiv(halves, 2);
            boolean isHalf = Math.floorMod(halves, 2) == 1;
            ground.want(x, z, height);
            pave(x, height, z, each.getBooleanValue() && !isHalf);
            layout.root(x, z, LumbridgeStone::masonry);
            if (isHalf) {
                layout.set(x, height + 1, z, Blocks.COBBLESTONE_SLAB);
            }
        }
        for (int[] place : new int[][] {{start + 8, MID - 3}, {start + 18, MID + 7}}) {
            int height = Math.floorDiv(halves(place[0] - start, goal), 2);
            ground.want(place[0], place[1], height);
            lamp(place[0], height, place[1]);
        }
    }

    /** How high the far path is after so many blocks, in halves: it climbs or falls by one every two blocks. */
    static int halves(int blocks, int goal) {
        int steps = Math.max(0, blocks) / 2;
        return goal < 0 ? Math.max(-steps, 2 * goal) : Math.min(steps, 2 * goal);
    }

    /** Like the lamps at the castle's landing, on ground whose highest block is at y. */
    private void lamp(int x, int y, int z) {
        layout.column(x, y, y + 1, z, LumbridgeBridgeLayout.BRICKS);
        layout.set(x, y + 2, z, Blocks.COBBLESTONE_WALL);
        layout.set(x, y + 3, z, LumbridgeBridgeLayout.FENCE);
        layout.set(x, y + 4, z, LumbridgeBridgeLayout.LANTERN);
        layout.root(x, z, LumbridgeStone::masonry);
    }

    /** Stone in the middle like the paths of the court, gravel at the edges, and no grass on either. */
    void pave(int x, int y, int z, boolean isEdge) {
        layout.set(x, y, z, isEdge ? LumbridgeStone.verge(x, y, z) : LumbridgeStone.paving(x, y, z));
        layout.clearAbove(x, y, z, 2);
    }

    /** A bench beside the way, on ground whose highest block is at y. */
    void bench(LumbridgeBridgeLayout.Ground ground, int x, int y, int z) {
        for (int i = 0; i < 9; i++) {
            if (!layout.has(x + i % 3, y, z + i / 3 - 1)) {
                ground.want(x + i % 3, z + i / 3 - 1, y);
            }
        }
        layout.alongX(x, x + 2, y, z, LumbridgeBridgeLayout.GRASS);
        layout.alongX(x, x + 1, y + 1, z, LumbridgeBridgeLayout.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
        layout.set(x + 2, y + 1, z, LumbridgeBridgeLayout.barrel(Direction.UP));
        layout.set(x + 2, y + 2, z, Blocks.POTTED_DANDELION);
        for (int i = 0; i < 3; i++) {
            layout.clearAbove(x + i, y, z, 3);
            layout.root(x + i, z, (a, b, c) -> Blocks.DIRT.defaultBlockState());
        }
    }

    // ---- Lines ----

    /** A soft curve through points (Catmull-Rom). */
    private static double[][] curve(double[][] points) {
        double[][] line = new double[(points.length - 1) * BETWEEN + 1][];
        for (int i = 0; i < points.length - 1; i++) {
            double[] before = points[Math.max(0, i - 1)];
            double[] after = points[Math.min(points.length - 1, i + 2)];
            for (int k = 0; k < BETWEEN; k++) {
                double t = (double) k / BETWEEN;
                line[i * BETWEEN + k] = new double[] {between(before[0], points[i][0], points[i + 1][0], after[0], t),
                    between(before[1], points[i][1], points[i + 1][1], after[1], t)};
            }
        }
        line[line.length - 1] = points[points.length - 1];
        return line;
    }

    private static double between(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    /** The columns of a path along a line, frayed at its edges, and whether each is at its edge. */
    private static Long2BooleanMap lay(double[][] line, double wide) {
        Long2DoubleMap distances = new Long2DoubleOpenHashMap();
        distances.defaultReturnValue(REACH);
        for (int i = 0; i < line.length - 1; i++) {
            for (int k = 0; k <= BETWEEN; k++) {
                double t = (double) k / BETWEEN;
                measure(distances, line[i][0] + (line[i + 1][0] - line[i][0]) * t, line[i][1] + (line[i + 1][1] - line[i][1]) * t);
            }
        }
        Long2BooleanMap path = new Long2BooleanOpenHashMap();
        for (Long2DoubleMap.Entry each : distances.long2DoubleEntrySet()) {
            double away = each.getDoubleValue();
            double luck = LumbridgeStone.luck(BlockPos.getX(each.getLongKey()), 0, BlockPos.getZ(each.getLongKey()), 7);
            if (away <= wide || away <= wide + 1 && luck < 0.4) {
                path.put(each.getLongKey(), away > wide - 0.45);
            }
        }
        return path;
    }

    private static void measure(Long2DoubleMap distances, double x, double z) {
        for (int i = (int) Math.floor(x) - REACH + 1; i <= x + REACH; i++) {
            for (int j = (int) Math.floor(z) - REACH + 1; j <= z + REACH; j++) {
                long column = LumbridgeBridgeLayout.column(i, j);
                distances.put(column, Math.min(distances.get(column), Math.hypot(i - x, j - z)));
            }
        }
    }
}
