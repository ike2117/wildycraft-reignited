package io.github.ike2117.wildycraft.entity.mob;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
//? if >=26.1 {
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
//?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

abstract class WildyHound extends WildyMonster {
    protected WildyHound(EntityType<? extends WildyHound> type, Level level) {
        super(type, level);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        //? if >=26.1 {
        var sounds = SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.CLASSIC).adultSounds();
        if (random.nextInt(3) == 0) return sounds.growlSound().value();
        if (random.nextInt(3) == 0) return sounds.pantSound().value();
        return sounds.ambientSound().value();
        //?} else {
        /*if (random.nextInt(3) == 0) return SoundEvents.WOLF_GROWL;
        if (random.nextInt(3) == 0) return SoundEvents.WOLF_PANT;
        return SoundEvents.WOLF_AMBIENT;
        *///?}
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        //? if >=26.1 {
        var sounds = SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.CLASSIC).adultSounds();
        return sounds.hurtSound().value();
        //?} else {
        /*return SoundEvents.WOLF_HURT;
        *///?}
    }

    @Override
    protected SoundEvent getDeathSound() {
        //? if >=26.1 {
        var sounds = SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.CLASSIC).adultSounds();
        return sounds.deathSound().value();
        //?} else {
        /*return SoundEvents.WOLF_DEATH;
        *///?}
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        //? if >=26.1 {
        playSound(SoundEvents.WOLF_STEP.value(), 0.15F, 1);
        //?} else {
        /*playSound(SoundEvents.WOLF_STEP, 0.15F, 1);
        *///?}
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        if (!super.onWildyAttack(level, target)) return false;
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 10));
            //? if >=26.1 {
            addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0));
            //?} else {
            /*addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
            *///?}
        }
        return true;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
    }

}
