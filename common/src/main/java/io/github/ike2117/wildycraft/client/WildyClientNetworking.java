package io.github.ike2117.wildycraft.client;

import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/** Client handlers of the Runescape inventory packets, called on the game thread. Only loaded on the client. */
public final class WildyClientNetworking {
    private WildyClientNetworking() {
    }

    /** Replaces the four slots of the player the packet is about, if this client knows them. */
    public static void handleSync(RsInventorySyncPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.level.getEntity(payload.entityId()) instanceof Player player) {
            WildyPlayerState.of(player).applySync(payload.stacks());
        }
    }
}
