package io.github.ike2117.wildycraft.world;

import java.util.Arrays;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * The steps of lanes on a square of land. It knows nothing of the world, so that any land can be tried.
 *
 * <p>A lane rises by one block from column to column at most, also to those at its corners. Where the land rises by more, the columns before that are
 * raised, and dips are filled up. Wherever a lane then rises by one, a {@link VillageStair} lies, whose high quarters are as high as the next column.
 *
 * <p>A corner can be made in two ways that look the same, and the game keeps one only if the stairs beside it look the right way. Those can be corners as well. So
 * corners that touch, or that lie beside one straight stair which the game could bend because of them, are settled together. What they are depends on them alone, and not on which is asked for first.
 * Lanes are so narrow that no more than {@link #WIDEST} of them should be in a row. Larger groups are not settled, or chunks could disagree about them.
 *
 * <p>The edge of the square is no lane, and what is close to it is not known for sure: a column counts as far as {@link #LONGEST} columns away for the height, which is then right in all
 * of a chunk, and {@link #WIDEST} + 3 more for which way a corner looks. That is beyond the land that is known only if a lane is raised from 7 columns away or farther, right at
 * the edge of a chunk. The game may then straighten a corner there.
 */
public final class VillageSteps {
    /** So many columns before a rise are raised at most. */
    static final int LONGEST = 12;
    /** From the first to the last column of corners that are settled together. */
    private static final int WIDEST = 5;
    private static final int MOST = (WIDEST + 1) * (WIDEST + 1);
    private static final int SIDES = 4;
    /** Two for each stair beside one, and for itself. */
    private static final int CHOICES = 1 << SIDES + 1;

    private final int side;
    /** From a column to those beside it, by {@link Direction#get2DDataValue}. */
    private final int[] beside = new int[SIDES];
    private final boolean[] isLane;
    /** The first free block over what a lane is raised to. */
    private final int[] raised;
    /** Which quarters of the stair in a column are high, or 0 if there is none. */
    private final byte[] high;
    /** Which way corners look, or null as long as that is open. */
    private final @Nullable Direction[] facing;
    /** Corners that the game keeps neither way, as at the edge of some lanes. */
    private final boolean[] isLost;

    /** The corners that are settled together, and those that a guess about one of them has settled. */
    private final int[] group = new int[MOST];
    private int grouped;
    private final int[] settled = new int[MOST];
    private int settledCount;
    private final @Nullable Direction[] around = new Direction[SIDES];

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
        facing = new Direction[side * side];
        isLost = new boolean[side * side];
        raise();
        for (int i = 0; i < side * side; i++) {
            boolean isInside = i >= side && i < side * (side - 1) && i % side > 0 && i % side < side - 1;
            int quarters = isInside && this.isLane[i] ? quarters(raised, i) : 0;
            high[i] = (byte) (VillageStair.isStair(quarters) ? quarters : 0);
        }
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

    // ---- Stairs ----

    /** The stair in a column, or null if the lane is level there. */
    public @Nullable VillageStair stair(int i) {
        if (high[i] == 0) {
            return null;
        }
        if (VillageStair.isCorner(high[i]) && facing[i] == null) {
            settleAround(i);
        }
        Direction way = facing(i, 0);
        return way == null ? null : VillageStair.of(way, VillageStair.shape(high[i], way));
    }

    /** Which way the stair in a column looks. For a corner that is still open it is one of two. */
    private @Nullable Direction facing(int i, int choice) {
        return facing[i] == null ? either(i, choice) : facing[i];
    }

    /** One of the two ways that a corner can look, whether or not it is settled, or the only one of another stair. */
    private @Nullable Direction either(int i, int choice) {
        return choice == 1 && VillageStair.isCorner(high[i]) ? VillageStair.other(high[i]) : VillageStair.usual(high[i]);
    }

    private boolean isOpen(int i) {
        return facing[i] == null && VillageStair.isCorner(high[i]);
    }

    private boolean isLevel(int i, int other) {
        return high[other] != 0 && raised[other] == raised[i];
    }

    /** Settles a corner with all that it depends on, always in the same order. */
    private void settleAround(int first) {
        boolean isWhole = gather(first);
        Arrays.sort(group, 0, grouped);
        for (int each = 0; each < grouped; each++) {
            int i = group[each];
            if (!isWhole) {
                facing[i] = VillageStair.usual(high[i]);
            } else if (facing[i] == null) {
                settle(i);
            }
        }
    }

    /** Whether no more corners depend on each other than can be settled. */
    private boolean gather(int first) {
        grouped = 0;
        group[grouped++] = first;
        for (int each = 0; each < grouped; each++) {
            for (int way = 0; way < SIDES; way++) {
                int next = group[each] + beside[way];
                if (isLevel(group[each], next) && !gatherAt(next)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Adds a corner, or those beside a straight stair, if the game could bend that because of them. */
    private boolean gatherAt(int stair) {
        if (VillageStair.isCorner(high[stair])) {
            return add(stair);
        }
        if (isAlwaysKept(stair)) {
            return true;
        }
        boolean isWhole = true;
        for (int way = 0; way < SIDES && isWhole; way++) {
            int next = stair + beside[way];
            isWhole = !isLevel(stair, next) || !VillageStair.isCorner(high[next]) || add(next);
        }
        return isWhole;
    }

    private boolean add(int corner) {
        for (int each = 0; each < grouped; each++) {
            if (group[each] == corner) {
                return true;
            }
            if (Math.abs(group[each] % side - corner % side) > WIDEST || Math.abs(group[each] / side - corner / side) > WIDEST) {
                return false;
            }
        }
        group[grouped++] = corner;
        return true;
    }

    /** The first way that all others can follow. If there is none, the game will straighten a corner, however they are made. */
    private void settle(int i) {
        Direction usual = VillageStair.usual(high[i]);
        if (!follows(i, usual, false) && !follows(i, VillageStair.other(high[i]), false)) {
            follows(i, usual, true);
        }
    }

    /** Has a corner look one way, and then all those that are left only one way by that. Undoes it if one is left none, or else gives that one up. */
    private boolean follows(int i, @Nullable Direction way, boolean isForced) {
        settledCount = 0;
        settle(i, way);
        for (int each = 0; each < settledCount; each++) {
            if (!follow(settled[each], isForced)) {
                for (int back = 0; back < settledCount; back++) {
                    facing[settled[back]] = null;
                }
                return false;
            }
        }
        return true;
    }

    private void settle(int i, @Nullable Direction way) {
        facing[i] = way;
        settled[settledCount++] = i;
    }

    /** Looks at a corner that has just been settled and the stairs beside it. */
    private boolean follow(int i, boolean isForced) {
        boolean canBe = narrow(i, isForced);
        for (int way = 0; way < SIDES && canBe; way++) {
            int next = i + beside[way];
            canBe = !isLevel(i, next) || narrow(next, isForced);
        }
        return canBe;
    }

    /** Settles the corners in and beside a column that can only look one way if the game is to keep the stair there. */
    private boolean narrow(int i, boolean isForced) {
        if (isLost[i]) {
            return true;
        }
        if (!canBeKept(i)) {
            isLost[i] = isForced;
            return isForced;
        }
        narrowTo(i, i);
        for (int way = 0; way < SIDES; way++) {
            int next = i + beside[way];
            if (isLevel(i, next)) {
                narrowTo(i, next);
            }
        }
        return true;
    }

    private void narrowTo(int i, int corner) {
        if (!isOpen(corner)) {
            return;
        }
        Direction usual = VillageStair.usual(high[corner]);
        Direction other = VillageStair.other(high[corner]);
        facing[corner] = usual;
        boolean canBeUsual = canBeKept(i);
        facing[corner] = other;
        boolean canBeOther = canBeKept(i);
        facing[corner] = null;
        if (canBeUsual != canBeOther) {
            settle(corner, canBeUsual ? usual : other);
        }
    }

    /** Whether the game keeps the stair in a column, if the corners there and beside it that are still open look the right way. */
    private boolean canBeKept(int i) {
        for (int choices = 0; choices < CHOICES; choices++) {
            for (int way = 0; way < SIDES; way++) {
                int next = i + beside[way];
                around[way] = isLevel(i, next) ? facing(next, choices >> way & 1) : null;
            }
            if (isKept(i, facing(i, choices >> SIDES))) {
                return true;
            }
        }
        return false;
    }

    /** Whether the game keeps a straight stair whichever way the corners beside it look. What is settled already does not count, or the order would. */
    private boolean isAlwaysKept(int straight) {
        for (int choices = 0; choices < 1 << SIDES; choices++) {
            for (int way = 0; way < SIDES; way++) {
                int next = straight + beside[way];
                around[way] = isLevel(straight, next) ? either(next, choices >> way & 1) : null;
            }
            if (!isKept(straight, either(straight, 0))) {
                return false;
            }
        }
        return true;
    }

    private boolean isKept(int i, @Nullable Direction looks) {
        return looks != null && VillageStair.kept(looks, around) == VillageStair.shape(high[i], looks);
    }
}
