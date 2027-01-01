package io.github.ike2117.wildycraft.neoforge.prototype;

import dev.architectury.registry.registries.DeferredRegister;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Prototype only: the new blocks proposed for the desert village, whose pictures blocks.py paints. All of them are ordinary blocks that one can break. */
public final class DesertVillageBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);

    private DesertVillageBlocks() {
    }

    public static void register() {
        BLOCKS.register("desert_proto_sandstone_lattice",
                () -> new Window(properties("desert_proto_sandstone_lattice").sound(SoundType.STONE).noOcclusion()));
        BLOCKS.register("desert_proto_star_window", () -> new Window(properties("desert_proto_star_window").sound(SoundType.GLASS).noOcclusion()));
        BLOCKS.register();
    }

    private static BlockBehaviour.Properties properties(String id) {
        return BlockBehaviour.Properties.of().strength(2, 4).setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
    }

    private static final class Window extends Block {
        private static final VoxelShape ALONG_X = Block.box(0, 0, 4, 16, 16, 12);
        private static final VoxelShape ALONG_Z = Block.box(4, 0, 0, 12, 16, 16);

        private Window(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(BlockStateProperties.HORIZONTAL_AXIS);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state) {
            return true;
        }
    }
}
