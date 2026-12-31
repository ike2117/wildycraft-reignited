package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import io.github.ike2117.wildycraft.world.carver.ArrivalArea;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Keeps lakes and monster rooms out of the {@link ArrivalArea} and off the {@link LumbridgeSite}. */
final class AwayFromArrivalFilter extends PlacementFilter {
    /** A lake reaches up to 15 blocks from its position. */
    private static final int LAKE = 16;
    private static final AwayFromArrivalFilter INSTANCE = new AwayFromArrivalFilter();
    //? if >=1.21 {
    static final PlacementModifierType<AwayFromArrivalFilter> TYPE = () -> MapCodec.unit(INSTANCE);
    //?} else {
    /*static final PlacementModifierType<AwayFromArrivalFilter> TYPE = () -> MapCodec.unit(INSTANCE).codec();
    *///?}

    private AwayFromArrivalFilter() {
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        if (ArrivalArea.covers(pos.getX(), pos.getZ(), LAKE)) {
            return false;
        }
        LumbridgeSite lumbridge = LumbridgeSite.find(context.getLevel().getLevel());
        return lumbridge == null || !lumbridge.covers(pos.getX(), pos.getZ(), LAKE);
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }
}
