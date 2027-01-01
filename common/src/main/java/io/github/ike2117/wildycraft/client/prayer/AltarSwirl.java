package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.prayer.AltarMotion.smooth;

import org.joml.Vector3d;

/**
 * The course of what sweeps around an offering: in Old School RuneScape a band of blue light comes up around bones on an altar,
 * circles them ever wider and faster, and flies off upwards as they vanish.
 */
final class AltarSwirl {
    static final double AROUND = 2 * Math.PI;

    private AltarSwirl() {
    }

    /** How much of it shows. */
    static double shown(double t) {
        return smooth(t, 9.5, 13) * (1 - smooth(t, 31, 39));
    }

    /** How far its front has come around, in turns. */
    static double head(double t) {
        double s = Math.max(0, t - 9);
        return 0.055 * s + 0.0018 * s * s;
    }

    /** How long it is, in turns. */
    static double length(double t) {
        return 0.14 + 0.58 * smooth(t, 9, 22) - 0.44 * smooth(t, 30, 39);
    }

    /** The place {@code back} turns behind its front. */
    static void place(double t, double start, double back, Vector3d to) {
        // What is further back is a little behind in everything, so that the end trails after the front as it leaves.
        double then = t - 6 * back;
        double radius = 0.30 + 0.30 * smooth(then, 10, 24) + 0.22 * smooth(then, 26, 37);
        double angle = start + (head(t) - back) * AROUND;
        double lift = 0.12 * smooth(then, 10, 20) + 1.55 * smooth(then, 22, 39);
        to.set(Math.sin(angle) * radius, 1.0 + lift + 0.09 * Math.sin(angle - start + 0.8), Math.cos(angle) * radius);
    }
}
