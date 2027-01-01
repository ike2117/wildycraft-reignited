package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.VillageWaystones;
import io.github.ike2117.wildycraft.mixin.StructureTemplatePoolAccessor;
import io.github.ike2117.wildycraft.world.GielinorBiome;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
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
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/**
 * A village in Misthalin, or one of vanilla's to compare it with. Server-safe.
 *
 * @param origin the chunk that chance picked for it
 */
record MisthalinVillage(ChunkPos origin, List<PoolElementStructurePiece> pieces) {
    static final String CHURCH = "houses/church";
    /** How many kinds of houses there are. */
    static final int KINDS = 8;
    /** What the Waystones mod adds, which is no house. */
    static final String WAYSTONE = "waystone";
    /** Squares of their grid to each side of the middle in which one is looked for. */
    private static final int SQUARES = 16;

    /**
     * To be called before several threads plan villages at once. 1.20.1 fills some tables when they are first needed: how jigsaw blocks turn, and where those of
     * each piece are. That fails if two threads do it together.
     */
    static void prepare(ServerLevel level) {
        for (Rotation rotation : Rotation.values()) {
            Blocks.JIGSAW.defaultBlockState().rotate(rotation);
        }
        //? if >=26.1 {
        Registry<StructureTemplatePool> pools = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
        //?} else {
        /*Registry<StructureTemplatePool> pools = level.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        *///?}
        pools.keySet().stream().filter(id -> id.getPath().startsWith("village/")).flatMap(id -> pools.getOptional(id).stream())
                .flatMap(pool -> ((StructureTemplatePoolAccessor) pool).wildycraft$getTemplates().stream()).distinct()
                .forEach(piece -> piece.getShuffledJigsawBlocks(level.getStructureManager(), BlockPos.ZERO, Rotation.NONE, RandomSource.create(0)));
    }

    /** A house, or the square. Positions in it are those of tools/gielinor/village_buildings.py: x, y from the ground's highest block, and z towards its lane. */
    record House(String name, PoolElementStructurePiece piece) {
        BoundingBox box() {
            return piece.getBoundingBox();
        }

        private BlockPos low() {
            return switch (name) {
                case CHURCH -> new BlockPos(-11, 0, -13);
                case "houses/granary" -> new BlockPos(-6, 0, -8);
                case "houses/forge", "houses/merchant" -> new BlockPos(-7, 0, -6);
                case "houses/low_cottage" -> new BlockPos(-5, 0, -5);
                case "town_centers/market_square" -> new BlockPos(-9, 0, -9);
                default -> new BlockPos(-6, 0, -6);
            };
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

    /** What a piece is, such as "houses/church". */
    static String name(PoolElementStructurePiece piece) {
        String all = piece.getElement().toString();
        if (VillageWaystones.isWaystone(piece.getElement())) {
            return WAYSTONE;
        }
        int from = all.indexOf("misthalin_village/");
        int start = from < 0 ? all.indexOf("plains/") + "plains/".length() : from + "misthalin_village/".length();
        int end = all.indexOf(']', start);
        return end < 0 ? all : all.substring(start, end);
    }

    List<House> houses() {
        return pieces.stream().filter(piece -> name(piece).startsWith("houses/")).map(piece -> new House(name(piece), piece)).toList();
    }

    House square() {
        return new House(name(pieces.get(0)), pieces.get(0));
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

    Optional<House> church() {
        return houses().stream().filter(house -> house.name().equals(CHURCH)).findFirst();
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

    static RandomSpreadStructurePlacement placement(ServerLevel level) {
        ResourceKey<StructureSet> key = ResourceKey.create(Registries.STRUCTURE_SET, WildycraftMod.id("misthalin_village"));
        //? if >=26.1 {
        StructureSet set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(key);
        //?} else {
        /*StructureSet set = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(key);
        *///?}
        return (RandomSpreadStructurePlacement) Objects.requireNonNull(set).placement();
    }

    /** What the game would build at a chunk in a world that need not be open. Null if nothing. */
    static MisthalinVillage plan(ServerLevel level, RandomState state, long seed, ChunkPos chunk, Holder<Structure> kind, Predicate<Holder<Biome>> biomes) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        Optional<Structure.GenerationStub> stub = kind.value().findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), generator,
                generator.getBiomeSource(), state, level.getStructureManager(), seed, chunk, level, biomes));
        return stub.map(found -> new MisthalinVillage(chunk, found.getPiecesBuilder().build().pieces().stream()
                .map(PoolElementStructurePiece.class::cast).toList())).filter(village -> !village.pieces().isEmpty()).orElse(null);
    }

    static MisthalinVillage plan(ServerLevel level, RandomState state, long seed, ChunkPos chunk) {
        Holder<Structure> kind = LumbridgeCastle.structure(level, "misthalin_village");
        return plan(level, state, seed, chunk, kind, kind.value().biomes()::contains);
    }

    /** The closest one to the middle of a world's map that is as asked for. */
    static MisthalinVillage closest(ServerLevel level, Predicate<MisthalinVillage> asked) {
        return closest(level, 1, asked).get(0);
    }

    static List<MisthalinVillage> closest(ServerLevel level, int number, Predicate<MisthalinVillage> asked) {
        RandomSpreadStructurePlacement placement = placement(level);
        RandomState state = level.getChunkSource().randomState();
        List<ChunkPos> chunks = new ArrayList<>();
        for (int i = 0; i < 4 * SQUARES * SQUARES; i++) {
            chunks.add(placement.getPotentialStructureChunk(level.getSeed(), (i % (2 * SQUARES) - SQUARES) * placement.spacing(), (i / (2 * SQUARES) - SQUARES) * placement.spacing()));
        }
        chunks.sort(Comparator.comparingDouble(chunk -> Math.hypot(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())));
        List<MisthalinVillage> found = new ArrayList<>();
        for (ChunkPos chunk : chunks) {
            boolean isPlains = GielinorMap.biome(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ(), state.sampler()) == GielinorBiome.MISTHALIN_PLAINS;
            MisthalinVillage village = isPlains ? plan(level, state, level.getSeed(), chunk) : null;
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
