package wildycraft.qa;

import com.mojang.serialization.Lifecycle;
import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import io.github.ike2117.wildycraft.config.WildycraftConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.validation.DirectoryValidator;

/**
 * Runs the dedicated server's own data reload (packs, worldgen registries, tags, recipes, loot, item components) over
 * vanilla plus Wildycraft's built-in pack, without a world, then checks registries, tags, recipes, smelting, fuels and
 * loot. The reload also binds item components, which {@link KnifeChecks} and {@link NestChecks} rely on.
 */
final class Reloaded {
    private static final int ITEMS = 388;
    private static final int BLOCKS = 27;
    private static final int ENTITIES = 79;
    private static final int RECIPES = 211;
    private static final int BLOCK_LOOT_TABLES = 23;
    private static final int MOB_EFFECTS = 6;
    /** The "Wildycraft" root and the 40 achievements of 1.7.10. */
    private static final int ADVANCEMENTS = 41;

    HolderLookup.Provider lookup;
    private List<RecipeHolder<?>> recipes;
    private final TreeMap<String, Recipe<?>> wildyRecipes = new TreeMap<>();
    private final List<String> matchErrors = new ArrayList<>();

    void run(Checks checks) throws Exception {
        long items = BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        long blocks = BuiltInRegistries.BLOCK.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        long entities = BuiltInRegistries.ENTITY_TYPE.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        checks.check("registered wildycraft items", items == ITEMS, items + " (expected " + ITEMS + ")");
        checks.check("registered wildycraft blocks", blocks == BLOCKS, blocks + " (expected " + BLOCKS + ")");
        checks.check("registered wildycraft entity types", entities == ENTITIES, entities + " (expected " + ENTITIES + ")");
        long effects = BuiltInRegistries.MOB_EFFECT.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        checks.check("registered wildycraft mob effects", effects == MOB_EFFECTS, effects + " (expected " + MOB_EFFECTS + ")");

        PackRepository packs = ServerPacksSource.createPackRepository(Path.of("datapacks"), new DirectoryValidator(path -> false));
        packs.reload();
        packs.setSelected(List.of("vanilla"));
        checks.check("built-in wildycraft pack is selected with vanilla", packs.getSelectedIds().contains("wildycraft"),
                "selected=" + packs.getSelectedIds());

        ReloadableServerResources resources = reload(packs, checks);
        recipes = List.copyOf(resources.getRecipeManager().getRecipes());
        for (RecipeHolder<?> h : recipes) {
            if (h.id().identifier().getNamespace().equals("wildycraft")) {
                wildyRecipes.put(id(h), h.value());
            }
        }
        checks.check("loaded wildycraft recipes", wildyRecipes.size() == RECIPES,
                wildyRecipes.size() + " (expected " + RECIPES + ", all loaded " + recipes.size() + ")");
        List<String> blockLoot = resources.fullRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds()
                .map(k -> k.identifier().toString()).filter(s -> s.startsWith("wildycraft:blocks/")).sorted().toList();
        checks.check("loaded wildycraft block loot tables", blockLoot.size() == BLOCK_LOOT_TABLES,
                blockLoot.size() + " (expected " + BLOCK_LOOT_TABLES + ")");

        advancements(checks, resources);
        tags(checks);
        magicDamageType(checks);
        crafting(checks);
        magicCrafting(checks);
        foodRangedCrafting(checks);
        playerStateCrafting(checks);
        encounterCrafting(checks);
        rewardsCrafting(checks);
        configGatedCrafting(checks);
        smelting(checks);
        foodSmelting(checks);
        fuel(checks);
        checks.check("no crafting recipe failed to match", matchErrors.isEmpty(), matchErrors);
    }

    /** Every achievement loads as an advancement of one "Wildycraft" tree, which only the root starts. */
    private void advancements(Checks checks, ReloadableServerResources resources) {
        var manager = resources.getAdvancements();
        List<String> loaded = manager.getAllAdvancements().stream().map(h -> h.id().toString())
                .filter(id -> id.startsWith("wildycraft:")).sorted().toList();
        List<String> expected = WildyAdvancements.ALL_IDS.stream().map(id -> "wildycraft:" + id).sorted().toList();
        checks.check("loaded wildycraft advancements", loaded.equals(expected) && loaded.size() == ADVANCEMENTS,
                loaded.size() + " " + loaded);
        List<String> roots = new ArrayList<>();
        for (var node : manager.tree().roots()) {
            if (node.holder().id().getNamespace().equals("wildycraft")) roots.add(node.holder().id().toString());
        }
        var root = manager.tree().get(Identifier.fromNamespaceAndPath("wildycraft", "root"));
        List<String> unreachable = new ArrayList<>();
        for (String id : expected) {
            var node = manager.tree().get(Identifier.parse(id));
            if (node == null || node.root() != root) unreachable.add(id);
        }
        checks.check("wildycraft:root is the only wildycraft advancement root", roots.equals(List.of("wildycraft:root"))
                && unreachable.isEmpty(), "roots=" + roots + " outside the tree=" + unreachable);
        var display = root == null ? null : root.advancement().display().orElse(null);
        checks.check("wildycraft:root shows a Dense Stone tab", display != null && display.getBackground().isPresent()
                        && display.getIcon().item().value() == BuiltInRegistries.ITEM.getValue(Identifier.parse("wildycraft:dense_stone"))
                        && !display.shouldShowToast(), display);
    }

