package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomState;

/** The oases of the Kharidian Desert. They were once strips along rivers, at the desert's borders. */
final class GielinorOasisTests {
    private static final long[] SEEDS = {-5_231_984_226_582_135_237L, 42, 123, 987654321, 0, 1, 2, 3, 4, 5, 6, 7};
    /** Blocks between two samples, and how far they go along each axis. */
    private static final int STEP = 16;
    private static final int REACH = 3400;
    private static final int SIZE = 2 * REACH / STEP + 1;
    /** An oasis has only desert around it for this many samples, and is no smaller than so many of them: 60 by 60 blocks. */
    private static final int AROUND = 2;
    private static final int SMALLEST = 14;
    /** In all those worlds, on average. Not every one has a desert close to the origin. */
    private static final int FEWEST = 2;

    /** The width of a square around an oasis, in chunks. */
    private static final int CHUNKS = 14;
    /** The Y of the highest block of water. */
    private static final int WATER = 62;
    private static final int[] ENOUGH = {1200, 5000, 60};
    /** As in GielinorOases: how far an oasis shapes the ground, in its radii. */
    private static final double SHAPED = 2.1;
    /** Places on the edge of that, a very short way across it, the height of the ground without oases, and what counts as a step. */
    private static final int EDGE = 180;
    private static final double HAIR = 0.01;
    private static final double DUNE = 90;
    private static final double STEEPEST = 0.05;

    /** How many oases one world has, and the steps in its ground at places where two of them shape that. */
    private record Meeting(int oases, List<Double> met) {
    }

    private record Oases(int count, List<String> flaws) {
    }

    private GielinorOasisTests() {
    }

    /** In each direction from the origin, so many of the cells in which GielinorOases puts one at most. */
    private static final int CELLS = 30;

