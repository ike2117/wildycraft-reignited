package io.github.ike2117.wildycraft.qa;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorBiomeSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;

/**
 * Finds the places that qa/chunkgen.py generates, once for each seed: two well inside every biome and one on every border between
 * two of them. The script keeps them in qa/chunkgen/spots.json, so that they stay where they are whatever changes later.
 */
final class ChunkSpots {
    private static final int STEP = 32;
    /** Random lands may have no island or volcano near spawn. */
    private static final int REACH = 12288;
    private static final int CELLS = 2 * REACH / STEP;
    /** So far apart that the chunks of one place are none of another's. */
    private static final int APART = 26 * 16;
    private static final int BORDERS_APART = 12 * 16;

    private final GielinorBiome[][] biomes = new GielinorBiome[CELLS][CELLS];
    private final int[][] depths = new int[CELLS][CELLS];
    private final List<int[]> taken = new ArrayList<>();

    private ChunkSpots(Climate.Sampler sampler) {
        for (int i = 0; i < CELLS; i++) {
            for (int j = 0; j < CELLS; j++) {
                biomes[i][j] = GielinorBiomeSource.classify(QuartPos.fromBlock(block(i)), QuartPos.fromBlock(block(j)), sampler);
            }
        }
        measureDepths();
        // The fixed distant samples in chunkgen.py that now fall inside the search area.
        taken.add(new int[] {400 * 16, 400 * 16});
        taken.add(new int[] {-700 * 16, 300 * 16});
    }

    private static int block(int cell) {
        return cell * STEP - REACH;
    }

    static JsonObject find(Climate.Sampler sampler, JsonObject step) {
        ChunkSpots spots = new ChunkSpots(sampler);
        JsonObject result = step.deepCopy();
        result.add("lands", spots.lands(true));
        result.add("warmup", spots.lands(false));
        result.add("borders", spots.borders());
        return result;
    }

    /** How many cells it is from each to the closest one of another biome, or to the edge. */
    private void measureDepths() {
        for (int i = 1; i < CELLS - 1; i++) {
            for (int j = 1; j < CELLS - 1; j++) {
                int depth = Math.min(Math.min(depths[i - 1][j], depths[i][j - 1]), Math.min(depths[i - 1][j - 1], depths[i - 1][j + 1]));
                depths[i][j] = inside(i, j) ? depth + 1 : 0;
            }
        }
        for (int i = CELLS - 2; i > 0; i--) {
            for (int j = CELLS - 2; j > 0; j--) {
                int depth = Math.min(Math.min(depths[i + 1][j], depths[i][j + 1]), Math.min(depths[i + 1][j + 1], depths[i + 1][j - 1]));
                depths[i][j] = Math.min(depths[i][j], depth + 1);
            }
        }
    }

    private boolean inside(int i, int j) {
        GielinorBiome own = biomes[i][j];
        return biomes[i - 1][j] == own && biomes[i + 1][j] == own && biomes[i][j - 1] == own && biomes[i][j + 1] == own;
    }

    /** For each biome the place deepest inside it that is far enough from all places before, if there is one. */
    private JsonObject lands(boolean includeSpawn) {
        JsonObject lands = new JsonObject();
        for (GielinorBiome biome : GielinorBiome.ALL) {
            // The large timed area replaces the first plains sample. Reserve its centre even when deeper plains exist elsewhere.
            boolean spawn = includeSpawn && biome == GielinorBiome.MISTHALIN_PLAINS;
            add(lands, biome.path(), APART, true, (i, j) -> biomes[i][j] == biome && (!spawn || block(i) == 0 && block(j) == 0));
        }
        return lands;
    }

    private JsonObject borders() {
        JsonObject borders = new JsonObject();
        for (GielinorBiome first : GielinorBiome.ALL) {
            for (GielinorBiome second : GielinorBiome.ALL.subList(first.ordinal() + 1, GielinorBiome.ALL.size())) {
                add(borders, first.path() + "|" + second.path(), BORDERS_APART, false, (i, j) -> meet(first, second, i, j));
            }
        }
        return borders;
    }

    private boolean meet(GielinorBiome first, GielinorBiome second, int i, int j) {
        GielinorBiome own = biomes[i][j];
        GielinorBiome east = biomes[i + 1][j];
        GielinorBiome south = biomes[i][j + 1];
        return own == first && (east == second || south == second) || own == second && (east == first || south == first);
    }

    private void add(JsonObject spots, String name, int apart, boolean deep, BiPredicate<Integer, Integer> fits) {
        double best = Double.NEGATIVE_INFINITY;
        int[] spot = null;
        for (int i = 1; i < CELLS - 1; i++) {
            for (int j = 1; j < CELLS - 1; j++) {
                double score = (deep ? Math.min(depths[i][j], 6) : 0) - Math.hypot(block(i), block(j)) / (2 * REACH);
                if (score > best && fits.test(i, j) && isFree(block(i), block(j), apart)) {
                    best = score;
                    spot = new int[] {block(i), block(j)};
                }
            }
        }
        if (spot != null) {
            taken.add(spot);
            JsonArray chunk = new JsonArray();
            chunk.add(new JsonPrimitive(spot[0] >> 4));
            chunk.add(new JsonPrimitive(spot[1] >> 4));
            spots.add(name, chunk);
        }
    }

    private boolean isFree(int x, int z, int apart) {
        return taken.stream().allMatch(other -> Math.max(Math.abs(other[0] - x), Math.abs(other[1] - z)) >= apart);
    }
}
