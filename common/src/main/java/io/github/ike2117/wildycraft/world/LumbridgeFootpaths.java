package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.FootpathRouter.Box;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The footpaths that begin at Lumbridge Castle in every world: one or two from the paving before its gate, and where the Lum has a bridge one from the end of
 * the paving on the other bank. Each comes out of the Misthalin there into another land, over a longer bridge than other paths have or a long way round if it has to.
 * One that cannot is left out.
 */
final class LumbridgeFootpaths {
    /** They go before all others. */
    static final long RANK = Long.MIN_VALUE;
    private static final int DIRECTIONS = 40;
    private static final double FROM = 260;
    private static final double TO = 1200;
    private static final double STEP = 24;
    private static final int TRIES = 24;
    /** How often a way to one goal is looked for anew because a river on it has no place for a bridge. */
    private static final int DETOURS = 8;
    /** How far on in the other land a path goes at the least, in parts of the way that it would like to. */
    private static final double[] BEYOND = {1, 1.4, 0.7};
    /** How well trodden it has to be there. */
    private static final double PLAIN = 0.55;
    /** And for how many blocks. */
    private static final double DEEP = 14;
    /** Two of its paths are mostly so far apart, as an angle. */
    private static final double APART = 0.9;
    /** How much farther away a known land may be to be better than one that nobody has explored. */
    private static final double WILD = 400;
    /** Where the paths leave the paving, from the castle's anchor: past the corner of the paved way, over the lawn. */
    private static final int[][] GATE = {{-32, 7}, {-41, 5}, {-52, 3}};
    /** How far on from the end of the far paving a path is free to turn. */
    private static final int LANDING = 14;
    private static final double FORK_FROM = 90;
    private static final double FORK_TO = 330;
    private static final int FORKS = 3;

    private final FootpathLand land;
    private final FootpathPlanner planner;
    private final Random random;
    private final Box box = FootpathPlanner.box(0, 0);
    private final List<Goal> taken = new ArrayList<>();
    private final FootpathRouter router;

    /** A place in another land. */
    private record Goal(double x, double z, double angle, GielinorRegion region, double far) {
    }

    LumbridgeFootpaths(FootpathLand land, FootpathPlanner planner, Random random) {
        this.land = land;
        this.planner = planner;
        this.random = random;
        this.router = FootpathRouter.overRivers(land, box, null, FootpathCrossing.WIDEST_OF_CASTLE);
    }

    @Nullable Footpath plan() {
        BlockPos anchor = LumbridgeCastleStructure.anchor(LumbridgeSite.HERE);
        List<double[]> gate = new ArrayList<>();
        for (int[] place : GATE) {
            gate.add(new double[] {anchor.getX() + place[0] + 0.5, anchor.getZ() + place[1] + 0.5});
        }
        List<double[]> bank = land.isLumWide() ? null : farBank();
        List<Goal> goals = goals();
        FootpathLine west = way(router, gate, goals, bank == null ? 0.6 : 0.25, null);
        FootpathLine east = bank == null ? null : way(router, bank, goals.stream().map(goal -> new Goal(goal.x(), goal.z(), goal.angle() + Math.PI, goal.region(), goal.far()))
                .toList(), 0.35, null);
        List<Footpath.Branch> others = new ArrayList<>();
        if (east != null) {
            others.add(new Footpath.Branch(east, 0, true));
        }
        if (west != null) {
            fork(west, goals, others);
        }
        FootpathLine main = west == null ? east : west;
        return main == null ? null : Footpath.of(RANK, 0, main, west == null ? List.of() : others);
    }

    /** The first points of the way on from the far bank's paving, or null if there is a dock instead of a bridge. */
    private @Nullable List<double[]> farBank() {
        LumbridgeBridgePlan bridge = land.bridge();
        if (bridge.isDock()) {
            return null;
        }
        int end = LumbridgeBridgeDesign.farPath(bridge) + bridge.path() - 1;
        List<double[]> points = new ArrayList<>();
        for (int on : new int[] {0, LANDING}) {
            BlockPos place = bridge.at(end + on, 0, LumbridgeBridgeLayout.MID + LumbridgePaths.FAR_ASIDE);
            points.add(new double[] {place.getX() + 0.5, place.getZ() + 0.5});
        }
        return points;
    }

    // ---- Where to ----

    private List<Goal> goals() {
        List<Goal> goals = new ArrayList<>();
        for (int i = 0; i < DIRECTIONS; i++) {
            addGoals(goals, 2 * Math.PI * (i + random.nextDouble()) / DIRECTIONS);
        }
        return goals;
    }

    /** Goes straight on from the castle to where another land begins, and then some way on. */
    private void addGoals(List<Goal> goals, double angle) {
        double x = StrictMath.cos(angle);
        double z = StrictMath.sin(angle);
        double beyond = random.nextInt(5) < 2 ? 300 + 260 * random.nextDouble() : 110 + 200 * random.nextDouble();
        GielinorRegion region = GielinorRegion.MISTHALIN;
        double far = FROM;
        while (far < TO && region == GielinorRegion.MISTHALIN) {
            far += STEP;
            region = land.region(far * x, far * z);
        }
        if (region == GielinorRegion.MISTHALIN || !FootpathPlanner.hasPaths(region)) {
            return;
        }
        for (double part : BEYOND) {
            double there = far + part * (FootpathLand.isWild(region) ? 130 : beyond);
            if (isGood(there * x, there * z)) {
                goals.add(new Goal(there * x, there * z, angle, land.region(there * x, there * z), far));
                return;
            }
        }
    }

