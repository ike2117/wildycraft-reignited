package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.FossilIslands.Island;
import io.github.ike2117.wildycraft.world.GielinorVolcanoes.Cone;
import io.github.ike2117.wildycraft.world.LandPlace.Measure;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

/**
 * The lands of one world. Terrain ({@link GielinorLandform}) and biomes ({@link GielinorBiomeSource}) both read them, so a region's mountains,
 * swamp or sea are always under the biome that belongs there.
 *
 * <p>Misthalin lies around the origin of every world, with {@link LumbridgeSite Lumbridge Castle} in its middle. Everything else follows from
 * noise, as in the overworld, and goes on without an end: {@link GielinorClimate} says whose land a climate is. Where two lands touch, both the ground and
 * the biomes go over into each other within some 100 blocks.
 *
 * <p>World generation uses this from many threads, and it never changes, but for what each thread has measured lately and
 * for the footpaths, which are worked out where somebody asks for them. The lands of two
 * worlds with the same seed are equal.
 */
final class GielinorLands {
    /** How far Misthalin reaches around the origin, before its edge is made ragged, and half the width of that edge. */
    private static final double SPAWN = 508;
    private static final double SPAWN_EDGE = 135;
    /** The Wilderness is volcanic from here on. */
    private static final double SPAWN_WASTE = SPAWN + 150;
    /** Up to here from the origin, other parts of Misthalin have less room than elsewhere: see {@link GielinorClimate#region}. */
    private static final double ALONE = 1500;
    private static final double ALONE_FROM = 750;
    private static final double RAGGED = 230;
    private static final double RAGGED_AT = 210_000;
    private static final double FINER = 2;
    /** From the first distance on the sea may begin, sloping down by one unit of continentalness in so many blocks. */
    private static final double COAST = 280;
    private static final double SEA_SLOPE = 650;
    private static final double LAND_SLOPE = 1000;
    /** The land around the castle is the same in every world up to the first distance and has nothing of that from the second. */
    private static final double HEART = 130;
    private static final double HEART_EDGE = 460;
    private static final double HEART_CONTINENTS = 0.2;
    private static final double HEART_EROSION = 0.36;
    /** The noise's continentalness counts in full up to the first, and less above it, or lands far from the sea would lie much higher than others. */
    private static final double HIGHLANDS = 0.3;
    private static final double HIGHER = 0.35;
    /** There is no island where the noise has higher land than this. From the second on, its shore draws back the more the closer other land is, by so many
     * blocks for one unit of continentalness. So a strait is always left. */
    private static final double OFFSHORE = -0.12;
    private static final double SHALLOW = -0.25;
    private static final double STRAIT = 4000;
    /** So far above {@link #SHALLOW}, an island's shore is as its radius has it, without headlands. */
    private static final double NARROW = 0.02;
    /** The Fremennik lands are mountains where the noise's erosion is below this, at so many blocks from the sea. */
    private static final double PEAKS = -0.2;
    private static final double PEAKS_INLAND = 100;
    /** Over how much erosion the mountains and the land below them mix. */
    private static final double PATCHY_PEAKS = 0.08;
    /** Morytania is a swamp where erosion is above this. */
    private static final double SWAMP = -0.06;
    /** Half the width, in climate, of the borders of the volcanic part of the Wilderness and of the swamp. */
    private static final double INNER_SOFT = 0.035;
    private static final double SWAMP_SOFT = 0.05;
    /** How far from the shore lava may run, and how far from rivers of water, in weirdness. */
    private static final double LAVA_FROM_SEA = 110;
    private static final double LAVA_FROM_RIVER = 0.16;
    private static final double OASIS_FROM_SEA = 50;
    private static final double OASIS_FROM_RIVER = 0.08;
    /** Where the slopes of Karamja's volcanoes are too high for the jungle, in blocks above their foot. */
    private static final double BARE_SLOPES = 54.6;
    /** The same for the Wilderness's, low enough that the biome reaches more than a chunk past the crater on all sides, as it is the one that fills
     * the crater with lava. */
    private static final double ASH_SLOPES = 20.3;
    /** In radii of its crater, to where a volcano's rim goes. */
    private static final double CRATER_WALL = 1.5;
    /** No volcano shapes anything closer to the origin. */
    private static final double NO_VOLCANO = 500;
    /** {@link #craterLava} outside craters. */
    static final int NO_LAVA = Integer.MIN_VALUE;

