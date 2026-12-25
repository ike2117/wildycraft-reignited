package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Anchor;
import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Arranges the regions around Misthalin, differently for each seed. There are ten groups of regions that belong together.
 * Any five of them share the mainland with Misthalin, one in each fifth of a circle. The other five lie farther out, each
 * behind the gap between two of those: some are islands, some are joined to the mainland. The one rule is that a cold
 * land and a hot one are never next to each other.
 *
 * <p>Angles are in radians. A group's own positions are given as distances from the origin and angles from the middle of
 * its sector, times a sign that decides which way round the group lies.
 */
final class GielinorPlanner {
    private static final int SECTORS = 5;
    private static final double SECTOR = 2 * Math.PI / SECTORS;
    private static final double SECTOR_JITTER = 0.055;
    /** Far enough out that islands have open water all around them. */
    private static final double ISLANDS = 2340;
    /** The distance of the outer lands that are joined to the mainland, and how far they lie towards the neighbour they join. */
    private static final double HEADLANDS = 1980;
    private static final double HEADLAND_TURN = 0.24;
    /** One order in about 50 will do, so this many tries fail for no more than one seed in 10^16. */
    private static final int MAX_TRIES = 2000;
    /** Where to look for the sea that the Lum flows to. The coasts of the islands begin behind it. */
    private static final int LUM_SEA_FROM = 900;
    private static final int LUM_SEA_TO = 1750;
    private static final int LUM_SEA_STEP = 50;
    private static final double AT_SEA = -110;

    private enum Climate { COLD, COOL, WARM, HOT }

    /** Regions that belong together. */
    private enum Group {
        TROLL_COUNTRY(Climate.COLD),
        FREMENNIK(Climate.COLD),
        WILDERNESS(Climate.COOL),
        MORYTANIA(Climate.COOL),
        KANDARIN(Climate.WARM),
        TIRANNWN(Climate.WARM),
        FOSSIL(Climate.WARM),
        DESERT(Climate.HOT),
        KARAMJA(Climate.HOT),
        VARLAMORE(Climate.HOT);

        /** An order that will do. */
        static final List<Group> ALL = List.of(TROLL_COUNTRY, FREMENNIK, MORYTANIA, WILDERNESS, KANDARIN, DESERT, VARLAMORE,
                KARAMJA, TIRANNWN, FOSSIL);

        final Climate climate;

        Group(Climate climate) {
            this.climate = climate;
        }

        boolean cold() {
            return climate == Climate.COLD;
        }

        boolean cool() {
            return climate == Climate.COLD || climate == Climate.COOL;
        }

        boolean clashes(Group other) {
            return cold() && other.climate == Climate.HOT || climate == Climate.HOT && other.cold();
        }
    }

    private final Random random;
    private final long seed;
    /** All groups in order around the origin: in turns one in a sector, and the one behind the gap to the next sector. */
    private final List<Group> order;
    private final double[] sectors = new double[SECTORS];
    /** Which of the outer groups are islands. */
    private final boolean[] islands = new boolean[SECTORS];
    private final List<Land> lands = new ArrayList<>();
    private final List<Anchor> anchors = new ArrayList<>();
    private final List<Cone> cones = new ArrayList<>();
    private final List<Reach> rivers = new ArrayList<>();
    private @Nullable Cone volcano;

    private GielinorPlanner(long seed) {
        this.seed = seed;
        // Not a RandomSource, whose algorithms may change. This one's is part of the Java specification.
        this.random = new Random(seed);
        this.order = order();
        double start = range(0, 2 * Math.PI);
        for (int i = 0; i < SECTORS; i++) {
            sectors[i] = start + i * SECTOR + range(-SECTOR_JITTER, SECTOR_JITTER);
            // These two are islands in RuneScape, too.
            islands[i] = outer(i) == Group.KARAMJA || outer(i) == Group.FOSSIL || random.nextInt(4) == 0;
        }
        // The Lum needs a sea to flow to.
        islands[random.nextInt(SECTORS)] = true;
    }

    static GielinorLayout plan(long seed) {
        GielinorPlanner planner = new GielinorPlanner(seed);
        planner.heartland();
        for (int slot = 0; slot < SECTORS; slot++) {
            planner.group(planner.inner(slot), planner.neighbour(slot));
        }
        planner.lum();
        for (int slot = 0; slot < SECTORS; slot++) {
            planner.group(planner.outer(slot), planner.beyond(slot));
        }
        return new GielinorLayout(seed, planner.lands, planner.anchors, planner.cones,
                Objects.requireNonNull(planner.volcano, "Karamja has a volcano wherever it is"), planner.rivers);
    }

