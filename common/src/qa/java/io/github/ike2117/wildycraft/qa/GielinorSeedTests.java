package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.world.GielinorBiome.FOSSIL_MUSHROOM_FOREST;
import static io.github.ike2117.wildycraft.world.GielinorBiome.FREMENNIK_ICELANDS;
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
import static io.github.ike2117.wildycraft.world.GielinorBiome.MORYTANIA_SWAMP;
import static io.github.ike2117.wildycraft.world.GielinorBiome.TROLL_COUNTRY;
import static io.github.ike2117.wildycraft.world.GielinorBiome.VARLAMORE_SAVANNAH;
import static io.github.ike2117.wildycraft.world.GielinorBiome.WILDERNESS;
import static io.github.ike2117.wildycraft.world.GielinorBiome.WILDERNESS_VOLCANIC;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/** Gielinor in worlds of other seeds than the one the tests play in, without generating any chunks of them. */
final class GielinorSeedTests {
    /** The worlds on the two sheets of maps. */
    private static final long[] SHEET = {0, 42, 123, 2024, 31337, 987654321};
    private static final int NEAR_STEP = 28;
    private static final int FAR_STEP = 94;
    private static final int PANEL = GielinorMap.SIZE * 2;
    private static final int ACROSS = 3;
    private static final int QUART = 4;

    private static final int SEEDS = 24;
    /** The mainland, and how finely to look at it. */
    private static final int MAINLAND = 1700;
    private static final int COARSE = 85;
    /** One region from each group that shares the mainland with Misthalin. */
    private static final List<GielinorBiome> AROUND =
            List.of(TROLL_COUNTRY, WILDERNESS, MORYTANIA_SWAMP, KHARIDIAN_DESERT, KANDARIN_WOODLANDS);

    /**
     * What one seed gives, clockwise on a map. On every version and with any other mods it has to stay this, or the regions
     * of existing worlds would move.
     */
    private static final long KNOWN_SEED = 7;
    private static final List<GielinorBiome> KNOWN_ORDER =
            List.of(TROLL_COUNTRY, MORYTANIA_SWAMP, KANDARIN_WOODLANDS, KHARIDIAN_DESERT, WILDERNESS);
    private static final double KNOWN_ANGLE = 189;

    private static final Set<GielinorBiome> COLD = EnumSet.of(FREMENNIK_ICELANDS, TROLL_COUNTRY);
    private static final Set<GielinorBiome> HOT =
            EnumSet.of(KHARIDIAN_DESERT, KHARIDIAN_OASIS, KARAMJA_JUNGLE, KARAMJA_VOLCANO, VARLAMORE_SAVANNAH);
    private static final Set<GielinorBiome> WET = EnumSet.of(GIELINOR_OCEAN, GIELINOR_RIVER, GIELINOR_BEACH);

    /** Farther from the origin than this, the map has little to say. */
    private static final double FAR = 3600;
    private static final double BIG_ISLAND = 1_600_000;
    private static final double SMALL_ISLAND = 120_000;

    private GielinorSeedTests() {
    }

    static RandomState state(QaContext q, long seed) {
        return q.server(() -> state(GielinorMap.level(q), seed));
    }

    private static RandomState state(ServerLevel level, long seed) {
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        return RandomState.create(generator.generatorSettings().value(),
                level.registryAccess().lookupOrThrow(Registries.NOISE), seed);
    }

    private static GielinorBiome region(int x, int z, Climate.Sampler sampler) {
        return GielinorBiomeSource.region(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler);
    }

    // ---- 24 worlds ----

