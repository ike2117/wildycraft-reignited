package io.github.ike2117.wildycraft.fabric;

import io.github.ike2117.wildycraft.network.OpenRsInventoryPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
//? if >=1.20.5 {
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
*///?}

/** The client's side of {@link FabricNetworking}. Only loaded on the client. */
public final class FabricClientNetworking {
    private FabricClientNetworking() {
    }

    public static void sendOpenRsInventory() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return;
        }
        //? if >=1.20.5 {
        connection.send(new ServerboundCustomPayloadPacket(OpenRsInventoryPayload.INSTANCE));
        //?} else {
        /*connection.send(new ServerboundCustomPayloadPacket(OpenRsInventoryPayload.ID, new FriendlyByteBuf(Unpooled.buffer())));
        *///?}
    }
}
