package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** One of the large things that grow or lie on Fossil Island: which one depends on the part of the island. */
public final class FossilIslandFeature extends Feature<NoneFeatureConfiguration> {
    /** How far a boulder reaches into the ground, and the most that this may be uneven. */
    private static final int SUNK = 2;
    /** The most that a puddle of the tar swamp is across. */
    private static final int PUDDLE = 15;

    public FossilIslandFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        Ground ground = new Ground(level);
        int y = ground.floor(origin.getX(), origin.getZ());
        // The highest block may also be a leaf or the cap of a mushroom.
        if (!ground.isLevel(origin.getX(), origin.getZ(), y, 0)) {
            return false;
        }
        BlockPos above = new BlockPos(origin.getX(), y + 1, origin.getZ());
        int kind = random.nextInt(100);
        Holder<Biome> part = level.getBiome(above);
        if (part.is(GielinorBiome.FOSSIL_TAR_SWAMP.key())) {
            return swamp(level, ground, random, above, kind);
        }
        return part.is(GielinorBiome.FOSSIL_VALLEY.key()) ? valley(level, ground, random, above, kind)
                : part.is(GielinorBiome.FOSSIL_MUSHROOM_FOREST.key()) && mushrooms(level, random, above, kind);
    }

    private static boolean swamp(WorldGenLevel level, Ground ground, RandomSource random, BlockPos pos, int kind) {
        if (kind < 7) {
            return GielinorTree.SULLIUSCEP.grow(level, random, pos);
        }
        if (kind < 15) {
            return GielinorTree.BLEACHED_SNAG.grow(level, random, pos);
        }
        if (kind < 21) {
            return ground.isEven(pos.getX(), pos.getZ(), 5, 2) && Ribs.place(ground, random, pos.getX(), pos.getZ(), 4, 4);
        }
        return puddle(ground, random, pos);
    }

    /** A wet, uneven patch in the tar, one block deep. It leaves out grass, and any place from which its water could run. */
    private static boolean puddle(Ground ground, RandomSource random, BlockPos pos) {
        double wideX = 2.5 + random.nextDouble() * 3.5;
        double wideZ = 2.5 + random.nextDouble() * 3.5;
        double lean = random.nextDouble() - 0.5;
        int y = pos.getY() - 1;
        boolean placed = false;
        for (int i = 0; i < PUDDLE * PUDDLE; i++) {
            int dx = i % PUDDLE - PUDDLE / 2;
            int dz = i / PUDDLE - PUDDLE / 2;
            double off = Mth.square((dx + lean * dz) / wideX) + Mth.square(dz / wideZ);
            if (off < 0.75 + random.nextDouble() * 0.25 && isTarAround(ground, pos.getX() + dx, y, pos.getZ() + dz)) {
                placed |= ground.put(pos.getX() + dx, y, pos.getZ() + dz, Blocks.WATER);
            }
        }
        return placed;
    }

    /** Whether a block is bare tar, on a solid one and with solid ones or still water on every side. */
    private static boolean isTarAround(Ground ground, int x, int y, int z) {
        if (!ground.get(x, y, z).is(Blocks.BLACK_CONCRETE) || !ground.get(x, y + 1, z).isAir() || !ground.isEarth(x, y - 1, z)) {
            return false;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState beside = ground.get(x + side.getStepX(), y, z + side.getStepZ());
            if (!GroundBlocks.isSolid(beside) && !(beside.is(Blocks.WATER) && beside.getFluidState().isSource())) {
                return false;
            }
        }
        return true;
    }

    private static boolean mushrooms(WorldGenLevel level, RandomSource random, BlockPos pos, int kind) {
        GielinorTree tree = kind < 18 ? GielinorTree.TALL_MUSHROOM : kind < 30 ? GielinorTree.YELLOW_BELL
                : kind < 40 ? GielinorTree.TERRACOTTA_BELL : kind < 52 ? GielinorTree.SLATE_BELL
                : kind < 70 ? GielinorTree.SMALL_MUSHROOM : GielinorTree.MUSHTREE;
        return kind < 76 && tree.grow(level, random, pos);
    }

    private static boolean valley(WorldGenLevel level, Ground ground, RandomSource random, BlockPos pos, int kind) {
        if (kind < 26) {
            return GielinorTree.TEAK.grow(level, random, pos);
        }
        if (kind < 35) {
            return GielinorTree.OAK.grow(level, random, pos);
        }
        return kind < 37 && boulder(ground, random, pos);
    }

    /** A rounded rock, sunk into the ground, with moss on it. */
    private static boolean boulder(Ground ground, RandomSource random, BlockPos pos) {
        if (!ground.isEven(pos.getX(), pos.getZ(), 3, SUNK)) {
            return false;
        }
        boolean placed = false;
        double wideX = 1.4 + random.nextDouble() * 1.6;
        double wideZ = 1.4 + random.nextDouble() * 1.6;
        double tall = 1.2 + random.nextDouble() * 1.3;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                double left = 1 - Mth.square(dx / wideX) - Mth.square(dz / wideZ);
                int height = left <= 0 ? -SUNK - 1 : Mth.floor(tall * Math.sqrt(left) + 0.4);
                placed |= stack(ground, pos.getX() + dx, pos.getY(), pos.getZ() + dz, height, random);
                if (height >= 1 && random.nextInt(4) > 0) {
                    placed |= ground.fill(pos.getX() + dx, pos.getY() + height, pos.getZ() + dz, Blocks.MOSS_CARPET.defaultBlockState());
                }
            }
        }
        return placed;
    }

    private static boolean stack(Ground ground, int x, int from, int z, int height, RandomSource random) {
        boolean placed = false;
        for (int y = from - SUNK; y < from + height; y++) {
            int kind = random.nextInt(10);
            Block rock = kind < 5 ? Blocks.STONE : kind < 8 ? Blocks.ANDESITE : Blocks.MOSSY_COBBLESTONE;
            placed |= ground.fill(x, y, z, rock.defaultBlockState());
        }
        return placed;
    }
}
