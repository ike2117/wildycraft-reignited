package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import io.github.ike2117.wildycraft.world.GielinorChart;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.feature.TrollRock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.LongFunction;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** Where Gielinor meets the sea: islands, the sea itself, cliffs over it, and the wet part of Fossil Island. */
final class GielinorShoreTests {
    /** In the first of them someone once found dry sand below Troll Country, in the biome of the sea. */
    private static final long DRY_SEED = -5_231_984_226_582_135_237L;
    private static final long[] SEA_SEEDS = {DRY_SEED, 0, 1, 2, 42};
    private static final int SEA_REACH = 2800;
    private static final int SEA_STEP = 40;
    /** The Y of the highest block of water. */
    private static final int WATER = 62;

    private static final int ISLAND_SEEDS = 16;
    private static final int ISLAND_REACH = 3600;
    private static final int ISLAND_STEP = 24;
    /** Anything smaller is an islet off the shore of one, in samples. Each part has so many percent of an island at the least. */
    private static final int ISLET = 60;
    private static final int LEAST_PART = 10;
    /** So many percent of an island are patches of one part in another, on average. With lines for borders there would be none. */
    private static final int LEAST_MIXED = 8;
    private static final int MOST_MIXED = 30;
    /** From one island's middle to the next, give or take a block, and how far they are looked for, at places so many blocks apart. */
    private static final int ISLANDS_APART = 2998;
    private static final int SPREAD_REACH = 9000;
    private static final int SPREAD_STEP = 600;

    private static final int COASTS = 3;
    private static final int CLIFF_CHUNKS = 10;
    /** A wall is higher than this. A boulder may lie on top of it, but is not. */
    private static final int BOULDER = 6;
    private static final int ENOUGH_WALLS = 300;
    /** Where less of the ground's shape than this is Troll Country's, the walls are those of the land beside it. */
    private static final double TROLL_GROUND = 0.1;
    /** One block in this many may be of something else, as where a boulder has rolled against a wall or a beach begins. */
    private static final int STRAY = 150;
    /** What the ground is made of without the bands. Ore, water and what grew there may be in a wall. */
    private static final Set<Block> PLAIN = Set.of(Blocks.STONE, Blocks.TUFF, Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.DRIPSTONE_BLOCK,
            Blocks.DIRT, Blocks.GRASS_BLOCK, Blocks.COARSE_DIRT, Blocks.SAND, Blocks.SANDSTONE, Blocks.GRAVEL, Blocks.SNOW_BLOCK);

    private static final List<GielinorBiome> PARTS =
            List.of(GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_VALLEY);
    private static final int PART_CHUNKS = 10;
    private static final String TOTAL = "columns";
    private static final String WET = "wet";

    private GielinorShoreTests() {
    }

    // ---- The sea ----

    /** Where the biome is the sea or a river there is water, also below high mountains. Seen once with dry sand up to Y 77. */
    static void drySea(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        int[] seen = new int[1];
        QaWork.inOrder(q, LongStream.of(SEA_SEEDS).boxed().toList(), seed -> sea(level, worlds.apply(seed), seed), found -> {
            seen[0] += found.columns();
            QaServerContext.check(found.dry().isEmpty(), found.dry().size() + " dry places in the sea with seed " + found.seed() + ": "
                    + found.dry().stream().limit(5).toList());
        });
        q.note(seen[0] + " places in seas and rivers have water");
        QaServerContext.check(seen[0] > 10_000, "only " + seen[0] + " places in the sea");
    }

    private record Sea(long seed, int columns, List<String> dry) {
    }

    private static Sea sea(ServerLevel level, RandomState state, long seed) {
        List<String> dry = new ArrayList<>();
        int columns = 0;
        for (int x = -SEA_REACH; x <= SEA_REACH; x += SEA_STEP) {
            for (int z = -SEA_REACH; z <= SEA_REACH; z += SEA_STEP) {
                columns += wet(level, state, x, z, dry);
            }
        }
        return new Sea(seed, columns, dry);
    }

