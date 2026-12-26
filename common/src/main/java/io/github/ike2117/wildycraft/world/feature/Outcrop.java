package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Groups of rocks and of tall plants that stand between the trees of a {@link GroveFeature grove}. All are vanilla's blocks. */
enum Outcrop implements StringRepresentable {
    /** Kandarin's grey stones. */
    MOSSY(true, Blocks.STONE, Blocks.ANDESITE, Blocks.MOSSY_COBBLESTONE),
    /** Isafdar's, which are nearly white. */
    PALE(true, Blocks.DIORITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.STONE),
    /** The dark ones of the Fremennik. */
    DARK(false, Blocks.TUFF, Blocks.ANDESITE, Blocks.STONE),
    /** Old ice that the wind has laid bare. */
    ICE(false, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE),
    /** What lies about on Trollheim. */
    TROLLISH(false, Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE),
    /** Varlamore's. */
    SUNLIT(false, Blocks.CALCITE, Blocks.DIORITE, Blocks.STONE),
    /** The same, but some of them are weathered standing stones, pale on a red foot, like the cliffs behind them. */
    WEATHERED(false, Blocks.CALCITE, Blocks.DIORITE, Blocks.STONE),
    SHORE(false, Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE),
    /** A tall one of Trollheim's banded rock, broken into a few leaning spires. */
    CRAG(false),
    /** The same of the Fremennik's dark rock and ice. */
    ICE_CRAG(false),
    CACTI(false),
    REEDS(false),
    /** A thicket of bamboo, highest in the middle. */
    BAMBOO(false),
    /** Ferns, broad leaves and low bushes in the shade of a jungle. */
    UNDERGROWTH(false),
    /** Knotted roots, one or two blocks high, that come up out of Mort Myre and also out of its shallow water. */
    MIRE_ROOTS(false),
    /** The dark stones of Mort Myre, with vines down their sides. */
    MIRE_STONE(false, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.MOSSY_COBBLESTONE),
    /** Ferns as high as a person, dead bushes and knuckles of root in the Haunted Woods. */
    BRAMBLE(false),
    /** The Haunted Woods' stones, darker than those of the swamp. */
    HAUNTED_STONE(false, Blocks.COBBLED_DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.MOSSY_COBBLESTONE);

    static final Codec<Outcrop> CODEC = StringRepresentable.fromEnum(Outcrop::values);
    /** No part is farther from the middle than this along X or Z. */
    static final int REACH = 3;
    /** The most that the ground below rocks may be uneven. */
    private static final int UNEVEN = 2;
    private static final int STEMS = 14;
    /** In percent: how many places beside a dark stone may have a vine. */
    private static final int VINES = 32;
    /** In percent: how many weathered groups are standing stones. */
    private static final int STANDING = 55;
    /** Where the stems of a group of cacti stand. No two are side by side, as they would break each other. */
    private static final int[][] CACTUS = {{0, 0}, {1, 1}, {-1, 1}, {1, -1}, {2, 0}, {-1, -1}, {0, 2}, {-2, 0}, {0, -2}};

    private final boolean mossy;
    private final List<Block> rocks;

