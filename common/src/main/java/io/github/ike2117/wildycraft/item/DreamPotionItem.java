package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.block.BrazierBlockEntity;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * The Dream Potion ({@code DreamPotion}). Used on fire burning on a Brazier, or on a block face next to it, it starts
 * the Brazier's Arena of Dreams countdown and is used up, except in creative mode.
 */
public class DreamPotionItem extends Item {
    public DreamPotionItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        // Fire has an outline since 1.8, so the crosshair stops on the fire itself rather than on the Brazier's top
        // face as it did in 1.7.10; accept that click as well as a click on the face next to the fire.
        BlockPos pos = isLit(level, context.getClickedPos()) ? context.getClickedPos()
                : context.getClickedPos().relative(context.getClickedFace());
        Player player = context.getPlayer();
        if (player == null || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (isLit(level, pos)) {
            if (!level.isClientSide() && level.getBlockEntity(pos.below()) instanceof BrazierBlockEntity brazier) {
                brazier.startCountdown();
            }
            if (!player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean isLit(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.FIRE) && level.getBlockState(pos.below()).is(ModBlocks.BRAZIER.get());
    }
}
