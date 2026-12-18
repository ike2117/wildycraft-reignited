package io.github.ike2117.wildycraft.block;

import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
//? if >=1.21.5 {
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
//?}

/**
 * Magic Leaves ({@code BlockRSLeaves}): jungle leaves tinted purple. Like 1.7.10 leaves they decay when no log is
 * within four steps through leaves, rather than six. Drops, including the Bird's Nest, are in the loot table.
 */
public class MagicLeavesBlock extends LeavesBlock {
    /** BlockRSLeaves.colorMultiplier: 9843450, as an opaque ARGB color. */
    public static final int COLOR = 0xFF9632FA;
    /** BlockRSLeaves.updateTick searches four blocks out for a log. */
    public static final int DECAY_DISTANCE = 4;

    //? if >=1.21 {
    public static final MapCodec<MagicLeavesBlock> CODEC = simpleCodec(MagicLeavesBlock::new);
    //?}

    public MagicLeavesBlock(Properties properties) {
        //? if >=1.21.5 {
        // 1.7.10 leaves dripped water in the rain but never shed leaf particles.
        super(0.0F, properties);
        //?} else {
        /*super(properties);
        *///?}
    }

    //? if >=1.21.5 {
    @Override
    public MapCodec<? extends MagicLeavesBlock> codec() {
        return CODEC;
    }

    @Override
    protected void spawnFallingLeavesParticle(Level level, BlockPos pos, RandomSource random) {
    }
    //?} elif >=1.21 {
    /*@Override
    public MapCodec<? extends LeavesBlock> codec() {
        return CODEC;
    }
    *///?}

    @Override
    protected boolean decaying(BlockState state) {
        return !state.getValue(PERSISTENT) && state.getValue(DISTANCE) > DECAY_DISTANCE;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return decaying(state);
    }
}
