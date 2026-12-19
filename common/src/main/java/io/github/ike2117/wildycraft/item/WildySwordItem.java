package io.github.ike2117.wildycraft.item;

import net.minecraft.world.item.Item;
//? if <1.21.2 {
/*import net.minecraft.world.item.SwordItem;
*///?}

/**
 * 1.7.10 {@code ItemRSSword}: every Wildycraft melee weapon, including the knife, with vanilla sword behavior and an
 * attack damage of 4 plus the material bonus.
 */
//? if >=1.21.2 {
public class WildySwordItem extends Item {
//?} else {
/*public class WildySwordItem extends SwordItem {
*///?}
    public WildySwordItem(WildyToolMaterial material, Item.Properties properties) {
        //? if >=1.21.2 {
        super(properties.sword(EquipmentItems.toolMaterial(material), ToolKind.SWORD.baseDamage(material),
                ToolKind.SWORD.attackSpeed()));
        //?} elif >=1.20.5 {
        /*super(EquipmentItems.toolMaterial(material), properties.attributes(SwordItem.createAttributes(
                EquipmentItems.toolMaterial(material), Math.round(ToolKind.SWORD.baseDamage(material)),
                ToolKind.SWORD.attackSpeed())));
        *///?} else {
        /*super(EquipmentItems.toolMaterial(material), Math.round(ToolKind.SWORD.baseDamage(material)),
                ToolKind.SWORD.attackSpeed(), properties);
        *///?}
    }
}
