package io.github.ike2117.wildycraft.prototype;

import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * THROWAWAY PROTOTYPE. A player with elbows, knees and a waist, drawn from the player's own skin, and the book and chalk they hold. Knows nothing
 * of the game, so that poses can be looked at without it. Lengths are skin pixels: y is up, z ahead and x to the player's left.
 */
final class Figure {
    static final double PIXEL = 0.9375 / 16;
    static final int SKIN = 0;
    static final int PROPS = 1;

    /** Takes the corners counterclockwise as seen from outside, with texture places in pixels. */
    interface Sink {
        void quad(int texture, Vector3d[] at, double[] uv, Vector3d normal);
    }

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
        final double[] v;

        Pose(double[] v) {
            this.v = v;
        }

        Vector3d at(int i) {
            return new Vector3d(v[i], v[i + 1], v[i + 2]);
        }

        Pose with(int i, double... values) {
            double[] now = v.clone();
            System.arraycopy(values, 0, now, i, values.length);
            return new Pose(now);
        }
    }

    /** Where the two bones of a limb go: its root, joint and end, with the way its front faces above and below the joint. */
    private record Limb(Vector3d root, Vector3d joint, Vector3d end, Vector3d down, Vector3d low, Vector3d side, Vector3d front, Vector3d lowFront) { }

    private final Sink out;
    private final boolean slim;
    /** Pages in the air, from 0 on the reader's right to 1 on the left. */
    double[] pages = {};
    Vector3d chalkTip = new Vector3d();
    Vector3d bookAt = new Vector3d();
    Vector3d chest = new Vector3d();

    Figure(Sink out, boolean slim) {
        this.out = out;
        this.slim = slim;
    }

    private static Vector3d v(double x, double y, double z) {
        return new Vector3d(x, y, z);
    }

    private static Vector3d add(Vector3d a, Vector3d dir, double by) {
        return new Vector3d(a).fma(by, dir);
    }

    void draw(Pose p) {
        double[] k = p.v;
        Vector3d lift = v(0, k[Pose.LIFT], 0);
        Vector3d pelvis = p.at(Pose.PELVIS).add(lift);
        Quaterniond hips = new Quaterniond().rotateY(k[Pose.PELVIS_TURN]).rotateX(k[Pose.PELVIS_TURN + 1]).rotateZ(k[Pose.PELVIS_TURN + 2]);
        Quaterniond ribs = new Quaterniond(hips).rotateY(k[Pose.SPINE + 1]).rotateX(k[Pose.SPINE]);
        Vector3d waist = hips.transform(v(0, 6, 0)).add(pelvis);
        Vector3d neck = ribs.transform(v(0, 6, 0)).add(waist);
        chest = new Vector3d(neck).lerp(waist, 0.4);
        torso(pelvis, waist, neck, hips, ribs);
        Quaterniond skull = new Quaterniond(ribs).rotateY(k[Pose.HEAD + 1]).rotateX(k[Pose.HEAD]);
        head(neck, skull);

        Vector3d book = p.at(Pose.BOOK).add(lift);
        Quaterniond bookTurn = new Quaterniond().rotateY(k[Pose.BOOK_TURN]).rotateX(-k[Pose.BOOK_TURN + 1]).rotateZ(k[Pose.BOOK_TURN + 2]);
        bookAt = book;
        double fold = fold(k[Pose.BOOK_OPEN]);
        double reach = 2.6 + 4 * k[Pose.BOOK_OPEN];
        for (int side = -1; side <= 1; side += 2) {
            boolean right = side < 0;
            Vector3d hand = p.at(right ? Pose.HAND_R : Pose.HAND_L).add(lift);
            // On the outer edge of the cover, a little below its middle, from underneath.
            Vector3d grip = bookTurn.transform(v(side * (reach * Math.cos(fold) + 1.6 * Math.sin(fold)), reach * Math.sin(fold) - 0.9 * Math.cos(fold), -1.6)).add(book);
            hand.lerp(grip, k[right ? Pose.GRIP_R : Pose.GRIP_L]);
            Vector3d shoulder = ribs.transform(v(side * (slim ? 5 : 5.4), 3.8, 0)).add(waist);
            Vector3d pole = p.at(right ? Pose.ELBOW_R : Pose.ELBOW_L);
            Limb arm = solve(shoulder, hand, pole, 4.6, 4.8, 1.2, -1);
            arm(arm, right);
            if (right) {
                chalk(arm, p.at(Pose.CHALK), k[Pose.CHALK_SIZE]);
            }
            Vector3d hip = hips.transform(v(side * 2, 0, 0)).add(pelvis);
            Limb leg = solve(hip, p.at(right ? Pose.FOOT_R : Pose.FOOT_L).add(lift), p.at(right ? Pose.KNEE_R : Pose.KNEE_L), 6 + k[Pose.LEG], 6 + k[Pose.LEG], 0, 1);
            leg(leg, right);
        }
        if (k[Pose.BOOK_SIZE] > 0.02) {
            book(book, bookTurn, k[Pose.BOOK_SIZE], fold);
        }
    }

    private static double fold(double open) {
        return Math.toRadians(90 - 78 * open);
    }

    /** Two bones from a root to a target, bent towards the pole. {@code way} is 1 where the front of the limb is on the pole's side. */
    private static Limb solve(Vector3d root, Vector3d target, Vector3d pole, double upper, double lower, double beyond, int way) {
        Vector3d to = new Vector3d(target).sub(root);
        double far = Math.max(1e-6, to.length());
        double d = Math.min(Math.max(far, Math.abs(upper - lower) + 0.3), (upper + lower) * 1.12);
        double stretch = Math.max(1, d / (upper + lower - 0.02));
        double a = upper * stretch;
        double b = lower * stretch;
        to.div(far);
        double along = (a * a - b * b + d * d) / (2 * d);
        double off = Math.sqrt(Math.max(0, a * a - along * along));
        Vector3d out = add(pole, to, -pole.dot(to)).normalize();
        Vector3d joint = add(add(root, to, along), out, off);
        Vector3d end = add(root, to, d);
        Vector3d down = new Vector3d(joint).sub(root).normalize();
        Vector3d low = new Vector3d(end).sub(joint).normalize();
        Vector3d front = add(out, down, -out.dot(down)).normalize().mul(way);
        Vector3d lowFront = add(out, low, -out.dot(low)).normalize().mul(way);
        Vector3d side = new Vector3d(down).negate().cross(front);
        return new Limb(root, joint, add(end, low, beyond), down, low, side, front, lowFront);
    }

    // ---- Boxes ----

    /** Four corners around a point: front right, front left, back left, back right. */
    private static Vector3d[] ring(Vector3d at, Vector3d side, Vector3d front, double right, double left, double half) {
        return new Vector3d[]{add(add(at, side, right), front, half), add(add(at, side, left), front, half),
                add(add(at, side, left), front, -half), add(add(at, side, right), front, -half)};
    }

    /** The ring where two bones meet, halfway between both of their directions. */
    private static Vector3d[] bend(Vector3d at, Vector3d side, Vector3d a, Vector3d b, double right, double left, double half) {
        Vector3d middle = new Vector3d(a).add(b);
        double cos = Math.max(0.05, middle.length() / 2);
        return ring(at, side, middle.normalize(), right, left, half * Math.min(1.28, 1 / cos));
    }

    /** The skin of a box through three rings from top to bottom, as laid out in a skin file at u, v. */
    private void tube(Vector3d[][] rings, double[] rows, int u, int v, int width, int depth, boolean caps) {
        int[] columns = {0, depth, depth + width, 2 * depth + width, 2 * (depth + width)};
        for (int i = 0; i + 1 < rings.length; i++) {
            for (int f = 0; f < 4; f++) {
                int from = (f + 3) % 4;
                double u0 = u + columns[f];
                double u1 = u + columns[f + 1];
                double v0 = v + depth + rows[i];
                double v1 = v + depth + rows[i + 1];
                face(SKIN, new Vector3d[]{rings[i + 1][from], rings[i + 1][f], rings[i][f], rings[i][from]}, u0, v1, u1, v0);
            }
        }
        if (caps) {
            Vector3d[] top = rings[0];
            Vector3d[] low = rings[rings.length - 1];
            face(SKIN, new Vector3d[]{top[0], top[1], top[2], top[3]}, u + depth, v + depth, u + depth + width, v);
            face(SKIN, new Vector3d[]{low[3], low[2], low[1], low[0]}, u + depth + width, v + depth, u + depth + 2 * width, v);
        }
    }

    /** Corners from bottom left on, counterclockwise. */
    private void face(int texture, Vector3d[] at, double u0, double v1, double u1, double v0) {
        Vector3d normal = new Vector3d(at[1]).sub(at[0]).add(new Vector3d(at[2]).sub(at[3])).cross(new Vector3d(at[3]).sub(at[0]).add(new Vector3d(at[2]).sub(at[1])));
        if (normal.lengthSquared() > 1e-9) {
            out.quad(texture, at, new double[]{u0, v1, u1, v1, u1, v0, u0, v0}, normal.normalize());
        }
    }

    private void torso(Vector3d pelvis, Vector3d waist, Vector3d neck, Quaterniond hips, Quaterniond ribs) {
        Vector3d side = hips.transform(v(1, 0, 0)).add(ribs.transform(v(1, 0, 0))).normalize();
        for (double e : new double[]{0, 0.25}) {
            Vector3d up = ribs.transform(v(0, 1, 0));
            Vector3d low = hips.transform(v(0, 1, 0));
            Vector3d[] top = ring(add(neck, up, e), ribs.transform(v(1, 0, 0)), ribs.transform(v(0, 0, 1)), -4 - e, 4 + e, 2 + e);
            Vector3d[] middle = bend(waist, side, ribs.transform(v(0, 0, 1)), hips.transform(v(0, 0, 1)), -4 - e, 4 + e, 2 + e);
            Vector3d[] bottom = ring(add(pelvis, low, -e), hips.transform(v(1, 0, 0)), hips.transform(v(0, 0, 1)), -4 - e, 4 + e, 2 + e);
            tube(new Vector3d[][]{top, middle, bottom}, new double[]{0, 6, 12}, 16, e == 0 ? 16 : 32, 8, 4, true);
        }
    }

    private void head(Vector3d neck, Quaterniond skull) {
        Vector3d side = skull.transform(v(1, 0, 0));
        Vector3d front = skull.transform(v(0, 0, 1));
        Vector3d up = skull.transform(v(0, 1, 0));
        for (double e : new double[]{0, 0.5}) {
            tube(new Vector3d[][]{ring(add(neck, up, 8 + e), side, front, -4 - e, 4 + e, 4 + e), ring(add(neck, up, -e), side, front, -4 - e, 4 + e, 4 + e)},
                    new double[]{0, 8}, e == 0 ? 0 : 32, 0, 8, 8, true);
        }
    }

    private void limb(Limb l, double above, double right, double left, int u, int v, int overU, int overV, int width) {
        for (double e : new double[]{0, 0.25}) {
            Vector3d[] top = ring(add(l.root, l.down, -above - e), l.side, l.front, right - e, left + e, 2 + e);
            Vector3d[] middle = bend(l.joint, l.side, l.front, l.lowFront, right - e, left + e, 2 + e);
            Vector3d[] bottom = ring(add(l.end, l.low, e), l.side, l.lowFront, right - e, left + e, 2 + e);
            tube(new Vector3d[][]{top, middle, bottom}, new double[]{0, 6, 12}, e == 0 ? u : overU, e == 0 ? v : overV, width, 4, true);
        }
    }

    private void arm(Limb l, boolean right) {
        int width = slim ? 3 : 4;
        limb(l, 1.6, -width / 2.0, width / 2.0, right ? 40 : 32, right ? 16 : 48, right ? 40 : 48, right ? 32 : 48, width);
    }

    private void leg(Limb l, boolean right) {
        limb(l, 0, -2, 2, right ? 0 : 16, right ? 16 : 48, 0, right ? 32 : 48, 4);
    }

    // ---- What they hold ----

    /** A box from a corner along three edges, u and v being its big face; every side shows its own part of the texture. */
    private void slab(Vector3d low, Vector3d x, Vector3d y, Vector3d z, double[] front, double[] back, double[] edge) {
        Vector3d a = low;
        Vector3d b = new Vector3d(low).add(x);
        Vector3d c = new Vector3d(b).add(y);
        Vector3d d = new Vector3d(low).add(y);
        Vector3d[] near = {new Vector3d(a).add(z), new Vector3d(b).add(z), new Vector3d(c).add(z), new Vector3d(d).add(z)};
        Vector3d[] far = {b, a, d, c};
        face(PROPS, near, front[0], front[3], front[2], front[1]);
        face(PROPS, far, back[0], back[3], back[2], back[1]);
        face(PROPS, new Vector3d[]{a, b, near[1], near[0]}, edge[0], edge[3], edge[2], edge[1]);
        face(PROPS, new Vector3d[]{b, c, near[2], near[1]}, edge[0], edge[3], edge[2], edge[1]);
        face(PROPS, new Vector3d[]{c, d, near[3], near[2]}, edge[0], edge[3], edge[2], edge[1]);
        face(PROPS, new Vector3d[]{d, a, near[0], near[3]}, edge[0], edge[3], edge[2], edge[1]);
    }

    private static final double[] COVER = {0, 0, 14, 18};
    private static final double[] LINING = {14, 0, 28, 18};
    private static final double[] PAGE_R = {28, 0, 40, 16};
    private static final double[] PAGE_L = {40, 0, 52, 16};
    private static final double[] PAPER_EDGE = {28, 18, 40, 20};
    private static final double[] LEATHER = {0, 20, 12, 21};
    private static final double[] CHALK = {14, 20, 20, 22};
    private static final double[] CHALK_END = {20, 20, 22, 22};

    private void chalk(Limb arm, Vector3d way, double size) {
        Vector3d hold = add(arm.end, arm.low, -1.4);
        Vector3d dir = way.normalize();
        chalkTip = add(hold, dir, 6);
        if (size < 0.02) {
            return;
        }
        Vector3d x = new Vector3d(dir).cross(arm.side).normalize().mul(1.7 * size);
        Vector3d y = new Vector3d(dir).cross(x).normalize().mul(1.7 * size);
        Vector3d z = new Vector3d(dir).mul(8 * size);
        Vector3d low = add(add(add(chalkTip, x, -0.5), y, -0.5), z, -1);
        Vector3d b = new Vector3d(low).add(x);
        Vector3d c = new Vector3d(b).add(y);
        Vector3d d = new Vector3d(low).add(y);
        Vector3d[] near = {low, b, c, d};
        for (int i = 0; i < 4; i++) {
            Vector3d p = near[i];
            Vector3d q = near[(i + 1) % 4];
            // Around the stick, with its bands across.
            face(PROPS, new Vector3d[]{p, new Vector3d(p).add(z), new Vector3d(q).add(z), q}, CHALK[0], CHALK[3], CHALK[2], CHALK[1]);
            face(PROPS, new Vector3d[]{q, new Vector3d(q).add(z), new Vector3d(p).add(z), p}, CHALK[0], CHALK[3], CHALK[2], CHALK[1]);
        }
        for (Vector3d at : new Vector3d[]{v(0, 0, 0), z}) {
            Vector3d[] cap = {new Vector3d(low).add(at), new Vector3d(b).add(at), new Vector3d(c).add(at), new Vector3d(d).add(at)};
            face(PROPS, at == z ? cap : new Vector3d[]{cap[3], cap[2], cap[1], cap[0]}, CHALK_END[0], CHALK_END[3], CHALK_END[2], CHALK_END[1]);
        }
    }

    private void book(Vector3d at, Quaterniond turn, double size, double fold) {
        Vector3d top = turn.transform(v(0, 0, 1));
        for (int side = -1; side <= 1; side += 2) {
            // From the spine to the edge of this cover, and off its pages.
            Vector3d wide = turn.transform(v(side * Math.cos(fold), Math.sin(fold), 0));
            Vector3d off = turn.transform(v(-side * Math.sin(fold), Math.cos(fold), 0));
            Vector3d hinge = add(at, turn.transform(v(side, 0, 0)), 0.75 * size);
            half(hinge, wide, off, top, size, side < 0);
        }
        Vector3d x = turn.transform(v(1, 0, 0));
        Vector3d y = turn.transform(v(0, 1, 0));
        slab(add(add(add(at, x, -0.95 * size), top, -4.5 * size), y, -0.5 * size), new Vector3d(x).mul(1.9 * size), new Vector3d(top).mul(9 * size), new Vector3d(y).mul(0.5 * size),
                LEATHER, LEATHER, LEATHER);
        for (double page : pages) {
            leaf(at, turn, size, fold, page);
        }
    }

    private void half(Vector3d hinge, Vector3d wide, Vector3d off, Vector3d top, double s, boolean right) {
        // Seen from the pages with the top of the book up, the right half begins at the hinge and the left half ends there.
        Vector3d x = new Vector3d(wide).mul((right ? 1 : -1) * 7 * s);
        Vector3d low = add(add(hinge, top, -4.5 * s), off, -0.5 * s);
        Vector3d from = right ? low : new Vector3d(low).sub(x);
        slab(from, x, new Vector3d(top).mul(9 * s), new Vector3d(off).mul(0.5 * s), LINING, COVER, LEATHER);
        Vector3d px = new Vector3d(wide).mul((right ? 1 : -1) * 6.3 * s);
        Vector3d inner = add(hinge, top, -4.1 * s);
        slab(right ? inner : new Vector3d(inner).sub(px), px, new Vector3d(top).mul(8.2 * s), new Vector3d(off).mul(0.8 * s), right ? PAGE_R : PAGE_L, PAGE_R, PAPER_EDGE);
    }

    /** One page on its way over, bent by the air. */
    private void leaf(Vector3d at, Quaterniond turn, double s, double fold, double page) {
        double angle = fold + (Math.PI - 2 * fold) * page;
        double curl = 1.1 * Math.sin(page * Math.PI) * (page < 0.5 ? 1 : 0.6);
        Vector3d top = turn.transform(v(0, 0, 1));
        Vector3d here = add(at, turn.transform(v(0, 1, 0)), 0.8 * s);
        int parts = 5;
        for (int i = 0; i < parts; i++) {
            double bent = angle - curl * (i / (double) (parts - 1) - 0.35);
            // The right side of the reader is -x.
            Vector3d dir = turn.transform(v(-Math.cos(bent), Math.sin(bent), 0));
            Vector3d next = add(here, dir, 6.2 * s / parts);
            Vector3d[] quad = {add(here, top, -4 * s), add(next, top, -4 * s), add(next, top, 4 * s), add(here, top, 4 * s)};
            double u0 = i * 12.0 / parts;
            double u1 = (i + 1) * 12.0 / parts;
            face(PROPS, quad, PAGE_R[0] + u0, 16, PAGE_R[0] + u1, 0);
            face(PROPS, new Vector3d[]{quad[1], quad[0], quad[3], quad[2]}, PAGE_L[2] - u1, 16, PAGE_L[2] - u0, 0);
            here = next;
        }
    }
}
