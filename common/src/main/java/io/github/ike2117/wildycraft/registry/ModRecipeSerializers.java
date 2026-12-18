package io.github.ike2117.wildycraft.registry;

//? if <1.21.2 {
/*import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.recipe.CountedSmeltingRecipe;
import java.util.function.Supplier;
*///?}

/** Recipe serializers ported for versions whose vanilla recipe formats cannot express a 1.7.10 recipe. */
public final class ModRecipeSerializers {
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
