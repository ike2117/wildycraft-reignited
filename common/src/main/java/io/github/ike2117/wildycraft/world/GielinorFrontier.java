package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.util.Mth;

/**
 * Misthalin's border: which other lands have a part of it, and where it runs. An arrangement in which that is in doubt for
 * any of them, because the two only just meet or miss each other, is not {@link #clear}. So what the rest of the map takes
 * from here is also true in the world, whatever the warp does to the border.
 */
final class GielinorFrontier {
    private static final int GRID = 40;
    /** Misthalin ends well within this distance along each axis. */
    private static final int REACH = 1920;
    private static final int CELLS = 2 * REACH / GRID + 1;
    /** No place is farther than this from the closest point of the grid, with a little to spare for the warp. */
    private static final double BETWEEN = GRID * 0.71 + 8;
    /** So many times that is a little more than one step on the grid. */
    private static final double AROUND = 1.15;
    /** A border has at least as many cells of land that is {@link #ASHORE} on either side of it. */
    private static final int BORDER = 7;
    /** Closer to the shore than this the noise may put land under water, so it does not make a border. */
    private static final double ASHORE = 95;
    /** This far inside a sea there is never any land, and beyond the inner lands none this far off the coasts. */
    private static final double DEEP = 60;
    private static final double SHOALS = -260;
    private static final double INNER_LANDS = 1800;

    /** Blocks from one point of a traced border to the next, and how far beside it the next is looked for. */
    private static final double STRIDE = 50;
    private static final double SWERVE = 60;
    private static final int MAX_STRIDES = 80;
    private static final int HALVINGS = 9;
    /** For slopes. */
    private static final double NUDGE = 4;
    /** A traced border goes on until it is {@link #DEEP} in a sea, or this far off a coast where the noise may add land. */
    private static final double OFFSHORE = -300;
    /** What is closer than this to a traced border is part of it. */
    private static final double TRACED = 100;
    private static final int NO_LAND = -2;
    private static final int HOME = -1;
    /** Added to the number of the owner, or {@link #HOME}, of dry land that is closer to the sea than {@link #ASHORE}. */
    private static final int SHORE = 100;

    /** A place on the border, and the direction in which Misthalin lies from there. */
    record Post(double x, double z, double homeX, double homeZ) {
        double distance() {
            return Math.sqrt(x * x + z * z);
        }

        double distanceTo(Post other) {
            return Math.sqrt(Mth.square(x - other.x) + Mth.square(z - other.z));
        }
    }

    private final List<Oval> home;
    private final List<List<Oval>> others;
    private final List<Land> lands;
    private final List<Oval> seas;
    private final double[] distances;
    /** How much the distances to Misthalin and the others can change between a place and the closest point of the grid. */
    private final double homeSlack;
    private final double[] slacks;
    private final boolean[] meets;
    private final int[] lengths;
    /** Pairs of cells, one in Misthalin and one beside it, for each of the others: x, z, x, z. */
    private final List<List<int[]>> crossings = new ArrayList<>();

    /** The others may be empty, and then have no border. */
    GielinorFrontier(List<Oval> home, List<List<Oval>> others, List<Land> lands, List<Oval> seas) {
        this.home = home;
        this.others = others;
        this.lands = lands;
        this.seas = seas;
        this.distances = new double[others.size()];
        this.meets = new boolean[others.size()];
        this.lengths = new int[others.size()];
        this.homeSlack = BETWEEN / narrowest(home);
        this.slacks = others.stream().mapToDouble(other -> BETWEEN / narrowest(other)).toArray();
        others.forEach(other -> crossings.add(new ArrayList<>()));
        survey();
    }

    /** Whether every land either has a proper border with Misthalin or none at all. */
    boolean clear() {
        for (int i = 0; i < meets.length; i++) {
            if (meets[i] != borders(i)) {
                return false;
            }
        }
        return true;
    }

    /** How many lands have a border with Misthalin. */
    int neighbours() {
        int count = 0;
        for (int i = 0; i < lengths.length; i++) {
            count += borders(i) ? 1 : 0;
        }
        return count;
    }

    boolean borders(int other) {
        return lengths[other] >= BORDER;
    }

    private void survey() {
        int[] last = new int[CELLS];
        int[] next = new int[CELLS];
        for (int column = 0; column < CELLS; column++) {
            int x = column * GRID - REACH;
            for (int row = 0; row < CELLS; row++) {
                int z = row * GRID - REACH;
                next[row] = look(x, z);
                if (column > 0) {
                    cross(next[row], x, z, last[row], x - GRID, z);
                }
                if (row > 0) {
                    cross(next[row], x, z, next[row - 1], x, z - GRID);
                }
            }
            int[] swap = last;
            last = next;
            next = swap;
        }
    }

    /**
     * Whose dry land a place is, and notes who may meet Misthalin around it. Well away from the middle between Misthalin and
     * the others the answer is always {@link #NO_LAND}, as nobody needs it there.
     */
    private int look(int x, int z) {
        double sea = sea(x, z);
        if (sea > DEEP) {
            return NO_LAND;
        }
        double toHome = GielinorSites.distance(home, x, z);
        double nearest = Double.MAX_VALUE;
        double limit = toHome + homeSlack;
        double close = Double.MAX_VALUE;
        int owner = HOME;
        for (int i = 0; i < distances.length; i++) {
            distances[i] = GielinorSites.distance(others.get(i), x, z);
            limit = Math.min(limit, distances[i] + slacks[i]);
            close = Math.min(close, distances[i] - AROUND * slacks[i]);
            if (distances[i] + AROUND * slacks[i] < toHome - AROUND * homeSlack) {
                return NO_LAND;
            }
            if (distances[i] < nearest) {
                nearest = distances[i];
                owner = i;
            }
        }
        if (close > toHome + AROUND * homeSlack) {
            return NO_LAND;
        }
        double inland = inland(x, z);
        if (Math.sqrt((double) x * x + (double) z * z) >= INNER_LANDS && inland <= SHOALS) {
            return NO_LAND;
        }
        if (toHome - homeSlack <= limit) {
            for (int i = 0; i < distances.length; i++) {
                meets[i] |= distances[i] - slacks[i] <= limit;
            }
        }
        double dry = Math.min(inland, -sea);
        if (dry <= 0) {
            return NO_LAND;
        }
        return (nearest < toHome ? owner : HOME) + (dry > ASHORE ? 0 : SHORE);
    }

