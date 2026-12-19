package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public final class BakeFoodRecipe extends LunarRecipe {
    //? if >=26.1 {
    public static RecipeSerializer<BakeFoodRecipe> createSerializer() {
        BakeFoodRecipe recipe = new BakeFoodRecipe();
        return new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(recipe),
                net.minecraft.network.codec.StreamCodec.unit(recipe));
    }
    //?} elif >=1.21 {
    /*public BakeFoodRecipe(CraftingBookCategory category) {
        super(category);
    }

    public static RecipeSerializer<BakeFoodRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(BakeFoodRecipe::new);
    }
    *///?} else {
    /*public BakeFoodRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public static RecipeSerializer<BakeFoodRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(BakeFoodRecipe::new);
    }
    *///?}

    @Override
    public RecipeSerializer<BakeFoodRecipe> getSerializer() {
        return ModRecipeSerializers.BAKE_FOOD.get();
    }

    @Override
    ItemStack craft(List<ItemStack> inputs, Level level) {
        if (inputs.size() != 2 || !take(inputs, ModItems.COOK_FOOD_TABLET.get())) return ItemStack.EMPTY;
        ItemStack stack = inputs.get(0);
        ItemStack result = smelt(stack, level);
        if (result.isEmpty() || !(food(stack) || food(result))) return ItemStack.EMPTY;
        result.setCount(1);
        return result;
    }

    private static boolean food(ItemStack stack) {
        //? if >=1.21 {
        return stack.has(net.minecraft.core.component.DataComponents.FOOD);
        //?} else {
        /*return stack.isEdible();
        *///?}
    }

    private static ItemStack smelt(ItemStack stack, Level level) {
        //? if >=26.1 {
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            var input = new SingleRecipeInput(stack);
            return server.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, server)
                    .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
        }
        //?} elif >=1.21 {
        /*if (level != null) {
            var input = new SingleRecipeInput(stack);
            return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        }
        *///?} else {
        /*if (level != null) {
            var input = new net.minecraft.world.SimpleContainer(stack);
            return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                    .map(recipe -> recipe.assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        }
        *///?}
        if (stack.is(Items.BEEF)) return new ItemStack(Items.COOKED_BEEF);
        if (stack.is(Items.PORKCHOP)) return new ItemStack(Items.COOKED_PORKCHOP);
        if (stack.is(Items.CHICKEN)) return new ItemStack(Items.COOKED_CHICKEN);
        if (stack.is(Items.MUTTON)) return new ItemStack(Items.COOKED_MUTTON);
        if (stack.is(Items.RABBIT)) return new ItemStack(Items.COOKED_RABBIT);
        if (stack.is(Items.COD)) return new ItemStack(Items.COOKED_COD);
        if (stack.is(Items.SALMON)) return new ItemStack(Items.COOKED_SALMON);
        if (stack.is(Items.POTATO)) return new ItemStack(Items.BAKED_POTATO);
        if (stack.is(Items.KELP)) return new ItemStack(Items.DRIED_KELP);
        if (stack.is(Items.CHORUS_FRUIT)) return new ItemStack(Items.POPPED_CHORUS_FRUIT);
        if (stack.is(ModItems.RAW_YAK.get())) return new ItemStack(ModItems.COOKED_YAK.get());
        if (stack.is(ModItems.RAW_HERRING.get())) return new ItemStack(ModItems.COOKED_HERRING.get());
        if (stack.is(ModItems.RAW_PIKE.get())) return new ItemStack(ModItems.COOKED_PIKE.get());
        if (stack.is(ModItems.RAW_CAVEFISH.get())) return new ItemStack(ModItems.COOKED_CAVEFISH.get());
        if (stack.is(ModItems.RAW_SWORDFISH.get())) return new ItemStack(ModItems.COOKED_SWORDFISH.get());
        if (stack.is(ModItems.RAW_UGTHANKI_MEAT.get())) return new ItemStack(ModItems.UGTHANKI_KEBAB.get());
        return ItemStack.EMPTY;
    }
}
