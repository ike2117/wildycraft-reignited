package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
//?} elif >=1.20.5 {
/*import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
*///?} else {
/*import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
*///?}

/**
 * {@code wildycraft:awkward_potion_shapeless}: a shapeless recipe whose water bottle ingredient must hold an Awkward
 * Potion. 1.7.10 Wildycraft matched its potion recipes on the Awkward Potion's damage value.
 */
public class AwkwardPotionRecipe extends ShapelessRecipe {
    /** Whether every potion in the grid is an Awkward Potion. */
    static boolean isAwkward(ItemStack stack) {
        if (!stack.is(Items.POTION)) {
            return true;
        }
        //? if >=1.20.5 {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.AWKWARD);
        //?} else {
        /*return PotionUtils.getPotion(stack) == Potions.AWKWARD;
        *///?}
    }

    //? if >=26.1 {
    private final ItemStackTemplate result;
    private final List<Ingredient> ingredients;

    public static final MapCodec<AwkwardPotionRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
            CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
            Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(recipe -> recipe.ingredients)
    ).apply(instance, AwkwardPotionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AwkwardPotionRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, recipe -> recipe.bookInfo,
            ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), recipe -> recipe.ingredients,
            AwkwardPotionRecipe::new
    );

    public static RecipeSerializer<AwkwardPotionRecipe> createSerializer() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }

    public AwkwardPotionRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo,
                               ItemStackTemplate result, List<Ingredient> ingredients) {
        super(commonInfo, bookInfo, result, ingredients);
        this.result = result;
        this.ingredients = ingredients;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return (RecipeSerializer) ModRecipeSerializers.AWKWARD_POTION_SHAPELESS.get();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (!super.matches(input, level)) {
            return false;
        }
        for (int i = 0; i < input.size(); i++) {
            if (!isAwkward(input.getItem(i))) {
                return false;
            }
        }
        return true;
    }
    //?} elif >=1.20.5 {
    /*public static RecipeSerializer<AwkwardPotionRecipe> createSerializer() {
        return new Serializer();
    }

    public AwkwardPotionRecipe(String group, CraftingBookCategory category, ItemStack result,
                               NonNullList<Ingredient> ingredients) {
        super(group, category, result, ingredients);
    }

    private AwkwardPotionRecipe(ShapelessRecipe base) {
        this(base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.AWKWARD_POTION_SHAPELESS.get();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (!super.matches(input, level)) {
            return false;
        }
        for (int i = 0; i < input.size(); i++) {
            if (!isAwkward(input.getItem(i))) {
                return false;
            }
        }
        return true;
    }

    public static final class Serializer implements RecipeSerializer<AwkwardPotionRecipe> {
        private static final MapCodec<AwkwardPotionRecipe> CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(AwkwardPotionRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, AwkwardPotionRecipe> STREAM_CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(AwkwardPotionRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<AwkwardPotionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AwkwardPotionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
    *///?} else {
    /*public static RecipeSerializer<AwkwardPotionRecipe> createSerializer() {
        return new Serializer();
    }

    public AwkwardPotionRecipe(ResourceLocation id, String group, CraftingBookCategory category, ItemStack result,
                               NonNullList<Ingredient> ingredients) {
        super(id, group, category, result, ingredients);
    }

    private AwkwardPotionRecipe(ShapelessRecipe base) {
        this(base.getId(), base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.AWKWARD_POTION_SHAPELESS.get();
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        if (!super.matches(container, level)) {
            return false;
        }
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!isAwkward(container.getItem(i))) {
                return false;
            }
        }
        return true;
    }

    public static final class Serializer implements RecipeSerializer<AwkwardPotionRecipe> {
        @Override
        public AwkwardPotionRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new AwkwardPotionRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        @Override
        public AwkwardPotionRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new AwkwardPotionRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AwkwardPotionRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
        }
    }
    *///?}
}
