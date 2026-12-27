package io.github.ike2117.wildycraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Opens the {@link LavaCracks} of the Wilderness that lie in one chunk, with lava at the bottom. */
final class LavaCrackFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    /** The burnt ground beside a crack is this wide, and wider or narrower by the other. */
    private static final double LIP = 1.8;
    private static final double RAGGED = 1.4;
    /** In places there is glowing rock at the very edge: where the noise that bends the cracks is higher than this. */
    private static final double GLOWS = 0.22;
    private static final double GLOWING = 1;
    /** The lava is this far below the ground. */
    private static final int DEPTH = 2;
    /** Any height does, as Gielinor's biomes do not depend on it. */
    private static final int SEA = 63;

    LavaCrackFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        LavaCracks cracks = LavaCracks.of(level);
        BlockPos origin = context.origin();
        int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int x = minX; x < minX + CHUNK; x++) {
            for (int z = minZ; z < minZ + CHUNK; z++) {
                double edge = cracks.edge(x, z);
                if (edge < LavaCracks.SCORCHED && isWilderness(level, pos.set(x, SEA, z))) {
                    placed |= edge < 0 ? open(level, cracks, pos, x, z) : scorch(level, cracks, pos, edge);
                }
            }
        }
        return placed;
    }

    private static boolean isWilderness(WorldGenLevel level, BlockPos pos) {
        return level.getBiome(pos).is(GielinorBiome.WILDERNESS.key()) || level.getBiome(pos).is(GielinorBiome.WILDERNESS_VOLCANIC.key());
    }

    /** Digs one column of a crack, unless there is a cave, water or a lake of lava. */
    private static boolean open(WorldGenLevel level, LavaCracks cracks, BlockPos.MutableBlockPos pos, int x, int z) {
        int ground = ground(level, cracks, pos, x, z);
        for (int y = ground; y >= ground - DEPTH - 2; y--) {
            if (!isSolid(level, pos.set(x, y, z)) || y > ground - DEPTH && isByLake(level, pos, x, y, z)) {
                return false;
            }
        }
        boolean tight = isTight(level, cracks, pos, x, z, ground);
        boolean opened = false;
        for (int y = ground; y > ground - DEPTH; y--) {
            opened |= level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        Block bottom = tight ? Blocks.LAVA : Blocks.MAGMA_BLOCK;
        return level.setBlock(pos.set(x, ground - DEPTH, z), bottom.defaultBlockState(), Block.UPDATE_CLIENTS) || opened;
    }

    /** Whether water or lava beside a block would run into it once it is gone. */
    private static boolean isByLake(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.getFluidState(pos.set(x + side.getStepX(), y, z + side.getStepZ())).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether lava at the bottom of a column would stay there. No column of the crack beside it may have lower ground, as it
     * is dug as deep, and what is beside it at the lava's height has to be solid or lava.
     */
    private static boolean isTight(WorldGenLevel level, LavaCracks cracks, BlockPos.MutableBlockPos pos, int x, int z, int ground) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int besideX = x + side.getStepX();
            int besideZ = z + side.getStepZ();
            if (cracks.edge(besideX, besideZ) < 0 && ground(level, cracks, pos, besideX, besideZ) < ground) {
                return false;
            }
            BlockState beside = level.getBlockState(pos.set(besideX, ground - DEPTH, besideZ));
            if (!beside.is(Blocks.LAVA) && !isSolid(level, pos)) {
                return false;
            }
        }
        return true;
    }

    /** The Y of a column's ground, before a crack was opened in it. */
    private static int ground(WorldGenLevel level, LavaCracks cracks, BlockPos.MutableBlockPos pos, int x, int z) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        BlockState state = level.getBlockState(pos.set(x, top, z));
        boolean open = (state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK)) && cracks.edge(x, z) < 0;
        return open ? top + DEPTH : top;
    }

    /** A lip of one dark rock, whose width follows a noise. */
    private static boolean scorch(WorldGenLevel level, LavaCracks cracks, BlockPos.MutableBlockPos pos, double edge) {
        double bend = cracks.bends().getValue(pos.getX(), 0, pos.getZ());
        if (edge >= LIP + RAGGED * bend) {
            return false;
        }
        pos.setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1);
        Block block = edge < GLOWING && bend > GLOWS ? Blocks.MAGMA_BLOCK : GroundBlocks.SCORCHED;
        return isSolid(level, pos) && level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static boolean isSolid(WorldGenLevel level, BlockPos pos) {
        return GroundBlocks.isEarth(level.getBlockState(pos));
    }
}
