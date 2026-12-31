package io.github.ike2117.wildycraft.crafting;

//? if >=1.21 && <26.1 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingBookCategory;
*///?}
//? if <1.21 {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingBookCategory;
*///?}
import java.util.List;
import java.util.function.Predicate;
//? if >=26.1 {
import net.minecraft.server.level.ServerLevel;
//?}
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Recipe;
//? if >=1.21 {
import net.minecraft.world.item.crafting.RecipeHolder;
//?}
//? if <26.1 {
/*import net.minecraft.world.item.crafting.RecipeType;
*///?}
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * What planks make that no other recipe takes in the same pattern: those of other mods, and any mix. It steps back as soon as a
 * recipe with set ingredients takes the same grid. So planks always make exactly one thing, whichever mods add things of their
 * own. It does not ask recipes that are code as it is: one of those might step back for others too, and the two would ask each
 * other forever.
 */
public abstract class OtherPlanksRecipe extends CustomRecipe {
    private static final int SIDE = 3;

    //? if >=26.1 {
    protected OtherPlanksRecipe() {
        super();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.width() == SIDE && input.height() == SIDE && isPattern(input.items())
                && isLeft(level, recipe -> recipe.matches(input, level));
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return made();
    }
    //?} elif >=1.21 {
    /*protected OtherPlanksRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.width() == SIDE && input.height() == SIDE && isPattern(input.items())
                && isLeft(level, recipe -> recipe.matches(input, level));
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return made();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= SIDE && height >= SIDE;
    }
    *///?} else {
    /*protected OtherPlanksRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return container.getWidth() == SIDE && container.getHeight() == SIDE && isPattern(container.getItems())
                && isLeft(level, recipe -> recipe.matches(container, level));
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        return made();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= SIDE && height >= SIDE;
    }
    *///?}

    /** The whole grid, row by row, with a letter for each part. */
    protected abstract String pattern();

    /** Whether something can stand for a letter of the pattern. */
    protected abstract boolean fits(char part, ItemStack stack);

    /** What comes of it. */
    protected abstract ItemStack made();

    private boolean isPattern(List<ItemStack> grid) {
        String pattern = pattern();
        if (pattern.length() != grid.size()) {
            return false;
        }
        for (int slot = 0; slot < pattern.length(); slot++) {
            if (!fits(pattern.charAt(slot), grid.get(slot))) {
                return false;
            }
        }
        return true;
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
}
