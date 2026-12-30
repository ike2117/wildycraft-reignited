package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** Where Lumbridge Castle stands: in the chunk with the middle of its {@link LumbridgeSite ground}, so once in Gielinor and in no other world. */
public final class LumbridgePlacement extends StructurePlacement {
    private static final LumbridgePlacement INSTANCE = new LumbridgePlacement();
    //? if >=1.21 {
    static final StructurePlacementType<LumbridgePlacement> TYPE = () -> MapCodec.unit(INSTANCE);
    //?} else {
    /*static final StructurePlacementType<LumbridgePlacement> TYPE = () -> MapCodec.unit(INSTANCE).codec();
    *///?}

    private LumbridgePlacement() {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, 0, Optional.empty());
    }

    /** The chunk that the game says the castle starts in. */
    public static ChunkPos chunk(LumbridgeSite site) {
        return new ChunkPos(SectionPos.blockToSectionCoord(site.x()), SectionPos.blockToSectionCoord(site.z()));
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        LumbridgeSite site = LumbridgeSite.of(state.randomState().sampler());
        return site != null && chunkX == SectionPos.blockToSectionCoord(site.x()) && chunkZ == SectionPos.blockToSectionCoord(site.z());
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
