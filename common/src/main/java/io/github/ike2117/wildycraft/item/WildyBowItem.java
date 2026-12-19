package io.github.ike2117.wildycraft.item;

import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemUseAnimation;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.UseAnim;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Shared draw-and-release logic for the 1.7.10 Wildycraft bows (Magic Short Bow, Zaryte Bow): the vanilla bow draw,
 * the 1.7.10 charge curve, and a bow-specific shot.
 */
public abstract class WildyBowItem extends BowItem {
    public static final int ENCHANTABILITY = 50;

    protected WildyBowItem(Properties properties, int durability) {
        super(MagicStaffItem.applyStaffProperties(properties, durability));
    }

    //? if <1.21.2 {
    /*@Override
    public int getEnchantmentValue() {
        return ENCHANTABILITY;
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

    /** Whether {@code player} may start drawing this bow. */
    protected abstract boolean canDraw(Player player);

    /**
     * Fires one shot on the server.
     *
     * @param charge the 1.7.10 charge, at least 0.1
     * @return whether a shot was fired
     */
    protected abstract boolean shoot(ItemStack stack, Level level, Player player, float charge);

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!canDraw(player)) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        return entity instanceof Player player && release(stack, level, player, timeLeft);
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canDraw(player)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            release(stack, level, player, timeLeft);
        }
    }
    *///?}

    private boolean release(ItemStack stack, Level level, Player player, int timeLeft) {
        float charge = MagicStaffItem.computeCharge(MagicStaffItem.MAX_USE_DURATION - timeLeft);
        if ((double) charge < 0.1D) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        return shoot(stack, level, player, charge);
    }

    /** "random.bow" at full volume, pitched up by the charge, as 1.7.10 bows played it. */
    protected static void playShootSound(Level level, Player player, float charge) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                1.0F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + charge * 0.5F);
    }

    protected static int power(Level level, ItemStack stack) {
        //? if >=1.20.5 {
        return MagicStaffItem.enchantmentLevel(level, stack, MagicStaffItem.powerKey());
        //?} else {
        /*return MagicStaffItem.powerLevel(level, stack);
        *///?}
    }

    protected static int punch(Level level, ItemStack stack) {
        //? if >=1.20.5 {
        return MagicStaffItem.enchantmentLevel(level, stack, MagicStaffItem.punchKey());
        //?} else {
        /*return MagicStaffItem.punchLevel(level, stack);
        *///?}
    }

    protected static int flame(Level level, ItemStack stack) {
        //? if >=1.20.5 {
        return MagicStaffItem.enchantmentLevel(level, stack, MagicStaffItem.flameKey());
        //?} else {
        /*return MagicStaffItem.flameLevel(level, stack);
        *///?}
    }

    protected static int infinity(Level level, ItemStack stack) {
        //? if >=1.20.5 {
        return MagicStaffItem.enchantmentLevel(level, stack, MagicStaffItem.infinityKey());
        //?} else {
        /*return MagicStaffItem.infinityLevel(level, stack);
        *///?}
    }
}