    /** Any order that will do is as likely as any other, and with that each group borders on Misthalin in half of all worlds. */
    private List<Group> order() {
        List<Group> shuffled = new ArrayList<>(Group.ALL);
        for (int i = 0; i < MAX_TRIES; i++) {
            Collections.shuffle(shuffled, random);
            if (fits(shuffled)) {
                return List.copyOf(shuffled);
            }
        }
        return Group.ALL;
    }

    /** Whether no cold group is next to a hot one, neither in the next place nor in the one after that. */
    private static boolean fits(List<Group> order) {
        for (int i = 0; i < order.size(); i++) {
            Group group = order.get(i);
            Group next = at(order, i + 1);
            Group second = at(order, i + 2);
            if (group.clashes(next) || group.clashes(second)) {
                return false;
            }
            // The Wilderness needs a side without snow for its volcanoes.
            if (group == Group.WILDERNESS && (next.cold() || second.cold())
                    && (at(order, i - 1).cold() || at(order, i - 2).cold())) {
                return false;
            }
        }
        return true;
    }

    private static Group at(List<Group> order, int index) {
        return order.get(Math.floorMod(index, order.size()));
    }

    private Group inner(int slot) {
        return at(order, 2 * slot);
    }

    private Group outer(int slot) {
        return at(order, 2 * slot + 1);
    }

    /**
     * Where a group is put, and what is beside it.
     *
     * @param inner whether it borders on Misthalin
     * @param cooler the side on which it is colder, or a random one
     */
    private record Place(double angle, boolean inner, boolean island, int cooler) {
    }

    private Place neighbour(int slot) {
        return new Place(sectors[slot], true, false, cooler(2 * slot));
    }

    /** An island is in the middle of its gap, other land closer to one of its neighbours. */
    private Place beyond(int slot) {
        int place = 2 * slot + 1;
        int cooler = cooler(place);
        double turn = islands[slot] ? 0 : HEADLAND_TURN * joined(place, cooler);
        return new Place(gap(slot) + turn, false, islands[slot], cooler);
    }

    /** The side of the neighbour that an outer land joins. Snow keeps away from the Wilderness and its volcanoes. */
    private int joined(int place, int cooler) {
        Group group = at(order, place);
        if (group == Group.WILDERNESS) {
            return -cooler;
        }
        if (group.cold() && at(order, place + 1) == Group.WILDERNESS) {
            return -1;
        }
        return group.cold() && at(order, place - 1) == Group.WILDERNESS ? 1 : sign();
    }

    private int cooler(int place) {
        int before = chill(at(order, place - 1)) + chill(at(order, place - 2));
        int after = chill(at(order, place + 1)) + chill(at(order, place + 2));
        return before == after ? sign() : after > before ? 1 : -1;
    }

    private static int chill(Group group) {
        // Snow counts for more than any number of cool lands.
        return group.cold() ? 3 : group.cool() ? 1 : 0;
    }

    private void group(Group group, Place place) {
        switch (group) {
            case TROLL_COUNTRY -> trollCountry(place);
            case FREMENNIK -> fremennik(place);
            case WILDERNESS -> wilderness(place);
            case MORYTANIA -> morytania(place);
            case KANDARIN -> plain(place, GielinorBiome.KANDARIN_WOODLANDS, 0, 0.5, 0.03, 0);
            case TIRANNWN -> plain(place, GielinorBiome.TIRANNWN_FOREST, -0.25, 0.4, 0.03, 0);
            case FOSSIL -> plain(place, GielinorBiome.FOSSIL_MUSHROOM_FOREST, 0.35, 0.3, 0.01, 0.05);
            case DESERT -> desert(place);
            case KARAMJA -> karamja(place);
            case VARLAMORE -> plain(place, GielinorBiome.VARLAMORE_SAVANNAH, 0.1, 0.5, 0.04, 0.08);
        }
    }

    private void heartland() {
        double angle = range(0, Math.PI);
        land(0, angle, 1080, 1040);
        anchors.add(new Anchor(GielinorBiome.MISTHALIN_PLAINS, oval(range(-70, 70), angle, 640, 580), 0.35, 0.4, 0.04, 0.16));
        // Misthalin reaches further out towards one side, but not into the Wilderness.
        int side = random.nextInt(SECTORS);
        if (inner(side) == Group.WILDERNESS) {
            side = (side + 2) % SECTORS;
        }
        anchors.add(new Anchor(GielinorBiome.MISTHALIN_PLAINS, oval(range(340, 450), sectors[side] + SECTOR / 2, 380, 460),
                0.2, 0.4, 0.04, 0.12));
    }

