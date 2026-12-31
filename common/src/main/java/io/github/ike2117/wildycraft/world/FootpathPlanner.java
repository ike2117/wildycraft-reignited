package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.FootpathLine.Span;
import io.github.ike2117.wildycraft.world.FootpathRouter.Box;
import io.github.ike2117.wildycraft.world.GielinorOases.Oasis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.jetbrains.annotations.Nullable;

/**
 * Decides which footpaths there are. Each cell of a large grid may have one, which begins where two lands touch and goes on into both: often only a little way,
 * so that it links the two and no more, and sometimes far through several lands, with branches. It does not know of the others. For one thread.
 */
final class FootpathPlanner {
    static final int CELL = 900;
    private static final long SALT = 0x464F4F54504154L;
    /** Of 100 cells, so many try to have one. */
    private static final int CHANCE = 88;
    /** Of 100 paths, so many are long. */
    private static final int LONG = 45;
    private static final int BORDER_TRIES = 26;
    private static final int ROUTE_TRIES = 3;
    private static final int DIRECTIONS = 8;
    private static final double BESIDE = 110;
    private static final int HALVINGS = 5;
    /** Lines may be this close to each other only before one has gone this far from where they part. */
    private static final double BESIDE_OTHERS = 46;
    private static final double PARTED = 130;
    private static final int SPARSE = 3;
    /** Shorter ones lead nowhere. */
    private static final double SHORTEST = 170;
    private static final double SHORTEST_BRANCH = 90;
    private static final int GOAL_TRIES = 12;
    /** How far to the left or right of the way ahead a goal may be. */
    private static final double SWING = 1.15;
    private static final int MOST_BRANCHES = 3;
    /** How far from another branch and from the ends one may begin. */
    private static final double FORKS_APART = 130;
    /** Into a land that nobody has explored, a path goes on for so many blocks, and fades over the same and a few before that. */
    private static final double WILD_LEAST = 40;
    private static final double WILD_MOST = 105;
    private static final double FADE_LEAST = 34;
    private static final double FADE_MOST = 74;
    /** How far a path stays from water that it cannot get over, and from land that it may not enter. */
    private static final double OFF = 12;
    /** A river is not worth a bridge if the path ends this soon behind it. */
    private static final double BEHIND = 34;

    private final FootpathLand land;

    FootpathPlanner(FootpathLand land) {
        this.land = land;
    }

    private static Random random(long seed, int cellX, int cellZ) {
        return new Random(LandCells.hash(seed ^ SALT, cellX, cellZ));
    }

    private static boolean isCastle(int cellX, int cellZ) {
        return cellX == 0 && cellZ == 0;
    }

    /** The {@link Footpath#rank} that the path of a cell has if there is one. */
    static long rank(long seed, int cellX, int cellZ) {
        return isCastle(cellX, cellZ) ? LumbridgeFootpaths.RANK : random(seed, cellX, cellZ).nextLong();
    }

