package io.github.ike2117.wildycraft.client.teleport;

import io.github.ike2117.wildycraft.client.teleport.HomeFigure.Pose;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportPhase;
import java.util.Arrays;

/**
 * When what happens in the home teleport, in ticks, and how the player is posed then. There are two tracks: one until they
 * are gone and one from their arrival. The reading waits for the light from the book, so times come in two kinds: those
 * that have really gone by, and those of the script, which stand still meanwhile.
 */
final class HomeMotion {
    /** Radius of the circle that the player draws, in skin pixels. */
    static final double REACH = 21.5;
    static final int DRAW = 22;
    static final int DRAWN = 78;
    static final int SEATED = 100;
    static final int BOOK_OUT = 112;
    static final int OPENED = 136;
    static final int RUNES = 140;
    static final int PER_RUNE = 7;
    static final int CHARGE = 199;
    static final int CLAP = 234;
    static final int GONE = 238;
    /** After the arrival. */
    static final int SHUT = 34;
    static final int AWAY = SHUT + 4;
    private static final int STOOD = AWAY + 34;
    /** When light first comes out of the book, and how long the reading waits for it. */
    static final int SPILL = OPENED - 6;
    private static final int WAITS_AT = OPENED + 1;
    private static final int WAITS = 16;
    /** The moment they are gone, in ticks that have really gone by. */
    static final int GONE_REAL = GONE + WAITS;
    private static final int STEPS = 7;
    /** When they turn around to face their own camera, and away from it again before they walk on. */
    private static final double[] TURNS = {2, 13};
    private static final double[] TURNS_BACK = {STOOD - 8, HomeTeleportPhase.CONTROL_TICKS - 2};
    /** Values that change sides for a left-handed player: a pair for each value of the right hand, elbow, foot, knee and grip. */
    private static final int[][] PAIRS = {{Pose.HAND_R, Pose.HAND_L, 3}, {Pose.ELBOW_R, Pose.ELBOW_L, 3}, {Pose.FOOT_R, Pose.FOOT_L, 3},
            {Pose.KNEE_R, Pose.KNEE_L, 3}, {Pose.GRIP_R, Pose.GRIP_L, 1}};
    /** Values that change their sign: places to the left, and turns that are not a nod. */
    private static final int[] SIGNS = {Pose.TURN, Pose.PELVIS, Pose.PELVIS_TURN, Pose.PELVIS_TURN + 2, Pose.SPINE + 1, Pose.HEAD + 1, Pose.HAND_R,
            Pose.HAND_L, Pose.ELBOW_R, Pose.ELBOW_L, Pose.FOOT_R, Pose.FOOT_L, Pose.KNEE_R, Pose.KNEE_L, Pose.CHALK, Pose.BOOK, Pose.BOOK_TURN,
            Pose.BOOK_TURN + 2};

