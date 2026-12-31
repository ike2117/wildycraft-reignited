package io.github.ike2117.wildycraft.neoforge.prototype;

import dev.architectury.registry.registries.DeferredRegister;
import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Prototype only: the new blocks of the villages, whose pictures blocks.py paints. All of them are ordinary blocks that one can break. */
public final class VillageBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);

    private VillageBlocks() {
    }

    public static void register() {
        BLOCKS.register("village_timbered_plaster", () -> new Timbered(properties("village_timbered_plaster").sound(SoundType.WOOD)));
        BLOCKS.register("village_star_window", () -> new Window(properties("village_star_window").sound(SoundType.GLASS).noOcclusion()));
        BLOCKS.register();
    }

    private static BlockBehaviour.Properties properties(String id) {
        return BlockBehaviour.Properties.of().strength(2, 4).setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
    }

    private enum Pattern implements StringRepresentable {
        CROSS("cross"), LEFT("left"), RIGHT("right");

        private final String name;

        Pattern(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** Only for the pictures, to compare the candidates: the block of the mod is to have one fixed frame. */
    private enum Frame implements StringRepresentable {
        OAK("oak"), SPRUCE("spruce"), YEW("yew");

        private final String name;

        Frame(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private static final class Timbered extends Block {
        private static final EnumProperty<Frame> FRAME = EnumProperty.create("frame", Frame.class);
        private static final EnumProperty<Pattern> PATTERN = EnumProperty.create("pattern", Pattern.class);

        private Timbered(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(PATTERN, Pattern.CROSS).setValue(FRAME, Frame.OAK));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PATTERN, FRAME);
        }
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
