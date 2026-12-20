package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/** NeoForge registration for the Prayer system: the player attachment, Curios Tome slot events and damage scaling. */
public final class NeoForgePrayer {
    /** Curios slot id of the Tome slot defined in data/wildycraft/curios/slots/tome.json. */
    public static final String TOME_SLOT = "tome";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, WildycraftMod.MOD_ID);
    /** Persistent, survives death (copyOnDeath); the overhead and timers inside are runtime-only fields. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PrayerData>> PRAYER_DATA = ATTACHMENTS.register("prayer_data",
            () -> AttachmentType.builder(PrayerData::createDefault).serialize(PrayerData.MAP_CODEC).copyOnDeath().build());

    private NeoForgePrayer() {
    }

    public static void init(IEventBus modEventBus) {
        ATTACHMENTS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(NeoForgePrayer::onCurioChange);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        float amount = event.getAmount();
        float modified = PrayerCombat.modifyIncomingDamage(event.getEntity(), event.getSource(), amount);
        if (modified != amount) {
            event.setAmount(modified);
        }
    }

    /** Tome slot changes: stop prayers at once when the book leaves, refresh when it arrives. */
    private static void onCurioChange(CurioChangeEvent.Item event) {
        SlotContext slot = event.getSlotContext();
        if (slot.cosmetic() || !TOME_SLOT.equals(slot.identifier()) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getFrom().is(PrayerContent.PRAYER_BOOK.get()) && !event.getTo().is(PrayerContent.PRAYER_BOOK.get())) {
            PrayerService.onBookRemoved(player);
        } else {
            PrayerService.onBookChanged(player);
        }
    }
}
