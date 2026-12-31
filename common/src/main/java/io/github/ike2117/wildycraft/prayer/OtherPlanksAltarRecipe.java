package io.github.ike2117.wildycraft.prayer;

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

/** An oak prayer altar of planks that no other altar is made of, in the pattern of the altars' own recipes. */
public final class OtherPlanksAltarRecipe extends OtherPlanksRecipe {
    /** Gold, wool, bones and planks. */
    private static final String PATTERN = "GWGPBPPPP";

    //? if >=26.1 {
    public static final OtherPlanksAltarRecipe INSTANCE = new OtherPlanksAltarRecipe();
    public static final RecipeSerializer<OtherPlanksAltarRecipe> SERIALIZER =
            new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    //?} else {
    /*public static final RecipeSerializer<OtherPlanksAltarRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(OtherPlanksAltarRecipe::new);
    *///?}

    //? if >=26.1 {
    public OtherPlanksAltarRecipe() {
        super();
    }

    @Override
    public RecipeSerializer<OtherPlanksAltarRecipe> getSerializer() {
        return SERIALIZER;
    }
    //?} elif >=1.21 {
    /*public OtherPlanksAltarRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    *///?} else {
    /*public OtherPlanksAltarRecipe(ResourceLocation id, CraftingBookCategory category) {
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
            case 'G' -> stack.is(Items.GOLD_INGOT);
            case 'W' -> stack.is(Items.WHITE_WOOL);
            case 'B' -> stack.is(Items.BONE_BLOCK);
            default -> stack.is(ItemTags.PLANKS);
        };
    }

    @Override
    protected ItemStack made() {
        return new ItemStack(PrayerContent.OAK.get());
    }
}
