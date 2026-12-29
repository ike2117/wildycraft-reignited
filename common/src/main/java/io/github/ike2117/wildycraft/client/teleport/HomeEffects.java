package io.github.ike2117.wildycraft.client.teleport;

import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.color;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.mix;
import static io.github.ike2117.wildycraft.client.teleport.HomeMotion.smooth;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import java.util.Random;
import org.joml.Vector3d;

/**
 * The chalk on the ground and all light of the home teleport. The circle is drawn by hand; light from the book draws the
 * rest. Each rune that is read leaves the page and lights up on the ground, and then the circle takes the reader away.
 */
final class HomeEffects {
    static final int RUNES = 8;
    private static final int WHITE = 0xFFFFFF;
    private static final int TEAL = 0x2CBCF2;
    private static final int BRIGHT = 0x6FE6FF;
    private static final int PALE = 0xCDF6FF;
    /** Lies under all light on the ground, which would turn green on bare grass. */
    private static final int DEEP = 0x0A3C78;
    private static final int WARM_CHALK = 0xB4F2FF;
    private static final double RING = HomeMotion.REACH * HomeFigure.PIXEL;
    private static final double INNER = 0.84;
    /** How far the points of the star are from the middle. */
    private static final double POINTS = 0.82;
    private static final double RUNE_RING = (RING + INNER) / 2;
    private static final double AROUND = 2 * Math.PI;
    private static final int CHORD_PARTS = 14;
    private static final int SHEETS = 32;
    private static final int STARS = 46;
    private static final int SPARKS = 70;
    private static final int PUFFS = 14;
    private static final int RAYS = 12;
    private static final int TRAIL = 7;
    private static final double SKY = 9;
    /** Where the chalk first touches the ground, a little to a right-handed player's right. */
    private static final double START = Math.atan2(-4.1, 21.1);
    /** Numbers from 0 to 1 that are always the same for the same place in a list. */
    private static final double[][] CHANCE = new double[10][SPARKS];

    static {
        for (int kind = 0; kind < CHANCE.length; kind++) {
            for (int i = 0; i < SPARKS; i++) {
                CHANCE[kind][i] = new Random(i * 7919L + kind * 104_729L).nextDouble();
            }
        }
    }

    private final HomeCanvas canvas;
    private final Vector3d book = new Vector3d();
    private final Vector3d chest = new Vector3d();
    private final Vector3d tip = new Vector3d();

    HomeEffects(HomeCanvas canvas) {
        this.canvas = canvas;
    }

    /** When a rune lights up, in the time of the script. */
    static int lights(int rune) {
        return HomeMotion.RUNES + rune * HomeMotion.PER_RUNE;
    }

