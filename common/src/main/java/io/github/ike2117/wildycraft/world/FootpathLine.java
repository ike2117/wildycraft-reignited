package io.github.ike2117.wildycraft.world;

import java.util.List;

/**
 * One footpath without its branches, as points a few blocks apart. Positions on it are blocks along the line from its first point.
 *
 * @param along   how far along each point is
 * @param spans   where it goes over water
 * @param from    where the path can first be seen, and {@code to} where it is last
 * @param fadeIn  over how many blocks it comes out of the grass at its first end. 0 for an end that something else begins at
 * @param fadeOut the same at its last end
 * @param isFork  whether it begins at another path, where something marks that
 */
record FootpathLine(double[] xs, double[] zs, double[] along, List<Span> spans, double from, double to, double fadeIn, double fadeOut,
                    boolean isFork) {
    /** Faint ends are harder to see, so the path counts as gone there. */
    static final double FAINT = 0.3;

    /** A crossing, and where on the line it begins and ends. */
    record Span(FootpathCrossing crossing, double start, double end) {
    }

    int count() {
        return xs.length;
    }

    double length() {
        return to - from;
    }

    /** A part of the same line. */
    FootpathLine between(double newFrom, double newTo, double newFadeIn, double newFadeOut) {
        List<Span> left = spans.stream().filter(span -> span.start() > newFrom && span.end() < newTo).toList();
        return new FootpathLine(xs, zs, along, left, newFrom, newTo, newFadeIn, newFadeOut, isFork);
    }

    FootpathLine asFork() {
        return new FootpathLine(xs, zs, along, spans, from, to, fadeIn, fadeOut, true);
    }

    /** How well trodden it is at a position: 1 mostly, and less and less to 0 at an end. */
    double strength(double position) {
        double first = fadeIn <= 0 ? position >= from ? 1 : 0 : GielinorClimate.smoothstep(0, fadeIn, position - from);
        double last = fadeOut <= 0 ? position <= to ? 1 : 0 : GielinorClimate.smoothstep(0, fadeOut, to - position);
        return Math.min(first, last);
    }

    boolean isShown(int point) {
        return along[point] >= from && along[point] <= to;
    }

    /** The point closest to a position on the line. */
    int pointAt(double position) {
        int low = 0;
        int high = along.length - 1;
        for (int i = 0; i < Integer.SIZE && low < high; i++) {
            int middle = (low + high) >>> 1;
            if (along[middle] < position) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low > 0 && position - along[low - 1] < along[low] - position ? low - 1 : low;
    }

    /** The point closest to a place. */
    int closest(double x, double z) {
        int closest = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < xs.length; i++) {
            double away = (xs[i] - x) * (xs[i] - x) + (zs[i] - z) * (zs[i] - z);
            if (away < least) {
                least = away;
                closest = i;
            }
        }
        return closest;
    }

    /** The way that it goes at a point, one block long. */
    double[] heading(int point) {
        int before = Math.max(0, point - 1);
        int after = Math.min(xs.length - 1, point + 1);
        double x = xs[after] - xs[before];
        double z = zs[after] - zs[before];
        double way = Math.max(1e-6, Math.hypot(x, z));
        return new double[] {x / way, z / way};
    }
}