    /** Looks at one column if its biome is water, and returns how many that were. */
    private static int wet(ServerLevel level, RandomState state, int x, int z, List<String> dry) {
        GielinorBiome biome = GielinorMap.biome(x, z, state.sampler());
        if (biome != GielinorBiome.GIELINOR_OCEAN && biome != GielinorBiome.GIELINOR_RIVER) {
            return 0;
        }
        int top = level.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state) - 1;
        if (top > WATER) {
            dry.add(biome.path() + " with ground at " + x + ", " + top + ", " + z + " beside "
                    + GielinorBiomeSource.region(QuartPos.fromBlock(x), QuartPos.fromBlock(z), state.sampler()).path());
        }
        return 1;
    }

    private record Island(long seed, int x, int z, double width, double mixed, String flaw) {
    }

    /** In any world, Fossil Islands have nothing but sea around them, and each has three large parts, which mix where they meet. */
    static void islands(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        List<Island> all = new ArrayList<>();
        QaWork.inOrder(q, LongStream.range(0, ISLAND_SEEDS).boxed().toList(), seed -> islands(worlds.apply(seed).sampler(), seed), all::addAll);
        q.note(all.size() + " Fossil Islands in " + ISLAND_SEEDS + " worlds: " + all.stream().map(island -> Math.round(island.width())).toList()
                + " blocks wide");
        double mixed = all.stream().mapToDouble(Island::mixed).average().orElseThrow();
        q.note(Math.round(mixed) + "% of an island are patches of one part in another");
        QaServerContext.check(mixed >= LEAST_MIXED && mixed <= MOST_MIXED, mixed + "% of an island are patches of one part in another");
        List<Island> wrong = all.stream().filter(island -> !island.flaw().isEmpty()).toList();
        QaServerContext.check(wrong.isEmpty(), "islands that are not as they should be: " + wrong);
        QaServerContext.check(all.size() >= ISLAND_SEEDS, "only " + all.size() + " islands in " + ISLAND_SEEDS + " worlds");
        int[] spread = new int[1];
        QaWork.inOrder(q, LongStream.range(0, ISLAND_SEEDS).boxed().toList(), seed -> spread(worlds, seed), count -> spread[0] += count);
        q.note(spread[0] + " islands within " + SPREAD_REACH + " blocks in all of these worlds, none within " + ISLANDS_APART + " of another");
    }

    /** No island is close to another, and they are the same whichever part of a world is asked for first. */
    private static int spread(LongFunction<RandomState> worlds, long seed) {
        Set<BlockPos> middles = middles(GielinorChart.of(worlds.apply(seed).sampler()), 1);
        QaServerContext.equal(middles(GielinorChart.of(worlds.apply(seed).sampler()), -1), middles, "the islands of seed " + seed + " from the other side");
        for (BlockPos one : middles) {
            for (BlockPos other : middles) {
                double away = Math.sqrt(one.distSqr(other));
                QaServerContext.check(one.equals(other) || away >= ISLANDS_APART, "islands at " + one + " and " + other + " with seed " + seed + ", " + away + " blocks apart");
            }
        }
        return middles.size();
    }

    private static Set<BlockPos> middles(GielinorChart chart, int way) {
        Set<BlockPos> found = new HashSet<>();
        for (int x = -SPREAD_REACH; x <= SPREAD_REACH; x += SPREAD_STEP) {
            for (int z = -SPREAD_REACH; z <= SPREAD_REACH; z += SPREAD_STEP) {
                BlockPos middle = chart.fossilIsland(way * x, way * z);
                if (middle != null) {
                    found.add(middle);
                }
            }
        }
        return found;
    }

    private static List<Island> islands(Climate.Sampler sampler, long seed) {
        LandGrid grid = LandGrid.of(sampler, ISLAND_REACH, ISLAND_STEP);
        GielinorChart chart = GielinorChart.of(sampler);
        List<Island> found = new ArrayList<>();
        for (LandGrid.Area area : grid.areas()) {
            if (area.land() != GielinorBiome.FOSSIL_MUSHROOM_FOREST || area.open() || area.places().size() < ISLET) {
                continue;
            }
            Map<GielinorBiome, Integer> parts = new EnumMap<>(GielinorBiome.class);
            String flaw = "";
            int mixed = 0;
            for (int place : area.places()) {
                GielinorBiome beyond = grid.beyond(place);
                flaw = beyond == null || beyond == GielinorBiome.GIELINOR_OCEAN ? flaw : "joined to " + beyond.path();
                GielinorBiome part = GielinorBiomeSource.region(QuartPos.fromBlock(grid.x(place)), QuartPos.fromBlock(grid.z(place)), sampler);
                parts.merge(part, 1, Integer::sum);
                mixed += chart.blended(grid.x(place), grid.z(place)) == part ? 0 : 1;
            }
            boolean whole = PARTS.stream().allMatch(part -> parts.getOrDefault(part, 0) * 100 >= area.places().size() * LEAST_PART);
            int first = area.places().get(0);
            found.add(new Island(seed, grid.x(first), grid.z(first), grid.width(area), 100.0 * mixed / area.places().size(),
                    whole ? flaw : flaw + " parts " + parts));
        }
        return found;
    }

    // ---- Cliffs ----

    /**
     * No band of Troll Country's rock stops in the middle of a wall. That was so wherever a part of a mountain's face was in the
     * biome of the sea, and in walls that stand in water. So this looks at every wall of that land, whatever its biome and however high.
     */
    static void trollBands(QaServerContext q) {
        Map<String, Integer> broken = new TreeMap<>();
        List<String> places = new ArrayList<>();
        int[] counts = new int[2];
        for (GielinorMap.Spot middle : cliffs(GielinorMap.known(q))) {
            for (int i = 0; i < CLIFF_CHUNKS * CLIFF_CHUNKS; i++) {
                int chunkX = (middle.x() >> 4) + i % CLIFF_CHUNKS - CLIFF_CHUNKS / 2;
                int chunkZ = (middle.z() >> 4) + i / CLIFF_CHUNKS - CLIFF_CHUNKS / 2;
                q.server(() -> walls(GielinorMap.level(q), chunkX, chunkZ, counts, broken, places));
            }
        }
        q.note(counts[0] + " blocks of " + counts[1] + " columns of wall are in their band");
        QaServerContext.check(counts[1] >= ENOUGH_WALLS, "only " + counts[1] + " columns of wall");
        int all = broken.values().stream().mapToInt(Integer::intValue).sum();
        QaServerContext.check(all * STRAY < counts[0], "in walls and not in their band: " + broken + ", as at " + places);
    }

    /** The middle of Troll Country, and places on its coasts if the world has any. */
    private static List<GielinorMap.Spot> cliffs(GielinorMap map) {
        List<GielinorMap.Spot> cliffs = new ArrayList<>(map.coasts(GielinorBiome.TROLL_COUNTRY, COASTS, 16.0 * CLIFF_CHUNKS));
        cliffs.add(map.inside(GielinorBiome.TROLL_COUNTRY));
        return cliffs;
    }

    private static void walls(ServerLevel level, int chunkX, int chunkZ, int[] counts, Map<String, Integer> broken, List<String> places) {
        for (int i = 0; i < 9; i++) {
            level.getChunk(chunkX + i % 3 - 1, chunkZ + i / 3 - 1);
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int column = 0; column < 256; column++) {
            int x = (chunkX << 4) + (column & 15);
            int z = (chunkZ << 4) + (column >> 4);
            int top = ground(level, x, z);
            int foot = foot(level, x, z, top);
            if (top - foot <= BOULDER + 1 || GielinorBiomeSource.share(level, GielinorBiome.TROLL_COUNTRY.key(), x, z) < TROLL_GROUND) {
                continue;
            }
            counts[1]++;
            // The lowest block may have been in the ground when the bands were laid, before a plant or a boulder came to stand beside it.
            for (int y = foot + 2; y <= top - BOULDER; y++) {
                BlockState state = level.getBlockState(pos.set(x, y, z));
                boolean banded = state.equals(TrollRock.at(x, y, z));
                counts[0] += banded ? 1 : 0;
                if (!banded && PLAIN.contains(state.getBlock())) {
                    broken.merge(QaServerContext.id(state) + " in " + QaServerCompat.path(level.getBiome(pos).unwrapKey().orElseThrow()), 1, Integer::sum);
                    if (places.size() < 8) {
                        places.add(pos.toShortString() + " from " + foot + " to " + top);
                    }
                }
            }
        }
    }

    /** The lowest ground beside a column, or the water that covers it. */
    private static int foot(ServerLevel level, int x, int z, int top) {
        int foot = top;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            foot = Math.min(foot, ground(level, x + side.getStepX(), z + side.getStepZ()));
        }
        return Math.max(foot, WATER);
    }

    /** The Y of the ground below trees, which have no roots in it. Powder snow hides a wall as the ground does. */
    private static int ground(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        for (int y = top; y > 0; y--) {
            BlockState state = level.getBlockState(pos.setY(y));
            if (GroundBlocks.isEarth(state) || state.is(Blocks.POWDER_SNOW)) {
                return y;
            }
        }
        return 0;
    }

    // ---- Fossil Island ----

    /**
     * The tar swamp is wet, and what grows there is not burnt. Each part of the island has its own plants, and none has the sand
     * of the coast.
     */
    static void fossilParts(QaServerContext q) {
        Map<GielinorBiome, Map<String, Integer>> all = new EnumMap<>(GielinorBiome.class);
        for (GielinorBiome part : PARTS) {
            GielinorMap.Spot spot = GielinorMap.known(q).inside(part);
            Map<String, Integer> found = all.computeIfAbsent(part, any -> new TreeMap<>());
            for (int i = 0; i < PART_CHUNKS * PART_CHUNKS; i++) {
                int chunkX = (spot.x() >> 4) + i % PART_CHUNKS - PART_CHUNKS / 2;
                int chunkZ = (spot.z() >> 4) + i / PART_CHUNKS - PART_CHUNKS / 2;
                q.server(() -> count(GielinorMap.level(q).getChunk(chunkX, chunkZ), part, found));
            }
            q.note(part.path() + ": " + found);
            QaServerContext.check(found.getOrDefault("sand", 0) * STRAY < found.get(TOTAL), found.get("sand") + " sand on the ground of " + part.path());
            QaServerContext.equal(found.getOrDefault("charred_log", 0), 0, "charred logs in " + part.path());
        }
        Map<String, Integer> swamp = all.get(GielinorBiome.FOSSIL_TAR_SWAMP);
        int wet = 100 * swamp.getOrDefault(WET, 0) / swamp.get(TOTAL);
        q.note(wet + "% of the tar swamp is under water");
        QaServerContext.check(wet >= 20 && wet <= 70, wet + "% of the tar swamp is under water");
        for (String block : List.of("bone_block", "terracotta_mushroom_cap", "bleached_log", "mud")) {
            QaServerContext.check(swamp.getOrDefault(block, 0) > 20, "only " + swamp.get(block) + " " + block + " in the tar swamp");
        }
        only(all, "bone_block", GielinorBiome.FOSSIL_TAR_SWAMP);
        only(all, "oak_log", GielinorBiome.FOSSIL_VALLEY);
        only(all, "mushroom_stem", GielinorBiome.FOSSIL_MUSHROOM_FOREST);
    }

    /** What stands in one part may be on the edge of a patch, and lean over into the next part. */
    private static void only(Map<GielinorBiome, Map<String, Integer>> all, String block, GielinorBiome home) {
        int there = all.get(home).getOrDefault(block, 0);
        all.forEach((part, found) -> QaServerContext.check(part == home ? there > 20 : found.getOrDefault(block, 0) * 10 < there,
                found.getOrDefault(block, 0) + " " + block + " in " + part.path() + " and " + there + " in " + home.path()));
    }

    /** All blocks from the ground up in the columns of one biome. */
    private static void count(LevelChunk chunk, GielinorBiome part, Map<String, Integer> found) {
        BlockPos corner = chunk.getPos().getWorldPosition();
        for (int column = 0; column < 256; column++) {
            int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, column & 15, column >> 4);
            BlockPos.MutableBlockPos pos = corner.offset(column & 15, top, column >> 4).mutable();
            if (!chunk.getNoiseBiome(QuartPos.fromBlock(pos.getX()), 16, QuartPos.fromBlock(pos.getZ())).is(part.key())) {
                continue;
            }
            found.merge(TOTAL, 1, Integer::sum);
            boolean ground = false;
            for (int y = top; y > 50 && !ground; y--) {
                BlockState state = chunk.getBlockState(pos.setY(y));
                boolean water = state.is(Blocks.WATER);
                ground = water || GroundBlocks.isEarth(state);
                if (!state.isAir()) {
                    found.merge(water ? WET : QaServerContext.id(state).replaceAll(".*:", ""), 1, Integer::sum);
                }
            }
        }
    }

    /** The pools of the swamp stay where they are: no water has air beside or below it, but where a cave was dug into a bank. */
    static void tarStays(QaServerContext q) {
        GielinorMap.Spot spot = GielinorMap.known(q).inside(GielinorBiome.FOSSIL_TAR_SWAMP);
        List<String> open = new ArrayList<>();
        int[] seen = new int[1];
        for (int chunk : IntStream.range(0, PART_CHUNKS * PART_CHUNKS).toArray()) {
            q.server(() -> open(GielinorMap.level(q), (spot.x() >> 4) + chunk % PART_CHUNKS - PART_CHUNKS / 2,
                    (spot.z() >> 4) + chunk / PART_CHUNKS - PART_CHUNKS / 2, open, seen));
        }
        q.note(seen[0] + " blocks of water at the top of the tar swamp lie still");
        QaServerContext.check(seen[0] > 1000, "only " + seen[0] + " blocks of water in the tar swamp");
        QaServerContext.check(open.isEmpty(), open.size() + " ways out for the water of the tar swamp: " + open.stream().limit(8).toList());
    }

    private static void open(ServerLevel level, int chunkX, int chunkZ, List<String> open, int[] seen) {
        for (int i = 0; i < 9; i++) {
            level.getChunk(chunkX + i % 3 - 1, chunkZ + i / 3 - 1);
        }
        for (BlockPos pos : BlockPos.betweenClosed(chunkX << 4, WATER - 6, chunkZ << 4, (chunkX << 4) + 15, WATER + 8, (chunkZ << 4) + 15)) {
            if (!level.getBlockState(pos).is(Blocks.WATER)) {
                continue;
            }
            seen[0]++;
            for (Direction side : Direction.values()) {
                if (side != Direction.UP && level.getBlockState(pos.relative(side)).is(Blocks.AIR)) {
                    open.add(side.getName() + " of " + pos.toShortString());
                }
            }
        }
    }
}
