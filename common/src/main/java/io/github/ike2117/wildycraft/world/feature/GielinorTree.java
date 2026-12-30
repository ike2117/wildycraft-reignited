package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import io.github.ike2117.wildycraft.world.Footpaths;
import io.github.ike2117.wildycraft.world.GroundBlocks;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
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
 * The kinds of tree and giant mushroom in Gielinor. They are shaped like none in vanilla, but made of its wood wherever it has
 * one that fits.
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
    SULLIUSCEP(MushroomShapes::cluster, GielinorBlocks.TERRACOTTA_CAP, GielinorBlocks.TERRACOTTA_CAP),
    MAPLE(RegionShapes::maple, GielinorBlocks.MAPLE_LOG, GielinorBlocks.MAPLE_LEAVES),
    ELVEN_ELDER(RegionShapes::elvenElder, () -> Blocks.DARK_OAK_LOG, () -> Blocks.DARK_OAK_LEAVES),
    ELVEN_PINE(RegionShapes::elvenPine, () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_LEAVES),
    ELVEN_WALL(RegionShapes::elvenWall, () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_LEAVES),
    ELVEN_SNAG(RegionShapes::elvenSnag, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LOG),
    MAGIC_TREE(RegionShapes::magicTree, GielinorBlocks.MAGIC_LOG, GielinorBlocks.MAGIC_LEAVES),
    ISAFDAR_MUSHROOMS(RegionShapes::isafdarMushrooms, () -> Blocks.MUSHROOM_STEM, GielinorBlocks.TEAL_CAP),
    MIRE_SNAG(RegionShapes::deadwood, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    BOG_SNAG(MireShapes::snag, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    MIRE_LOG(MireShapes::log, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    MIRE_WILLOW(MireShapes::willow, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LEAVES),
    MIRE_PATRIARCH(MireShapes::patriarch, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LEAVES),
    MIRE_ROOT(MireShapes::root, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    MIRE_MUSHROOM(MushroomShapes::small, () -> Blocks.MUSHROOM_STEM, () -> Blocks.BROWN_MUSHROOM_BLOCK),
    HAUNTED_TREE(HauntedShapes::tree, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    HAUNTED_PATRIARCH(HauntedShapes::patriarch, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    GLOOM_TREE(HauntedShapes::gloomTree, GielinorBlocks.WILLOW_LOG, () -> Blocks.DARK_OAK_LEAVES),
    DEADFALL(HauntedShapes::deadfall, GielinorBlocks.WILLOW_LOG, GielinorBlocks.WILLOW_LOG),
    BOTTLE_TREE(RegionShapes::bottleTree, GielinorBlocks.WILLOW_LOG, () -> Blocks.OAK_LEAVES),
    JUNGLE_PALM(JungleShapes::palm, GielinorBlocks.PALM_LOG, GielinorBlocks.PALM_LEAVES),
    DATE_PALM(RegionShapes::datePalm, GielinorBlocks.PALM_LOG, GielinorBlocks.PALM_LEAVES),
    COAST_PALM(RegionShapes::coastPalm, GielinorBlocks.PALM_LOG, GielinorBlocks.PALM_LEAVES),
    JUNGLE_SAPLING(JungleShapes::sapling, () -> Blocks.JUNGLE_LOG, () -> Blocks.AZALEA_LEAVES),
    JUNGLE_BUSH(JungleShapes::bush, () -> Blocks.JUNGLE_LOG, () -> Blocks.JUNGLE_LEAVES),
    PALM_SHRUB(RegionShapes::palmShrub, GielinorBlocks.PALM_LOG, GielinorBlocks.PALM_LEAVES),
    MAHOGANY(RegionShapes::mahogany, () -> Blocks.MANGROVE_LOG, () -> Blocks.JUNGLE_LEAVES),
    ARCTIC_PINE(RegionShapes::arcticPine, () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_LEAVES),
    WIND_PINE(RegionShapes::windPine, () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_LEAVES),
    FROST_SNAG(RegionShapes::frostSnag, () -> Blocks.SPRUCE_LOG, () -> Blocks.SPRUCE_LOG),
    DRIFTWOOD(RegionShapes::driftLog, GielinorBlocks.BLEACHED_LOG, GielinorBlocks.BLEACHED_LOG),
    UMBRELLA(RegionShapes::umbrella, () -> Blocks.OAK_LOG, () -> Blocks.OAK_LEAVES),
    CYPRESS(RegionShapes::cypress, () -> Blocks.SPRUCE_LOG, GielinorBlocks.YEW_LEAVES);

    static final Codec<GielinorTree> CODEC = StringRepresentable.fromEnum(GielinorTree::values);
    /** The arrival area and this many blocks around it have no trees. */
    private static final int GLADE = 5;
    /** So many around the ground for Lumbridge Castle have none either, which is more than a tree reaches. */
    private static final int CASTLE_GLADE = 8;
    /** No trunk is closer to the middle of a footpath. */
    static final double PATH_GLADE = 4.6;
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
        if (isGlade(level, pos) || !bears(ground) || Footpaths.isBeside(level, pos.getX(), pos.getZ(), PATH_GLADE)
                || this == WILLOW && !isByWater(level, pos)) {
            return false;
        }
        TreePlan plan = new TreePlan(random);
        shape.accept(plan, random);
        return plan.build(level, pos, wood.get().defaultBlockState(), crown.get().defaultBlockState());
    }

    /** Whether no tree of the worldgen may stand at a place. */
    private static boolean isGlade(WorldGenLevel level, BlockPos pos) {
        if (ArrivalArea.covers(pos.getX(), pos.getZ(), GLADE)) {
            return true;
        }
        LumbridgeSite lumbridge = LumbridgeSite.find(level.getLevel());
        return lumbridge != null && lumbridge.covers(pos.getX(), pos.getZ(), CASTLE_GLADE);
    }

    /** The same as one of a {@link GroveFeature grove}, where {@link #suits} has been asked before. */
    boolean growInGrove(WorldGenLevel level, RandomSource random, BlockPos pos) {
        if (isGlade(level, pos)) {
            return false;
        }
        TreePlan plan = new TreePlan(random);
        shape.accept(plan, random);
        SnowCover snow = new SnowCover(level, pos.getX(), pos.getZ(), TreePlan.REACH);
        boolean placed = plan.plant(level, pos, wood.get().defaultBlockState(), crown.get().defaultBlockState());
        snow.renew();
        return placed;
    }

    /**
     * The same from a sapling, which only stands where it may grow: also by the arrival point, and a willow away from water. A
     * planted palm has no vines, as vanilla's jungle trees from one sapling have none.
     */
    boolean growPlanted(WorldGenLevel level, RandomSource random, BlockPos pos) {
        TreePlan plan = new TreePlan(random);
        shape.accept(plan, random);
        return plan.growUp(level, pos, sapling(), wood.get().defaultBlockState(), crown.get().defaultBlockState());
    }

    /** What people plant to get it. The trees without a sapling, which only a data pack can plant, make do with air. */
    private Block sapling() {
        return switch (this) {
            case WILLOW -> GielinorBlocks.WILLOW_SAPLING.get();
            case YEW -> GielinorBlocks.YEW_SAPLING.get();
            case MAPLE -> GielinorBlocks.MAPLE_SAPLING.get();
            case JUNGLE_PALM, DATE_PALM, COAST_PALM -> GielinorBlocks.PALM_SAPLING.get();
            case MAGIC_TREE -> GielinorBlocks.MAGIC_SAPLING.get();
            default -> Blocks.AIR;
        };
    }

    /** Whether the ground is right for it, whatever else grows there already. */
    boolean suits(Ground ground, BlockPos pos) {
        return bears(ground.get(pos.getX(), pos.getY() - 1, pos.getZ())) && (this != WILLOW || isByWater(ground, pos));
    }

    private static boolean isByWater(Ground ground, BlockPos pos) {
        for (int distance : SHORE) {
            for (int i = 0; i < 8; i++) {
                int x = pos.getX() + (int) Math.round(distance * Math.cos(i * Math.PI / 4));
                int z = pos.getZ() + (int) Math.round(distance * Math.sin(i * Math.PI / 4));
                if (ground.isWetNear(x, z, pos.getY() - 1, BANK)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether this grows on a block. Dead trees stand on any firm ground, and sulliusceps in the tar. */
    private boolean bears(BlockState ground) {
        boolean soil = ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.DIRT) || ground.is(Blocks.COARSE_DIRT)
                || ground.is(Blocks.PODZOL) || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.MUD);
        return switch (this) {
            case CHARRED_SNAG, BLEACHED_SNAG, CHARRED_STUMP, BLEACHED_STUMP, SULLIUSCEP, MIRE_SNAG, BOG_SNAG ->
                    GroundBlocks.isEarth(ground);
            case PALM, JUNGLE_PALM, DATE_PALM, COAST_PALM, PALM_SHRUB -> soil || ground.is(Blocks.SAND);
            case DRIFTWOOD -> ground.is(Blocks.SAND) || ground.is(Blocks.GRAVEL);
            case ARCTIC_PINE, WIND_PINE, FROST_SNAG -> soil || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.GRAVEL)
                    || ground.is(Blocks.TUFF) || ground.is(Blocks.ANDESITE);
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
