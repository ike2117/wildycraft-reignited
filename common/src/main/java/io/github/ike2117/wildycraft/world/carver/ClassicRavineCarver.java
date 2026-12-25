package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.util.RandomSource;

/** The carver type of {@link ClassicRavines}. */
public final class ClassicRavineCarver extends ClassicCarver {
    @Override
    int count(RandomSource random, int rarity) {
        return ClassicRavines.count(random, rarity);
    }

    @Override
    boolean carve(CarveArea area, RandomSource random, int startX, int startZ, int count) {
        return ClassicRavines.carve(area, random, startX, startZ);
    }
}
