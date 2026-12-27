package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Which block remains where two trees of a {@link GroveFeature grove} meet. That depends on the two blocks only and not on
 * which was there first, as chunks are finished in any order. Wood wins over leaves, and leaves over mushrooms, so nothing cuts
 * leaves off from their wood. What hangs in a tree is a part of it too, and wins over the plants of the {@link Thicket undergrowth} only.
 */
final class TreeMerge {
    /** More than the height of any plant. */
    private static final int TALLEST = 16;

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

    /**
     * Takes out what a part of a tree has cut off by taking the place of a plant: the rest of a tall one, and all above it that
     * cannot stay. Had the tree been there first, none of that would have grown.
     */
    static void uproot(WorldGenLevel level, BlockPos pos, BlockState old) {
        if (old.isAir() || rank(old) > 0) {
            return;
        }
        BlockPos.MutableBlockPos other = pos.mutable();
        if (old.getBlock() instanceof DoublePlantBlock && old.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER
                && level.getBlockState(other.move(Direction.DOWN)).is(old.getBlock())) {
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        uprootStem(level, other.set(pos), old);
        other.set(pos);
        for (int i = 0; i < TALLEST; i++) {
            BlockState above = level.getBlockState(other.move(Direction.UP));
            if (above.isAir() || rank(above) > 0 || above.canSurvive(level, other)) {
                return;
            }
            level.setBlock(other, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The stem below a part of a dripleaf, which cannot stay without its leaf. */
    private static void uprootStem(WorldGenLevel level, BlockPos.MutableBlockPos pos, BlockState old) {
        if (!old.is(Blocks.BIG_DRIPLEAF) && !old.is(Blocks.BIG_DRIPLEAF_STEM)) {
            return;
        }
        for (int i = 0; i < TALLEST && level.getBlockState(pos.move(Direction.DOWN)).is(Blocks.BIG_DRIPLEAF_STEM); i++) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static int rank(BlockState state) {
        if (state.is(BlockTags.LOGS)) {
            return 4;
        }
        return state.is(BlockTags.LEAVES) ? 3 : GielinorBlocks.isMushroom(state) ? 2 : hangs(state) ? 1 : 0;
    }

    /** Whether this is a vine or something else that only hangs in a tree. Nothing that stands on the ground takes its place. */
    static boolean hangs(BlockState state) {
        return state.is(Blocks.VINE) || state.is(Blocks.HANGING_ROOTS) || state.is(Blocks.COBWEB);
    }
}
