package io.github.ike2117.wildycraft.fabric.mixin;

import io.github.ike2117.wildycraft.item.KnifeItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=1.21.2 {
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
//?} else if >=1.20.5 {
/*import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
*///?} else {
/*import net.minecraft.world.Container;
import net.minecraft.world.item.crafting.Recipe;
*///?}

/**
 * Leaves a damaged knife in the crafting grid, which vanilla cannot express because its remainders ignore the used
 * stack. Forge and NeoForge use {@code KnifeItem}'s remainder methods instead. Fabric API's own remainder hook leaves
 * the knife's slot empty, so this composes with it. From 1.21.2 crafting recipes compute their remainders in
 * {@code CraftingRecipe.defaultCraftingReminder}; before that, in {@code Recipe.getRemainingItems}.
 */
//? if >=1.21.2 {
@Mixin(CraftingRecipe.class)
interface CraftingRemainderMixin {
    @Inject(method = "defaultCraftingReminder", at = @At("RETURN"))
    private static void wildycraft$knifeRemainder(CraftingInput input, CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        KnifeItem.replaceCraftingRemainders(cir.getReturnValue(), input::getItem);
    }
}
//?} else if >=1.20.5 {
/*@Mixin(Recipe.class)
interface CraftingRemainderMixin<T extends RecipeInput> {
    @Inject(method = "getRemainingItems", at = @At("RETURN"))
    default void wildycraft$knifeRemainder(T input, CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        KnifeItem.replaceCraftingRemainders(cir.getReturnValue(), input::getItem);
    }
}
*///?} else {
/*@Mixin(Recipe.class)
interface CraftingRemainderMixin<C extends Container> {
    @Inject(method = "getRemainingItems", at = @At("RETURN"))
    default void wildycraft$knifeRemainder(C container, CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        KnifeItem.replaceCraftingRemainders(cir.getReturnValue(), container::getItem);
    }
}
*///?}