    /** In any world, the origin is on dry land in Misthalin. What lies around Misthalin differs. */
    static void anySeed(QaContext q) {
        Set<String> orders = new HashSet<>();
        Map<GielinorBiome, Set<Integer>> quadrants = new EnumMap<>(GielinorBiome.class);
        for (long seed = 0; seed < SEEDS; seed++) {
            RandomState state = state(q, seed);
            origin(q, state, seed);
            Map<GielinorBiome, Double> angles = angles(state.sampler(), seed);
            double cold = angles.get(TROLL_COUNTRY);
            List<GielinorBiome> order = new ArrayList<>(AROUND);
            order.sort(Comparator.comparingDouble(biome -> turn(angles.get(biome) - cold)));
            orders.add(order.toString());
            if (seed == KNOWN_SEED) {
                QaContext.equal(order, KNOWN_ORDER, "the regions around Misthalin with seed " + seed);
                QaContext.near(Math.toDegrees(turn(cold)), KNOWN_ANGLE, 6, "where Troll Country is with seed " + seed);
            }
            angles.forEach((biome, angle) -> quadrants.computeIfAbsent(biome, any -> new HashSet<>())
                    .add((int) (turn(angle) / (Math.PI / 2))));
            q.ticks(1);
        }
        q.note(orders.size() + " orders of the regions around Misthalin in " + SEEDS + " worlds");
        QaContext.check(orders.size() >= 6, "only " + orders.size() + " orders of the regions around Misthalin");
        quadrants.forEach((biome, seen) ->
                QaContext.check(seen.size() >= 3, biome.path() + " is only ever in the quadrants " + seen));
    }

