package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.prayer.PrayerCombat;
//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Fabric has no event that changes incoming damage, so prayer damage scaling hooks the damage argument of
 * {@code LivingEntity#hurtServer} (NeoForge uses LivingIncomingDamageEvent instead). Invariant (26.1.2): every
 * damage application on the server goes through {@code hurtServer(ServerLevel, DamageSource, float)} before
 * blocking, armor and enchantment reductions read the amount; {@code Player#hurtServer} scales for difficulty and
 * then calls this method. Before 26.1 the same holds for {@code hurt(DamageSource, float)}, which also runs on the
 * client, where the prayer hook returns the amount unchanged.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    //? if >=26.1 {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float wildycraft$prayerDamage(float amount, ServerLevel level, DamageSource source) {
        return PrayerCombat.modifyIncomingDamage((LivingEntity) (Object) this, source, amount);
    }
    //?} else {
    /*@ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float wildycraft$prayerDamage(float amount, DamageSource source) {
        return PrayerCombat.modifyIncomingDamage((LivingEntity) (Object) this, source, amount);
    }
    *///?}
}
