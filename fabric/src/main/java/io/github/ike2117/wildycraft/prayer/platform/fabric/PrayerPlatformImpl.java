package io.github.ike2117.wildycraft.prayer.platform.fabric;

import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import io.github.ike2117.wildycraft.fabric.FabricPrayer;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Fabric side of {@code PrayerPlatform}: Fabric Data Attachment API and the Trinkets Updated "offhand/tome" slot. */
public final class PrayerPlatformImpl {
    private PrayerPlatformImpl() {
    }

    public static PrayerData getPrayerData(Player player) {
        return player.getAttachedOrCreate(FabricPrayer.PRAYER_DATA);
    }

    public static boolean isPrayerBookEquipped(Player player) {
        TrinketInventory tome = tomeSlot(player);
        return tome != null && tome.getItem(0).is(PrayerContent.PRAYER_BOOK.get());
    }

    public static boolean tryEquipPrayerBook(ServerPlayer player, ItemStack stack) {
        TrinketInventory tome = tomeSlot(player);
        if (tome == null || !tome.getItem(0).isEmpty() || !stack.is(PrayerContent.PRAYER_BOOK.get())) {
            return false;
        }
        tome.setItem(0, stack.split(1));
        return true;
    }

    public static ItemStack unequipPrayerBook(ServerPlayer player) {
        TrinketInventory tome = tomeSlot(player);
        return tome == null ? ItemStack.EMPTY : tome.removeItemNoUpdate(0);
    }

    private static TrinketInventory tomeSlot(Player player) {
        TrinketAttachment attachment = TrinketsApi.getAttachment(player);
        if (attachment == null) {
            return null;
        }
        TrinketInventory tome = attachment.getInventory(FabricPrayer.TOME_SLOT);
        return tome != null && tome.getContainerSize() > 0 ? tome : null;
    }
}
