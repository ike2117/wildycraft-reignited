package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorLogBlock;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * One tree or giant mushroom, drawn in a box of its own before any of it is placed. Then it is fitted to the place: what has
 * no room there is left out, and with it all that would no longer hang together. So every leaf is close enough to the wood
 * to live as long as the tree stands, and falls after it. Positions count from the first block above the ground.
 */
final class TreePlan {
    /** No part is farther from the trunk than this along X or Z, so a tree never leaves the chunks beside its own. */
    static final int REACH = 7;
    private static final int WIDTH = 2 * REACH + 1;
    private static final int LAYER = WIDTH * WIDTH;
    /** How far down trunks and roots look for the ground. */
    private static final int BELOW = 3;
    private static final int HEIGHT = 28;
    /** Leaves farther than this from wood fall. */
    private static final int LIVING = LeavesBlock.DECAY_DISTANCE - 1;
    /** The caps of mushrooms only have to hang together. */
    private static final int CAP = 3 * REACH;
    private static final int LIMB_STEPS = 24;
    /** In percent: a tree that would lose more of its wood does not grow. */
    private static final int WHOLE = 75;
    /** To the sides, and down and up. */
    private static final int[] STEPS = {-1, 1, -WIDTH, WIDTH, -LAYER, LAYER};

    private static final byte NONE = 0;
    private static final byte CROWN = 1;
    /** A leaf of another tree, which is not touched but leads on to more of this one's. */
    private static final byte OTHER = 2;
    /** Wood along an axis: this plus the axis's ordinal. */
    private static final byte WOOD = 3;
    /** The same with its ends cut. */
    private static final byte CUT = 6;

    private static final byte ROOT = 1;
    private static final byte TRUNK = 2;
    /** A stem of its own beside the trunk, as a small mushroom has beside a large one. It is left out if it has no ground. */
    private static final byte SPROUT = 3;

    private final byte[] parts = new byte[LAYER * HEIGHT];
    /** The columns that have to reach the ground: a {@link #TRUNK}, or else the tree falls, a {@link #ROOT} or a {@link #SPROUT}. */
    private final byte[] feet = new byte[LAYER];
    /** Where a vine grows on the wood beside it: 1 plus the number of the side on which that is, or 0. */
    private final byte[] vines = new byte[LAYER * HEIGHT];
    private final RandomSource random;
    private Direction fallen = Direction.UP;
    private int fallenFrom;
    private int fallenLength;
    /** Whether this tree is one of a {@link GroveFeature grove}. See {@link #plant}. */
    private boolean inGrove;
    /** The sapling this tree grows from; null in the wild. See {@link #growUp}. */
    @Nullable
    private Block sapling;
    /** Whether pieces of wood that only touch at an edge hang together, as in vanilla's acacias. */
    private boolean slender;

    TreePlan(RandomSource random) {
        this.random = random;
        feet[foot(0, 0)] = TRUNK;
    }

    private static int foot(int x, int z) {
        return Math.abs(x) <= REACH && Math.abs(z) <= REACH ? (z + REACH) * WIDTH + x + REACH : -1;
    }

    private static int index(int x, int y, int z) {
        int foot = foot(x, z);
        return foot >= 0 && y >= -BELOW && y < HEIGHT - BELOW ? (y + BELOW) * LAYER + foot : -1;
    }

    void wood(int x, int y, int z, Direction.Axis axis) {
        set(x, y, z, WOOD, axis);
    }

    private void set(int x, int y, int z, byte kind, Direction.Axis axis) {
        int index = index(x, y, z);
        if (index >= 0) {
            parts[index] = (byte) (kind + axis.ordinal());
        }
    }

    void post(int x, int from, int to, int z) {
        for (int y = from; y <= to; y++) {
            wood(x, y, z, Direction.Axis.Y);
        }
    }

    /** A part of the trunk that starts at the ground. */
    void trunk(int x, int top, int z) {
        post(x, 0, top, z);
        feet[foot(x, z)] = TRUNK;
    }

    /** What is left of a trunk that broke off. */
    void stump(int top) {
        for (int y = 0; y <= top; y++) {
            set(0, y, 0, CUT, Direction.Axis.Y);
        }
    }

    /** A trunk that lies on the ground, one block from the stump and as far as the ground is level. */
    void fallen(Direction direction, int length) {
        fallen = direction;
        fallenFrom = 2;
        fallenLength = length;
    }

