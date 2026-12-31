package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.FootpathChart;
import io.github.ike2117.wildycraft.world.FootpathChart.Bridge;
import io.github.ike2117.wildycraft.world.FootpathChart.Point;
import io.github.ike2117.wildycraft.world.FootpathChart.Way;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.IntBinaryOperator;
import java.util.function.LongFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** The footpaths of Gielinor: separate ones of very different lengths, which soon end in lands that nobody has explored, and on which one can walk. */
final class GielinorFootpathTests {
    private static final long[] SEEDS = {2548, 339, 42, 7};
    private static final int REACH = 3150;
    private static final int FEWEST = 25;
    private static final int MOST = 90;
    /** Two paths keep 120 blocks apart, but only every fourth point is looked at for that, and one may end up to 16 blocks behind the last of those. */
    private static final double APART = 100;
    private static final double SHORT = 300;
    private static final double LONG = 900;
    /** Longer than any stretch of a path in a wild land should be, as the edge of a biome is ragged. */
    private static final double WILD = 150;
    private static final double GATE = 90;
    private static final double SHORTEST_OF_CASTLE = 160;
    /** The castles of so many worlds are looked at, and at most one in ten may be cut off. */
    private static final long FIRST_CASTLE = 1000;
    private static final int CASTLES = 40;
    private static final int QUICK_CASTLES = 12;
    private static final double MOST_CUT_OFF = 0.1;
    private static final int WIDEST = 48;
    private static final int WIDEST_OF_CASTLE = 128;
    /** So long is each stretch of a path that is walked, and so many of them. */
    private static final int STRETCH = 80;
    private static final int STRETCHES = 4;
    /** Lands full of trees, and in how many paths there the middle is walked too. */
    private static final Set<GielinorBiome> WOODED = Set.of(GielinorBiome.KANDARIN_WOODLANDS, GielinorBiome.MISTHALIN_WOODS, GielinorBiome.TIRANNWN_FOREST);
    private static final int WOODS = 3;
    private static final int LANDING = 4;
    private static final int RAIL = 2;
    /** Trees have no more logs than this on top of each other. */
    private static final int TALLEST = 40;
    /** So many blocks before and behind a bridge, the path is made to fit its height. */
    private static final int RAMP = 9;
    /** Less than a jump, but more than a block, as a trodden one is a bit lower than others. */
    private static final double JUMP = 1.2;

    private static final int ASKING = 4;
    /** Of so many paths the ground is compared at one, in so many columns. */
    private static final int SPARSE = 5;
    private static final int GROUNDS = 12;
    private static final int COLLECTIONS = 60;
    /** For so many blocks a path from the castle goes over dry ground of another land, which is planned at this height at the least. */
    private static final double DEEP = 12;
    private static final double DRY = 61.8;

    private GielinorFootpathTests() {
    }

    // ---- As planned ----

