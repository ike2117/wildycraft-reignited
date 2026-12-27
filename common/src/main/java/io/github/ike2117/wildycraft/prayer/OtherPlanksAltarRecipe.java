package io.github.ike2117.wildycraft.prayer;

//? if >=26.1 {
import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
//?} elif >=1.21 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?} else {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?}
import java.util.List;
import java.util.function.Predicate;
//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Recipe;
//? if >=1.21 {
import net.minecraft.world.item.crafting.RecipeHolder;
//?}
import net.minecraft.world.item.crafting.RecipeSerializer;
//? if <26.1 {
/*import net.minecraft.world.item.crafting.RecipeType;
*///?}
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * An oak prayer altar from planks that no other altar is made of: those of other mods, and any mix. It has the pattern of the
 * altars' own recipes, and steps back as soon as a recipe with set ingredients takes the same grid. So planks always make
 * exactly one altar, whichever mods add altars of their own. It does not ask recipes that are code as it is: one of those
 * might step back for others too, and the two would ask each other forever.
 */
public final class OtherPlanksAltarRecipe extends CustomRecipe {
    private static final int SIDE = 3;
    /** Gold, wool, bones and planks. */
    private static final String PATTERN = "GWGPBPPPP";

    //? if >=26.1 {
    public static final OtherPlanksAltarRecipe INSTANCE = new OtherPlanksAltarRecipe();
    public static final RecipeSerializer<OtherPlanksAltarRecipe> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    //?} else {
    /*public static final RecipeSerializer<OtherPlanksAltarRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(OtherPlanksAltarRecipe::new);
    *///?}

    //? if >=26.1 {
    public OtherPlanksAltarRecipe() {
        super();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.width() == SIDE && input.height() == SIDE && isPattern(input.items())
                && isLeft(level, recipe -> recipe.matches(input, level));
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return altar();
    }

    @Override
    public RecipeSerializer<OtherPlanksAltarRecipe> getSerializer() {
        return SERIALIZER;
    }
    //?} elif >=1.21 {
    /*public OtherPlanksAltarRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.width() == SIDE && input.height() == SIDE && isPattern(input.items())
                && isLeft(level, recipe -> recipe.matches(input, level));
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return altar();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= SIDE && height >= SIDE;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?} else {
    /*public OtherPlanksAltarRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return container.getWidth() == SIDE && container.getHeight() == SIDE && isPattern(container.getItems())
                && isLeft(level, recipe -> recipe.matches(container, level));
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        return altar();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= SIDE && height >= SIDE;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?}

    private static boolean isPattern(List<ItemStack> grid) {
        for (int slot = 0; slot < PATTERN.length(); slot++) {
            if (!fits(PATTERN.charAt(slot), grid.get(slot))) {
                return false;
            }
        }
        return true;
    }

    private static boolean fits(char part, ItemStack stack) {
        return switch (part) {
            case 'G' -> stack.is(Items.GOLD_INGOT);
            case 'W' -> stack.is(Items.WHITE_WOOL);
            case 'B' -> stack.is(Items.BONE_BLOCK);
            default -> stack.is(ItemTags.PLANKS);
        };
    }

    /**
     * Whether no recipe takes the grid. A recipe is looked up each time, as the data packs can change, but only for a grid with
     * the whole pattern in it. Where the recipes are not known, as on a client from 26.1 on, nobody can tell, and the answer is no.
     */
    private static boolean isLeft(@Nullable Level level, Predicate<CraftingRecipe> takes) {
        //? if >=26.1 {
        return level instanceof ServerLevel server && server.recipeAccess().getRecipes().stream().map(RecipeHolder::value)
                .noneMatch(recipe -> isPlain(recipe) && takes.test((CraftingRecipe) recipe));
        //?} elif >=1.21 {
        /*return level != null && level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().map(RecipeHolder::value)
                .noneMatch(recipe -> isPlain(recipe) && takes.test(recipe));
        *///?} else {
        /*return level != null && level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .noneMatch(recipe -> isPlain(recipe) && takes.test(recipe));
        *///?}
    }

    /** Whether it is a list of ingredients. */
    private static boolean isPlain(Recipe<?> recipe) {
        return recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe;
    }

    private static ItemStack altar() {
        return new ItemStack(PrayerContent.OAK.get());
    }
}
