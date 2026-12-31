package io.github.ike2117.wildycraft.world;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Climate;
import org.jetbrains.annotations.Nullable;

/**
 * The biomes that one thread has looked up last. The game asks for the biome of every 4 x 4 x 4 blocks of a chunk, 1536 times, but
 * here they are the same from top to bottom. So this remembers those of a chunk's 16 columns, for one sampler at a time: every chunk
 * has its own while it generates, and two of them need not agree.
 */
final class BiomeColumns {
    private static final int SIDE = 4;
    private static final int MASK = SIDE - 1;

    private final int[] quartX = new int[SIDE * SIDE];
    private final int[] quartZ = new int[SIDE * SIDE];
    /** Null for a column that nobody has asked for since the sampler changed. */
    private final @Nullable GielinorBiome[] biomes = new GielinorBiome[SIDE * SIDE];
    /** Weak, as a chunk's sampler holds on to all of its noise. */
    private WeakReference<Climate.Sampler> sampler = new WeakReference<>(null);
    /** The last sampler without caches, and this thread's own copy of it. A thread goes back and forth between it and those of chunks. */
    private WeakReference<Climate.Sampler> bare = new WeakReference<>(null);
    private @Nullable Climate.Sampler remembering;

    GielinorBiome get(int x, int z, Climate.Sampler current) {
        if (!sampler.refersTo(current)) {
            sampler = new WeakReference<>(current);
            Arrays.fill(biomes, null);
            if (!PointMemo.isBare(current)) {
                // This is where a chunk begins.
                GielinorLands.of(current).prepareFootpaths(QuartPos.toSection(x), QuartPos.toSection(z));
            }
        }
        int column = (x & MASK) + (z & MASK) * SIDE;
        GielinorBiome known = biomes[column];
        if (known != null && quartX[column] == x && quartZ[column] == z) {
            return known;
        }
        GielinorBiome biome = GielinorBiomeSource.classify(x, z, quick(current));
        quartX[column] = x;
        quartZ[column] = z;
        biomes[column] = biome;
        return biome;
    }

    private Climate.Sampler quick(Climate.Sampler current) {
        if (!PointMemo.isBare(current)) {
            return current;
        }
        Climate.Sampler copy = remembering;
        if (copy == null || !bare.refersTo(current)) {
            copy = PointMemo.remembering(current);
            remembering = copy;
            bare = new WeakReference<>(current);
        }
        return copy;
    }
}
