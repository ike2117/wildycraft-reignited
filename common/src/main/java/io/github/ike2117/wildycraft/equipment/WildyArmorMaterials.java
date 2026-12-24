package io.github.ike2117.wildycraft.equipment;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ArmorLook;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ArmorPiece;
//? if >=1.21 && <26.1 {
/*import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.List;
*///?}
//? if >=1.21 {
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Holder;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
*///?}
//? if >=26.1 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
//? if >=26.1 {
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
//?} else {
/*import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
*///?}

/** The armor material of each {@link ArmorLook}, the way each Minecraft version has them. */
final class WildyArmorMaterials {
    //? if >=1.21 && <26.1 {
    /*private static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ARMOR_MATERIAL);
    private static final Map<ArmorLook, RegistrySupplier<ArmorMaterial>> BY_LOOK = registerAll();
    *///?}

    private WildyArmorMaterials() {
    }

    /** Only 1.21.1 has a registry for materials, which is filled before that of the items. */
    static void register() {
        //? if >=1.21 && <26.1 {
        /*MATERIALS.register();
        *///?}
    }

    //? if >=26.1 {
    static ArmorMaterial material(ArmorLook look) {
        // The first number multiplies vanilla's durability; every piece sets its own instead.
        return new ArmorMaterial(1, defense(look), look.enchantability(), equipSound(look), look.toughness(),
                look.knockbackResistance(), WildyToolMaterials.repairs(look.repair()),
                ResourceKey.create(EquipmentAssets.ROOT_ID, WildycraftMod.id(look.id())));
    }

    private static Map<ArmorType, Integer> defense(ArmorLook look) {
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        for (ArmorPiece piece : ArmorPiece.values()) {
            if (piece.look() == look) {
                defense.put(type(piece.slot()), piece.armor());
            }
        }
        return defense;
    }

    static ArmorType type(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorType.HELMET;
            case CHEST -> ArmorType.CHESTPLATE;
            case LEGS -> ArmorType.LEGGINGS;
            case FEET -> ArmorType.BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }
    //?} else {
    /*static ArmorItem.Type type(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ArmorItem.Type.HELMET;
            case CHEST -> ArmorItem.Type.CHESTPLATE;
            case LEGS -> ArmorItem.Type.LEGGINGS;
            case FEET -> ArmorItem.Type.BOOTS;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }
    *///?}

    //? if >=1.21 && <26.1 {
    /*static Holder<ArmorMaterial> material(ArmorLook look) {
        return BuiltInRegistries.ARMOR_MATERIAL.wrapAsHolder(BY_LOOK.get(look).get());
    }

    private static Map<ArmorLook, RegistrySupplier<ArmorMaterial>> registerAll() {
        Map<ArmorLook, RegistrySupplier<ArmorMaterial>> materials = new EnumMap<>(ArmorLook.class);
        for (ArmorLook look : ArmorLook.values()) {
            materials.put(look, MATERIALS.register(look.id(), () -> create(look)));
        }
        return Map.copyOf(materials);
    }

    private static ArmorMaterial create(ArmorLook look) {
        return new ArmorMaterial(defense(look), look.enchantability(), equipSound(look),
                () -> Ingredient.of(WildyToolMaterials.repairs(look.repair())),
                List.of(new ArmorMaterial.Layer(WildycraftMod.id(look.id()))), look.toughness(), look.knockbackResistance());
    }

    private static Map<ArmorItem.Type, Integer> defense(ArmorLook look) {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        for (ArmorPiece piece : ArmorPiece.values()) {
            if (piece.look() == look) {
                defense.put(type(piece.slot()), piece.armor());
            }
        }
        return defense;
    }
    *///?}

    //? if >=1.21 {
    private static Holder<SoundEvent> equipSound(ArmorLook look) {
        return look.fireproof() ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_IRON;
    }
    //?} else {
    /*static ArmorMaterial material(ArmorLook look) {
        return new Material(look);
    }

    private record Material(ArmorLook look) implements ArmorMaterial {
        /^* Every piece sets its own durability instead. ^/
        @Override
        public int getDurabilityForType(ArmorItem.Type type) {
            return 1;
        }

        @Override
        public int getDefenseForType(ArmorItem.Type type) {
            for (ArmorPiece piece : ArmorPiece.values()) {
                if (piece.look() == look && piece.slot() == type.getSlot()) {
                    return piece.armor();
                }
            }
            return 0;
        }

        @Override
        public int getEnchantmentValue() {
            return look.enchantability();
        }

        @Override
        public SoundEvent getEquipSound() {
            return look.fireproof() ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_IRON;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(WildyToolMaterials.repairs(look.repair()));
        }

        /^* Also where the worn textures are: {@code <namespace>:textures/models/armor/<path>_layer_<n>.png}. ^/
        @Override
        public String getName() {
            return WildycraftMod.id(look.id()).toString();
        }

        @Override
        public float getToughness() {
            return look.toughness();
        }

        @Override
        public float getKnockbackResistance() {
            return look.knockbackResistance();
        }
    }
    *///?}
}
