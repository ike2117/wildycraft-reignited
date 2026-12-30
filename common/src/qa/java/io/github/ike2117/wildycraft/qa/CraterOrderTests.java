package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.feature.WarCratersFeature;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * The craters of the Wilderness come out the same whichever chunk is finished first. The craters are those of the test world, but they are
 * dug into even land that only exists here, so that every one of them can be dug again in another order.
 */
final class CraterOrderTests {
    /** A square of chunks in the Wilderness, all of which are asked for their craters, and a wide one of which only some are. */
    private static final int CHUNKS = 160;
    private static final int WIDE = 160;
    private static final int APART = 4;
    /** Shell holes have 100 and never glow. */
    private static final int GLOWING = 30;
    private static final int HOLE = 100;
    private static final int LEAST = 15;
    private static final int SHELLS = 3;
    /** As in WarCratersFeature: where the noise for the floors is. */
    private static final int LUMPS = 9_000;
    /** The craters whose whole surroundings are dug, and how many chunks to each side. */
    private static final int WHOLE = 8;
    private static final int AROUND = 3;
    /** So close to its middle a wide crater is surely deep, and the land's highest block. */
    private static final int CORE = 4;
    private static final int TOP = 100;
    private static final int LOOSE = 12;
    /**
     * Craters that are not in any world, at places where the noise makes a floor uneven right beside a core, and how many places at most are
     * looked at for them. There the edge of the core lies so many blocks from the middle.
     */
    private static final int MADE = 1000;
    private static final int LOOKED = 4_000_000;
    private static final int ROW = 2000;
    private static final int BESIDE = 5;
    private static final double BENT = -0.7;
    private static final double LOW = -0.2;
    private static final int EDGE = 3;
    private static final int SMALLEST = 11;
    private static final int SIZES = 9;
    private static final int DUG = 2 * CORE + 3;

    /** One crater or shell hole. */
    private record Hole(int x, int z, int radius, int glow, int reach) {
        static Hole of(Object crater) throws ReflectiveOperationException {
            return new Hole((int) QaReflect.get(crater, "x"), (int) QaReflect.get(crater, "z"), (int) QaReflect.get(crater, "radius"),
                    (int) QaReflect.get(crater, "glow"), (int) QaReflect.call(crater, "reach"));
        }

        boolean reaches(int chunkX, int chunkZ) {
            return x + reach >= chunkX << 4 && x - reach <= (chunkX << 4) + 15 && z + reach >= chunkZ << 4 && z - reach <= (chunkZ << 4) + 15;
        }
    }

    private CraterOrderTests() {
    }

