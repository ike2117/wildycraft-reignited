package io.github.ike2117.wildycraft.client.world;

//? if >=26.1 {
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Gives the water around a camera the air of the lands from 26.1 on, where a biome's attributes hold all of it: the fog, the sky, the
 * clouds and the light. The game has just added up how much of its blend each biome has. This moves the water's part to the lands.
 */
public final class GielinorAirBlend {
    /** What the weights of the game's GaussianSampler add up to. */
    private static final double ALL = 16 * 16 * 16;

    private final GielinorAir air = new GielinorAir();

    public void blend(Level level, Vec3 eye, SpatialAttributeInterpolator blended) {
        if (level.dimension() != GielinorWorld.GIELINOR
                || !air.look(level, level.getGameTime(), GielinorAir.range(Minecraft.getInstance()), eye.x, eye.z)) {
            return;
        }
        for (int i = 0; i < GielinorBiome.ALL.size(); i++) {
            double change = air.change(i);
            if (change != 0) {
                blended.accumulate(change * ALL, air.biome(i).value().getAttributes());
            }
        }
    }
}
//?}
