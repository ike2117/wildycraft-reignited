package io.github.ike2117.wildycraft.forge;

import io.github.ike2117.wildycraft.client.WildyClientNetworking;
import io.github.ike2117.wildycraft.network.OpenRsInventoryPayload;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.network.WildyNetworking;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The Runescape inventory packets, each on its own channel named after the payload. */
final class ForgeNetworking {
    private static final String VERSION = "1";
    private static final SimpleChannel SYNC = channel(RsInventorySyncPayload.ID);
    private static final SimpleChannel OPEN = channel(OpenRsInventoryPayload.ID);

    private ForgeNetworking() {
    }

    static void register() {
        SYNC.messageBuilder(RsInventorySyncPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RsInventorySyncPayload::write)
                .decoder(RsInventorySyncPayload::read)
                // Only run on the client, so the client class is never loaded on a dedicated server.
                .consumerMainThread((payload, context) -> WildyClientNetworking.handleSync(payload))
                .add();
        OPEN.messageBuilder(OpenRsInventoryPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((payload, buf) -> {
                })
                .decoder(buf -> OpenRsInventoryPayload.INSTANCE)
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player != null) {
                        WildyNetworking.handleOpen(player);
                    }
                })
                .add();
    }

    static void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload) {
        SYNC.send(PacketDistributor.PLAYER.with(() -> target), payload);
    }

    static void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload) {
        SYNC.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), payload);
    }

    static void sendOpenRsInventory() {
        OPEN.sendToServer(OpenRsInventoryPayload.INSTANCE);
    }

    private static SimpleChannel channel(ResourceLocation name) {
        return NetworkRegistry.newSimpleChannel(name, () -> VERSION, VERSION::equals, VERSION::equals);
    }
}
