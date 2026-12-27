package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.LongFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.client.world.GielinorSky;
import net.minecraft.client.renderer.DimensionSpecialEffects;
*///?} else {
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
//?}

/** Gielinor is 384 blocks high from Y 0 up. Its mountains use that, and its lowlands do not. */
final class GielinorHeightTests {
    private static final int TOP = 383;
    /** No ground is planned higher than this, so that the 3D noise cannot take it into the last blocks, which have to be air. */
    private static final double CEILING = 316;
    private static final int CLOUDS = 256;
    /** A world whose highest peak only fits because it is held down. */
    private static final long HIGHEST_SEED = 225L;
    private static final long[] SEEDS = {42, 1, 7, HIGHEST_SEED, 1903, -5231984226582135237L, 987654321};
    /** All of the map's land is closer to the origin than this on each axis. */
    private static final int EDGE = 2400;
    private static final int STEP = 16;
    private static final double TROLL_PEAKS = 200;
    private static final double FREMENNIK_PEAKS = 180;
    private static final double HIGHEST_PEAK = 250;
    private static final double KARAMJA_RIM = 180;
    private static final double WILDERNESS_RIM = 165;
    /**
     * The average height of the lands without mountains in the tests' world, from when Gielinor was only 256 blocks high. That it
     * is higher now has changed nothing about them. A change to the terrain of one of these lands on purpose changes its number.
     */
    private static final Map<GielinorBiome, Double> LOWLANDS = Map.ofEntries(
            Map.entry(GielinorBiome.MISTHALIN_PLAINS, 74.31), Map.entry(GielinorBiome.MISTHALIN_WOODS, 71.93),
            Map.entry(GielinorBiome.KANDARIN_WOODLANDS, 72.21), Map.entry(GielinorBiome.TIRANNWN_FOREST, 86.88),
            Map.entry(GielinorBiome.VARLAMORE_SAVANNAH, 75.06), Map.entry(GielinorBiome.WILDERNESS, 72.67),
            Map.entry(GielinorBiome.MORYTANIA_SWAMP, 62.87), Map.entry(GielinorBiome.MORYTANIA_FOREST, 68.65),
            Map.entry(GielinorBiome.KHARIDIAN_DESERT, 77.22), Map.entry(GielinorBiome.KHARIDIAN_OASIS, 64.59),
            Map.entry(GielinorBiome.FOSSIL_MUSHROOM_FOREST, 69.18), Map.entry(GielinorBiome.FOSSIL_TAR_SWAMP, 62.23),
            Map.entry(GielinorBiome.FOSSIL_VALLEY, 65.62), Map.entry(GielinorBiome.GIELINOR_RIVER, 54.98),
            Map.entry(GielinorBiome.GIELINOR_OCEAN, 22.98));
    private static final double ALIKE = 0.1;

    private record Place(GielinorBiome biome, int x, int z, double height) {
    }

    private GielinorHeightTests() {
    }

    /** The bottom is at Y 0, blocks can be placed up to Y 383, and only the peaks reach the clouds. */
    static void bounds(QaContext q) {
        q.server(() -> {
            ServerLevel level = GielinorMap.level(q);
            QaContext.equal(level.dimensionType().minY(), 0, "the bottom of Gielinor");
            QaContext.equal(level.dimensionType().height(), TOP + 1, "the height of Gielinor");
            for (int y : new int[] {TOP, 340}) {
                BlockPos pos = new BlockPos(3, y, 3);
                QaContext.check(level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS)
                        && level.getBlockState(pos).is(Blocks.STONE), "no block can be placed at Y " + y);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            QaContext.check(!level.setBlock(new BlockPos(3, -1, 3), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS),
                    "a block can be placed below Y 0");
        });
        QaContext.equal(Math.round(clouds(q)), CLOUDS, "the height of the clouds");
    }

    private static float clouds(QaContext q) {
        //? if <26.1 {
        /*return q.client(() -> {
            DimensionSpecialEffects effects = DimensionSpecialEffects.forType(GielinorMap.level(q).dimensionType());
            QaContext.check(effects instanceof GielinorSky, "Gielinor's sky is " + effects);
            return effects.getCloudHeight();
        });
        *///?} else {
        return q.server(() -> GielinorMap.level(q).environmentAttributes()
                .getValue(EnvironmentAttributes.CLOUD_HEIGHT, new Vec3(0, CLOUDS, 0)));
        //?}
    }

    /** In several worlds the peaks and the volcanoes are high, but not too high for the dimension. */
    static void peaks(QaContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        for (long seed : SEEDS) {
            Climate.Sampler sampler = worlds.apply(seed).sampler();
            Map<GielinorBiome, List<Place>> lands = lands(sampler);
            Map<GielinorBiome, Double> tops = new EnumMap<>(GielinorBiome.class);
            lands.forEach((biome, places) -> tops.put(biome, places.get(places.size() - 1).height()));
            q.note(String.format(Locale.ROOT, "seed %d: Troll Country up to Y %.0f, the Fremennik's %.0f, Karamja's volcano %.0f, "
                    + "the Wilderness's %.0f", seed, tops.get(GielinorBiome.TROLL_COUNTRY), tops.get(GielinorBiome.FREMENNIK_PEAKS),
                    tops.get(GielinorBiome.KARAMJA_VOLCANO), tops.get(GielinorBiome.WILDERNESS_VOLCANIC)));
            String where = " with seed " + seed;
            tops.forEach((biome, top) -> QaContext.check(top < CEILING, biome.path() + " reaches Y " + top + where));
            QaContext.check(tops.get(GielinorBiome.TROLL_COUNTRY) > TROLL_PEAKS, "no high peaks in Troll Country" + where);
            QaContext.check(tops.get(GielinorBiome.FREMENNIK_PEAKS) > FREMENNIK_PEAKS, "no high peaks in the Fremennik lands" + where);
            QaContext.check(tops.get(GielinorBiome.KARAMJA_VOLCANO) > KARAMJA_RIM, "a low volcano on Karamja" + where);
            QaContext.check(tops.get(GielinorBiome.WILDERNESS_VOLCANIC) > WILDERNESS_RIM, "low volcanoes in the Wilderness" + where);
        }
    }

    /** In the tests' world. */
    private static void lowlands(Map<GielinorBiome, List<Place>> lands) {
        LOWLANDS.forEach((biome, expected) -> {
            double average = lands.get(biome).stream().mapToDouble(Place::height).average().orElseThrow();
            QaContext.check(Math.abs(average - expected) < ALIKE, biome.path() + " is at Y " + average + " on average and not at " + expected);
        });
    }

    /** The highest place that is planned is there in the world, above the old top of the world, and below the new one. The lowlands are what they were. */
    static void summit(QaContext q) {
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
        QaContext.check(top > HIGHEST_PEAK && top < TOP - 24, "the peak at " + peak.x() + ", " + peak.z() + " ends at Y " + top);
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
