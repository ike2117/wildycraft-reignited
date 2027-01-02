package io.github.ike2117.wildycraft.world;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of lanes on a square of land. It knows nothing of the world, so that any land can be tried.
 *
 * <p>A lane rises by one block from column to column at most, also to those at its corners. Where the land rises by more, the columns before that are
 * raised, and dips are filled up. Wherever a lane then rises by one, a {@link VillageStair} lies, whose high quarters are as high as the next column.
 *
 * <p>Which way the corners look is up to {@link VillageCorners}.
 *
 * <p>The edge of the square is no lane, and what is close to it is not known for sure: a column counts as far as {@link #LONGEST} columns away for the height, which is then right in all
 * of a chunk, and up to 14 more for which way a corner looks, if so many corners lie in a row. That is beyond the land that is known only if a lane is raised from far away right at
 * the edge of a chunk, beside such a row. The game may then straighten a corner there.
 */
public final class VillageSteps {
    /** So many columns before a rise are raised at most. */
    static final int LONGEST = 12;
    private static final int SIDES = 4;

    private final int side;
    /** From a column to those beside it, by {@link Direction#get2DDataValue}. */
    private final int[] beside = new int[SIDES];
    private final boolean[] isLane;
    /** The first free block over what a lane is raised to. */
    private final int[] raised;
    /** Which quarters of the stair in a column are high, or 0 if there is none. */
    private final byte[] high;
    private final VillageCorners corners;

    /**
     * @param side how many columns the square is long and wide. Columns are counted row by row.
     * @param land the first free block over the land in each column
     */
    public VillageSteps(int side, boolean[] isLane, int[] land) {
        if (isLane.length != side * side || land.length != side * side) {
            throw new IllegalArgumentException("not " + side + " x " + side + " columns");
        }
        this.side = side;
        this.isLane = isLane.clone();
        for (int way = 0; way < SIDES; way++) {
            Direction to = Direction.from2DDataValue(way);
            beside[way] = to.getStepX() + to.getStepZ() * side;
        }
        raised = land.clone();
        high = new byte[side * side];
        raise();
        for (int i = 0; i < side * side; i++) {
            boolean isInside = i >= side && i < side * (side - 1) && i % side > 0 && i % side < side - 1;
            int quarters = isInside && this.isLane[i] ? quarters(raised, i) : 0;
            high[i] = (byte) (VillageStair.isStair(quarters) ? quarters : 0);
        }
        corners = new VillageCorners(side, beside, raised, high);
    }

    // ---- Heights ----

    /** Each round goes one column farther from where the land rises. */
    private void raise() {
        int[] before = new int[raised.length];
        boolean isRaised = true;
        for (int round = 0; round < LONGEST && isRaised; round++) {
            System.arraycopy(raised, 0, before, 0, raised.length);
            isRaised = raiseBeside(before);
        }
    }

    private boolean raiseBeside(int[] before) {
        boolean isRaised = false;
        for (int z = 1; z < side - 1; z++) {
            for (int x = 1; x < side - 1; x++) {
                int i = z * side + x;
                if (isLane[i]) {
                    int high = quarters(before, i);
                    // What no stair fits into is a dip, and filled up.
                    raised[i] = Math.max(highestBeside(before, i) - 1, before[i] + (high == 0 || VillageStair.isStair(high) && !isBetween(before, i) ? 0 : 1));
                    isRaised |= raised[i] != before[i];
                }
            }
        }
        return isRaised;
    }

    /** Whether the lane is higher on two sides across from each other. */
    private boolean isBetween(int[] heights, int i) {
        return isHigher(heights, i, i - 1) && isHigher(heights, i, i + 1) || isHigher(heights, i, i - side) && isHigher(heights, i, i + side);
    }

    /** The highest of a column and the 8 around it, as far as the lane leads there. So steps down a slope that is aslant hang together. */
    private int highestBeside(int[] heights, int i) {
        int highest = heights[i];
        for (int next : beside) {
            highest = isLane[i + next] ? Math.max(highest, heights[i + next]) : highest;
        }
        for (int alongZ = -side; alongZ <= side; alongZ += 2 * side) {
            for (int alongX = -1; alongX <= 1; alongX += 2) {
                highest = isJoined(i, alongX, alongZ) ? Math.max(highest, heights[i + alongX + alongZ]) : highest;
            }
        }
        return highest;
    }

    /** Whether one can get to a column at the corner over one of the two between. */
    private boolean isJoined(int i, int alongX, int alongZ) {
        return isLane[i + alongX + alongZ] && (isLane[i + alongX] || isLane[i + alongZ]);
    }

    private boolean isHigher(int[] heights, int from, int to) {
        return isLane[to] && heights[to] > heights[from];
    }

    /** Which quarters of a column touch a higher one. See {@link VillageStair}. */
    private int quarters(int[] heights, int i) {
        return quarter(heights, i, 1, -side, VillageStair.NORTH_EAST) | quarter(heights, i, 1, side, VillageStair.SOUTH_EAST)
                | quarter(heights, i, -1, side, VillageStair.SOUTH_WEST) | quarter(heights, i, -1, -side, VillageStair.NORTH_WEST);
    }

    private int quarter(int[] heights, int i, int alongX, int alongZ, int quarter) {
        boolean isHigh = isHigher(heights, i, i + alongX) || isHigher(heights, i, i + alongZ)
                || isJoined(i, alongX, alongZ) && isHigher(heights, i, i + alongX + alongZ);
        return isHigh ? quarter : 0;
    }

    /** The first free block over the lane without its stair, or over the land where no lane is. */
    public int raised(int i) {
        return raised[i];
    }

    boolean hasStair(int i) {
        return high[i] != 0;
    }

    /** The stair in a column, or null if the lane is level there. */
    public @Nullable VillageStair stair(int i) {
        Direction way = corners.facing(i);
        return way == null ? null : VillageStair.of(way, VillageStair.shape(high[i], way));
    }
}
