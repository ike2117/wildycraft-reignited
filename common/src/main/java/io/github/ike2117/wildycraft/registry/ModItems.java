package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.item.ArmorPiece;
import io.github.ike2117.wildycraft.item.BirdsNestItem;
import io.github.ike2117.wildycraft.item.EquipmentItems;
import io.github.ike2117.wildycraft.item.GraniteMaulItem;
import io.github.ike2117.wildycraft.item.KnifeItem;
import io.github.ike2117.wildycraft.item.ToolKind;
import io.github.ike2117.wildycraft.item.WildyArmorItem;
import io.github.ike2117.wildycraft.item.WildyArmorSet;
import io.github.ike2117.wildycraft.item.WildySwordItem;
import io.github.ike2117.wildycraft.item.WildyToolMaterial;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Items ported from 1.7.10 Wildycraft, including the block items of {@link ModBlocks}. */
public final class ModItems {
    // Equipment in registration order, for the creative tabs. Declared first so the item fields can add to them.
    private static final List<Supplier<? extends Item>> TOOLS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> WEAPONS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> ARMOR = new ArrayList<>();

    static {
        // Armor materials must be registered before the armor items on the versions that keep them in a registry.
        EquipmentItems.registerArmorMaterials();
    }

    public static final Supplier<BlockItem> MITHRIL_ORE = blockItem("mithril_ore", ModBlocks.MITHRIL_ORE);
    public static final Supplier<BlockItem> ADAMANTITE_ORE = blockItem("adamantite_ore", ModBlocks.ADAMANTITE_ORE);
    public static final Supplier<BlockItem> RUNITE_ORE = blockItem("runite_ore", ModBlocks.RUNITE_ORE);
    public static final Supplier<BlockItem> MITHRIL_BLOCK = blockItem("mithril_block", ModBlocks.MITHRIL_BLOCK);
    public static final Supplier<BlockItem> ADAMANT_BLOCK = blockItem("adamant_block", ModBlocks.ADAMANT_BLOCK);
    public static final Supplier<BlockItem> RUNE_BLOCK = blockItem("rune_block", ModBlocks.RUNE_BLOCK);

    // ItemRSBar: a plain 64-stack material.
    public static final Supplier<Item> MITHRIL_BAR = item("mithril_bar");
    public static final Supplier<Item> ADAMANT_BAR = item("adamant_bar");
    public static final Supplier<Item> RUNE_BAR = item("rune_bar");

