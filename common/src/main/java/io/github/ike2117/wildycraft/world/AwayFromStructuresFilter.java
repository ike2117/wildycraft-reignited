package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Keeps lakes, trees and the veins near the surface off structures, whose floors they would dig up or grow on and whose stone they would replace. */
final class AwayFromStructuresFilter extends PlacementFilter {
    /** With the 12 blocks that belong to a structure, more than a lake, a tree or a vein reaches from its position. */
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
        return !NearbyStructures.isAnyNear(context.getLevel(), pos, MARGIN);
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
