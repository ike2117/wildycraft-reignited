package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Where land for ten groups of regions lies around Misthalin, before anyone knows which group gets which. Two to five of the
 * sites are put beside Misthalin, each along a stretch of its own length, and in some worlds the sea has a stretch, too. The
 * others are strewn over the land behind them.
 *
 * <p>Angles are in radians, distances in blocks from the origin.
 */
final class GielinorSites {
    static final int SITES = 10;
    private static final double TURN = 2 * Math.PI;
    /** How likely it is that Misthalin has a coast, by the number of its neighbours. */
    private static final double[] COAST = {1, 1, 0.9, 0.65, 0.5, 0.3};
    /** Tries to find a place for one site. */
    private static final int MAX_PLACES = 120;
    private static final int MAX_STEPS = 80;
    private static final double STEP = 25;
    /** The least distance to Misthalin of the sites that are not beside it. */
    private static final double BEHIND = 210;
    /** Karamja and Fossil Island are no narrower than this when they are islands. */
    private static final double ISLAND = 430;
    /** An island's sea begins this far on its near side and is this much wider than the island on either side. */
    private static final double STRAIT = 60;
    private static final double SOUND = 480;
    /** It goes on to this distance from the origin, or into Misthalin's sea if that is no farther from the island than this. */
    private static final double OCEAN = 3700;
    private static final double SAME_SEA = 2300;
    /** The directions it may open in, from the one away from the origin. */
    private static final double[] OPENINGS = {0, 0.35, -0.35, 0.7, -0.7};
    /** The part of its narrower radius by which another site may reach into it. */
    private static final double SHORE = 0.3;
    /** How far the middles of sites can be from the origin. */
    private static final double FARTHEST = 2350;

    /** One site: ellipses that lie over each other, of which the first is the main one. */
    record Site(List<Oval> ovals) {
        Site {
            ovals = List.copyOf(ovals);
        }

        Oval body() {
            return ovals.get(0);
        }

        double distanceTo(double x, double z) {
            return distance(ovals, x, z);
        }
    }

    private final Random random;
    private final List<Oval> home = new ArrayList<>();
    private final List<Site> sites = new ArrayList<>();
    private final List<Oval> seas = new ArrayList<>();
    /** The direction in which the sea comes closest to Misthalin. */
    private double seaward;

    private GielinorSites(Random random) {
        this.random = random;
    }

    /** New sites with a number of them beside Misthalin, or fewer than {@link #SITES} of them if the last ones found no room. */
    static GielinorSites scatter(Random random, int near) {
        GielinorSites sites = new GielinorSites(random);
        sites.settle();
        sites.surround(near);
        boolean room = true;
        for (int i = sites.sites.size(); i < SITES && room; i++) {
            room = sites.behind();
        }
        return sites;
    }

    List<Oval> home() {
        return home;
    }

    List<Site> sites() {
        return sites;
    }

    List<Oval> seas() {
        return seas;
    }

    double seaward() {
        return seaward;
    }

    /** The main part of the island on a site. */
    Oval shore(int site) {
        Oval body = sites.get(site).body();
        return new Oval(body.x(), body.z(), body.cos(), body.sin(), Math.max(body.along(), ISLAND), Math.max(body.across(), ISLAND));
    }

    /** The sea for an island on a site. It is open to the ocean on the far side, or null if there is other land all around. */
    @Nullable Oval strait(int site) {
        Oval shore = shore(site);
        Oval bay = seas.get(1);
        double towards = StrictMath.atan2(bay.z() - shore.z(), bay.x() - shore.x());
        double away = Math.sqrt(Mth.square(bay.x() - shore.x()) + Mth.square(bay.z() - shore.z()));
        if (away < SAME_SEA) {
            Oval strait = strait(shore, towards, away);
            if (isOpen(strait, site)) {
                return strait;
            }
        }
        double middle = Math.sqrt(Mth.square(shore.x()) + Mth.square(shore.z()));
        double outward = StrictMath.atan2(shore.z(), shore.x());
        for (double opening : OPENINGS) {
            // To the circle of the ocean, along a line that does not start in its middle.
            double beside = middle * StrictMath.sin(opening);
            double length = Math.sqrt(OCEAN * OCEAN - beside * beside) - middle * StrictMath.cos(opening);
            Oval strait = strait(shore, outward + opening, length);
            if (isOpen(strait, site)) {
                return strait;
            }
        }
        return null;
    }

    private static Oval strait(Oval shore, double angle, double length) {
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        double behind = shore.reach(angle) + STRAIT;
        double middle = (length - behind) / 2;
        return new Oval(shore.x() + middle * cos, shore.z() + middle * sin, cos, sin, (length + behind) / 2,
                shore.reach(angle + Math.PI / 2) + SOUND);
    }

    private boolean isOpen(Oval strait, int own) {
        for (Oval part : home) {
            if (gap(part, strait) < 0) {
                return false;
            }
        }
        for (int i = 0; i < sites.size(); i++) {
            for (Oval part : sites.get(i).ovals()) {
                if (i != own && gap(part, strait) < -SHORE * part.narrowest()) {
                    return false;
                }
            }
        }
        return true;
    }

    static double distance(List<Oval> ovals, double x, double z) {
        double nearest = Double.MAX_VALUE;
        for (Oval oval : ovals) {
            nearest = Math.min(nearest, oval.squareTo(x, z));
        }
        return Math.sqrt(nearest);
    }

