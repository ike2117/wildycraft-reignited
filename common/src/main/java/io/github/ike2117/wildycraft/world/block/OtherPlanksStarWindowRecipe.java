package io.github.ike2117.wildycraft.world.block;

//? if >=26.1 {
import com.mojang.serialization.MapCodec;
//?}
import io.github.ike2117.wildycraft.crafting.OtherPlanksRecipe;
//? if >=26.1 {
import net.minecraft.network.codec.StreamCodec;
//?} elif <1.21 {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if <26.1 {
/*import net.minecraft.world.item.crafting.CraftingBookCategory;
*///?}
import net.minecraft.world.item.crafting.RecipeSerializer;
//? if <26.1 {
/*import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
*///?}

/** An oak Star Window of planks that no other is made of, in the pattern of its own recipes. */
public final class OtherPlanksStarWindowRecipe extends OtherPlanksRecipe {
    /** Planks, and panes of blue and yellow glass. */
    private static final String PATTERN = "PBPBYBPBP";

    //? if >=26.1 {
    public static final OtherPlanksStarWindowRecipe INSTANCE = new OtherPlanksStarWindowRecipe();
    public static final RecipeSerializer<OtherPlanksStarWindowRecipe> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    //?} else {
    /*public static final RecipeSerializer<OtherPlanksStarWindowRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(OtherPlanksStarWindowRecipe::new);
    *///?}

    //? if >=26.1 {
    public OtherPlanksStarWindowRecipe() {
        super();
    }

    @Override
    public RecipeSerializer<OtherPlanksStarWindowRecipe> getSerializer() {
        return SERIALIZER;
    }
    //?} elif >=1.21 {
    /*public OtherPlanksStarWindowRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?} else {
    /*public OtherPlanksStarWindowRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?}

    @Override
    protected String pattern() {
        return PATTERN;
    }

    @Override
    protected boolean fits(char part, ItemStack stack) {
        return switch (part) {
            case 'B' -> stack.is(Items.BLUE_STAINED_GLASS_PANE);
            case 'Y' -> stack.is(Items.YELLOW_STAINED_GLASS_PANE);
            default -> stack.is(ItemTags.PLANKS);
        };
    }

    @Override
    protected ItemStack made() {
        return new ItemStack(VillageBlocks.oakStarWindow(), VillageBlocks.PER_CRAFT);
    }
}
