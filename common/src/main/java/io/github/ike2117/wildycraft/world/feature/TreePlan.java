package io.github.ike2117.wildycraft.world.feature;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One tree or giant mushroom, drawn in a box of its own before any of it is placed. So the leaves can be told how far they
 * are from the wood, and a shape is only a few lines long. Positions count from the first block above the ground.
 */
final class TreePlan {
    /** No part is farther from the trunk than this along X or Z, so a tree never leaves the chunks beside its own. */
    static final int REACH = 7;
    private static final int WIDTH = 2 * REACH + 1;
    private static final int BELOW = 3;
    private static final int HEIGHT = 28;
    /** Leaves farther than this from wood would fall. */
    private static final int LIVING = 6;
    private static final int LIMB_STEPS = 24;

    private static final byte NONE = 0;
    private static final byte CROWN = 1;
    /** Wood along an axis: this plus the axis's ordinal. */
    private static final byte WOOD = 2;

    private final byte[] parts = new byte[WIDTH * WIDTH * HEIGHT];
    private final RandomSource random;

    TreePlan(RandomSource random) {
        this.random = random;
    }

    private static int index(int x, int y, int z) {
        boolean inside = Math.abs(x) <= REACH && Math.abs(z) <= REACH && y >= -BELOW && y < HEIGHT - BELOW;
        return inside ? ((y + BELOW) * WIDTH + z + REACH) * WIDTH + x + REACH : -1;
    }

    void wood(int x, int y, int z, Direction.Axis axis) {
        int index = index(x, y, z);
        if (index >= 0) {
            parts[index] = (byte) (WOOD + axis.ordinal());
        }
    }

    void post(int x, int from, int to, int z) {
        for (int y = from; y <= to; y++) {
            wood(x, y, z, Direction.Axis.Y);
        }
    }

    void crown(int x, int y, int z) {
        int index = index(x, y, z);
        if (index >= 0 && parts[index] == NONE) {
            parts[index] = CROWN;
        }
    }

    /** A root: wood that goes down until it meets the ground. */
    void root(int x, int top, int z) {
        post(x, -BELOW, top, z);
    }

    /** Roots to all four sides of a trunk that is so many blocks wide, some of them higher than others. */
    void roots(int width, int chance) {
        for (int side = 0; side < 4; side++) {
            for (int along = 0; along < width; along++) {
                if (random.nextInt(100) < chance) {
                    int out = side < 2 ? -1 : width;
                    root(side % 2 == 0 ? out : along, random.nextInt(4) == 0 ? 1 : 0, side % 2 == 0 ? along : out);
                }
            }
        }
    }

    /** Wood in a straight line, which lies along the axis it covers the most of. */
    void limb(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        double dx = toX - fromX;
        double dy = toY - fromY;
        double dz = toZ - fromZ;
        int steps = Mth.clamp(Mth.ceil(Math.max(Math.abs(dy), Math.max(Math.abs(dx), Math.abs(dz)))), 1, LIMB_STEPS);
        Direction.Axis axis = Math.abs(dy) >= Math.max(Math.abs(dx), Math.abs(dz)) ? Direction.Axis.Y
                : Math.abs(dx) >= Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z;
        int lastY = Mth.floor(fromY + 0.5);
        int lastZ = Mth.floor(fromZ + 0.5);
        for (int i = 0; i <= steps; i++) {
            double part = (double) i / steps;
            int x = Mth.floor(fromX + dx * part + 0.5);
            int y = Mth.floor(fromY + dy * part + 0.5);
            int z = Mth.floor(fromZ + dz * part + 0.5);
            // One axis at a time, so that no two blocks only touch at an edge.
            wood(x, lastY, lastZ, axis);
            wood(x, lastY, z, axis);
            wood(x, y, z, axis);
            lastY = y;
            lastZ = z;
        }
    }

