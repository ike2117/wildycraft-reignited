package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.prayer.AltarMotion.smooth;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.color;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import org.joml.Vector3d;

/**
 * Look B: a circle of runes and a column of light, with the runes, colours and glow of the Chronicle's home teleport. Under the
 * player it lights up rune by rune and rises into them; over the altar a band of runes
 * sweeps around the offering and flies off with it.
 */
final class AltarSigil implements AltarStyle.Look {
    private static final int RUNES = 8;
    private static final double AROUND = 2 * Math.PI;
    private static final int PALE = 0xCDF6FF;
    private static final double OUTER = 0.98;
    private static final double INNER = 0.66;
    private static final double RING = (OUTER + INNER) / 2;
    /** The upright circle over the altar: how far from its middle its runes are, and its sides. */
    private static final double SEAL = 0.34;
    private static final double SEAL_HEIGHT = 1.5;
    private static final int SEAL_SIDES = 32;
    /** Half of the height of the band of runes, and how much longer it is than the swirl it follows. */
    private static final double BAND = 0.11;
    private static final double STRETCH = 1.35;
    private static final int PARTS = 30;

    /** Light, its brightest part, and the dark that lies under it on the ground. */
    private record Dye(int rgb, int bright, int deep) {
    }

    private static final Dye TEAL = new Dye(0x2CA8F6, 0x74D6FF, 0x0A3C78);
    private static final Dye VIOLET = new Dye(0x9A5CF2, 0xC79BFF, 0x2E1266);

    private final Vector3d from = new Vector3d();
    private final Vector3d to = new Vector3d();

    // ---- Praying ----

