package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.PlantType;

/**
 * Gielinor Farmland on Forge, whose plants ask the soil below whether it sustains them; vanilla farmland is the only
 * soil Forge sustains crops on by default. Accepts the crop and plains plants vanilla farmland accepts: crops and stems,
 * which also grow on it ({@code CropBlock.getGrowthSpeed}, with {@link GielinorFarmlandBlock#isFertile} when moist),
 * flowers, saplings and the like, and the melons and pumpkins a stem places next to it.
 */
final class ForgeGielinorFarmlandBlock extends GielinorFarmlandBlock {
    ForgeGielinorFarmlandBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        PlantType type = plantable.getPlantType(level, pos.relative(facing));
        if (plantable instanceof CropBlock || plantable instanceof StemBlock || plantable instanceof AttachedStemBlock
                || type == PlantType.CROP || type == PlantType.PLAINS) {
            return true;
        }
        return super.canSustainPlant(state, level, pos, facing, plantable);
    }
}
