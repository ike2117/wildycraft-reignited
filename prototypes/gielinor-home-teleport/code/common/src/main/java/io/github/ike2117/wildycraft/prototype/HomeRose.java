package io.github.ike2117.wildycraft.prototype;

import io.github.ike2117.wildycraft.prototype.Figure.Pose;
import org.joml.Vector3d;

/**
 * THROWAWAY PROTOTYPE. The inner ring and the star as one line that never leaves the ground: a chord, a bit of the ring back, the next chord, twice
 * around. It passes every part exactly once.
 */
final class HomeRose {
    /** Radius of the inner ring and of the points of the star, in blocks. */
    static final double RING = 0.84;
    static final double POINTS = 0.82;
    /** Over how many eighths of the ring each stroke goes: three for a chord, one for a bit of the ring. */
    static final int[] STROKES = {3, -1, 3, -1, 3, -1, 3, 3, -1, 3, -1, 3, -1, 3, -1, -1};
    static final int FIRST = -1;
    private static final double CHORD = 4.6;
    private static final double BIT = 1.9;
    /** How long the chalk takes from the outer circle to the inner one. */
    static final int REACH = 6;
    static final int DRAWING = 52;
    private static final double EIGHTH = Math.PI / 4;

    private HomeRose() {
    }

    static double seconds(int stroke) {
        return STROKES[stroke] == 3 ? CHORD : BIT;
    }

    /** When a stroke begins, in ticks since the chalk touched the ground. */
    static double begins(int stroke) {
        double at = 0;
        for (int i = 0; i < stroke; i++) {
            at += seconds(i);
        }
        return at;
    }

    /** How much of a stroke is drawn; slower at its ends. */
    static double done(int stroke, double time) {
        double f = Math.min(1, Math.max(0, (time - begins(stroke)) / seconds(stroke)));
        return 0.5 * f + 0.5 * f * f * (3 - 2 * f);
    }

    static int corner(int stroke) {
        int at = FIRST;
        for (int i = 0; i < stroke; i++) {
            at += STROKES[i];
        }
        return at;
    }

    /** Radius in blocks and angle of the chalk, the angle without jumps. */
    private static double[] tip(double time) {
        int i = 0;
        while (i < STROKES.length - 1 && time >= begins(i + 1)) {
            i++;
        }
        double f = done(i, time);
        double from = corner(i) * EIGHTH;
        if (STROKES[i] != 3) {
            return new double[]{RING, from - f * EIGHTH};
        }
        double half = 1.5 * EIGHTH;
        double across = (2 * f - 1) * Math.sin(half);
        return new double[]{POINTS * Math.hypot(Math.cos(half), across), from + half + Math.atan2(across, Math.cos(half))};
    }

    /** The body turns evenly, a little ahead of the chalk so that it stays on the right. */
    static double body(double time) {
        double sum = 0;
        for (int i = -8; i <= 8; i++) {
            // Before and after it, as if the drawing went on evenly.
            double inside = Math.min(DRAWING, Math.max(0, time + i));
            sum += tip(inside)[1] + (time + i - inside) * 4 * Math.PI / DRAWING;
        }
        return sum / 17 + 0.36;
    }

    static Pose pose(double time, Pose bent) {
        double[] at = tip(time);
        double r = at[0] / Figure.PIXEL;
        double angle = at[1] - body(time);
        double far = (r - 5) / 9;
        Vector3d chalk = new Vector3d(r * Math.sin(angle), 0.3, r * Math.cos(angle));
        Vector3d way = new Vector3d(0.35 * Math.sin(angle), -0.9, 0.1 + 0.3 * far).normalize();
        Vector3d hand = new Vector3d(chalk).fma(-6, way);
        return bent.with(Pose.HAND_R, hand.x, hand.y, hand.z).with(Pose.CHALK, way.x, way.y, way.z)
                .with(Pose.PELVIS, 0, 6.6 + 0.3 * far, -4.6 + 1.6 * far).with(Pose.PELVIS_TURN, 0, Math.toRadians(42 + 10 * far), 0)
                .with(Pose.SPINE, Math.toRadians(22), 0.45 * angle + 0.25).with(Pose.HEAD, Math.toRadians(-20), 0.3 * angle)
                .with(Pose.HAND_L, 7, 8.5, 3.5 - 2 * far)
                .with(Pose.FOOT_R, -3.4, 0, 0.8).with(Pose.FOOT_L, 3.4, 0, -0.6);
    }

    static Pose mix(Pose a, Pose b, double f) {
        double[] now = new double[Pose.SIZE];
        for (int i = 0; i < now.length; i++) {
            now[i] = a.v[i] + (b.v[i] - a.v[i]) * f;
        }
        return new Pose(now);
    }
}
