package io.github.ike2117.wildycraft.equipment;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The Abyssal Tentacle's chance to poison what it hits. */
public final class WhipPoison {
    public static final float CHANCE = 0.25F;
    /** 4 seconds of Poison I. */
    public static final int DURATION_TICKS = 80;

    private WhipPoison() {
    }

    /**
     * Called once a hit has taken health, when no mod can change it anymore. {@code dealt} is the health it took, so a
     * hit that was blocked, came too soon after another or was absorbed never poisons. Only the attack itself counts, not
     * thorns, projectiles or the poison.
     */
    public static void afterDamage(LivingEntity target, DamageSource source, float dealt) {
        if (dealt <= 0.0F || target.level().isClientSide() || !target.isAlive()) {
            return;
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || !isDirectAttack(source, attacker)) {
            return;
        }
        if (WildyWhipItem.isPoisonous(attacker.getMainHandItem()) && attacker.getRandom().nextFloat() < CHANCE) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, DURATION_TICKS), attacker);
        }
    }

    private static boolean isDirectAttack(DamageSource source, LivingEntity attacker) {
        return source.getDirectEntity() == attacker
                && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK));
    }
}
