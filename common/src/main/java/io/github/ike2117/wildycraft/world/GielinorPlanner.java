package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorFrontier.Post;
import io.github.ike2117.wildycraft.world.GielinorLayout.Anchor;
import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import io.github.ike2117.wildycraft.world.GielinorLayout.District;
import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import io.github.ike2117.wildycraft.world.GielinorLayout.River;
import io.github.ike2117.wildycraft.world.GielinorSites.Site;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Arranges the regions, differently for each seed. There are ten groups of regions that belong together, and
 * {@link GielinorSites} for them around Misthalin and farther out. Karamja and Fossil Island get the two that are islands. Any
 * other group may get any other site, but a cold and a hot one never get two that meet. {@link GielinorProof} looks at the plan and {@link GielinorSurvey} at the world that would come
 * of it, and if either finds a flaw the next arrangement is tried.
 */
final class GielinorPlanner {
    /** About one in twenty arrangements will do, so this many fail for no seed that anyone will ever see. */
    private static final int MAX_PLANS = 1500;
    private static final int MAX_ORDERS = 400;
    /** With the same sites, so many orders of the groups are drawn before others are tried. */
    private static final int MAX_DRAFTS = 6;
    /** Arrangements that nearly always do, for the seed that none is found for. Its borders may still spoil one of them. */
    private static final long[] PROVEN = {1, 2, 3, 4};
    /** How many lands border on Misthalin: one of these, each as likely as the others. */
    private static final int[] NEIGHBOURS = {2, 3, 3, 4, 4, 5};
    /** How much farther than its regions a site's land reaches, so that neighbours share a border and not a strait. */
    private static final double GROUND = 1.2;
    private static final double BRIDGE = 330;
    /** Around where the lands beyond the map come closest to it, in how many directions, and in how many at the least. */
    private static final double WILDS = 3150;
    private static final int WILD_SIDES = 7;
    private static final int MIN_WILDS = 3;
    /** Where the Fremennik Isles may lie around their mainland. */
    private static final int SHORES = 80;
    private static final int SHORES_AROUND = 16;
    /** How far beyond the coasts of the wild lands an islet has to be. */
    private static final double OFF_WILDS = -150;
    /** The Lum ends this far inside the sea, and no farther than so many steps from the origin. */
    private static final double MOUTH = 110;
    private static final int LUM_STEP = 50;
    private static final int LUM_STEPS = 60;
    /** So many posts of a traced border make one stretch of the Salve. */
    private static final int SALVE_POSTS = 2;
    /** Every so many posts, the river has a circle of ground of this radius, unless that would be too close to the sea. */
    private static final int SALVE_GROUND = 4;
    private static final double SALVE_BANKS = 260;
    private static final double SALVE_SHORE = 40;
    /** The Elid goes on to the sea if that is no farther than this from an end of the desert. */
    private static final int ELID_STEPS = 12;
    /**
     * White Wolf Mountain is no closer to the origin than this. If there is such a place, it is no closer to any water than
     * the second, and to a third land than the third, in radii. It lies the last on Misthalin's side of the border.
     */
    private static final double WHITE_WOLF = 630;
    private static final double WHITE_WOLF_SHORE = 170;
    private static final double WHITE_WOLF_APART = 0.2;
    private static final double SPUR = 40;
    /** From the middle of Karamja's volcano to the end of its jungle, at the least. */
    private static final double KARAMJA_JUNGLE = 380;

    /** Half the length and width of the Fremennik's mountains, in blocks. */
    private static final double PEAKS_ALONG = 350;
    private static final double PEAKS_ACROSS = 270;
    /** They may be at so many places along and across the middle of their land, up to this part of its radii from its middle. */
    private static final int PEAK_PLACES = 7;
    private static final double PEAK_SPREAD = 0.6;
    /** Where they have their full height: this far from the sea and from other lands. */
    private static final double PEAKS_INLAND = 260;
    private static final double PEAKS_LEAD = 0.25;

    private static final List<GielinorBiome> DISTRICTS =
            List.of(GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_VALLEY);

    enum Climate { COLD, TEMPERATE, HOT }

