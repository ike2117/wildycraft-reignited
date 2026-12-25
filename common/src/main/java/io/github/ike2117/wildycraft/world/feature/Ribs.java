package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The ribcage of something large, half buried. */
final class Ribs {
    private static final BlockState BONE = Blocks.BONE_BLOCK.defaultBlockState();

    private Ribs() {
    }

    /** A spine with pairs of ribs, every third block. Reaches {@code 2 * pairs} blocks along and {@code half + 1} across. */
    static void place(Ground ground, RandomSource random, int x, int z, int pairs, int half) {
        boolean alongX = random.nextBoolean();
        int height = ground.floor(x, z);
        BlockState spine = lying(alongX);
        for (int i = -pairs; i <= pairs; i++) {
            if (random.nextInt(4) > 0) {
                ground.set(alongX ? x + i : x, height, alongX ? z : z + i, spine);
            }
            if (Math.floorMod(i, 3) == 0) {
                // The ribs get shorter towards both ends.
                int tall = half + 1 - Math.abs(i) / 2;
                rib(ground, random, alongX ? x + i : x, height, alongX ? z : z + i, alongX, half, tall);
                rib(ground, random, alongX ? x + i : x, height, alongX ? z : z + i, alongX, -half, tall);
            }
        }
    }

    /** One rib: out from the spine through the ground, up, and in again at the top. A few are broken off. */
    private static void rib(Ground ground, RandomSource random, int x, int height, int z, boolean alongX, int side, int tall) {
        int outward = Integer.signum(side);
        int whole = random.nextInt(3) == 0 ? random.nextInt(2) : tall;
        for (int y = 0; y <= whole; y++) {
            // Widest at half its height.
            int out = Math.abs(side) - (y == 0 || y >= tall - 1 ? 1 : 0) - (y >= tall ? 1 : 0);
            ground.fill(alongX ? x : x + out * outward, height + y, alongX ? z + out * outward : z, y >= tall - 1 ? lying(!alongX) : BONE);
        }
    }

    private static BlockState lying(boolean alongX) {
        return BONE.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
    }
}
