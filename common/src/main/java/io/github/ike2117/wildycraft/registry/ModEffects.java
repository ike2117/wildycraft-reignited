package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.effect.MobEffectRef;
import io.github.ike2117.wildycraft.effect.SuperPoisonMobEffect;
import io.github.ike2117.wildycraft.effect.WildyMobEffect;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.List;
import java.util.function.Supplier;
//? if >=1.20.5 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The six 1.7.10 Wildycraft status effects ({@code Wildycraft.java#L2851-L2856}), plus the vanilla effects they act on. */
public final class ModEffects {
    public static final MobEffectRef ANTIPOISON = register("antipoison", () -> new WildyMobEffect(MobEffectCategory.BENEFICIAL));
    public static final MobEffectRef SUPER_POISON = register("super_poison", SuperPoisonMobEffect::new);
    public static final MobEffectRef RANGE_BOOST = register("range_boost", () -> new WildyMobEffect(MobEffectCategory.BENEFICIAL));
    public static final MobEffectRef MAGIC_BOOST = register("magic_boost", () -> new WildyMobEffect(MobEffectCategory.BENEFICIAL));
    // Boss damage scaling comes with EntityInadequacy in stage 8; Bravery already clears it.
    public static final MobEffectRef FEAR = register("fear", () -> new WildyMobEffect(MobEffectCategory.HARMFUL));
    public static final MobEffectRef BRAVERY = register("bravery", () -> new WildyMobEffect(MobEffectCategory.BENEFICIAL));

    public static final MobEffectRef POISON = new MobEffectRef(() -> MobEffects.POISON);
    //? if >=1.21.2 {
    public static final MobEffectRef SPEED = new MobEffectRef(() -> MobEffects.SPEED);
    public static final MobEffectRef HASTE = new MobEffectRef(() -> MobEffects.HASTE);
    public static final MobEffectRef STRENGTH = new MobEffectRef(() -> MobEffects.STRENGTH);
    public static final MobEffectRef RESISTANCE = new MobEffectRef(() -> MobEffects.RESISTANCE);
    //?} else {
    /*public static final MobEffectRef SPEED = new MobEffectRef(() -> MobEffects.MOVEMENT_SPEED);
    public static final MobEffectRef HASTE = new MobEffectRef(() -> MobEffects.DIG_SPEED);
    public static final MobEffectRef STRENGTH = new MobEffectRef(() -> MobEffects.DAMAGE_BOOST);
    public static final MobEffectRef RESISTANCE = new MobEffectRef(() -> MobEffects.DAMAGE_RESISTANCE);
    *///?}

    private ModEffects() {
    }

    /** Loads this class, which registers its effects. Runs before the items that apply them are registered. */
    public static void register() {
    }

    /** The six Wildycraft effects, in 1.7.10 id order (40 to 45). */
    public static List<MobEffectRef> all() {
        return List.of(ANTIPOISON, SUPER_POISON, RANGE_BOOST, MAGIC_BOOST, FEAR, BRAVERY);
    }

    /**
     * {@code RSLivingEvent.onLivingUpdate}: Antipoison removes Poison and Super Poison, and Bravery removes Fear. Loaders
     * call this on the server before an entity ticks its effects, so a cured effect deals no damage that tick and no
     * effect is removed while vanilla iterates them.
     */
    public static void cleanseIncompatibleEffects(LivingEntity entity) {
        if (entity.level().isClientSide() || entity.getActiveEffects().isEmpty()) {
            return;
        }
        if (ANTIPOISON.isActive(entity)) {
            if (POISON.isActive(entity)) {
                POISON.removeFrom(entity);
            }
            if (SUPER_POISON.isActive(entity)) {
                SUPER_POISON.removeFrom(entity);
            }
        }
        if (BRAVERY.isActive(entity) && FEAR.isActive(entity)) {
            FEAR.removeFrom(entity);
        }
    }

    private static MobEffectRef register(String path, Supplier<? extends MobEffect> factory) {
        //? if >=1.20.5 {
        Holder<MobEffect> holder = PlatformServices.INSTANCE.registerMobEffect(path, factory);
        return new MobEffectRef(() -> holder);
        //?} else {
        /*return new MobEffectRef(PlatformServices.INSTANCE.registerMobEffect(path, factory));
        *///?}
    }
}
