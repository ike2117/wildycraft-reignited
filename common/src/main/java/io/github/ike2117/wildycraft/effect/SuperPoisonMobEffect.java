package io.github.ike2117.wildycraft.effect;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.combat.ProtectionHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
//?}

/**
 * Super Poison ({@code RSLivingEvent.onLivingUpdate}): once a second, while the remaining duration is a multiple of
 * 20, 2 damage per level to players and 9 per level to other entities. The damage bypasses armor and, unlike vanilla
 * Poison, can kill.
 */
public class SuperPoisonMobEffect extends WildyMobEffect {
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE, WildycraftMod.id("super_poison"));

    public SuperPoisonMobEffect() {
        super(MobEffectCategory.HARMFUL);
    }

    //? if >=1.20.5 {
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
    //?} else {
    /*@Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }
    *///?}

    //? if >=26.1 {
    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        // 1.7.10 named this damage "Taint", so it also drains a Druid Pouch.
        ProtectionHandler.onTaintAttack(entity);
        entity.hurtServer(level, damageSource(level), damage(entity, amplifier));
        return true;
    }
    //?} elif >=1.20.5 {
    /*@Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide()) {
            ProtectionHandler.onTaintAttack(entity);
            entity.hurt(damageSource(entity.level()), damage(entity, amplifier));
        }
        return true;
    }
    *///?} else {
    /*@Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide()) {
            ProtectionHandler.onTaintAttack(entity);
            entity.hurt(damageSource(entity.level()), damage(entity, amplifier));
        }
    }
    *///?}

    public static float damage(LivingEntity entity, int amplifier) {
        return (entity instanceof Player ? 2.0F : 9.0F) * (amplifier + 1);
    }

    public static DamageSource damageSource(Level level) {
        //? if >=1.21.2 {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE_TYPE));
        //?} else {
        /*return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE));
        *///?}
    }
}
