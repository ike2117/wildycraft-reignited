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
//? if >=26.1 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}
//? if <1.21 {
/*import net.minecraft.world.damagesource.DamageSource;
*///?}

/**
 * Strength-type prayers' grounded critical hits. No loader has an event that can turn a non-crit into a crit before
 * vanilla applies the multiplier, so this hooks the vanilla check directly.
 *
 * <p>Invariant (26.1.2): {@code Player#canCriticalAttack(Entity)} is private and only called from
 * {@code Player#attack(Entity)}, as {@code fullStrengthAttack && canCriticalAttack(entity)}, right before the crit
 * multiplier (and, on NeoForge, {@code CriticalHitEvent} with {@code isVanillaCritical}). Returning true therefore runs
 * the normal vanilla crit path once: 1.5x damage, particles, sound.
 *
 * <p>Invariant (1.20.1, 1.21.1): the crit flag is the third boolean local of {@code Player#attack(Entity)}, assigned
 * from the airborne check (twice on 1.20.1, then once more from Forge's or NeoForge's crit event) before the multiplier.
 * Only the first false store this swing may roll, so extra stores never add a second chance.
 *
 * <p>Invariant (1.20.1): {@code Player#actuallyHurt} overrides the living entity version without calling it and is
 * where a player's health drops, so its RETURN is the post-damage hook that 1.21.1 gets from loader events.
 */
@Mixin(Player.class)
abstract class PlayerMixin {
    //? if >=26.1 {
    @Inject(method = "canCriticalAttack", at = @At("RETURN"), cancellable = true)
    private void wildycraft$prayerCrit(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && (Object) this instanceof ServerPlayer player && PrayerCombat.rollGroundedCrit(player, target)) {
            cir.setReturnValue(true);
        }
    }
    //?} else {
    /*@Unique
    private boolean wildycraft$critRollPending;

    @ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 2)
    private boolean wildycraft$prayerCrit(boolean crit, Entity target) {
        if (crit || !wildycraft$critRollPending) {
            return crit;
        }
        wildycraft$critRollPending = false;
        return (Object) this instanceof ServerPlayer player && PrayerCombat.rollGroundedCrit(player, target);
    }
    *///?}

    /** With Apothic Attributes, scopes the prayer's crit chance to this one swing (see PrayerCombat). */
    @Inject(method = "attack", at = @At("HEAD"))
    private void wildycraft$beginSwing(Entity target, CallbackInfo ci) {
        //? if <26.1 {
        /*// Vanilla only crits a fully charged swing; read the charge before attack resets it.
        wildycraft$critRollPending = ((Player) (Object) this).getAttackStrengthScale(0.5F) > 0.9F;
        *///?}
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
    //? if <1.21 {

    /*@Unique
    private float wildycraft$healthBeforeHurt;

    @Inject(method = "actuallyHurt", at = @At("HEAD"))
    private void wildycraft$beforeHurt(DamageSource source, float amount, CallbackInfo ci) {
        wildycraft$healthBeforeHurt = ((Player) (Object) this).getHealth();
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void wildycraft$afterHurt(DamageSource source, float amount, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        float dealt = wildycraft$healthBeforeHurt - self.getHealth();
        if (dealt > 0.0F) {
            PrayerCombat.onDamagePost(self, source, dealt);
        }
    }
    *///?}
}
