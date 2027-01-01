package io.github.ike2117.wildycraft.prayer.net;

import dev.architectury.networking.NetworkManager;
//? if >=1.21 {
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
*///?}
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.core.BlockPos;
//? if >=1.21 {
import net.minecraft.network.protocol.Packet;
//?}
//? if >=26.1 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Registers the Prayer packets and sends the server-to-client ones. From 1.21 they are vanilla custom payloads;
 * before that Architectury sends them as raw buffers under the same ids.
 */
public final class PrayerNetwork {
    private PrayerNetwork() {
    }

    /** Common registration. Client receivers for the server-to-client packets are added by the client init. */
    public static void register() {
        //? if >=1.21 {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, PrayerActionPayload.TYPE, PrayerActionPayload.CODEC,
                (payload, context) -> receiveAction(context.getPlayer(), payload, context));
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(PrayerSyncPayload.TYPE, PrayerSyncPayload.CODEC);
            NetworkManager.registerS2CPayloadType(PrayerOverheadPayload.TYPE, PrayerOverheadPayload.CODEC);
            NetworkManager.registerS2CPayloadType(PrayerAltarAnimationPayload.TYPE, PrayerAltarAnimationPayload.CODEC);
        }
        //?} else {
        /*NetworkManager.registerReceiver(NetworkManager.Side.C2S, PrayerActionPayload.ID,
                (buf, context) -> receiveAction(context.getPlayer(), PrayerActionPayload.read(buf), context));
        *///?}
    }

    private static void receiveAction(Player player, PrayerActionPayload payload, NetworkManager.PacketContext context) {
        if (player instanceof ServerPlayer serverPlayer) {
            context.queue(() -> PrayerService.handleAction(serverPlayer, payload));
        } else {
            WildycraftMod.LOGGER.warn("Prayer action from a non-server player {}", player);
        }
    }

    /** Shows a gesture to everybody who sees the player. {@code offered} is air for praying. */
    public static void animate(ServerPlayer player, BlockPos altar, Item offered, boolean saved) {
        byte flags = (byte) ((offered != Items.AIR ? 1 : 0) | (saved ? 2 : 0));
        var payload = new PrayerAltarAnimationPayload(player.getId(), altar, flags, Item.getId(offered));
        // Architectury wraps registered payloads in its own wire format on every loader.
        //? if >=26.1 {
        Packet<?> packet = NetworkManager.toPacket(NetworkManager.Side.S2C, payload, player.registryAccess());
        if (!(packet instanceof ClientboundCustomPayloadPacket clientbound)) {
            WildycraftMod.LOGGER.error("Unexpected altar packet {}", packet);
            return;
        }
        ServerCompat.level(player).getChunkSource().sendToTrackingPlayersAndSelf(player, clientbound);
        //?} elif >=1.21 {
        /*Packet<?> packet = NetworkManager.toPacket(NetworkManager.Side.S2C, payload, player.registryAccess());
        ServerCompat.level(player).getChunkSource().broadcastAndSend(player, packet);
        *///?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PrayerAltarAnimationPayload.write(buf, payload);
        ServerLevel level = ServerCompat.level(player);
        NetworkManager.collectPackets(packet -> level.getChunkSource().broadcastAndSend(player, packet),
                NetworkManager.Side.S2C, PrayerAltarAnimationPayload.ID, buf);
        *///?}
    }

    /** Sends the player their full Prayer state. */
    public static void sync(ServerPlayer player) {
        PrayerSyncPayload payload = PrayerSyncPayload.of(PrayerPlatform.getPrayerData(player));
        //? if >=1.21 {
        NetworkManager.sendToPlayer(player, payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PrayerSyncPayload.write(buf, payload);
        NetworkManager.sendToPlayer(player, PrayerSyncPayload.ID, buf);
        *///?}
    }

    /**
     * Sends a player's overhead icon to everyone in their level (a tiny packet, only sent when the icon changes).
     * Clients that don't track the player ignore it; players who start tracking later get it on start tracking.
     */
    public static void broadcastOverhead(ServerPlayer player, int overhead) {
        PrayerOverheadPayload payload = new PrayerOverheadPayload(player.getId(), overhead);
        //? if >=1.21 {
        NetworkManager.sendToPlayers(ServerCompat.level(player).players(), payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PrayerOverheadPayload.write(buf, payload);
        NetworkManager.sendToPlayers(ServerCompat.level(player).players(), PrayerOverheadPayload.ID, buf);
        *///?}
    }

    /** Tells one watcher which overhead a player shows, for when the watcher starts tracking them. */
    public static void sendOverhead(ServerPlayer watcher, ServerPlayer target, int overhead) {
        PrayerOverheadPayload payload = new PrayerOverheadPayload(target.getId(), overhead);
        //? if >=1.21 {
        NetworkManager.sendToPlayer(watcher, payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        PrayerOverheadPayload.write(buf, payload);
        NetworkManager.sendToPlayer(watcher, PrayerOverheadPayload.ID, buf);
        *///?}
    }
}
