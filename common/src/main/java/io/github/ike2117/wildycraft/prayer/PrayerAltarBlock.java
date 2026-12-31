package io.github.ike2117.wildycraft.prayer;

import com.mojang.serialization.Codec;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
//?}
//? if <26.1 {
/*import java.util.EnumMap;
*///?}
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.ItemInteractionResult;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The prayer altar: praying at it (using it with anything but an offering) restores Prayer points to full, and using
 * an item in {@code #wildycraft:prayer_offerings} on it offers every matching item the player carries, for more Prayer
 * XP than burying. Each {@link Tier} has its own multiplier.
 */
public final class PrayerAltarBlock extends HorizontalDirectionalBlock {
    //? if >=1.21 {
    public static final MapCodec<PrayerAltarBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Tier.CODEC.fieldOf("tier").forGetter(PrayerAltarBlock::tier),
            propertiesCodec()).apply(instance, PrayerAltarBlock::new));
    //?}
    private static final Map<Direction, VoxelShape> SHAPES = rotateHorizontal(Shapes.or(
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

    private final Tier tier;

    public PrayerAltarBlock(Tier tier, Properties properties) {
        super(properties);
        this.tier = Objects.requireNonNull(tier, "tier");
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    public Tier tier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    //? if >=1.21 {
    @Override
    protected MapCodec<PrayerAltarBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue(FACING), Shapes.block());
    }

    /** Like vanilla's job sites: it is no full block, but nobody walks through it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
    //?} else {
    /*@Override
    @SuppressWarnings("deprecation") // Block#getShape is the shape hook on 1.20.1.
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.getOrDefault(state.getValue(FACING), Shapes.block());
    }

    /^* Like vanilla's job sites: it is no full block, but nobody walks through it. ^/
    @Override
    @SuppressWarnings("deprecation") // Block#isPathfindable is the hook of the pathfinder on 1.20.1.
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }
    *///?}

    //? if >=26.1 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(PrayerContent.PRAYER_OFFERINGS)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        offer(player, stack, pos);
        return InteractionResult.CONSUME;
    }
    //?} elif >=1.21 {
    /*@Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(PrayerContent.PRAYER_OFFERINGS)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        offer(player, stack, pos);
        return ItemInteractionResult.CONSUME;
    }
    *///?}

    //? if >=1.21 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        restore(player, pos);
        return InteractionResult.CONSUME;
    }
    //?} else {
    /*@Override
    @SuppressWarnings("deprecation") // Block#use is the interaction hook on 1.20.1.
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(PrayerContent.PRAYER_OFFERINGS)) {
            offer(player, stack, pos);
        } else {
            restore(player, pos);
        }
        return InteractionResult.CONSUME;
    }
    *///?}

    private void offer(Player player, ItemStack stack, BlockPos pos) {
        if (player instanceof ServerPlayer serverPlayer) {
            PrayerProgression.offerAtAltar(serverPlayer, tier, stack, pos);
        }
    }

    private static void restore(Player player, BlockPos pos) {
        if (player instanceof ServerPlayer serverPlayer) {
            PrayerProgression.restoreAtAltar(serverPlayer, pos);
        }
    }

    /** The north-facing shape and its copies turned to face the other horizontal directions. */
    private static Map<Direction, VoxelShape> rotateHorizontal(VoxelShape north) {
        //? if >=26.1 {
        return Shapes.rotateHorizontal(north);
        //?} else {
        /*Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        VoxelShape shape = north;
        Direction facing = Direction.NORTH;
        for (int turn = 0; turn < 4; turn++) {
            shapes.put(facing, shape);
            shape = rotateClockwise(shape);
            facing = facing.getClockWise();
        }
        return shapes;
        *///?}
    }
    //? if <26.1 {

    /*/^* One quarter turn clockwise seen from above: (x, z) becomes (1 - z, x). ^/
    private static VoxelShape rotateClockwise(VoxelShape shape) {
        VoxelShape[] rotated = {Shapes.empty()};
        shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> rotated[0] = Shapes.or(rotated[0],
                Shapes.box(1.0 - maxZ, minY, minX, 1.0 - minZ, maxY, maxX)));
        return rotated[0];
    }
    *///?}

    /** Altar finishes and what offering at them is worth. */
    public enum Tier implements StringRepresentable {
        /** Craftable; mined normally. */
        OAK("oak", 2.0, 0.0, false),
        /** Found, not crafted; needs Silk Touch to move. Lit candles next to it raise the multiplier. */
        GILDED("gilded", 2.5, 0.0, true),
        /** Found, not crafted; never drops. Each offered item has a chance to be saved. */
        DARK("dark", 3.5, 0.5, false);

        public static final Codec<Tier> CODEC = StringRepresentable.fromEnum(Tier::values);

        private final String name;
        private final double multiplier;
        private final double saveChance;
        private final boolean candleBonus;

        Tier(String name, double multiplier, double saveChance, boolean candleBonus) {
            this.name = name;
            this.multiplier = multiplier;
            this.saveChance = saveChance;
            this.candleBonus = candleBonus;
        }

        /** Prayer XP multiplier per offered item, before any candle bonus. */
        public double multiplier() {
            return multiplier;
        }

        /** Independent chance, per offered item, that the item is not consumed. */
        public double saveChance() {
            return saveChance;
        }

        /** Whether adjacent lit candles raise the multiplier. */
        public boolean candleBonus() {
            return candleBonus;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
