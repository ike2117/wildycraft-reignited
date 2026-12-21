package io.github.ike2117.wildycraft.fabric;

//? if >=26.1 {
import eu.pb4.trinkets.api.SlotType;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.callback.TrinketCallback;
//?} else {
/*import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.SlotType;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketsApi;
import io.github.ike2117.wildycraft.prayer.PrayerEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
*///?}
//? if <26.1 {
/*import net.minecraft.world.entity.player.Player;
*///?}
//? if >=1.21 && <26.1 {
/*import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
*///?}
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric registration for the Prayer system: the player attachment and the Tome slot callbacks (Trinkets Updated from
 * 26.1, Trinkets before). Before 26.1 Architectury has no start-tracking or post-damage event, so Fabric API's are used
 * (on 1.20.1 the post-damage hook is in the common PlayerMixin). Devotion on 1.20.1 is applied by ItemStackMixin.
 */
public final class FabricPrayer {
    /** Trinkets slot id ("group/slot") of the Tome slot defined in data/trinkets/slots/offhand/tome.json. */
    public static final String TOME_SLOT = "offhand/tome";
    public static final String TOME_GROUP = "offhand";
    public static final String TOME_NAME = "tome";

    /** Persistent, survives death (copyOnDeath); the overhead and timers inside are runtime-only fields. */
    //? if >=1.21 {
    public static final AttachmentType<PrayerData> PRAYER_DATA = AttachmentRegistry.create(WildycraftMod.id("prayer_data"),
            builder -> builder.initializer(PrayerData::createDefault).persistent(PrayerData.CODEC).copyOnDeath());
    //?} else {
    /*public static final AttachmentType<PrayerData> PRAYER_DATA = AttachmentRegistry.<PrayerData>builder()
            .initializer(PrayerData::createDefault).persistent(PrayerData.CODEC).copyOnDeath()
            .buildAndRegister(WildycraftMod.id("prayer_data"));
    *///?}

    private FabricPrayer() {
    }

    public static void init() {
        registerPlayerAttributes();
        //? if >=26.1 {
        TrinketCallback.setCallback(PrayerContent.PRAYER_BOOK.get(), new BookCallback());
        //?} else {
        /*TrinketsApi.registerTrinket(PrayerContent.PRAYER_BOOK.get(), new BookTrinket());
        EntityTrackingEvents.START_TRACKING.register(PrayerEvents::onStartTracking);
        *///?}
        //? if >=1.21 && <26.1 {
        /*ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) ->
                PrayerCombat.onDamagePost(entity, source, damageTaken));
        *///?}
    }

    /**
     * Players get the Prayer bonus attribute. Vanilla builds the default attribute suppliers in Bootstrap before mod
     * initializers run, so the attribute is added through Fabric API instead of a {@code Player#createAttributes}
     * mixin: the MODIFY event from 26.1, before that a re-registration of the player's supplier built from
     * {@code createAttributes()} (which keeps other mods' mixin additions).
     */
    private static void registerPlayerAttributes() {
        //? if >=26.1 {
        FabricDefaultAttributeRegistry.MODIFY.register(context ->
                context.modify(EntityType.PLAYER, (type, builder) -> builder.add(PrayerBonus.attribute())));
        //?} else {
        /*FabricDefaultAttributeRegistry.register(EntityType.PLAYER, Player.createAttributes().add(PrayerBonus.attribute()));
        *///?}
    }

    private static void onEquip(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            PrayerService.onBookChanged(player);
        }
    }

    private static void onUnequip(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            PrayerService.onBookRemoved(player);
        }
    }

    //? if >=26.1 {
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
            if (isTomeSlot(slot)) {
                FabricPrayer.onEquip(entity);
            }
        }

        @Override
        public void onUnequip(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
            if (isTomeSlot(slot)) {
                FabricPrayer.onUnequip(entity);
            }
        }
    }
    //?} else {
    /*/^*
     * Tome slot changes: stop prayers at once when the book leaves, refresh when it arrives. Other mods' slots holding
     * a Prayer Book are ignored, matching the Curios listener on (Neo)Forge.
     ^/
    private static final class BookTrinket implements Trinket {
        private static boolean isTomeSlot(SlotReference slot) {
            if (slot == null || slot.inventory() == null) {
                return false;
            }
            SlotType type = slot.inventory().getSlotType();
            return type != null && TOME_GROUP.equals(type.getGroup()) && TOME_NAME.equals(type.getName());
        }

        @Override
        public void onEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
            if (isTomeSlot(slot)) {
                FabricPrayer.onEquip(entity);
            }
        }

        @Override
        public void onUnequip(ItemStack stack, SlotReference slot, LivingEntity entity) {
            if (isTomeSlot(slot)) {
                FabricPrayer.onUnequip(entity);
            }
        }
    }
    *///?}
}
