package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.prayer.AltarMotion.smooth;
import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.color;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import org.joml.Vector3d;

/**
 * Look C: pictures drawn pixel by pixel and shown one after another, at the unhurried rate of an old game. Spirit fire whirls
 * around the offering and carries it off; over an altar at which somebody prays a golden star opens and shines down on them.
 */
final class AltarFlames implements AltarStyle.Look {
    private static final int WHITE = 0xFFFFFF;
    private static final int FRAMES = 16;
    /** Where the pictures begin in altar_effects.png. */
    private static final int SPIRIT = 0;
    private static final int KEPT = 16;
    private static final int STAR = 32;
    private static final double TICKS_PER_FRAME = 1.8;
    private static final int BLUE = 0x2E8CF0;
    private static final int VIOLET = 0x8A4DE8;
    private static final int GOLD = 0xF2B23C;
    private static final int CREAM = 0xFFF0C0;
    private static final int UMBER = 0x4A2C08;

    private final Vector3d star = new Vector3d();

    private static int frame(double since) {
        return (int) Math.floor(since / TICKS_PER_FRAME);
    }

    @Override
    public void offer(HomeCanvas canvas, AltarScene scene) {
        double t = scene.time();
        int rgb = scene.saved() ? VIOLET : BLUE;
        // The light of a fire is never still.
        double flicker = 1 + 0.07 * Math.sin(t * 1.9) + 0.05 * Math.sin(t * 3.1);
        double light = smooth(t, 8, 15) * (1 - smooth(t, 29, 39)) * scene.fade() * flicker;
        AltarLight.pool(canvas, 1.35, scene.saved() ? 0x2E1266 : 0x0A3470, rgb, light);
        AltarLight.altarTop(canvas, rgb, light);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, 0, 1.15 + 0.9 * smooth(t, 24, 38), 0, 0.95, 0, color(rgb, 0.65 * light));
        int frame = frame(t - 9.5);
        if (frame >= 0 && frame < FRAMES) {
            int shown = color(WHITE, 0.92 * scene.fade());
            canvas.stand(Layer.ART, (scene.saved() ? KEPT : SPIRIT) + frame, 0, 0.78, 0, 0.875, 1.75, shown, shown);
        }
    }

    @Override
    public void restore(HomeCanvas canvas, AltarScene scene) {
        double t = scene.time();
        double fade = scene.fade();
        double light = smooth(t, 6, 14) * (1 - smooth(t, 28, 38)) * fade;
        star.set(0, 1.55, 0);
        AltarLight.altarTop(canvas, GOLD, light);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, star.x, star.y, star.z, 0.9, 0, color(GOLD, 0.55 * light));
        int frame = frame(t - 7);
        if (frame >= 0 && frame < FRAMES) {
            canvas.bill(Layer.ART, STAR + frame, star.x, star.y, star.z, 0.75, 0, color(WHITE, 0.95 * fade));
        }
        double shine = smooth(t, 14, AltarScene.BLESSED) * (1 - smooth(t, 27, 37)) * fade;
        AltarLight.poolAt(canvas, scene.player, 1.15, UMBER, GOLD, shine);
        shaft(canvas, scene.player, smooth(t, 13, AltarScene.BLESSED), shine);
        canvas.bill(Layer.GLOW, HomeCanvas.DOT, scene.player.x, scene.player.y + 0.85, scene.player.z, 0.75, 0, color(GOLD, 0.45 * shine));
    }

    /** From the star down to the floor around the player. */
    private void shaft(HomeCanvas canvas, Vector3d player, double reach, double alpha) {
        int sides = 16;
        double radius = 0.72;
        for (int i = 0; i < sides; i++) {
            double a = i * 2 * Math.PI / sides;
            double b = (i + 1) * 2 * Math.PI / sides;
            double y = star.y + (player.y + 0.03 - star.y) * reach;
            canvas.sheet(star, (player.x + Math.sin(a) * radius) * reach, y, (player.z + Math.cos(a) * radius) * reach,
                    (player.x + Math.sin(b) * radius) * reach, y, (player.z + Math.cos(b) * radius) * reach,
                    color(CREAM, 0.30 * alpha), color(GOLD, 0.05 * alpha));
        }
    }
}
