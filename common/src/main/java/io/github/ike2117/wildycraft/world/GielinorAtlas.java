package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.AtlasPlaces.Measure;
import io.github.ike2117.wildycraft.world.AtlasPlaces.Place;
import io.github.ike2117.wildycraft.world.GielinorLayout.Anchor;
import io.github.ike2117.wildycraft.world.GielinorLayout.Cone;
import io.github.ike2117.wildycraft.world.GielinorLayout.District;
import io.github.ike2117.wildycraft.world.GielinorLayout.Land;
import io.github.ike2117.wildycraft.world.GielinorLayout.Oval;
import io.github.ike2117.wildycraft.world.GielinorLayout.Reach;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

/**
 * One world's map of Gielinor around the origin. Terrain ({@link GielinorLandform}) and biomes
 * ({@link GielinorBiomeSource}) both read it, so a region's mountains, swamp or sea are always under the biome that
 * belongs there. Its {@link GielinorLayout} says where each region lies, and that depends on the world's seed.
 *
 * <p>North is -Z and east is +X. Positions are "warped" block positions: world positions shifted by a noise, which makes
 * every border ragged. Beyond the coasts the climate noise decides, but near them it leans towards the climate of the
 * closest region. So where the wild lands touch the mainland, they go on much as it ends.
 *
 * <p>World generation uses it from many threads, and it never changes, but for what each thread has measured lately. Two maps of the
 * same seed are equal.
 */
final class GielinorAtlas {
    /** Closer to the origin all land is on the map, whoever's it is. */
    private static final double INNER_LANDS = 1500;
    /** The map ends this far off its coasts, over a stretch in which its terrain fades into the noise's. */
    private static final double COASTAL_SEA = 70;
    private static final double BLEND = 120;
    /**
     * The noise's own land is pressed under the sea by this much continentalness in the map's seas and beside islands, and by
     * less and less farther away. So its coast follows the shape of its own hills, and never that of an island.
     */
    private static final double SINKING = 1.3;
    /** Higher land than this sinks like land of this height, so that none is too high for {@link #SINKING}. */
    private static final double HIGHLANDS = 0.75;
    /** How far that reaches from a sea and from an island, at the least, and how much farther in places. */
    private static final double SEA_REACH = 120;
    private static final double SEA_VARIETY = 450;
    private static final double BAY_REACH = 400;
    private static final double BAY_VARIETY = 1000;
    /** This close to an island nothing but the map's land rises from the sea. */
    private static final double BAY_FROM = 130;
    /** Half the width of the channel between an island and any other land, before the warp. */
    private static final double CHANNEL = 160;
    /** This far off the coasts the noise's continentalness counts alone. */
    private static final double RIM = 1900;
    private static final double DEEP_CONTINENTS = -0.6;
    /** How far off the coasts the closest region's climate is felt, and how gradually one region's gives way to the next. */
    private static final double CLIMATE_RIM = 5000;
    /** How much sooner than that it ends in places, or the climates between the two would lie in arcs around the map. */
    private static final double CLIMATE_VARIETY = 0.5;
    private static final double CLIMATE_SHARPNESS = 3;
    /** Land this far off the map still belongs to the closest region. */
    private static final double OWN_SHORE = 200;
    /** Volcanoes beyond the map begin farther off it, or one could stand against any other land where the regions end. */
    private static final double NO_VOLCANO = 500;

    /** How far one unit of the border noise moves a border. */
    private static final double WARP = 480;
    /** The warp fades in between these distances, so the origin is in Misthalin in every world. */
    private static final double WARP_FROM = 100;
    private static final double WARP_TO = 560;
    /**
     * The heights in the border noise at which it shifts Z, widens the seas and
     * ends its climate. It shifts X at 0.
     */
    private static final double WARP_Z_AT = 40_000;
    private static final double BAYS_AT = 80_000;
    private static final double CLIMATE_AT = 120_000;
    /** Closer to a volcano the warp weakens by this much, or it would pull the cone out of shape. */
    private static final double CALM = 0.9;
    /**
     * It has its full strength again this far from the foot of the cone. That is as far as the warp can shift anything, or
     * a place out there would be shifted onto the volcano, and the world would have a second one, or a shred of it.
     */
    private static final double CALM_REACH = 700;

    /** Over Fossil Island it weakens by this much, so that none of its parts is torn into pieces or squeezed thin. */
    private static final double ISLE_CALM = 0.55;