    private static final double RAD = Math.PI / 180;
    private static final Pose STAND = new Pose(new double[Pose.SIZE])
            .with(Pose.PELVIS, 0, 12, 0)
            .with(Pose.HAND_R, -6.4, 13.2, 0.8).with(Pose.HAND_L, 6.4, 13.2, 0.8)
            .with(Pose.ELBOW_R, -0.4, 0, -1).with(Pose.ELBOW_L, 0.4, 0, -1)
            .with(Pose.FOOT_R, -2.1, 0, 0).with(Pose.FOOT_L, 2.1, 0, 0)
            .with(Pose.KNEE_R, -0.1, 0, 1).with(Pose.KNEE_L, 0.1, 0, 1)
            .with(Pose.CHALK, 0, -0.3, 1)
            .with(Pose.BOOK, -4, 5, -4).with(Pose.BOOK_TURN, 90 * RAD, 0, 0);
    /** Chalk in hand, looking at it. */
    private static final Pose READY = STAND.with(Pose.HAND_R, -4.6, 17.5, 6.5).with(Pose.ELBOW_R, -0.8, -0.8, -0.4).with(Pose.CHALK, 0.25, 0.9, 0.35).with(Pose.CHALK_SIZE, 1)
            .with(Pose.HEAD, 24 * RAD, -14 * RAD);
    /** Bent low, the chalk on the ground at the edge of the circle; the ground turns under this one. */
    private static final Pose BENT = STAND.with(Pose.PELVIS, 0, 8.6, 1.4).with(Pose.PELVIS_TURN, 0, 58 * RAD, 0).with(Pose.SPINE, 24 * RAD, 8 * RAD)
            .with(Pose.HEAD, -34 * RAD, -10 * RAD)
            .with(Pose.HAND_R, -4.6, 5.5, 18.6).with(Pose.CHALK, 0.1, -0.88, 0.46).with(Pose.CHALK_SIZE, 1).with(Pose.ELBOW_R, -0.7, 0.6, -0.4)
            .with(Pose.HAND_L, 5, 8.2, 6.4).with(Pose.ELBOW_L, 1, 0.5, -0.2)
            .with(Pose.FOOT_R, -3, 0, 2.2).with(Pose.FOOT_L, 3, 0, 1.2);
    private static final Pose SIT = STAND.with(Pose.PELVIS, 0, 2.1, -1.5).with(Pose.PELVIS_TURN, 0, -4 * RAD, 0).with(Pose.SPINE, 14 * RAD, 0)
            .with(Pose.HEAD, 8 * RAD, 0)
            .with(Pose.LEG, 1.7).with(Pose.FOOT_R, 2.4, 2.3, 6.4).with(Pose.FOOT_L, -2.2, 2, 2.6)
            .with(Pose.KNEE_R, -1, 0.12, 0.35).with(Pose.KNEE_L, 1, 0.12, 0.35)
            .with(Pose.HAND_R, -7.4, 5.8, 4.2).with(Pose.HAND_L, 7.4, 5.8, 4.2)
            .with(Pose.ELBOW_R, -1, -0.2, -0.6).with(Pose.ELBOW_L, 1, -0.2, -0.6);
    private static final Pose READ = SIT.with(Pose.SPINE, 17 * RAD, 0).with(Pose.HEAD, 27 * RAD, 0)
            .with(Pose.BOOK, 0, 7.8, 9).with(Pose.BOOK_TURN, 0, 26 * RAD, 0).with(Pose.BOOK_SIZE, 1).with(Pose.BOOK_OPEN, 1)
            .with(Pose.GRIP_R, 1).with(Pose.GRIP_L, 1);

    /** Every value at one moment. */
    private record Key(double at, Pose pose) { }

    /** The chalk stays in the hand while they sit down; it goes away behind the hip. */
    private static final int KEEP = Pose.CHALK;
    private static final double[] KEPT = {-0.25, 0.35, 0.9, 1};

