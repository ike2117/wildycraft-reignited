package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import io.github.ike2117.wildycraft.mixin.StructureTemplatePoolAccessor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.JigsawJunction;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * A village of Gielinor, or one of vanilla's to compare it with. Server-safe.
 *
 * @param kind which land it is in
 * @param origin the chunk that chance picked for it
 */
record GielinorVillage(VillageKind kind, ChunkPos origin, List<PoolElementStructurePiece> pieces) {
    private static final String VILLAGE = "village/";
    private static final String ZOMBIE = "zombie/";
    /** What the Waystones mod adds, which is no house. */
    static final String WAYSTONE = "waystone";
    /** A piece of a lane that is at least so long goes straight on. */
    private static final int STRAIGHT = 13;
    /** From the middle of a lane to that of the next: the smallest house and the two halves of the lanes have room there. */
    private static final int LANES_APART = 18;
    /** Squares of their grid to each side of the middle in which one is looked for. */
    private static final int SQUARES = 16;

    /**
     * To be called before several threads plan villages at once. 1.20.1 fills a table of where the jigsaw blocks of each piece are when it is first needed. That
     * fails if two threads do it together. Our own pieces have to see to that themselves, as in a real game nobody calls this. So they are left out.
     */
    static void prepare(ServerLevel level) {
        //? if >=26.1 {
        Registry<StructureTemplatePool> pools = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        //?} else {
        /*Registry<StructureTemplatePool> pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        *///?}
        pools.keySet().stream().filter(id -> id.getPath().startsWith("village/")).flatMap(id -> pools.getOptional(id).stream())
                .flatMap(pool -> ((StructureTemplatePoolAccessor) pool).wildycraft$getTemplates().stream()).distinct().filter(piece -> !isOurs(piece))
                .forEach(piece -> piece.getShuffledJigsawBlocks(level.getStructureManager(), BlockPos.ZERO, Rotation.NONE, RandomSource.create(0)));
    }

    private static boolean isOurs(StructurePoolElement piece) {
        return WildycraftMod.id("village_piece").equals(BuiltInRegistries.STRUCTURE_POOL_ELEMENT.getKey(piece.getType()));
    }

    /** A house, or the square. Positions in it are those of tools/gielinor/village_buildings.py or desert_buildings.py: x, y from the ground's highest block, and z towards its lane. */
    record House(VillageKind kind, String name, PoolElementStructurePiece piece) {
        BoundingBox box() {
            return piece.getBoundingBox();
        }

        private BlockPos low() {
            return kind.corner(name);
        }

        BlockPos at(int x, int y, int z) {
            return StructureTemplate.transform(new BlockPos(x, y, z).subtract(low()), Mirror.NONE, piece.getRotation(), BlockPos.ZERO).offset(piece.getPosition());
        }

        /** The Z of its plan where its ground ends in front of the door. */
        int front() {
            BoundingBox box = box();
            return Math.max(local(new BlockPos(box.minX(), box.minY(), box.minZ())).getZ(), local(new BlockPos(box.maxX(), box.minY(), box.maxZ())).getZ());
        }

        /** Of a point, where whole numbers are the edges between blocks. */
        Vec3 point(double x, double y, double z) {
            BlockPos low = low();
            return StructureTemplate.transform(new Vec3(x - low.getX(), y, z - low.getZ()), Mirror.NONE, piece.getRotation(), BlockPos.ZERO)
                    .add(piece.getPosition().getX(), piece.getPosition().getY(), piece.getPosition().getZ());
        }

        BlockPos local(BlockPos pos) {
            Rotation back = switch (piece.getRotation()) {
                case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
                case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
                default -> piece.getRotation();
            };
            return StructureTemplate.transform(pos.subtract(piece.getPosition()), Mirror.NONE, back, BlockPos.ZERO).offset(low());
        }
    }

    /** What a piece is, such as "houses/church". Those of abandoned villages are named like all others. */
    static String name(PoolElementStructurePiece piece) {
        String all = piece.getElement().toString();
        if (VillageWaystones.isWaystone(piece.getElement())) {
            return WAYSTONE;
        }
        int start = all.indexOf(VILLAGE) + VILLAGE.length();
        // Vanilla's have all lands in one folder: village/plains/houses, or village/common for a golem.
        start = all.contains("_" + VILLAGE) ? start : all.indexOf('/', start) + 1;
        int end = all.indexOf(']', start);
        String name = end < 0 ? all : all.substring(start, end);
        return name.startsWith(ZOMBIE) ? name.substring(ZOMBIE.length()) : name;
    }

    /** Whether it is a village of zombies, by its square. */
    boolean isAbandoned() {
        return pieces.get(0).getElement().toString().contains("/" + ZOMBIE);
    }

    List<House> houses() {
        return pieces.stream().filter(piece -> name(piece).startsWith("houses/")).map(piece -> new House(kind, name(piece), piece)).toList();
    }