    static void planned(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = GielinorMap.level(q);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        List<Look> looks = new ArrayList<>();
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> {
            RandomState state = worlds.apply(seed);
            FootpathChart chart = FootpathChart.of(generator, state, level);
            List<Way> ways = chart.around(REACH);
            inAnyOrder(ways, () -> FootpathChart.of(generator, worlds.apply(seed), level));
            grounds(chart, ways, (x, z) -> generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, state));
            return look("seed " + seed, ways, state);
        }, look -> {
            q.note(look.text());
            looks.add(look);
        });
        alike(looks);
    }

    /** A new world has all of the same paths, to the last point and bridge, when the cells are asked for backwards and when several threads ask at once. */
    private static void inAnyOrder(List<Way> ways, Supplier<FootpathChart> world) {
        Set<Way> wanted = unnumbered(ways);
        QaServerContext.check(unnumbered(world.get().around(REACH, true)).equals(wanted), "other footpaths when asked for backwards");
        FootpathChart shared = world.get();
        List<CompletableFuture<List<Way>>> found = new ArrayList<>();
        try (Threads threads = new Threads(ASKING)) {
            for (int i = 0; i < ASKING; i++) {
                boolean isBackwards = i % 2 == 1;
                found.add(CompletableFuture.supplyAsync(() -> shared.around(REACH, isBackwards), threads.pool()));
            }
            found.forEach(each -> QaServerContext.check(unnumbered(each.join()).equals(wanted), "other footpaths when several threads ask at once"));
        }
    }

    /** Paths are numbered in the order in which they are found. */
    private static Set<Way> unnumbered(List<Way> ways) {
        Set<Way> found = new HashSet<>();
        ways.forEach(way -> found.add(new Way(0, way.isCastle(), way.isBranch(), way.points(), way.bridges())));
        QaServerContext.equal(found.size(), ways.size(), "different footpaths");
        return found;
    }

    /** The paths take the ground from the game's noise in a quicker way than the game. It has to be the same. */
    private static void grounds(FootpathChart chart, List<Way> ways, IntBinaryOperator game) {
        for (int i = 0; i < ways.size(); i += SPARSE) {
            Point point = ways.get(i).points().get(0);
            for (int away = 0; away < GROUNDS; away++) {
                int x = (int) Math.floor(point.x()) + 3 * away;
                int z = (int) Math.floor(point.z()) - away;
                QaServerContext.equal(chart.ground(x, z), game.applyAsInt(x, z), "the height of the ground at " + x + ", " + z);
            }
        }
    }

    // ---- When a world is closed ----

    /** The game's threads go on after a world is closed, and none of them may keep it in memory. */
    static void closed(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = GielinorMap.level(q);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        try (Threads threads = new Threads(ASKING)) {
            WeakReference<RandomState> world = visited(generator, worlds.apply(SEEDS[0]), threads);
            for (int i = 0; i < COLLECTIONS && world.get() != null; i++) {
                System.gc();
                q.ticks(1);
            }
            QaServerContext.check(world.get() == null, "a thread keeps a closed world in memory");
        }
    }

    /** Has every thread ask a world for its paths and biomes, and then forgets it. In a method of its own, so that nothing here holds on to it either. */
    private static WeakReference<RandomState> visited(ChunkGenerator generator, RandomState state, Threads threads) {
        LevelHeightAccessor heights = LevelHeightAccessor.create(0, 384);
        CountDownLatch all = new CountDownLatch(ASKING);
        List<CompletableFuture<Void>> visits = new ArrayList<>();
        for (int i = 0; i < ASKING; i++) {
            visits.add(CompletableFuture.runAsync(() -> {
                all.countDown();
                // Each has to be there, or one thread would do the work of all.
                await(all);
                FootpathChart chart = FootpathChart.of(generator, state, heights);
                chart.around(0);
                chart.ground(0, 0);
                GielinorMap.biome(0, 0, state.sampler());
            }, threads.pool()));
        }
        visits.forEach(CompletableFuture::join);
        return new WeakReference<>(state);
    }

    /** A world that stays open lets go of what belonged to threads that have ended, and still gives those that run what they had. */
    static void threadsEnd(QaServerContext q) throws ReflectiveOperationException {
        Object owner = make("OwnPerThread", new Class<?>[] {Supplier.class}, (Supplier<Object>) Object::new);
        Object own = QaReflect.call(owner, "get");
        List<WeakReference<Object>> ended = IntStream.range(0, ASKING).mapToObj(i -> new WeakReference<>(elsewhere(owner))).toList();
        for (int i = 0; i < COLLECTIONS && ended.stream().anyMatch(thing -> thing.get() != null); i++) {
            System.gc();
            q.ticks(1);
            // Only a thread that was there all along asks again, as no new ones come once a burst of work is over.
            QaServerContext.check(QaReflect.call(owner, "get") == own, "a thread that still runs has lost what it had");
        }
        QaServerContext.check(ended.stream().allMatch(thing -> thing.get() == null), "what ended threads had is still in memory");
        QaServerContext.check(QaReflect.call(owner, "get") == own, "a thread that still runs has lost what it had");
    }

    /** What a thread that ends right after it is given by an {@code OwnPerThread}. */
    private static Object elsewhere(Object owner) {
        Object[] given = new Object[1];
        Thread thread = new Thread(() -> {
            try {
                given[0] = QaReflect.call(owner, "get");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        return Objects.requireNonNull(given[0]);
    }

    private static Object make(String name, Class<?>[] takes, Object... with) throws ReflectiveOperationException {
        Constructor<?> constructor = Class.forName("io.github.ike2117.wildycraft.world." + name).getDeclaredConstructor(takes);
        constructor.setAccessible(true);
        return constructor.newInstance(with);
    }

    /** Closing a world drops the squares whose paths nobody needs any more. Nothing breaks if the game's threads are gone by then. */
    static void planningEnds(QaServerContext q) throws ReflectiveOperationException {
        List<Runnable> handed = new ArrayList<>();
        List<Integer> done = new ArrayList<>();
        Object ahead = ahead(handed::add, done);
        for (int i = 0; i < 3; i++) {
            QaReflect.call(ahead, "ask", i, 0);
        }
        QaServerContext.equal(handed.size(), 1, "squares handed to a thread at once");
        handed.get(0).run();
        QaServerContext.equal(done, List.of(0), "squares worked out");
        QaServerContext.equal(handed.size(), 2, "squares handed to a thread");
        QaReflect.call(ahead, "close");
        handed.get(1).run();
        QaReflect.call(ahead, "ask", 9, 0);
        QaServerContext.equal(done, List.of(0), "squares worked out before the world was closed");
        QaServerContext.equal(handed.size(), 2, "squares handed to a thread before the world was closed");
        int[] refused = new int[1];
        Object late = ahead(task -> {
            refused[0]++;
            throw new RejectedExecutionException("as when the game ends");
        }, done);
        QaReflect.call(late, "ask", 1, 0);
        QaReflect.call(late, "ask", 2, 0);
        QaServerContext.equal(refused[0], 1, "squares that a thread was asked for after the first was refused, and that one");
    }

    private static Object ahead(Executor threads, List<Integer> done) throws ReflectiveOperationException {
        Class<?> work = Class.forName("io.github.ike2117.wildycraft.world.WorkAhead$Work");
        Object noting = Proxy.newProxyInstance(work.getClassLoader(), new Class<?>[] {work}, (proxy, method, args) -> {
            done.add((Integer) args[0]);
            return null;
        });
        return make("WorkAhead", new Class<?>[] {Executor.class, work}, threads, noting);
    }

    private static void await(CountDownLatch latch) {
        try {
            QaServerContext.check(latch.await(1, TimeUnit.MINUTES), "the threads do not start");
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Threads that end with a test. */
    private record Threads(ExecutorService pool) implements AutoCloseable {
        Threads(int count) {
            this(Executors.newFixedThreadPool(count));
        }

        @Override
        public void close() {
            pool.shutdownNow();
        }
    }

    // ---- What they are like ----

    /** The paths of one world, with their lengths from the shortest to the longest and how many of them go from one land into another. */
    private record Look(String text, List<Double> lengths, long linking) {
    }

    private static Look look(String world, List<Way> ways, RandomState state) {
        List<Way> mains = ways.stream().filter(way -> !way.isBranch() && !way.isCastle()).toList();
        QaServerContext.check(mains.size() >= FEWEST && mains.size() <= MOST, mains.size() + " footpaths");
        List<Double> lengths = mains.stream().map(Way::length).sorted().toList();
        QaServerContext.check(lengths.get(lengths.size() / 8) < SHORT, "hardly any short footpath: " + lengths);
        long forked = mains.stream().filter(way -> ways.stream().anyMatch(other -> other.path() == way.path() && other.isBranch())).count();
        QaServerContext.check(forked >= 3 && forked < mains.size() / 2, forked + " of " + mains.size() + " footpaths have branches");
        long linking = mains.stream().filter(way -> way.points().stream().map(point -> land(point, state)).distinct().count() > 1).count();
        castle(ways.stream().filter(Way::isCastle).toList());
        apart(ways);
        ways.forEach(way -> allowed(way, state));
        long bridges = ways.stream().flatMap(way -> way.bridges().stream()).filter(Bridge::isBridge).count();
        long stones = ways.stream().mapToLong(way -> way.bridges().size()).sum() - bridges;
        String text = world + ": " + mains.size() + " footpaths of " + Math.round(lengths.get(0)) + " to " + Math.round(lengths.get(lengths.size() - 1)) + " blocks, half of them under "
                + Math.round(lengths.get(lengths.size() / 2)) + ", " + forked + " with branches, " + linking + " into other lands, " + bridges + " footbridges and " + stones
                + " brooks with stones";
        return new Look(text, lengths, linking);
    }

    /** What is so in all worlds taken together. One alone may have larger lands or more sea, and no long path or fewer that link two lands. */
    private static void alike(List<Look> looks) {
        long all = looks.stream().mapToLong(look -> look.lengths().size()).sum();
        long linking = looks.stream().mapToLong(Look::linking).sum();
        QaServerContext.check(linking > 0.8 * all, "only " + linking + " of " + all + " footpaths go from one land into another");
        long far = looks.stream().flatMap(look -> look.lengths().stream()).filter(length -> length > LONG).count();
        QaServerContext.check(far >= looks.size(), "only " + far + " long footpaths in " + looks.size() + " worlds");
    }

    private static GielinorBiome land(Point point, RandomState state) {
        return LandGrid.group(LandGrid.land((int) Math.floor(point.x()), (int) Math.floor(point.z()), state.sampler()));
    }

    private static void castle(List<Way> ways) {
        QaServerContext.check(!ways.isEmpty(), "no footpath from Lumbridge Castle");
        Point first = ways.get(0).points().get(0);
        QaServerContext.check(Math.hypot(first.x(), first.z()) < GATE || ways.size() == 1, "the footpath begins far from the castle: " + first);
        QaServerContext.check(ways.stream().anyMatch(way -> way.length() > SHORTEST_OF_CASTLE), "the footpaths from the castle end at once");
    }

    private static void apart(List<Way> ways) {
        for (Way way : ways) {
            for (Way other : ways) {
                if (other.path() > way.path()) {
                    double least = way.points().stream().mapToDouble(point -> away(point, other)).min().orElseThrow();
                    QaServerContext.check(least > APART, "two footpaths are only " + least + " blocks apart at " + way.points().get(0));
                }
            }
        }
    }

    private static double away(Point point, Way other) {
        double least = Double.MAX_VALUE;
        for (Point place : other.points()) {
            least = Math.min(least, Math.hypot(place.x() - point.x(), place.z() - point.z()));
        }
        return least;
    }

    /** None is in a land without paths, or at sea, and none goes far into a wild land, where it fades. */
    private static void allowed(Way way, RandomState state) {
        double wildSince = -1;
        // The castle's go on over a river at the border.
        int bridged = way.isCastle() ? way.bridges().stream().mapToInt(Bridge::length).sum() : 0;
        for (Point point : way.points()) {
            GielinorBiome land = land(point, state);
            QaServerContext.check(land != GielinorBiome.KARAMJA_JUNGLE && land != GielinorBiome.FOSSIL_VALLEY, "a footpath in " + land + " at " + point);
            boolean isWild = land == GielinorBiome.WILDERNESS || land == GielinorBiome.TIRANNWN_FOREST;
            wildSince = !isWild ? -1 : wildSince < 0 ? point.along() : wildSince;
            QaServerContext.check(!isWild || point.along() - wildSince < WILD + bridged, "a footpath goes far into " + land + " at " + point);
        }
        Point last = way.points().get(way.points().size() - 1);
        QaServerContext.check(last.strength() < 0.1, "a footpath ends all of a sudden at " + last);
        for (Bridge bridge : way.bridges()) {
            QaServerContext.check(bridge.length() <= (way.isCastle() ? WIDEST_OF_CASTLE : WIDEST), "a bridge of " + bridge.length() + " blocks at " + bridge.from());
        }
    }

    /** In every world, each footpath from the castle comes into another land before it fades. Only a castle on an island or in the jungle has none. */
    static void fromCastle(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        ServerLevel level = GielinorMap.level(q);
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        int count = q.spec.exhaustive() ? CASTLES : QUICK_CASTLES;
        List<Integer> ways = new ArrayList<>();
        List<Integer> longest = new ArrayList<>();
        QaWork.inOrder(q, LongStream.concat(LongStream.of(SEEDS), LongStream.range(FIRST_CASTLE, FIRST_CASTLE + count)).boxed().toList(), seed -> {
            RandomState state = worlds.apply(seed);
            List<Way> found = FootpathChart.of(generator, state, level).around(0);
            for (Way way : found) {
                QaServerContext.check(isOut(way, state), "in the world " + seed + " a footpath from the castle never comes out of Misthalin: " + way.points().get(0)
                        + " to " + way.points().get(way.points().size() - 1));
            }
            return found;
        }, found -> {
            ways.add(found.size());
            longest.add(found.stream().flatMap(way -> way.bridges().stream()).mapToInt(Bridge::length).max().orElse(0));
        });
        long none = ways.stream().filter(number -> number == 0).count();
        q.note(ways.stream().mapToInt(Integer::intValue).sum() + " footpaths from " + ways.size() + " castles, none from " + none + ". The longest bridge of each: " + longest);
        QaServerContext.check(none <= MOST_CUT_OFF * ways.size(), none + " of " + ways.size() + " castles have no footpath");
    }

    /** Whether one can walk along it on dry ground of another land for a while. A river there has that land's climate too, but does not count. */
    private static boolean isOut(Way way, RandomState state) {
        double since = -1;
        for (Point point : way.points()) {
            boolean isThere = point.strength() >= 0.5 && isElsewhere(land(point, state)) && isDry(point, state.sampler());
            since = !isThere ? -1 : since < 0 ? point.along() : since;
            if (isThere && point.along() - since >= DEEP) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDry(Point point, Climate.Sampler sampler) {
        int x = (int) Math.floor(point.x());
        int z = (int) Math.floor(point.z());
        GielinorBiome biome = GielinorMap.biome(x, z, sampler);
        return biome != GielinorBiome.GIELINOR_RIVER && biome != GielinorBiome.GIELINOR_OCEAN && GielinorMap.height(x, z, sampler) >= DRY;
    }

    private static boolean isElsewhere(GielinorBiome land) {
        return land != GielinorBiome.MISTHALIN_PLAINS && land != GielinorBiome.GIELINOR_OCEAN;
    }

    // ---- As laid ----

    /** One can walk from the castle along a path without a wall or a tree in the way, and over a bridge and stones that lie in several chunks. */
    static void walked(QaServerContext q) {
        List<Way> ways = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            return FootpathChart.of(level.getChunkSource().getGenerator(), level.getChunkSource().randomState(), level).around(REACH / 2);
        });
        Way castle = ways.stream().filter(Way::isCastle).findFirst().orElseThrow();
        int[] sums = new int[4];
        for (int i = 0; i < STRETCHES && (i + 1) * STRETCH < castle.length(); i++) {
            stretch(q, castle, i * STRETCH, sums);
        }
        Climate.Sampler sampler = q.server(() -> GielinorMap.level(q).getChunkSource().randomState().sampler());
        ways.stream().filter(way -> !way.isCastle() && WOODED.contains(middle(way, sampler))).sorted(Comparator.comparingDouble(way -> far(way.points().get(0))))
                .limit(WOODS).toList().forEach(way -> stretch(q, way, (int) (way.points().get(0).along() + way.length() / 2 - STRETCH / 2.0), sums));
        q.note(sums[1] + " of " + sums[0] + " blocks are trodden, " + sums[2] + " steps too high, " + sums[3] + " with wood or leaves in the way");
        QaServerContext.check(sums[1] > 0.85 * sums[0], "only " + sums[1] + " of " + sums[0] + " blocks along a footpath are trodden");
        QaServerContext.check(sums[2] <= 0.02 * sums[0], sums[2] + " steps of " + sums[0] + " are too high to walk");
        QaServerContext.check(sums[3] == 0, sums[3] + " blocks of trees stand on a footpath");
        cross(q, closest(ways, Bridge::isBridge));
        cross(q, ways.stream().filter(Way::isCastle).flatMap(way -> way.bridges().stream()).filter(Bridge::isBridge).max(Comparator.comparingInt(Bridge::length)).orElseThrow());
        cross(q, closest(ways, bridge -> !bridge.isBridge()));
    }

    private static double far(Point point) {
        return Math.hypot(point.x(), point.z());
    }

    private static GielinorBiome middle(Way way, Climate.Sampler sampler) {
        Point point = way.points().get(way.points().size() / 2);
        return GielinorMap.biome((int) Math.floor(point.x()), (int) Math.floor(point.z()), sampler);
    }

    private static Bridge closest(List<Way> ways, Predicate<Bridge> wanted) {
        return ways.stream().flatMap(way -> way.bridges().stream()).filter(wanted).min(Comparator.comparingDouble(bridge -> bridge.from().distSqr(BlockPos.ZERO)))
                .orElseThrow(() -> new AssertionError("no crossing"));
    }

    private static void stretch(QaServerContext q, Way way, int from, int[] sums) {
        List<BlockPos> columns = new ArrayList<>();
        for (int i = 1; i < way.points().size(); i++) {
            Point before = way.points().get(i - 1);
            Point point = way.points().get(i);
            boolean isOver = way.bridges().stream().anyMatch(bridge -> Math.min(away(point, bridge.from()), away(point, bridge.to())) < bridge.length() + LANDING);
            for (double on = Math.ceil(before.along()); on < point.along() && !isOver && point.strength() >= 1; on++) {
                double part = (on - before.along()) / (point.along() - before.along());
                if (on >= from && on < from + STRETCH) {
                    columns.add(new BlockPos((int) Math.floor(before.x() + part * (point.x() - before.x())), 0, (int) Math.floor(before.z() + part * (point.z() - before.z()))));
                }
            }
        }
        if (columns.isEmpty()) {
            return;
        }
        BlockPos middle = columns.get(columns.size() / 2);
        try (GielinorChunks ignored = GielinorChunks.finished(q, new GielinorMap.Spot(middle.getX(), middle.getZ()), STRETCH / 2 + 8)) {
            q.server(() -> count(GielinorMap.level(q), columns, sums));
        }
    }

    private static double away(Point point, BlockPos pos) {
        return Math.hypot(point.x() - pos.getX(), point.z() - pos.getZ());
    }

    private static void count(ServerLevel level, List<BlockPos> columns, int[] sums) {
        int last = Integer.MIN_VALUE;
        for (BlockPos column : columns) {
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below();
            BlockState state = level.getBlockState(top);
            sums[0]++;
            sums[1] += state.is(Blocks.DIRT_PATH) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.GRAVEL) || state.getBlock() instanceof SlabBlock ? 1 : 0;
            sums[2] += last != Integer.MIN_VALUE && Math.abs(top.getY() - last) > 1 ? 1 : 0;
            sums[3] += state.is(BlockTags.LOGS) || level.getBlockState(top.above()).is(BlockTags.LEAVES) || level.getBlockState(top.above(2)).is(BlockTags.LEAVES) ? 1 : 0;
            last = top.getY();
        }
    }

    private static void cross(QaServerContext q, Bridge bridge) {
        GielinorMap.Spot middle = new GielinorMap.Spot((bridge.from().getX() + bridge.to().getX()) / 2, (bridge.from().getZ() + bridge.to().getZ()) / 2);
        try (GielinorChunks ignored = GielinorChunks.finished(q, middle, bridge.length() / 2 + 8)) {
            q.note(q.server(() -> bridge.isBridge() ? deck(GielinorMap.level(q), bridge) : stones(GielinorMap.level(q), bridge)));
        }
    }

    private static BlockPos at(Bridge bridge, int on, int beside) {
        int x = Integer.signum(bridge.to().getX() - bridge.from().getX());
        int z = Integer.signum(bridge.to().getZ() - bridge.from().getZ());
        return bridge.from().offset(on * x + beside * z, 0, on * z + beside * x);
    }

    /** The boards are half a block higher or lower from one column to the next at the most, with a rail on both sides. */
    private static String deck(ServerLevel level, Bridge bridge) {
        ramp(level, bridge, -RAMP, 0);
        ramp(level, bridge, bridge.length() + 1, bridge.length() + 1 + RAMP);
        double last = standing(level, at(bridge, 0, 0));
        for (int on = 1; on <= bridge.length() + 1; on++) {
            BlockPos at = at(bridge, on, 0);
            double height = standing(level, at);
            QaServerContext.check(Math.abs(height - last) <= 1, "a step from " + last + " to " + height + " on the bridge at " + at);
            last = height;
            if (on <= bridge.length()) {
                BlockState boards = level.getBlockState(at.atY((int) Math.ceil(height) - 1));
                QaServerContext.check(boards.getBlock() instanceof SlabBlock, "no boards but " + boards + " on the bridge at " + at);
                for (int side : new int[] {-RAIL, RAIL}) {
                    double rail = standing(level, at(bridge, on, side));
                    QaServerContext.check(rail >= height + 0.9, "no rail on the bridge at " + at(bridge, on, side) + ", only " + rail + " beside " + height);
                }
            }
        }
        return "a bridge of " + bridge.length() + " blocks at " + bridge.from().toShortString();
    }

    /** However steep the bank, one can walk down to the bridge and up again. */
    private static void ramp(ServerLevel level, Bridge bridge, int from, int to) {
        for (int on = from; on < to; on++) {
            double height = standing(level, at(bridge, on, 0));
            double next = standing(level, at(bridge, on + 1, 0));
            QaServerContext.check(Math.abs(next - height) <= JUMP, "a step from " + height + " to " + next + " beside the bridge, at " + at(bridge, on + 1, 0));
        }
    }

    /** No gap between two stones is too wide for a jump. */
    private static String stones(ServerLevel level, Bridge bridge) {
        int gap = 0;
        for (int on = 1; on <= bridge.length(); on++) {
            boolean isDry = false;
            for (int beside = -1; beside <= 1; beside++) {
                BlockPos at = at(bridge, on, beside);
                isDry |= standing(level, at) > 62.5;
            }
            gap = isDry ? 0 : gap + 1;
            QaServerContext.check(gap <= 2, "a gap of " + gap + " blocks between stones at " + at(bridge, on, 0));
        }
        return "stones over " + bridge.length() + " blocks at " + bridge.from().toShortString();
    }

    /** The height on which one stands in a column, leaves and branches overhead aside. */
    private static double standing(ServerLevel level, BlockPos column) {
        for (int y = 90; y > 40; y--) {
            BlockPos at = column.atY(y);
            BlockState state = level.getBlockState(at);
            if (isInTheWay(level, at) && !(state.is(BlockTags.LOGS) && isOverhead(level, at))) {
                // A fence is one and a half blocks high.
                return y + state.getCollisionShape(level, at).max(Direction.Axis.Y);
            }
        }
        return 0;
    }

    /** Whether there is room for somebody below a log and those that it stands on. */
    private static boolean isOverhead(ServerLevel level, BlockPos log) {
        BlockPos below = log.below();
        for (int i = 0; i < TALLEST && level.getBlockState(below).is(BlockTags.LOGS); i++) {
            below = below.below();
        }
        return !isInTheWay(level, below) && !isInTheWay(level, below.below());
    }

    private static boolean isInTheWay(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return !state.is(BlockTags.LEAVES) && !state.getCollisionShape(level, at).isEmpty();
    }
}
