package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.effect.MobEffectRef;
import io.github.ike2117.wildycraft.registry.ModEffects;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.7.10 {@code ItemHealingRSFood}: always edible, stacks to 16, and heals health directly once eaten. Cooked Cavefish
 * also grants Speed, Haste, Strength or Resistance for 30 seconds.
 */
public class HealingFoodItem extends Item {
    public static final int STACK_SIZE = 16;
    public static final int BUFF_TICKS = 600;

    private final float healAmount;
    private final boolean randomBuff;

    public HealingFoodItem(Properties properties, int nutrition, float saturationModifier, float healAmount, boolean randomBuff) {
        super(properties.stacksTo(STACK_SIZE).food(WildyFoods.food(nutrition, saturationModifier, true)));
        this.healAmount = healAmount;
        this.randomBuff = randomBuff;
    }

    public float healAmount() {
        return healAmount;
    }

    /** {@code ItemHealingRSFood.cavefishPotionIds}: potions 1, 3, 5 and 11. */
    public static List<MobEffectRef> cavefishBuffs() {
        return List.of(ModEffects.SPEED, ModEffects.HASTE, ModEffects.STRENGTH, ModEffects.RESISTANCE);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            if (randomBuff) {
                List<MobEffectRef> buffs = cavefishBuffs();
                entity.addEffect(buffs.get(entity.getRandom().nextInt(buffs.size())).instance(BUFF_TICKS, 0));
            }
            entity.heal(healAmount);
        }
        return result;
    }
}
