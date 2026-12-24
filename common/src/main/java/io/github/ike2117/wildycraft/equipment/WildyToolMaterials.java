package io.github.ike2117.wildycraft.equipment;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.Repair;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ToolTier;
import java.util.Locale;
//? if <1.21 {
/*import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
*///?}
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.item.DiggerItem;
*///?}
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
//? if >=26.1 {
import net.minecraft.world.item.ToolMaterial;
//?} else {
/*import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
*///?}
import net.minecraft.world.level.block.Block;

/** Makes the scimitars and tools of a {@link ToolTier} the way each Minecraft version does. */
public final class WildyToolMaterials {
    /** A player's own attack damage and speed, which an item's modifiers add to. */
    private static final float BASE_DAMAGE = 1.0F;
    private static final float BASE_SPEED = 4.0F;
    private static final float PICKAXE_BONUS = 1.0F;
    private static final float PICKAXE_SPEED = 1.2F;
    private static final float SHOVEL_BONUS = 1.5F;
    private static final float SHOVEL_SPEED = 1.0F;

    private WildyToolMaterials() {
    }

    /** The items that repair a material on an anvil. */
    static TagKey<Item> repairs(Repair repair) {
        return TagKey.create(Registries.ITEM, WildycraftMod.id("repairs_" + repair.name().toLowerCase(Locale.ROOT)));
    }

    private static TagKey<Block> blocks(String prefix, ToolTier tier) {
        return TagKey.create(Registries.BLOCK, WildycraftMod.id(prefix + "_" + tier.id() + "_tool"));
    }

    private static Item.Properties fireproofed(ToolTier tier, Item.Properties properties) {
        return tier.fireproof() ? properties.fireResistant() : properties;
    }

    /** What an item adds to its material's damage bonus to deal {@code damage}. */
    private static float bonus(ToolTier tier, float damage) {
        return damage - BASE_DAMAGE - tier.damageBonus();
    }

    private static float speed(float perSecond) {
        return perSecond - BASE_SPEED;
    }

    //? if >=26.1 {
    private static ToolMaterial material(ToolTier tier) {
        return new ToolMaterial(blocks("incorrect_for", tier), tier.uses(), tier.miningSpeed(), tier.damageBonus(),
                tier.enchantability(), repairs(tier.repair()));
    }

    static Item scimitar(ToolTier tier, Item.Properties properties) {
        return new Item(fireproofed(tier, properties).sword(material(tier), bonus(tier, tier.scimitarDamage()),
                speed(ToolTier.SCIMITAR_SPEED)));
    }

    static Item pickaxe(ToolTier tier, Item.Properties properties) {
        return new Item(fireproofed(tier, properties).pickaxe(material(tier), PICKAXE_BONUS, speed(PICKAXE_SPEED)));
    }

    static Item hatchet(ToolTier tier, Item.Properties properties) {
        return new AxeItem(material(tier), bonus(tier, tier.hatchetDamage()), speed(tier.hatchetSpeed()),
                fireproofed(tier, properties));
    }

    static Item shovel(ToolTier tier, Item.Properties properties) {
        return new ShovelItem(material(tier), SHOVEL_BONUS, speed(SHOVEL_SPEED), fireproofed(tier, properties));
    }

    static Item hoe(ToolTier tier, Item.Properties properties) {
        return new HoeItem(material(tier), bonus(tier, BASE_DAMAGE), speed(tier.hoeSpeed()), fireproofed(tier, properties));
    }
    //?} else {
    /*/^* A tier as this Minecraft version knows it. Two of the same tier are equal. ^/
    public static Tier material(ToolTier tier) {
        return new Material(tier);
    }
    *///?}

