package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.Arrays;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Finds the place for Lumbridge Castle on a world's map: the one closest to the origin where a side of the square follows the bank of
 * the Lum. It only asks the map, on which the river has the same width everywhere, and never the terrain. So the place depends
 * on the seed alone, and no data pack moves it.
 */
final class LumbridgeSites {
    /** Everything here is measured in steps of so many blocks. */
    private static final int STEP = 4;
    private static final int HALF = LumbridgeSite.HALF / STEP;
    private static final int EDGE = 2 * HALF + 1;
    /** How far from the origin the middle may be. Every map's Lum passes closer than that. */
    private static final int REACH = 1200 / STEP;
    /** Closer to the middle of the Lum than so many blocks, the ground on the map is under water. The shore is some 2 blocks farther out. */
    private static final double SHORE = 33;
    /** The middle of the side is this close to that, or nobody looks any closer. */
    private static final double SHORE_NEAR = 12;
    /** The shore is looked for from so many steps behind the side to so many before it. */
    private static final int BEHIND = 4;
    private static final int BEFORE = 6;
    /** With this many steps of water before the shore, all of them outside of the square, there is a river left. */
    private static final int WATER = 6;
    /** What {@link #gap} says where there is no such river. It is more than any place may have. */
    private static final int NO_RIVER = BEFORE + 1;
    /** What is looked at beyond the farthest middle: half the square and the river before it. */
    private static final int MARGIN = HALF + BEFORE + WATER;
    private static final int SIZE = 2 * (REACH + MARGIN) + 1;
    /** The square and the land for so many steps around it are Misthalin's own. */
    private static final int AROUND = 10;
    /** That is looked at in so many places from the middle to each side. */
    private static final int LOOKS = 3;
    /** How far the shore may be from any place on the side, in steps. If no place will do, less good ones may. */
    private static final int[] FITS = {2, 3, 4, BEFORE};
    /** A place may be so many blocks farther away for a shore that is one block closer to the side: on average, and where it is the farthest. */
    private static final double MEAN_WEIGHT = 10;
    private static final double WORST_WEIGHT = 4;
    /** If no place is good, water in the square counts for more than all else, and other land for more than the way to the river. */
    private static final double FARTHEST_OFF = 1000;
    private static final double FOREIGN = MEAN_WEIGHT * FARTHEST_OFF + 2 * REACH * STEP;
    private static final double FLOODED = 2 * FOREIGN;
    /** Between the middle and the origin, so that the square's surroundings end before those of the place where people arrive. */
    private static final int ARRIVAL = (LumbridgeSite.HALF + 2 * LumbridgeSite.APRON + 16) / STEP;

    private final GielinorAtlas atlas;
    /** Blocks to the middle of the Lum. NaN where nobody has asked yet. */
    private final float[] lum = new float[SIZE * SIZE];
    private @Nullable LumbridgeSite best;
    private double least = Double.MAX_VALUE;

    static {
        if (LumbridgeSite.HALF % STEP != 0) {
            throw new IllegalStateException("half the square's width has to be a multiple of " + STEP + ": " + LumbridgeSite.HALF);
        }
    }

    private LumbridgeSites(GielinorAtlas atlas) {
        this.atlas = atlas;
        Arrays.fill(lum, Float.NaN);
    }

    static LumbridgeSite plan(GielinorAtlas atlas) {
        LumbridgeSites sites = new LumbridgeSites(atlas);
        for (int i = 0; i < 2 * FITS.length && sites.best == null; i++) {
            // First on good land only, then on any.
            sites.search(FITS[i % FITS.length], i < FITS.length);
        }
        if (sites.best != null) {
            return sites.best;
        }
        LumbridgeSite site = sites.fallback();
        WildycraftMod.LOGGER.error("The Lum has no good bank for Lumbridge Castle on the map {}, so its ground is at {}", atlas.seed(), site);
        return site;
    }

    /**
     * The least bad place, if none is good: dry land before any other, then Misthalin's, then where a side is close to the shore and looks at the
     * river, and then the closest to the origin. Just next to where people arrive if there is no Lum at all. No known map needs this. But nobody
     * can play in a world whose terrain fails.
     */
    private LumbridgeSite fallback() {
        outwards(this::placeAnyhow);
        return best == null ? new LumbridgeSite(ARRIVAL * STEP, 0, Direction.NORTH) : best;
    }

    private void placeAnyhow(int x, int z) {
        double away = STEP * Math.sqrt((double) x * x + (double) z * z);
        int far = HALF + WATER;
        for (int side = 0; side < 4 && away < least; side++) {
            Direction river = Direction.from2DDataValue(side);
            double off = Math.abs(lum(x + HALF * river.getStepX(), z + HALF * river.getStepZ()) - SHORE)
                    + Math.max(0, lum(x + far * river.getStepX(), z + far * river.getStepZ()) - SHORE);
            double cost = away + MEAN_WEIGHT * Math.min(off, FARTHEST_OFF);
            // The map is only asked about land that may still win.
            cost += cost >= least || isDry(x, z, river) ? 0 : FLOODED;
            cost += cost >= least || isMisthalin(x, z) ? 0 : FOREIGN;
            if (cost < least && off < Double.POSITIVE_INFINITY) {
                least = cost;
                best = new LumbridgeSite(x * STEP, z * STEP, river);
            }
        }
    }

