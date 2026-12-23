package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import dev.architectury.networking.NetworkManager;
//? if <1.21 {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** The local player's synced Prayer state and the requests the client may send about it. */
public final class ClientPrayer {
    private ClientPrayer() {
    }

    /**
     * The local player's Prayer data, or null while the client does not know it: outside a world, and after joining
     * until the first sync. The login packet creates the player and the server can only send the sync after it, so the
     * client may tick and draw in between.
     */
    public static PrayerData data(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            return null;
        }
        PrayerData data = PrayerPlatform.getPrayerData(player);
        return data.synced() ? data : null;
    }

    /**
     * The client replaces its player on every respawn and dimension change. What it knew still holds, so the new
     * player starts with that instead of nothing until the server's resync arrives, which may be a tick or more later.
     * Fabric API already copies attachments here; Forge and NeoForge do not.
     */
    static void onPlayerReplaced(LocalPlayer old, LocalPlayer player) {
        if (old == null || player == null || old == player) {
            return;
        }
        PrayerData known = PrayerPlatform.getPrayerData(old);
        if (!known.synced()) {
            return;
        }
        PrayerData data = PrayerPlatform.getPrayerData(player);
        data.copyFrom(known);
        data.setOverhead(known.overhead());
        data.markSynced();
    }

    /** Whether the prayer book is in the Tome slot (as last synced by the server). */
    public static boolean bookEquipped(Minecraft mc) {
        PrayerData data = data(mc);
        return data != null && data.bookEquipped();
    }

    public static void send(PrayerActionPayload payload) {
        //? if >=1.21 {
        if (NetworkManager.canServerReceive(PrayerActionPayload.TYPE)) {
            NetworkManager.sendToServer(payload);
        }
        //?} else {
        /*if (NetworkManager.canServerReceive(PrayerActionPayload.ID)) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            PrayerActionPayload.write(buf, payload);
            NetworkManager.sendToServer(PrayerActionPayload.ID, buf);
        }
        *///?}
    }
}
