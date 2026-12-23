package io.github.ike2117.wildycraft.prayer;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
//? if >=1.21 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//? if >=1.21 {
import net.minecraft.resources.ResourceKey;
//?} else {
/*import io.github.ike2117.wildycraft.equipment.ScytheOfViturItem;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;

/**
 * The Prayer bonus attribute ({@code wildycraft:prayer_bonus}) and the Devotion enchantment that raises it.
 *
 * <p>Prayer bonus is an ordinary player attribute: equipment carries it as a normal attribute modifier (shown in the
 * item tooltip like a sword's attack damage) and the total slows prayer drain by
 * {@link PrayerRules#drainMultiplier(double)}. Vanilla gear has none.
 *
 * <p>Devotion goes on anything Unbreaking goes on, up to level III, and adds {@link #DEVOTION_PER_LEVEL} per level on
 * top of the item's own bonus, negative ones included (-2 with Devotion III totals +1). From 1.21 it is a data-driven
 * enchantment ({@code data/wildycraft/enchantment/devotion.json}) whose {@code minecraft:attributes} effect applies in
 * any equipment slot. On 1.20.1 enchantments are code-based, so the loaders add its modifier where an item's modifiers
 * are collected (Forge's ItemAttributeModifierEvent, a Fabric ItemStack mixin), in the armor slot or either hand
 * for handheld gear. On every version the tooltip shows Devotion folded into the item's own net Prayer Bonus line
 * ({@code DevotionTooltip}).
 *
 * <p>Players get the attribute through NeoForge's and Forge's EntityAttributeModificationEvent and Fabric API's
 * default attribute registry.</p>
 */
public final class PrayerBonus {
    public static final String ATTRIBUTE_KEY = "attribute.name.wildycraft.prayer_bonus";
    public static final double DEVOTION_PER_LEVEL = 1.0;
    public static final int DEVOTION_MAX_LEVEL = 3;

    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ATTRIBUTE);
    /** Synced so the client can show the effective drain and other mods (Apothic Attributes) can list it. */
    public static final RegistrySupplier<Attribute> PRAYER_BONUS = ATTRIBUTES.register("prayer_bonus",
            () -> new RangedAttribute(ATTRIBUTE_KEY, 0.0, PrayerRules.MIN_PRAYER_BONUS, PrayerRules.MAX_PRAYER_BONUS)
                    .setSyncable(true));

    //? if >=1.21 {
    public static final ResourceKey<net.minecraft.world.item.enchantment.Enchantment> DEVOTION =
            ResourceKey.create(Registries.ENCHANTMENT, WildycraftMod.id("devotion"));
    //?} else {
    /*private static final DeferredRegister<Enchantment> ENCHANTMENTS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ENCHANTMENT);
    public static final RegistrySupplier<Enchantment> DEVOTION = ENCHANTMENTS.register("devotion", DevotionEnchantment::new);
    /^* Devotion's modifier per slot and level, built once; modifiers are immutable. ^/
    private static final AttributeModifier[][] DEVOTION_MODIFIERS = devotionModifiers();
    *///?}

    private PrayerBonus() {
    }

    public static void register() {
        ATTRIBUTES.register();
        //? if <1.21 {
        /*ENCHANTMENTS.register();
        *///?}
    }

    //? if >=1.21 {
    /** The registry holder of the attribute, as attribute maps and modifiers key it. */
    public static Holder<Attribute> attribute() {
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(PRAYER_BONUS.get());
    }
    //?} else {
    /*/^* The attribute itself, as 1.20.1 attribute maps key it. ^/
    public static Attribute attribute() {
        return PRAYER_BONUS.get();
    }
    *///?}

    /** An entity's total Prayer bonus, or 0 if it has no such attribute. Allocation-free. */
    public static double value(LivingEntity entity) {
        AttributeInstance instance = entity.getAttribute(attribute());
        return instance == null ? 0.0 : instance.getValue();
    }

    /** Whether the attribute is registered under its expected id (checked by tests and on startup logs). */
    public static boolean isRegistered() {
        return BuiltInRegistries.ATTRIBUTE.containsKey(WildycraftMod.id("prayer_bonus"));
    }

    //? if <1.21 {
    /*/^*
     * Devotion's modifier for an item in a slot, or null: handheld gear works in either hand. Armor only
     * applies when worn. The loaders' item modifier hooks call this.
     ^/
    @Nullable
    public static AttributeModifier devotionModifier(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty() || !stack.isEnchanted()) {
            return null;
        }
        if (slot == EquipmentSlot.OFFHAND && ScytheOfViturItem.isScythe(stack)) {
            return null;
        }
        int level = Math.min(DEVOTION_MAX_LEVEL, EnchantmentHelper.getItemEnchantmentLevel(DEVOTION.get(), stack));
        if (level <= 0) {
            return null;
        }
        EquipmentSlot natural = LivingEntity.getEquipmentSlotForItem(stack);
        if (natural != slot && !(natural.getType() == EquipmentSlot.Type.HAND && slot.getType() == EquipmentSlot.Type.HAND)) {
            return null;
        }
        return DEVOTION_MODIFIERS[slot.ordinal()][level - 1];
    }

    private static AttributeModifier[][] devotionModifiers() {
        EquipmentSlot[] slots = EquipmentSlot.values();
        AttributeModifier[][] modifiers = new AttributeModifier[slots.length][DEVOTION_MAX_LEVEL];
        for (EquipmentSlot slot : slots) {
            UUID id = UUID.nameUUIDFromBytes(("wildycraft:devotion/" + slot.getName()).getBytes(StandardCharsets.UTF_8));
            for (int level = 1; level <= DEVOTION_MAX_LEVEL; level++) {
                modifiers[slot.ordinal()][level - 1] = new AttributeModifier(id, "Devotion", level * DEVOTION_PER_LEVEL,
                        AttributeModifier.Operation.ADDITION);
            }
        }
        return modifiers;
    }

    /^* Devotion on 1.20.1: every slot, any breakable item (Unbreaking's category), rare like Mending's weight class. ^/
    private static final class DevotionEnchantment extends Enchantment {
        DevotionEnchantment() {
            super(Enchantment.Rarity.RARE, EnchantmentCategory.BREAKABLE, EquipmentSlot.values());
        }

        @Override
        public int getMaxLevel() {
            return DEVOTION_MAX_LEVEL;
        }

        @Override
        public int getMinCost(int level) {
            return 5 + (level - 1) * 8;
        }

        @Override
        public int getMaxCost(int level) {
            return getMinCost(level) + 50;
        }
    }
    *///?}
}