    /** Regions that belong together. */
    enum Group {
        TROLL_COUNTRY(Climate.COLD, GielinorBiome.TROLL_COUNTRY, -0.75, 0.15, 0.1, 0.1),
        FREMENNIK(Climate.COLD, GielinorBiome.FREMENNIK_ICELANDS, -0.3, 0.4, 0.02, 0),
        WILDERNESS(Climate.TEMPERATE, GielinorBiome.WILDERNESS, 0.15, 0.5, 0.04, 0.22),
        MORYTANIA(Climate.TEMPERATE, GielinorBiome.MORYTANIA_SWAMP, 0.8, 0.1, 0.02, 0.16),
        KANDARIN(Climate.TEMPERATE, GielinorBiome.KANDARIN_WOODLANDS, 0, 0.5, 0.03, 0),
        TIRANNWN(Climate.TEMPERATE, GielinorBiome.TIRANNWN_FOREST, -0.25, 0.4, 0.03, 0),
        FOSSIL(Climate.TEMPERATE, GielinorBiome.FOSSIL_MUSHROOM_FOREST, 0.75, 0.1, 0.02, 0.22),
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

        /** Whether it is an island, as in RuneScape. */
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
    /** Between Misthalin and the sites, by their numbers. */
    private final GielinorFrontier frontier;
    private final List<Land> lands = new ArrayList<>();
    private final List<Oval> seas = new ArrayList<>();
    private final List<Oval> wilds = new ArrayList<>();
    private final List<Anchor> anchors = new ArrayList<>();
    /** Whose the islands with a region of their own are, by their numbers. */
    private final Map<Integer, GielinorBiome> names = new HashMap<>();
    private final List<District> districts = new ArrayList<>();
    private final List<Cone> cones = new ArrayList<>();
    private final List<Reach> rivers = new ArrayList<>();
    private @Nullable Cone volcano;
    private @Nullable Oval whiteWolf;
    /** How many islands there are so far. */
    private int isles;

    private GielinorPlanner(long seed, Random random, GielinorSites sites, GielinorFrontier frontier, List<Group> groups) {
        this.seed = seed;
        this.random = random;
        this.sites = sites;
        this.frontier = frontier;
        this.groups = groups;
    }

    /** The map for a seed. {@code borders} is the noise that bends it, which has to be the world's own. */
    static GielinorAtlas plan(long seed, NormalNoise borders) {
        GielinorSurvey survey = new GielinorSurvey(borders);
        GielinorAtlas atlas = search(seed, seed, survey);
        for (int i = 0; i < PROVEN.length && atlas == null; i++) {
            atlas = search(seed, PROVEN[i], survey);
        }
        if (atlas == null) {
            throw new IllegalStateException("no arrangement of Gielinor will do for the map " + seed);
        }
        return atlas;
    }

    private static @Nullable GielinorAtlas search(long seed, long arrangement, GielinorSurvey survey) {
        // Not a RandomSource, whose algorithms may change. This one's is part of the Java specification.
        Random random = new Random(arrangement);
        // Chosen only once, as arrangements with few of them fail more often.
        int neighbours = NEIGHBOURS[random.nextInt(NEIGHBOURS.length)];
        for (int i = 0; i < MAX_PLANS; i++) {
            GielinorAtlas atlas = attempt(seed, random, neighbours, survey);
            if (atlas != null) {
                return atlas;
            }
        }
        return null;
    }

    private static @Nullable GielinorAtlas attempt(long seed, Random random, int neighbours, GielinorSurvey survey) {
        GielinorSites sites = GielinorSites.scatter(random, neighbours);
        if (sites.sites().size() < GielinorSites.SITES) {
            return null;
        }
        GielinorFrontier frontier = frontier(sites);
        if (!frontier.clear() || frontier.neighbours() != neighbours || frontier.borders(GielinorSites.MAINLAND)
                || frontier.borders(GielinorSites.MAINLAND + 1)) {
            return null;
        }
        boolean[][] meet = GielinorProof.meetings(sites);
        List<Group> groups = new ArrayList<>(Stream.of(Group.values()).filter(group -> !group.overseas()).toList());
        Stream.of(Group.values()).filter(Group::overseas).forEach(groups::add);
        int drafts = 0;
        for (int i = 0; i < MAX_ORDERS && drafts < MAX_DRAFTS; i++) {
            Collections.shuffle(groups.subList(0, GielinorSites.MAINLAND), random);
            Collections.shuffle(groups.subList(GielinorSites.MAINLAND, GielinorSites.SITES), random);
            if (fits(groups, meet) && wanted(groups, frontier, random)) {
                GielinorLayout layout = new GielinorPlanner(seed, random, sites, frontier, List.copyOf(groups)).layout();
                GielinorAtlas atlas = layout == null || !GielinorProof.holds(layout) ? null : survey.map(layout);
                if (atlas != null && survey.holds(atlas, neighbours(groups, frontier))) {
                    return atlas;
                }
                drafts++;
            }
        }
        return null;
    }

