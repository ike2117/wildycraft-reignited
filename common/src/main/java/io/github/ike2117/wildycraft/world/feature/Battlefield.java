package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.NearbyStructures;
import io.github.ike2117.wildycraft.world.WildernessLava;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * One chunk of the Wilderness, for the features that shape its wasteland. They look at one column after the other, and what each
 * gets depends on the noises, the seed and the ground as it was before any feature. So a crater or a chasm that lies in several
 * chunks fits together, whichever is finished first.
 *
 * <p>The noise "gielinor_scars" divides the land: where it is high the ground is cracked and full of lava, around
 * {@link #FRONT} are the front lines of the old war, and below {@link #BADLANDS} the rock is torn into chasms and ridges. Between
 * those lie empty flats.
 */
final class Battlefield {
    static final int CHUNK = 16;
    static final double FRONT = -0.09;
    static final double BADLANDS = -0.21;
    /** The ground under a hole is made this thick, should there be a cave. */
    static final int CAVE_ROOF = 3;
    /** The most of another feature that is cleared away over a hole. */
    private static final int LOOSE = 6;
    /** Ground that rises by more than this so many blocks away is a wall. */
    private static final int BESIDE = 4;
    private static final int STEEP = 4;

    final WorldGenLevel level;
    final Ground ground;
    final WildernessLava lava;
    /** The war left these standing: nothing here digs or raises the ground in or beside them. */
    final NearbyStructures structures;
    /** A noise in waves of some 16 blocks, for uneven edges. */
    final NormalNoise bends;
    /** The first column of the chunk. */
    final int minX;
    final int minZ;
    private final NormalNoise scars;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    Battlefield(WorldGenLevel level, BlockPos origin) {
        this.level = level;
        ground = new Ground(level);
        lava = WildernessLava.of(level);
        structures = NearbyStructures.of(level, origin);
        scars = Ground.noise(level, "gielinor_scars");
        bends = Ground.noise(level, "gielinor_cracks");
        minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
    }

    double scar(int x, int z) {
        return scars.getValue(x, 0, z);
    }

    /** The same noise at another height, where it has nothing to do with the scars. */
    double scarAt(int x, int y, int z) {
        return scars.getValue(x, y, z);
    }

    /** From 0 at one value to 1 at the other, slowly at both ends. */
    static double fade(double from, double to, double value) {
        double part = Mth.clamp((value - from) / (to - from), 0, 1);
        return part * part * (3 - 2 * part);
    }

    boolean contains(int x, int z) {
        return x >= minX && x < minX + CHUNK && z >= minZ && z < minZ + CHUNK;
    }

    /** Only for a column of this chunk. */
    boolean isWild(int x, int z) {
        Holder<Biome> biome = level.getBiome(pos.set(x, 0, z));
        return biome.is(GielinorBiome.WILDERNESS.key()) || biome.is(GielinorBiome.WILDERNESS_VOLCANIC.key());
    }

    /** Only for a column of this chunk. */
    boolean isVolcanic(int x, int z) {
        return level.getBiome(pos.set(x, 0, z)).is(GielinorBiome.WILDERNESS_VOLCANIC.key());
    }

    /** The random numbers of one cell of a grid, the same in every chunk. */
    RandomSource random(long salt, int cellX, int cellZ) {
        long hash = level.getSeed() ^ salt ^ cellX * 0x9E3779B97F4A7C15L ^ cellZ * 0xC2B2AE3D27D4EB4FL;
        hash = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
        hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
        return RandomSource.create(hash ^ hash >>> 31);
    }

    /** Loose ground that was thrown up: cinder, or in volcanic land the rock that is there. */
    Block soil(int x, int z) {
        return isVolcanic(x, z) ? GroundBlocks.SCORCHED : GielinorBlocks.FORINTHRY_CINDER.get();
    }

    /** Whether nothing has changed the ground of a column yet or stands on it. */
    boolean isUntouched(int x, int z) {
        if (structures.isNear(x, z, 0)) {
            return false;
        }
        int bare = ground.bare(x, z);
        return bare != Ground.WET && ground.isEarth(x, bare, z) && !ground.isSolid(x, bare + 1, z);
    }

    /**
     * Whether a column can be dug down to a height: no root of a tree is on it, and no water or lava in or beside it.
     *
     * @param byLava whether there may be lava beside its floor, which stays solid and keeps it where it is
     */
    private boolean isOpen(int x, int z, int floor, boolean byLava) {
        int bare = ground.bare(x, z);
        if (bare == Ground.WET || ground.isSolid(x, bare + 1, z) && !ground.isEarth(x, bare + 1, z)) {
            return false;
        }
        for (int y = floor; y <= bare + 1; y++) {
            boolean wet = ground.isWet(x, y, z);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int besideX = x + side.getStepX();
                int besideZ = z + side.getStepZ();
                wet |= ground.isWet(besideX, y, besideZ) && !(byLava && y == floor && ground.get(besideX, y, besideZ).is(Blocks.LAVA));
            }
            if (wet) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether a column is at the bottom of something steep already, such as the mouth of a cave. A hole there would be a trap. Water so
     * close counts the same: a hole on its bank could let it in.
     */
    private boolean isHollow(int x, int z, int bare) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int beside = ground.bare(x + BESIDE * side.getStepX(), z + BESIDE * side.getStepZ());
            if (beside == Ground.WET || beside - bare > STEEP) {
                return true;
            }
        }
        return false;
    }

    /** Digs a column down until {@code floor} is its highest block, unless something else has dug deeper. */
    boolean sink(int x, int z, int floor, Block block) {
        return sink(x, z, floor, block, false);
    }

    /** The same for a column of or beside a molten core, which may have the core's lava beside its floor already. */
    boolean sinkByLava(int x, int z, int floor, Block block) {
        return sink(x, z, floor, block, true);
    }

    /** Whether a column can be dug down to a height: not where something has dug deeper, in a trap, at a structure, or beside water or lava. */
    boolean canSink(int x, int z, int floor, boolean byLava) {
        if (structures.isNear(x, z, 0)) {
            return false;
        }
        int bare = ground.bare(x, z);
        return bare != Ground.WET && bare >= floor && ground.floor(x, z) >= floor && !isHollow(x, z, bare) && isOpen(x, z, floor, byLava);
    }

    private boolean sink(int x, int z, int floor, Block block, boolean byLava) {
        if (!canSink(x, z, floor, byLava)) {
            return false;
        }
        int bare = ground.bare(x, z);
        boolean placed = false;
        for (int y = bare + 1; y <= bare + LOOSE && ground.isEarth(x, y, z); y++) {
            placed |= ground.put(x, y, z, Blocks.AIR);
        }
        for (int y = bare; y > floor; y--) {
            placed |= ground.put(x, y, z, Blocks.AIR);
        }
        BlockState rock = GroundBlocks.SCORCHED.defaultBlockState();
        for (int y = floor - 1; y >= floor - CAVE_ROOF; y--) {
            placed |= ground.fill(x, y, z, rock);
        }
        return ground.put(x, floor, z, block) || placed;
    }

    /** Raises a column that nothing has touched by so many blocks. */
    boolean raise(int x, int z, int height, Block block) {
        if (height <= 0 || !isUntouched(x, z)) {
            return false;
        }
        int bare = ground.bare(x, z);
        boolean placed = false;
        for (int y = bare + 1; y <= bare + height; y++) {
            placed |= ground.fill(x, y, z, block.defaultBlockState());
        }
        return placed;
    }

    /** Turns the highest blocks of a column that nothing has touched into another: the wall of the hole beside it. */
    boolean face(int x, int z, int height, Block block) {
        if (!isUntouched(x, z)) {
            return false;
        }
        int bare = ground.bare(x, z);
        boolean placed = false;
        for (int y = bare; y > bare - height; y--) {
            placed |= ground.isEarth(x, y, z) && ground.put(x, y, z, block);
        }
        return placed;
    }
}