    private static final Key[] BEFORE = {
            // The item in the hand goes behind the hip, and the chalk comes out from there.
            new Key(0, STAND.with(Pose.BOOK, -6.6, 11.8, 2.6).with(Pose.BOOK_TURN, 70 * RAD, 50 * RAD, 0).with(Pose.BOOK_SIZE, 0.8)),
            new Key(4, STAND.with(Pose.HAND_R, -7, 12.4, -3.6).with(Pose.ELBOW_R, -0.8, 0.8, -0.5).with(Pose.HEAD, 10 * RAD, -20 * RAD)
                    .with(Pose.BOOK, -6.2, 11.6, -4.6).with(Pose.BOOK_TURN, 80 * RAD, 20 * RAD, 0).with(Pose.BOOK_SIZE, 0.45)),
            new Key(5.5, STAND.with(Pose.HAND_R, -7, 12.6, -3).with(Pose.ELBOW_R, -0.8, 0.8, -0.5).with(Pose.HEAD, 14 * RAD, -20 * RAD)
                    .with(Pose.BOOK, -5, 11, -4).with(Pose.BOOK_TURN, 85 * RAD, 10 * RAD, 0).with(Pose.CHALK_SIZE, 0.5)),
            new Key(8, READY), new Key(12, READY),
            new Key(DRAW, BENT.with(Pose.TURN, 0)),
            new Key(DRAWN, BENT.with(Pose.TURN, 2 * Math.PI)),
            // Up again, only half, and down with a small hop, the arms out.
            new Key(DRAWN + 9, STAND.with(Pose.TURN, 2 * Math.PI).with(Pose.PELVIS, 0, 12.2, 0).with(Pose.PELVIS_TURN, 0, 8 * RAD, 0).with(Pose.HEAD, 12 * RAD, 0)
                    .with(Pose.HAND_R, -8, 14, 2.5).with(Pose.HAND_L, 8, 14, 2.5).with(Pose.CHALK, -0.2, -0.4, 0.9).with(Pose.CHALK_SIZE, 1)
                    .with(Pose.FOOT_R, -2.6, 0.3, 0.5).with(Pose.FOOT_L, 2.6, 0.3, 0)),
            new Key(DRAWN + 14, SIT.with(Pose.TURN, 2 * Math.PI).with(Pose.PELVIS, 0, 8.6, -0.8).with(Pose.PELVIS_TURN, 0, 14 * RAD, 0)
                    .with(Pose.HAND_R, -11, 13, 2).with(Pose.HAND_L, 11, 13, 2).with(Pose.CHALK, -0.6, 0.2, 0.7).with(Pose.CHALK_SIZE, 0.9)
                    .with(Pose.FOOT_R, 0.6, 2.6, 4.6).with(Pose.FOOT_L, -0.4, 2.2, 3)),
            new Key(DRAWN + 18, SIT.with(Pose.TURN, 2 * Math.PI).with(Pose.PELVIS, 0, 1.9, -1.5).with(Pose.SPINE, 22 * RAD, 0).with(Pose.HEAD, 14 * RAD, 0).with(KEEP, KEPT)
                    .with(Pose.HAND_R, -9, 7.5, 4).with(Pose.HAND_L, 9, 7.5, 4)),
            new Key(SEATED, SIT.with(Pose.TURN, 2 * Math.PI).with(KEEP, KEPT)), new Key(SEATED + 4, SIT.with(Pose.TURN, 2 * Math.PI).with(KEEP, KEPT)),
            // Behind the hip, where the chalk goes and the book comes from.
            new Key(BOOK_OUT, SIT.with(Pose.TURN, 2 * Math.PI).with(Pose.HAND_R, -7.6, 5.2, -4).with(Pose.ELBOW_R, -0.8, 0.8, -0.5).with(Pose.SPINE, 10 * RAD, -14 * RAD)
                    .with(Pose.HEAD, 16 * RAD, -30 * RAD).with(Pose.CHALK, -0.2, -0.5, -0.8).with(Pose.BOOK, -6.6, 5.6, -5.4).with(Pose.BOOK_SIZE, 0.5).with(Pose.BOOK_TURN, 60 * RAD, 0, 0)),
            new Key(BOOK_OUT + 7, SIT.with(Pose.TURN, 2 * Math.PI).with(Pose.HAND_R, -8.6, 8.4, 5).with(Pose.ELBOW_R, -1, -0.2, -0.5).with(Pose.HEAD, 20 * RAD, -20 * RAD)
                    .with(Pose.BOOK, -7.6, 8.6, 7.4).with(Pose.BOOK_SIZE, 1).with(Pose.BOOK_TURN, 40 * RAD, 20 * RAD, 0).with(Pose.GRIP_R, 0.7).with(Pose.HAND_L, 5, 7, 6)),
            new Key(BOOK_OUT + 13, READ.with(Pose.TURN, 2 * Math.PI).with(Pose.BOOK_OPEN, 0).with(Pose.BOOK, 0, 7.4, 8.6).with(Pose.HEAD, 24 * RAD, 0)),
            new Key(BOOK_OUT + 15, READ.with(Pose.TURN, 2 * Math.PI).with(Pose.BOOK_OPEN, 0).with(Pose.BOOK, 0, 7.4, 8.6).with(Pose.HEAD, 24 * RAD, 0)),
            new Key(OPENED, READ.with(Pose.TURN, 2 * Math.PI)),
            new Key(CHARGE, READ.with(Pose.TURN, 2 * Math.PI)),
            new Key(CHARGE + 16, READ.with(Pose.TURN, 2 * Math.PI).with(Pose.LIFT, 5).with(Pose.HEAD, 20 * RAD, 0)),
            // Looks up from the open book as the light takes them.
            new Key(CLAP - 3, READ.with(Pose.TURN, 2 * Math.PI).with(Pose.LIFT, 9).with(Pose.HEAD, 6 * RAD, 0)),
            new Key(CLAP, READ.with(Pose.TURN, 2 * Math.PI).with(Pose.LIFT, 9.6).with(Pose.HEAD, -4 * RAD, 0)),
            new Key(GONE + 6, READ.with(Pose.TURN, 2 * Math.PI).with(Pose.LIFT, 11).with(Pose.HEAD, -10 * RAD, 0)),
    };