    /** The main biomes of the groups that border on Misthalin. */
    private static Set<GielinorBiome> neighbours(List<Group> groups, GielinorFrontier frontier) {
        Set<GielinorBiome> neighbours = EnumSet.noneOf(GielinorBiome.class);
        for (int i = 0; i < groups.size(); i++) {
            if (frontier.borders(i)) {
                neighbours.add(groups.get(i).biome);
            }
        }
        return neighbours;
    }

    private static GielinorFrontier frontier(GielinorSites sites) {
        List<Land> lands = new ArrayList<>();
        List<List<Oval>> others = new ArrayList<>();
        sites.home().forEach(oval -> lands.add(mainland(oval.scaled(GROUND))));
        for (Site site : sites.sites()) {
            site.ovals().forEach(oval -> lands.add(mainland(oval.scaled(GROUND))));
            others.add(site.ovals());
        }
        return new GielinorFrontier(sites.home(), others, lands, sites.seas());
    }

    private static Land mainland(Oval oval) {
        return new Land(oval, Land.MAINLAND);
    }

    /** Temperate groups fit in most places, so without this they would nearly always be the only ones beside Misthalin. */
    private static boolean wanted(List<Group> groups, GielinorFrontier frontier, Random random) {
        boolean mild = true;
        for (int i = 0; i < groups.size(); i++) {
            mild &= !frontier.borders(i) || groups.get(i).climate == Climate.TEMPERATE;
        }
        return !mild || random.nextInt(3) == 0;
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
            lands.add(mainland(oval.scaled(GROUND)));
            anchors.add(new Anchor(GielinorBiome.MISTHALIN_PLAINS, oval, 0.35, 0.4, 0.04, 0.16));
        }
        for (int i = 0; i < GielinorSites.SITES; i++) {
            Site site = sites.sites().get(i);
            if (isIsland(i)) {
                island(i, site);
            } else {
                ground(i, site);
                details(groups.get(i), site);
            }
        }
        wilds();
        if (volcano == null || wilds.size() < MIN_WILDS || !lum() || !whiteWolfMountain() || !isles() || !salve()) {
            return null;
        }
        return new GielinorLayout(seed, lands, seas, wilds, anchors, names, districts, cones, volcano, whiteWolf, fremennikPeaks(), rivers);
    }

    private boolean isIsland(int site) {
        return groups.get(site).overseas();
    }

    /** An island. Its sea is one of the sites' own. */
    private void island(int index, Site site) {
        isles++;
        names.put(isles, groups.get(index).biome);
        List<Oval> ovals = new ArrayList<>();
        for (Oval part : site.ovals()) {
            lands.add(new Land(part, isles));
            ovals.add(part.scaled(1.1));
        }
        details(groups.get(index), new Site(ovals));
    }

    /** The land under a site, and a bridge to the closest other land if it lies behind that. */
    private void ground(int index, Site site) {
        for (Oval oval : site.ovals()) {
            lands.add(mainland(oval.scaled(GROUND)));
        }
        if (frontier.borders(index)) {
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
            lands.add(mainland(new Oval(body.x() + dx / 2, body.z() + dz / 2, dx / length, dz / length, length / 2, BRIDGE)));
        }
    }

