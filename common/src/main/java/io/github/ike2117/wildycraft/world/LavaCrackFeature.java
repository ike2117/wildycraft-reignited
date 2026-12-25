package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Opens the cracks of the Wilderness that lie in one chunk, with lava at the bottom. They run where the cells of a jittered
 * grid meet, which joins them into webs, and a noise decides where the ground is broken at all. So where they are depends on
 * the world's seed and the position alone, and they go on from chunk to chunk.
 */
final class LavaCrackFeature extends Feature<NoneFeatureConfiguration> {
    private static final int CHUNK = 16;
    private static final int CELL = 30;
    private static final long SALT = 0x435241434B533031L;
    /** One seam in so many of 100 stays shut. */
    private static final int SHUT = 34;
    /** How far a noise bends the seams, in blocks. */
    private static final double BEND = 7;
    private static final double BEND_Z = 5_000;
    /** The noise that breaks the ground: from the first value on a little, from the second as wide as can be. */
    private static final double BROKEN = 0.02;
    private static final double SHATTERED = 0.5;
    private static final double NARROW = 0.9;
    private static final double WIDE = 2.1;
    private static final double LIP = 1.5;
    private static final double SCORCHED = 5;
    /** The lava is this far below the ground. */
    private static final int DEPTH = 2;
    private static final double FROM_RIVER = 9;
    private static final int NEVER = 100;
    /** Any height does, as Gielinor's biomes do not depend on it. */
    private static final int SEA = 63;

    LavaCrackFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** The cracks of one world. */
    private record Web(long seed, NormalNoise scars, NormalNoise bends, @Nullable GielinorAtlas atlas) {
        /** The distance to the edge of the closest crack, negative inside of it, or {@link #NEVER} if there is none about. */
        double edge(int x, int z) {
            double broken = GielinorAtlas.smoothstep(BROKEN, SHATTERED, scars.getValue(x, 0, z));
            if (broken <= 0) {
                return NEVER;
            }
            double bentX = x + BEND * bends.getValue(x, 0, z);
            double bentZ = z + BEND * bends.getValue(x, BEND_Z, z);
            double edge = seam(bentX, bentZ) - Mth.lerp(broken, NARROW, WIDE);
            return edge < SCORCHED && isKeptClear(x, z) ? NEVER : edge;
        }

        private boolean isKeptClear(int x, int z) {
            if (atlas == null) {
                return false;
            }
            double wx = atlas.warpX(x, z);
            double wz = atlas.warpZ(x, z);
            LavaRivers.Place river = atlas.lavaRivers().near(wx, wz);
            return river != null && river.edge() < FROM_RIVER || atlas.isByCrater(wx, wz);
        }

        /** The distance to the line between the two closest cells' points. */
        private double seam(double x, double z) {
            int column = Mth.floor(x / CELL);
            int row = Mth.floor(z / CELL);
            double nearest = Double.MAX_VALUE;
            double second = Double.MAX_VALUE;
            double nearX = 0;
            double nearZ = 0;
            double otherX = 0;
            double otherZ = 0;
            long pair = 0;
            for (int i = 0; i < 9; i++) {
                long hash = hash(column + i % 3 - 1, row + i / 3 - 1);
                double pointX = (column + i % 3 - 1 + (hash & 0xFFFF) / 65536.0) * CELL;
                double pointZ = (row + i / 3 - 1 + (hash >>> 16 & 0xFFFF) / 65536.0) * CELL;
                double distance = Mth.square(pointX - x) + Mth.square(pointZ - z);
                if (distance < nearest) {
                    second = nearest;
                    otherX = nearX;
                    otherZ = nearZ;
                    pair = pair >>> 32 | hash & 0xFFFFFFFF00000000L;
                    nearest = distance;
                    nearX = pointX;
                    nearZ = pointZ;
                } else if (distance < second) {
                    second = distance;
                    otherX = pointX;
                    otherZ = pointZ;
                    pair = pair & 0xFFFFFFFF00000000L | hash >>> 32;
                }
            }
            // The same from both sides.
            long both = (pair >>> 32) + (pair & 0xFFFFFFFFL);
            double apart = Math.sqrt(Mth.square(otherX - nearX) + Mth.square(otherZ - nearZ));
            return Math.floorMod(both, 100) < SHUT ? NEVER : (second - nearest) / (2 * Math.max(apart, 1));
        }

