package io.github.ike2117.wildycraft.client.teleport;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * Where the parts of a player with elbows, knees and a waist are in one pose, and the book and chalk they hold. Lengths are
 * skin pixels: y is up, z ahead and x to the player's left. The turn of the whole pose is left out until {@link #place}.
 */
final class HomeFigure {
    static final double PIXEL = 0.9375 / 16;
    /** Pages that can be in the air at once. */
    static final int PAGES = 6;
    /** From the neck down to the shoulders. */
    private static final double SHOULDER = 2;
    /** An arm above and below its elbow. The hand ends a little beyond the lower one. */
    static final double UPPER_ARM = 4;
    private static final double LOWER_ARM = 4.8;
    private static final double HAND = 1.2;
    static final double UPPER_LEG = 6;
    /** How much longer than it is a limb may get to reach its target. */
    private static final double MOST_STRETCH = 1.2;

    /** All that moves, in one list so that it can be blended. */
    static final class Pose {
        static final int TURN = 0;
        static final int PELVIS = 1;
        static final int PELVIS_TURN = 4;
        static final int SPINE = 7;
        static final int HEAD = 9;
        static final int HAND_R = 11;
        static final int HAND_L = 14;
        static final int ELBOW_R = 17;
        static final int ELBOW_L = 20;
        static final int FOOT_R = 23;
        static final int FOOT_L = 26;
        static final int KNEE_R = 29;
        static final int KNEE_L = 32;
        static final int CHALK = 35;
        static final int CHALK_SIZE = 38;
        static final int BOOK = 39;
        /** Yaw, tilt and roll. */
        static final int BOOK_TURN = 42;
        static final int BOOK_OPEN = 45;
        static final int BOOK_SIZE = 46;
        /** How far the hands are on the book rather than at their own places. */
        static final int GRIP_R = 47;
        static final int GRIP_L = 48;
        static final int LIFT = 49;
        /** How much longer each half of the legs is; crossed legs of a player's own length look stunted. */
        static final int LEG = 50;
        static final int SIZE = 51;
        private final double[] values;

        Pose(double[] values) {
            this.values = values;
        }

        double get(int i) {
            return values[i];
        }

        /** The same with other values from this one on. Only for the poses that are made as the game starts. */
        Pose with(int i, double... others) {
            double[] now = values.clone();
            System.arraycopy(others, 0, now, i, others.length);
            return new Pose(now);
        }
    }

    /** Where the two bones of a limb go: its root, joint and end, with the way its front faces above and below the joint. */
    static final class Limb {
        final Vector3d root = new Vector3d();
        final Vector3d joint = new Vector3d();
        final Vector3d end = new Vector3d();
        final Vector3d down = new Vector3d();
        final Vector3d low = new Vector3d();
        final Vector3d side = new Vector3d();
        final Vector3d front = new Vector3d();
        private final Vector3d to = new Vector3d();
        private final Vector3d out = new Vector3d();
        private double stretch = 1;

        double stretch() {
            return stretch;
        }

