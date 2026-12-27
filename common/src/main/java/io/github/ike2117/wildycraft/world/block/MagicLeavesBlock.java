package io.github.ike2117.wildycraft.world.block;

//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
import io.github.ike2117.wildycraft.world.GielinorWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The leaves of a magic tree, which small stars fall from. Only a client that is close shows them, and the server does nothing.
 * The stars in the leaves themselves are part of the texture, and give no light.
 */
public final class MagicLeavesBlock extends GielinorLeavesBlock {
    //? if >=1.21 {
    private static final MapCodec<MagicLeavesBlock> CODEC = simpleCodec(MagicLeavesBlock::new);
    //?}
    /** The game picks some four blocks of a crown in each tick, and one in so many of those drops a star. */
    private static final int RARE = 8;
    /** From the middle of the block to just outside. */
    private static final double OUT = 0.6;

    public MagicLeavesBlock(Properties properties) {
        super(properties);
    }
    //? if >=1.21 {

    @Override
    public MapCodec<MagicLeavesBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(RARE) != 0) {
            return;
        }
        // Most hang below the crown.
        Direction side = random.nextBoolean() ? Direction.DOWN : Direction.getRandom(random);
        if (level.getBlockState(pos.relative(side)).isAir()) {
            level.addParticle(GielinorWorld.MAGIC_STAR.get(), along(pos.getX(), side.getStepX(), random),
                    along(pos.getY(), side.getStepY(), random), along(pos.getZ(), side.getStepZ(), random), 0, 0, 0);
        }
    }

    private static double along(int block, int step, RandomSource random) {
        return block + (step == 0 ? random.nextDouble() : 0.5 + OUT * step);
    }
}
