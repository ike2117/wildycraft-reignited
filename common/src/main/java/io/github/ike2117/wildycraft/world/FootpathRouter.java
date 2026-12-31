package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the easiest way between two places: around hills, over narrow parts of rivers and never through the sea. It goes from knot to knot of a net that is
 * a little askew everywhere, so that it does not show in the path. This is the A* algorithm, with a limit to what it looks at.
 */
final class FootpathRouter {
    private static final double STEP = 20;
    /** By how much the knots are off the grid, to each side. */
    private static final double ASKEW = 6;
    /** How far a path may go out of its way, beyond the box around its ends. */
    private static final double PAD = 170;
    private static final int MOST_KNOTS = 6000;
    private static final int MOST_LOOKS = 3200;
    /** The same for one that looks at all of the land around a place. */
    private static final int MOST_LOOKS_AROUND = 20000;
    /** Knots this close to a place without a crossing are barred, so that no step leads over it. */
    private static final double BARRED = 26;
    private static final int SIDES = 8;
    /** Ground that rises by this much in one block costs as much again as the way itself. More than the last is a cliff. */
    private static final double SLOPE = 0.16;
    private static final double CLIFF = 0.7;
    /** How close to another line one may go, except where the two part, and what it costs to be closer. */
    private static final double APART = 55;
    private static final double PARTING = 70;
    private static final double TOO_CLOSE = 9;
    private static final double SCORE = 64;
    /** What a step costs at the least, as far as the search believes. Few cost as little as 1, so it finds a way much sooner with this, and hardly a worse one. */
    private static final double HOPE = 1.35;
    private static final int GOAL = 1;
    private static final int ANYWHERE = -1;
    /** So many knots of a way have to be in another land for it to count as one that leads there. */
    private static final int DEEP = 6;

    private final FootpathLand land;
    private final Box box;
    /** What to keep away from, or null. */
    private final double @Nullable [][] other;
    private final int columns;
    private final int rows;
    private final double[] heights;
    private final double[] costs;
    private final double[] best;
    private final int[] before;
    private final boolean[] done;
    /** Up to what width a river may have a bridge, or 0 to find that out later. */
    private final int widest;
    private final int mostLooks;
    private double[] from = {0, 0};
    /** Where to, or null to go to whichever other land is the easiest to reach. */
    private double @Nullable [] to;

    /** The land that a path may use. */
    record Box(double minX, double minZ, double maxX, double maxZ) {
        Box within(double ax, double az, double bx, double bz, double pad) {
            return new Box(Math.max(minX, Math.min(ax, bx) - pad), Math.max(minZ, Math.min(az, bz) - pad),
                    Math.min(maxX, Math.max(ax, bx) + pad), Math.min(maxZ, Math.max(az, bz) + pad));
        }

        /** Whether two boxes have land in common if this one is so much larger to each side. */
        boolean touches(Box other, double pad) {
            return other.maxX >= minX - pad && other.minX <= maxX + pad && other.maxZ >= minZ - pad && other.minZ <= maxZ + pad;
        }

