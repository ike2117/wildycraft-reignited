package io.github.ike2117.wildycraft.equipment;

//? if <1.21 {
/*import com.google.gson.JsonObject;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
*///?} else {
import com.mojang.serialization.MapCodec;
//?}
import java.util.List;
//? if >=1.21 && <26.1 {
/*import net.minecraft.core.HolderLookup;
*///?}
//? if <26.1 {
/*import net.minecraft.core.RegistryAccess;
*///?}
//? if <1.21 {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
*///?} else {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
//?}
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
//? if >=26.1 {
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
//?}
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
//? if >=26.1 {
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;
//?}

/**
 * A shapeless recipe that turns a whip into its result and keeps the whip's enchantments, name and other data. The new
 * lash is unused, so the durability starts over. Vanilla's own shapeless recipe would make a plain new item.
 */
//? if >=26.1 {
public final class AbyssalTentacleRecipe extends NormalCraftingRecipe {
//?} else {
/*public final class AbyssalTentacleRecipe extends ShapelessRecipe {
*///?}
    /** Room for the 9x9 crafting tables some mods add; vanilla grids have at most 9 slots. */
    private static final int MAX_GRID_SLOTS = 81;

    //? if >=26.1 {
    private static final MapCodec<AbyssalTentacleRecipe> CODEC =
            ShapelessRecipe.MAP_CODEC.xmap(AbyssalTentacleRecipe::new, recipe -> recipe.recipe);
    private static final StreamCodec<RegistryFriendlyByteBuf, AbyssalTentacleRecipe> STREAM_CODEC =
            ShapelessRecipe.STREAM_CODEC.map(AbyssalTentacleRecipe::new, recipe -> recipe.recipe);
    public static final RecipeSerializer<AbyssalTentacleRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    /** Does everything but the result. It cannot be the superclass, whose serializer is fixed to its own class. */
    private final ShapelessRecipe recipe;

    private AbyssalTentacleRecipe(ShapelessRecipe recipe) {
        super(new Recipe.CommonInfo(recipe.showNotification()),
                new CraftingRecipe.CraftingBookInfo(recipe.category(), recipe.group()));
        this.recipe = recipe;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return recipe.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return upgraded(input.items(), recipe.assemble(input));
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return recipe.placementInfo();
    }

    @Override
    public List<RecipeDisplay> display() {
        return recipe.display();
    }

    @Override
    public RecipeSerializer<AbyssalTentacleRecipe> getSerializer() {
        return SERIALIZER;
    }
    //?} elif >=1.21 {
    /*public static final RecipeSerializer<AbyssalTentacleRecipe> SERIALIZER = new Serializer();

    private AbyssalTentacleRecipe(ShapelessRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY), recipe.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return upgraded(input.items(), super.assemble(input, registries));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    /^* Reads and writes what vanilla's shapeless recipe does. ^/
    private static final class Serializer implements RecipeSerializer<AbyssalTentacleRecipe> {
        private static final MapCodec<AbyssalTentacleRecipe> CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(AbyssalTentacleRecipe::new, recipe -> recipe);
        private static final StreamCodec<RegistryFriendlyByteBuf, AbyssalTentacleRecipe> STREAM_CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(AbyssalTentacleRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<AbyssalTentacleRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AbyssalTentacleRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
    *///?} else {
    /*public static final RecipeSerializer<AbyssalTentacleRecipe> SERIALIZER = new Serializer();

    private AbyssalTentacleRecipe(ShapelessRecipe recipe) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY),
                recipe.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        return upgraded(container.getItems(), super.assemble(container, registries));
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    /^* Reads and writes what vanilla's shapeless recipe does. ^/
    private static final class Serializer implements RecipeSerializer<AbyssalTentacleRecipe> {
        @Override
        public AbyssalTentacleRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new AbyssalTentacleRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        @Override
        public AbyssalTentacleRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new AbyssalTentacleRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buffer));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, AbyssalTentacleRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buffer, recipe);
        }
    }
    *///?}

    /** The result with the data of the whip in the grid; the plain result if a data pack's version has no whip. */
    private static ItemStack upgraded(List<ItemStack> grid, ItemStack result) {
        for (int i = 0; i < grid.size() && i < MAX_GRID_SLOTS; i++) {
            ItemStack whip = grid.get(i);
            if (!WildyWhipItem.isWhip(whip)) {
                continue;
            }
            //? if >=1.21 {
            ItemStack upgraded = whip.transmuteCopy(result.getItem(), result.getCount());
            //?} else {
            /*ItemStack upgraded = result.copy();
            CompoundTag tag = whip.getTag();
            upgraded.setTag(tag == null ? null : tag.copy());
            EquipmentPlatform.copyCapabilities(whip, upgraded);
            *///?}
            // Not by removing the damage component, which would leave the item without one.
            upgraded.setDamageValue(0);
            return upgraded;
        }
        return result;
    }
}