    private static void origin(QaContext q, RandomState state, long seed) {
        GielinorBiome biome = GielinorMap.biome(0, 0, state.sampler());
        QaContext.check(biome == MISTHALIN_PLAINS || biome == MISTHALIN_WOODS,
                "the origin is in " + biome.path() + " with seed " + seed);
        int height = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            return level.getChunkSource().getGenerator().getBaseHeight(0, 0, Heightmap.Types.OCEAN_FLOOR_WG, level, state);
        });
        QaContext.check(height >= 63, "the ground at the origin is at " + height + " with seed " + seed);
    }

    /** The directions of the regions around Misthalin. */
    private static Map<GielinorBiome, Double> angles(Climate.Sampler sampler, long seed) {
        Map<GielinorBiome, double[]> sums = new EnumMap<>(GielinorBiome.class);
        for (int x = -MAINLAND; x <= MAINLAND; x += COARSE) {
            for (int z = -MAINLAND; z <= MAINLAND; z += COARSE) {
                double distance = Math.sqrt((double) x * x + (double) z * z);
                if (distance > 0 && distance < MAINLAND) {
                    double[] sum = sums.computeIfAbsent(region(x, z, sampler), any -> new double[2]);
                    sum[0] += x / distance;
                    sum[1] += z / distance;
                }
            }
        }
        Map<GielinorBiome, Double> angles = new EnumMap<>(GielinorBiome.class);
        for (GielinorBiome biome : AROUND) {
            double[] sum = sums.get(biome);
            QaContext.check(sum != null, "no " + biome.path() + " on the mainland with seed " + seed);
            angles.put(biome, Math.atan2(sum[1], sum[0]));
        }
        return angles;
    }

    private static double turn(double angle) {
        return (angle + 4 * Math.PI) % (2 * Math.PI);
    }

    // ---- Six worlds near the origin ----

    /** Every world has all biomes near the origin, no cold land beside a hot one, and islands with sea all around. */
    static void near(QaContext q) throws Exception {
        BufferedImage sheet = sheet();
        for (int i = 0; i < SHEET.length; i++) {
            Climate.Sampler sampler = state(q, SHEET[i]).sampler();
            GielinorMap map = GielinorMap.sample(q, sampler, NEAR_STEP);
            panel(sheet, i, (column, row) -> GielinorMap.color(map.at(column, row)));
            Map<GielinorBiome, double[]> centres = map.centres(GielinorMap.NEAR);
            for (GielinorBiome biome : GielinorBiome.values()) {
                QaContext.check(centres.containsKey(biome), "no " + biome.path() + " with seed " + SHEET[i]);
            }
            neighbours(map, sampler, SHEET[i]);
            islands(map, SHEET[i]);
        }
        q.writeImage("gielinor-seeds-near.png", sheet);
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
            QaContext.check(!clash(last, next), last.path() + " beside " + next.path() + " at " + x + ", " + z + " with seed " + seed);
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
        return one == KARAMJA_VOLCANO && other != KARAMJA_JUNGLE && (HOT.contains(other) && other != KARAMJA_VOLCANO
                || other == WILDERNESS || other == WILDERNESS_VOLCANIC);
    }

    /** Follows the land around each of the three islands, which must not lead to the mainland or off the map. */
    private static void islands(GielinorMap map, long seed) {
        int[][] lands = new int[GielinorMap.SIZE][GielinorMap.SIZE];
        int middle = GielinorMap.SIZE / 2;
        flood(map, lands, middle, middle, 1);
        GielinorMap.Spot crater = map.crater();
        Set<GielinorBiome> missing = EnumSet.of(VARLAMORE_SAVANNAH, FOSSIL_MUSHROOM_FOREST);
        int label = 1;
        for (int column = 1; column < GielinorMap.SIZE; column++) {
            for (int row = 1; row < GielinorMap.SIZE; row++) {
                if (lands[column][row] == 0 && map.at(column, row) != GIELINOR_OCEAN) {
                    Island island = flood(map, lands, column, row, ++label);
                    missing.removeIf(island::isAll);
                }
            }
        }
        int karamja = lands[crater.x() / NEAR_STEP + middle][crater.z() / NEAR_STEP + middle];
        QaContext.check(karamja > 1, "Karamja is part of the mainland with seed " + seed);
        int[][] again = new int[GielinorMap.SIZE][GielinorMap.SIZE];
        Island island = flood(map, again, crater.x() / NEAR_STEP + middle, crater.z() / NEAR_STEP + middle, 1);
        QaContext.check(island.isAll(KARAMJA_JUNGLE), "Karamja is no island with seed " + seed + ": " + island);
        QaContext.check(missing.isEmpty(), "no island of " + missing + " with seed " + seed);
    }

    private record Island(int cells, boolean open, Map<GielinorBiome, Integer> biomes) {
        /** Whether it is a whole island of a likely size, and nearly all of its dry land belongs to one region. */
        boolean isAll(GielinorBiome region) {
            double area = (double) cells * NEAR_STEP * NEAR_STEP;
            int other = 0;
            for (Map.Entry<GielinorBiome, Integer> entry : biomes.entrySet()) {
                boolean own = entry.getKey() == region || WET.contains(entry.getKey())
                        || region == KARAMJA_JUNGLE && entry.getKey() == KARAMJA_VOLCANO;
                other += own ? 0 : entry.getValue();
            }
            return !open && area > SMALL_ISLAND && area < BIG_ISLAND && other * 10 < cells && biomes.containsKey(region);
        }
    }

    /** Labels all land that hangs together with a place. */
    private static Island flood(GielinorMap map, int[][] lands, int column, int row, int label) {
        int size = GielinorMap.SIZE;
        int[] queue = new int[size * size];
        int end = 0;
        queue[end++] = column * size + row;
        lands[column][row] = label;
        boolean open = false;
        Map<GielinorBiome, Integer> biomes = new EnumMap<>(GielinorBiome.class);
        for (int next = 0; next < end; next++) {
            int x = queue[next] / size;
            int z = queue[next] % size;
            biomes.merge(map.at(x, z), 1, Integer::sum);
            for (int side = 0; side < 4; side++) {
                int nextX = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
                int nextZ = z + (side == 2 ? 1 : side == 3 ? -1 : 0);
                boolean outside = nextX < 0 || nextZ < 0 || nextX >= size || nextZ >= size;
                open |= outside;
                if (!outside && lands[nextX][nextZ] == 0 && map.at(nextX, nextZ) != GIELINOR_OCEAN) {
                    lands[nextX][nextZ] = label;
                    queue[end++] = nextX * size + nextZ;
                }
            }
        }
        return new Island(end, open, biomes);
    }

    // ---- The same six worlds from far above ----

    /** Beyond the map, lands are large, and all climates have their share. */
    static void far(QaContext q) throws Exception {
        BufferedImage sheet = sheet();
        List<Integer> regions = new ArrayList<>();
        List<Integer> dry = new ArrayList<>();
        Map<GielinorBiome, Integer> land = new EnumMap<>(GielinorBiome.class);
        for (int i = 0; i < SHEET.length; i++) {
            Climate.Sampler sampler = state(q, SHEET[i]).sampler();
            GielinorMap map = GielinorMap.sample(q, sampler, FAR_STEP);
            GielinorBiome[][] owners = owners(q, map, sampler);
            // From this high up, rivers and beaches would only be specks.
            panel(sheet, i, (column, row) -> GielinorMap.color(WET.contains(map.at(column, row))
                    && map.at(column, row) != GIELINOR_OCEAN ? owners[column][row] : map.at(column, row)));
            neighbours(map, sampler, SHEET[i]);
            runs(map, owners, regions, dry);
            count(map, owners, land);
        }
        q.writeImage("gielinor-seeds-far.png", sheet);
        climates(q, land);
        double mean = regions.stream().mapToInt(run -> run).average().orElse(0);
        q.note(String.format(Locale.ROOT, "beyond the map, regions are %.0f blocks wide on average and %d in the middle; "
                + "%.0f and %d without crossing water", mean, median(regions),
                dry.stream().mapToInt(run -> run).average().orElse(0), median(dry)));
        QaContext.check(mean >= 900 && median(regions) >= 600, "regions are only " + mean + " and " + median(regions) + " blocks wide");
    }

    private static int median(List<Integer> values) {
        values.sort(null);
        return values.get(values.size() / 2);
    }

    /** Whose land each sample is, or would be without its water. */
    private static GielinorBiome[][] owners(QaContext q, GielinorMap map, Climate.Sampler sampler) {
        GielinorBiome[][] owners = new GielinorBiome[GielinorMap.SIZE][GielinorMap.SIZE];
        for (int column = 0; column < GielinorMap.SIZE; column++) {
            for (int row = 0; row < GielinorMap.SIZE; row++) {
                owners[column][row] = region(map.block(column), map.block(row), sampler);
            }
        }
        q.ticks(1);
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
                if (isFar(map, column, row) && map.at(column, row) != GIELINOR_OCEAN) {
                    land.merge(owners[column][row], 1, Integer::sum);
                }
            }
        }
    }

    private static void climates(QaContext q, Map<GielinorBiome, Integer> land) {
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
        QaContext.check(cold > 0.08 * all && hot > 0.15 * all && all - cold - hot > 0.25 * all, "one-sided climate: " + shares);
        // All but those that are part of another one's land.
        for (GielinorBiome biome : GielinorBiome.values()) {
            boolean own = !WET.contains(biome) && biome != MISTHALIN_WOODS && biome != KHARIDIAN_OASIS;
            QaContext.check(!own || land.containsKey(biome), "no " + biome.path() + " beyond the map");
        }
    }

    // ---- One world, one map ----

    /**
     * What chunks are made of agrees with what the rest of the game asks the generator, and looking at another world in
     * between changes nothing.
     */
    static void sameMap(QaContext q) {
        RandomState one = state(q, 7);
        RandomState other = state(q, 8);
        GielinorMap first = GielinorMap.sample(q, one.sampler(), FAR_STEP);
        GielinorMap between = GielinorMap.sample(q, other.sampler(), FAR_STEP);
        same(first, GielinorMap.sample(q, one.sampler(), FAR_STEP), "after a look at another world");
        same(first, GielinorMap.sample(q, state(q, 7).sampler(), FAR_STEP), "in another world with the same seed");
        QaContext.check(differences(first, between) > GielinorMap.SIZE, "two seeds have the same map");

        GielinorMap map = GielinorMap.sample(q);
        int compared = 0;
        for (GielinorBiome biome : AROUND) {
            compared += chunk(q, map.inside(biome));
        }
        compared += chunk(q, map.crater());
        q.note(compared + " biomes in chunks are where the map has them");
    }

    private static int chunk(QaContext q, GielinorMap.Spot spot) {
        return q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
            LevelChunk chunk = level.getChunk(spot.x() >> 4, spot.z() >> 4);
            for (int i = 0; i < 16; i++) {
                int quartX = ((spot.x() >> 4) << 2) + (i & 3);
                int quartZ = ((spot.z() >> 4) << 2) + (i >> 2);
                GielinorBiome expected = GielinorBiomeSource.classify(quartX, quartZ, sampler);
                QaContext.check(chunk.getNoiseBiome(quartX, 16, quartZ).is(expected.key()),
                        "the chunk at " + spot + " is not " + expected.path());
            }
            return 16;
        });
    }

    static void same(GielinorMap one, GielinorMap other, String when) {
        QaContext.equal(differences(one, other), 0, "places with another biome " + when);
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
