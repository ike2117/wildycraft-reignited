package io.github.ike2117.wildycraft.prayer.platform.neoforge;

import io.github.ike2117.wildycraft.neoforge.NeoForgePrayer;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/** NeoForge side of {@code PrayerPlatform}: a NeoForge attachment type and the Curios "tome" slot. */
public final class PrayerPlatformImpl {
    private PrayerPlatformImpl() {
    }

    public static PrayerData getPrayerData(Player player) {
        return player.getData(NeoForgePrayer.PRAYER_DATA);
    }

    public static boolean isPrayerBookEquipped(Player player) {
        IDynamicStackHandler tome = tomeSlot(player);
        return tome != null && tome.getStackInSlot(0).is(PrayerContent.PRAYER_BOOK.get());
    }

    public static boolean tryEquipPrayerBook(ServerPlayer player, ItemStack stack) {
        IDynamicStackHandler tome = tomeSlot(player);
        if (tome == null || !tome.getStackInSlot(0).isEmpty() || !stack.is(PrayerContent.PRAYER_BOOK.get())) {
            return false;
        }
        tome.setStackInSlot(0, stack.split(1));
        return true;
    }

    public static ItemStack unequipPrayerBook(ServerPlayer player) {
        IDynamicStackHandler tome = tomeSlot(player);
        if (tome == null) {
            return ItemStack.EMPTY;
        }
        ItemStack old = tome.getStackInSlot(0).copy();
        tome.setStackInSlot(0, ItemStack.EMPTY);
        return old;
    }

    private static IDynamicStackHandler tomeSlot(Player player) {
        //? if >=26.1 {
        ICuriosItemHandler curios = CuriosApi.getCuriosInventoryOrNull(player);
        //?} else {
        /*ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        *///?}
        if (curios == null) {
            return null;
        }
        ICurioStacksHandler handler = curios.getCurios().get(NeoForgePrayer.TOME_SLOT);
        if (handler == null || handler.getSlots() < 1) {
            return null;
        }
        return handler.getStacks();
    }
}
