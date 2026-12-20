package io.github.ike2117.wildycraft.prayer.net;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Registers the Prayer packets and sends the server-to-client ones. */
public final class PrayerNetwork {
    private PrayerNetwork() {
    }

    /** Common registration. Client receivers for the server-to-client packets are added by the client init. */
    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, PrayerActionPayload.TYPE, PrayerActionPayload.CODEC,
                (payload, context) -> {
                    Player player = context.getPlayer();
                    if (player instanceof ServerPlayer serverPlayer) {
                        context.queue(() -> PrayerService.handleAction(serverPlayer, payload));
                    } else {
                        WildycraftMod.LOGGER.warn("Prayer action from a non-server player {}", player);
                    }
                });
        if (Platform.getEnvironment() == Env.SERVER) {
            NetworkManager.registerS2CPayloadType(PrayerSyncPayload.TYPE, PrayerSyncPayload.CODEC);
            NetworkManager.registerS2CPayloadType(PrayerOverheadPayload.TYPE, PrayerOverheadPayload.CODEC);
        }
    }

    /** Sends the player their full Prayer state. */
    public static void sync(ServerPlayer player) {
        NetworkManager.sendToPlayer(player, PrayerSyncPayload.of(PrayerPlatform.getPrayerData(player)));
    }

    /**
     * Sends a player's overhead icon to everyone in their level (a tiny packet, only sent when the icon changes).
     * Clients that don't track the player ignore it; players who start tracking later get it from START_TRACKING.
     */
    public static void broadcastOverhead(ServerPlayer player, int overhead) {
        ServerLevel level = player.level();
        NetworkManager.sendToPlayers(level.players(), new PrayerOverheadPayload(player.getId(), overhead));
    }

    /** Tells one watcher which overhead a player shows, for when the watcher starts tracking them. */
    public static void sendOverhead(ServerPlayer watcher, ServerPlayer target, int overhead) {
        NetworkManager.sendToPlayer(watcher, new PrayerOverheadPayload(target.getId(), overhead));
    }
}
