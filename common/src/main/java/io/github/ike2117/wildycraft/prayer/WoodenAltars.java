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
    private static final Map<String, RegistrySupplier<Block>> ALTARS = new LinkedHashMap<>();

    static {
        SERIALIZERS.register("prayer_altar_of_other_planks", () -> OtherPlanksAltarRecipe.SERIALIZER);
        add("spruce", () -> Blocks.SPRUCE_PLANKS);
        add("birch", () -> Blocks.BIRCH_PLANKS);
        add("jungle", () -> Blocks.JUNGLE_PLANKS);
        add("acacia", () -> Blocks.ACACIA_PLANKS);
        add("dark_oak", () -> Blocks.DARK_OAK_PLANKS);
        add("mangrove", () -> Blocks.MANGROVE_PLANKS);
        add("cherry", () -> Blocks.CHERRY_PLANKS);
        //? if >=26.1
        add("pale_oak", () -> Blocks.PALE_OAK_PLANKS);
        add("bamboo", () -> Blocks.BAMBOO_PLANKS);
        add("crimson", () -> Blocks.CRIMSON_PLANKS);
        add("warped", () -> Blocks.WARPED_PLANKS);
        GielinorWood.ALL.forEach(wood -> add(wood.name(), wood.planks));
    }

    private WoodenAltars() {
    }

    public static void register() {
        BLOCKS.register();
        ITEMS.register();
        SERIALIZERS.register();
    }

    /** All of them but the oak one, by the name of their wood. */
    public static Map<String, RegistrySupplier<Block>> all() {
        return Collections.unmodifiableMap(ALTARS);
    }

    /** An altar for other woods than those of vanilla and of this mod, which sounds and looks on maps as what it is made of. */
    public static Block copyFor(BlockBehaviour.Properties properties) {
        return new PrayerAltarBlock(PrayerAltarBlock.Tier.OAK, properties);
    }

    private static void add(String wood, Supplier<Block> planks) {
        String name = wood + "_prayer_altar";
        RegistrySupplier<Block> block = BLOCKS.register(name, () -> {
            Block made = planks.get();
            return new PrayerAltarBlock(PrayerAltarBlock.Tier.OAK, PrayerContent.altarProperties(name, made.defaultMapColor(),
                    made.defaultBlockState().getSoundType()));
        });
        RegistrySupplier<Item> item = ITEMS.register(name, () -> {
            Item.Properties properties = PrayerContent.itemProperties(name);
            //? if >=26.1
            properties.useBlockDescriptionPrefix();
            return new BlockItem(block.get(), properties);
        });
        CreativeTabRegistry.appendStack(CreativeModeTabs.FUNCTIONAL_BLOCKS, () -> new ItemStack(item.get()));
        ALTARS.put(wood, block);
    }
}
