package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
//? if <1.21 {
/*import io.github.ike2117.wildycraft.equipment.WildyWhipItem;
*///?}
//? if >=1.21 {
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
//?} else {
/*import com.google.common.collect.Iterables;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if <1.21 {
/*import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=1.21 {
import org.spongepowered.asm.mixin.injection.Coerce;
//?}
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=1.21 {
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?} else {
/*import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * On 1.20.1, keeps Sweeping Edge off the scythe and the whips in the enchanting table; {@link EnchantmentMixin} covers the table later.
 * On every version, silences the enchantments of a disabled off hand and of a scythe held in the off hand (see
 * {@code TwoHanded}); on 1.20.1 {@link EnchantmentMixin} and {@code PrayerBonus} do the rest of that.
 *
 * <p>Invariant (1.20.1): {@code getAvailableEnchantmentResults} builds a new, mutable list of what a random enchantment
 * may be. It asks the enchantment's category (Forge: the item) instead of {@code Enchantment#canEnchant}, and the
 * category is shared with every other sword enchantment.
 *
 * <p>Invariant (1.20.1): {@code doPostHurtEffects} (Thorns) and {@code doPostDamageEffects} (Bane of Arthropods) each
 * read {@code getAllSlots} once, for the enchantments of everything the entity holds and wears, whatever slot they
 * belong in. The items have lost their slot after that, so only a redirect of this call can leave one hand out. It
 * cannot be a MixinExtras {@code @ModifyExpressionValue}: Forge 1.20.1 does not ship MixinExtras.
 *
 * <p>Invariant (1.21.1, 26.1.2): worn enchantments act through the slot overload of {@code runIterationOnItem}, which
 * reads {@code entrySet} only for enchanted items. Effects are ended with last tick's copy of the item, never the stack
 * in the slot, so skipping that very stack cannot leave an effect running. {@code getRandomItemWith} (Mending) looks
 * through the slots itself; its only {@code ItemStack} local is the slot's item. {@code forEachModifier} with a slot adds
 * and removes attribute enchantments such as Devotion; tooltips use the slot group overload.
 */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
    //? if >=1.21 {
    @Inject(method = "runIterationOnItem(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;"
            + "Lnet/minecraft/world/entity/LivingEntity;"
            + "Lnet/minecraft/world/item/enchantment/EnchantmentHelper$EnchantmentInSlotVisitor;)V", cancellable = true,
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments;entrySet()Ljava/util/Set;"))
    private static void wildycraft$noOffHandEffects(ItemStack stack, EquipmentSlot slot, LivingEntity owner,
            @Coerce Object visitor, CallbackInfo ci) {
        if (slot == EquipmentSlot.OFFHAND && TwoHanded.offHandInert(owner) && stack == owner.getOffhandItem()) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "getRandomItemWith", at = @At("STORE"), ordinal = 0)
    private static ItemStack wildycraft$noOffHandMending(ItemStack stack, DataComponentType<?> type, LivingEntity owner,
            Predicate<ItemStack> filter) {
        boolean skip = !stack.isEmpty() && TwoHanded.offHandInert(owner) && stack == owner.getOffhandItem();
        return skip ? ItemStack.EMPTY : stack;
    }

    @Inject(method = "forEachModifier(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/EquipmentSlot;"
            + "Ljava/util/function/BiConsumer;)V", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$noOffHandScytheBonus(ItemStack stack, EquipmentSlot slot,
            BiConsumer<Holder<Attribute>, AttributeModifier> consumer, CallbackInfo ci) {
        if (slot == EquipmentSlot.OFFHAND && ScytheOfViturItem.isScythe(stack)) {
            ci.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "getAvailableEnchantmentResults", at = @At("RETURN"))
    private static void wildycraft$noSweepingEdge(int cost, ItemStack stack, boolean treasure,
            CallbackInfoReturnable<List<EnchantmentInstance>> cir) {
        if (ScytheOfViturItem.isScythe(stack) || WildyWhipItem.isWhip(stack)) {
            cir.getReturnValue().removeIf(result -> result.enchantment == Enchantments.SWEEPING_EDGE);
        }
    }

    @Redirect(method = {"doPostHurtEffects", "doPostDamageEffects"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getAllSlots()Ljava/lang/Iterable;"))
    private static Iterable<ItemStack> wildycraft$noOffHandEffects(LivingEntity owner) {
        if (!TwoHanded.offHandInert(owner)) {
            return owner.getAllSlots();
        }
        ItemStack offHand = owner.getOffhandItem();
        return Iterables.filter(owner.getAllSlots(), stack -> stack != offHand);
    }
    *///?}
}
