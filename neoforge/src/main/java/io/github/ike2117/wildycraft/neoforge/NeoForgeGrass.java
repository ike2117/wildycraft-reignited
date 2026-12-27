package io.github.ike2117.wildycraft.neoforge;

import io.github.ike2117.wildycraft.world.GielinorTints;
import net.minecraft.world.level.biome.BiomeSpecialEffects.GrassColorModifier.ColorModifier;

/** The grass colour modifiers that {@code META-INF/enumextensions.json} adds. */
public final class NeoForgeGrass {
    private NeoForgeGrass() {
    }

    /** NeoForge asks for each argument of the enum constant by its index: its name, and what it does. */
    public static Object painted(int index, Class<?> type) {
        return argument(index, type, GielinorTints.PAINTED, GielinorTints::grass);
    }

    /** The same for the other one. */
    public static Object mystic(int index, Class<?> type) {
        return argument(index, type, GielinorTints.MYSTIC, GielinorTints::mystic);
    }

    private static Object argument(int index, Class<?> type, String name, ColorModifier modifier) {
        return type.cast(index == 0 ? name : modifier);
    }
}
