package io.github.ike2117.wildycraft.world;

import java.util.Arrays;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * Which way the stairs on a square of land look. Only a corner has a choice: it can be made in two ways that look the same, and the game keeps one only if the stairs
 * beside it look the right way. Those can be corners as well, so along the edge of a step any number of corners can depend on each other.
 *
 * <p>Nothing here follows such a row to its end, as two chunks that know different parts of it would then disagree. All corners are looked at together instead, in a fixed
 * number of rounds, and in each round one learns only from what was known around it in the round before. So what a corner looks like depends on the land around it alone,
 * and never on which is asked for first.
 * <ol>
 * <li>{@link #narrow}: a way is ruled out if the game would not keep some stair with it, whatever the others look like.
 * <li>{@link #chooseAll}: what is left open looks its first way, see {@link VillageStair#usual}. Along a whole row that goes together. Where it does not, as where two
 * steps touch, one corner looks the other way, and what follows from that is ruled out again.
 * <li>{@link #turn}: where no way is right for all, as on a lane that ends at a corner on both sides, corners are turned as long as fewer stairs are lost by it.
 * </ol>
 *
 * <p>From round to round, news gets about one column farther along a row, and so some 14 columns in all, which is about as far as the stairs around a chunk are known. That is
 * an estimate and not a proven bound, as some rounds look farther than one column. A row with more corners than that, whose far end forces all of them to look their other
 * way, loses one stair on the way: the game straightens it.
 */
final class VillageCorners {
    private static final int NARROWINGS = 4;
    private static final int TURNS = 6;
    private static final int SIDES = 4;
    /** Two for each stair beside one, bit by bit as {@link Direction#get2DDataValue}, and for itself, which is the last bit. */
    private static final int CHOICES = 1 << SIDES + 1;
    /** Which of the corners in and beside a column is turned first, if it makes no difference. So two stairs between the same two corners agree about them. */
    private static final int[] ORDER = {2, 1, 3, 0, SIDES};
    /** Which ways a stair can look: bit by bit {@link VillageStair#usual} and {@link VillageStair#other}. */
    private static final byte USUAL = 1;
    private static final byte OTHER = 2;
    private static final byte EITHER = USUAL | OTHER;

    private final int side;
    private final int[] beside;
    private final int[] raised;
    private final byte[] high;
    /** Which ways the stair in a column can look, and what that was before this round. */
    private final byte[] ways;
    private final byte[] before;
    private final boolean[] isBetter;
    private final @Nullable Direction[] around = new Direction[SIDES];

    /**
     * @param side how many columns the square is long and wide
     * @param beside from a column to those beside it, by {@link Direction#get2DDataValue}
     * @param raised how high the lane lies in each column
     * @param high the quarters of the stair in each column, or 0 if there is none, as nowhere at the edge of the square
     */
    VillageCorners(int side, int[] beside, int[] raised, byte[] high) {
        this.side = side;
        this.beside = beside;
        this.raised = raised;
        this.high = high;
        ways = new byte[high.length];
        before = new byte[high.length];
        isBetter = new boolean[high.length];
        for (int i = 0; i < high.length; i++) {
            ways[i] = VillageStair.isCorner(high[i]) ? EITHER : USUAL;
        }
        narrow();
        chooseAll();
        narrow();
        for (int i = 0; i < high.length; i++) {
            ways[i] = ways[i] == EITHER ? USUAL : ways[i];
        }
        boolean isTurned = true;
        for (int round = 0; round < TURNS && isTurned; round++) {
            isTurned = turn();
        }
    }

    /** Which way the stair in a column looks, or null if there is none. */
    @Nullable Direction facing(int i) {
        return facing(i, ways[i] == OTHER ? 1 : 0);
    }

    // ---- What has to be ----

    private void narrow() {
        boolean isNews = true;
        for (int round = 0; round < NARROWINGS && isNews; round++) {
            System.arraycopy(ways, 0, before, 0, ways.length);
            for (int i = 0; i < ways.length; i++) {
                if (isOpenAround(i)) {
                    narrowAround(i);
                }
            }
            isNews = !Arrays.equals(before, ways);
        }
    }

    /** Whether a stair lies in a column, and it or one beside it could still look two ways. */
    private boolean isOpenAround(int i) {
        if (high[i] == 0) {
            return false;
        }
        boolean isOpen = before[i] == EITHER;
        for (int way = 0; way < SIDES; way++) {
            isOpen |= counts(i, way) && before[column(i, way)] == EITHER;
        }
        return isOpen;
    }

    /** Rules out with which ways of the corners in and beside a column the game would not keep the stair in it. */
    private void narrowAround(int i) {
        // Which choices are part of one that keeps the stair, by the bits of CHOICES: where one can be 0, and where 1.
        int first = 0;
        int second = 0;
        for (int choices = 0; choices < CHOICES; choices++) {
            if (canBe(i, choices) && isKept(i, choices)) {
                first |= ~choices;
                second |= choices;
            }
        }
        if (first == 0) {
            // Nothing keeps it, as at the edge of some lanes, so that it has no say.
            return;
        }
        for (int each = 0; each <= SIDES; each++) {
            if (counts(i, each)) {
                int left = ways[column(i, each)] & ((first >> each & 1) * USUAL | (second >> each & 1) * OTHER);
                // Two stairs can need it to look different ways. One of them is lost then.
                ways[column(i, each)] = left == 0 ? USUAL : (byte) left;
            }
        }
    }

    /** Whether all stairs in and beside a column could look the way that is chosen for them. What is no stair has only one choice. */
    private boolean canBe(int i, int choices) {
        boolean canBe = true;
        for (int each = 0; each <= SIDES; each++) {
            int could = counts(i, each) ? before[column(i, each)] : USUAL;
            canBe &= (could >> (choices >> each & 1) & 1) != 0;
        }
        return canBe;
    }

    // ---- What can be chosen ----

    private void chooseAll() {
        System.arraycopy(ways, 0, before, 0, ways.length);
        for (int i = 0; i < ways.length; i++) {
            if (isOpenAround(i) && !isKept(i, chosen(i))) {
                choose(i);
            }
        }
    }

    /** Turns one corner in or beside a column so that the game keeps the stair in it: the one with which the fewest others are lost. */
    private void choose(int i) {
        int chosen = chosen(i);
        int best = -1;
        int fewest = Integer.MAX_VALUE;
        for (int each : ORDER) {
            int choices = chosen | 1 << each;
            if (choices == chosen || !canBe(i, choices) || !isKept(i, choices)) {
                continue;
            }
            int corner = column(i, each);
            byte was = before[corner];
            before[corner] = OTHER;
            int lost = lostAround(corner);
            before[corner] = was;
            if (lost < fewest) {
                fewest = lost;
                best = corner;
            }
        }
        if (best >= 0) {
            ways[best] = OTHER;
        }
    }

    /** The choices of a stair and those beside it, where all that are open look their first way. */
    private int chosen(int i) {
        int chosen = 0;
        for (int each = 0; each <= SIDES; each++) {
            chosen |= counts(i, each) && before[column(i, each)] == OTHER ? 1 << each : 0;
        }
        return chosen;
    }

    /** How many stairs in and beside a column the game would not keep. */
    private int lostAround(int i) {
        int lost = 0;
        for (int each = 0; each <= SIDES; each++) {
            int stair = column(i, each);
            lost += counts(i, each) && !isKept(stair, chosen(stair)) ? 1 : 0;
        }
        return lost;
    }

    // ---- What is lost ----

    /** Turns corners if that loses fewer stairs, or as many but has one more look its first way: so a loss moves along a row until it drops off the end. */
    private boolean turn() {
        System.arraycopy(ways, 0, before, 0, ways.length);
        for (int i = 0; i < ways.length; i++) {
            isBetter[i] = VillageStair.isCorner(high[i]) && isBetterTurned(i);
        }
        boolean isTurned = false;
        for (int i = 0; i < ways.length; i++) {
            if (isBetter[i] && isFirst(i)) {
                ways[i] ^= EITHER;
                isTurned = true;
            }
        }
        return isTurned;
    }

    private boolean isBetterTurned(int i) {
        int lost = lostAround(i);
        if (lost == 0) {
            return false;
        }
        before[i] ^= EITHER;
        int lostThen = lostAround(i);
        boolean isUsual = before[i] == USUAL;
        before[i] ^= EITHER;
        return lostThen < lost || lostThen == lost && isUsual;
    }

    /** Two corners with a stair beside both are never turned at once. */
    private boolean isFirst(int i) {
        int twoBack = i - 2 * side;
        return !isBetter[i - 1] && !isBetter[i - 2] && !isBetter[i - side - 1] && !isBetter[i - side] && !isBetter[i - side + 1] && (twoBack < 0 || !isBetter[twoBack]);
    }

    // ---- Stairs ----

    /** The column on one side, or for {@link #SIDES} the column itself. */
    private int column(int i, int each) {
        return each == SIDES ? i : i + beside[each];
    }

    /** Whether the stair in a column has one at the same height on a side. It always counts itself. */
    private boolean counts(int i, int each) {
        int column = column(i, each);
        return high[column] != 0 && raised[column] == raised[i];
    }

    private boolean isKept(int i, int choices) {
        for (int way = 0; way < SIDES; way++) {
            around[way] = counts(i, way) ? facing(column(i, way), choices >> way & 1) : null;
        }
        Direction looks = facing(i, choices >> SIDES);
        return looks != null && VillageStair.kept(looks, around) == VillageStair.shape(high[i], looks);
    }

    private @Nullable Direction facing(int i, int choice) {
        return choice == 0 ? VillageStair.usual(high[i]) : VillageStair.other(high[i]);
    }
}
