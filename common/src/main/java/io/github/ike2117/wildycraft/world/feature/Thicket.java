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
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The plants of a jungle's floor. Each column is tried once only, with a plant that depends on nothing that grows there: a tree
 * of the next chunk may come first or later, and either way it leaves out the same ones. See {@link TreeMerge#uproot}.
 */
final class Thicket {
    private static final int SIDE = 2 * Outcrop.REACH + 1;
    private static final int COLUMNS = SIDE * SIDE;
    /** In percent. */
    private static final int BAMBOO = 62;
    private static final int UNDERGROWTH = 46;
    private static final int LEAFY = 3;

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
        while (grown < height && isOpen(level.getBlockState(pos.setY(floor + 1 + grown)))) {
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

    /** A plant of one or more blocks, from the bottom up: all of it, or nothing. */
    private static boolean stack(WorldGenLevel level, BlockPos pos, BlockState... parts) {
        // It must be able to stand on the ground itself, so ask with the part that needs nothing above.
        BlockState top = parts[parts.length - 1];
        BlockState asked = top.hasProperty(DoublePlantBlock.HALF) ? parts[0] : top;
        for (int i = 0; i < parts.length; i++) {
            if (!isOpen(level.getBlockState(pos.above(i)))) {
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

    /** Air, or a vine: these give way to all other plants. */
    private static boolean isOpen(BlockState state) {
        return state.isAir() || state.is(Blocks.VINE);
    }
}
