package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.joml.Vector3f;

/**
 * Collects glowing, painted and misty shapes for one frame of one circle, or of one gesture at an altar. Lengths are blocks from its middle: y is up, z
 * ahead of the player as they began and x to their left. An angle of 0 is ahead and goes to the left from there.
 */
public final class HomeCanvas {
    /** Cells of soft.png. */
    public static final int DOT = 0;
    public static final int LINE = 1;
    public static final int PUFF = 2;
    public static final int RING = 6;
    public static final int COLUMN = 7;
    public static final int FULL = 8;
    public static final int CURTAIN = 9;
    /** Cells of pixel.png. The first ones are glyphs. */
    public static final int STAR = 14;
    public static final int BLOCK = 15;
    public static final int CHALK = 16;
    private static final int WHITE = 0xFFFFFF;
    private static final int SIDES = 48;
    private static final double STEP = Math.PI / 36;
    private static final int MOST_STEPS = 80;
    private static final int CORNERS = 4;
    private static final int FULL_BRIGHT = 0xF000F0;

    /** In the order in which they are drawn. */
    public enum Layer {
        /** What the player holds, in the light of the world. */
        PROPS(1, 640),
        /** Soft, over what is behind it. */
        INK(4, 1600),
        /** Hard pixels, over what is behind them. */
        PAINT(8, 700),
        /** Hard pixels, added to what is behind them. */
        RUNE(8, 300),
        /** Pictures of the flames and the star at an altar, which are drawn one after another. */
        ART(8, 24),
        /** Soft light. */
        GLOW(4, 2000);

        /** Pictures in each row of its texture. */
        private final int cells;
        private final int most;

        Layer(int cells, int most) {
            this.cells = cells;
            this.most = most;
        }
    }

    public static final List<Layer> LAYERS = List.of(Layer.values());

    /** The corners of one layer: places and texture places, colours, and a normal for each quad. */
    private static final class Quads {
        private static final int FLOATS = 5;
        private final float[] corners;
        private final int[] colors;
        private final float[] normals;
        private final int most;
        private int count;

        private Quads(int most) {
            this.most = most;
            corners = new float[most * CORNERS * FLOATS];
            colors = new int[most * CORNERS];
            normals = new float[most * 3];
        }
    }

    private final Quads[] layers = new Quads[Layer.values().length];
    private final Vector3d camera = new Vector3d();
    /** What all shapes are measured from now, in blocks from the middle of the circle. */
    private final Vector3d center = new Vector3d();
    private final Vector3d right = new Vector3d(1, 0, 0);
    private final Vector3d up = new Vector3d(0, 1, 0);
    private final Vector3d flatRight = new Vector3d(1, 0, 0);
    private final Vector3d side = new Vector3d();
    private final Vector3d ray = new Vector3d();
    private final double[] xyz = new double[CORNERS * 3];
    private final Vector3f normal = new Vector3f();
    private final Vector3f point = new Vector3f();
    private float u0;
    private float v0;
    private float u1;
    private float v1;

    public HomeCanvas() {
        for (Layer layer : Layer.values()) {
            layers[layer.ordinal()] = new Quads(layer.most);
        }
    }

    /** Starts a frame, seen from {@code eye}, with the two directions of the screen. */
    public void begin(Vector3d eye, Vector3d screenRight, Vector3d screenUp) {
        for (Quads quads : layers) {
            quads.count = 0;
        }
        camera.set(eye);
        center.zero();
        right.set(screenRight);
        up.set(screenUp);
        flatRight.set(screenRight.x, 0, screenRight.z);
        if (flatRight.lengthSquared() < 1e-6) {
            flatRight.set(1, 0, 0);
        }
        flatRight.normalize();
    }

    /** Measures the shapes that follow from here. */
    public void centerOn(double x, double y, double z) {
        center.set(x, y, z);
    }

    Vector3d right() {
        return right;
    }

    Vector3d up() {
        return up;
    }

    public boolean isEmpty(Layer layer) {
        return layers[layer.ordinal()].count == 0;
    }

