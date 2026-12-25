package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.util.RandomSource;

/** The carver type of {@link ClassicRavines}. */
public final class ClassicRavineCarver extends ClassicCarver {
    @Override
    boolean carve(CarveArea area, RandomSource random, int startX, int startZ, int rarity) {
        return ClassicRavines.carve(area, random, startX, startZ, rarity);
    }
}
