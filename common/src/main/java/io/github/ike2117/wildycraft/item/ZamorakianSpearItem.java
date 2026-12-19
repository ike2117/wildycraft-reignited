package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.registry.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The Zamorakian Spear, which inflicts Super Poison II for 5 seconds on every hit ({@code ItemRSSword.hitEntity}). */
public class ZamorakianSpearItem extends WildySwordItem {
    public static final int POISON_TICKS = 100;
    public static final int POISON_AMPLIFIER = 1;

    public ZamorakianSpearItem(Properties properties) {
        super(WildyToolMaterial.SPEAR, properties);
    }

    //? if >=1.21.2 {
    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        poison(target);
    }
    //?} else {
    /*@Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.hurtEnemy(stack, target, attacker);
        poison(target);
        return result;
    }
    *///?}

    static void poison(LivingEntity target) {
        if (!target.level().isClientSide()) {
            target.addEffect(ModEffects.SUPER_POISON.instance(POISON_TICKS, POISON_AMPLIFIER, false, true));
        }
    }
}
