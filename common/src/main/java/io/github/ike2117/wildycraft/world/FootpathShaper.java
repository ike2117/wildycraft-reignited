package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/** Makes a footpath's line of the points that {@link FootpathRouter} found: with soft bends, and straight over each river. For one thread. */
final class FootpathShaper {
    /** The route is looked at every so many blocks, and the line has a point about as often. */
    private static final double STEP = 4;
    /** Two waters with less land between them are one. */
    private static final double ISLET = 16;
    /** The route's own points are left out so close to a crossing. */
    private static final double CLEARANCE = 24;
    /** A path is straight for so many blocks before and after one. */
    private static final int LANDING = 8;
    /** How sharp the bend before a crossing may be, as the cosine of its angle. */
    private static final double SHARPEST = -0.25;
    private static final int SOFTENED = 3;
    private static final double DRIFTS_APART = 5000;
    /** A point stays where it is if the ground beside it is so much higher or lower. */
    private static final double UNEVEN = 2.5;
    private static final int MOST_STEPS = 1200;

    /** A point of the route. A fixed one stays where it is, and the line is straight between two of them. */
    private record Knot(double x, double z, boolean fixed) {
    }

    /** A stretch of water, by where it begins and ends on the route. */
    private record Water(double start, double end) {
    }

    private record Bridge(FootpathCrossing crossing, int knot) {
    }

    /** A line, the positions on it that nobody gets past, and the places in the water behind those. */
    record Shape(FootpathLine line, List<Double> ends, List<double[]> blocked) {
    }

    private final FootpathLand land;
    private final int widest;
    private final List<double[]> route;
    private final double[] along;
    private final List<Knot> knots = new ArrayList<>();
    private final List<Bridge> bridges = new ArrayList<>();
    private final List<Integer> ends = new ArrayList<>();
    private final List<double[]> blocked = new ArrayList<>();

    private FootpathShaper(FootpathLand land, List<double[]> route, int widest) {
        this.land = land;
        this.widest = widest;
        this.route = route;
        along = new double[route.size()];
        for (int i = 1; i < along.length; i++) {
            along[i] = along[i - 1] + away(route.get(i - 1), route.get(i));
        }
    }

    static Shape shape(FootpathLand land, List<double[]> route) {
        return shape(land, route, FootpathCrossing.WIDEST);
    }

    /** The same with bridges over rivers up to so many blocks wide. */
    static Shape shape(FootpathLand land, List<double[]> route, int widest) {
        FootpathShaper shaper = new FootpathShaper(land, route, widest);
        shaper.cross(shaper.waters());
        return shaper.draw(shaper.wandered(shaper.softened()));
    }

    private static double away(double[] one, double[] other) {
        return Math.hypot(one[0] - other[0], one[1] - other[1]);
    }

    // ---- Water ----

    private double[] at(double position) {
        int next = 1;
        while (next < along.length - 1 && along[next] < position) {
            next++;
        }
        double part = Math.max(0, Math.min(1, (position - along[next - 1]) / Math.max(1e-6, along[next] - along[next - 1])));
        double[] a = route.get(next - 1);
        double[] b = route.get(next);
        return new double[] {a[0] + part * (b[0] - a[0]), a[1] + part * (b[1] - a[1])};
    }

    private List<Water> waters() {
        List<Water> found = new ArrayList<>();
        double all = along[along.length - 1];
        for (int i = 0; i < MOST_STEPS && i * STEP <= all; i++) {
            double[] place = at(i * STEP);
            if (!land.isRiver(place[0], place[1], land.height(place[0], place[1]))) {
                continue;
            }
            Water last = found.isEmpty() ? null : found.get(found.size() - 1);
            if (last != null && i * STEP - last.end() < ISLET) {
                found.set(found.size() - 1, new Water(last.start(), i * STEP));
            } else {
                found.add(new Water(i * STEP, i * STEP));
            }
        }
        return found;
    }

    /** Fills {@link #knots} with the route, and with the way over each water in place of what the route has there. */
    private void cross(List<Water> waters) {
        double done = -1;
        int next = 0;
        for (Water water : waters) {
            double[] before = at(water.start() - STEP);
            double[] after = at(water.end() + STEP);
            FootpathCrossing.Found found = FootpathCrossing.seek(land, before[0], before[1], after[0], after[1], widest);
            if (found.isDry()) {
                continue;
            }
            double from = water.start() - CLEARANCE;
            double to = water.end() + CLEARANCE;
            FootpathCrossing crossing = from < Math.max(done, LANDING) || to > along[along.length - 1] - LANDING ? null : found.crossing();
            next = addUpTo(next, crossing == null ? water.start() : from, done);
            if (crossing == null || !isSoft(knots.get(knots.size() - 1), crossing, at(to))) {
                ends.add(knots.size());
                blocked.add(at((water.start() + water.end()) / 2));
                continue;
            }
            bridges.add(new Bridge(crossing, knots.size() + 1));
            for (int on : new int[] {-LANDING, 0, crossing.length(), crossing.length() + LANDING}) {
                double[] point = crossing.point(on);
                knots.add(new Knot(point[0], point[1], true));
            }
            done = to;
        }
        addUpTo(next, Double.MAX_VALUE, done);
    }

