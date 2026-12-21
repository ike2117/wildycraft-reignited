package io.github.ike2117.wildycraft.fabric.mixin;

//? if <1.21 {
/*import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Devotion's Prayer bonus on Fabric 1.20.1, where enchantments are code-based. Fabric API's
 * ModifyItemAttributeModifiersCallback only runs for items without an {@code AttributeModifiers} tag, so an item with
 * its own Prayer bonus would lose Devotion. Invariant (1.20.1): {@code ItemStack#getAttributeModifiers(EquipmentSlot)}
 * is where both equipping ({@code LivingEntity#collectEquipmentChanges}) and the tooltip read an item's modifiers, from
 * the tag or the item's defaults; its result may be immutable, so a copy is returned. From 1.21 Devotion is a
 * data-driven enchantment and vanilla applies it, so this mixin is empty and unlisted there.
 */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    //? if <1.21 {
    /*@Inject(method = "getAttributeModifiers", at = @At("RETURN"), cancellable = true)
    private void wildycraft$devotion(EquipmentSlot slot, CallbackInfoReturnable<Multimap<Attribute, AttributeModifier>> cir) {
        AttributeModifier modifier = PrayerBonus.devotionModifier((ItemStack) (Object) this, slot);
        Multimap<Attribute, AttributeModifier> original = cir.getReturnValue();
        if (modifier == null || original == null) {
            return;
        }
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create(original);
        modifiers.put(PrayerBonus.attribute(), modifier);
        cir.setReturnValue(modifiers);
    }
    *///?}
}
