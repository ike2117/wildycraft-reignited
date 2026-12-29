package io.github.ike2117.wildycraft.client.teleport;

import io.github.ike2117.wildycraft.client.teleport.HomeFigure.Limb;
import io.github.ike2117.wildycraft.client.teleport.HomeFigure.Pose;
import org.joml.Vector3d;

/** Draws the book and the chalk that a player holds. All lengths are skin pixels until the corners go to the canvas. */
final class HomeProps {
    /** Parts of props.png: left, top, right and bottom. */
    private static final double[] COVER = {0, 0, 14, 18};
    private static final double[] LINING = {14, 0, 28, 18};
    private static final double[] PAGE_R = {28, 0, 40, 16};
    private static final double[] PAGE_L = {40, 0, 52, 16};
    private static final double[] PAPER_EDGE = {28, 18, 40, 20};
    private static final double[] LEATHER = {0, 20, 12, 21};
    private static final double[] CHALK = {14, 20, 20, 22};
    private static final double[] CHALK_END = {20, 20, 22, 22};
    private static final double[] AROUND_X = {0, 1, 1, 0, 0};
    private static final double[] AROUND_Y = {0, 0, 1, 1, 0};
    private static final int LEAF_PARTS = 5;
    private static final double SMALLEST = 0.02;

    private final HomeFigure figure;
    private final HomeCanvas canvas;
    private final Vector3d a = new Vector3d();
    private final Vector3d b = new Vector3d();
    private final Vector3d c = new Vector3d();
    private final Vector3d d = new Vector3d();
    private final Vector3d low = new Vector3d();
    private final Vector3d x = new Vector3d();
    private final Vector3d y = new Vector3d();
    private final Vector3d z = new Vector3d();
    private final Vector3d wide = new Vector3d();
    private final Vector3d off = new Vector3d();
    private final Vector3d top = new Vector3d();
    private final Vector3d hinge = new Vector3d();
    private final Vector3d next = new Vector3d();

    HomeProps(HomeFigure figure, HomeCanvas canvas) {
        this.figure = figure;
        this.canvas = canvas;
    }

    void draw() {
        double size = figure.get(Pose.CHALK_SIZE);
        if (size > SMALLEST) {
            chalk(figure.writing(), size);
        }
        size = figure.get(Pose.BOOK_SIZE);
        if (size > SMALLEST) {
            book(size);
        }
    }

    /** A corner of the box that starts at {@code low} and has the edges x, y and z. */
    private Vector3d corner(Vector3d to, double fx, double fy, double fz) {
        to.set(low).fma(fx, x).fma(fy, y).fma(fz, z);
        return figure.place(to, to);
    }

    private void face(double[] part) {
        canvas.face(a, b, c, d, part[0], part[1], part[2], part[3]);
    }

    private void chalk(Limb hand, double size) {
        z.set(figure.chalkWay).mul(8 * size);
        x.set(figure.chalkWay).cross(hand.side).normalize().mul(1.7 * size);
        y.set(figure.chalkWay).cross(x).normalize().mul(1.7 * size);
        low.set(figure.chalkTip).fma(-0.5, x).fma(-0.5, y).sub(z);
        for (int i = 0; i < 4; i++) {
            double px = AROUND_X[i];
            double py = AROUND_Y[i];
            double qx = AROUND_X[i + 1];
            double qy = AROUND_Y[i + 1];
            // Around the stick, with its bands across. Only the one of the two that faces the camera is drawn.
            corner(a, px, py, 0);
            corner(b, px, py, 1);
            corner(c, qx, qy, 1);
            corner(d, qx, qy, 0);
            face(CHALK);
            corner(a, qx, qy, 0);
            corner(b, qx, qy, 1);
            corner(c, px, py, 1);
            corner(d, px, py, 0);
            face(CHALK);
        }
        cap(1, false);
        cap(0, true);
    }

    private void cap(double at, boolean turned) {
        corner(turned ? d : a, 0, 0, at);
        corner(turned ? c : b, 1, 0, at);
        corner(turned ? b : c, 1, 1, at);
        corner(turned ? a : d, 0, 1, at);
        face(CHALK_END);
    }

