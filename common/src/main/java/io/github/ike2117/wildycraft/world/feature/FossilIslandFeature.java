package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GielinorBiome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** One of the large things that grow or lie on Fossil Island: which one depends on the part of the island. */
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
        return kind < 21 && ground.isEven(pos.getX(), pos.getZ(), 5, 2) && Ribs.place(ground, random, pos.getX(), pos.getZ(), 4, 4);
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
