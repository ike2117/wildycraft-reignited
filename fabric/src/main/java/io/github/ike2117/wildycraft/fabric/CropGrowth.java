package io.github.ike2117.wildycraft.fabric;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

// Crop growth on Gielinor Farmland before 26.1, where vanilla crops only count vanilla farmland: vanilla's
// CropBlock.getGrowthSpeed with Gielinor Farmland counted like vanilla farmland, as 1.7.10's BlockCrops did through
// canSustainPlant and isFertile. From 26.1 vanilla reads the grows_crops tag instead.
public final class CropGrowth {
    private CropGrowth() {
    }

    // Whether any of the nine blocks under the crop is Gielinor Farmland, the only case this class changes.
    public static boolean onGielinorFarmland(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (level.getBlockState(below.offset(dx, 0, dz)).is(ModBlocks.GIELINOR_FARMLAND.get())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static float growthSpeed(Block crop, BlockGetter level, BlockPos pos) {
        float speed = 1.0F;
        BlockPos below = pos.below();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                float soil = 0.0F;
                BlockState state = level.getBlockState(below.offset(dx, 0, dz));
                if (state.is(Blocks.FARMLAND) || state.is(ModBlocks.GIELINOR_FARMLAND.get())) {
                    soil = state.getValue(GielinorFarmlandBlock.MOISTURE) > 0 ? 3.0F : 1.0F;
                }
                if (dx != 0 || dz != 0) {
                    soil /= 4.0F;
                }
                speed += soil;
            }
        }
        BlockPos north = pos.north(), south = pos.south(), west = pos.west(), east = pos.east();
        boolean alongX = level.getBlockState(west).is(crop) || level.getBlockState(east).is(crop);
        boolean alongZ = level.getBlockState(north).is(crop) || level.getBlockState(south).is(crop);
        if (alongX && alongZ) {
            speed /= 2.0F;
        } else if (level.getBlockState(west.north()).is(crop) || level.getBlockState(east.north()).is(crop)
                || level.getBlockState(east.south()).is(crop) || level.getBlockState(west.south()).is(crop)) {
            speed /= 2.0F;
        }
        return speed;
    }
}
*///?}
