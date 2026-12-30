package io.github.ike2117.wildycraft.mixin;

import com.mojang.datafixers.util.Pair;
import io.github.ike2117.wildycraft.world.LumbridgePlacement;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import io.github.ike2117.wildycraft.world.WildernessPlacement;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets /locate find Lumbridge Castle and what a {@link WildernessPlacement} spreads. The invariant: {@code findNearestMapStructure} only knows vanilla's two kinds of placement and passes over every
 * other without a word, and {@code getStructureGeneratingAt} tells of any kind whether a chunk has a structure that may still be found.
 */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
    /** So many squares away from the first one the search goes at the most, which is some 14,000 blocks. */
    @Unique
    private static final int WILDYCRAFT$FARTHEST = 24;

    @Shadow
    private static Pair<BlockPos, Holder<Structure>> getStructureGeneratingAt(Set<Holder<Structure>> structures, LevelReader level,
            StructureManager manager, boolean skipKnown, StructurePlacement placement, ChunkPos chunk) {
        throw new AssertionError("replaced by the game's own");
    }

    @Inject(method = "findNearestMapStructure", at = @At("RETURN"), cancellable = true)
    private void wildycraft$findOwnPlacements(ServerLevel level, HolderSet<Structure> structures, BlockPos origin, int radius, boolean skipKnown,
            CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Holder<Structure> structure : structures) {
            for (StructurePlacement placement : state.getPlacementsForStructure(structure)) {
                // Before anything else, as nearly every search is for other structures.
                BlockPos found = null;
                if (placement instanceof LumbridgePlacement) {
                    found = wildycraft$closerCastle(level, state, structure, placement, origin, skipKnown, cir.getReturnValue());
                } else if (placement instanceof WildernessPlacement spread) {
                    found = wildycraft$closestOf(level, state, structure, spread, origin, Math.min(radius, WILDYCRAFT$FARTHEST), skipKnown);
                }
                if (found != null && wildycraft$isCloser(origin, found, cir.getReturnValue())) {
                    cir.setReturnValue(Pair.of(found, structure));
                }
            }
        }
    }

    @Unique
    private static boolean wildycraft$isCloser(BlockPos origin, BlockPos found, @Nullable Pair<BlockPos, Holder<Structure>> other) {
        BlockPos flat = origin.atY(0);
        return other == null || found.atY(0).distSqr(flat) < other.getFirst().atY(0).distSqr(flat);
    }

    /** The closest in the squares around, ring by ring as the game does it for its own grids, or null. */
    @Unique
    private static @Nullable BlockPos wildycraft$closestOf(ServerLevel level, ChunkGeneratorStructureState state, Holder<Structure> structure,
            WildernessPlacement placement, BlockPos origin, int radius, boolean skipKnown) {
        int middleX = Math.floorDiv(SectionPos.blockToSectionCoord(origin.getX()), placement.spacing());
        int middleZ = Math.floorDiv(SectionPos.blockToSectionCoord(origin.getZ()), placement.spacing());
        Pair<BlockPos, Holder<Structure>> closest = null;
        for (int ring = 0; ring <= radius && closest == null; ring++) {
            int side = 2 * ring + 1;
            for (int i = 0; i < side * side; i++) {
                int x = i % side - ring;
                int z = i / side - ring;
                ChunkPos chunk = Math.max(Math.abs(x), Math.abs(z)) == ring ? placement.chunk(state, middleX + x, middleZ + z) : null;
                var found = chunk == null ? null : getStructureGeneratingAt(Set.of(structure), level, level.structureManager(), skipKnown, placement, chunk);
                closest = found != null && wildycraft$isCloser(origin, found.getFirst(), closest) ? found : closest;
            }
        }
        return closest == null ? null : closest.getFirst();
    }

    /** Where the castle is, or null if there is none to be found or the other structure is as close. Heights do not count: the game gives 0 for all. */
    @Unique
    private static @Nullable BlockPos wildycraft$closerCastle(ServerLevel level, ChunkGeneratorStructureState state, Holder<Structure> structure,
            StructurePlacement placement, BlockPos origin, boolean skipKnown, @Nullable Pair<BlockPos, Holder<Structure>> other) {
        LumbridgeSite site = LumbridgeSite.of(state.randomState().sampler());
        if (site == null) {
            return null;
        }
        BlockPos middle = site.middle();
        if (!wildycraft$isCloser(origin, middle, other)) {
            return null;
        }
        return getStructureGeneratingAt(Set.of(structure), level, level.structureManager(), skipKnown, placement, LumbridgePlacement.chunk(site)) == null
                ? null : middle;
    }
}
