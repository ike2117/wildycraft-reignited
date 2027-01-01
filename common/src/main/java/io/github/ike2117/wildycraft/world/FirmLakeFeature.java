package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * One of the game's lakes, whose roof holds. The game hollows out the ground over a lake and leaves sand hanging there, which all comes down as soon as somebody is
 * near. In the desert that was dozens of blocks at once. Here the lowest of them become stone.
 */
final class FirmLakeFeature extends Feature<FirmLakeFeature.Lake> {
    /** From the position of a lake: how far it reaches along X and Z, before 26.1 and since, and how high the hollow over it may be. */
    private static final int FIRST = -8;
    private static final int LAST = 15;
    private static final int LOWEST = -3;
    private static final int HIGHEST = 4;

    /** The lake itself. */
    record Lake(Holder<ConfiguredFeature<?, ?>> lake) implements FeatureConfiguration {
        private static final Codec<Lake> CODEC = ConfiguredFeature.CODEC.fieldOf("lake").xmap(Lake::new, Lake::lake).codec();
    }

    FirmLakeFeature() {
        super(Lake.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Lake> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        if (!context.config().lake().value().place(level, context.chunkGenerator(), context.random(), origin)) {
            return false;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = origin.getX() + FIRST; x <= origin.getX() + LAST; x++) {
            for (int z = origin.getZ() + FIRST; z <= origin.getZ() + LAST; z++) {
                hold(level, pos, x, z, origin.getY());
            }
        }
        return true;
    }

    /** In one column, whatever would fall into the hollow or the lake becomes what is as firm. At its rim, a lake can reach below ground that it did not hollow out. */
    private static void hold(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z, int middle) {
        boolean isHollow = FallingBlock.isFree(level.getBlockState(pos.set(x, middle + LOWEST - 1, z)));
        for (int y = middle + LOWEST; y <= middle + HIGHEST; y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (isHollow && state.getBlock() instanceof FallingBlock) {
                level.setBlock(pos, firm(state), Block.UPDATE_CLIENTS);
            }
            isHollow = FallingBlock.isFree(state);
        }
    }

    private static BlockState firm(BlockState state) {
        if (state.is(Blocks.SAND)) {
            return Blocks.SANDSTONE.defaultBlockState();
        }
        return (state.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE : Blocks.STONE).defaultBlockState();
    }
}
