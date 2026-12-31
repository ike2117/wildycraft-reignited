package io.github.ike2117.wildycraft.world;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/**
 * The structures around a chunk whose features are being placed, so that these stay off them. Which structures there are is known long
 * before any feature, so all chunks agree about them. Each counts with the 12 blocks around it whose ground the game shapes for it.
 *
 * <p>Every chunk knows by then which structures reach into it. That answers all questions about the chunk itself and those beside it, and
 * mostly there are none. Only for a place farther away are all chunks searched for structures that start in them, once at most.
 * It belongs to a single feature in a single chunk: nothing here is shared between chunks, threads or worlds.
 */
public final class NearbyStructures {
    /** How many chunks away the game lets a feature ask where a structure starts. */
    private static final int CHUNKS = 8;
    /** How many chunks away it lets one ask which structures reach into a chunk. */
    private static final int BESIDE = 1;
    private final @Nullable WorldGenRegion region;
    private final int chunkX;
    private final int chunkZ;
    private final List<BoundingBox> close;
    /** All that start within {@link #CHUNKS}, once something has asked about a place that is not close. */
    private @Nullable List<BoundingBox> all;

    private NearbyStructures(@Nullable WorldGenRegion region, int chunkX, int chunkZ, List<BoundingBox> close) {
        this.region = region;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.close = close;
    }

    /** None at all for a level that is not being generated, where nothing is known about chunks that are not there. */
    public static NearbyStructures of(WorldGenLevel level, BlockPos origin) {
        int chunkX = SectionPos.blockToSectionCoord(origin.getX());
        int chunkZ = SectionPos.blockToSectionCoord(origin.getZ());
        if (!(level instanceof WorldGenRegion region)) {
            return new NearbyStructures(null, chunkX, chunkZ, List.of());
        }
        return new NearbyStructures(region, chunkX, chunkZ, reaching(region, chunkX - BESIDE, chunkZ - BESIDE, chunkX + BESIDE, chunkZ + BESIDE));
    }

