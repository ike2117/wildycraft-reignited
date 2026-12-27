package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** What features that dig or build in the ground have in common. All of it is vanilla's. */
public final class GroundBlocks {
    /** The burnt ground beside lava and in craters: vanilla's darkest rock, and nothing else, as a mixture looks like noise from afar. */
    public static final Block SCORCHED = Blocks.BLACKSTONE;

    private GroundBlocks() {
    }

    /** Whether something can stand on a block, and lava not flow through it. */
    public static boolean isSolid(BlockState state) {
        // All that stops movement, and fluids.
        return Heightmap.Types.MOTION_BLOCKING.isOpaque().test(state) && state.getFluidState().isEmpty();
    }

    /** Whether a block is part of the ground, and not of a tree, a giant mushroom or a skeleton on it. */
    public static boolean isEarth(BlockState state) {
        return isSolid(state) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && !GielinorBlocks.isMushroom(state)
                && !state.is(Blocks.BONE_BLOCK) && !isThicket(state);
    }

    /** What the game takes for something solid of a jungle's undergrowth and Morytania's knotted roots. */
    private static boolean isThicket(BlockState state) {
        return state.is(Blocks.BAMBOO) || state.is(Blocks.BIG_DRIPLEAF) || state.is(Blocks.BIG_DRIPLEAF_STEM) || state.is(Blocks.AZALEA)
                || state.is(Blocks.FLOWERING_AZALEA) || state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }
}
