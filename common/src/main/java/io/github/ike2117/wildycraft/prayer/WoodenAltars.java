package io.github.ike2117.wildycraft.prayer;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.block.GielinorWood;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The oak altar in every other wood of vanilla's and in Gielinor's own. They only differ in their looks and planks. Planks of
 * other mods make the oak one ({@link OtherPlanksAltarRecipe}), unless something else gives them an altar.
 * {@code tools/gielinor/woods.py} lists the same altars and writes their models and recipes.
 */
public final class WoodenAltars {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.ITEM);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.RECIPE_SERIALIZER);

    /** Altars by the name of their wood, in the order of the creative tab. */
    private static final Map<String, RegistrySupplier<Block>> ALTARS = altars();

    private WoodenAltars() {
    }

    /** The planks of every wood but oak, by its name, in the order of the creative tab: first vanilla's, then Gielinor's. */
    public static Map<String, Supplier<Block>> planks() {
        Map<String, Supplier<Block>> planks = new LinkedHashMap<>();
        planks.put("spruce", () -> Blocks.SPRUCE_PLANKS);
        planks.put("birch", () -> Blocks.BIRCH_PLANKS);
        planks.put("jungle", () -> Blocks.JUNGLE_PLANKS);
        planks.put("acacia", () -> Blocks.ACACIA_PLANKS);
        planks.put("dark_oak", () -> Blocks.DARK_OAK_PLANKS);
        planks.put("mangrove", () -> Blocks.MANGROVE_PLANKS);
        planks.put("cherry", () -> Blocks.CHERRY_PLANKS);
        //? if >=26.1
        planks.put("pale_oak", () -> Blocks.PALE_OAK_PLANKS);
        planks.put("bamboo", () -> Blocks.BAMBOO_PLANKS);
        planks.put("crimson", () -> Blocks.CRIMSON_PLANKS);
        planks.put("warped", () -> Blocks.WARPED_PLANKS);
        GielinorWood.ALL.forEach(wood -> planks.put(wood.name(), wood.planks));
        return planks;
    }

    private static Map<String, RegistrySupplier<Block>> altars() {
        Map<String, RegistrySupplier<Block>> altars = new LinkedHashMap<>();
        planks().forEach((wood, of) -> altars.put(wood, add(wood, of)));
        return Collections.unmodifiableMap(altars);
    }

    public static void register() {
        SERIALIZERS.register("prayer_altar_of_other_planks", () -> OtherPlanksAltarRecipe.SERIALIZER);
        BLOCKS.register();
        ITEMS.register();
        SERIALIZERS.register();
    }

    /** All of them but the oak one, by the name of their wood. */
    public static Map<String, RegistrySupplier<Block>> all() {
        return ALTARS;
    }

    /** An altar of some planks, which sounds and looks on maps as they do. The properties are new ones, with the block's key if it needs one. */
    public static Block of(Block planks, BlockBehaviour.Properties properties) {
        return new PrayerAltarBlock(PrayerAltarBlock.Tier.OAK, PrayerContent.altarProperties(properties, planks.defaultMapColor(),
                planks.defaultBlockState().getSoundType()));
    }

    private static RegistrySupplier<Block> add(String wood, Supplier<Block> planks) {
        String name = wood + "_prayer_altar";
        RegistrySupplier<Block> block = BLOCKS.register(name, () -> of(planks.get(), PrayerContent.blockProperties(name)));
        RegistrySupplier<Item> item = ITEMS.register(name, () -> {
            Item.Properties properties = PrayerContent.itemProperties(name);
            //? if >=26.1
            properties.useBlockDescriptionPrefix();
            return new BlockItem(block.get(), properties);
        });
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(item.get()));
        return block;
    }
}
