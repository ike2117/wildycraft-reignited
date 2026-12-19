package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.entity.mob.WildyFamiliar;
import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
//? if >=26.1 {
import net.minecraft.world.entity.InsideBlockEffectApplier;
//?}

/**
 * The Box Trap ({@code BlockBoxTrap}) and Admin Box Trap ({@code BlockAdminBoxTrap}). Creatures walk through it; an
 * open Box Trap catches any animal that is not a familiar, an open Admin Box Trap any creature but a player. Breaking a
 * trap drops it with its catch, whatever broke it.
 */
public class BoxTrapBlock extends BaseEntityBlock {
    //? if >=1.21 {
    public static final MapCodec<BoxTrapBlock> CODEC = simpleCodec(properties -> new BoxTrapBlock(properties, false));
    public static final MapCodec<BoxTrapBlock> ADMIN_CODEC = simpleCodec(properties -> new BoxTrapBlock(properties, true));
    //?}

    private final boolean admin;

    public BoxTrapBlock(Properties properties, boolean admin) {
        super(properties);
        this.admin = admin;
    }

    public boolean isAdmin() {
        return admin;
    }

    //? if >=1.21 {
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return admin ? ADMIN_CODEC : CODEC;
    }
    //?}

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoxTrapBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.BOX_TRAP.get(), BoxTrapBlockEntity::tick);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** Whether this trap catches {@code entity}. */
    public boolean canCatch(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity instanceof Player) {
            return false;
        }
        return admin || entity instanceof Animal && !(entity instanceof WildyFamiliar);
    }

    //? if >=26.1 {
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        catchEntity(level, pos, entity);
    }
    //?} else {
    /*@Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        catchEntity(level, pos, entity);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BoxTrapBlockEntity trap
                && !trap.hasDropped()) {
            trap.dropAsItem();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}

    private void catchEntity(Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || !canCatch(entity)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof BoxTrapBlockEntity trap && !trap.isClosed()
                && trap.capture((LivingEntity) entity)) {
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.WOODEN_DOOR_CLOSE,
                    SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        }
    }
}
