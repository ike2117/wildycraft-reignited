package io.github.ike2117.wildycraft.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 1.7.10 {@code RSPotion}: a Wildycraft status effect with color 0 whose behavior lives in event handlers
 * ({@code RSLivingEvent}, {@code RSArmorEvent}); see {@code ModEffects} and {@code EquipmentCombatHandler}.
 */
public class WildyMobEffect extends MobEffect {
    public static final int COLOR = 0x000000;

    public WildyMobEffect(MobEffectCategory category) {
        super(category, COLOR);
    }
}
