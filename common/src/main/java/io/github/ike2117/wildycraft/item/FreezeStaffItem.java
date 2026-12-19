package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Freeze Staff ({@code IceStick.java}): right-clicking a block face with a Water Rune (or in Creative) places
 * {@code minecraft:ice} if the adjacent position is air, consumes 1 Water Rune in Survival, and wears 1 durability.
 */
public class FreezeStaffItem extends Item {
    public static final int MAX_DAMAGE = 64;

    public FreezeStaffItem(Properties properties) {
        super(properties.durability(MAX_DAMAGE));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos target = context.getClickedPos().relative(context.getClickedFace());
        ItemStack stack = context.getItemInHand();
        boolean creative = player.isCreative();

        if (!player.mayUseItemAt(target, context.getClickedFace(), stack)
                || (!creative && !MagicStaffItem.hasItem(player, ModItems.WATER_RUNE.get()))) {
            return InteractionResult.FAIL;
        }
        if (!level.getBlockState(target).isAir()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.playSound(null, target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D,
                    SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F,
                    level.getRandom().nextFloat() * 0.4F + 0.8F);
            level.setBlock(target, Blocks.ICE.defaultBlockState(), 11);
            if (!creative) {
                MagicStaffItem.consumeItem(player, ModItems.WATER_RUNE.get());
                MagicStaffItem.syncInventory(player);
            }
            MagicStaffItem.damageStaff(stack, player, context.getHand());
        }
        return InteractionResult.SUCCESS;
    }
}
