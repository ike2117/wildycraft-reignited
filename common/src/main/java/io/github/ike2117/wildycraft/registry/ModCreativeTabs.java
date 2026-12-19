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
    public static final ResourceKey<CreativeModeTab> SPAWN_EGGS = RegistryHelpers.vanillaCreativeTab("spawn_eggs");
    public static final ResourceKey<CreativeModeTab> FUNCTIONAL_BLOCKS = RegistryHelpers.vanillaCreativeTab("functional_blocks");

    private ModCreativeTabs() {
    }

    public static void register() {
        add(NATURAL_BLOCKS, ModItems.MITHRIL_ORE, ModItems.ADAMANTITE_ORE, ModItems.RUNITE_ORE);
        add(BUILDING_BLOCKS, ModItems.MITHRIL_BLOCK, ModItems.ADAMANT_BLOCK, ModItems.RUNE_BLOCK);
        add(INGREDIENTS, ModItems.MITHRIL_BAR, ModItems.ADAMANT_BAR, ModItems.RUNE_BAR);
        add(BUILDING_BLOCKS, ModItems.HALLOWEEN_CANDY_BOX,
                ModItems.KALPHITE_SAND,
                ModItems.KALPHITE_HIVE);
        add(INGREDIENTS, ModItems.TOOTH_HALF,
                ModItems.LOOP_HALF,
                ModItems.CRYSTAL_KEY);
        add(TOOLS_AND_UTILITIES, ModItems.CLUE_SCROLL,
                ModItems.MONSTER_EXAMINE_BOOK,
                ModItems.COOK_FOOD_TABLET,
                ModItems.PLANK_MAKE_TABLET,
                ModItems.TUNE_BANE_TABLET,
                ModItems.CURE_OTHER_TABLET,
                ModItems.CURE_ME_TABLET,
                ModItems.CURE_GROUP_TABLET,
                ModItems.FERTILE_SOIL_TABLET,
                ModItems.INSTANT_FARM_TABLET,
                ModItems.DISRUPTION_SHIELD_TABLET,
                ModItems.HEAL_OTHER_TABLET,
                ModItems.VENGEANCE_OTHER_TABLET,
                ModItems.VENGEANCE_TABLET,
                ModItems.VENGEANCE_GROUP_TABLET,
                ModItems.HEAL_GROUP_TABLET);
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
        // Stage 8: creature drops are materials; the Stage 8 armor joined ModItems.armor() above. 1.7.10 put the
        // summoning items in the Tools tab, the Druid Pouch in Miscellaneous, and the Dream Potion in Brewing.
        add(INGREDIENTS, ModItems.GREEN_DRAGONHIDE, ModItems.BLUE_DRAGONHIDE, ModItems.RED_DRAGONHIDE,
                ModItems.DRACONIC_VISAGE, ModItems.YAKHIDE, ModItems.TORTOISE_SHELL, ModItems.FROZEN_KEY_BANDOS,
                ModItems.FROZEN_KEY_ZAMORAK, ModItems.LUNAR_LEATHER, ModItems.SUQAH_HIDE, ModItems.SUQAH_TOOTH);
        add(TOOLS_AND_UTILITIES, ModItems.SPIRIT_POUCH, ModItems.SPIRIT_SHARD, ModItems.GOLD_CHARM,
                ModItems.GREEN_CHARM, ModItems.CRIMSON_CHARM, ModItems.BLUE_CHARM,
                ModItems.SPIRIT_WOLF_POUCH, ModItems.HOWL_SCROLL, ModItems.DREADFOWL_POUCH,
                ModItems.DREADFOWL_STRIKE_SCROLL, ModItems.SPIRIT_BEAVER_POUCH, ModItems.MULTICHOP_SCROLL,
                ModItems.PYRELORD_POUCH, ModItems.HEAT_PROTECTION_SCROLL, ModItems.WAR_TORTOISE_POUCH,
                ModItems.TESTUDO_SCROLL, ModItems.PACK_YAK_POUCH, ModItems.WINTER_STORAGE_SCROLL, ModItems.DRUID_POUCH);
        add(FOOD_AND_DRINKS, ModItems.DREAM_POTION);
        // Encounter blocks (stage 8): 1.7.10 put the traps in the tools tab and the Brazier and Trophy in decorations.
        add(TOOLS_AND_UTILITIES, ModItems.BOX_TRAP, ModItems.ADMIN_BOX_TRAP);
        add(FUNCTIONAL_BLOCKS, ModItems.SINGLE_MOB_SPAWNER, ModItems.BRAZIER, ModItems.TROPHY);
        add(SPAWN_EGGS, ModItems.IMP_SPAWN_EGG,
                ModItems.IMP_HUNTER_SPAWN_EGG,
                ModItems.TOP_HAT_CREEPER_SPAWN_EGG,
                ModItems.RS_GHAST_SPAWN_EGG,
                ModItems.BLACK_KNIGHT_SPAWN_EGG,
                ModItems.DARK_ARCHER_SPAWN_EGG,
                ModItems.PLAYER_KILLER_SPAWN_EGG,
                ModItems.DARK_MAGE_SPAWN_EGG,
                ModItems.MAXED_PLAYER_SPAWN_EGG,
                ModItems.ROGUE_ARCHER_SPAWN_EGG,
                ModItems.ABYSSAL_DEMON_SPAWN_EGG,
                ModItems.TORMENTED_DEMON_SPAWN_EGG,
                ModItems.DAGANNOTH_MOTHER_SPAWN_EGG,
                ModItems.GENERAL_GRAARDOR_SPAWN_EGG,
                ModItems.KRIL_TSUTSAROTH_SPAWN_EGG,
                ModItems.DELRITH_SPAWN_EGG,
                ModItems.THE_INADEQUACY_SPAWN_EGG,
                ModItems.A_DOUBT_SPAWN_EGG,
                ModItems.THE_EVERLASTING_SPAWN_EGG,
                ModItems.THE_UNTOUCHABLE_SPAWN_EGG,
                ModItems.THE_ILLUSIVE_SPAWN_EGG,
                ModItems.DAGANNOTH_SPAWN_EGG,
                ModItems.ROCK_CRAB_SPAWN_EGG,
                ModItems.BLUE_DRAGON_SPAWN_EGG,
                ModItems.YAK_SPAWN_EGG,
                ModItems.FREMENNIK_VILLAGER_SPAWN_EGG,
                ModItems.CRAWLING_HAND_SPAWN_EGG,
                ModItems.BANSHEE_SPAWN_EGG,
                ModItems.INFERNAL_MAGE_SPAWN_EGG,
                ModItems.BLOODVELD_SPAWN_EGG,
                ModItems.ABERRANT_SPECTRE_SPAWN_EGG,
                ModItems.GARGOYLE_SPAWN_EGG,
                ModItems.NECHRYAEL_SPAWN_EGG,
                ModItems.DARK_WIZARD_SPAWN_EGG,
                ModItems.SUQAH_SPAWN_EGG,
                ModItems.LUNAR_VILLAGER_SPAWN_EGG,
                ModItems.CYRISUS_SPAWN_EGG,
                ModItems.WHITE_KNIGHT_SPAWN_EGG,
                ModItems.GREEN_DRAGON_SPAWN_EGG,
                ModItems.TURTLE_SPAWN_EGG,
                ModItems.UNICORN_SPAWN_EGG,
                ModItems.CHINCHOMPA_SPAWN_EGG,
                ModItems.SCORPION_SPAWN_EGG,
                ModItems.UGTHANKI_CAMEL_SPAWN_EGG,
                ModItems.RS_MUMMY_SPAWN_EGG,
                ModItems.SCARAB_SWARM_SPAWN_EGG,
                ModItems.DESERT_WOLF_SPAWN_EGG,
                ModItems.DESERT_LIZARD_SPAWN_EGG,
                ModItems.RS_GHOUL_SPAWN_EGG,
                ModItems.WEREWOLF_SPAWN_EGG,
                ModItems.LESSER_DEMON_SPAWN_EGG,
                ModItems.GREATER_DEMON_SPAWN_EGG,
                ModItems.BLACK_DEMON_SPAWN_EGG,
                ModItems.HELLHOUND_SPAWN_EGG);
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