    /** Fills a site with a group's regions. */
    private void details(Group group, Site site) {
        for (Oval oval : site.ovals()) {
            anchors.add(group.anchor(oval));
        }
        switch (group) {
            case WILDERNESS -> volcanoes(site);
            case MORYTANIA -> morytania(site);
            case DESERT -> elid(site);
            case KARAMJA -> mountKaramja(site);
            case FOSSIL -> districts(site);
            default -> {
                // One region without landmarks.
            }
        }
    }

    /** A spur of Troll Country into Misthalin, where the two have a border. False if there is no room for it on that. */
    private boolean whiteWolfMountain() {
        int site = groups.indexOf(Group.TROLL_COUNTRY);
        if (!frontier.borders(site)) {
            return true;
        }
        List<Post> far = frontier.trace(site).stream().flatMap(List::stream)
                .filter(post -> post.distance() > WHITE_WOLF && sea(post.x(), post.z()) < -WHITE_WOLF_SHORE / 2).toList();
        List<Post> roomy = far.stream().filter(post -> isRoomy(site, post)).toList();
        List<Post> posts = roomy.isEmpty() ? far : roomy;
        if (posts.isEmpty()) {
            return false;
        }
        Post post = posts.get(random.nextInt(posts.size()));
        double turn = StrictMath.atan2(post.homeZ(), post.homeX()) + range(-0.15, 0.15);
        whiteWolf = new Oval(post.x() + SPUR * post.homeX(), post.z() + SPUR * post.homeZ(), StrictMath.cos(turn),
                StrictMath.sin(turn), 230, 150);
        anchors.add(new Anchor(GielinorBiome.TROLL_COUNTRY, whiteWolf, -0.6, 0.15, 0.12, 0.1));
        // Borders often run where the ground of both lands ends, and there may be little of it.
        lands.add(mainland(whiteWolf.scaled(GROUND)));
        return true;
    }

