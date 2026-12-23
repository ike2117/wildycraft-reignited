package io.github.ike2117.wildycraft.client.equipment;

import dev.architectury.networking.NetworkManager;
import io.github.ike2117.wildycraft.equipment.net.ScytheDropsPayload;
import io.github.ike2117.wildycraft.equipment.net.ScytheMissPayload;
import io.github.ike2117.wildycraft.equipment.net.ScytheSwingPayload;
import io.github.ike2117.wildycraft.mixin.client.MultiPlayerGameModeAccessor;
//? if <1.21 {
/*import io.netty.buffer.Unpooled;
*///?}
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
//? if <1.21 {
/*import net.minecraft.network.FriendlyByteBuf;
*///?}

/** Client receivers for the equipment packets, and the one packet the client sends. */
public final class EquipmentClientNetwork {
    private EquipmentClientNetwork() {
    }

    /** Registers the receivers; {@code onSwing} runs on the client thread for every scythe swing the server reports. */
    public static void register(Consumer<ScytheSwingPayload> onSwing) {
        //? if >=1.21 {
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ScytheDropsPayload.TYPE, ScytheDropsPayload.CODEC,
                (payload, context) -> context.queue(() -> ScytheDrops.INSTANCE.show(payload)));
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ScytheSwingPayload.TYPE, ScytheSwingPayload.CODEC,
                (payload, context) -> context.queue(() -> onSwing.accept(payload)));
        //?} else {
        /*// Decode on the network thread: the buffer is released once the receiver returns.
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ScytheDropsPayload.ID, (buf, context) -> {
            ScytheDropsPayload payload = ScytheDropsPayload.read(buf);
            context.queue(() -> ScytheDrops.INSTANCE.show(payload));
        });
        NetworkManager.registerReceiver(NetworkManager.Side.S2C, ScytheSwingPayload.ID, (buf, context) -> {
            ScytheSwingPayload payload = ScytheSwingPayload.read(buf);
            context.queue(() -> onSwing.accept(payload));
        });
        *///?}
    }

    /** Asks the server to show the local player's swing at the air or a block to everyone else. */
    static void sendMiss() {
        MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
        if (gameMode == null) {
            return;
        }
        // The scythe may have come out in this very tick, and the server ignores a miss with anything else in hand.
        ((MultiPlayerGameModeAccessor) gameMode).wildycraft$ensureHasSentCarriedItem();
        //? if >=1.21 {
        if (NetworkManager.canServerReceive(ScytheMissPayload.TYPE)) {
            NetworkManager.sendToServer(ScytheMissPayload.INSTANCE);
        }
        //?} else {
        /*if (NetworkManager.canServerReceive(ScytheMissPayload.ID)) {
            NetworkManager.sendToServer(ScytheMissPayload.ID, new FriendlyByteBuf(Unpooled.buffer()));
        }
        *///?}
    }
}
