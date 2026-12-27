package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;

/**
 * Finds the small pits that a {@link Battlefield}'s craters, trenches and chasms leave where the ground is uneven, and fills them up
 * until one can walk out. The larger holes have slopes for that.
 */
final class Pits {
    /** Whoever can get to this many columns is not in a pit. */
    private static final int ENOUGH = 14;
    /** How often a pit is filled up by one block. */
    private static final int DEEPEST = 3;

    private final Ground ground;
    private final long[] found = new long[ENOUGH];

    Pits(Ground ground) {
        this.ground = ground;
    }

    boolean fill(Battlefield field) {
        boolean placed = false;
        for (int i = 0; i < Battlefield.CHUNK * Battlefield.CHUNK; i++) {
            int x = field.minX + i % Battlefield.CHUNK;
            int z = field.minZ + i / Battlefield.CHUNK;
            for (int j = 0; j < DEEPEST && isDug(x, z); j++) {
                int count = reach(x, z);
                if (count == ENOUGH) {
                    break;
                }
                placed |= raise(count);
            }
        }
        return placed;
    }

    private boolean isDug(int x, int z) {
        int bare = ground.bare(x, z);
        int floor = ground.floor(x, z);
        return bare != Ground.WET && floor < bare && ground.isEarth(x, floor, z) && !ground.isWet(x, floor + 1, z);
    }

    /** How many columns one can walk to from one, itself included, up to {@link #ENOUGH}. */
    private int reach(int x, int z) {
        found[0] = BlockPos.asLong(x, ground.floor(x, z), z);
        int count = 1;
        for (int next = 0; next < count && count < ENOUGH; next++) {
            int fromX = BlockPos.getX(found[next]);
            int fromZ = BlockPos.getZ(found[next]);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int besideX = fromX + side.getStepX();
                int besideZ = fromZ + side.getStepZ();
                int height = ground.floor(besideX, besideZ);
                if (count < ENOUGH && height <= BlockPos.getY(found[next]) + 1 && isNew(besideX, besideZ, count)) {
                    found[count++] = BlockPos.asLong(besideX, height, besideZ);
                }
            }
        }
        return count;
    }

    private boolean isNew(int x, int z, int count) {
        for (int i = 0; i < count; i++) {
            if (BlockPos.getX(found[i]) == x && BlockPos.getZ(found[i]) == z) {
                return false;
            }
        }
        return true;
    }

    /** Raises all columns that were found by one block of what they are made of. */
    private boolean raise(int count) {
        boolean placed = false;
        for (int i = 0; i < count; i++) {
            int x = BlockPos.getX(found[i]);
            int y = BlockPos.getY(found[i]);
            int z = BlockPos.getZ(found[i]);
            Block block = ground.get(x, y, z).getBlock();
            placed |= ground.isEarth(x, y, z) && ground.fill(x, y + 1, z, block.defaultBlockState());
        }
        return placed;
    }
}
