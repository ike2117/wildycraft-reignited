package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.world.GielinorBiome.FOSSIL_MUSHROOM_FOREST;
import static io.github.ike2117.wildycraft.world.GielinorBiome.FOSSIL_TAR_SWAMP;
import static io.github.ike2117.wildycraft.world.GielinorBiome.FOSSIL_VALLEY;
import static io.github.ike2117.wildycraft.world.GielinorBiome.FREMENNIK_ICELANDS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.FREMENNIK_PEAKS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.GIELINOR_BEACH;
import static io.github.ike2117.wildycraft.world.GielinorBiome.GIELINOR_OCEAN;
import static io.github.ike2117.wildycraft.world.GielinorBiome.GIELINOR_RIVER;
import static io.github.ike2117.wildycraft.world.GielinorBiome.KANDARIN_WOODLANDS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.KARAMJA_JUNGLE;
import static io.github.ike2117.wildycraft.world.GielinorBiome.KARAMJA_VOLCANO;
import static io.github.ike2117.wildycraft.world.GielinorBiome.KHARIDIAN_DESERT;
import static io.github.ike2117.wildycraft.world.GielinorBiome.KHARIDIAN_OASIS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.MISTHALIN_PLAINS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.MISTHALIN_WOODS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.MORYTANIA_FOREST;
import static io.github.ike2117.wildycraft.world.GielinorBiome.MORYTANIA_SWAMP;
import static io.github.ike2117.wildycraft.world.GielinorBiome.TIRANNWN_FOREST;
import static io.github.ike2117.wildycraft.world.GielinorBiome.TROLL_COUNTRY;
import static io.github.ike2117.wildycraft.world.GielinorBiome.VARLAMORE_SAVANNAH;
import static io.github.ike2117.wildycraft.world.GielinorBiome.WILDERNESS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.WILDERNESS_VOLCANIC;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import io.github.ike2117.wildycraft.world.GielinorChart;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Gielinor in worlds of other seeds than the one the tests play in, without generating any chunks of them. */
final class GielinorSeedTests {
    /** The worlds on the two sheets of maps. */
    private static final long[] SHEET = {0, 42, 123, 2024, 31337, 987654321};
    private static final int NEAR_STEP = 28;
    private static final int FAR_STEP = 94;
    private static final int PANEL = GielinorMap.SIZE * 2;
    private static final int ACROSS = 3;
    private static final int QUART = 4;
    /** A height at which a step of Troll Country moves the ground. */
    private static final double STEPPED = 94;
    private static final int STEPS = 2800;
    private static final int STEPS_GRID = 20;
    /** With these, two parts of Troll Country once outweighed Misthalin beside them, and its ground had a trace of the steps. */
    private static final long[] ONCE_STEPPED = {102, 161, 172, 86};

    private static final int SEEDS = 48;
    private static final int QUICK_SEEDS = 8;
    /** All those that can border on Misthalin. */
    private static final List<GielinorBiome> GROUPS = List.of(TROLL_COUNTRY, FREMENNIK_ICELANDS, WILDERNESS, MORYTANIA_SWAMP,
            KANDARIN_WOODLANDS, TIRANNWN_FOREST, KHARIDIAN_DESERT, VARLAMORE_SAVANNAH);
    /** Those that are only ever islands of the map, and never part of the lands beyond. */
    private static final Set<GielinorBiome> OVERSEAS = EnumSet.of(KARAMJA_JUNGLE, KARAMJA_VOLCANO, FOSSIL_MUSHROOM_FOREST,
            FOSSIL_TAR_SWAMP, FOSSIL_VALLEY);
    /** No island of the map reaches this far from the origin. */
    private static final double BEYOND = 5000;
    private static final int FEWEST_NEIGHBOURS = 2;
    private static final int MOST_NEIGHBOURS = 5;
    /** Misthalin lies by the sea if this many blocks of its border are coast. */
    private static final int COAST = 400;
    /** Of eight, the sides on which the mainland goes on far behind Misthalin's neighbours. */
    private static final int OPEN_SIDES = 3;

