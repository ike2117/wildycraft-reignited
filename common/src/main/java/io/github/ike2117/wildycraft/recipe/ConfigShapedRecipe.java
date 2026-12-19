package io.github.ike2117.wildycraft.recipe;

import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.registry.ModRecipeSerializers;
import java.util.function.BooleanSupplier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
//?} elif >=1.20.5 {
/*import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
*///?} else {
/*import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
*///?}

/**
 * Shaped recipe gated by a {@link WildycraftConfig} toggle so switching options takes effect without a data reload
 * ({@code dense_stone}, {@code dense_stone_alternate}, {@code astral_rune_from_quartz}).
 */
public class ConfigShapedRecipe extends ShapedRecipe {
    public enum Condition implements StringRepresentable {
        DEFAULT_COBBLE("default_cobble", () -> !WildycraftConfig.enableAlternateCobbleRecipe()),
        ALTERNATE_COBBLE("alternate_cobble", WildycraftConfig::enableAlternateCobbleRecipe),
        QUARTZ_ASTRAL("quartz_astral", WildycraftConfig::useQuartzRecipe),
        LAPIS_SAPPHIRE("lapis_sapphire", WildycraftConfig::useLapisRecipe);

        //? if >=26.1 {
        public static final Codec<Condition> CODEC = StringRepresentable.fromEnum(Condition::values);
        public static final StreamCodec<ByteBuf, Condition> STREAM_CODEC =
                ByteBufCodecs.idMapper(i -> values()[i], Condition::ordinal);
        //?} elif >=1.20.5 {
        /*public static final Codec<Condition> CODEC = StringRepresentable.fromEnum(Condition::values);
        public static final StreamCodec<ByteBuf, Condition> STREAM_CODEC =
                ByteBufCodecs.idMapper(i -> values()[i], Condition::ordinal);
        *///?}

        private final String serializedName;
        private final BooleanSupplier enabled;

        Condition(String serializedName, BooleanSupplier enabled) {
            this.serializedName = serializedName;
            this.enabled = enabled;
        }

        public boolean isEnabled() {
            return enabled.getAsBoolean();
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        public static Condition byName(String name) {
            for (Condition condition : values()) {
                if (condition.serializedName.equals(name)) {
                    return condition;
                }
            }
            throw new IllegalArgumentException("Unknown wildycraft:config_shaped condition: " + name);
        }
    }

    private final Condition condition;

    //? if >=26.1 {
    private final ShapedRecipePattern pattern;
    private final ItemStackTemplate result;

    public static final MapCodec<ConfigShapedRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Condition.CODEC.fieldOf("condition").forGetter(ConfigShapedRecipe::condition),
            Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
            CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(recipe -> recipe.bookInfo),
            ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(instance, ConfigShapedRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigShapedRecipe> STREAM_CODEC = StreamCodec.composite(
            Condition.STREAM_CODEC, ConfigShapedRecipe::condition,
            Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, recipe -> recipe.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.pattern,
            ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
            ConfigShapedRecipe::new
    );

    public static RecipeSerializer<ConfigShapedRecipe> createSerializer() {
        return new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    }

    public ConfigShapedRecipe(Condition condition, Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo,
                              ShapedRecipePattern pattern, ItemStackTemplate result) {
        super(commonInfo, bookInfo, pattern, result);
        this.condition = condition;
        this.pattern = pattern;
        this.result = result;
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer) ModRecipeSerializers.CONFIG_SHAPED.get();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return this.condition.isEnabled() && super.matches(input, level);
    }
    //?} elif >=1.20.5 {
    /*private final ShapedRecipePattern pattern;
    private final ItemStack result;

    public static RecipeSerializer<ConfigShapedRecipe> createSerializer() {
        return new Serializer();
    }

    public ConfigShapedRecipe(Condition condition, String group, CraftingBookCategory category,
                              ShapedRecipePattern pattern, ItemStack result, boolean showNotification) {
        super(group, category, pattern, result, showNotification);
        this.condition = condition;
        this.pattern = pattern;
        this.result = result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.CONFIG_SHAPED.get();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return this.condition.isEnabled() && super.matches(input, level);
    }

    public static final class Serializer implements RecipeSerializer<ConfigShapedRecipe> {
        private static final MapCodec<ConfigShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Condition.CODEC.fieldOf("condition").forGetter(ConfigShapedRecipe::condition),
                Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedRecipe::getGroup),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(ShapedRecipe::category),
                ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result),
                Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(ShapedRecipe::showNotification)
        ).apply(instance, ConfigShapedRecipe::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, ConfigShapedRecipe> STREAM_CODEC = StreamCodec.composite(
                Condition.STREAM_CODEC, ConfigShapedRecipe::condition,
                ByteBufCodecs.STRING_UTF8, ShapedRecipe::getGroup,
                CraftingBookCategory.STREAM_CODEC, ShapedRecipe::category,
                ShapedRecipePattern.STREAM_CODEC, recipe -> recipe.pattern,
                ItemStack.STREAM_CODEC, recipe -> recipe.result,
                ByteBufCodecs.BOOL, ShapedRecipe::showNotification,
                ConfigShapedRecipe::new
        );

        @Override
        public MapCodec<ConfigShapedRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ConfigShapedRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
    *///?} else {
    /*public static RecipeSerializer<ConfigShapedRecipe> createSerializer() {
        return new Serializer();
    }

    public ConfigShapedRecipe(Condition condition, ResourceLocation id, String group, CraftingBookCategory category,
                              int width, int height, NonNullList<Ingredient> recipeItems, ItemStack result,
                              boolean showNotification) {
        super(id, group, category, width, height, recipeItems, result, showNotification);
        this.condition = condition;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.CONFIG_SHAPED.get();
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        return this.condition.isEnabled() && super.matches(container, level);
    }

    public static final class Serializer implements RecipeSerializer<ConfigShapedRecipe> {
        @Override
        public ConfigShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
            Condition condition = Condition.byName(GsonHelper.getAsString(json, "condition"));
            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromJson(id, json);
            return new ConfigShapedRecipe(condition, id, base.getGroup(), base.category(),
                    base.getWidth(), base.getHeight(), base.getIngredients(), base.getResultItem(null),
                    base.showNotification());
        }

        @Override
        public ConfigShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Condition condition = buf.readEnum(Condition.class);
            ShapedRecipe base = RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf);
            return new ConfigShapedRecipe(condition, id, base.getGroup(), base.category(),
                    base.getWidth(), base.getHeight(), base.getIngredients(), base.getResultItem(null),
                    base.showNotification());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ConfigShapedRecipe recipe) {
            buf.writeEnum(recipe.condition());
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    }
    *///?}

    public Condition condition() {
        return condition;
    }
}