    /** Adds the route's points from one on up to a position, but none before another position, and returns which is next. */
    private int addUpTo(int first, double position, double after) {
        int next = first;
        while (next < along.length && along[next] <= position) {
            if (along[next] >= after) {
                knots.add(new Knot(route.get(next)[0], route.get(next)[1], next == 0 || next == along.length - 1));
            }
            next++;
        }
        return next;
    }

    /** Whether one can turn onto a bridge, and off it to where the route goes on, without turning back. */
    private static boolean isSoft(Knot last, FootpathCrossing crossing, double[] after) {
        double[] start = crossing.point(-LANDING);
        double[] end = crossing.point(crossing.length() + LANDING);
        return cosine(start[0] - last.x(), start[1] - last.z(), crossing) > SHARPEST
                && cosine(after[0] - end[0], after[1] - end[1], crossing) > SHARPEST;
    }

    private static double cosine(double x, double z, FootpathCrossing crossing) {
        double way = Math.hypot(x, z);
        return way < 1 ? 1 : (x * crossing.along().getStepX() + z * crossing.along().getStepZ()) / way;
    }

    // ---- Bends ----

    private List<Knot> softened() {
        List<Knot> soft = knots;
        for (int pass = 0; pass < SOFTENED; pass++) {
            List<Knot> next = new ArrayList<>(soft);
            for (int i = 1; i < soft.size() - 1; i++) {
                Knot before = soft.get(i - 1);
                Knot own = soft.get(i);
                Knot after = soft.get(i + 1);
                if (!own.fixed()) {
                    next.set(i, new Knot((before.x() + 2 * own.x() + after.x()) / 4, (before.z() + 2 * own.z() + after.z()) / 4, false));
                }
            }
            soft = next;
        }
        return soft;
    }

    /** Moves the points a little to one side or the other, as the net on which the route was found leaves long parts of it straight. */
    private List<Knot> wandered(List<Knot> soft) {
        return soft.stream().map(knot -> knot.fixed() ? knot : wandered(land, knot)).toList();
    }

    private static Knot wandered(FootpathLand land, Knot knot) {
        double x = knot.x() + land.drift(knot.x(), knot.z());
        double z = knot.z() + land.drift(knot.z() + DRIFTS_APART, knot.x());
        double before = land.height(knot.x(), knot.z());
        double height = land.height(x, z);
        boolean isAsGood = Math.abs(height - before) < UNEVEN && height > FootpathLand.WET + 1 && !land.isBarred(x, z, height);
        return isAsGood ? new Knot(x, z, false) : knot;
    }

    private Shape draw(List<Knot> soft) {
        List<double[]> points = new ArrayList<>();
        int[] firsts = new int[soft.size()];
        for (int i = 0; i < soft.size() - 1; i++) {
            firsts[i] = points.size();
            Knot own = soft.get(i);
            Knot next = soft.get(i + 1);
            Knot before = i == 0 ? null : soft.get(i - 1);
            Knot after = i + 2 < soft.size() ? soft.get(i + 2) : null;
            int parts = Math.max(1, (int) Math.round(Math.hypot(next.x() - own.x(), next.z() - own.z()) / STEP));
            for (int k = 0; k < parts; k++) {
                points.add(own.fixed() && next.fixed() ? between(own, next, (double) k / parts) : bend(before, own, next, after, (double) k / parts));
            }
        }
        firsts[firsts.length - 1] = points.size();
        Knot last = soft.get(soft.size() - 1);
        points.add(new double[] {last.x(), last.z()});
        return line(points, firsts);
    }

    private Shape line(List<double[]> points, int[] firsts) {
        double[] xs = new double[points.size()];
        double[] zs = new double[points.size()];
        double[] on = new double[points.size()];
        for (int i = 0; i < xs.length; i++) {
            xs[i] = points.get(i)[0];
            zs[i] = points.get(i)[1];
            on[i] = i == 0 ? 0 : on[i - 1] + away(points.get(i - 1), points.get(i));
        }
        List<FootpathLine.Span> spans = bridges.stream()
                .map(bridge -> new FootpathLine.Span(bridge.crossing(), on[firsts[bridge.knot()]], on[firsts[bridge.knot() + 1]])).toList();
        List<Double> stops = ends.stream().map(knot -> on[firsts[Math.min(knot, firsts.length - 1)]]).toList();
        return new Shape(new FootpathLine(xs, zs, on, spans, 0, on[on.length - 1], 0, 0, false), stops, List.copyOf(blocked));
    }

    private static double[] between(Knot one, Knot other, double part) {
        return new double[] {one.x() + part * (other.x() - one.x()), one.z() + part * (other.z() - one.z())};
    }

    /** A soft curve through points (Catmull-Rom). */
    private static double[] bend(@Nullable Knot before, Knot own, Knot next, @Nullable Knot after, double t) {
        Knot first = before == null ? own : before;
        Knot last = after == null ? next : after;
        return new double[] {curve(first.x(), own.x(), next.x(), last.x(), t), curve(first.z(), own.z(), next.z(), last.z(), t)};
    }

    private static double curve(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }
}
