package io.github.ike2117.wildycraft.prayer.platform.fabric;

//? if >=26.1 {
import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
//?} else {
/*import dev.emi.trinkets.api.TrinketComponent;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import java.util.Map;
import java.util.Optional;
*///?}
import io.github.ike2117.wildycraft.fabric.FabricPrayer;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric side of {@code PrayerPlatform}: Fabric Data Attachment API and the "offhand/tome" slot of Trinkets Updated
 * (26.1) or Trinkets (before 26.1). Both slot inventories are vanilla containers.
 */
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
        //? if >=26.1 {
        TrinketAttachment attachment = TrinketsApi.getAttachment(player);
        if (attachment == null) {
            return null;
        }
        TrinketInventory tome = attachment.getInventory(FabricPrayer.TOME_SLOT);
        //?} else {
        /*Optional<TrinketComponent> component = TrinketsApi.getTrinketComponent(player);
        if (component.isEmpty()) {
            return null;
        }
        Map<String, Map<String, TrinketInventory>> groups = component.get().getInventory();
        Map<String, TrinketInventory> group = groups.get(FabricPrayer.TOME_GROUP);
        TrinketInventory tome = group == null ? null : group.get(FabricPrayer.TOME_NAME);
        *///?}
        return tome != null && tome.getContainerSize() > 0 ? tome : null;
    }
}
