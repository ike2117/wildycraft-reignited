package io.github.ike2117.wildycraft.world;

import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import org.jetbrains.annotations.Nullable;

/**
 * A stair of a lane. It is known by its quarters: a quarter is as high as the next step where that touches it, be it only at the corner. Two stairs
 * beside each other then always agree about the edge between them.
 */
record VillageStair(Direction facing, StairsShape shape) {
    static final int NORTH_EAST = 1;
    static final int SOUTH_EAST = 2;
    static final int SOUTH_WEST = 4;
    static final int NORTH_WEST = 8;
    private static final int ALL = 15;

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

    /** Whether only one quarter is high. */
    static boolean isOuter(int high) {
        return Integer.bitCount(high) == 1;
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

    /** Which way a stair looks as long as nothing is known of those beside it: such corners suit the straight stairs and the corners that they usually meet. */
    static @Nullable Direction usual(int high) {
        if (!isStair(high)) {
            return null;
        }
        Direction alongZ = high(high, Direction.NORTH, Direction.SOUTH);
        Direction alongX = high(high, Direction.EAST, Direction.WEST);
        if (isInner(high)) {
            return alongZ;
        }
        return alongX == null ? alongZ : alongX;
    }

    /**
     * The stair with these quarters. A corner can be made in two ways that look the same. The game keeps the one whose neighbor looks the other way, and would
     * straighten the other as soon as something beside it changes.
     *
     * @param beside which way the stair at the same height to one side looks, or null
     */
    static @Nullable VillageStair of(int high, UnaryOperator<@Nullable Direction> beside) {
        Direction usual = usual(high);
        if (usual == null || isStraight(high)) {
            return usual == null ? null : new VillageStair(usual, StairsShape.STRAIGHT);
        }
        boolean isAlongZ = usual.getAxis() == Direction.Axis.Z;
        Direction other = isAlongZ ? high(high, Direction.EAST, Direction.WEST) : high(high, Direction.NORTH, Direction.SOUTH);
        if (other == null) {
            throw new IllegalStateException("no corner: " + high);
        }
        boolean isInner = isInner(high);
        return isKept(usual, other, isInner, beside) || !isKept(other, usual, isInner, beside) ? corner(usual, other, isInner) : corner(other, usual, isInner);
    }

    /**
     * Whether the game keeps a corner that looks one way, with its other high side aside of that. Invariant (all versions, StairBlock.getStairsShape): an outer corner
     * is one if the stair before it looks aside, unless the one across from that side looks the same way as itself. An inner corner is one if the stair behind it looks aside.
     */
    private static boolean isKept(Direction facing, Direction aside, boolean isInner, UnaryOperator<@Nullable Direction> beside) {
        if (isInner) {
            return beside.apply(facing.getOpposite()) == aside;
        }
        return beside.apply(facing) == aside && beside.apply(aside.getOpposite()) != facing;
    }

    private static VillageStair corner(Direction facing, Direction aside, boolean isInner) {
        if (aside == facing.getCounterClockWise()) {
            return new VillageStair(facing, isInner ? StairsShape.INNER_LEFT : StairsShape.OUTER_LEFT);
        }
        return new VillageStair(facing, isInner ? StairsShape.INNER_RIGHT : StairsShape.OUTER_RIGHT);
    }

    BlockState on(BlockState stairs) {
        return stairs.setValue(StairBlock.FACING, facing).setValue(StairBlock.SHAPE, shape);
    }
}
