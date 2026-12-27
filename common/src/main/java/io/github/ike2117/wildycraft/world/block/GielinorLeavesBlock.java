package io.github.ike2117.wildycraft.world.block;

//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=26.1 {
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
//?}
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Leaves that drop no particles, which 26.1 would otherwise ask for. */
public class GielinorLeavesBlock extends LeavesBlock {
    //? if >=1.21 {
    private static final MapCodec<GielinorLeavesBlock> CODEC = simpleCodec(GielinorLeavesBlock::new);
    //?}

    public GielinorLeavesBlock(Properties properties) {
        //? if >=26.1 {
        super(0, properties);
        //?} else {
        /*super(properties);
        *///?}
    }

    // Forge and NeoForge ask every block for these two. Vanilla has no such methods, so there is nothing to override here.

    /** How easily fire eats it: like vanilla's leaves, unless they are full of water. */
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(WATERLOGGED) ? 0 : 60;
    }

    /** How easily it catches fire. */
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(WATERLOGGED) ? 0 : 30;
    }
    //? if >=1.21 {

    @Override
    public MapCodec<? extends GielinorLeavesBlock> codec() {
        return CODEC;
    }
    //?}
    //? if >=26.1 {

    @Override
    protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
        // None.
    }
    //?}
}