    House square() {
        return new House(kind, name(pieces.get(0)), pieces.get(0));
    }

    /** Whether people live there, in every kind of house that it can have. */
    boolean hasAllHouses() {
        return !isAbandoned() && houses().stream().map(House::name).distinct().count() == VillageKind.HOUSES;
    }

    /** As {@link #hasAllHouses}, but one kind may be missing. There are enough such villages in any world. */
    boolean hasMostHouses() {
        return !isAbandoned() && houses().stream().map(House::name).distinct().count() >= VillageKind.HOUSES - 1;
    }

    List<PoolElementStructurePiece> lanes() {
        return pieces.stream().filter(piece -> name(piece).startsWith("streets/") || name(piece).startsWith("terminators/")).toList();
    }

    List<PoolElementStructurePiece> waystones() {
        return pieces.stream().filter(piece -> name(piece).equals(WAYSTONE)).toList();
    }

    /**
     * Houses that have no free block between them and another building, be it only at their corners. A player could get shut in there. What the Waystones mod
     * adds is open on all sides, and so is the square's edge, so those two may touch.
     */
    List<String> touching() {
        List<House> houses = houses();
        List<PoolElementStructurePiece> others = new ArrayList<>(waystones());
        others.add(square().piece());
        List<String> found = new ArrayList<>();
        for (House house : houses) {
            BoundingBox box = house.box();
            others.stream().filter(other -> box.intersects(other.getBoundingBox().minX() - 1, other.getBoundingBox().minZ() - 1,
                    other.getBoundingBox().maxX() + 1, other.getBoundingBox().maxZ() + 1))
                    .forEach(other -> found.add(house.name() + " at " + box.getCenter().toShortString() + " touches " + name(other)));
            others.add(house.piece());
        }
        return found;
    }

    /**
     * Lanes that are in the way of something: in one box with another lane or a building, however high those are, as all come to lie on the same ground. Or two that
     * run side by side with no room for a house between them, as the game's own villages have them.
     */
    List<String> crowded() {
        List<PoolElementStructurePiece> lanes = lanes();
        List<PoolElementStructurePiece> others = new ArrayList<>(houses().stream().map(House::piece).toList());
        others.add(square().piece());
        List<String> found = new ArrayList<>();
        for (PoolElementStructurePiece lane : lanes) {
            BoundingBox box = lane.getBoundingBox();
            others.stream().map(StructurePiece::getBoundingBox).filter(other -> box.intersects(other.minX(), other.minZ(), other.maxX(), other.maxZ()))
                    .forEach(other -> found.add(name(lane) + " at " + box.getCenter().toShortString() + " is in what is at " + other.getCenter().toShortString()));
            others.stream().filter(other -> isBeside(box, other.getBoundingBox()) && !isHouse(other))
                    .forEach(other -> found.add(name(lane) + " at " + box.getCenter().toShortString() + " runs beside " + name(other) + " at " + other.getBoundingBox().getCenter().toShortString()));
            others.add(lane);
        }
        return found;
    }

    /** Lanes that lead to no house and no waystone. Each piece's first junction is the one with the piece that it was joined to, and lies in that. */
    List<String> idle() {
        List<PoolElementStructurePiece> idle = new ArrayList<>(lanes().stream().filter(lane -> name(lane).startsWith("streets/")).toList());
        List<PoolElementStructurePiece> ends = new ArrayList<>(houses().stream().map(House::piece).toList());
        ends.addAll(waystones());
        for (PoolElementStructurePiece end : ends) {
            Optional<PoolElementStructurePiece> lane = before(end);
            // A lane that is no longer idle has been walked back from already.
            for (int i = 0; i < pieces.size() && lane.isPresent() && idle.remove(lane.get()); i++) {
                lane = before(lane.get());
            }
        }
        return idle.stream().map(lane -> name(lane) + " at " + lane.getBoundingBox().getCenter().toShortString() + " leads to no house").toList();
    }

    /** What a piece was joined to. Empty for the square. */
    private Optional<PoolElementStructurePiece> before(PoolElementStructurePiece piece) {
        if (piece == pieces.get(0) || piece.getJunctions().isEmpty()) {
            return Optional.empty();
        }
        JigsawJunction to = piece.getJunctions().get(0);
        return pieces.stream().filter(other -> other.getBoundingBox().intersects(to.getSourceX(), to.getSourceZ(), to.getSourceX(), to.getSourceZ())).findFirst();
    }

    private static boolean isHouse(PoolElementStructurePiece piece) {
        return name(piece).startsWith("houses/") || name(piece).startsWith("town_centers/");
    }

