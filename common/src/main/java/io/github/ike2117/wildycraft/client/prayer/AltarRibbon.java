package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.prayer.AltarMotion.smooth;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.color;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.mix;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import org.joml.Vector3d;

/**
 * The light of an offering: a broad ribbon that sweeps around it, ever wider, and flies off with it, as over bones on a gilded
 * altar in Old School RuneScape. It is violet if some of the offering was not used up.
 */
final class AltarRibbon {
    private static final int PARTS = 48;

    private final Vector3d from = new Vector3d();
    private final Vector3d to = new Vector3d();

    /** The colours of the ribbon: its body, what shines around it, and what it turns to as it leaves. */
    private record Dye(int body, int shine, int pale, int deep) {
    }

    private static final Dye BLUE = new Dye(0x3F97E6, 0x2C84E8, 0xCFEBFF, 0x0A3470);
    private static final Dye VIOLET = new Dye(0x9A63EE, 0x7F45E0, 0xEBDCFF, 0x2E1266);

    void draw(HomeCanvas canvas, AltarScene scene) {
        double t = scene.time();
        Dye dye = scene.saved() ? VIOLET : BLUE;
        double light = smooth(t, 9, 16) * (1 - smooth(t, 28, 39)) * scene.fade();
        AltarLight.pool(canvas, 1.35, dye.deep, dye.shine, light);
        AltarLight.altarTop(canvas, dye.shine, light);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, 0, 1.05 + 0.9 * smooth(t, 24, 38), 0, 0.5 + 0.25 * light, 0, color(dye.shine, 0.5 * light));
        double shown = AltarSwirl.shown(t) * scene.fade();
        if (shown > 0) {
            sweep(canvas, t, scene.angle(), dye, shown);
        }
    }

    private void sweep(HomeCanvas canvas, double t, double start, Dye dye, double shown) {
        double length = AltarSwirl.length(t);
        double height = 0.18 + 0.24 * smooth(t, 10, 22);
        int body = mix(dye.body, dye.pale, 0.8 * smooth(t, 21, 33));
        for (int i = 0; i <= PARTS; i++) {
            double f = (double) i / PARTS;
            AltarSwirl.place(t, start, f * length, to);
            if (i > 0) {
                strip(canvas, taper(f - 1.0 / PARTS), taper(f), height, body, dye, shown);
            }
            from.set(to);
        }
    }

    /** Wide from shortly behind its front, and drawn out to a point at its end. */
    private static double taper(double f) {
        return Math.min(1, f * 7) * Math.sqrt(Math.max(0, 1 - f));
    }

    private void strip(HomeCanvas canvas, double a, double b, double height, int body, Dye dye, double alpha) {
        int solid = color(body, 0.62 * alpha);
        int shine = color(dye.shine, 0.55 * alpha);
        canvas.ribbon(Layer.INK, HomeCanvas.FULL, from, height * a, to, height * b, solid, solid);
        canvas.ribbon(Layer.INK, HomeCanvas.LINE, from, height * 0.7 * a, to, height * 0.7 * b, color(dye.pale, 0.5 * alpha), color(dye.pale, 0.5 * alpha));
        canvas.ribbon(Layer.GLOW, HomeCanvas.LINE, from, height * 2.6 * a, to, height * 2.6 * b, shine, shine);
    }
}
