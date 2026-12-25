package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.block.GielinorBlocks;
import io.github.ike2117.wildycraft.world.carver.ArrivalArea;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The kinds of tree and giant mushroom in Gielinor. Oaks and mushrooms are shaped like none in vanilla, but made of its oak and
 * on its stems.
 */
enum GielinorTree implements StringRepresentable {
    COMMON(TreeShapes::common, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES),
    OAK(TreeShapes::oak, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES),
    GREAT_OAK(TreeShapes::greatOak, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES),
    SHRUB(TreeShapes::shrub, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES),
    /** Only by the water. */
    WILLOW(TreeShapes::willow, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LEAVES),
    YEW(TreeShapes::yew, GielinorBlocks.YEW_LOG, GielinorBlocks.YEW_LEAVES),
    CHARRED_SNAG(TreeShapes::snag, GielinorBlocks.CHARRED_LOG, GielinorBlocks.CHARRED_LOG),
    BLEACHED_SNAG(TreeShapes::snag, GielinorBlocks.BLEACHED_LOG, GielinorBlocks.BLEACHED_LOG),
    CHARRED_STUMP(TreeShapes::stump, GielinorBlocks.CHARRED_LOG, GielinorBlocks.CHARRED_LOG),
    BLEACHED_STUMP(TreeShapes::stump, GielinorBlocks.BLEACHED_LOG, GielinorBlocks.BLEACHED_LOG),
    TEAK(TreeShapes::teak, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES),
    PALM(TreeShapes::palm, () -> Blocks.OAK_LOG, GielinorBlocks.WILLOW_LEAVES),
    TALL_MUSHROOM(MushroomShapes::tall, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.YELLOW_CAP),
    YELLOW_BELL(MushroomShapes::bell, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.YELLOW_CAP),
    SLATE_BELL(MushroomShapes::bell, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.SLATE_CAP),
    TERRACOTTA_BELL(MushroomShapes::bell, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.TERRACOTTA_CAP),
    SMALL_MUSHROOM(MushroomShapes::small, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.YELLOW_CAP),
    MUSHTREE(MushroomShapes::mushtree, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.TERRACOTTA_CAP),
    SULLIUSCEP(MushroomShapes::cluster, GielinorBlocks.TERRACOTTA_CAP, GielinorBlocks.TERRACOTTA_CAP);

    static final Codec<GielinorTree> CODEC = StringRepresentable.fromEnum(GielinorTree::values);
    /** The arrival area and this many blocks around it have no trees. */
    private static final int GLADE = 5;
    private static final int[] SHORE = {3, 6, 9};
    /** The farthest below a willow's foot that water may be. */
    private static final int BANK = 3;

    private final BiConsumer<TreePlan, RandomSource> shape;
    private final Supplier<Block> wood;
    private final Supplier<Block> crown;

    GielinorTree(BiConsumer<TreePlan, RandomSource> shape, Supplier<Block> wood, Supplier<Block> crown) {
        this.shape = shape;
        this.wood = wood;
        this.crown = crown;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Lets one grow at the first free block above the ground, or returns false if it cannot be there. */
    boolean grow(WorldGenLevel level, RandomSource random, BlockPos pos) {
        BlockState ground = level.getBlockState(pos.below());
        if (ArrivalArea.covers(pos.getX(), pos.getZ(), GLADE) || !bears(ground)
                || this == WILLOW && !isByWater(level, pos)) {
            return false;
        }
        TreePlan plan = new TreePlan(random);
        shape.accept(plan, random);
        return plan.build(level, pos, wood.get().defaultBlockState(), crown.get().defaultBlockState());
    }

    /** Whether this grows on a block. Dead trees stand on any firm ground, and sulliusceps in the tar. */
    private boolean bears(BlockState ground) {
        boolean soil = ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT) || ground.is(Blocks.COARSE_DIRT)
                || ground.is(Blocks.PODZOL) || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.MUD);
        return switch (this) {
            case CHARRED_SNAG, BLEACHED_SNAG, CHARRED_STUMP, BLEACHED_STUMP, SULLIUSCEP ->
                    GroundBlocks.isEarth(ground);
            case PALM -> soil || ground.is(Blocks.SAND);
            default -> soil;
        };
    }

    private static boolean isByWater(WorldGenLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos near = new BlockPos.MutableBlockPos();
        for (int distance : SHORE) {
            for (int i = 0; i < 8; i++) {
                int x = pos.getX() + (int) Math.round(distance * Math.cos(i * Math.PI / 4));
                int z = pos.getZ() + (int) Math.round(distance * Math.sin(i * Math.PI / 4));
                near.set(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (Math.abs(pos.getY() - 1 - near.getY()) <= BANK && level.getBlockState(near).is(Blocks.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }
}
