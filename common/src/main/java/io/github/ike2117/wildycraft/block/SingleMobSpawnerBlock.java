package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
//?} else {
/*import net.minecraft.world.level.LevelReader;
*///?}

/**
 * The Single Mob Spawner ({@code BlockSingleMobSpawner}), a monster spawner that fires once. Its {@code preset}
 * property holds the 1.7.10 metadata that chose the creature. It drops only experience, like a monster spawner.
 */
public class SingleMobSpawnerBlock extends BaseEntityBlock {
    public static final IntegerProperty PRESET = IntegerProperty.create("preset", 0, 3);

    //? if >=1.21 {
    public static final MapCodec<SingleMobSpawnerBlock> CODEC = simpleCodec(SingleMobSpawnerBlock::new);

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //?}

    public SingleMobSpawnerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PRESET, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PRESET);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SingleMobSpawnerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.SINGLE_MOB_SPAWNER.get(), level.isClientSide()
                ? SingleMobSpawnerBlockEntity::clientTick : SingleMobSpawnerBlockEntity::serverTick);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    private static int experience(RandomSource random) {
        return 15 + random.nextInt(15) + random.nextInt(15);
    }

    // Fabric drops the experience here, as vanilla's spawner; Forge and NeoForge ask getExpDrop instead.
    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (dropExperience && "Fabric".equals(PlatformServices.INSTANCE.loaderName())) {
            popExperience(level, pos, experience(level.getRandom()));
        }
    }

    //? if >=1.21 {
    // NeoForge IBlockExtension; unused on Fabric.
    public int getExpDrop(BlockState state, LevelAccessor level, BlockPos pos, BlockEntity blockEntity, Entity breaker,
                          ItemStack tool) {
        return experience(level.getRandom());
    }
    //?} else {
    /*// Forge IForgeBlock; unused on Fabric.
    public int getExpDrop(BlockState state, LevelReader level, RandomSource random, BlockPos pos, int fortune,
                          int silkTouch) {
        return experience(random);
    }
    *///?}
}
