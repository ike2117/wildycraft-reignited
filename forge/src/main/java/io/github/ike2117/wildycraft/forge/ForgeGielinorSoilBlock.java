package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

/**
 * Gielinor Soil on Forge. A hoe tills it into Gielinor Farmland when the block above is air, like vanilla dirt
 * (MagicEvent), and wears one extra point for it. Forge only asks the block after {@code BlockToolModificationEvent}
 * left the state unchanged and uncancelled, so a cancelled or replaced till costs nothing extra; a simulated query
 * never wears the hoe.
 */
final class ForgeGielinorSoilBlock extends Block {
    ForgeGielinorSoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction toolAction, boolean simulate) {
        if (toolAction == ToolActions.HOE_TILL && context.getItemInHand().canPerformAction(toolAction)
                && HoeItem.onlyIfAirAbove(context)) {
            if (!simulate) {
                GielinorFarmlandBlock.damageHoe(context);
            }
            return ModBlocks.GIELINOR_FARMLAND.get().defaultBlockState();
        }
        return super.getToolModifiedState(state, context, toolAction, simulate);
    }
}
