package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorChart;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;

/** Lands have patches in each other only where they touch on dry ground, and none on the far bank of a river. */
final class GielinorBankTests {
    private static final int STEP = 4;
    /** Half the width of the land that is looked at in each world. */
    private static final int REACH = 1200;
    private static final int SIZE = 2 * REACH / STEP;
    /** Patches so many samples from the edge are left out, as the land that they belong to may lie beyond it. */
    private static final int EDGE = 50;
    /** Of the patches, one in so many is looked at. */
    private static final int SPARSE = 5;
    /** How far a patch's own land is looked for from it, in samples that are seen. */
    private static final int SEEN = 6000;
    private static final int ENOUGH = 1000;
    /** So many patches in a hundred may have no way: a river may be narrower than what tells of one. */
    private static final double MOST_CUT_OFF = 0.5;
    /** In the world 42 the river between the Wilderness and the Fremennik lands had patches of the first on its west bank. */
    private static final long KNOWN = 42;
    private static final int KNOWN_WEST = -520;
    private static final int KNOWN_EAST = -430;
    private static final int KNOWN_NORTH = -3116;
    private static final int KNOWN_SOUTH = -3088;

    /** A square of land: whose each dry place is, and what it has. Water has neither. */
    private record Land(GielinorBiome[] own, GielinorBiome[] mixed) {
    }

    private GielinorBankTests() {
    }

    static void banks(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        known(worlds.apply(KNOWN).sampler());
        List<int[]> all = new ArrayList<>();
        QaWork.inOrder(q, LongStream.range(0, 4).boxed().toList(), seed -> count(worlds.apply(seed).sampler()), all::add);
        int patches = all.stream().mapToInt(each -> each[0]).sum();
        int cutOff = all.stream().mapToInt(each -> each[1]).sum();
        q.note(cutOff + " of " + patches + " places in patches of another land have no dry way to it");
        QaServerContext.check(patches >= ENOUGH, "only " + patches + " places in patches of another land");
        QaServerContext.check(100.0 * cutOff <= MOST_CUT_OFF * patches, cutOff + " of " + patches + " places are cut off from the land they belong to");
    }

    private static void known(Climate.Sampler sampler) {
        GielinorChart chart = GielinorChart.of(sampler);
        int dry = 0;
        for (int x = KNOWN_WEST; x < KNOWN_EAST; x += STEP) {
            for (int z = KNOWN_NORTH; z <= KNOWN_SOUTH; z += STEP) {
                if (!isWater(GielinorMap.biome(x, z, sampler)) && LandGrid.land(x, z, sampler) == GielinorBiome.FREMENNIK_ICELANDS) {
                    dry++;
                    QaServerContext.equal(LandGrid.group(chart.blended(x, z)), GielinorBiome.FREMENNIK_ICELANDS, "the land on the west bank at " + x + ", " + z);
                }
            }
        }
        QaServerContext.check(dry >= SEEN / 60, "only " + dry + " dry places on the west bank");
    }

    private static boolean isWater(GielinorBiome biome) {
        return biome == GielinorBiome.GIELINOR_RIVER || biome == GielinorBiome.GIELINOR_OCEAN;
    }

    /** How many places were looked at that have another land's biome, and how many of those have none of that land on their side of the water. */
    private static int[] count(Climate.Sampler sampler) {
        GielinorChart chart = GielinorChart.of(sampler);
        Land land = new Land(new GielinorBiome[SIZE * SIZE], new GielinorBiome[SIZE * SIZE]);
        for (int place = 0; place < land.own().length; place++) {
            int x = place / SIZE * STEP - REACH;
            int z = place % SIZE * STEP - REACH;
            if (!isWater(GielinorMap.biome(x, z, sampler))) {
                land.own()[place] = LandGrid.land(x, z, sampler);
                land.mixed()[place] = LandGrid.group(chart.blended(x, z));
            }
        }
        int[] seen = new int[SIZE * SIZE];
        Arrays.fill(seen, -1);
        int patches = 0;
        int cutOff = 0;
        for (int place = 0; place < seen.length; place += SPARSE) {
            boolean isInside = Math.min(place / SIZE, place % SIZE) >= EDGE && Math.max(place / SIZE, place % SIZE) < SIZE - EDGE;
            if (isInside && land.own()[place] != land.mixed()[place]) {
                patches++;
                cutOff += hasWay(land, place, seen) ? 0 : 1;
            }
        }
        return new int[] {patches, cutOff};
    }

    private static boolean hasWay(Land land, int from, int[] seen) {
        int[] queue = new int[SEEN + 4];
        queue[0] = from;
        seen[from] = from;
        int end = 1;
        for (int at = 0; at < end && end < SEEN; at++) {
            if (land.own()[queue[at]] == land.mixed()[from]) {
                return true;
            }
            for (int side = 0; side < 4; side++) {
                int next = LandGrid.beside(queue[at], side, SIZE);
                if (next >= 0 && land.own()[next] != null && seen[next] != from) {
                    seen[next] = from;
                    queue[end++] = next;
                }
            }
        }
        return false;
    }
}