    public void draw(Layer layer, PoseStack.Pose pose, VertexConsumer out, int propLight) {
        Quads quads = layers[layer.ordinal()];
        int light = layer == Layer.PROPS ? propLight : FULL_BRIGHT;
        Matrix4f matrix = pose.pose();
        for (int q = 0; q < quads.count; q++) {
            normal.set(quads.normals[3 * q], quads.normals[3 * q + 1], quads.normals[3 * q + 2]);
            pose.normal().transform(normal).normalize();
            for (int i = 0; i < CORNERS; i++) {
                int corner = CORNERS * q + i;
                int c = corner * Quads.FLOATS;
                float[] at = quads.corners;
                matrix.transformPosition(point.set(at[c], at[c + 1], at[c + 2]));
                int color = quads.colors[corner];
                //? if >=1.21 {
                out.addVertex(point.x, point.y, point.z, color, at[c + 3], at[c + 4], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
                //?} else {
                /*out.vertex(point.x, point.y, point.z, (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (color >>> 24) / 255F,
                        at[c + 3], at[c + 4], OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
                *///?}
            }
        }
    }

    // ---- Colours ----

    public static int color(int rgb, double alpha) {
        return (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & WHITE;
    }

    public static int mix(int a, int b, double t) {
        double f = Mth.clamp(t, 0, 1);
        int r = (int) Mth.lerp(f, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(f, a >> 8 & 255, b >> 8 & 255);
        int l = (int) Mth.lerp(f, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    // ---- One quad ----

    private void cell(Layer layer, int cell) {
        int n = layer.cells;
        float inset = n == 4 ? 1 / 64F : 0.001F;
        int row = cell / n;
        int column = cell % n;
        texture((column + inset) / n, (row + inset) / n, (column + 1 - inset) / n, (row + 1 - inset) / n);
    }

    private void texture(float left, float top, float right, float bottom) {
        u0 = left;
        v0 = top;
        u1 = right;
        v1 = bottom;
    }

    private void corner(int i, double x, double y, double z) {
        xyz[3 * i] = x;
        xyz[3 * i + 1] = y;
        xyz[3 * i + 2] = z;
    }

    /** Adds the four corners, which go around from the bottom left of the picture; its bottom has the first colour. */
    private void quad(Layer layer, int bottom, int top, boolean sideways) {
        if (bottom >>> 24 == 0 && top >>> 24 == 0) {
            return;
        }
        Quads quads = layers[layer.ordinal()];
        if (quads.count >= quads.most) {
            return;
        }
        int q = quads.count++;
        quads.normals[3 * q] = normal.x;
        quads.normals[3 * q + 1] = normal.y;
        quads.normals[3 * q + 2] = normal.z;
        for (int i = 0; i < CORNERS; i++) {
            int c = (CORNERS * q + i) * Quads.FLOATS;
            quads.corners[c] = (float) (xyz[3 * i] + center.x);
            quads.corners[c + 1] = (float) (xyz[3 * i + 1] + center.y);
            quads.corners[c + 2] = (float) (xyz[3 * i + 2] + center.z);
            // Sideways, the picture runs from the first two corners to the last two.
            boolean far = i >= 2;
            boolean across = i == 1 || i == 2;
            quads.corners[c + 3] = (sideways ? far : across) ? u1 : u0;
            quads.corners[c + 4] = (sideways ? across : far) ? v0 : v1;
            quads.colors[CORNERS * q + i] = far ? top : bottom;
        }
    }

    /** A side of a solid thing, with its place in a texture of 64 by 32 pixels. Nothing is added if it faces away. */
    void face(Vector3d a, Vector3d b, Vector3d c, Vector3d d, double left, double top, double right, double bottom) {
        side.set(b).sub(a).cross(ray.set(d).sub(a));
        if (side.lengthSquared() < 1e-12 || ray.set(camera).sub(a).dot(side) <= 0) {
            return;
        }
        side.normalize();
        normal.set(side);
        texture((float) (left / 64), (float) (top / 32), (float) (right / 64), (float) (bottom / 32));
        corner(0, a.x, a.y, a.z);
        corner(1, b.x, b.y, b.z);
        corner(2, c.x, c.y, c.z);
        corner(3, d.x, d.y, d.z);
        quad(Layer.PROPS, color(WHITE, 1), color(WHITE, 1), false);
    }

    /** A triangle of light with one corner in the air and two on the ground. */
    public void sheet(Vector3d tip, double ax, double ay, double az, double bx, double by, double bz, int high, int low) {
        normal.set(0, 1, 0);
        texture(0.1F, 0.6F, 0.1F, 0.6F);
        corner(0, tip.x, tip.y, tip.z);
        corner(1, tip.x, tip.y, tip.z);
        corner(2, bx, by, bz);
        corner(3, ax, ay, az);
        quad(Layer.GLOW, high, low, false);
    }

    private void plane(Layer layer, int cell, double x, double y, double z, double ux, double uy, double uz, double vx, double vy, double vz, int color) {
        normal.set(0, 1, 0);
        cell(layer, cell);
        corner(0, x - ux - vx, y - uy - vy, z - uz - vz);
        corner(1, x + ux - vx, y + uy - vy, z + uz - vz);
        corner(2, x + ux + vx, y + uy + vy, z + uz + vz);
        corner(3, x - ux + vx, y - uy + vy, z - uz + vz);
        quad(layer, color, color, false);
    }

    // ---- Shapes ----

    /** Lies on the ground. */
    public void flat(Layer layer, int cell, double x, double y, double z, double half, int color) {
        plane(layer, cell, x, y, z, half, 0, 0, 0, 0, half, color);
    }

    /** Always faces the camera. */
    public void bill(Layer layer, int cell, double x, double y, double z, double half, double roll, int color) {
        double s = Math.sin(roll) * half;
        double k = Math.cos(roll) * half;
        plane(layer, cell, x, y, z, right.x * k + up.x * s, right.y * k + up.y * s, right.z * k + up.z * s,
                up.x * k - right.x * s, up.y * k - right.y * s, up.z * k - right.z * s, color);
    }

    /** Stands upright and turns to the camera around its own axis. */
    public void stand(Layer layer, int cell, double x, double y, double z, double half, double height, int bottom, int top) {
        normal.set(0, 1, 0);
        cell(layer, cell);
        double sx = flatRight.x * half;
        double sz = flatRight.z * half;
        corner(0, x - sx, y, z - sz);
        corner(1, x + sx, y, z + sz);
        corner(2, x + sx, y + height, z + sz);
        corner(3, x - sx, y + height, z - sz);
        quad(layer, bottom, top, false);
    }

    /** A glyph as a solid colour with its light, across and up being half of its width and height. */
    public void glyph(int glyph, double x, double y, double z, double ux, double uy, double uz, double vx, double vy, double vz, int rgb, double alpha) {
        plane(Layer.PAINT, glyph, x, y, z, ux, uy, uz, vx, vy, vz, color(mix(rgb, WHITE, 0.45), alpha));
        plane(Layer.RUNE, glyph, x, y, z, ux, uy, uz, vx, vy, vz, color(rgb, alpha * 0.8));
        plane(Layer.GLOW, DOT, x, y, z, ux * 1.5, uy * 1.5, uz * 1.5, vx * 1.5, vy * 1.5, vz * 1.5, color(rgb, alpha * 0.45));
    }

    /** A line that turns its width to the camera. */
    public void line(Layer layer, double ax, double ay, double az, double bx, double by, double bz, double width, int from, int to) {
        side.set(bx - ax, by - ay, bz - az).cross(ray.set(ax + bx, ay + by, az + bz).mul(0.5).add(center).sub(camera));
        if (side.lengthSquared() < 1e-12) {
            return;
        }
        side.normalize(width / 2);
        normal.set(0, 1, 0);
        cell(layer, LINE);
        corner(0, ax - side.x, ay - side.y, az - side.z);
        corner(1, ax + side.x, ay + side.y, az + side.z);
        corner(2, bx + side.x, by + side.y, bz + side.z);
        corner(3, bx - side.x, by - side.y, bz - side.z);
        quad(layer, from, to, true);
    }

    /** An upright line of light: a white core in a coloured glow. */
    public void beam(double x, double y, double z, double height, double width, int rgb, double alpha) {
        int core = color(mix(rgb, WHITE, 0.5), alpha);
        line(Layer.INK, x, y, z, x, y + height, z, width * 2.2, color(rgb, alpha * 0.6), color(rgb, alpha * 0.6));
        line(Layer.INK, x, y, z, x, y + height, z, width, core, core);
        line(Layer.GLOW, x, y, z, x, y + height, z, width * 2.6, color(rgb, alpha * 0.55), color(rgb, alpha * 0.55));
    }

    /** One length of an upright ribbon from {@code a} to {@code b}, each with its lower and upper edge. */
    public void ribbon(Layer layer, int cell, Vector3d a, double aHeight, Vector3d b, double bHeight, int from, int to) {
        normal.set(0, 1, 0);
        cell(layer, cell);
        corner(0, a.x, a.y - aHeight / 2, a.z);
        corner(1, a.x, a.y + aHeight / 2, a.z);
        corner(2, b.x, b.y + bHeight / 2, b.z);
        corner(3, b.x, b.y - bHeight / 2, b.z);
        quad(layer, from, to, true);
    }

    /** Half of the length of a cell for every other piece of a band, the other half for those between. */
    private void band(Layer layer, int cell, int i) {
        cell(layer, cell);
        float middle = (u0 + u1) / 2;
        if (i % 2 == 0) {
            u0 = middle;
        } else {
            u1 = middle;
        }
    }

    /** A band on the ground along part of a circle. */
    public void arc(Layer layer, int cell, double radius, double height, double from, double to, double width, int color) {
        int steps = Math.min(MOST_STEPS, Math.max(1, (int) Math.ceil(Math.abs(to - from) / STEP)));
        double in = Math.max(0, radius - width / 2);
        double out = radius + width / 2;
        normal.set(0, 1, 0);
        double sin = Math.sin(from);
        double cos = Math.cos(from);
        for (int i = 1; i <= steps; i++) {
            double angle = from + (to - from) * i / steps;
            double sin1 = Math.sin(angle);
            double cos1 = Math.cos(angle);
            band(layer, cell, i);
            corner(0, sin * in, height, cos * in);
            corner(1, sin * out, height, cos * out);
            corner(2, sin1 * out, height, cos1 * out);
            corner(3, sin1 * in, height, cos1 * in);
            quad(layer, color, color, true);
            sin = sin1;
            cos = cos1;
        }
    }

    /** One of many pieces of a straight band on the ground. */
    void piece(Layer layer, int cell, int i, double ax, double az, double bx, double bz, double height, double width, int from, int to) {
        double length = Math.max(1e-6, Math.hypot(bx - ax, bz - az));
        double sx = (bz - az) / length * width / 2;
        double sz = -(bx - ax) / length * width / 2;
        normal.set(0, 1, 0);
        band(layer, cell, i);
        corner(0, ax - sx, height, az - sz);
        corner(1, ax + sx, height, az + sz);
        corner(2, bx + sx, height, bz + sz);
        corner(3, bx - sx, height, bz - sz);
        quad(layer, from, to, true);
    }

    public void glowArc(double radius, double height, double from, double to, double width, int rgb, double alpha) {
        if (alpha > 0) {
            arc(Layer.INK, LINE, radius, height, from, to, width * 0.9, color(mix(rgb, WHITE, 0.55), alpha * 0.85));
            arc(Layer.GLOW, LINE, radius, height, from, to, width * 2.4, color(rgb, alpha * 0.75));
        }
    }

    /** A cylinder open at both ends. */
    public void curtain(double radius, double foot, double height, int bottom, int top, double turn) {
        normal.set(0, 1, 0);
        for (int i = 0; i < SIDES; i++) {
            double a = turn + i * 2 * Math.PI / SIDES;
            double b = turn + (i + 1) * 2 * Math.PI / SIDES;
            cell(Layer.GLOW, CURTAIN);
            float width = (u1 - u0) / 6;
            u0 += i % 6 * width;
            u1 = u0 + width;
            corner(0, Math.sin(a) * radius, foot, Math.cos(a) * radius);
            corner(1, Math.sin(b) * radius, foot, Math.cos(b) * radius);
            corner(2, Math.sin(b) * radius, foot + height, Math.cos(b) * radius);
            corner(3, Math.sin(a) * radius, foot + height, Math.cos(a) * radius);
            quad(Layer.GLOW, bottom, top, false);
        }
    }

    public void disc(double height, double radius, int middle, int rim) {
        normal.set(0, 1, 0);
        for (int i = 0; i < SIDES; i++) {
            double a = i * 2 * Math.PI / SIDES;
            double b = (i + 1) * 2 * Math.PI / SIDES;
            cell(Layer.INK, FULL);
            corner(0, 0, height, 0);
            corner(1, 0, height, 0);
            corner(2, Math.sin(a) * radius, height, Math.cos(a) * radius);
            corner(3, Math.sin(b) * radius, height, Math.cos(b) * radius);
            quad(Layer.INK, middle, rim, false);
        }
    }
}
