package io.github.ike2117.wildycraft.client.prayer;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.networking.NetworkManager;
import io.github.ike2117.wildycraft.prayer.net.PrayerAltarAnimationPayload;
import io.github.ike2117.wildycraft.prayer.net.PrayerOverheadPayload;
import io.github.ike2117.wildycraft.prayer.net.PrayerSyncPayload;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Client receivers for the Prayer packets on the client thread, and what keeps the synced data between them. */
public final class PrayerClientNetwork {
    private PrayerClientNetwork() {
    }

    public static void register() {
        ClientPlayerEvent.CLIENT_PLAYER_RESPAWN.register(ClientPrayer::onPlayerReplaced);
        //? if >=1.21 {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PrayerAltarAnimationPayload.TYPE, PrayerAltarAnimationPayload.CODEC,
                (payload, context) -> context.queue(() -> AltarAnimations.INSTANCE.start(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PrayerSyncPayload.TYPE, PrayerSyncPayload.CODEC,
                (payload, context) -> context.queue(() -> applySync(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PrayerOverheadPayload.TYPE, PrayerOverheadPayload.CODEC,
                (payload, context) -> context.queue(() -> applyOverhead(payload)));
        //?} else {
        /*// Decode on the network thread: the buffer is released once the receiver returns.
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PrayerAltarAnimationPayload.ID, (buf, context) -> {
            PrayerAltarAnimationPayload payload = PrayerAltarAnimationPayload.read(buf);
            context.queue(() -> AltarAnimations.INSTANCE.start(payload));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PrayerSyncPayload.ID, (buf, context) -> {
            PrayerSyncPayload payload = PrayerSyncPayload.read(buf);
            context.queue(() -> applySync(payload));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, PrayerOverheadPayload.ID, (buf, context) -> {
            PrayerOverheadPayload payload = PrayerOverheadPayload.read(buf);
            context.queue(() -> applyOverhead(payload));
        });
        *///?}
    }

    private static void applySync(PrayerSyncPayload payload) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            payload.applyTo(PrayerPlatform.getPrayerData(player));
        }
    }

    private static void applyOverhead(PrayerOverheadPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity entity = level.getEntity(payload.entityId());
        if (entity instanceof Player player) {
            PrayerPlatform.getPrayerData(player).setOverhead(Math.max(0, Math.min(OverheadRenderer.ICONS, payload.overhead())));
        }
    }
}
