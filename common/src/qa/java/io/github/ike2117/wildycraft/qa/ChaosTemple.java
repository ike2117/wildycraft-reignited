package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
//? if >=1.21 {
import net.minecraft.world.level.chunk.status.ChunkStatus;
//?} else {
/*import net.minecraft.world.level.chunk.ChunkStatus;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * A chaos temple of the test world. Positions in it are those of tools/gielinor/chaos_temple.py: x is east, y up from the ground's highest
 * block and z south towards the door, with the middle of the nave at 0, 0. They are turned the way the temple is.
 *
 * @param origin the chunk that chance picked for it, which is where the game says that it starts
 */
record ChaosTemple(PoolElementStructurePiece piece, ChunkPos origin) {
    /** The game puts one at most in each square of a grid. So many squares are searched in each direction from the origin. */
    private static final int SQUARES = 9;
    /** Enough to find one in the test world, and nine times fewer. */
    private static final int CLOSE_SQUARES = 3;
    /** As in StructureSites: so far from the middle of the chunk it looks for a place, and so far apart these are. */
    static final int SEARCHED = 36;
    private static final int APART = 12;
    /** The middle of the nave in the template, whose corner is the northwest one. */
    private static final int WEST = 11;
    private static final int NORTH = 10;

    /** Those within some 2,800 blocks of the origin, the closest first. Call on the server. */
    static List<ChaosTemple> all(ServerLevel level) {
        return within(level, SQUARES);
    }

    static ChaosTemple closest(ServerLevel level) {
        List<ChaosTemple> found = within(level, CLOSE_SQUARES);
        QaContext.check(!found.isEmpty(), "no temple close to the origin");
        return found.get(0);
    }

    private static List<ChaosTemple> within(ServerLevel level, int squares) {
        Structure temple = holder(level).value();
        List<ChaosTemple> found = new ArrayList<>();
        for (ChunkPos chunk : chosen(level, squares)) {
            // Before asking for the chunk, which takes time and memory.
            if (!mayHaveOne(level, chunk)) {
                continue;
            }
            StructureStart start = level.getChunk(chunk.getMinBlockX() >> 4, chunk.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
                    .getStartForStructure(temple);
            if (start != null && start.isValid()) {
                found.add(new ChaosTemple((PoolElementStructurePiece) start.getPieces().get(0), start.getChunkPos()));
            }
        }
        found.sort(Comparator.comparingDouble(each -> each.at(0, 0, 0).distSqr(BlockPos.ZERO)));
        return found;
    }

    static Holder<Structure> holder(ServerLevel level) {
        ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, WildycraftMod.id("chaos_temple"));
        //? if >=26.1 {
        return level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
        //?} else {
        /*return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key);
        *///?}
    }

    /** Whether the middle of any of the places that StructureSites tries around a chunk is in the Wilderness. */
    private static boolean mayHaveOne(ServerLevel level, ChunkPos chunk) {
        for (int x = -SEARCHED; x <= SEARCHED; x += APART) {
            for (int z = -SEARCHED; z <= SEARCHED; z += APART) {
                if (isWilderness(level, chunk.getMiddleBlockX() + x, chunk.getMiddleBlockZ() + z)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** By the map, so without any chunk. */
    static boolean isWilderness(ServerLevel level, int x, int z) {
        return level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), 16, QuartPos.fromBlock(z),
                level.getChunkSource().randomState().sampler()).is(GielinorBiome.WILDERNESS.key());
    }

    /** The chunks that chance picks for one, whatever land is there. */
    static List<ChunkPos> chosen(ServerLevel level) {
        return chosen(level, SQUARES);
    }

    private static List<ChunkPos> chosen(ServerLevel level, int squares) {
        StructureSet set = level.registryAccess()
                //? if >=26.1 {
                .lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, WildycraftMod.id("chaos_temple")));
                //?} else {
                /*.registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, WildycraftMod.id("chaos_temple")));
                *///?}
        RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
        List<ChunkPos> chosen = new ArrayList<>();
        for (int x = -squares; x < squares; x++) {
            for (int z = -squares; z < squares; z++) {
                chosen.add(placement.getPotentialStructureChunk(level.getSeed(), x * placement.spacing(), z * placement.spacing()));
            }
        }
        return chosen;
    }

    BoundingBox box() {
        return piece.getBoundingBox();
    }

    Rotation rotation() {
        return piece.getRotation();
    }

    BlockPos at(int x, int y, int z) {
        return StructureTemplate.transform(new BlockPos(x + WEST, y, z + NORTH), Mirror.NONE, rotation(), BlockPos.ZERO).offset(piece.getPosition());
    }

    /** The same for a point, where whole numbers are the edges between blocks. */
    Vec3 point(double x, double y, double z) {
        Vec3 turned = StructureTemplate.transform(new Vec3(x + WEST, y, z + NORTH), Mirror.NONE, rotation(), BlockPos.ZERO);
        return turned.add(piece.getPosition().getX(), piece.getPosition().getY(), piece.getPosition().getZ());
    }

    GielinorMap.Spot spot() {
        return new GielinorMap.Spot(at(0, 0, 4).getX(), at(0, 0, 4).getZ());
    }

    /** Looks from the eyes of someone at one point to another. */
    void look(GielinorVisit visit, Vec3 eye, Vec3 target) {
        Vec3 from = point(eye.x, eye.y, eye.z);
        Vec3 way = point(target.x, target.y, target.z).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }
}
