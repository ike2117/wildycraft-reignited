package io.github.ike2117.wildycraft.fabric.mixin;

//? if <1.21.2 {
/*import io.github.ike2117.wildycraft.fabric.CountedSmelting;
import io.github.ike2117.wildycraft.recipe.CountedSmeltingRecipe;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}
//? if >=1.20.5 && <1.21.2 {
/*import net.minecraft.world.item.crafting.RecipeHolder;
*///?}
//? if <1.20.5 {
/*import net.minecraft.world.item.crafting.Recipe;
*///?}

//? if <1.21.2 {
/*// Before 1.21.2: furnaces smelt wildycraft:smelting recipes with their whole result count (see CountedSmelting) and
// burn Wildycraft's wood for 300 ticks, as 1.7.10 burned every wood-material block. Other recipes and fuels are left
// to vanilla. From 1.21.2 smelting results have counts and fuels come from FuelValues (FuelValuesBuilderMixin).
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class AbstractFurnaceBlockEntityMixin {
    @Inject(method = "getFuel", at = @At("RETURN"))
    private static void wildycraft$woodFuel(CallbackInfoReturnable<Map<Item, Integer>> cir) {
        for (Supplier<? extends Item> wood : ModItems.woodFuels()) {
            cir.getReturnValue().put(wood.get(), ModItems.WOOD_BURN_TIME);
        }
    }
*///?}
//? if >=1.20.5 && <1.21.2 {
/*    @Inject(method = "canBurn", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$canBurnCounted(RegistryAccess registries, RecipeHolder<?> recipe, NonNullList<ItemStack> items,
                                                  int maxStackSize, CallbackInfoReturnable<Boolean> cir) {
        if (recipe != null && recipe.value() instanceof CountedSmeltingRecipe counted) {
            cir.setReturnValue(CountedSmelting.canBurn(counted.getResultItem(registries), items, maxStackSize));
        }
    }

    @Inject(method = "burn", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$burnCounted(RegistryAccess registries, RecipeHolder<?> recipe, NonNullList<ItemStack> items,
                                               int maxStackSize, CallbackInfoReturnable<Boolean> cir) {
        if (recipe != null && recipe.value() instanceof CountedSmeltingRecipe counted) {
            cir.setReturnValue(CountedSmelting.burn(counted.getResultItem(registries), items, maxStackSize));
        }
    }
}
*///?}
//? if <1.20.5 {
/*    @Inject(method = "canBurn", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$canBurnCounted(RegistryAccess registries, Recipe<?> recipe, NonNullList<ItemStack> items,
                                                  int maxStackSize, CallbackInfoReturnable<Boolean> cir) {
        if (recipe instanceof CountedSmeltingRecipe counted) {
            cir.setReturnValue(CountedSmelting.canBurn(counted.getResultItem(registries), items, maxStackSize));
        }
    }

    @Inject(method = "burn", at = @At("HEAD"), cancellable = true)
    private static void wildycraft$burnCounted(RegistryAccess registries, Recipe<?> recipe, NonNullList<ItemStack> items,
                                               int maxStackSize, CallbackInfoReturnable<Boolean> cir) {
        if (recipe instanceof CountedSmeltingRecipe counted) {
            cir.setReturnValue(CountedSmelting.burn(counted.getResultItem(registries), items, maxStackSize));
        }
    }
}
*///?}
