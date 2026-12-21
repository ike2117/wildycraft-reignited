package io.github.ike2117.wildycraft.prayer;

//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Prayer Regeneration, from the Prayer regeneration potion: restores {@code 1 + amplifier} Prayer points every
 * {@link #INTERVAL} ticks. Only players have Prayer points; on anything else it does nothing.
 */
public final class PrayerRegenerationEffect extends MobEffect {
    /** Ticks between restores (3 seconds). */
    public static final int INTERVAL = 60;
    private static final int COLOR = 0x9BD44A;

    public PrayerRegenerationEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }

    //? if >=1.21 {
    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }
    //?} else {
    /*@Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % INTERVAL == 0;
    }
    *///?}

    //? if >=26.1 {
    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        restore(entity, amplifier);
        return true;
    }
    //?} elif >=1.21 {
    /*@Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        restore(entity, amplifier);
        return true;
    }
    *///?} else {
    /*@Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        restore(entity, amplifier);
    }
    *///?}

    private static void restore(LivingEntity entity, int amplifier) {
        if (entity instanceof ServerPlayer player && player.isAlive()) {
            PrayerService.restorePoints(player, 1 + Math.max(0, amplifier));
        }
    }
}
