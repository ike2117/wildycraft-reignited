package io.github.ike2117.wildycraft.forge.mixin;

import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import io.github.ike2117.wildycraft.registry.ModEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge 1.20.1 has no hook in the armor calculation, which special armor replaces like 1.7.10 {@code ISpecialArmor}.
 * The outgoing damage modifiers already ran on {@code LivingHurtEvent}; see {@code ForgeCombatEvents}.
 *
 * <p>It also clears effects that Antipoison and Bravery block before effects tick, and ends the Bandos Godsword
 * vulnerability when every effect is cleared. Forge milk cures effects another way; {@code ForgeCombatEvents}
 * handles it.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Shadow
    protected abstract void hurtArmor(DamageSource source, float amount);

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void wildycraft$applySpecialArmor(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        float special = EquipmentCombatHandler.specialArmorDamage((LivingEntity) (Object) this, source, amount);
        if (!Float.isNaN(special)) {
            hurtArmor(source, amount);
            cir.setReturnValue(special);
        }
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void wildycraft$applyVulnerability(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        float multiplier = EquipmentCombatHandler.vulnerabilityMultiplier((LivingEntity) (Object) this, source);
        if (multiplier != 1.0F) {
            cir.setReturnValue(cir.getReturnValueF() * multiplier);
        }
    }

    @Inject(method = "tickEffects", at = @At("HEAD"))
    private void wildycraft$cleanseEffects(CallbackInfo ci) {
        EquipmentCombatHandler.tickLiving((LivingEntity) (Object) this);
        ModEffects.cleanseIncompatibleEffects((LivingEntity) (Object) this);
    }

    @Inject(method = "removeAllEffects", at = @At("HEAD"))
    private void wildycraft$clearVulnerability(CallbackInfoReturnable<Boolean> cir) {
        EquipmentCombatHandler.clearVulnerability((LivingEntity) (Object) this);
    }
}
