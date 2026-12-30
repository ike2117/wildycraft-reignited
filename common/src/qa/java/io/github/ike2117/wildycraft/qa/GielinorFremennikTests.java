package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;

/** Server-safe tests for the Fremennik peaks: they are high, and there is a way through them on foot. */
final class GielinorFremennikTests {
    private static final int REACH = 2800;
    private static final int STEP = 20;
    private static final int SIZE = 2 * REACH / STEP + 1;
    private static final int SEEDS = 12;
    /** The land of mountains worth the name, in places of the grid: some 320 by 320 blocks. */
    private static final int LARGE = 256;
    private static final int ENOUGH = 8;
    private static final double HIGH = 170;
    /** A pass is all lower than this, and a player can walk on it wherever it does not rise faster than one block for each. */
    private static final double PASS = 112;
    private static final double SLOPE = 0.9 * STEP;
    /** From one end of a pass to the other, in blocks. */
    private static final double THROUGH = 150;

    /** Mountains that hang together. */
    private record Range(long seed, int x, int z, int places, double top, double pass) {
    }

    private GielinorFremennikTests() {
    }

    static void everywhere(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        List<Range> all = new ArrayList<>();
        QaWork.inOrder(q, LongStream.range(0, SEEDS).boxed().toList(), seed -> ranges(worlds.apply(seed).sampler(), seed), all::addAll);
        q.note(all.size() + " ranges in " + SEEDS + " worlds: " + all);
        QaServerContext.check(all.size() >= ENOUGH, "only " + all.size() + " ranges in " + SEEDS + " worlds");
        for (Range range : all) {
            QaServerContext.check(range.top() > HIGH, "low mountains: " + range);
            QaServerContext.check(range.pass() >= THROUGH, "no way through the mountains: " + range);
        }
    }

    private static List<Range> ranges(Climate.Sampler sampler, long seed) {
        double[] heights = new double[SIZE * SIZE];
        for (int i = 0; i < heights.length; i++) {
            int x = i / SIZE * STEP - REACH;
            int z = i % SIZE * STEP - REACH;
            if (GielinorMap.biome(x, z, sampler) == GielinorBiome.FREMENNIK_PEAKS) {
                heights[i] = GielinorMap.height(x, z, sampler);
            }
        }
        List<Range> found = new ArrayList<>();
        boolean[] seen = new boolean[heights.length];
        boolean[] walked = new boolean[heights.length];
        for (int i = 0; i < heights.length; i++) {
            List<Integer> range = heights[i] > 0 && !seen[i] ? range(heights, seen, i) : List.of();
            if (range.size() < LARGE) {
                continue;
            }
            double top = range.stream().mapToDouble(place -> heights[place]).max().orElseThrow();
            double pass = 0;
            for (int place : range) {
                pass = walked[place] || !isLow(heights[place]) ? pass : Math.max(pass, through(heights, walked, place));
            }
            found.add(new Range(seed, i / SIZE * STEP - REACH, i % SIZE * STEP - REACH, range.size(), top, pass));
        }
        return found;
    }

    private static List<Integer> range(double[] heights, boolean[] seen, int from) {
        List<Integer> places = new ArrayList<>(List.of(from));
        seen[from] = true;
        for (int next = 0; next < places.size(); next++) {
            for (int side = 0; side < 4; side++) {
                int beside = LandGrid.beside(places.get(next), side, SIZE);
                if (beside >= 0 && !seen[beside] && heights[beside] > 0) {
                    seen[beside] = true;
                    places.add(beside);
                }
            }
        }
        return places;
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
                int beside = LandGrid.beside(place, side, SIZE);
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