    Outcrop(boolean mossy, Block... rocks) {
        this.mossy = mossy;
        this.rocks = List.of(rocks);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether trees keep away from it. A cactus breaks when leaves touch it. */
    boolean isApart() {
        return this != REEDS && this != BAMBOO && this != UNDERGROWTH && this != MIRE_ROOTS && this != BRAMBLE;
    }

    /** Places a group around a column whose ground is at {@code y}. */
    boolean place(WorldGenLevel level, Ground ground, RandomSource random, int x, int y, int z) {
        return switch (this) {
            case CACTI -> cacti(level, ground, random, x, z);
            case REEDS -> reeds(level, ground, random, x, z);
            case WEATHERED -> isStanding(x, z) ? standing(ground, random, x, y, z) : stones(ground, random, x, y, z);
            case CRAG, ICE_CRAG -> crag(ground, random, x, y, z);
            case BAMBOO -> Thicket.bamboo(level, ground, random, x, z);
            case UNDERGROWTH -> Thicket.undergrowth(level, ground, random, x, z);
            case MIRE_ROOTS -> Thicket.roots(level, ground, random, x, z);
            case BRAMBLE -> Thicket.bramble(level, ground, random, x, z);
            case MIRE_STONE, HAUNTED_STONE -> stones(ground, random, x, y, z) | drape(ground, random, x, y, z);
            default -> stones(ground, random, x, y, z);
        };
    }

    /** One large stone and up to three small ones beside it. */
    private boolean stones(Ground ground, RandomSource random, int x, int y, int z) {
        double large = this == SHORE ? 1 + random.nextDouble() * 0.7 : 1.3 + random.nextDouble() * 1.1;
        double tall = large * (0.75 + random.nextDouble() * 0.4);
        int small = random.nextInt(4);
        double angle = random.nextDouble() * 2 * Math.PI;
        boolean placed = false;
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double height = dome(dx, dz, large, tall);
                for (int i = 0; i < small; i++) {
                    double turned = angle + i * 1.9;
                    height = Math.max(height, dome(dx - 2.5 * Math.cos(turned), dz - 2.5 * Math.sin(turned), 0.8, 1));
                }
                placed |= height > 0 && column(ground, random, x + dx, y, z + dz, Mth.floor(height + 0.5));
            }
        }
        return placed;
    }

    /** It follows from the place alone, so that all other groups are what they would be without standing stones. */
    private static boolean isStanding(int x, int z) {
        return Math.floorMod(x * 31 + z * 57, 100) < STANDING;
    }

    /** One stone as high as two people, one of half that beside it and often a low one that has fallen, all worn away to one side. */
    private static boolean standing(Ground ground, RandomSource random, int x, int y, int z) {
        double angle = random.nextDouble() * 2 * Math.PI;
        int stones = 2 + random.nextInt(2);
        boolean placed = false;
        for (int i = 0; i < stones; i++) {
            int stoneX = x + (i == 0 ? 0 : (int) Math.round(2.3 * Math.cos(angle + i * 2.2)));
            int stoneZ = z + (i == 0 ? 0 : (int) Math.round(2.3 * Math.sin(angle + i * 2.2)));
            int tall = i == 0 ? 4 + random.nextInt(2) : 3 - i;
            boolean turned = random.nextInt(2) == 0;
            int foot = 1 + random.nextInt(2);
            placed |= slab(ground, stoneX, y, stoneZ, tall, foot);
            // The rest of it is lower.
            int worn = tall - 1 - random.nextInt(2);
            placed |= i < 2 && slab(ground, stoneX + (turned ? 1 : 0), y, stoneZ + (turned ? 0 : 1), worn, foot);
            placed |= i < 1 && slab(ground, stoneX - (turned ? 0 : 1), y, stoneZ - (turned ? 1 : 0), 1 + random.nextInt(2), foot - 1);
        }
        return placed;
    }

    private static boolean slab(Ground ground, int x, int middle, int z, int height, int foot) {
        int floor = ground.earth(x, z);
        if (floor == Ground.WET || Math.abs(floor - middle) > UNEVEN) {
            return false;
        }
        boolean placed = false;
        for (int up = floor - middle + 1; up <= height; up++) {
            Block rock = up <= foot ? Blocks.TERRACOTTA : Blocks.CALCITE;
            placed |= ground.fill(x, middle + up, z, rock.defaultBlockState());
        }
        return placed;
    }

    /** Vines on some sides of the stones. */
    private boolean drape(Ground ground, RandomSource random, int middleX, int y, int middleZ) {
        boolean placed = false;
        for (int i = 0; i < (2 * REACH + 1) * (2 * REACH + 1); i++) {
            int x = middleX + i % (2 * REACH + 1) - REACH;
            int z = middleZ + i / (2 * REACH + 1) - REACH;
            Direction side = Direction.from2DDataValue(random.nextInt(4));
            if (random.nextInt(100) >= VINES) {
                continue;
            }
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(side), true);
            for (int up = 1; up <= REACH; up++) {
                Block beside = ground.get(x + side.getStepX(), y + up, z + side.getStepZ()).getBlock();
                placed |= rocks.contains(beside) && ground.get(x, y + up, z).isAir() && ground.set(x, y + up, z, vine);
            }
        }
        return placed;
    }

    /** One high spire and two or three lower ones beside it. All lean the same way, and none ends in a needle. */
    private boolean crag(Ground ground, RandomSource random, int x, int y, int z) {
        double angle = random.nextDouble() * 2 * Math.PI;
        double slant = 0.5 + 0.5 * random.nextDouble();
        int spires = 3 + random.nextInt(2);
        double[][] shape = new double[spires][];
        for (int i = 0; i < spires; i++) {
            double out = i == 0 ? 0 : 1.9;
            double turned = angle + 1 + i * 2.1;
            shape[i] = new double[] {out * Math.cos(turned), out * Math.sin(turned), i == 0 ? 5 + random.nextInt(3) : 3 + random.nextInt(2)};
        }
        boolean placed = false;
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                double height = 0;
                double lean = slant * (dx * Math.cos(angle) + dz * Math.sin(angle));
                for (double[] spire : shape) {
                    double off = Math.hypot(dx - spire[0], dz - spire[1]);
                    height = Math.max(height, off > REACH ? 0 : spire[2] - 1.6 * off + lean);
                }
                placed |= height >= 1 && banded(ground, x + dx, y, z + dz, Mth.floor(height + random.nextDouble()));
            }
        }
        return placed;
    }

    /** A column of Trollheim's rock, or of the Fremennik's. Crags stand on ledges, and may reach over the edge of one. */
    private boolean banded(Ground ground, int x, int middle, int z, int height) {
        int floor = ground.earth(x, z);
        if (floor == Ground.WET || Math.abs(floor - middle) > 2 * UNEVEN) {
            return false;
        }
        boolean placed = false;
        for (int y = floor + 1; y <= middle + height; y++) {
            placed |= ground.fill(x, y, z, this == CRAG ? TrollRock.at(x, y, z) : GlacialCliff.at(x, y, z));
        }
        return placed;
    }

    private static double dome(double dx, double dz, double wide, double tall) {
        double left = 1 - (dx * dx + dz * dz) / (wide * wide);
        return left <= 0 ? 0 : tall * Math.sqrt(left) + 0.35;
    }

    private boolean column(Ground ground, RandomSource random, int x, int middle, int z, int height) {
        int floor = ground.earth(x, z);
        if (floor == Ground.WET || Math.abs(floor - middle) > UNEVEN) {
            return false;
        }
        boolean placed = false;
        int top = middle + height;
        for (int y = floor + 1; y <= top; y++) {
            placed |= ground.fill(x, y, z, rocks.get(random.nextInt(rocks.size())).defaultBlockState());
        }
        if (placed && mossy && random.nextInt(3) > 0) {
            placed |= ground.fill(x, top + 1, z, Blocks.MOSS_CARPET.defaultBlockState());
        }
        return placed;
    }

    private static boolean cacti(WorldGenLevel level, Ground ground, RandomSource random, int x, int z) {
        int stems = 2 + random.nextInt(4);
        Rotation turn = Rotation.getRandom(random);
        boolean placed = false;
        for (int i = 0; i < stems; i++) {
            BlockPos off = new BlockPos(CACTUS[i][0], 0, CACTUS[i][1]).rotate(turn);
            placed |= stem(level, ground, x + off.getX(), z + off.getZ(), i == 0 ? 3 + random.nextInt(2) : 1 + random.nextInt(3),
                    Blocks.CACTUS.defaultBlockState());
        }
        return placed;
    }

    private static boolean reeds(WorldGenLevel level, Ground ground, RandomSource random, int x, int z) {
        boolean placed = false;
        for (int i = 0; i < STEMS; i++) {
            int dx = random.nextInt(REACH + 1) - random.nextInt(REACH + 1);
            int dz = random.nextInt(REACH + 1) - random.nextInt(REACH + 1);
            placed |= stem(level, ground, x + dx, z + dz, 2 + random.nextInt(3), Blocks.SUGAR_CANE.defaultBlockState());
        }
        return placed;
    }

    /** One plant on top of another, as far as each has what it needs. */
    private static boolean stem(WorldGenLevel level, Ground ground, int x, int z, int height, BlockState plant) {
        int floor = ground.earth(x, z);
        boolean placed = false;
        for (int y = floor + 1; floor != Ground.WET && y <= floor + height; y++) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!plant.canSurvive(level, pos) || TreeMerge.hangs(ground.get(x, y, z)) || !ground.fill(x, y, z, plant)) {
                break;
            }
            placed = true;
        }
        return placed;
    }
}