    /** How wide the patches are in which two lands mix, and those within them. */
    private static final double PATCH = 1 / 44.0;
    private static final double SPOT = 1 / 15.0;
    private static final double SPOTS = 0.45;
    private static final long PATCH_SALT = 0x424C454E44L;
    /** A land that has this much of a place has all of it. */
    private static final double WHOLE = 0.97;
    /** By how many blocks the borders between the parts of Fossil Island are bent, in wide bends and in narrow ones, and how wide the narrow ones are. */
    private static final double DISTRICT_BEND = 170;
    private static final double DISTRICT_WIND = 125;
    private static final double DISTRICT_WINDS = 1 / 172.0;
    private static final int DISTRICT_PATCHES = 100_000;
    private static final double DISTRICT_X = 240_000;
    private static final double DISTRICT_Z = 250_000;

    private static final GielinorRegion[] REGIONS = GielinorRegion.values();
    private static final int SIDE = 8;
    private static final int MASK = SIDE - 1;
    /** The game samples one column in this many blocks. */
    private static final int STEP = 4;
    /** How many layers of caches there may be around the terrain's functions. */
    private static final int MAX_WRAPPERS = 8;

    private final long seed;
    private final LandNoises noises;
    private final NormalNoise borders;
    private final SimplexNoise patches;
    private final LumbridgeRiver lum;
    private final GielinorGround ground = new GielinorGround(this);
    /** World generation asks from several threads at once. */
    private final OwnPerThread<Known> known = new OwnPerThread<>(() -> new Known(this));
    /** Where the placements have their structures. All threads share that. */
    private final Map<WildernessPlacement, WildernessSites> sites = new ConcurrentHashMap<>();
    private volatile @Nullable Footpaths footpaths;

    /** What one thread knows. There is room for all columns that the game samples for one chunk, and some more. */
    private static final class Known {
        private final LandPlace[] columns = new LandPlace[SIDE * SIDE];
        private final LandPlace probe;
        private final LandNoises noises;
        private final DryWay way;
        private final GielinorVolcanoes volcanoes;
        private final GielinorOases oases;
        private final FossilIslands islands;

        Known(GielinorLands lands) {
            for (int i = 0; i < columns.length; i++) {
                columns[i] = new LandPlace(lands);
            }
            probe = new LandPlace(lands);
            noises = PointMemo.remembering(lands.noises);
            way = new DryWay(lands);
            volcanoes = new GielinorVolcanoes(lands);
            oases = new GielinorOases(lands);
            islands = new FossilIslands(lands);
        }
    }

    GielinorLands(LandNoises noises, NormalNoise borders) {
        this.noises = noises;
        this.borders = borders;
        this.seed = seed(borders);
        this.patches = new SimplexNoise(RandomSource.create(seed ^ PATCH_SALT));
        this.lum = new LumbridgeRiver(seed, borders);
    }

    /**
     * The game gives terrain functions noises that are seeded for the world, but not the seed. So this takes how the game seeded one of them. The noise's
     * values will not do: a mod that computes them faster and a little differently would move volcanoes, islands and oases.
     */
    private static long seed(NormalNoise noise) {
        StringBuilder state = new StringBuilder();
        noise.parityConfigString(state);
        long seed = 0;
        for (int i = 0; i < state.length(); i++) {
            seed = seed * 31 + state.charAt(i);
        }
        return seed;
    }

    long seed() {
        return seed;
    }

    GielinorGround ground() {
        return ground;
    }

    LumbridgeRiver lum() {
        return lum;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GielinorLands lands && lands.seed == seed;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(seed);
    }

    // ---- Places ----

    /** What this thread knows of a column. Valid until it asks for another one. */
    LandPlace at(int x, int z) {
        LandPlace place = known.get().columns[Math.floorDiv(x, STEP) & MASK | (Math.floorDiv(z, STEP) & MASK) * SIDE];
        return place.isAt(x, z) ? place : place.moveTo(x, z);
    }