    //? if >=1.21 && <26.1 {
    /*static Item scimitar(ToolTier tier, Item.Properties properties) {
        Tier material = material(tier);
        // Vanilla's SwordItem#createAttributes only takes whole numbers; this one makes the same modifiers.
        return new SwordItem(material, fireproofed(tier, properties).attributes(DiggerItem.createAttributes(material,
                bonus(tier, tier.scimitarDamage()), speed(ToolTier.SCIMITAR_SPEED))));
    }

    static Item pickaxe(ToolTier tier, Item.Properties properties) {
        Tier material = material(tier);
        return new PickaxeItem(material, fireproofed(tier, properties).attributes(PickaxeItem.createAttributes(material,
                PICKAXE_BONUS, speed(PICKAXE_SPEED))));
    }

    static Item hatchet(ToolTier tier, Item.Properties properties) {
        Tier material = material(tier);
        return new AxeItem(material, fireproofed(tier, properties).attributes(AxeItem.createAttributes(material,
                bonus(tier, tier.hatchetDamage()), speed(tier.hatchetSpeed()))));
    }

    static Item shovel(ToolTier tier, Item.Properties properties) {
        Tier material = material(tier);
        return new ShovelItem(material, fireproofed(tier, properties).attributes(ShovelItem.createAttributes(material,
                SHOVEL_BONUS, speed(SHOVEL_SPEED))));
    }

    static Item hoe(ToolTier tier, Item.Properties properties) {
        Tier material = material(tier);
        return new HoeItem(material, fireproofed(tier, properties).attributes(HoeItem.createAttributes(material,
                bonus(tier, BASE_DAMAGE), speed(tier.hoeSpeed()))));
    }
    *///?}
    //? if <1.21 {
    /*static Item scimitar(ToolTier tier, Item.Properties properties) {
        return new ScimitarItem(tier, fireproofed(tier, properties));
    }

    static Item pickaxe(ToolTier tier, Item.Properties properties) {
        return new PickaxeItem(material(tier), (int) PICKAXE_BONUS, speed(PICKAXE_SPEED), fireproofed(tier, properties));
    }

    static Item hatchet(ToolTier tier, Item.Properties properties) {
        return new AxeItem(material(tier), bonus(tier, tier.hatchetDamage()), speed(tier.hatchetSpeed()),
                fireproofed(tier, properties));
    }

    static Item shovel(ToolTier tier, Item.Properties properties) {
        return new ShovelItem(material(tier), SHOVEL_BONUS, speed(SHOVEL_SPEED), fireproofed(tier, properties));
    }

    static Item hoe(ToolTier tier, Item.Properties properties) {
        return new HoeItem(material(tier), (int) bonus(tier, BASE_DAMAGE), speed(tier.hoeSpeed()), fireproofed(tier, properties));
    }

    /^* A sword with fractional damage, which vanilla's constructor cannot take on 1.20.1. ^/
    private static final class ScimitarItem extends SwordItem {
        private final float damage;
        private final Multimap<Attribute, AttributeModifier> modifiers;

        ScimitarItem(ToolTier tier, Item.Properties properties) {
            super(material(tier), (int) bonus(tier, tier.scimitarDamage()), speed(ToolTier.SCIMITAR_SPEED), properties);
            damage = tier.scimitarDamage() - BASE_DAMAGE;
            modifiers = ImmutableMultimap.of(
                    Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", damage,
                            AttributeModifier.Operation.ADDITION),
                    Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                            speed(ToolTier.SCIMITAR_SPEED), AttributeModifier.Operation.ADDITION));
        }

        @Override
        public float getDamage() {
            return damage;
        }

        @Override
        public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
            return slot == EquipmentSlot.MAINHAND ? modifiers : super.getDefaultAttributeModifiers(slot);
        }
    }
    *///?}

    //? if <26.1 {
    /*private record Material(ToolTier stats) implements Tier {
        @Override
        public int getUses() {
            return stats.uses();
        }

        @Override
        public float getSpeed() {
            return stats.miningSpeed();
        }

        @Override
        public float getAttackDamageBonus() {
            return stats.damageBonus();
        }

        @Override
        public int getEnchantmentValue() {
            return stats.enchantability();
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(repairs(stats.repair()));
        }
    *///?}
        //? if >=1.21 && <26.1 {
        /*@Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return blocks("incorrect_for", stats);
        }
        *///?}
        //? if <1.21 {
        /*/^* Vanilla's harvest levels, which end at Netherite's 4. Forge sorts the tiers by its own registry instead. ^/
        @Override
        public int getLevel() {
            return switch (stats) {
                case MITHRIL -> 2;
                case ADAMANT -> 3;
                case RUNE -> 4;
                case DRAGON -> 5;
            };
        }

        /^*
         * The blocks that need at least this tier. Overrides a method that Forge adds to Tier, which common code is not
         * compiled against, so there is no @Override.
         ^/
        public TagKey<Block> getTag() {
            return blocks("needs", stats);
        }
        *///?}
    //? if <26.1 {
    /*}
    *///?}
}
