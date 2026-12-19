package io.github.ike2117.wildycraft.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Share the hand and result conventions across both item use APIs. */
abstract class TrailUseItem extends Item {
    TrailUseItem(Properties properties) {
        super(properties);
    }

    abstract void activate(Player player, ItemStack stack);

    //? if >=1.21.2 {
    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        activate(player, player.getItemInHand(hand));
        return net.minecraft.world.InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        activate(player, stack);
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
    *///?}
}