    private boolean isRoomy(int site, Post post) {
        double x = post.x();
        double z = post.z();
        if (sea(x, z) > -WHITE_WOLF_SHORE
                || rivers.stream().anyMatch(river -> river.distanceTo(x, z) < WHITE_WOLF_SHORE)
                || lands.stream().noneMatch(land -> !land.island() && land.inland(x, z) > WHITE_WOLF_SHORE)) {
            return false;
        }
        double border = sites.sites().get(site).distanceTo(x, z);
        for (int i = 0; i < GielinorSites.SITES; i++) {
            if (i != site && sites.sites().get(i).distanceTo(x, z) < border + WHITE_WOLF_APART) {
                return false;
            }
        }
        return true;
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
        cones.add(new Cone(x - apart * sin + turn * cos, z + apart * cos + turn * sin, 195, 96, 125, 46, 40));
        cones.add(new Cone(x + apart * sin - turn * cos, z - apart * cos - turn * sin, 165, 94, 95, 38, 36));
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

    /** A dark forest in half of the swamp. */
    private void morytania(Site site) {
        Oval body = site.body();
        int side = random.nextBoolean() ? 1 : -1;
        double shift = 0.5 * side * body.across();
        anchors.add(new Anchor(GielinorBiome.MORYTANIA_FOREST, new Oval(body.x() - shift * body.sin(), body.z() + shift * body.cos(),
                body.cos(), body.sin(), body.along(), 0.62 * body.across()), 0.05, 0.4, 0.03, 0.05));
    }

    /**
     * The Salve, all along the border between Morytania and Misthalin. Now that every region has its place, this also sees
     * whether the same groups border on Misthalin as when they got their sites. False if not.
     */
    private boolean salve() {
        List<Oval> home = new ArrayList<>();
        List<List<Oval>> others = new ArrayList<>();
        groups.forEach(group -> others.add(new ArrayList<>()));
        for (Anchor anchor : anchors) {
            int site = siteOf(anchor.biome());
            (site < 0 ? home : others.get(site)).add(anchor.oval());
        }
        GielinorFrontier last = new GielinorFrontier(home, others, lands, seas);
        if (!last.clear()) {
            return false;
        }
        for (int i = 0; i < others.size(); i++) {
            if (last.borders(i) != frontier.borders(i)) {
                return false;
            }
        }
        for (List<Post> line : last.trace(groups.indexOf(Group.MORYTANIA))) {
            for (int i = 0; i < line.size() - 1; i += SALVE_POSTS) {
                Post from = line.get(i);
                Post to = line.get(Math.min(i + SALVE_POSTS, line.size() - 1));
                rivers.add(new Reach(River.SALVE, from.x(), from.z(), to.x(), to.z()));
            }
            banks(last, line);
        }
        return true;
    }

    /** Ground under the Salve, which often runs where that of both lands ends. Without it the river would be a strait. */
    private void banks(GielinorFrontier last, List<Post> line) {
        List<Post> ashore = line.stream().filter(post -> last.dry(post.x(), post.z()) > SALVE_SHORE).toList();
        for (int i = 0; i < ashore.size(); i += SALVE_GROUND) {
            Post post = ashore.get(Math.min(i + SALVE_GROUND / 2, ashore.size() - 1));
            lands.add(mainland(new Oval(post.x(), post.z(), -post.homeZ(), post.homeX(), SALVE_BANKS, SALVE_BANKS)));
        }
    }

    /** The number of the site that a biome is on, or -1 for Misthalin. */
    private int siteOf(GielinorBiome biome) {
        GielinorBiome main = GielinorSurvey.whole(biome);
        for (int i = 0; i < groups.size(); i++) {
            if (groups.get(i).biome == main) {
                return i;
            }
        }
        return -1;
    }

    /** The river Elid, from one end of the desert to the other, and on to the sea if there is one behind either. */
    private void elid(Site site) {
        Oval body = site.body();
        double side = range(40, 90);
        double half = 0.95 * body.along();
        double bendX = body.x() - side * body.sin();
        double bendZ = body.z() + side * body.cos();
        double spring = half;
        double mouth = seaBehind(site, half, 1);
        if (mouth == half) {
            spring = seaBehind(site, half, -1);
        }
        rivers.add(new Reach(River.ELID, body.x() - spring * body.cos(), body.z() - spring * body.sin(), bendX, bendZ));
        rivers.add(new Reach(River.ELID, bendX, bendZ, body.x() + mouth * body.cos(), body.z() + mouth * body.sin()));
    }

    /** How far from its middle the sea is behind an end of a site, or {@code half} if it is not close or not behind that land. */
    private double seaBehind(Site site, double half, int way) {
        Oval body = site.body();
        for (int i = 0; i <= ELID_STEPS; i++) {
            double distance = half + i * LUM_STEP;
            double x = body.x() + way * distance * body.cos();
            double z = body.z() + way * distance * body.sin();
            if (sea(x, z) > MOUTH) {
                return distance;
            }
            if (sites.sites().stream().anyMatch(other -> other.distanceTo(x, z) < site.distanceTo(x, z))) {
                return half;
            }
        }
        return half;
    }

    /** Not in the very middle, but with jungle on all sides. */
    private void mountKaramja(Site site) {
        Oval body = site.body();
        double angle = range(0, 2 * Math.PI);
        double off = Math.max(30, range(0.3, 1) * (body.reach(angle) - KARAMJA_JUNGLE));
        volcano = new Cone(body.x() + off * StrictMath.cos(angle), body.z() + off * StrictMath.sin(angle), 270, 74, 175, 62, 46);
        cones.add(volcano);
    }

    /** Fossil Island's three parts lie around its middle, each about as large as the next. */
    private void districts(Site site) {
        Oval body = site.body();
        double from = range(0, 2 * Math.PI);
        for (int i = 0; i < DISTRICTS.size(); i++) {
            double angle = from + i * 2 * Math.PI / DISTRICTS.size();
            double off = 0.5 * body.reach(angle);
            districts.add(new District(DISTRICTS.get(i), body.x() + off * StrictMath.cos(angle), body.z() + off * StrictMath.sin(angle)));
        }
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
                isles++;
                lands.add(new Land(isle, isles));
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
        return wilds.stream().allMatch(wild -> wild.inside(x, z) < OFF_WILDS);
    }

    /** The Lum runs past the origin to the sea. False if that is too far away. */
    private boolean lum() {
        double angle = sites.seaward();
        double cos = StrictMath.cos(angle);
        double sin = StrictMath.sin(angle);
        double sea = 0;
        for (int i = 1; i <= LUM_STEPS && sea == 0; i++) {
            double distance = i * LUM_STEP;
            sea = sea(distance * cos, distance * sin) > MOUTH ? distance : 0;
        }
        if (sea == 0) {
            return false;
        }
        // Not on Morytania's side, where the Salve is.
        Oval swamp = sites.sites().get(groups.indexOf(Group.MORYTANIA)).body();
        double side = (swamp.z() * cos - swamp.x() * sin > 0 ? -1 : 1) * range(260, 330);
        // Distances along that direction, and to its side.
        double[][] course = {{-640, side * range(0.8, 1.3)}, {-150, side}, {0.4 * sea, side * range(0.9, 1.1)},
                {0.75 * sea, side * range(0.2, 0.7)}, {sea, 0}};
        for (int i = 1; i < course.length; i++) {
            double[] from = course[i - 1];
            double[] to = course[i];
            rivers.add(new Reach(River.LUM, from[0] * cos - from[1] * sin, from[0] * sin + from[1] * cos,
                    to[0] * cos - to[1] * sin, to[0] * sin + to[1] * cos));
        }
        return true;
    }

    /**
     * The high mountains of the Fremennik, where their land has the most room for them. Nothing here is random and they are no
     * {@link Anchor}, so all regions are where they would be without them.
     */
    private Oval fremennikPeaks() {
        Oval body = sites.sites().get(groups.indexOf(Group.FREMENNIK)).body();
        Oval best = body;
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < PEAK_PLACES * PEAK_PLACES; i++) {
            double along = body.along() * PEAK_SPREAD * (2.0 * (i / PEAK_PLACES) / (PEAK_PLACES - 1) - 1);
            double across = body.across() * PEAK_SPREAD * (2.0 * (i % PEAK_PLACES) / (PEAK_PLACES - 1) - 1);
            Oval place = new Oval(body.x() + along * body.cos() - across * body.sin(), body.z() + along * body.sin() + across * body.cos(),
                    body.cos(), body.sin(), PEAKS_ALONG, PEAKS_ACROSS);
            double room = room(place);
            if (room > most) {
                most = room;
                best = place;
            }
        }
        return best;
    }