    private static final Pose SHUT_BOOK = READ.with(Pose.BOOK_OPEN, 0).with(Pose.BOOK, 0, 7.4, 8.6);
    private static final Key[] AFTER = {
            // The book is open as it was when they left. They look around, then down at it, and close it.
            new Key(0, READ.with(Pose.LIFT, 6).with(Pose.HEAD, -8 * RAD, 0)), new Key(12, READ.with(Pose.HEAD, 0, 0)),
            new Key(19, READ.with(Pose.HEAD, -4 * RAD, 0)), new Key(SHUT - 8, READ.with(Pose.HEAD, 20 * RAD, 0)),
            new Key(SHUT, SHUT_BOOK.with(Pose.HEAD, 22 * RAD, 0)), new Key(AWAY, SHUT_BOOK.with(Pose.HEAD, 16 * RAD, 0)),
            // Out to the side in the right hand, then behind the hip, the way it came.
            new Key(AWAY + 6, SIT.with(Pose.HAND_R, -8.6, 8.4, 5).with(Pose.HAND_L, 6, 6.6, 5).with(Pose.HEAD, 18 * RAD, -20 * RAD)
                    .with(Pose.BOOK, -7.6, 8.6, 6.4).with(Pose.BOOK_SIZE, 1).with(Pose.BOOK_TURN, 40 * RAD, 20 * RAD, 0).with(Pose.GRIP_R, 0.7)),
            new Key(AWAY + 13, SIT.with(Pose.HAND_R, -7.6, 5.2, -4).with(Pose.ELBOW_R, -0.8, 0.8, -0.5).with(Pose.HAND_L, 6, 6, 4).with(Pose.HEAD, 10 * RAD, -26 * RAD)
                    .with(Pose.SPINE, 10 * RAD, -12 * RAD).with(Pose.BOOK, -5.4, 5.4, -6.2).with(Pose.BOOK_SIZE, 0.7).with(Pose.BOOK_TURN, 70 * RAD, 10 * RAD, 0)),
            new Key(AWAY + 17, SIT.with(Pose.HAND_R, -6.4, 4.8, -3).with(Pose.ELBOW_R, -0.8, 0.8, -0.5).with(Pose.HAND_L, 6.6, 5.4, 5).with(Pose.HEAD, 0, -8 * RAD)
                    .with(Pose.PELVIS, 0, 2.6, -1.1).with(Pose.PELVIS_TURN, 0, 8 * RAD, 0).with(Pose.BOOK, -1, 5, -4).with(Pose.BOOK_TURN, 80 * RAD, 0, 0)),
            new Key(AWAY + 22, SIT.with(Pose.PELVIS, 0, 4.8, 0.6).with(Pose.PELVIS_TURN, 0, 28 * RAD, 0).with(Pose.HAND_R, -7.4, 4.6, 6).with(Pose.HAND_L, 7.4, 4.6, 6)
                    .with(Pose.FOOT_R, -1, 1, 4.2).with(Pose.FOOT_L, 1.2, 0.8, 2).with(Pose.HEAD, -10 * RAD, 0)),
            new Key(AWAY + 27, STAND.with(Pose.PELVIS, 0, 8.4, 0.4).with(Pose.PELVIS_TURN, 0, 26 * RAD, 0).with(Pose.HAND_R, -5, 9, 6).with(Pose.HAND_L, 5, 9, 6)
                    .with(Pose.FOOT_R, -2.6, 0, 3).with(Pose.FOOT_L, 2.6, 0, 0.6).with(Pose.HEAD, -12 * RAD, 0)),
            new Key(STOOD, STAND.with(Pose.FOOT_R, -2.3, 0, 1).with(Pose.HEAD, -4 * RAD, 0)),
            new Key(HomeTeleportPhase.CONTROL_TICKS, STAND),
    };

