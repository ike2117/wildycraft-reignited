package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.2 {
import net.minecraft.world.item.ItemUseAnimation;
//?} else {
/*import net.minecraft.world.item.UseAnim;
*///?}
import net.minecraft.world.level.Level;

/**
 * The Lunar Staff ({@code LunarStaff.java}): costs 1 Astral Rune and 1 durability total to fire 4 projectiles,
 * each independently picking uniformly from Air (+30, knockback 3), Earth (+37, Punch), Fire (+30, Punch, always ignites),
 * and Ice (+30, Punch). Does not apply the Flame enchantment.
 */
public class LunarStaffItem extends BowItem {
    public static final int MAX_DAMAGE = 400;
    private static final float MIN_CHARGE = 0.1F;
    private static final int SHOTS = 4;

    public LunarStaffItem(Properties properties) {
        super(MagicStaffItem.applyStaffProperties(properties, MAX_DAMAGE));
    }

    //? if <1.21.2 {
    /*@Override
    public int getEnchantmentValue() {
        return MagicStaffItem.ENCHANTABILITY;
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return MagicStaffItem.MAX_USE_DURATION;
    }
    //?} else {
    /*@Override
    public int getUseDuration(ItemStack stack) {
        return MagicStaffItem.MAX_USE_DURATION;
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }
    //?} else {
    /*@Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }
    *///?}

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> false;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isCreative() && !MagicStaffItem.hasItem(player, ModItems.ASTRAL_RUNE.get())) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCreative() && !MagicStaffItem.hasItem(player, ModItems.ASTRAL_RUNE.get())) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        return castOnRelease(stack, level, player, timeLeft);
    }
    //?} else {
    /*@Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            castOnRelease(stack, level, player, timeLeft);
        }
    }
    *///?}

    private boolean castOnRelease(ItemStack stack, Level level, Player player, int timeLeft) {
        int useTicks = MagicStaffItem.MAX_USE_DURATION - timeLeft;
        float charge = MagicStaffItem.computeCharge(useTicks);
        if (charge < MIN_CHARGE) {
            return false;
        }
        if (charge > 1.0F) {
            charge = 1.0F;
        }

        boolean creative = player.isCreative();
        if (!creative && !MagicStaffItem.hasItem(player, ModItems.ASTRAL_RUNE.get())) {
            return false;
        }

        if (!level.isClientSide()) {
            int power = powerLevel(level, stack);
            int punch = punchLevel(level, stack);
            InteractionHand hand = MagicStaffItem.handHolding(player, stack);
            RandomSource random = player.getRandom();

            for (int i = 0; i < SHOTS; i++) {
                int choice = random.nextInt(4);
                SpellElement element;
                double bonus;
                SoundEvent sound;
                if (choice == 0) {
                    element = SpellElement.AIR;
                    bonus = 30.0D;
                    sound = SoundEvents.PLAYER_ATTACK_SWEEP;
                } else if (choice == 1) {
                    element = SpellElement.EARTH;
                    bonus = 37.0D;
                    sound = SoundEvents.ITEM_PICKUP;
                } else if (choice == 2) {
                    element = SpellElement.FIRE;
                    bonus = 30.0D;
                    sound = SoundEvents.FIRE_EXTINGUISH;
                } else {
                    element = SpellElement.ICE;
                    bonus = 30.0D;
                    sound = SoundEvents.ITEM_PICKUP;
                }

                SpellBlastEntity blast = new SpellBlastEntity(level, player, element);
                blast.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, charge * 1.5F, 1.0F);
                if (charge == 1.0F) {
                    blast.setCritArrow(true);
                }
                double baseDamage = 2.0D + bonus;
                if (power > 0) {
                    baseDamage += (double) power * 0.5D + 0.5D;
                }
                blast.setBaseDamage(baseDamage);
                if (element == SpellElement.AIR) {
                    blast.setSpellKnockback(3);
                } else if (punch > 0) {
                    blast.setSpellKnockback(punch);
                }
                if (element == SpellElement.FIRE) {
                    blast.igniteSpell(100);
                }
                level.addFreshEntity(blast);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), sound,
                        SoundSource.PLAYERS, 1.0F, 1.0F / (random.nextFloat() * 0.4F + 1.2F) + charge * 0.5F);
            }

            MagicStaffItem.damageStaff(stack, player, hand);
            if (!creative) {
                MagicStaffItem.consumeItem(player, ModItems.ASTRAL_RUNE.get());
                MagicStaffItem.syncInventory(player);
            }
        }
        return true;
    }

    private static int powerLevel(Level level, ItemStack stack) {
        //? if >=1.20.5 {
        return MagicStaffItem.enchantmentLevel(level, stack, MagicStaffItem.powerKey());
        //?} else {
        /*return MagicStaffItem.powerLevel(level, stack);
        *///?}
    }

    private static int punchLevel(Level level, ItemStack stack) {
        //? if >=1.20.5 {
        return MagicStaffItem.enchantmentLevel(level, stack, MagicStaffItem.punchKey());
        //?} else {
        /*return MagicStaffItem.punchLevel(level, stack);
        *///?}
    }
}
