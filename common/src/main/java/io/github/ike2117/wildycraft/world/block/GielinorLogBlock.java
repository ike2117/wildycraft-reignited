package io.github.ike2117.wildycraft.world.block;

//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A log. One that grew has bark on its ends, too, as nobody has cut it: else every bend of a limb would show rings. It is the
 * same item either way, and one that is placed by hand has its ends cut.
 */
public final class GielinorLogBlock extends RotatedPillarBlock {
    public static final BooleanProperty BARK = BooleanProperty.create("bark");
    //? if >=1.21 {
    private static final MapCodec<GielinorLogBlock> LOG_CODEC = simpleCodec(GielinorLogBlock::new);
    //?}

    public GielinorLogBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(BARK, false));
    }
    //? if >=1.21 {

    @Override
    public MapCodec<GielinorLogBlock> codec() {
        return LOG_CODEC;
    }
    //?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BARK);
    }
}