    /** The server start-up reload, as MinecraftServer does it, through ReloadableServerResources. */
    private ReloadableServerResources reload(PackRepository packs, Checks checks) throws Exception {
        try (var listing = new MultiPackResourceManager(PackType.SERVER_DATA, packs.openAllSelected())) {
            int recipeFiles = listing.listResources("recipe", id -> id.getNamespace().equals("wildycraft")).size();
            int lootFiles = listing.listResources("loot_table/blocks", id -> id.getNamespace().equals("wildycraft")).size();
            int advancementFiles = listing.listResources("advancement", id -> id.getNamespace().equals("wildycraft")).size();
            checks.check("wildycraft advancement files in the pack stack", advancementFiles == ADVANCEMENTS,
                    advancementFiles + " (expected " + ADVANCEMENTS + ")");
            checks.check("wildycraft recipe files in the pack stack", recipeFiles == RECIPES, recipeFiles + " (expected " + RECIPES + ")");
            checks.check("wildycraft block loot files in the pack stack", lootFiles == BLOCK_LOOT_TABLES,
                    lootFiles + " (expected " + BLOCK_LOOT_TABLES + ")");
        }
        var layers = RegistryLayer.createRegistryAccess();
        ReloadableServerResources resources;
        try (var rm = new MultiPackResourceManager(PackType.SERVER_DATA, packs.openAllSelected())) {
            for (var pending : TagLoader.loadTagsForExistingRegistries(rm, layers.getLayer(RegistryLayer.STATIC))) {
                pending.apply();
            }
            List<HolderLookup.RegistryLookup<?>> staticLookups = layers.getLayer(RegistryLayer.STATIC).registries()
                    .<HolderLookup.RegistryLookup<?>>map(e -> e.value()).toList();
            var worldgen = RegistryDataLoader.load(rm, staticLookups, RegistryDataLoader.WORLDGEN_REGISTRIES, Runnable::run).join();
            layers = layers.replaceFrom(RegistryLayer.WORLDGEN, worldgen);
            checks.check("worldgen registries stay Lifecycle.stable() (no experimental warning on reload)",
                    layers.compositeAccess().allRegistriesLifecycle() == Lifecycle.stable(),
                    layers.compositeAccess().allRegistriesLifecycle());
            var pendingTags = TagLoader.loadTagsForExistingRegistries(rm, layers.compositeAccess());
            resources = ReloadableServerResources.loadResources(rm, layers, pendingTags, FeatureFlags.DEFAULT_FLAGS,
                    Commands.CommandSelection.DEDICATED, PermissionSet.NO_PERMISSIONS, Runnable::run, Runnable::run).join();
            resources.updateComponentsAndStaticRegistryTags();
        }
        lookup = layers.compositeAccess();
        return resources;
    }

