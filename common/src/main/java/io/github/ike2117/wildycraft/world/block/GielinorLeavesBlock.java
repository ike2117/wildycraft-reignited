package io.github.ike2117.wildycraft.world.block;

//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
//? if >=26.1 {
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
//?}
import net.minecraft.world.level.block.LeavesBlock;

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
