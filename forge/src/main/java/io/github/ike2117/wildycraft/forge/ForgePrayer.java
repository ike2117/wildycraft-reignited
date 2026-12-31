package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.forge.mixin.CapabilityProviderInvoker;
import io.github.ike2117.wildycraft.equipment.MeleeCrit;
import io.github.ike2117.wildycraft.prayer.MonkTrades;
import io.github.ike2117.wildycraft.prayer.MonkVillager;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.PrayerEvents;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityDispatcher;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/**
 * Forge registration for the Prayer system: a player capability saved with the player and copied on respawn, the
 * Curios Tome slot events, incoming damage scaling and start-tracking sync. Post-damage effects on 1.20.1 come from
 * the common PlayerMixin, as Forge's LivingDamageEvent fires before health is reduced.
 */
public final class ForgePrayer {
    /** Curios slot id of the Tome slot defined in data/wildycraft/curios/slots/tome.json. */
    public static final String TOME_SLOT = "tome";
    static final Capability<PrayerData> PRAYER_DATA = CapabilityManager.get(new CapabilityToken<>() {
    });
    private static final ResourceLocation KEY = WildycraftMod.id("prayer_data");

    private ForgePrayer() {
    }

    static void init(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.register(PrayerData.class));
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class, ForgePrayer::onAttachCapabilities);
        MinecraftForge.EVENT_BUS.addListener(ForgePrayer::onClone);
        MinecraftForge.EVENT_BUS.addListener(ForgePrayer::onHurt);
        // Around Apothic's crit roll, which listens at HIGH; another mod can cancel the event in between.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, ForgePrayer::beforeCritRoll);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, ForgePrayer::afterCritRoll);
        MinecraftForge.EVENT_BUS.addListener(ForgePrayer::onStartTracking);
        MinecraftForge.EVENT_BUS.addListener(ForgePrayer::onCurioChange);
        modEventBus.addListener(ForgePrayer::onAttributeModification);
        MinecraftForge.EVENT_BUS.addListener(ForgePrayer::onItemAttributes);
        MinecraftForge.EVENT_BUS.addListener(ForgePrayer::onVillagerTrades);
    }

    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == MonkVillager.profession()) {
            event.getTrades().forEach((level, trades) -> trades.addAll(MonkTrades.ofLevel(level)));
        }
    }

    /** Players get the Prayer bonus and melee crit chance attributes (base 0); equipment raises or lowers it. */
    private static void onAttributeModification(EntityAttributeModificationEvent event) {
        if (!event.has(EntityType.PLAYER, PrayerBonus.attribute())) {
            event.add(EntityType.PLAYER, PrayerBonus.attribute());
        }
        if (!event.has(EntityType.PLAYER, MeleeCrit.attribute())) {
            event.add(EntityType.PLAYER, MeleeCrit.attribute());
        }
    }

    /**
     * Devotion's Prayer bonus. Enchantments are code-based on 1.20.1, so the modifier is added here, where Forge
     * collects an item's modifiers for both equipping and the tooltip.
     */
    private static void onItemAttributes(ItemAttributeModifierEvent event) {
        AttributeModifier modifier = PrayerBonus.devotionModifier(event.getItemStack(), event.getSlotType());
        if (modifier != null) {
            event.addModifier(PrayerBonus.attribute(), modifier);
        }
    }

    /**
     * The player's prayer data, also while the player is dead or watching the End credits: the game keeps ticking and
     * drawing a player it has removed from the world, whose capabilities Forge no longer hands out. A detached default
     * only if the capability was never attached, which should not happen.
     */
    public static PrayerData get(Player player) {
        LazyOptional<PrayerData> capability = player.getCapability(PRAYER_DATA);
        if (!capability.isPresent()) {
            CapabilityDispatcher attached = ((CapabilityProviderInvoker) player).wildycraft$getCapabilities();
            capability = attached == null ? LazyOptional.empty() : attached.getCapability(PRAYER_DATA, null);
        }
        if (capability.isPresent()) {
            return capability.orElseThrow(IllegalStateException::new);
        }
        WildycraftMod.LOGGER.error("No prayer data capability on {}", player);
        return PrayerData.createDefault();
    }

    private static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(KEY, new Provider());
        }
    }

    /** Prayer data survives death and the End return, like copyOnDeath attachments on the other loaders. */
    private static void onClone(PlayerEvent.Clone event) {
        get(event.getEntity()).copyFrom(get(event.getOriginal()));
    }

    private static void beforeCritRoll(LivingHurtEvent event) {
        PrayerCombat.beginCritScope(event.getSource());
    }

    private static void afterCritRoll(LivingHurtEvent event) {
        PrayerCombat.endCritScope(event.getSource());
    }

    private static void onHurt(LivingHurtEvent event) {
        float amount = event.getAmount();
        float modified = PrayerCombat.modifyIncomingDamage(event.getEntity(), event.getSource(), amount);
        if (modified != amount) {
            event.setAmount(modified);
        }
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PrayerEvents.onStartTracking(event.getTarget(), player);
        }
    }

    /** Tome slot changes: stop prayers at once when the book leaves, refresh when it arrives. */
    private static void onCurioChange(CurioChangeEvent event) {
        if (!TOME_SLOT.equals(event.getIdentifier()) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getFrom().is(PrayerContent.PRAYER_BOOK.get()) && !event.getTo().is(PrayerContent.PRAYER_BOOK.get())) {
            PrayerService.onBookRemoved(player);
        } else {
            PrayerService.onBookChanged(player);
        }
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final PrayerData data = PrayerData.createDefault();
        private final LazyOptional<PrayerData> optional = LazyOptional.of(() -> data);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return PRAYER_DATA.orEmpty(capability, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return PrayerData.CODEC.encodeStart(NbtOps.INSTANCE, data)
                    .resultOrPartial(error -> WildycraftMod.LOGGER.error("Could not save prayer data: {}", error))
                    .filter(CompoundTag.class::isInstance)
                    .map(CompoundTag.class::cast)
                    .orElseGet(CompoundTag::new);
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            PrayerData.CODEC.parse(NbtOps.INSTANCE, tag)
                    .resultOrPartial(error -> WildycraftMod.LOGGER.error("Could not load prayer data: {}", error))
                    .ifPresent(data::copyFrom);
        }
    }
}
