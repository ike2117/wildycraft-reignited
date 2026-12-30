package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** Server-safe tests for Gielinor's mountain peak heights and lowland elevation averages. */
final class GielinorPeakHeightTests {
    static final int TOP = 383;
    /** No ground is planned higher than this, so that the 3D noise cannot take it into the last blocks, which have to be air. */
    private static final double CEILING = 316;
    private static final long[] SEEDS = {GielinorMap.SEED, 1, 7, 42, 225, 1903, -5231984226582135237L, 987654321};
    /** How far the lands are looked at on each axis. */
    private static final int EDGE = 2800;
    private static final int STEP = 16;
    private static final double TROLL_PEAKS = 200;
    private static final double FREMENNIK_PEAKS = 180;
    private static final double HIGHEST_PEAK = 215;
    /** What the 3D noise and the snow may change about that. */
    private static final double PLANNED = 16;
    private static final double KARAMJA_RIM = 180;
    private static final double WILDERNESS_RIM = 165;
    /**
     * The average height of the lands without mountains in the tests' world. A change to the terrain of one of these lands on purpose changes
     * its number.
     */
    private static final Map<GielinorBiome, Double> LOWLANDS = Map.ofEntries(
            Map.entry(GielinorBiome.MISTHALIN_PLAINS, 70.65), Map.entry(GielinorBiome.MISTHALIN_WOODS, 71.55),
            Map.entry(GielinorBiome.KANDARIN_WOODLANDS, 74.57), Map.entry(GielinorBiome.TIRANNWN_FOREST, 99.02),
            Map.entry(GielinorBiome.VARLAMORE_SAVANNAH, 81.03), Map.entry(GielinorBiome.WILDERNESS, 74.08),
            Map.entry(GielinorBiome.MORYTANIA_SWAMP, 63.93), Map.entry(GielinorBiome.MORYTANIA_FOREST, 75.32),
            Map.entry(GielinorBiome.KHARIDIAN_DESERT, 78.20), Map.entry(GielinorBiome.KHARIDIAN_OASIS, 64.39),
            Map.entry(GielinorBiome.FOSSIL_MUSHROOM_FOREST, 65.82), Map.entry(GielinorBiome.FOSSIL_TAR_SWAMP, 62.44),
            Map.entry(GielinorBiome.FOSSIL_VALLEY, 69.38), Map.entry(GielinorBiome.GIELINOR_RIVER, 55.11),
            Map.entry(GielinorBiome.GIELINOR_OCEAN, 24.08));
    private static final double ALIKE = 0.1;

    private record Place(GielinorBiome biome, int x, int z, double height) {
    }

    private GielinorPeakHeightTests() {
    }

    /** In several worlds the peaks and the volcanoes are high, but not too high for the dimension. */
    static void peaks(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        Map<GielinorBiome, Double> highest = new EnumMap<>(GielinorBiome.class);
        QaWork.inOrder(q, LongStream.of(SEEDS).boxed().toList(), seed -> tops(worlds.apply(seed).sampler()), tops -> tops.forEach((biome, top) -> {
            QaServerContext.check(top < CEILING, biome.path() + " reaches Y " + top);
            highest.merge(biome, top, Math::max);
        }));
        q.note("the highest ground of each land in " + SEEDS.length + " worlds: " + highest);
        QaServerContext.check(highest.get(GielinorBiome.TROLL_COUNTRY) > TROLL_PEAKS, "no high peaks in Troll Country");
        QaServerContext.check(highest.get(GielinorBiome.FREMENNIK_PEAKS) > FREMENNIK_PEAKS, "no high peaks in the Fremennik lands");
        QaServerContext.check(highest.get(GielinorBiome.KARAMJA_VOLCANO) > KARAMJA_RIM, "low volcanoes in Karamja");
        QaServerContext.check(highest.get(GielinorBiome.WILDERNESS_VOLCANIC) > WILDERNESS_RIM, "low volcanoes in the Wilderness");
    }

    private static Map<GielinorBiome, Double> tops(Climate.Sampler sampler) {
        Map<GielinorBiome, Double> tops = new EnumMap<>(GielinorBiome.class);
        lands(sampler).forEach((biome, places) -> tops.put(biome, places.get(places.size() - 1).height()));
        return tops;
    }

    /** In the tests' world. */
    private static void lowlands(Map<GielinorBiome, List<Place>> lands) {
        Map<GielinorBiome, Double> other = new EnumMap<>(GielinorBiome.class);
        LOWLANDS.forEach((biome, expected) -> {
            double average = lands.get(biome).stream().mapToDouble(Place::height).average().orElseThrow();
            if (Math.abs(average - expected) >= ALIKE) {
                other.put(biome, average);
            }
        });
        QaServerContext.check(other.isEmpty(), "on average, these are at another Y than they were: " + other);
    }

    /** The highest place that is planned is there in the world, and far below its top. The lowlands are what they were. */
    static void summit(QaServerContext q) {
        Map<GielinorBiome, List<Place>> lands = lands(q.server(() -> GielinorMap.level(q).getChunkSource().randomState().sampler()));
        lowlands(lands);
        List<Place> trolls = lands.get(GielinorBiome.TROLL_COUNTRY);
        Place peak = trolls.get(trolls.size() - 1);
        int top = q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            int highest = 0;
            for (int i = 0; i < 9; i++) {
                level.getChunk((peak.x() >> 4) + i % 3 - 1, (peak.z() >> 4) + i / 3 - 1);
            }
            for (BlockPos pos : BlockPos.betweenClosed(peak.x() - 12, 0, peak.z() - 12, peak.x() + 12, 0, peak.z() + 12)) {
                highest = Math.max(highest, level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1);
            }
            return highest;
        });
        q.note(String.format(Locale.ROOT, "the highest peak of Troll Country is at %d, %d: Y %d", peak.x(), peak.z(), top));
        QaServerContext.check(top > HIGHEST_PEAK && Math.abs(top - peak.height()) < PLANNED && top < TOP - 24, "the peak at " + peak.x() + ", " + peak.z() + " ends at Y " + top + " and not at " + peak.height());
    }

    /** All land of a map by its biome, from the lowest place to the highest. */
    private static Map<GielinorBiome, List<Place>> lands(Climate.Sampler sampler) {
        // The first question makes the map, which the others then share.
        GielinorMap.biome(0, 0, sampler);
        int side = 2 * EDGE / STEP;
        return IntStream.range(0, side * side).parallel().mapToObj(i -> {
            int x = i % side * STEP - EDGE;
            int z = i / side * STEP - EDGE;
            return new Place(GielinorMap.biome(x, z, sampler), x, z, GielinorMap.height(x, z, sampler));
        }).sorted((a, b) -> Double.compare(a.height(), b.height())).collect(Collectors.groupingBy(Place::biome));
    }
}
