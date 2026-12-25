package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorLayout.Anchor;
import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import io.github.ike2117.wildycraft.world.GielinorSites.Site;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Arranges the regions, differently for each seed. There are ten groups of regions that belong together, and
 * {@link GielinorSites} for them around Misthalin and farther out. Any group may get any site, but a cold and a hot one
 * never get two that meet. {@link GielinorProof} looks at the result, and if it finds a flaw the next arrangement is tried.
 */
final class GielinorPlanner {
    /** One in a few arrangements will do, so this many fail for no seed that anyone will ever see. */
    private static final int MAX_PLANS = 400;
    private static final int MAX_ORDERS = 400;
    /** An arrangement that will do, for the seed that none is found for. */
    private static final long PROVEN = 1;
    /** How much farther than its regions a site's land reaches, so that neighbours share a border and not a strait. */
    private static final double GROUND = 1.2;
    private static final double BRIDGE = 330;
    /** Karamja and Fossil Island are no narrower than this when they are islands. */
    private static final double ISLAND = 430;
    /** Around where the lands beyond the map come closest to it, in how many directions, and in how many at the least. */
    private static final double WILDS = 3150;
    private static final int WILD_SIDES = 7;
    private static final int MIN_WILDS = 3;
    /** Where the Fremennik Isles may lie around their mainland. */
    private static final int SHORES = 48;
    private static final int SHORES_AROUND = 16;
    private static final int LUM_STEP = 50;
    private static final int LUM_STEPS = 40;

    enum Climate { COLD, TEMPERATE, HOT }

    /** Regions that belong together. */
    enum Group {
        TROLL_COUNTRY(Climate.COLD, GielinorBiome.TROLL_COUNTRY, -0.75, 0.15, 0.1, 0.1),
        FREMENNIK(Climate.COLD, GielinorBiome.FREMENNIK_ICELANDS, -0.3, 0.4, 0.02, 0),
        WILDERNESS(Climate.TEMPERATE, GielinorBiome.WILDERNESS, 0.15, 0.5, 0.04, 0.22),
        MORYTANIA(Climate.TEMPERATE, GielinorBiome.MORYTANIA_SWAMP, 0.8, 0.1, 0.02, 0.16),
        KANDARIN(Climate.TEMPERATE, GielinorBiome.KANDARIN_WOODLANDS, 0, 0.5, 0.03, 0),
        TIRANNWN(Climate.TEMPERATE, GielinorBiome.TIRANNWN_FOREST, -0.25, 0.4, 0.03, 0),
        FOSSIL(Climate.TEMPERATE, GielinorBiome.FOSSIL_MUSHROOM_FOREST, 0.35, 0.3, 0.01, 0.05),
        DESERT(Climate.HOT, GielinorBiome.KHARIDIAN_DESERT, 0.3, 0.4, 0.04, 0.25),
        KARAMJA(Climate.HOT, GielinorBiome.KARAMJA_JUNGLE, 0, 0.4, 0.02, 0.12),
        VARLAMORE(Climate.HOT, GielinorBiome.VARLAMORE_SAVANNAH, 0.1, 0.5, 0.04, 0.08);

        final Climate climate;
        private final GielinorBiome biome;
        private final double erosion;
        private final double variety;
        private final double uplift;
        private final double dryness;

        Group(Climate climate, GielinorBiome biome, double erosion, double variety, double uplift, double dryness) {
            this.climate = climate;
            this.biome = biome;
            this.erosion = erosion;
            this.variety = variety;
            this.uplift = uplift;
            this.dryness = dryness;
        }

        boolean clashes(Group other) {
            return climate == Climate.COLD && other.climate == Climate.HOT || climate == Climate.HOT && other.climate == Climate.COLD;
        }

        /** Whether it is an island in RuneScape, too. */
        boolean overseas() {
            return this == KARAMJA || this == FOSSIL;
        }

        Anchor anchor(Oval oval) {
            return new Anchor(biome, oval, erosion, variety, uplift, dryness);
        }
    }

    private final Random random;
    private final long seed;
    private final GielinorSites sites;
    /** Which group has the site with the same number. */
    private final List<Group> groups;
    private final List<Land> lands = new ArrayList<>();
    private final List<Oval> seas = new ArrayList<>();
    private final List<Oval> wilds = new ArrayList<>();
    private final List<Anchor> anchors = new ArrayList<>();
    private final List<Cone> cones = new ArrayList<>();
    private final List<Reach> rivers = new ArrayList<>();
    private @Nullable Cone volcano;

