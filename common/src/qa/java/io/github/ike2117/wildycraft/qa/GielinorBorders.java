package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import io.github.ike2117.wildycraft.world.GielinorChart;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;

/**
 * Follows Misthalin's borders from up close, where {@link GielinorMainland} only sees the long ones, and looks for what the
 * other lands owe to them: rivers, mountains and islands.
 */
final class GielinorBorders {
    /** Blocks between two samples, and the distance along each axis that Misthalin does not reach. */
    private static final int STEP = 8;
    private static final int REACH = 2400;
    private static final int SIZE = 2 * REACH / STEP + 1;
    private static final int MOST_NEIGHBOURS = 5;
    private static final int LEAST_NEIGHBOURS = 2;
    /** Blocks from the course of a river, before the borders are bent, in which its water or at least its banks are. */
    private static final double BANKS = 90;
    private static final double BED = 25;
    private static final double VALLEY = 150;
    /** The part of the border that has to have the Salve, and of the Salve that has to be on the border. */
    private static final double MOST = 0.85;
    private static final double HALF = 0.5;
    /** The part of the Salve that may be in the sea. Both of its ends can be. */
    private static final double MOUTHS = 0.8;
    /** This many quarts of sea are more than a pond at the end of the river. */
    private static final int SEA = 4000;
    /** The Lum passes the origin within this distance. */
    private static final int PASSING = 700;
    private static final int RIVER_REACH = 1000;
    private static final int RIVER_SIZE = 2 * RIVER_REACH + 1;
    /** No side of White Wolf Mountain's middle is farther than this from Misthalin, in samples. */
    private static final int SPUR = 50;
    private static final Set<GielinorBiome> OVERSEAS =
            EnumSet.of(GielinorBiome.KARAMJA_JUNGLE, GielinorBiome.FOSSIL_MUSHROOM_FOREST);

    private final Climate.Sampler sampler;
    private final GielinorChart chart;
    private final boolean[] misthalin = new boolean[SIZE * SIZE];
    /** The places in other lands that are beside one in Misthalin. */
    private final Map<GielinorBiome, List<Integer>> borders = new EnumMap<>(GielinorBiome.class);
    /** Those lands, and any that miss Misthalin by less than two samples. Between two points of the grid they may touch it. */
    private final Set<GielinorBiome> close = EnumSet.noneOf(GielinorBiome.class);
    private final List<String> flaws = new ArrayList<>();

    private GielinorBorders(Climate.Sampler sampler) {
        this.sampler = sampler;
        this.chart = GielinorChart.of(sampler);
        walk();
        number();
        islands();
        salve();
        whiteWolf();
        lum();
    }

    /** Everything about a world's borders that is not as it should be. */
    static List<String> flaws(Climate.Sampler sampler) {
        return new GielinorBorders(sampler).flaws;
    }

    private static int block(int index) {
        return index * STEP - REACH;
    }

    private static int place(int x, int z) {
        return (x + REACH) / STEP * SIZE + (z + REACH) / STEP;
    }

    private static String where(int place) {
        return block(place / SIZE) + ", " + block(place % SIZE);
    }

    private GielinorBiome land(int place) {
        return GielinorMainland.land(block(place / SIZE), block(place % SIZE), sampler);
    }

    /** Through all of Misthalin from the origin, and one step out of it on all sides. */
    private void walk() {
        boolean[] seen = new boolean[SIZE * SIZE];
        int[] queue = new int[SIZE * SIZE];
        int end = 0;
        queue[end++] = place(0, 0);
        seen[queue[0]] = true;
        for (int next = 0; next < end; next++) {
            misthalin[queue[next]] = true;
            for (int side = 0; side < 4; side++) {
                int place = GielinorMainland.beside(queue[next], side, SIZE);
                if (place < 0) {
                    flaws.add("Misthalin has no end at " + where(queue[next]));
                    return;
                }
                if (seen[place]) {
                    continue;
                }
                seen[place] = true;
                GielinorBiome land = land(place);
                if (land == GielinorBiome.MISTHALIN_PLAINS) {
                    queue[end++] = place;
                } else if (land != GielinorBiome.GIELINOR_OCEAN) {
                    borders.computeIfAbsent(land, any -> new ArrayList<>()).add(place);
                    close.add(land);
                    int behind = GielinorMainland.beside(place, side, SIZE);
                    close.add(behind < 0 ? land : land(behind));
                }
            }
        }
    }

    private void number() {
        close.remove(GielinorBiome.GIELINOR_OCEAN);
        close.remove(GielinorBiome.MISTHALIN_PLAINS);
        if (borders.size() < LEAST_NEIGHBOURS || close.size() > MOST_NEIGHBOURS) {
            StringBuilder list = new StringBuilder(borders.size() + " neighbours, and as good as " + close);
            borders.forEach((land, places) -> list.append(", ").append(land.path()).append(" at ").append(where(places.get(0))));
            flaws.add(list.toString());
        }
    }

    /** Karamja and Fossil Island are islands if, and only if, they do not border on Misthalin. */
    private void islands() {
        Set<GielinorBiome> islands = EnumSet.noneOf(GielinorBiome.class);
        for (int place = 0; place < SIZE * SIZE; place += 1 + 3 * (place % SIZE == SIZE - 1 ? 0 : 1)) {
            int x = block(place / SIZE) * 3 / 2;
            int z = block(place % SIZE) * 3 / 2;
            if (place / SIZE % 4 == 0 && chart.island(x, z) >= 0) {
                islands.add(GielinorMainland.land(x, z, sampler));
            }
        }
        for (GielinorBiome biome : OVERSEAS) {
            if (islands.contains(biome) == borders.containsKey(biome)) {
                flaws.add(biome.path() + (borders.containsKey(biome) ? " is an island and borders on Misthalin at "
                        + where(borders.get(biome).get(0)) : " is no island and does not border on Misthalin"));
            }
        }
    }

