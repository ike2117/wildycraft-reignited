package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.entity.BaitedFishHookEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 1.7.10 {@code ItemBaitedFishingRod}: casts a {@link BaitedFishHookEntity}, which catches Wildycraft fish for Fishing
 * Bait, and reels it back in. It never reels in or replaces a vanilla bobber.
 */
public class BaitedFishingRodItem extends FishingRodItem {
    public static final int DURABILITY = 64;
    public static final int ENCHANTABILITY = 1;

    public BaitedFishingRodItem(Properties properties) {
        super(applyProperties(properties));
    }

    private static Properties applyProperties(Properties properties) {
        properties.durability(DURABILITY);
        //? if >=1.21.2 {
        properties.enchantable(ENCHANTABILITY);
        //?}
        return properties;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return castOrReel(level, player, hand) ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return castOrReel(level, player, hand)
                ? InteractionResultHolder.sidedSuccess(stack, level.isClientSide())
                : InteractionResultHolder.consume(stack);
    }
    *///?}

    /** @return whether the player swings: after casting or reeling in a baited hook */
    private boolean castOrReel(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.fishing != null) {
            if (!(player.fishing instanceof BaitedFishHookEntity hook)) {
                return false;
            }
            if (!level.isClientSide()) {
                int wear = hook.retrieve(stack);
                if (wear > 0) {
                    MagicStaffItem.damageItem(stack, wear, player, hand);
                }
            }
            return true;
        }
        // "random.bow" at half volume, as 1.7.10 cast the hook.
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.NEUTRAL,
                0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide()) {
            level.addFreshEntity(new BaitedFishHookEntity(level, player));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }
}