    /** Notes a border between two cells, and counts it if both are {@link #ASHORE}. */
    private void cross(int one, int x, int z, int other, int otherX, int otherZ) {
        if (one == NO_LAND || other == NO_LAND) {
            return;
        }
        int land = owner(one);
        int otherLand = owner(other);
        if ((land == HOME) == (otherLand == HOME)) {
            return;
        }
        int neighbour = Math.max(land, otherLand);
        lengths[neighbour] += isAshore(one) && isAshore(other) ? 1 : 0;
        crossings.get(neighbour).add(land == HOME ? new int[]{x, z, otherX, otherZ} : new int[]{otherX, otherZ, x, z});
    }

    private static int owner(int cell) {
        return isAshore(cell) ? cell : cell - SHORE;
    }

    private static boolean isAshore(int cell) {
        return cell < HOME + SHORE;
    }

    private static double narrowest(List<Oval> ovals) {
        double narrowest = Double.MAX_VALUE;
        for (Oval oval : ovals) {
            narrowest = Math.min(narrowest, oval.narrowest());
        }
        return narrowest;
    }

    /** How far a place is from the sea or a lake between two lands, or how far out in it; negative there. */
    double dry(double x, double z) {
        return Math.min(inland(x, z), -sea(x, z));
    }

    private double inland(double x, double z) {
        double inland = Double.NEGATIVE_INFINITY;
        for (Land land : lands) {
            if (!land.island()) {
                inland = Math.max(inland, land.inland(x, z));
            }
        }
        return inland;
    }

    private double sea(double x, double z) {
        double sea = Double.NEGATIVE_INFINITY;
        for (Oval oval : seas) {
            sea = Math.max(sea, oval.inside(x, z));
        }
        return sea;
    }

    // ---- Following a border ----

    /** The whole border between Misthalin and another land, in one line or more, from end to end or into the sea. */
    List<List<Post>> trace(int other) {
        List<List<Post>> lines = new ArrayList<>();
        for (int[] crossing : crossings.get(other)) {
            Post start = post(other, crossing[0], crossing[1], crossing[2], crossing[3]);
            if (lines.stream().allMatch(line -> line.stream().allMatch(post -> post.distanceTo(start) > TRACED))) {
                List<Post> line = follow(other, start, -1);
                Collections.reverse(line);
                line.add(start);
                line.addAll(follow(other, start, 1));
                lines.add(line);
            }
        }
        return lines;
    }

    private List<Post> follow(int other, Post start, int way) {
        List<Post> line = new ArrayList<>();
        Post post = start;
        for (int i = 0; i < MAX_STRIDES; i++) {
            double x = post.x() - way * STRIDE * post.homeZ();
            double z = post.z() + way * STRIDE * post.homeX();
            double sideX = SWERVE * post.homeX();
            double sideZ = SWERVE * post.homeZ();
            if (lead(other, x + sideX, z + sideZ) < 0 || lead(other, x - sideX, z - sideZ) > 0) {
                return line;
            }
            Post next = post(other, x + sideX, z + sideZ, x - sideX, z - sideZ);
            if (!isBorder(other, next) || i > 2 && next.distanceTo(start) < STRIDE) {
                return line;
            }
            line.add(next);
            if (sea(next.x(), next.z()) > DEEP || inland(next.x(), next.z()) < OFFSHORE) {
                return line;
            }
            post = next;
        }
        return line;
    }

    /** How much closer a place is to Misthalin than to another land. */
    private double lead(int other, double x, double z) {
        return GielinorSites.distance(others.get(other), x, z) - GielinorSites.distance(home, x, z);
    }

    /** The point of the border between a place in Misthalin and one that is not. */
    private Post post(int other, double homeX, double homeZ, double x, double z) {
        double from = 0;
        double to = 1;
        for (int i = 0; i < HALVINGS; i++) {
            double middle = (from + to) / 2;
            if (lead(other, Mth.lerp(middle, homeX, x), Mth.lerp(middle, homeZ, z)) > 0) {
                from = middle;
            } else {
                to = middle;
            }
        }
        double atX = Mth.lerp(from, homeX, x);
        double atZ = Mth.lerp(from, homeZ, z);
        double slopeX = lead(other, atX + NUDGE, atZ) - lead(other, atX - NUDGE, atZ);
        double slopeZ = lead(other, atX, atZ + NUDGE) - lead(other, atX, atZ - NUDGE);
        double slope = Math.max(Math.sqrt(slopeX * slopeX + slopeZ * slopeZ), 1.0E-9);
        return new Post(atX, atZ, slopeX / slope, slopeZ / slope);
    }

    /** Whether no third land is closer there. */
    private boolean isBorder(int other, Post post) {
        double distance = GielinorSites.distance(home, post.x(), post.z());
        for (int i = 0; i < others.size(); i++) {
            if (i != other && GielinorSites.distance(others.get(i), post.x(), post.z()) < distance) {
                return false;
            }
        }
        return true;
    }
}
