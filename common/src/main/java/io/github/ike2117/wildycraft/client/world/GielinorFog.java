package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/**
 * The fog of Gielinor's lands before 26.1, when a biome had a colour for its fog but no distance. From 26.1 on the biomes' own
 * files have these numbers, which come from {@code mist} in {@code tools/gielinor/biomes.py}. Water takes them from the lands around
 * it: see {@link GielinorAir}. One of these serves one camera, and drawing a frame allocates nothing.
 */
public final class GielinorFog {
    /** How far fog and the darkness of water reach where a land has no rule for it. */
    private static final float ANY = Float.MAX_VALUE;
    /** It fades in over this many quarts to each side of a land's border, about as its colour does. */
    private static final int AROUND = 4;
    static final List<Mist> LANDS = List.of(
            new Mist(GielinorBiome.TIRANNWN_FOREST, 20, 96, 136, ANY),
            new Mist(GielinorBiome.MORYTANIA_SWAMP, 8, 64, 64, 10),
            new Mist(GielinorBiome.MORYTANIA_FOREST, 12, 82, 82, 14),
            new Mist(GielinorBiome.WILDERNESS, 24, 110, 110, ANY),
            new Mist(GielinorBiome.WILDERNESS_VOLCANIC, 17, 87, 87, ANY),
            new Mist(GielinorBiome.FREMENNIK_ICELANDS, 10, 120, 104, ANY),
            new Mist(GielinorBiome.FREMENNIK_PEAKS, 0, 92, 80, ANY));

    /** Where a land's fog begins and ends, where it ends in the sky, and how far one sees in water. */
    record Mist(GielinorBiome land, float start, float end, float skyEnd, float waterEnd) {
    }

    private final float[] shares = new float[LANDS.size()];
    private final GielinorAir air;
    private double atX = Double.NaN;
    private double atY = Double.NaN;
    private double atZ = Double.NaN;
    private long atTime;

    public GielinorFog(GielinorAir air) {
        this.air = air;
    }

    /** Looks at the lands around a place, after {@link GielinorAir#look} has. Returns false if none of them has fog of its own. */
    public boolean look(BiomeManager.NoiseBiomeSource level, long time, double x, double y, double z) {
        if (x != atX || y != atY || z != atZ || time != atTime) {
            atX = x;
            atY = y;
            atZ = z;
            atTime = time;
            measure(level);
        }
        float all = 0;
        for (float share : shares) {
            all += share;
        }
        return all > 0;
    }

    /** How much of what is near belongs to each land: 1 well inside of it, and never a sudden change. */
    private void measure(BiomeManager.NoiseBiomeSource level) {
        for (int i = 0; i < shares.length; i++) {
            shares[i] = 0;
        }
        // A quart weighs less the farther its middle is from the place.
        double quartX = atX / 4 - 0.5;
        double quartZ = atZ / 4 - 0.5;
        int middleX = Mth.floor(quartX);
        int middleZ = Mth.floor(quartZ);
        int quartY = QuartPos.fromBlock(Mth.floor(atY));
        // What the weights below add up to, wherever the place is within its quart.
        float all = AROUND * AROUND * AROUND * AROUND;
        double water = 0;
        for (int dx = 1 - AROUND; dx <= AROUND; dx++) {
            for (int dz = 1 - AROUND; dz <= AROUND; dz++) {
                double weight = (AROUND - Math.abs(middleX + dx - quartX)) * (AROUND - Math.abs(middleZ + dz - quartZ));
                Holder<Biome> biome = level.getNoiseBiome(middleX + dx, quartY, middleZ + dz);
                int land = land(biome);
                if (land >= 0) {
                    shares[land] += (float) (weight / all);
                } else if (air.isWater(biome)) {
                    water += weight / all;
                }
            }
        }
        for (int i = 0; i < shares.length && water > 0; i++) {
            shares[i] += (float) (water * air.strength() * air.share(LANDS.get(i).land().ordinal()));
        }
    }

    private static int land(Holder<Biome> biome) {
        for (int i = 0; i < LANDS.size(); i++) {
            if (biome.is(LANDS.get(i).land().key())) {
                return i;
            }
        }
        return -1;
    }

    /** Where the fog begins. It is never farther away than without a land's own, so that blindness stays what it is. */
    public float start(float usual) {
        float start = usual;
        for (int i = 0; i < shares.length; i++) {
            start += shares[i] * (Math.min(usual, LANDS.get(i).start()) - usual);
        }
        return start;
    }

    /** Where the fog ends, on the ground or in the sky. */
    public float end(float usual, boolean sky) {
        float end = usual;
        for (int i = 0; i < shares.length; i++) {
            Mist mist = LANDS.get(i);
            end += shares[i] * (Math.min(usual, sky ? mist.skyEnd() : mist.end()) - usual);
        }
        return end;
    }

    /** Where the lands' own fog begins, from the camera on where none of them has any. */
    public float ownStart() {
        float start = 0;
        for (int i = 0; i < shares.length; i++) {
            start += shares[i] * LANDS.get(i).start();
        }
        return start;
    }

    /** How far one sees under water. */
    public float waterEnd(float usual) {
        float end = usual;
        for (int i = 0; i < shares.length; i++) {
            end += shares[i] * (Math.min(usual, LANDS.get(i).waterEnd()) - usual);
        }
        return end;
    }
}
