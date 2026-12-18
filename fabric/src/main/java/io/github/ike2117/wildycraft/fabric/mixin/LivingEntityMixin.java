package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Runs {@link EquipmentCombatHandler} in the damage pipeline. {@code getDamageAfterArmorAbsorb} is the first step
 * after invulnerability of both {@code LivingEntity.actuallyHurt} and the player's override, where 1.7.10 fired
 * {@code LivingHurtEvent}, and it holds the armor calculation; magic absorption is where 1.7.10 applied Resistance.
 * Both only run on the server.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Unique
    private boolean wildycraft$applyingArmor;

    @Shadow
    protected abstract void hurtArmor(DamageSource source, float amount);

    @Shadow
    protected abstract float getDamageAfterArmorAbsorb(DamageSource source, float amount);

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void wildycraft$applyEquipment(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (wildycraft$applyingArmor) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        float modified = EquipmentCombatHandler.modifyOutgoingDamage(self, source, amount);
        float special = EquipmentCombatHandler.specialArmorDamage(self, source, modified);
        if (!Float.isNaN(special)) {
            hurtArmor(source, modified);
            cir.setReturnValue(special);
        } else if (modified != amount) {
            // Vanilla armor on the modified damage, without running the outgoing modifiers again.
            wildycraft$applyingArmor = true;
            try {
                cir.setReturnValue(getDamageAfterArmorAbsorb(source, modified));
            } finally {
                wildycraft$applyingArmor = false;
            }
        }
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void wildycraft$applyVulnerability(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        float multiplier = EquipmentCombatHandler.vulnerabilityMultiplier((LivingEntity) (Object) this, source);
        if (multiplier != 1.0F) {
            cir.setReturnValue(cir.getReturnValueF() * multiplier);
        }
    }
}
