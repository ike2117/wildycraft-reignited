package io.github.ike2117.wildycraft.world.feature;

import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.WildernessLava;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * One scar of an old war: a trench, what is left of a wall, or bones. They lie along front lines, with empty land between
 * those. Nothing in them is worth taking. {@link WarCratersFeature} adds the craters.
 */
public final class WarzoneFeature extends Feature<NoneFeatureConfiguration> {
    /** Nothing is placed farther than this from the origin along X or Z. */
    private static final int REACH = 13;
    /** The walls of a ruin are this long at most, and the ground under them this uneven. */
    private static final int WALL = 8;
    private static final int SHORTEST_WALL = 3;
    private static final int UNEVEN = 2;
    /** Rubble lies this far from the corner of a ruin. */
    private static final int RUBBLE = 5;
    /** How far lava is from anything here. */
    private static final double OFF_LAVA = 2;
    private static final int TRENCH = 2;

    public WarzoneFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        int x = origin.getX();
        int z = origin.getZ();
        if (!WarCratersFeature.isStruck(Ground.noise(level, "gielinor_scars"), random, x, z)) {
            return false;
        }
        Ground ground = new Ground(level);
        int kind = random.nextInt(100);
        // The rest are craters.
        if (kind >= 100 - WarCratersFeature.SHARE || WildernessLava.of(level).isNear(x, z, REACH, OFF_LAVA)) {
            return false;
        }
        if (kind < 16) {
            return trench(ground, random, x, z);
        }
        return kind < 38 ? ruin(ground, random, x, z) : bones(ground, random, x, z);
    }

    // ---- Trenches ----

    /** A zigzag {@link #TRENCH} blocks deep, with the soil thrown up on one side and stakes in it. */
    private static boolean trench(Ground ground, RandomSource random, int x, int z) {
        boolean alongX = random.nextBoolean();
        int side = random.nextBoolean() ? 1 : -1;
        int across = 0;
        boolean placed = false;
        for (int i = -REACH + 1; i < REACH; i++) {
            int turn = Math.floorMod(i, 8);
            across += turn == 3 ? 1 : turn == 7 ? -1 : 0;
            placed |= trenchSlice(ground, random, alongX ? x + i : x + across, alongX ? z + across : z + i, alongX, side);
        }
        return placed;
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
            if (!ground.isLevel(columnX, columnZ, height, 1) || !ground.isEarth(columnX, height - 3, columnZ)
                    || !ground.isEarth(columnX, height - 4, columnZ)) {
                return false;
            }
        }
        boolean placed = false;
        for (int i = 0; i <= 1; i++) {
            placed |= dig(ground, random, x + i * stepX, height - TRENCH, z + i * stepZ);
        }
        int bankX = x + (side > 0 ? 2 : -1) * stepX;
        int bankZ = z + (side > 0 ? 2 : -1) * stepZ;
        int bank = ground.floor(bankX, bankZ) + 1;
        placed |= ground.fill(bankX, bank, bankZ, GroundBlocks.scorched(random).defaultBlockState());
        if (random.nextInt(4) == 0) {
            placed |= stake(ground, random, bankX + side * stepX, bankZ + side * stepZ);
        }
        return placed;
    }

    private static boolean dig(Ground ground, RandomSource random, int x, int bottom, int z) {
        boolean placed = false;
        for (int y = bottom + TRENCH + 1; y > bottom; y--) {
            placed |= ground.put(x, y, z, Blocks.AIR);
        }
        return ground.put(x, bottom, z, GroundBlocks.scorched(random)) || placed;
    }

    private static boolean stake(Ground ground, RandomSource random, int x, int z) {
        int top = ground.floor(x, z);
        boolean placed = ground.isEarth(x, top, z);
        int height = 1 + random.nextInt(3);
        BlockState log = (random.nextInt(3) == 0 ? GielinorBlocks.BLEACHED_LOG : GielinorBlocks.CHARRED_LOG).get().defaultBlockState();
        for (int y = 1; placed && y <= height; y++) {
            placed = ground.fill(x, top + y, z, log);
        }
        return placed;
    }

    // ---- Ruins ----

    /** A corner of a building: two walls that crumble away from it, with rubble around. */
    private static boolean ruin(Ground ground, RandomSource random, int x, int z) {
        if (!ground.isEven(x, z, SHORTEST_WALL, UNEVEN)) {
            return false;
        }
        int sideX = random.nextBoolean() ? 1 : -1;
        int sideZ = random.nextBoolean() ? 1 : -1;
        int longest = WALL - random.nextInt(4);
        int length = Math.min(length(ground, x, z, sideX, 0, longest), length(ground, x, z, 0, sideZ, longest));
        boolean placed = false;
        for (int i = 0; i < length; i++) {
            int height = Math.max(0, 4 - i * 4 / length - random.nextInt(3) + (i == 0 ? 2 : 0));
            placed |= wall(ground, random, x + i * sideX, z, height);
            placed |= wall(ground, random, x, z + i * sideZ, height - random.nextInt(2));
        }
        int middle = ground.floor(x + sideX, z + sideZ);
        for (int i = 0; i < 9; i++) {
            int rubbleX = x + random.nextInt(2 * RUBBLE + 1) - RUBBLE;
            int rubbleZ = z + random.nextInt(2 * RUBBLE + 1) - RUBBLE;
            placed |= ground.isLevel(rubbleX, rubbleZ, middle, UNEVEN) && wall(ground, random, rubbleX, rubbleZ, 1);
        }
        return placed;
    }

    /** How long a wall can be before the ground gets too uneven for it or something else stands there. */
    private static int length(Ground ground, int x, int z, int stepX, int stepZ, int longest) {
        int height = ground.floor(x, z);
        int length = 1;
        while (length < longest && ground.isLevel(x + length * stepX, z + length * stepZ, height, UNEVEN)) {
            length++;
        }
        return length;
    }

    private static boolean wall(Ground ground, RandomSource random, int x, int z, int height) {
        int top = ground.floor(x, z);
        boolean placed = false;
        for (int y = 1; y <= height; y++) {
            int kind = random.nextInt(10);
            Block block = kind < 4 ? Blocks.CRACKED_STONE_BRICKS : kind < 7 ? Blocks.STONE_BRICKS : kind < 9 ? Blocks.COBBLESTONE
                    : Blocks.CRACKED_DEEPSLATE_BRICKS;
            placed |= ground.fill(x, top + y, z, block.defaultBlockState());
        }
        return placed;
    }

    // ---- Bones ----

    private static boolean bones(Ground ground, RandomSource random, int x, int z) {
        if (!ground.isEven(x, z, 3, 2)) {
            return false;
        }
        if (random.nextInt(3) == 0) {
            return ground.isEven(x, z, 4, 2) && Ribs.place(ground, random, x, z, 3 + random.nextInt(2), 3);
        }
        int height = ground.floor(x, z);
        int pieces = 2 + random.nextInt(3);
        boolean placed = false;
        for (int i = 0; i < pieces; i++) {
            int boneX = x + random.nextInt(9) - 4;
            int boneZ = z + random.nextInt(9) - 4;
            Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
            BlockState bone = Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            int top = ground.floor(boneX, boneZ);
            if (!ground.isLevel(boneX, boneZ, height, 4)) {
                continue;
            }
            // They are sunk into the ground.
            placed |= ground.set(boneX, top, boneZ, bone);
            if (random.nextInt(3) == 0) {
                placed |= ground.fill(boneX, top + 1, boneZ, bone);
            }
        }
        return placed;
    }
}
