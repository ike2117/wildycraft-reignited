package io.github.ike2117.wildycraft.client.prayer;

import static io.github.ike2117.wildycraft.client.teleport.HomeCanvas.color;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import io.github.ike2117.wildycraft.client.teleport.HomeCanvas.Layer;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Light on the floor and on the altar, for both gestures. */
final class AltarLight {
    private static final double ALTAR_TOP = 0.775;
    /** The foot of the altar. */
    private static final Vector3dc MIDDLE = new Vector3d();

    private AltarLight() {
    }

    static void pool(HomeCanvas canvas, double radius, int deep, int rgb, double light) {
        poolAt(canvas, MIDDLE, radius, deep, rgb, light);
    }

    /** Dark blue lies under the light, which would turn green on bare grass. */
    static void poolAt(HomeCanvas canvas, Vector3dc at, double radius, int deep, int rgb, double light) {
        if (light > 0) {
            canvas.flat(Layer.INK, HomeCanvas.DOT, at.x(), at.y() + 0.014, at.z(), radius * 1.1, color(deep, 0.75 * light));
            canvas.flat(Layer.GLOW, HomeCanvas.DOT, at.x(), at.y() + 0.022, at.z(), radius * 1.2, color(rgb, 0.95 * light));
        }
    }

    static void altarTop(HomeCanvas canvas, int rgb, double light) {
        canvas.flat(Layer.GLOW, HomeCanvas.DOT, 0, ALTAR_TOP, 0, 0.56, color(rgb, 0.9 * light));
    }
}