    private HomeMotion() {
    }

    /** Flows through the keys without going past any of them. */
    private static void sample(Key[] keys, double t, double[] now) {
        int i = 0;
        for (int k = 1; k < keys.length - 1 && t > keys[k].at; k++) {
            i = k;
        }
        Key a = keys[i];
        Key b = keys[i + 1];
        double h = b.at - a.at;
        double f = Math.min(1, Math.max(0, (t - a.at) / h));
        double f2 = f * f;
        double f3 = f2 * f;
        for (int c = 0; c < Pose.SIZE; c++) {
            double m0 = i == 0 ? 0 : slope(keys[i - 1], a, b, c);
            double m1 = i + 2 >= keys.length ? 0 : slope(a, b, keys[i + 2], c);
            now[c] = (2 * f3 - 3 * f2 + 1) * a.pose.get(c) + (f3 - 2 * f2 + f) * h * m0 + (3 * f2 - 2 * f3) * b.pose.get(c) + (f3 - f2) * h * m1;
        }
    }

    private static double slope(Key before, Key at, Key after, int c) {
        double d0 = (at.pose.get(c) - before.pose.get(c)) / (at.at - before.at);
        double d1 = (after.pose.get(c) - at.pose.get(c)) / (after.at - at.at);
        return d0 * d1 <= 0 ? 0 : 2 * d0 * d1 / (d0 + d1);
    }

    /** 0 before from, 1 after to, smooth in between. */
    static double smooth(double t, double from, double to) {
        double f = Math.min(1, Math.max(0, (t - from) / (to - from)));
        return f * f * (3 - 2 * f);
    }

    /** How far around the circle the chalk is, in radians. */
    static double drawn(double t) {
        double f = Math.min(1, Math.max(0, (t - DRAW) / (DRAWN - DRAW)));
        // Starts and stops gently, even in between.
        double e = 0.12;
        double s = f - e / 2;
        if (f < e) {
            s = f * f / (2 * e);
        } else if (f > 1 - e) {
            s = 1 - e - (1 - f) * (1 - f) / (2 * e);
        }
        return 2 * Math.PI * s / (1 - e);
    }

    /** The time in the script, from the time that has really gone by. */
    static double script(double real) {
        return real < WAITS_AT ? real : Math.max(WAITS_AT, real - WAITS);
    }

