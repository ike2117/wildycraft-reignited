package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Anchor;
import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;

/**
 * Arranges the regions around Misthalin, differently for each seed. Five groups of regions that belong together share the
 * mainland, one in each fifth of a circle, and the islands lie off the coast between two of them. Any order will do, as
 * long as the cold north and the desert are never neighbours.
 *
 * <p>Angles are in radians. A group's own positions are given as distances from the origin and angles from the middle of
 * its sector, times a sign that decides which way round the group lies.
 */
final class GielinorPlanner {
    private static final int SECTORS = 5;
    private static final double SECTOR = 2 * Math.PI / SECTORS;
    private static final double SECTOR_JITTER = 0.055;
    /** Far enough out that every island has open water all around it. */
    private static final double ISLANDS = 2340;
    /** Where to look for the sea that the Lum flows to. Karamja's coast begins behind it. */
    private static final int LUM_SEA_FROM = 900;
    private static final int LUM_SEA_TO = 1750;
    private static final int LUM_SEA_STEP = 50;
    private static final double AT_SEA = -110;

    private enum Group { COLD, WILDERNESS, MORYTANIA, DESERT, WOODLANDS }

    private final Random random;
    private final long seed;
    private final List<Group> ring;
    private final double[] sectors = new double[SECTORS];
    private final List<Land> lands = new ArrayList<>();
    private final List<Anchor> anchors = new ArrayList<>();
    private final List<Cone> cones = new ArrayList<>();
    private final List<Reach> rivers = new ArrayList<>();

    private GielinorPlanner(long seed) {
        this.seed = seed;
        // Not a RandomSource, whose algorithms may change. This one's is part of the Java specification.
        this.random = new Random(seed);
        this.ring = ring();
        double start = range(0, 2 * Math.PI);
        for (int i = 0; i < SECTORS; i++) {
            sectors[i] = start + i * SECTOR + range(-SECTOR_JITTER, SECTOR_JITTER);
        }
    }

    static GielinorLayout plan(long seed) {
        GielinorPlanner planner = new GielinorPlanner(seed);
        planner.heartland();
        int fremennik = planner.cold();
        planner.wilderness();
        planner.morytania();
        planner.desert();
        planner.woodlands();
        Cone volcano = planner.islands(fremennik);
        return new GielinorLayout(seed, planner.lands, planner.anchors, planner.cones, volcano, planner.rivers);
    }

    /** The groups in order around the origin: the cold one first, and the desert two or three places from it. */
    private List<Group> ring() {
        List<Group> order = new ArrayList<>(List.of(Group.WILDERNESS, Group.MORYTANIA, Group.WOODLANDS));
        Collections.shuffle(order, random);
        order.add(1 + random.nextInt(2), Group.DESERT);
        order.add(0, Group.COLD);
        return order;
    }

    private void heartland() {
        double angle = range(0, Math.PI);
        land(0, angle, 1080, 1040);
        anchors.add(new Anchor(GielinorBiome.MISTHALIN_PLAINS, oval(range(-70, 70), angle, 640, 580), 0.35, 0.4, 0.04, 0.16));
        // Misthalin reaches further out towards one side, but not into the Wilderness.
        int side = random.nextInt(SECTORS);
        if (ring.get(side) == Group.WILDERNESS) {
            side = (side + 2) % SECTORS;
        }
        anchors.add(new Anchor(GielinorBiome.MISTHALIN_PLAINS, oval(range(340, 450), sectors[side] + SECTOR / 2, 380, 460),
                0.2, 0.4, 0.04, 0.12));
    }

    /** Returns the gap between sectors that the Fremennik Isles lie in. */
    private int cold() {
        double middle = sectors[0];
        int side = awayFrom(Group.COLD, Group.WILDERNESS);
        double massif = range(1180, 1260);
        double coast = range(1460, 1620);
        land(massif + 50, middle + 0.14 * side, 520, 860);
        anchor(GielinorBiome.TROLL_COUNTRY, massif, middle - 0.14 * side, 440, 460, -0.75, 0.15, 0.1, 0.1);
        // White Wolf Mountain, a spur into Misthalin.
        anchor(GielinorBiome.TROLL_COUNTRY, range(760, 860), middle - 0.2 * side, 250, 160, -0.6, 0.15, 0.12, 0.1);
        anchor(GielinorBiome.FREMENNIK_ICELANDS, coast, middle + 0.36 * side, 480, 520, -0.3, 0.4, 0.02, 0);
        // The Fremennik Isles.
        island(2220, middle + 0.32 * side, 150, 165);
        island(2250, middle + 0.54 * side, 140, 150);
        island(2240, middle + 0.1 * side, 140, 165);
        return side > 0 ? 0 : SECTORS - 1;
    }

    private void wilderness() {
        double middle = sector(Group.WILDERNESS);
        int side = awayFrom(Group.WILDERNESS, Group.COLD);
        double near = range(1080, 1260);
        double far = near + range(640, 720);
        land(near + 300, middle + 0.08 * side, 720, 620);
        anchor(GielinorBiome.WILDERNESS, near, middle - 0.04 * side, 460, 600, 0.15, 0.5, 0.04, 0.22);
        anchor(GielinorBiome.WILDERNESS_VOLCANIC, far, middle + 0.16 * side, 400, 460, -0.45, 0.3, 0.06, 0.2);
        cone(far + 20, middle + 0.27 * side, 200, 96, 74, 46, 25);
        cone(far + 20, middle + 0.05 * side, 165, 94, 56, 38, 21);
    }

