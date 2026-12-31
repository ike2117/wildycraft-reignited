package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.GielinorOases.Oasis;
import io.github.ike2117.wildycraft.world.GielinorVolcanoes.Cone;
import io.github.ike2117.wildycraft.world.LandPlace.Measure;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

/** What one can know of the land before there is any chunk, for those who plan footpaths. For one thread. */
final class FootpathLand {
    /** What a place costs that no path may cross. */
    static final double NEVER = Double.POSITIVE_INFINITY;
    /** Planned ground below this is under water. */
    static final double WET = 61.8;
    /** The Y of the highest water of the sea, the rivers and the swamps. */
    static final int WATER = 62;
    private static final int SAMPLE_Y = 64;
    private static final long SALT = 0x574159L;
    /** A path that takes the easiest ground would be a straight line where all of it is easy. So some of it is harder, in patches this wide. */
    private static final double WANDER = 1 / 95.0;
    private static final double DRIFT = 14;
    private static final double DRIFTING = 1 / 60.0;
    private static final double WANDERING = 1.7;
    /** How much of a place may be the jungle's or Fossil Island's. */
    private static final double STRANGE = 0.02;
    private static final double RIVER_COST = 6;
    private static final double POOL_COST = 0.6;
    /** So many blocks more of a river cost as much again as the way itself. */
    private static final double WIDE_COST = 12;
    /** A river's width is looked for in steps of so many blocks, and so far behind its banks there must be no cliff. */
    private static final int SOUNDING = 4;
    private static final int BEHIND_BANK = 9;
    private static final double STEEP_BANK = 7;
    private static final double SHORE = 45;
    private static final double SHORE_COST = 2;
    private static final double WILD_COST = 3;
    /** Ground higher than this is for climbers. */
    private static final double HIGH = 96;
    private static final double HIGH_COST = 14;
    private static final double OFF_CASTLE = 12;
    private static final double OFF_LAVA = 18;
    private static final double OFF_CONE = 0.8;
    private static final double SWAMPY = 0.5;
    private static final double RIVER_WEIRDNESS = 0.08;

    private final GielinorLands lands;
    private final Climate.Sampler sampler;
    private final ChunkGenerator generator;
    private final GroundCells ground;
    private final RandomState state;
    private final LevelHeightAccessor world;
    private final SimplexNoise wander;

    FootpathLand(GielinorLands lands, ChunkGenerator generator, RandomState state, LevelHeightAccessor world) {
        this.lands = lands;
        this.generator = generator;
        this.state = state;
        this.world = world;
        this.ground = new GroundCells(generator, state, world);
        this.sampler = PointMemo.remembering(state.sampler());
        this.wander = new SimplexNoise(RandomSource.create(lands.seed() ^ SALT));
    }

    long seed() {
        return lands.seed();
    }

    boolean isLumWide() {
        return lands.lum().isWide();
    }

    /** The Y of the ground, give or take the 3D noise. */
    double height(double x, double z) {
        return GielinorClimate.surfaceHeight(sampler.depth().compute(new DensityFunction.SinglePointContext(Mth.floor(x), SAMPLE_Y, Mth.floor(z))), SAMPLE_Y);
    }

    GielinorRegion region(double x, double z) {
        return lands.climateRegion(at(x, z));
    }

    /** The biome of the land at a place, whether or not it is under water. */
    GielinorBiome biome(int x, int z) {
        return lands.land(lands.at(x, z), true);
    }

    /** Lands that nobody has explored, where paths soon end. */
    static boolean isWild(GielinorRegion region) {
        return region == GielinorRegion.WILDERNESS || region == GielinorRegion.TIRANNWN;
    }

    private LandPlace at(double x, double z) {
        return lands.at(Mth.floor(x), Mth.floor(z));
    }

