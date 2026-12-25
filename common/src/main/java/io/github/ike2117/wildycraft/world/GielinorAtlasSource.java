package io.github.ike2117.wildycraft.world;

import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a world's map when somebody first looks at it. The game copies the terrain's functions a few hundred times before it
 * uses any, and compares the copies to keep one of each. For that the seed is enough.
 */
final class GielinorAtlasSource {
    private final long seed;
    private final NormalNoise borders;
    /** Should two threads be the first at once, both draw the same map. */
    private volatile @Nullable GielinorAtlas atlas;

    GielinorAtlasSource(long seed, NormalNoise borders) {
        this.seed = seed;
        this.borders = borders;
    }

    GielinorAtlas get() {
        GielinorAtlas drawn = atlas;
        if (drawn == null) {
            drawn = new GielinorAtlas(GielinorPlanner.plan(seed), borders);
            atlas = drawn;
        }
        return drawn;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof GielinorAtlasSource source && source.seed == seed;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(seed);
    }
}
