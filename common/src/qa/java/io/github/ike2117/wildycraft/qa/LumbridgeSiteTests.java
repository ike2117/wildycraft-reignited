package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorChart;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
//? if >=26.1 {
import net.minecraft.world.level.chunk.PalettedContainerFactory;
//?}

/** The level ground by the Lum that every world has for Lumbridge Castle. */
final class LumbridgeSiteTests {
    private static final long RANDOM = 20_261_229L;
    private static final int SEEDS = 200;
    private static final int QUICK_SEEDS = 40;
    /**
     * Always looked at, however few others are. In the first two, a part of the side once had no river before it. In the next two, the square
     * and its bank left 21 and 23 blocks of the Lum. In the others, other land than Misthalin's was close to its eastern or southern side.
     */
    private static final long[] ONCE_WRONG = {601, 3641, -5_874_772_101_183_848_768L, -5_036_389_368_011_763_003L, -2_747_361_365_214_012_170L,
            277_960_303_251_809_086L, -6_941_021_792_180_987_276L, 8_115_737_090_555_329_815L};
    /** The worlds whose ground is dug by caves, besides that of the tests. Two of them were short of a natural bank. */
    private static final long[] DUG = {42, 1337, -7_006_652, 182_239_418_459_273_484L, 1_809_694_769_780_183_567L, 4_624_243_555_992_789_568L};
    private static final int HALF = LumbridgeSite.HALF;
    private static final int GROUND = LumbridgeSite.SURFACE;
    /** The Y of the highest block of water. */
    private static final int WATER = 62;
    /** The first is what is promised to whatever is built there, and the last what counts as near the origin. */
    private static final int CELLAR = 40;
    private static final int FARTHEST = 900;
    private static final int ARRIVAL = 60;
    /** From the side by the river to the water, in blocks: on average and at most. And how much of the river is left, at the least. */
    private static final double BANK = 14;
    private static final int LONGEST_BANK = 24;
    /** At least so many columns of the side have neither the castle nor the bridge or the dock. */
    private static final int FREE_SHORE = 8;
    private static final int RIVER = 16;
    /** On the map, the Lum is water up to so many blocks from its middle. This much of that is before the shore, and outside of the square. */
    private static final double LUM = 33;
    private static final int LUM_LEFT = 24;
    /** The river may have been so far into the square, before its ground filled that up. */
    private static final int BANK_INSIDE = 20;
    /** The terrain is asked for at one column in so many. */
    private static final int STEP = 4;
    /** Between two columns so far apart, the ground around the square rises no more than this. */
    private static final double STEEPEST = 7;
    private static final int AROUND = 24;
    /** How many chunks away a cave may begin. */
    private static final int CAVES = 8;
    /** Caves leave so many blocks beside the square alone, too, and more towards the river, where the castle's quay and landing are. */
    private static final int CAVE_MARGIN = 6;
    private static final int RIVER_CAVE_MARGIN = 25;
    /** So high above the ground, columns are looked at after the caves, and for rock that hangs over the square. */
    private static final int CARVED = 8;
    private static final int OVERHANG = 120;
    /** So far from the square, the land is still Misthalin's. */
    private static final int OWN_LAND = 40;
    private static final Set<GielinorBiome> OWN = EnumSet.of(GielinorBiome.MISTHALIN_PLAINS, GielinorBiome.MISTHALIN_WOODS,
            GielinorBiome.GIELINOR_RIVER, GielinorBiome.GIELINOR_BEACH);
    private static final int LEAST_DUG = 500;

    /** One world's place, with what is wrong about it. */
    private record Place(long seed, LumbridgeSite site, double bank, double steepest, List<String> flaws) {
    }

    private LumbridgeSiteTests() {
    }

    // ---- Any world, without chunks ----