    /** The heartland's land is fixed up to the first distance and free from the second. */
    private static final double HEART = 96;
    private static final double HEART_EDGE = 460;
    private static final double HEART_EROSION = 0.36;
    /** Erosion on volcanoes. Elsewhere on its scale, the 3D noise fills craters and raises spires in many worlds. */
    private static final double CONE_EROSION = 0;
    /** The highest erosion before land breaks up. */
    private static final double UNBROKEN = 0.36;
    /** Weirdness there: gentle ground, far from the rivers at zero. */
    private static final double HEART_RIDGES = 0.3;
    /** Blocks from the shore for one unit of continentalness, out at sea and on land. */
    private static final double SEA_SLOPE = 650;
    private static final double LAND_SLOPE = 1000;
    /** How much of the noise's continentalness is added at the shore, and this far inland. */
    private static final double SHORE_BEND = 0.08;
    private static final double LAND_BEND = 0.14;
    private static final double INTERIOR = 260;
    /** Noise that is farther than this from zero, as it is in one place out of ten, bends the map's coasts no more than this. */
    private static final double BENDING = 0.6;
    /** How quickly the land changes from one region to the next. Higher is more abrupt. */
    private static final double REGION_SHARPNESS = 14;
    /** Half the width of an authored river valley. All of it is on the map, however far it is from the map's own land. */
    static final double RIVER_VALLEY = 150;
    /** The part of a valley's half width over which the banks rise from the river's bed. */
    private static final double RIVER_BANK = 0.3;
    /** The part of it that is as deep as the bed, or a river would be a thread between high banks and break off. */
    static final double RIVER_CHANNEL = 0.08;
    private static final double RIVER_BED = 56;
    /** In radii of a volcano's crater: there is no river closer to its middle than the first, nor any trace of it. */
    private static final double CRATER_WALL = 1.5;
    private static final double CRATER_FOOT = 2.5;
    /** Islands narrower than this from the middle to the shore are islets, which the noise's own hollows could drown. */
    private static final double ISLET = 200;
    /** So lower ground is raised towards this height, more and more from the shore to this many blocks inland. */
    private static final double ISLET_GROUND = 68;
    private static final double ISLET_SLOPE = 60;
    /** By how much the weirdness beside Tirannwn's rivers grows, and at which weirdness it has half of that. */
    private static final double NARROWS = 0.024;
    private static final double NARROWS_NEAR = 0.015;
    /** The narrowest range of weirdness over which {@link #crests} changes sign within the map. */
    private static final double MIN_CREST = 0.05;
    /** The bog's middle height: just above the water in some places and just below it in others. */
    private static final double BOG = 62.1;
    /** How much of its own hills and hollows the swamp loses. */
    private static final double BOG_FLATNESS = 0.88;
    /** How far from the sea dunes, cliffs and bog begin, in blocks. */
    private static final double SHORE_STRIP = 90;
    /** Heights in blocks. */
    private static final double DUNE = 9;
    private static final double DESERT_CLIFF = 15;
    private static final double SAVANNAH_CLIFF = 13;
    private static final double MOUND = 5;
    /** The values of their noise between which mounds rise from nothing to that height. */
    private static final double MOUND_FOOT = 0.035;
    private static final double MOUND_TOP = 0.115;
    /** Mounds begin this far from the sea. */
    private static final double MOUND_SHORE = 40;
    /** Troll Country goes up in steps of this height, from the first of these heights on and fully from the second. */
    private static final double TERRACE = 15;
    private static final double TERRACE_FOOT = 72;
    private static final double TERRACE_FULL = 82;
    /** How much of the steps' shape the land takes on. The rest is its own slope. */
    private static final double TERRACE_SHARE = 0.9;
    /** How much closer than any other land a cold land has to be for its full steps or peaks, in radii of its regions. */
    private static final double LEAD = 0.2;
    /** Troll Country above this height is stretched by this much of what is above it, and by less on the first of its slopes. */
    private static final double ALPINE_FOOT = 95;
    private static final double ALPINE_STRETCH = 0.7;
    private static final double ALPINE_EASE = 20;
    /** Above this height peaks grow less and less, by no more than so many blocks. The world's top would cut higher ones off. */
    private static final double SUMMIT = 270;
    private static final double SUMMIT_ROOM = 45;
    /**
     * The Fremennik lands are low at the coast. Farther than the first of these from it their erosion falls, and what is above the
     * last is stretched, both fully from the second on. Any less erosion than this would lift their rivers out of their beds.
     */
    private static final double FJELL_FROM = 90;
    private static final double FJELL_TO = 220;
    private static final double FJELL_EROSION = -0.36;
    private static final double FJELL_STRETCH = 0.6;
    private static final double FJELL_FOOT = 78;
    /** The same in the Fremennik's mountains, which go up without steps from the passes between them. Their rivers do run dry. */
    private static final double HORN_EROSION = -0.8;
    private static final double HORN_VARIETY = 0.18;
    private static final double HORN_STRETCH = 1.9;
    /** The larger this is, the more a slope steepens towards the top. */
    private static final double HORN_EASE = 60;
    /** Sharp edges of rock between two hollows, on what is higher than the first of these heights and fully from the second on. */
    private static final double ARETE = 44;
    private static final double ARETE_FROM = 105;
    private static final double ARETE_TO = 185;
    private static final double ARETE_WIDE = 1 / 105.0;
    /** About as much of an edge's height as it has on average, so that a mountain is as high with them as without. */
    private static final double ARETE_MEAN = 0.45;
    private static final SimplexNoise ARETES = new SimplexNoise(RandomSource.create(20_040_308));
    private static final double HORN_FOOT = 88;
    /** They reach their height so far inside the edge, in the radii of their land. */
    private static final double HORN_EDGE = 0.5;
    /** Beyond this many radii from its middle a region's {@link #share} is nothing. It fades out before that. */
    private static final double REACH = 1.7;
    private static final double FADING = 1.4;
    private static final double BLOCKS_PER_OFFSET = 128;
    private static final double LAVA_FROM_SEA = 110;
    /** An island's region reaches this far beyond its shores, unless another land is closer. */
    private static final double ISLE_SHORE = 130;
    /** The tar swamp's height, how much of its own hills and hollows it loses, and how deep its pools and runs are. */
    private static final double TAR = 62.9;
    private static final double TAR_FLATNESS = 0.93;
    private static final double TAR_DEPTH = 3.6;
    /** The land falls to the swamp over so many blocks around it, and its pools begin so many blocks inside it. */
    private static final double TAR_BANKS = 60;
    private static final double TAR_EDGE = 24;
    /** Runs follow the lines on which their noise is 0, up to the first of these, and pools fill its peaks from the last. */
    private static final double TAR_RUN = 0.035;
    private static final double TAR_RUN_BANK = 0.075;
    private static final double TAR_POOL_BANK = 0.5;
    private static final double TAR_POOL = 0.58;
    /** Where the slopes of Karamja's volcano are too high for the jungle, in blocks above its foot. */
    private static final double BARE_SLOPES = 54.6;
    /**
     * The same for the Wilderness's volcanoes, which may stand partly in another region. Low enough that the biome reaches
     * more than a chunk past the crater on all sides, as it is the one that fills the crater with lava.
     */
    private static final double ASH_SLOPES = 20.3;
    /** {@link #craterLava} outside craters. */
    static final int NO_LAVA = Integer.MIN_VALUE;

    /** Mounds begin where so much of a position is Fossil Island's. */
    private static final double MOUNDS_FROM = 0.5;

    /** How many layers of caches there may be around the terrain's functions. */
    private static final int MAX_WRAPPERS = 8;

    private final long seed;
    private final NormalNoise borders;
    private final Land[] lands;
    private final Land[] islands;
    private final Oval[] seas;
    private final Oval[] wilds;
    private final Anchor[] anchors;
    /** Whose the islands with a region of their own are, by the number of the island. */
    private final Map<Integer, GielinorBiome> isles;
    private final District[] districts;
    /** The main part of Fossil Island. */
    private final @Nullable Oval fossils;
    /** All land on those islands. */
    private final Land[] overseas;
    private final Cone[] cones;
    private final Reach[] rivers;
    private final Reach[] lum;
    private final Anchor[] deserts;
    private final Anchor[] nonDeserts;
    private final double landMinX;
    private final double landMaxX;
    private final double landMinZ;
    private final double landMaxZ;
    private final Cone volcano;
    private final @Nullable Oval whiteWolf;
    private final Oval peaks;
    private final Set<GielinorBiome> regions;
    private final LavaRivers lavaRivers;
    private final GielinorLayout layout;
    private final GielinorOases oases;
    /** Null on a map that nobody uses yet. */
    private final @Nullable LumbridgeSite lumbridge;
    /** Beyond these distances no warp can bring a position back to where the map, or its climate, counts. */
    private final double end;
    private final double climateEnd;
    /** World generation asks from several threads at once. */
    private final ThreadLocal<AtlasPlaces> places;

    GielinorAtlas(GielinorLayout layout, NormalNoise borders) {
        this(layout, borders, GielinorOases.NONE, null, null);
    }

