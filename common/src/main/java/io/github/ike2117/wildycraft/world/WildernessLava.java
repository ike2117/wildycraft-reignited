package io.github.ike2117.wildycraft.world;

import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.RandomState;
import org.jetbrains.annotations.Nullable;

/**
 * Where a world has lava in the Wilderness: in rivers, cracks and volcanoes. Unlike the blocks, it is the same before
 * and after the chunks there are finished. The pools of lava that chance spreads are not in it.
 */
public final class WildernessLava {
    private static final int STEP = 4;
    private final LavaCracks cracks;
    private final @Nullable GielinorLands lands;

    private WildernessLava(LavaCracks cracks) {
        this.cracks = cracks;
        this.lands = cracks.lands();
    }

    public static WildernessLava of(WorldGenLevel level) {
        return new WildernessLava(LavaCracks.of(level));
    }

    /** The same before there is a level, for choosing where a structure stands. */
    static WildernessLava of(long seed, RandomState state) {
        return new WildernessLava(LavaCracks.of(seed, state, GielinorLands.ofTerrain(state.sampler())));
    }

    /** Whether lava is fewer than so many blocks from a column. For cracks, that is up to {@link LavaCracks#SCORCHED}. */
    public boolean isNear(int x, int z, double distance) {
        if (cracks.edge(x, z) < distance) {
            return true;
        }
        if (lands == null) {
            return false;
        }
        LavaRivers.Place river = lands.lavaBeside(x, z);
        return river != null && river.edge() < distance || lands.isByCrater(x, z);
    }

    /** The same for a square of columns, every fourth of which is looked at in both directions. */
    public boolean isNear(int middleX, int middleZ, int radius, double distance) {
        for (int x = middleX - radius; x <= middleX + radius; x += STEP) {
            for (int z = middleZ - radius; z <= middleZ + radius; z += STEP) {
                if (isNear(x, z, distance + STEP / 2.0)) {
                    return true;
                }
            }
        }
        return false;
    }
}
