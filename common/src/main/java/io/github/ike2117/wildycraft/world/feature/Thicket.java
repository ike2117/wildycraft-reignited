package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.BigDripleafBlock;
import net.minecraft.world.level.block.BigDripleafStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The plants of a jungle's floor. Each column is tried once only, with a plant that depends on nothing that grows there: a tree
 * of the next chunk may come first or later, and either way it leaves out the same ones, those in the way of its vines
 * included. See {@link TreeMerge#uproot}.
 */
final class Thicket {
    private static final int SIDE = 2 * Outcrop.REACH + 1;
    private static final int COLUMNS = SIDE * SIDE;
    /** In percent. */
    private static final int BAMBOO = 62;
    private static final int UNDERGROWTH = 46;
    private static final int LEAFY = 3;
    private static final int ROOTS = 88;
    private static final int FERNS = 24;
    private static final int BRAMBLE = 50;

    private Thicket() {
    }

    static boolean bamboo(WorldGenLevel level, Ground ground, RandomSource random, int x, int z) {
        int tallest = 7 + random.nextInt(5);
        boolean placed = false;
        for (int i = 0; i < COLUMNS; i++) {
            int dx = i % SIDE - Outcrop.REACH;
            int dz = i / SIDE - Outcrop.REACH;
            int off = dx * dx + dz * dz;
            boolean grows = random.nextInt(100) < BAMBOO;
            int height = tallest - off / 2 - random.nextInt(4);
            if (grows && off <= 6 && height > 2) {
                placed |= stalk(level, ground, x + dx, z + dz, height);
            }
        }
        return placed;
    }

    /** One stalk. Its leaves are where they would be if nothing cut it short. */
    private static boolean stalk(WorldGenLevel level, Ground ground, int x, int z, int height) {
        int floor = ground.earth(x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, floor + 1, z);
        BlockState stalk = Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.AGE, 1);
        if (floor == Ground.WET || !stalk.canSurvive(level, pos)) {
            return false;
        }
        int grown = 0;
        while (grown < height && level.getBlockState(pos.setY(floor + 1 + grown)).isAir()) {
            BambooLeaves leaves = grown < height - LEAFY ? BambooLeaves.NONE : grown < height - 2 ? BambooLeaves.SMALL : BambooLeaves.LARGE;
            level.setBlock(pos, stalk.setValue(BambooStalkBlock.LEAVES, leaves), Block.UPDATE_CLIENTS);
            grown++;
        }
        return grown > 0;
    }

    static boolean undergrowth(WorldGenLevel level, Ground ground, RandomSource random, int x, int z) {
        // Most of one patch is of one kind.
        int main = random.nextInt(100);
        boolean placed = false;
        for (int i = 0; i < COLUMNS; i++) {
            int dx = i % SIDE - Outcrop.REACH;
            int dz = i / SIDE - Outcrop.REACH;
            boolean grows = random.nextInt(100) < UNDERGROWTH && dx * dx + dz * dz < 12;
            int kind = random.nextInt(3) == 0 ? random.nextInt(100) : main;
            int size = random.nextInt(3);
            Direction facing = Direction.from2DDataValue(random.nextInt(4));
            if (grows) {
                placed |= plant(level, ground, new BlockPos(x + dx, 0, z + dz), kind, size, facing);
            }
        }
        return placed;
    }

    private static boolean plant(WorldGenLevel level, Ground ground, BlockPos column, int kind, int size, Direction facing) {
        int floor = ground.earth(column.getX(), column.getZ());
        if (floor == Ground.WET) {
            return false;
        }
        BlockPos pos = column.atY(floor + 1);
        if (kind < 26) {
            return stack(level, pos, Blocks.FERN.defaultBlockState());
        }
        if (kind < 48) {
            BlockState fern = Blocks.LARGE_FERN.defaultBlockState();
            return stack(level, pos, fern, fern.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        }
        if (kind < 88) {
            BlockState leaf = Blocks.BIG_DRIPLEAF.defaultBlockState().setValue(BigDripleafBlock.FACING, facing);
            BlockState stem = Blocks.BIG_DRIPLEAF_STEM.defaultBlockState().setValue(BigDripleafStemBlock.FACING, facing);
            return size == 0 ? stack(level, pos, leaf) : size == 1 ? stack(level, pos, stem, leaf) : stack(level, pos, stem, stem, leaf);
        }
        return stack(level, pos, (kind < 97 ? Blocks.AZALEA : Blocks.FLOWERING_AZALEA).defaultBlockState());
    }

    /** Two roots that cross, with ferns beside them. They are never higher than two blocks, and one can walk around them. */
    static boolean roots(WorldGenLevel level, Ground ground, RandomSource random, int x, int z) {
        double angle = random.nextDouble() * Math.PI;
        double fork = random.nextDouble() * 2 - 1;
        boolean placed = false;
        for (int i = 0; i < COLUMNS; i++) {
            int dx = i % SIDE - Outcrop.REACH;
            int dz = i / SIDE - Outcrop.REACH;
            double along = dx * Math.cos(angle) + dz * Math.sin(angle);
            double across = dz * Math.cos(angle) - dx * Math.sin(angle);
            boolean root = Math.abs(across) < 0.6 && Math.abs(along) < 2.8 || Math.abs(along - fork) < 0.6 && across > 0 && across < 2.4;
            int chance = random.nextInt(100);
            boolean muddy = random.nextInt(3) == 0;
            if (root && chance < ROOTS) {
                placed |= knuckle(ground, x + dx, z + dz, Math.abs(along) < 1.5 && chance % 2 == 0 ? 2 : 1, muddy);
            } else if (!root && chance < FERNS) {
                placed |= plant(level, ground, new BlockPos(x + dx, 0, z + dz), 0, 0, Direction.NORTH);
            }
        }
        return placed;
    }

    static boolean bramble(WorldGenLevel level, Ground ground, RandomSource random, int x, int z) {
        boolean placed = false;
        for (int i = 0; i < COLUMNS; i++) {
            int dx = i % SIDE - Outcrop.REACH;
            int dz = i / SIDE - Outcrop.REACH;
            int kind = random.nextInt(100);
            boolean grows = dx * dx + dz * dz < 12 && random.nextInt(100) < BRAMBLE;
            if (!grows) {
                continue;
            }
            BlockPos column = new BlockPos(x + dx, 0, z + dz);
            if (kind < 24) {
                placed |= knuckle(ground, column.getX(), column.getZ(), kind < 9 ? 2 : 1, false);
            } else if (kind < 48) {
                int floor = ground.earth(column.getX(), column.getZ());
                placed |= floor != Ground.WET && stack(level, column.atY(floor + 1), Blocks.DEAD_BUSH.defaultBlockState());
            } else {
                // A low fern or a high one.
                placed |= plant(level, ground, column, kind < 72 ? 0 : 26, 0, Direction.NORTH);
            }
        }
        return placed;
    }

    /**
     * Roots of so many blocks above the ground or in water that is one block deep. Each only needs air for itself, so what a tree
     * takes the place of does not depend on which was there first.
     */
    private static boolean knuckle(Ground ground, int x, int z, int height, boolean muddy) {
        int floor = ground.earth(x, z);
        BlockState roots = Blocks.MANGROVE_ROOTS.defaultBlockState();
        int water = floor == Ground.WET ? ground.shallows(x, z) : Ground.WET;
        if (water != Ground.WET) {
            // One of them is under water, and only the other one shows.
            return ground.set(x, water, z, roots.setValue(BlockStateProperties.WATERLOGGED, true)) | above(ground, x, water, z, height - 1, roots, roots);
        }
        return floor != Ground.WET && above(ground, x, floor, z, height, muddy ? Blocks.MUDDY_MANGROVE_ROOTS.defaultBlockState() : roots, roots);
    }

    private static boolean above(Ground ground, int x, int floor, int z, int height, BlockState lowest, BlockState others) {
        boolean placed = false;
        for (int up = 1; up <= height; up++) {
            placed |= ground.get(x, floor + up, z).isAir() && ground.set(x, floor + up, z, up == 1 ? lowest : others);
        }
        return placed;
    }

    /** A plant of one or more blocks, from the bottom up: all of it, or nothing. */
    private static boolean stack(WorldGenLevel level, BlockPos pos, BlockState... parts) {
        // It must be able to stand on the ground itself, so ask with the part that needs nothing above.
        BlockState top = parts[parts.length - 1];
        BlockState asked = top.hasProperty(DoublePlantBlock.HALF) ? parts[0] : top;
        for (int i = 0; i < parts.length; i++) {
            if (!level.getBlockState(pos.above(i)).isAir()) {
                return false;
            }
        }
        if (!asked.canSurvive(level, pos)) {
            return false;
        }
        for (int i = 0; i < parts.length; i++) {
            level.setBlock(pos.above(i), parts[i], Block.UPDATE_CLIENTS);
        }
        return true;
    }
}
