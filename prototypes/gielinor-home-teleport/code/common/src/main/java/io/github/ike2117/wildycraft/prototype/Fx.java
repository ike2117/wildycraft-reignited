package io.github.ike2117.wildycraft.prototype;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

/** THROWAWAY PROTOTYPE. Collects glowing, painted and misty quads for one frame and draws them over the finished level. */
public final class Fx {
    /** Cells of soft.png. */
    static final int DOT = 0;
    static final int LINE = 1;
    static final int PUFF = 2;
    static final int RING = 6;
    static final int COLUMN = 7;
    static final int FULL = 8;
    static final int CURTAIN = 9;
    /** Cells of pixel.png. The first twelve are glyphs. */
    static final int FOOT = 12;
    static final int STAR = 14;
    static final int BLOCK = 15;
    static final int CHALK = 16;
    static final Identifier BLOCKS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

    /** In the order they are drawn in. */
    enum Layer {
        SOLID(Identifier.withDefaultNamespace("textures/atlas/blocks.png"), 0, null, true),
        /** The player's own skin, then what they hold, each with the light that falls on it. */
        SKIN(skin(), 1, null, true),
        PROPS(WildycraftMod.id("textures/prototype/home_props.png"), 1, null, true),
        SKIN_LIT(skin(), 1, new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE), false),
        PROPS_LIT(WildycraftMod.id("textures/prototype/home_props.png"), 1, new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE), false),
        PICTURE(WildycraftMod.id("textures/prototype/tapestry.png"), 1, BlendFunction.TRANSLUCENT, false),
        INK(WildycraftMod.id("textures/prototype/soft.png"), 4, BlendFunction.TRANSLUCENT, false),
        PAINT(WildycraftMod.id("textures/prototype/pixel.png"), 8, BlendFunction.TRANSLUCENT, false),
        RUNE(WildycraftMod.id("textures/prototype/pixel.png"), 8, new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE), false),
        GLOW(WildycraftMod.id("textures/prototype/soft.png"), 4, new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE), false),
        VEIL(WildycraftMod.id("textures/prototype/soft.png"), 4, BlendFunction.TRANSLUCENT, false);

        final int cells;
        final RenderType type;

        Layer(Identifier texture, int cells, BlendFunction blend, boolean writeDepth) {
            this.cells = cells;
            RenderPipeline.Builder pipeline = RenderPipeline.builder()
                    .withLocation(WildycraftMod.id("pipeline/prototype_" + name().toLowerCase(java.util.Locale.ROOT)))
                    .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color")
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER).withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0").withCull(false)
                    .withColorTargetState(blend == null ? ColorTargetState.DEFAULT : new ColorTargetState(blend))
                    .withDepthStencilState(new DepthStencilState("VEIL".equals(name()) ? CompareOp.ALWAYS_PASS : CompareOp.LESS_THAN_OR_EQUAL, writeDepth))
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS);
            RenderSetup setup = RenderSetup.builder(pipeline.build()).withTexture("Sampler0", texture).createRenderSetup();
            try {
                Method create = RenderType.class.getDeclaredMethod("create", String.class, RenderSetup.class);
                create.setAccessible(true);
                type = (RenderType) create.invoke(null, "prototype_" + name(), setup);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static Identifier skin() {
        return net.minecraft.client.Minecraft.getInstance().player.getSkin().body().texturePath();
    }

    private record Quad(float[] xyz, float[] uv, int[] color, double far) { }

    private final Map<Layer, List<Quad>> quads = new EnumMap<>(Layer.class);
    final Vec3 cam;
    final Vec3 right;
    final Vec3 up;
    final Vec3 forward;
    private final Matrix4fc view;

    Fx(Vec3 cam, Matrix4fc view) {
        this.cam = cam;
        this.view = view;
        right = new Vec3(view.m00(), view.m10(), view.m20());
        up = new Vec3(view.m01(), view.m11(), view.m21());
        forward = new Vec3(-view.m02(), -view.m12(), -view.m22());
    }

    void flush() {
        RenderSystem.getModelViewStack().pushMatrix().mul(view);
        for (Layer layer : Layer.values()) {
            List<Quad> list = quads.get(layer);
            if (list == null) {
                continue;
            }
            if (layer == Layer.INK) {
                list.sort((a, b) -> Double.compare(b.far, a.far));
            }
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (Quad q : list) {
                for (int i = 0; i < 4; i++) {
                    buffer.addVertex(q.xyz[3 * i], q.xyz[3 * i + 1], q.xyz[3 * i + 2]).setUv(q.uv[2 * i], q.uv[2 * i + 1]).setColor(q.color[i]);
                }
            }
            MeshData mesh = buffer.build();
            if (mesh != null) {
                layer.type.draw(mesh);
            }
        }
        RenderSystem.getModelViewStack().popMatrix();
    }

    // ---- Colours and curves ----

    static int c(int rgb, double alpha) {
        return (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    static int mix(int a, int b, double t) {
        double f = Mth.clamp(t, 0, 1);
        int r = (int) Mth.lerp(f, a >> 16 & 255, b >> 16 & 255);
        int g = (int) Mth.lerp(f, a >> 8 & 255, b >> 8 & 255);
        int l = (int) Mth.lerp(f, a & 255, b & 255);
        return r << 16 | g << 8 | l;
    }

    /** 0 before from, 1 after to, smooth in between. */
    static double ramp(double t, double from, double to) {
        double f = Mth.clamp((t - from) / (to - from), 0, 1);
        return f * f * (3 - 2 * f);
    }

    /** Overshoots a little, for things that pop up. */
    static double pop(double t) {
        double f = Mth.clamp(t, 0, 1) - 1;
        return t <= 0 ? 0 : 1 + 2.7 * f * f * f + 1.7 * f * f;
    }

    // ---- Shapes ----

    private float[] uv(Layer layer, int cell) {
        int n = layer.cells;
        float inset = layer.cells == 4 ? 1 / 64F : 0.001F;
        int row = n == 0 ? 0 : cell / n;
        int col = n == 0 ? 0 : cell % n;
        float u0 = (col + inset) / n;
        float u1 = (col + 1 - inset) / n;
        float v0 = (row + inset) / n;
        float v1 = (row + 1 - inset) / n;
        return new float[]{u0, v1, u1, v1, u1, v0, u0, v0};
    }

    /** Corners from bottom left on, counterclockwise. */
    void quad(Layer layer, int cell, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ab, int cd) {
        raw(layer, uv(layer, cell), a, b, c, d, ab, ab, cd, cd);
    }

    void raw(Layer layer, float[] uv, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int ca, int cb, int cc, int cd) {
        if ((ca >>> 24) + (cb >>> 24) + (cc >>> 24) + (cd >>> 24) < 4) {
            return;
        }
        float[] xyz = new float[12];
        Vec3[] all = {a, b, c, d};
        for (int i = 0; i < 4; i++) {
            xyz[3 * i] = (float) (all[i].x - cam.x);
            xyz[3 * i + 1] = (float) (all[i].y - cam.y);
            xyz[3 * i + 2] = (float) (all[i].z - cam.z);
        }
        double far = a.add(c).scale(0.5).distanceToSqr(cam);
        quads.computeIfAbsent(layer, any -> new ArrayList<>()).add(new Quad(xyz, uv, new int[]{ca, cb, cc, cd}, far));
    }

    void plane(Layer layer, int cell, Vec3 at, Vec3 u, Vec3 v, int color) {
        quad(layer, cell, at.subtract(u).subtract(v), at.add(u).subtract(v), at.add(u).add(v), at.subtract(u).add(v), color, color);
    }

    /** Lies on the ground; the top of the picture points to {@code angle}, from +x towards +z. */
    void flat(Layer layer, int cell, Vec3 at, double half, double angle, int color) {
        Vec3 v = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(half);
        plane(layer, cell, at, new Vec3(-v.z, 0, v.x), v, color);
    }

    void bill(Layer layer, int cell, Vec3 at, double half, double roll, int color) {
        double s = Math.sin(roll) * half;
        double k = Math.cos(roll) * half;
        plane(layer, cell, at, right.scale(k).add(up.scale(s)), right.scale(-s).add(up.scale(k)), color);
    }

    /** Stands upright and turns to the camera around its own axis. */
    void stand(Layer layer, int cell, Vec3 foot, double halfWidth, double height, int bottom, int top) {
        Vec3 side = new Vec3(right.x, 0, right.z).normalize().scale(halfWidth);
        Vec3 high = foot.add(0, height, 0);
        quad(layer, cell, foot.subtract(side), foot.add(side), high.add(side), high.subtract(side), bottom, top);
    }

    /** A glyph as a solid colour with its light. */
    void glyph(int glyph, Vec3 at, Vec3 u, Vec3 v, int rgb, double alpha) {
        plane(Layer.PAINT, glyph % 12, at, u, v, c(mix(rgb, 0xFFFFFF, 0.45), alpha));
        plane(Layer.RUNE, glyph % 12, at, u, v, c(rgb, alpha * 0.8));
        plane(Layer.GLOW, DOT, at, u.scale(1.5), v.scale(1.5), c(rgb, alpha * 0.45));
    }

    void glyphFlat(int glyph, Vec3 at, double half, double angle, int rgb, double alpha) {
        Vec3 v = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(half);
        glyph(glyph, at, new Vec3(-v.z, 0, v.x), v, rgb, alpha);
    }

    void line(Layer layer, int cell, Vec3 a, Vec3 b, double width, int ca, int cb) {
        Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5).subtract(cam)).normalize().scale(width / 2);
        band(layer, cell, a.subtract(side), a.add(side), b.subtract(side), b.add(side), ca, cb, 0, 1);
    }

    /** A line of light: a white core in a coloured glow. */
    void beam(Vec3 a, Vec3 b, double width, int rgb, double alpha) {
        line(Layer.INK, LINE, a, b, width * 2.2, c(rgb, alpha * 0.6), c(rgb, alpha * 0.6));
        line(Layer.INK, LINE, a, b, width, c(mix(rgb, 0xFFFFFF, 0.5), alpha), c(mix(rgb, 0xFFFFFF, 0.5), alpha));
        line(Layer.GLOW, LINE, a, b, width * 2.6, c(rgb, alpha * 0.55), c(rgb, alpha * 0.55));
    }

    private void band(Layer layer, int cell, Vec3 a0, Vec3 a1, Vec3 b0, Vec3 b1, int ca, int cb, double from, double to) {
        float[] uv = uv(layer, cell);
        float u0 = (float) Mth.lerp(from, uv[0], uv[2]);
        float u1 = (float) Mth.lerp(to, uv[0], uv[2]);
        raw(layer, new float[]{u0, uv[1], u0, uv[5], u1, uv[5], u1, uv[1]}, a0, a1, b1, b0, ca, ca, cb, cb);
    }

    /** A band through points, flat across {@code normal}. */
    void ribbon(Layer layer, int cell, List<Vec3> points, Vec3 normal, double width, IntUnaryOperator color) {
        int n = points.size();
        Vec3 before0 = null;
        Vec3 before1 = null;
        for (int i = 0; i < n; i++) {
            Vec3 along = points.get(Math.min(n - 1, i + 1)).subtract(points.get(Math.max(0, i - 1)));
            Vec3 side = along.cross(normal).normalize().scale(width / 2);
            Vec3 p0 = points.get(i).subtract(side);
            Vec3 p1 = points.get(i).add(side);
            if (before0 != null) {
                boolean even = i % 2 == 0;
                band(layer, cell, before0, before1, p0, p1, color.applyAsInt(i - 1), color.applyAsInt(i), even ? 0 : 0.5, even ? 0.5 : 1);
            }
            before0 = p0;
            before1 = p1;
        }
    }

    void glowRibbon(List<Vec3> points, Vec3 normal, double width, int rgb, double alpha) {
        ribbon(Layer.INK, LINE, points, normal, width * 0.9, i -> c(mix(rgb, 0xFFFFFF, 0.55), alpha * 0.85));
        ribbon(Layer.GLOW, LINE, points, normal, width * 2.4, i -> c(rgb, alpha * 0.75));
    }

    /** Part of a circle spanned by two unit vectors. */
    static List<Vec3> arc(Vec3 centre, Vec3 u, Vec3 v, double radius, double from, double to) {
        int steps = Math.max(1, (int) Math.ceil(Math.abs(to - from) / (Math.PI / 36)));
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= steps; i++) {
            double a = Mth.lerp((double) i / steps, from, to);
            points.add(centre.add(u.scale(Math.cos(a) * radius)).add(v.scale(Math.sin(a) * radius)));
        }
        return points;
    }

    static final Vec3 X = new Vec3(1, 0, 0);
    static final Vec3 Y = new Vec3(0, 1, 0);
    static final Vec3 Z = new Vec3(0, 0, 1);

    static Vec3 polar(Vec3 centre, double radius, double angle, double height) {
        return centre.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    /** A cylinder open at both ends. */
    void curtain(Layer layer, int cell, Vec3 centre, double radius, double height, int bottom, int top, double turn) {
        for (int i = 0; i < 48; i++) {
            Vec3 a = polar(centre, radius, turn + i * Math.PI / 24, 0);
            Vec3 b = polar(centre, radius, turn + (i + 1) * Math.PI / 24, 0);
            float[] uv = uv(layer, cell);
            float u0 = Mth.lerp(i % 6 / 6F, uv[0], uv[2]);
            float u1 = Mth.lerp((i % 6 + 1) / 6F, uv[0], uv[2]);
            raw(layer, new float[]{u0, uv[1], u1, uv[1], u1, uv[5], u0, uv[5]}, a, b, b.add(0, height, 0), a.add(0, height, 0), bottom, bottom, top, top);
        }
    }

    void disc(Vec3 centre, double radius, int middle, int rim) {
        float[] uv = uv(Layer.INK, FULL);
        for (int i = 0; i < 48; i++) {
            raw(Layer.INK, uv, centre, centre, polar(centre, radius, i * Math.PI / 24, 0), polar(centre, radius, (i + 1) * Math.PI / 24, 0),
                    middle, middle, rim, rim);
        }
    }

    /** A star that is really far below a round window at {@code centre}, or nothing where it would not show. */
    void deepStar(Vec3 centre, double radius, Vec3 star, double half, int color) {
        double t = (cam.y - centre.y) / (cam.y - star.y);
        Vec3 at = cam.lerp(star, t);
        double r = Math.hypot(at.x - centre.x, at.z - centre.z);
        if (cam.y > centre.y && r < radius * 0.96) {
            bill(Layer.RUNE, STAR, at.add(0, 0.01, 0), half, 0, color);
        }
    }

    void cube(TextureAtlasSprite sprite, Vec3 low, double size, int tint, double light, int faces) {
        float[] uv = {sprite.getU0(), sprite.getV1(), sprite.getU1(), sprite.getV1(), sprite.getU1(), sprite.getV0(), sprite.getU0(), sprite.getV0()};
        Vec3 x = X.scale(size);
        Vec3 y = Y.scale(size);
        Vec3 z = Z.scale(size);
        Vec3 high = low.add(size, size, size);
        side(faces & 1, uv, low.add(y).add(z), x, z.reverse(), tint, light);
        side(faces & 4, uv, low.add(z), x, y, tint, light * 0.8);
        side(faces & 8, uv, low.add(x), x.reverse(), y, tint, light * 0.8);
        side(faces & 16, uv, low.add(x).add(z), z.reverse(), y, tint, light * 0.6);
        side(faces & 32, uv, low, z, y, tint, light * 0.6);
        side(faces & 2, uv, high.subtract(y).subtract(x).subtract(z), x, z, tint, light * 0.5);
    }

    private void side(int on, float[] uv, Vec3 at, Vec3 u, Vec3 v, int tint, double light) {
        if (on != 0) {
            int color = c(mix(0, tint, light), 1);
            raw(Layer.SOLID, uv, at, at.add(u), at.add(u).add(v), at.add(v), color, color, color, color);
        }
    }

    void veil(int rgb, double alpha) {
        Vec3 at = cam.add(forward.scale(0.4));
        plane(Layer.VEIL, FULL, at, right.scale(2), up.scale(2), c(rgb, alpha));
    }
}
