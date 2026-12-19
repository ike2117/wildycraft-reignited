package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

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

    // Blood Wood supports the giant trees' oak canopies, but never sustained Magic Leaves.
    @Override
    //? if >=26.1 {
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level,
            net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbor,
            BlockState adjacent, RandomSource random) {
        if (adjacent.is(ModBlocks.BLOOD_WOOD.get())) ticks.scheduleTick(pos, this, 1);
        return super.updateShape(state, level, ticks, pos, side, neighbor, adjacent, random);
    //?} else {
    /*public BlockState updateShape(BlockState state, Direction side, BlockState adjacent,
            net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighbor) {
        if (adjacent.is(ModBlocks.BLOOD_WOOD.get())) level.scheduleTick(pos, this, 1);
        return super.updateShape(state, side, adjacent, level, pos, neighbor);
    *///?}
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int distance = LeavesBlock.DECAY_DISTANCE;
        for (Direction side : Direction.values()) {
            var neighbor = level.getBlockState(pos.relative(side));
            if (!neighbor.is(ModBlocks.BLOOD_WOOD.get())) {
                distance = Math.min(distance, getOptionalDistanceAt(neighbor).orElse(LeavesBlock.DECAY_DISTANCE) + 1);
            }
        }
        level.setBlockAndUpdate(pos, state.setValue(DISTANCE, distance));
    }

    @Override
    protected boolean decaying(BlockState state) {
        return !state.getValue(PERSISTENT) && state.getValue(DISTANCE) > DECAY_DISTANCE;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return decaying(state);
    }
}
