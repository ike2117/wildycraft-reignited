package io.github.ike2117.wildycraft.equipment;

//? if <26.1 {
/*import dev.architectury.event.CompoundEventResult;
*///?}
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.world.InteractionHand;
//? if >=26.1 {
import net.minecraft.world.InteractionResult;
//?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The scythe takes both hands: while a player holds one in the main hand, the off-hand item stays in its slot but does
 * nothing. A scythe in the off hand does nothing either. Both sides ask here, so the client predicts what the server does.
 *
 * <p>The interaction events cover starting to use, place or interact with the off hand. Everything else (items already
 * in use, totems, attributes and enchantments) is in {@code LivingEntityMixin}, {@code EnchantmentMixin},
 * {@code EnchantmentHelperMixin}, {@code ArmorStandMixin}, {@code TemptGoalMixin} and {@code TemptingSensorMixin}. Mobs and accessory slots are not affected.
 */
public final class TwoHanded {
    private TwoHanded() {
    }

    /** Must run before any other mod code listens to right clicks, or that code would still see the off hand. */
    public static void register() {
        //? if >=26.1 {
        InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) ->
                blocks(player, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) ->
                blocks(player, hand) ? InteractionResult.FAIL : InteractionResult.PASS);
        //?} else {
        /*InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) ->
                blocks(player, hand) ? CompoundEventResult.interruptFalse(player.getItemInHand(hand)) : CompoundEventResult.pass());
        InteractionEvent.RIGHT_CLICK_BLOCK.register((player, hand, pos, face) ->
                blocks(player, hand) ? EventResult.interruptFalse() : EventResult.pass());
        *///?}
        InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) ->
                blocks(player, hand) ? EventResult.interruptFalse() : EventResult.pass());
    }

    /** Whether this hand is the off hand of a player whose main hand holds a scythe. */
    public static boolean blocks(LivingEntity entity, InteractionHand hand) {
        return hand == InteractionHand.OFF_HAND && offHandDisabled(entity);
    }

    /** Whether a scythe in the main hand turns this entity's off hand off. */
    public static boolean offHandDisabled(LivingEntity entity) {
        return entity instanceof Player && ScytheOfViturItem.isScythe(entity.getMainHandItem());
    }

    /** Whether the off-hand item gives its holder nothing: the off hand is off, or the item is itself a scythe. */
    public static boolean offHandInert(LivingEntity entity) {
        return entity instanceof Player
                && (ScytheOfViturItem.isScythe(entity.getMainHandItem()) || ScytheOfViturItem.isScythe(entity.getOffhandItem()));
    }

    /** The stack, or empty if it is the very stack in a disabled off hand. Null stays null. */
    @Nullable
    public static ItemStack visible(LivingEntity entity, @Nullable ItemStack stack) {
        boolean hidden = stack != null && !stack.isEmpty() && offHandDisabled(entity) && stack == entity.getOffhandItem();
        return hidden ? ItemStack.EMPTY : stack;
    }
}
