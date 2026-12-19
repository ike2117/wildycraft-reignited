package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.network.OpenRsInventoryPayload;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.20.5 {
import java.util.List;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
*///?}

/**
 * The Runescape inventory packets on Fabric without Fabric API, carried as vanilla custom payloads: a mixin adds the two
 * payload types to vanilla's payload codecs (from 1.20.5), and mixins on the packet listeners hand them to the shared
 * handlers.
 */
public final class FabricNetworking {
    private FabricNetworking() {
    }

    //? if >=1.20.5 {
    /** Added to every custom payload codec; vanilla only sends each one in the direction it belongs to. */
    public static final List<CustomPacketPayload.TypeAndCodec<?, ?>> PAYLOAD_TYPES = List.of(
            new CustomPacketPayload.TypeAndCodec<>(RsInventorySyncPayload.TYPE, RsInventorySyncPayload.STREAM_CODEC),
            new CustomPacketPayload.TypeAndCodec<>(OpenRsInventoryPayload.TYPE, OpenRsInventoryPayload.STREAM_CODEC));

    public static ClientboundCustomPayloadPacket packet(RsInventorySyncPayload payload) {
        return new ClientboundCustomPayloadPacket(payload);
    }
    //?} else {
    /*public static ClientboundCustomPayloadPacket packet(RsInventorySyncPayload payload) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        payload.write(buf);
        return new ClientboundCustomPayloadPacket(RsInventorySyncPayload.ID, buf);
    }
    *///?}

    public static void sendToPlayer(ServerPlayer target, RsInventorySyncPayload payload) {
        target.connection.send(packet(payload));
    }

    public static void sendToTrackingAndSelf(ServerPlayer player, RsInventorySyncPayload payload) {
        //? if >=26.1 {
        player.level().getChunkSource().sendToTrackingPlayersAndSelf(player, packet(payload));
        //?} else {
        /*player.serverLevel().getChunkSource().broadcastAndSend(player, packet(payload));
        *///?}
    }
}
