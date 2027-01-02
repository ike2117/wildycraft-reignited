package io.github.ike2117.wildycraft.world;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.jetbrains.annotations.Nullable;

/**
 * A stair of a lane. It is known by its quarters: a quarter is as high as the next step where that touches it, be it only at the corner. Two stairs
 * beside each other then always agree about the edge between them.
 */
public record VillageStair(Direction facing, StairsShape shape) {
    static final int NORTH_EAST = 1;
    static final int SOUTH_EAST = 2;
    static final int SOUTH_WEST = 4;
    static final int NORTH_WEST = 8;
    private static final int ALL = 15;
    private static final StairsShape[] SHAPES = StairsShape.values();
    /** Every stair there is, as one is asked for in each column of a lane that rises. */
    private static final VillageStair[] STAIRS = new VillageStair[4 * SHAPES.length];

    static {
        for (int i = 0; i < STAIRS.length; i++) {
            STAIRS[i] = new VillageStair(Direction.from2DDataValue(i / SHAPES.length), SHAPES[i % SHAPES.length]);
        }
    }

    /** The quarters on one side. */
    static int side(Direction way) {
        return switch (way) {
            case NORTH -> NORTH_EAST | NORTH_WEST;
            case EAST -> NORTH_EAST | SOUTH_EAST;
            case SOUTH -> SOUTH_EAST | SOUTH_WEST;
            case WEST -> SOUTH_WEST | NORTH_WEST;
            default -> throw new IllegalArgumentException("no side: " + way);
        };
    }

    /** Whether a stair can have these quarters high. Not none, all, or two that only touch at the middle. */
    static boolean isStair(int high) {
        return high != 0 && high != ALL && high != (NORTH_EAST | SOUTH_WEST) && high != (NORTH_WEST | SOUTH_EAST);
    }

    /** Whether one quarter is low, as where a slope turns inwards. */
    static boolean isInner(int high) {
        return Integer.bitCount(high) == 3;
    }

    /** Whether it can be made in two ways that look the same. */
    static boolean isCorner(int high) {
        return isStair(high) && !isStraight(high);
    }

    private static boolean isStraight(int high) {
        return Integer.bitCount(high) == 2;
    }

    /** The side that lies north or south, or else east or west, of a corner, or of a straight stair if it has that. */
    private static @Nullable Direction high(int high, Direction one, Direction other) {
        int most = isInner(high) ? 2 : 1;
        int ofOne = Integer.bitCount(high & side(one));
        int ofOther = Integer.bitCount(high & side(other));
        if (ofOne == ofOther) {
            return null;
        }
        return Math.max(ofOne, ofOther) < most ? null : ofOne > ofOther ? one : other;
    }

    /**
     * Which way a stair looks, or the first of the two that a corner can look. Null if there is none. Along the edge of a step, with the higher ground to the left, a
     * corner that looks its first way needs only the next stair to look its first way as well, and with the other one it is the stair before.
     */
    static @Nullable Direction usual(int high) {
        if (!isStair(high)) {
            return null;
        }
        Direction alongZ = high(high, Direction.NORTH, Direction.SOUTH);
        Direction alongX = high(high, Direction.EAST, Direction.WEST);
        if (alongZ == null || alongX == null) {
            return alongZ == null ? alongX : alongZ;
        }
        boolean isAlongXNext = alongZ.getClockWise() == alongX;
        return isAlongXNext == isInner(high) ? alongZ : alongX;
    }

    /** The other way that a corner can look. */
    static Direction other(int high) {
        Direction alongZ = high(high, Direction.NORTH, Direction.SOUTH);
        Direction other = usual(high) == alongZ ? high(high, Direction.EAST, Direction.WEST) : alongZ;
        if (other == null || !isCorner(high)) {
            throw new IllegalArgumentException("no corner: " + high);
        }
        return other;
    }

    /** The shape that a stair with these quarters has if it looks one way, which has to be one of its two. */
    static StairsShape shape(int high, Direction facing) {
        if (isStraight(high)) {
            return StairsShape.STRAIGHT;
        }
        boolean isInner = isInner(high);
        int left = side(facing.getCounterClockWise());
        if (Integer.bitCount(high & left) == (isInner ? 2 : 1)) {
            return isInner ? StairsShape.INNER_LEFT : StairsShape.OUTER_LEFT;
        }
        return isInner ? StairsShape.INNER_RIGHT : StairsShape.OUTER_RIGHT;
    }

    static VillageStair of(Direction facing, StairsShape shape) {
        return STAIRS[facing.get2DDataValue() * SHAPES.length + shape.ordinal()];
    }

    /**
     * The shape that the game gives a stair as soon as something beside it changes. Invariant (all versions, StairBlock.getStairsShape): it is an outer corner if the stair
     * it looks at looks aside, and else an inner one if the stair behind it does. Neither counts if a stair looks the same way as it on the side that the corner would end at.
     *
     * @param beside which way the stairs at the same height look, by {@link Direction#get2DDataValue} of the side they are on, or null
     */
    static StairsShape kept(Direction facing, @Nullable Direction[] beside) {
        Direction before = beside[facing.get2DDataValue()];
        if (before != null && before.getAxis() != facing.getAxis() && beside[before.getOpposite().get2DDataValue()] != facing) {
            return before == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        Direction behind = beside[facing.getOpposite().get2DDataValue()];
        if (behind != null && behind.getAxis() != facing.getAxis() && beside[behind.get2DDataValue()] != facing) {
            return behind == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    public BlockState on(BlockState stairs) {
        return stairs.setValue(StairBlock.FACING, facing).setValue(StairBlock.SHAPE, shape);
    }
}
