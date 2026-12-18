package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
//? if >=1.20.5 {
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
//?}
//? if >=1.21.2 {
import net.minecraft.world.level.ScheduledTickAccess;
//?} else {
/*import net.minecraft.world.level.LevelAccessor;
*///?}
//? if >=1.21.5 {
import net.minecraft.world.level.block.VegetationBlock;
//?} else {
/*import net.minecraft.world.level.block.BushBlock;
*///?}
//? if >=1.21.11 {
import net.minecraft.world.level.gamerules.GameRules;
//?} else {
/*import net.minecraft.world.level.GameRules;
*///?}

/**
 * Gielinor Farmland ({@code BlockRSFarmland}). Made by tilling Gielinor Soil and turned back into it, never into
 * vanilla dirt. Water up to five blocks away horizontally and up to two blocks above hydrates it, a wider area than
 * vanilla farmland. The block is 15/16 high but collides as a full cube, as in 1.7.10. It shares vanilla farmland's
 * {@code moisture} property, which the crop growth rules of 26.1 read.
 */
public class GielinorFarmlandBlock extends Block {
    public static final IntegerProperty MOISTURE = BlockStateProperties.MOISTURE;
    private static final int MAX_MOISTURE = 7;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);

    //? if >=1.21 {
    public static final MapCodec<GielinorFarmlandBlock> CODEC = simpleCodec(GielinorFarmlandBlock::new);
    //?}

    public GielinorFarmlandBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MOISTURE, 0));
    }

    //? if >=1.21 {
    @Override
    protected MapCodec<? extends GielinorFarmlandBlock> codec() {
        return CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MOISTURE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // BlockRSFarmland.getCollisionBoundingBoxFromPool: a full cube.
    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    /** BlockRSFarmland.onNeighborBlockChange: a solid block on top turns it back into soil. */
    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.getBlockState(pos.above()).isSolid();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos())
                ? defaultBlockState()
                : ModBlocks.GIELINOR_SOIL.get().defaultBlockState();
    }

    //? if >=1.21.2 {
    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction direction, BlockPos neighborPos, BlockState neighborState,
                                     RandomSource random) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return ModBlocks.GIELINOR_SOIL.get().defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }
    //?} else {
    /*@Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return ModBlocks.GIELINOR_SOIL.get().defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }
    *///?}

    /** BlockRSFarmland.updateTick, which 1.7.10 ran on random ticks. */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int moisture = state.getValue(MOISTURE);
        if (isNearWater(level, pos) || level.isRainingAt(pos.above())) {
            if (moisture < MAX_MOISTURE) {
                level.setBlock(pos, state.setValue(MOISTURE, MAX_MOISTURE), Block.UPDATE_CLIENTS);
            }
        } else if (moisture > 0) {
            level.setBlock(pos, state.setValue(MOISTURE, moisture - 1), Block.UPDATE_CLIENTS);
        } else if (!hasPlant(level, pos)) {
            turnToSoil(null, level, pos);
        }
    }

    //? if >=1.21.5 {
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        trample(level, pos, entity, (float) fallDistance);
        super.fallOn(level, state, pos, entity, fallDistance);
    }
    //?} else {
    /*@Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        trample(level, pos, entity, fallDistance);
        super.fallOn(level, state, pos, entity, fallDistance);
    }
    *///?}

    /** BlockRSFarmland.onFallenUpon: any entity can trample it; only players do when mob griefing is off. */
    private static void trample(Level level, BlockPos pos, Entity entity, float fallDistance) {
        if (level instanceof ServerLevel serverLevel && level.getRandom().nextFloat() < fallDistance - 0.5F
                && (entity instanceof Player || mobGriefing(serverLevel))) {
            turnToSoil(entity, level, pos);
        }
    }

    private static boolean mobGriefing(ServerLevel level) {
        //? if >=1.21.11 {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
        //?} else {
        /*return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        *///?}
    }

    private static void turnToSoil(Entity entity, Level level, BlockPos pos) {
        // Both blocks collide as full cubes, so nothing standing on top needs to be pushed up.
        BlockState soil = ModBlocks.GIELINOR_SOIL.get().defaultBlockState();
        level.setBlockAndUpdate(pos, soil);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, soil));
    }

    /** BlockRSFarmland.isNearbyWater: five blocks out horizontally, from this layer up to two above. */
    private static boolean isNearWater(LevelReader level, BlockPos pos) {
        for (BlockPos nearby : BlockPos.betweenClosed(pos.offset(-5, 0, -5), pos.offset(5, 2, 5))) {
            if (level.getFluidState(nearby).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** BlockRSFarmland.hasPlant: it sustains every bush-type plant, so any bush on top keeps it from drying out. */
    private static boolean hasPlant(BlockGetter level, BlockPos pos) {
        //? if >=1.21.5 {
        return level.getBlockState(pos.above()).getBlock() instanceof VegetationBlock;
        //?} else {
        /*return level.getBlockState(pos.above()).getBlock() instanceof BushBlock;
        *///?}
    }

    // Pick-block gives Gielinor Soil (BlockRSFarmland.getItem).
    //? if >=1.21.4 {
    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(ModBlocks.GIELINOR_SOIL.get());
    }
    //?} elif >=1.21 {
    /*@Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.GIELINOR_SOIL.get());
    }
    *///?} else {
    /*@Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.GIELINOR_SOIL.get());
    }
    *///?}

    /**
     * The extra point of hoe wear for tilling Gielinor Soil: 1.7.10 {@code MagicEvent.hoeUse} damaged the hoe once and
     * the hoe damaged itself again, so a successful till costs two points where vanilla dirt costs one. Call it only for
     * a till that happens, before or after the hoe's own wear. It does nothing on the client or without a player, and
     * {@code hurtAndBreak} skips Creative, unbreakable items and Unbreaking rolls and ignores an already broken stack.
     */
    public static void damageHoe(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || context.getLevel().isClientSide()) {
            return;
        }
        //? if >=1.20.5 {
        EquipmentSlot slot = context.getHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        context.getItemInHand().hurtAndBreak(1, player, slot);
        //?} else {
        /*context.getItemInHand().hurtAndBreak(1, player, p -> p.broadcastBreakEvent(context.getHand()));
        *///?}
    }

    /**
     * Forge {@code IForgeBlock} and NeoForge {@code IBlockExtension}: crops grow faster on moist Gielinor Farmland
     * (BlockRSFarmland.isFertile). Unused on Fabric, where the growth rules read the moisture directly.
     */
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(this) && state.getValue(MOISTURE) > 0;
    }
}
