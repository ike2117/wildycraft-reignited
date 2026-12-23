package io.github.ike2117.wildycraft.equipment.net;

import dev.architectury.networking.NetworkManager;
//? if >=1.21 {
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
*///?}
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import net.minecraft.network.protocol.Packet;
//? if >=26.1 {
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
//?}
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Registers the scythe's packets and sends swing and private hit updates. */
public final class ScytheNetwork {
    private ScytheNetwork() {
    }

    /** Common registration. The client receiver is added by the client init. */
    public static void register() {
        //? if >=1.21 {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ScytheMissPayload.TYPE, ScytheMissPayload.CODEC,
                (payload, context) -> receiveMiss(context.getPlayer(), context));
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(ScytheDropsPayload.TYPE, ScytheDropsPayload.CODEC);
            NetworkManager.registerS2CPayloadType(ScytheSwingPayload.TYPE, ScytheSwingPayload.CODEC);
        }
        //?} else {
        /*NetworkManager.registerReceiver(NetworkManager.Side.C2S, ScytheMissPayload.ID,
                (buf, context) -> receiveMiss(context.getPlayer(), context));
        *///?}
    }

    private static void receiveMiss(Player player, NetworkManager.PacketContext context) {
        if (player instanceof ServerPlayer serverPlayer) {
            context.queue(() -> ScytheCombat.miss(serverPlayer));
        } else {
            WildycraftMod.LOGGER.warn("Scythe miss from a non-server player {}", player);
        }
    }

    /** Only the attacker sees the count, once per body, even when attacking a dragon part. */
    public static void sendDrops(ServerPlayer player, LivingEntity body, int count) {
        if (count <= 0 || count > ScytheCombat.MAX_HITS || !isConnected(player) || player.level() != body.level()) {
            return;
        }
        var payload = new ScytheDropsPayload(body.getId(), body.getX(), body.getY(), body.getZ(),
                body.getBbWidth(), body.getBbHeight(), (byte) count);
        //? if >=1.21 {
        NetworkManager.sendToPlayer(player, payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ScytheDropsPayload.write(buf, payload);
        NetworkManager.sendToPlayer(player, ScytheDropsPayload.ID, buf);
        *///?}
    }

    /** Other mods' fake players can attack without having a client. */
    private static boolean isConnected(ServerPlayer player) {
        return player.connection != null;
    }

    /**
     * Shows an attack to the attacker and everyone tracking them: with no hits, that the swing began; with hits, that
     * the blade has connected and how many of them landed.
     */
    public static void broadcastSwing(ServerPlayer player, int hitCount, int impactTicks) {
        broadcast(player, hitCount, impactTicks, isConnected(player));
    }

    /** Shows a swing at the air or a block to everyone tracking the player, who has already seen it. */
    public static void broadcastMiss(ServerPlayer player) {
        broadcast(player, 0, ScytheCombat.impactTicks(player), false);
    }

    /** Tells only the attacker that their swing began. */
    public static void confirmSwing(ServerPlayer player, int impactTicks) {
        if (!isConnected(player)) {
            return;
        }
        var payload = payload(player, 0, impactTicks);
        //? if >=1.21 {
        NetworkManager.sendToPlayer(player, payload);
        //?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ScytheSwingPayload.write(buf, payload);
        NetworkManager.sendToPlayer(player, ScytheSwingPayload.ID, buf);
        *///?}
    }

    private static ScytheSwingPayload payload(ServerPlayer player, int hitCount, int impactTicks) {
        return new ScytheSwingPayload(player.getId(), player.getYRot(), player.getXRot(), (byte) hitCount,
                (byte) impactTicks);
    }

    private static void broadcast(ServerPlayer player, int hitCount, int impactTicks, boolean self) {
        var payload = payload(player, hitCount, impactTicks);
        // Architectury wraps registered payloads in its own wire format on every loader.
        //? if >=26.1 {
        Packet<?> packet = NetworkManager.toPacket(NetworkManager.Side.S2C, payload, player.registryAccess());
        if (!(packet instanceof ClientboundCustomPayloadPacket clientbound)) {
            WildycraftMod.LOGGER.error("Unexpected scythe swing packet {}", packet);
            return;
        }
        ServerChunkCache chunks = ServerCompat.level(player).getChunkSource();
        if (self) {
            chunks.sendToTrackingPlayersAndSelf(player, clientbound);
        } else {
            chunks.sendToTrackingPlayers(player, clientbound);
        }
        //?} elif >=1.21 {
        /*Packet<?> packet = NetworkManager.toPacket(NetworkManager.Side.S2C, payload, player.registryAccess());
        send(ServerCompat.level(player).getChunkSource(), player, packet, self);
        *///?} else {
        /*FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ScytheSwingPayload.write(buf, payload);
        ServerChunkCache chunks = ServerCompat.level(player).getChunkSource();
        NetworkManager.collectPackets(packet -> send(chunks, player, packet, self),
                NetworkManager.Side.S2C, ScytheSwingPayload.ID, buf);
        *///?}
    }
    //? if <26.1 {

    /*private static void send(ServerChunkCache chunks, ServerPlayer player, Packet<?> packet, boolean self) {
        if (self) {
            chunks.broadcastAndSend(player, packet);
        } else {
            chunks.broadcast(player, packet);
        }
    }
    *///?}
}