    /** The same for a look at some other place while one is being measured, which forgets the last such look. Only for its climate. */
    LandPlace probe(double x, double z) {
        return known.get().probe.moveTo(Mth.floor(x), Mth.floor(z));
    }

    double measure(LandPlace place, Measure measure) {
        return switch (measure) {
            case TEMPERATURE -> known.get().noises.temperature().compute(place);
            case HUMIDITY -> known.get().noises.humidity().compute(place);
            case CONTINENTS -> known.get().noises.continents().compute(place);
            case EROSION -> known.get().noises.erosion().compute(place);
            case WEIRDNESS -> lum.weirdness(place.blockX(), place.blockZ(), place.get(Measure.FAR), known.get().noises.ridges().compute(place));
            case FAR -> place.distanceTo(0, 0);
            case RAGGED -> ragged(place);
            case MAPPED_CONTINENTS -> mapContinents(place);
            case HEIGHT -> ground.height(place, place.get(Measure.WEIRDNESS));
            case ISLAND -> insideIsland(place);
            case TAR -> insideTar(place);
            case BENT_X -> place.blockX() + bend(place, DISTRICT_X);
            case BENT_Z -> place.blockZ() + bend(place, DISTRICT_Z);
            case OPEN_LAND -> ground.measureOpenLand(place);
            case FJELL -> ground.measureFjell(place);
        };
    }

    /** The distance from the origin, bent as the edge of the Misthalin there is. */
    private double ragged(LandPlace place) {
        double far = place.get(Measure.FAR);
        if (far >= ALONE) {
            return far;
        }
        return far + RAGGED * Mth.clamp(borders.getValue(place.blockX() * FINER, RAGGED_AT, place.blockZ() * FINER), -1, 1);
    }

    /** 1 at the castle, 0 far from it. */
    private static double heart(LandPlace place) {
        double far = place.get(Measure.FAR);
        return far >= HEART_EDGE ? 0 : 1 - GielinorClimate.smoothstep(HEART, HEART_EDGE, far);
    }

    private double mapContinents(LandPlace place) {
        double noise = place.get(Measure.CONTINENTS);
        double mapped = noise <= HIGHLANDS ? noise : HIGHLANDS + HIGHER * (noise - HIGHLANDS);
        if (place.get(Measure.FAR) < ALONE) {
            double dry = HEART_CONTINENTS - Math.max(0, place.get(Measure.RAGGED) - COAST) / SEA_SLOPE;
            mapped = Mth.lerp(heart(place), Math.max(mapped, dry), HEART_CONTINENTS);
        }
        double inside = place.get(Measure.ISLAND);
        return inside <= FossilIslands.NONE ? mapped : Math.max(mapped, -0.15 + inside / (inside < 0 ? SEA_SLOPE : LAND_SLOPE));
    }

    private double insideIsland(LandPlace place) {
        if (place.get(Measure.CONTINENTS) > OFFSHORE) {
            return FossilIslands.NONE;
        }
        Island island = fossilIsland(place.blockX(), place.blockZ());
        if (island == null) {
            return FossilIslands.NONE;
        }
        double close = Math.max(0, place.get(Measure.CONTINENTS) - SHALLOW);
        double inside = FossilIslands.inside(island, borders, place.blockX(), place.blockZ());
        // A headland might close the strait.
        double open = 1 - GielinorClimate.smoothstep(0, NARROW, close);
        double coves = open <= 0 ? 0 : open * FossilIslands.coves(patches, inside, place.blockX(), place.blockZ());
        return inside + coves - STRAIT * close;
    }

    private @Nullable Island island(LandPlace place) {
        return place.get(Measure.ISLAND) > -FossilIslands.SHOALS ? fossilIsland(place.blockX(), place.blockZ()) : null;
    }

    /** The Fossil Island whose middle is the closest to a position, or null if there is none about. */
    @Nullable Island fossilIsland(double x, double z) {
        return known.get().islands.near(x, z);
    }

