package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
//? if >=1.21.5 {
import net.minecraft.world.level.block.VegetationBlock;
//?} else {
/*import net.minecraft.world.level.block.BushBlock;
*///?}

/**
 * The Magic Sapling ({@code BlockMagicSapling}). On a random tick with enough light it is first marked, then grows on
 * a later tick; bone meal marks it and tries to grow it at once ({@code MagicEvent.bonemealUsed}). A failed attempt
 * leaves the marked sapling in place. Only Gielinor Soil or Ash below lets the tree grow ({@link MagicTreeGrower}).
 */
//? if >=1.21.5 {
public class MagicSaplingBlock extends VegetationBlock implements BonemealableBlock {
//?} else {
/*public class MagicSaplingBlock extends BushBlock implements BonemealableBlock {
*///?}
    /** 1 once the sapling is marked to grow (metadata bit 8 in 1.7.10). */
    public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
    // setBlockBounds(0.5 - 0.4, 0, 0.5 - 0.4, 0.5 + 0.4, 0.8, 0.5 + 0.4).
    private static final VoxelShape SHAPE = Block.box(1.6, 0.0, 1.6, 14.4, 12.8, 14.4);

    //? if >=1.21 {
    public static final MapCodec<MagicSaplingBlock> CODEC = simpleCodec(MagicSaplingBlock::new);
    //?}

    public MagicSaplingBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    //? if >=1.21.5 {
    @Override
    protected MapCodec<? extends MagicSaplingBlock> codec() {
        return CODEC;
    }
    //?} elif >=1.21 {
    /*@Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }
    *///?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /**
     * BlockFlower placement: grass, dirt and farmland, plus the Gielinor blocks whose {@code canSustainPlant} accepts
     * every bush (soil, farmland and sand). Ash does not, so a sapling cannot normally stand on it: placing Ash under an
     * existing sapling updates the sapling, which then pops off. Only a sapling that ends up over Ash without that
     * update, such as one forced there, grows the Blood Wood variant.
     */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND)
                || state.is(ModBlocks.GIELINOR_FARMLAND.get()) || state.is(ModBlocks.GIELINOR_SAND.get());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getMaxLocalRawBrightness(pos.above()) >= 9 && random.nextInt(7) == 0) {
            markOrGrow(level, pos, state, random);
        }
    }

    private static void markOrGrow(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_INVISIBLE);
        } else {
            growTree(level, pos, state, random);
        }
    }

    /** BlockMagicSapling.growTree: clears the sapling, then puts it back if the tree does not fit. */
    private static void growTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_INVISIBLE);
        if (!MagicTreeGrower.grow(level, pos, random)) {
            level.setBlock(pos, state, Block.UPDATE_INVISIBLE);
        }
    }

    //? if >=1.20.2 {
    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }
    //?} else {
    /*@Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean isClient) {
        return true;
    }
    *///?}

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /** BlockMagicSapling.fertilize: mark the sapling, then try to grow it straight away. */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockState marked = state.setValue(STAGE, 1);
        level.setBlock(pos, marked, Block.UPDATE_INVISIBLE);
        growTree(level, pos, marked, random);
    }
}
