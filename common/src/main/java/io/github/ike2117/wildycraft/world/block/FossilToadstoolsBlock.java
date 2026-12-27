package io.github.ike2117.wildycraft.world.block;

//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
//? if >=26.1 {
import net.minecraft.world.level.block.VegetationBlock;
//?} else {
/*import net.minecraft.world.level.block.BushBlock;
*///?}
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A few little mushrooms, wherever grass would grow and in any light. */
//? if >=26.1 {
public final class FossilToadstoolsBlock extends VegetationBlock {
//?} else {
/*public final class FossilToadstoolsBlock extends BushBlock {
*///?}
    //? if >=1.21 {
    private static final MapCodec<FossilToadstoolsBlock> CODEC = simpleCodec(FossilToadstoolsBlock::new);
    //?}
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 9, 14);

    public FossilToadstoolsBlock(Properties properties) {
        super(properties);
    }
    //? if >=1.21 {

    @Override
    protected MapCodec<FossilToadstoolsBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    //? if >=1.21 {
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    //?} else {
    /*@SuppressWarnings("deprecation") // Only calling it is.
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
    *///?}
        return SHAPE;
    }
}
