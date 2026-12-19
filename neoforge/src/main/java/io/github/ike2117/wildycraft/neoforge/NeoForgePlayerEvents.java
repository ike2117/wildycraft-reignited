package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import io.github.ike2117.wildycraft.client.WildyClientNetworking;
import io.github.ike2117.wildycraft.network.OpenRsInventoryPayload;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.network.WildyNetworking;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
*///?}

/**
 * Keeps each player's {@link WildyPlayerState} in an attachment saved with the player ({@code wildycraft:extended_player}),
 * ticks it, copies it to the new player entity after respawning, drops it on death, and carries the Runescape inventory
 * packets.
 */
final class NeoForgePlayerEvents {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, WildycraftMod.MOD_ID);
    static final Supplier<AttachmentType<WildyPlayerState>> STATE = ATTACHMENT_TYPES.register("extended_player",
            () -> AttachmentType.builder(WildyPlayerState::new).serialize(new Serializer()).build());

    private NeoForgePlayerEvents() {
    }

    static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
        modEventBus.addListener(NeoForgePlayerEvents::onRegisterPayloads);
        NeoForge.EVENT_BUS.addListener(NeoForgePlayerEvents::onClone);
        NeoForge.EVENT_BUS.addListener(NeoForgePlayerEvents::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(NeoForgePlayerEvents::onStartTracking);
        // CraftingHandler: the crafting and smelting advancements.
        NeoForge.EVENT_BUS.addListener((PlayerEvent.ItemCraftedEvent event) ->
                WildyAdvancements.onCrafted(event.getEntity(), event.getCrafting()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.ItemSmeltedEvent event) ->
                WildyAdvancements.onSmelted(event.getEntity(), event.getSmelting()));
        // Last, so a mod that cancels the death keeps the items worn.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NeoForgePlayerEvents::onDeath);
    }

    static WildyPlayerState get(Player player) {
        return player.getData(STATE);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                // Only run on the client, so the client class is never loaded on a dedicated server.
                .playToClient(RsInventorySyncPayload.TYPE, RsInventorySyncPayload.STREAM_CODEC,
                        (payload, context) -> WildyClientNetworking.handleSync(payload))
                .playToServer(OpenRsInventoryPayload.TYPE, OpenRsInventoryPayload.STREAM_CODEC, (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        WildyNetworking.handleOpen(player);
                    }
                });
    }

    static void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload) {
        PacketDistributor.sendToPlayer(target, payload);
    }

    static void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }

    private static void onClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getOriginal() instanceof ServerPlayer original) {
            WildyPlayerState.restore(player, original, !event.isWasDeath());
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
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

    //? if >=26.1 {
    private static final class Serializer implements IAttachmentSerializer<WildyPlayerState> {
        @Override
        public WildyPlayerState read(IAttachmentHolder holder, ValueInput input) {
            WildyPlayerState state = new WildyPlayerState();
            state.load(input);
            return state;
        }

        @Override
        public boolean write(WildyPlayerState state, ValueOutput output) {
            state.save(output);
            return true;
        }
    }
    //?} else {
    /*private static final class Serializer implements IAttachmentSerializer<CompoundTag, WildyPlayerState> {
        @Override
        public WildyPlayerState read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider provider) {
            WildyPlayerState state = new WildyPlayerState();
            state.load(tag, provider);
            return state;
        }

        @Override
        public CompoundTag write(WildyPlayerState state, HolderLookup.Provider provider) {
            return state.save(provider);
        }
    }
    *///?}
}
