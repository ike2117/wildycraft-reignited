package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.recipe.AwkwardPotionRecipe;
import io.github.ike2117.wildycraft.recipe.ConfigShapedRecipe;
//? if <1.21.2 {
/*import io.github.ike2117.wildycraft.recipe.CountedSmeltingRecipe;
*///?}
import java.util.function.Supplier;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Recipe serializers ported from 1.7.10 Wildycraft. */
public final class ModRecipeSerializers {
    // wildycraft:config_shaped, a shaped recipe gated by WildycraftConfig (all Minecraft versions).
    public static final Supplier<RecipeSerializer<ConfigShapedRecipe>> CONFIG_SHAPED =
            PlatformServices.INSTANCE.registerRecipeSerializer("config_shaped", ConfigShapedRecipe::createSerializer);

    // wildycraft:awkward_potion_shapeless, a shapeless recipe that needs an Awkward Potion (all Minecraft versions).
    public static final Supplier<RecipeSerializer<AwkwardPotionRecipe>> AWKWARD_POTION_SHAPELESS =
            PlatformServices.INSTANCE.registerRecipeSerializer("awkward_potion_shapeless", AwkwardPotionRecipe::createSerializer);

    // wildycraft:smelting, a smelting recipe whose result has a count (before 1.21.2 only).
    //? if <1.21.2 {
    /*public static final Supplier<CountedSmeltingRecipe.Serializer> SMELTING =
            PlatformServices.INSTANCE.registerRecipeSerializer("smelting", CountedSmeltingRecipe.Serializer::new);
    *///?}

    private ModRecipeSerializers() {
    }

    /** Loads this class, which registers its serializers. */
    public static void register() {
    }
}