    private void search(int fit, boolean ownLand) {
        outwards((x, z) -> place(x, z, fit, ownLand));
    }

    /** Goes outwards from the origin, ring by ring, until no place farther out can be better. */
    private void outwards(Look look) {
        for (int ring = ARRIVAL; ring <= REACH && ring * STEP < least; ring++) {
            for (int i = -ring; i < ring; i++) {
                look.at(i, -ring);
                look.at(ring, i);
                look.at(-i, ring);
                look.at(-ring, -i);
            }
        }
    }

    /** What to do at a place, given in steps. */
    private interface Look {
        void at(int x, int z);
    }

    private void place(int x, int z, int fit, boolean ownLand) {
        double away = STEP * Math.sqrt((double) x * x + (double) z * z);
        if (away >= least) {
            return;
        }
        for (int side = 0; side < 4; side++) {
            Direction river = Direction.from2DDataValue(side);
            int mx = x + HALF * river.getStepX();
            int mz = z + HALF * river.getStepZ();
            if (!isNearShore(mx, mz)) {
                continue;
            }
            double cost = away + misfit(x, z, river, fit);
            if (cost < least && isDry(x, z, river) && (!ownLand || isMisthalin(x, z))) {
                least = cost;
                best = new LumbridgeSite(x * STEP, z * STEP, river);
            }
        }
    }

    private boolean isNearShore(int x, int z) {
        int place = (x + REACH + MARGIN) * SIZE + z + REACH + MARGIN;
        if (Float.isNaN(lum[place]) && atlas.toLumLowerBound(x * STEP, z * STEP) > SHORE + SHORE_NEAR) {
            return false;
        }
        return Math.abs(lum(x, z) - SHORE) <= SHORE_NEAR;
    }

    /** How badly a side of the square follows the shore, or infinity if it does not. */
    private double misfit(int x, int z, Direction river, int fit) {
        int sum = 0;
        int worst = 0;
        for (int i = 0; i < EDGE; i++) {
            int along = i - HALF;
            int gap = Math.abs(gap(x + HALF * river.getStepX() + along * river.getStepZ(),
                    z + HALF * river.getStepZ() + along * river.getStepX(), river));
            sum += gap;
            worst = Math.max(worst, gap);
            if (worst > fit) {
                return Double.POSITIVE_INFINITY;
            }
        }
        return STEP * (MEAN_WEIGHT * sum / EDGE + WORST_WEIGHT * worst);
    }

    /** How many steps before a place on the side the water begins, or behind it if negative. {@link #NO_RIVER} without a river. */
    private int gap(int x, int z, Direction river) {
        for (int step = -BEHIND; step <= BEFORE; step++) {
            if (lum(x + step * river.getStepX(), z + step * river.getStepZ()) < SHORE) {
                // Water in the square does not count, as the ground there and the apron before it fill it up.
                return isRiver(x, z, river, Math.max(step, 0)) ? step : NO_RIVER;
            }
        }
        return NO_RIVER;
    }

    /** Whether there is water all the way from so many steps before a place to {@link #WATER} steps farther. */
    private boolean isRiver(int x, int z, Direction river, int from) {
        for (int step = from; step <= from + WATER; step++) {
            if (lum(x + step * river.getStepX(), z + step * river.getStepZ()) >= SHORE) {
                return false;
            }
        }
        return true;
    }

    /** Whether there is no water in the square but along its side at the river. */
    private boolean isDry(int x, int z, Direction river) {
        for (int i = 0; i < EDGE * EDGE; i++) {
            int dx = i % EDGE - HALF;
            int dz = i / EDGE - HALF;
            int inside = HALF - dx * river.getStepX() - dz * river.getStepZ();
            if (inside > BEHIND && lum(x + dx, z + dz) < SHORE) {
                return false;
            }
        }
        return true;
    }

    private boolean isMisthalin(int x, int z) {
        int most = (HALF + AROUND) * STEP;
        for (int i = -LOOKS; i <= LOOKS; i++) {
            for (int j = -LOOKS; j <= LOOKS; j++) {
                if (!atlas.isMisthalin(x * STEP + i * most / LOOKS, z * STEP + j * most / LOOKS)) {
                    return false;
                }
            }
        }
        return true;
    }

    private float lum(int x, int z) {
        int place = (x + REACH + MARGIN) * SIZE + z + REACH + MARGIN;
        if (Float.isNaN(lum[place])) {
            lum[place] = (float) atlas.toLum(x * STEP, z * STEP);
        }
        return lum[place];
    }
}
