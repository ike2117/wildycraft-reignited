package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.world.GielinorPortalData;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.StateDefinition;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RsPortalBlock extends Block {
    private static final VoxelShape X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape Z = box(6, 0, 0, 10, 16, 16);

    public RsPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_AXIS, Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_AXIS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HORIZONTAL_AXIS) == Axis.X ? X : Z;
    }

    public static boolean tryToCreatePortal(Level level, BlockPos pos) {
        for (Direction along : new Direction[]{Direction.EAST, Direction.SOUTH}) {
            BlockPos base = findFrame(level, pos, along, true);
            if (base == null) continue;
            if (level instanceof ServerLevel server) {
                BlockState portal = ModBlocks.RS_PORTAL.get().defaultBlockState().setValue(HORIZONTAL_AXIS, along.getAxis());
                for (int i = 0; i < 2; i++) {
                    for (int y = 0; y < 3; y++) {
                        level.setBlock(base.relative(along, i).above(y), portal, UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
                    }
                }
                GielinorPortalData.get(server).add(base);
            }
            return true;
        }
        return false;
    }

    private static BlockPos findFrame(BlockGetter level, BlockPos pos, Direction along, boolean creating) {
        BlockPos base = pos;
        for (int y = 0; y < 2 && interior(level.getBlockState(base.below()), along, creating); y++) base = base.below();
        if (interior(level.getBlockState(base.relative(along, -1)), along, creating)) base = base.relative(along, -1);
        for (int i = -1; i <= 2; i++) {
            for (int y = -1; y <= 3; y++) {
                boolean side = i == -1 || i == 2;
                boolean end = y == -1 || y == 3;
                if (side && end) continue;
                BlockState block = level.getBlockState(base.relative(along, i).above(y));
                if (side || end ? !block.is(ModBlocks.DENSE_STONE.get()) : !interior(block, along, creating)) return null;
            }
        }
        return base;
    }

    private static boolean interior(BlockState state, Direction along, boolean creating) {
        return creating ? state.isAir() || state.is(Blocks.FIRE)
                : state.is(ModBlocks.RS_PORTAL.get()) && state.getValue(HORIZONTAL_AXIS) == along.getAxis();
    }

    @Override
    //? if >=26.1 {
    public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader level,
            net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction side, BlockPos neighbor,
            BlockState adjacent, RandomSource random) {
    //?} else {
    /*public BlockState updateShape(BlockState state, Direction side, BlockState adjacent,
            net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos neighbor) {
    *///?}
        Direction along = state.getValue(HORIZONTAL_AXIS) == Axis.X ? Direction.EAST : Direction.SOUTH;
        if (findFrame(level, pos, along, false) != null) return state;
        if (level instanceof ServerLevel server) GielinorPortalData.get(server).removeFrameAt(pos, along);
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity
            //? if >=26.1 {
            , net.minecraft.world.entity.InsideBlockEffectApplier effects, boolean intersects
            //?}
    ) {
        if (entity instanceof ServerPlayer player && !player.isPassenger() && !player.isVehicle()) {
            WildyPlayerState.of(player).markInRsPortal();
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean x = state.getValue(HORIZONTAL_AXIS) == Axis.X;
        for (int i = 0; i < 4; i++) {
            double px = pos.getX() + random.nextFloat();
            double py = pos.getY() + random.nextFloat();
            double pz = pos.getZ() + random.nextFloat();
            int sign = random.nextInt(2) * 2 - 1;
            double vx = (random.nextFloat() - 0.5) * 0.5;
            double vy = (random.nextFloat() - 0.5) * 0.5;
            double vz = (random.nextFloat() - 0.5) * 0.5;
            if (x) {
                pz = pos.getZ() + 0.5 + sign * 0.25;
                vz = random.nextFloat() * 2 * sign;
            } else {
                px = pos.getX() + 0.5 + sign * 0.25;
                vx = random.nextFloat() * 2 * sign;
            }
            level.addParticle(ParticleTypes.PORTAL, px, py, pz, vx, vy, vz);
        }
    }
}
