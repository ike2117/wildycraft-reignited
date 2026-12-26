package io.github.ike2117.wildycraft.world;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Paints Gielinor's grass and leaves in patches, from straw over a biome's own green to a deep one, as if with a brush.
 * Biomes ask for it as the grass colour modifier "wildycraft:painted", which each mod loader's module registers. Only
 * Gielinor's biomes do, so no other dimension changes.
 */
public final class GielinorTints {
    /** The colour of leaves in the inventory: Misthalin's, as items have no biome. */
    public static final int LEAVES = 0x71962F;
    /** The id of the grass colour modifier in biome files. */
    public static final String PAINTED = "wildycraft:painted";
    /** The same with teal patches, as in Isafdar: "wildycraft:mystic". */
    public static final String MYSTIC = "wildycraft:mystic";
    /** Where the wind blows to in the cold lands: trees lean that way, and snow flies. */
    public static final double LEE_X = 0.86;
    public static final double LEE_Z = 0.5;
    private static final int TEAL = 0x2B8C78;
    private static final double GLADE = 1 / 85.0;
    private static final double GLADE_AT = 317;
    private static final SimplexNoise NOISE = new SimplexNoise(RandomSource.create(20_071_204));
    private static final double WIDE = 1 / 110.0;
    private static final double PATCH = 1 / 34.0;
    private static final double TUFT = 1 / 7.0;
    private static final double DRIFT = 1 / 13.0;
    private static final double TREE = 1 / 11.0;
    /** Tones there are to each side of a biome's own. Fewer give harder edges between patches. */
    private static final double TONES = 4;

    private GielinorTints() {
    }

    public static int grass(double x, double z, int colour) {
        double tone = 0.65 * NOISE.getValue(x * WIDE, z * WIDE) + 0.6 * NOISE.getValue(x * PATCH, z * PATCH)
                + 0.16 * NOISE.getValue(x * TUFT, z * TUFT);
        return shift(colour, Math.round(tone * TONES) / TONES);
    }

    /** Fades from the biome's own colour into teal and back. */
    public static int mystic(double x, double z, int colour) {
        double teal = teal(x, z);
        int red = blend(colour >> 16, TEAL >> 16, teal);
        int green = blend(colour >> 8, TEAL >> 8, teal);
        int blue = blend(colour, TEAL, teal);
        return grass(x, z, colour & 0xFF000000 | red << 16 | green << 8 | blue);
    }

    /** Whether the grass of such a biome is mostly teal at a place. Teal mushrooms grow there. */
    public static boolean isTeal(double x, double z) {
        return teal(x, z) > 0.6;
    }

    /** Whether snow has drifted over bare rock at a place, in the cold lands. */
    public static boolean isDrift(double x, double z) {
        return NOISE.getValue(x * DRIFT, z * DRIFT) > 0.35;
    }

    private static double teal(double x, double z) {
        double value = NOISE.getValue(x * GLADE + GLADE_AT, z * GLADE - GLADE_AT) + 0.18 * NOISE.getValue(x * PATCH, z * PATCH);
        return Mth.smoothstep(Mth.clamp((value - 0.1) / 0.55, 0, 1));
    }

    private static int blend(int from, int to, double part) {
        return (int) Math.round(Mth.lerp(part, from & 0xFF, to & 0xFF));
    }

    /** Less than the grass, and in patches the size of a tree. */
    public static int leaves(double x, double z, int colour) {
        return shift(colour, 0.85 * NOISE.getValue(x * TREE, z * TREE) + 0.45 * NOISE.getValue(x * WIDE, z * WIDE));
    }

    /** From deep and cool at -1 to dry and yellow at 1. */
    private static int shift(int colour, double tone) {
        double dry = Mth.clamp(tone, 0, 1);
        double deep = Mth.clamp(-tone, 0, 1);
        int red = scale(colour >> 16, 1 + 0.36 * dry - 0.34 * deep);
        int green = scale(colour >> 8, 1 + 0.1 * dry - 0.2 * deep);
        int blue = scale(colour, 1 - 0.12 * dry - 0.16 * deep);
        return colour & 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static int scale(int channel, double by) {
        return Mth.clamp((int) Math.round((channel & 0xFF) * by), 0, 0xFF);
    }
}
