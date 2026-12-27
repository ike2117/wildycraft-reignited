package io.github.ike2117.wildycraft.client.world;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;

/**
 * Whose air is over the water. Rivers, beaches and the sea are biomes with a plain look of their own, so the fog, the sky and the
 * sounds of a land would end at its shore. This finds the lands around a place in the water, and how much of their air is still
 * there: all of it in a river or near a coast, and none far out at sea. Only the client asks, so nothing else about the biomes changes.
 *
 * <p>One of these serves one camera or player. Once it has seen each biome of a world, it allocates nothing.
 */
public final class GielinorAir {
    /** The first biome of the water. All after it are, too. */
    private static final int WATER = GielinorBiome.GIELINOR_BEACH.ordinal();
    private static final int BIOMES = GielinorBiome.ALL.size();
    private static final int UNSEEN = -2;
    private static final int FOREIGN = -1;
    /** Biomes of other worlds that this client was in. More than that many are forgotten. */
    private static final int MOST_KNOWN = 1024;

    /** The weights with which the game blends the biomes around a camera, in quarts. */
    private static final double[] BLEND = {0, 1, 4, 6, 4, 1, 0};
    private static final int BLENDED = 6;
    /** What they add up to in a plane. */
    private static final double ALL = 16 * 16;

    /** The lands are looked for at places so many quarts apart, up to so many blocks away. */
    private static final int STEP = 2;
    private static final int FARTHEST = 128;
    private static final int NEAREST = 40;
    /** A land's air is all there up to this part of that distance. */
    private static final double FULL = 0.375;
    /** Chunks at the edge of the view may be missing. */
    private static final int MISSING = 24;
    /** Lands closer than about so many blocks count nearly the same. */
    private static final double SOFT = 16;
    /** After so many ticks it looks around again, even from the same place, as chunks may have come. */
    private static final int STALE = 10;

    private final Reference2IntOpenHashMap<Holder<Biome>> known = new Reference2IntOpenHashMap<>();
    /** The game's object for each biome, as it was last seen. */
    private final List<Holder<Biome>> biomes = new ArrayList<>(Collections.nCopies(BIOMES, null));
    /** How much of the blend at the place each biome of the water has. */
    private final double[] water = new double[BIOMES - WATER];
    /** How much of the lands' air each of them has. Together that is 1, or 0 if there is none. */
    private final double[] lands = new double[WATER];
    private double strength;
    private boolean coast;

    private double nearX = Double.NaN;
    private double nearZ = Double.NaN;
    private long nearTime;
    private double farX = Double.NaN;
    private double farZ = Double.NaN;
    private long farTime;
    private int farRange;
    /** The world that all of this is about. This must not keep it alive after the player has left it. */
    private WeakReference<BiomeManager.NoiseBiomeSource> world = new WeakReference<>(null);

    public GielinorAir() {
        known.defaultReturnValue(UNSEEN);
    }

    /** Forgets all that it has seen. Another world has other objects for its biomes, even at the same place and time. */
    void forget() {
        known.clear();
        Collections.fill(biomes, null);
        nearX = Double.NaN;
        farX = Double.NaN;
    }

    private void enter(BiomeManager.NoiseBiomeSource level) {
        if (world.get() != level) {
            forget();
            world = new WeakReference<>(level);
        }
    }

    /** How far to look on this client: not much farther than it has chunks. */
    public static int range(Minecraft mc) {
        return Mth.clamp(mc.options.getEffectiveRenderDistance() * 16 - MISSING, NEAREST, FARTHEST);
    }

    /**
     * Looks at a place as the game would blend it, and at the lands around if there is water. Returns whether any of what the water
     * has there belongs to them.
     */
    public boolean look(BiomeManager.NoiseBiomeSource level, long time, int range, double x, double z) {
        enter(level);
        if (x != nearX || z != nearZ || time != nearTime) {
            nearX = x;
            nearZ = z;
            nearTime = time;
            blend(level);
        }
        boolean wet = false;
        for (double part : water) {
            wet |= part > 0;
        }
        if (wet) {
            lookAround(level, time, range, x, z);
        }
        return wet && strength > 0;
    }