    /**
     * What one seed gives, clockwise on a map from the east. On every version and with any other mods it has to stay this,
     * or the regions of existing worlds would move.
     */
    private static final long KNOWN_SEED = 5;
    private static final List<GielinorBiome> KNOWN_ORDER =
            List.of(KANDARIN_WOODLANDS, MORYTANIA_SWAMP, FREMENNIK_ICELANDS, TIRANNWN_FOREST, VARLAMORE_SAVANNAH);
    private static final double KNOWN_ANGLE = 102.6;
    /** What the maps of some seeds follow from. If these change, see GielinorAtlas.source. */
    private static final Map<Long, Long> FINGERPRINTS = Map.of(
            0L, -4677437881314361106L,
            7L, 2268185533693715252L,
            42L, 366019395231726233L,
            -1L, -5863972984618556427L,
            987654321L, 7224200149129314765L,
            Long.MIN_VALUE, -2283678320694762364L);

    /** Seeds that broke an earlier layout, and are now as good as any. With these Karamja was once joined to the mainland. */
    private static final long[] ONCE_JOINED = {4308, 23563, 23769, 26283};
    /** With these an islet of the Fremennik was once under water, or nearly nothing. */
    private static final long[] ONCE_DROWNED = {6080, 24576, 3822};
    /**
     * With these a crater of the Wilderness was once partly in another biome, which has no lava for it, and in one of them
     * the desert's tablelands reached into it. In the last three the borders' bends tore a crater apart or made a second
     * one, too shallow for lava.
     */
    private static final long[] ONCE_WITHOUT_LAVA = {192, 4690, 149, 1, 87, 89, 2, 72, 73};
    /**
     * With the first the Lum once ended inland, with the second six lands bordered on Misthalin, with the third Morytania did
     * without the Salve between them, and the fourth had an island in a ring of sea. The others broke early versions of
     * the rules that came of it. In the last six the plan had been right and the terrain was not: the Lum ended before it
     * reached the sea, the Salve and the border it is on were at sea, twice, and in three a part of the border had no Salve. Whatever
     * these worlds look like now, all have to keep the rules.
     */
    private static final long[] BORDERS = {10938, 3009, 929, 123, 46, 102, 115, 149, 207, 6662, 1754, 534, 32, 3106, 4793};
    private static final int MORE_BORDERS = 12;
    /** Two in the Wilderness and Karamja's, at the least: where the land is much distorted, one may appear twice. */
    private static final int CRATERS = 3;
    /** A crater is wider than the first and narrower than the second, in blocks and quarts. */
    private static final int CRATER_STEP = 28;
    private static final int CRATER = 40;
    /** Lava comes with the biomes of a chunk and those around it, so this many quarts around a crater have to be its own. */
    private static final int CRATER_MARGIN = 4;
    /** In at least one in five columns of a crater the lava has to be this deep. */
    private static final int LAVA_DEPTH = 10;
    private static final int DEEP_SHARE = 5;
    /** An island reaches no farther than this from its middle, in quarts. */
    private static final int ISLAND = 475;
    /** All of the map's islands have their middles within this distance along each axis, in blocks. */
    private static final int ISLANDS = 3500;

    private static final Set<GielinorBiome> COLD = EnumSet.of(FREMENNIK_ICELANDS, FREMENNIK_PEAKS, TROLL_COUNTRY);
    private static final Set<GielinorBiome> HOT =
            EnumSet.of(KHARIDIAN_DESERT, KHARIDIAN_OASIS, KARAMJA_JUNGLE, KARAMJA_VOLCANO, VARLAMORE_SAVANNAH);
    private static final Set<GielinorBiome> WET = EnumSet.of(GIELINOR_OCEAN, GIELINOR_RIVER, GIELINOR_BEACH);

    /** Farther from the origin than this, the map has little to say. */
    private static final double FAR = 3600;

    private GielinorSeedTests() {
    }

    static RandomState state(QaServerContext q, long seed) {
        return worlds(q).apply(seed);
    }

