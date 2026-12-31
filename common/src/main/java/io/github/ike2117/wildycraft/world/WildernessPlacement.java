package io.github.ike2117.wildycraft.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryFileCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import org.jetbrains.annotations.Nullable;

/**
 * Spreads a structure evenly over both parts of the Wilderness. Vanilla's way picks one chunk in each square of a grid, whatever land is there, and most of
 * those are too steep or too close to lava. So how many stand in a Wilderness is a matter of luck. This one looks at the land first, see
 * {@link WildernessSites}: there is one wherever there is room for it and no other is close.
 */
public final class WildernessPlacement extends StructurePlacement {
    /** With more, each square would have to know those beyond the ones beside it. */
    private static final int WIDEST = 64;
    private static final MapCodec<WildernessPlacement> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(WildernessSites.STEP, WIDEST).fieldOf("spacing").forGetter(WildernessPlacement::spacing),
            Codec.intRange(1, WIDEST).fieldOf("apart").forGetter(WildernessPlacement::apart),
            Codec.intRange(1, GielinorStructure.WIDEST).fieldOf("room").forGetter(WildernessPlacement::room),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(WildernessPlacement::salt),
            RegistryFileCodec.create(Registries.STRUCTURE_SET, StructureSet.DIRECT_CODEC, false).fieldOf("other_set").forGetter(placement -> placement.others),
            Codec.intRange(1, GielinorStructure.WIDEST).fieldOf("off_others").forGetter(placement -> placement.offOthers))
            .apply(instance, WildernessPlacement::new));
    //? if >=1.21 {
    static final StructurePlacementType<WildernessPlacement> TYPE = () -> MAP_CODEC;
    //?} else {
    /*private static final Codec<WildernessPlacement> CODEC_1_20 = MAP_CODEC.codec();
    static final StructurePlacementType<WildernessPlacement> TYPE = () -> CODEC_1_20;
    *///?}

    private final int spacing;
    private final int apart;
    private final int room;
    private final Holder<StructureSet> others;
    private final int offOthers;

    /**
     * @param spacing the width of a square, in chunks, in which there is one at most
     * @param apart so many chunks are between any two at the least, which is no more than the width of a square
     * @param room how far the structure reaches from its middle, in blocks
     * @param others a set of structures to keep off by {@code offOthers} chunks
     */
    private WildernessPlacement(int spacing, int apart, int room, int salt, Holder<StructureSet> others, int offOthers) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, salt, Optional.empty());
        this.spacing = spacing;
        this.apart = Math.min(apart, spacing);
        this.room = room;
        this.others = others;
        this.offOthers = offOthers;
    }

    public int spacing() {
        return spacing;
    }

    public int apart() {
        return apart;
    }

    int room() {
        return room;
    }

    @Override
    protected int salt() {
        return super.salt();
    }

    boolean isByOthers(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        return state.hasStructureChunkInRange(others, chunkX, chunkZ, offOthers);
    }

    /** The chunk in a square of the grid that a structure may start in, or null if there is none. That is always so in other dimensions. */
    public @Nullable ChunkPos chunk(ChunkGeneratorStructureState state, int squareX, int squareZ) {
        GielinorLands lands = GielinorLands.ofTerrain(state.randomState().sampler());
        WildernessSites.Site site = lands == null ? null : lands.sites(this, state).at(squareX, squareZ);
        return site == null ? null : new ChunkPos(site.chunkX(), site.chunkZ());
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        GielinorLands lands = GielinorLands.ofTerrain(state.randomState().sampler());
        WildernessSites.Site site = lands == null ? null : lands.sites(this, state).at(Math.floorDiv(chunkX, spacing), Math.floorDiv(chunkZ, spacing));
        return site != null && site.chunkX() == chunkX && site.chunkZ() == chunkZ;
    }

    @Override
    public StructurePlacementType<?> type() {
        return TYPE;
    }
}
