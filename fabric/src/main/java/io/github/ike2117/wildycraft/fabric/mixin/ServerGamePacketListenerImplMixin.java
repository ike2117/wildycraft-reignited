package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.network.OpenRsInventoryPayload;
import io.github.ike2117.wildycraft.network.WildyNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.20.5 {
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
//?} else {
/*import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
*///?}

/**
 * Receives the request to open the Runescape inventory. Vanilla ignores custom payloads here, on the network thread, so
 * the request is passed to the server thread.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void wildycraft$handlePayload(ServerboundCustomPayloadPacket packet, CallbackInfo ci) {
        //? if >=1.20.5 {
        boolean open = packet.payload() instanceof OpenRsInventoryPayload;
        //?} else {
        /*boolean open = OpenRsInventoryPayload.ID.equals(packet.getIdentifier());
        *///?}
        if (open) {
            ServerPlayer player = this.player;
            WildyNetworking.enqueueOpen(player);
            ci.cancel();
        }
    }
}
