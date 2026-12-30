package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * Where the bridge or the dock beside Lumbridge Castle starts: once in Gielinor. A chunk only knows of structures that start up to 8 chunks away, so this is
 * the middle between the castle's gate and the far end of the longest bridge's path, and not the castle's own chunk.
 */
public final class LumbridgeBridgePlacement extends StructurePlacement {
    private static final LumbridgeBridgePlacement INSTANCE = new LumbridgeBridgePlacement();
    //? if >=1.21 {
    static final StructurePlacementType<LumbridgeBridgePlacement> TYPE = () -> MapCodec.unit(INSTANCE);
    //?} else {
    /*static final StructurePlacementType<LumbridgeBridgePlacement> TYPE = () -> MapCodec.unit(INSTANCE).codec();
    *///?}
    /** From the middle of the castle's ground, over the river. With what is kept free around it, a bridge goes from 42 blocks before that to 212 beyond. */
    private static final int OUT = 86;

    private LumbridgeBridgePlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, 0, Optional.empty());
    }

    /** The chunk that the game says the bridge or the dock starts in. */
    public static ChunkPos chunk(LumbridgeSite site) {
        return new ChunkPos(chunkX(site), chunkZ(site));
    }

    private static int chunkX(LumbridgeSite site) {
        Direction along = site.river().getClockWise();
        return SectionPos.blockToSectionCoord(site.x() + OUT * site.river().getStepX() + LumbridgeBridgeLayout.MID * along.getStepX());
    }

    private static int chunkZ(LumbridgeSite site) {
        Direction along = site.river().getClockWise();
        return SectionPos.blockToSectionCoord(site.z() + OUT * site.river().getStepZ() + LumbridgeBridgeLayout.MID * along.getStepZ());
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        LumbridgeSite site = LumbridgeSite.of(state.randomState().sampler());
        return site != null && chunkX == chunkX(site) && chunkZ == chunkZ(site);
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