    /** The box that starts at {@code low}. Its big faces are the ones across z. */
    private void slab(double[] front, double[] back, double[] edge) {
        cap(1, front);
        corner(a, 1, 0, 0);
        corner(b, 0, 0, 0);
        corner(c, 0, 1, 0);
        corner(d, 1, 1, 0);
        face(back);
        for (int i = 0; i < 4; i++) {
            corner(a, AROUND_X[i], AROUND_Y[i], 0);
            corner(b, AROUND_X[i + 1], AROUND_Y[i + 1], 0);
            corner(c, AROUND_X[i + 1], AROUND_Y[i + 1], 1);
            corner(d, AROUND_X[i], AROUND_Y[i], 1);
            face(edge);
        }
    }

    private void cap(double at, double[] part) {
        corner(a, 0, 0, at);
        corner(b, 1, 0, at);
        corner(c, 1, 1, at);
        corner(d, 0, 1, at);
        face(part);
    }

    private void book(double size) {
        double fold = figure.fold();
        for (int side = -1; side <= 1; side += 2) {
            half(side, size, fold);
        }
        figure.bookTurn.transform(top.set(0, 0, 1));
        figure.bookTurn.transform(x.set(1.9 * size, 0, 0));
        figure.bookTurn.transform(z.set(0, 0.5 * size, 0));
        y.set(top).mul(9 * size);
        low.set(figure.book).fma(-0.5, x).fma(-4.5 * size, top).sub(z);
        // Its x, y and z would make a box inside out, so x runs the other way.
        low.add(x);
        x.negate();
        slab(LEATHER, LEATHER, LEATHER);
        for (int i = 0; i < HomeFigure.PAGES; i++) {
            double page = figure.page(i);
            if (page > 0 && page < 1) {
                leaf(size, fold, page);
            }
        }
    }

    /** One cover with the pages that lie on it. */
    private void half(int side, double size, double fold) {
        // From the spine to the edge of this cover, and off its pages.
        figure.bookTurn.transform(wide.set(side * Math.cos(fold), Math.sin(fold), 0));
        figure.bookTurn.transform(off.set(-side * Math.sin(fold), Math.cos(fold), 0));
        figure.bookTurn.transform(top.set(0, 0, 1));
        figure.bookTurn.transform(hinge.set(0.75 * size * side, 0, 0)).add(figure.book);
        // Seen from the pages with the top of the book up, the right half begins at the hinge and the left half ends there.
        boolean right = side < 0;
        x.set(wide).mul((right ? 1 : -1) * 7 * size);
        y.set(top).mul(9 * size);
        z.set(off).mul(0.5 * size);
        low.set(hinge).fma(-4.5 * size, top).sub(z);
        if (!right) {
            low.sub(x);
        }
        slab(LINING, COVER, LEATHER);
        x.set(wide).mul((right ? 1 : -1) * 6.3 * size);
        y.set(top).mul(8.2 * size);
        z.set(off).mul(0.8 * size);
        low.set(hinge).fma(-4.1 * size, top);
        if (!right) {
            low.sub(x);
        }
        slab(right ? PAGE_R : PAGE_L, PAGE_R, PAPER_EDGE);
    }

    /** One page on its way over, bent by the air. */
    private void leaf(double size, double fold, double page) {
        double angle = fold + (Math.PI - 2 * fold) * page;
        double curl = 1.1 * Math.sin(page * Math.PI) * (page < 0.5 ? 1 : 0.6);
        figure.bookTurn.transform(top.set(0, 0, 4 * size));
        figure.bookTurn.transform(low.set(0, 0.8 * size, 0)).add(figure.book);
        for (int i = 0; i < LEAF_PARTS; i++) {
            double bent = angle - curl * (i / (double) (LEAF_PARTS - 1) - 0.35);
            // The right side of the reader is -x.
            figure.bookTurn.transform(next.set(-Math.cos(bent), Math.sin(bent), 0)).mul(6.2 * size / LEAF_PARTS).add(low);
            figure.place(a.set(low).sub(top), a);
            figure.place(b.set(next).sub(top), b);
            figure.place(c.set(next).add(top), c);
            figure.place(d.set(low).add(top), d);
            double from = i * 12.0 / LEAF_PARTS;
            double to = (i + 1) * 12.0 / LEAF_PARTS;
            canvas.face(a, b, c, d, PAGE_R[0] + from, 0, PAGE_R[0] + to, 16);
            canvas.face(b, a, d, c, PAGE_L[2] - to, 0, PAGE_L[2] - from, 16);
            low.set(next);
        }
    }
}
