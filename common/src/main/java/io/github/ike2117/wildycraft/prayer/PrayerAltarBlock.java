package io.github.ike2117.wildycraft.prayer;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The prayer altar: praying at it (using it with anything but bones) restores Prayer points to full, and offering a
 * bone on it gives more Prayer XP than burying it.
 */
public final class PrayerAltarBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<PrayerAltarBlock> CODEC = simpleCodec(PrayerAltarBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
            Block.box(0, 0, 2, 16, 1, 14),
            Block.box(1, 1, 3, 15, 2, 13),
            Block.box(1, 2, 3, 3, 9, 13),
            Block.box(13, 2, 3, 15, 9, 13),
            Block.box(3, 2, 4, 13, 9, 12),
            Block.box(1, 9, 3, 15, 10, 13),
            Block.box(0, 10, 2, 16, 12, 14),
            Block.box(5, 5, 1.75, 11, 12, 2),
            Block.box(4, 12, 4, 12, 13.25, 10),
            Block.box(1, 12, 10, 3, 16, 12),
            Block.box(13, 12, 10, 15, 16, 12)));

    public PrayerAltarBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected MapCodec<PrayerAltarBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue(FACING), Shapes.block());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(PrayerContent.PRAYER_BONES)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            PrayerProgression.offerBone(serverPlayer, stack, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            PrayerProgression.restoreAtAltar(serverPlayer, pos);
        }
        return InteractionResult.SUCCESS;
    }
}