        /** Two bones from the root to a target, bent towards the pole. {@code way} is 1 where the front of the limb is on the pole's side. */
        private void solve(Vector3d target, Vector3d pole, double upper, double lower, double beyond, int way) {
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

    private final double[] k = new double[Pose.SIZE];
    private final double[] pages = new double[PAGES];
    final Limb rightArm = new Limb();
    final Limb leftArm = new Limb();
    final Limb rightLeg = new Limb();
    final Limb leftLeg = new Limb();
    final Quaterniond hips = new Quaterniond();
    final Quaterniond ribs = new Quaterniond();
    final Quaterniond bookTurn = new Quaterniond();
    final Vector3d neck = new Vector3d();
    final Vector3d chest = new Vector3d();
    final Vector3d book = new Vector3d();
    final Vector3d chalkTip = new Vector3d();
    final Vector3d chalkWay = new Vector3d();
    private final Vector3d pelvis = new Vector3d();
    private final Vector3d waist = new Vector3d();
    private final Vector3d target = new Vector3d();
    private final Vector3d pole = new Vector3d();
    private final Vector3d grip = new Vector3d();
    private boolean mirrored;

    double get(int i) {
        return k[i];
    }

    double page(int i) {
        return pages[i];
    }

    /** The angle between a cover of the book and the ground. */
    double fold() {
        return Math.toRadians(90 - 78 * k[Pose.BOOK_OPEN]);
    }

    /** The hand that writes: the one that holds the chalk. */
    Limb writing() {
        return mirrored ? leftArm : rightArm;
    }

    /** Takes a pose from one of the two tracks. */
    void set(boolean here, double time, boolean slim, boolean leftHanded) {
        mirrored = leftHanded;
        if (here) {
            HomeMotion.before(time, k);
            HomeMotion.pages(HomeMotion.script(time), pages);
        } else {
            HomeMotion.after(time, k);
            HomeMotion.settling(time, pages);
        }
        if (leftHanded) {
            HomeMotion.mirror(k);
        }
        solve(slim);
    }

    private Vector3d value(int i, Vector3d to) {
        return to.set(k[i], k[i + 1], k[i + 2]);
    }

    private void solve(boolean slim) {
        double lift = k[Pose.LIFT];
        value(Pose.PELVIS, pelvis).add(0, lift, 0);
        hips.identity().rotateY(k[Pose.PELVIS_TURN]).rotateX(k[Pose.PELVIS_TURN + 1]).rotateZ(k[Pose.PELVIS_TURN + 2]);
        ribs.set(hips).rotateY(k[Pose.SPINE + 1]).rotateX(k[Pose.SPINE]);
        hips.transform(waist.set(0, 6, 0)).add(pelvis);
        ribs.transform(neck.set(0, 6, 0)).add(waist);
        chest.set(neck).lerp(waist, 0.4);
        value(Pose.BOOK, book).add(0, lift, 0);
        bookTurn.identity().rotateY(k[Pose.BOOK_TURN]).rotateX(-k[Pose.BOOK_TURN + 1]).rotateZ(k[Pose.BOOK_TURN + 2]);
        arm(rightArm, -1, slim, lift);
        arm(leftArm, 1, slim, lift);
        leg(rightLeg, -1, lift);
        leg(leftLeg, 1, lift);
        value(Pose.CHALK, chalkWay).normalize();
        Limb hand = writing();
        chalkTip.set(hand.end).fma(-1.4, hand.low).fma(6, chalkWay);
    }

    private void arm(Limb arm, int side, boolean slim, double lift) {
        boolean right = side < 0;
        double fold = fold();
        double reach = 2.6 + 4 * k[Pose.BOOK_OPEN];
        // On the outer edge of the cover, a little below its middle, from underneath.
        bookTurn.transform(grip.set(side * (reach * Math.cos(fold) + 1.6 * Math.sin(fold)), reach * Math.sin(fold) - 0.9 * Math.cos(fold), -1.6)).add(book);
        value(right ? Pose.HAND_R : Pose.HAND_L, target).add(0, lift, 0).lerp(grip, k[right ? Pose.GRIP_R : Pose.GRIP_L]);
        ribs.transform(arm.root.set(side * (slim ? 5.5 : 6), 6 - SHOULDER, 0)).add(waist);
        arm.solve(target, value(right ? Pose.ELBOW_R : Pose.ELBOW_L, pole), UPPER_ARM, LOWER_ARM, HAND, -1);
    }

    private void leg(Limb leg, int side, double lift) {
        boolean right = side < 0;
        hips.transform(leg.root.set(side * 2, 0, 0)).add(pelvis);
        value(right ? Pose.FOOT_R : Pose.FOOT_L, target).add(0, lift, 0);
        double half = UPPER_LEG + k[Pose.LEG];
        leg.solve(target, value(right ? Pose.KNEE_R : Pose.KNEE_L, pole), half, half, 0, 1);
    }

    /** From this pose's own pixels to blocks from the middle of the circle, x to the left and z ahead of the player as they began. */
    Vector3d place(Vector3d from, Vector3d to) {
        return to.set(from).rotateY(k[Pose.TURN]).mul(PIXEL);
    }
}
