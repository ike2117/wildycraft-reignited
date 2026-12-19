package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.EnumMap;
import java.util.Map;
//? if >=1.20.5 && <1.21.2 {
/*import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.item.DiggerItem;
*///?}
//? if >=1.21.2 {
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
//?} else {
/*import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
*///?}
//? if >=1.20.5 {
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
//?}
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;

/**
 * Turns the version-neutral {@link WildyToolMaterial} and {@link WildyArmorSet} data into this Minecraft version's
 * tool and armor materials, and builds the digging tools. Materials have no repair ingredient, so only two items of
 * the same kind repair each other.
 */
public final class EquipmentItems {
    //? if >=1.21.2 {
    /** Empty item tag standing in for "no repair ingredient", which these versions express as a tag. */
    public static final TagKey<Item> UNREPAIRABLE = TagKey.create(Registries.ITEM, WildycraftMod.id("unrepairable"));
    private static final Map<WildyToolMaterial, ToolMaterial> TOOL_MATERIALS = new EnumMap<>(WildyToolMaterial.class);
    private static final Map<WildyArmorSet, ArmorMaterial> ARMOR_MATERIALS = new EnumMap<>(WildyArmorSet.class);
    //?} elif >=1.20.5 {
    /*private static final Map<WildyToolMaterial, Tier> TOOL_MATERIALS = new EnumMap<>(WildyToolMaterial.class);
    private static final Map<WildyArmorSet, Holder<ArmorMaterial>> ARMOR_MATERIALS = new EnumMap<>(WildyArmorSet.class);
    *///?} else {
    /*private static final Map<WildyToolMaterial, Tier> TOOL_MATERIALS = new EnumMap<>(WildyToolMaterial.class);
    private static final Map<WildyArmorSet, ArmorMaterial> ARMOR_MATERIALS = new EnumMap<>(WildyArmorSet.class);
    *///?}

    private EquipmentItems() {
    }

    /**
     * Registers the armor materials of the versions that keep them in a registry (1.20.5 to 1.21.1). Must run before
     * the armor items are registered; elsewhere materials are plain values and this does nothing.
     */
    public static synchronized void registerArmorMaterials() {
        //? if >=1.20.5 && <1.21.2 {
        /*for (WildyArmorSet set : WildyArmorSet.values()) {
            ARMOR_MATERIALS.computeIfAbsent(set, key -> PlatformServices.INSTANCE.registerArmorMaterial(key.assetName(),
                    () -> createArmorMaterial(key)));
        }
        *///?}
    }

    // ---- Tool materials ----

    //? if >=1.21.2 {
    public static synchronized ToolMaterial toolMaterial(WildyToolMaterial material) {
        return TOOL_MATERIALS.computeIfAbsent(material, key -> new ToolMaterial(incorrectBlocksForDrops(key.level()),
                key.uses(), key.speed(), key.attackDamageBonus(), WildyToolMaterial.ENCHANTABILITY, UNREPAIRABLE));
    }
    //?} elif >=1.20.5 {
    /*public static synchronized Tier toolMaterial(WildyToolMaterial material) {
        return TOOL_MATERIALS.computeIfAbsent(material, WildyTier::new);
    }

    private record WildyTier(WildyToolMaterial material) implements Tier {
        @Override
        public int getUses() {
            return material.uses();
        }

        @Override
        public float getSpeed() {
            return material.speed();
        }

        @Override
        public float getAttackDamageBonus() {
            return material.attackDamageBonus();
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return incorrectBlocksForDrops(material.level());
        }

        @Override
        public int getEnchantmentValue() {
            return WildyToolMaterial.ENCHANTABILITY;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }
    }
    *///?} else {
    /*public static synchronized Tier toolMaterial(WildyToolMaterial material) {
        return TOOL_MATERIALS.computeIfAbsent(material, WildyTier::new);
    }

    // Forge sorts no Wildycraft tier, so it falls back to these vanilla harvest levels like Fabric.
    private record WildyTier(WildyToolMaterial material) implements Tier {
        @Override
        public int getUses() {
            return material.uses();
        }

        @Override
        public float getSpeed() {
            return material.speed();
        }

        @Override
        public float getAttackDamageBonus() {
            return material.attackDamageBonus();
        }

        @Override
        public int getLevel() {
            return material.level();
        }

        @Override
        public int getEnchantmentValue() {
            return WildyToolMaterial.ENCHANTABILITY;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }
    }
    *///?}

