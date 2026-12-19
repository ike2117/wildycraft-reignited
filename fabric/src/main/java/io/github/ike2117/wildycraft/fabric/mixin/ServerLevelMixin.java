package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.world.GielinorSleepHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    //? if >=26.1 {
    // Wake before vanilla can move the shared clock to its morning marker.
    @Inject(method = "tick", at = @At("HEAD"))
    private void wildycraft$checkSleep(java.util.function.BooleanSupplier hasTime, CallbackInfo ci) {
        var level = (ServerLevel) (Object) this;
        if (GielinorSleepHandler.skipDisabled(level)) {
            for (var player : level.players()) {
                if (player.isSleepingLongEnough()) player.stopSleepInBed(false, false);
            }
        }
    }
    //?} else {
    /*@Inject(method = "setDayTime", at = @At("HEAD"))
    private void wildycraft$finishSleep(long time, CallbackInfo ci) {
        var level = (ServerLevel) (Object) this;
        if (level.players().stream().anyMatch(player -> player.isSleepingLongEnough())) {
            GielinorSleepHandler.finishSleep(level);
        }
    }
    *///?}
}