    /** Whether two straight pieces of lanes go the same way next to each other. */
    private static boolean isBeside(BoundingBox one, BoundingBox other) {
        boolean isAlongX = one.getXSpan() > one.getZSpan();
        if (Math.max(one.getXSpan(), one.getZSpan()) < STRAIGHT || Math.max(other.getXSpan(), other.getZSpan()) < STRAIGHT || isAlongX != other.getXSpan() > other.getZSpan()) {
            return false;
        }
        int apart = Math.abs(isAlongX ? one.getCenter().getZ() - other.getCenter().getZ() : one.getCenter().getX() - other.getCenter().getX());
        int along = isAlongX ? Math.min(one.maxX(), other.maxX()) - Math.max(one.minX(), other.minX()) : Math.min(one.maxZ(), other.maxZ()) - Math.max(one.minZ(), other.minZ());
        return apart > 0 && apart < LANES_APART && along >= 0;
    }

    /** Its church or sanctuary. */
    Optional<House> shrine() {
        return houses().stream().filter(house -> house.name().equals(kind.shrine.piece())).findFirst();
    }

    GielinorMap.Spot spot() {
        BlockPos middle = square().at(0, 0, 0);
        return new GielinorMap.Spot(middle.getX(), middle.getZ());
    }

    /** How far its farthest piece is from the middle, along X or Z. */
    int reach() {
        GielinorMap.Spot middle = spot();
        return pieces.stream().map(StructurePiece::getBoundingBox).mapToInt(box -> Math.max(Math.max(box.maxX() - middle.x(), middle.x() - box.minX()),
                Math.max(box.maxZ() - middle.z(), middle.z() - box.minZ()))).max().orElse(0);
    }

    static RandomSpreadStructurePlacement placement(ServerLevel level, VillageKind kind) {
        ResourceKey<StructureSet> key = ResourceKey.create(Registries.STRUCTURE_SET, WildycraftMod.id(kind.id));
        //? if >=26.1 {
        StructureSet set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(key);
        //?} else {
        /*StructureSet set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(key);
        *///?}
        return (RandomSpreadStructurePlacement) Objects.requireNonNull(set).placement();
    }

    private static GielinorVillage plan(ServerLevel level, RandomState state, long seed, ChunkPos chunk, VillageKind kind, Holder<Structure> structure,
            Predicate<Holder<Biome>> biomes) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        Optional<Structure.GenerationStub> stub = structure.value().findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator,
                generator.getBiomeSource(), state, level.getStructureManager(), seed, chunk, level, biomes));
        return stub.map(found -> new GielinorVillage(kind, chunk, found.getPiecesBuilder().build().pieces().stream()
                .map(PoolElementStructurePiece.class::cast).toList())).filter(village -> !village.pieces().isEmpty()).orElse(null);
    }

    /** What the game would build at a chunk in a world that need not be open. Null if nothing. */
    static GielinorVillage plan(ServerLevel level, RandomState state, long seed, ChunkPos chunk, VillageKind kind) {
        Holder<Structure> structure = LumbridgeCastle.structure(level, kind.id);
        return plan(level, state, seed, chunk, kind, structure, structure.value().biomes()::contains);
    }

    /** The same for vanilla's village that is most like it, whatever land is there. */
    static GielinorVillage vanilla(ServerLevel level, RandomState state, long seed, ChunkPos chunk, VillageKind kind) {
        //? if >=26.1 {
        Holder<Structure> structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(kind.vanilla);
        //?} else {
        /*Holder<Structure> structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(kind.vanilla);
        *///?}
        return plan(level, state, seed, chunk, kind, structure, any -> true);
    }

    /** The closest one to the middle of a world's map that is as asked for. */
    static GielinorVillage closest(ServerLevel level, VillageKind kind, Predicate<GielinorVillage> asked) {
        return closest(level, kind, 1, asked).get(0);
    }

    static List<GielinorVillage> closest(ServerLevel level, VillageKind kind, int number, Predicate<GielinorVillage> asked) {
        RandomSpreadStructurePlacement placement = placement(level, kind);
        RandomState state = level.getChunkSource().randomState();
        List<ChunkPos> chunks = new ArrayList<>();
        for (int i = 0; i < 4 * SQUARES * SQUARES; i++) {
            chunks.add(placement.getPotentialStructureChunk(level.getSeed(), (i % (2 * SQUARES) - SQUARES) * placement.spacing(), (i / (2 * SQUARES) - SQUARES) * placement.spacing()));
        }
        chunks.sort(Comparator.comparingDouble(chunk -> Math.hypot(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())));
        List<GielinorVillage> found = new ArrayList<>();
        for (ChunkPos chunk : chunks) {
            boolean isInLand = GielinorMap.biome(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), state.sampler()) == kind.land;
            GielinorVillage village = isInLand ? plan(level, state, level.getSeed(), chunk, kind) : null;
            if (village != null && asked.test(village)) {
                found.add(village);
            }
            if (found.size() == number) {
                return found;
            }
        }
        throw new AssertionError("only " + found.size() + " such villages near the middle");
    }
}