    /** Every world has the place, always the same one, close to the origin, level, in Misthalin's plains and with the river at its side. */
    static void everywhere(QaServerContext q) {
        List<Long> seeds = LongStream.concat(LongStream.of(ONCE_WRONG), new Random(RANDOM).longs(q.spec.exhaustive() ? SEEDS : QUICK_SEEDS))
                .boxed().toList();
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        List<Double> distances = new ArrayList<>();
        List<Double> banks = new ArrayList<>();
        List<Double> slopes = new ArrayList<>();
        Set<Direction> rivers = new HashSet<>();
        QaWork.inOrder(q, seeds, seed -> survey(seed, worlds), place -> {
            QaServerContext.check(place.flaws().isEmpty(), "with seed " + place.seed() + " at " + place.site() + ": "
                    + place.flaws().stream().limit(5).toList());
            distances.add(Math.hypot(place.site().x(), place.site().z()));
            banks.add(place.bank());
            slopes.add(place.steepest());
            rivers.add(place.site().river());
        });
        q.server(() -> {
            for (long seed : ONCE_WRONG) {
                Climate.Sampler sampler = worlds.apply(seed).sampler();
                fallback(GielinorChart.of(sampler), sampler, seed);
            }
        });
        q.note("the middle of the ground is " + spread(distances) + " blocks from the origin in " + seeds.size() + " worlds, and the water "
                + spread(banks) + " from its side; the land around rises by " + spread(slopes) + " in " + STEP + " (least, median, 9 of 10, most)");
        QaServerContext.equal(rivers.size(), 4, "sides that the river is on in some world");
    }

    private static String spread(List<Double> values) {
        double[] sorted = values.stream().mapToDouble(value -> value).sorted().toArray();
        int last = sorted.length - 1;
        return Math.round(sorted[0]) + ", " + Math.round(sorted[last / 2]) + ", " + Math.round(sorted[last * 9 / 10]) + ", " + Math.round(sorted[last]);
    }

    private static Place survey(long seed, LongFunction<RandomState> worlds) {
        Climate.Sampler sampler = worlds.apply(seed).sampler();
        LumbridgeSite site = Objects.requireNonNull(LumbridgeSite.of(sampler), "no ground for the castle");
        List<String> flaws = new ArrayList<>();
        if (!site.equals(LumbridgeSite.of(worlds.apply(seed).sampler()))) {
            flaws.add("the same seed has another place the next time");
        }
        if (Math.hypot(site.x(), site.z()) > FARTHEST || site.covers(0, 0, ARRIVAL)) {
            flaws.add("it is too far from the origin or too close");
        }
        for (int i = 0; i < 4 * HALF * HALF / (STEP * STEP); i++) {
            int x = site.x() - HALF + i * STEP % (2 * HALF);
            int z = site.z() - HALF + i * STEP / (2 * HALF) * STEP;
            double height = GielinorMap.height(x, z, sampler);
            if (Math.abs(height - GROUND - 0.5) > 0.01 || GielinorMap.biome(x, z, sampler) != GielinorBiome.MISTHALIN_PLAINS) {
                flaws.add(GielinorMap.biome(x, z, sampler).path() + " at height " + height + " at " + x + ", " + z);
            }
        }
        river(site, GielinorChart.of(sampler), flaws);
        ownLand(site, sampler, flaws);
        double steepest = steep(site, sampler, flaws);
        return new Place(seed, site, bank(site, sampler, flaws), steepest, flaws);
    }

    /** On the map, whatever the terrain makes of it: the Lum comes close to every place on the side, and enough of it is outside the square. */
    private static void river(LumbridgeSite site, GielinorChart chart, List<String> flaws) {
        for (int along = -HALF; along <= HALF; along += STEP) {
            int shore = 0;
            while (shore <= LONGEST_BANK && !isLum(site, along, shore, chart)) {
                shore++;
            }
            int across = 0;
            while (across <= LUM_LEFT && isLum(site, along, shore + across, chart)) {
                across++;
            }
            if (shore > LONGEST_BANK || across <= LUM_LEFT) {
                flaws.add("the Lum is " + across + " blocks wide, " + shore + " blocks before the side and " + along + " from its middle");
            }
        }
    }

