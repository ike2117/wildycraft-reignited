package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Magic Sapling's tree, {@code WorldGenRSMagicTree(true)}: a trunk 6 to 8 blocks high under a four-layer canopy.
 * Gielinor Soil below grows Magic Wood; Ash below grows Blood Wood. Either way the block below becomes Gielinor Soil.
 */
public final class MagicTreeGrower {
    private static final int MIN_HEIGHT = 6;

    private MagicTreeGrower() {
    }

    /** Tries to grow the tree with its trunk base at {@code pos}, which must already be clear; false if it does not fit. */
    public static boolean grow(ServerLevel level, BlockPos pos, RandomSource random) {
        int height = random.nextInt(3) + MIN_HEIGHT;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        //? if >=1.21.2 {
        int minY = level.getMinY(), maxY = level.getMaxY() + 1;
        //?} else {
        /*int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight();
        *///?}
        if (y < minY + 1 || y + height + 1 >= maxY) {
            return false;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int layer = y; layer <= y + 1 + height; layer++) {
            int radius = layer == y ? 0 : 1;
            if (layer >= y + 1 + height - 2) {
                radius = 2;
            }
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!isClear(level.getBlockState(cursor.set(x + dx, layer, z + dz)))) {
                        return false;
                    }
                }
            }
        }

        BlockState ground = level.getBlockState(pos.below());
        boolean ash = ground.is(ModBlocks.ASH.get());
        if (!ash && !ground.is(ModBlocks.GIELINOR_SOIL.get())) {
            return false;
        }
        level.setBlock(pos.below(), ModBlocks.GIELINOR_SOIL.get().defaultBlockState(), Block.UPDATE_ALL);

        // 1.7.10 placed the canopy first and then the trunk into air or leaves; plan both, then place the trunk first
        // so the leaves can be placed with their final distance to it.
        Set<BlockPos> leaves = new LinkedHashSet<>();
        for (int layer = y - 3 + height; layer <= y + height; layer++) {
            int dy = layer - (y + height);
            int radius = 1 - dy / 2;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos leaf = new BlockPos(x + dx, layer, z + dz);
                    if ((Math.abs(dx) != radius || Math.abs(dz) != radius || random.nextInt(2) != 0 && dy != 0)
                            && canLeavesReplace(level, leaf, level.getBlockState(leaf))) {
                        leaves.add(leaf);
                    }
                }
            }
        }
        List<BlockPos> trunk = new ArrayList<>();
        for (int i = 0; i < height; i++) {
            BlockPos log = pos.above(i);
            BlockState state = level.getBlockState(log);
            if (state.isAir() || state.is(BlockTags.LEAVES) || leaves.contains(log)) {
                trunk.add(log);
            }
        }
        trunk.forEach(leaves::remove);

        BlockState wood = (ash ? ModBlocks.BLOOD_WOOD : ModBlocks.MAGIC_WOOD).get().defaultBlockState();
        for (BlockPos log : trunk) {
            level.setBlock(log, wood, Block.UPDATE_ALL);
        }
        Map<BlockPos, Integer> distances = leafDistances(level, leaves);
        BlockState leaf = ModBlocks.MAGIC_LEAVES.get().defaultBlockState();
        for (BlockPos position : leaves) {
            level.setBlock(position, leaf.setValue(LeavesBlock.DISTANCE, distances.get(position)), Block.UPDATE_ALL);
        }
        return true;
    }

    /**
     * The clearance check: air, leaves, Gielinor Soil or a vanilla log. Magic Wood and Blood Wood were plain blocks in
     * 1.7.10, not logs, so they block the tree.
     */
    private static boolean isClear(BlockState state) {
        return state.isAir() || state.is(BlockTags.LEAVES) || state.is(ModBlocks.GIELINOR_SOIL.get())
                || state.is(BlockTags.LOGS) && !state.is(ModBlocks.MAGIC_WOOD.get()) && !state.is(ModBlocks.BLOOD_WOOD.get());
    }

    /**
     * {@code Block.canBeReplacedByLeaves}: any block that is not an opaque cube. Blocks with block entities and
     * unbreakable blocks are kept, so growing a tree never deletes their contents.
     */
    private static boolean canLeavesReplace(ServerLevel level, BlockPos pos, BlockState state) {
        //? if >=1.21.2 {
        boolean opaque = state.isSolidRender();
        //?} else {
        /*boolean opaque = state.isSolidRender(level, pos);
        *///?}
        return !opaque && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    /** Each new leaf's distance to the nearest log through leaves, as vanilla leaves compute it, capped at 7. */
    public static Map<BlockPos, Integer> leafDistances(net.minecraft.world.level.BlockGetter level, Set<BlockPos> leaves) {
        Map<BlockPos, Integer> distances = new HashMap<>();
        leaves.forEach(leaf -> distances.put(leaf, LeavesBlock.DECAY_DISTANCE));
        boolean changed = true;
        while (changed) {
            changed = false;
            for (BlockPos leaf : leaves) {
                int distance = LeavesBlock.DECAY_DISTANCE;
                for (Direction direction : Direction.values()) {
                    BlockPos neighbor = leaf.relative(direction);
                    Integer planned = distances.get(neighbor);
                    OptionalInt existing = planned != null
                            ? OptionalInt.of(planned)
                            : LeavesBlock.getOptionalDistanceAt(level.getBlockState(neighbor));
                    if (existing.isPresent()) {
                        distance = Math.min(distance, existing.getAsInt() + 1);
                    }
                }
                if (distance < distances.get(leaf)) {
                    distances.put(leaf, distance);
                    changed = true;
                }
            }
        }
        return distances;
    }
}
