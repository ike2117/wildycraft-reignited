package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.ScytheCombat;
import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.ScytheSwing;
import io.github.ike2117.wildycraft.equipment.ScytheSwinger;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if <26.1 {
/*import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26.1 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}
//? if <1.21 {
/*import net.minecraft.world.damagesource.DamageSource;
*///?}

/**
 * Strength-type prayers' grounded critical hits and the scythe's extra hits. No loader has an event that can turn a
 * non-crit into a crit before vanilla applies the multiplier, so this hooks the vanilla check directly.
 *
 * <p>Invariant (26.1.2): {@code Player#canCriticalAttack(Entity)} is private and only called from
 * {@code Player#attack(Entity)}, as {@code fullStrengthAttack && canCriticalAttack(entity)}, right before the crit
 * multiplier (and, on NeoForge, {@code CriticalHitEvent} with {@code isVanillaCritical}). Returning true therefore runs
 * the normal vanilla crit path once: 1.5x damage, particles, sound.
 *
 * <p>Invariant (1.20.1, 1.21.1): the crit flag is the third boolean local of {@code Player#attack(Entity)}, assigned
 * from the airborne check (twice on 1.20.1, then once more from Forge's or NeoForge's crit event) before the multiplier.
 * Only the first false store this swing may roll, so extra stores never add a second chance. A scythe's hit lands after
 * the click, and its crit was judged then: it replaces what vanilla makes of the stance now, but not the loader event.
 *
 * <p>Invariant (1.20.1): {@code Player#actuallyHurt} overrides the living entity version without calling it and is
 * where a player's health drops, so its RETURN is the post-damage hook that 1.21.1 gets from loader events.
 *
 * <p>Invariant (all versions): {@code Player#attack(Entity)} calls {@code setLastHurtMob} on itself exactly when the
 * target's hurt method accepted the hit, after its damage and knockback; blocked, refused and event-canceled attacks
 * never get there. No event reports that. RETURN covers every way out of the method, and by then the durability,
 * enchantment effects and statistics of the first hit are done.
 *
 * <p>Invariant (all versions): canceling {@code Player#attack(Entity)} at its head has no effect of its own: the attack
 * packet's checks are done, and the loader's attack event, the damage, the durability and the charge reset all come
 * after it. The server holds a scythe's attack back that way and calls it again when the blade connects. On the client
 * the first check of the target follows Forge's and NeoForge's attack event; stopping there keeps the event, but not
 * the crit particles and knockback that vanilla predicts for a hit on another player.
 *
 * <p>Invariant (1.20.1): the vanilla sweep flag is the fourth boolean local of {@code Player#attack(Entity)}, after
 * full charge, sprint knockback and crit. It is only set for sword items (Forge: items that can sweep).
 */
@Mixin(Player.class)
abstract class PlayerMixin implements ScytheSwinger {
    @Unique
    private ScytheSwing wildycraft$scytheSwing;
    @Unique
    private long wildycraft$lastSwing;

    @Override
    public ScytheSwing wildycraft$getSwing() {
        return wildycraft$scytheSwing;
    }

    @Override
    public void wildycraft$setSwing(ScytheSwing swing) {
        wildycraft$scytheSwing = swing;
    }

    @Override
    public long wildycraft$getLastSwing() {
        return wildycraft$lastSwing;
    }

    @Override
    public void wildycraft$setLastSwing(long gameTime) {
        wildycraft$lastSwing = gameTime;
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void wildycraft$holdScytheAttackBack(Entity target, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player && ScytheCombat.holdBack(player, target)) {
            ci.cancel();
        }
    }

    //? if >=26.1 {
    @Inject(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;cannotAttack(Lnet/minecraft/world/entity/Entity;)Z"), cancellable = true)
    //?} else {
    /*@Inject(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;isAttackable()Z"), cancellable = true)
    *///?}
    private void wildycraft$predictNoScytheHit(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (!(self instanceof ServerPlayer) && !self.isAutoSpinAttack() && ScytheOfViturItem.isScythe(self.getMainHandItem())) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setLastHurtMob(Lnet/minecraft/world/entity/Entity;)V"))
    private void wildycraft$scytheHitLanded(Entity target, CallbackInfo ci) {
        if (wildycraft$scytheSwing != null) {
            wildycraft$scytheSwing.markLanded();
        }
    }

    /** The swing stays in place while its extra hits land, so an attack they set off cannot start another one. */
    @Inject(method = "attack", at = @At("RETURN"))
    private void wildycraft$finishScytheSwing(Entity target, CallbackInfo ci) {
        ScytheSwing swing = wildycraft$scytheSwing;
        if (swing == null || swing.exitNested() || !swing.isResolving() || !((Object) this instanceof ServerPlayer player)) {
            return;
        }
        ScytheCombat.finish(player, swing);
    }

    //? if <1.21 {
    /*@ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 3)
    private boolean wildycraft$noVanillaScytheSweep(boolean sweep) {
        return sweep && !ScytheOfViturItem.isScythe(((Player) (Object) this).getMainHandItem());
    }

    *///?}
    //? if >=26.1 {
    @Inject(method = "canCriticalAttack", at = @At("RETURN"), cancellable = true)
    private void wildycraft$prayerCrit(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof ServerPlayer player)) {
            return;
        }
        ScytheSwing swing = wildycraft$scytheSwing;
        if (swing != null && swing.isResolving()) {
            cir.setReturnValue(swing.rollCrit(player, target));
        } else if (!cir.getReturnValueZ() && PrayerCombat.rollGroundedCrit(player, target)) {
            cir.setReturnValue(true);
        }
    }
    //?} else {
    /*@Unique
    private boolean wildycraft$critRollPending;

    @ModifyVariable(method = "attack", at = @At("STORE"), ordinal = 2)
    private boolean wildycraft$prayerCrit(boolean crit, Entity target) {
        if (!wildycraft$critRollPending || !((Object) this instanceof ServerPlayer player)) {
            return crit;
        }
        ScytheSwing swing = wildycraft$scytheSwing;
        if (swing != null && swing.isResolving()) {
            wildycraft$critRollPending = false;
            return swing.rollCrit(player, target);
        }
        if (crit) {
            return true;
        }
        wildycraft$critRollPending = false;
        return PrayerCombat.rollGroundedCrit(player, target);
    }
    *///?}

    //? if <26.1 {
    /*/^* Vanilla only crits a fully charged swing; read the charge before attack resets it. ^/
    @Inject(method = "attack", at = @At("HEAD"))
    private void wildycraft$beforeAttack(Entity target, CallbackInfo ci) {
        wildycraft$critRollPending = ((Player) (Object) this).getAttackStrengthScale(0.5F) > 0.9F;
    }
    *///?}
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