    private static boolean isLum(LumbridgeSite site, int along, int before, GielinorChart chart) {
        Direction river = site.river();
        int out = HALF + before;
        return chart.lum(site.x() + river.getStepX() * out + (river.getStepX() == 0 ? along : 0),
                site.z() + river.getStepZ() * out + (river.getStepZ() == 0 ? along : 0)) < LUM;
    }

    /** No other land comes close, on any side. */
    private static void ownLand(LumbridgeSite site, Climate.Sampler sampler, List<String> flaws) {
        int most = HALF + OWN_LAND;
        for (int dx = -most; dx <= most; dx += most / 4) {
            for (int dz = -most; dz <= most; dz += most / 4) {
                GielinorBiome biome = GielinorMap.biome(site.x() + dx, site.z() + dz, sampler);
                if (!OWN.contains(biome)) {
                    flaws.add(biome.path() + " is " + dx + ", " + dz + " from the middle");
                }
            }
        }
    }

    /** No wall stands around the ground. */
    private static double steep(LumbridgeSite site, Climate.Sampler sampler, List<String> flaws) {
        int side = 2 * (HALF + AROUND) / STEP + 1;
        double[] heights = new double[side * side];
        double steepest = 0;
        for (int i = 0; i < heights.length; i++) {
            int x = site.x() - HALF - AROUND + i % side * STEP;
            int z = site.z() - HALF - AROUND + i / side * STEP;
            // Nobody sees what is below the water.
            heights[i] = Math.max(WATER, GielinorMap.height(x, z, sampler));
            double west = i % side == 0 ? heights[i] : heights[i - 1];
            double north = i < side ? heights[i] : heights[i - side];
            double rise = Math.max(Math.abs(heights[i] - west), Math.abs(heights[i] - north));
            steepest = Math.max(steepest, rise);
            if (rise > STEEPEST) {
                flaws.add("a rise of " + rise + " at " + x + ", " + z);
            }
        }
        return steepest;
    }

    /** How far the water is from the side of the square, on average. There has to be a river of some width. */
    private static double bank(LumbridgeSite site, Climate.Sampler sampler, List<String> flaws) {
        int sum = 0;
        for (int along = -HALF; along < HALF; along += STEP) {
            int bank = 0;
            while (bank < LONGEST_BANK && !isWet(site, along, bank, sampler)) {
                bank++;
            }
            int across = 0;
            while (across < RIVER && isWet(site, along, bank + across, sampler)) {
                across++;
            }
            if (across < RIVER) {
                flaws.add("no river " + bank + " blocks before the side, " + along + " blocks from its middle");
            }
            sum += bank;
        }
        double mean = (double) sum * STEP / (2 * HALF);
        if (mean > BANK) {
            flaws.add("the water is " + mean + " blocks away");
        }
        return mean;
    }

    private static boolean isWet(LumbridgeSite site, int along, int before, Climate.Sampler sampler) {
        BlockPos place = before(site, along, before);
        return GielinorMap.height(place.getX(), place.getZ(), sampler) < WATER + 0.5;
    }

    /** So many blocks out of the side by the river, and so many along it from its middle. */
    private static BlockPos before(LumbridgeSite site, int along, int before) {
        Direction river = site.river();
        // The highest column inside is one closer to the middle than the lowest.
        int out = HALF + before - (river.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : -1);
        return new BlockPos(site.x() + river.getStepX() * out + (river.getStepX() == 0 ? along : 0), 0,
                site.z() + river.getStepZ() * out + (river.getStepZ() == 0 ? along : 0));
    }