    /** Only a trunk that lies there, with both its ends broken off. */
    void lying(Direction direction, int length) {
        set(0, 0, 0, CUT, direction.getAxis());
        fallen = direction;
        fallenFrom = 1;
        fallenLength = length;
    }

    void crown(int x, int y, int z) {
        int index = index(x, y, z);
        if (index >= 0 && parts[index] == NONE) {
            parts[index] = CROWN;
        }
    }

    /** A root: wood that goes down until it meets the ground, and is left out if there is none close below. */
    void root(int x, int top, int z) {
        int foot = foot(x, z);
        if (foot >= 0) {
            post(x, 0, top, z);
            feet[foot] = feet[foot] == TRUNK ? TRUNK : ROOT;
        }
    }

    /** A small stem that stands on the ground by itself, up to a height of no more than 1. */
    void sprout(int x, int top, int z) {
        int foot = foot(x, z);
        if (foot >= 0 && feet[foot] == NONE) {
            post(x, 0, top, z);
            feet[foot] = SPROUT;
        }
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

    /** Roots in the shape of a cross: a thick foot of a trunk, highest in the middle of each side. */
    void foot(int top) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            root(side.getStepX(), Math.max(0, top - random.nextInt(2)), side.getStepZ());
        }
    }

    /** Roots in a whole disc. */
    void pad(double middleX, double middleZ, double radius) {
        for (int foot = 0; foot < LAYER; foot++) {
            int x = foot % WIDTH - REACH;
            int z = foot / WIDTH - REACH;
            if (Mth.square(x - middleX) + Mth.square(z - middleZ) <= radius * radius) {
                root(x, 0, z);
            }
        }
    }

    /** A vine that climbs one side of all wood between two heights, without a gap. */
    void vine(Direction side, int from, int to) {
        int step = side.getStepX() + side.getStepZ() * WIDTH;
        for (int index = (from + BELOW) * LAYER; index < Math.min((to + BELOW + 1) * LAYER, parts.length); index++) {
            int beside = parts[index] >= WOOD ? neighbor(index, step) : -1;
            if (beside >= 0 && parts[beside] < WOOD) {
                vines[beside] = (byte) (1 + side.getOpposite().get2DDataValue());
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

    /** The same one block thin: where the line bends, two blocks may touch at an edge only, but never at a corner. */
    void twig(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        slender = true;
        double wide = Math.max(Math.abs(toX - fromX), Math.abs(toZ - fromZ));
        int steps = Mth.clamp(Mth.ceil(Math.max(Math.abs(toY - fromY), wide)), 1, LIMB_STEPS);
        Direction.Axis axis = Math.abs(toY - fromY) >= wide ? Direction.Axis.Y
                : Math.abs(toX - fromX) >= wide ? Direction.Axis.X : Direction.Axis.Z;
        int lastX = Mth.floor(fromX + 0.5);
        int lastY = Mth.floor(fromY + 0.5);
        int lastZ = Mth.floor(fromZ + 0.5);
        for (int i = 0; i <= steps; i++) {
            double part = (double) i / steps;
            int x = Mth.floor(Mth.lerp(part, fromX, toX) + 0.5);
            int y = Mth.floor(Mth.lerp(part, fromY, toY) + 0.5);
            int z = Mth.floor(Mth.lerp(part, fromZ, toZ) + 0.5);
            if (x != lastX && y != lastY && z != lastZ) {
                wood(x, lastY, z, axis);
            }
            wood(x, y, z, axis);
            lastX = x;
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

    // ---- Placing ----

    /**
     * Places the tree as one of a grove. It looks at the ground only, and where it meets another tree, the {@link TreeMerge same
     * one} of the two always wins. So a grove looks the same in whatever order its chunks are finished.
     */
    boolean plant(WorldGenLevel level, BlockPos origin, BlockState wood, BlockState crown) {
        inGrove = true;
        return build(level, origin, wood, crown);
    }

    /**
     * Places the tree where a sapling was, without its vines. It has to fit below the top of the world. A trunk that is two blocks
     * wide also takes the place of saplings of its own kind beside that one, as people plant four of them for the wide trees of
     * vanilla. Those of any other kind are in its way.
     */
    boolean growUp(WorldGenLevel level, BlockPos origin, Block kind, BlockState wood, BlockState crown) {
        sapling = kind;
        Arrays.fill(vines, (byte) 0);
        return !level.isOutsideBuildHeight(origin.getY() + top()) && build(level, origin, wood, crown);
    }

    /** The height of the highest part. */
    private int top() {
        int index = parts.length - 1;
        while (index > 0 && parts[index] == NONE) {
            index--;
        }
        return index / LAYER - BELOW;
    }

    private boolean put(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (!inGrove) {
            // What people have built beside a sapling has to notice the tree. Nothing does yet when a world is made.
            return level.setBlock(pos, state, sapling == null ? Block.UPDATE_CLIENTS : Block.UPDATE_ALL);
        }
        BlockState old = level.getBlockState(pos);
        // Large mushrooms lose the sides at which another block of theirs is put later, which would tell the order.
        int flags = GielinorBlocks.isMushroom(state) ? Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE : Block.UPDATE_CLIENTS;
        if (!TreeMerge.wins(state, old) || !level.setBlock(pos, state, flags)) {
            return false;
        }
        TreeMerge.uproot(level, pos, old);
        return true;
    }

    /** Places the tree, or does nothing and returns false if it has no room or not enough ground under it. */
    boolean build(WorldGenLevel level, BlockPos origin, BlockState wood, BlockState crown) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        // Leaves live by logs only, so nothing else may take the place of another tree's.
        boolean throughLeaves = wood.is(BlockTags.LOGS);
        for (int foot = 0; foot < LAYER; foot++) {
            if (feet[foot] != NONE && !settle(level, origin, pos, foot, throughLeaves) && feet[foot] == TRUNK) {
                return false;
            }
        }
        boolean leaves = crown.hasProperty(LeavesBlock.DISTANCE);
        int laid = roomToLie(level, origin, pos);
        if (fallenFrom == 1 && laid == 0 || !fitWood(level, origin, pos, throughLeaves)) {
            return false;
        }
        fitCrown(level, origin, pos, leaves);
        byte[] distances = distances(leaves ? LIVING : CAP);
        boolean placed = false;
        for (int index = 0; index < parts.length; index++) {
            byte part = parts[index];
            if (part >= WOOD) {
                placed |= placeWood(level, origin, pos, index, wood);
            } else if (part == CROWN && distances[index] >= 0) {
                placed |= put(level, at(pos, origin, index), leaves ? leaf(crown, distances[index]) : crown);
            }
        }
        return placed | layFallen(level, origin, pos, wood, laid) | placeVines(level, origin, pos);
    }

    /** Vines come last, as they need the wood they hold on to. */
    private boolean placeVines(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos) {
        boolean placed = false;
        for (int index = 0; index < vines.length; index++) {
            if (vines[index] == 0 || parts[index] != NONE) {
                continue;
            }
            Direction side = Direction.from2DDataValue(vines[index] - 1);
            int wood = neighbor(index, side.getStepX() + side.getStepZ() * WIDTH);
            boolean held = wood >= 0 && parts[wood] >= WOOD;
            BlockState old = level.getBlockState(at(pos, origin, index));
            if (held && (inGrove ? TreeMerge.isOpen(old) : old.isAir())) {
                placed |= put(level, pos, Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side), true));
            }
        }
        return placed;
    }

    private static BlockPos.MutableBlockPos at(BlockPos.MutableBlockPos pos, BlockPos origin, int index) {
        return pos.setWithOffset(origin, index % WIDTH - REACH, index / LAYER - BELOW, index / WIDTH % WIDTH - REACH);
    }

    /**
     * Lengthens a column down to the ground, and returns whether it gets there. A root that does not is taken out. A trunk
     * also has to have room above.
     */
    private boolean settle(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, int foot, boolean throughLeaves) {
        int x = foot % WIDTH - REACH;
        int z = foot / WIDTH - REACH;
        int bottom = 0;
        while (bottom > -BELOW - 1 && hasPlace(level.getBlockState(pos.setWithOffset(origin, x, bottom, z)), foot, throughLeaves)) {
            bottom--;
        }
        if (!bears(level.getBlockState(pos.setWithOffset(origin, x, bottom, z))) || feet[foot] == SPROUT && bottom == 0) {
            feet[foot] = feet[foot] == SPROUT ? NONE : feet[foot];
            clearRoot(x, z);
            return false;
        }
        for (int y = -1; y > bottom; y--) {
            wood(x, y, z, Direction.Axis.Y);
        }
        if (feet[foot] == ROOT && bottom == 0) {
            parts[index(x, 0, z)] = NONE;
        }
        return feet[foot] != TRUNK || hasRoom(level, origin, pos, foot, throughLeaves);
    }

    /** Whether a trunk can stand on a block. Ice may still be water, if the chunk there is not finished. */
    private boolean bears(BlockState state) {
        return GroundBlocks.isEarth(state) && !(inGrove && state.is(Blocks.ICE));
    }

    private void clearRoot(int x, int z) {
        for (int y = 0; y <= 1; y++) {
            parts[index(x, y, z)] = NONE;
        }
    }

    private boolean hasRoom(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, int foot, boolean throughLeaves) {
        for (int index = foot + (BELOW + 1) * LAYER; index < parts.length; index += LAYER) {
            if (parts[index] >= WOOD && !isFree(level.getBlockState(at(pos, origin, index)), throughLeaves)) {
                return false;
            }
        }
        return true;
    }

    /** Leaves out the wood that has no room, and what only that held. Returns whether enough is left. */
    private boolean fitWood(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, boolean throughLeaves) {
        int drawn = 0;
        for (int index = 0; index < parts.length; index++) {
            if (parts[index] >= WOOD) {
                drawn++;
                if (!hasPlace(level.getBlockState(at(pos, origin, index)), index % LAYER, throughLeaves)) {
                    parts[index] = NONE;
                }
            }
        }
        if (parts[index(0, 0, 0)] < WOOD) {
            return false;
        }
        boolean[] held = new boolean[parts.length];
        int count = hold(held);
        for (int index = 0; index < parts.length; index++) {
            parts[index] = parts[index] >= WOOD && !held[index] ? NONE : parts[index];
        }
        return count * 100 >= drawn * WHOLE;
    }

    /** Finds the wood that hangs together with the trunk or a stem of its own, and returns how much that is. */
    private int hold(boolean[] held) {
        int[] queue = new int[parts.length];
        int count = hold(index(0, 0, 0), held, queue, 0);
        for (int foot = 0; foot < LAYER; foot++) {
            // It has been lengthened down to the ground, and all of it is one column.
            count = feet[foot] == SPROUT ? hold(foot + BELOW * LAYER, held, queue, count) : count;
        }
        for (int next = 0; next < count; next++) {
            for (int step : STEPS) {
                int beside = neighbor(queue[next], step);
                count = hold(beside, held, queue, count);
                count = slender && beside >= 0 ? holdAround(beside, step, held, queue, count) : count;
            }
        }
        return count;
    }

    /** The wood that touches a block at an edge: one step to a side, and one more that is not along the same axis. */
    private int holdAround(int beside, int step, boolean[] held, int[] queue, int start) {
        int count = start;
        for (int turn : STEPS) {
            if (Math.abs(turn) != Math.abs(step)) {
                count = hold(neighbor(beside, turn), held, queue, count);
            }
        }
        return count;
    }

    private int hold(int index, boolean[] held, int[] queue, int count) {
        if (index < 0 || parts[index] < WOOD || held[index]) {
            return count;
        }
        held[index] = true;
        queue[count] = index;
        return count + 1;
    }

    /** Leaves out what of the crown has no room. */
    private void fitCrown(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, boolean leaves) {
        for (int index = 0; index < parts.length; index++) {
            if (parts[index] == CROWN) {
                BlockState state = level.getBlockState(at(pos, origin, index));
                boolean other = leaves && state.hasProperty(LeavesBlock.DISTANCE);
                parts[index] = isFree(state, false) ? CROWN : other ? OTHER : NONE;
            }
        }
    }

    /** For how many blocks there is room for the fallen trunk, and ground right below it. */
    private int roomToLie(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos) {
        for (int i = 0; i < fallenLength; i++) {
            int out = fallenFrom + i;
            pos.setWithOffset(origin, fallen.getStepX() * out, 0, fallen.getStepZ() * out);
            if (!isFree(level.getBlockState(pos), false) || !bears(level.getBlockState(pos.move(0, -1, 0)))) {
                return i;
            }
        }
        return fallenLength;
    }

    /** Lays the fallen trunk down. It is never a single block. */
    private boolean layFallen(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, BlockState wood, int length) {
        boolean placed = false;
        for (int i = fallenFrom; (length > 1 || fallenFrom == 1) && i < fallenFrom + length; i++) {
            pos.setWithOffset(origin, fallen.getStepX() * i, 0, fallen.getStepZ() * i);
            placed |= put(level, pos, wood(wood, (byte) (CUT + fallen.getAxis().ordinal())));
        }
        return placed;
    }

    private boolean placeWood(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, int index, BlockState wood) {
        BlockState state = wood(wood, parts[index]);
        // Vanilla's logs have no bark on their ends. Where those would show, it is the block that has it all around.
        Block bark = bark(wood);
        if (bark != null && parts[index] < CUT && showsEnds(level, origin, pos, index)) {
            state = wood(bark.defaultBlockState(), parts[index]);
        }
        return put(level, at(pos, origin, index), state);
    }

    /** The block with bark on all sides that belongs to one of vanilla's logs, or null for other blocks. */
    @Nullable
    private static Block bark(BlockState log) {
        return log.is(Blocks.OAK_LOG) ? Blocks.OAK_WOOD : log.is(Blocks.SPRUCE_LOG) ? Blocks.SPRUCE_WOOD
                : log.is(Blocks.MANGROVE_LOG) ? Blocks.MANGROVE_WOOD : log.is(Blocks.JUNGLE_LOG) ? Blocks.JUNGLE_WOOD : null;
    }

    /** Whether one end of a piece of wood is free, or has only leaves on it. What is below it has been placed before. */
    private boolean showsEnds(WorldGenLevel level, BlockPos origin, BlockPos.MutableBlockPos pos, int index) {
        int step = switch (Direction.Axis.values()[parts[index] - WOOD]) {
            case X -> 1;
            case Y -> LAYER;
            case Z -> WIDTH;
        };
        int before = neighbor(index, -step);
        int after = neighbor(index, step);
        if (after < 0 || parts[after] < WOOD) {
            return true;
        }
        return (before < 0 || parts[before] < WOOD)
                && (step != LAYER || !GroundBlocks.isEarth(level.getBlockState(at(pos, origin, index).move(0, -1, 0))));
    }

    /** Air and small plants, but neither water nor lava. */
    private boolean isFree(BlockState state, boolean throughLeaves) {
        return inGrove ? TreeMerge.isOpen(state) : state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty()
                || throughLeaves && state.is(BlockTags.LEAVES);
    }

    /** The same for a piece of wood over a foot. */
    private boolean hasPlace(BlockState state, int foot, boolean throughLeaves) {
        return isFree(state, throughLeaves) || sapling != null && feet[foot] == TRUNK && state.is(sapling);
    }

    private static BlockState wood(BlockState wood, byte part) {
        BlockState state = wood;
        boolean cut = part >= CUT;
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            state = state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.values()[part - (cut ? CUT : WOOD)]);
        }
        return state.hasProperty(GielinorLogBlock.BARK) ? state.setValue(GielinorLogBlock.BARK, !cut) : state;
    }

    private static BlockState leaf(BlockState leaves, int distance) {
        return leaves.setValue(LeavesBlock.DISTANCE, distance).setValue(LeavesBlock.PERSISTENT, false);
    }

    /** How many blocks each part of the crown is from the closest wood, by way of others. -1 if that is more than the most. */
    private byte[] distances(int most) {
        byte[] distances = new byte[parts.length];
        Arrays.fill(distances, (byte) -1);
        int[] queue = new int[parts.length];
        int count = 0;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] >= WOOD) {
                distances[i] = 0;
                queue[count++] = i;
            }
        }
        for (int next = 0; next < count; next++) {
            int from = queue[next];
            for (int step : STEPS) {
                int beside = neighbor(from, step);
                if (beside >= 0 && parts[beside] != NONE && distances[beside] < 0 && distances[from] < most) {
                    distances[beside] = (byte) (distances[from] + 1);
                    queue[count++] = beside;
                }
            }
        }
        return distances;
    }

    /** The index one of the {@link #STEPS} away, or -1 outside of the box. */
    private static int neighbor(int index, int step) {
        int x = index % WIDTH;
        int z = index / WIDTH % WIDTH;
        boolean out = step == -1 && x == 0 || step == 1 && x == WIDTH - 1 || step == -WIDTH && z == 0
                || step == WIDTH && z == WIDTH - 1 || index + step < 0 || index + step >= LAYER * HEIGHT;
        return out ? -1 : index + step;
    }
}
