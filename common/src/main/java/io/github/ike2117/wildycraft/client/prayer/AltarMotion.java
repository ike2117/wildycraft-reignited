package io.github.ike2117.wildycraft.client.prayer;

import net.minecraft.util.Mth;

/**
 * How a player moves through one of the two altar gestures, as key poses over time. Lengths are skin pixels: y is up from the
 * floor, z ahead and x out to the side of each limb. Between two keys every value runs smoothly and never beyond them, so a knee
 * that rests on the floor stays there.
 */
final class AltarMotion {
    static final int PELVIS_Y = 0;
    static final int PELVIS_Z = 1;
    /** Forward lean of the hips, and how much further the ribs bend from there. */
    static final int LEAN = 2;
    static final int SPINE = 3;
    static final int HEAD = 4;
    static final int HAND_X = 5;
    static final int HAND_Y = 6;
    static final int HAND_Z = 7;
    static final int ELBOW_OUT = 8;
    static final int RIGHT_Y = 9;
    static final int RIGHT_Z = 10;
    static final int LEFT_Y = 11;
    static final int LEFT_Z = 12;
    static final int SIZE = 13;
    static final int OFFER_TICKS = 32;
    static final int RESTORE_TICKS = 38;

    /** One knee goes down and then the other, the hands meet, the head sinks as the light comes, and a foot leads back up. */
    private static final double[][] RESTORE = {
        // time, hips y z, lean, spine, head, hand x y z, elbow, right foot y z, left foot y z
        {0, 12, 0, 0, 0, 0, 5, 12, 0, 0.2, 0, 0, 0, 0},
        {3, 11.9, -0.3, -0.05, -0.04, -0.06, 4.6, 13.2, 2.6, 0.6, 0.3, -0.8, 0, 0},
        {6.5, 9.1, -0.9, 0.20, 0.10, 0.22, 3.0, 14.2, 5.6, 0.7, 2, -4.3, 0, 0.3},
        {8.5, 7.6, -1.5, 0.22, 0.16, 0.36, 1.8, 14.6, 6.4, 0.7, 2, -4.7, 1.2, -2.6},
        {10.5, 6.6, -2.2, 0.15, 0.27, 0.52, 1.2, 14.4, 6.2, 0.6, 2, -4.7, 2, -4.7},
        {12.5, 7.1, -1.9, 0.12, 0.22, 0.46, 1.1, 15.3, 6.3, 0.55, 2, -4.7, 2, -4.7},
        {16, 7.0, -1.9, 0.13, 0.25, 0.52, 1.1, 15.2, 6.3, 0.55, 2, -4.7, 2, -4.7},
        {21, 6.4, -2.6, 0.30, 0.52, 1.02, 1.1, 12.6, 7.0, 0.5, 2, -4.7, 2, -4.7},
        {25, 6.5, -2.5, 0.27, 0.46, 0.90, 1.1, 13.0, 6.9, 0.5, 2, -4.7, 2, -4.7},
        {28, 7.5, -1.6, 0.20, 0.14, 0.24, 1.6, 15.0, 6.2, 0.6, 2, -4.7, 1.4, -1.6},
        {31, 9.3, -0.6, 0.26, 0.10, 0.10, 3.0, 14.2, 4.8, 0.6, 2, -4.2, 0, 1.0},
        {34.5, 11.6, 0, 0.06, 0.03, 0.02, 4.6, 12.6, 1.8, 0.4, 0.5, -1.2, 0, 0.5},
        {38, 12, 0, 0, 0, 0, 5, 12, 0, 0.2, 0, 0, 0, 0},
    };
    /** The offering is gathered in and laid down with a step towards the altar; the hands stay out over it until the light has it. */
    private static final double[][] OFFER = {
        {0, 12, 0, 0, 0, 0, 5, 12, 0, 0.2, 0, 0, 0, 0},
        {3.5, 11.6, -0.9, -0.06, 0.02, 0.24, 2.4, 16.2, 4.4, 0.9, 0, -0.6, 0, 0},
        {5, 11.5, -0.7, -0.03, 0.03, 0.22, 2.3, 17.0, 4.8, 0.9, 0, -0.9, 0.9, 1.4},
        {9.5, 10.5, 1.8, 0.20, 0.34, 0.44, 2.5, 17.0, 13.8, 0.6, 0.5, -2.4, 0, 4.4},
        {11, 10.4, 1.9, 0.21, 0.36, 0.48, 2.7, 15.9, 13.9, 0.6, 0.5, -2.4, 0, 4.4},
        {13, 10.8, 1.5, 0.15, 0.25, 0.36, 3.6, 18.2, 13.0, 0.5, 0.4, -2.3, 0, 4.4},
        {18, 10.7, 1.6, 0.16, 0.27, 0.30, 3.8, 18.4, 13.1, 0.5, 0.4, -2.3, 0, 4.4},
        {22.5, 10.9, 1.3, 0.10, 0.16, 0.02, 4.4, 19.4, 12.0, 0.4, 0.4, -2.2, 0, 4.2},
        {26, 11.4, 0.6, 0.04, 0.04, -0.08, 5.2, 16.6, 7.6, 0.3, 0.2, -1.4, 0.7, 2.4},
        {32, 12, 0, 0, 0, 0, 5, 12, 0, 0.2, 0, 0, 0, 0},
    };

    private AltarMotion() {
    }

    static int ticks(boolean offering) {
        return offering ? OFFER_TICKS : RESTORE_TICKS;
    }

    static float smooth(double t) {
        double u = Mth.clamp(t, 0.0, 1.0);
        return (float) (u * u * (3 - 2 * u));
    }

    /** From 0 before {@code from} to 1 after {@code to}. */
    static float smooth(double t, double from, double to) {
        return smooth((t - from) / (to - from));
    }

    /** The hands circle over the offering in turns while the light gathers: how much they do. */
    static float circling(double time) {
        return smooth(time, 11, 13.5) * (1 - smooth(time, 20, 24));
    }

    /** Where in its circle a hand is, in radians. The two are opposite each other. */
    static double circle(double time, int side) {
        return (time - 11) * 2 * Math.PI / 6.5 + (side > 0 ? Math.PI : 0);
    }

    /** Writes the pose at a time into {@code to}. */
    static void sample(boolean offering, double time, double[] to) {
        double[][] keys = offering ? OFFER : RESTORE;
        int i = 0;
        while (i < keys.length - 2 && keys[i + 1][0] <= time) {
            i++;
        }
        double span = keys[i + 1][0] - keys[i][0];
        double f = Mth.clamp((time - keys[i][0]) / span, 0, 1);
        for (int k = 0; k < SIZE; k++) {
            double a = keys[i][k + 1];
            double b = keys[i + 1][k + 1];
            double in = slope(keys, i, k + 1) * span;
            double out = slope(keys, i + 1, k + 1) * span;
            to[k] = a + f * (in + f * (3 * (b - a) - 2 * in - out + f * (in + out - 2 * (b - a))));
        }
    }

    /** How fast a value changes at a key: not at all where it turns around, at the ends and where it rests. */
    private static double slope(double[][] keys, int i, int k) {
        if (i == 0 || i == keys.length - 1) {
            return 0;
        }
        double before = (keys[i][k] - keys[i - 1][k]) / (keys[i][0] - keys[i - 1][0]);
        double after = (keys[i + 1][k] - keys[i][k]) / (keys[i + 1][0] - keys[i][0]);
        return before * after <= 0 ? 0 : 2 * before * after / (before + after);
    }
}