    private GielinorAtlas(GielinorLayout layout, NormalNoise borders, GielinorOases oases,
                          @Nullable LumbridgeSite lumbridge, @Nullable LavaRivers plannedLava) {
        this.layout = layout;
        this.oases = oases;
        this.lumbridge = lumbridge;
        this.seed = layout.seed();
        this.borders = borders;
        this.lands = layout.lands().toArray(Land[]::new);
        this.islands = layout.lands().stream().filter(Land::island).toArray(Land[]::new);
        this.seas = layout.seas().toArray(Oval[]::new);
        this.wilds = layout.wilds().toArray(Oval[]::new);
        this.anchors = layout.anchors().toArray(Anchor[]::new);
        int known = anchors.length;
        this.places = ThreadLocal.withInitial(() -> new AtlasPlaces(known));
        this.isles = layout.isles();
        this.districts = layout.districts().toArray(District[]::new);
        this.fossils = layout.lands().stream().filter(land -> isles.get(land.isle()) == GielinorBiome.FOSSIL_MUSHROOM_FOREST)
                .map(Land::oval).findFirst().orElse(null);
        this.overseas = layout.lands().stream().filter(land -> isles.containsKey(land.isle())).toArray(Land[]::new);
        this.cones = layout.cones().toArray(Cone[]::new);
        this.rivers = layout.rivers().toArray(Reach[]::new);
        this.lum = layout.rivers().stream().filter(reach -> reach.river() == GielinorLayout.River.LUM).toArray(Reach[]::new);
        this.deserts = layout.anchors().stream().filter(a -> a.biome() == GielinorBiome.KHARIDIAN_DESERT && !isles.containsValue(a.biome())).toArray(Anchor[]::new);
        this.nonDeserts = layout.anchors().stream().filter(a -> a.biome() != GielinorBiome.KHARIDIAN_DESERT && !isles.containsValue(a.biome())).toArray(Anchor[]::new);
        double[] bounds = landBounds(this.lands);
        this.landMinX = bounds[0];
        this.landMaxX = bounds[1];
        this.landMinZ = bounds[2];
        this.landMaxZ = bounds[3];
        this.volcano = layout.volcano();
        this.whiteWolf = layout.whiteWolf();
        this.peaks = layout.peaks();
        this.regions = layout.anchors().stream().map(Anchor::biome).collect(Collectors.toUnmodifiableSet());
        this.end = farthest(RIM);
        this.climateEnd = farthest(CLIMATE_RIM);
        this.lavaRivers = plannedLava != null ? plannedLava : LavaRivers.plan(seed,
                layout.cones().stream().filter(cone -> !cone.equals(volcano)).toList(),
                new LavaRivers.Land() {
                    @Override
                    public boolean isWild(double wx, double wz) {
                        return mayHoldLava(wx, wz);
                    }

                    @Override
                    public double rise(double wx, double wz) {
                        return regional(wx, wz, Channel.UPLIFT, 0) * BLOCKS_PER_OFFSET;
                    }
                });
    }

    /** Axis-aligned box that holds every land ellipse, expanded by the farthest a warp can move a point. */
    private static double[] landBounds(Land[] lands) {
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (Land land : lands) {
            Oval oval = land.oval();
            double reach = Math.max(oval.along(), oval.across()) + WARP;
            minX = Math.min(minX, oval.x() - reach);
            maxX = Math.max(maxX, oval.x() + reach);
            minZ = Math.min(minZ, oval.z() - reach);
            maxZ = Math.max(maxZ, oval.z() + reach);
        }
        return new double[] {minX, maxX, minZ, maxZ};
    }

    /**
     * The same map with oases in its desert and the ground for Lumbridge Castle. Their places depend on all else, so they come last,
     * and only on a map that is used.
     */
    GielinorAtlas withPlaces() {
        return new GielinorAtlas(layout, borders, GielinorOases.plan(this), LumbridgeSites.plan(this), lavaRivers);
    }

    @Nullable LumbridgeSite lumbridge() {
        return lumbridge;
    }

    /** What the ground for Lumbridge Castle adds to the offset, which is nothing nearly everywhere. */
    double levelled(double x, double z, DensityFunction offset, DensityFunction.FunctionContext context) {
        return lumbridge == null || !lumbridge.reaches(x, z) ? 0 : lumbridge.level(borders, x, z, offset.compute(context));
    }

    /** How far the 3D noise may move the ground from its planned height there, in units of the offset. */
    double leeway(double x, double z, DensityFunction offset, DensityFunction.FunctionContext context) {
        return lumbridge == null || !lumbridge.reaches(x, z) ? LumbridgeSite.FREE : lumbridge.leeway(borders, x, z, offset.compute(context));
    }

    /** How many blocks a position in the world is from the middle of the Lum, as the map has it. */
    double toLum(double x, double z) {
        Place at = warped(x, z);
        return toLumWarped(at.wx(), at.wz());
    }

    private double toLumWarped(double wx, double wz) {
        double nearest = Double.MAX_VALUE;
        for (Reach reach : lum) {
            nearest = Math.min(nearest, reach.distanceTo(wx, wz));
        }
        return nearest;
    }

    /** Exact lower bound on {@link #toLum} from the triangle inequality, without evaluating border noise. */
    double toLumLowerBound(double x, double z) {
        return toLumWarped(x, z) - 1.415 * most(x, z);
    }

    /** Whether a position in the world is in Misthalin, away from the sea and from all rivers but the Lum. */
    boolean isMisthalin(double x, double z) {
        Place at = warped(x, z);
        double wx = at.wx();
        double wz = at.wz();
        return region(wx, wz) == GielinorBiome.MISTHALIN_PLAINS && parted(wx, wz) > SHORE_STRIP
                && (toRiver(wx, wz) > RIVER_VALLEY || toRiver(wx, wz) >= toLumWarped(wx, wz));
    }

    GielinorOases oases() {
        return oases;
    }

    /** Whether a position in the world is in the map's Kharidian Desert, away from the sea and the rivers. */
    boolean isDesert(double x, double z) {
        if (!mayBeDesert(x, z)) {
            return false;
        }
        Place at = warped(x, z);
        double wx = at.wx();
        double wz = at.wz();
        return region(wx, wz) == GielinorBiome.KHARIDIAN_DESERT && parted(wx, wz) > SHORE_STRIP && toRiver(wx, wz) > RIVER_VALLEY;
    }

    /** Exact fast-reject before evaluating border noise: false only when no possible warp can land in the desert. */
    private boolean mayBeDesert(double x, double z) {
        if (deserts.length == 0 || x < landMinX || x > landMaxX || z < landMinZ || z > landMaxZ) {
            return false;
        }
        double maxShift = 1.415 * WARP;
        double desertLow = Double.POSITIVE_INFINITY;
        for (Anchor anchor : deserts) {
            Oval oval = anchor.oval();
            double dist = Math.hypot(x - oval.x(), z - oval.z());
            desertLow = Math.min(desertLow, Math.max(0, dist - maxShift) / Math.max(oval.along(), oval.across()));
        }
        for (Anchor anchor : nonDeserts) {
            Oval oval = anchor.oval();
            double dist = Math.hypot(x - oval.x(), z - oval.z());
            if ((dist + maxShift) / oval.narrowest() < desertLow) {
                return false;
            }
        }
        return true;
    }

    /** Whether a position in the world is in an oasis. */
    boolean isOasis(double x, double z) {
        return oases.isIn(borders, x, z);
    }

    /** What the hollows around the oases add to the offset, which is mostly less than nothing. */
    double hollows(double x, double z, double offset) {
        return oases.shape(borders, x, z, (offset + 1) * BLOCKS_PER_OFFSET) / BLOCKS_PER_OFFSET;
    }

    /** Whether a position is in the Wilderness, and well away from its borders with water. */
    private boolean mayHoldLava(double wx, double wz) {
        GielinorBiome region = region(wx, wz);
        return (region == GielinorBiome.WILDERNESS || region == GielinorBiome.WILDERNESS_VOLCANIC)
                && parted(wx, wz) > LAVA_FROM_SEA && toRiver(wx, wz) > RIVER_VALLEY;
    }

    LavaRivers lavaRivers() {
        return lavaRivers;
    }

    private double farthest(double beyond) {
        double farthest = INNER_LANDS + beyond;
        for (Land land : lands) {
            farthest = Math.max(farthest, land.oval().farthest(COASTAL_SEA + beyond));
        }
        return farthest + WARP * Math.sqrt(2);
    }

