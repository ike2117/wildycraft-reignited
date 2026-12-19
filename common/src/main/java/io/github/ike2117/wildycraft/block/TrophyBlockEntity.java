package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The Trophy's block entity ({@code TileEntityTrophy}); it holds no data and exists for the renderer. */
public class TrophyBlockEntity extends EncounterBlockEntity {
    public TrophyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TROPHY.get(), pos, state);
    }

    @Override
    protected void read(Data data) {
    }

    @Override
    protected void write(Data data) {
    }
}
