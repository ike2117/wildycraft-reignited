package io.github.ike2117.wildycraft.neoforge;

import com.mojang.serialization.MapCodec;
import io.github.ike2117.wildycraft.block.GielinorFarmlandBlock;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/**
 * Gielinor Soil on NeoForge. A hoe tills it into Gielinor Farmland when the block above is air, like vanilla dirt
 * (MagicEvent), and wears one extra point for it. NeoForge only asks the block after
 * {@code BlockToolModificationEvent} left the state unchanged and uncancelled, so a cancelled or replaced till costs
 * nothing extra; a simulated query never wears the hoe.
 */
final class NeoForgeGielinorSoilBlock extends Block {
    static final MapCodec<NeoForgeGielinorSoilBlock> CODEC = simpleCodec(NeoForgeGielinorSoilBlock::new);

    NeoForgeGielinorSoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility itemAbility, boolean simulate) {
        if (itemAbility == ItemAbilities.HOE_TILL && context.getItemInHand().canPerformAction(itemAbility)
                && HoeItem.onlyIfAirAbove(context)) {
            if (!simulate) {
                GielinorFarmlandBlock.damageHoe(context);
            }
            return ModBlocks.GIELINOR_FARMLAND.get().defaultBlockState();
        }
        return super.getToolModifiedState(state, context, itemAbility, simulate);
    }
}