    @Override
    public void restore(HomeCanvas canvas, AltarScene scene) {
        double t = scene.time();
        double fade = scene.fade();
        double altar = smooth(t, 3, 9) * (1 - smooth(t, 22, 34)) * fade;
        AltarLight.altarTop(canvas, TEAL.rgb, altar);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, 0, 1.0, 0, 0.5, 0, color(TEAL.rgb, 0.5 * altar));
        seal(canvas, t, scene.angle(), fade);
        Vector3d feet = scene.player;
        canvas.centerOn(feet.x, feet.y, feet.z);
        double left = (1 - smooth(t, 30, 41)) * fade;
        double drawn = smooth(t, 5, 13);
        double charged = smooth(t, 18, AltarScene.BLESSED + 1);
        if (drawn > 0) {
            ground(canvas, scene.angle(), drawn, left * (0.55 + 0.45 * charged), TEAL);
        }
        for (int i = 0; i < RUNES; i++) {
            rising(canvas, i, t, scene.angle(), left);
        }
        double column = charged * (1 - smooth(t, 27, 37)) * fade;
        if (column > 0) {
            canvas.curtain(OUTER, 0.02, 1.9 * smooth(t, 18, 26), color(TEAL.rgb, 0.50 * column), color(TEAL.rgb, 0), t * 0.03);
            canvas.curtain(INNER, 0.02, 1.3 * smooth(t, 18, 26), color(PALE, 0.16 * column), color(PALE, 0), -t * 0.04);
        }
        double touch = smooth(t, 22, 26) * (1 - smooth(t, 26, 36)) * fade;
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, 0, 0.85, 0, 0.4 + 0.8 * touch, 0, color(TEAL.bright, 0.75 * touch));
        canvas.centerOn(0, 0, 0);
        AltarLight.wave(canvas, feet, smooth(t, 19, 31), 1.7, PALE, TEAL.rgb, fade);
        AltarLight.wave(canvas, feet, smooth(t, 26, 38), 1.5, PALE, TEAL.rgb, fade);
    }

    /** The circle on the floor, drawn from the altar's side around to the back on both sides at once. */
    private static void ground(HomeCanvas canvas, double facing, double drawn, double alpha, Dye dye) {
        double start = facing + Math.PI;
        double half = Math.PI * drawn;
        canvas.disc(0.014, OUTER + 0.04, color(dye.deep, 0.5 * alpha * drawn), color(dye.deep, 0.65 * alpha * drawn));
        canvas.glowArc(OUTER, 0.03, start - half, start + half, 0.07, dye.bright, 0.9 * alpha);
        canvas.glowArc(INNER, 0.03, start - half, start + half, 0.045, dye.rgb, 0.8 * alpha);
        canvas.flat(Layer.GLOW, HomeCanvas.DOT, 0, 0.025, 0, 1.5, color(dye.rgb, 0.7 * alpha * drawn));
    }

    /**
     * The same circle, small and upright over the altar and turned to the player, who sees little of the one they kneel on. It
     * closes as they are blessed.
     */
    private static void seal(HomeCanvas canvas, double t, double facing, double fade) {
        double shown = smooth(t, 6, 10) * (1 - smooth(t, 25, 30)) * fade;
        if (shown <= 0) {
            return;
        }
        double shut = smooth(t, 21, 29);
        double radius = SEAL * (1 - 0.9 * shut);
        double turn = 0.02 * t + 1.6 * shut * shut;
        double sideX = Math.cos(facing);
        double sideZ = -Math.sin(facing);
        canvas.bill(Layer.INK, HomeCanvas.DOT, 0, SEAL_HEIGHT, 0, 0.62 * (1 - 0.6 * shut), 0, color(TEAL.deep, 0.5 * shown));
        int sides = Math.round(SEAL_SIDES * smooth(t, 6, 14));
        for (int i = 0; i < sides; i++) {
            double a = i * AROUND / SEAL_SIDES;
            double b = (i + 1) * AROUND / SEAL_SIDES;
            hoop(canvas, radius * 1.3, a, b, sideX, sideZ, 0.9 * shown);
            hoop(canvas, radius * 0.7, -a, -b, sideX, sideZ, 0.65 * shown);
        }
        for (int i = 0; i < RUNES; i++) {
            double on = smooth(t, 7 + 1.3 * i, 10 + 1.3 * i);
            double a = turn + i * AROUND / RUNES;
            double across = Math.sin(a) * radius;
            double half = 0.085 * on * (1 - 0.6 * shut);
            canvas.glyph(i, sideX * across, SEAL_HEIGHT + Math.cos(a) * radius, sideZ * across, sideX * half, 0, sideZ * half, 0, half, 0, TEAL.rgb, shown * on);
        }
    }

    private static void hoop(HomeCanvas canvas, double radius, double a, double b, double sideX, double sideZ, double alpha) {
        double from = Math.sin(a) * radius;
        double to = Math.sin(b) * radius;
        int light = color(TEAL.bright, alpha);
        canvas.line(Layer.GLOW, sideX * from, SEAL_HEIGHT + Math.cos(a) * radius, sideZ * from, sideX * to, SEAL_HEIGHT + Math.cos(b) * radius, sideZ * to,
                0.05, light, light);
    }

    /** A rune that lights up at its place, and with the others rises and closes in on the heart of the player. */
    private static void rising(HomeCanvas canvas, int i, double t, double facing, double alpha) {
        // In turns on the left and right, from the altar's side backwards.
        int step = (i + 1) / 2;
        double slot = facing + Math.PI + (i % 2 == 0 ? step : -step) * AROUND / RUNES;
        double on = smooth(t, 7 + 1.3 * i, 10 + 1.3 * i);
        double rise = smooth(t, 18, 27);
        double shut = smooth(t, 23, 29);
        double shown = on * alpha * (1 - smooth(t, 27.5, 30));
        if (shown <= 0) {
            return;
        }
        double angle = slot + 1.1 * rise * rise;
        double radius = RING * (1 - 0.94 * shut);
        double height = 0.05 + 0.85 * rise;
        double half = (0.13 + 0.05 * Math.max(0, 1 - Math.abs(t - 10 - 1.3 * i) / 3)) * (1 - 0.6 * shut);
        rune(canvas, i, angle, radius, height, half, rise, shown, TEAL);
        double tall = 0.45 * on * (1 - rise);
        canvas.stand(Layer.GLOW, HomeCanvas.COLUMN, Math.sin(slot) * RING, 0.02, Math.cos(slot) * RING, 0.15, tall, color(TEAL.rgb, 0.5 * shown),
                color(TEAL.rgb, 0.5 * shown));
    }

    /** Lies with its top outwards, or faces outwards as it stands. */
    private static void rune(HomeCanvas canvas, int i, double angle, double radius, double height, double half, double stands, double alpha, Dye dye) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double out = Math.cos(stands * Math.PI / 2) * half;
        double up = Math.sin(stands * Math.PI / 2) * half;
        canvas.glyph(i, sin * radius, height, cos * radius, -cos * half, 0, sin * half, sin * out, up, cos * out, dye.rgb, alpha);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, sin * radius, height, cos * radius, half * 1.5, 0, color(dye.rgb, 0.35 * alpha));
    }

    // ---- Offering ----

    @Override
    public void offer(HomeCanvas canvas, AltarScene scene) {
        double t = scene.time();
        double fade = scene.fade();
        Dye dye = scene.saved() ? VIOLET : TEAL;
        double light = smooth(t, 9, 16) * (1 - smooth(t, 28, 39)) * fade;
        AltarLight.pool(canvas, 1.3, dye.deep, dye.rgb, light);
        AltarLight.altarTop(canvas, dye.rgb, light);
        double ring = smooth(t, 9, 14) * (1 - smooth(t, 24, 31)) * fade;
        if (ring > 0) {
            canvas.glowArc(1.0, 0.03, 0, AROUND, 0.06, dye.bright, 0.8 * ring);
            canvas.curtain(0.40, 0.80, 0.25 + 0.95 * smooth(t, 14, 24), color(dye.rgb, 0.42 * ring), color(dye.rgb, 0), t * 0.04);
        }
        double shown = AltarSwirl.shown(t) * fade;
        if (shown > 0) {
            lines(canvas, t, scene.angle(), dye, shown);
            for (int i = 0; i < RUNES; i++) {
                carried(canvas, i, t, scene.angle(), dye, shown);
            }
        }
        double flash = smooth(t, AltarScene.TAKEN - 4, AltarScene.TAKEN) * (1 - smooth(t, AltarScene.TAKEN, AltarScene.TAKEN + 8)) * fade;
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, 0, 1.12, 0, 0.25 + 0.35 * flash, 0, color(dye.bright, 0.7 * flash));
        AltarLight.wave(canvas, AltarLight.MIDDLE, smooth(t, AltarScene.TAKEN, AltarScene.TAKEN + 12), 1.8, PALE, dye.rgb, fade);
    }

    /** The two lines between which the runes run. */
    private void lines(HomeCanvas canvas, double t, double start, Dye dye, double shown) {
        double length = AltarSwirl.length(t) * STRETCH;
        double apart = BAND * smooth(t, 9.5, 15);
        for (int way = -1; way <= 1; way += 2) {
            for (int i = 0; i <= PARTS; i++) {
                double f = (double) i / PARTS;
                AltarSwirl.place(t, start, f * length, to);
                to.y += way * apart;
                if (i > 0) {
                    double alpha = shown * Math.sqrt(1 - f);
                    canvas.ribbon(Layer.INK, HomeCanvas.LINE, from, 0.035, to, 0.035, color(PALE, 0.9 * alpha), color(PALE, 0.9 * alpha));
                    canvas.ribbon(Layer.GLOW, HomeCanvas.LINE, from, 0.13, to, 0.13, color(dye.rgb, 0.9 * alpha), color(dye.rgb, 0.9 * alpha));
                }
                from.set(to);
            }
        }
    }

    /** A rune in the band, upright and facing outwards. They light up one after another. */
    private void carried(HomeCanvas canvas, int i, double t, double start, Dye dye, double shown) {
        double back = (i + 0.6) / RUNES * AltarSwirl.length(t) * STRETCH;
        double on = smooth(t, 10 + 0.8 * i, 12.5 + 0.8 * i);
        AltarSwirl.place(t, start, back, to);
        double far = Math.max(1e-3, Math.hypot(to.x, to.z));
        double half = BAND * 0.86 * on;
        double alpha = shown * on;
        canvas.bill(Layer.INK, HomeCanvas.DOT, to.x, to.y, to.z, half * 2, 0, color(dye.deep, 0.55 * alpha));
        canvas.glyph(i, to.x, to.y, to.z, -to.z / far * half, 0, to.x / far * half, 0, half, 0, dye.rgb, alpha);
    }
}
