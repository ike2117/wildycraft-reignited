package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.recipe.TuneWeaponRecipe;
import io.github.ike2117.wildycraft.recipe.ChargeMonsterExamineRecipe;
import io.github.ike2117.wildycraft.recipe.PlankMakeRecipe;
import io.github.ike2117.wildycraft.recipe.BakeFoodRecipe;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.recipe.AwkwardPotionRecipe;
import io.github.ike2117.wildycraft.recipe.ConfigShapedRecipe;
import io.github.ike2117.wildycraft.recipe.DruidRechargeRecipe;
//? if <1.21.2 {
/*import io.github.ike2117.wildycraft.recipe.CountedSmeltingRecipe;
*///?}
//? if <1.20.5 {
/*import io.github.ike2117.wildycraft.recipe.EmptyDruidPouchRecipe;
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

    // wildycraft:druid_recharge, a Druid Pouch plus plants restores its charge (all Minecraft versions).
    public static final Supplier<RecipeSerializer<DruidRechargeRecipe>> DRUID_RECHARGE =
            PlatformServices.INSTANCE.registerRecipeSerializer("druid_recharge", DruidRechargeRecipe::createSerializer);

    // wildycraft:empty_druid_pouch, a shaped recipe whose result is fully damaged (before 1.20.5 only).
    //? if <1.20.5 {
    /*public static final Supplier<EmptyDruidPouchRecipe.Serializer> EMPTY_DRUID_POUCH =
            PlatformServices.INSTANCE.registerRecipeSerializer("empty_druid_pouch", EmptyDruidPouchRecipe.Serializer::new);
    *///?}

    // wildycraft:smelting, a smelting recipe whose result has a count (before 1.21.2 only).
    //? if <1.21.2 {
    /*public static final Supplier<CountedSmeltingRecipe.Serializer> SMELTING =
            PlatformServices.INSTANCE.registerRecipeSerializer("smelting", CountedSmeltingRecipe.Serializer::new);
    *///?}

    public static final Supplier<RecipeSerializer<BakeFoodRecipe>> BAKE_FOOD =
            PlatformServices.INSTANCE.registerRecipeSerializer("bake_food", BakeFoodRecipe::createSerializer);

    public static final Supplier<RecipeSerializer<PlankMakeRecipe>> PLANK_MAKE =
            PlatformServices.INSTANCE.registerRecipeSerializer("plank_make", PlankMakeRecipe::createSerializer);

    public static final Supplier<RecipeSerializer<ChargeMonsterExamineRecipe>> CHARGE_MONSTER_EXAMINE =
            PlatformServices.INSTANCE.registerRecipeSerializer("charge_monster_examine", ChargeMonsterExamineRecipe::createSerializer);

    public static final Supplier<RecipeSerializer<TuneWeaponRecipe>> TUNE_WEAPON =
            PlatformServices.INSTANCE.registerRecipeSerializer("tune_weapon", TuneWeaponRecipe::createSerializer);

    private ModRecipeSerializers() {
    }

    /** Loads this class, which registers its serializers. */
    public static void register() {
    }
}