    //? if >=1.20.5 {
    /** The blocks a tool of a 1.7.10 harvest level cannot harvest: 1 stone, 2 iron, 3 diamond, 4 and up netherite. */
    static TagKey<Block> incorrectBlocksForDrops(int level) {
        return switch (level) {
            case 0 -> BlockTags.INCORRECT_FOR_WOODEN_TOOL;
            case 1 -> BlockTags.INCORRECT_FOR_STONE_TOOL;
            case 2 -> BlockTags.INCORRECT_FOR_IRON_TOOL;
            case 3 -> BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            default -> BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        };
    }
    //?}

    // ---- Digging tools ----

    public static Item create(ToolKind kind, WildyToolMaterial material, Item.Properties properties) {
        float damage = kind.baseDamage(material);
        float speed = kind.attackSpeed();
        //? if >=1.21.2 {
        ToolMaterial tier = toolMaterial(material);
        return switch (kind) {
            case SWORD -> new WildySwordItem(material, properties);
            case PICKAXE -> new Item(properties.pickaxe(tier, damage, speed));
            case HATCHET -> new AxeItem(tier, damage, speed, properties);
            case SHOVEL -> new ShovelItem(tier, damage, speed, properties);
            case HOE -> new HoeItem(tier, damage, speed, properties);
        };
        //?} elif >=1.20.5 {
        /*Tier tier = toolMaterial(material);
        return switch (kind) {
            case SWORD -> new WildySwordItem(material, properties);
            case PICKAXE -> new PickaxeItem(tier, properties.attributes(DiggerItem.createAttributes(tier, damage, speed)));
            case HATCHET -> new AxeItem(tier, properties.attributes(DiggerItem.createAttributes(tier, damage, speed)));
            case SHOVEL -> new ShovelItem(tier, properties.attributes(DiggerItem.createAttributes(tier, damage, speed)));
            case HOE -> new HoeItem(tier, properties.attributes(DiggerItem.createAttributes(tier, damage, speed)));
        };
        *///?} else {
        /*Tier tier = toolMaterial(material);
        // The pickaxe, axe and hoe constructors are protected in 1.20.1.
        return switch (kind) {
            case SWORD -> new WildySwordItem(material, properties);
            case PICKAXE -> new PickaxeItem(tier, Math.round(damage), speed, properties) {
            };
            case HATCHET -> new AxeItem(tier, damage, speed, properties) {
            };
            case SHOVEL -> new ShovelItem(tier, damage, speed, properties);
            case HOE -> new HoeItem(tier, Math.round(damage), speed, properties) {
            };
        };
        *///?}
    }

    // ---- Armor materials ----

    //? if >=1.21.2 {
    public static synchronized ArmorMaterial armorMaterial(WildyArmorSet set) {
        return ARMOR_MATERIALS.computeIfAbsent(set, EquipmentItems::createArmorMaterial);
    }

    private static ArmorMaterial createArmorMaterial(WildyArmorSet set) {
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        for (ArmorPiece piece : ArmorPiece.values()) {
            defense.put(armorType(piece), set.defense(piece));
        }
        defense.put(ArmorType.BODY, set.defense(ArmorPiece.CHESTPLATE));
        return new ArmorMaterial(set.durabilityMultiplier(), defense, WildyArmorSet.ENCHANTABILITY,
                SoundEvents.ARMOR_EQUIP_GENERIC, 0.0F, 0.0F, UNREPAIRABLE,
                ResourceKey.create(EquipmentAssets.ROOT_ID, WildycraftMod.id(set.assetName())));
    }

