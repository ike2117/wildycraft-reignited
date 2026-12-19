package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}

/**
 * The Brazier ({@code BlockBrazier}), drawn by its block entity renderer. Fire on top of it burns forever, through the
 * {@code infiniburn_overworld} block tag, which every dimension's infiniburn tag includes.
 */
public class BrazierBlock extends BaseEntityBlock {
    //? if >=1.21 {
    public static final MapCodec<BrazierBlock> CODEC = simpleCodec(BrazierBlock::new);

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    public BrazierBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrazierBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, ModBlockEntities.BRAZIER.get(), BrazierBlockEntity::tick);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
