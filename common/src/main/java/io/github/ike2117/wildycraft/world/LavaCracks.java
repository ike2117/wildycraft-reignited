package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Where the Wilderness of one world has cracks. They run where the cells of a jittered grid meet, which joins them into webs,
 * and a noise decides where the ground is broken at all. So where they are depends on the world's seed and the position
 * alone, and they go on from chunk to chunk.
 */
record LavaCracks(long seed, NormalNoise scars, NormalNoise bends, @Nullable GielinorAtlas atlas) {
    /** The ground is burnt this far from a crack. */
    static final double SCORCHED = 5;
    private static final int CELL = 30;
    private static final long SALT = 0x435241434B533031L;
    /** One seam in so many of 100 stays shut. */
    private static final int SHUT = 34;
    /** How far a noise bends the seams, in blocks. */
    private static final double BEND = 7;
    private static final double BEND_Z = 5_000;
    /** The noise that breaks the ground: from the first value on a little, from the second as wide as can be. */
    private static final double BROKEN = 0.02;
    private static final double SHATTERED = 0.5;
    private static final double NARROW = 0.9;
    private static final double WIDE = 2.1;
    private static final double FROM_RIVER = 9;
    private static final int NEVER = 100;

    static LavaCracks of(WorldGenLevel level) {
        RandomState state = level.getLevel().getChunkSource().randomState();
        return new LavaCracks(level.getSeed(), noise(state, "gielinor_scars"), noise(state, "gielinor_cracks"),
                GielinorAtlas.find(state.sampler()));
    }

    private static NormalNoise noise(RandomState state, String name) {
        return state.getOrCreateNoise(ResourceKey.create(Registries.NOISE, WildycraftMod.id(name)));
    }

    /** The distance to the edge of the closest crack, negative inside of it, or {@link #NEVER} if there is none about. */
    double edge(int x, int z) {
        double broken = GielinorAtlas.smoothstep(BROKEN, SHATTERED, scars.getValue(x, 0, z));
        if (broken <= 0) {
            return NEVER;
        }
        double bentX = x + BEND * bends.getValue(x, 0, z);
        double bentZ = z + BEND * bends.getValue(x, BEND_Z, z);
        double edge = seam(bentX, bentZ) - Mth.lerp(broken, NARROW, WIDE);
        return edge < SCORCHED && isKeptClear(x, z) ? NEVER : edge;
    }

    private boolean isKeptClear(int x, int z) {
        if (atlas == null) {
            return false;
        }
        double wx = atlas.warpX(x, z);
        double wz = atlas.warpZ(x, z);
        LavaRivers.Place river = atlas.lavaRivers().near(wx, wz);
        return river != null && river.edge() < FROM_RIVER || atlas.isByCrater(wx, wz);
    }

    /** The distance to the line between the two closest cells' points. */
    private double seam(double x, double z) {
        int column = Mth.floor(x / CELL);
        int row = Mth.floor(z / CELL);
        double nearest = Double.MAX_VALUE;
        double second = Double.MAX_VALUE;
        double nearX = 0;
        double nearZ = 0;
        double otherX = 0;
        double otherZ = 0;
        long pair = 0;
        for (int i = 0; i < 9; i++) {
            long hash = hash(column + i % 3 - 1, row + i / 3 - 1);
            double pointX = (column + i % 3 - 1 + (hash & 0xFFFF) / 65536.0) * CELL;
            double pointZ = (row + i / 3 - 1 + (hash >>> 16 & 0xFFFF) / 65536.0) * CELL;
            double distance = Mth.square(pointX - x) + Mth.square(pointZ - z);
            if (distance < nearest) {
                second = nearest;
                otherX = nearX;
                otherZ = nearZ;
                pair = pair >>> 32 | hash & 0xFFFFFFFF00000000L;
                nearest = distance;
                nearX = pointX;
                nearZ = pointZ;
            } else if (distance < second) {
                second = distance;
                otherX = pointX;
                otherZ = pointZ;
                pair = pair & 0xFFFFFFFF00000000L | hash >>> 32;
            }
        }
        // The same from both sides.
        long both = (pair >>> 32) + (pair & 0xFFFFFFFFL);
        double apart = Math.sqrt(Mth.square(otherX - nearX) + Mth.square(otherZ - nearZ));
        return Math.floorMod(both, 100) < SHUT ? NEVER : (second - nearest) / (2 * Math.max(apart, 1));
    }

    private long hash(int column, int row) {
        long hash = seed ^ SALT ^ column * 0x9E3779B97F4A7C15L ^ row * 0xC2B2AE3D27D4EB4FL;
        hash = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return hash ^ hash >>> 31;
    }
}