    /** Finds the lands around a place, whether it is in the water or not. */
    public void lookAround(BiomeManager.NoiseBiomeSource level, long time, int range, double x, double z) {
        enter(level);
        if (range == farRange && !isStale(time, x, z)) {
            return;
        }
        farRange = range;
        farX = x;
        farZ = z;
        farTime = time;
        coast = false;
        Arrays.fill(lands, 0);
        double closest = range;
        double all = 0;
        int reach = range / (4 * STEP) + 1;
        int middleX = Math.floorDiv(Mth.floor(x), 4 * STEP);
        int middleZ = Math.floorDiv(Mth.floor(z), 4 * STEP);
        for (int i = 0; i < (2 * reach + 1) * (2 * reach + 1); i++) {
            int quartX = (middleX + i % (2 * reach + 1) - reach) * STEP;
            int quartZ = (middleZ + i / (2 * reach + 1) - reach) * STEP;
            double square = Mth.square(4 * quartX + 2 - x) + Mth.square(4 * quartZ + 2 - z);
            if (square >= range * range) {
                continue;
            }
            int land = index(level.getNoiseBiome(quartX, 0, quartZ));
            coast |= land >= WATER;
            if (land >= 0 && land < WATER) {
                double distance = Math.sqrt(square);
                closest = Math.min(closest, distance);
                // The nearest land has nearly all of it, and one at the edge of the view comes in from nothing.
                double weight = Mth.square((1 - distance / range) / (square + SOFT * SOFT));
                lands[land] += weight;
                all += weight;
            }
        }
        for (int i = 0; i < WATER && all > 0; i++) {
            lands[i] /= all;
        }
        double out = Mth.clamp((closest / range - FULL) / (1 - FULL), 0, 1);
        strength = all > 0 ? 1 - out * out * (3 - 2 * out) : 0;
    }

    private boolean isStale(long time, double x, double z) {
        // Not a number is never within a block of anything.
        boolean here = Math.abs(x - farX) < 1 && Math.abs(z - farZ) < 1;
        return !here && time != farTime || time < farTime || time >= farTime + STALE || Double.isNaN(farX);
    }

    /** The same weights as in the game's GaussianSampler, without the height, on which Gielinor's biomes do not depend. */
    private void blend(BiomeManager.NoiseBiomeSource level) {
        Arrays.fill(water, 0);
        double quartX = nearX / 4 - 0.5;
        double quartZ = nearZ / 4 - 0.5;
        int middleX = Mth.floor(quartX);
        int middleZ = Mth.floor(quartZ);
        for (int i = 0; i < BLENDED * BLENDED; i++) {
            int dx = i % BLENDED;
            int dz = i / BLENDED;
            int biome = index(level.getNoiseBiome(middleX - 2 + dx, 0, middleZ - 2 + dz));
            if (biome >= WATER) {
                water[biome - WATER] += Mth.lerp(quartX - middleX, BLEND[dx + 1], BLEND[dx])
                        * Mth.lerp(quartZ - middleZ, BLEND[dz + 1], BLEND[dz]) / ALL;
            }
        }
    }

    /** The number of a biome in {@link GielinorBiome}, or a negative one for any other. */
    int index(Holder<Biome> biome) {
        int index = known.getInt(biome);
        if (index == UNSEEN) {
            index = FOREIGN;
            for (int i = 0; i < BIOMES; i++) {
                index = biome.is(GielinorBiome.ALL.get(i).key()) ? i : index;
            }
            if (known.size() >= MOST_KNOWN) {
                known.clear();
            }
            known.put(biome, index);
        }
        if (index >= 0) {
            biomes.set(index, biome);
        }
        return index;
    }

    /** Whether a biome is one of the water, which has no air of its own. */
    public boolean isWater(Holder<Biome> biome) {
        return index(biome) >= WATER;
    }

    /** How much of the lands' air is at the place, from 0 to 1. */
    public double strength() {
        return strength;
    }

    /** Whether there is any water around. */
    public boolean isCoast() {
        return coast;
    }

    /** How much of that is a land's. The number is that of the land in {@link GielinorBiome}. */
    public double share(int land) {
        return land < WATER ? lands[land] : 0;
    }

    /** One of the game's biomes that this has seen at the place or around it. */
    public Holder<Biome> biome(int index) {
        return Objects.requireNonNull(biomes.get(index), "a biome that is not there");
    }

    /** How much of the game's blend at the place a biome should lose or gain, so that the water has the air of the lands. */
    public double change(int biome) {
        double given = 0;
        for (double part : water) {
            given += part * strength;
        }
        return biome >= WATER ? -strength * water[biome - WATER] : given * lands[biome];
    }

    /** The land whose air something in the water has: one of those around by chance, or -1 for none. */
    public int pick(RandomSource random) {
        double left = random.nextDouble();
        if (left >= strength) {
            return -1;
        }
        left /= strength;
        for (int i = 0; i < WATER; i++) {
            left -= lands[i];
            if (left < 0) {
                return i;
            }
        }
        return -1;
    }
}