    // Craftable metal equipment (Wildycraft.java#L859).
    public static final Supplier<WildySwordItem> MITHRIL_LONGSWORD = sword("mithril_longsword", WildyToolMaterial.MITHRIL);
    public static final Supplier<Item> MITHRIL_SHOVEL = tool("mithril_shovel", ToolKind.SHOVEL, WildyToolMaterial.MITHRIL);
    public static final Supplier<Item> MITHRIL_PICKAXE = tool("mithril_pickaxe", ToolKind.PICKAXE, WildyToolMaterial.MITHRIL);
    public static final Supplier<Item> MITHRIL_HATCHET = tool("mithril_hatchet", ToolKind.HATCHET, WildyToolMaterial.MITHRIL);
    public static final Supplier<Item> MITHRIL_HOE = tool("mithril_hoe", ToolKind.HOE, WildyToolMaterial.MITHRIL);
    public static final Supplier<WildyArmorItem> MITHRIL_MED_HELM = armor("mithril_med_helm", WildyArmorSet.MITHRIL, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> MITHRIL_PLATEBODY = armor("mithril_platebody", WildyArmorSet.MITHRIL, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> MITHRIL_PLATELEGS = armor("mithril_platelegs", WildyArmorSet.MITHRIL, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> MITHRIL_BOOTS = armor("mithril_boots", WildyArmorSet.MITHRIL, ArmorPiece.BOOTS);

    public static final Supplier<WildySwordItem> ADAMANT_LONGSWORD = sword("adamant_longsword", WildyToolMaterial.ADAMANT);
    public static final Supplier<Item> ADAMANT_SHOVEL = tool("adamant_shovel", ToolKind.SHOVEL, WildyToolMaterial.ADAMANT);
    public static final Supplier<Item> ADAMANT_PICKAXE = tool("adamant_pickaxe", ToolKind.PICKAXE, WildyToolMaterial.ADAMANT);
    public static final Supplier<Item> ADAMANT_HATCHET = tool("adamant_hatchet", ToolKind.HATCHET, WildyToolMaterial.ADAMANT);
    public static final Supplier<Item> ADAMANT_HOE = tool("adamant_hoe", ToolKind.HOE, WildyToolMaterial.ADAMANT);
    public static final Supplier<WildyArmorItem> ADAMANT_MED_HELM = armor("adamant_med_helm", WildyArmorSet.ADAMANT, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> ADAMANT_PLATEBODY = armor("adamant_platebody", WildyArmorSet.ADAMANT, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> ADAMANT_PLATELEGS = armor("adamant_platelegs", WildyArmorSet.ADAMANT, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> ADAMANT_BOOTS = armor("adamant_boots", WildyArmorSet.ADAMANT, ArmorPiece.BOOTS);

    public static final Supplier<WildySwordItem> RUNE_LONGSWORD = sword("rune_longsword", WildyToolMaterial.RUNE);
    public static final Supplier<Item> RUNE_SHOVEL = tool("rune_shovel", ToolKind.SHOVEL, WildyToolMaterial.RUNE);
    public static final Supplier<Item> RUNE_PICKAXE = tool("rune_pickaxe", ToolKind.PICKAXE, WildyToolMaterial.RUNE);
    public static final Supplier<Item> RUNE_HATCHET = tool("rune_hatchet", ToolKind.HATCHET, WildyToolMaterial.RUNE);
    public static final Supplier<Item> RUNE_HOE = tool("rune_hoe", ToolKind.HOE, WildyToolMaterial.RUNE);
    public static final Supplier<WildyArmorItem> RUNE_MED_HELM = armor("rune_med_helm", WildyArmorSet.RUNE, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> RUNE_PLATEBODY = armor("rune_platebody", WildyArmorSet.RUNE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> RUNE_PLATELEGS = armor("rune_platelegs", WildyArmorSet.RUNE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> RUNE_BOOTS = armor("rune_boots", WildyArmorSet.RUNE, ArmorPiece.BOOTS);

    // Trimmed and gold-trimmed rune armor: Rune stats and their own worn textures. Not craftable.
    public static final Supplier<WildyArmorItem> RUNE_MED_HELM_T = armor("rune_med_helm_t", WildyArmorSet.RUNE_TRIM, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> RUNE_PLATEBODY_T = armor("rune_platebody_t", WildyArmorSet.RUNE_TRIM, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> RUNE_PLATELEGS_T = armor("rune_platelegs_t", WildyArmorSet.RUNE_TRIM, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> RUNE_BOOTS_T = armor("rune_boots_t", WildyArmorSet.RUNE_TRIM, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> RUNE_MED_HELM_G = armor("rune_med_helm_g", WildyArmorSet.RUNE_GOLD, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> RUNE_PLATEBODY_G = armor("rune_platebody_g", WildyArmorSet.RUNE_GOLD, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> RUNE_PLATELEGS_G = armor("rune_platelegs_g", WildyArmorSet.RUNE_GOLD, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> RUNE_BOOTS_G = armor("rune_boots_g", WildyArmorSet.RUNE_GOLD, ArmorPiece.BOOTS);

    // Equipment obtained in later stages (drops, structures, treasure trails); not craftable.
    public static final Supplier<WildySwordItem> BLACK_LONGSWORD = sword("black_longsword", WildyToolMaterial.BLACK);
    public static final Supplier<WildyArmorItem> BLACK_MED_HELM = armor("black_med_helm", WildyArmorSet.BLACK, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> BLACK_PLATEBODY = armor("black_platebody", WildyArmorSet.BLACK, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> BLACK_PLATELEGS = armor("black_platelegs", WildyArmorSet.BLACK, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> BLACK_BOOTS = armor("black_boots", WildyArmorSet.BLACK, ArmorPiece.BOOTS);

    public static final Supplier<WildySwordItem> WHITE_LONGSWORD = sword("white_longsword", WildyToolMaterial.BLACK);
    public static final Supplier<WildyArmorItem> WHITE_MED_HELM = armor("white_med_helm", WildyArmorSet.WHITE, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> WHITE_PLATEBODY = armor("white_platebody", WildyArmorSet.WHITE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> WHITE_PLATELEGS = armor("white_platelegs", WildyArmorSet.WHITE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> WHITE_BOOTS = armor("white_boots", WildyArmorSet.WHITE, ArmorPiece.BOOTS);

    public static final Supplier<WildySwordItem> DRAGON_LONGSWORD = sword("dragon_longsword", WildyToolMaterial.DRAGON);
    public static final Supplier<Item> DRAGON_SHOVEL = tool("dragon_shovel", ToolKind.SHOVEL, WildyToolMaterial.DRAGON);
    public static final Supplier<Item> DRAGON_PICKAXE = tool("dragon_pickaxe", ToolKind.PICKAXE, WildyToolMaterial.DRAGON);
    public static final Supplier<Item> DRAGON_HATCHET = tool("dragon_hatchet", ToolKind.HATCHET, WildyToolMaterial.DRAGON);
    public static final Supplier<Item> DRAGON_HOE = tool("dragon_hoe", ToolKind.HOE, WildyToolMaterial.DRAGON);
    public static final Supplier<WildyArmorItem> DRAGON_MED_HELM = armor("dragon_med_helm", WildyArmorSet.DRAGON, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> DRAGON_PLATEBODY = armor("dragon_platebody", WildyArmorSet.DRAGON, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> DRAGON_PLATELEGS = armor("dragon_platelegs", WildyArmorSet.DRAGON, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> DRAGON_BOOTS = armor("dragon_boots", WildyArmorSet.DRAGON, ArmorPiece.BOOTS);

    public static final Supplier<WildyArmorItem> HELM_OF_NEITIZNOT = armor("helm_of_neitiznot", WildyArmorSet.BANDOS, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> BANDOS_CHESTPLATE = armor("bandos_chestplate", WildyArmorSet.BANDOS, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> BANDOS_TASSETS = armor("bandos_tassets", WildyArmorSet.BANDOS, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> BANDOS_BOOTS = armor("bandos_boots", WildyArmorSet.BANDOS, ArmorPiece.BOOTS);

    public static final Supplier<WildySwordItem> CHAOTIC_LONGSWORD = sword("chaotic_longsword", WildyToolMaterial.CHAOTIC);
    public static final Supplier<WildySwordItem> DRYGORE_LONGSWORD = sword("drygore_longsword", WildyToolMaterial.DRYGORE);
    public static final Supplier<WildySwordItem> PROMETHIUM_LONGSWORD = sword("promethium_longsword", WildyToolMaterial.PROMETHIUM);
    public static final Supplier<WildySwordItem> PRIMAL_LONGSWORD = sword("primal_longsword", WildyToolMaterial.PRIMAL);
    public static final Supplier<WildySwordItem> SWORD_OF_THE_ABYSS = sword("sword_of_the_abyss", WildyToolMaterial.ABYSSAL);
    public static final Supplier<WildySwordItem> ABYSSAL_WHIP = sword("abyssal_whip", WildyToolMaterial.ABYSSAL);
    public static final Supplier<WildySwordItem> FREMENNIK_BLADE = sword("fremennik_blade", WildyToolMaterial.FREMENNIK);
    public static final Supplier<WildySwordItem> KRILS_CLEAVER = sword("krils_cleaver", WildyToolMaterial.CLEAVER);
    public static final Supplier<WildySwordItem> SUQAH_CLEAVER = sword("suqah_cleaver", WildyToolMaterial.SUQAH);
    // The godsword effects live in EquipmentCombatHandler.
    public static final Supplier<WildySwordItem> BANDOS_GODSWORD = sword("bandos_godsword", WildyToolMaterial.GODSWORD);
    public static final Supplier<WildySwordItem> ZAMORAK_GODSWORD = sword("zamorak_godsword", WildyToolMaterial.GODSWORD);
    public static final Supplier<WildySwordItem> SARADOMIN_GODSWORD = sword("saradomin_godsword", WildyToolMaterial.GODSWORD);
    public static final Supplier<WildySwordItem> ARMADYL_GODSWORD = sword("armadyl_godsword", WildyToolMaterial.GODSWORD);
    public static final Supplier<GraniteMaulItem> GRANITE_MAUL = weapon("granite_maul", GraniteMaulItem::new);
    // Super Poison on hit waits for the potion effects of stage 5.
    public static final Supplier<WildySwordItem> ZAMORAKIAN_SPEAR = sword("zamorakian_spear", WildyToolMaterial.SPEAR);
    // Bane tuning, and Silverlight's and Wolfbane's effects on specific mobs, wait for the mobs of stage 8.
    public static final Supplier<WildySwordItem> BALMUNG = sword("balmung", WildyToolMaterial.BANE);
    public static final Supplier<WildySwordItem> SILVERLIGHT = sword("silverlight", WildyToolMaterial.BLACK);
    public static final Supplier<WildySwordItem> WOLFBANE_DAGGER = sword("wolfbane_dagger", WildyToolMaterial.WOLFBANE);
    // Crafted with a Magic Stick (stage 3); used up by Box Trap recipes (stage 8).
    public static final Supplier<KnifeItem> KNIFE = weapon("knife", KnifeItem::new);

    // Terrain blocks (stage 3), in 1.7.10 registration order.
    public static final Supplier<BlockItem> DENSE_STONE = blockItem("dense_stone", ModBlocks.DENSE_STONE);
    public static final Supplier<BlockItem> GIELINOR_SOIL = blockItem("gielinor_soil", ModBlocks.GIELINOR_SOIL);
    // Not in any creative tab, as in 1.7.10; tilling makes it, and it drops and picks as Gielinor Soil.
    public static final Supplier<BlockItem> GIELINOR_FARMLAND = blockItem("gielinor_farmland", ModBlocks.GIELINOR_FARMLAND);
    public static final Supplier<BlockItem> GIELINOR_SAND = blockItem("gielinor_sand", ModBlocks.GIELINOR_SAND);
    public static final Supplier<BlockItem> ASH = blockItem("ash", ModBlocks.ASH);
    public static final Supplier<BlockItem> BLOOD_WOOD = blockItem("blood_wood", ModBlocks.BLOOD_WOOD);
    public static final Supplier<BlockItem> MAGIC_WOOD = blockItem("magic_wood", ModBlocks.MAGIC_WOOD);
    public static final Supplier<BlockItem> MAGIC_LEAVES = blockItem("magic_leaves", ModBlocks.MAGIC_LEAVES);
    public static final Supplier<BlockItem> MAGIC_SAPLING = blockItem("magic_sapling", ModBlocks.MAGIC_SAPLING);
    public static final Supplier<BlockItem> MAGIC_PLANKS = blockItem("magic_planks", ModBlocks.MAGIC_PLANKS);

    // ItemGeneral: crafted from Magic Wood Planks into torches and the knife.
    public static final Supplier<Item> MAGIC_STICK = item("magic_stick");
    // A Magic Leaves drop. Its rewards include the two plain rings below; jewelry effects and recipes come in stage 6.
    public static final Supplier<BirdsNestItem> BIRDS_NEST = PlatformServices.INSTANCE.registerItem("birds_nest",
            () -> new BirdsNestItem(RegistryHelpers.itemProperties("birds_nest").stacksTo(1)));
    // ItemRing: 1-stacks without an effect of their own.
    public static final Supplier<Item> SAPPHIRE_RING = PlatformServices.INSTANCE.registerItem("sapphire_ring",
            () -> new Item(RegistryHelpers.itemProperties("sapphire_ring").stacksTo(1)));
    public static final Supplier<Item> DIAMOND_RING = PlatformServices.INSTANCE.registerItem("diamond_ring",
            () -> new Item(RegistryHelpers.itemProperties("diamond_ring").stacksTo(1)));

    private ModItems() {
    }

    /** Loads this class, which registers its items. */
    public static void register() {
    }

    /** Blocks that burn for 300 ticks in a furnace, as every Material.wood block did in 1.7.10. */
    public static final int WOOD_BURN_TIME = 300;

    /** The items that burn for {@link #WOOD_BURN_TIME}: both woods and the planks. */
    public static List<Supplier<? extends Item>> woodFuels() {
        return List.of(BLOOD_WOOD, MAGIC_WOOD, MAGIC_PLANKS);
    }

    /** Digging tools and hoes, in registration order. */
    public static List<Supplier<? extends Item>> tools() {
        return Collections.unmodifiableList(TOOLS);
    }

    /** Swords and other melee weapons, in registration order. */
    public static List<Supplier<? extends Item>> weapons() {
        return Collections.unmodifiableList(WEAPONS);
    }

    /** Armor pieces, in registration order. */
    public static List<Supplier<? extends Item>> armor() {
        return Collections.unmodifiableList(ARMOR);
    }

    private static Supplier<BlockItem> blockItem(String path, Supplier<? extends Block> block) {
        return PlatformServices.INSTANCE.registerItem(path,
                () -> new BlockItem(block.get(), RegistryHelpers.blockItemProperties(path)));
    }

    private static Supplier<Item> item(String path) {
        return PlatformServices.INSTANCE.registerItem(path, () -> new Item(RegistryHelpers.itemProperties(path)));
    }

    private static Supplier<Item> tool(String path, ToolKind kind, WildyToolMaterial material) {
        Supplier<Item> tool = PlatformServices.INSTANCE.registerItem(path,
                () -> EquipmentItems.create(kind, material, RegistryHelpers.itemProperties(path)));
        TOOLS.add(tool);
        return tool;
    }

    private static Supplier<WildySwordItem> sword(String path, WildyToolMaterial material) {
        return weapon(path, properties -> new WildySwordItem(material, properties));
    }

    private static <T extends WildySwordItem> Supplier<T> weapon(String path, Function<Item.Properties, T> factory) {
        Supplier<T> weapon = PlatformServices.INSTANCE.registerItem(path,
                () -> factory.apply(RegistryHelpers.itemProperties(path)));
        WEAPONS.add(weapon);
        return weapon;
    }

    private static Supplier<WildyArmorItem> armor(String path, WildyArmorSet set, ArmorPiece piece) {
        Supplier<WildyArmorItem> armor = PlatformServices.INSTANCE.registerItem(path,
                () -> new WildyArmorItem(set, piece, RegistryHelpers.itemProperties(path)));
        ARMOR.add(armor);
        return armor;
    }
}
