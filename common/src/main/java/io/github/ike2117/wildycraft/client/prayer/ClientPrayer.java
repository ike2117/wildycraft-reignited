package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.prayer.PrayerData;
import io.github.ike2117.wildycraft.prayer.net.PrayerActionPayload;
import io.github.ike2117.wildycraft.prayer.platform.PrayerPlatform;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** The local player's synced Prayer state and the requests the client may send about it. */
public final class ClientPrayer {
    private ClientPrayer() {
    }

    /** The local player's Prayer data, or null outside a world. */
    public static PrayerData data(Minecraft mc) {
        LocalPlayer player = mc.player;
        return player == null ? null : PrayerPlatform.getPrayerData(player);
    }

    /** Whether the prayer book is in the Tome slot (as last synced by the server). */
    public static boolean bookEquipped(Minecraft mc) {
        PrayerData data = data(mc);
        return data != null && data.bookEquipped();
    }

    public static void send(PrayerActionPayload payload) {
        if (NetworkManager.canServerReceive(PrayerActionPayload.TYPE)) {
            NetworkManager.sendToServer(payload);
        }
    }
}