    /** The one of a cell, or null. The cell around the origin has the ways from Lumbridge. */
    @Nullable Footpath plan(int cellX, int cellZ) {
        Random random = random(land.seed(), cellX, cellZ);
        long rank = random.nextLong();
        if (isCastle(cellX, cellZ)) {
            return new LumbridgeFootpaths(land, this, random).plan();
        }
        if (random.nextInt(100) >= CHANCE) {
            return null;
        }
        boolean isLong = random.nextInt(100) < LONG;
        Box box = box(cellX, cellZ);
        int routes = 0;
        for (int i = 0; i < BORDER_TRIES && routes < ROUTE_TRIES; i++) {
            Border border = border((cellX + random.nextDouble() - 0.5) * CELL, (cellZ + random.nextDouble() - 0.5) * CELL);
            if (border != null) {
                routes++;
                Footpath found = from(border, box, isLong, rank, random);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** How far the paths of a cell may go, so that one only has to ask the 9 cells around a place for those there, and
     * those of cells three away never meet. */
    static Box box(int cellX, int cellZ) {
        double reach = 1.5 * CELL - 70;
        return new Box(cellX * (double) CELL - reach, cellZ * (double) CELL - reach, cellX * (double) CELL + reach, cellZ * (double) CELL + reach);
    }

    // ---- Where one begins ----

    /** A dry place where two lands touch, and which way the second is. The place is in the first, which is not a wild one. */
    private record Border(double x, double z, GielinorRegion other, double heading) {
    }

    private @Nullable Border border(double x, double z) {
        GielinorRegion own = land.region(x, z);
        for (int i = 0; i < DIRECTIONS; i++) {
            double angle = 2 * Math.PI * i / DIRECTIONS;
            double toX = x + BESIDE * StrictMath.cos(angle);
            double toZ = z + BESIDE * StrictMath.sin(angle);
            GielinorRegion other = land.region(toX, toZ);
            if (other != own && isOpen(own, other)) {
                return FootpathLand.isWild(own) ? halve(toX, toZ, x, z, other, own, angle + Math.PI) : halve(x, z, toX, toZ, own, other, angle);
            }
        }
        return null;
    }

    /** Whether paths may link two lands: none is without any, and one at least is known. */
    private static boolean isOpen(GielinorRegion one, GielinorRegion other) {
        return hasPaths(one) && hasPaths(other) && !(FootpathLand.isWild(one) && FootpathLand.isWild(other));
    }

    static boolean hasPaths(GielinorRegion region) {
        return region != GielinorRegion.KARAMJA && region != GielinorRegion.FOSSIL_ISLAND;
    }

    private @Nullable Border halve(double x, double z, double toX, double toZ, GielinorRegion own, GielinorRegion other, double angle) {
        double near = 0;
        double far = 1;
        for (int i = 0; i < HALVINGS; i++) {
            double middle = (near + far) / 2;
            boolean isOwn = land.region(x + middle * (toX - x), z + middle * (toZ - z)) == own;
            near = isOwn ? middle : near;
            far = isOwn ? far : middle;
        }
        double borderX = x + near * (toX - x);
        double borderZ = z + near * (toZ - z);
        double height = land.height(borderX, borderZ);
        return height < FootpathLand.WET || land.cost(borderX, borderZ, height) == FootpathLand.NEVER ? null : new Border(borderX, borderZ, other, angle);
    }

    private @Nullable Footpath from(Border border, Box box, boolean isLong, long rank, Random random) {
        double[] start = {border.x(), border.z()};
        boolean isAheadLong = isLong && random.nextInt(3) > 0;
        boolean isBackLong = isLong && (!isAheadLong || random.nextInt(2) == 0);
        List<double[]> ahead = arm(start, border.heading(), box, FootpathLand.isWild(border.other()) ? 0 : isAheadLong ? 2 : 1, random);
        List<double[]> back = ahead == null ? null : arm(start, border.heading() + Math.PI, box, isBackLong ? 2 : 1, random);
        if (back == null) {
            return null;
        }
        List<double[]> route = new ArrayList<>();
        for (int i = back.size() - 1; i > 0; i--) {
            route.add(back.get(i));
        }
        route.addAll(ahead);
        FootpathShaper.Shape shape = FootpathShaper.shape(land, route);
        double anchor = shape.line().along()[shape.line().closest(start[0], start[1])];
        FootpathLine main = limited(shape, anchor, random);
        if (main.length() < SHORTEST || runsBeside(main, List.of(main))) {
            return null;
        }
        return Footpath.of(rank, anchor, main, isLong ? branches(main, box, random) : List.of());
    }

    // ---- Where it goes ----

    /** A route from a place in one direction: only a little into a wild land (0), a short way (1) or far (2). */
    private @Nullable List<double[]> arm(double[] start, double heading, Box box, int far, Random random) {
        double least = far == 0 ? 130 : far == 1 ? 130 : 380;
        double most = far == 0 ? 190 : far == 1 ? 340 : 800;
        double[] goal = goal(start, heading, SWING, least, most, box, random);
        return goal == null ? null : FootpathRouter.route(land, box, start, goal, null);
    }

    /** The best of some places ahead: even and dry, and in another land if there is one. */
    double @Nullable [] goal(double[] start, double heading, double swing, double least, double most, Box box, Random random) {
        GielinorRegion own = land.region(start[0], start[1]);
        double[] best = null;
        double highest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < GOAL_TRIES; i++) {
            double angle = heading + swing * (2 * random.nextDouble() - 1);
            double way = least + (most - least) * random.nextDouble();
            double x = start[0] + way * StrictMath.cos(angle);
            double z = start[1] + way * StrictMath.sin(angle);
            double luck = 2.5 * random.nextDouble();
            double score = box.has(x, z) ? score(x, z, own) + luck : Double.NEGATIVE_INFINITY;
            if (score > highest) {
                highest = score;
                best = new double[] {x, z};
            }
        }
        return best == null ? null : atOasis(start, best, box);
    }

    private double score(double x, double z, GielinorRegion own) {
        double height = land.height(x, z);
        double cost = height < FootpathLand.WET ? FootpathLand.NEVER : land.cost(x, z, height);
        return cost == FootpathLand.NEVER ? Double.NEGATIVE_INFINITY : (land.region(x, z) == own ? 0 : 1.5) - cost;
    }

    /** In the desert, a path that would end close to an oasis goes to that. */
    private double[] atOasis(double[] start, double[] goal, Box box) {
        Oasis oasis = land.region(goal[0], goal[1]) == GielinorRegion.DESERT ? land.oasis(goal[0], goal[1], 300) : null;
        if (oasis == null) {
            return goal;
        }
        double x = start[0] - oasis.x();
        double z = start[1] - oasis.z();
        double way = Math.hypot(x, z);
        double[] rim = {oasis.x() + x / way * oasis.radius() * 0.75, oasis.z() + z / way * oasis.radius() * 0.75};
        return way > 1.3 * oasis.radius() && box.has(rim[0], rim[1]) && land.height(rim[0], rim[1]) > FootpathLand.WET ? rim : goal;
    }

    private List<Footpath.Branch> branches(FootpathLine main, Box box, Random random) {
        List<Footpath.Branch> found = new ArrayList<>();
        int wanted = 1 + random.nextInt(MOST_BRANCHES);
        for (int i = 0; i < 2 * MOST_BRANCHES && found.size() < wanted; i++) {
            double position = main.from() + (0.15 + 0.7 * random.nextDouble()) * main.length();
            Footpath.Branch branch = isRoomForFork(main, found, position) ? branch(main, position, 130, 420, box, random) : null;
            if (branch != null && !runsBeside(branch.line(), found.stream().map(Footpath.Branch::line).toList())) {
                found.add(branch);
            }
        }
        return found;
    }

    private boolean isRoomForFork(FootpathLine main, List<Footpath.Branch> others, double position) {
        int point = main.pointAt(position);
        return position - main.from() > FORKS_APART && main.to() - position > FORKS_APART && !FootpathLand.isWild(land.region(main.xs()[point], main.zs()[point]))
                && others.stream().noneMatch(other -> Math.abs(other.position() - position) < FORKS_APART)
                && main.spans().stream().noneMatch(span -> position > span.start() - BEHIND && position < span.end() + BEHIND);
    }

    /** A way off to one side of a path, or null. */
    Footpath.@Nullable Branch branch(FootpathLine main, double position, double least, double most, Box box, Random random) {
        int point = main.pointAt(position);
        double[] start = {main.xs()[point], main.zs()[point]};
        double[] ahead = main.heading(point);
        double heading = Math.atan2(ahead[1], ahead[0]) + (random.nextBoolean() ? 1 : -1) * (1 + 0.6 * random.nextDouble());
        double[] goal = goal(start, heading, 0.5, least, most, box, random);
        List<double[]> route = goal == null ? null : FootpathRouter.route(land, box, start, goal, points(main));
        if (route == null) {
            return null;
        }
        FootpathLine line = limited(FootpathShaper.shape(land, route), 0, random);
        return line.length() < SHORTEST_BRANCH || runsBeside(line, List.of(main)) ? null : new Footpath.Branch(line.asFork(), main.along()[point], false);
    }

    /** Whether a line comes back to others, or to itself, once it has left them. Two ways side by side look like a mistake. */
    static boolean runsBeside(FootpathLine line, List<FootpathLine> others) {
        for (int i = line.pointAt(line.from()); i < line.count() && line.along()[i] <= line.to(); i += SPARSE) {
            boolean isParted = line.along()[i] > PARTED;
            for (FootpathLine other : others) {
                if ((isParted || other == line) && isClose(line, i, other)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isClose(FootpathLine line, int point, FootpathLine other) {
        for (int i = other.pointAt(other.from()); i < other.count() && other.along()[i] <= other.to(); i += SPARSE) {
            boolean isElsewhere = other != line || line.along()[point] - line.along()[i] > PARTED;
            if (isElsewhere && Math.hypot(other.xs()[i] - line.xs()[point], other.zs()[i] - line.zs()[point]) < BESIDE_OTHERS) {
                return true;
            }
        }
        return false;
    }

    static double[][] points(FootpathLine line) {
        double[][] points = new double[line.count() / 4][];
        for (int i = 0; i < points.length; i++) {
            points[i] = new double[] {line.xs()[4 * i], line.zs()[4 * i]};
        }
        return points;
    }

    // ---- Where it ends ----

    /** A line as far as it can be seen: up to where it meets an end, or soon after it has come into a wild land. An anchor at 0 is no end. */
    FootpathLine limited(FootpathShaper.Shape shape, double anchor, Random random) {
        return limited(shape, anchor, random, false);
    }

    /** The same, and with {@code isLed} on over a river where a wild land begins, so that it comes into that. */
    FootpathLine limited(FootpathShaper.Shape shape, double anchor, Random random, boolean isLed) {
        FootpathLine line = shape.line();
        double[] last = end(shape, anchor, 1, random, isLed);
        double[] first = anchor <= 0 ? new double[] {0, 0} : end(shape, anchor, -1, random, isLed);
        return line.between(first[0], last[0], first[1], last[1]);
    }

    /** Where it ends to one side, and over how many blocks it fades there. */
    private double[] end(FootpathShaper.Shape shape, double anchor, int side, Random random, boolean isLed) {
        FootpathLine line = shape.line();
        double depth = WILD_LEAST + (WILD_MOST - WILD_LEAST) * random.nextDouble();
        double fade = FADE_LEAST + (FADE_MOST - FADE_LEAST) * random.nextDouble();
        double end = side > 0 ? line.to() : line.from();
        for (double stop : shape.ends()) {
            end = (stop - anchor) * side > 0 && (end - stop) * side > -OFF ? stop - side * OFF : end;
        }
        boolean isWild = false;
        for (int i = line.pointAt(anchor); i >= 0 && i < line.count() && (end - line.along()[i]) * side > 0; i += side) {
            double x = line.xs()[i];
            double z = line.zs()[i];
            if (!isWild && FootpathLand.isWild(land.region(x, z))) {
                isWild = true;
                double landing = isLed ? landing(line, line.along()[i], side) : line.along()[i];
                double farthest = landing + side * depth;
                end = (end - farthest) * side > 0 ? farthest : end;
                // Not before it is off the bridge.
                fade = landing == line.along()[i] ? depth + FADE_LEAST : depth;
            } else if (land.isBarred(x, z, land.height(x, z)) && (line.along()[i] - anchor) * side > 2 * BEHIND) {
                end = line.along()[i] - side * OFF;
            }
        }
        return new double[] {beforeWater(line, anchor, side, end), fade};
    }

    /** Where a line gets off the bridge if a position is on that or soon before it. Otherwise the position itself. */
    private static double landing(FootpathLine line, double position, int side) {
        double landing = position;
        for (int i = 0; i < line.spans().size(); i++) {
            Span span = line.spans().get(side > 0 ? i : line.spans().size() - 1 - i);
            double near = side > 0 ? span.start() : span.end();
            double far = side > 0 ? span.end() : span.start();
            landing = (near - landing) * side < WILD_MOST && (far - landing) * side > 0 ? far : landing;
        }
        return landing;
    }

    /** The same, but in front of a river if it would end on the bridge there or right behind that. */
    static double beforeWater(FootpathLine line, double anchor, int side, double wanted) {
        double end = wanted;
        for (int i = 0; i < line.spans().size(); i++) {
            // From the end inwards, as a path that ends before one river may now end right behind another.
            Span span = line.spans().get(side > 0 ? line.spans().size() - 1 - i : i);
            double near = side > 0 ? span.start() : span.end();
            double far = side > 0 ? span.end() : span.start();
            boolean isBeyond = (near - anchor) * side > 0;
            if (isBeyond && (end - near) * side > -OFF && (far + side * BEHIND - end) * side > 0) {
                end = near - side * OFF;
            }
        }
        return end;
    }
}