        private long hash(int column, int row) {
            long hash = seed ^ SALT ^ column * 0x9E3779B97F4A7C15L ^ row * 0xC2B2AE3D27D4EB4FL;
            hash = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
            hash = (hash ^ hash >>> 27) * 0x94D049BB133111EBL;
            return hash ^ hash >>> 31;
        }
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomState state = level.getLevel().getChunkSource().randomState();
        Web web = new Web(level.getSeed(), noise(state, "gielinor_scars"), noise(state, "gielinor_cracks"),
                GielinorAtlas.find(state.sampler()));
        BlockPos origin = context.origin();
        int minX = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getX()));
        int minZ = SectionPos.sectionToBlockCoord(SectionPos.blockToSectionCoord(origin.getZ()));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int x = minX; x < minX + CHUNK; x++) {
            for (int z = minZ; z < minZ + CHUNK; z++) {
                double edge = web.edge(x, z);
                if (edge < SCORCHED && isWilderness(level, pos.set(x, SEA, z))) {
                    placed |= edge < 0 ? open(level, web, pos, x, z) : scorch(level, context.random(), pos, edge);
                }
            }
        }
        return placed;
    }

    private static NormalNoise noise(RandomState state, String name) {
        return state.getOrCreateNoise(ResourceKey.create(Registries.NOISE, WildycraftMod.id(name)));
    }

    private static boolean isWilderness(WorldGenLevel level, BlockPos pos) {
        return level.getBiome(pos).is(GielinorBiome.WILDERNESS.key()) || level.getBiome(pos).is(GielinorBiome.WILDERNESS_VOLCANIC.key());
    }

    /** Digs one column of a crack, unless there is a cave, water or a lake of lava. */
    private static boolean open(WorldGenLevel level, Web web, BlockPos.MutableBlockPos pos, int x, int z) {
        int ground = ground(level, web, pos, x, z);
        for (int y = ground; y >= ground - DEPTH - 2; y--) {
            if (!isSolid(level, pos.set(x, y, z)) || y > ground - DEPTH && isByLake(level, pos, x, y, z)) {
                return false;
            }
        }
        boolean tight = isTight(level, web, pos, x, z, ground);
        for (int y = ground; y > ground - DEPTH; y--) {
            level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        level.setBlock(pos.set(x, ground - DEPTH, z), tight ? Blocks.LAVA.defaultBlockState()
                : Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        return true;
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
    private static boolean isTight(WorldGenLevel level, Web web, BlockPos.MutableBlockPos pos, int x, int z, int ground) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int besideX = x + side.getStepX();
            int besideZ = z + side.getStepZ();
            if (web.edge(besideX, besideZ) < 0 && ground(level, web, pos, besideX, besideZ) < ground) {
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
    private static int ground(WorldGenLevel level, Web web, BlockPos.MutableBlockPos pos, int x, int z) {
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        BlockState state = level.getBlockState(pos.set(x, top, z));
        boolean open = (state.is(Blocks.LAVA) || state.is(Blocks.MAGMA_BLOCK)) && web.edge(x, z) < 0;
        return open ? top + DEPTH : top;
    }

    private static boolean scorch(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos, double edge) {
        pos.setY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1);
        if (!isSolid(level, pos)) {
            return false;
        }
        Block block = null;
        if (edge < LIP && random.nextInt(100) < 14) {
            block = Blocks.MAGMA_BLOCK;
        } else if (random.nextDouble() > edge / SCORCHED) {
            block = GroundBlocks.scorched(random);
        }
        return block != null && level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static boolean isSolid(WorldGenLevel level, BlockPos pos) {
        return GroundBlocks.isSolid(level.getBlockState(pos));
    }
}
