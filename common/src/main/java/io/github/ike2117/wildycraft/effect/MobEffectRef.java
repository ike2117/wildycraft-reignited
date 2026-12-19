package io.github.ike2117.wildycraft.effect;

import java.util.function.Supplier;
//? if >=1.20.5 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/**
 * A mob effect as the running Minecraft version addresses it: a registry holder from 1.20.5, the effect itself before.
 * Keeps effect checks in gameplay code version-neutral, for Wildycraft's own effects and vanilla ones alike.
 */
public final class MobEffectRef {
    //? if >=1.20.5 {
    private final Supplier<? extends Holder<MobEffect>> effect;

    public MobEffectRef(Supplier<? extends Holder<MobEffect>> effect) {
        this.effect = effect;
    }

    /** The holder vanilla methods take. */
    public Holder<MobEffect> holder() {
        return effect.get();
    }

    public MobEffect value() {
        return holder().value();
    }
    //?} else {
    /*private final Supplier<? extends MobEffect> effect;

    public MobEffectRef(Supplier<? extends MobEffect> effect) {
        this.effect = effect;
    }

    /^* The effect vanilla methods take. ^/
    public MobEffect holder() {
        return effect.get();
    }

    public MobEffect value() {
        return holder();
    }
    *///?}

    public MobEffectInstance instance(int duration, int amplifier) {
        return new MobEffectInstance(holder(), duration, amplifier);
    }

    public MobEffectInstance instance(int duration, int amplifier, boolean ambient, boolean visible) {
        return new MobEffectInstance(holder(), duration, amplifier, ambient, visible);
    }

    public boolean isActive(LivingEntity entity) {
        return entity.hasEffect(holder());
    }

    /** The active instance on {@code entity}, or null. */
    public MobEffectInstance on(LivingEntity entity) {
        return entity.getEffect(holder());
    }

    public boolean removeFrom(LivingEntity entity) {
        return entity.removeEffect(holder());
    }
}