    /** The Salve runs along all of the border with Morytania, and nowhere else. */
    private void salve() {
        List<Integer> border = borders.getOrDefault(GielinorBiome.MORYTANIA_SWAMP, List.of());
        long along = border.stream().filter(place -> chart.salve(block(place / SIZE), block(place % SIZE)) < BANKS).count();
        if (along < MOST * border.size()) {
            flaws.add("the Salve is at only " + along + " of " + border.size() + " places on Morytania's border");
        }
        int river = 0;
        int stray = 0;
        int sunken = 0;
        for (int place = 0; place < SIZE * SIZE; place += 3) {
            if (chart.salve(block(place / SIZE), block(place % SIZE)) < BED) {
                GielinorBiome land = land(place);
                river++;
                sunken += land == GielinorBiome.GIELINOR_OCEAN ? 1 : 0;
                stray += land == GielinorBiome.MISTHALIN_PLAINS || land == GielinorBiome.MORYTANIA_SWAMP
                        || land == GielinorBiome.GIELINOR_OCEAN ? 0 : 1;
            }
        }
        if (river > 0 && border.isEmpty() || stray > (1 - MOST) * river) {
            flaws.add("the Salve is in other lands at " + stray + " of " + river + " places, and " + border.size()
                    + " places in Morytania are beside Misthalin");
        }
        if (sunken > MOUTHS * river) {
            flaws.add("the Salve is in the sea at " + sunken + " of " + river + " places");
        }
    }

    /** White Wolf Mountain is there if Troll Country borders on Misthalin, is part of it, and stands in Misthalin. */
    private void whiteWolf() {
        int found = 0;
        int inTrollCountry = 0;
        int closest = Integer.MAX_VALUE;
        for (int place = 0; place < SIZE * SIZE; place++) {
            if (place % 9 == 0 && chart.whiteWolf(block(place / SIZE), block(place % SIZE))) {
                found++;
                inTrollCountry += land(place) == GielinorBiome.TROLL_COUNTRY ? 1 : 0;
                closest = Math.min(closest, distance(place));
            }
        }
        if (found > 0 != borders.containsKey(GielinorBiome.TROLL_COUNTRY)
                || found > 0 && (closest > SPUR || inTrollCountry < HALF * found)) {
            flaws.add("White Wolf Mountain has " + found + " places, " + inTrollCountry + " of them in Troll Country, and is "
                    + closest + " samples from Misthalin");
        }
    }

    /** From a place to Misthalin, along an axis. */
    private int distance(int place) {
        for (int i = 1; i <= SPUR; i++) {
            for (int side = 0; side < 4; side++) {
                int column = place / SIZE + (side == 0 ? i : side == 1 ? -i : 0);
                int row = place % SIZE + (side == 2 ? i : side == 3 ? -i : 0);
                if (column >= 0 && row >= 0 && column < SIZE && row < SIZE && misthalin[column * SIZE + row]) {
                    return i;
                }
            }
        }
        return Integer.MAX_VALUE;
    }

    /**
     * A boat gets from where the Lum passes the origin to the open sea without leaving the river, at every quart. Where the
     * border noise folds the land, a piece of the river can lie beside it as a lake, so there is more than one start.
     */
    private void lum() {
        boolean[] seen = new boolean[RIVER_SIZE * RIVER_SIZE];
        int parts = 0;
        for (int place = 0; place < SIZE * SIZE; place++) {
            int x = block(place / SIZE);
            int z = block(place % SIZE);
            int start = (QuartPos.fromBlock(x) + RIVER_REACH) * RIVER_SIZE + QuartPos.fromBlock(z) + RIVER_REACH;
            if (Math.hypot(x, z) < PASSING && !seen[start] && chart.lum(x, z) < BED) {
                parts++;
                if (reachesSea(start, seen)) {
                    return;
                }
            }
        }
        flaws.add("the Lum ends inland, or is not near the origin: " + parts + " waters");
    }

    private boolean reachesSea(int start, boolean[] seen) {
        int[] queue = new int[RIVER_SIZE * RIVER_SIZE];
        int end = 0;
        int sea = 0;
        queue[end++] = start;
        seen[start] = true;
        for (int next = 0; next < end && sea < SEA; next++) {
            for (int side = 0; side < 4; side++) {
                int place = GielinorMainland.beside(queue[next], side, RIVER_SIZE);
                if (place < 0 || seen[place]) {
                    continue;
                }
                seen[place] = true;
                int water = water(place / RIVER_SIZE - RIVER_REACH, place % RIVER_SIZE - RIVER_REACH);
                sea += water == 2 ? 1 : 0;
                if (water > 0) {
                    queue[end++] = place;
                }
            }
        }
        return sea >= SEA;
    }

    /** 2 in the sea, 1 in the Lum, 0 elsewhere. */
    private int water(int quartX, int quartZ) {
        GielinorBiome biome = GielinorBiomeSource.classify(quartX, quartZ, sampler);
        if (biome == GielinorBiome.GIELINOR_OCEAN) {
            return 2;
        }
        return biome == GielinorBiome.GIELINOR_RIVER
                && chart.lum(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ)) < VALLEY ? 1 : 0;
    }
}
