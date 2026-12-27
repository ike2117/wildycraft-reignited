package io.github.ike2117.wildycraft.client.world;

//? if <26.1 {
/*import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;

/^*
 * Gielinor's sky before 26.1: the Overworld's, with clouds that only the highest peaks reach. From 26.1 on the dimension's own
 * file has their height. Both come from {@code tools/gielinor/terrain.py}.
 ^/
public final class GielinorSky extends DimensionSpecialEffects.OverworldEffects {
    /^* What the dimension's file calls it. ^/
    public static final ResourceLocation ID = WildycraftMod.id("gielinor");
    private static final float CLOUDS = 256;

    @Override
    public float getCloudHeight() {
        return CLOUDS;
    }
}
*///?}