    static void sameInAnyOrder(QaServerContext q) {
        GielinorMap.Spot middle = GielinorMap.known(q).inside(GielinorBiome.WILDERNESS);
        List<Hole> craters = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            shellHoles(level, everyChunkKnows(level, middle));
            Set<Hole> found = new LinkedHashSet<>();
            lists(level, new GielinorMap.Spot(0, 0), WIDE, APART).forEach(found::addAll);
            return found.stream().filter(hole -> hole.glow() < HOLE).toList();
        });
        long cores = craters.stream().filter(hole -> hole.glow() < GLOWING).count();
        QaServerContext.check(cores >= LEAST, "only " + cores + " craters with a molten core");
        for (boolean caves : new boolean[] {false, true}) {
            int lava = q.server(() -> craters.stream().mapToInt(crater -> dig(GielinorMap.level(q), crater, 1, caves)).sum());
            q.note(lava + " blocks of lava in " + craters.size() + " craters" + (caves ? " above caves" : ""));
            QaServerContext.check(lava > 4 * cores, "only " + lava + " blocks of lava in " + cores + " cores");
        }
        for (boolean caves : new boolean[] {false, true}) {
            q.note(q.server(() -> made(GielinorMap.level(q), caves)) + " blocks of lava in " + MADE + " more" + (caves ? " above caves" : ""));
        }
        q.server(() -> craters.stream().limit(WHOLE).forEach(crater -> dig(GielinorMap.level(q), crater, AROUND, false)));
    }

    /** The craters and shell holes that chunks of a square around a place know of: every one of them, or one of so many along each side. */
    private static List<Set<Hole>> lists(ServerLevel level, GielinorMap.Spot middle, int side, int apart) throws ReflectiveOperationException {
        Class<?> field = Class.forName("io.github.ike2117.wildycraft.world.feature.Battlefield");
        Method craters = WarCratersFeature.class.getDeclaredMethod("craters", field);
        Constructor<?> battlefield = field.getDeclaredConstructor(WorldGenLevel.class, BlockPos.class);
        craters.setAccessible(true);
        battlefield.setAccessible(true);
        List<Set<Hole>> lists = new ArrayList<>();
        for (int i = 0; i < side * side; i++) {
            BlockPos corner = corner((middle.x() >> 4) + (i % side - side / 2) * apart, (middle.z() >> 4) + (i / side - side / 2) * apart);
            Set<Hole> here = new LinkedHashSet<>();
            for (Object crater : (List<?>) craters.invoke(null, battlefield.newInstance(level, corner))) {
                here.add(Hole.of(crater));
            }
            lists.add(here);
        }
        return lists;
    }

    /** Every chunk that a crater or a shell hole reaches into knows of it, or its edge would be cut off at the border. */
    private static Set<Hole> everyChunkKnows(ServerLevel level, GielinorMap.Spot middle) throws ReflectiveOperationException {
        List<Set<Hole>> lists = lists(level, middle, CHUNKS, 1);
        Set<Hole> all = new LinkedHashSet<>();
        lists.forEach(all::addAll);
        QaServerContext.check(all.stream().filter(hole -> hole.glow() == HOLE).count() >= LEAST, "only " + all.size() + " craters and shell holes");
        for (Hole hole : all) {
            for (int i = 0; i < CHUNKS * CHUNKS; i++) {
                int x = (middle.x() >> 4) + i % CHUNKS - CHUNKS / 2;
                int z = (middle.z() >> 4) + i / CHUNKS - CHUNKS / 2;
                QaServerContext.check(!hole.reaches(x, z) || lists.get(i).contains(hole), "the chunk " + x + ", " + z + " does not know of " + hole);
            }
        }
        return all;
    }

    /** Shell holes with their middle at the border of a chunk, and no other crater there, are dug on both sides of it. */
    private static void shellHoles(ServerLevel level, Set<Hole> all) {
        int dug = 0;
        for (Hole hole : all) {
            boolean alone = all.stream().noneMatch(other -> other != hole && Math.max(Math.abs(other.x() - hole.x()), Math.abs(other.z() - hole.z()))
                    <= other.reach() + 1);
            int west = hole.x() & 15;
            if (hole.glow() != HOLE || !alone || west != 0 && west != 15) {
                continue;
            }
            dug++;
            int beyond = hole.x() + (west == 0 ? -1 : 1);
            for (Land land : finished(level, hole, 1, false)) {
                QaServerContext.check(land.top(hole.x(), hole.z(), false) < TOP, "nothing is dug in the middle of " + hole);
                QaServerContext.check(land.top(beyond, hole.z(), false) < TOP, "nothing is dug beyond the border of a chunk in " + hole);
            }
        }
        QaServerContext.check(dug >= SHELLS, "only " + dug + " shell holes at the border of a chunk");
    }

    /** Digs the middles of many craters one column after the other, from both ends. */
    private static int made(ServerLevel level, boolean caves) throws ReflectiveOperationException {
        Class<?> field = Class.forName("io.github.ike2117.wildycraft.world.feature.Battlefield");
        Class<?> crater = Class.forName(WarCratersFeature.class.getName() + "$Crater");
        Method of = crater.getDeclaredMethod("of", field, int.class, int.class, int.class, int.class);
        Method column = WarCratersFeature.class.getDeclaredMethod("column", field, List.class, int.class, int.class);
        Constructor<?> battlefield = field.getDeclaredConstructor(WorldGenLevel.class, BlockPos.class);
        of.setAccessible(true);
        column.setAccessible(true);
        battlefield.setAccessible(true);
        int lava = 0;
        List<BlockPos> uneven = uneven((NormalNoise) QaReflect.get(battlefield.newInstance(level, BlockPos.ZERO), "bends"));
        for (int i = 0; i < MADE; i++) {
            int x = uneven.get(i).getX();
            int z = uneven.get(i).getZ();
            Land[] lands = {new Land(level, caves), new Land(level, caves)};
            Object made = null;
            for (int j = 0; j < 2 * DUG * DUG; j++) {
                Land land = lands[j / (DUG * DUG)];
                Object at = battlefield.newInstance(land.view, new BlockPos(x, 0, z));
                made = of.invoke(null, at, x, z, SMALLEST + i % SIZES, 0);
                int next = j < DUG * DUG ? j : 2 * DUG * DUG - 1 - j;
                column.invoke(null, at, List.of(made), x + next % DUG - DUG / 2, z + next / DUG - DUG / 2);
            }
            same(Hole.of(made), lands[0], lands[1]);
            lava += look(Hole.of(made), lands[0]);
        }
        return lava;
    }

    private static List<BlockPos> uneven(NormalNoise bends) {
        List<BlockPos> found = new ArrayList<>();
        for (int i = 0; i < LOOKED && found.size() < MADE; i++) {
            int x = i % ROW * BESIDE;
            int z = i / ROW * BESIDE;
            if (bends.getValue(x, 0, z) < BENT && bends.getValue(x, LUMPS, z) < LOW) {
                found.add(new BlockPos(x - EDGE, 0, z));
            }
        }
        QaServerContext.equal(found.size(), MADE, "places with uneven ground");
        return found;
    }

    private static BlockPos corner(int chunkX, int chunkZ) {
        return new BlockPos(chunkX << 4, 0, chunkZ << 4);
    }

    /** Digs the chunks around a crater in two orders, and returns how much lava is there. */
    private static int dig(ServerLevel level, Hole hole, int around, boolean caves) {
        List<Land> lands = finished(level, hole, around, caves);
        return look(hole, lands.get(0));
    }

    /** The land around a crater, with its chunks finished one after the other and the other way round. Both have to be the same. */
    private static List<Land> finished(ServerLevel level, Hole hole, int around, boolean caves) {
        List<BlockPos> chunks = new ArrayList<>();
        for (int i = 0; i < (2 * around + 1) * (2 * around + 1); i++) {
            chunks.add(corner((hole.x() >> 4) + i % (2 * around + 1) - around, (hole.z() >> 4) + i / (2 * around + 1) - around));
        }
        Land one = new Land(level, caves);
        chunks.forEach(one::finish);
        Collections.reverse(chunks);
        Land other = new Land(level, caves);
        chunks.forEach(other::finish);
        same(hole, one, other);
        return List.of(one, other);
    }

    private static void same(Hole hole, Land one, Land other) {
        Set<BlockPos> differ = new LinkedHashSet<>(one.blocks.keySet());
        differ.addAll(other.blocks.keySet());
        differ.removeIf(pos -> one.get(pos).equals(other.get(pos)));
        QaServerContext.check(differ.isEmpty(), differ.size() + " blocks around " + hole + " depend on the order of the chunks, caves " + one.caves + ": "
                + differ.stream().limit(4).map(pos -> pos.toShortString() + " " + one.get(pos) + " or " + other.get(pos)).toList());
    }

    /** Checks the middle of a crater, and returns how much lava is there. */
    private static int look(Hole hole, Land one) {
        boolean caves = one.caves;
        for (int i = 0; i < (2 * CORE + 1) * (2 * CORE + 1); i++) {
            int dx = i % (2 * CORE + 1) - CORE;
            int dz = i / (2 * CORE + 1) - CORE;
            boolean deep = dx * dx + dz * dz > CORE * CORE || one.top(hole.x() + dx, hole.z() + dz, false) < TOP;
            QaServerContext.check(deep, "old ground stands " + dx + ", " + dz + " from the middle of " + hole + ", caves " + caves);
        }
        return one.lava();
    }

    /** Even land of stone, with caves in it or without. A chunk of it is finished when it has its craters, and nothing else. */
    private static final class Land {
        private final Map<BlockPos, BlockState> blocks = new HashMap<>();
        private final ServerLevel level;
        private final boolean caves;
        private final WorldGenLevel view;

        Land(ServerLevel level, boolean caves) {
            this.level = level;
            this.caves = caves;
            view = (WorldGenLevel) Proxy.newProxyInstance(CraterOrderTests.class.getClassLoader(), new Class<?>[] {WorldGenLevel.class}, this::answer);
        }

        void finish(BlockPos corner) {
            new WarCratersFeature().place(new FeaturePlaceContext<>(Optional.empty(), view, level.getChunkSource().getGenerator(),
                    RandomSource.create(1), corner, NoneFeatureConfiguration.INSTANCE));
        }

        /** What the craters ask of a world. The rest of it is that of the real one. */
        private Object answer(Object proxy, Method method, Object[] args) throws ReflectiveOperationException {
            return switch (method.getName()) {
                case "getLevel" -> level;
                case "getBlockState" -> get((BlockPos) args[0]);
                case "getFluidState" -> get((BlockPos) args[0]).getFluidState();
                case "setBlock" -> {
                    blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                    yield true;
                }
                case "getHeight" -> height((Heightmap.Types) args[0], (int) args[1], (int) args[2]);
                default -> real(method, args);
            };
        }

        private Object real(Method method, Object[] args) throws ReflectiveOperationException {
            try {
                return method.invoke(level, args);
            } catch (InvocationTargetException e) {
                throw new IllegalStateException(e);
            }
        }

        private int height(Heightmap.Types type, int x, int z) {
            return switch (type) {
                case OCEAN_FLOOR_WG, WORLD_SURFACE_WG -> TOP + 1;
                case OCEAN_FLOOR -> top(x, z, false) + 1;
                default -> top(x, z, true) + 1;
            };
        }

        /** The Y of the highest block of a column. */
        int top(int x, int z, boolean fluids) {
            for (int y = TOP + LOOSE; y > 0; y--) {
                BlockState state = get(new BlockPos(x, y, z));
                if (GroundBlocks.isSolid(state) || fluids && !state.getFluidState().isEmpty()) {
                    return y;
                }
            }
            return 0;
        }

        BlockState get(BlockPos pos) {
            BlockState changed = blocks.get(pos);
            if (changed != null) {
                return changed;
            }
            // Holes of one block everywhere, but not at the surface, where they would be water or pits.
            boolean hollow = caves && pos.getY() < TOP - 1 && RandomSource.create(pos.asLong()).nextInt(3) == 0;
            return pos.getY() > TOP || hollow ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState();
        }

        /** Counts the lava, which must have no way out. */
        int lava() {
            int count = 0;
            for (Map.Entry<BlockPos, BlockState> block : blocks.entrySet()) {
                if (!block.getValue().is(Blocks.LAVA)) {
                    continue;
                }
                count++;
                for (Direction side : Direction.values()) {
                    BlockPos beside = block.getKey().relative(side);
                    QaServerContext.check(side == Direction.UP || get(beside).is(Blocks.LAVA) || GroundBlocks.isSolid(get(beside)),
                            "the lava at " + block.getKey().toShortString() + " runs out to " + beside.toShortString() + ", caves " + caves);
                }
            }
            return count;
        }
    }
}
