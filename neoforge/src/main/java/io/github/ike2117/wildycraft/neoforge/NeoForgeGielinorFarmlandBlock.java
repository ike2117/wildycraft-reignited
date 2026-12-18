package io.github.ike2117.wildycraft.neoforge;

// Before 26.1: Gielinor Farmland on NeoForge, whose plants ask the soil below whether it sustains them and otherwise
// fall back to their own soil check, which only names vanilla farmland. Accepts what vanilla farmland accepts: crops
// and stems, which also grow on it (CropBlock.getGrowthSpeed, with GielinorFarmlandBlock.isFertile when moist), the
// pitcher crop, and the bushes that use BushBlock's own dirt-or-farmland check, such as flowers and saplings. Bushes
// that override that check with other soils keep their own answer. From 26.1 vanilla reads the supports_crops,
// grows_crops and supports_vegetation tags, which the farmland joins, so the plain block suffices.
//? if <26.1 {
/*import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DeadBushBlock;
import net.minecraft.world.level.block.FungusBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherSproutsBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.RootsBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.SmallDripleafBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TallSeagrassBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.TriState;

final class NeoForgeGielinorFarmlandBlock extends GielinorFarmlandBlock {
    NeoForgeGielinorFarmlandBlock(Properties properties) {
        super(properties);
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, BlockState plant) {
        Block block = plant.getBlock();
        if (facing == Direction.UP && (block instanceof CropBlock || block instanceof StemBlock || block instanceof AttachedStemBlock
                || block instanceof PitcherCropBlock || isPlainsBush(block))) {
            return TriState.TRUE;
        }
        return TriState.DEFAULT;
    }

    // The vanilla bushes whose own soil check does not accept vanilla farmland are left to that check.
    private static boolean isPlainsBush(Block block) {
        return block instanceof BushBlock && !(block instanceof DeadBushBlock || block instanceof NetherWartBlock
                || block instanceof WaterlilyBlock || block instanceof FungusBlock || block instanceof RootsBlock
                || block instanceof NetherSproutsBlock || block instanceof SeagrassBlock || block instanceof TallSeagrassBlock
                || block instanceof MushroomBlock || block instanceof SeaPickleBlock || block instanceof SmallDripleafBlock);
    }
}
*///?}
