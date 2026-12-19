package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.effect.MobEffectRef;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumables;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * 1.7.10 {@code ItemRSPotion}: a four-dose potion, drinkable at any hunger. Each dose applies the potion's effect and
 * uses one durability point; the last dose leaves a glass bottle. Creative drinking uses no dose.
 */
public class WildyPotionItem extends Item {
    public static final int DOSES = 4;
    public static final int USE_DURATION = 32;

    private final MobEffectRef effect;
    private final int duration;

    public WildyPotionItem(Properties properties, MobEffectRef effect, int duration) {
        super(properties.durability(DOSES));
        this.effect = effect;
        this.duration = duration;
    }

    public MobEffectRef effect() {
        return effect;
    }

    public int duration() {
        return duration;
    }

    //? if >=1.20.5 {
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }
    //?} else {
    /*@Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION;
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (Consumables.DEFAULT_DRINK.shouldEmitParticlesAndSounds(remainingUseDuration)) {
            Consumables.DEFAULT_DRINK.emitParticlesAndSounds(entity.getRandom(), entity, stack, 5);
        }
    }
    //?} else {
    /*@Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }
    *///?}

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            entity.addEffect(effect.instance(duration, 0));
        }
        if (entity instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.getAbilities().instabuild) {
                if (stack.getDamageValue() < DOSES - 1) {
                    stack.setDamageValue(stack.getDamageValue() + 1);
                    return stack;
                }
                return new ItemStack(Items.GLASS_BOTTLE);
            }
        }
        return stack;
    }
}
