package io.github.ike2117.wildycraft.prayer;

//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} elif >=1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?} else {
/*import java.util.UUID;
*///?}
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * One of this mod's flat modifiers on Apothic's crit chance. Each player has their own, which keeps the last modifier:
 * a hit that may not use the bonus takes it off and puts the same one back, so a new one is only made for a new amount.
 */
final class CritModifier {
    //? if >=26.1 {
    private final Identifier id;
    //?} elif >=1.21 {
    /*private final ResourceLocation id;
    *///?} else {
    /*private final UUID id;
    *///?}
    private AttributeModifier modifier;
    private double amount;

    //? if >=26.1 {
    CritModifier(Identifier id) {
    //?} elif >=1.21 {
    /*CritModifier(ResourceLocation id) {
    *///?} else {
    /*CritModifier(UUID id) {
    *///?}
        this.id = id;
    }

    /** Puts the modifier on the crit chance with this amount, or takes it off at 0. */
    void apply(AttributeInstance critChance, double chance) {
        if (chance <= 0.0) {
            critChance.removeModifier(id);
            return;
        }
        if (modifier == null || amount != chance) {
            modifier = create(chance);
            amount = chance;
        }
        if (critChance.getModifier(id) != modifier) {
            // Adding a modifier whose id is already present throws.
            critChance.removeModifier(id);
            critChance.addTransientModifier(modifier);
        }
    }

    private AttributeModifier create(double chance) {
        //? if >=1.21 {
        return new AttributeModifier(id, chance, AttributeModifier.Operation.ADD_VALUE);
        //?} else {
        /*return new AttributeModifier(id, "Wildycraft melee crit chance", chance, AttributeModifier.Operation.ADDITION);
        *///?}
    }
}
