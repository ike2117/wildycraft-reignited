package io.github.ike2117.wildycraft.client.teleport;

import dev.architectury.networking.NetworkManager;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportRequestPayload;
import io.github.ike2117.wildycraft.world.teleport.net.HomeTeleportSyncPayload;
//? if <1.21 {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
*///?}

/** Client receiver for the home teleports of all players in sight, and what this player's own game tells the server. */
final class HomeTeleportClientNetwork {
    private HomeTeleportClientNetwork() {
    }

    static void register() {
        //? if >=1.21 {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, HomeTeleportSyncPayload.TYPE, HomeTeleportSyncPayload.CODEC,
                (payload, context) -> context.queue(() -> HomeTeleportClient.INSTANCE.receive(payload)));
        //?} else {
        /*// Decode on the network thread: the buffer is released once the receiver returns.
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, HomeTeleportSyncPayload.ID, (buf, context) -> {
            HomeTeleportSyncPayload payload = HomeTeleportSyncPayload.read(buf);
            context.queue(() -> HomeTeleportClient.INSTANCE.receive(payload));
        });
        *///?}
    }

    /** True once this game shows the new place, false to break off. */
    static void send(boolean ready) {
        HomeTeleportRequestPayload payload = new HomeTeleportRequestPayload(ready);
        //? if >=1.21 {
        if (NetworkManager.canServerReceive(HomeTeleportRequestPayload.TYPE)) {
            NetworkManager.sendToServer(payload);
        }
        //?} else {
        /*if (NetworkManager.canServerReceive(HomeTeleportRequestPayload.ID)) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            HomeTeleportRequestPayload.write(buf, payload);
            NetworkManager.sendToServer(HomeTeleportRequestPayload.ID, buf);
        }
        *///?}
    }
}
