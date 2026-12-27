package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorTints;
//? if >=26.1 {
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//?}
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
//? if <26.1 {
/*import net.minecraft.world.level.BlockAndTintGetter;
*///?}
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The colour of Gielinor's leaves: the biome's, a little different from tree to tree. */
//? if >=26.1 {
public final class LeafTint implements BlockTintSource {
    private static final int OPAQUE = 0xFF000000;

    @Override
    public int color(BlockState state) {
        return OPAQUE | GielinorTints.LEAVES;
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return OPAQUE | block(state, level, pos, 0);
    }
//?} else {
/*public final class LeafTint {
    private LeafTint() {
    }
*///?}

    public static int block(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int index) {
        if (level == null || pos == null) {
            return GielinorTints.LEAVES;
        }
        return GielinorTints.leaves(pos.getX(), pos.getZ(), BiomeColors.getAverageFoliageColor(level, pos));
    }
}
