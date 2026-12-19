package io.github.ike2117.wildycraft.recipe;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

abstract class LunarRecipe extends CustomRecipe {
    // assemble has no level. Keep the last matching context per thread without retaining unloaded worlds.
    private final ThreadLocal<WeakReference<Level>> context = new ThreadLocal<>();

    abstract ItemStack craft(List<ItemStack> inputs, Level level);

    static boolean take(List<ItemStack> inputs, Item item) {
        for (int i = 0; i < inputs.size(); i++) {
            if (inputs.get(i).is(item)) {
                inputs.remove(i);
                return true;
            }
        }
        return false;
    }

    private ItemStack result(List<ItemStack> grid, Level level) {
        List<ItemStack> inputs = new ArrayList<>(grid);
        inputs.removeIf(ItemStack::isEmpty);
        return craft(inputs, level);
    }

    private boolean matchesGrid(List<ItemStack> grid, Level level) {
        if (result(grid, level).isEmpty()) return false;
        context.set(new WeakReference<>(level));
        return true;
    }

    private ItemStack assembleGrid(List<ItemStack> grid) {
        var ref = context.get();
        context.remove();
        return result(grid, ref == null ? null : ref.get());
    }

    //? if >=1.21 {
    @Override
    public boolean matches(CraftingInput input, Level level) {
        return matchesGrid(input.items(), level);
    }
    //?}

    //? if >=26.1 {
    @Override
    public ItemStack assemble(CraftingInput input) {
        return assembleGrid(input.items());
    }
    //?} elif >=1.21 {
    /*LunarRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public ItemStack assemble(CraftingInput input, net.minecraft.core.HolderLookup.Provider registries) {
        return assembleGrid(input.items());
    }
    *///?} else {
    /*LunarRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    static List<ItemStack> grid(net.minecraft.world.inventory.CraftingContainer container) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++) stacks.add(container.getItem(i));
        return stacks;
    }

    @Override
    public boolean matches(net.minecraft.world.inventory.CraftingContainer input, Level level) {
        return matchesGrid(grid(input), level);
    }

    @Override
    public ItemStack assemble(net.minecraft.world.inventory.CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        return assembleGrid(grid(input));
    }
    *///?}

    //? if <26.1 {
    /*@Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }
    *///?}
}
