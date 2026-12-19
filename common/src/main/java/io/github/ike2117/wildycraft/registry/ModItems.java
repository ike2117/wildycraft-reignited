package io.github.ike2117.wildycraft.registry;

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
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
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
