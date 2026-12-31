package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import io.github.ike2117.wildycraft.world.WildernessPlacement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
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
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * An obelisk or a Cinder Keep of the test world. Positions in it are those of its module in tools/gielinor: x is east, y up from
 * the ground's highest block and z south, with its middle at 0, 0. They are turned the way it is.
 *
 * @param origin the chunk that chance picked for it, which is where the game says that it starts
 */
record WildernessLandmark(Kind kind, PoolElementStructurePiece piece, ChunkPos origin) {
    /** Its template, and where its middle is in that: the corner is the northwest one. */
    enum Kind {
        OBELISK("wilderness_obelisk", "wilderness_obelisk/obelisk", 9, 10, "wilderness_sites", 12), KEEP("cinder_keep", "cinder_keep/keep", 8, 6, "cinder_keep", 9);

        final String id;
        final String template;
        private final int west;
        private final int north;
        /** The set of structures it is in, of which there is one at most in each square of a grid, and so many squares are searched each way. */
        private final String set;
        private final int squares;

        Kind(String id, String template, int west, int north, String set, int squares) {
            this.id = id;
            this.template = template;
            this.west = west;
            this.north = north;
            this.set = set;
            this.squares = squares;
        }

        Holder<Structure> holder(ServerLevel level) {
            ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, WildycraftMod.id(id));
            //? if >=26.1 {
            return level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key);
            //?} else {
            /*return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key);
            *///?}
        }
    }

    /** As in StructureSites: so far from the middle of the chunk it looks for a place, and so far apart these are. */
    static final int SEARCHED = 36;
    private static final int APART = 12;

    /** In chunks, how far apart samples of the land are. */
    private static final int SAMPLED = 4;

    /** The width of the Wilderness, as wide as one is on average. */
    private static final double WILDERNESS = 1470;

    /** Those of both kinds within some 5,700 blocks of the origin, the closest first. Call on the server. */
    static List<WildernessLandmark> all(ServerLevel level) {
        List<WildernessLandmark> found = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            for (ChunkPos chunk : chosen(level, kind)) {
                // Before asking for the chunk, which takes time and memory.
                if (!mayHaveOne(level, chunk)) {
                    continue;
                }
                StructureStart start = level.getChunk(chunk.getMinBlockX() >> 4, chunk.getMinBlockZ() >> 4, ChunkStatus.STRUCTURE_STARTS)
                        .getStartForStructure(kind.holder(level).value());
                if (start != null && start.isValid()) {
                    found.add(new WildernessLandmark(kind, (PoolElementStructurePiece) start.getPieces().get(0), start.getChunkPos()));
                }
            }
        }
        found.sort(Comparator.comparingDouble(each -> each.at(0, 0, 0).distSqr(BlockPos.ZERO)));
        return found;
    }

    /** As how many Wildernesses of the average size the land is that is searched for a kind. */
    static double wildernesses(ServerLevel level, Kind kind) {
        int reach = kind.squares * spacing(placement(level, kind));
        int inside = 0;
        for (int x = -reach; x < reach; x += SAMPLED) {
            for (int z = -reach; z < reach; z += SAMPLED) {
                inside += isWilderness(level, x << 4, z << 4) ? 1 : 0;
            }
        }
        return inside * Math.pow(SAMPLED * 16, 2) / (WILDERNESS * WILDERNESS);
    }

    /** How many squares of a grid, so many chunks wide, there are in a Wilderness. */
    static double placesOnOne(int spacing) {
        return WILDERNESS * WILDERNESS / (256.0 * spacing * spacing);
    }

    /** The grid's spacing for a kind, in chunks. */
    static int spacing(ServerLevel level, Kind kind) {
        return spacing(placement(level, kind));
    }

    static int spacing(StructurePlacement placement) {
        return placement instanceof WildernessPlacement spread ? spread.spacing() : ((RandomSpreadStructurePlacement) placement).spacing();
    }

    /** The least distance of two keeps' chunks, in chunks. */
    static int keepsApart(ServerLevel level) {
        return ((WildernessPlacement) placement(level, Kind.KEEP)).apart();
    }

    /** The chunks that are picked for a kind: for obelisks by chance, whatever land is there, and for keeps by the land. */
    static List<ChunkPos> chosen(ServerLevel level, Kind kind) {
        StructurePlacement placement = placement(level, kind);
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        List<ChunkPos> chosen = new ArrayList<>();
        for (int x = -kind.squares; x < kind.squares; x++) {
            for (int z = -kind.squares; z < kind.squares; z++) {
                ChunkPos chunk = chosen(placement, state, x, z);
                if (chunk != null) {
                    chosen.add(chunk);
                }
            }
        }
        return chosen;
    }

    /** The chunk that is picked in one square of the grid, in a world of any seed, or null. */
    static ChunkPos chosen(StructurePlacement placement, ChunkGeneratorStructureState state, int squareX, int squareZ) {
        int spacing = spacing(placement);
        ChunkPos chunk = placement instanceof WildernessPlacement spread ? spread.chunk(state, squareX, squareZ)
                : ((RandomSpreadStructurePlacement) placement).getPotentialStructureChunk(state.getLevelSeed(), squareX * spacing, squareZ * spacing);
        return chunk != null && placement.isStructureChunk(state, chunk.getMinBlockX() >> 4, chunk.getMinBlockZ() >> 4) ? chunk : null;
    }

    static StructurePlacement placement(ServerLevel level, Kind kind) {
        ResourceKey<StructureSet> key = ResourceKey.create(Registries.STRUCTURE_SET, WildycraftMod.id(kind.set));
        //? if >=26.1 {
        StructureSet set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(key);
        //?} else {
        /*StructureSet set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(key);
        *///?}
        return set.placement();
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

    /** Either part of it. By the map, so without any chunk. */
    static boolean isWilderness(ServerLevel level, int x, int z) {
        return ChaosTemple.isWilderness(level, x, z) || isVolcanic(level, x, z);
    }

    static boolean isVolcanic(ServerLevel level, int x, int z) {
        ServerChunkCache source = level.getChunkSource();
        Holder<Biome> biome = source.getGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), 16, QuartPos.fromBlock(z), source.randomState().sampler());
        return biome.is(GielinorBiome.WILDERNESS_VOLCANIC.key());
    }

    BoundingBox box() {
        return piece.getBoundingBox();
    }

    Rotation rotation() {
        return piece.getRotation();
    }

    BlockPos at(int x, int y, int z) {
        return turned(x, y, z).offset(piece.getPosition());
    }

    /** From the corner of the template, once that is turned. */
    BlockPos turned(int x, int y, int z) {
        return StructureTemplate.transform(new BlockPos(x + kind.west, y, z + kind.north), Mirror.NONE, rotation(), BlockPos.ZERO);
    }

    /** The other way round. */
    BlockPos local(BlockPos pos) {
        Rotation back = switch (rotation()) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> rotation();
        };
        return StructureTemplate.transform(pos.subtract(piece.getPosition()), Mirror.NONE, back, BlockPos.ZERO).offset(-kind.west, 0, -kind.north);
    }

    /** The same for a point, where whole numbers are the edges between blocks. */
    Vec3 point(double x, double y, double z) {
        Vec3 turned = StructureTemplate.transform(new Vec3(x + kind.west, y, z + kind.north), Mirror.NONE, rotation(), BlockPos.ZERO);
        return turned.add(piece.getPosition().getX(), piece.getPosition().getY(), piece.getPosition().getZ());
    }

    GielinorMap.Spot spot() {
        BlockPos middle = at(0, 0, 0);
        return new GielinorMap.Spot(middle.getX(), middle.getZ());
    }

    /** Looks from the eyes of someone at one point to another. */
    void look(GielinorVisit visit, Vec3 eye, Vec3 target) {
        Vec3 from = point(eye.x, eye.y, eye.z);
        Vec3 way = point(target.x, target.y, target.z).subtract(from);
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        visit.go(from.x, from.y - 1.62, from.z, (float) yaw, (float) pitch);
    }

    @Override
    public String toString() {
        return kind.id + " at " + spot() + " " + rotation();
    }
}
