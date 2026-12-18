package io.github.ike2117.wildycraft.recipe;

// Before 1.21.2, vanilla smelting results are a single item, so Gielinor Sand's four glass
// (Wildycraft.java#L1433) need their own serializer, wildycraft:smelting. It reads the result as an item stack
// with a count and otherwise matches minecraft:smelting. The recipe keeps the smelting type, so only regular furnaces
// use it. Forge and NeoForge furnaces honor the count; on Fabric, AbstractFurnaceBlockEntityMixin does, for this class
// only. Network sync is vanilla's, which already sends the whole result stack. From 1.21.2 minecraft:smelting results
// carry a count and this file is empty.
//? if >=1.20.5 && <1.21.2 {
/*import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public class CountedSmeltingRecipe extends SmeltingRecipe {
    private static final int DEFAULT_COOKING_TIME = 200;

    public CountedSmeltingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result,
                                 float experience, int cookingTime) {
        super(group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SMELTING.get();
    }

    public static final class Serializer extends SimpleCookingSerializer<CountedSmeltingRecipe> {
        // SimpleCookingSerializer's codec with ItemStack.CODEC, which reads a count, for the result.
        private static final MapCodec<CountedSmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group),
                CookingBookCategory.CODEC.fieldOf("category").orElse(CookingBookCategory.MISC).forGetter(recipe -> recipe.category),
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(recipe -> recipe.ingredient),
                ItemStack.CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                Codec.FLOAT.fieldOf("experience").orElse(0.0F).forGetter(recipe -> recipe.experience),
                Codec.INT.fieldOf("cookingtime").orElse(DEFAULT_COOKING_TIME).forGetter(recipe -> recipe.cookingTime)
        ).apply(instance, CountedSmeltingRecipe::new));

        public Serializer() {
            super(CountedSmeltingRecipe::new, DEFAULT_COOKING_TIME);
        }

        @Override
        public MapCodec<CountedSmeltingRecipe> codec() {
            return CODEC;
        }
    }
}
*///?}
//? if <1.20.5 {
/*import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public class CountedSmeltingRecipe extends SmeltingRecipe {
    private static final int DEFAULT_COOKING_TIME = 200;

    public CountedSmeltingRecipe(ResourceLocation id, String group, CookingBookCategory category, Ingredient ingredient,
                                 ItemStack result, float experience, int cookingTime) {
        super(id, group, category, ingredient, result, experience, cookingTime);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.SMELTING.get();
    }

    // SimpleCookingSerializer, whose factory type is not public in this version, reading the result as an object with
    // an optional count. The network format is the same and already sends the whole result stack.
    public static final class Serializer implements RecipeSerializer<CountedSmeltingRecipe> {
        @Override
        public CountedSmeltingRecipe fromJson(ResourceLocation id, JsonObject json) {
            String group = GsonHelper.getAsString(json, "group", "");
            CookingBookCategory category = CookingBookCategory.CODEC.byName(GsonHelper.getAsString(json, "category", null),
                    CookingBookCategory.MISC);
            JsonElement ingredient = GsonHelper.isArrayNode(json, "ingredient")
                    ? GsonHelper.getAsJsonArray(json, "ingredient")
                    : GsonHelper.getAsJsonObject(json, "ingredient");
            return new CountedSmeltingRecipe(id, group, category, Ingredient.fromJson(ingredient, false),
                    ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result")),
                    GsonHelper.getAsFloat(json, "experience", 0.0F),
                    GsonHelper.getAsInt(json, "cookingtime", DEFAULT_COOKING_TIME));
        }

        @Override
        public CountedSmeltingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            CookingBookCategory category = buffer.readEnum(CookingBookCategory.class);
            Ingredient ingredient = Ingredient.fromNetwork(buffer);
            ItemStack result = buffer.readItem();
            float experience = buffer.readFloat();
            int cookingTime = buffer.readVarInt();
            return new CountedSmeltingRecipe(id, group, category, ingredient, result, experience, cookingTime);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, CountedSmeltingRecipe recipe) {
            buffer.writeUtf(recipe.group);
            buffer.writeEnum(recipe.category());
            recipe.ingredient.toNetwork(buffer);
            buffer.writeItem(recipe.result);
            buffer.writeFloat(recipe.experience);
            buffer.writeVarInt(recipe.cookingTime);
        }
    }
}
*///?}