    /** How much room other parts of Misthalin have. */
    private static double room(LandPlace place) {
        double far = place.get(Measure.FAR);
        return far >= ALONE ? 1 : GielinorClimate.smoothstep(ALONE_FROM, ALONE, far);
    }

    // ---- Whose land it is ----

    /** Whose land a place would be if there were no sea with islands. */
    GielinorRegion climateRegion(LandPlace place) {
        if (place.get(Measure.FAR) < ALONE && place.get(Measure.RAGGED) < SPAWN) {
            return GielinorRegion.MISTHALIN;
        }
        return GielinorClimate.region(place.get(Measure.TEMPERATURE), place.get(Measure.HUMIDITY), room(place));
    }

    /** See {@link GielinorClimate#shares}. */
    void share(LandPlace place, double[] shares) {
        GielinorClimate.shares(place.get(Measure.TEMPERATURE), place.get(Measure.HUMIDITY), room(place), shares);
        if (place.get(Measure.FAR) < ALONE) {
            give(shares, GielinorRegion.MISTHALIN, 1 - GielinorClimate.smoothstep(SPAWN - SPAWN_EDGE, SPAWN + SPAWN_EDGE, place.get(Measure.RAGGED)));
        }
        double inside = place.get(Measure.ISLAND);
        if (inside > -FossilIslands.SHOALS) {
            give(shares, GielinorRegion.FOSSIL_ISLAND, GielinorClimate.smoothstep(-FossilIslands.SHOALS, -FossilIslands.SHOALS / 2, inside));
        }
    }

    /** Gives a part of a place to one region, whatever others have there. */
    private static void give(double[] shares, GielinorRegion region, double part) {
        if (part <= 0) {
            return;
        }
        for (int i = 0; i < shares.length; i++) {
            shares[i] *= 1 - part;
        }
        shares[region.ordinal()] += part;
    }

    /** How far the volcanic part of the Wilderness has a place; 0 to 1. */
    double volcanicShare(LandPlace place) {
        return GielinorClimate.smoothstep(-INNER_SOFT, INNER_SOFT, volcanic(place));
    }

    /** Positive where the Wilderness is volcanic: in its middle, and not right beside the Misthalin around the origin. */
    double volcanic(LandPlace place) {
        double inside = GielinorClimate.volcanic(place.get(Measure.TEMPERATURE), place.get(Measure.HUMIDITY));
        return place.get(Measure.FAR) < ALONE ? Math.min(inside, (place.get(Measure.RAGGED) - SPAWN_WASTE) / LAND_SLOPE) : inside;
    }

    double swampShare(LandPlace place) {
        return GielinorClimate.smoothstep(SWAMP - SWAMP_SOFT, SWAMP + SWAMP_SOFT, place.get(Measure.EROSION));
    }

    /** Positive where the Fremennik lands are high mountains, and the larger the farther inside of those. */
    double peaks(LandPlace place) {
        return Math.min(PEAKS - place.get(Measure.EROSION), (place.inland() - PEAKS_INLAND) / LAND_SLOPE);
    }

    /** Roughly how many blocks a position is inside a tar swamp; negative elsewhere on Fossil Island, and endless off it. */
    private double insideTar(LandPlace place) {
        Island island = island(place);
        return island == null ? Double.NEGATIVE_INFINITY : island.insideTar(place.get(Measure.BENT_X), place.get(Measure.BENT_Z));
    }

    /** The parts of Fossil Island are bent, as their borders would be straight lines. */
    private double bend(LandPlace place, double part) {
        int x = place.blockX();
        int z = place.blockZ();
        return DISTRICT_BEND * borders.getValue(x * FINER, part, z * FINER)
                + DISTRICT_WIND * patches.getValue(x * DISTRICT_WINDS + part, z * DISTRICT_WINDS);
    }

