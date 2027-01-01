package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.prayer.AltarMotion.smooth;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.color;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.mix;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import org.joml.Vector3d;

/**
 * Look A: broad ribbons of light. One sweeps around the offering, ever wider, and flies off with it, as over bones on a
 * gilded altar in Old School RuneScape. That game shows nothing over somebody who prays; here two ribbons come from the altar and wind around them.
 */
final class AltarRibbons implements AltarStyle.Look {
    private static final int PARTS = 48;
    private static final double AROUND = 2 * Math.PI;
    private static final double ARCH = 0.42;
    private static final double TURNS = 1.1;
    /** How far to the side a ribbon reaches the player, in radians, so that it does not cut across their view. */
    private static final double ASIDE = 1.15;

    private final Vector3d from = new Vector3d();
    private final Vector3d to = new Vector3d();
    private final Vector3d point = new Vector3d();

    /** The colours of a ribbon: its body, what shines around it, and what it turns to as it leaves. */
    private record Dye(int body, int shine, int pale, int deep) {
    }

    private static final Dye BLUE = new Dye(0x3F97E6, 0x2C84E8, 0xCFEBFF, 0x0A3470);
    private static final Dye VIOLET = new Dye(0x9A63EE, 0x7F45E0, 0xEBDCFF, 0x2E1266);
    private static final Dye PEARL = new Dye(0xBFE4FF, 0x4FA8F2, 0xFFFFFF, 0x0E3C74);

    @Override
    public void offer(HomeCanvas canvas, AltarScene scene) {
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

    // ---- Praying ----

    @Override
    public void restore(HomeCanvas canvas, AltarScene scene) {
        double t = scene.time();
        double altar = smooth(t, 4, 9) * (1 - smooth(t, 18, 28)) * scene.fade();
        AltarLight.altarTop(canvas, PEARL.shine, altar);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, 0, 1.05, 0, 0.55, 0, color(PEARL.shine, 0.6 * altar));
        double blessed = smooth(t, 12, AltarScene.BLESSED) * (1 - smooth(t, 27, 41)) * scene.fade();
        AltarLight.poolAt(canvas, scene.player, 1.25, PEARL.deep, PEARL.shine, blessed);
        wind(canvas, scene, 1);
        wind(canvas, scene, -1);
        double touch = smooth(t, 21, 25) * (1 - smooth(t, 25, 36)) * scene.fade();
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, scene.player.x, scene.player.y + 0.85, scene.player.z, 0.5 + 0.55 * touch, 0, color(PEARL.shine, 0.7 * touch));
        AltarLight.wave(canvas, scene.player, smooth(t, 24, 36), 1.5, PEARL.pale, BLUE.shine, scene.fade());
    }

    private void wind(HomeCanvas canvas, AltarScene scene, int way) {
        double t = scene.time() - (way < 0 ? 1.2 : 0);
        double head = smooth(t, 5, 12) * 0.34 + 0.66 * smooth(t, 9, 27);
        double tail = smooth(t, 14, 33);
        double shown = smooth(t, 5, 7) * (1 - smooth(t, 29, 33)) * scene.fade();
        if (shown <= 0 || head - tail < 1e-3) {
            return;
        }
        double length = Math.min(0.56, head - tail);
        for (int i = 0; i <= PARTS; i++) {
            double f = (double) i / PARTS;
            path(scene, head - f * length, way, to);
            if (i > 0) {
                strip(canvas, taper(f - 1.0 / PARTS), taper(f), way > 0 ? 0.17 : 0.11, PEARL.body, PEARL, shown);
            }
            from.set(to);
        }
    }

    /** From the top of the altar over to the player, around them, and into their chest. */
    private void path(AltarScene scene, double s, int way, Vector3d at) {
        double entry = scene.angle() + Math.PI;
        double over = 0.3;
        double wound = Math.max(0, (s - over) / (1 - over));
        double radius = 0.66 * (1 - smooth(wound, 0.72, 1));
        double angle = entry + way * (ASIDE + wound * TURNS * AROUND);
        double height = 1.28 - 0.86 * smooth(wound, 0, 0.7) + 0.43 * smooth(wound, 0.75, 1);
        at.set(Math.sin(angle) * radius, height, Math.cos(angle) * radius).add(scene.player);
        if (s < over) {
            double f = Math.max(0, s / over);
            point.set(way * 0.16 * Math.cos(scene.angle()), 0.92, -way * 0.16 * Math.sin(scene.angle()));
            point.lerp(at, f, at);
            at.y += ARCH * Math.sin(Math.PI * f);
        }
    }
}