    /** Makes the noise of Gielinor in a world with any seed, on any thread. */
    static LongFunction<RandomState> worlds(QaServerContext q) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            NoiseGeneratorSettings settings =
                    ((NoiseBasedChunkGenerator) level.getChunkSource().getGenerator()).generatorSettings().value();
            HolderGetter<NormalNoise.NoiseParameters> noises = level.registryAccess().lookupOrThrow(Registries.NOISE);
            return seed -> RandomState.create(settings, noises, seed);
        });
    }

    private static List<Long> list(LongStream seeds) {
        return seeds.boxed().toList();
    }

    private static GielinorBiome region(int x, int z, Climate.Sampler sampler) {
        return GielinorBiomeSource.region(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler);
    }

    // ---- 48 worlds ----

    private record World(long seed, RandomState state, GielinorMainland mainland) {
    }

    /**
     * In any world, the origin is on dry land in Misthalin, two to five lands border on that, and the mainland goes on behind
     * them on several sides. Any land may be one of them but Karamja and Fossil Island,
     * and in some worlds the sea is.
     */
    static void anySeed(QaServerContext q) {
        FINGERPRINTS.forEach((seed, print) -> QaServerContext.equal(GielinorChart.of(state(q, seed).sampler()).seed(), print,
                "what the map of seed " + seed + " follows from"));
        Set<Set<GielinorBiome>> sets = new HashSet<>();
        Map<GielinorBiome, Integer> counts = new EnumMap<>(GielinorBiome.class);
        Map<GielinorBiome, Set<Integer>> quadrants = new EnumMap<>(GielinorBiome.class);
        int[] numbers = new int[MOST_NEIGHBOURS + 1];
        int[] coasts = new int[1];
        int seeds = q.spec.exhaustive() ? SEEDS : QUICK_SEEDS;
        LongFunction<RandomState> worlds = worlds(q);
        QaWork.inOrder(q, list(LongStream.range(0, seeds)), seed -> {
            RandomState state = worlds.apply(seed);
            return new World(seed, state, GielinorMainland.of(state.sampler()));
        }, world -> {
            long seed = world.seed();
            GielinorMainland mainland = world.mainland();
            origin(q, world.state(), seed);
            Map<GielinorBiome, Double> angles = mainland.neighbours();
            QaServerContext.check(angles.size() >= FEWEST_NEIGHBOURS && angles.size() <= MOST_NEIGHBOURS,
                    angles.keySet() + " border on Misthalin with seed " + seed);
            QaServerContext.check(mainland.openSides() >= OPEN_SIDES,
                    "the mainland goes on on only " + mainland.openSides() + " of eight sides with seed " + seed);
            if (seed == KNOWN_SEED) {
                known(angles);
            }
            numbers[angles.size()]++;
            coasts[0] += mainland.coast() >= COAST ? 1 : 0;
            sets.add(EnumSet.copyOf(angles.keySet()));
            angles.forEach((biome, angle) -> {
                counts.merge(biome, 1, Integer::sum);
                quadrants.computeIfAbsent(biome, any -> new HashSet<>()).add((int) (angle / (Math.PI / 2)));
            });
        });
        q.note(sets.size() + " sets of neighbours in " + seeds + " worlds. How often each land is one: " + counts);
        q.note("worlds by the number of neighbours, from 0: " + Arrays.toString(numbers) + "; Misthalin has a coast in " + coasts[0]);
        if (!q.spec.exhaustive()) {
            return;
        }
        QaServerContext.check(sets.size() >= 30, "only " + sets.size() + " sets of neighbours");
        for (int number = FEWEST_NEIGHBOURS; number <= MOST_NEIGHBOURS; number++) {
            QaServerContext.check(numbers[number] > 0, "no world with " + number + " neighbours of Misthalin");
        }
        QaServerContext.check(coasts[0] >= SEEDS / 5 && coasts[0] <= SEEDS - SEEDS / 5, "Misthalin has a coast in " + coasts[0] + " worlds");
        for (GielinorBiome biome : GROUPS) {
            int count = counts.getOrDefault(biome, 0);
            QaServerContext.check(count >= SEEDS / 8 && count <= SEEDS - SEEDS / 5, biome.path() + " borders on Misthalin in " + count);
            QaServerContext.check(quadrants.get(biome).size() >= 3, biome.path() + " is only ever in " + quadrants.get(biome));
        }
    }

    /** The borders of Misthalin from up close: how many there are, and the rivers, mountains and islands that go with them. */
    static void borders(QaServerContext q) {
        LongFunction<RandomState> worlds = worlds(q);
        List<Long> seeds = list(LongStream.concat(LongStream.of(BORDERS), LongStream.range(0, MORE_BORDERS)));
        QaWork.inOrder(q, seeds, seed -> Map.entry(seed, GielinorBorders.flaws(worlds.apply(seed).sampler())),
                world -> QaServerContext.check(world.getValue().isEmpty(), "with seed " + world.getKey() + ": " + world.getValue()));
    }

    private static void known(Map<GielinorBiome, Double> angles) {
        List<GielinorBiome> order = new ArrayList<>(angles.keySet());
        order.sort(Comparator.comparingDouble(angles::get));
        QaServerContext.equal(order, KNOWN_ORDER, "the lands around Misthalin with seed " + KNOWN_SEED);
        QaServerContext.near(Math.toDegrees(angles.get(order.get(0))), KNOWN_ANGLE, 6, "where the first is with seed " + KNOWN_SEED);
    }

    private static void origin(QaServerContext q, RandomState state, long seed) {
        GielinorBiome biome = GielinorMap.biome(0, 0, state.sampler());
        QaServerContext.check(biome == MISTHALIN_PLAINS || biome == MISTHALIN_WOODS,
                "the origin is in " + biome.path() + " with seed " + seed);
        int height = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            return level.getChunkSource().getGenerator().getBaseHeight(0, 0, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
        });
        QaServerContext.check(height >= 63, "the ground at the origin is at " + height + " with seed " + seed);
    }

    // ---- Six worlds near the origin ----

    /** Every world has all biomes near the origin, no cold land beside a hot one, and islands with sea all around. */
    static void near(QaServerContext q) throws Exception {
        BufferedImage sheet = sheet();
        LongFunction<RandomState> worlds = worlds(q);
        int[] panels = new int[1];
        QaWork.inOrder(q, list(LongStream.of(SHEET)), seed -> near(worlds.apply(seed).sampler(), seed),
                map -> panel(sheet, panels[0]++, (column, row) -> GielinorMap.color(map.at(column, row))));
        q.writeImage("gielinor-seeds-near.png", sheet);
        QaWork.inOrder(q, list(LongStream.concat(LongStream.of(ONCE_JOINED), LongStream.of(ONCE_DROWNED))), seed -> {
            islands(worlds.apply(seed).sampler(), seed);
            return seed;
        }, seed -> { });
        QaWork.inOrder(q, list(LongStream.of(ONCE_STEPPED)), seed -> {
            steps(worlds.apply(seed).sampler(), seed);
            return seed;
        }, seed -> { });
    }

    private static GielinorMap near(Climate.Sampler sampler, long seed) {
        GielinorMap map = GielinorMap.sample(sampler, NEAR_STEP);
        Map<GielinorBiome, double[]> centres = map.centres(GielinorMap.NEAR);
        for (GielinorBiome biome : GielinorBiome.values()) {
            QaServerContext.check(centres.containsKey(biome), "no " + biome.path() + " with seed " + seed);
        }
        neighbours(map, sampler, seed);
        islands(sampler, seed);
        steps(sampler, seed);
        return map;
    }

    /** The steps of Troll Country are in no other land, however close, so the ground there is what it would be without them. */
    private static void steps(Climate.Sampler sampler, long seed) {
        GielinorChart chart = GielinorChart.of(sampler);
        int stepped = 0;
        for (int x = -STEPS; x <= STEPS; x += STEPS_GRID) {
            for (int z = -STEPS; z <= STEPS; z += STEPS_GRID) {
                double moved = chart.terrace(x, z, STEPPED);
                stepped += moved == 0 ? 0 : 1;
                QaServerContext.check(moved == 0 || region(x, z, sampler) == TROLL_COUNTRY, "a step of Troll Country moves "
                        + region(x, z, sampler).path() + " by " + moved + " blocks at " + x + ", " + z + " with seed " + seed);
            }
        }
        QaServerContext.check(stepped > 100, "only " + stepped + " places in Troll Country have steps with seed " + seed);
    }

    /** Refines every suspicious pair of samples, as there may be other land between the two. */
    private static void neighbours(GielinorMap map, Climate.Sampler sampler, long seed) {
        for (int column = 1; column < GielinorMap.SIZE; column++) {
            for (int row = 1; row < GielinorMap.SIZE; row++) {
                GielinorBiome here = map.at(column, row);
                if (clash(here, map.at(column - 1, row))) {
                    between(map.block(column - 1), map.block(row), map.block(column), map.block(row), sampler, seed);
                }
                if (clash(here, map.at(column, row - 1))) {
                    between(map.block(column), map.block(row - 1), map.block(column), map.block(row), sampler, seed);
                }
            }
        }
    }

    private static void between(int fromX, int fromZ, int toX, int toZ, Climate.Sampler sampler, long seed) {
        GielinorBiome last = GielinorMap.biome(fromX, fromZ, sampler);
        int steps = Math.max(toX - fromX, toZ - fromZ) / QUART + 1;
        for (int i = 1; i <= steps; i++) {
            int x = Math.min(toX, fromX + i * QUART);
            int z = Math.min(toZ, fromZ + i * QUART);
            GielinorBiome next = GielinorMap.biome(x, z, sampler);
            QaServerContext.check(!clash(last, next), last.path() + " beside " + next.path() + " at " + x + ", " + z + " with seed " + seed);
            last = next;
        }
    }

    private static boolean clash(GielinorBiome one, GielinorBiome other) {
        return unfit(one, other) || unfit(other, one);
    }

    private static boolean unfit(GielinorBiome one, GielinorBiome other) {
        if (COLD.contains(one)) {
            return HOT.contains(other) || other == WILDERNESS_VOLCANIC;
        }
        // Its slopes are in the jungle.
        return one == KARAMJA_VOLCANO && other != KARAMJA_JUNGLE && other != KARAMJA_VOLCANO && !WET.contains(other);
    }

    /** Finds every island of the map, and follows the land from its middle to its shores. */
    private static void islands(Climate.Sampler sampler, long seed) {
        GielinorChart chart = GielinorChart.of(sampler);
        Set<Integer> found = new HashSet<>();
        for (int x = -ISLANDS; x <= ISLANDS; x += NEAR_STEP) {
            for (int z = -ISLANDS; z <= ISLANDS; z += NEAR_STEP) {
                int island = chart.island(x, z);
                if (island >= 0 && isDry(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler) && found.add(island)) {
                    QaServerContext.check(isIsland(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler),
                            region(x, z, sampler).path() + " at " + x + ", " + z + " is no island with seed " + seed);
                }
            }
        }
        QaServerContext.check(chart.islands() > 0, "no islands with seed " + seed);
        QaServerContext.equal(found.size(), chart.islands(), "islands above the sea with seed " + seed);
    }

    /** Whether all land that hangs together with a place ends in the sea, looking at every quart. */
    private static boolean isIsland(int quartX, int quartZ, Climate.Sampler sampler) {
        int size = 2 * ISLAND + 1;
        boolean[] seen = new boolean[size * size];
        int[] queue = new int[size * size];
        int end = 0;
        queue[end++] = ISLAND * size + ISLAND;
        seen[queue[0]] = true;
        for (int next = 0; next < end; next++) {
            int x = queue[next] / size;
            int z = queue[next] % size;
            if (x == 0 || z == 0 || x == size - 1 || z == size - 1) {
                return false;
            }
            for (int side = 0; side < 4; side++) {
                int nextX = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
                int nextZ = z + (side == 2 ? 1 : side == 3 ? -1 : 0);
                int place = nextX * size + nextZ;
                if (!seen[place]) {
                    seen[place] = true;
                    if (isDry(quartX + nextX - ISLAND, quartZ + nextZ - ISLAND, sampler)) {
                        queue[end++] = place;
                    }
                }
            }
        }
        return true;
    }

    private static boolean isDry(int quartX, int quartZ, Climate.Sampler sampler) {
        return !GielinorBiomeSource.isSea(quartX, quartZ, sampler);
    }

    // ---- Craters ----

    /** Every crater is in the biome that fills it with lava, and deep enough for that, whatever region it is in. */
    static void craters(QaServerContext q) {
        LongFunction<RandomState> worlds = worlds(q);
        QaWork.inOrder(q, list(LongStream.of(ONCE_WITHOUT_LAVA)), seed -> Map.entry(seed, craters(worlds.apply(seed).sampler(), seed)),
                world -> QaServerContext.check(world.getValue() >= CRATERS, "only " + world.getValue() + " craters with seed " + world.getKey()));
    }

    private static int craters(Climate.Sampler sampler, long seed) {
        GielinorChart chart = GielinorChart.of(sampler);
        Set<Long> seen = new HashSet<>();
        int found = 0;
        for (int x = -ISLANDS; x <= ISLANDS; x += CRATER_STEP) {
            for (int z = -ISLANDS; z <= ISLANDS; z += CRATER_STEP) {
                int quartX = QuartPos.fromBlock(x);
                int quartZ = QuartPos.fromBlock(z);
                if (isCrater(quartX, quartZ, chart) && !seen.contains(quart(quartX, quartZ))) {
                    crater(quartX, quartZ, chart, sampler, seed, seen);
                    found++;
                }
            }
        }
        return found;
    }

    /** Looks at every quart of the crater around a place, and at those a chunk away from it. */
    private static void crater(int quartX, int quartZ, GielinorChart chart, Climate.Sampler sampler, long seed, Set<Long> seen) {
        GielinorBiome biome = GielinorBiomeSource.classify(quartX, quartZ, sampler);
        String where = "the crater at " + quartX * QUART + ", " + quartZ * QUART + " with seed " + seed;
        QaServerContext.check(biome == WILDERNESS_VOLCANIC || biome == KARAMJA_VOLCANO, where + " is in " + biome.path());
        int lava = chart.craterLava(quartX * QUART, quartZ * QUART).orElseThrow();
        int columns = 0;
        int deep = 0;
        for (int x = quartX - CRATER; x <= quartX + CRATER; x++) {
            for (int z = quartZ - CRATER; z <= quartZ + CRATER; z++) {
                if (!isCrater(x, z, chart)) {
                    continue;
                }
                seen.add(quart(x, z));
                columns++;
                deep += GielinorMap.height(x * QUART, z * QUART, sampler) <= lava - LAVA_DEPTH ? 1 : 0;
                for (int side = 0; side < 9; side++) {
                    GielinorBiome near = GielinorBiomeSource.classify(x + (side % 3 - 1) * CRATER_MARGIN,
                            z + (side / 3 - 1) * CRATER_MARGIN, sampler);
                    QaServerContext.equal(near, biome, "the biome in or beside " + where);
                }
            }
        }
        QaServerContext.check(deep * DEEP_SHARE >= columns, where + " has deep lava in only " + deep + " of " + columns + " columns");
    }

    private static long quart(int quartX, int quartZ) {
        return (long) quartX << Integer.SIZE | Integer.toUnsignedLong(quartZ);
    }

    private static boolean isCrater(int quartX, int quartZ, GielinorChart chart) {
        return chart.craterLava(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ)).isPresent();
    }

    // ---- The same six worlds from far above ----

    private record Atlas(GielinorMap map, GielinorBiome[][] owners) {
    }

    /** Beyond the map, lands are large, and all climates have their share. */
    static void far(QaServerContext q) throws Exception {
        BufferedImage sheet = sheet();
        List<Integer> regions = new ArrayList<>();
        List<Integer> dry = new ArrayList<>();
        Map<GielinorBiome, Integer> land = new EnumMap<>(GielinorBiome.class);
        LongFunction<RandomState> worlds = worlds(q);
        int[] panels = new int[1];
        QaWork.inOrder(q, list(LongStream.of(SHEET)), seed -> {
            Climate.Sampler sampler = worlds.apply(seed).sampler();
            GielinorMap map = GielinorMap.sample(sampler, FAR_STEP);
            neighbours(map, sampler, seed);
            return new Atlas(map, owners(map, sampler));
        }, atlas -> {
            GielinorMap map = atlas.map();
            GielinorBiome[][] owners = atlas.owners();
            // From this high up, rivers and beaches would only be specks.
            panel(sheet, panels[0]++, (column, row) -> GielinorMap.color(WET.contains(map.at(column, row))
                    && map.at(column, row) != GIELINOR_OCEAN ? owners[column][row] : map.at(column, row)));
            runs(map, owners, regions, dry);
            count(map, owners, land);
        });
        q.writeImage("gielinor-seeds-far.png", sheet);
        climates(q, land);
        double mean = regions.stream().mapToInt(run -> run).average().orElse(0);
        q.note(String.format(Locale.ROOT, "beyond the map, regions are %.0f blocks wide on average and %d in the middle; "
                + "%.0f and %d without crossing water", mean, median(regions),
                dry.stream().mapToInt(run -> run).average().orElse(0), median(dry)));
        QaServerContext.check(mean >= 900 && median(regions) >= 600, "regions are only " + mean + " and " + median(regions) + " blocks wide");
    }

    private static int median(List<Integer> values) {
        values.sort(null);
        return values.get(values.size() / 2);
    }

    /** Whose land each sample is, or would be without its water. */
    private static GielinorBiome[][] owners(GielinorMap map, Climate.Sampler sampler) {
        GielinorBiome[][] owners = new GielinorBiome[GielinorMap.SIZE][GielinorMap.SIZE];
        for (int column = 0; column < GielinorMap.SIZE; column++) {
            for (int row = 0; row < GielinorMap.SIZE; row++) {
                owners[column][row] = region(map.block(column), map.block(row), sampler);
            }
        }
        return owners;
    }

    private static boolean isFar(GielinorMap map, int column, int row) {
        return new GielinorMap.Spot(map.block(column), map.block(row)).distance() > FAR;
    }

    /** The lengths of all straight lines, east and south, through one region. */
    private static void runs(GielinorMap map, GielinorBiome[][] owners, List<Integer> regions, List<Integer> dry) {
        for (int line = 0; line < GielinorMap.SIZE; line++) {
            for (int way = 0; way < 2; way++) {
                Run region = new Run(regions);
                Run ground = new Run(dry);
                for (int i = 0; i < GielinorMap.SIZE; i++) {
                    int column = way == 0 ? i : line;
                    int row = way == 0 ? line : i;
                    GielinorBiome owner = isFar(map, column, row) ? owners[column][row] : null;
                    region.next(owner);
                    ground.next(WET.contains(map.at(column, row)) ? null : owner);
                }
                region.next(null);
                ground.next(null);
            }
        }
    }

    private static final class Run {
        private final List<Integer> lengths;
        private GielinorBiome biome;
        private int length;

        Run(List<Integer> lengths) {
            this.lengths = lengths;
        }

        void next(GielinorBiome next) {
            if (next != biome) {
                if (biome != null) {
                    lengths.add(length * FAR_STEP);
                }
                biome = next;
                length = 0;
            }
            length++;
        }
    }

    private static void count(GielinorMap map, GielinorBiome[][] owners, Map<GielinorBiome, Integer> land) {
        for (int column = 0; column < GielinorMap.SIZE; column++) {
            for (int row = 0; row < GielinorMap.SIZE; row++) {
                GielinorMap.Spot spot = new GielinorMap.Spot(map.block(column), map.block(row));
                QaServerContext.check(spot.distance() < BEYOND || !OVERSEAS.contains(owners[column][row]),
                        owners[column][row].path() + " beyond the map at " + spot);
                if (isFar(map, column, row) && map.at(column, row) != GIELINOR_OCEAN) {
                    land.merge(owners[column][row], 1, Integer::sum);
                }
            }
        }
    }

    private static void climates(QaServerContext q, Map<GielinorBiome, Integer> land) {
        double all = 0;
        double cold = 0;
        double hot = 0;
        for (Map.Entry<GielinorBiome, Integer> entry : land.entrySet()) {
            all += entry.getValue();
            cold += COLD.contains(entry.getKey()) ? entry.getValue() : 0;
            hot += HOT.contains(entry.getKey()) ? entry.getValue() : 0;
        }
        String shares = String.format(Locale.ROOT, "%.0f%% cold, %.0f%% hot and %.0f%% temperate",
                100 * cold / all, 100 * hot / all, 100 * (all - cold - hot) / all);
        q.note("land beyond the map: " + shares);
        QaServerContext.check(cold > 0.08 * all && hot > 0.15 * all && all - cold - hot > 0.25 * all, "one-sided climate: " + shares);
        // All but those that are part of another one's land, or islands of the map.
        for (GielinorBiome biome : GielinorBiome.values()) {
            boolean own = !WET.contains(biome) && biome != MISTHALIN_WOODS && biome != KHARIDIAN_OASIS && !OVERSEAS.contains(biome);
            QaServerContext.check(!own || land.containsKey(biome), "no " + biome.path() + " beyond the map");
        }
    }

    // ---- One world, one map ----

    /**
     * What chunks are made of agrees with what the rest of the game asks the generator, and looking at another world in
     * between changes nothing.
     */
    static void sameMap(QaServerContext q) {
        RandomState one = state(q, 7);
        RandomState other = state(q, 8);
        GielinorMap first = GielinorMap.sample(q, one.sampler(), FAR_STEP);
        GielinorMap between = GielinorMap.sample(q, other.sampler(), FAR_STEP);
        same(first, GielinorMap.sample(q, one.sampler(), FAR_STEP), "after a look at another world");
        same(first, GielinorMap.sample(q, state(q, 7).sampler(), FAR_STEP), "in another world with the same seed");
        QaServerContext.check(differences(first, between) > GielinorMap.SIZE, "two seeds have the same map");

        GielinorMap map = GielinorMap.sample(q);
        int compared = 0;
        for (GielinorBiome biome : GielinorBiome.values()) {
            compared += chunk(q, map.inside(biome));
        }
        compared += chunk(q, map.crater());
        q.note(compared + " biomes in chunks are where the map has them");
    }

    /** Mods that compile or wrap the terrain's functions leave none that Gielinor's biomes know. They still have to find their map. */
    static void replacedTerrain(QaServerContext q) {
        Climate.Sampler sampler = state(q, 7).sampler();
        Climate.Sampler replaced = ReplacedTerrain.all(sampler);
        QaServerContext.equal(GielinorChart.of(replaced).seed(), GielinorChart.of(sampler).seed(), "the map behind replaced functions");
        same(GielinorMap.sample(q, sampler, FAR_STEP), GielinorMap.sample(q, replaced, FAR_STEP), "with replaced functions");
        // A thread that asks about two worlds in turns gets each one's own.
        Climate.Sampler other = ReplacedTerrain.all(state(q, 8).sampler());
        for (int i = 0; i < 4; i++) {
            QaServerContext.equal(GielinorChart.of(i % 2 == 0 ? replaced : other).seed(),
                    GielinorChart.of(i % 2 == 0 ? sampler : state(q, 8).sampler()).seed(), "the map in turn " + i);
        }
        Climate.Sampler foreign = ReplacedTerrain.only(sampler.temperature(), sampler);
        try {
            GielinorChart.of(foreign);
        } catch (IllegalStateException e) {
            QaServerContext.check(e.getMessage().contains(ReplacedTerrain.class.getName()), "the error does not name what is in the way: " + e);
            q.note(e.getMessage());
            return;
        }
        throw new AssertionError("found a map behind terrain that has none");
    }

    private static int chunk(QaServerContext q, GielinorMap.Spot spot) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
            LevelChunk chunk = level.getChunk(spot.x() >> 4, spot.z() >> 4);
            for (int i = 0; i < 16; i++) {
                int quartX = ((spot.x() >> 4) << 2) + (i & 3);
                int quartZ = ((spot.z() >> 4) << 2) + (i >> 2);
                GielinorBiome expected = GielinorBiomeSource.classify(quartX, quartZ, sampler);
                QaServerContext.check(chunk.getNoiseBiome(quartX, 16, quartZ).is(expected.key()),
                        "the chunk at " + spot + " is not " + expected.path());
            }
            return 16;
        });
    }

    static void same(GielinorMap one, GielinorMap other, String when) {
        QaServerContext.equal(differences(one, other), 0, "places with another biome " + when);
    }

    private static int differences(GielinorMap one, GielinorMap other) {
        int count = 0;
        for (int column = 0; column < GielinorMap.SIZE; column++) {
            for (int row = 0; row < GielinorMap.SIZE; row++) {
                count += one.at(column, row) == other.at(column, row) ? 0 : 1;
            }
        }
        return count;
    }

    // ---- Sheets of maps ----

    private interface Painter {
        int color(int column, int row);
    }

    private static BufferedImage sheet() {
        return new BufferedImage(PANEL * ACROSS, PANEL * (SHEET.length / ACROSS), BufferedImage.TYPE_INT_RGB);
    }

    private static void panel(BufferedImage sheet, int index, Painter painter) {
        int left = index % ACROSS * PANEL;
        int top = index / ACROSS * PANEL;
        for (int x = 0; x < PANEL; x++) {
            for (int y = 0; y < PANEL; y++) {
                sheet.setRGB(left + x, top + y, painter.color(x / 2, y / 2));
            }
        }
        Graphics2D graphics = sheet.createGraphics();
        int middle = PANEL / 2;
        graphics.setColor(Color.RED);
        graphics.drawLine(left + middle - 5, top + middle, left + middle + 5, top + middle);
        graphics.drawLine(left + middle, top + middle - 5, left + middle, top + middle + 5);
        graphics.setColor(Color.BLACK);
        graphics.fillRect(left, top, 120, 20);
        graphics.setColor(Color.WHITE);
        graphics.drawString("seed " + SHEET[index], left + 5, top + 14);
        graphics.drawRect(left, top, PANEL, PANEL);
        graphics.dispose();
    }
}
