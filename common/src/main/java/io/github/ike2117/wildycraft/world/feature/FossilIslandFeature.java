package io.github.ike2117.wildycraft.world.feature;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** One of the large things that grow or lie on Fossil Island: which one depends on the {@link FossilZone}. */
public final class FossilIslandFeature extends Feature<NoneFeatureConfiguration> {
    /** How far a boulder reaches into the ground, and the most that this may be uneven. */
    private static final int SUNK = 2;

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
        return switch (FossilZone.at(level, origin.getX(), y, origin.getZ())) {
            case COAST -> coast(level, ground, random, above, kind);
            case SWAMP -> swamp(level, ground, random, above, kind);
            case MUSHROOMS -> mushrooms(level, random, above, kind);
            case VALLEY -> valley(level, ground, random, above, kind);
        };
    }

    private static boolean coast(WorldGenLevel level, Ground ground, RandomSource random, BlockPos pos, int kind) {
        if (kind < 20) {
            return GielinorTree.PALM.grow(level, random, pos);
        }
        if (kind < 27) {
            return boulder(ground, random, pos, false);
        }
        if (kind < 29 && ground.isEven(pos.getX(), pos.getZ(), 5, 2)) {
            return Ribs.place(ground, random, pos.getX(), pos.getZ(), 4, 4);
        }
        return false;
    }

    private static boolean swamp(WorldGenLevel level, Ground ground, RandomSource random, BlockPos pos, int kind) {
        if (kind < 8) {
            return GielinorTree.SULLIUSCEP.grow(level, random, pos);
        }
        if (kind < 34) {
            return (kind < 24 ? GielinorTree.CHARRED_SNAG : GielinorTree.BLEACHED_SNAG).grow(level, random, pos);
        }
        if (kind < 39 && ground.isEven(pos.getX(), pos.getZ(), 5, 2)) {
            return Ribs.place(ground, random, pos.getX(), pos.getZ(), 4, 4);
        }
        return kind < 47 && GielinorTree.SLATE_BELL.grow(level, random, pos);
    }

    private static boolean mushrooms(WorldGenLevel level, RandomSource random, BlockPos pos, int kind) {
        GielinorTree tree = kind < 16 ? GielinorTree.TALL_MUSHROOM : kind < 26 ? GielinorTree.YELLOW_BELL
                : kind < 35 ? GielinorTree.TERRACOTTA_BELL : kind < 46 ? GielinorTree.SLATE_BELL
                : kind < 64 ? GielinorTree.SMALL_MUSHROOM : kind < 70 ? GielinorTree.MUSHTREE : GielinorTree.TEAK;
        return kind < 76 && tree.grow(level, random, pos);
    }

    private static boolean valley(WorldGenLevel level, Ground ground, RandomSource random, BlockPos pos, int kind) {
        if (kind < 24) {
            return GielinorTree.TEAK.grow(level, random, pos);
        }
        if (kind < 32) {
            return GielinorTree.OAK.grow(level, random, pos);
        }
        if (kind < 35) {
            return GielinorTree.MUSHTREE.grow(level, random, pos);
        }
        if (kind < 42) {
            return boulder(ground, random, pos, true);
        }
        return false;
    }

    /** A rounded rock, sunk into the ground, with moss on it where it is damp. */
    private static boolean boulder(Ground ground, RandomSource random, BlockPos pos, boolean mossy) {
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
                if (height >= 1 && mossy && random.nextInt(4) > 0) {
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
