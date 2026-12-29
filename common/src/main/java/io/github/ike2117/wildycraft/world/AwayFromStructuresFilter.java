package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Keeps lakes and trees off structures, whose floors they would dig up or grow on. */
final class AwayFromStructuresFilter extends PlacementFilter {
    /** With the 12 blocks that belong to a structure, more than a lake or a tree reaches from its position. */
    private static final int MARGIN = 4;
    private static final AwayFromStructuresFilter INSTANCE = new AwayFromStructuresFilter();
    //? if >=1.21 {
    static final PlacementModifierType<AwayFromStructuresFilter> TYPE = () -> MapCodec.unit(INSTANCE);
    //?} else {
    /*static final PlacementModifierType<AwayFromStructuresFilter> TYPE = () -> MapCodec.unit(INSTANCE).codec();
    *///?}

    private AwayFromStructuresFilter() {
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return !NearbyStructures.of(context.getLevel(), pos).isNear(pos.getX(), pos.getZ(), MARGIN);
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