    /** How much of an ellipse is well inside the Fremennik mainland. */
    private double room(Oval place) {
        double room = 0;
        for (int i = 0; i < PEAK_PLACES * PEAK_PLACES; i++) {
            double along = place.along() * (2.0 * (i / PEAK_PLACES) / (PEAK_PLACES - 1) - 1);
            double across = place.across() * (2.0 * (i % PEAK_PLACES) / (PEAK_PLACES - 1) - 1);
            double x = place.x() + along * place.cos() - across * place.sin();
            double z = place.z() + along * place.sin() + across * place.cos();
            double inland = Double.NEGATIVE_INFINITY;
            for (Land land : lands) {
                inland = Math.max(inland, land.island() ? Double.NEGATIVE_INFINITY : land.inland(x, z));
            }
            inland = Math.min(inland, -sea(x, z));
            if (place.squareTo(x, z) <= 1) {
                room += Mth.clamp(inland / PEAKS_INLAND, 0, 1) * Mth.clamp(lead(x, z) / PEAKS_LEAD, 0, 1);
            }
        }
        return room;
    }

    /** How much closer a position is to the Fremennik's regions than to any other, in their radii. */
    private double lead(double x, double z) {
        double own = Double.MAX_VALUE;
        double other = Double.MAX_VALUE;
        for (Anchor anchor : anchors) {
            double distance = anchor.distanceTo(x, z);
            if (anchor.biome() == GielinorBiome.FREMENNIK_ICELANDS) {
                own = Math.min(own, distance);
            } else {
                other = Math.min(other, distance);
            }
        }
        return other - own;
    }

    /** How far inside a sea a position is; negative outside. */
    private double sea(double x, double z) {
        double inside = Double.NEGATIVE_INFINITY;
        for (Oval sea : seas) {
            inside = Math.max(inside, sea.inside(x, z));
        }
        return inside;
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

    private double range(double from, double to) {
        return Mth.lerp(random.nextDouble(), from, to);
    }
}
