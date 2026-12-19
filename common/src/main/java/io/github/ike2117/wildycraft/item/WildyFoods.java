package io.github.ike2117.wildycraft.item;

import net.minecraft.world.food.FoodProperties;

/** 1.7.10 {@code ItemFood} values as modern food properties; every Wildycraft food is also wolf food. */
public final class WildyFoods {
    private WildyFoods() {
    }

    /**
     * @param nutrition          1.7.10 heal amount
     * @param saturationModifier 1.7.10 saturation modifier; saturation is {@code nutrition * modifier * 2} in both
     * @param alwaysEdible       edible at full hunger ({@code setAlwaysEdible})
     */
    public static FoodProperties food(int nutrition, float saturationModifier, boolean alwaysEdible) {
        FoodProperties.Builder builder = new FoodProperties.Builder().nutrition(nutrition);
        //? if >=1.20.5 {
        // Wolves read the minecraft:wolf_food item tag instead of a meat flag.
        builder.saturationModifier(saturationModifier);
        if (alwaysEdible) {
            builder.alwaysEdible();
        }
        //?} else {
        /*builder.saturationMod(saturationModifier).meat();
        if (alwaysEdible) {
            builder.alwaysEat();
        }
        *///?}
        return builder.build();
    }
}
