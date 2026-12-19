package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.world.GielinorSleepHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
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
    //? if >=26.1 {
    @Inject(method = "setRespawnPosition", at = @At("HEAD"), cancellable = true)
    private void wildycraft$setSpawn(ServerPlayer.RespawnConfig config, boolean notify, CallbackInfo ci) {
        if (config != null && GielinorSleepHandler.blocked(config.respawnData().dimension())) ci.cancel();
    }

    @Inject(method = "getRespawnConfig", at = @At("RETURN"), cancellable = true)
    private void wildycraft$respawn(CallbackInfoReturnable<ServerPlayer.RespawnConfig> cir) {
        var config = cir.getReturnValue();
        if (config != null && GielinorSleepHandler.blocked(config.respawnData().dimension())) cir.setReturnValue(null);
    }
    //?} else {
    /*@Inject(method = "setRespawnPosition", at = @At("HEAD"), cancellable = true)
    private void wildycraft$setSpawn(ResourceKey<Level> dimension, BlockPos pos, float angle, boolean forced,
                                     boolean notify, CallbackInfo ci) {
        if (pos != null && GielinorSleepHandler.blocked(dimension)) ci.cancel();
    }

    @Inject(method = "getRespawnPosition", at = @At("HEAD"), cancellable = true)
    private void wildycraft$respawn(CallbackInfoReturnable<BlockPos> cir) {
        if (GielinorSleepHandler.blocked(((ServerPlayer) (Object) this).getRespawnDimension())) cir.setReturnValue(null);
    }
    *///?}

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