    private boolean isGood(double x, double z) {
        double height = land.height(x, z);
        return box.has(x, z) && height > FootpathLand.WET + 1 && land.cost(x, z, height) != FootpathLand.NEVER;
    }

    /** Whether to try one goal after another: close ones first, in other lands and directions than those that have a path. */
    private double order(Goal goal, double luck) {
        double order = goal.far() + 260 * luck;
        boolean isWild = FootpathLand.isWild(goal.region());
        order += isWild ? WILD : 0;
        for (Goal other : taken) {
            double turn = Math.abs(Math.IEEEremainder(goal.angle() - other.angle(), 2 * Math.PI));
            order += (goal.region() == other.region() ? isWild ? 4 * WILD : 700 : 0) + (turn < APART ? 800 : 0);
        }
        return order;
    }

    // ---- Ways ----

    /** A way from the castle to one of the goals to the west of it, or null. Those for the way to the east have been turned around. */
    private @Nullable FootpathLine way(FootpathRouter router, List<double[]> first, List<Goal> goals, double most, @Nullable FootpathLine other) {
        List<Goal> sorted = sorted(goals, most);
        for (int i = 0; i < Math.min(TRIES, sorted.size()); i++) {
            Goal goal = sorted.get(i);
            FootpathLine line = way(router, first, new double[] {goal.x(), goal.z()});
            if (line != null && (other == null || !FootpathPlanner.runsBeside(line, List.of(other)))) {
                take(goal);
                return line;
            }
        }
        if (other != null) {
            return null;
        }
        FootpathLine nearest = way(router, first, null);
        return nearest == null ? way(FootpathRouter.overRivers(land, box, null, FootpathCrossing.WIDEST_OF_ALL), first, null) : nearest;
    }

    /** A way to one goal, or without one to the nearest other land, that comes into that land, or null. Goes elsewhere over a river that has no place for a bridge where it is the easiest. */
    private @Nullable FootpathLine way(FootpathRouter router, List<double[]> first, double @Nullable [] goal) {
        for (int i = 0; i < DETOURS; i++) {
            List<double[]> route = router.find(first.get(first.size() - 1), goal);
            if (route == null) {
                return null;
            }
            List<double[]> whole = new ArrayList<>(first);
            whole.addAll(route.subList(1, route.size()));
            FootpathShaper.Shape shape = FootpathShaper.shape(land, whole, router.widest());
            FootpathLine line = planner.limited(shape, 0, random, true);
            if (isOut(line)) {
                return line;
            }
            if (shape.blocked().isEmpty()) {
                return null;
            }
            shape.blocked().forEach(place -> router.bar(place[0], place[1]));
        }
        return null;
    }

    /**
     * Whether one can follow a line some way into another land before it fades, on dry ground all that way: neither a corner that it only touches nor a river
     * counts, though both have that land's climate.
     */
    private boolean isOut(FootpathLine line) {
        double since = -1;
        for (int i = 0; i < line.count(); i++) {
            double position = line.along()[i];
            boolean isThere = line.strength(position) > PLAIN && isElsewhere(line.xs()[i], line.zs()[i]);
            since = !isThere ? -1 : since < 0 ? position : since;
            if (isThere && position - since >= DEEP) {
                return true;
            }
        }
        return false;
    }

    /** Whether there is dry ground of another land that has paths, both at a place and where the game looks for the biome of the 4 x 4 blocks around it. */
    private boolean isElsewhere(double x, double z) {
        int biomeX = QuartPos.toBlock(QuartPos.fromBlock(Mth.floor(x)));
        int biomeZ = QuartPos.toBlock(QuartPos.fromBlock(Mth.floor(z)));
        GielinorRegion region = land.region(biomeX, biomeZ);
        return region != GielinorRegion.MISTHALIN && region == land.region(x, z) && FootpathPlanner.hasPaths(region)
                && land.isWalkable(x, z) && land.isWalkable(biomeX, biomeZ);
    }

    private void take(Goal goal) {
        double turn = goal.x() * StrictMath.cos(goal.angle()) + goal.z() * StrictMath.sin(goal.angle()) < 0 ? Math.PI : 0;
        taken.add(new Goal(goal.x(), goal.z(), goal.angle() + turn, goal.region(), goal.far()));
    }

    private List<Goal> sorted(List<Goal> goals, double most) {
        List<Goal> left = new ArrayList<>(goals.stream().filter(goal -> StrictMath.cos(goal.angle()) < most).toList());
        double[] orders = new double[left.size()];
        List<Integer> places = new ArrayList<>();
        for (int i = 0; i < orders.length; i++) {
            orders[i] = order(left.get(i), random.nextDouble());
            places.add(i);
        }
        places.sort((a, b) -> Double.compare(orders[a], orders[b]));
        return places.stream().map(left::get).toList();
    }

    /** A second way to the west, which parts from the first one some way from the castle. */
    private void fork(FootpathLine west, List<Goal> goals, List<Footpath.Branch> others) {
        FootpathRouter beside = FootpathRouter.overRivers(land, box, FootpathPlanner.points(west), FootpathCrossing.WIDEST_OF_CASTLE);
        for (int i = 0; i < FORKS; i++) {
            double position = Math.min(FORK_FROM + (FORK_TO - FORK_FROM) * random.nextDouble(), west.length() / 2);
            int point = west.pointAt(FootpathPlanner.beforeWater(west, 0, 1, position));
            FootpathLine second = way(beside, List.of(new double[] {west.xs()[point], west.zs()[point]}), goals, 0.75, west);
            if (second != null) {
                others.add(new Footpath.Branch(second.asFork(), west.along()[point], false));
                return;
            }
        }
    }
}
