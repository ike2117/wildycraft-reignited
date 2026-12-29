package io.github.ike2117.wildycraft.client.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Objects;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Takes the four corners of each face of a straight part, in the part's own space, and passes the face on bent. A face that
 * crosses the joint becomes two. Only for the render thread, and only from {@link #begin} to {@link #end}, for one part at a time.
 */
public final class BendingConsumer implements VertexConsumer {
    public static final BendingConsumer INSTANCE = new BendingConsumer();
    private static final int CORNERS = 4;
    private static final float PIXELS = 16;
    private static final float NEAR = 0.01F;

    /** One corner. Only its place and texture change along a face. */
    private static final class Corner {
        private final Vector3f at = new Vector3f();
        private float u;
        private float v;

        private void between(Corner a, Corner b, float f) {
            a.at.lerp(b.at, f, at);
            u = a.u + (b.u - a.u) * f;
            v = a.v + (b.v - a.v) * f;
        }
    }

    private PoseStack flat = new PoseStack();
    private final Corner[] corners = {new Corner(), new Corner(), new Corner(), new Corner()};
    private final Corner first = new Corner();
    private final Corner second = new Corner();
    private final Vector3f point = new Vector3f();
    private final Vector3f normal = new Vector3f();
    private final Vector3f turned = new Vector3f();
    private int count;
    private int overlay;
    private int light;
    //? if >=1.21 {
    private int color;
    //?} else {
    /*private float red;
    private float green;
    private float blue;
    private float alpha;
    *///?}
    @Nullable
    private VertexConsumer out;
    @Nullable
    private PoseStack.Pose pose;
    @Nullable
    private LimbBend bend;

    private BendingConsumer() {
    }

    /** Whether a part is being bent. Whatever is drawn within it bends along, and cannot have a joint of its own. */
    public boolean isBusy() {
        return out != null;
    }

    /** Returns the stack to draw the part with, which has nothing on it. {@link #end} has to follow in any case. */
    public PoseStack begin(PoseStack.Pose limb, VertexConsumer to, LimbBend how) {
        pose = limb;
        out = to;
        bend = how;
        count = 0;
        return flat;
    }

    public void end() {
        if (!isFlat()) {
            // Something threw while it drew, and left its own place on the stack.
            flat = new PoseStack();
        }
        pose = null;
        out = null;
        bend = null;
    }

    private boolean isFlat() {
        //? if >=26.1 {
        return flat.isEmpty();
        //?} else {
        /*return flat.clear();
        *///?}
    }

    private void corner(float x, float y, float z, float u, float v, int overlayCoords, int lightCoords, float nx, float ny, float nz) {
        Corner corner = corners[count++];
        corner.at.set(x, y, z).mul(PIXELS);
        corner.u = u;
        corner.v = v;
        overlay = overlayCoords;
        light = lightCoords;
        normal.set(nx, ny, nz);
        if (count == CORNERS) {
            count = 0;
            face(Objects.requireNonNull(bend, "a face outside of a part"));
        }
    }

    private void face(LimbBend how) {
        float joint = how.joint();
        for (int i = 0; i < CORNERS; i++) {
            Corner a = corners[i];
            Corner b = corners[(i + 1) % CORNERS];
            Corner c = corners[(i + 2) % CORNERS];
            Corner d = corners[(i + 3) % CORNERS];
            if (a.at.y < joint - NEAR && b.at.y < joint - NEAR && c.at.y > joint + NEAR && d.at.y > joint + NEAR) {
                first.between(b, c, (joint - b.at.y) / (c.at.y - b.at.y));
                second.between(a, d, (joint - a.at.y) / (d.at.y - a.at.y));
                put(how, false, a, b, first, second);
                put(how, true, second, first, c, d);
                return;
            }
        }
        boolean below = corners[0].at.y + corners[2].at.y > 2 * joint;
        put(how, below, corners[0], corners[1], corners[2], corners[3]);
    }

    private void put(LimbBend how, boolean below, Corner a, Corner b, Corner c, Corner d) {
        PoseStack.Pose to = Objects.requireNonNull(pose);
        how.turn(turned.set(normal), below);
        to.normal().transform(turned).normalize();
        put(how, below, a, to);
        put(how, below, b, to);
        put(how, below, c, to);
        put(how, below, d, to);
    }

    private void put(LimbBend how, boolean below, Corner corner, PoseStack.Pose to) {
        VertexConsumer target = Objects.requireNonNull(out);
        how.move(point.set(corner.at), below, Math.abs(corner.at.y - how.joint()) <= NEAR);
        to.pose().transformPosition(point.div(PIXELS));
        //? if >=1.21 {
        target.addVertex(point.x, point.y, point.z, color, corner.u, corner.v, overlay, light, turned.x, turned.y, turned.z);
        //?} else {
        /*target.vertex(point.x, point.y, point.z, red, green, blue, alpha, corner.u, corner.v, overlay, light, turned.x, turned.y, turned.z);
        *///?}
    }

    // Parts of models give each corner in one call. The other ways to give one are not for them.
    //? if >=1.21 {
    @Override
    public void addVertex(float x, float y, float z, int tint, float u, float v, int overlayCoords, int lightCoords, float nx, float ny, float nz) {
        color = tint;
        corner(x, y, z, u, v, overlayCoords, lightCoords, nx, ny, nz);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        return this;
    }
    //?} else {
    /*@Override
    public void vertex(float x, float y, float z, float r, float g, float b, float a, float u, float v, int overlayCoords, int lightCoords,
            float nx, float ny, float nz) {
        red = r;
        green = g;
        blue = b;
        alpha = a;
        corner(x, y, z, u, v, overlayCoords, lightCoords, nx, ny, nz);
    }

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        return this;
    }

    @Override
    public void endVertex() {
        // Each corner is complete in one call.
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        // Each corner brings its own.
    }

    @Override
    public void unsetDefaultColor() {
        // Each corner brings its own.
    }
    *///?}
    //? if >=26.1 {

    @Override
    public VertexConsumer setColor(int tint) {
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }
    //?}
}