    private GielinorPlanner(long seed, Random random, GielinorSites sites, List<Group> groups) {
        this.seed = seed;
        this.random = random;
        this.sites = sites;
        this.groups = groups;
    }

    static GielinorLayout plan(long seed) {
        GielinorLayout layout = search(seed, seed);
        if (layout == null) {
            layout = search(seed, PROVEN);
        }
        if (layout == null) {
            throw new IllegalStateException("no arrangement of Gielinor will do, not even the proven one");
        }
        return layout;
    }

    private static @Nullable GielinorLayout search(long seed, long arrangement) {
        // Not a RandomSource, whose algorithms may change. This one's is part of the Java specification.
        Random random = new Random(arrangement);
        for (int i = 0; i < MAX_PLANS; i++) {
            GielinorLayout layout = attempt(seed, random);
            if (layout != null && GielinorProof.holds(layout)) {
                return layout;
            }
        }
        return null;
    }

    private static @Nullable GielinorLayout attempt(long seed, Random random) {
        GielinorSites sites = GielinorSites.scatter(random);
        if (sites.sites().size() < GielinorSites.SITES) {
            return null;
        }
        boolean[][] meet = GielinorProof.meetings(sites);
        List<Group> groups = new ArrayList<>(List.of(Group.values()));
        for (int i = 0; i < MAX_ORDERS; i++) {
            Collections.shuffle(groups, random);
            if (fits(groups, meet) && wanted(groups, sites, random)) {
                return new GielinorPlanner(seed, random, sites, groups).layout();
            }
        }
        return null;
    }

    /**
     * Temperate groups fit in most places, so without this they would nearly always be the ones beside Misthalin, and Fossil
     * Island would seldom be an island.
     */
    private static boolean wanted(List<Group> groups, GielinorSites sites, Random random) {
        boolean mild = true;
        boolean fossil = false;
        for (int i = 0; i < groups.size(); i++) {
            boolean near = sites.sites().get(i).near();
            mild &= !near || groups.get(i).climate == Climate.TEMPERATE;
            fossil |= near && groups.get(i) == Group.FOSSIL;
        }
        return !(mild || fossil) || random.nextInt(3) == 0;
    }

    private static boolean fits(List<Group> groups, boolean[][] meet) {
        for (int i = 1; i < groups.size(); i++) {
            for (int j = 0; j < i; j++) {
                if (meet[i][j] && groups.get(i).clashes(groups.get(j))) {
                    return false;
                }
            }
        }
        return true;
    }

    private @Nullable GielinorLayout layout() {
        seas.addAll(sites.seas());
        for (Oval oval : sites.home()) {
            lands.add(new Land(oval.scaled(GROUND), false));
            anchors.add(new Anchor(GielinorBiome.MISTHALIN_PLAINS, oval, 0.35, 0.4, 0.04, 0.16));
        }
        for (int i = 0; i < GielinorSites.SITES; i++) {
            Site site = sites.sites().get(i);
            if (isIsland(i)) {
                island(groups.get(i), site);
            } else {
                ground(i, site);
                details(groups.get(i), site);
            }
        }
        lum();
        wilds();
        if (volcano == null || wilds.size() < MIN_WILDS || !isles()) {
            return null;
        }
        return new GielinorLayout(seed, lands, seas, wilds, anchors, cones, volcano, rivers);
    }

    private boolean isIsland(int site) {
        return groups.get(site).overseas() && !sites.sites().get(site).near();
    }

    /** An island in a sea of its own, which is wider on the side away from Misthalin. */
    private void island(Group group, Site site) {
        Oval body = site.body();
        Oval shore = new Oval(body.x(), body.z(), body.cos(), body.sin(), Math.max(body.along(), ISLAND),
                Math.max(body.across(), ISLAND));
        lands.add(new Land(shore, true));
        double out = 1 + range(200, 350) / Math.sqrt(Mth.square(body.x()) + Mth.square(body.z()));
        seas.add(new Oval(body.x() * out, body.z() * out, body.cos(), body.sin(), shore.along() + 500, shore.across() + 500));
        details(group, new Site(List.of(shore.scaled(1.1)), false));
    }