    /**
     * The biome of the land at a place. Where lands touch on dry ground, each has patches in the other, as many as it has of the ground there. With
     * {@code isBlended} false, borders are lines.
     */
    GielinorBiome land(LandPlace place, boolean isBlended) {
        Cone cone = cone(place);
        double distance = cone == null ? 0 : place.distanceTo(cone.x(), cone.z());
        if (cone != null && (distance < cone.craterRadius() || cone.rise(distance) > (cone.isKaramja() ? BARE_SLOPES : ASH_SLOPES))) {
            return cone.isKaramja() ? GielinorBiome.KARAMJA_VOLCANO : GielinorBiome.WILDERNESS_VOLCANIC;
        }
        Island island = island(place);
        if (island != null) {
            return district(place, island, isBlended);
        }
        GielinorRegion region = climateRegion(place);
        double patch = 0.5;
        if (isBlended && (place.share(region) < WHOLE || isMixed(region))) {
            patch = patch(place, 0);
            GielinorRegion other = place.share(region) < WHOLE ? mixed(place, patch) : region;
            // No patch on the far bank of a river, where that land is nowhere else.
            region = other == region || known.get().way.leadsTo(place, other) ? other : region;
        }
        return part(place, region, patch);
    }

    private GielinorBiome district(LandPlace place, Island island, boolean isBlended) {
        double x = place.get(Measure.BENT_X);
        double z = place.get(Measure.BENT_Z);
        return isBlended ? island.district(x, z, patch(place, 0), patch(place, DISTRICT_PATCHES), patch(place, 2 * DISTRICT_PATCHES))
                : island.district(x, z, 0, 0, 0);
    }

    /** Whether a region has several biomes that depend on the noise. */
    private static boolean isMixed(GielinorRegion region) {
        return region == GielinorRegion.WILDERNESS || region == GielinorRegion.MORYTANIA || region == GielinorRegion.FREMENNIK;
    }

    /** The region that a number from 0 to 1 falls to if each gets as much of that as it has of a place. */
    private static GielinorRegion mixed(LandPlace place, double patch) {
        double[] shares = place.shares();
        double sum = 0;
        for (GielinorRegion region : REGIONS) {
            sum += shares[region.ordinal()];
            if (patch < sum) {
                return region;
            }
        }
        return GielinorRegion.MISTHALIN;
    }

    /** The biome of a region's part that a place is in. */
    private GielinorBiome part(LandPlace place, GielinorRegion region, double patch) {
        return switch (region) {
            case WILDERNESS -> volcanicShare(place) > patch ? GielinorBiome.WILDERNESS_VOLCANIC : GielinorBiome.WILDERNESS;
            case MORYTANIA -> swampShare(place) > patch ? GielinorBiome.MORYTANIA_SWAMP : GielinorBiome.MORYTANIA_FOREST;
            case FREMENNIK -> peaks(place) > PATCHY_PEAKS * (patch - 0.5) ? GielinorBiome.FREMENNIK_PEAKS : GielinorBiome.FREMENNIK_ICELANDS;
            default -> region.biome();
        };
    }

    /** From 0 to 1, each about as often, in patches: large ones with ragged edges and small ones around them. Those so many blocks away are others. */
    private double patch(LandPlace place, int away) {
        int x = place.blockX() + away;
        int z = place.blockZ();
        double noise = patches.getValue(x * PATCH, z * PATCH) + SPOTS * patches.getValue(x * SPOT, z * SPOT);
        return Mth.clamp(0.5 + 0.62 * noise, 0.001, 0.999);
    }

    // ---- Climate for the terrain ----

    double erosion(LandPlace place) {
        double mapped = ground.erosion(place);
        double heart = heart(place);
        return heart <= 0 ? mapped : Mth.lerp(heart, mapped, HEART_EROSION);
    }

    /**
     * Weirdness. Its sign only tells woods from plains and may flip from one block to the next where there is no river, so terrain has to use either its size
     * or {@link #crests}.
     */
    double ridges(LandPlace place) {
        return Math.copySign(place.get(Measure.HEIGHT), place.get(Measure.WEIRDNESS));
    }

    /** The same with a smooth change of sign, where the land has no river to change it at. */
    double crests(LandPlace place) {
        double noise = place.get(Measure.WEIRDNESS);
        double dryness = ground.dryness(place);
        if (dryness <= 0) {
            return ridges(place);
        }
        return noise / Math.sqrt(noise * noise + dryness * dryness) * place.get(Measure.HEIGHT);
    }

