package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

/** Places Wildycraft items in the vanilla creative tabs closest to their 1.7.10 tabs. */
public final class ModCreativeTabs {
    public static final ResourceKey<CreativeModeTab> BUILDING_BLOCKS = RegistryHelpers.vanillaCreativeTab("building_blocks");
    public static final ResourceKey<CreativeModeTab> NATURAL_BLOCKS = RegistryHelpers.vanillaCreativeTab("natural_blocks");
    public static final ResourceKey<CreativeModeTab> INGREDIENTS = RegistryHelpers.vanillaCreativeTab("ingredients");
    public static final ResourceKey<CreativeModeTab> TOOLS_AND_UTILITIES = RegistryHelpers.vanillaCreativeTab("tools_and_utilities");
    public static final ResourceKey<CreativeModeTab> COMBAT = RegistryHelpers.vanillaCreativeTab("combat");
    public static final ResourceKey<CreativeModeTab> FOOD_AND_DRINKS = RegistryHelpers.vanillaCreativeTab("food_and_drinks");

    private ModCreativeTabs() {
    }

    public static void register() {
        add(NATURAL_BLOCKS, ModItems.MITHRIL_ORE, ModItems.ADAMANTITE_ORE, ModItems.RUNITE_ORE);
        add(BUILDING_BLOCKS, ModItems.MITHRIL_BLOCK, ModItems.ADAMANT_BLOCK, ModItems.RUNE_BLOCK);
        add(INGREDIENTS, ModItems.MITHRIL_BAR, ModItems.ADAMANT_BAR, ModItems.RUNE_BAR);
        // Stage 3. Gielinor Farmland has no tab, as in 1.7.10.
        add(BUILDING_BLOCKS, ModItems.DENSE_STONE, ModItems.MAGIC_PLANKS);
        add(NATURAL_BLOCKS, ModItems.GIELINOR_SOIL, ModItems.GIELINOR_SAND, ModItems.ASH, ModItems.BLOOD_WOOD,
                ModItems.MAGIC_WOOD, ModItems.MAGIC_LEAVES, ModItems.MAGIC_SAPLING);
        add(INGREDIENTS, ModItems.MAGIC_STICK, ModItems.BIRDS_NEST);
        // 1.7.10 put the digging tools and hoes in the Tools tab, and weapons and armor in the Combat tab.
        add(TOOLS_AND_UTILITIES, ModItems.tools());
        add(COMBAT, ModItems.weapons());
        add(COMBAT, ModItems.armor());
        // Stage 4: magic materials, runes, and staves.
        add(INGREDIENTS, ModItems.ASTRAL_SHARDS, ModItems.ANCIENT_STAFF_PIECE);
        add(COMBAT, ModItems.runes());
        add(COMBAT, ModItems.combatStaves());
        add(TOOLS_AND_UTILITIES, ModItems.FREEZE_STAFF);
        // Stage 5: food, fishing, potions, and ranged combat.
        add(FOOD_AND_DRINKS, ModItems.foods());
        add(FOOD_AND_DRINKS, ModItems.ANTIPOISON, ModItems.SUPER_RANGING_POTION, ModItems.SUPER_MAGIC_POTION);
        add(INGREDIENTS, ModItems.FISHING_BAIT, ModItems.UNICORN_HORN, ModItems.POTATO_CACTUS, ModItems.WINE_OF_ZAMORAK,
                ModItems.RUNE_ARROWHEAD);
        add(TOOLS_AND_UTILITIES, ModItems.BAITED_FISHING_ROD);
        add(NATURAL_BLOCKS, ModItems.TAINTED_EARTH, ModItems.BASALT);
        add(TOOLS_AND_UTILITIES, ModItems.PORTAL_ACTIVATOR);
        add(COMBAT, ModItems.MAGIC_SHORT_BOW, ModItems.ZARYTE_BOW, ModItems.RUNE_ARROW, ModItems.CHINCHOMPA);
        // Stage 6: 1.7.10 kept the jewelry in its own tab; gems go with the ingredients and worn gear with combat,
        // the two plain rings included.
        add(INGREDIENTS, ModItems.jewelryIngredients());
        add(COMBAT, ModItems.accessories());
    }

    private static void add(ResourceKey<CreativeModeTab> tabKey, List<Supplier<? extends Item>> items) {
        for (Supplier<? extends Item> item : items) {
            PlatformServices.INSTANCE.addToCreativeTab(tabKey, item);
        }
    }

    @SafeVarargs
    private static void add(ResourceKey<CreativeModeTab> tabKey, Supplier<? extends ItemLike>... items) {
        for (Supplier<? extends ItemLike> item : items) {
            PlatformServices.INSTANCE.addToCreativeTab(tabKey, item);
        }
    }
}
