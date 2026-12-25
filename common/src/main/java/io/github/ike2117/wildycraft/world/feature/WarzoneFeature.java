package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * One scar of an old war: a blast crater, a trench, what is left of a wall, or bones. They lie along front lines, with
 * empty land between those. Nothing in them is worth taking.
 */
public final class WarzoneFeature extends Feature<NoneFeatureConfiguration> {
    /** Nothing is placed farther than this from the origin along X or Z. */
    private static final int REACH = 13;
    private static final double FRONT = 0.28;
    private static final int NOISE_Y = 9_000;
    private static final int CAVE_ROOF = 4;

    public WarzoneFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        NormalNoise fronts = Ground.noise(level, "gielinor_scars");
        boolean atFront = Math.abs(fronts.getValue(origin.getX(), NOISE_Y, origin.getZ())) < FRONT;
        if (!atFront && random.nextInt(8) > 0) {
            return false;
        }
        Ground ground = new Ground(level);
        int x = origin.getX();
        int z = origin.getZ();
        int kind = random.nextInt(100);
        if (kind < 50) {
            return crater(ground, random, x, z);
        }
        if (kind < 66) {
            return trench(ground, random, x, z);
        }
        return kind < 88 ? ruin(ground, random, x, z) : bones(ground, random, x, z);
    }

    // ---- Craters ----

    private static boolean crater(Ground ground, RandomSource random, int middleX, int middleZ) {
        int radius = 3 + random.nextInt(5);
        int height = ground.floor(middleX, middleZ);
        if (!ground.isEven(middleX, middleZ, radius + 2, 3) || !ground.isDry(middleX, middleZ, radius + 4)
                || isUndermined(ground, middleX, height, middleZ, radius)) {
            return false;
        }
        double depth = radius * 0.55 + 0.6;
        for (int dx = -radius - 3; dx <= radius + 3; dx++) {
            for (int dz = -radius - 3; dz <= radius + 3; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz) + random.nextDouble() * 0.7;
                if (distance < radius) {
                    int floor = height - Mth.floor(depth * (1 - Mth.square(distance / radius)));
                    dig(ground, random, middleX + dx, floor, middleZ + dz, distance < 1.8);
                } else if (distance < radius + 3) {
                    rim(ground, random, middleX + dx, middleZ + dz, distance - radius);
                }
            }
        }
        return true;
    }

    private static boolean isUndermined(Ground ground, int middleX, int height, int middleZ, int radius) {
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dz = -radius; dz <= radius; dz += 2) {
                if (isHollow(ground, middleX + dx, middleZ + dz, height - radius - CAVE_ROOF, height - 3)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isHollow(Ground ground, int x, int z, int from, int to) {
        for (int y = from; y < to; y += 2) {
            if (!ground.isSolid(x, y, z)) {
                return true;
            }
        }
        return false;
    }

    private static void dig(Ground ground, RandomSource random, int x, int floor, int z, boolean middle) {
        int top = Math.min(ground.floor(x, z), floor + 12);
        for (int y = top; y > floor; y--) {
            ground.put(x, y, z, Blocks.AIR);
        }
        if (top >= floor) {
            Block burnt = middle && random.nextInt(3) == 0 ? Blocks.MAGMA_BLOCK : GroundBlocks.scorched(random);
            ground.put(x, floor, z, burnt);
        }
    }

    private static void rim(Ground ground, RandomSource random, int x, int z, double out) {
        int top = ground.floor(x, z);
        if (random.nextDouble() < 1 - out * 0.3) {
            ground.put(x, top, z, GroundBlocks.scorched(random));
        }
        if (out < 1.3 && random.nextInt(4) > 0) {
            ground.fill(x, top + 1, z, GroundBlocks.scorched(random).defaultBlockState());
        }
    }

    // ---- Trenches ----

    /** A zigzag two blocks deep, with the soil thrown up on one side and stakes in it. */
    private static boolean trench(Ground ground, RandomSource random, int x, int z) {
        boolean alongX = random.nextBoolean();
        int side = random.nextBoolean() ? 1 : -1;
        int across = 0;
        int placed = 0;
        for (int i = -REACH + 1; i < REACH; i++) {
            int turn = Math.floorMod(i, 8);
            across += turn == 3 ? 1 : turn == 7 ? -1 : 0;
            placed += trenchSlice(ground, random, alongX ? x + i : x + across, alongX ? z + across : z + i, alongX, side) ? 1 : 0;
        }
        return placed > 0;
    }

    private static boolean trenchSlice(Ground ground, RandomSource random, int x, int z, boolean alongX, int side) {
        int stepX = alongX ? 0 : 1;
        int stepZ = alongX ? 1 : 0;
        int height = ground.floor(x, z);
        if (!ground.isDry(x, z, 3)) {
            return false;
        }
        for (int i = -1; i <= 2; i++) {
            int columnX = x + i * stepX;
            int columnZ = z + i * stepZ;
            if (Math.abs(ground.floor(columnX, columnZ) - height) > 1 || !ground.isSolid(columnX, height - 4, columnZ)) {
                return false;
            }
        }
        for (int i = 0; i <= 1; i++) {
            dig(ground, random, x + i * stepX, height - 2, z + i * stepZ, false);
        }
        int bankX = x + (side > 0 ? 2 : -1) * stepX;
        int bankZ = z + (side > 0 ? 2 : -1) * stepZ;
        int bank = ground.floor(bankX, bankZ) + 1;
        ground.fill(bankX, bank, bankZ, GroundBlocks.scorched(random).defaultBlockState());
        if (random.nextInt(4) == 0) {
            stake(ground, random, bankX + side * stepX, bankZ + side * stepZ);
        }
        return true;
    }

    private static void stake(Ground ground, RandomSource random, int x, int z) {
        int top = ground.floor(x, z);
        int height = 1 + random.nextInt(3);
        BlockState log = (random.nextInt(3) == 0 ? GielinorBlocks.BLEACHED_LOG : GielinorBlocks.CHARRED_LOG).get().defaultBlockState();
        for (int y = 1; y <= height; y++) {
            ground.fill(x, top + y, z, log);
        }
    }

    // ---- Ruins ----

    /** A corner of a building: two walls that crumble away from it, with rubble around. */
    private static boolean ruin(Ground ground, RandomSource random, int x, int z) {
        if (!ground.isEven(x, z, 5, 2)) {
            return false;
        }
        int sideX = random.nextBoolean() ? 1 : -1;
        int sideZ = random.nextBoolean() ? 1 : -1;
        int length = 5 + random.nextInt(4);
        for (int i = 0; i < length; i++) {
            int height = Math.max(0, 4 - i * 4 / length - random.nextInt(3) + (i == 0 ? 2 : 0));
            wall(ground, random, x + i * sideX, z, height);
            wall(ground, random, x, z + i * sideZ, height - random.nextInt(2));
        }
        for (int i = 0; i < 9; i++) {
            wall(ground, random, x + random.nextInt(11) - 5, z + random.nextInt(11) - 5, 1);
        }
        return true;
    }

    private static void wall(Ground ground, RandomSource random, int x, int z, int height) {
        int top = ground.floor(x, z);
        for (int y = 1; y <= height; y++) {
            int kind = random.nextInt(10);
            Block block = kind < 4 ? Blocks.CRACKED_STONE_BRICKS : kind < 7 ? Blocks.STONE_BRICKS : kind < 9 ? Blocks.COBBLESTONE
                    : Blocks.CRACKED_DEEPSLATE_BRICKS;
            ground.fill(x, top + y, z, block.defaultBlockState());
        }
    }

    // ---- Bones ----

    private static boolean bones(Ground ground, RandomSource random, int x, int z) {
        if (!ground.isEven(x, z, 3, 2)) {
            return false;
        }
        if (random.nextInt(3) == 0) {
            Ribs.place(ground, random, x, z, 3 + random.nextInt(2), 3);
            return true;
        }
        int pieces = 2 + random.nextInt(3);
        for (int i = 0; i < pieces; i++) {
            int boneX = x + random.nextInt(9) - 4;
            int boneZ = z + random.nextInt(9) - 4;
            Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
            BlockState bone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            int top = ground.floor(boneX, boneZ);
            // They are sunk into the ground.
            ground.set(boneX, top, boneZ, bone);
            if (random.nextInt(3) == 0) {
                ground.fill(boneX, top + 1, boneZ, bone);
            }
        }
        return true;
    }
}
