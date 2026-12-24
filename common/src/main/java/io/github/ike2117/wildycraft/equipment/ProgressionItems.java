package io.github.ike2117.wildycraft.equipment;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ArmorPiece;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.ToolTier;
import io.github.ike2117.wildycraft.equipment.ProgressionStats.Whip;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** The metals and everything made of them, with the whips and the higher melee armor, most of which has no recipe yet. */
public final class ProgressionItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.RECIPE_SERIALIZER);
    private static final List<String> MATERIALS = List.of("raw_mithril", "raw_adamantite", "raw_runite",
            "mithril_bar", "adamant_bar", "rune_bar");

    private ProgressionItems() {
    }

    /** Registers the blocks, armor materials and items, and lists them in the Creative tabs. */
    public static void register() {
        ProgressionBlocks.register();
        WildyArmorMaterials.register();
        for (String material : MATERIALS) {
            add(material, CreativeModeTabs.INGREDIENTS, Item::new);
        }
        add("kraken_tentacle", CreativeModeTabs.INGREDIENTS, properties -> new Item(properties.rarity(Rarity.RARE).fireResistant()));
        for (ToolTier tier : ToolTier.values()) {
            add(tier.id() + "_scimitar", CreativeModeTabs.COMBAT, properties -> WildyToolMaterials.scimitar(tier, properties));
            add(tier.id() + "_pickaxe", CreativeModeTabs.TOOLS_AND_UTILITIES, properties -> WildyToolMaterials.pickaxe(tier, properties));
            add(tier.id() + "_hatchet", CreativeModeTabs.TOOLS_AND_UTILITIES, properties -> WildyToolMaterials.hatchet(tier, properties));
            add(tier.id() + "_shovel", CreativeModeTabs.TOOLS_AND_UTILITIES, properties -> WildyToolMaterials.shovel(tier, properties));
            add(tier.id() + "_hoe", CreativeModeTabs.TOOLS_AND_UTILITIES, properties -> WildyToolMaterials.hoe(tier, properties));
        }
        for (Whip whip : Whip.values()) {
            add(whip.id(), CreativeModeTabs.COMBAT, properties -> new WildyWhipItem(whip, properties));
        }
        double damageScale = EquipmentSettings.armorDamageScale();
        for (ArmorPiece piece : ArmorPiece.values()) {
            add(piece.id(), CreativeModeTabs.COMBAT, properties -> new WildyArmorItem(piece, damageScale, properties));
        }
        ITEMS.register();
        SERIALIZERS.register("abyssal_tentacle", () -> AbyssalTentacleRecipe.SERIALIZER);
        SERIALIZERS.register();
    }

    private static void add(String id, ResourceKey<CreativeModeTab> tab, Function<Item.Properties, Item> factory) {
        RegistrySupplier<Item> item = ITEMS.register(id, () -> factory.apply(itemProperties(id)));
        CreativeTabRegistry.appendStack(tab, () -> new ItemStack(item.get()));
    }

    /** Item properties; from 26.1 they carry the item's registry key. */
    private static Item.Properties itemProperties(String path) {
        //? if >=26.1 {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, WildycraftMod.id(path)));
        //?} else {
        /*return new Item.Properties();
        *///?}
    }
}
