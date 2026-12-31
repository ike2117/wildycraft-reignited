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
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.IntStream;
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
    private static final int SEEDS = 48;
    private static final int QUICK_SEEDS = 8;
    /** All lands that can border on the Misthalin around the origin. Fossil Island is far out at sea. */
    private static final List<GielinorBiome> GROUPS = List.of(TROLL_COUNTRY, FREMENNIK_ICELANDS, WILDERNESS, MORYTANIA_SWAMP,
            KANDARIN_WOODLANDS, TIRANNWN_FOREST, KHARIDIAN_DESERT, VARLAMORE_SAVANNAH, KARAMJA_JUNGLE);
    /** How many directions are looked in from the origin, how far, and from how many of them a land counts as a neighbour. */
    private static final int RAYS = 72;
    private static final int RAY_FROM = 200;
    private static final int RAY_TO = 1200;
    private static final int RAY_STEP = 8;
    private static final int BORDER = 3;

    /**
     * The places whose lands are measured are up to so many blocks from the origin. The lands themselves are followed on to the second distance, or those at the
     * edge would seem smaller than they are. A sample is taken every so many blocks.
     */
    private static final int SIZE_REACH = 6000;
    private static final int SIZE_EDGE = 10_000;
    private static final int SIZE_STEP = 80;
    private static final int SIZE_SEEDS = 48;
    private static final int QUICK_SIZE_SEEDS = 4;
    /** How wide each land is meant to be, in blocks, and the Misthalin around the origin in every world. */
    private static final Map<GielinorBiome, Integer> WIDTHS = Map.ofEntries(Map.entry(MISTHALIN_PLAINS, 1200), Map.entry(TIRANNWN_FOREST, 900),
            Map.entry(TROLL_COUNTRY, 900), Map.entry(FOSSIL_MUSHROOM_FOREST, 600), Map.entry(WILDERNESS, 1470), Map.entry(MORYTANIA_SWAMP, 1250),
            Map.entry(KANDARIN_WOODLANDS, 1300), Map.entry(FREMENNIK_ICELANDS, 1300), Map.entry(KHARIDIAN_DESERT, 1300),
            Map.entry(VARLAMORE_SAVANNAH, 1300), Map.entry(KARAMJA_JUNGLE, 1100));
    private static final int SPAWN_WIDTH = 900;
    private static final int SPAWN_OFF = 160;
    /**
     * In percent. The same worlds are measured each time, so chance has no part in whether this passes. In all of the 192 worlds that the numbers were chosen
     * with, no land is off by more than 6, and in these 48 chance adds some 3 to that for one land or another.
     */
    private static final int WIDTH_OFF = 8;

    /**
     * What one seed gives in twelve directions around the origin, clockwise on a map from the east. On every version and with any other mods
     * it has to stay this, or the lands of existing worlds would move.
     */
    private static final long KNOWN_SEED = 5;
    private static final int KNOWN_FAR = 1500;
    private static final List<GielinorBiome> KNOWN = List.of(TROLL_COUNTRY, TROLL_COUNTRY, WILDERNESS, KANDARIN_WOODLANDS, KHARIDIAN_DESERT,
            KANDARIN_WOODLANDS, WILDERNESS, KHARIDIAN_DESERT, KHARIDIAN_DESERT, KHARIDIAN_DESERT, KANDARIN_WOODLANDS, WILDERNESS_VOLCANIC);
    /** What the maps of some seeds follow from. If these change, see GielinorLands.seed. */
    private static final Map<Long, Long> FINGERPRINTS = Map.of(
            0L, 8683789832695586283L,
            7L, 2366448953141511848L,
            42L, -2044866097412580109L,
            -1L, -5044576792248537591L,
            987654321L, -4564105690035519634L,
            Long.MIN_VALUE, 4976406749908359716L);

    private static final int CRATER_SEEDS = 10;
    /** In each world on average, at the least. */
    private static final int CRATERS = 2;
    /** A crater is wider than the first and narrower than the second, in blocks and quarts. */
    private static final int CRATER_STEP = 28;
    private static final int CRATER = 40;
    /** Lava comes with the biomes of a chunk and those around it, so this many quarts around a crater have to be its own. */
    private static final int CRATER_MARGIN = 4;
    /** In at least one in five columns of a crater the lava has to be this deep. */
    private static final int LAVA_DEPTH = 10;
    private static final int DEEP_SHARE = 5;
    /** How far craters are looked for along each axis, in blocks. */
    private static final int REACH = 3500;

    private static final Set<GielinorBiome> COLD = EnumSet.of(FREMENNIK_ICELANDS, FREMENNIK_PEAKS, TROLL_COUNTRY);
    private static final Set<GielinorBiome> HOT =
            EnumSet.of(KHARIDIAN_DESERT, KHARIDIAN_OASIS, KARAMJA_JUNGLE, KARAMJA_VOLCANO, VARLAMORE_SAVANNAH);
    private static final Set<GielinorBiome> WET = EnumSet.of(GIELINOR_OCEAN, GIELINOR_RIVER, GIELINOR_BEACH);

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

    /** The lands around the origin by the directions they are in, and in how many directions the sea is. */
    private record World(long seed, RandomState state, Map<GielinorBiome, List<Integer>> neighbours, int coast) {
    }

    /** In any world, the origin is on dry land in Misthalin, and anything else may be around that: chance alone decides. */
    static void anySeed(QaServerContext q) {
        FINGERPRINTS.forEach((seed, print) -> QaServerContext.equal(GielinorChart.of(state(q, seed).sampler()).seed(), print,
                "what the lands of seed " + seed + " follow from"));
        QaServerContext.equal(known(state(q, KNOWN_SEED).sampler()), KNOWN, "the lands around the origin with seed " + KNOWN_SEED);
        Set<Set<GielinorBiome>> sets = new HashSet<>();
        Map<GielinorBiome, Integer> counts = new EnumMap<>(GielinorBiome.class);
        Map<GielinorBiome, Set<Integer>> quadrants = new EnumMap<>(GielinorBiome.class);
        int[] coasts = new int[1];
        int seeds = q.spec.exhaustive() ? SEEDS : QUICK_SEEDS;
        LongFunction<RandomState> worlds = worlds(q);
        QaWork.inOrder(q, list(LongStream.range(0, seeds)), seed -> world(seed, worlds.apply(seed)), world -> {
            origin(q, world.state(), world.seed());
            coasts[0] += world.coast() >= BORDER ? 1 : 0;
            sets.add(world.neighbours().keySet());
            world.neighbours().forEach((biome, rays) -> {
                counts.merge(biome, 1, Integer::sum);
                rays.forEach(ray -> quadrants.computeIfAbsent(biome, any -> new HashSet<>()).add(ray * 4 / RAYS));
            });
        });
        q.note(sets.size() + " sets of neighbours in " + seeds + " worlds. How often each land is one: " + counts + ". Misthalin has a coast in "
                + coasts[0]);
        if (!q.spec.exhaustive()) {
            return;
        }
        QaServerContext.check(sets.size() >= SEEDS / 2, "only " + sets.size() + " sets of neighbours");
        QaServerContext.check(coasts[0] > 0 && coasts[0] < SEEDS, "Misthalin has a coast in " + coasts[0] + " worlds");
        for (GielinorBiome biome : GROUPS) {
            QaServerContext.check(counts.getOrDefault(biome, 0) > 1, biome.path() + " borders on Misthalin in " + counts.get(biome) + " worlds");
            QaServerContext.check(quadrants.get(biome).size() >= 3, biome.path() + " is only ever in " + quadrants.get(biome));
        }
    }

    /** Follows straight lines from the origin to the end of the Misthalin there. */
    private static World world(long seed, RandomState state) {
        Map<GielinorBiome, List<Integer>> found = new EnumMap<>(GielinorBiome.class);
        for (int ray = 0; ray < RAYS; ray++) {
            double angle = 2 * Math.PI * ray / RAYS;
            GielinorBiome land = MISTHALIN_PLAINS;
            for (int far = RAY_FROM; far < RAY_TO && land == MISTHALIN_PLAINS; far += RAY_STEP) {
                land = LandGrid.land((int) (far * Math.cos(angle)), (int) (far * Math.sin(angle)), state.sampler());
            }
            found.computeIfAbsent(land, any -> new ArrayList<>()).add(ray);
        }
        List<Integer> coast = found.remove(GIELINOR_OCEAN);
        found.remove(MISTHALIN_PLAINS);
        found.values().removeIf(rays -> rays.size() < BORDER);
        return new World(seed, state, found, coast == null ? 0 : coast.size());
    }

    private static List<GielinorBiome> known(Climate.Sampler sampler) {
        return IntStream.range(0, 12).mapToObj(hour -> region((int) (KNOWN_FAR * Math.cos(hour * Math.PI / 6)),
                (int) (KNOWN_FAR * Math.sin(hour * Math.PI / 6)), sampler)).toList();
    }

    // ---- How large lands are ----

    private record Size(GielinorBiome land, double nearest, double width, long places) {
    }

    /** Lands are about as wide as they are meant to be. {@code GielinorClimate} has the numbers that decide it. */
    static void regionSizes(QaServerContext q) {
        LandGrid.Widths widths = new LandGrid.Widths();
        List<Double> spawns = new ArrayList<>();
        LongFunction<RandomState> worlds = worlds(q);
        long seeds = q.spec.exhaustive() ? SIZE_SEEDS : QUICK_SIZE_SEEDS;
        QaWork.inOrder(q, list(LongStream.range(0, seeds)), seed -> {
            LandGrid grid = LandGrid.of(worlds.apply(seed).sampler(), SIZE_EDGE, SIZE_STEP);
            return grid.areas().stream().filter(area -> area.land() != GIELINOR_OCEAN)
                    .map(area -> new Size(area.land(), area.nearest(), grid.width(area), grid.within(area, SIZE_REACH)))
                    .filter(size -> size.places() > 0).toList();
        }, world -> world.forEach(size -> {
            if (size.land() == MISTHALIN_PLAINS && size.nearest() < SIZE_STEP) {
                spawns.add(size.width());
            } else {
                widths.add(size.land(), size.width(), size.places());
            }
        }));
        spawns.sort(null);
        q.note("the Misthalin around the origin is " + Math.round(spawns.get(0)) + " to " + Math.round(spawns.get(spawns.size() - 1)) + " blocks wide, and "
                + Math.round(spawns.get(spawns.size() / 2)) + " in the middle");
        QaServerContext.equal(spawns.size(), (int) seeds, "worlds with Misthalin around the origin");
        QaServerContext.check(spawns.get(0) > SPAWN_WIDTH - SPAWN_OFF && spawns.get(spawns.size() - 1) < SPAWN_WIDTH + SPAWN_OFF,
                "the Misthalin around the origin is " + spawns + " blocks wide");
        WIDTHS.forEach((biome, meant) -> {
            double width = widths.of(biome);
            q.note(biome.path() + ": " + Math.round(width) + " blocks wide, and meant to be " + meant);
            QaServerContext.check(!q.spec.exhaustive() || Math.abs(width - meant) * 100 < meant * WIDTH_OFF,
                    biome.path() + " is " + width + " blocks wide and not " + meant);
        });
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

    /** No cold land is beside a hot one, and Troll Country's steps are nowhere else. */
    static void near(QaServerContext q) throws Exception {
        BufferedImage sheet = sheet();
        LongFunction<RandomState> worlds = worlds(q);
        int[] panels = new int[1];
        int[] stepped = new int[1];
        QaWork.inOrder(q, list(LongStream.of(SHEET)), seed -> {
            Climate.Sampler sampler = worlds.apply(seed).sampler();
            GielinorMap map = GielinorMap.sample(sampler, NEAR_STEP);
            neighbours(map, sampler, seed);
            return new Near(map, steps(sampler, seed));
        }, near -> {
            panel(sheet, panels[0]++, (column, row) -> GielinorMap.color(near.map().at(column, row)));
            stepped[0] += near.stepped();
        });
        q.writeImage("gielinor-seeds-near.png", sheet);
        QaServerContext.check(stepped[0] > 100 * SHEET.length, "only " + stepped[0] + " places in Troll Country have steps");
    }

    private record Near(GielinorMap map, int stepped) {
    }

    /** The steps of Troll Country are in no other land, however close, so the ground there is what it would be without them. */
    private static int steps(Climate.Sampler sampler, long seed) {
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
        return stepped;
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

    // ---- Craters ----

    /** Every crater is in the biome that fills it with lava, and deep enough for that, whatever region it is in. */
    static void craters(QaServerContext q) {
        LongFunction<RandomState> worlds = worlds(q);
        int[] found = new int[1];
        QaWork.inOrder(q, list(LongStream.range(0, CRATER_SEEDS)), seed -> craters(worlds.apply(seed).sampler(), seed), craters -> found[0] += craters);
        q.note(found[0] + " craters in " + CRATER_SEEDS + " worlds");
        QaServerContext.check(found[0] >= CRATERS * CRATER_SEEDS, "only " + found[0] + " craters in " + CRATER_SEEDS + " worlds");
    }

    private static int craters(Climate.Sampler sampler, long seed) {
        GielinorChart chart = GielinorChart.of(sampler);
        Set<Long> seen = new HashSet<>();
        int found = 0;
        for (int x = -REACH; x <= REACH; x += CRATER_STEP) {
            for (int z = -REACH; z <= REACH; z += CRATER_STEP) {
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

    private record Lands(GielinorMap map, GielinorBiome[][] owners) {
    }

    /** All climates have their share, and somewhere there is every biome. */
    static void far(QaServerContext q) throws Exception {
        BufferedImage sheet = sheet();
        Set<GielinorBiome> seen = EnumSet.noneOf(GielinorBiome.class);
        Map<GielinorBiome, Integer> land = new EnumMap<>(GielinorBiome.class);
        LongFunction<RandomState> worlds = worlds(q);
        int[] panels = new int[1];
        QaWork.inOrder(q, list(LongStream.of(SHEET)), seed -> {
            Climate.Sampler sampler = worlds.apply(seed).sampler();
            GielinorMap map = GielinorMap.sample(sampler, FAR_STEP);
            neighbours(map, sampler, seed);
            return new Lands(map, owners(map, sampler));
        }, lands -> {
            GielinorMap map = lands.map();
            GielinorBiome[][] owners = lands.owners();
            // From this high up, rivers and beaches would only be specks.
            panel(sheet, panels[0]++, (column, row) -> GielinorMap.color(WET.contains(map.at(column, row))
                    && map.at(column, row) != GIELINOR_OCEAN ? owners[column][row] : map.at(column, row)));
            count(map, owners, land, seen);
        });
        q.writeImage("gielinor-seeds-far.png", sheet);
        climates(q, land);
        for (GielinorBiome biome : GielinorBiome.values()) {
            QaServerContext.check(seen.contains(biome), "no " + biome.path() + " in any of these worlds");
        }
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

    private static void count(GielinorMap map, GielinorBiome[][] owners, Map<GielinorBiome, Integer> land, Set<GielinorBiome> seen) {
        for (int column = 0; column < GielinorMap.SIZE; column++) {
            for (int row = 0; row < GielinorMap.SIZE; row++) {
                seen.add(map.at(column, row));
                if (map.at(column, row) != GIELINOR_OCEAN) {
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
        q.note("land: " + shares);
        QaServerContext.check(cold > 0.08 * all && hot > 0.15 * all && all - cold - hot > 0.25 * all, "one-sided climate: " + shares);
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

    /** Mods that compile or wrap the terrain's functions leave none that Gielinor's biomes know. They still have to find their lands. */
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
