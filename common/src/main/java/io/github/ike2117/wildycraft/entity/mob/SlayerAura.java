package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.combat.FishingBaitDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

final class SlayerAura {
    private SlayerAura() {}

    static void apply(ServerLevel level, WildyMonster mob, Item protection) {
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(6, 2, 6))) {
            if (target instanceof MorytaniaMob || FishingBaitDrops.isUndead(target)
                    || target.getItemBySlot(EquipmentSlot.HEAD).is(protection)) continue;
            //? if >=1.21.2 {
            if (!target.hurtServer(level, mob.damageSources().magic(), 1)) continue;
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 2));
            target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 200, 2));
            target.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 400, 2));
            //?} else {
            /*if (!target.hurt(mob.damageSources().magic(), 1)) continue;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
            target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 2));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 2));
            *///?}
            var weakness = target.getEffect(MobEffects.WEAKNESS);
            if (weakness == null || weakness.getAmplifier() < 50)
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, weakness == null ? 0 : weakness.getAmplifier() + 1));
        }
    }
}
