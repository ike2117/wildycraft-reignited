package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.item.CrystalKeyItem;
import io.github.ike2117.wildycraft.item.TreasureTrailItem;
import io.github.ike2117.wildycraft.item.MonsterExamineBookItem;
import io.github.ike2117.wildycraft.item.LunarTabletItem;
import io.github.ike2117.wildycraft.item.LunarTabletType;
import static io.github.ike2117.wildycraft.item.WildyAccessoryItem.line;

import io.github.ike2117.wildycraft.effect.MobEffectRef;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.item.BaitedFishingRodItem;
import io.github.ike2117.wildycraft.item.ChinchompaItem;
import io.github.ike2117.wildycraft.item.HealingFoodItem;
import io.github.ike2117.wildycraft.item.MagicShortBowItem;
import io.github.ike2117.wildycraft.item.WildyFoods;
import io.github.ike2117.wildycraft.item.WildyPotionItem;
import io.github.ike2117.wildycraft.item.ZamorakianSpearItem;
import io.github.ike2117.wildycraft.item.ZaryteBowItem;
import io.github.ike2117.wildycraft.item.ArmorPiece;
import io.github.ike2117.wildycraft.item.WildyAccessoryItem;
import io.github.ike2117.wildycraft.item.WildyAmuletItem;
import io.github.ike2117.wildycraft.item.WildyGlovesItem;
import io.github.ike2117.wildycraft.item.WildyRingItem;
import io.github.ike2117.wildycraft.item.WildyShieldItem;
import io.github.ike2117.wildycraft.item.BirdsNestItem;
import io.github.ike2117.wildycraft.item.EquipmentItems;
import io.github.ike2117.wildycraft.item.FreezeStaffItem;
import io.github.ike2117.wildycraft.item.GraniteMaulItem;
import io.github.ike2117.wildycraft.item.KnifeItem;
import io.github.ike2117.wildycraft.item.LunarStaffItem;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.item.MagicStaffItem.StaffSpec;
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
import io.github.ike2117.wildycraft.item.PortalActivatorItem;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import io.github.ike2117.wildycraft.item.BoxTrapItem;
import io.github.ike2117.wildycraft.item.DreamPotionItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/** Items ported from 1.7.10 Wildycraft, including the block items of {@link ModBlocks}. */
public final class ModItems {
    // Equipment in registration order, for the creative tabs. Declared first so the item fields can add to them.
    private static final List<Supplier<? extends Item>> TOOLS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> WEAPONS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> ARMOR = new ArrayList<>();
    private static final List<Supplier<? extends Item>> RUNES = new ArrayList<>();
    private static final List<Supplier<? extends MagicStaffItem>> PULLING_STAVES = new ArrayList<>();
    private static final List<Supplier<? extends Item>> COMBAT_STAVES = new ArrayList<>();
    private static final List<Supplier<? extends Item>> FOODS = new ArrayList<>();
    private static final List<Supplier<? extends WildyPotionItem>> POTIONS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> JEWELRY_INGREDIENTS = new ArrayList<>();
    private static final List<Supplier<? extends Item>> ACCESSORIES = new ArrayList<>();
    /** Max damage of the Anti-Dragon Shield, the one 1.7.10 shield without durability. */
    private static final int UNBREAKABLE = 0;
    /** Max damage of the Druid Pouch; each recharge item restores 1000 per unit of its weight. */
    public static final int DRUID_POUCH_CHARGE = 25000;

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
    // Super Poison on hit (stage 5).
    public static final Supplier<ZamorakianSpearItem> ZAMORAKIAN_SPEAR = weapon("zamorakian_spear", ZamorakianSpearItem::new);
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
    public static final Supplier<BlockItem> BASALT = blockItem("basalt", ModBlocks.BASALT);
    public static final Supplier<BlockItem> TAINTED_EARTH = blockItem("tainted_earth", ModBlocks.TAINTED_EARTH);
    public static final Supplier<PortalActivatorItem> PORTAL_ACTIVATOR = PlatformServices.INSTANCE.registerItem("portal_activator",
            () -> new PortalActivatorItem(RegistryHelpers.itemProperties("portal_activator").stacksTo(1)));
    public static final Supplier<BlockItem> ASH = blockItem("ash", ModBlocks.ASH);
    public static final Supplier<BlockItem> BLOOD_WOOD = blockItem("blood_wood", ModBlocks.BLOOD_WOOD);
    public static final Supplier<BlockItem> MAGIC_WOOD = blockItem("magic_wood", ModBlocks.MAGIC_WOOD);
    public static final Supplier<BlockItem> MAGIC_LEAVES = blockItem("magic_leaves", ModBlocks.MAGIC_LEAVES);
    public static final Supplier<BlockItem> MAGIC_SAPLING = blockItem("magic_sapling", ModBlocks.MAGIC_SAPLING);
    public static final Supplier<BlockItem> MAGIC_PLANKS = blockItem("magic_planks", ModBlocks.MAGIC_PLANKS);

