package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;

/**
 * The mist of Tirannwn before 26.1, when a biome had a colour for its fog but no distance. From 26.1 on the biome's own file
 * has these numbers, which come from {@code tools/gielinor/biomes.py}.
 */
public final class ElvenMist {
    private static final float START = 18;
    private static final float END = 88;
    private static final float SKY_END = 128;
    /** It fades in over this many quarts to each side of the forest's border, about as its colour does. */
    private static final int AROUND = 4;

    private ElvenMist() {
    }

    /** How much of the mist there is at a place: 0 outside the forest, 1 well inside, and never a sudden change. */
    public static float at(LevelReader level, double x, double y, double z) {
        // A quart weighs less the farther its middle is from the place.
        double quartX = x / 4 - 0.5;
        double quartZ = z / 4 - 0.5;
        int middleX = Mth.floor(quartX);
        int middleZ = Mth.floor(quartZ);
        int quartY = QuartPos.fromBlock(Mth.floor(y));
        double mist = 0;
        double all = 0;
        for (int dx = 1 - AROUND; dx <= AROUND; dx++) {
            for (int dz = 1 - AROUND; dz <= AROUND; dz++) {
                double weight = (AROUND - Math.abs(middleX + dx - quartX)) * (AROUND - Math.abs(middleZ + dz - quartZ));
                all += weight;
                if (level.getNoiseBiome(middleX + dx, quartY, middleZ + dz).is(GielinorBiome.TIRANNWN_FOREST.key())) {
                    mist += weight;
                }
            }
        }
        return (float) (mist / all);
    }

    /** Where the fog begins. It is never farther away than without the mist, so that blindness stays what it is. */
    public static float start(float mist, float start) {
        return Mth.lerp(mist, start, Math.min(start, START));
    }

    /** Where the fog ends, on the ground or in the sky. */
    public static float end(float mist, float end, boolean sky) {
        return Mth.lerp(mist, end, Math.min(end, sky ? SKY_END : END));
    }
}