    private void tags(Checks checks) {
        checks.check("vanilla tags are bound", inTag(Registries.ITEM, "minecraft:planks", "minecraft:oak_planks")
                && inTag(Registries.BLOCK, "minecraft:logs", "minecraft:oak_log"), "oak in planks and logs");
        tag(checks, Registries.BLOCK, "minecraft:mineable/pickaxe", "wildycraft:rune_block", true);
        tag(checks, Registries.BLOCK, "minecraft:infiniburn_overworld", "wildycraft:brazier", true);
        tag(checks, Registries.BLOCK, "minecraft:mineable/pickaxe", "wildycraft:trophy", true);
        tag(checks, Registries.BLOCK, "minecraft:mineable/pickaxe", "wildycraft:halloween_candy_box", true);
        tag(checks, Registries.BLOCK, "minecraft:mineable/pickaxe", "wildycraft:kalphite_hive", true);
        tag(checks, Registries.BLOCK, "minecraft:mineable/shovel", "wildycraft:kalphite_sand", true);
        tag(checks, Registries.BLOCK, "minecraft:mineable/axe", "wildycraft:box_trap", true);
        tag(checks, Registries.BLOCK, "minecraft:needs_iron_tool", "wildycraft:mithril_ore", true);
        tag(checks, Registries.BLOCK, "minecraft:needs_diamond_tool", "wildycraft:runite_ore", true);
        tag(checks, Registries.ITEM, "minecraft:pickaxes", "wildycraft:rune_pickaxe", true);
        tag(checks, Registries.ITEM, "minecraft:axes", "wildycraft:rune_hatchet", true);
        tag(checks, Registries.ITEM, "minecraft:hoes", "wildycraft:rune_hoe", true);
        tag(checks, Registries.ITEM, "minecraft:shovels", "wildycraft:rune_shovel", true);
        tag(checks, Registries.ITEM, "minecraft:swords", "wildycraft:rune_longsword", true);
        tag(checks, Registries.ITEM, "minecraft:head_armor", "wildycraft:rune_med_helm", true);
        tag(checks, Registries.ITEM, "minecraft:chest_armor", "wildycraft:rune_platebody", true);
        tag(checks, Registries.ITEM, "minecraft:leg_armor", "wildycraft:rune_platelegs", true);
        tag(checks, Registries.ITEM, "minecraft:foot_armor", "wildycraft:rune_boots", true);
        tag(checks, Registries.ITEM, "wildycraft:unrepairable", "wildycraft:rune_bar", false);
        tag(checks, Registries.BLOCK, "minecraft:logs", "wildycraft:magic_wood", true);
        tag(checks, Registries.BLOCK, "minecraft:logs", "wildycraft:blood_wood", true);
        tag(checks, Registries.BLOCK, "minecraft:leaves", "wildycraft:magic_leaves", true);
        tag(checks, Registries.BLOCK, "minecraft:leaves", "wildycraft:blood_wood", false);
        tag(checks, Registries.ITEM, "minecraft:planks", "wildycraft:magic_planks", false);
        for (String crops : List.of("minecraft:supports_crops", "minecraft:grows_crops", "minecraft:supports_vegetation",
                "minecraft:supports_stem_fruit")) {
            tag(checks, Registries.BLOCK, crops, "wildycraft:gielinor_farmland", true);
        }
        for (String crops : List.of("minecraft:supports_crops", "minecraft:supports_vegetation", "minecraft:supports_stem_fruit")) {
            tag(checks, Registries.BLOCK, crops, "minecraft:farmland", true);
        }
        tag(checks, Registries.BLOCK, "minecraft:dirt", "wildycraft:gielinor_soil", true);
        tag(checks, Registries.BLOCK, "minecraft:sand", "wildycraft:gielinor_sand", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/bow", "wildycraft:fire_staff", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/bow", "wildycraft:lunar_staff", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/bow", "wildycraft:freeze_staff", false);
        tag(checks, Registries.ITEM, "minecraft:enchantable/durability", "wildycraft:fire_staff", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/durability", "wildycraft:lunar_staff", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/durability", "wildycraft:freeze_staff", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/bow", "wildycraft:magic_short_bow", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/bow", "wildycraft:zaryte_bow", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/durability", "wildycraft:magic_short_bow", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/durability", "wildycraft:baited_fishing_rod", true);
        tag(checks, Registries.ITEM, "minecraft:enchantable/durability", "wildycraft:antipoison", false);
        tag(checks, Registries.ITEM, "minecraft:enchantable/fishing", "wildycraft:baited_fishing_rod", true);
        tag(checks, Registries.ITEM, "minecraft:arrows", "wildycraft:rune_arrow", false);
        tag(checks, Registries.ITEM, "minecraft:wolf_food", "wildycraft:cooked_yak", true);
        tag(checks, Registries.ITEM, "minecraft:wolf_food", "wildycraft:raw_herring", true);
        tag(checks, Registries.ITEM, "minecraft:wolf_food", "wildycraft:spinach_roll", true);
        tag(checks, Registries.ITEM, "minecraft:wolf_food", "wildycraft:fishing_bait", false);
        tag(checks, Registries.DAMAGE_TYPE, "minecraft:bypasses_armor", "wildycraft:super_poison", true);
        checks.check("RS inventory menu", BuiltInRegistries.MENU.containsKey(id("wildycraft:rs_inventory")), "rs_inventory");
        for (String name : List.of("recoil", "vengeance")) {
            var type = lookup.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, id("wildycraft:" + name)));
            checks.check(name, type.value().msgId().equals("wildycraft." + name), type.value());
        }
        var superPoison = lookup.lookupOrThrow(Registries.DAMAGE_TYPE).get(ResourceKey.create(Registries.DAMAGE_TYPE, id("wildycraft:super_poison")));
        checks.check("damage type wildycraft:super_poison exists with msgId wildycraft.super_poison",
                superPoison.isPresent() && superPoison.get().value().msgId().equals("wildycraft.super_poison"),
                superPoison.map(h -> h.value().msgId()).orElse("missing"));
    }

    private void magicDamageType(Checks checks) {
        var types = lookup.lookupOrThrow(Registries.DAMAGE_TYPE);
        var key = ResourceKey.create(Registries.DAMAGE_TYPE, id("wildycraft:magic_blast"));
        var opt = types.get(key);
        checks.check("damage type wildycraft:magic_blast exists", opt.isPresent(), "present=" + opt.isPresent());
        if (opt.isPresent()) {
            var dt = opt.get().value();
            checks.check("magic_blast msgId is indirectMagic", dt.msgId().equals("indirectMagic"), dt.msgId());
        }
        tag(checks, Registries.DAMAGE_TYPE, "minecraft:witch_resistant_to", "wildycraft:magic_blast", true);
        tag(checks, Registries.DAMAGE_TYPE, "minecraft:bypasses_armor", "wildycraft:magic_blast", false);
        tag(checks, Registries.DAMAGE_TYPE, "minecraft:is_projectile", "wildycraft:magic_blast", false);
    }

    private void magicCrafting(Checks checks) {
        ItemStack stone = stack("minecraft:stone");
        craft(checks, "nether star + knife", grid(stack("minecraft:nether_star"), stack("wildycraft:knife")),
                "wildycraft:astral_shards", "4xwildycraft:astral_shards");
        craft(checks, "ghast tear soul rune", grid(stone, stone, stone, stone, stack("minecraft:ghast_tear"), stone, stone, stone, stone),
                "wildycraft:soul_rune", "16xwildycraft:soul_rune");
        craft(checks, "nether star soul rune", grid(stone, stone, stone, stone, stack("minecraft:nether_star"), stone, stone, stone, stone),
                "wildycraft:soul_rune_from_nether_star", "32xwildycraft:soul_rune");
        craft(checks, "blood wood blood rune", grid(stone, stone, stone, stone, stack("wildycraft:blood_wood"), stone, stone, stone, stone),
                "wildycraft:blood_rune", "15xwildycraft:blood_rune");
        craft(checks, "magic wood blood rune rejected", grid(stone, stone, stone, stone, stack("wildycraft:magic_wood"), stone, stone, stone, stone),
                null, null);
        craft(checks, "oak sapling nature rune", grid(stone, stone, stone, stone, stack("minecraft:oak_sapling"), stone, stone, stone, stone),
                "wildycraft:nature_rune", "4xwildycraft:nature_rune");
        craft(checks, "astral shards astral rune", grid(stone, stone, stone, stone, stack("wildycraft:astral_shards"), stone, stone, stone, stone),
                "wildycraft:astral_rune", "8xwildycraft:astral_rune");
        craft(checks, "quartz astral rune disabled by default", grid(stone, stone, stone, stone, stack("minecraft:quartz"), stone, stone, stone, stone),
                null, null);
        ItemStack pearl = stack("minecraft:ender_pearl");
        ItemStack stick = stack("minecraft:stick");
        craft(checks, "fire staff", grid(pearl, stack("wildycraft:fire_rune"), pearl, null, stick, null, null, stick, null),
                "wildycraft:fire_staff", "1xwildycraft:fire_staff");
        craft(checks, "fire battlestaff", grid(null, stack("wildycraft:fire_staff"), null, null, stack("minecraft:blaze_rod"), null, null, stack("minecraft:blaze_rod"), null),
                "wildycraft:fire_battlestaff", "1xwildycraft:fire_battlestaff");
        craft(checks, "mystic fire staff", grid(stack("minecraft:diamond"), stack("wildycraft:fire_battlestaff"), stack("minecraft:diamond"),
                stack("minecraft:gold_ingot"), stack("minecraft:gold_ingot"), stack("minecraft:gold_ingot"),
                stack("minecraft:gold_ingot"), stack("minecraft:gold_ingot"), stack("minecraft:gold_ingot")),
                "wildycraft:mystic_fire_staff", "1xwildycraft:mystic_fire_staff");
        craft(checks, "blood staff from death staff", grid(stack("wildycraft:death_staff"), stack("wildycraft:blood_rune")),
                "wildycraft:blood_staff_from_death_staff", "1xwildycraft:blood_staff");
        craft(checks, "death staff from blood staff", grid(stack("wildycraft:blood_staff"), stack("wildycraft:death_rune")),
                "wildycraft:death_staff_from_blood_staff", "1xwildycraft:death_staff");
        craft(checks, "ancient death staff", grid(null, stack("wildycraft:death_staff"), null,
                null, stack("wildycraft:ancient_staff_piece"), null, null, stack("wildycraft:ancient_staff_piece"), null),
                "wildycraft:ancient_death_staff", "1xwildycraft:ancient_death_staff");
        ItemStack bm = stack("minecraft:brown_mushroom");
        craft(checks, "polypore staff", grid(pearl, stack("wildycraft:fire_rune"), pearl, bm, stack("minecraft:diamond"), bm, bm, stick, bm),
                "wildycraft:polypore_staff", "1xwildycraft:polypore_staff");
        ItemStack wr = stack("wildycraft:water_rune");
        craft(checks, "freeze staff", grid(wr, stack("wildycraft:ice_staff"), wr, wr, stack("minecraft:diamond"), wr, wr, stack("minecraft:blaze_rod"), wr),
                "wildycraft:freeze_staff", "1xwildycraft:freeze_staff");
    }

    private void playerStateCrafting(Checks checks) {
        ItemStack gold = stack("minecraft:gold_ingot");
        ItemStack leather = stack("minecraft:leather");
        ItemStack bar = stack("wildycraft:rune_bar");
        ItemStack plank = stack("minecraft:oak_planks");
        craft(checks, "sapphire ring", grid(stack("wildycraft:sapphire"), null, null, gold), "wildycraft:sapphire_ring", "1xwildycraft:sapphire_ring");
        craft(checks, "lapis disabled", grid(stack("minecraft:lapis_lazuli"), null, null, gold), null, null);
        craft(checks, "gloves", grid(bar, leather, leather, bar, leather, leather, leather, leather, leather), "wildycraft:rune_gloves", "1xwildycraft:rune_gloves");
        craft(checks, "shield", grid(bar, bar, bar, plank, plank, plank), "wildycraft:rune_shield", "1xwildycraft:rune_shield");
        ItemStack lapis = stack("minecraft:lapis_lazuli");
        craft(checks, "lapis amulet disabled", grid(gold, gold, gold, gold, lapis, gold, gold, gold, gold), null, null);
        ItemStack string = stack("minecraft:string");
        craft(checks, "string amulet", grid(string, string, string, string, null, string, null,
                stack("wildycraft:sapphire_amulet_unstrung")), "wildycraft:sapphire_amulet", "1xwildycraft:sapphire_amulet");
        ItemStack water = stack("wildycraft:water_rune");
        craft(checks, "enchant amulet", grid(water, water, water, water, stack("wildycraft:cosmic_rune"),
                water, water, stack("wildycraft:sapphire_amulet"), water), "wildycraft:amulet_of_magic", "1xwildycraft:amulet_of_magic");
    }

    private void encounterCrafting(Checks checks) {
        ItemStack string = stack("minecraft:string");
        ItemStack stick = stack("minecraft:stick");
        ItemStack plank = stack("minecraft:oak_planks");
        craft(checks, "box trap", grid(string, stick, stack("minecraft:cobblestone"), plank, plank, plank, stick, plank, stick),
                "wildycraft:box_trap", "1xwildycraft:box_trap");
        ItemStack knife = stack("wildycraft:knife");
        CraftingInput unpack = grid(stack("wildycraft:box_trap"), knife);
        craft(checks, "box trap with knife", unpack, "wildycraft:box_trap_from_knife", "1xwildycraft:box_trap");
        if (wildyRecipes.get("wildycraft:box_trap_from_knife") instanceof CraftingRecipe recipe) {
            List<String> left = recipe.getRemainingItems(unpack).stream().filter(s -> !s.isEmpty())
                    .map(s -> describe(s) + "@" + s.getDamageValue()).toList();
            checks.check("box trap with knife leaves a damaged knife", left.equals(List.of("1xwildycraft:knife@1")), left);
        }
        ItemStack rune = stack("wildycraft:rune_block");
        craft(checks, "admin box trap", grid(rune, rune, rune, rune, stack("wildycraft:box_trap"), rune, rune, rune, rune),
                "wildycraft:admin_box_trap", "1xwildycraft:admin_box_trap");
    }

    private void rewardsCrafting(Checks checks) {
        craft(checks, "crystal key", grid(stack("wildycraft:tooth_half"), stack("wildycraft:loop_half")),
                "wildycraft:crystal_key", "1xwildycraft:crystal_key");
        ItemStack nr = stack("minecraft:netherrack");
        craft(checks, "halloween candy box", grid(nr, nr, nr, nr, stack("minecraft:pumpkin"), nr, nr, nr, nr),
                "wildycraft:halloween_candy_box", "1xwildycraft:halloween_candy_box");
        ItemStack cosmic = stack("wildycraft:cosmic_rune");
        ItemStack astral = stack("wildycraft:astral_rune");
        ItemStack mind = stack("wildycraft:mind_rune");
        craft(checks, "cure me tablet", grid(null, astral, null, cosmic, astral, cosmic),
                "wildycraft:cure_me_tablet", "1xwildycraft:cure_me_tablet");
        ItemStack earth = stack("wildycraft:earth_rune");
        craft(checks, "fertile soil tablet", grid(earth, stack("wildycraft:nature_rune"), earth,
                earth, astral, earth, earth, earth, earth),
                "wildycraft:fertile_soil_tablet", "4xwildycraft:fertile_soil_tablet");
        ItemStack body = stack("wildycraft:body_rune");
        ItemStack blood = stack("wildycraft:blood_rune");
        craft(checks, "disruption shield tablet", grid(blood, blood, blood, body, astral, body, body, body, body),
                "wildycraft:disruption_shield_tablet", "1xwildycraft:disruption_shield_tablet");
        ItemStack death = stack("wildycraft:death_rune");
        craft(checks, "vengeance tablet", grid(death, astral, death, death, astral, death, earth, earth, earth),
                "wildycraft:vengeance_tablet", "1xwildycraft:vengeance_tablet");
        craft(checks, "monster examine book", grid(cosmic, astral, mind, stack("minecraft:book")),
                "wildycraft:monster_examine_book", "1xwildycraft:monster_examine_book");
    }

    private void foodRangedCrafting(Checks checks) {
        ItemStack stick = stack("wildycraft:magic_stick");
        ItemStack string = stack("minecraft:string");
        craft(checks, "baited fishing rod", grid(null, null, stick, null, stick, string, stick, null, string),
                "wildycraft:baited_fishing_rod", "1xwildycraft:baited_fishing_rod");
        craft(checks, "rune bar arrowheads", grid(stack("wildycraft:rune_bar")), "wildycraft:rune_arrowhead", "4xwildycraft:rune_arrowhead");
        craft(checks, "rune arrows", grid(stack("wildycraft:rune_arrowhead"), null, null, stick, null, null, stack("minecraft:feather")),
                "wildycraft:rune_arrow", "4xwildycraft:rune_arrow");
        craft(checks, "magic short bow", grid(null, stick, string, stick, null, string, null, stick, string),
                "wildycraft:magic_short_bow", "1xwildycraft:magic_short_bow");
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        CraftingInput antipoison = grid(awkward, stack("wildycraft:unicorn_horn"), stack("minecraft:milk_bucket"));
        craft(checks, "antipoison from awkward potion", antipoison, "wildycraft:antipoison", "1xwildycraft:antipoison");
        if (wildyRecipes.get("wildycraft:antipoison") instanceof CraftingRecipe recipe) {
            List<String> left = recipe.getRemainingItems(antipoison).stream().filter(s -> !s.isEmpty()).map(Reloaded::describe).toList();
            checks.check("antipoison leaves the milk bucket's empty bucket", left.equals(List.of("1xminecraft:bucket")), left);
        }
        craft(checks, "antipoison from water bottle rejected",
                grid(water, stack("wildycraft:unicorn_horn"), stack("minecraft:milk_bucket")), null, null);
        craft(checks, "super ranging potion", grid(awkward, stack("wildycraft:wine_of_zamorak")),
                "wildycraft:super_ranging_potion", "1xwildycraft:super_ranging_potion");
        craft(checks, "super magic potion", grid(stack("wildycraft:potato_cactus"), awkward),
                "wildycraft:super_magic_potion", "1xwildycraft:super_magic_potion");
        craft(checks, "super magic potion from water bottle rejected", grid(stack("wildycraft:potato_cactus"), water), null, null);
    }

    private void foodSmelting(Checks checks) {
        String[][] pairs = {{"raw_ugthanki_meat", "ugthanki_kebab"}, {"raw_herring", "cooked_herring"}, {"raw_pike", "cooked_pike"},
                {"raw_cavefish", "cooked_cavefish"}, {"raw_swordfish", "cooked_swordfish"}, {"raw_yak", "cooked_yak"}};
        for (String[] pair : pairs) {
            List<String> found = smeltingFor(stack("wildycraft:" + pair[0]));
            String want = "wildycraft:" + pair[1] + "_from_smelting->1xwildycraft:" + pair[1];
            checks.check("smelt " + pair[0] + " -> " + pair[1], found.equals(List.of(want)), found);
            if (wildyRecipes.get("wildycraft:" + pair[1] + "_from_smelting") instanceof SmeltingRecipe recipe) {
                checks.check(pair[1] + " smelting gives 1.0 experience over 200 ticks",
                        recipe.experience() == 1.0F && recipe.cookingTime() == 200, recipe.experience() + "xp " + recipe.cookingTime() + "t");
            }
        }
    }

    private void configGatedCrafting(Checks checks) throws Exception {
        Path file = ConfigChecks.verifiedConfigFile();
        String previous = Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : null;
        try {
            Files.writeString(file, "EnableAlternateCobbleRecipe=true\nuseQuartzRecipe=true\nuseLapisRecipe=true\n", StandardCharsets.UTF_8);
            WildycraftConfig.load();
            ItemStack cob = stack("minecraft:cobblestone");
            ItemStack stone = stack("minecraft:stone");
            craft(checks, "alternate cobble enabled: 9 cobble rejected", grid(cob, cob, cob, cob, cob, cob, cob, cob, cob), null, null);
            craft(checks, "alternate cobble enabled: 8 cobble + iron", grid(cob, cob, cob, cob, stack("minecraft:iron_ingot"), cob, cob, cob, cob),
                    "wildycraft:dense_stone_alternate", "1xwildycraft:dense_stone");
            ItemStack gold = stack("minecraft:gold_ingot");
            craft(checks, "lapis amulet enabled", grid(gold, gold, gold, gold, stack("minecraft:lapis_lazuli"), gold, gold, gold, gold),
                    "wildycraft:sapphire_amulet_unstrung_from_lapis", "1xwildycraft:sapphire_amulet_unstrung");
            craft(checks, "lapis enabled", grid(stack("minecraft:lapis_lazuli"), null, null, stack("minecraft:gold_ingot")),
                    "wildycraft:sapphire_ring_from_lapis", "1xwildycraft:sapphire_ring");
            craft(checks, "quartz astral enabled: 8 stone + quartz", grid(stone, stone, stone, stone, stack("minecraft:quartz"), stone, stone, stone, stone),
                    "wildycraft:astral_rune_from_quartz", "1xwildycraft:astral_rune");
        } finally {
            if (previous != null) {
                Files.writeString(file, previous, StandardCharsets.UTF_8);
            } else {
                Files.deleteIfExists(file);
            }
            WildycraftConfig.load();
        }
    }

    private void crafting(Checks checks) {
        ItemStack cob = stack("minecraft:cobblestone");
        craft(checks, "9 cobblestone", grid(cob, cob, cob, cob, cob, cob, cob, cob, cob), "wildycraft:dense_stone", "1xwildycraft:dense_stone");
        craft(checks, "8 cobblestone", grid(cob, cob, cob, cob, cob, cob, cob, cob), null, null);

        ItemStack magicWood = stack("wildycraft:magic_wood");
        craft(checks, "magic wood", grid(magicWood), "wildycraft:magic_planks", "4xwildycraft:magic_planks");
        List<String> blood = matches(grid(stack("wildycraft:blood_wood")));
        checks.check("craft blood wood: no recipe", blood.isEmpty(), "matches=" + blood);
        ItemStack planks = stack("wildycraft:magic_planks");
        List<String> magicPlankUses = recipes.stream().filter(h -> accepts(h, planks)).map(Reloaded::id).toList();
        checks.check("magic planks are an ingredient only of magic sticks",
                magicPlankUses.equals(List.of("wildycraft:magic_stick")), magicPlankUses);
        long oakPlankUses = recipes.stream().filter(h -> accepts(h, stack("minecraft:oak_planks"))).count();
        checks.check("vanilla plank recipes still accept oak planks", oakPlankUses > 0, oakPlankUses + " recipes accept them");

        craft(checks, "2 magic planks vertical", grid(planks, null, null, planks), "wildycraft:magic_stick", "4xwildycraft:magic_stick");
        craft(checks, "2 magic planks horizontal", grid(planks, planks), null, null);
        craft(checks, "1 magic plank", grid(planks), null, null);
        ItemStack oak = stack("minecraft:oak_planks");
        expectVanilla(checks, "2 oak planks vertical", grid(oak, null, null, oak), "minecraft:stick");

        ItemStack stick = stack("wildycraft:magic_stick");
        List<String> stickUses = recipes.stream().filter(h -> accepts(h, stick)).map(Reloaded::id).sorted().toList();
        checks.check("magic sticks are an ingredient only of wildycraft recipes",
                !stickUses.isEmpty() && stickUses.stream().allMatch(s -> s.startsWith("wildycraft:")), stickUses);
        ItemStack coal = stack("minecraft:coal");
        craft(checks, "coal over magic stick", grid(coal, null, null, stick), "wildycraft:torch_from_coal_and_magic_stick", "8xminecraft:torch");
        craft(checks, "charcoal over magic stick", grid(stack("minecraft:charcoal"), null, null, stick),
                "wildycraft:torch_from_charcoal_and_magic_stick", "8xminecraft:torch");
        expectVanilla(checks, "coal over vanilla stick", grid(coal, null, null, stack("minecraft:stick")), "minecraft:torch");
        craft(checks, "magic stick over coal", grid(stick, null, null, coal), null, null);

        ItemStack iron = stack("minecraft:iron_ingot");
        craft(checks, "2 iron over magic stick", grid(iron, null, null, iron, null, null, stick), "wildycraft:knife", "1xwildycraft:knife");
        expectVanilla(checks, "2 iron over vanilla stick", grid(iron, null, null, iron, null, null, stack("minecraft:stick")),
                "minecraft:iron_sword");
    }

    private void smelting(Checks checks) {
        if (!(wildyRecipes.get("wildycraft:glass_from_smelting_gielinor_sand") instanceof SmeltingRecipe glass)) {
            checks.check("gielinor sand glass is a smelting recipe", false, wildyRecipes.get("wildycraft:glass_from_smelting_gielinor_sand"));
            return;
        }
        ItemStack sand = stack("wildycraft:gielinor_sand");
        String out = describe(glass.assemble(new SingleRecipeInput(sand)));
        checks.check("smelt gielinor sand -> 4 glass", out.equals("4xminecraft:glass"), out);
        checks.check("gielinor sand cooking time 200", glass.cookingTime() == 200, glass.cookingTime());
        checks.check("gielinor glass recipe rejects vanilla sand", !glass.input().test(stack("minecraft:sand")), "");
        List<String> forSand = smeltingFor(stack("minecraft:sand"));
        checks.check("smelt vanilla sand -> 1 glass (vanilla)",
                forSand.equals(List.of("minecraft:glass->1xminecraft:glass")), forSand);
        List<String> forGielinor = smeltingFor(sand);
        checks.check("only the gielinor recipe smelts gielinor sand",
                forGielinor.equals(List.of("wildycraft:glass_from_smelting_gielinor_sand->4xminecraft:glass")), forGielinor);
    }

    /** FuelValues as each world builds it, with Wildycraft's FuelValuesBuilderMixin applied. */
    private void fuel(Checks checks) {
        FuelValues fuel = FuelValues.vanillaBurnTimes(lookup, FeatureFlags.DEFAULT_FLAGS);
        int oak = fuel.burnDuration(new ItemStack(Items.OAK_LOG));
        checks.check("vanilla oak log still burns 300 ticks", oak == 300, oak);
        for (String wood : List.of("wildycraft:magic_wood", "wildycraft:blood_wood", "wildycraft:magic_planks")) {
            int ticks = fuel.burnDuration(stack(wood));
            checks.check("fuel " + wood + " burns 300 ticks", ticks == 300, ticks);
        }
        int stick = fuel.burnDuration(stack("wildycraft:magic_stick"));
        checks.check("fuel wildycraft:magic_stick is not a fuel (1.7.10)", stick == 0, stick);
    }

    // ----- helpers -----

    private void craft(Checks checks, String label, CraftingInput input, String recipe, String result) {
        List<String> found = matches(input);
        List<String> expected = recipe == null ? List.of() : List.of(recipe);
        if (checks.check("craft " + label + " -> " + (recipe == null ? "nothing" : recipe), found.equals(expected), "matches=" + found)
                && recipe != null) {
            String out = describe(((CraftingRecipe) wildyRecipes.get(recipe)).assemble(input));
            checks.check("craft " + label + " result " + result, out.equals(result), out);
        }
    }

    private void expectVanilla(Checks checks, String label, CraftingInput input, String expected) {
        List<String> found = matches(input);
        checks.check("craft " + label + " -> only " + expected, found.equals(List.of(expected)), "matches=" + found);
    }

    /** Every loaded crafting recipe matching the grid, as a real crafting table looks them up. */
    private List<String> matches(CraftingInput input) {
        List<String> out = new ArrayList<>();
        for (RecipeHolder<?> h : recipes) {
            if (h.value() instanceof CraftingRecipe recipe) {
                try {
                    if (recipe.matches(input, null)) {
                        out.add(id(h));
                    }
                } catch (Throwable t) {
                    matchErrors.add(id(h) + ": " + t);
                }
            }
        }
        return out;
    }

    private List<String> smeltingFor(ItemStack input) {
        return recipes.stream().filter(h -> h.value() instanceof SmeltingRecipe s && s.input().test(input))
                .map(h -> id(h) + "->" + describe(((SmeltingRecipe) h.value()).assemble(new SingleRecipeInput(input)))).toList();
    }

    private static boolean accepts(RecipeHolder<?> holder, ItemStack stack) {
        return holder.value().placementInfo().ingredients().stream().anyMatch(i -> i.test(stack));
    }

    private <T> void tag(Checks checks, ResourceKey<? extends Registry<T>> registry, String tag, String member, boolean expected) {
        boolean in = inTag(registry, tag, member);
        checks.check(member + (expected ? " in " : " not in ") + tag, in == expected, "member=" + in);
    }

    private <T> boolean inTag(ResourceKey<? extends Registry<T>> registry, String tag, String member) {
        var set = lookup.lookupOrThrow(registry).get(TagKey.create(registry, id(tag)))
                .orElseThrow(() -> new IllegalStateException("missing tag " + tag));
        return set.stream().anyMatch(h -> h.unwrapKey().map(k -> k.identifier().toString().equals(member)).orElse(false));
    }

    static Identifier id(String s) {
        int colon = s.indexOf(':');
        return Identifier.fromNamespaceAndPath(s.substring(0, colon), s.substring(colon + 1));
    }

    private static String id(RecipeHolder<?> h) {
        return h.id().identifier().toString();
    }

    static Item item(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(id(id));
        if (item == Items.AIR) {
            throw new IllegalStateException("unregistered item " + id);
        }
        return item;
    }

    static ItemStack stack(String id) {
        return new ItemStack(item(id));
    }

    static String describe(ItemStack s) {
        return s.isEmpty() ? "EMPTY" : s.getCount() + "x" + BuiltInRegistries.ITEM.getKey(s.getItem());
    }

    private static CraftingInput grid(ItemStack... cells) {
        List<ItemStack> slots = new ArrayList<>(Arrays.asList(new ItemStack[9]));
        for (int i = 0; i < 9; i++) {
            slots.set(i, i < cells.length && cells[i] != null ? cells[i] : ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, slots);
    }
}