    public static final Supplier<BlockItem> HALLOWEEN_CANDY_BOX = blockItem("halloween_candy_box", ModBlocks.HALLOWEEN_CANDY_BOX);
    public static final Supplier<BlockItem> KALPHITE_SAND = blockItem("kalphite_sand", ModBlocks.KALPHITE_SAND);
    public static final Supplier<BlockItem> KALPHITE_HIVE = blockItem("kalphite_hive", ModBlocks.KALPHITE_HIVE);
    public static final Supplier<Item> TOOTH_HALF = item("tooth_half");
    public static final Supplier<Item> LOOP_HALF = item("loop_half");
    public static final Supplier<CrystalKeyItem> CRYSTAL_KEY = PlatformServices.INSTANCE.registerItem("crystal_key",
            () -> new CrystalKeyItem(RegistryHelpers.itemProperties("crystal_key").stacksTo(1)));
    public static final Supplier<TreasureTrailItem> CLUE_SCROLL = PlatformServices.INSTANCE.registerItem("clue_scroll",
            () -> new TreasureTrailItem(RegistryHelpers.itemProperties("clue_scroll").stacksTo(1)));
    public static final Supplier<MonsterExamineBookItem> MONSTER_EXAMINE_BOOK = PlatformServices.INSTANCE.registerItem("monster_examine_book",
            () -> new MonsterExamineBookItem(RegistryHelpers.itemProperties("monster_examine_book").stacksTo(1)));
    public static final Supplier<Item> COOK_FOOD_TABLET = item("cook_food_tablet");
    public static final Supplier<Item> PLANK_MAKE_TABLET = item("plank_make_tablet");
    public static final Supplier<Item> TUNE_BANE_TABLET = item("tune_bane_tablet");
    public static final Supplier<LunarTabletItem> CURE_OTHER_TABLET = PlatformServices.INSTANCE.registerItem("cure_other_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("cure_other_tablet"), LunarTabletType.CURE_OTHER));
    public static final Supplier<LunarTabletItem> CURE_ME_TABLET = PlatformServices.INSTANCE.registerItem("cure_me_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("cure_me_tablet"), LunarTabletType.CURE_ME));
    public static final Supplier<LunarTabletItem> CURE_GROUP_TABLET = PlatformServices.INSTANCE.registerItem("cure_group_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("cure_group_tablet"), LunarTabletType.CURE_GROUP));
    public static final Supplier<LunarTabletItem> FERTILE_SOIL_TABLET = PlatformServices.INSTANCE.registerItem("fertile_soil_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("fertile_soil_tablet"), LunarTabletType.FERTILE_SOIL));
    public static final Supplier<LunarTabletItem> INSTANT_FARM_TABLET = PlatformServices.INSTANCE.registerItem("instant_farm_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("instant_farm_tablet"), LunarTabletType.INSTANT_FARM));
    public static final Supplier<LunarTabletItem> DISRUPTION_SHIELD_TABLET = PlatformServices.INSTANCE.registerItem("disruption_shield_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("disruption_shield_tablet"), LunarTabletType.DISRUPTION_SHIELD));
    public static final Supplier<LunarTabletItem> HEAL_OTHER_TABLET = PlatformServices.INSTANCE.registerItem("heal_other_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("heal_other_tablet"), LunarTabletType.HEAL_OTHER));
    public static final Supplier<LunarTabletItem> VENGEANCE_OTHER_TABLET = PlatformServices.INSTANCE.registerItem("vengeance_other_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("vengeance_other_tablet"), LunarTabletType.VENGEANCE_OTHER));
    public static final Supplier<LunarTabletItem> VENGEANCE_TABLET = PlatformServices.INSTANCE.registerItem("vengeance_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("vengeance_tablet"), LunarTabletType.VENGEANCE));
    public static final Supplier<LunarTabletItem> VENGEANCE_GROUP_TABLET = PlatformServices.INSTANCE.registerItem("vengeance_group_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("vengeance_group_tablet"), LunarTabletType.VENGEANCE_GROUP));
    public static final Supplier<LunarTabletItem> HEAL_GROUP_TABLET = PlatformServices.INSTANCE.registerItem("heal_group_tablet",
            () -> new LunarTabletItem(RegistryHelpers.itemProperties("heal_group_tablet"), LunarTabletType.HEAL_GROUP));

    // ItemGeneral: crafted from Magic Wood Planks into torches and the knife.
    public static final Supplier<Item> MAGIC_STICK = item("magic_stick");
    // A Magic Leaves drop. Its rewards include the two plain rings below.
    public static final Supplier<BirdsNestItem> BIRDS_NEST = PlatformServices.INSTANCE.registerItem("birds_nest",
            () -> new BirdsNestItem(RegistryHelpers.itemProperties("birds_nest").stacksTo(1)));
    // ItemRing without an effect of their own; stage 6 lists them with the other rings.
    public static final Supplier<WildyRingItem> SAPPHIRE_RING = registerAccessory("sapphire_ring", 0,
            properties -> new WildyRingItem(properties, List.of()));
    public static final Supplier<WildyRingItem> DIAMOND_RING = registerAccessory("diamond_ring", 0,
            properties -> new WildyRingItem(properties, List.of()));

    // Stage 4: magic materials, runes, and staves.
    public static final Supplier<Item> ASTRAL_SHARDS = item("astral_shards");
    public static final Supplier<Item> ANCIENT_STAFF_PIECE = item("ancient_staff_piece");

    public static final Supplier<Item> AIR_RUNE = rune("air_rune");
    public static final Supplier<Item> WATER_RUNE = rune("water_rune");
    public static final Supplier<Item> EARTH_RUNE = rune("earth_rune");
    public static final Supplier<Item> FIRE_RUNE = rune("fire_rune");
    public static final Supplier<Item> BODY_RUNE = rune("body_rune");
    public static final Supplier<Item> BLOOD_RUNE = rune("blood_rune");
    public static final Supplier<Item> DEATH_RUNE = rune("death_rune");
    public static final Supplier<Item> SOUL_RUNE = rune("soul_rune");
    public static final Supplier<Item> COSMIC_RUNE = rune("cosmic_rune");
    public static final Supplier<Item> ASTRAL_RUNE = rune("astral_rune");
    public static final Supplier<Item> MIND_RUNE = rune("mind_rune");
    public static final Supplier<Item> LAW_RUNE = rune("law_rune");
    public static final Supplier<Item> NATURE_RUNE = rune("nature_rune");

    public static final Supplier<MagicStaffItem> FIRE_STAFF = staff("fire_staff", 300,
            StaffSpec.of(SpellElement.FIRE, 0.0D, 1, 0.1F, SoundEvents.FIRE_EXTINGUISH, List.of(FIRE_RUNE)));
    public static final Supplier<MagicStaffItem> ICE_STAFF = staff("ice_staff", 300,
            StaffSpec.of(SpellElement.ICE, 0.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(WATER_RUNE)));
    public static final Supplier<MagicStaffItem> AIR_STAFF = staff("air_staff", 300,
            StaffSpec.of(SpellElement.AIR, 0.0D, 1, 0.1F, SoundEvents.PLAYER_ATTACK_SWEEP, List.of(AIR_RUNE)));
    public static final Supplier<MagicStaffItem> EARTH_STAFF = staff("earth_staff", 300,
            StaffSpec.of(SpellElement.EARTH, 0.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(EARTH_RUNE)));

    public static final Supplier<MagicStaffItem> FIRE_BATTLESTAFF = staff("fire_battlestaff", 400,
            StaffSpec.of(SpellElement.FIRE, 20.0D, 1, 0.1F, SoundEvents.FIRE_EXTINGUISH, List.of(FIRE_RUNE)));
    public static final Supplier<MagicStaffItem> ICE_BATTLESTAFF = staff("ice_battlestaff", 400,
            StaffSpec.of(SpellElement.ICE, 20.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(WATER_RUNE)));
    public static final Supplier<MagicStaffItem> AIR_BATTLESTAFF = staff("air_battlestaff", 400,
            StaffSpec.of(SpellElement.AIR, 20.0D, 1, 0.1F, SoundEvents.PLAYER_ATTACK_SWEEP, List.of(AIR_RUNE)));
    public static final Supplier<MagicStaffItem> EARTH_BATTLESTAFF = staff("earth_battlestaff", 400,
            StaffSpec.of(SpellElement.EARTH, 25.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(EARTH_RUNE)));

    public static final Supplier<MagicStaffItem> MYSTIC_FIRE_STAFF = staff("mystic_fire_staff", 6000,
            StaffSpec.of(SpellElement.FIRE, 30.0D, 15, 0.8F, SoundEvents.FIRE_EXTINGUISH, List.of(FIRE_RUNE)));
    public static final Supplier<MagicStaffItem> MYSTIC_ICE_STAFF = staff("mystic_ice_staff", 6000,
            StaffSpec.of(SpellElement.ICE, 30.0D, 15, 0.8F, SoundEvents.ITEM_PICKUP, List.of(WATER_RUNE)));
    public static final Supplier<MagicStaffItem> MYSTIC_AIR_STAFF = staff("mystic_air_staff", 6000,
            StaffSpec.of(SpellElement.AIR, 30.0D, 15, 0.8F, SoundEvents.PLAYER_ATTACK_SWEEP, List.of(AIR_RUNE)));
    public static final Supplier<MagicStaffItem> MYSTIC_EARTH_STAFF = staff("mystic_earth_staff", 6000,
            StaffSpec.of(SpellElement.EARTH, 35.0D, 15, 0.8F, SoundEvents.ITEM_PICKUP, List.of(EARTH_RUNE)));

    public static final Supplier<MagicStaffItem> BODY_STAFF = staff("body_staff", 200,
            StaffSpec.of(SpellElement.WEAKEN, 0.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(BODY_RUNE, WATER_RUNE, EARTH_RUNE)));
    public static final Supplier<MagicStaffItem> DEATH_STAFF = staff("death_staff", 200,
            StaffSpec.of(SpellElement.DEATH, 15.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(DEATH_RUNE, SOUL_RUNE)));
    public static final Supplier<MagicStaffItem> BLOOD_STAFF = staff("blood_staff", 200,
            StaffSpec.of(SpellElement.BLOOD, 15.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(SOUL_RUNE, BLOOD_RUNE)));
    public static final Supplier<MagicStaffItem> ANCIENT_DEATH_STAFF = staff("ancient_death_staff", 6000,
            StaffSpec.of(SpellElement.DEATH, 30.0D, 15, 0.1F, SoundEvents.ITEM_PICKUP, List.of(SOUL_RUNE, DEATH_RUNE)));
    public static final Supplier<MagicStaffItem> ANCIENT_BLOOD_STAFF = staff("ancient_blood_staff", 6000,
            StaffSpec.of(SpellElement.BLOOD, 30.0D, 15, 0.1F, SoundEvents.ITEM_PICKUP, List.of(SOUL_RUNE, BLOOD_RUNE)));
    public static final Supplier<MagicStaffItem> POLYPORE_STAFF = staff("polypore_staff", 200,
            StaffSpec.withAlt(SpellElement.POLYPORE, 5.0D, 1, 0.1F, SoundEvents.ITEM_PICKUP, List.of(FIRE_RUNE),
                    () -> Items.BROWN_MUSHROOM, () -> Items.RED_MUSHROOM));

    public static final Supplier<LunarStaffItem> LUNAR_STAFF = lunarStaff("lunar_staff");
    public static final Supplier<FreezeStaffItem> FREEZE_STAFF = PlatformServices.INSTANCE.registerItem("freeze_staff",
            () -> new FreezeStaffItem(RegistryHelpers.itemProperties("freeze_staff")));

    // Stage 5: food, fishing, potions, and ranged combat.
    public static final Supplier<Item> RAW_UGTHANKI_MEAT = food("raw_ugthanki_meat", 3, 2.0F);
    public static final Supplier<Item> UGTHANKI_KEBAB = food("ugthanki_kebab", 8, 8.0F);
    public static final Supplier<Item> SCORPION_MEAT = food("scorpion_meat", 5, 5.0F);
    public static final Supplier<Item> RAW_HERRING = food("raw_herring", 1, 1.0F);
    public static final Supplier<HealingFoodItem> COOKED_HERRING = healingFood("cooked_herring", 2, 2.0F, 2, false);
    public static final Supplier<Item> RAW_PIKE = food("raw_pike", 1, 1.0F);
    public static final Supplier<HealingFoodItem> COOKED_PIKE = healingFood("cooked_pike", 4, 4.0F, 4, false);
    public static final Supplier<Item> RAW_CAVEFISH = food("raw_cavefish", 2, 2.0F);
    public static final Supplier<HealingFoodItem> COOKED_CAVEFISH = healingFood("cooked_cavefish", 6, 6.0F, 20, true);
    public static final Supplier<Item> RAW_YAK = food("raw_yak", 2, 2.0F);
    public static final Supplier<Item> COOKED_YAK = food("cooked_yak", 8, 8.0F);
    public static final Supplier<Item> RAW_SWORDFISH = food("raw_swordfish", 2, 2.0F);
    public static final Supplier<HealingFoodItem> COOKED_SWORDFISH = healingFood("cooked_swordfish", 4, 4.0F, 14, false);
    public static final Supplier<HealingFoodItem> SPINACH_ROLL = healingFood("spinach_roll", 1, 1.0F, 2, false);
    // Fishing Bait: 20% drop from undead mobs; one is used up per fish caught with the Baited Fishing Rod.
    public static final Supplier<Item> FISHING_BAIT = item("fishing_bait");
    public static final Supplier<BaitedFishingRodItem> BAITED_FISHING_ROD = PlatformServices.INSTANCE.registerItem(
            "baited_fishing_rod", () -> new BaitedFishingRodItem(RegistryHelpers.itemProperties("baited_fishing_rod")));
    // Potion ingredients, and the four-dose potions brewed from an Awkward Potion in a crafting grid.
    public static final Supplier<Item> UNICORN_HORN = item("unicorn_horn");
    public static final Supplier<Item> POTATO_CACTUS = item("potato_cactus");
    public static final Supplier<Item> WINE_OF_ZAMORAK = item("wine_of_zamorak");
    public static final Supplier<WildyPotionItem> ANTIPOISON = potion("antipoison", ModEffects.ANTIPOISON, 3600);
    public static final Supplier<WildyPotionItem> SUPER_RANGING_POTION = potion("super_ranging_potion", ModEffects.RANGE_BOOST, 2400);
    public static final Supplier<WildyPotionItem> SUPER_MAGIC_POTION = potion("super_magic_potion", ModEffects.MAGIC_BOOST, 2400);
    // Ranged combat.
    public static final Supplier<Item> RUNE_ARROWHEAD = item("rune_arrowhead");
    public static final Supplier<Item> RUNE_ARROW = item("rune_arrow");
    public static final Supplier<MagicShortBowItem> MAGIC_SHORT_BOW = PlatformServices.INSTANCE.registerItem(
            "magic_short_bow", () -> new MagicShortBowItem(RegistryHelpers.itemProperties("magic_short_bow")));
    // Not craftable; a later-stage drop.
    public static final Supplier<ZaryteBowItem> ZARYTE_BOW = PlatformServices.INSTANCE.registerItem(
            "zaryte_bow", () -> new ZaryteBowItem(RegistryHelpers.itemProperties("zaryte_bow")));
    public static final Supplier<ChinchompaItem> CHINCHOMPA = PlatformServices.INSTANCE.registerItem(
            "chinchompa", () -> new ChinchompaItem(RegistryHelpers.itemProperties("chinchompa")));

    // Stage 6: jewelry, gloves and shields worn in the Runescape inventory (1.7.10 tabRSJewel and the Combat tab).
    public static final Supplier<Item> SAPPHIRE = jewelryIngredient("sapphire");
    public static final Supplier<Item> SAPPHIRE_AMULET_UNSTRUNG = jewelryIngredient("sapphire_amulet_unstrung");
    public static final Supplier<Item> EMERALD_AMULET_UNSTRUNG = jewelryIngredient("emerald_amulet_unstrung");
    public static final Supplier<Item> RUBY = jewelryIngredient("ruby");
    public static final Supplier<Item> RUBY_AMULET_UNSTRUNG = jewelryIngredient("ruby_amulet_unstrung");
    public static final Supplier<Item> DIAMOND_AMULET_UNSTRUNG = jewelryIngredient("diamond_amulet_unstrung");
    public static final Supplier<Item> DRAGONSTONE = jewelryIngredient("dragonstone");
    public static final Supplier<Item> DRAGONSTONE_AMULET_UNSTRUNG = jewelryIngredient("dragonstone_amulet_unstrung");
    public static final Supplier<Item> ONYX = jewelryIngredient("onyx");
    public static final Supplier<Item> ONYX_AMULET_UNSTRUNG = jewelryIngredient("onyx_amulet_unstrung");
    public static final Supplier<Item> SALVE_CRYSTAL = jewelryIngredient("salve_crystal");
    public static final Supplier<WildyAmuletItem> SAPPHIRE_AMULET = amulet("sapphire_amulet");
    public static final Supplier<WildyAmuletItem> AMULET_OF_MAGIC = amulet("amulet_of_magic",
            line(ChatFormatting.BLUE, "magic_damage_spaced", 20));
    public static final Supplier<WildyAmuletItem> EMERALD_AMULET = amulet("emerald_amulet");
    public static final Supplier<WildyAmuletItem> AMULET_OF_DEFENCE = amulet("amulet_of_defence",
            line(ChatFormatting.BLUE, "defence_spaced", 20));
    public static final Supplier<WildyAmuletItem> RUBY_AMULET = amulet("ruby_amulet");
    public static final Supplier<WildyAmuletItem> AMULET_OF_STRENGTH = amulet("amulet_of_strength",
            line(ChatFormatting.DARK_RED, "melee_damage_spaced", 20));
    public static final Supplier<WildyAmuletItem> DIAMOND_AMULET = amulet("diamond_amulet");
    public static final Supplier<WildyAmuletItem> AMULET_OF_POWER = amulet("amulet_of_power",
            line(ChatFormatting.DARK_RED, "damage", 12),
            line(ChatFormatting.BLUE, "defence", 12));
    public static final Supplier<WildyAmuletItem> DRAGONSTONE_AMULET = amulet("dragonstone_amulet");
    public static final Supplier<WildyAmuletItem> AMULET_OF_GLORY = amulet("amulet_of_glory",
            line(ChatFormatting.DARK_RED, "damage", 15),
            line(ChatFormatting.BLUE, "defence", 15));
    public static final Supplier<WildyAmuletItem> ONYX_AMULET = amulet("onyx_amulet");
    public static final Supplier<WildyAmuletItem> AMULET_OF_FURY = amulet("amulet_of_fury",
            line(ChatFormatting.DARK_RED, "damage", 18),
            line(ChatFormatting.BLUE, "defence", 18));
    public static final Supplier<WildyAmuletItem> DIAMOND_NECKLACE = amulet("diamond_necklace");
    public static final Supplier<WildyAmuletItem> PHOENIX_NECKLACE = amulet("phoenix_necklace",
            line(ChatFormatting.GREEN, "phoenix_necklace"));
    static {
        ACCESSORIES.add(SAPPHIRE_RING);
    }
    public static final Supplier<WildyRingItem> RING_OF_RECOIL = ring("ring_of_recoil", 400,
            line(ChatFormatting.DARK_GREEN, "reflects", 10));
    public static final Supplier<WildyRingItem> EMERALD_RING = ring("emerald_ring");
    public static final Supplier<WildyRingItem> RING_OF_RANGING = ring("ring_of_ranging",
            line(ChatFormatting.DARK_GREEN, "range_damage", 8));
    public static final Supplier<WildyRingItem> RUBY_RING = ring("ruby_ring");
    public static final Supplier<WildyRingItem> RING_OF_STRENGTH = ring("ring_of_strength",
            line(ChatFormatting.DARK_RED, "melee_damage", 8));
    static {
        ACCESSORIES.add(DIAMOND_RING);
    }
    public static final Supplier<WildyRingItem> RING_OF_LIFE = ring("ring_of_life",
            line(ChatFormatting.YELLOW, "ring_of_life"));
    public static final Supplier<WildyRingItem> DRAGONSTONE_RING = ring("dragonstone_ring");
    public static final Supplier<WildyRingItem> RING_OF_WEALTH = ring("ring_of_wealth", 60,
            line(ChatFormatting.YELLOW, "ring_of_wealth.0"),
            line(ChatFormatting.YELLOW, "ring_of_wealth.1"));
    public static final Supplier<WildyRingItem> ONYX_RING = ring("onyx_ring");
    public static final Supplier<WildyRingItem> RING_OF_STONE = ring("ring_of_stone",
            line(ChatFormatting.BLUE, "defence", 15));
    public static final Supplier<WildyGlovesItem> RUNE_GLOVES = gloves("rune_gloves",
            line(ChatFormatting.BLUE, "defence", 8));
    public static final Supplier<WildyGlovesItem> ADAMANT_GLOVES = gloves("adamant_gloves",
            line(ChatFormatting.BLUE, "defence", 4));
    public static final Supplier<WildyGlovesItem> DIAMOND_GLOVES = gloves("diamond_gloves",
            line(ChatFormatting.BLUE, "defence", 6));
    public static final Supplier<WildyGlovesItem> MITHRIL_GLOVES = gloves("mithril_gloves",
            line(ChatFormatting.BLUE, "defence", 3));
    public static final Supplier<WildyGlovesItem> IRON_GLOVES = gloves("iron_gloves",
            line(ChatFormatting.BLUE, "defence", 2));
    public static final Supplier<WildyGlovesItem> RUBY_BRACELET = bracelet("ruby_bracelet");
    public static final Supplier<WildyGlovesItem> BRACELET_OF_INOCULATION = bracelet("bracelet_of_inoculation", 800,
            line(ChatFormatting.BLUE, "bracelet_of_inoculation"));
    public static final Supplier<WildyGlovesItem> DRAGONSTONE_BRACELET = bracelet("dragonstone_bracelet");
    public static final Supplier<WildyGlovesItem> COMBAT_BRACELET = bracelet("combat_bracelet", 2000,
            line(ChatFormatting.DARK_RED, "damage", 10));
    public static final Supplier<WildyGlovesItem> ONYX_BRACELET = bracelet("onyx_bracelet");
    public static final Supplier<WildyGlovesItem> REGEN_BRACELET = bracelet("regen_bracelet",
            line(ChatFormatting.GREEN, "regen_bracelet"));
    public static final Supplier<WildyShieldItem> RUNE_SHIELD = shield("rune_shield", 8000,
            line(ChatFormatting.BLUE, "defence", 33));
    public static final Supplier<WildyShieldItem> ADAMANT_SHIELD = shield("adamant_shield", 2000,
            line(ChatFormatting.BLUE, "defence", 20));
    public static final Supplier<WildyShieldItem> DIAMOND_SHIELD = shield("diamond_shield", 4000,
            line(ChatFormatting.BLUE, "defence", 25));
    public static final Supplier<WildyShieldItem> MITHRIL_SHIELD = shield("mithril_shield", 1000,
            line(ChatFormatting.BLUE, "defence", 15));
    public static final Supplier<WildyShieldItem> IRON_SHIELD = shield("iron_shield", 400,
            line(ChatFormatting.BLUE, "defence", 10));
    public static final Supplier<WildyShieldItem> WOODEN_SHIELD = shield("wooden_shield", 200,
            line(ChatFormatting.BLUE, "defence", 5));
    public static final Supplier<WildyShieldItem> ANTI_DRAGON_SHIELD = shield("anti_dragon_shield", UNBREAKABLE,
            line(ChatFormatting.BLUE, "defence", 5),
            line(ChatFormatting.GOLD, "fire_resistance", 90));
    public static final Supplier<WildyAmuletItem> SALVE_AMULET = amulet("salve_amulet",
            line(ChatFormatting.DARK_RED, "salve_amulet"));
    public static final Supplier<WildyGlovesItem> YELLOW_GLOVES = gloves("yellow_gloves");
    public static final Supplier<WildyGlovesItem> RED_GLOVES = gloves("red_gloves");
    public static final Supplier<WildyGlovesItem> PURPLE_GLOVES = gloves("purple_gloves");
    public static final Supplier<WildyGlovesItem> TEAL_GLOVES = gloves("teal_gloves");
    public static final Supplier<WildyGlovesItem> GREY_GLOVES = gloves("grey_gloves");
    public static final Supplier<WildyGlovesItem> DARK_MYSTIC_GLOVES = gloves("dark_mystic_gloves",
            line(ChatFormatting.BLUE, "magic_damage", 5),
            line(ChatFormatting.BLUE, "defence", 3));
    public static final Supplier<WildyGlovesItem> LIGHT_MYSTIC_GLOVES = gloves("light_mystic_gloves",
            line(ChatFormatting.BLUE, "magic_damage", 5),
            line(ChatFormatting.BLUE, "defence", 3));
    public static final Supplier<WildyGlovesItem> GREEN_DHIDE_VAMBRACES = gloves("green_dhide_vambraces",
            line(ChatFormatting.DARK_GREEN, "range_damage", 5),
            line(ChatFormatting.BLUE, "defence", 3));
    public static final Supplier<WildyGlovesItem> BLUE_DHIDE_VAMBRACES = gloves("blue_dhide_vambraces",
            line(ChatFormatting.DARK_GREEN, "range_damage", 6),
            line(ChatFormatting.BLUE, "defence", 4));
    public static final Supplier<WildyGlovesItem> RED_DHIDE_VAMBRACES = gloves("red_dhide_vambraces",
            line(ChatFormatting.DARK_GREEN, "range_damage", 8),
            line(ChatFormatting.BLUE, "defence", 5));
    public static final Supplier<WildyRingItem> WARRIOR_RING = ring("warrior_ring",
            line(ChatFormatting.DARK_RED, "melee_damage", 10),
            line(ChatFormatting.BLUE, "defence", 5));
    public static final Supplier<WildyRingItem> BERSERKER_RING = ring("berserker_ring",
            line(ChatFormatting.DARK_RED, "melee_damage", 20),
            line(ChatFormatting.DARK_RED, "damage_taken", 25));
    public static final Supplier<WildyRingItem> SEERS_RING = ring("seers_ring",
            line(ChatFormatting.BLUE, "magic_damage", 10),
            line(ChatFormatting.BLUE, "defence", 5));
    public static final Supplier<WildyRingItem> ARCHERS_RING = ring("archers_ring",
            line(ChatFormatting.DARK_GREEN, "range_damage", 10),
            line(ChatFormatting.BLUE, "defence", 5));
    public static final Supplier<WildyRingItem> LUNAR_RING = ring("lunar_ring",
            line(ChatFormatting.BLUE, "magic_damage", 8));
    public static final Supplier<WildyGlovesItem> LUNAR_GLOVES = gloves("lunar_gloves",
            line(ChatFormatting.BLUE, "magic_damage", 4),
            line(ChatFormatting.BLUE, "defence", 5));

    // Stage 8: creature drops, ranged and magic armor, and summoning.
    public static final Supplier<Item> GREEN_DRAGONHIDE = item("green_dragonhide");
    public static final Supplier<Item> BLUE_DRAGONHIDE = item("blue_dragonhide");
    public static final Supplier<Item> RED_DRAGONHIDE = item("red_dragonhide");
    public static final Supplier<Item> DRACONIC_VISAGE = item("draconic_visage");
    public static final Supplier<Item> YAKHIDE = item("yakhide");
    public static final Supplier<Item> TORTOISE_SHELL = item("tortoise_shell");
    public static final Supplier<Item> FROZEN_KEY_BANDOS = item("frozen_key_bandos");
    public static final Supplier<Item> FROZEN_KEY_ZAMORAK = item("frozen_key_zamorak");
    public static final Supplier<Item> LUNAR_LEATHER = item("lunar_leather");
    public static final Supplier<Item> SUQAH_HIDE = item("suqah_hide");
    public static final Supplier<Item> SUQAH_TOOTH = item("suqah_tooth");
    public static final Supplier<WildyArmorItem> GREEN_DHIDE_COIF = armor("green_dhide_coif", WildyArmorSet.GREEN_DHIDE, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> GREEN_DHIDE_BODY = armor("green_dhide_body", WildyArmorSet.GREEN_DHIDE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> GREEN_DHIDE_CHAPS = armor("green_dhide_chaps", WildyArmorSet.GREEN_DHIDE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> GREEN_DHIDE_BOOTS = armor("green_dhide_boots", WildyArmorSet.GREEN_DHIDE, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> BLUE_DHIDE_COIF = armor("blue_dhide_coif", WildyArmorSet.BLUE_DHIDE, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> BLUE_DHIDE_BODY = armor("blue_dhide_body", WildyArmorSet.BLUE_DHIDE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> BLUE_DHIDE_CHAPS = armor("blue_dhide_chaps", WildyArmorSet.BLUE_DHIDE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> BLUE_DHIDE_BOOTS = armor("blue_dhide_boots", WildyArmorSet.BLUE_DHIDE, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> RED_DHIDE_COIF = armor("red_dhide_coif", WildyArmorSet.RED_DHIDE, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> RED_DHIDE_BODY = armor("red_dhide_body", WildyArmorSet.RED_DHIDE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> RED_DHIDE_CHAPS = armor("red_dhide_chaps", WildyArmorSet.RED_DHIDE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> RED_DHIDE_BOOTS = armor("red_dhide_boots", WildyArmorSet.RED_DHIDE, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> DARK_MYSTIC_HAT = armor("dark_mystic_hat", WildyArmorSet.DARK_MYSTIC, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> DARK_MYSTIC_ROBE_TOP = armor("dark_mystic_robe_top", WildyArmorSet.DARK_MYSTIC, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> DARK_MYSTIC_ROBE_BOTTOM = armor("dark_mystic_robe_bottom", WildyArmorSet.DARK_MYSTIC, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> DARK_MYSTIC_BOOTS = armor("dark_mystic_boots", WildyArmorSet.DARK_MYSTIC, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> LIGHT_MYSTIC_HAT = armor("light_mystic_hat", WildyArmorSet.LIGHT_MYSTIC, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> LIGHT_MYSTIC_ROBE_TOP = armor("light_mystic_robe_top", WildyArmorSet.LIGHT_MYSTIC, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> LIGHT_MYSTIC_ROBE_BOTTOM = armor("light_mystic_robe_bottom", WildyArmorSet.LIGHT_MYSTIC, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> LIGHT_MYSTIC_BOOTS = armor("light_mystic_boots", WildyArmorSet.LIGHT_MYSTIC, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> YAKHIDE_TOP = armor("yakhide_top", WildyArmorSet.YAKHIDE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> YAKHIDE_LEGS = armor("yakhide_legs", WildyArmorSet.YAKHIDE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> AGILE_TOP = armor("agile_top", WildyArmorSet.AGILE, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> AGILE_LEGS = armor("agile_legs", WildyArmorSet.AGILE, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> BOOTS_OF_LIGHTNESS = armor("boots_of_lightness", WildyArmorSet.AGILE, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> SUBJUGATION_HOOD = armor("subjugation_hood", WildyArmorSet.SUBJUGATION, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> SUBJUGATION_GARB = armor("subjugation_garb", WildyArmorSet.SUBJUGATION, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> SUBJUGATION_GOWN = armor("subjugation_gown", WildyArmorSet.SUBJUGATION, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> SUBJUGATION_BOOTS = armor("subjugation_boots", WildyArmorSet.SUBJUGATION, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> MOONCLAN_HAT = armor("moonclan_hat", WildyArmorSet.MOONCLAN_HAT, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> MOONCLAN_ARMOR = armor("moonclan_armor", WildyArmorSet.MOONCLAN, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> MOONCLAN_SKIRT = armor("moonclan_skirt", WildyArmorSet.MOONCLAN, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> MOONCLAN_BOOTS = armor("moonclan_boots", WildyArmorSet.MOONCLAN, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> LUNAR_HELM = armor("lunar_helm", WildyArmorSet.LUNAR, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> LUNAR_TORSO = armor("lunar_torso", WildyArmorSet.LUNAR, ArmorPiece.CHESTPLATE);
    public static final Supplier<WildyArmorItem> LUNAR_LEGS = armor("lunar_legs", WildyArmorSet.LUNAR, ArmorPiece.LEGGINGS);
    public static final Supplier<WildyArmorItem> LUNAR_BOOTS = armor("lunar_boots", WildyArmorSet.LUNAR, ArmorPiece.BOOTS);
    public static final Supplier<WildyArmorItem> PURPLE_PARTYHAT = armor("purple_partyhat", WildyArmorSet.COSMETIC, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> TOP_HAT = armor("top_hat", WildyArmorSet.TOP_HAT, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> EARMUFFS = armor("earmuffs", WildyArmorSet.EARMUFFS, ArmorPiece.HELMET);
    public static final Supplier<WildyArmorItem> NOSEPEG = armor("nosepeg", WildyArmorSet.NOSEPEG, ArmorPiece.HELMET);
    // Recharged with seeds, mushrooms, flowers, and leaves; crafted empty (fully damaged).
    public static final Supplier<Item> DRUID_POUCH = PlatformServices.INSTANCE.registerItem("druid_pouch",
            () -> new Item(RegistryHelpers.itemProperties("druid_pouch").stacksTo(1).durability(DRUID_POUCH_CHARGE)));
    public static final Supplier<DreamPotionItem> DREAM_POTION = PlatformServices.INSTANCE.registerItem("dream_potion",
            () -> new DreamPotionItem(RegistryHelpers.itemProperties("dream_potion")));
    // Encounter blocks: the traps hold one creature each, so they do not stack.
    public static final Supplier<BoxTrapItem> BOX_TRAP = boxTrap("box_trap", ModBlocks.BOX_TRAP);
    public static final Supplier<BoxTrapItem> ADMIN_BOX_TRAP = boxTrap("admin_box_trap", ModBlocks.ADMIN_BOX_TRAP);
    public static final Supplier<BlockItem> SINGLE_MOB_SPAWNER = blockItem("single_mob_spawner", ModBlocks.SINGLE_MOB_SPAWNER);
    public static final Supplier<BlockItem> BRAZIER = blockItem("brazier", ModBlocks.BRAZIER);
    public static final Supplier<BlockItem> TROPHY = blockItem("trophy", ModBlocks.TROPHY);
    // Summoning: shards, pouches, and charms make familiar pouches, which in turn make their scrolls.
    public static final Supplier<Item> SPIRIT_POUCH = item("spirit_pouch");
    public static final Supplier<Item> SPIRIT_SHARD = item("spirit_shard");
    public static final Supplier<Item> GOLD_CHARM = item("gold_charm");
    public static final Supplier<Item> GREEN_CHARM = item("green_charm");
    public static final Supplier<Item> CRIMSON_CHARM = item("crimson_charm");
    public static final Supplier<Item> BLUE_CHARM = item("blue_charm");
    public static final Supplier<Item> SPIRIT_WOLF_POUCH = PlatformServices.INSTANCE.registerItem("spirit_wolf_pouch",
            () -> new io.github.ike2117.wildycraft.item.SummoningPouchItem(RegistryHelpers.itemProperties("spirit_wolf_pouch"), ModEntities.SPIRIT_WOLF));
    public static final Supplier<Item> HOWL_SCROLL = item("howl_scroll");
    public static final Supplier<Item> DREADFOWL_POUCH = PlatformServices.INSTANCE.registerItem("dreadfowl_pouch",
            () -> new io.github.ike2117.wildycraft.item.SummoningPouchItem(RegistryHelpers.itemProperties("dreadfowl_pouch"), ModEntities.DREADFOWL));
    public static final Supplier<Item> DREADFOWL_STRIKE_SCROLL = item("dreadfowl_strike_scroll");
    public static final Supplier<Item> SPIRIT_BEAVER_POUCH = PlatformServices.INSTANCE.registerItem("spirit_beaver_pouch",
            () -> new io.github.ike2117.wildycraft.item.SummoningPouchItem(RegistryHelpers.itemProperties("spirit_beaver_pouch"), ModEntities.SPIRIT_BEAVER));
    public static final Supplier<Item> MULTICHOP_SCROLL = item("multichop_scroll");
    public static final Supplier<Item> PYRELORD_POUCH = PlatformServices.INSTANCE.registerItem("pyrelord_pouch",
            () -> new io.github.ike2117.wildycraft.item.SummoningPouchItem(RegistryHelpers.itemProperties("pyrelord_pouch"), ModEntities.PYRELORD));
    public static final Supplier<Item> HEAT_PROTECTION_SCROLL = item("heat_protection_scroll");
    public static final Supplier<Item> WAR_TORTOISE_POUCH = PlatformServices.INSTANCE.registerItem("war_tortoise_pouch",
            () -> new io.github.ike2117.wildycraft.item.SummoningPouchItem(RegistryHelpers.itemProperties("war_tortoise_pouch"), ModEntities.WAR_TORTOISE));
    public static final Supplier<Item> TESTUDO_SCROLL = item("testudo_scroll");
    public static final Supplier<Item> PACK_YAK_POUCH = PlatformServices.INSTANCE.registerItem("pack_yak_pouch",
            () -> new io.github.ike2117.wildycraft.item.SummoningPouchItem(RegistryHelpers.itemProperties("pack_yak_pouch"), ModEntities.PACK_YAK));
    public static final Supplier<Item> WINTER_STORAGE_SCROLL = item("winter_storage_scroll");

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

    /** Runes, in registration order. */
    public static List<Supplier<? extends Item>> runes() {
        return Collections.unmodifiableList(RUNES);
    }

    /** The 18 bow-drawn staves that use pulling animations, in registration order. */
    public static List<Supplier<? extends MagicStaffItem>> pullingStaves() {
        return Collections.unmodifiableList(PULLING_STAVES);
    }

    /** The 19 combat staves (18 bow-drawn + Lunar Staff), in registration order. */
    public static List<Supplier<? extends Item>> combatStaves() {
        return Collections.unmodifiableList(COMBAT_STAVES);
    }

    /** The 14 foods, in registration order. */
    public static List<Supplier<? extends Item>> foods() {
        return Collections.unmodifiableList(FOODS);
    }

    /** The three four-dose potions, in registration order. */
    public static List<Supplier<? extends WildyPotionItem>> potions() {
        return Collections.unmodifiableList(POTIONS);
    }

    /** The 11 gems, unstrung amulets and the Salve Crystal, in registration order. */
    public static List<Supplier<? extends Item>> jewelryIngredients() {
        return Collections.unmodifiableList(JEWELRY_INGREDIENTS);
    }

    /** The 61 amulets, rings, gloves, bracelets and shields, in creative tab order. */
    public static List<Supplier<? extends Item>> accessories() {
        return Collections.unmodifiableList(ACCESSORIES);
    }

    private static Supplier<Item> jewelryIngredient(String path) {
        Supplier<Item> item = item(path);
        JEWELRY_INGREDIENTS.add(item);
        return item;
    }

    private static Supplier<WildyAmuletItem> amulet(String path, WildyAccessoryItem.Line... tooltip) {
        return accessory(path, 0, properties -> new WildyAmuletItem(properties, List.of(tooltip)));
    }

    private static Supplier<WildyRingItem> ring(String path, WildyAccessoryItem.Line... tooltip) {
        return ring(path, 0, tooltip);
    }

    private static Supplier<WildyRingItem> ring(String path, int maxDamage, WildyAccessoryItem.Line... tooltip) {
        return accessory(path, maxDamage, properties -> new WildyRingItem(properties, List.of(tooltip)));
    }

    private static Supplier<WildyGlovesItem> gloves(String path, WildyAccessoryItem.Line... tooltip) {
        return accessory(path, 0, properties -> new WildyGlovesItem(properties, false, List.of(tooltip)));
    }

    private static Supplier<WildyGlovesItem> bracelet(String path, WildyAccessoryItem.Line... tooltip) {
        return bracelet(path, 0, tooltip);
    }

    private static Supplier<WildyGlovesItem> bracelet(String path, int maxDamage, WildyAccessoryItem.Line... tooltip) {
        return accessory(path, maxDamage, properties -> new WildyGlovesItem(properties, true, List.of(tooltip)));
    }

    private static Supplier<WildyShieldItem> shield(String path, int maxDamage, WildyAccessoryItem.Line... tooltip) {
        return accessory(path, maxDamage, properties -> new WildyShieldItem(properties, List.of(tooltip)));
    }

    private static <T extends WildyAccessoryItem> Supplier<T> accessory(String path, int maxDamage,
                                                                        Function<Item.Properties, T> factory) {
        Supplier<T> item = registerAccessory(path, maxDamage, factory);
        ACCESSORIES.add(item);
        return item;
    }

    /** A 1-stack accessory, damageable when {@code maxDamage} is positive. */
    private static <T extends WildyAccessoryItem> Supplier<T> registerAccessory(String path, int maxDamage,
                                                                                Function<Item.Properties, T> factory) {
        return PlatformServices.INSTANCE.registerItem(path, () -> {
            // stacksTo before durability: 1.20.1 refuses a stack size once an item has durability.
            Item.Properties properties = RegistryHelpers.itemProperties(path).stacksTo(1);
            return factory.apply(maxDamage > 0 ? properties.durability(maxDamage) : properties);
        });
    }

    private static Supplier<Item> rune(String path) {
        Supplier<Item> item = item(path);
        RUNES.add(item);
        return item;
    }

    private static Supplier<MagicStaffItem> staff(String path, int maxDamage, StaffSpec spec) {
        Supplier<MagicStaffItem> staff = PlatformServices.INSTANCE.registerItem(path,
                () -> new MagicStaffItem(spec, maxDamage, RegistryHelpers.itemProperties(path)));
        PULLING_STAVES.add(staff);
        COMBAT_STAVES.add(staff);
        return staff;
    }

    private static Supplier<LunarStaffItem> lunarStaff(String path) {
        Supplier<LunarStaffItem> staff = PlatformServices.INSTANCE.registerItem(path,
                () -> new LunarStaffItem(RegistryHelpers.itemProperties(path)));
        COMBAT_STAVES.add(staff);
        return staff;
    }

    private static Supplier<Item> food(String path, int nutrition, float saturationModifier) {
        Supplier<Item> food = PlatformServices.INSTANCE.registerItem(path, () -> new Item(
                RegistryHelpers.itemProperties(path).food(WildyFoods.food(nutrition, saturationModifier, false))));
        FOODS.add(food);
        return food;
    }

    private static Supplier<HealingFoodItem> healingFood(String path, int nutrition, float saturationModifier,
                                                         int heal, boolean randomBuff) {
        Supplier<HealingFoodItem> food = PlatformServices.INSTANCE.registerItem(path, () -> new HealingFoodItem(
                RegistryHelpers.itemProperties(path), nutrition, saturationModifier, heal, randomBuff));
        FOODS.add(food);
        return food;
    }

    private static Supplier<WildyPotionItem> potion(String path, MobEffectRef effect, int duration) {
        Supplier<WildyPotionItem> potion = PlatformServices.INSTANCE.registerItem(path,
                () -> new WildyPotionItem(RegistryHelpers.itemProperties(path), effect, duration));
        POTIONS.add(potion);
        return potion;
    }

    private static Supplier<BoxTrapItem> boxTrap(String path, Supplier<? extends Block> block) {
        return PlatformServices.INSTANCE.registerItem(path,
                () -> new BoxTrapItem(block.get(), RegistryHelpers.blockItemProperties(path).stacksTo(1)));
    }

    private static Supplier<BlockItem> blockItem(String path, Supplier<? extends Block> block) {
        return PlatformServices.INSTANCE.registerItem(path,
                () -> new BlockItem(block.get(), RegistryHelpers.blockItemProperties(path)));
    }

    public static final Supplier<Item> RS_GHAST_SPAWN_EGG = egg("rs_ghast_spawn_egg", ModEntities.RS_GHAST, 0xffc800, 0x808080);
    public static final Supplier<Item> BLACK_KNIGHT_SPAWN_EGG = egg("black_knight_spawn_egg", ModEntities.BLACK_KNIGHT, 0x000000, 0x808080);
    public static final Supplier<Item> DARK_ARCHER_SPAWN_EGG = egg("dark_archer_spawn_egg", ModEntities.DARK_ARCHER, 0x000000, 0xff0000);
    public static final Supplier<Item> PLAYER_KILLER_SPAWN_EGG = egg("player_killer_spawn_egg", ModEntities.PLAYER_KILLER, 0x000000, 0x404040);
    public static final Supplier<Item> DARK_MAGE_SPAWN_EGG = egg("dark_mage_spawn_egg", ModEntities.DARK_MAGE, 0x808080, 0xff0000);
    public static final Supplier<Item> MAXED_PLAYER_SPAWN_EGG = egg("maxed_player_spawn_egg", ModEntities.MAXED_PLAYER, 0x404040, 0xff0000);
    public static final Supplier<Item> ROGUE_ARCHER_SPAWN_EGG = egg("rogue_archer_spawn_egg", ModEntities.ROGUE_ARCHER, 0x000000, 0x00ff00);
    public static final Supplier<Item> ABYSSAL_DEMON_SPAWN_EGG = egg("abyssal_demon_spawn_egg", ModEntities.ABYSSAL_DEMON, 0x000000, 0x404040);
    public static final Supplier<Item> TORMENTED_DEMON_SPAWN_EGG = egg("tormented_demon_spawn_egg", ModEntities.TORMENTED_DEMON, 0xff0000, 0x580000);
    public static final Supplier<Item> DAGANNOTH_MOTHER_SPAWN_EGG = egg("dagannoth_mother_spawn_egg", ModEntities.DAGANNOTH_MOTHER, 0x404040, 0x000000);
    public static final Supplier<Item> GENERAL_GRAARDOR_SPAWN_EGG = egg("general_graardor_spawn_egg", ModEntities.GENERAL_GRAARDOR, 0x627055, 0x404040);
    public static final Supplier<Item> KRIL_TSUTSAROTH_SPAWN_EGG = egg("kril_tsutsaroth_spawn_egg", ModEntities.KRIL_TSUTSAROTH, 0xFF0000, 0x6B0000);
    public static final Supplier<Item> DELRITH_SPAWN_EGG = egg("delrith_spawn_egg", ModEntities.DELRITH, 0xFF0000, 0xBE0000);
    public static final Supplier<Item> THE_INADEQUACY_SPAWN_EGG = egg("the_inadequacy_spawn_egg", ModEntities.THE_INADEQUACY, 0xFFAFAF, 0xFFFFFF);
    public static final Supplier<Item> A_DOUBT_SPAWN_EGG = egg("a_doubt_spawn_egg", ModEntities.A_DOUBT, 0xFFAFAF, 0x000000);
    public static final Supplier<Item> THE_EVERLASTING_SPAWN_EGG = egg("the_everlasting_spawn_egg", ModEntities.THE_EVERLASTING, 0xFFAFAF, 0x408080);
    public static final Supplier<Item> THE_UNTOUCHABLE_SPAWN_EGG = egg("the_untouchable_spawn_egg", ModEntities.THE_UNTOUCHABLE, 0xFFFFFF, 0x624080);
    public static final Supplier<Item> THE_ILLUSIVE_SPAWN_EGG = egg("the_illusive_spawn_egg", ModEntities.THE_ILLUSIVE, 0xFFAFAF, 0xFF0000);
    public static final Supplier<Item> DAGANNOTH_SPAWN_EGG = egg("dagannoth_spawn_egg", ModEntities.DAGANNOTH, 0x404040, 0x808080);
    public static final Supplier<Item> ROCK_CRAB_SPAWN_EGG = egg("rock_crab_spawn_egg", ModEntities.ROCK_CRAB, 0x808080, 0x404040);
    public static final Supplier<Item> BLUE_DRAGON_SPAWN_EGG = egg("blue_dragon_spawn_egg", ModEntities.BLUE_DRAGON, 0x0000ff, 0x404040);
    public static final Supplier<Item> YAK_SPAWN_EGG = egg("yak_spawn_egg", ModEntities.YAK, 0x753b1b, 0x000000);
    public static final Supplier<Item> FREMENNIK_VILLAGER_SPAWN_EGG = egg("fremennik_villager_spawn_egg", ModEntities.FREMENNIK_VILLAGER, 0x404040, 0x408080);
    public static final Supplier<Item> CRAWLING_HAND_SPAWN_EGG = egg("crawling_hand_spawn_egg", ModEntities.CRAWLING_HAND, 0x0000ff, 0xc0c0c0);
    public static final Supplier<Item> BANSHEE_SPAWN_EGG = egg("banshee_spawn_egg", ModEntities.BANSHEE, 0x404040, 0x00ff00);
    public static final Supplier<Item> INFERNAL_MAGE_SPAWN_EGG = egg("infernal_mage_spawn_egg", ModEntities.INFERNAL_MAGE, 0xff0000, 0xffff00);
    public static final Supplier<Item> BLOODVELD_SPAWN_EGG = egg("bloodveld_spawn_egg", ModEntities.BLOODVELD, 0xff0000, 0xffafaf);
    public static final Supplier<Item> ABERRANT_SPECTRE_SPAWN_EGG = egg("aberrant_spectre_spawn_egg", ModEntities.ABERRANT_SPECTRE, 0x4e6635, 0x00ff00);
    public static final Supplier<Item> GARGOYLE_SPAWN_EGG = egg("gargoyle_spawn_egg", ModEntities.GARGOYLE, 0x404040, 0xc0c0c0);
    public static final Supplier<Item> NECHRYAEL_SPAWN_EGG = egg("nechryael_spawn_egg", ModEntities.NECHRYAEL, 0x404040, 0xffafaf);
    public static final Supplier<Item> DARK_WIZARD_SPAWN_EGG = egg("dark_wizard_spawn_egg", ModEntities.DARK_WIZARD, 0xff0000, 0x000000);
    public static final Supplier<Item> SUQAH_SPAWN_EGG = egg("suqah_spawn_egg", ModEntities.SUQAH, 0x408080, 0x404040);
    public static final Supplier<Item> LUNAR_VILLAGER_SPAWN_EGG = egg("lunar_villager_spawn_egg", ModEntities.LUNAR_VILLAGER, 0xffff00, 0x00ff00);
    public static final Supplier<Item> CYRISUS_SPAWN_EGG = egg("cyrisus_spawn_egg", ModEntities.CYRISUS, 0xc0c0c0, 0x443121);
    public static final Supplier<Item> IMP_SPAWN_EGG = egg("imp_spawn_egg", ModEntities.IMP, 0x00ff00, 0xffff00);
    public static final Supplier<Item> IMP_HUNTER_SPAWN_EGG = egg("imp_hunter_spawn_egg", ModEntities.IMP_HUNTER, 0xffc800, 0xff0000);
    public static final Supplier<Item> TOP_HAT_CREEPER_SPAWN_EGG = egg("top_hat_creeper_spawn_egg", ModEntities.TOP_HAT_CREEPER, 0xc0c0c0, 0x00ff00);
    public static final Supplier<Item> WHITE_KNIGHT_SPAWN_EGG = egg("white_knight_spawn_egg", ModEntities.WHITE_KNIGHT, 0xffffff, 0x808080);
    public static final Supplier<Item> GREEN_DRAGON_SPAWN_EGG = egg("green_dragon_spawn_egg", ModEntities.GREEN_DRAGON, 0x00ff00, 0xc0c0c0);
    public static final Supplier<Item> TURTLE_SPAWN_EGG = egg("turtle_spawn_egg", ModEntities.TURTLE, 0x00ff00, 0x408080);
    public static final Supplier<Item> UNICORN_SPAWN_EGG = egg("unicorn_spawn_egg", ModEntities.UNICORN, 0xffff00, 0xffffff);
    public static final Supplier<Item> CHINCHOMPA_SPAWN_EGG = egg("chinchompa_spawn_egg", ModEntities.CHINCHOMPA, 0xff0000, 0xffffff);
    public static final Supplier<Item> SCORPION_SPAWN_EGG = egg("scorpion_spawn_egg", ModEntities.SCORPION, 0x805212, 0x000000);
    public static final Supplier<Item> UGTHANKI_CAMEL_SPAWN_EGG = egg("ugthanki_camel_spawn_egg", ModEntities.UGTHANKI_CAMEL, 0x808080, 0xffff00);
    public static final Supplier<Item> RS_MUMMY_SPAWN_EGG = egg("rs_mummy_spawn_egg", ModEntities.RS_MUMMY, 0xffff00, 0x404040);
    public static final Supplier<Item> SCARAB_SWARM_SPAWN_EGG = egg("scarab_swarm_spawn_egg", ModEntities.SCARAB_SWARM, 0x0000ff, 0x000000);
    public static final Supplier<Item> DESERT_WOLF_SPAWN_EGG = egg("desert_wolf_spawn_egg", ModEntities.DESERT_WOLF, 0xffff00, 0x443121);
    public static final Supplier<Item> DESERT_LIZARD_SPAWN_EGG = egg("desert_lizard_spawn_egg", ModEntities.DESERT_LIZARD, 0x443121, 0xffff00);
    public static final Supplier<Item> RS_GHOUL_SPAWN_EGG = egg("rs_ghoul_spawn_egg", ModEntities.RS_GHOUL, 0xffff00, 0x000000);
    public static final Supplier<Item> WEREWOLF_SPAWN_EGG = egg("werewolf_spawn_egg", ModEntities.WEREWOLF, 0x808080, 0xc0c0c0);
    public static final Supplier<Item> LESSER_DEMON_SPAWN_EGG = egg("lesser_demon_spawn_egg", ModEntities.LESSER_DEMON, 0xff0000, 0x000000);
    public static final Supplier<Item> GREATER_DEMON_SPAWN_EGG = egg("greater_demon_spawn_egg", ModEntities.GREATER_DEMON, 0xff0000, 0x8b0000);
    public static final Supplier<Item> BLACK_DEMON_SPAWN_EGG = egg("black_demon_spawn_egg", ModEntities.BLACK_DEMON, 0x000000, 0x8b0000);
    public static final Supplier<Item> HELLHOUND_SPAWN_EGG = egg("hellhound_spawn_egg", ModEntities.HELLHOUND, 0xff0000, 0xffffff);

    private static <T extends net.minecraft.world.entity.Mob> Supplier<Item> egg(String path,
            Supplier<net.minecraft.world.entity.EntityType<T>> type, int primary, int secondary) {
        return PlatformServices.INSTANCE.registerItem(path, () -> PlatformServices.INSTANCE.createSpawnEgg(
                type, primary, secondary, RegistryHelpers.itemProperties(path)));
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