    /** Fills in the pose of a right-handed player before they leave. */
    static void before(double real, double[] k) {
        double t = script(real);
        sample(BEFORE, t, k);
        double turn = drawn(t);
        k[Pose.TURN] = turn;
        around(k, t, TURNS, Math.PI, 0);
        if (t > DRAW - 4 && t < DRAWN + 4) {
            double busy = smooth(t, DRAW - 4, DRAW + 2) * (1 - smooth(t, DRAWN - 2, DRAWN + 4));
            step(k, Pose.FOOT_R, turn, 0, busy);
            step(k, Pose.FOOT_L, turn, 0.5, busy);
            k[Pose.PELVIS + 1] += 0.35 * busy * Math.sin(turn * 2 * STEPS);
            k[Pose.PELVIS_TURN + 2] += 0.05 * busy * Math.sin(turn * STEPS);
        }
        breathe(k, real, smooth(t, OPENED - 8, OPENED + 1));
        if (t > OPENED) {
            // The eyes go along the lines.
            k[Pose.HEAD + 1] += 0.09 * Math.sin((t - OPENED) * 0.22) * smooth(t, OPENED, OPENED + 10) * (1 - smooth(t, CHARGE, CHARGE + 10));
        }
        if (t > CHARGE) {
            // Afloat.
            k[Pose.PELVIS_TURN + 2] += 0.035 * Math.sin(t * 0.21) * smooth(t, CHARGE, CHARGE + 14);
        }
    }

    /** Fills in the pose of a right-handed player after they came. */
    static void after(double s, double[] k) {
        sample(AFTER, s, k);
        around(k, s, TURNS_BACK, 0, Math.PI);
        breathe(k, s, 1 - smooth(s, STOOD, HomeTeleportPhase.CONTROL_TICKS));
    }

    /** Turns the whole player on the spot, one foot after the other. */
    private static void around(double[] k, double t, double[] when, double from, double to) {
        k[Pose.TURN] += from + (to - from) * smooth(t, when[0], when[1]);
        double f = Math.min(1, Math.max(0, (t - when[0]) / (when[1] - when[0])));
        k[(f < 0.5 ? Pose.FOOT_R : Pose.FOOT_L) + 1] += 1.5 * Math.abs(Math.sin(2 * Math.PI * f));
    }

    private static void breathe(double[] k, double t, double much) {
        k[Pose.SPINE] += 0.018 * much * Math.sin(t * 0.13);
    }

    /** Keeps a foot where it stands while the rest turns, until its next step. */
    private static void step(double[] k, int foot, double turn, double late, double busy) {
        double phase = turn / (2 * Math.PI) * STEPS + late;
        double whole = Math.floor(phase);
        double go = smooth(phase - whole, 0.5, 1);
        double behind = (whole + go - 0.5 - phase) * 2 * Math.PI / STEPS * busy;
        double x = k[foot];
        double z = k[foot + 2];
        k[foot] = x * Math.cos(behind) + z * Math.sin(behind);
        k[foot + 2] = z * Math.cos(behind) - x * Math.sin(behind);
        k[foot + 1] += 1.6 * Math.sin(Math.PI * go) * busy;
    }

    /** Makes the pose that of a left-handed player. */
    static void mirror(double[] k) {
        for (int[] pair : PAIRS) {
            for (int i = 0; i < pair[2]; i++) {
                double right = k[pair[0] + i];
                k[pair[0] + i] = k[pair[1] + i];
                k[pair[1] + i] = right;
            }
        }
        for (int i : SIGNS) {
            k[i] = -k[i];
        }
    }

    /** Fills in how far over each page is that is on its way, from 0 on the reader's right to 1 on the left. Others are at an end. */
    static void pages(double t, double[] all) {
        all[0] = over((t - 156) / 13);
        all[1] = over((t - 184) / 13);
        // A wind goes through the book, faster and faster.
        double run = Math.max(0, t - CHARGE - 2);
        for (int i = 2; i < all.length; i++) {
            double turns = run * 0.05 + run * run * 0.0021 - (i - 2) * 0.25;
            all[i] = turns < 0 ? 0 : over(turns % 1);
        }
    }

    /** The last few pages after the arrival, slower and slower. */
    static void settling(double s, double[] all) {
        Arrays.fill(all, 0);
        all[0] = over((s + 5) / 8);
        all[1] = over(s / 10);
        all[2] = over((s - 6) / 13);
    }

    private static double over(double f) {
        return smooth(f, 0, 1);
    }
}