    /** The middle of a group's land. */
    private double distance(Place place) {
        if (place.inner()) {
            return range(1160, 1320);
        }
        return place.island() ? ISLANDS + range(-30, 60) : HEADLANDS + range(-40, 60);
    }

    /** One ellipse of land around a position. Outer lands are smaller, as they have neighbours on more sides. */
    private void ground(Place place, double distance) {
        boolean inner = place.inner();
        Oval oval = oval(distance, place.angle(), inner ? range(540, 620) : range(390, 460), inner ? range(650, 710) : range(430, 510));
        lands.add(new Land(oval, place.island()));
    }

    /** A group of a single region. */
    private void plain(Place place, GielinorBiome biome, double erosion, double variety, double uplift, double dryness) {
        double distance = distance(place);
        ground(place, distance);
        whole(place, biome, distance, erosion, variety, uplift, dryness);
    }

    /** The region that fills all of a group's land. */
    private void whole(Place place, GielinorBiome biome, double distance, double erosion, double variety, double uplift,
            double dryness) {
        boolean inner = place.inner();
        anchor(biome, distance + 20, place.angle(), inner ? 560 : 510, inner ? 650 : 560, erosion, variety, uplift, dryness);
    }

    private void trollCountry(Place place) {
        double distance = distance(place);
        ground(place, distance);
        whole(place, GielinorBiome.TROLL_COUNTRY, distance, -0.75, 0.15, 0.1, 0.1);
        if (place.inner()) {
            // White Wolf Mountain, a spur into Misthalin.
            anchor(GielinorBiome.TROLL_COUNTRY, range(760, 860), place.angle() + 0.16 * place.cooler(), 250, 160,
                    -0.6, 0.15, 0.12, 0.1);
        }
    }

    private void fremennik(Place place) {
        double distance = distance(place);
        ground(place, distance);
        whole(place, GielinorBiome.FREMENNIK_ICELANDS, distance, -0.3, 0.4, 0.02, 0);
        // The Fremennik Isles.
        double isles = place.inner() ? 2230 : distance + 640;
        double apart = place.inner() ? 0.1 : 0.09;
        island(isles + range(-40, 40), place.angle() - apart, range(120, 170), range(130, 180));
        island(isles + range(-40, 60), place.angle() + apart, range(120, 170), range(130, 180));
        anchor(GielinorBiome.FREMENNIK_ICELANDS, isles, place.angle(), 280, 400, -0.3, 0.4, 0.02, 0);
    }

    /** The volcanoes are at the far end, on the side away from the snow. */
    private void wilderness(Place place) {
        double middle = place.angle();
        int side = -place.cooler();
        if (place.inner()) {
            double near = range(1080, 1240);
            double far = near + range(620, 700);
            land(near + 280, middle + 0.07 * side, 700, 600);
            anchor(GielinorBiome.WILDERNESS, near + 100, middle - 0.1 * side, 560, 600, 0.15, 0.5, 0.04, 0.22);
            anchor(GielinorBiome.WILDERNESS_VOLCANIC, far, middle + 0.2 * side, 360, 360, -0.45, 0.3, 0.06, 0.2);
            cone(far + 20, middle + 0.28 * side, 195, 96, 74, 46, 33);
            cone(far + 20, middle + 0.07 * side, 165, 94, 56, 38, 29);
            return;
        }
        double distance = distance(place);
        lands.add(new Land(oval(distance, middle, 450, 500), place.island()));
        anchor(GielinorBiome.WILDERNESS, distance - 120, middle - 0.07 * side, 420, 500, 0.15, 0.5, 0.04, 0.22);
        anchor(GielinorBiome.WILDERNESS_VOLCANIC, distance + 130, middle + 0.08 * side, 340, 380, -0.45, 0.3, 0.06, 0.2);
        cone(distance + 130, middle + 0.14 * side, 180, 96, 74, 46, 33);
        cone(distance + 130, middle - 0.03 * side, 150, 94, 56, 38, 29);
    }

    private void morytania(Place place) {
        double middle = place.angle();
        double radius = distance(place);
        ground(place, radius);
        // The dark forest lies on the cooler side.
        double side = (place.inner() ? 0.24 : 0.1) * place.cooler();
        double along = place.inner() ? 480 : 430;
        double across = place.inner() ? 430 : 370;
        anchor(GielinorBiome.MORYTANIA_FOREST, radius, middle + side, along, across, 0.05, 0.4, 0.03, 0.05);
        anchor(GielinorBiome.MORYTANIA_SWAMP, radius, middle - side, along, across, 0.8, 0.1, 0.02, 0.16);
        if (place.inner()) {
            // The Salve, the border to Misthalin.
            double border = radius - 430;
            river(border, middle - 0.48, border - 40, middle);
            river(border - 40, middle, border, middle + 0.48);
        }
    }

