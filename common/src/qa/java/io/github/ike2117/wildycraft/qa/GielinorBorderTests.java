package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorChart;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.RandomState;

/** Where two lands touch without water between them, they mix over some distance, and inside there is only the land itself. */
final class GielinorBorderTests {
    private static final int SEEDS = 12;
    private static final int QUICK_SEEDS = 4;
    /** Lines from west to east, so many blocks apart, on which a column in every fourth is looked at. */
    private static final int REACH = 3200;
    private static final int LINES = 160;
    private static final int STEP = 4;
    /** Samples to each side of a border that have to be dry land of its two neighbours alone. */
    private static final int SIDE = 40;
    private static final int ENOUGH = 60;
    /** Blocks from the first patch of the other land to the last one, in the middle of all borders that are met. */
    private static final int NARROWEST = 60;
    private static final int WIDEST = 160;
    /** Half as wide as the strip where the ground of the two meets, in samples. There it may rise no more than this times as much as beside it. */
    private static final int MEETING = 4;
    private static final double STEEPER = 1.6;
    /** Their steps are walls anywhere. */
    private static final Set<GielinorBiome> STEEP = EnumSet.of(GielinorBiome.TROLL_COUNTRY, GielinorBiome.FREMENNIK_ICELANDS);
    private static final Set<GielinorBiome> WET = EnumSet.of(GielinorBiome.GIELINOR_OCEAN, GielinorBiome.GIELINOR_RIVER, GielinorBiome.GIELINOR_BEACH,
            GielinorBiome.KHARIDIAN_OASIS);

    /** One crossing of a border: over how many blocks the two mix, and how much the ground rises from sample to sample there and beside it. */
    private record Crossing(int mixed, double there, double beside, boolean isEven) {
    }

    private record World(List<Crossing> crossings, List<String> strangers) {
    }

    private GielinorBorderTests() {
    }

    static void borders(QaServerContext q) {
        LongFunction<RandomState> worlds = GielinorSeedTests.worlds(q);
        List<Crossing> all = new ArrayList<>();
        int seeds = q.spec.exhaustive() ? SEEDS : QUICK_SEEDS;
        QaWork.inOrder(q, LongStream.range(0, seeds).boxed().toList(), seed -> world(worlds.apply(seed).sampler()), world -> {
            QaServerContext.check(world.strangers().isEmpty(), "in the middle of a land: " + world.strangers().stream().limit(5).toList());
            all.addAll(world.crossings());
        });
        QaServerContext.check(all.size() >= ENOUGH, "only " + all.size() + " borders on dry land");
        int[] mixed = all.stream().mapToInt(Crossing::mixed).sorted().toArray();
        double there = all.stream().filter(Crossing::isEven).mapToDouble(Crossing::there).average().orElseThrow();
        double beside = all.stream().filter(Crossing::isEven).mapToDouble(Crossing::beside).average().orElseThrow();
        q.note(String.format(Locale.ROOT, "at %d borders, lands mix over %d blocks in the middle, and over %d to %d at eight in ten; the ground changes by "
                + "%.2f blocks in %d there, and by %.2f beside", all.size(), mixed[mixed.length / 2], mixed[mixed.length / 10],
                mixed[mixed.length * 9 / 10], there, STEP, beside));
        QaServerContext.check(mixed[mixed.length / 2] >= NARROWEST && mixed[mixed.length / 2] <= WIDEST, "lands mix over " + mixed[mixed.length / 2] + " blocks");
        QaServerContext.check(there < beside * STEEPER, "the ground rises by " + there + " where lands meet, and by " + beside + " beside that");
    }

    private static World world(Climate.Sampler sampler) {
        World world = new World(new ArrayList<>(), new ArrayList<>());
        GielinorChart chart = GielinorChart.of(sampler);
        int count = 2 * REACH / STEP;
        GielinorBiome[] lands = new GielinorBiome[count];
        for (int z = -REACH; z <= REACH; z += LINES) {
            for (int i = 0; i < count; i++) {
                int x = i * STEP - REACH;
                lands[i] = LandGrid.land(x, z, sampler);
                GielinorBiome mixed = LandGrid.group(chart.blended(x, z));
                if (chart.share(x, z) >= 1 && lands[i] != GielinorBiome.GIELINOR_OCEAN && mixed != lands[i]) {
                    world.strangers().add(mixed.path() + " in " + lands[i].path() + " at " + x + ", " + z);
                }
            }
            for (int i = SIDE; i < count - SIDE; i++) {
                if (lands[i] != lands[i - 1] && isClear(lands, i, z, sampler)) {
                    world.crossings().add(cross(lands, i, z, chart, sampler));
                }
            }
        }
        return world;
    }

    /** Whether there is dry land of one kind on the one side of a border, and of another on the other. */
    private static boolean isClear(GielinorBiome[] lands, int border, int z, Climate.Sampler sampler) {
        for (int i = border - SIDE; i < border + SIDE; i++) {
            if (lands[i] != lands[i < border ? border - 1 : border] || WET.contains(GielinorMap.biome(i * STEP - REACH, z, sampler))) {
                return false;
            }
        }
        return true;
    }

    private static Crossing cross(GielinorBiome[] lands, int border, int z, GielinorChart chart, Climate.Sampler sampler) {
        int first = border;
        int last = border;
        double there = 0;
        double beside = 0;
        for (int i = border - SIDE; i < border + SIDE; i++) {
            int x = i * STEP - REACH;
            if (LandGrid.group(chart.blended(x, z)) != lands[i]) {
                first = Math.min(first, i);
                last = Math.max(last, i);
            }
            double rise = Math.abs(GielinorMap.height(x + STEP, z, sampler) - GielinorMap.height(x, z, sampler));
            if (Math.abs(i - border) < MEETING) {
                there += rise / (2 * MEETING - 1);
            } else {
                beside += rise / (2 * SIDE - 2 * MEETING + 1);
            }
        }
        return new Crossing((last - first + 1) * STEP, there, beside, !STEEP.contains(lands[border - 1]) && !STEEP.contains(lands[border]));
    }
}
