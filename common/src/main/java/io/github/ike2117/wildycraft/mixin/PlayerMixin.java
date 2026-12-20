package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Strength-type prayers' grounded critical hits. Neither loader has an event that can turn a non-crit into a crit
 * before vanilla applies the multiplier, so this hooks the vanilla check directly.
 *
 * <p>Invariant (26.1.2): {@code Player#canCriticalAttack(Entity)} is private and only called from
 * {@code Player#attack(Entity)}, as {@code fullStrengthAttack && canCriticalAttack(entity)}, right before the crit
 * multiplier (and, on NeoForge, {@code CriticalHitEvent} with {@code isVanillaCritical}). Returning true therefore runs
 * the normal vanilla crit path once: 1.5x damage, particles, sound.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "canCriticalAttack", at = @At("RETURN"), cancellable = true)
    private void wildycraft$prayerCrit(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (Object) this instanceof ServerPlayer player && PrayerCombat.rollGroundedCrit(player, target)) {
            cir.setReturnValue(true);
        }
    }

    /** With Apothic Attributes, scopes the prayer's crit chance to this one swing (see PrayerCombat). */
    @Inject(method = "attack", at = @At("HEAD"))
    private void wildycraft$beginSwing(Entity target, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            PrayerCombat.beginApothicSwing(player, target);
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void wildycraft$endSwing(Entity target, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) {
            PrayerCombat.endApothicSwing(player, PrayerService.data(player));
        }
    }
}
