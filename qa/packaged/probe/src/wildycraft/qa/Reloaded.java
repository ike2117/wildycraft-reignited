package wildycraft.qa;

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
    private static final int ITEMS = 100;
    private static final int BLOCKS = 16;
    private static final int RECIPES = 43;
    private static final int BLOCK_LOOT_TABLES = 16;

    private HolderLookup.Provider lookup;
    private List<RecipeHolder<?>> recipes;
    private final TreeMap<String, Recipe<?>> wildyRecipes = new TreeMap<>();
    private final List<String> matchErrors = new ArrayList<>();

    void run(Checks checks) throws Exception {
        long items = BuiltInRegistries.ITEM.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        long blocks = BuiltInRegistries.BLOCK.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        checks.check("registered wildycraft items", items == ITEMS, items + " (expected " + ITEMS + ")");
        checks.check("registered wildycraft blocks", blocks == BLOCKS, blocks + " (expected " + BLOCKS + ")");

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

        tags(checks);
        crafting(checks);
        smelting(checks);
        fuel(checks);
        checks.check("no crafting recipe failed to match", matchErrors.isEmpty(), matchErrors);
    }

    /** The server start-up reload, as MinecraftServer does it, through ReloadableServerResources. */
    private ReloadableServerResources reload(PackRepository packs, Checks checks) throws Exception {
        try (var listing = new MultiPackResourceManager(PackType.SERVER_DATA, packs.openAllSelected())) {
            int recipeFiles = listing.listResources("recipe", id -> id.getNamespace().equals("wildycraft")).size();
            int lootFiles = listing.listResources("loot_table/blocks", id -> id.getNamespace().equals("wildycraft")).size();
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
        tag(checks, Registries.BLOCK, "minecraft:logs", "wildycraft:blood_wood", false);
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
