package io.github.ike2117.wildycraft.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The structures around a chunk whose features are being placed, so that these stay off them. Which structures there are is known long
 * before any feature, so all chunks agree about them. Each counts with the 12 blocks around it whose ground the game shapes for it.
 */
public final class NearbyStructures {
    /** How many chunks away the game lets a feature ask where a structure starts. */
    private static final int CHUNKS = 8;
    private static final int ACROSS = 2 * CHUNKS + 1;
    private final List<BoundingBox> boxes;

    private NearbyStructures(List<BoundingBox> boxes) {
        this.boxes = boxes;
    }

    /** None at all for a level that is not being generated, where nothing is known about chunks that are not there. */
    public static NearbyStructures of(WorldGenLevel level, BlockPos origin) {
        if (!(level instanceof WorldGenRegion region)) {
            return new NearbyStructures(List.of());
        }
        int chunkX = SectionPos.blockToSectionCoord(origin.getX());
        int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
        List<BoundingBox> found = new ArrayList<>();
        for (int i = 0; i < ACROSS * ACROSS; i++) {
            int x = chunkX + i % ACROSS - CHUNKS;
            int z = chunkZ + i / ACROSS - CHUNKS;
            ChunkAccess chunk = region.hasChunk(x, z) ? region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS, false) : null;
            if (chunk != null) {
                collect(chunk, found);
            }
        }
        return new NearbyStructures(found);
    }

    private static void collect(ChunkAccess chunk, List<BoundingBox> found) {
        for (StructureStart start : chunk.getAllStarts().values()) {
            if (start.isValid()) {
                found.add(start.getBoundingBox());
            }
        }
    }

    /** Whether a column is no more than so many blocks from one. */
    public boolean isNear(int x, int z, int distance) {
        // By index, as every column of the Wilderness asks this several times.
        for (int i = 0; i < boxes.size(); i++) {
            if (boxes.get(i).intersects(x - distance, z - distance, x + distance, z + distance)) {
                return true;
            }
        }
        return false;
    }
}
