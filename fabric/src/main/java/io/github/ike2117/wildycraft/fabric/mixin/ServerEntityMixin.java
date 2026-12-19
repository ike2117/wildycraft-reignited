package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.network.WildyNetworking;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sends a player's Runescape inventory to each player who starts tracking them, after the player's spawn packets. */
@Mixin(ServerEntity.class)
abstract class ServerEntityMixin {
    @Shadow
    @Final
    private Entity entity;

    @Inject(method = "addPairing", at = @At("TAIL"))
    private void wildycraft$sendTrackedState(ServerPlayer observer, CallbackInfo ci) {
        if (entity instanceof Player tracked) {
            WildyNetworking.sendTo(observer, tracked);
        }
    }
}