    /** How much of the light of the circle and the book there is. */
    static double lit(boolean here, double time) {
        if (!here) {
            return 1 - smooth(time, 4, 60);
        }
        double t = HomeMotion.script(time);
        return smooth(t, HomeMotion.RUNES, lights(RUNES)) * 0.55 + 0.45 * smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 14);
    }

    /** How far the player is dissolved in light. */
    static double flare(boolean here, double time) {
        return here ? smooth(HomeMotion.script(time), HomeMotion.CLAP, HomeMotion.GONE + 3) : 1 - smooth(time, 0, 16);
    }

    void draw(HomeFigure figure, boolean here, double time, boolean mirrored) {
        figure.place(figure.book, book);
        figure.place(figure.chest, chest);
        figure.place(figure.chalkTip, tip);
        if (here) {
            before(time, mirrored);
        } else {
            after(time);
        }
    }

    // ---- Shared ----

    /** A line of chalk along a circle that turns to light. */
    private void chalkArc(double radius, double height, double from, double to, double width, double hot, double alpha) {
        canvas.arc(Layer.PAINT, HomeCanvas.CHALK, radius, height, from, to, width, color(mix(WHITE, WARM_CHALK, hot), alpha));
        if (hot > 0) {
            canvas.arc(Layer.INK, HomeCanvas.LINE, radius, height, from, to, width * 6, color(DEEP, 0.75 * alpha * hot));
            canvas.arc(Layer.GLOW, HomeCanvas.LINE, radius, height, from, to, width * 4.5, color(TEAL, alpha * hot));
        }
    }

    /** The star of straight lines from each corner to the third after it, as far as light from the middle has reached it. */
    private void star(double front, double hot, double ink, double glow, double alpha) {
        for (int k = 0; k < RUNES; k++) {
            double a = 3 * k * Math.PI / 4;
            double b = a + 3 * Math.PI / 4;
            double ax = Math.sin(a) * POINTS;
            double az = Math.cos(a) * POINTS;
            double dx = (Math.sin(b) * POINTS - ax) / CHORD_PARTS;
            double dz = (Math.cos(b) * POINTS - az) / CHORD_PARTS;
            double from = alpha * shown(front, POINTS);
            for (int i = 1; i <= CHORD_PARTS; i++) {
                double x = ax + dx * i;
                double z = az + dz * i;
                double to = alpha * shown(front, Math.hypot(x, z));
                chord(i, x - dx, z - dz, x, z, from, to, hot, ink, glow);
                from = to;
            }
        }
    }

    private void chord(int i, double ax, double az, double bx, double bz, double from, double to, double hot, double ink, double glow) {
        int rgb = mix(WHITE, WARM_CHALK, hot);
        canvas.piece(Layer.PAINT, HomeCanvas.CHALK, i, ax, az, bx, bz, 0.024, 0.05, color(rgb, from), color(rgb, to));
        canvas.piece(Layer.INK, HomeCanvas.LINE, i, ax, az, bx, bz, 0.024, 0.3, color(DEEP, ink * from * hot), color(DEEP, ink * to * hot));
        canvas.piece(Layer.GLOW, HomeCanvas.LINE, i, ax, az, bx, bz, 0.024, 0.225, color(TEAL, glow * from * hot), color(TEAL, glow * to * hot));
    }

    /** A rune that lies in the circle with its top outwards. */
    private void rune(int k, double angle, double radius, double height, double half, double on, double alpha) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        canvas.flat(Layer.INK, HomeCanvas.DOT, sin * radius, 0.016, cos * radius, 0.42, color(DEEP, 0.95 * on * alpha));
        canvas.glyph(k, sin * radius, height, cos * radius, -cos * half, 0, sin * half, sin * half, 0, cos * half, mix(0xDDE8EA, TEAL, on), alpha);
    }

    private static double slot(int k) {
        return (k + 0.5) * AROUND / RUNES;
    }

    private void column(int k, double radius, double height, double alpha) {
        int light = color(TEAL, alpha);
        canvas.stand(Layer.GLOW, HomeCanvas.COLUMN, Math.sin(slot(k)) * radius, 0.02, Math.cos(slot(k)) * radius, 0.2, height, light, light);
    }

    /** Small stars that rise inside the circle, or come down. */
    private void stars(double t, double alpha, boolean rising) {
        if (alpha <= 0) {
            return;
        }
        for (int i = 0; i < STARS; i++) {
            double life = (t * (0.012 + 0.014 * CHANCE[1][i]) + CHANCE[2][i]) % 1;
            double angle = CHANCE[4][i] * 6.3 + t * 0.02;
            double radius = RING * (0.35 + 0.65 * Math.sqrt(CHANCE[3][i]));
            double x = Math.sin(angle) * radius;
            double y = 2.9 * (rising ? life : 1 - life);
            double z = Math.cos(angle) * radius;
            double shine = alpha * Math.sin(life * Math.PI);
            canvas.bill(Layer.RUNE, HomeCanvas.STAR, x, y, z, 0.035 + 0.045 * CHANCE[5][i], 0, color(PALE, shine));
            canvas.bill(Layer.GLOW, HomeCanvas.DOT, x, y, z, 0.12, 0, color(TEAL, 0.6 * shine));
        }
    }

    // ---- Before they leave ----

    private void before(double real, boolean mirrored) {
        double t = HomeMotion.script(real);
        double fade = 1 - smooth(t, HomeMotion.GONE, HomeMotion.GONE + 5);
        double lit = lit(true, real);
        int way = mirrored ? -1 : 1;
        double front = 1.5 * smooth(real, HomeMotion.SPILL, HomeMotion.SPILL + 24);
        // The lines keep a little of the light that they came with.
        double heat = 1 - 0.65 * smooth(real, HomeMotion.SPILL + 20, HomeMotion.SPILL + 36);
        double drawn = HomeMotion.drawn(t);
        if (drawn > 0.01) {
            chalkArc(RING, 0.02, way * START, way * (START + drawn), 0.085, Math.max(lit, heat * shown(front, RING)), fade);
        }
        if (drawn > 0.01 && drawn < AROUND - 0.02) {
            dust(real, t);
        }
        canvas.disc(0.014, RING + 0.02, color(DEEP, 0.4 * lit * fade), color(DEEP, 0.6 * lit * fade));
        if (front > 0) {
            brought(front, heat, Math.max(lit, heat), fade);
        }
        spill(real - HomeMotion.SPILL, front);
        for (int k = 0; k < RUNES; k++) {
            read(k, t, shown(front, RUNE_RING), fade);
            flight(k, t);
        }
        rings(t, way);
        stars(t, smooth(t, lights(3), lights(RUNES)) * fade, true);
        column(t);
    }

    private static double shown(double front, double radius) {
        return smooth(front - radius, 0, 0.2);
    }

    /** What the chalk leaves in the air. */
    private void dust(double real, double t) {
        for (int i = 0; i < PUFFS; i++) {
            double life = (real * 0.09 + CHANCE[1][i]) % 1;
            canvas.bill(Layer.PAINT, HomeCanvas.BLOCK, tip.x + (CHANCE[2][i] - 0.5) * 0.3 * life, tip.y + 0.02 + 0.88 * life * (1 - life) * CHANCE[3][i],
                    tip.z + (CHANCE[4][i] - 0.5) * 0.3 * life, 0.013, 0, color(WHITE, 0.9 * (1 - life)));
        }
        canvas.bill(Layer.INK, HomeCanvas.PUFF, tip.x, tip.y + 0.05, tip.z, 0.16, t, color(WHITE, 0.35));
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, tip.x, tip.y, tip.z, 0.14, 0, color(PALE, 0.7));
    }

    /** The inner design, which the light from the book brings out from the middle to the edge. */
    private void brought(double front, double heat, double hot, double fade) {
        double ring = shown(front, INNER) * fade;
        if (ring > 0) {
            chalkArc(INNER, 0.022, 0, AROUND, 0.065, hot, ring);
        }
        star(front, hot, 0.45, 0.8, fade);
        double glow = Math.max(0, heat - 0.35) / 0.65 * fade;
        double wide = Math.min(front, RING);
        canvas.disc(0.013, wide, color(DEEP, 0.55 * glow), color(DEEP, 0.35 * glow));
        canvas.flat(Layer.GLOW, HomeCanvas.DOT, 0, 0.025, 0, 1.5 * wide, color(TEAL, 0.7 * glow));
        // The edge of the light as it runs outwards.
        double edge = 1 - smooth(front, RING - 0.1, 1.5);
        canvas.glowArc(Math.max(0.05, front), 0.03, 0, AROUND, 0.12, BRIGHT, 0.8 * edge);
    }

    /** Light that runs over the edges of the open book and down to the ground. */
    private void spill(double s, double front) {
        if (s <= 0 || s > 44) {
            return;
        }
        double much = smooth(s, 0, 8) * (1 - smooth(s, 20, 40));
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, book.x, book.y + 0.1, book.z, 0.55, 0, color(BRIGHT, 0.8 * much));
        canvas.stand(Layer.GLOW, HomeCanvas.COLUMN, book.x, book.y + 0.05, book.z, 0.4, 1.1 * much, color(BRIGHT, 0.55 * much), color(TEAL, 0.4 * much));
        // A sheet of light from the pages to the edge of what shows.
        double fall = smooth(s, 1, 9);
        double foot = Math.min(front, RING);
        book.y += 0.06;
        for (int i = 0; i < SHEETS; i++) {
            double a = i * AROUND / SHEETS;
            double b = (i + 1) * AROUND / SHEETS;
            double y = book.y + (0.03 - book.y) * fall;
            canvas.sheet(book, book.x + (Math.sin(a) * foot - book.x) * fall, y, book.z + (Math.cos(a) * foot - book.z) * fall,
                    book.x + (Math.sin(b) * foot - book.x) * fall, y, book.z + (Math.cos(b) * foot - book.z) * fall,
                    color(BRIGHT, 0.3 * much), color(TEAL, 0.07 * much));
        }
        for (int i = 0; i < SPARKS; i++) {
            double life = (s - 1 - 22 * CHANCE[6][i]) / (8 + 4 * CHANCE[7][i]);
            if (life > 0 && life < 1) {
                spark(i, life);
            }
        }
        book.y -= 0.06;
    }

    private void spark(int i, double life) {
        double angle = CHANCE[8][i] * 6.3;
        double radius = RING * Math.sqrt(0.1 + 0.9 * CHANCE[9][i]);
        double x = book.x + (Math.sin(angle) * radius - book.x) * life;
        double y = book.y + (0.03 - book.y) * life + 0.42 * Math.sin(Math.PI * Math.pow(life, 0.75));
        double z = book.z + (Math.cos(angle) * radius - book.z) * life;
        double shine = Math.min(1, 5 * life) * Math.min(1, 4 * (1 - life));
        canvas.bill(Layer.RUNE, HomeCanvas.STAR, x, y, z, 0.03 + 0.03 * CHANCE[5][i], 0, color(PALE, shine));
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, x, y, z, 0.11, 0, color(TEAL, 0.7 * shine));
    }

    /** Overshoots a little, for things that pop up. */
    private static double pop(double t) {
        double f = Math.min(1, t) - 1;
        return t <= 0 ? 0 : 1 + 2.7 * f * f * f + 1.7 * f * f;
    }

    /** A rune at its place in the circle, faint until it is read. In the end all of them rise, whirl and close in. */
    private void read(int k, double t, double faint, double fade) {
        double rise = smooth(t, HomeMotion.CHARGE + 6, HomeMotion.CLAP - 4);
        double shut = 1 - 0.6 * smooth(t, HomeMotion.CLAP - 6, HomeMotion.CLAP + 1);
        double on = Math.min(1, pop((t - lights(k)) / 8));
        double flash = Math.max(0, 1 - Math.abs(t - lights(k) - 3) / 7)
                + (t > HomeMotion.CHARGE ? Math.max(0, 1 - (t - HomeMotion.CHARGE) / 12) : 0);
        double height = 0.03 + 0.05 * on + 1.15 * rise;
        double half = 0.17 + 0.05 * on + 0.06 * flash + 0.05 * rise;
        double alpha = (0.35 * faint + 0.65 * on) * fade;
        if (rise > 0.02) {
            double run = Math.max(0, t - HomeMotion.CHARGE - 6);
            double closed = 1 - 0.92 * smooth(t, HomeMotion.CLAP - 6, HomeMotion.CLAP + 1);
            whirl(k, slot(k) + run * run * 0.0045, (RUNE_RING + 0.5 * rise) * closed, height, half * shut, shut, rise, alpha);
        } else {
            rune(k, slot(k), RUNE_RING, height, half, Math.max(0, on), alpha);
        }
        if (on > 0) {
            column(k, RUNE_RING, 0.55 + 0.7 * flash, 0.5 * on * (1 - rise));
        }
    }

    /** Off the ground they stand up and face outwards. */
    private void whirl(int k, double angle, double radius, double height, double half, double shut, double rise, double alpha) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double lean = rise * Math.PI / 2;
        double out = Math.cos(lean) * half;
        double x = sin * radius;
        double z = cos * radius;
        canvas.bill(Layer.INK, HomeCanvas.DOT, x, height, z, 0.4 * shut, 0, color(DEEP, 0.7 * alpha * rise));
        canvas.glyph(k, x, height, z, -cos * half, 0, sin * half, sin * out, Math.sin(lean) * half, cos * out, TEAL, alpha);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, x, height, z, 0.3, 0, color(TEAL, 0.5 * alpha));
    }

    /** A rune on its way from the page to its place in the circle. */
    private void flight(int k, double t) {
        double f = (t - lights(k) + 9) / 9;
        if (f <= 0 || f >= 1) {
            return;
        }
        double tx = Math.sin(slot(k)) * RUNE_RING;
        double tz = Math.cos(slot(k)) * RUNE_RING;
        Vector3d right = canvas.right();
        Vector3d up = canvas.up();
        for (int i = 0; i < TRAIL; i++) {
            double g = Math.max(0, f - i * 0.045);
            double e = g * g * (3 - 2 * g);
            double x = book.x + (tx - book.x) * e;
            double y = book.y + 0.08 + (0.05 - book.y - 0.08) * e + 0.55 * Math.sin(Math.PI * Math.pow(e, 0.7));
            double z = book.z + (tz - book.z) * e;
            if (i == 0) {
                canvas.glyph(k, x, y, z, right.x * 0.1, right.y * 0.1, right.z * 0.1, up.x * 0.1, up.y * 0.1, up.z * 0.1, TEAL, Math.min(1, f * 4));
            }
            canvas.bill(Layer.GLOW, HomeCanvas.DOT, x, y, z, 0.13 - 0.013 * i, 0, color(BRIGHT, 0.6 - 0.07 * i));
        }
    }

    /** Rings of light that run around once more runes are lit, and a wave when all are and when they close in. */
    private void rings(double t, int way) {
        double leave = 1 - smooth(t, HomeMotion.GONE, HomeMotion.GONE + 5);
        double first = smooth(t, lights(2), lights(RUNES) - 3);
        double flash = t < HomeMotion.CHARGE ? 0 : Math.max(0, 1 - (t - HomeMotion.CHARGE) / 14);
        if (first > 0.01) {
            canvas.glowArc(RING, 0.03, way * START, way * (START + AROUND * first), 0.09 + 0.07 * flash, BRIGHT, 0.9 * leave);
        }
        double second = smooth(t, lights(4), HomeMotion.CHARGE);
        if (second > 0.01) {
            canvas.glowArc(RING + 0.3, 0.03, way * START, way * (START - AROUND * second), 0.07 + 0.07 * flash, BRIGHT, 0.85 * leave);
        }
        wave(smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 16));
        wave(smooth(t, HomeMotion.CLAP, HomeMotion.CLAP + 16));
    }

    private void wave(double wave) {
        if (wave > 0 && wave < 1) {
            canvas.glowArc(RING + 0.3 + 4.5 * wave, 0.05, 0, AROUND, 0.25, PALE, 1 - wave);
        }
    }

    private void column(double t) {
        double light = smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 16) * (1 - smooth(t, HomeMotion.GONE + 3, HomeMotion.GONE + 9));
        if (light <= 0) {
            return;
        }
        double end = smooth(t, HomeMotion.CLAP - 1, HomeMotion.GONE + 3);
        double high = 7 * smooth(t, HomeMotion.CHARGE, HomeMotion.CHARGE + 20);
        double wide = 1 - 0.03 * Math.sin(t * 0.5) - 0.75 * end;
        // Its near side stays thin, so that the reader shows.
        canvas.curtain(RING * wide, 0.02, high, color(TEAL, 0.62 * light), color(TEAL, 0.05 * light), t * 0.03);
        canvas.curtain(INNER * wide, 0.02, high * 0.8, color(PALE, 0.22 * light), color(PALE, 0), -t * 0.04);
        canvas.flat(Layer.GLOW, HomeCanvas.DOT, 0, 0.025, 0, 2.2, color(TEAL, 0.75 * light));
        if (end > 0) {
            closing(t, end * light, end);
        }
    }

    /** All of it closes in on the reader and shoots up. */
    private void closing(double t, double alpha, double end) {
        canvas.beam(book.x * 0.3, 0, book.z * 0.3, SKY, 0.12 + 0.6 * end, BRIGHT, alpha);
        double x = book.x / 2;
        double y = (book.y + 1.2) / 2;
        double z = book.z / 2;
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, x, y, z, 0.3 + 2.8 * end, 0, color(PALE, alpha));
        Vector3d right = canvas.right();
        Vector3d up = canvas.up();
        for (int i = 0; i < RAYS; i++) {
            double a = i * AROUND / RAYS + t * 0.02;
            double far = 0.2 + (0.8 + 1.3 * CHANCE[6][i]) * end;
            double dx = right.x * Math.cos(a) + up.x * Math.sin(a);
            double dy = right.y * Math.cos(a) + up.y * Math.sin(a);
            double dz = right.z * Math.cos(a) + up.z * Math.sin(a);
            canvas.line(Layer.GLOW, x + dx * 0.15, y + dy * 0.15, z + dz * 0.15, x + dx * far, y + dy * far, z + dz * far, 0.12,
                    color(PALE, alpha), color(TEAL, 0));
        }
    }

    // ---- After they came ----

    private void after(double s) {
        double left = 1 - smooth(s, 58, 100);
        double hot = 1 - smooth(s, 10, 60);
        double early = 1 - Math.min(1, s / 13);
        double spread = 1 - early * early * early;
        canvas.disc(0.014, RING * spread + 0.02, color(DEEP, 0.4 * hot), color(DEEP, 0.6 * hot));
        if (left > 0) {
            chalkArc(RING * spread + 0.01, 0.02, 0, AROUND, 0.1, hot, left);
            chalkArc(INNER * spread + 0.01, 0.022, 0, AROUND, 0.065, hot, left);
            // The second ring of light, which left with them.
            canvas.glowArc((RING + 0.3) * spread + 0.01, 0.03, 0, AROUND, 0.07, BRIGHT, 0.85 * (1 - smooth(s, 6, 36)));
            if (spread > 0.95) {
                star(2, hot * 0.6, 0.75, 1, left * smooth(s, 8, 14));
            }
        }
        for (int k = 0; k < RUNES; k++) {
            // They go out one by one, the way they were lit.
            double on = 1 - smooth(s, 18 + 5 * k, 30 + 5 * k);
            rune(k, slot(k) - (1 - spread) * 2.5, RUNE_RING * spread, 0.03 + 0.05 * on, 0.17 + 0.05 * on, on, (0.35 + 0.65 * on) * left);
            column(k, RUNE_RING * spread, 0.6, 0.5 * on);
        }
        for (int i = 0; i < 2; i++) {
            double wave = smooth(s, 1 + 7 * i, 26 + 7 * i);
            if (wave > 0 && wave < 1) {
                canvas.glowArc(0.4 + 6 * wave, 0.06, 0, AROUND, 0.25, PALE, 0.9 * (1 - wave));
            }
        }
        landing(s, hot);
        stars(s, 1 - smooth(s, 20, 90), false);
    }

    private void landing(double s, double hot) {
        double beam = 1 - smooth(s, 0, 15);
        if (beam > 0) {
            canvas.beam(0, 0, 0, SKY, 0.7 * beam + 0.02, BRIGHT, beam);
            canvas.bill(Layer.GLOW, HomeCanvas.DOT, chest.x, chest.y, chest.z, 2.6 * beam, 0, color(PALE, beam));
        }
        double column = 1 - smooth(s, 0, 26);
        canvas.curtain(RING, 0.02, 5 * column + 0.01, color(TEAL, 0.5 * column), color(TEAL, 0), s * 0.03);
        canvas.flat(Layer.GLOW, HomeCanvas.DOT, 0, 0.025, 0, 2.2, color(TEAL, 0.6 * hot));
    }
}
