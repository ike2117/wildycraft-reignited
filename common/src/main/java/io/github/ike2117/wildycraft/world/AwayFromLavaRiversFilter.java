package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import org.jetbrains.annotations.Nullable;

/** Keeps lakes out of the banks of the Wilderness's rivers of lava, which would run into them. */
final class AwayFromLavaRiversFilter extends PlacementFilter {
    /** A lake reaches up to 15 blocks from its position along X and Z. */
    private static final double LAKE = 26;
    /** A lake that starts this far below the lava is clear of the river's bed, also where the river has yet to go down. */
    private static final int BELOW = 24;
    private static final AwayFromLavaRiversFilter INSTANCE = new AwayFromLavaRiversFilter();
    //? if >=1.21 {
    static final PlacementModifierType<AwayFromLavaRiversFilter> TYPE = () -> MapCodec.unit(INSTANCE);
    //?} else {
    /*static final PlacementModifierType<AwayFromLavaRiversFilter> TYPE = () -> MapCodec.unit(INSTANCE).codec();
    *///?}

    private AwayFromLavaRiversFilter() {
    }

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        GielinorAtlas atlas = atlas(context.getLevel());
        if (atlas == null) {
            return true;
        }
        LavaRivers.Place river = atlas.lavaRivers().near(atlas.warpX(pos.getX(), pos.getZ()), atlas.warpZ(pos.getX(), pos.getZ()));
        return river == null || river.edge() > LAKE || pos.getY() < river.surface() - BELOW;
    }

    @Override
    public PlacementModifierType<?> type() {
        return TYPE;
    }

    private static @Nullable GielinorAtlas atlas(WorldGenLevel level) {
        return GielinorAtlas.find(level.getLevel().getChunkSource().randomState().sampler());
    }
}
