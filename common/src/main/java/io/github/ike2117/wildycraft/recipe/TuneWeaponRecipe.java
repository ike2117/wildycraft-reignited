package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import io.github.ike2117.wildycraft.block.EncounterData;
import io.github.ike2117.wildycraft.item.MonsterExamineBookItem;
import io.github.ike2117.wildycraft.combat.AccessoryCombatHandler;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public final class TuneWeaponRecipe extends LunarRecipe {
    //? if >=26.1 {
    public static RecipeSerializer<TuneWeaponRecipe> createSerializer() {
        TuneWeaponRecipe recipe = new TuneWeaponRecipe();
        return new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(recipe),
                net.minecraft.network.codec.StreamCodec.unit(recipe));
    }
    //?} elif >=1.21 {
    /*public TuneWeaponRecipe(CraftingBookCategory category) {
        super(category);
    }

    public static RecipeSerializer<TuneWeaponRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(TuneWeaponRecipe::new);
    }
    *///?} else {
    /*public TuneWeaponRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public static RecipeSerializer<TuneWeaponRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(TuneWeaponRecipe::new);
    }
    *///?}

    @Override
    public RecipeSerializer<TuneWeaponRecipe> getSerializer() {
        return ModRecipeSerializers.TUNE_WEAPON.get();
    }

    //? if >=1.21 {
    @Override
    public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return keepBook(input.items());
    }
    //?} else {
    /*@Override
    public net.minecraft.core.NonNullList<ItemStack> getRemainingItems(net.minecraft.world.inventory.CraftingContainer input) {
        return keepBook(grid(input));
    }
    *///?}

    private net.minecraft.core.NonNullList<ItemStack> keepBook(List<ItemStack> grid) {
        var result = net.minecraft.core.NonNullList.withSize(grid.size(), ItemStack.EMPTY);
        for (int i = 0; i < grid.size(); i++) {
            if (grid.get(i).is(ModItems.MONSTER_EXAMINE_BOOK.get())) result.set(i, grid.get(i).copyWithCount(1));
        }
        return result;
    }

    @Override
    ItemStack craft(List<ItemStack> inputs, Level level) {
        if (inputs.size() != 3 || !take(inputs, ModItems.TUNE_BANE_TABLET.get())) return ItemStack.EMPTY;
        ItemStack book = inputs.get(0), sword = inputs.get(1);
        if (sword.is(ModItems.MONSTER_EXAMINE_BOOK.get())) {
            book = inputs.get(1);
            sword = inputs.get(0);
        }
        if (!book.is(ModItems.MONSTER_EXAMINE_BOOK.get()) || !AccessoryCombatHandler.isSword(sword)) return ItemStack.EMPTY;
        String id = MonsterExamineBookItem.lastMonster(book);
        if (id.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = sword.copy();
        var tag = EncounterData.customData(result);
        tag.putString("BaneTune", id);
        EncounterData.setCustomData(result, tag);
        return result;
    }
}
