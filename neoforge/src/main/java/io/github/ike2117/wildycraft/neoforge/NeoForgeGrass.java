package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.world.GielinorTints;
import net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier.ColorModifier;

/** The grass colour modifier that {@code META-INF/enumextensions.json} adds. */
public final class NeoForgeGrass {
    private NeoForgeGrass() {
    }

    /** NeoForge asks for each argument of the enum constant by its index: its name, and what it does. */
    public static Object painted(int index, Class<?> type) {
        if (index == 0) {
            return type.cast(GielinorTints.PAINTED);
        }
        ColorModifier modifier = GielinorTints::grass;
        return type.cast(modifier);
    }
}
