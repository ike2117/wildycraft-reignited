package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.MeleeCrit;
import io.github.ike2117.wildycraft.prayer.MonkVillager;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.poi.ExtendPoiTypesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.prayer.MonkTrades;
import io.github.ike2117.wildycraft.prayer.PrayerEvents;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
*///?}
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
//? if >=26.1 {
import top.theillusivec4.curios.api.SlotContext;
//?}
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/**
 * NeoForge registration for the Prayer system: the player attachment, Curios Tome slot events and damage scaling.
 * Before 26.1 Architectury has no start-tracking or post-damage event, so NeoForge's are used.
 */
public final class NeoForgePrayer {
    /** Curios slot id of the Tome slot defined in data/wildycraft/curios/slots/tome.json. */
    public static final String TOME_SLOT = "tome";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, WildycraftMod.MOD_ID);
    /** Persistent, survives death (copyOnDeath); the overhead and timers inside are runtime-only fields. */
    //? if >=26.1 {
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PrayerData>> PRAYER_DATA = ATTACHMENTS.register("prayer_data",
            () -> AttachmentType.builder(PrayerData::createDefault).serialize(PrayerData.MAP_CODEC).copyOnDeath().build());
    //?} else {
    /*public static final DeferredHolder<AttachmentType<?>, AttachmentType<PrayerData>> PRAYER_DATA = ATTACHMENTS.register("prayer_data",
            () -> AttachmentType.builder(PrayerData::createDefault).serialize(PrayerData.CODEC).copyOnDeath().build());
    *///?}

    private NeoForgePrayer() {
    }

    public static void init(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onIncomingDamage);
        // Around Apothic's crit roll, which listens at HIGH; its dodge can cancel the event in between.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, NeoForgePrayer::beforeCritRoll);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, NeoForgePrayer::afterCritRoll);
        NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onCurioChange);
        modEventBus.addListener(NeoForgePrayer::onAttributeModification);
        modEventBus.addListener(NeoForgePrayer::onExtendPoiTypes);
        //? if <26.1 {
        /*NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onDamagePost);
        NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onStartTracking);
        NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onVillagerTrades);
        *///?}
    }

    /** Monks also work at altars that were registered after the job sites, as those of Every Compat may be. */
    private static void onExtendPoiTypes(ExtendPoiTypesEvent event) {
        event.addStatesToPoi(MonkVillager.JOB_SITE, MonkVillager.unclaimedAltars());
    }
    //? if <26.1 {

    /*private static void onDamagePost(LivingDamageEvent.Post event) {
        PrayerCombat.onDamagePost(event.getEntity(), event.getSource(), event.getNewDamage());
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PrayerEvents.onStartTracking(event.getTarget(), player);
        }
    }

    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == MonkVillager.profession()) {
            event.getTrades().forEach((level, trades) -> trades.addAll(MonkTrades.ofLevel(level)));
        }
    }
    *///?}

    /** Players get the Prayer bonus and melee crit chance attributes (base 0); equipment and Devotion raise or lower it. */
    private static void onAttributeModification(EntityAttributeModificationEvent event) {
        if (!event.has(EntityType.PLAYER, PrayerBonus.attribute())) {
            event.add(EntityType.PLAYER, PrayerBonus.attribute());
        }
        if (!event.has(EntityType.PLAYER, MeleeCrit.attribute())) {
            event.add(EntityType.PLAYER, MeleeCrit.attribute());
        }
    }

    private static void beforeCritRoll(LivingIncomingDamageEvent event) {
        PrayerCombat.beginCritScope(event.getSource());
    }

    private static void afterCritRoll(LivingIncomingDamageEvent event) {
        PrayerCombat.endCritScope(event.getSource());
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        float amount = event.getAmount();
        float modified = PrayerCombat.modifyIncomingDamage(event.getEntity(), event.getSource(), amount);
        if (modified != amount) {
            event.setAmount(modified);
        }
    }

    /** Tome slot changes: stop prayers at once when the book leaves, refresh when it arrives. */
    //? if >=26.1 {
    private static void onCurioChange(CurioChangeEvent.Item event) {
        SlotContext slot = event.getSlotContext();
        if (slot.cosmetic() || !TOME_SLOT.equals(slot.identifier()) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
    //?} else {
    /*private static void onCurioChange(CurioChangeEvent event) {
        if (!TOME_SLOT.equals(event.getIdentifier()) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
    *///?}
        if (event.getFrom().is(PrayerContent.PRAYER_BOOK.get()) && !event.getTo().is(PrayerContent.PRAYER_BOOK.get())) {
            PrayerService.onBookRemoved(player);
        } else {
            PrayerService.onBookChanged(player);
        }
    }
}