    /** A level disc of crown with a hole of the inner radius. In the last half block, some of it is missing by chance. */
    void ring(double middleX, int y, double middleZ, double inner, double outer, double ragged) {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double distance = Math.sqrt(Mth.square(x - middleX) + Mth.square(z - middleZ));
                if (distance <= outer && distance >= inner && (distance < outer - 0.6 || random.nextDouble() >= ragged)) {
                    crown(x, y, z);
                }
            }
        }
    }

    void disc(double middleX, int y, double middleZ, double radius, double ragged) {
        ring(middleX, y, middleZ, 0, radius, ragged);
    }

    /** Places the tree, or does nothing and returns false if its trunk has no room. */
    boolean build(WorldGenLevel level, BlockPos origin, BlockState wood, BlockState crown) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = 0; y < HEIGHT - BELOW; y++) {
            if (parts[index(0, y, 0)] >= WOOD && !isFree(level.getBlockState(pos.setWithOffset(origin, 0, y, 0)))) {
                return false;
            }
        }
        boolean leaves = crown.hasProperty(LeavesBlock.DISTANCE);
        byte[] distances = leaves ? distances() : null;
        for (int index = 0; index < parts.length; index++) {
            if (parts[index] != NONE) {
                pos.setWithOffset(origin, index % WIDTH - REACH, index / (WIDTH * WIDTH) - BELOW, index / WIDTH % WIDTH - REACH);
                boolean isCrown = parts[index] == CROWN;
                BlockState state = !isCrown ? wood(wood, parts[index]) : leaves ? leaf(crown, distances[index]) : crown;
                place(level, pos, state, isCrown);
            }
        }
        return true;
    }

    private static void place(WorldGenLevel level, BlockPos pos, BlockState state, boolean crown) {
        BlockState old = level.getBlockState(pos);
        if (old.isAir() || !crown && isFree(old) || crown && old.canBeReplaced() && old.getFluidState().isEmpty()) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }

    private static boolean isFree(BlockState state) {
        return state.isAir() || state.canBeReplaced() || state.getBlock() instanceof LeavesBlock;
    }

    private static BlockState wood(BlockState wood, byte part) {
        Direction.Axis axis = Direction.Axis.values()[part - WOOD];
        return wood.hasProperty(RotatedPillarBlock.AXIS) ? wood.setValue(RotatedPillarBlock.AXIS, axis) : wood;
    }

    private static BlockState leaf(BlockState leaves, int distance) {
        return leaves.setValue(LeavesBlock.DISTANCE, Math.min(distance, LeavesBlock.DECAY_DISTANCE))
                .setValue(LeavesBlock.PERSISTENT, distance > LIVING);
    }

    /** How many blocks each leaf is from the closest wood, by way of other leaves. */
    private byte[] distances() {
        byte[] distances = new byte[parts.length];
        Arrays.fill(distances, (byte) (LIVING + 1));
        for (int i = 0; i < parts.length; i++) {
            distances[i] = parts[i] >= WOOD ? 0 : distances[i];
        }
        for (int step = 1; step <= LIVING; step++) {
            for (int i = 0; i < parts.length; i++) {
                if (parts[i] == CROWN && distances[i] > step && touches(distances, i, step - 1)) {
                    distances[i] = (byte) step;
                }
            }
        }
        return distances;
    }

    private static boolean touches(byte[] distances, int index, int distance) {
        int x = index % WIDTH;
        int z = index / WIDTH % WIDTH;
        int y = index / (WIDTH * WIDTH);
        return x > 0 && distances[index - 1] == distance || x < WIDTH - 1 && distances[index + 1] == distance
                || z > 0 && distances[index - WIDTH] == distance || z < WIDTH - 1 && distances[index + WIDTH] == distance
                || y > 0 && distances[index - WIDTH * WIDTH] == distance
                || y < HEIGHT - 1 && distances[index + WIDTH * WIDTH] == distance;
    }
}
