package io.github.ike2117.wildycraft.recipe;

// 1.7.10 crafted the Druid Pouch empty, at full damage. Before 1.20.5 vanilla recipe results cannot carry damage, so
// wildycraft:empty_druid_pouch reads a minecraft:crafting_shaped recipe and damages its result fully. From 1.20.5 the
// result's minecraft:damage component does this and this file is empty.
//? if <1.20.5 {
/*import com.google.gson.JsonObject;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

public class EmptyDruidPouchRecipe extends ShapedRecipe {
    private EmptyDruidPouchRecipe(ShapedRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getWidth(), base.getHeight(),
                base.getIngredients(), empty(base.getResultItem(null)), base.showNotification());
    }

    private static ItemStack empty(ItemStack result) {
        ItemStack stack = result.copy();
        stack.setDamageValue(stack.getMaxDamage());
        return stack;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.EMPTY_DRUID_POUCH.get();
    }

    public static final class Serializer implements RecipeSerializer<EmptyDruidPouchRecipe> {
        @Override
        public EmptyDruidPouchRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new EmptyDruidPouchRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
        }

        @Override
        public EmptyDruidPouchRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new EmptyDruidPouchRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, EmptyDruidPouchRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    }
}
*///?}
