package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.FootpathRouter.Box;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * The footpaths that begin at Lumbridge Castle in every world: one or two from the paving before its gate, and where the Lum has a bridge one from the end of
 * the paving on the other bank. Each goes to another land around the Misthalin there, as far as there is one that can be reached.
 */
final class LumbridgeFootpaths {
    private static final int DIRECTIONS = 40;
    private static final double FROM = 260;
    private static final double TO = 1200;
    private static final double STEP = 24;
    private static final int TRIES = 9;
    private static final double SHORTEST = 170;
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

    private final FootpathLand land;
    private final FootpathPlanner planner;
    private final Random random;
    private final Box box = FootpathPlanner.box(0, 0);
    private final List<Goal> taken = new ArrayList<>();

    /** A place in another land, or in Misthalin where there is none in that direction. */
    private record Goal(double x, double z, double angle, GielinorRegion region, double far) {
    }

    LumbridgeFootpaths(FootpathLand land, FootpathPlanner planner, Random random) {
        this.land = land;
        this.planner = planner;
        this.random = random;
    }

    @Nullable Footpath plan() {
        BlockPos anchor = LumbridgeCastleStructure.anchor(LumbridgeSite.HERE);
        List<double[]> gate = new ArrayList<>();
        for (int[] place : GATE) {
            gate.add(new double[] {anchor.getX() + place[0] + 0.5, anchor.getZ() + place[1] + 0.5});
        }
        List<double[]> bank = land.isLumWide() ? null : farBank();
        List<Goal> goals = goals();
        FootpathLine west = way(gate, goals, bank == null ? 0.6 : 0.25, null);
        FootpathLine east = bank == null ? null : way(bank, goals.stream().map(goal -> new Goal(goal.x(), goal.z(), goal.angle() + Math.PI, goal.region(), goal.far()))
                .toList(), 0.35, null);
        List<Footpath.Branch> others = new ArrayList<>();
        if (east != null) {
            others.add(new Footpath.Branch(east, 0, true));
        }
        if (west != null) {
            fork(west, goals, others);
        }
        FootpathLine main = west == null ? east : west;
        return main == null ? null : Footpath.of(Long.MIN_VALUE, 0, main, west == null ? List.of() : others);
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

    /** Goes straight on from the castle to where another land begins, and then some way on. If nobody has explored that one, a place before it is a goal as well. */
    private void addGoals(List<Goal> goals, double angle) {
        double x = StrictMath.cos(angle);
        double z = StrictMath.sin(angle);
        double beyond = random.nextInt(5) < 2 ? 300 + 260 * random.nextDouble() : 110 + 200 * random.nextDouble();
        Goal inland = null;
        GielinorRegion region = GielinorRegion.MISTHALIN;
        double far = FROM;
        for (; far < TO && region == GielinorRegion.MISTHALIN; far += STEP) {
            region = land.region(far * x, far * z);
            inland = region == GielinorRegion.MISTHALIN && isGood(far * x, far * z) ? new Goal(far * x, far * z, angle, region, TO - far / 2) : inland;
        }
        Goal beyondIt = region == GielinorRegion.MISTHALIN || !FootpathPlanner.hasPaths(region) ? null
                : beyond(x, z, angle, far - STEP, FootpathLand.isWild(region) ? 130 : beyond);
        if (beyondIt != null) {
            goals.add(beyondIt);
        }
        if (inland != null && (beyondIt == null || FootpathLand.isWild(region))) {
            goals.add(inland);
        }
    }

    private @Nullable Goal beyond(double x, double z, double angle, double far, double more) {
        for (int i = 0; i < 3; i++) {
            double there = far + more * (3 - i) / 3;
            if (isGood(there * x, there * z)) {
                return new Goal(there * x, there * z, angle, land.region(there * x, there * z), far);
            }
        }
        return null;
    }

    private boolean isGood(double x, double z) {
        double height = land.height(x, z);
        return box.has(x, z) && height > FootpathLand.WET + 1 && land.cost(x, z, height) != FootpathLand.NEVER;
    }

    /** Whether to try one goal after another: close ones first, in other lands and directions than those that have a path. */
    private double order(Goal goal, double luck) {
        double order = goal.far() + 260 * luck + (goal.region() == GielinorRegion.MISTHALIN ? 900 : 0);
        boolean isWild = FootpathLand.isWild(goal.region());
        order += isWild ? WILD : 0;
        for (Goal other : taken) {
            double turn = Math.abs(Math.IEEEremainder(goal.angle() - other.angle(), 2 * Math.PI));
            order += (goal.region() == other.region() ? isWild ? 4 * WILD : 700 : 0) + (turn < APART ? 800 : 0);
        }
        return order;
    }

    // ---- Ways ----

    /** A way from the castle to one of the goals to the west of it. Those for the way to the east have been turned around. */
    private @Nullable FootpathLine way(List<double[]> first, List<Goal> goals, double most, @Nullable FootpathLine other) {
        double[] start = first.get(first.size() - 1);
        List<Goal> sorted = sorted(goals, most);
        Goal spareGoal = null;
        FootpathLine spare = null;
        for (int i = 0; i < Math.min(TRIES, sorted.size()); i++) {
            Goal goal = sorted.get(i);
            List<double[]> route = FootpathRouter.route(land, box, start, new double[] {goal.x(), goal.z()},
                    other == null ? null : FootpathPlanner.points(other));
            if (route == null) {
                continue;
            }
            List<double[]> whole = new ArrayList<>(first);
            whole.addAll(route.subList(1, route.size()));
            FootpathLine line = planner.limited(FootpathShaper.shape(land, whole), 0, random);
            if (other != null && FootpathPlanner.runsBeside(line, List.of(other))) {
                continue;
            }
            if (line.length() > 0.7 * line.along()[line.count() - 1] || FootpathLand.isWild(goal.region()) && line.length() > FROM) {
                take(goal);
                return line;
            }
            // It cannot get to where it should, but others may not come as far.
            if (line.length() > (spare == null ? SHORTEST : spare.length())) {
                spare = line;
                spareGoal = goal;
            }
        }
        if (spareGoal != null) {
            take(spareGoal);
        }
        return spare;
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
        double position = Math.min(FORK_FROM + (FORK_TO - FORK_FROM) * random.nextDouble(), west.length() / 2);
        int point = west.pointAt(FootpathPlanner.beforeWater(west, 0, 1, position));
        FootpathLine second = way(List.of(new double[] {west.xs()[point], west.zs()[point]}), goals, 0.75, west);
        if (second != null) {
            others.add(new Footpath.Branch(second.asFork(), west.along()[point], false));
        }
    }
}
