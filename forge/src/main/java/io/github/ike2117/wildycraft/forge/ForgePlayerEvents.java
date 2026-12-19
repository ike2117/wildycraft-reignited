package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import io.github.ike2117.wildycraft.network.WildyNetworking;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/**
 * Keeps each player's {@link WildyPlayerState} in a capability saved with the player ({@code wildycraft:extended_player}),
 * ticks it, copies it to the new player entity after respawning, drops it on death, and sends it to new trackers.
 */
final class ForgePlayerEvents {
    static final Capability<WildyPlayerState> STATE = CapabilityManager.get(new CapabilityToken<>() {
    });
    private static final ResourceLocation KEY = WildycraftMod.id("extended_player");

    private ForgePlayerEvents() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.register(WildyPlayerState.class));
        MinecraftForge.EVENT_BUS.addGenericListener(Entity.class, ForgePlayerEvents::onAttachCapabilities);
        MinecraftForge.EVENT_BUS.addListener(ForgePlayerEvents::onClone);
        MinecraftForge.EVENT_BUS.addListener(ForgePlayerEvents::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(ForgePlayerEvents::onStartTracking);
        // CraftingHandler: the crafting and smelting advancements.
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.ItemCraftedEvent event) ->
                WildyAdvancements.onCrafted(event.getEntity(), event.getCrafting()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.ItemSmeltedEvent event) ->
                WildyAdvancements.onSmelted(event.getEntity(), event.getSmelting()));
        // Last, so a mod that cancels the death keeps the items worn.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForgePlayerEvents::onDeath);
    }

    static WildyPlayerState get(Player player) {
        return player.getCapability(STATE).orElseThrow(() -> new IllegalStateException("No Wildycraft state on " + player));
    }

    private static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(KEY, new Provider());
        }
    }

    private static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getOriginal() instanceof ServerPlayer original) {
            original.reviveCaps();
            try {
                WildyPlayerState.restore(player, original, !event.isWasDeath());
            } finally {
                original.invalidateCaps();
            }
        }
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            get(player).tickServer(player);
        }
    }

    private static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player tracked && event.getEntity() instanceof ServerPlayer observer) {
            WildyNetworking.sendTo(observer, tracked);
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player) {
            get(player).dropOnDeath(player);
        }
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final WildyPlayerState state = new WildyPlayerState();
        private final LazyOptional<WildyPlayerState> optional = LazyOptional.of(() -> state);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return STATE.orEmpty(capability, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return state.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            state.load(tag);
        }
    }
}