    /** What a map without a good bank would get, on maps that have one: still dry land of Misthalin's, close by. */
    private static void fallback(GielinorChart chart, Climate.Sampler sampler, long seed) throws ReflectiveOperationException {
        Object atlas = QaReflect.get(chart, "atlas");
        Constructor<?> sites = Class.forName(LumbridgeSite.class.getName() + "s").getDeclaredConstructor(atlas.getClass());
        sites.setAccessible(true);
        LumbridgeSite site = (LumbridgeSite) QaReflect.call(sites.newInstance(atlas), "fallback");
        List<String> flaws = new ArrayList<>();
        ownLand(site, sampler, flaws);
        for (int i = 0; i < 4 * HALF * HALF / (STEP * STEP); i++) {
            int x = site.x() - HALF + i * STEP % (2 * HALF);
            int z = site.z() - HALF + i * STEP / (2 * HALF) * STEP;
            int inside = HALF - (x - site.x()) * site.river().getStepX() - (z - site.z()) * site.river().getStepZ();
            if (inside > BANK_INSIDE && chart.lum(x, z) < LUM) {
                flaws.add("water at " + x + ", " + z);
            }
        }
        QaServerContext.check(flaws.isEmpty() && Math.hypot(site.x(), site.z()) <= FARTHEST && !site.covers(0, 0, ARRIVAL),
                "with seed " + seed + ", the least bad place is " + site + ": " + flaws.stream().limit(5).toList());
    }

    // ---- Real ground, with the 3D noise and all caves ----

    /** In several worlds: the terrain as it generates is flat in every column, and no cave or ravine opens it. */
    static void ground(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        int[] dug = new int[1];
        QaWork.inOrder(q, Arrays.stream(DUG).boxed().toList(), seed -> new Terrain(level, worlds.apply(seed), seed).look(), found -> {
            QaServerContext.check(found.flaws().isEmpty(), "with seed " + found.seed() + ": " + found.flaws().stream().limit(5).toList());
            dug[0] += found.dug();
            q.note("seed " + found.seed() + ": " + found.site());
        });
        q.note("caves have dug " + dug[0] + " blocks below and beside the ground of " + DUG.length + " worlds");
        QaServerContext.check(dug[0] >= LEAST_DUG, "caves have only dug " + dug[0] + " blocks, so nothing kept them off");
    }

    private record Found(long seed, LumbridgeSite site, int dug, List<String> flaws) {
    }

    /** The chunks around the place in a world that is not open, up to the caves. */
    private static final class Terrain {
        private final ServerLevel level;
        private final NoiseBasedChunkGenerator generator;
        private final RandomState state;
        private final long seed;
        private final LumbridgeSite site;
        private final List<String> flaws = new ArrayList<>();
        private int dug;

        Terrain(ServerLevel level, RandomState state, long seed) {
            this.level = level;
            this.generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
            this.state = state;
            this.seed = seed;
            this.site = Objects.requireNonNull(LumbridgeSite.of(state.sampler()));
        }

        Found look() {
            for (int chunkX = site.x() - HALF - RIVER_CAVE_MARGIN >> 4; chunkX <= site.x() + HALF + RIVER_CAVE_MARGIN - 1 >> 4; chunkX++) {
                for (int chunkZ = site.z() - HALF - RIVER_CAVE_MARGIN >> 4; chunkZ <= site.z() + HALF + RIVER_CAVE_MARGIN - 1 >> 4; chunkZ++) {
                    look(new ChunkPos(chunkX, chunkZ));
                }
            }
            return new Found(seed, site, dug, flaws);
        }

        private void look(ChunkPos at) {
            ProtoChunk chunk = fill(at);
            carve(chunk);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 256; i++) {
                int x = at.getMinBlockX() + i % 16;
                int z = at.getMinBlockZ() + i / 16;
                boolean inside = site.covers(x, z, 0);
                boolean beside = site.covers(x, z, CAVE_MARGIN) || isBeforeRiver(x, z);
                for (int y = 1; y <= GROUND + CARVED; y++) {
                    BlockState block = chunk.getBlockState(pos.set(x, y, z));
                    boolean hole = block.is(Blocks.CAVE_AIR) || block.is(Blocks.LAVA);
                    dug += hole ? 1 : 0;
                    boolean wrong = inside ? block.is(Blocks.STONE) != y <= GROUND : beside && hole;
                    if (wrong && y >= CELLAR) {
                        flaws.add(QaServerContext.id(block) + " at " + x + ", " + y + ", " + z);
                    }
                }
            }
        }

