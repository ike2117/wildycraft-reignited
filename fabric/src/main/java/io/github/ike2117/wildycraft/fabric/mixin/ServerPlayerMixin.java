package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.player.WildyPlayerState;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ticks each player's {@link WildyPlayerState}, which also sends the Runescape inventory when it changed, and copies it
 * to the new player entity after respawning or leaving the End.
 */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void wildycraft$tickState(CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        WildyPlayerState.of(self).tickServer(self);
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void wildycraft$restoreState(ServerPlayer oldPlayer, boolean alive, CallbackInfo ci) {
        WildyPlayerState.restore((ServerPlayer) (Object) this, oldPlayer, alive);
    }
}
