package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntPredicate;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;

/** Karamja and Fossil Island in one world: whether the open sea is all around them, and how Fossil Island is divided. */
final class GielinorIslands {
    /** Blocks between two samples, and how far they go along each axis. */
    private static final int STEP = 20;
    private static final int REACH = 4400;
    private static final int SIZE = 2 * REACH / STEP + 1;
    /** Any other land is farther away than this many samples: a strait that is a boat trip and no ditch. */
    private static final int STRAIT = 5;
    /** The fewest samples of an island, and of each part of Fossil Island: a square of 200 blocks and more. */
    private static final int ISLAND = 1000;
    private static final int PART = 100;
    /** The share of a part of Fossil Island, and of an island, that has to be in one piece. Islets lie off some coasts. */
    private static final double WHOLE = 0.9;
    private static final List<GielinorBiome> PARTS =
            List.of(GielinorBiome.FOSSIL_MUSHROOM_FOREST, GielinorBiome.FOSSIL_TAR_SWAMP, GielinorBiome.FOSSIL_VALLEY);

    private final GielinorBiome[] biomes = new GielinorBiome[SIZE * SIZE];
    private final GielinorBiome[] lands = new GielinorBiome[SIZE * SIZE];
    private final List<String> flaws = new ArrayList<>();

    private GielinorIslands(Climate.Sampler sampler) {
        for (int place = 0; place < lands.length; place++) {
            int x = block(place / SIZE);
            int z = block(place % SIZE);
            biomes[place] = GielinorMap.biome(x, z, sampler);
            lands[place] = biomes[place] == GielinorBiome.GIELINOR_OCEAN ? GielinorBiome.GIELINOR_OCEAN : GielinorMainland.group(
                    GielinorBiomeSource.region(QuartPos.fromBlock(x), QuartPos.fromBlock(z), sampler));
        }
        island(GielinorBiome.KARAMJA_JUNGLE);
        island(GielinorBiome.FOSSIL_MUSHROOM_FOREST);
        PARTS.forEach(this::part);
    }

    /** Everything about a world's two great islands that is not as it should be. */
    static List<String> flaws(Climate.Sampler sampler) {
        return new GielinorIslands(sampler).flaws;
    }

    private static int block(int index) {
        return index * STEP - REACH;
    }

    private static String where(int place) {
        return block(place / SIZE) + ", " + block(place % SIZE);
    }

    private void island(GielinorBiome island) {
        int count = 0;
        for (int place = 0; place < lands.length; place++) {
            if (lands[place] != island) {
                continue;
            }
            count++;
            int near = stranger(place, island);
            if (near >= 0) {
                flaws.add(island.path() + " at " + where(place) + " is close to " + lands[near].path() + " at " + where(near));
                return;
            }
        }
        check(island, count, ISLAND, largest(place -> lands[place] == island));
    }

    /** A place in another land, or beyond the edge of what was looked at, that is close to one, or -1. */
    private int stranger(int place, GielinorBiome island) {
        int column = place / SIZE;
        int row = place % SIZE;
        if (Math.min(column, row) < STRAIT || Math.max(column, row) >= SIZE - STRAIT) {
            return place;
        }
        for (int i = 0; i < (2 * STRAIT + 1) * (2 * STRAIT + 1); i++) {
            int dx = i / (2 * STRAIT + 1) - STRAIT;
            int dz = i % (2 * STRAIT + 1) - STRAIT;
            int near = (column + dx) * SIZE + row + dz;
            if (dx * dx + dz * dz < STRAIT * STRAIT && lands[near] != island && lands[near] != GielinorBiome.GIELINOR_OCEAN) {
                return near;
            }
        }
        return -1;
    }

    private void part(GielinorBiome part) {
        int count = (int) Arrays.stream(biomes).filter(biome -> biome == part).count();
        check(part, count, PART, largest(place -> biomes[place] == part));
    }

    private void check(GielinorBiome biome, int count, int least, int largest) {
        if (count < least || largest < WHOLE * count) {
            flaws.add(String.format(Locale.ROOT, "%s has %d places, and only %d of them in one piece", biome.path(), count, largest));
        }
    }

    /** The size of the largest piece of what fits. */
    private int largest(IntPredicate fits) {
        boolean[] seen = new boolean[SIZE * SIZE];
        int[] queue = new int[SIZE * SIZE];
        int largest = 0;
        for (int start = 0; start < seen.length; start++) {
            if (seen[start] || !fits.test(start)) {
                continue;
            }
            int end = 0;
            queue[end++] = start;
            seen[start] = true;
            for (int next = 0; next < end; next++) {
                end = beside(fits, seen, queue, next, end);
            }
            largest = Math.max(largest, end);
        }
        return largest;
    }

    private static int beside(IntPredicate fits, boolean[] seen, int[] queue, int next, int before) {
        int end = before;
        for (int side = 0; side < 4; side++) {
            int place = GielinorMainland.beside(queue[next], side, SIZE);
            if (place >= 0 && !seen[place] && fits.test(place)) {
                seen[place] = true;
                queue[end++] = place;
            }
        }
        return end;
    }
}