    /** Misthalin. The origin can be anywhere in it, except near a border. */
    private void settle() {
        double angle = range(0, TURN);
        home.add(oval(range(0, 170), angle, angle + range(-0.6, 0.6), range(500, 860), range(470, 640)));
        double end = angle + range(-0.9, 0.9);
        home.add(oval(range(420, 700), end, end, range(260, 560), range(240, 480)));
        if (random.nextBoolean()) {
            double side = angle + sign() * range(1.4, 2.6);
            home.add(oval(range(380, 520), side, side, range(240, 360), range(240, 400)));
        }
    }

    /** Deals out the circle around Misthalin to its neighbours and the sea. */
    private void surround(int count) {
        boolean coast = random.nextDouble() < COAST[count];
        double open = coast ? range(0.9, 1.6) + (count == 2 ? 0.6 : 0) : 0;
        double[] arcs = new double[count];
        double sum = 0;
        for (int i = 0; i < count; i++) {
            arcs[i] = range(0.45, 1.6);
            sum += arcs[i];
        }
        double from = range(0, TURN);
        seaward = from - open / 2;
        for (double part : arcs) {
            double arc = part / sum * (TURN - open);
            neighbour(from + arc / 2, arc);
            from += arc;
        }
        bay(coast, open);
    }

    /** The sea before Misthalin's coast, or one that ends between two of its neighbours. */
    private void bay(boolean coast, double open) {
        double along = range(1000, 1500);
        double tip = edge(seaward) + (coast ? range(-60, 60) : range(560, 760));
        double across = coast ? Mth.clamp((tip + along * 0.5) * open * 0.45, 420, 1000) : range(330, 520);
        double turn = range(-0.25, 0.25);
        seas.add(oval(tip + along, seaward, seaward + turn, along, across));
        // It widens towards the ocean.
        double out = tip + 2 * along;
        seas.add(oval(out, seaward + turn, seaward + turn, range(700, 1000), range(800, 1300)));
    }

    /** How far Misthalin reaches in a direction. */
    private double edge(double angle) {
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        double edge = 0;
        for (int i = 1; i <= MAX_STEPS; i++) {
            if (distance(home, i * STEP * cos, i * STEP * sin) < 1) {
                edge = i * STEP;
            }
        }
        return edge;
    }

    private void neighbour(double angle, double arc) {
        double edge = edge(angle);
        double along = skewed(400, 820);
        double middle = edge + along * 0.93;
        double across = Mth.clamp(middle * StrictMath.tan(Math.min(arc / 2, 1.1)) * range(0.8, 1), 330, 1050);
        Oval body = oval(middle, angle, angle + range(-0.35, 0.35), along, across);
        List<Oval> ovals = new ArrayList<>(List.of(body));
        for (int side = -1; side <= 1; side += 2) {
            // A wide stretch needs more than one ellipse, which would only touch Misthalin.
            if (arc > 1.9) {
                double beside = angle + side * arc * range(0.28, 0.36);
                double radius = range(340, 480);
                ovals.add(oval(edge(beside) + radius * 0.9, beside, beside, radius, range(380, 560)));
            }
        }
        lobe(ovals, angle, 1.2);
        sites.add(new Site(ovals));
    }

    /** Sometimes a site has a part that sticks out, within an angle of a direction. */
    private void lobe(List<Oval> ovals, double direction, double within) {
        if (random.nextInt(3) == 0) {
            return;
        }
        Oval body = ovals.get(0);
        double angle = direction + range(-within, within);
        double radius = body.reach(angle);
        double x = body.x() + StrictMath.cos(angle) * radius * 0.9;
        double z = body.z() + StrictMath.sin(angle) * radius * 0.9;
        double turn = angle + range(-0.5, 0.5);
        ovals.add(new Oval(x, z, StrictMath.cos(turn), StrictMath.sin(turn), range(280, 520), range(240, 400)));
    }

    /** Puts a site behind the others. False if there is no room left. */
    private boolean behind() {
        for (int i = 0; i < MAX_PLACES; i++) {
            double angle = range(0, TURN);
            // They start large, and get smaller when there is less room.
            double size = Mth.lerp((double) i / MAX_PLACES, 1.15, 0.85);
            Oval body = oval(range(1250, FARTHEST), angle, range(0, TURN), size * skewed(420, 760), size * range(420, 600));
            if (free(body)) {
                List<Oval> ovals = new ArrayList<>(List.of(body));
                lobe(ovals, angle, Math.PI / 2);
                sites.add(new Site(ovals));
                return true;
            }
        }
        return false;
    }

    private boolean free(Oval oval) {
        for (Oval part : home) {
            if (gap(oval, part) < BEHIND) {
                return false;
            }
        }
        for (Oval sea : seas) {
            if (sea.distanceTo(oval.x(), oval.z()) < 1.12) {
                return false;
            }
        }
        for (Site site : sites) {
            for (Oval part : site.ovals()) {
                if (gap(oval, part) < -0.12 * (oval.narrowest() + part.narrowest())) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The distance between two ellipses along the line through their middles; negative if they overlap there. */
    static double gap(Oval one, Oval other) {
        double angle = StrictMath.atan2(other.z() - one.z(), other.x() - one.x());
        double between = Math.sqrt(Mth.square(other.x() - one.x()) + Mth.square(other.z() - one.z()));
        return between - one.reach(angle) - other.reach(angle);
    }

    private double range(double from, double to) {
        return Mth.lerp(random.nextDouble(), from, to);
    }

    /** Rather small than large. */
    private double skewed(double from, double to) {
        double part = random.nextDouble();
        return Mth.lerp(part * (0.5 + part / 2), from, to);
    }

    private int sign() {
        return random.nextBoolean() ? 1 : -1;
    }

    static Oval oval(double distance, double direction, double turn, double along, double across) {
        return new Oval(distance * StrictMath.cos(direction), distance * StrictMath.sin(direction),
                StrictMath.cos(turn), StrictMath.sin(turn), along, across);
    }
}