        /** Whether a column is below what stands between the square and the river. */
        private boolean isBeforeRiver(int x, int z) {
            int back = CAVE_MARGIN - RIVER_CAVE_MARGIN;
            return site.covers(x + back * site.river().getStepX(), z + back * site.river().getStepZ(), CAVE_MARGIN);
        }

        /** The generator's own columns, which have the 3D noise in them. What hangs over the square is wrong, and caves need no more than the rest. */
        private ProtoChunk fill(ChunkPos at) {
            RegistryAccess registries = level.registryAccess();
            //? if >=26.1 {
            ProtoChunk chunk = new ProtoChunk(at, UpgradeData.EMPTY, level, PalettedContainerFactory.create(registries), null);
            //?} else {
            /*ProtoChunk chunk = new ProtoChunk(at, UpgradeData.EMPTY, level, registries.registryOrThrow(Registries.BIOME), null);
            *///?}
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 256; i++) {
                int x = at.getMinBlockX() + i % 16;
                int z = at.getMinBlockZ() + i / 16;
                NoiseColumn column = generator.getBaseColumn(x, z, level, state);
                for (int y = 0; y <= GROUND + CARVED; y++) {
                    set(chunk, pos.set(x, y, z), column.getBlock(y));
                }
                for (int y = GROUND + CARVED + 1; y <= GROUND + OVERHANG && site.covers(x, z, 0); y++) {
                    if (!column.getBlock(y).isAir()) {
                        flaws.add(QaServerContext.id(column.getBlock(y)) + " above the ground at " + x + ", " + y + ", " + z);
                    }
                }
            }
            return chunk;
        }

        private static void set(ProtoChunk chunk, BlockPos pos, BlockState block) {
            //? if >=26.1 {
            chunk.setBlockState(pos, block);
            //?} else {
            /*chunk.setBlockState(pos, block, false);
            *///?}
        }

        /** As the game does it: every carver of every chunk from which a cave could come. */
        private void carve(ProtoChunk chunk) {
            CarvingContext context = new CarvingContext(generator, level.registryAccess(), level, null, state,
                    generator.generatorSettings().value().surfaceRule());
            CarvingMask mask = new CarvingMask(level.getHeight(), 0);
            WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
            for (int i = 0; i < (2 * CAVES + 1) * (2 * CAVES + 1); i++) {
                int startX = (chunk.getPos().getMinBlockX() >> 4) + i % (2 * CAVES + 1) - CAVES;
                int startZ = (chunk.getPos().getMinBlockZ() >> 4) + i / (2 * CAVES + 1) - CAVES;
                int index = 0;
                for (Holder<ConfiguredWorldCarver<?>> carver : carvers()) {
                    random.setLargeFeatureSeed(seed + index++, startX, startZ);
                    if (carver.value().isStartChunk(random)) {
                        carver.value().carve(context, chunk, any -> null, random, null, new ChunkPos(startX, startZ), mask);
                    }
                }
            }
        }

        private Iterable<Holder<ConfiguredWorldCarver<?>>> carvers() {
            BlockPos middle = site.middle();
            var biome = generator.getBiomeSource().getNoiseBiome(middle.getX() >> 2, middle.getY() >> 2, middle.getZ() >> 2, state.sampler());
            //? if >=26.1 {
            return generator.getBiomeGenerationSettings(biome).getCarvers();
            //?} else {
            /*return generator.getBiomeGenerationSettings(biome).getCarvers(net.minecraft.world.level.levelgen.GenerationStep.Carving.AIR);
            *///?}
        }
    }

    // ---- Finished chunks of the open world ----

    /** With surface, lakes, ores and plants, all around the castle and its path to the river: grass or flowers on level soil, no tree, no water and no hole, and the river beside it. */
    static void finished(QaServerContext q) {
        q.server(() -> {
            onlyInGielinor(q.minecraftServer().getAllLevels());
            return true;
        });
        LumbridgeSite site = q.server(() -> Objects.requireNonNull(LumbridgeSite.find(GielinorMap.level(q))));
        try (GielinorChunks ignored = GielinorChunks.finished(q, new GielinorMap.Spot(site.x(), site.z()), HALF + LONGEST_BANK)) {
            BoundingBox castle = q.server(() -> LumbridgeCastle.find(GielinorMap.level(q)).box());
            LumbridgeBridge bridge = q.server(() -> LumbridgeBridge.find(GielinorMap.level(q)));
            BiPredicate<Integer, Integer> isBuilt = (x, z) -> castle.intersects(x, z, x, z) || bridge.covers(x, z);
            List<String> flaws = q.server(() -> flaws(GielinorMap.level(q), site, isBuilt));
            QaServerContext.check(flaws.isEmpty(), flaws.size() + " flaws at " + site + ": " + flaws.stream().limit(5).toList());
            int[] shore = q.server(() -> shore(GielinorMap.level(q), site, isBuilt));
            q.note("the ground is at " + site + ", and " + shore[0] + " of " + shore[2] + " columns along it, beside the castle and the bridge or dock, have water within " + LONGEST_BANK
                    + " blocks, " + shore[1] + " on average");
            QaServerContext.check(shore[2] >= FREE_SHORE && shore[0] == shore[2] && shore[1] <= BANK, "the water is too far from the side");
        }
    }

    /** Every other dimension has no such place, and says so without failing. */
    private static void onlyInGielinor(Iterable<ServerLevel> levels) {
        int others = 0;
        for (ServerLevel level : levels) {
            if (level.dimension() != GielinorWorld.GIELINOR) {
                Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
                QaServerContext.check(LumbridgeSite.find(level) == null && LumbridgeSite.of(sampler) == null,
                        "ground for the castle in " + level.dimension());
                others++;
            }
        }
        QaServerContext.check(others >= 1, "no dimension besides Gielinor");
    }

    private static List<String> flaws(ServerLevel level, LumbridgeSite site, BiPredicate<Integer, Integer> isBuilt) {
        List<String> flaws = new ArrayList<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 4 * HALF * HALF; i++) {
            int x = site.x() - HALF + i % (2 * HALF);
            int z = site.z() - HALF + i / (2 * HALF);
            if (isBuilt.test(x, z)) {
                continue;
            }
            for (int y = CELLAR; y <= GROUND; y++) {
                BlockState block = level.getBlockState(pos.set(x, y, z));
                if (!block.isCollisionShapeFullBlock(level, pos) || block.is(BlockTags.LOGS)) {
                    flaws.add(QaServerContext.id(block) + " at " + x + ", " + y + ", " + z);
                }
            }
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            if (top != GROUND) {
                flaws.add(QaServerContext.id(level.getBlockState(pos.set(x, top, z))) + " on top at " + x + ", " + top + ", " + z);
            }
        }
        return flaws;
    }

    /** How many columns along the side have the river before them, how far it is on average, and how many there are without those that are built on. */
    private static int[] shore(ServerLevel level, LumbridgeSite site, BiPredicate<Integer, Integer> isBuilt) {
        int columns = 0;
        int reached = 0;
        int sum = 0;
        for (int along = -HALF; along < HALF; along++) {
            BlockPos side = before(site, along, 0);
            if (isBuilt.test(side.getX(), side.getZ())) {
                continue;
            }
            columns++;
            for (int bank = 0; bank < LONGEST_BANK; bank++) {
                if (level.getBlockState(before(site, along, bank).atY(WATER)).getFluidState().is(FluidTags.WATER)) {
                    reached++;
                    sum += bank;
                    break;
                }
            }
        }
        return new int[] {reached, reached == 0 ? 0 : Math.round((float) sum / reached), columns};
    }
}
