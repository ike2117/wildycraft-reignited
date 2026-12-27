package io.github.ike2117.wildycraft.world.carver;

import net.minecraft.util.RandomSource;

/** The carver type of {@link ClassicCaves}. */
public final class ClassicCaveCarver extends ClassicCarver {
    @Override
    int count(RandomSource random, int rarity) {
        return ClassicCaves.count(random, rarity);
    }

    @Override
    boolean carve(CarveArea area, RandomSource random, int startX, int startZ, int count) {
        return ClassicCaves.carve(area, random, startX, startZ, count);
    }
}