        boolean has(double x, double z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    private FootpathRouter(FootpathLand land, Box box, double @Nullable [][] other, int widest, int mostLooks) {
        this.land = land;
        this.box = box;
        this.other = other;
        this.widest = widest;
        this.mostLooks = mostLooks;
        columns = (int) ((box.maxX() - box.minX()) / STEP) + 1;
        rows = (int) ((box.maxZ() - box.minZ()) / STEP) + 1;
        int size = Math.max(0, columns * rows);
        heights = new double[size];
        costs = new double[size];
        best = new double[size];
        before = new int[size];
        done = new boolean[size];
        Arrays.fill(costs, Double.NaN);
    }

    /** One for many ways through the same land, which remembers what that is like and goes to where rivers can be crossed. */
    static FootpathRouter overRivers(FootpathLand land, Box box, double @Nullable [][] other, int widest) {
        return new FootpathRouter(land, box, other, widest, MOST_LOOKS_AROUND);
    }

    /** The points of a way from one place to another, both included, or null if there is none that is any good. */
    static @Nullable List<double[]> route(FootpathLand land, Box bounds, double[] from, double[] to, double @Nullable [][] other) {
        Box box = bounds.within(from[0], from[1], to[0], to[1], PAD);
        if (!box.has(from[0], from[1]) || !box.has(to[0], to[1])) {
            return null;
        }
        FootpathRouter router = new FootpathRouter(land, box, other, 0, MOST_LOOKS);
        return router.columns < 2 || router.rows < 2 || router.best.length > MOST_KNOTS ? null : router.find(from, to);
    }

    /** The points of a way between two places in the box, both included, or without a goal to the nearest other land that has paths. Null if there is none. */
    @Nullable List<double[]> find(double[] start, double @Nullable [] goal) {
        from = start;
        to = goal;
        Arrays.fill(best, Double.POSITIVE_INFINITY);
        Arrays.fill(done, false);
        return search();
    }

    int widest() {
        return widest;
    }

    /** Lets no further way through a place where a river turned out to have no crossing. */
    void bar(double x, double z) {
        for (int knot = 0; knot < costs.length; knot++) {
            if (Math.hypot(x(knot) - x, z(knot) - z) < BARRED) {
                heights[knot] = land.height(x(knot), z(knot));
                costs[knot] = FootpathLand.NEVER;
            }
        }
    }

    private int knotAt(double[] place) {
        int column = Mth.clamp((int) Math.round((place[0] - box.minX()) / STEP), 0, columns - 1);
        int row = Mth.clamp((int) Math.round((place[1] - box.minZ()) / STEP), 0, rows - 1);
        return row * columns + column;
    }

    private double askew(int knot, int salt) {
        return ASKEW * (2 * FootpathBlocks.luck(knot % columns + (int) box.minX(), knot / columns + (int) box.minZ(), salt) - 1);
    }

    private double x(int knot) {
        return box.minX() + knot % columns * STEP + askew(knot, 1);
    }

    private double z(int knot) {
        return box.minZ() + knot / columns * STEP + askew(knot, 2);
    }

    private double cost(int knot) {
        if (Double.isNaN(costs[knot])) {
            double x = x(knot);
            double z = z(knot);
            heights[knot] = land.height(x, z);
            costs[knot] = land.cost(x, z, heights[knot]) + crowding(x, z) + (widest > 0 ? land.crossingCost(x, z, heights[knot], widest) : 0);
        }
        return costs[knot];
    }

    private double crowding(double x, double z) {
        if (other == null || Math.hypot(x - from[0], z - from[1]) < PARTING) {
            return 0;
        }
        for (double[] point : other) {
            if (Math.hypot(point[0] - x, point[1] - z) < APART) {
                return TOO_CLOSE;
            }
        }
        return 0;
    }

    private double left(int knot, int goal) {
        return goal == ANYWHERE ? 0 : Math.hypot(x(knot) - x(goal), z(knot) - z(goal)) / STEP * HOPE;
    }

    private @Nullable List<double[]> search() {
        int start = knotAt(from);
        int goal = to == null ? ANYWHERE : knotAt(to);
        LongHeapPriorityQueue open = new LongHeapPriorityQueue();
        best[start] = 0;
        before[start] = -1;
        cost(start);
        open.enqueue(start);
        for (int looks = 0; looks < mostLooks && !open.isEmpty(); looks++) {
            int knot = (int) open.dequeueLong();
            if (knot == goal || goal == ANYWHERE && isDeep(knot)) {
                return way(knot);
            }
            if (!done[knot]) {
                done[knot] = true;
                spread(open, knot, goal);
            }
        }
        return null;
    }

    /** Whether the way to a knot has been in another land for a while, which has paths, and is on dry ground. */
    private boolean isDeep(int knot) {
        if (heights[knot] < FootpathLand.WET + 1) {
            return false;
        }
        int at = knot;
        for (int i = 0; i < DEEP; i++) {
            GielinorRegion region = at < 0 ? GielinorRegion.MISTHALIN : land.region(x(at), z(at));
            if (region == GielinorRegion.MISTHALIN || !FootpathPlanner.hasPaths(region)) {
                return false;
            }
            at = before[at];
        }
        return true;
    }

    private void spread(LongHeapPriorityQueue open, int knot, int goal) {
        for (int side = 0; side < SIDES + GOAL; side++) {
            int column = knot % columns + side % 3 - 1;
            int row = knot / columns + side / 3 - 1;
            if (column < 0 || row < 0 || column >= columns || row >= rows) {
                continue;
            }
            int next = row * columns + column;
            double reached = done[next] ? Double.POSITIVE_INFINITY : best[knot] + step(knot, next);
            if (reached < best[next]) {
                best[next] = reached;
                before[next] = knot;
                open.enqueue((long) ((reached + left(next, goal)) * SCORE) << Integer.SIZE | next);
            }
        }
    }

    private double step(int knot, int next) {
        double cost = cost(next);
        if (cost == FootpathLand.NEVER) {
            return cost;
        }
        double way = Math.hypot(x(knot) - x(next), z(knot) - z(next));
        // Water is even, however deep it is.
        double rise = Math.abs(Math.max(heights[knot], FootpathLand.WATER) - Math.max(heights[next], FootpathLand.WATER)) / way;
        // The castle's own ground is barred, and a path may begin there.
        double own = costs[knot] == FootpathLand.NEVER ? 0 : costs[knot];
        return rise > CLIFF ? FootpathLand.NEVER : way / STEP * (1 + (own + cost) / 2 + Mth.square(rise / SLOPE));
    }

    private List<double[]> way(int goal) {
        List<double[]> points = new ArrayList<>();
        points.add(to == null ? new double[] {x(goal), z(goal)} : to);
        for (int knot = before[goal]; knot >= 0 && before[knot] >= 0 && points.size() < MOST_KNOTS; knot = before[knot]) {
            points.add(new double[] {x(knot), z(knot)});
        }
        points.add(from);
        Collections.reverse(points);
        return points;
    }
}