    /** The land under a site, and a bridge to the closest other land if it lies behind that. */
    private void ground(int index, Site site) {
        for (Oval oval : site.ovals()) {
            lands.add(new Land(oval.scaled(GROUND), false));
        }
        if (site.near()) {
            return;
        }
        Oval body = site.body();
        Oval closest = null;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < index; i++) {
            Oval other = sites.sites().get(i).body();
            double gap = GielinorSites.gap(body, other);
            if (!isIsland(i) && gap < least) {
                least = gap;
                closest = other;
            }
        }
        if (closest != null) {
            double dx = closest.x() - body.x();
            double dz = closest.z() - body.z();
            double length = Math.sqrt(dx * dx + dz * dz);
            lands.add(new Land(new Oval(body.x() + dx / 2, body.z() + dz / 2, dx / length, dz / length, length / 2, BRIDGE), false));
        }
    }

    /** Fills a site with a group's regions. */
    private void details(Group group, Site site) {
        for (Oval oval : site.ovals()) {
            anchors.add(group.anchor(oval));
        }
        switch (group) {
            case TROLL_COUNTRY -> whiteWolfMountain(site);
            case WILDERNESS -> volcanoes(site);
            case MORYTANIA -> morytania(site);
            case DESERT -> elid(site);
            case KARAMJA -> mountKaramja(site);
            default -> {
                // One region without landmarks.
            }
        }
    }

    /** A spur into Misthalin. */
    private void whiteWolfMountain(Site site) {
        if (site.near()) {
            double angle = direction(site.body()) + range(-0.15, 0.15);
            double border = Math.max(border(site, angle) - 40, 690);
            anchors.add(new Anchor(GielinorBiome.TROLL_COUNTRY, GielinorSites.oval(border, angle, angle, 230, 150), -0.6, 0.15,
                    0.12, 0.1));
        }
    }

    /** Two volcanoes, in the half that is farther from the snow. */
    private void volcanoes(Site site) {
        Oval body = site.body();
        double cos = body.cos();
        double sin = body.sin();
        if (warmth(body.x() + 500 * cos, body.z() + 500 * sin) < warmth(body.x() - 500 * cos, body.z() - 500 * sin)) {
            cos = -cos;
            sin = -sin;
        }
        double along = 0.42 * body.along();
        double x = body.x() + along * cos;
        double z = body.z() + along * sin;
        anchors.add(new Anchor(GielinorBiome.WILDERNESS_VOLCANIC, new Oval(x, z, cos, sin, 0.62 * body.along(),
                0.9 * body.across()), -0.45, 0.3, 0.06, 0.2));
        double apart = range(190, 215);
        double turn = range(-60, 60);
        cones.add(new Cone(x - apart * sin + turn * cos, z + apart * cos + turn * sin, 195, 96, 74, 46, 33));
        cones.add(new Cone(x + apart * sin - turn * cos, z - apart * cos - turn * sin, 165, 94, 56, 38, 29));
    }

    /** How far the closest cold site is. */
    private double warmth(double x, double z) {
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < GielinorSites.SITES; i++) {
            if (groups.get(i).climate == Climate.COLD) {
                nearest = Math.min(nearest, sites.sites().get(i).distanceTo(x, z));
            }
        }
        return nearest;
    }

    /** A dark forest in half of the swamp, and the Salve, the border to Misthalin. */
    private void morytania(Site site) {
        Oval body = site.body();
        int side = random.nextBoolean() ? 1 : -1;
        double shift = 0.5 * side * body.across();
        anchors.add(new Anchor(GielinorBiome.MORYTANIA_FOREST, new Oval(body.x() - shift * body.sin(), body.z() + shift * body.cos(),
                body.cos(), body.sin(), body.along(), 0.62 * body.across()), 0.05, 0.4, 0.03, 0.05));
        if (site.near()) {
            double middle = direction(body);
            double[] angles = {middle - 0.45, middle - 0.15, middle + 0.15, middle + 0.45};
            for (int i = 1; i < angles.length; i++) {
                rivers.add(reach(border(site, angles[i - 1]), angles[i - 1], border(site, angles[i]), angles[i]));
            }
        }
    }

    /** The river Elid, from one end of the desert to the other. */
    private void elid(Site site) {
        Oval body = site.body();
        double side = range(40, 90);
        double half = 0.95 * body.along();
        double bendX = body.x() - side * body.sin();
        double bendZ = body.z() + side * body.cos();
        rivers.add(new Reach(body.x() - half * body.cos(), body.z() - half * body.sin(), bendX, bendZ));
        rivers.add(new Reach(bendX, bendZ, body.x() + half * body.cos(), body.z() + half * body.sin()));
    }

    /** In the middle, so that there is jungle on all sides. */
    private void mountKaramja(Site site) {
        Oval body = site.body();
        volcano = new Cone(body.x() + range(-30, 30), body.z() + range(-30, 30), 270, 74, 109, 62, 36);
        cones.add(volcano);
    }

    /** The Fremennik Isles, two islets off the coast. False if there is no water for them. */
    private boolean isles() {
        Site site = sites.sites().get(groups.indexOf(Group.FREMENNIK));
        Oval body = site.body();
        double from = range(0, 2 * Math.PI);
        int found = 0;
        for (int i = 0; i < SHORES && found < 2; i++) {
            double angle = from + i * 2 * Math.PI / SHORES_AROUND;
            // Each time around a little farther out.
            double distance = body.reach(angle) * GROUND + range(330, 430) + 200 * (i / SHORES_AROUND);
            double x = body.x() + distance * StrictMath.cos(angle);
            double z = body.z() + distance * StrictMath.sin(angle);
            if (offshore(x, z) && x * x + z * z < Mth.square(2700)) {
                Oval isle = new Oval(x, z, StrictMath.cos(angle), StrictMath.sin(angle), range(120, 170), range(130, 180));
                lands.add(new Land(isle, true));
                anchors.add(Group.FREMENNIK.anchor(isle.scaled(1.7)));
                found++;
            }
        }
        return found == 2;
    }

    /** Whether an islet there has water around it. */
    private boolean offshore(double x, double z) {
        for (Land land : lands) {
            if (land.inland(x, z) > (land.island() ? -330 : -260)) {
                return false;
            }
        }
        return true;
    }

    /** The Lum runs past the origin to the sea. */
    private void lum() {
        double angle = sites.seaward();
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        double sea = LUM_STEP * LUM_STEPS;
        for (int i = LUM_STEPS; i > 0; i--) {
            double distance = i * LUM_STEP;
            boolean wet = seas.get(0).inside(distance * cos, distance * sin) > 110;
            sea = wet ? distance : sea;
        }
        double side = (random.nextBoolean() ? 1 : -1) * range(260, 330);
        // Distances along that direction, and to its side.
        double[][] course = {{-640, side * range(0.8, 1.3)}, {-150, side}, {0.4 * sea, side * range(0.9, 1.1)},
                {0.75 * sea, side * range(0.2, 0.7)}, {sea, 0}};
        for (int i = 1; i < course.length; i++) {
            double[] from = course[i - 1];
            double[] to = course[i];
            rivers.add(new Reach(from[0] * cos - from[1] * sin, from[0] * sin + from[1] * cos,
                    to[0] * cos - to[1] * sin, to[0] * sin + to[1] * cos));
        }
    }

    /** The mainland goes on beyond the map on most sides where there is no sea. */
    private void wilds() {
        double from = range(0, 2 * Math.PI);
        for (int i = 0; i < WILD_SIDES; i++) {
            double angle = from + (i + range(-0.3, 0.3)) * 2 * Math.PI / WILD_SIDES;
            Oval wild = GielinorSites.oval(WILDS + range(-150, 350), angle, angle + range(-0.7, 0.7), range(800, 1200), range(600, 900));
            boolean flooded = false;
            for (Oval sea : seas) {
                flooded |= sea.distanceTo(wild.x(), wild.z()) < 1.2;
            }
            if (!flooded && random.nextInt(4) > 0) {
                wilds.add(wild);
            }
        }
    }

    private static double direction(Oval oval) {
        return StrictMath.atan2(oval.z(), oval.x());
    }

    /** Where Misthalin ends and a site begins, in a direction from the origin. */
    private double border(Site site, double angle) {
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        for (int i = 1; i <= LUM_STEPS; i++) {
            double distance = i * LUM_STEP;
            if (site.distanceTo(distance * cos, distance * sin)
                    < GielinorSites.distance(sites.home(), distance * cos, distance * sin)) {
                return distance;
            }
        }
        return LUM_STEP * LUM_STEPS;
    }

    private double range(double from, double to) {
        return Mth.lerp(random.nextDouble(), from, to);
    }

    private static Reach reach(double from, double fromAngle, double to, double toAngle) {
        return new Reach(from * StrictMath.cos(fromAngle), from * StrictMath.sin(fromAngle),
                to * StrictMath.cos(toAngle), to * StrictMath.sin(toAngle));
    }
}