    private void morytania() {
        double middle = sector(Group.MORYTANIA);
        int slot = ring.indexOf(Group.MORYTANIA);
        boolean coolBefore = cool(ring.get((slot + SECTORS - 1) % SECTORS));
        boolean coolAfter = cool(ring.get((slot + 1) % SECTORS));
        // The dark forest lies on the cooler side.
        int side = coolBefore == coolAfter ? sign() : coolAfter ? 1 : -1;
        double radius = range(1140, 1280);
        land(radius, middle, 550, 740);
        anchor(GielinorBiome.MORYTANIA_FOREST, radius, middle + 0.24 * side, 450, 400, 0.05, 0.4, 0.03, 0.05);
        anchor(GielinorBiome.MORYTANIA_SWAMP, radius, middle - 0.24 * side, 450, 440, 0.8, 0.1, 0.02, 0.16);
        // The Salve, the border to Misthalin.
        double border = radius - 430;
        river(border, middle - 0.48, border - 40, middle);
        river(border - 40, middle, border, middle + 0.48);
    }

    private void desert() {
        double middle = sector(Group.DESERT);
        double radius = range(1200, 1360);
        land(radius, middle, 620, 680);
        anchor(GielinorBiome.KHARIDIAN_DESERT, radius + 40, middle, 600, 660, 0.3, 0.4, 0.04, 0.25);
        // The Elid.
        river(radius - 440, middle + 0.06, radius, middle - 0.04);
        river(radius, middle - 0.04, radius + 620, middle + 0.05);
    }

    private void woodlands() {
        double middle = sector(Group.WOODLANDS);
        int side = sign();
        double kandarin = range(1100, 1260);
        double tirannwn = range(1420, 1540);
        land(kandarin, middle - 0.14 * side, 500, 600);
        land(tirannwn, middle + 0.26 * side, 460, 480);
        anchor(GielinorBiome.KANDARIN_WOODLANDS, kandarin, middle - 0.16 * side, 480, 560, 0, 0.5, 0.03, 0);
        anchor(GielinorBiome.TIRANNWN_FOREST, tirannwn + 30, middle + 0.26 * side, 480, 480, -0.25, 0.4, 0.03, 0);
    }

    /** Each in the middle of its own gap between two sectors. Returns Karamja's volcano. */
    private Cone islands(int fremennik) {
        int desert = ring.indexOf(Group.DESERT);
        // Karamja is off the desert's coast, on the side that is not the Wilderness.
        int karamja = random.nextBoolean() ? desert : desert - 1;
        if (ring.get(karamja == desert ? desert + 1 : desert - 1) == Group.WILDERNESS) {
            karamja = karamja == desert ? desert - 1 : desert;
        }
        // Gaps 1 to 3 do not touch the cold sector.
        List<Integer> warm = new ArrayList<>(List.of(1, 2, 3));
        warm.remove(Integer.valueOf(karamja));
        int varlamore = warm.get(random.nextInt(warm.size()));
        List<Integer> free = new ArrayList<>(List.of(0, 1, 2, 3, 4));
        free.removeAll(List.of(karamja, varlamore, fremennik));
        int fossil = free.get(random.nextInt(free.size()));

        island(ISLANDS, gap(varlamore), 390, 520);
        anchor(GielinorBiome.VARLAMORE_SAVANNAH, ISLANDS, gap(varlamore), 500, 620, 0.1, 0.5, 0.04, 0.08);
        island(ISLANDS, gap(fossil), 370, 370);
        anchor(GielinorBiome.FOSSIL_MUSHROOM_FOREST, ISLANDS, gap(fossil), 440, 440, 0.35, 0.3, 0.01, 0.05);
        lum(gap(karamja));
        island(ISLANDS, gap(karamja), 410, 480);
        anchor(GielinorBiome.KARAMJA_JUNGLE, ISLANDS, gap(karamja), 540, 580, 0, 0.4, 0.02, 0.12);
        Cone volcano = new Cone(ISLANDS * StrictMath.cos(gap(karamja)) + range(-30, 30),
                ISLANDS * StrictMath.sin(gap(karamja)) + range(-30, 30), 270, 74, 109, 62, 28);
        cones.add(volcano);
        return volcano;
    }

    /** The Lum runs past the origin, through the gap at {@code angle}, to the sea between the mainland and Karamja. */
    private void lum(double angle) {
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

    private static boolean cool(Group group) {
        return group == Group.COLD || group == Group.WILDERNESS;
    }

    /** The side of a group on which another one is not, or any if the two are not neighbours. */
    private int awayFrom(Group group, Group other) {
        int slot = ring.indexOf(group);
        if (ring.get((slot + 1) % SECTORS) == other) {
            return -1;
        }
        return ring.get((slot + SECTORS - 1) % SECTORS) == other ? 1 : sign();
    }

    private double sector(Group group) {
        return sectors[ring.indexOf(group)];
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
