package io.github.ike2117.wildycraft.mixin;

import com.mojang.datafixers.util.Pair;
import io.github.ike2117.wildycraft.world.LumbridgePlacement;
import io.github.ike2117.wildycraft.world.LumbridgeSite;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets /locate find Lumbridge Castle. The invariant: {@code findNearestMapStructure} only knows vanilla's two kinds of placement and passes over every
 * other without a word, and {@code getStructureGeneratingAt} tells of any kind whether a chunk has a structure that may still be found.
 */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
    @Shadow
    private static Pair<BlockPos, Holder<Structure>> getStructureGeneratingAt(Set<Holder<Structure>> structures, LevelReader level,
            StructureManager manager, boolean skipKnown, StructurePlacement placement, ChunkPos chunk) {
        throw new AssertionError("replaced by the game's own");
    }

    @Inject(method = "findNearestMapStructure", at = @At("RETURN"), cancellable = true)
    private void wildycraft$findLumbridgeCastle(ServerLevel level, HolderSet<Structure> structures, BlockPos origin, int radius, boolean skipKnown,
            CallbackInfoReturnable<Pair<BlockPos, Holder<Structure>>> cir) {
        LumbridgeSite site = LumbridgeSite.find(level);
        Pair<BlockPos, Holder<Structure>> other = cir.getReturnValue();
        if (site == null || other != null && other.getFirst().distSqr(origin) <= site.middle().distSqr(origin)) {
            return;
        }
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Holder<Structure> structure : structures) {
            for (StructurePlacement placement : state.getPlacementsForStructure(structure)) {
                if (placement instanceof LumbridgePlacement && getStructureGeneratingAt(Set.of(structure), level, level.structureManager(), skipKnown,
                        placement, LumbridgePlacement.chunk(site)) != null) {
                    cir.setReturnValue(Pair.of(site.middle(), structure));
                    return;
                }
            }
        }
    }
}
