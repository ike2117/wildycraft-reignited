package io.github.ike2117.wildycraft.prayer;

import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * The prayer book. It only works from the dedicated Tome accessory slot: using it from the hand moves it there, and it
 * never toggles prayers or opens the book screen from the hotbar.
 */
public final class PrayerBookItem extends Item {
    public PrayerBookItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!PrayerPlatform.tryEquipPrayerBook(serverPlayer, stack)) {
            serverPlayer.sendOverlayMessage(Component.translatable("message.wildycraft.prayer.tome_slot_full"));
            return InteractionResult.FAIL;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        PrayerService.onBookChanged(serverPlayer);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    @SuppressWarnings("deprecation") // The vanilla tooltip hook; Item#appendHoverText is the only per-item entry point.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("item.wildycraft.prayer_book.tooltip.slot").withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("item.wildycraft.prayer_book.tooltip.equip").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("item.wildycraft.prayer_book.tooltip.use").withStyle(ChatFormatting.GRAY));
    }
}
