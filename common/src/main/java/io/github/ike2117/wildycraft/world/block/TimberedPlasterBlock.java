package io.github.ike2117.wildycraft.world.block;

import net.minecraft.core.BlockPos;
//? if >=26.1 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//? if <26.1 {
/*import net.minecraft.world.item.Items;
*///?}
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** Plaster in a frame of timber with a slanting brace. An axe turns the brace of a placed block. */
public final class TimberedPlasterBlock extends Block {
    public static final EnumProperty<Pattern> PATTERN = EnumProperty.create("pattern", Pattern.class);

    /** How the braces run, as one sees them on every side: {@code LEFT} falls to the right, and {@code RIGHT} rises to it. */
    public enum Pattern implements StringRepresentable {
        CROSS("cross"), LEFT("left"), RIGHT("right");

        private final String name;

        Pattern(String name) {
            this.name = name;
        }

        /** What an axe makes of it. */
        Pattern next() {
            return switch (this) {
                case CROSS -> LEFT;
                case LEFT -> RIGHT;
                case RIGHT -> CROSS;
            };
        }

        Pattern mirrored() {
            return switch (this) {
                case CROSS -> CROSS;
                case LEFT -> RIGHT;
                case RIGHT -> LEFT;
            };
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public TimberedPlasterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PATTERN, Pattern.CROSS));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PATTERN);
    }

    /** As with stripping logs, somebody who has a shield in the other hand means to raise that. */
    private static boolean canTurn(ItemStack stack, Player player, InteractionHand hand) {
        return stack.is(ItemTags.AXES) && player.getAbilities().mayBuild
                && !(hand == InteractionHand.MAIN_HAND && isShield(player.getOffhandItem()));
    }

    private static boolean isShield(ItemStack stack) {
        //? if >=26.1 {
        return stack.has(DataComponents.BLOCKS_ATTACKS);
        //?} else {
        /*return stack.is(Items.SHIELD);
        *///?}
    }

    /** On both sides, as with stripping logs, so that the player sees it at once. The game counts the axe as used by itself. */
    private static void turn(ItemStack axe, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        BlockState next = state.setValue(PATTERN, state.getValue(PATTERN).next());
        if (!level.setBlock(pos, next, UPDATE_ALL_IMMEDIATE)) {
            return;
        }
        level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1, 1);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, next));
        //? if >=26.1 {
        axe.hurtAndBreak(1, player, hand);
        //?} elif >=1.21 {
        /*axe.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        *///?} else {
        /*axe.hurtAndBreak(1, player, holder -> holder.broadcastBreakEvent(hand));
        *///?}
    }

    //? if >=26.1 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!canTurn(stack, player, hand)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        turn(stack, state, level, pos, player, hand);
        return InteractionResult.SUCCESS;
    }
    //?} elif >=1.21 {
    /*@Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!canTurn(stack, player, hand)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        turn(stack, state, level, pos, player, hand);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    *///?} else {
    /*@Override
    @SuppressWarnings("deprecation") // Block#use is the interaction hook on 1.20.1.
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canTurn(stack, player, hand)) {
            return InteractionResult.PASS;
        }
        turn(stack, state, level, pos, player, hand);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    *///?}

    //? if >=1.21 {
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : state.setValue(PATTERN, state.getValue(PATTERN).mirrored());
    }
    //?} else {
    /*@Override
    @SuppressWarnings("deprecation") // The hook on 1.20.1.
    public BlockState mirror(BlockState state, Mirror mirror) {
        return mirror == Mirror.NONE ? state : state.setValue(PATTERN, state.getValue(PATTERN).mirrored());
    }
    *///?}
}
