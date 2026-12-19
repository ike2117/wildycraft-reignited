package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.combat.ProtectionHandler;
import io.github.ike2117.wildycraft.combat.EquipmentCombatHandler;
import io.github.ike2117.wildycraft.combat.FishingBaitDrops;
import io.github.ike2117.wildycraft.combat.RareDropTable;
import io.github.ike2117.wildycraft.registry.ModEffects;
//? if >=1.20.5 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Runs {@link EquipmentCombatHandler} in the damage pipeline. {@code getDamageAfterArmorAbsorb} is the first step
 * after invulnerability of both {@code LivingEntity.actuallyHurt} and the player's override, where 1.7.10 fired
 * {@code LivingHurtEvent}, and it holds the armor calculation; magic absorption is where 1.7.10 applied Resistance.
 * Both only run on the server.
 *
 * <p>It also clears effects that Antipoison and Bravery block before effects tick, ends the Bandos Godsword
 * vulnerability when every effect is cleared (milk), and adds the undead Fishing Bait and Ring of Wealth drops.
 */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    //? if >=1.21.2 {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void wildycraft$disruption(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*@Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void wildycraft$disruption(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    *///?}
        if (ProtectionHandler.onIncomingAttack((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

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

    @Inject(method = "tickEffects", at = @At("HEAD"))
    private void wildycraft$cleanseEffects(CallbackInfo ci) {
        EquipmentCombatHandler.tickLiving((LivingEntity) (Object) this);
        ModEffects.cleanseIncompatibleEffects((LivingEntity) (Object) this);
    }

    @Inject(method = "removeAllEffects", at = @At("HEAD"))
    private void wildycraft$clearVulnerability(CallbackInfoReturnable<Boolean> cir) {
        EquipmentCombatHandler.clearVulnerability((LivingEntity) (Object) this);
    }

    //? if >=1.20.5 {
    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void wildycraft$dropFishingBait(ServerLevel level, DamageSource source, CallbackInfo ci) {
        wildycraft$rollDrops(source);
    }
    //?} else {
    /*@Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void wildycraft$dropFishingBait(DamageSource source, CallbackInfo ci) {
        wildycraft$rollDrops(source);
    }
    *///?}

    @Unique
    private void wildycraft$rollDrops(DamageSource source) {
        LivingEntity self = (LivingEntity) (Object) this;
        ItemEntity bait = FishingBaitDrops.roll(self);
        if (bait != null) {
            self.level().addFreshEntity(bait);
        }
        for (ItemEntity drop : RareDropTable.roll(self, source)) {
            self.level().addFreshEntity(drop);
        }
    }
}
