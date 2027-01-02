package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Keeps lakes, springs, trees and veins off structures, whose floors they would dig up, flood or grow on and whose stone they would replace. With {@code any_height}, as
 * without a word about it, that is so from the lowest block of the world to the highest. Veins only have to stay away from a structure's own heights, so
 * that there is something to mine below it.
 */
final class AwayFromStructuresFilter extends PlacementFilter {
    /** With the 12 blocks that belong to a structure, more than a lake, a tree or a vein reaches from its position. */
    private static final int MARGIN = 4;
    private static final MapCodec<AwayFromStructuresFilter> CODEC = Codec.BOOL.optionalFieldOf("any_height", true)
            .xmap(AwayFromStructuresFilter::new, filter -> filter.anyHeight);
    //? if >=1.21 {
    static final PlacementModifierType<AwayFromStructuresFilter> TYPE = () -> CODEC;
    //?} else {
    /*private static final Codec<AwayFromStructuresFilter> WHOLE = CODEC.codec();
    static final PlacementModifierType<AwayFromStructuresFilter> TYPE = () -> WHOLE;
    *///?}

    private final boolean anyHeight;

    private AwayFromStructuresFilter(boolean anyHeight) {
        this.anyHeight = anyHeight;
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        return !NearbyStructures.isAnyNear(context.getLevel(), pos, MARGIN, anyHeight);
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
