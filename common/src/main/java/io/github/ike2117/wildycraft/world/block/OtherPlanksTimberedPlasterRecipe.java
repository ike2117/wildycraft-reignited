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

/** Oak Timbered Plaster of planks that no other is made of, in the pattern of its own recipes. */
public final class OtherPlanksTimberedPlasterRecipe extends OtherPlanksRecipe {
    /** Planks, sticks and calcite. */
    private static final String PATTERN = "P/P/C/P/P";

    //? if >=26.1 {
    public static final OtherPlanksTimberedPlasterRecipe INSTANCE = new OtherPlanksTimberedPlasterRecipe();
    public static final RecipeSerializer<OtherPlanksTimberedPlasterRecipe> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    //?} else {
    /*public static final RecipeSerializer<OtherPlanksTimberedPlasterRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(OtherPlanksTimberedPlasterRecipe::new);
    *///?}

    //? if >=26.1 {
    public OtherPlanksTimberedPlasterRecipe() {
        super();
    }

    @Override
    public RecipeSerializer<OtherPlanksTimberedPlasterRecipe> getSerializer() {
        return SERIALIZER;
    }
    //?} elif >=1.21 {
    /*public OtherPlanksTimberedPlasterRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?} else {
    /*public OtherPlanksTimberedPlasterRecipe(ResourceLocation id, CraftingBookCategory category) {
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
            case '/' -> stack.is(Items.STICK);
            case 'C' -> stack.is(Items.CALCITE);
            default -> stack.is(ItemTags.PLANKS);
        };
    }

    @Override
    protected ItemStack made() {
        return new ItemStack(VillageBlocks.oakTimberedPlaster(), VillageBlocks.PLASTER_PER_CRAFT);
    }
}
