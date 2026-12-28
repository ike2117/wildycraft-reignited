package io.github.ike2117.wildycraft.world.teleport.net;

import dev.architectury.networking.NetworkManager;
//? if >=1.21 {
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
*///?}
//? if >=26.1
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
//? if >=1.21 {
import net.minecraft.network.protocol.Packet;
//?}
//? if >=26.1 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?}
import net.minecraft.server.level.ServerPlayer;

/** Registers the packets of the home teleport and sends those of the server. */
public final class HomeTeleportNetwork {
    private HomeTeleportNetwork() {
    }

    /** Common registration. The client adds its receiver as it starts. */
    public static void register() {
        //? if >=1.21 {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, HomeTeleportRequestPayload.TYPE, HomeTeleportRequestPayload.CODEC,
                (payload, context) -> receive(payload, context));
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(HomeTeleportSyncPayload.TYPE, HomeTeleportSyncPayload.CODEC);
        }
        //?} else {
        /*NetworkManager.registerReceiver(NetworkManager.Side.C2S, HomeTeleportRequestPayload.ID,
                (buf, context) -> receive(HomeTeleportRequestPayload.read(buf), context));
        *///?}
    }

    /** The service checks that whatever is asked for fits the sender's own teleport. */
    private static void receive(HomeTeleportRequestPayload payload, NetworkManager.PacketContext context) {
        if (context.getPlayer() instanceof ServerPlayer player) {
            context.queue(() -> {
                if (payload.ready()) {
                    HomeTeleportService.onReady(player);
                } else {
                    HomeTeleportService.onCancelRequest(player);
                }
            });
        }
    }

    private static HomeTeleportSyncPayload payload(ServerPlayer player, HomeTeleportData data) {
        return data.payload(player.getId());
    }

    /** Tells the player and everybody who sees them. */
    public static void broadcast(ServerPlayer player, HomeTeleportData data) {
        HomeTeleportSyncPayload payload = payload(player, data);
        //? if >=26.1 {
        Packet<?> packet = NetworkManager.toPacket(NetworkManager.Side.S2C, payload, player.registryAccess());
        if (!(packet instanceof ClientboundCustomPayloadPacket clientbound)) {
            WildycraftMod.LOGGER.error("Unexpected home teleport packet {}", packet);
            return;
        }
        ServerCompat.level(player).getChunkSource().sendToTrackingPlayersAndSelf(player, clientbound);
        //?} elif >=1.21 {
        /*Packet<?> packet = NetworkManager.toPacket(NetworkManager.Side.S2C, payload, player.registryAccess());
        ServerCompat.level(player).getChunkSource().broadcastAndSend(player, packet);
        *///?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        HomeTeleportSyncPayload.write(buf, payload);
        ServerLevel level = ServerCompat.level(player);
        NetworkManager.collectPackets(packet -> level.getChunkSource().broadcastAndSend(player, packet),
                NetworkManager.Side.S2C, HomeTeleportSyncPayload.ID, buf);
        *///?}
    }

    /** Tells one watcher what a player they start to see is doing. */
    public static void send(ServerPlayer watcher, ServerPlayer target, HomeTeleportData data) {
        HomeTeleportSyncPayload payload = payload(target, data);
        //? if >=1.21 {
        NetworkManager.sendToPlayer(watcher, payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        HomeTeleportSyncPayload.write(buf, payload);
        NetworkManager.sendToPlayer(watcher, HomeTeleportSyncPayload.ID, buf);
        *///?}
    }
}