    private void desert(Place place) {
        double middle = place.angle();
        double radius = distance(place);
        ground(place, radius);
        whole(place, GielinorBiome.KHARIDIAN_DESERT, radius, 0.3, 0.4, 0.04, 0.25);
        // The Elid.
        double length = place.inner() ? 600 : 500;
        double bend = place.inner() ? 0.05 : 0.03;
        river(radius - 0.7 * length, middle + bend, radius, middle - bend);
        river(radius, middle - bend, radius + length, middle + bend);
    }

    private void karamja(Place place) {
        double distance = distance(place);
        ground(place, distance);
        whole(place, GielinorBiome.KARAMJA_JUNGLE, distance, 0, 0.4, 0.02, 0.12);
        // Away from Misthalin, so that there is jungle on all sides.
        double middle = distance + (place.inner() ? 110 : 0);
        volcano = new Cone(middle * StrictMath.cos(place.angle()) + range(-30, 30),
                middle * StrictMath.sin(place.angle()) + range(-30, 30), 270, 74, 109, 62, 36);
        cones.add(volcano);
    }

    /** The gap that the Lum flows through. An island lies behind it: Karamja, if that is one. */
    private int mouth() {
        int karamja = order.indexOf(Group.KARAMJA);
        if (karamja % 2 == 1) {
            return karamja / 2;
        }
        int first = random.nextInt(SECTORS);
        for (int i = 0; i < SECTORS; i++) {
            int slot = (first + i) % SECTORS;
            if (islands[slot]) {
                return slot;
            }
        }
        throw new IllegalStateException("one of the outer lands is an island in every world");
    }

    /** The Lum runs past the origin to the sea. */
    private void lum() {
        double angle = gap(mouth());
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        int sea = LUM_SEA_FROM;
        while (sea < LUM_SEA_TO && inland(sea * cos, sea * sin) > AT_SEA) {
            sea += LUM_SEA_STEP;
        }
        double side = sign() * range(260, 330);
        // Distances along that direction, and to its side.
        double[][] course = {{-640, side * range(0.8, 1.3)}, {-150, side}, {350, side * range(0.95, 1.2)},
                {800, side * range(0.2, 0.7)}, {sea, 0}};
        for (int i = 1; i < course.length; i++) {
            double[] from = course[i - 1];
            double[] to = course[i];
            rivers.add(new Reach(from[0] * cos - from[1] * sin, from[0] * sin + from[1] * cos,
                    to[0] * cos - to[1] * sin, to[0] * sin + to[1] * cos));
        }
    }

    private double inland(double x, double z) {
        double inland = Double.NEGATIVE_INFINITY;
        for (Land land : lands) {
            inland = Math.max(inland, land.inland(x, z));
        }
        return inland;
    }

    /** The middle between a sector and the next. */
    private double gap(int slot) {
        double next = slot + 1 < SECTORS ? sectors[slot + 1] : sectors[0] + 2 * Math.PI;
        return (sectors[slot] + next) / 2;
    }

    private double range(double from, double to) {
        return Mth.lerp(random.nextDouble(), from, to);
    }

    private int sign() {
        return random.nextBoolean() ? 1 : -1;
    }

    private static Oval oval(double distance, double angle, double along, double across) {
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        return new Oval(distance * cos, distance * sin, cos, sin, along, across);
    }

    private void land(double distance, double angle, double along, double across) {
        lands.add(new Land(oval(distance, angle, along, across), false));
    }

    private void island(double distance, double angle, double along, double across) {
        lands.add(new Land(oval(distance, angle, along, across), true));
    }

    private void anchor(GielinorBiome biome, double distance, double angle, double along, double across, double erosion,
            double variety, double uplift, double dryness) {
        anchors.add(new Anchor(biome, oval(distance, angle, along, across), erosion, variety, uplift, dryness));
    }

    private void cone(double distance, double angle, double radius, double foot, double height, double craterRadius,
            double craterDepth) {
        cones.add(new Cone(distance * StrictMath.cos(angle), distance * StrictMath.sin(angle), radius, foot, height,
                craterRadius, craterDepth));
    }

    private void river(double from, double fromAngle, double to, double toAngle) {
        rivers.add(new Reach(from * StrictMath.cos(fromAngle), from * StrictMath.sin(fromAngle),
                to * StrictMath.cos(toAngle), to * StrictMath.sin(toAngle)));
    }
}
