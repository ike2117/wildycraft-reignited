package io.github.ike2117.wildycraft.equipment;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ArmorPiece;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
//? if <26.1 {
/*import com.google.common.base.Suppliers;
import java.util.function.Supplier;
*///?}
//? if <1.21 {
/*import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
*///?}
//? if >=1.21 {
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlotGroup;
//?}
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
//? if <26.1 {
/*import net.minecraft.world.item.ArmorItem;
*///?}
import net.minecraft.world.item.Item;
//? if >=1.21 {
import net.minecraft.world.item.component.ItemAttributeModifiers;
//?}
//? if >=26.1 {
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
//?}

/**
 * A melee armor piece: vanilla armor that also carries its share of melee damage, melee crit chance and Prayer bonus as
 * attribute modifiers. Each kind has one modifier id per slot, so that every worn piece counts.
 *
 * <p>Before 26.1 the modifiers are built when first asked for, as vanilla's are on 1.21.1: Forge 1.20.1 registers items
 * before the mod's attributes.
 */
//? if >=26.1 {
public final class WildyArmorItem extends Item {
    public WildyArmorItem(ArmorPiece piece, double damageScale, Item.Properties properties) {
        super(armorProperties(piece, damageScale, properties));
    }

    /** {@code humanoidArmor} sets a durability and modifiers of its own, so these come after it. */
    private static Item.Properties armorProperties(ArmorPiece piece, double damageScale, Item.Properties properties) {
        ArmorMaterial material = WildyArmorMaterials.material(piece.look());
        ArmorType type = WildyArmorMaterials.type(piece.slot());
        Item.Properties armor = properties.humanoidArmor(material, type).durability(piece.durability())
                .attributes(withOffence(material.createAttributes(type), piece, damageScale));
        return piece.look().fireproof() ? armor.fireResistant() : armor;
    }
//?} else {
/*public final class WildyArmorItem extends ArmorItem {
    private static Item.Properties armorProperties(ArmorPiece piece, Item.Properties properties) {
        Item.Properties armor = properties.durability(piece.durability());
        return piece.look().fireproof() ? armor.fireResistant() : armor;
    }
*///?}
    //? if >=1.21 && <26.1 {
    /*private final Supplier<ItemAttributeModifiers> modifiers;

    public WildyArmorItem(ArmorPiece piece, double damageScale, Item.Properties properties) {
        super(WildyArmorMaterials.material(piece.look()), WildyArmorMaterials.type(piece.slot()), armorProperties(piece, properties));
        modifiers = Suppliers.memoize(() -> withOffence(super.getDefaultAttributeModifiers(), piece, damageScale));
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }
    *///?}

    //? if >=1.21 {
    private static ItemAttributeModifiers withOffence(ItemAttributeModifiers armor, ArmorPiece piece, double damageScale) {
        ItemAttributeModifiers damage = with(armor, piece, Attributes.ATTACK_DAMAGE, "damage", piece.meleeDamage(damageScale),
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        ItemAttributeModifiers crit = with(damage, piece, MeleeCrit.attribute(), "crit", piece.meleeCrit(),
                AttributeModifier.Operation.ADD_VALUE);
        return with(crit, piece, PrayerBonus.attribute(), "prayer", piece.prayerBonus(), AttributeModifier.Operation.ADD_VALUE);
    }

    private static ItemAttributeModifiers with(ItemAttributeModifiers modifiers, ArmorPiece piece, Holder<Attribute> attribute,
            String name, double amount, AttributeModifier.Operation operation) {
        if (amount <= 0.0) {
            return modifiers;
        }
        String id = "armor_" + name + "_" + piece.slot().getName();
        return modifiers.withModifierAdded(attribute, new AttributeModifier(WildycraftMod.id(id), amount, operation),
                EquipmentSlotGroup.bySlot(piece.slot()));
    }
    //?} else {
    /*private final Supplier<Multimap<Attribute, AttributeModifier>> modifiers;

    public WildyArmorItem(ArmorPiece piece, double damageScale, Item.Properties properties) {
        super(WildyArmorMaterials.material(piece.look()), WildyArmorMaterials.type(piece.slot()), armorProperties(piece, properties));
        modifiers = Suppliers.memoize(() -> withOffence(super.getDefaultAttributeModifiers(piece.slot()), piece, damageScale));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == getEquipmentSlot() ? modifiers.get() : super.getDefaultAttributeModifiers(slot);
    }

    private static Multimap<Attribute, AttributeModifier> withOffence(Multimap<Attribute, AttributeModifier> armor,
            ArmorPiece piece, double damageScale) {
        ImmutableMultimap.Builder<Attribute, AttributeModifier> all = ImmutableMultimap.builder();
        all.putAll(armor);
        put(all, piece, Attributes.ATTACK_DAMAGE, "damage", piece.meleeDamage(damageScale), AttributeModifier.Operation.MULTIPLY_BASE);
        put(all, piece, MeleeCrit.attribute(), "crit", piece.meleeCrit(), AttributeModifier.Operation.ADDITION);
        put(all, piece, PrayerBonus.attribute(), "prayer", piece.prayerBonus(), AttributeModifier.Operation.ADDITION);
        return all.build();
    }

    private static void put(ImmutableMultimap.Builder<Attribute, AttributeModifier> all, ArmorPiece piece, Attribute attribute,
            String name, double amount, AttributeModifier.Operation operation) {
        if (amount <= 0.0) {
            return;
        }
        String id = WildycraftMod.MOD_ID + ":armor_" + name + "_" + piece.slot().getName();
        all.put(attribute, new AttributeModifier(UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)),
                "Armor " + name, amount, operation));
    }
    *///?}
}