    /** Where a second oasis begins to shape the ground, there is no step in it, although the first one does so there as well. */
    static void meet(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        int[] places = new int[2];
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> steps(worlds.apply(seed).sampler()), steps -> {
            places[0] += steps.met().size();
            places[1] += steps.oases();
            for (double step : steps.met()) {
                QaServerContext.check(step < STEEPEST, "a step of " + step + " blocks between two oases");
            }
        });
        q.note(places[0] + " places are where one of " + places[1] + " oases ends within another");
        QaServerContext.check(places[0] > 0, "no two oases of these worlds meet");
    }

    /** By how much the ground differs over a hair's breadth at places on the edge of all that an oasis shapes, within another one. */
    private static Meeting steps(Climate.Sampler sampler) {
        try {
            Class<?> type = Class.forName("io.github.ike2117.wildycraft.world.GielinorLands");
            Method of = type.getDeclaredMethod("of", Climate.Sampler.class);
            of.setAccessible(true);
            Object lands = of.invoke(null, sampler);
            Constructor<?> maker = Class.forName("io.github.ike2117.wildycraft.world.GielinorOases").getDeclaredConstructor(type);
            maker.setAccessible(true);
            Object oases = maker.newInstance(lands);
            Object borders = QaReflect.get(lands, "borders");
            List<Object> all = all(oases);
            List<Double> steps = new ArrayList<>();
            for (int i = 0; i < all.size() * EDGE; i++) {
                double[] own = oval(all.get(i / EDGE));
                double angle = 2 * Math.PI * (i % EDGE) / EDGE;
                double x = own[0] + own[2] * Math.cos(angle);
                double z = own[1] + own[2] * Math.sin(angle);
                boolean met = false;
                for (Object other : all) {
                    double[] oval = oval(other);
                    met |= other != all.get(i / EDGE) && Math.hypot(x - oval[0], z - oval[1]) < oval[2];
                }
                if (met) {
                    double inside = (double) QaReflect.call(oases, "shape", borders, x - HAIR * Math.cos(angle), z - HAIR * Math.sin(angle), DUNE);
                    double outside = (double) QaReflect.call(oases, "shape", borders, x + HAIR * Math.cos(angle), z + HAIR * Math.sin(angle), DUNE);
                    steps.add(Math.abs(inside - outside));
                }
            }
            return new Meeting(all.size(), steps);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<Object> all(Object oases) throws ReflectiveOperationException {
        List<Object> all = new ArrayList<>();
        for (int i = 0; i < 4 * CELLS * CELLS; i++) {
            Object oasis = QaReflect.call(QaReflect.get(oases, "oases"), "at", i % (2 * CELLS) - CELLS, i / (2 * CELLS) - CELLS);
            if (oasis != null) {
                all.add(oasis);
            }
        }
        return all;
    }

    /** The middle of an oasis, and how far from there it shapes the ground. */
    private static double[] oval(Object oasis) throws ReflectiveOperationException {
        return new double[] {(double) QaReflect.get(oasis, "x"), (double) QaReflect.get(oasis, "z"), SHAPED * (double) QaReflect.get(oasis, "radius")};
    }

    static void oases(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        int[] all = new int[1];
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> Map.entry(seed, look(worlds.apply(seed).sampler())),
                world -> {
                    QaServerContext.check(world.getValue().flaws().isEmpty(), "with seed " + world.getKey() + ": "
                            + world.getValue().flaws().stream().limit(5).toList());
                    all[0] += world.getValue().count();
                });
        q.note(all[0] + " oases in " + SEEDS.length + " worlds");
        QaServerContext.check(all[0] >= FEWEST * SEEDS.length, "only " + all[0] + " oases in " + SEEDS.length + " worlds");
        GielinorMap.Spot middle = GielinorMap.known(q).inside(GielinorBiome.KHARIDIAN_OASIS);
        int[] counts = new int[ENOUGH.length];
        List<String> leaks = new ArrayList<>();
        for (int i = 0; i < CHUNKS * CHUNKS; i++) {
            int chunkX = (middle.x() >> 4) + i % CHUNKS - CHUNKS / 2;
            int chunkZ = (middle.z() >> 4) + i / CHUNKS - CHUNKS / 2;
            q.server(() -> look(GielinorMap.level(q), chunkX, chunkZ, counts, leaks));
        }
        q.note("an oasis has " + counts[0] + " blocks of open water, " + counts[1] + " of grass and " + counts[2] + " of palm logs");
        for (int i = 0; i < counts.length; i++) {
            QaServerContext.check(counts[i] >= ENOUGH[i], "too little water, grass or palms in an oasis: " + List.of(counts[0], counts[1], counts[2]));
        }
        QaServerContext.check(leaks.isEmpty(), "water of an oasis has no bank at " + leaks.stream().limit(5).toList());
    }

    /** How many oases there are in one world, and everything about them that is not as it should be. */
    private static Oases look(Climate.Sampler sampler) {
        GielinorBiome[] biomes = new GielinorBiome[SIZE * SIZE];
        for (int place = 0; place < biomes.length; place++) {
            biomes[place] = GielinorMap.biome(place / SIZE * STEP - REACH, place % SIZE * STEP - REACH, sampler);
        }
        List<String> flaws = new ArrayList<>();
        boolean[] seen = new boolean[biomes.length];
        int oases = 0;
        for (int place = 0; place < biomes.length; place++) {
            if (biomes[place] != GielinorBiome.KHARIDIAN_OASIS) {
                continue;
            }
            GielinorBiome other = stranger(biomes, place);
            if (other != null) {
                flaws.add("an oasis beside " + other.path() + " at " + (place / SIZE * STEP - REACH) + ", " + (place % SIZE * STEP - REACH));
            }
            oases += !seen[place] && size(biomes, seen, place) >= SMALLEST ? 1 : 0;
        }
        return new Oases(oases, flaws);
    }

    /** What is close to a place in an oasis and is neither that nor desert, or null. */
    private static GielinorBiome stranger(GielinorBiome[] biomes, int place) {
        for (int i = 0; i < (2 * AROUND + 1) * (2 * AROUND + 1); i++) {
            int column = place / SIZE + i % (2 * AROUND + 1) - AROUND;
            int row = place % SIZE + i / (2 * AROUND + 1) - AROUND;
            if (Math.min(column, row) < 0 || Math.max(column, row) >= SIZE) {
                continue;
            }
            GielinorBiome biome = biomes[column * SIZE + row];
            if (biome != GielinorBiome.KHARIDIAN_OASIS && biome != GielinorBiome.KHARIDIAN_DESERT) {
                return biome;
            }
        }
        return null;
    }

    /** The number of samples of the oasis that a place is in. */
    private static int size(GielinorBiome[] biomes, boolean[] seen, int start) {
        int[] queue = new int[biomes.length];
        queue[0] = start;
        seen[start] = true;
        int count = 1;
        for (int next = 0; next < count; next++) {
            for (int side = 0; side < 4; side++) {
                int beside = LandGrid.beside(queue[next], side, SIZE);
                if (beside >= 0 && !seen[beside] && biomes[beside] == GielinorBiome.KHARIDIAN_OASIS) {
                    seen[beside] = true;
                    queue[count++] = beside;
                }
            }
        }
        return count;
    }

    /** Counts what one chunk has, and finds water at the top of a pool that could run off to a side, but where a cave was dug into a bank. */
    private static void look(ServerLevel level, int chunkX, int chunkZ, int[] counts, List<String> leaks) {
        for (int i = 0; i < 9; i++) {
            level.getChunk(chunkX + i % 3 - 1, chunkZ + i / 3 - 1);
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256 * 16; i++) {
            pos.set((chunkX << 4) + (i & 15), WATER + (i >> 8), (chunkZ << 4) + (i >> 4 & 15));
            BlockState state = level.getBlockState(pos);
            counts[1] += state.is(Blocks.GRASS_BLOCK) ? 1 : 0;
            counts[2] += state.is(GielinorBlocks.PALM_LOG.get()) ? 1 : 0;
            if (pos.getY() != WATER || !state.is(Blocks.WATER) || !level.canSeeSky(pos.above())) {
                continue;
            }
            counts[0]++;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState bank = level.getBlockState(pos.relative(side));
                if (bank.is(Blocks.AIR) || bank.getFluidState().is(FluidTags.WATER) && !bank.getFluidState().isSource()) {
                    leaks.add(pos.toShortString());
                }
            }
        }
    }
}