    /**
     * Whether a single place is no more than so many blocks from a structure, without looking at more chunks than that takes.
     *
     * @param anyHeight whether places above and below count too, however far. Otherwise the distance is for them as well.
     */
    static boolean isAnyNear(WorldGenLevel level, BlockPos pos, int distance, boolean anyHeight) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        int chunkX = SectionPos.blockToSectionCoord(region.getCenter().getMinBlockX());
        int chunkZ = SectionPos.blockToSectionCoord(region.getCenter().getMinBlockZ());
        int west = SectionPos.blockToSectionCoord(pos.getX() - distance);
        int north = SectionPos.blockToSectionCoord(pos.getZ() - distance);
        int east = SectionPos.blockToSectionCoord(pos.getX() + distance);
        int south = SectionPos.blockToSectionCoord(pos.getZ() + distance);
        boolean isClose = west >= chunkX - BESIDE && north >= chunkZ - BESIDE && east <= chunkX + BESIDE && south <= chunkZ + BESIDE;
        List<BoundingBox> found = isClose ? reaching(region, west, north, east, south) : starting(region, chunkX, chunkZ);
        for (int i = 0; i < found.size(); i++) {
            BoundingBox box = found.get(i);
            if ((anyHeight || pos.getY() >= box.minY() - distance && pos.getY() <= box.maxY() + distance) && isBeside(box, pos.getX(), pos.getZ(), distance)) {
                return true;
            }
        }
        return false;
    }

    /** The structures that reach into any of a few chunks, which have to be the one whose features are being placed or beside it. */
    private static List<BoundingBox> reaching(WorldGenRegion region, int west, int north, int east, int south) {
        List<BoundingBox> found = List.of();
        for (int x = west; x <= east; x++) {
            for (int z = north; z <= south; z++) {
                ChunkAccess chunk = region.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES);
                if (chunk.hasAnyStructureReferences()) {
                    found = found.isEmpty() ? new ArrayList<>() : found;
                    resolve(region, chunk, found);
                }
            }
        }
        return found;
    }

    private static void resolve(WorldGenRegion region, ChunkAccess chunk, List<BoundingBox> found) {
        for (Map.Entry<Structure, LongSet> each : chunk.getAllReferences().entrySet()) {
            for (LongIterator starts = each.getValue().iterator(); starts.hasNext();) {
                long at = starts.nextLong();
                int x = ChunkPos.getX(at);
                int z = ChunkPos.getZ(at);
                // One that starts 9 chunks away may reach into the chunk beside this one, but the game does not let us ask about it.
                StructureStart start = region.hasChunk(x, z) ? region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(each.getKey()) : null;
                if (start != null && start.isValid()) {
                    add(start, found);
                }
            }
        }
    }

    /** Whether a column is no more than so many blocks from one. */
    public boolean isNear(int x, int z, int distance) {
        boolean isClose = SectionPos.blockToSectionCoord(x - distance) >= chunkX - BESIDE && SectionPos.blockToSectionCoord(x + distance) <= chunkX + BESIDE
                && SectionPos.blockToSectionCoord(z - distance) >= chunkZ - BESIDE && SectionPos.blockToSectionCoord(z + distance) <= chunkZ + BESIDE;
        return touches(isClose ? close : everyStart(), x, z, distance);
    }

    /** All structures that begin no more than {@link #CHUNKS} chunks away, with what belongs to them. */
    List<BoundingBox> everyStart() {
        if (all == null) {
            all = region == null ? List.of() : starting(region, chunkX, chunkZ);
        }
        return all;
    }

    /** The same structures as {@link #everyStart}, but each as a whole, also those that count piece by piece. */
    List<StructureStart> wholeStarts() {
        List<StructureStart> found = new ArrayList<>();
        if (region == null) {
            return found;
        }
        for (int x = chunkX - CHUNKS; x <= chunkX + CHUNKS; x++) {
            for (int z = chunkZ - CHUNKS; z <= chunkZ + CHUNKS; z++) {
                if (region.hasChunk(x, z)) {
                    region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS).getAllStarts().values().stream().filter(StructureStart::isValid).forEach(found::add);
                }
            }
        }
        return found;
    }

    private static List<BoundingBox> starting(WorldGenRegion region, int chunkX, int chunkZ) {
        List<BoundingBox> found = new ArrayList<>();
        for (int x = chunkX - CHUNKS; x <= chunkX + CHUNKS; x++) {
            for (int z = chunkZ - CHUNKS; z <= chunkZ + CHUNKS; z++) {
                if (region.hasChunk(x, z)) {
                    collect(region.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS), found);
                }
            }
        }
        return found;
    }

    private static void collect(ChunkAccess chunk, List<BoundingBox> found) {
        for (StructureStart start : chunk.getAllStarts().values()) {
            if (start.isValid()) {
                add(start, found);
            }
        }
    }

    /**
     * One box for a whole structure. Only villages and the bridge beside Lumbridge Castle count piece by piece, as one box around all of it would keep much
     * land bare that is not at it. Their pieces never move. Many of the game's do so while they are built, such as pyramids, huts and igloos, so what their boxes say
     * depends on which chunks are finished.
     */
    private static void add(StructureStart start, List<BoundingBox> found) {
        Structure structure = start.getStructure();
        if (!(structure instanceof LumbridgeBridgeStructure || structure instanceof GielinorVillageStructure)) {
            addOnce(start.getBoundingBox(), found);
            return;
        }
        for (StructurePiece piece : start.getPieces()) {
            // Not those of villagers, which are within that of a house.
            if (piece.getBoundingBox().getXSpan() > 1) {
                addOnce(structure.adjustBoundingBox(piece.getBoundingBox()), found);
            }
        }
    }

    private static void addOnce(BoundingBox box, List<BoundingBox> found) {
        if (!found.contains(box)) {
            found.add(box);
        }
    }

    private static boolean touches(List<BoundingBox> boxes, int x, int z, int distance) {
        // By index, as every column of the Wilderness asks this several times.
        for (int i = 0; i < boxes.size(); i++) {
            if (isBeside(boxes.get(i), x, z, distance)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBeside(BoundingBox box, int x, int z, int distance) {
        return box.intersects(x - distance, z - distance, x + distance, z + distance);
    }
}
