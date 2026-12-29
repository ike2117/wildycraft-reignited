package io.github.ike2117.wildycraft.world;

import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.RandomState;
import org.jetbrains.annotations.Nullable;

/**
 * Where a world's map puts lava in the Wilderness: in rivers, cracks and volcanoes. Unlike the blocks, it is the same before
 * and after the chunks there are finished. The pools of lava that chance spreads are not in it.
 */
public final class WildernessLava {
    private static final int STEP = 4;
    private final LavaCracks cracks;
    private final @Nullable GielinorAtlas atlas;

    private WildernessLava(LavaCracks cracks) {
        this.cracks = cracks;
        this.atlas = cracks.atlas();
    }

    public static WildernessLava of(WorldGenLevel level) {
        return new WildernessLava(LavaCracks.of(level));
    }

    /** The same before there is a level, for choosing where a structure stands. */
    static WildernessLava of(long seed, RandomState state) {
        return new WildernessLava(LavaCracks.of(seed, state, GielinorAtlas.ofTerrain(state.sampler())));
    }

    /** Whether lava is fewer than so many blocks from a column. For cracks, that is up to {@link LavaCracks#SCORCHED}. */
    public boolean isNear(int x, int z, double distance) {
        if (cracks.edge(x, z) < distance) {
            return true;
        }
        if (atlas == null) {
            return false;
        }
        double wx = atlas.warpX(x, z);
        double wz = atlas.warpZ(x, z);
        LavaRivers.Place river = atlas.lavaRivers().near(wx, wz);
        return river != null && river.edge() < distance || atlas.isByCrater(wx, wz);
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