    /**
     * The map for a world. The game gives terrain functions noises that are seeded for the world, but not the seed, so
     * the map gets its own seed from {@code seeds}, a noise that has no other use.
     *
     * <p>That seed is a hash of the text of {@link NormalNoise#parityConfigString}, so it depends on how the game and Java
     * format the numbers in it. Should a version of the game change that, every region of every world would move. The QA
     * suite knows the hashes of a few seeds and fails then; that version needs the old format rebuilt here.
     */
    static GielinorAtlasSource source(NormalNoise seeds, NormalNoise borders) {
        // How the game seeded the noise. Its values will not do: a mod that computes them faster and a little differently
        // would move every region of an existing world.
        StringBuilder state = new StringBuilder();
        seeds.parityConfigString(state);
        long seed = 0;
        for (int i = 0; i < state.length(); i++) {
            seed = seed * 31 + state.charAt(i);
        }
        return new GielinorAtlasSource(seed, borders);
    }

    /** The map that the terrain behind a sampler follows. It is the terrain's own, so the two cannot disagree. */
    static GielinorAtlas of(Climate.Sampler sampler) {
        GielinorAtlasSource source = behind(sampler);
        if (source == null) {
            throw new IllegalStateException(withoutMap(sampler));
        }
        return source.get();
    }

    /**
     * The map of a level, or null if it has another dimension's terrain. Fails if it has Gielinor's biomes without the map, as
     * features would leave out lava without a word otherwise.
     */
    static @Nullable GielinorAtlas find(ServerLevel level) {
        ServerChunkCache chunks = level.getChunkSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        if (chunks.getGenerator().getBiomeSource() instanceof GielinorBiomeSource) {
            return of(sampler);
        }
        return ofTerrain(sampler);
    }

    /** The map that the terrain behind a sampler follows, or null if it is another dimension's. */
    static @Nullable GielinorAtlas ofTerrain(Climate.Sampler sampler) {
        GielinorAtlasSource source = behind(sampler);
        return source == null ? null : source.get();
    }

    /** What to tell somebody whose level has Gielinor's biomes but not its map, or null if all is well. Does not draw the map yet. */
    static @Nullable String problem(ServerLevel level) {
        ServerChunkCache chunks = level.getChunkSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        boolean lost = chunks.getGenerator().getBiomeSource() instanceof GielinorBiomeSource && behind(sampler) == null;
        return lost ? withoutMap(sampler) : null;
    }

    private static String withoutMap(Climate.Sampler sampler) {
        return "Gielinor's biomes cannot find their map, so no chunk with them can generate. None of the terrain's functions for"
                + " continents, erosion and ridges leads to a wildycraft:landform any more. Another mod or a data pack has replaced them with "
                + sampler.continentalness().getClass().getName() + ", " + sampler.erosion().getClass().getName() + " and "
                + sampler.weirdness().getClass().getName();
    }

    private static @Nullable GielinorAtlasSource behind(Climate.Sampler sampler) {
        GielinorAtlasSource source = unwrapped(sampler.continentalness());
        return source == null ? AtlasInquiry.ask(sampler) : source;
    }

    /** The quick way, for the functions as the game itself wraps them. */
    private static @Nullable GielinorAtlasSource unwrapped(DensityFunction function) {
        DensityFunction inner = function;
        for (int i = 0; i < MAX_WRAPPERS; i++) {
            if (inner instanceof GielinorLandform landform) {
                return landform.source();
            }
            if (inner instanceof DensityFunctions.MarkerOrMarked marked) {
                inner = marked.wrapped();
            } else if (inner instanceof DensityFunctions.HolderHolder holder) {
                inner = holder.function().value();
            } else if (inner instanceof PointMemo memo) {
                inner = memo.function();
            } else {
                return null;
            }
        }
        return null;
    }

    long seed() {
        return seed;
    }

    List<Land> islands() {
        return List.of(islands);
    }

    List<Reach> rivers() {
        return List.of(rivers);
    }

    /** The biomes that have a region on the map. */
    Set<GielinorBiome> regions() {
        return regions;
    }

    @Nullable Oval whiteWolf() {
        return whiteWolf;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GielinorAtlas atlas && atlas.seed == seed;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(seed);
    }

    double warpX(double x, double z) {
        return warped(x, z).wx();
    }

    double warpZ(double x, double z) {
        return warped(x, z).wz();
    }

    private Place warped(double x, double z) {
        AtlasPlaces here = places.get();
        Place place = here.find(x, z);
        if (place != null) {
            return place;
        }
        double most = most(x, z);
        return most <= 0 ? here.put(x, z, x, z)
                : here.put(x, z, x + most * bendX(borders, x, z), z + most * bendZ(borders, x, z));
    }

    /** What this thread knows of a position. Whoever adds to it may only look at the same position meanwhile. */
    private Place at(double wx, double wz) {
        return places.get().at(wx, wz);
    }

    /** The warp at a position, from -1 to 1. It is the same for every map with the same borders. */
    static double bendX(NormalNoise borders, double x, double z) {
        return Mth.clamp(borders.getValue(x, 0, z), -1, 1);
    }

    static double bendZ(NormalNoise borders, double x, double z) {
        return Mth.clamp(borders.getValue(x, WARP_Z_AT, z), -1, 1);
    }

    /** How many blocks the warp shifts a position at the most, along each axis. */
    double most(double x, double z) {
        double strength = smoothstep(WARP_FROM, WARP_TO, Math.sqrt(x * x + z * z));
        if (strength <= 0) {
            return 0;
        }
        for (Cone cone : cones) {
            double off = smoothstep(cone.radius(), cone.radius() + CALM_REACH, cone.distanceTo(x, z));
            strength *= 1 - CALM * (1 - off);
        }
        if (fossils != null) {
            strength *= 1 - ISLE_CALM * (1 - smoothstep(0, CALM_REACH, -fossils.inside(x, z)));
        }
        return WARP * strength;
    }

    /** Whether a position is so far out that no warp can bring it back to where the map counts. */
    boolean offTheMap(double x, double z) {
        return x * x + z * z > end * end;
    }

