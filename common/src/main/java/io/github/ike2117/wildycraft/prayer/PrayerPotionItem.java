package io.github.ike2117.wildycraft.prayer;

//? if <26.1 {
/*import java.util.List;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
*///?}
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
//?}
import net.minecraft.world.level.Level;
//? if <1.21 {
/*import org.jetbrains.annotations.Nullable;
*///?}

/**
 * One dose count of a prayer restore potion. Drinking takes {@link PrayerPotions#DRINK_TICKS} ticks; on the server it
 * applies the potion and leaves the next lower dose (or a glass bottle) in its place. In creative mode the potion is
 * neither used up nor replaced, as with vanilla potions. From 26.1 the drink itself (animation, sound, stats and
 * consuming the stack) comes from the vanilla consumable component set in {@link PrayerPotions}.
 */
public final class PrayerPotionItem extends Item {
    private final PrayerPotions.Kind kind;
    private final int doses;

    public PrayerPotionItem(PrayerPotions.Kind kind, int doses, Item.Properties properties) {
        super(properties);
        if (doses < 1 || doses > PrayerPotions.DOSES) {
            throw new IllegalArgumentException("Prayer potions have 1-" + PrayerPotions.DOSES + " doses, not " + doses);
        }
        this.kind = kind;
        this.doses = doses;
    }

    public PrayerPotions.Kind kind() {
        return kind;
    }

    public int doses() {
        return doses;
    }

    //? if >=26.1 {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            PrayerPotions.drink(player, kind);
        }
        return leaveRemainder(super.finishUsingItem(stack, level, entity), entity);
    }
    //?} else {
    /*@Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
            player.awardStat(Stats.ITEM_USED.get(this));
            PrayerPotions.drink(player, kind);
        }
        if (!isCreative(entity)) {
            stack.shrink(1);
        }
        return leaveRemainder(stack, entity);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }
    *///?}
    //? if >=1.21 && <26.1 {
    /*@Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return PrayerPotions.DRINK_TICKS;
    }
    *///?} elif <1.21 {
    /*@Override
    public int getUseDuration(ItemStack stack) {
        return PrayerPotions.DRINK_TICKS;
    }
    *///?}

    /** Puts the lower dose (or bottle) where the drunk potion was, or in the inventory if the stack is not used up. */
    private ItemStack leaveRemainder(ItemStack stack, LivingEntity entity) {
        if (isCreative(entity)) {
            return stack;
        }
        ItemStack remainder = PrayerPotions.afterDrinking(kind, doses);
        if (stack.isEmpty()) {
            return remainder;
        }
        if (entity instanceof Player player && !player.getInventory().add(remainder)) {
            player.drop(remainder, false);
        }
        return stack;
    }

    private static boolean isCreative(LivingEntity entity) {
        return entity instanceof Player player && player.getAbilities().instabuild;
    }

    //? if >=26.1 {
    @Override
    @SuppressWarnings("deprecation") // The vanilla tooltip hook; Item#appendHoverText is the only per-item entry point.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        tooltip(builder);
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?}

    private void tooltip(Consumer<Component> builder) {
        String key = "item.wildycraft." + kind.path() + ".tooltip";
        builder.accept(Component.translatable(key).withStyle(ChatFormatting.DARK_AQUA));
        if (kind == PrayerPotions.Kind.SUPER_RESTORE) {
            builder.accept(Component.translatable("item.wildycraft.super_restore.cures").withStyle(ChatFormatting.DARK_AQUA));
        }
        builder.accept(Component.translatable("item.wildycraft.prayer_potion.tooltip.doses", doses, PrayerPotions.DOSES)
                .withStyle(ChatFormatting.GRAY));
        if (doses < PrayerPotions.DOSES) {
            builder.accept(Component.translatable("item.wildycraft.prayer_potion.tooltip.decant").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
