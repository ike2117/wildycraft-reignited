package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public final class PlankMakeRecipe extends LunarRecipe {
    //? if >=26.1 {
    public static RecipeSerializer<PlankMakeRecipe> createSerializer() {
        PlankMakeRecipe recipe = new PlankMakeRecipe();
        return new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(recipe),
                net.minecraft.network.codec.StreamCodec.unit(recipe));
    }
    //?} elif >=1.21 {
    /*public PlankMakeRecipe(CraftingBookCategory category) {
        super(category);
    }

    public static RecipeSerializer<PlankMakeRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(PlankMakeRecipe::new);
    }
    *///?} else {
    /*public PlankMakeRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public static RecipeSerializer<PlankMakeRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(PlankMakeRecipe::new);
    }
    *///?}

    @Override
    public RecipeSerializer<PlankMakeRecipe> getSerializer() {
        return ModRecipeSerializers.PLANK_MAKE.get();
    }

    @Override
    ItemStack craft(List<ItemStack> inputs, Level level) {
        if (inputs.size() != 2 || !take(inputs, ModItems.PLANK_MAKE_TABLET.get())) return ItemStack.EMPTY;
        ItemStack stack = inputs.get(0);
        if (stack.is(ModItems.BLOOD_WOOD.get())) return ItemStack.EMPTY;
        if (stack.is(ModItems.MAGIC_WOOD.get())) return new ItemStack(ModItems.MAGIC_PLANKS.get(), 8);
        if (stack.is(net.minecraft.tags.ItemTags.LOGS)) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            String wood = id.getPath().replaceFirst("^stripped_", "").replaceFirst("_(log|wood|stem|hyphae)$", "");
            for (var plank : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.ItemTags.PLANKS)) {
                var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(plank.value());
                if (key.getNamespace().equals(id.getNamespace()) && key.getPath().equals(wood + "_planks")) {
                    return new ItemStack(plank.value(), 8);
                }
            }
            return new ItemStack(Items.OAK_PLANKS, 8);
        }
        if (level == null) return ItemStack.EMPTY;
        //? if >=26.1 {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server)) return ItemStack.EMPTY;
        for (var holder : server.recipeAccess().getRecipes()) {
            var recipe = holder.value();
            if (!(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)) continue;
            var output = ((CraftingRecipe) recipe).assemble(CraftingInput.EMPTY);
            if (output.getCount() != 1 || !output.is(stack.getItem())) continue;
            int count = 0;
            for (var ingredient : recipe.placementInfo().ingredients()) {
                if (ingredient.items().anyMatch(item -> item.is(net.minecraft.tags.ItemTags.PLANKS))) count++;
            }
            if (count > 0) return new ItemStack(Items.OAK_PLANKS, count);
        }
        //?} else {
        /*for (var entry : level.getRecipeManager().getRecipes()) {
            //? if >=1.21 {
            var recipe = entry.value();
            //?} else {
            /^var recipe = entry;
            ^///?}
            if (recipe.getType() != RecipeType.CRAFTING) continue;
            var output = recipe.getResultItem(level.registryAccess());
            if (output.getCount() != 1 || !output.is(stack.getItem())) continue;
            int count = 0;
            for (var ingredient : recipe.getIngredients()) {
                for (var option : ingredient.getItems()) {
                    if (option.is(net.minecraft.tags.ItemTags.PLANKS)) {
                        count++;
                        break;
                    }
                }
            }
            if (count > 0) return new ItemStack(Items.OAK_PLANKS, count);
        }
        *///?}
        return ItemStack.EMPTY;
    }
}