    /** How far past the end of the map a position is; negative on the map. */
    private double beyond(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.BEYOND)) {
            at.set(Measure.BEYOND, measureBeyond(wx, wz));
        }
        return at.get(Measure.BEYOND);
    }

    private double measureBeyond(double wx, double wz) {
        double beyond = Math.min(Math.sqrt(wx * wx + wz * wz) - INNER_LANDS, -inland(wx, wz) - COASTAL_SEA);
        // A river goes on through whatever lies between the map's land and the sea.
        return beyond <= 0 ? beyond : Math.min(beyond, toRiver(wx, wz) - RIVER_VALLEY);
    }

    /** 1 where the map decides, 0 where the noise does. */
    private double authority(double wx, double wz) {
        return 1 - smoothstep(0, BLEND, beyond(wx, wz));
    }

    /** Whose land a position is. */
    GielinorBiome land(double x, double z, double temperature, double humidity, double erosion) {
        if (x * x + z * z > climateEnd * climateEnd) {
            return GielinorClimate.land(temperature, humidity, erosion);
        }
        double wx = warpX(x, z);
        double wz = warpZ(x, z);
        double beyond = beyond(wx, wz);
        if (beyond < OWN_SHORE) {
            return region(wx, wz);
        }
        double sooner = 1 + CLIMATE_VARIETY * smoothstep(-0.6, 0.6, borders.getValue(x, CLIMATE_AT, z));
        double felt = 1 - smoothstep(BLEND, CLIMATE_RIM, beyond * sooner);
        if (felt <= 0) {
            return GielinorClimate.land(temperature, humidity, erosion);
        }
        Place at = distances(wx, wz);
        double[] distances = at.distances();
        double nearest = at.get(Measure.NEAREST);
        double warmth = 0;
        double wetness = 0;
        double weights = 0;
        for (int i = 0; i < anchors.length; i++) {
            Anchor anchor = anchors[i];
            double weight = Math.exp(CLIMATE_SHARPNESS * (nearest - distances[i]));
            weights += weight;
            warmth += weight * GielinorClimate.warmth(anchor.biome());
            wetness += weight * GielinorClimate.wetness(anchor.biome());
        }
        GielinorBiome land = GielinorClimate.land(Mth.lerp(felt, temperature, warmth / weights),
                Mth.lerp(felt, humidity, wetness / weights), erosion);
        return beyond < NO_VOLCANO && land == GielinorBiome.WILDERNESS_VOLCANIC ? GielinorBiome.WILDERNESS : land;
    }

    /** 1 around the origin, 0 outside the heartland. */
    static double heart(double x, double z) {
        return 1 - smoothstep(HEART, HEART_EDGE, Math.sqrt(x * x + z * z));
    }

    /** Continentalness: below -0.19 is sea, -0.19 to -0.11 is coast. */
    double continents(double x, double z, double wx, double wz, double noise) {
        double offshore = -inland(wx, wz);
        if (offshore >= RIM) {
            return noise;
        }
        double mapped = Mth.lerp(heart(x, z), mappedContinents(wx, wz, noise), 0.2);
        // The noise's land may join the mainland, but neither fill a sea nor join an island.
        double wide = smoothstep(-0.5, 0.5, borders.getValue(x, BAYS_AT, z));
        double sea = 1 - smoothstep(0, SEA_REACH + SEA_VARIETY * wide, -inside(seas, wx, wz));
        double bay = 1 - smoothstep(BAY_FROM, BAY_REACH + BAY_VARIETY * wide, -inland(islands, wx, wz));
        double own = Math.max(Math.min(noise, HIGHLANDS), rise(inside(wilds, wx, wz), noise));
        double wild = Math.max(own - SINKING * Math.max(sea, bay), DEEP_CONTINENTS);
        return Mth.lerp(smoothstep(RIM - BLEND, RIM, offshore), Math.max(mapped, wild), noise);
    }

    /**
     * Whether a position is land, or a river or lake on it, and never the sea, whatever the noise is there. This does not
     * ask for the noise, as other mods and data packs may change it, and that must not move a region.
     */
    boolean isInland(double x, double z, double wx, double wz) {
        double low = Mth.lerp(heart(x, z), mappedContinents(wx, wz, -BENDING), 0.2);
        return !GielinorClimate.isOffshore(low);
    }

    /** Whether a position on the map may be land, if the noise is high there. */
    boolean isShoal(double x, double z, double wx, double wz) {
        return heart(x, z) > 0 || !GielinorClimate.isOffshore(mappedContinents(wx, wz, BENDING));
    }

    /** Whether a position is offshore, whatever the noise is there. */
    boolean isSea(double x, double z, double wx, double wz) {
        return GielinorClimate.isOffshore(continents(x, z, wx, wz, HIGHLANDS));
    }

    /** How far inside the ellipses a position is; negative outside. */
    private static double inside(Oval[] ovals, double wx, double wz) {
        double inside = Double.NEGATIVE_INFINITY;
        for (Oval oval : ovals) {
            inside = Math.max(inside, oval.inside(wx, wz));
        }
        return inside;
    }

    /** The noise bends the coasts only so little that no strait closes, and no border that was planned on land is at sea. */
    private double mappedContinents(double wx, double wz, double noise) {
        return rise(parted(wx, wz), Mth.clamp(noise, -BENDING, BENDING));
    }

    /** The continentalness of land that is so many blocks from the shore; negative at sea. */
    private static double rise(double inland, double noise) {
        double rise = inland / (inland < 0 ? SEA_SLOPE : LAND_SLOPE);
        double bend = Mth.lerp(smoothstep(0, INTERIOR, inland), SHORE_BEND, LAND_BEND);
        return Mth.clamp(-0.15 + rise, -0.75, 0.42) + bend * noise;
    }

    private double inland(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.INLAND)) {
            at.set(Measure.INLAND, inland(lands, wx, wz));
        }
        return at.get(Measure.INLAND);
    }

    /**
     * The same, but without the seas, and with a channel around every island, wherever two lands come too
     * close to each other.
     */
    private double parted(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.PARTED)) {
            at.set(Measure.PARTED, measureParted(wx, wz));
        }
        return at.get(Measure.PARTED);
    }

    private double measureParted(double wx, double wz) {
        double mainland = Double.NEGATIVE_INFINITY;
        double nearest = Double.NEGATIVE_INFINITY;
        double second = Double.NEGATIVE_INFINITY;
        int isle = Land.MAINLAND;
        for (Land land : lands) {
            double inland = land.inland(wx, wz);
            if (!land.island()) {
                mainland = Math.max(mainland, inland);
            } else if (inland > nearest) {
                second = land.isle() == isle ? second : nearest;
                nearest = inland;
                isle = land.isle();
            } else if (land.isle() != isle) {
                second = Math.max(second, inland);
            }
        }
        mainland = Math.min(mainland, -inside(seas, wx, wz));
        // The channel is where a position is about as close to an island as to the land on the other side.
        double other = Math.max(second, Math.min(mainland, nearest));
        double most = Math.max(mainland, nearest);
        return Math.min(most, most - other - CHANNEL);
    }

    private static double inland(Land[] lands, double wx, double wz) {
        double inland = Double.NEGATIVE_INFINITY;
        for (Land land : lands) {
            inland = Math.max(inland, land.inland(wx, wz));
        }
        return inland;
    }

    double erosion(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        // Well inside the bog, which is levelled anyway, and on Fossil Island, which only has sea around it, the ground may be
        // flatter than the broken land is.
        double bog = smoothstep(0.6, 0.9, Math.max(share(GielinorBiome.MORYTANIA_SWAMP, wx, wz),
                share(GielinorBiome.FOSSIL_MUSHROOM_FOREST, wx, wz)));
        double mapped = unshattered(Math.min(regional(wx, wz, Channel.EROSION, noise), Mth.lerp(bog, UNBROKEN, 1)));
        double fjell = fjell(wx, wz);
        if (fjell > 0) {
            double alpine = Mth.lerp(horns(wx, wz), FJELL_EROSION, HORN_EROSION + HORN_VARIETY * noise);
            mapped = Mth.lerp(fjell, mapped, Math.min(mapped, alpine));
        }
        for (Cone cone : cones) {
            mapped = Mth.lerp(1 - smoothstep(cone.craterRadius(), cone.radius(), cone.distanceTo(wx, wz)), mapped, CONE_EROSION);
        }
        return Mth.lerp(heart(x, z), Mth.lerp(authority, noise, mapped), HEART_EROSION);
    }

    /**
     * Vanilla breaks up the land where erosion is between about 0.4 and 0.6, into overhangs and floating rocks. This
     * keeps it below or above, but for a narrow step between the two. The step is a wall of rock, so only the bog has it.
     */
    private static double unshattered(double erosion) {
        // The step is centred on 0.48, halfway from 0.36 to 0.6, so both branches meet there.
        double step = Mth.lerp(smoothstep(0.465, 0.495, erosion), UNBROKEN, 0.6);
        return erosion < 0.48 ? Math.min(erosion, step) : Math.max(erosion, step);
    }

    /**
     * Weirdness: rivers run where it is zero, and the ground rises with the distance from it. Its sign only tells woods
     * from plains and may flip from one block to the next, so terrain has to use either its size or {@link #crests}.
     */
    double ridges(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        double heart = heart(x, z);
        double height = Mth.lerp(heart, height(wx, wz, authority, dryness(wx, wz, authority), noise), HEART_RIDGES);
        return heart > 0.5 ? -height : Math.copySign(height, noise);
    }

    /** The same with a smooth change of sign, where the land has no river to change it at. */
    double crests(double x, double z, double wx, double wz, double noise) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return noise;
        }
        double dryness = dryness(wx, wz, authority);
        double softness = Math.max(dryness, authority * MIN_CREST);
        double sign = noise / Math.sqrt(noise * noise + softness * softness);
        return Mth.lerp(heart(x, z), sign * height(wx, wz, authority, dryness, noise), -HEART_RIDGES);
    }

    private double dryness(double wx, double wz, double authority) {
        return authority * regional(wx, wz, Channel.DRYNESS, 0);
    }

    /** The size of the weirdness. */
    private double height(double wx, double wz, double authority, double dryness, double noise) {
        double wide = narrowed(wx, wz, authority, Math.abs(noise));
        double height = Math.sqrt(wide * wide + dryness * dryness);
        double across = acrossValley(wx, wz);
        double beside = Mth.lerp(smoothstep(0.35, 1, across), 0.4 * across, height);
        return Mth.lerp(authority, height, beside);
    }

    /**
     * The same where Tirannwn's forest closes in on its rivers: the banks come closer from both sides, and the middle of the river
     * stays where and what it is. So it never runs dry, as it would with more dryness.
     */
    private double narrowed(double wx, double wz, double authority, double height) {
        double share = share(GielinorBiome.TIRANNWN_FOREST, wx, wz);
        return share <= 0 ? height : height + authority * share * NARROWS * height / (height + NARROWS_NEAR);
    }

    /** 0 in the middle of a mapped river, 1 at the edge of its valley, beyond it and at a volcano's crater. */
    private double acrossValley(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.VALLEY)) {
            at.set(Measure.VALLEY, measureValley(wx, wz));
        }
        return at.get(Measure.VALLEY);
    }

    private double measureValley(double wx, double wz) {
        double across = Math.min(1, toRiver(wx, wz) / RIVER_VALLEY);
        if (across < 1) {
            // A river that comes upon a volcano ends at its slopes, or it would break through the crater's wall.
            for (Cone cone : cones) {
                double off = smoothstep(CRATER_WALL, CRATER_FOOT, cone.distanceTo(wx, wz) / cone.craterRadius());
                across = Mth.lerp(off, 1, across);
            }
        }
        return across;
    }

    /** The distance to the closest river. */
    private double toRiver(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.RIVER)) {
            at.set(Measure.RIVER, measureRiver(wx, wz));
        }
        return at.get(Measure.RIVER);
    }

    private double measureRiver(double wx, double wz) {
        double nearest = Double.MAX_VALUE;
        for (Reach reach : rivers) {
            nearest = Math.min(nearest, reach.distanceTo(wx, wz));
        }
        return nearest;
    }

    /** The terrain's height offset, in units of 128 blocks, from the one the terrain parameters give. */
    double offset(double wx, double wz, double offset) {
        double authority = authority(wx, wz);
        if (authority <= 0) {
            return offset;
        }
        double across = acrossValley(wx, wz);
        double mapped = offset + regional(wx, wz, Channel.UPLIFT, 0) * smoothstep(0, 1, across);
        double swamp = share(GielinorBiome.MORYTANIA_SWAMP, wx, wz);
        if (swamp > 0) {
            swamp *= BOG_FLATNESS * smoothstep(0, SHORE_STRIP, parted(wx, wz));
            mapped = Mth.lerp(swamp, mapped, GielinorLayout.offsetOf(BOG));
        }
        mapped = levelTar(wx, wz, mapped);
        mapped += fells(wx, wz, mapped);
        for (Cone cone : cones) {
            if (cone.distanceTo(wx, wz) < cone.radius()) {
                mapped = cone.shape(wx, wz, mapped);
            }
        }
        mapped = lavaRivers.shape(wx, wz, aboveSea(wx, wz, mapped));
        // However high the land, a mapped river reaches the sea.
        double banks = Mth.lerp(smoothstep(RIVER_CHANNEL, RIVER_BANK, across), GielinorLayout.offsetOf(RIVER_BED), mapped);
        return Mth.lerp(authority, offset, Math.min(mapped, banks));
    }

    /**
     * What makes the Fremennik's high ground inland higher still, and high mountains of the ridges in their {@link #peaks}. Their
     * valleys, fjords and borders stay as they are, and the passes between the mountains as low as the valleys.
     */
    private double fells(double wx, double wz, double offset) {
        double height = (offset + 1) * BLOCKS_PER_OFFSET;
        double fjell = height <= FJELL_FOOT ? 0 : fjell(wx, wz) * openLand(wx, wz);
        if (fjell <= 0) {
            return 0;
        }
        double horns = horns(wx, wz);
        double raised = height + fjell * Mth.lerp(horns, FJELL_STRETCH * eased(height - FJELL_FOOT, ALPINE_EASE),
                HORN_STRETCH * eased(Math.max(0, height - HORN_FOOT), HORN_EASE));
        raised += fjell * horns * aretes(wx, wz, raised);
        return (raised <= SUMMIT ? raised - height : summit(raised) - height) / BLOCKS_PER_OFFSET;
    }

    private static double aretes(double wx, double wz, double height) {
        double high = smoothstep(ARETE_FROM, ARETE_TO, height);
        if (high <= 0) {
            return 0;
        }
        double edge = 1 - Math.abs(ARETES.getValue(wx * ARETE_WIDE, wz * ARETE_WIDE));
        return ARETE * high * (edge * edge - ARETE_MEAN);
    }

    /** 0 to 1 for how far a position is inside the Fremennik's mountains, wherever that is on land. */
    private double horns(double wx, double wz) {
        return smoothstep(0, HORN_EDGE, 1 - peaks.distanceTo(wx, wz));
    }

    private static double summit(double height) {
        return SUMMIT + SUMMIT_ROOM * (1 - Math.exp((SUMMIT - height) / SUMMIT_ROOM));
    }

    /** Close to nothing at first, and then about as much as a height. */
    private static double eased(double height, double ease) {
        return height * height / (height + ease);
    }

    /** 0 to 1 for how far a position is inside the Fremennik mainland, away from its fjords and the other lands. */
    private double fjell(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.FJELL)) {
            at.set(Measure.FJELL, measureFjell(wx, wz));
        }
        return at.get(Measure.FJELL);
    }

    private double measureFjell(double wx, double wz) {
        double inland = smoothstep(FJELL_FROM, FJELL_TO, parted(wx, wz));
        return inland <= 0 || isOnIslet(wx, wz) ? 0 : inland * within(GielinorBiome.FREMENNIK_ICELANDS, wx, wz);
    }

    /** Raises low ground on an islet out of the sea. The channel around it stays as deep as it is. */
    private double aboveSea(double wx, double wz, double offset) {
        double ground = GielinorLayout.offsetOf(ISLET_GROUND);
        if (offset >= ground) {
            return offset;
        }
        return isOnIslet(wx, wz) ? Mth.lerp(smoothstep(0, ISLET_SLOPE, parted(wx, wz)), offset, ground) : offset;
    }

    private boolean isOnIslet(double wx, double wz) {
        for (Land island : islands) {
            if (island.oval().narrowest() < ISLET && island.inland(wx, wz) > 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether a position is so far from all desert that it has no {@link #dunes}, whatever the noise is there. */
    boolean isWithoutDunes(double wx, double wz) {
        return share(GielinorBiome.KHARIDIAN_DESERT, wx, wz) <= 0;
    }

    /** The same for {@link #mesas}. */
    boolean isWithoutMesas(double wx, double wz) {
        return isWithoutDunes(wx, wz) && share(GielinorBiome.VARLAMORE_SAVANNAH, wx, wz) <= 0;
    }

    /** The same for {@link #mounds}. */
    boolean isWithoutMounds(double wx, double wz) {
        return share(GielinorBiome.FOSSIL_MUSHROOM_FOREST, wx, wz) <= MOUNDS_FROM;
    }

    /** The same for {@link #tar}. */
    boolean isWithoutTar(double wx, double wz) {
        return insideTar(wx, wz) <= 0;
    }

    /** What the desert's dunes add to the offset. Their crests run where the noise is zero. */
    double dunes(double wx, double wz, double noise) {
        double desert = share(GielinorBiome.KHARIDIAN_DESERT, wx, wz);
        if (desert <= 0) {
            return 0;
        }
        double crest = Math.max(0, 1 - 2.5 * Math.abs(noise));
        return desert * openLand(wx, wz) * DUNE * crest * crest / BLOCKS_PER_OFFSET;
    }

    /** What the tables of rock in the desert and the savannah add to the offset: two steps with cliffs between them. */
    double mesas(double wx, double wz, double noise) {
        double blocks = DESERT_CLIFF * share(GielinorBiome.KHARIDIAN_DESERT, wx, wz)
                + SAVANNAH_CLIFF * share(GielinorBiome.VARLAMORE_SAVANNAH, wx, wz);
        if (blocks <= 0) {
            return 0;
        }
        double steps = smoothstep(0.08, 0.12, noise) + 0.8 * smoothstep(0.32, 0.37, noise);
        return blocks * openLand(wx, wz) * steps / BLOCKS_PER_OFFSET;
    }

    /** What Fossil Island's mounds add to the offset. Each is a peak of the noise, so they differ in height and in shape. */
    double mounds(double wx, double wz, double noise) {
        if (noise <= MOUND_FOOT) {
            return 0;
        }
        if (insideTar(wx, wz) > -TAR_BANKS) {
            return 0;
        }
        double island = smoothstep(MOUNDS_FROM, 0.9, share(GielinorBiome.FOSSIL_MUSHROOM_FOREST, wx, wz));
        double open = authority(wx, wz) * smoothstep(0, MOUND_SHORE, parted(wx, wz)) * smoothstep(0.3, 0.55, acrossValley(wx, wz));
        return island * open * MOUND * smoothstep(MOUND_FOOT, MOUND_TOP, noise) / BLOCKS_PER_OFFSET;
    }

    /**
     * What makes Troll Country's slopes go up like stairs, as Trollheim does: a wall of rock, a broad ledge, and the next wall.
     * Then all of that is stretched upwards, which makes the walls of the high mountains higher and leaves the ledges as broad as
     * they are. No other land changes at all: both fade out before Troll Country ends.
     *
     * @param offset the land's own offset
     */
    double terraces(double wx, double wz, double offset) {
        double height = (offset + 1) * BLOCKS_PER_OFFSET;
        if (height <= TERRACE_FOOT) {
            return 0;
        }
        double troll = within(GielinorBiome.TROLL_COUNTRY, wx, wz);
        if (troll <= 0) {
            return 0;
        }
        double step = Math.floor(height / TERRACE);
        double part = height / TERRACE - step;
        double moved = (smoothstep(0.32, 0.68, part) - part) * TERRACE * TERRACE_SHARE;
        double strength = troll * openLand(wx, wz);
        double stepped = strength * smoothstep(TERRACE_FOOT, TERRACE_FULL, height) * moved;
        double excess = Math.max(0, height + stepped - ALPINE_FOOT);
        double raised = height + stepped + strength * ALPINE_STRETCH * eased(excess, ALPINE_EASE);
        return (raised <= SUMMIT ? raised - height : summit(raised) - height) / BLOCKS_PER_OFFSET;
    }

    /**
     * 0 wherever the {@link #region} is not this one, and up to 1 farther in. A {@link #share} would not do: it adds up all
     * anchors of a region, so that two of them outweigh a closer one of the land that a position is in.
     */
    private double within(GielinorBiome biome, double wx, double wz) {
        double[] distances = distances(wx, wz).distances();
        double own = Double.MAX_VALUE;
        double other = Double.MAX_VALUE;
        for (int i = 0; i < anchors.length; i++) {
            double distance = distances[i];
            if (anchors[i].biome() == biome) {
                own = Math.min(own, distance);
            } else {
                other = Math.min(other, distance);
            }
        }
        // Beyond a strait, the closest anchor may still be one of this region's.
        if (own >= other || isles.containsKey(isle(wx, wz))) {
            return 0;
        }
        double inside = smoothstep(0, LEAD, other - own) * smoothstep(-REACH, -FADING, -own);
        for (Cone cone : cones) {
            inside *= inside <= 0 ? 0 : smoothstep(cone.radius(), 1.2 * cone.radius(), cone.distanceTo(wx, wz));
        }
        return inside;
    }

    /** 0 at the sea, by a river, in a crater and off the map, 1 elsewhere. */
    private double openLand(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.OPEN_LAND)) {
            at.set(Measure.OPEN_LAND, measureOpenLand(wx, wz));
        }
        return at.get(Measure.OPEN_LAND);
    }

    private double measureOpenLand(double wx, double wz) {
        double open = authority(wx, wz) * smoothstep(0, SHORE_STRIP, parted(wx, wz)) * smoothstep(0.5, 1, acrossValley(wx, wz));
        for (Cone cone : cones) {
            open *= smoothstep(cone.craterRadius(), cone.radius(), cone.distanceTo(wx, wz));
        }
        return open;
    }

    /** The Y of the highest lava in the crater a position is in, or {@link #NO_LAVA}. */
    int craterLava(double wx, double wz) {
        for (Cone cone : cones) {
            if (cone.distanceTo(wx, wz) < cone.craterRadius()) {
                return cone.lavaLevel();
            }
        }
        return NO_LAVA;
    }

    /** Whether a position is in a crater or on its rim. */
    boolean isByCrater(double wx, double wz) {
        for (Cone cone : cones) {
            if (cone.distanceTo(wx, wz) < cone.craterRadius() * CRATER_WALL) {
                return true;
            }
        }
        return false;
    }

    /** How strongly a position belongs to a biome's region: 0 in the middle, falling by 1 for each radius outwards. */
    private double affinity(GielinorBiome biome, double wx, double wz) {
        double[] distances = distances(wx, wz).distances();
        double best = -12;
        for (int i = 0; i < anchors.length; i++) {
            if (anchors[i].biome() == biome) {
                best = Math.max(best, -distances[i]);
            }
        }
        return best;
    }

    /** The number of the island with its own region that a position is on or just off, or {@link Land#MAINLAND}. */
    private int isle(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.ISLE)) {
            at.set(Measure.ISLE, findIsle(wx, wz));
        }
        return (int) at.get(Measure.ISLE);
    }

    private int findIsle(double wx, double wz) {
        double nearest = -ISLE_SHORE;
        int isle = Land.MAINLAND;
        for (Land land : overseas) {
            double inland = land.inland(wx, wz);
            if (inland > nearest) {
                nearest = inland;
                isle = land.isle();
            }
        }
        if (isle == Land.MAINLAND) {
            return isle;
        }
        double sea = -inside(seas, wx, wz);
        for (Land land : lands) {
            if (land.isle() != isle && Math.min(land.inland(wx, wz), land.island() ? Double.MAX_VALUE : sea) > nearest) {
                return Land.MAINLAND;
            }
        }
        return isle;
    }

    /** The part of Fossil Island whose middle is the closest. */
    private GielinorBiome district(double wx, double wz) {
        GielinorBiome biome = GielinorBiome.FOSSIL_MUSHROOM_FOREST;
        double nearest = Double.MAX_VALUE;
        for (District district : districts) {
            double distance = district.distanceTo(wx, wz);
            if (distance < nearest) {
                nearest = distance;
                biome = district.biome();
            }
        }
        return biome;
    }

    /** Roughly how many blocks a position is inside the tar swamp; negative elsewhere on Fossil Island, and endless off it. */
    private double insideTar(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.TAR)) {
            at.set(Measure.TAR, measureTar(wx, wz));
        }
        return at.get(Measure.TAR);
    }

    private double measureTar(double wx, double wz) {
        double tar = Double.POSITIVE_INFINITY;
        double other = Double.POSITIVE_INFINITY;
        for (District district : districts) {
            double distance = district.distanceTo(wx, wz);
            if (district.biome() == GielinorBiome.FOSSIL_TAR_SWAMP) {
                tar = distance;
            } else {
                other = Math.min(other, distance);
            }
        }
        // Between the two middles, a step changes the one distance as much as the other.
        double inside = (other - tar) / 2;
        return inside < -TAR_BANKS || isles.get(isle(wx, wz)) != GielinorBiome.FOSSIL_MUSHROOM_FOREST
                ? Double.NEGATIVE_INFINITY : inside;
    }

    /** Lowers or raises the ground of the tar swamp to just above the water. */
    private double levelTar(double wx, double wz, double offset) {
        double inside = insideTar(wx, wz);
        if (inside == Double.NEGATIVE_INFINITY) {
            return offset;
        }
        double level = TAR_FLATNESS * smoothstep(-TAR_BANKS, 0, inside) * smoothstep(0, MOUND_SHORE, parted(wx, wz));
        return Mth.lerp(level, offset, GielinorLayout.offsetOf(TAR));
    }

    /**
     * What the pools and winding runs in the tar swamp take off the offset. Their beds are below the level of the sea, and so
     * is the water in them, which has nowhere to flow.
     */
    double tar(double wx, double wz, double noise) {
        double run = 1 - smoothstep(TAR_RUN, TAR_RUN_BANK, Math.abs(noise));
        double pool = smoothstep(TAR_POOL_BANK, TAR_POOL, Math.abs(noise));
        double deep = Math.max(run, pool);
        if (deep <= 0) {
            return 0;
        }
        double inside = insideTar(wx, wz);
        if (inside <= 0) {
            return 0;
        }
        double open = smoothstep(0, TAR_EDGE, inside) * smoothstep(MOUND_SHORE / 2, MOUND_SHORE, parted(wx, wz));
        return -TAR_DEPTH * deep * open / BLOCKS_PER_OFFSET;
    }

    /** The biome of the region a position is in. */
    GielinorBiome region(double wx, double wz) {
        for (Cone cone : cones) {
            boolean karamja = cone.equals(volcano);
            double distance = cone.distanceTo(wx, wz);
            if (distance < cone.craterRadius() || cone.rise(distance) > (karamja ? BARE_SLOPES : ASH_SLOPES)) {
                return karamja ? GielinorBiome.KARAMJA_VOLCANO : GielinorBiome.WILDERNESS_VOLCANIC;
            }
        }
        GielinorBiome own = isles.get(isle(wx, wz));
        if (own != null) {
            return own == GielinorBiome.FOSSIL_MUSHROOM_FOREST ? district(wx, wz) : own;
        }
        GielinorBiome biome = GielinorBiome.MISTHALIN_PLAINS;
        double nearest = Double.MAX_VALUE;
        for (Anchor anchor : anchors) {
            double distance = anchor.oval().squareTo(wx, wz);
            if (distance < nearest && !isles.containsValue(anchor.biome())) {
                nearest = distance;
                biome = anchor.biome();
            }
        }
        return biome == GielinorBiome.FREMENNIK_ICELANDS && peaks.squareTo(wx, wz) < 1 ? GielinorBiome.FREMENNIK_PEAKS : biome;
    }

    private enum Channel { EROSION, UPLIFT, DRYNESS }

    /** A property of the regions, blended across their borders. Only erosion looks at the noise. */
    private double regional(double wx, double wz, Channel channel, double noise) {
        Place at = weights(wx, wz);
        double[] weights = at.weights();
        double total = 0;
        for (int i = 0; i < anchors.length; i++) {
            Anchor anchor = anchors[i];
            total += weights[i] * switch (channel) {
                case EROSION -> anchor.erosion() + anchor.variety() * noise;
                case UPLIFT -> anchor.uplift();
                case DRYNESS -> anchor.dryness();
            };
        }
        return total / at.get(Measure.WEIGHT);
    }

    /** How much of a position is in a biome's region: 1 inside, 0 outside, and in between around the border. */
    private double share(GielinorBiome biome, double wx, double wz) {
        double fade = smoothstep(-REACH, -FADING, affinity(biome, wx, wz));
        if (fade <= 0) {
            return 0;
        }
        Place at = weights(wx, wz);
        double[] weights = at.weights();
        double own = 0;
        for (int i = 0; i < anchors.length; i++) {
            own += anchors[i].biome() == biome ? weights[i] : 0;
        }
        return fade * own / at.get(Measure.WEIGHT);
    }

    /** How much each region counts at a position. */
    private Place weights(double wx, double wz) {
        Place at = distances(wx, wz);
        if (at.lacks(Measure.WEIGHT)) {
            double[] distances = at.distances();
            double[] weights = at.weights();
            double nearest = at.get(Measure.NEAREST);
            double sum = 0;
            for (int i = 0; i < anchors.length; i++) {
                double weight = Math.exp(REGION_SHARPNESS * (nearest - distances[i]));
                weights[i] = weight;
                sum += weight;
            }
            at.set(Measure.WEIGHT, sum);
        }
        return at;
    }

    /** How far a position is from each region, and from the closest. */
    private Place distances(double wx, double wz) {
        Place at = at(wx, wz);
        if (at.lacks(Measure.NEAREST)) {
            double[] distances = at.distances();
            double nearest = Double.MAX_VALUE;
            for (int i = 0; i < anchors.length; i++) {
                distances[i] = anchors[i].distanceTo(wx, wz);
                nearest = Math.min(nearest, distances[i]);
            }
            at.set(Measure.NEAREST, nearest);
        }
        return at;
    }

    static double smoothstep(double from, double to, double value) {
        double t = Mth.clamp((value - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
