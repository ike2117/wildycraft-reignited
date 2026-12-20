package io.github.ike2117.wildycraft.fabric;

import eu.pb4.trinkets.api.SlotType;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.callback.TrinketCallback;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Fabric registration for the Prayer system: the player attachment and the Trinkets Updated Tome slot callbacks. */
public final class FabricPrayer {
    /** Trinkets Updated slot id ("group/slot") of the Tome slot defined in data/trinkets/slots/offhand/tome.json. */
    public static final String TOME_SLOT = "offhand/tome";

    /** Persistent, survives death (copyOnDeath); the overhead and timers inside are runtime-only fields. */
    public static final AttachmentType<PrayerData> PRAYER_DATA = AttachmentRegistry.create(WildycraftMod.id("prayer_data"),
            builder -> builder.initializer(PrayerData::createDefault).persistent(PrayerData.CODEC).copyOnDeath());

    private FabricPrayer() {
    }

    public static void init() {
        TrinketCallback.setCallback(PrayerContent.PRAYER_BOOK.get(), new BookCallback());
    }

    /**
     * Tome slot changes: stop prayers at once when the book leaves, refresh when it arrives. Cosmetic slots and other
     * mods' slots holding a Prayer Book are ignored, matching the Curios listener on NeoForge.
     */
    private static final class BookCallback implements TrinketCallback {
        private static boolean isTomeSlot(TrinketSlotAccess slot) {
            if (slot == null || slot.cosmetic()) {
                return false;
            }
            SlotType type = slot.slotType();
            return type != null && TOME_SLOT.equals(type.getId());
        }

        @Override
        public void onEquip(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
            if (isTomeSlot(slot) && entity instanceof ServerPlayer player) {
                PrayerService.onBookChanged(player);
            }
        }

        @Override
        public void onUnequip(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
            if (isTomeSlot(slot) && entity instanceof ServerPlayer player) {
                PrayerService.onBookRemoved(player);
            }
        }
    }
}
