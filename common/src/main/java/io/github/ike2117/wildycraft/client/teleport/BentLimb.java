package io.github.ike2117.wildycraft.client.teleport;

import org.joml.Vector3d;

/** Where the two bones of a limb go: its root, joint and end, with the way its front faces above and below the joint. */
public final class BentLimb {
    /** How much longer than it is a limb may get to reach its target. */
    private static final double MOST_STRETCH = 1.2;

    public final Vector3d root = new Vector3d();
    public final Vector3d joint = new Vector3d();
    public final Vector3d end = new Vector3d();
    public final Vector3d down = new Vector3d();
    public final Vector3d low = new Vector3d();
    public final Vector3d side = new Vector3d();
    public final Vector3d front = new Vector3d();
    private final Vector3d to = new Vector3d();
    private final Vector3d out = new Vector3d();
    private double stretch = 1;

    public double stretch() {
        return stretch;
    }

    /** Two bones from the root to a target, bent towards the pole. {@code way} is 1 where the front of the limb is on the pole's side. */
    public void solve(Vector3d target, Vector3d pole, double upper, double lower, double beyond, int way) {
        to.set(target).sub(root);
        double far = Math.max(1e-6, to.length());
        double d = Math.min(Math.max(far, Math.abs(upper - lower) + 0.3), (upper + lower) * MOST_STRETCH);
        stretch = Math.max(1, d / (upper + lower - 0.02));
        double a = upper * stretch;
        double b = lower * stretch;
        to.div(far);
        double along = (a * a - b * b + d * d) / (2 * d);
        double off = Math.sqrt(Math.max(0, a * a - along * along));
        out.set(pole).fma(-pole.dot(to), to).normalize();
        joint.set(root).fma(along, to).fma(off, out);
        end.set(root).fma(d, to);
        down.set(joint).sub(root).normalize();
        low.set(end).sub(joint).normalize();
        front.set(out).fma(-out.dot(down), down).normalize().mul(way);
        side.set(down).negate().cross(front);
        end.fma(beyond, low);
    }
}
