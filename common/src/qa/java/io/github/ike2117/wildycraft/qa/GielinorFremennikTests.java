package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;

/** Server-safe tests for the Fremennik peaks: every world has them, with a way through on foot. */
final class GielinorFremennikTests {
    private static final int REACH = 2800;
    private static final int STEP = 20;
    private static final int SIZE = 2 * REACH / STEP + 1;
    /** The owner's world, the smallest mountains and the shortest ways found among a hundred worlds, and others. */
    private static final long[] SEEDS = {-5231984226582135237L, 140, 107, 123, 5, 42, 0, 1, 2, 3, -1, 987654321};
    /** The least land in the mountains, in places of the grid: some 220 by 220 blocks. */
    private static final int LEAST = 120;
    private static final double HIGH = 170;
    /** A pass is all lower than this, and a player can walk on it wherever it does not rise faster than one block for each. */
    private static final double PASS = 112;
    private static final double SLOPE = 0.9 * STEP;
    /** From one end of a pass to the other, in blocks. */
    private static final double THROUGH = 150;

    private record Range(long seed, int places, double top, double pass) {
    }

    private GielinorFremennikTests() {
    }

    static void everywhere(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> range(worlds.apply(seed).sampler(), seed), range -> {
            q.note(range.toString());
            QaServerContext.check(range.places() >= LEAST, "hardly any mountains: " + range);
            QaServerContext.check(range.top() > HIGH, "low mountains: " + range);
            QaServerContext.check(range.pass() >= THROUGH, "no way through the mountains: " + range);
        });
    }

    private static Range range(Climate.Sampler sampler, long seed) {
        double[] heights = new double[SIZE * SIZE];
        int places = 0;
        double top = 0;
        for (int i = 0; i < heights.length; i++) {
            int x = i / SIZE * STEP - REACH;
            int z = i % SIZE * STEP - REACH;
            if (GielinorMap.biome(x, z, sampler) == GielinorBiome.FREMENNIK_PEAKS) {
                heights[i] = GielinorMap.height(x, z, sampler);
                places++;
                top = Math.max(top, heights[i]);
            }
        }
        double pass = 0;
        boolean[] seen = new boolean[heights.length];
        for (int i = 0; i < heights.length; i++) {
            if (!seen[i] && isLow(heights[i])) {
                pass = Math.max(pass, through(heights, seen, i));
            }
        }
        return new Range(seed, places, top, pass);
    }

    private static boolean isLow(double height) {
        return height > 0 && height < PASS;
    }

    /** Follows the low ground from a place, and returns how far apart the two farthest ways out of the mountains are. */
    private static double through(double[] heights, boolean[] seen, int from) {
        List<Integer> queue = new ArrayList<>(List.of(from));
        List<Integer> exits = new ArrayList<>();
        seen[from] = true;
        for (int next = 0; next < queue.size(); next++) {
            int place = queue.get(next);
            boolean exit = false;
            for (int side = 0; side < 4; side++) {
                int beside = GielinorMainland.beside(place, side, SIZE);
                exit |= beside < 0 || heights[beside] == 0;
                if (beside >= 0 && !seen[beside] && isLow(heights[beside]) && Math.abs(heights[beside] - heights[place]) <= SLOPE) {
                    seen[beside] = true;
                    queue.add(beside);
                }
            }
            if (exit) {
                exits.add(place);
            }
        }
        double farthest = 0;
        for (int one : exits) {
            for (int other : exits) {
                farthest = Math.max(farthest, Math.hypot(one / SIZE - other / SIZE, one % SIZE - other % SIZE) * STEP);
            }
        }
        return farthest;
    }
}