    public static ArmorType armorType(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> ArmorType.HELMET;
            case CHESTPLATE -> ArmorType.CHESTPLATE;
            case LEGGINGS -> ArmorType.LEGGINGS;
            case BOOTS -> ArmorType.BOOTS;
        };
    }
    //?} elif >=1.20.5 {
    /*public static synchronized Holder<ArmorMaterial> armorMaterial(WildyArmorSet set) {
        Holder<ArmorMaterial> material = ARMOR_MATERIALS.get(set);
        if (material == null) {
            throw new IllegalStateException("Armor material " + set + " used before registerArmorMaterials()");
        }
        return material;
    }

    private static ArmorMaterial createArmorMaterial(WildyArmorSet set) {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorPiece piece : ArmorPiece.values()) {
            defense.put(armorType(piece), set.defense(piece));
        }
        defense.put(ArmorItem.Type.BODY, set.defense(ArmorPiece.CHESTPLATE));
        return new ArmorMaterial(defense, WildyArmorSet.ENCHANTABILITY, SoundEvents.ARMOR_EQUIP_GENERIC,
                () -> Ingredient.EMPTY, List.of(new ArmorMaterial.Layer(WildycraftMod.id(set.assetName()), "", false)),
                0.0F, 0.0F);
    }

    public static ArmorItem.Type armorType(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> ArmorItem.Type.HELMET;
            case CHESTPLATE -> ArmorItem.Type.CHESTPLATE;
            case LEGGINGS -> ArmorItem.Type.LEGGINGS;
            case BOOTS -> ArmorItem.Type.BOOTS;
        };
    }
    *///?} else {
    /*public static synchronized ArmorMaterial armorMaterial(WildyArmorSet set) {
        return ARMOR_MATERIALS.computeIfAbsent(set, WildyArmorMaterial::new);
    }

    public static ArmorItem.Type armorType(ArmorPiece piece) {
        return switch (piece) {
            case HELMET -> ArmorItem.Type.HELMET;
            case CHESTPLATE -> ArmorItem.Type.CHESTPLATE;
            case LEGGINGS -> ArmorItem.Type.LEGGINGS;
            case BOOTS -> ArmorItem.Type.BOOTS;
        };
    }

    private static ArmorPiece armorPiece(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> ArmorPiece.HELMET;
            case CHESTPLATE -> ArmorPiece.CHESTPLATE;
            case LEGGINGS -> ArmorPiece.LEGGINGS;
            case BOOTS -> ArmorPiece.BOOTS;
        };
    }

    // The name is namespaced so the worn texture is wildycraft:textures/models/armor/<set>_layer_<n>.png; Forge resolves
    // the namespace itself and the Fabric client does it in HumanoidArmorLayerMixin.
    private record WildyArmorMaterial(WildyArmorSet set) implements ArmorMaterial {
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return set.durability(armorPiece(type));
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            return set.defense(armorPiece(type));
        }

        @Override
        public int getEnchantmentValue() {
            return WildyArmorSet.ENCHANTABILITY;
        }

        @Override
        public net.minecraft.sounds.SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_GENERIC;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return WildycraftMod.MOD_ID + ":" + set.assetName();
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }
    *///?}

    /** The armor points an item adds in a slot through ordinary armor attribute modifiers. */
    public static double ordinaryDefense(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) {
            return 0.0;
        }
        //? if >=1.20.5 {
        double[] defense = {0.0};
        stack.forEachModifier(slot, (attribute, modifier) -> {
            if (attribute.equals(Attributes.ARMOR) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                defense[0] += modifier.amount();
            }
        });
        return defense[0];
        //?} else {
        /*double defense = 0.0;
        for (AttributeModifier modifier : stack.getAttributeModifiers(slot).get(Attributes.ARMOR)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                defense += modifier.getAmount();
            }
        }
        return defense;
        *///?}
    }
}
