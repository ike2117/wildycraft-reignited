package io.github.ike2117.wildycraft.mixin;

import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import io.github.ike2117.wildycraft.equipment.TwoHanded;
import io.github.ike2117.wildycraft.equipment.WildyWhipItem;
//? if >=1.21 {
import java.util.List;
//?}
import java.util.Map;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
//? if >=1.21 {
import net.minecraft.world.entity.ai.attributes.Attributes;
//?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
//? if >=1.21 {
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
//?} else {
/*import net.minecraft.world.item.enchantment.Enchantments;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps Sweeping Edge off the scythe, which has its own sweep, and the whips, which have none, and turns off-hand enchantments off with the off hand.
 * Data cannot do the first on 1.21.1: Sweeping Edge, Looting and Knockback all support the same item tag. No event or
 * item method in common code covers either.
 *
 * <p>Invariant (1.21.1, 26.1.2): anvils and /enchant ask {@code canEnchant} (NeoForge: {@code isSupportedItem}), and the
 * enchanting table asks {@code isPrimaryItem}, which starts with {@code isSupportedItem}. On 26.1.2 the vanilla tags
 * already leave them out; there this only guards against data packs that add them.
 *
 * <p>Invariant (1.20.1): anvils and /enchant ask {@code canEnchant}, which Sweeping Edge does not override. The
 * enchanting table does not ask it; see {@link EnchantmentHelperMixin}.
 *
 * <p>Invariant (all versions): {@code getSlotItems} returns a new, mutable map of the worn items an enchantment may act
 * from. Vanilla uses it for the level an entity has of an enchantment and, on 1.20.1, for Mending and Thorns.
 */
@Mixin(Enchantment.class)
abstract class EnchantmentMixin {
    @Inject(method = "getSlotItems", at = @At("RETURN"))
    private void wildycraft$noOffHandItem(LivingEntity owner, CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        if (TwoHanded.offHandInert(owner)) {
            cir.getReturnValue().remove(EquipmentSlot.OFFHAND);
        }
    }

    @Unique
    private static boolean wildycraft$cannotSweep(ItemStack stack) {
        return ScytheOfViturItem.isScythe(stack) || WildyWhipItem.isWhip(stack);
    }

    //? if >=1.21 {
    @Inject(method = {"canEnchant", "isSupportedItem"}, at = @At("RETURN"), cancellable = true)
    private void wildycraft$noSweepingEdge(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && wildycraft$cannotSweep(stack) && wildycraft$onlySweeps()) {
            cir.setReturnValue(false);
        }
    }

    /** An enchantment does not know its own id, so Sweeping Edge is recognized by having no other effect. */
    @Unique
    private boolean wildycraft$onlySweeps() {
        var effects = ((Enchantment) (Object) this).effects();
        List<EnchantmentAttributeEffect> attributes = effects.get(EnchantmentEffectComponents.ATTRIBUTES);
        return attributes != null && !attributes.isEmpty() && effects.size() == 1
                && attributes.stream().allMatch(effect -> effect.attribute().equals(Attributes.SWEEPING_DAMAGE_RATIO));
    }
    //?} else {
    /*@Inject(method = "canEnchant", at = @At("RETURN"), cancellable = true)
    private void wildycraft$noSweepingEdge(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == Enchantments.SWEEPING_EDGE && wildycraft$cannotSweep(stack)) {
            cir.setReturnValue(false);
        }
    }
    *///?}
}
