package io.github.ike2117.wildycraft.item;

import net.minecraft.world.entity.EquipmentSlot;

/** The four armor pieces, in the 1.7.10 armor type order (0 helmet to 3 boots), with their durability bases. */
public enum ArmorPiece {
    HELMET(EquipmentSlot.HEAD, 11),
    CHESTPLATE(EquipmentSlot.CHEST, 16),
    LEGGINGS(EquipmentSlot.LEGS, 15),
    BOOTS(EquipmentSlot.FEET, 13);

    private final EquipmentSlot slot;
    private final int durabilityBase;

    ArmorPiece(EquipmentSlot slot, int durabilityBase) {
        this.slot = slot;
        this.durabilityBase = durabilityBase;
    }

    public EquipmentSlot slot() {
        return slot;
    }

    /** 1.7.10 {@code ItemArmor} max damage: the piece's base times the material's durability multiplier. */
    public int durability(int multiplier) {
        return durabilityBase * multiplier;
    }
}