    double offset(LandPlace place, double offset) {
        return lum.shape(place.blockX(), place.blockZ(), place.get(Measure.FAR), ground.offset(place, offset));
    }

    // ---- Volcanoes and lava ----

    /** The volcano whose slopes or surroundings a place may be on, or null. */
    @Nullable Cone cone(LandPlace place) {
        return mayHaveVolcano(place) ? known.get().volcanoes.near(place.blockX(), place.blockZ()) : null;
    }

    LavaRivers.@Nullable River lavaRiver(LandPlace place) {
        return mayHaveVolcano(place) ? known.get().volcanoes.river(place.blockX(), place.blockZ()) : null;
    }

    private static boolean mayHaveVolcano(LandPlace place) {
        return place.get(Measure.FAR) > NO_VOLCANO && GielinorClimate.mayHaveVolcano(place.get(Measure.TEMPERATURE), place.get(Measure.HUMIDITY));
    }

    /** Whether a place is in the Wilderness, and well away from water. */
    boolean mayHoldLava(LandPlace place) {
        return climateRegion(place) == GielinorRegion.WILDERNESS && fromSea(place) > LAVA_FROM_SEA
                && Math.abs(place.get(Measure.WEIRDNESS)) > LAVA_FROM_RIVER;
    }

    /** Blocks to the shore, by the noise alone. */
    private static double fromSea(LandPlace place) {
        return LAND_SLOPE * (place.get(Measure.CONTINENTS) + 0.15);
    }

    /** Where lava is beside a column, or null if no river of it is near. */
    LavaRivers.@Nullable Place lavaBeside(int x, int z) {
        return LavaRivers.place(known.get().volcanoes.river(x, z), x, z);
    }

    /** The Y of the highest lava in the crater a position is in, or {@link #NO_LAVA}. */
    int craterLava(int x, int z) {
        Cone cone = known.get().volcanoes.near(x, z);
        return cone != null && cone.distanceTo(x, z) < cone.craterRadius() ? cone.lavaLevel() : NO_LAVA;
    }

    /** Whether a position is in a crater or on its rim. */
    boolean isByCrater(int x, int z) {
        Cone cone = known.get().volcanoes.near(x, z);
        return cone != null && cone.distanceTo(x, z) < cone.craterRadius() * CRATER_WALL;
    }

    /** Where a placement has its structures. */
    WildernessSites sites(WildernessPlacement placement, ChunkGeneratorStructureState state) {
        WildernessSites known = sites.get(placement);
        // The game has one state for each world, so this only makes others for those who bring their own.
        return known != null && known.isFor(state) ? known
                : sites.compute(placement, (key, other) -> other != null && other.isFor(state) ? other : new WildernessSites(placement, this, state));
    }

    // ---- Oases ----

    /** Whether a place is in the Kharidian Desert, away from the sea, the rivers and the patches of other lands. */
    boolean isOpenDesert(LandPlace place) {
        // The sea comes first, as a look for islands would move the place on.
        return fromSea(place) > OASIS_FROM_SEA && Math.abs(place.get(Measure.WEIRDNESS)) > OASIS_FROM_RIVER
                && place.share(GielinorRegion.DESERT) >= WHOLE;
    }

    /** Whether an oasis may be about. */
    private static boolean mayHaveOasis(LandPlace place) {
        return place.share(GielinorRegion.DESERT) > 0;
    }

    boolean isOasis(LandPlace place) {
        return mayHaveOasis(place) && known.get().oases.isIn(borders, place.blockX(), place.blockZ());
    }

    /** What the hollows around the oases add to the offset, which is mostly less than nothing. */
    double hollows(LandPlace place, double offset) {
        return mayHaveOasis(place) ? GielinorClimate.offsets(known.get().oases.shape(borders, place.blockX(), place.blockZ(), GielinorClimate.heightOf(offset))) : 0;
    }

    /** The oasis whose middle is the closest to a position, if that is no more than so many blocks away. */
    GielinorOases.@Nullable Oasis oasis(double x, double z, double reach) {
        return known.get().oases.near(x, z, reach);
    }

    // ---- Footpaths ----