    /** Whether no path may be there at all: at sea, in the jungle, on an island, on a volcano, by lava and in the castle. */
    boolean isBarred(double x, double z, double height) {
        LandPlace place = at(x, z);
        if (GielinorClimate.isSea(place.get(Measure.MAPPED_CONTINENTS), height) || place.share(GielinorRegion.KARAMJA) > STRANGE
                || place.share(GielinorRegion.FOSSIL_ISLAND) > STRANGE || LumbridgeSite.HERE.covers(place.blockX(), place.blockZ(), (int) OFF_CASTLE)) {
            return true;
        }
        Cone cone = lands.cone(place);
        if (cone != null && cone.distanceTo(x, z) < cone.radius() * OFF_CONE) {
            return true;
        }
        LavaRivers.Place lava = lands.lavaBeside(place.blockX(), place.blockZ());
        return lava != null && lava.edge() < OFF_LAVA;
    }

    /** Whether there is dry ground on which a path may be. */
    boolean isWalkable(double x, double z) {
        double height = height(x, z);
        return height >= WET && !isBarred(x, z, height);
    }

    /** Whether water there is a river's and takes a bridge, and not a pool in a bog. */
    boolean isRiver(double x, double z, double height) {
        if (height >= WET) {
            return false;
        }
        LandPlace place = at(x, z);
        return place.share(GielinorRegion.MORYTANIA) < SWAMPY || place.get(Measure.HEIGHT) < RIVER_WEIRDNESS;
    }

    /** How much harder it is to go there than over even ground, from 0. */
    double cost(double x, double z, double height) {
        if (isBarred(x, z, height)) {
            return NEVER;
        }
        double noise = wander.getValue(x * WANDER, z * WANDER) + 0.5 * wander.getValue(x * WANDER * 2.3 + 700, z * WANDER * 2.3);
        double cost = WANDERING * Math.max(0, 0.5 + 0.5 * noise);
        LandPlace place = at(x, z);
        if (height < WET) {
            cost += isRiver(x, z, height) ? RIVER_COST : POOL_COST;
        }
        if (place.inland() < SHORE) {
            cost += SHORE_COST;
        }
        if (isWild(lands.climateRegion(place))) {
            cost += WILD_COST;
        }
        return cost + Math.max(0, height - HIGH) / HIGH_COST;
    }

    /** How much harder a river is to cross there the wider it is along X or Z, or {@link #NEVER} if it is too wide both ways or has a cliff behind it. */
    double crossingCost(double x, double z, double height, int widest) {
        if (!isRiver(x, z, height)) {
            return 0;
        }
        double width = Math.min(width(x, z, 1, 0, widest), width(x, z, 0, 1, widest));
        return width > widest ? NEVER : width / WIDE_COST;
    }

    private double width(double x, double z, int stepX, int stepZ, int widest) {
        int one = bank(x, z, stepX, stepZ, widest);
        return one > widest ? NEVER : one + bank(x, z, -stepX, -stepZ, widest);
    }

    /** About how far the bank is to one side, or more than the widest. */
    private int bank(double x, double z, int stepX, int stepZ, int widest) {
        for (int away = SOUNDING; away <= widest; away += SOUNDING) {
            double bank = height(x + away * stepX, z + away * stepZ);
            if (bank >= WET) {
                int behind = away + BEHIND_BANK;
                return height(x + behind * stepX, z + behind * stepZ) - bank > STEEP_BANK ? 2 * widest : away;
            }
        }
        return 2 * widest;
    }

    /** How far a path strays there from where it would go, to one side or the other. */
    double drift(double x, double z) {
        return DRIFT * wander.getValue(x * DRIFTING, z * DRIFTING);
    }

    /** The oasis around which a path in the desert may end, or null. */
    @Nullable Oasis oasis(double x, double z, double reach) {
        return lands.oasis(x, z, reach);
    }

    // ---- The real terrain, which takes longer ----

    /** The Y of the highest block of the ground, without caves. */
    int ground(int x, int z) {
        return ground.height(x, z) - 1;
    }

    /** The way from Lumbridge Castle over the river. */
    LumbridgeBridgePlan bridge() {
        return LumbridgeBridgeStructure.plan(generator, state, world, LumbridgeSite.HERE);
    }
}
