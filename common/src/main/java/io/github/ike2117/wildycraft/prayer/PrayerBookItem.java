package io.github.ike2117.wildycraft.prayer;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
//? if <26.1 {
/*import java.util.List;
*///?}
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;
//? if <1.21 {
/*import org.jetbrains.annotations.Nullable;
*///?}

/**
 * The prayer book. It only works from the dedicated Tome accessory slot: using it from the hand moves it there, and it
 * never toggles prayers or opens the book screen from the hotbar.
 */
public final class PrayerBookItem extends Item {
    public PrayerBookItem(Item.Properties properties) {
        super(properties);
    }

    //? if >=26.1 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        return equip(level, serverPlayer, player.getItemInHand(hand)) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        return equip(level, serverPlayer, stack) ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }
    *///?}

    /** Moves the held book into the Tome slot; false (with a message) if the slot is taken. */
    private static boolean equip(Level level, ServerPlayer player, ItemStack stack) {
        if (!PrayerPlatform.tryEquipPrayerBook(player, stack)) {
            ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.tome_slot_full"));
            return false;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN,
                SoundSource.PLAYERS, 1.0F, 1.0F);
        PrayerService.onBookChanged(player);
        return true;
    }

    //? if >=26.1 {
    @Override
    @SuppressWarnings("deprecation") // The vanilla tooltip hook; Item#appendHoverText is the only per-item entry point.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        tooltip(builder);
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?}

    private static void tooltip(Consumer<Component> builder) {
        builder.accept(Component.translatable("item.wildycraft.prayer_book.tooltip.slot").withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("item.wildycraft.prayer_book.tooltip.equip").withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("item.wildycraft.prayer_book.tooltip.use").withStyle(ChatFormatting.GRAY));
    }
}
