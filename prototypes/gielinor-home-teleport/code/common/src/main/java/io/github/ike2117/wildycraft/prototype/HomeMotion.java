package io.github.ike2117.wildycraft.prototype;

import io.github.ike2117.wildycraft.prototype.Figure.Pose;

/**
 * THROWAWAY PROTOTYPE. When what happens in the home teleport, in ticks, and how the player is posed then. Two tracks: one until they are gone and
 * one from their arrival.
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
    static final int STOOD = AWAY + 34;
    /** When the hop down ends on the ground. */
    static final int HIT = DRAWN + 18;
    /** Look A: when light first comes out of the book, and how long the reading waits for it. */
    static final int SPILL = OPENED - 6;
    private static final int SPILLS = 16;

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

    private record Key(double at, Pose pose) { }

    /** The chalk stays in the hand while they sit down; it goes away behind the hip. */
    private static final int KEEP = Pose.CHALK;
    private static final double[] KEPT = {-0.25, 0.35, 0.9, 1};

    private static final Key[] BEFORE = {
            new Key(0, STAND.with(Pose.CHALK_SIZE, 1)),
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
            new Key(STOOD + 10, STAND.with(Pose.FOOT_R, -2.3, 0, 1).with(Pose.HEAD, -6 * RAD, 26 * RAD).with(Pose.SPINE, 0, 8 * RAD)),
            new Key(STOOD + 20, STAND.with(Pose.FOOT_R, -2.3, 0, 1).with(Pose.HEAD, -6 * RAD, 22 * RAD).with(Pose.SPINE, 0, 8 * RAD)),
            new Key(STOOD + 32, STAND.with(Pose.FOOT_R, -2.3, 0, 1).with(Pose.HEAD, -4 * RAD, -24 * RAD).with(Pose.SPINE, 0, -7 * RAD)),
            new Key(STOOD + 60, STAND.with(Pose.FOOT_R, -2.3, 0, 1).with(Pose.HEAD, -2 * RAD, -8 * RAD)),
    };

    /** Look B jumps higher, to land with more weight. */
    private static final Key[] HIGH = BEFORE.clone();

    static {
        for (int i = 0; i < HIGH.length; i++) {
            Key key = HIGH[i];
            if (key.at == DRAWN + 9) {
                HIGH[i] = new Key(DRAWN + 10, key.pose.with(Pose.PELVIS, 0, 15.6, 0).with(Pose.FOOT_R, -2.4, 3.8, 1.4).with(Pose.FOOT_L, 2.4, 3.4, 0.8)
                        .with(Pose.HAND_R, -10, 17, 2.5).with(Pose.HAND_L, 10, 17, 2.5));
            } else if (key.at == HIT) {
                HIGH[i] = new Key(HIT, key.pose.with(Pose.PELVIS, 0, 1.6, -1.5).with(Pose.SPINE, 27 * RAD, 0).with(Pose.HEAD, 18 * RAD, 0));
            }
        }
    }

    private HomeMotion() {
    }

    /** Flows through the keys without going past any of them. */
    private static Pose at(Key[] keys, double t) {
        int i = 0;
        while (i < keys.length - 2 && t > keys[i + 1].at) {
            i++;
        }
        Key a = keys[i];
        Key b = keys[i + 1];
        double h = b.at - a.at;
        double f = Math.min(1, Math.max(0, (t - a.at) / h));
        double[] now = new double[Pose.SIZE];
        for (int c = 0; c < now.length; c++) {
            double p = a.pose.v[c];
            double q = b.pose.v[c];
            double m0 = i == 0 ? 0 : slope(keys[i - 1], a, b, c);
            double m1 = i + 2 >= keys.length ? 0 : slope(a, b, keys[i + 2], c);
            double f2 = f * f;
            double f3 = f2 * f;
            now[c] = (2 * f3 - 3 * f2 + 1) * p + (f3 - 2 * f2 + f) * h * m0 + (3 * f2 - 2 * f3) * q + (f3 - f2) * h * m1;
        }
        return new Pose(now);
    }

    private static double slope(Key before, Key at, Key after, int c) {
        double d0 = (at.pose.v[c] - before.pose.v[c]) / (at.at - before.at);
        double d1 = (after.pose.v[c] - at.pose.v[c]) / (after.at - at.at);
        return d0 * d1 <= 0 ? 0 : 2 * d0 * d1 / (d0 + d1);
    }

    static double smooth(double t, double from, double to) {
        double f = Math.min(1, Math.max(0, (t - from) / (to - from)));
        return f * f * (3 - 2 * f);
    }

    /** How far around the circle the chalk is, in radians. */
    static double drawn(double t) {
        double f = Math.min(1, Math.max(0, (t - DRAW) / (DRAWN - DRAW)));
        // Starts and stops gently, even in between.
        double e = 0.12;
        double s = f < e ? f * f / (2 * e) : f > 1 - e ? 1 - e - (1 - f) * (1 - f) / (2 * e) : f - e / 2;
        return 2 * Math.PI * s / (1 - e);
    }

    /** Some looks hold everything else up for a while; when, and how long. */
    static int waitsAt(char look) {
        return look == 'C' ? DRAWN : OPENED + 1;
    }

    static int waits(char look) {
        return look == 'A' ? SPILLS : look == 'C' ? HomeRose.REACH + HomeRose.DRAWING : 0;
    }

    /** The time in the tracks above, from the time that has really gone by. */
    static double script(double real, char look) {
        return real < waitsAt(look) ? real : Math.max(waitsAt(look), real - waits(look));
    }

    /** How long the chalk has been drawing the inner design in look C. */
    static double rose(double real) {
        return real - DRAWN - HomeRose.REACH;
    }

    static Pose before(double real, char look) {
        double t = script(real, look);
        Pose p = at(look == 'B' ? HIGH : BEFORE, t);
        double turn = drawn(t);
        double[] k = p.v;
        k[Pose.TURN] = turn;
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
        return look == 'C' && real > DRAWN && t < DRAWN + 8 ? drawing(p, real) : p;
    }

    /** From the outer circle to the inner one, twice around it, and up again. */
    private static Pose drawing(Pose base, double real) {
        double time = rose(real);
        double inside = Math.min(HomeRose.DRAWING, Math.max(0, time));
        Pose rose = HomeRose.pose(inside, BENT);
        double much = smooth(time, -HomeRose.REACH, 0) * (1 - smooth(time, HomeRose.DRAWING, HomeRose.DRAWING + 7));
        double body = HomeRose.body(inside);
        double turn = time < HomeRose.DRAWING ? body * smooth(time, -HomeRose.REACH, 0)
                : 4 * Math.PI + (body - 4 * Math.PI) * (1 - smooth(time, HomeRose.DRAWING, HomeRose.DRAWING + 8));
        double stepping = smooth(time, -HomeRose.REACH, -2) * (1 - smooth(time, HomeRose.DRAWING, HomeRose.DRAWING + 4));
        step(rose.v, Pose.FOOT_R, turn, 0, stepping);
        step(rose.v, Pose.FOOT_L, turn, 0.5, stepping);
        Pose now = HomeRose.mix(base, rose, much);
        now.v[Pose.TURN] = 2 * Math.PI + turn;
        // The chalk is lifted on its way in.
        now.v[Pose.HAND_R + 1] += 2.5 * Math.sin(Math.PI * Math.min(1, Math.max(0, time / HomeRose.REACH + 1)));
        return now;
    }

    static Pose after(double s) {
        Pose p = at(AFTER, s);
        breathe(p.v, s, 1);
        return p;
    }

    private static void breathe(double[] k, double t, double much) {
        k[Pose.SPINE] += 0.018 * much * Math.sin(t * 0.13);
    }

    private static final int STEPS = 7;

    /** Keeps a foot where it stands while the rest turns, until its next step. */
    private static void step(double[] k, int foot, double turn, double late, double busy) {
        double phase = turn / (2 * Math.PI) * STEPS + late;
        double whole = Math.floor(phase);
        double f = phase - whole;
        double go = smooth(f, 0.5, 1);
        double behind = (whole + go - 0.5 - phase) * 2 * Math.PI / STEPS * busy;
        double x = k[foot];
        double z = k[foot + 2];
        k[foot] = x * Math.cos(behind) + z * Math.sin(behind);
        k[foot + 2] = z * Math.cos(behind) - x * Math.sin(behind);
        k[foot + 1] += 1.6 * Math.sin(Math.PI * go) * busy;
    }

    /** Pages on their way over. */
    static double[] pages(double t) {
        double slow1 = (t - 156) / 13;
        double slow2 = (t - 184) / 13;
        double[] all = new double[6];
        all[0] = slow1;
        all[1] = slow2;
        for (int i = 0; i < 4; i++) {
            // A wind goes through the book, faster and faster.
            double run = Math.max(0, t - CHARGE - 2);
            double turns = run * 0.05 + run * run * 0.0021 - i * 0.25;
            all[2 + i] = turns < 0 ? -1 : turns % 1;
        }
        return over(all);
    }

    /** The last few pages after the arrival, slower and slower. */
    static double[] settling(double s) {
        return over(new double[]{(s + 5) / 8, s / 10, (s - 6) / 13});
    }

    private static double[] over(double[] all) {
        int n = 0;
        for (double a : all) {
            n += a > 0 && a < 1 ? 1 : 0;
        }
        double[] some = new double[n];
        int j = 0;
        for (double a : all) {
            if (a > 0 && a < 1) {
                some[j++] = a * a * (3 - 2 * a);
            }
        }
        return some;
    }
}
