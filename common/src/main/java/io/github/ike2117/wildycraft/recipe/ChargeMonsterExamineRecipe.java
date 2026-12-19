package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.registry.ModItems;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import io.github.ike2117.wildycraft.block.EncounterData;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public final class ChargeMonsterExamineRecipe extends LunarRecipe {
    //? if >=26.1 {
    public static RecipeSerializer<ChargeMonsterExamineRecipe> createSerializer() {
        ChargeMonsterExamineRecipe recipe = new ChargeMonsterExamineRecipe();
        return new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(recipe),
                net.minecraft.network.codec.StreamCodec.unit(recipe));
    }
    //?} elif >=1.21 {
    /*public ChargeMonsterExamineRecipe(CraftingBookCategory category) {
        super(category);
    }

    public static RecipeSerializer<ChargeMonsterExamineRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(ChargeMonsterExamineRecipe::new);
    }
    *///?} else {
    /*public ChargeMonsterExamineRecipe(net.minecraft.resources.ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    public static RecipeSerializer<ChargeMonsterExamineRecipe> createSerializer() {
        return new SimpleCraftingRecipeSerializer<>(ChargeMonsterExamineRecipe::new);
    }
    *///?}

    @Override
    public RecipeSerializer<ChargeMonsterExamineRecipe> getSerializer() {
        return ModRecipeSerializers.CHARGE_MONSTER_EXAMINE.get();
    }

    @Override
    ItemStack craft(List<ItemStack> inputs, Level level) {
        if (inputs.size() != 4 || !take(inputs, ModItems.COSMIC_RUNE.get())
                || !take(inputs, ModItems.ASTRAL_RUNE.get()) || !take(inputs, ModItems.MIND_RUNE.get())
                || !inputs.get(0).is(ModItems.MONSTER_EXAMINE_BOOK.get())) return ItemStack.EMPTY;
        ItemStack book = inputs.get(0).copy();
        var tag = EncounterData.customData(book);
        tag.putInt("Charges", EncounterData.getInt(tag, "Charges", 0) + 4);
        EncounterData.setCustomData(book, tag);
        return book;
    }
}