    /** The footpaths of this world. All threads share them, and each is worked out once. */
    Footpaths footpaths(ServerLevel level) {
        ServerChunkCache chunks = level.getChunkSource();
        return footpaths(chunks.getGenerator(), chunks.randomState(), level);
    }

    /** Has the paths around a chunk worked out that has only just begun to generate. Without a level, there is nobody who would lay them. */
    void prepareFootpaths(int chunkX, int chunkZ) {
        Footpaths known = footpaths;
        if (known != null) {
            known.prepare(chunkX, chunkZ);
        }
    }

    /** Stops planning paths for chunks to come, when the level is closed. */
    void closeFootpaths() {
        Footpaths known = footpaths;
        if (known != null) {
            known.close();
        }
    }

    Footpaths footpaths(ChunkGenerator generator, RandomState state, LevelHeightAccessor heights) {
        Footpaths found = footpaths;
        if (found == null) {
            synchronized (this) {
                found = footpaths == null ? new Footpaths(this, generator, state, heights) : footpaths;
                footpaths = found;
            }
        }
        return found;
    }

    // ---- Lumbridge ----

    /** What the ground for Lumbridge Castle adds to the offset, which is nothing nearly everywhere. */
    double levelled(int x, int z, DensityFunction offset, DensityFunction.FunctionContext context) {
        return LumbridgeSite.HERE.reaches(x, z) ? LumbridgeSite.HERE.level(borders, x, z, offset.compute(context)) : 0;
    }

    /** How far the 3D noise may move the ground from its planned height there, in units of the offset. */
    double leeway(int x, int z, DensityFunction offset, DensityFunction.FunctionContext context) {
        return LumbridgeSite.HERE.reaches(x, z) ? LumbridgeSite.HERE.leeway(borders, x, z, offset.compute(context)) : LumbridgeSite.FREE;
    }

    // ---- Finding them ----

    /** The lands that the terrain behind a sampler has. They are the terrain's own, so the two cannot disagree. */
    static GielinorLands of(Climate.Sampler sampler) {
        GielinorLands lands = ofTerrain(sampler);
        if (lands == null) {
            throw new IllegalStateException(withoutLands(sampler));
        }
        return lands;
    }

    /**
     * The lands of a level, or null if it has another dimension's terrain. Fails if it has Gielinor's biomes without them, as
     * features would leave out lava without a word otherwise.
     */
    static @Nullable GielinorLands find(ServerLevel level) {
        ServerChunkCache chunks = level.getChunkSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        return chunks.getGenerator().getBiomeSource() instanceof GielinorBiomeSource ? of(sampler) : ofTerrain(sampler);
    }

    /** The lands that the terrain behind a sampler has, or null if it is another dimension's. */
    static @Nullable GielinorLands ofTerrain(Climate.Sampler sampler) {
        GielinorLands lands = unwrapped(sampler.continentalness());
        return lands == null ? LandsInquiry.ask(sampler) : lands;
    }

    /** What to tell somebody whose level has Gielinor's biomes but not its terrain, or null if all is well. */
    static @Nullable String problem(ServerLevel level) {
        ServerChunkCache chunks = level.getChunkSource();
        Climate.Sampler sampler = chunks.randomState().sampler();
        boolean isLost = chunks.getGenerator().getBiomeSource() instanceof GielinorBiomeSource && ofTerrain(sampler) == null;
        return isLost ? withoutLands(sampler) : null;
    }

    private static String withoutLands(Climate.Sampler sampler) {
        return "Gielinor's biomes cannot find their lands, so no chunk with them can generate. None of the terrain's functions for"
                + " continents, erosion and ridges leads to a wildycraft:landform any more. Another mod or a data pack has replaced them with "
                + sampler.continentalness().getClass().getName() + ", " + sampler.erosion().getClass().getName() + " and "
                + sampler.weirdness().getClass().getName();
    }

    /** The quick way, for the functions as the game itself wraps them. */
    private static @Nullable GielinorLands unwrapped(DensityFunction function) {
        DensityFunction inner = function;
        for (int i = 0; i < MAX_WRAPPERS; i++) {
            if (inner instanceof GielinorLandform landform) {
                return landform.lands();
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
}
