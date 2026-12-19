package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.client.WildyClientNetworking;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.20.5 {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
*///?}

/** Receives a player's Runescape inventory on the game thread. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    //? if >=1.20.5 {
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void wildycraft$handlePayload(CustomPacketPayload payload, CallbackInfo ci) {
        if (payload instanceof RsInventorySyncPayload sync) {
            WildyClientNetworking.handleSync(sync);
            ci.cancel();
        }
    }
    //?} else {
    /*// Vanilla first runs this on the network thread and schedules it again on the game thread.
    @Inject(method = "handleCustomPayload", at = @At("HEAD"), cancellable = true)
    private void wildycraft$handlePayload(ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (!RsInventorySyncPayload.ID.equals(packet.getIdentifier()) || !Minecraft.getInstance().isSameThread()) {
            return;
        }
        FriendlyByteBuf data = packet.getData();
        try {
            WildyClientNetworking.handleSync(RsInventorySyncPayload.read(data));
        } finally {
            data.release();
        }
        ci.cancel();
    }
    *///?}
}
