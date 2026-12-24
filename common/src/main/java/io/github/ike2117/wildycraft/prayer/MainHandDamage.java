package io.github.ike2117.wildycraft.prayer;

//? if >=1.21 {
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
//?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** The flat attack damage an item adds in the main hand. Each player has one, so that judging a hit creates nothing here. */
//? if >=1.21 {
final class MainHandDamage implements BiConsumer<Holder<Attribute>, AttributeModifier> {
    private double total;

    double of(ItemStack stack) {
        total = 0.0;
        stack.forEachModifier(EquipmentSlot.MAINHAND, this);
        return total;
    }

    @Override
    public void accept(Holder<Attribute> attribute, AttributeModifier modifier) {
        if (attribute.equals(Attributes.ATTACK_DAMAGE) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
            total += modifier.amount();
        }
    }
}
//?} else {
/*final class MainHandDamage {
    double of(ItemStack stack) {
        double total = 0.0;
        for (AttributeModifier modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                total += modifier.getAmount();
            }
        }
        return total;
    }
}
*///?}
