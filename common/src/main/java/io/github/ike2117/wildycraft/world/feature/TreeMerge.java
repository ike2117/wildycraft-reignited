package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Which block remains where two trees of a {@link GroveFeature grove} meet. That depends on the two blocks only and not on
 * which was there first, as chunks are finished in any order. Wood wins over leaves, and leaves over mushrooms, so nothing cuts
 * leaves off from their wood.
 */
final class TreeMerge {
    private TreeMerge() {
    }

    /** Whether a tree may grow through a block: through air, plants and other trees, but not through ground or fluids. */
    static boolean isOpen(BlockState state) {
        return state.isAir() || state.getFluidState().isEmpty() && (state.canBeReplaced() || !GroundBlocks.isEarth(state));
    }

    /** Whether a part of a tree takes the place of what is there. */
    static boolean wins(BlockState part, BlockState there) {
        int difference = rank(part) - rank(there);
        if (difference != 0) {
            return difference > 0;
        }
        if (part.hasProperty(LeavesBlock.DISTANCE) && there.hasProperty(LeavesBlock.DISTANCE)) {
            int closer = there.getValue(LeavesBlock.DISTANCE) - part.getValue(LeavesBlock.DISTANCE);
            return closer > 0 || closer == 0 && Block.getId(part) > Block.getId(there);
        }
        return Block.getId(part) > Block.getId(there);
    }

    private static int rank(BlockState state) {
        return state.is(BlockTags.LOGS) ? 3 : state.is(BlockTags.LEAVES) ? 2 : GielinorBlocks.isMushroom(state) ? 1 : 0;
    }
}
